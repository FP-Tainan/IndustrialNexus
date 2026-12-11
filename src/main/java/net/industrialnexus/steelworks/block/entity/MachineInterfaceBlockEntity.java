package net.industrialnexus.steelworks.block.entity;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.industrialnexus.steelworks.block.MachineInterfaceBlock;
import net.industrialnexus.steelworks.block.StoneMultiblockBlock;
import net.industrialnexus.steelworks.logic.MachineInterface;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.industrialnexus.steelworks.wire.RedstoneBundle;
import net.industrialnexus.steelworks.wire.RedstoneWires;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/**
 * Interface de máquina ({@code MachineInterfaceBlockEntity} do IE): com a frente na porta de redstone de uma máquina de
 * várias peças, ela mede a cada batida as condições configuradas e manda cada uma na sua cor pelo conector de interface
 * preso nela. E ouve uma cor da rede, que passa como sinal de redstone para a máquina (pela frente).
 *
 * <p>Sem máquina válida na frente, as condições somem (como no IE); mas não enquanto a máquina ainda carrega.
 */
public class MachineInterfaceBlockEntity extends BlockEntity implements RedstoneBundle.Provider, RedstoneWires.Configurable {
    /** Tantas linhas cabem; o IE não tinha limite, mas o pacote de configuração conta o índice num número só. */
    public static final int MAX_CONFIGURATIONS = 64;

    /** {@code MachineInterfaceConfig}: qual verificação, qual condição e em que cor sai. */
    public record Config(int check, int option, DyeColor color) {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.INT.fieldOf("selectedCheck").forGetter(Config::check),
                Codec.INT.fieldOf("selectedOption").forGetter(Config::option),
                DyeColor.CODEC.fieldOf("outputColor").forGetter(Config::color)
        ).apply(instance, Config::new));

        /** O número que vai no pacote: verificação, condição e cor, um byte cada. */
        public int encode() {
            return (this.check & 0xFF) | (this.option & 0xFF) << 8 | this.color.getId() << 16;
        }

        public static Config decode(int value) {
            return new Config(value & 0xFF, value >> 8 & 0xFF, DyeColor.byId(value >> 16 & 0xF));
        }

        public Config withCheck(int check) {
            return new Config(check, 0, this.color);
        }

        public Config withOption(int option) {
            return new Config(this.check, option, this.color);
        }

        public Config withColor(DyeColor color) {
            return new Config(this.check, this.option, color);
        }
    }

    private final List<Config> configurations = new ArrayList<>();
    private final int[] outputs = new int[DyeColor.values().length];
    private DyeColor inputColor = DyeColor.WHITE;
    private int inputSignal;
    private final RedstoneBundle bundle = new RedstoneBundle() {
        @Override
        public void onChange(byte[] externalInputs, Direction side) {
            int signal = externalInputs[MachineInterfaceBlockEntity.this.inputColor.getId()];
            if (signal != MachineInterfaceBlockEntity.this.inputSignal) {
                MachineInterfaceBlockEntity.this.inputSignal = signal;
                MachineInterfaceBlockEntity.this.setChanged();
                if (MachineInterfaceBlockEntity.this.level != null) {
                    MachineInterfaceBlockEntity.this.level.updateNeighborsAt(MachineInterfaceBlockEntity.this.worldPosition, getBlockState().getBlock());
                }
            }
        }

        @Override
        public void updateInput(byte[] signals, Direction side) {
            for (DyeColor color : DyeColor.values()) signals[color.getId()] = (byte) MachineInterfaceBlockEntity.this.outputs[color.getId()];
        }
    };

    public MachineInterfaceBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.MACHINE_INTERFACE.get(), pos, state);
    }

    public Direction facing() {
        return getBlockState().getValue(MachineInterfaceBlock.FACING);
    }

    /** A máquina na frente, se a frente está na casa de redstone dela ({@code IMachineInterfaceConnection}). */
    public @Nullable MachineInterface.Connection machine() {
        if (this.level == null) return null;
        BlockPos target = this.worldPosition.relative(facing());
        BlockState state = this.level.getBlockState(target);
        if (state.getBlock() instanceof StoneMultiblockBlock block
                && block.master(this.level, target, state) instanceof MachineInterface.Connection connection
                && connection instanceof RedstoneControlled controlled && controlled.isRedstonePart(block.local(state))) {
            return connection;
        }
        return null;
    }

    /** As verificações da máquina presa, ou nenhuma. */
    public List<MachineInterface.Check> checks() {
        MachineInterface.Connection machine = machine();
        return machine == null ? List.of() : machine.machineChecks();
    }

    /** Se o que está na frente ainda pode virar uma máquina (a peça está lá, mas o mestre não carregou). */
    private boolean machinePending() {
        BlockPos target = this.worldPosition.relative(facing());
        if (this.level == null || !this.level.isLoaded(target)) return true;
        BlockState state = this.level.getBlockState(target);
        return state.getBlock() instanceof StoneMultiblockBlock block && block.master(this.level, target, state) == null;
    }

    public void serverTick() {
        MachineInterface.Connection machine = machine();
        if (machine != null) {
            int[] before = Arrays.copyOf(this.outputs, this.outputs.length);
            Arrays.fill(this.outputs, 0);
            List<MachineInterface.Check> checks = machine.machineChecks();
            // como no IE, duas condições na mesma cor: vale a de baixo
            for (Config config : this.configurations) {
                this.outputs[config.color().getId()] = config.check() < checks.size() ? checks.get(config.check()).signal(config.option()) : 0;
            }
            if (!Arrays.equals(before, this.outputs)) this.bundle.markDirty();
        } else if (!this.configurations.isEmpty() && !machinePending()) {
            this.configurations.clear();
            changed();
        }
    }

    public List<Config> configurations() {
        return List.copyOf(this.configurations);
    }

    public DyeColor inputColor() {
        return this.inputColor;
    }

    /** O sinal que vai para a máquina, pela frente ({@code getStrongRSOutput}). */
    public int signalTowards(Direction direction) {
        return direction == facing().getOpposite() ? this.inputSignal : 0;
    }

    public int output(DyeColor color) {
        return this.outputs[color.getId()];
    }

    @Override
    public @Nullable RedstoneBundle bundle(Direction side) {
        return this.bundle;
    }

    /**
     * Os botões da tela ({@code receiveMessageFromClient}): {@code config_N} troca ou acrescenta a linha N,
     * {@code delete_N} tira, {@code input_color} escolhe a cor que vai à máquina.
     */
    @Override
    public void configure(String key, int value) {
        if (key.equals("input_color")) {
            this.inputColor = DyeColor.byId(value & 0xF);
        } else if (key.startsWith("config_") || key.startsWith("delete_")) {
            int index;
            try {
                index = Integer.parseInt(key.substring(7));
            } catch (NumberFormatException e) {
                return;
            }
            if (index < 0) return;
            if (key.startsWith("delete_")) {
                if (index >= this.configurations.size()) return;
                this.configurations.remove(index);
            } else if (index < this.configurations.size()) {
                this.configurations.set(index, Config.decode(value));
            } else if (index == this.configurations.size() && index < MAX_CONFIGURATIONS) {
                this.configurations.add(Config.decode(value));
            } else {
                return;
            }
        } else {
            return;
        }
        changed();
    }

    private void changed() {
        setChanged();
        if (this.level != null && !this.level.isClientSide()) this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.store("configurations", Config.CODEC.listOf(), List.copyOf(this.configurations));
        out.putInt("inputColor", this.inputColor.getId());
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        this.configurations.clear();
        in.read("configurations", Config.CODEC.listOf()).ifPresent(this.configurations::addAll);
        this.inputColor = DyeColor.byId(in.getIntOr("inputColor", 0));
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        return saveCustomOnly(registries);
    }
}
