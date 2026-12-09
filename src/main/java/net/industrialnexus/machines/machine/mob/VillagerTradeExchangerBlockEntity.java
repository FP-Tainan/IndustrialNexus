package net.industrialnexus.machines.machine.mob;

import net.industrialnexus.machines.item.MobImprisonmentToolItem;
import net.industrialnexus.machines.machine.ElectricMachineBlockEntity;
import net.industrialnexus.machines.machine.MachineGui;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Trocador de aldeão ({@code VillagerTradeExchangerTile}): usa as trocas do aldeão guardado na ferramenta de captura.
 * As trocas ficam congeladas como estavam na captura (nunca esgotam nem sobem de nível); só o primeiro item de custo é
 * cobrado. Uma troca por operação de 10.000 FE a 10 FE/t.
 */
public class VillagerTradeExchangerBlockEntity extends ElectricMachineBlockEntity {
    public static final int BUTTON_PREVIOUS = 0;
    public static final int BUTTON_NEXT = 1;
    private static final String VILLAGER_ID = EntityType.getKey(EntityTypes.VILLAGER).toString();

    private final MachineInventory villager;
    private final MachineInventory input;
    private final MachineInventory output;
    private int current;
    private @Nullable List<MerchantOffer> offers;
    private ItemStack offersFrom = ItemStack.EMPTY;

    public VillagerTradeExchangerBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.VILLAGER_TRADE_EXCHANGER.get(), pos, state, 10_000, 10);
        this.villager = addInventory("villager", 1, DyeColor.BROWN, 145, 61, 1,
                stack -> VILLAGER_ID.equals(MobImprisonmentToolItem.entityId(stack)), true);
        this.input = addInventory("input", 1, DyeColor.BLUE, 52, 61, 1, stack -> true, false);
        this.output = addInventory("output", 1, DyeColor.ORANGE, 112, 61, 1, stack -> false, true);
    }

    @Override
    protected void tickMachine() {
        refreshOffers();
    }

    /** Recarrega as trocas quando a ferramenta do slot muda. */
    private void refreshOffers() {
        ItemStack tool = this.villager.getItem(0);
        if (ItemStack.isSameItemSameComponents(tool, this.offersFrom)) return;
        this.offersFrom = tool.copy();
        this.offers = null;
        if (this.level != null && MobImprisonmentToolItem.createEntity(tool, this.level, true) instanceof AbstractVillager merchant) {
            this.offers = new ArrayList<>();
            for (MerchantOffer offer : merchant.getOffers()) {
                if (!offer.isOutOfStock()) this.offers.add(offer);
            }
        }
        if (this.offers == null || this.current >= this.offers.size()) this.current = 0;
    }

    private @Nullable MerchantOffer currentOffer() {
        return this.offers == null || this.current >= this.offers.size() ? null : this.offers.get(this.current);
    }

    @Override
    protected float work() {
        refreshOffers();
        MerchantOffer offer = currentOffer();
        if (offer == null) return 0;
        ItemStack cost = offer.getCostA();
        ItemStack result = offer.getResult().copy();
        ItemStack stack = this.input.getItem(0);
        if (!this.output.fits(result) || !ItemStack.isSameItem(cost, stack) || stack.getCount() < cost.getCount()) return 0;
        stack.shrink(cost.getCount());
        this.input.container().setChanged();
        this.output.insert(result, false);
        return 1;
    }

    @Override
    public boolean handleButton(int id, Player player) {
        if (id != BUTTON_PREVIOUS && id != BUTTON_NEXT) return false;
        if (this.offers == null || this.offers.isEmpty()) return true;
        int size = this.offers.size();
        this.current = Math.floorMod(this.current + (id == BUTTON_NEXT ? 1 : -1), size);
        setChanged();
        return true;
    }

    @Override
    protected int extraData(int index) {
        MerchantOffer offer = currentOffer();
        return switch (index) {
            case 0 -> this.current;
            case 1 -> this.offers == null ? 0 : this.offers.size();
            case 2 -> offer == null ? 0 : BuiltInRegistries.ITEM.getId(offer.getCostA().getItem()) + 1;
            case 3 -> offer == null ? 0 : offer.getCostA().getCount();
            case 4 -> offer == null ? 0 : BuiltInRegistries.ITEM.getId(offer.getResult().getItem()) + 1;
            case 5 -> offer == null ? 0 : offer.getResult().getCount();
            default -> 0;
        };
    }

    @Override
    protected void buildGui(MachineGui gui) {
        gui.text(52, 25, menu -> menu.extra(1) == 0
                ? Component.translatable("gui.industrialnexus.trade.none")
                : Component.translatable("gui.industrialnexus.trade.index", menu.extra(0) + 1, menu.extra(1)));
        gui.text(52, 37, menu -> stackText(menu.extra(2), menu.extra(3)));
        gui.text(52, 49, menu -> menu.extra(4) == 0 ? Component.empty() : Component.literal("→ ").append(stackText(menu.extra(4), menu.extra(5))));
        gui.button(BUTTON_PREVIOUS, 78, 64, 16, 12, menu -> Component.literal("<"));
        gui.button(BUTTON_NEXT, 94, 64, 16, 12, menu -> Component.literal(">"));
    }

    private static Component stackText(int itemId, int count) {
        if (itemId <= 0) return Component.empty();
        return Component.literal(count + "x ").append(new ItemStack(BuiltInRegistries.ITEM.byId(itemId - 1)).getHoverName());
    }

    @Override
    protected void saveMachine(ValueOutput output) {
        super.saveMachine(output);
        output.putInt("current", this.current);
    }

    @Override
    protected void loadMachine(ValueInput input) {
        super.loadMachine(input);
        this.current = input.getIntOr("current", 0);
    }

    public MachineInventory villager() {
        return this.villager;
    }

    public MachineInventory input() {
        return this.input;
    }

    public MachineInventory output() {
        return this.output;
    }
}
