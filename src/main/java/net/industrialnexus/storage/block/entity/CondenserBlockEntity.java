package net.industrialnexus.storage.block.entity;

import net.industrialnexus.machines.machine.MachineBlockEntity;
import net.industrialnexus.machines.machine.MachineGui;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.storage.registry.ASBlockEntities;
import net.industrialnexus.storage.registry.ASItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Condensador de Matéria: some com tudo o que entra nele. Conforme o modo, só destrói (lixeira), ou junta o que
 * destruiu e solta uma Esfera de Matéria a cada 256 itens, ou uma Singularidade a cada 256.000. Não faz parte da
 * rede nem gasta energia; canos e barramentos de exportação podem despejar nele.
 */
public class CondenserBlockEntity extends MachineBlockEntity {
    public static final int TRASH = 0, MATTER_BALL = 1, SINGULARITY = 2;
    public static final int BALL_COST = 256, SINGULARITY_COST = 256_000;

    private final MachineInventory input;
    private final MachineInventory output;
    private int mode = TRASH;
    private long stored;

    public CondenserBlockEntity(BlockPos pos, BlockState state) {
        super(ASBlockEntities.MATTER_CONDENSER.get(), pos, state, 0);
        this.input = addInventory("input", 1, DyeColor.BLUE, 50, 51, 1, stack -> true, false);
        this.output = addInventory("output", 1, DyeColor.ORANGE, 104, 51, 1, stack -> false, true);
    }

    public MachineInventory inputSlot() {
        return this.input;
    }

    public MachineInventory outputSlot() {
        return this.output;
    }

    public int mode() {
        return this.mode;
    }

    public void setMode(int mode) {
        this.mode = mode;
        this.stored = 0;
        setChanged();
    }

    private int cost() {
        return this.mode == SINGULARITY ? SINGULARITY_COST : BALL_COST;
    }

    private Item product() {
        return this.mode == SINGULARITY ? ASItems.SINGULARITY.get() : ASItems.MATTER_BALL.get();
    }

    @Override
    protected void buildGui(MachineGui gui) {
        gui.background("industrialnexus:textures/gui/storage/condenser.png", 176, 199).noBars().progressSprite(120, 25, 176, 0, 6, 18);
        gui.text(8, 18, menu -> Component.translatable("gui.industrialnexus.matter_condenser.mode." + menu.extra(0)));
        gui.button(0, 8, 78, 80, 14, menu -> Component.translatable("gui.industrialnexus.matter_condenser.switch"));
    }

    @Override
    protected int extraData(int index) {
        return index == 0 ? this.mode : 0;
    }

    @Override
    protected int workProgress() {
        return this.mode == TRASH ? 0 : (int) (this.stored * 1000 / cost());
    }

    @Override
    public boolean handleButton(int id, Player player) {
        if (id != 0) return false;
        setMode((this.mode + 1) % 3);
        return true;
    }

    @Override
    public void serverTick() {
        ItemStack stack = this.input.getItem(0);
        if (!stack.isEmpty()) {
            if (this.mode != TRASH) this.stored += stack.getCount();
            this.input.container().setItem(0, ItemStack.EMPTY);
            setChanged();
        }
        if (this.mode == TRASH) return;
        ItemStack out = this.output.getItem(0);
        while (this.stored >= cost()) {
            if (out.isEmpty()) {
                out = new ItemStack(product());
                this.output.container().setItem(0, out);
            } else if (out.is(product()) && out.getCount() < out.getMaxStackSize()) {
                out.grow(1);
            } else {
                break;
            }
            this.stored -= cost();
            setChanged();
        }
        // com a saída cheia, o que entra continua sumindo, mas a conta não passa de um produto
        if (this.stored > cost()) this.stored = cost();
    }

    @Override
    protected void saveMachine(ValueOutput output) {
        super.saveMachine(output);
        output.putInt("Mode", this.mode);
        output.putLong("Stored", this.stored);
    }

    @Override
    protected void loadMachine(ValueInput input) {
        super.loadMachine(input);
        this.mode = input.getIntOr("Mode", TRASH);
        this.stored = input.getLongOr("Stored", 0);
    }
}
