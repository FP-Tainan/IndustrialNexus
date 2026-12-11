package net.industrialnexus.steelworks.logic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import net.industrialnexus.steelworks.wire.ChannelColors;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.DyeColor;

/**
 * Os circuitos lógicos do IE ({@code LogicCircuitHandler}): um operador, as entradas que ele lê e o registro em que
 * escreve. Os 16 primeiros registros são os canais de redstone (lidos da entrada, escritos na saída); os outros 8 são
 * memória da unidade lógica, que vale só durante uma passada pelos circuitos.
 */
public final class LogicCircuit {
    private LogicCircuit() {
    }

    /** {@code ILogicCircuitHandler}: quem guarda os registros (a unidade lógica). */
    public interface Handler {
        boolean register(Register register);

        void setRegister(Register register, boolean state);
    }

    /** {@code LogicCircuitOperator}: quantas entradas, a conta e a complexidade (quantos tubos de vácuo leva). */
    public enum Operator implements StringRepresentable {
        SET(1, args -> args[0], 0),
        NOT(1, args -> !args[0], 1),
        OR(2, args -> args[0] | args[1], 3),
        AND(2, args -> args[0] & args[1], 2),
        XOR(2, args -> args[0] ^ args[1], 4),
        NOR(2, args -> !(args[0] | args[1]), 4),
        NAND(2, args -> !(args[0] & args[1]), 1),
        XNOR(2, args -> args[0] == args[1], 5),
        IMPLY(2, args -> !args[0] | args[1], 2),
        NIMPLY(2, args -> args[0] & !args[1], 3);

        public static final Codec<Operator> CODEC = StringRepresentable.fromEnum(Operator::values);
        public static final StreamCodec<ByteBuf, Operator> STREAM_CODEC = ByteBufCodecs.idMapper(i -> values()[Math.floorMod(i, values().length)], Enum::ordinal);
        /** {@code TOTAL_MAX_INPUTS}. */
        public static final int MAX_INPUTS = 2;

        private final int argumentCount;
        private final Predicate<boolean[]> operator;
        private final int complexity;

        Operator(int argumentCount, Predicate<boolean[]> operator, int complexity) {
            this.argumentCount = argumentCount;
            this.operator = operator;
            this.complexity = complexity;
        }

        public int argumentCount() {
            return this.argumentCount;
        }

        public int complexity() {
            return this.complexity;
        }

        public boolean apply(boolean[] args) {
            return this.operator.test(args);
        }

        public MutableComponent description() {
            return Component.translatable("desc.industrialnexus.info.operator." + getSerializedName());
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** {@code LogicCircuitRegister}: os 16 canais, na ordem das cores, e os registros R0 a R7. */
    public enum Register implements StringRepresentable {
        WHITE, ORANGE, MAGENTA, LIGHT_BLUE, YELLOW, LIME, PINK, GRAY, LIGHT_GRAY, CYAN, PURPLE, BLUE, BROWN, GREEN, RED, BLACK,
        R0, R1, R2, R3, R4, R5, R6, R7;

        public static final int COLORS = 16;
        public static final Codec<Register> CODEC = StringRepresentable.fromEnum(Register::values);
        public static final StreamCodec<ByteBuf, Register> STREAM_CODEC = ByteBufCodecs.idMapper(i -> values()[Math.floorMod(i, values().length)], Enum::ordinal);

        public boolean isColor() {
            return ordinal() < COLORS;
        }

        public DyeColor color() {
            return DyeColor.byId(ordinal());
        }

        public static Register of(DyeColor color) {
            return values()[color.getId()];
        }

        /** O nome da cor (na cor dela) ou "Registrador N". */
        public MutableComponent description() {
            return isColor() ? ChannelColors.name(color())
                    : Component.translatable("desc.industrialnexus.info.register", ordinal() - COLORS);
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** {@code LogicCircuitInstruction}: o que vai gravado num circuito lógico. */
    public record Instruction(Operator operator, Register output, List<Register> inputs) {
        public static final Codec<Instruction> CODEC = RecordCodecBuilder.<Instruction>create(i -> i.group(
                Operator.CODEC.fieldOf("operator").forGetter(Instruction::operator),
                Register.CODEC.fieldOf("output").forGetter(Instruction::output),
                Register.CODEC.listOf().fieldOf("inputs").forGetter(Instruction::inputs)
        ).apply(i, Instruction::unchecked)).validate(Instruction::check);
        public static final StreamCodec<ByteBuf, Instruction> STREAM_CODEC = StreamCodec.composite(
                Operator.STREAM_CODEC, Instruction::operator,
                Register.STREAM_CODEC, Instruction::output,
                Register.STREAM_CODEC.apply(ByteBufCodecs.list(Operator.MAX_INPUTS)), Instruction::inputs,
                Instruction::unchecked).map(instruction -> check(instruction).getOrThrow(), instruction -> instruction);

        public Instruction {
            inputs = List.copyOf(inputs);
        }

        /** Sem a conferência do construtor do IE: ela vem depois, pelo {@code validate} do codec. */
        private static Instruction unchecked(Operator operator, Register output, List<Register> inputs) {
            return new Instruction(operator, output, inputs);
        }

        /** {@code Preconditions.checkArgument}: tantas entradas quanto o operador pede. */
        private static DataResult<Instruction> check(Instruction instruction) {
            return instruction.inputs.size() == instruction.operator.argumentCount() ? DataResult.success(instruction)
                    : DataResult.error(() -> "Logic inputs must match the argument count of the operator");
        }

        public static Instruction of(Operator operator, Register output, Register... inputs) {
            Instruction instruction = new Instruction(operator, output, List.of(inputs));
            check(instruction).getOrThrow(IllegalArgumentException::new);
            return instruction;
        }

        /** Lê as entradas, faz a conta e escreve na saída. */
        public void apply(Handler handler) {
            boolean[] args = new boolean[this.operator.argumentCount()];
            for (int i = 0; i < this.inputs.size(); i++) args[i] = handler.register(this.inputs.get(i));
            handler.setRegister(this.output, this.operator.apply(args));
        }

        /**
         * {@code getFormattedString}: "Saída = OPERADOR: entrada, entrada". No IE o cinza vai no texto inteiro (o
         * {@code withStyle} cai no componente de fora), então só os nomes das cores saem coloridos.
         */
        public MutableComponent formatted() {
            MutableComponent text = Component.empty();
            text.append(this.output.description());
            text.append(Component.literal(" = ").append(this.operator.description()).withStyle(ChatFormatting.GRAY));
            for (int i = 0; i < this.inputs.size(); i++) {
                text.append(Component.literal(i != 0 ? ", " : ": ")).withStyle(ChatFormatting.GRAY);
                text.append(this.inputs.get(i).description());
            }
            return text;
        }

        /**
         * {@code CircuitTableBlockEntity.getIngredientAmount}: uma placa; tantos tubos quanto a complexidade; e de solda a
         * metade (para cima) de complexidade + entradas + 1.
         */
        public int ingredientAmount(int slot) {
            return switch (slot) {
                case 0 -> 1;
                case 1 -> this.operator.complexity();
                case 2 -> (int) Math.ceil((this.operator.complexity() + this.inputs.size() + 1) / 2.0);
                default -> -1;
            };
        }
    }
}
