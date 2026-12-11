package net.industrialnexus.steelworks.block.entity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.industrialnexus.steelworks.block.LogicUnitBlock;
import net.industrialnexus.steelworks.item.LogicCircuitItem;
import net.industrialnexus.steelworks.logic.LogicCircuit;
import net.industrialnexus.steelworks.menu.LogicUnitMenu;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.industrialnexus.steelworks.registry.SWItems;
import net.industrialnexus.steelworks.wire.RedstoneBundle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/**
 * Unidade lógica ({@code LogicUnitBlockEntity} do IE): dez casas de circuitos lógicos e oito registros. Cada lado é uma
 * ligação de 16 canais para um conector de interface; a entrada de um canal é ligada se algum lado o tem ligado. Toda vez
 * que uma entrada muda (ou os circuitos), os registros e as saídas zeram e os dez circuitos rodam em ordem; se as saídas
 * mudaram, os conectores somam a rede de novo. Cada saída ligada manda 15 no seu canal, por todos os lados.
 */
public class LogicUnitBlockEntity extends BlockEntity implements RedstoneBundle.Provider, LogicCircuit.Handler, ExtendedMenuProvider<BlockPos> {
    public static final int SLOTS = 10;
    private static final int COLORS = LogicCircuit.Register.COLORS;
    private static final int REGISTERS = LogicCircuit.Register.values().length - COLORS;

    private final SimpleContainer inventory = new SimpleContainer(SLOTS) {
        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return stack.is(SWItems.LOGIC_CIRCUIT.get());
        }

        @Override
        public void setChanged() {
            super.setChanged();
            LogicUnitBlockEntity.this.contentsChanged();
        }
    };
    /** O que cada lado recebe da rede, ligado ou não. Não se salva: volta na primeira soma da rede. */
    private final Map<Direction, boolean[]> inputs = new EnumMap<>(Direction.class);
    private final boolean[] registers = new boolean[REGISTERS];
    private final boolean[] outputs = new boolean[COLORS];
    private final Map<Direction, RedstoneBundle> bundles = new EnumMap<>(Direction.class);
    /** {@code combinedInputs}: a soma dos lados, refeita quando algum muda. */
    private boolean @Nullable [] combined;

    public LogicUnitBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.LOGIC_UNIT.get(), pos, state);
        for (Direction side : Direction.values()) {
            this.bundles.put(side, new RedstoneBundle() {
                @Override
                public void onChange(byte[] externalInputs, Direction from) {
                    boolean[] sideInputs = LogicUnitBlockEntity.this.inputs.getOrDefault(from, new boolean[COLORS]);
                    boolean[] before = Arrays.copyOf(sideInputs, COLORS);
                    for (int i = 0; i < COLORS; i++) sideInputs[i] = externalInputs[i] > 0;
                    if (!Arrays.equals(before, sideInputs)) {
                        LogicUnitBlockEntity.this.inputs.put(from, sideInputs);
                        LogicUnitBlockEntity.this.combined = null;
                        updateOutputs();
                    }
                }

                @Override
                public void updateInput(byte[] signals, Direction from) {
                    for (int i = 0; i < COLORS; i++) {
                        if (LogicUnitBlockEntity.this.outputs[i]) signals[i] = 15;
                    }
                }
            });
        }
    }

    public SimpleContainer inventory() {
        return this.inventory;
    }

    @Override
    public RedstoneBundle bundle(Direction side) {
        return this.bundles.get(side);
    }

    /** A saída do canal {@code channel} (0 a 15). */
    public boolean output(int channel) {
        return this.outputs[channel];
    }

    private boolean[] combined() {
        if (this.combined == null) {
            boolean[] out = new boolean[COLORS];
            for (boolean[] side : this.inputs.values()) {
                for (int i = 0; i < COLORS; i++) out[i] |= side[i];
            }
            this.combined = out;
        }
        return this.combined;
    }

    /** {@code doGraphicalUpdates}: os circuitos mudaram; o estado mostra as placas e as saídas se refazem. */
    private void contentsChanged() {
        setChanged();
        updateOutputs();
        refreshBoards();
    }

    /** As placas que o modelo mostra, uma propriedade por casa ({@code LogicUnitCallbacks}). */
    public void refreshBoards() {
        if (this.level == null || this.level.isClientSide()) return;
        BlockState state = getBlockState();
        BlockState boards = state;
        for (int i = 0; i < SLOTS; i++) boards = boards.trySetValue(LogicUnitBlock.BOARDS[i], !this.inventory.getItem(i).isEmpty());
        if (boards != state) this.level.setBlock(this.worldPosition, boards, Block.UPDATE_ALL);
    }

    /** {@code updateOutputs}: zera registros e saídas, roda os circuitos em ordem e, se a saída mudou, avisa os conectores. */
    private void updateOutputs() {
        boolean[] before = Arrays.copyOf(this.outputs, COLORS);
        Arrays.fill(this.registers, false);
        Arrays.fill(this.outputs, false);
        for (LogicCircuit.Instruction instruction : instructions()) instruction.apply(this);
        if (!Arrays.equals(before, this.outputs)) {
            for (RedstoneBundle bundle : this.bundles.values()) bundle.markDirty();
        }
    }

    public List<LogicCircuit.Instruction> instructions() {
        List<LogicCircuit.Instruction> list = new ArrayList<>();
        for (int i = 0; i < SLOTS; i++) {
            LogicCircuit.Instruction instruction = this.inventory.getItem(i).get(SWComponents.CIRCUIT_INSTRUCTION.get());
            if (instruction != null) list.add(instruction);
        }
        return list;
    }

    @Override
    public boolean register(LogicCircuit.Register register) {
        return register.isColor() ? combined()[register.ordinal()] : this.registers[register.ordinal() - COLORS];
    }

    @Override
    public void setRegister(LogicCircuit.Register register, boolean state) {
        if (register.isColor()) this.outputs[register.ordinal()] = state;
        else this.registers[register.ordinal() - COLORS] = state;
    }

    // ── o item ─────────────────────────────────────────────────────────────────────────

    /** {@code getBlockEntityDrop}: o bloco quebrado leva as instruções; as placas não caem soltas. */
    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        List<LogicCircuit.Instruction> instructions = instructions();
        if (!instructions.isEmpty()) components.set(SWComponents.CIRCUIT_INSTRUCTIONS.get(), instructions);
    }

    /** {@code onBEPlaced}: cada instrução vira um circuito, em ordem a partir da primeira casa. */
    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        List<LogicCircuit.Instruction> instructions = components.get(SWComponents.CIRCUIT_INSTRUCTIONS.get());
        if (instructions == null) return;
        for (int i = 0; i < instructions.size() && i < SLOTS; i++) this.inventory.getItems().set(i, LogicCircuitItem.build(instructions.get(i)));
        updateOutputs();
    }

    // ── salvamento ─────────────────────────────────────────────────────────────────────

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        for (int slot = 0; slot < SLOTS; slot++) output.store("Slot" + slot, ItemStack.OPTIONAL_CODEC, this.inventory.getItem(slot));
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        for (int slot = 0; slot < SLOTS; slot++) {
            // direto na lista: setItem chamaria setChanged no meio da leitura
            this.inventory.getItems().set(slot, input.read("Slot" + slot, ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        }
        updateOutputs();
    }

    // ── tela ───────────────────────────────────────────────────────────────────────────

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new LogicUnitMenu(containerId, inventory, this);
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public BlockPos getScreenOpeningData(ServerPlayer player) {
        return this.worldPosition;
    }
}
