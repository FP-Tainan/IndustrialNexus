package net.industrialnexus.steelworks.menu;

import net.industrialnexus.steelworks.item.tool.ToolContents;
import net.industrialnexus.steelworks.item.tool.ToolUpgrade;
import net.industrialnexus.steelworks.item.tool.UpgradeableTool;
import net.industrialnexus.steelworks.network.ToolConfigPayload;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;

/**
 * O que a prancheta e o kit de manutenção têm em comum ({@code ToolModificationScreen} e o {@code getWorkbenchSlots} do
 * IE): a ferramenta no espaço 0 e, quando ela se monta ({@link UpgradeableTool}), as casas dela, trocadas no lugar
 * quando a ferramenta muda; a que se ajusta é mudada pelo {@link ToolConfigPayload}.
 */
public abstract class ToolModificationMenu extends AbstractContainerMenu implements ToolConfigPayload.ConfigMenu {
    /** O máximo de casas de uma ferramenta do IE (a serra circular). */
    public static final int TOOL_SLOTS = 5;

    protected final Player player;
    protected final boolean client;
    private int firstTool = -1;
    /** A ferramenta cujas casas estão na tela, e a disposição delas. */
    private @Nullable ItemStack boundTool;
    private @Nullable Item boundItem;
    private List<UpgradeableTool.Spec> boundSpecs = List.of();
    /** Quantas vezes as casas da ferramenta foram refeitas (a tela refaz os quadros dela). */
    private int toolLayout;
    /** Atrás das casas escondidas; de cada tela (cliente e servidor dividem a memória no jogo local). */
    private final SimpleContainer emptyTool = new SimpleContainer(TOOL_SLOTS);
    /**
     * As casas da ferramenta no cliente: um inventário só, que a sincronização enche. Fica o mesmo quando a disposição
     * muda (a aljava da serra), porque o servidor só manda de novo as casas cujo conteúdo mudou.
     */
    private final SimpleContainer clientTool = new SimpleContainer(TOOL_SLOTS);

    protected ToolModificationMenu(@Nullable MenuType<?> type, int containerId, Player player, boolean client) {
        super(type, containerId);
        this.player = player;
        this.client = client;
    }

    /** A ferramenta no espaço da esquerda. */
    protected abstract ItemStack tool();

    /** O que a ferramenta guarda mudou e já foi gravado nela (servidor). */
    protected void toolSaved() {
    }

    /** As casas da ferramenta, escondidas até haver uma; vêm logo depois do espaço 0. */
    protected final void addToolSlots() {
        this.firstTool = this.slots.size();
        for (int i = 0; i < TOOL_SLOTS; i++) addSlot(new ToolSlot(this.emptyTool, i, null));
    }

    /** A primeira casa da ferramenta. */
    public final int firstTool() {
        return this.firstTool;
    }

    /** O que está no espaço da esquerda é uma ferramenta que se monta. */
    public boolean toolMode() {
        return !this.boundSpecs.isEmpty();
    }

    public int toolLayout() {
        return this.toolLayout;
    }

    /**
     * {@code rebindSlots}, só nas casas da ferramenta: refeitas no lugar quando a disposição muda e, no servidor, também
     * quando a ferramenta é outra (as casas do servidor guardam as pilhas da que estava). No cliente as casas são um
     * inventário solto que a sincronização enche.
     */
    protected final void rebindTool(ItemStack tool) {
        List<UpgradeableTool.Spec> specs = UpgradeableTool.slotsOf(tool);
        Item item = tool.isEmpty() ? null : tool.getItem();
        boolean sameLayout = item == this.boundItem && sameLayout(specs, this.boundSpecs);
        if (sameLayout && (this.client || tool == this.boundTool)) return;
        // outra ferramenta (ou nenhuma): o que o cliente tinha era da anterior
        if (this.client && item != this.boundItem) this.clientTool.clearContent();
        this.boundTool = tool;
        this.boundItem = item;
        this.boundSpecs = specs;
        this.toolLayout++;
        Container container = specs.isEmpty() ? this.emptyTool : this.client ? this.clientTool
                : new ToolContents.Backed(this::tool, this::toolContentsChanged);
        for (int i = 0; i < TOOL_SLOTS; i++) {
            boolean used = i < specs.size();
            ToolSlot slot = new ToolSlot(used ? container : this.emptyTool, i, used ? specs.get(i) : null);
            slot.index = this.firstTool + i;
            this.slots.set(this.firstTool + i, slot);
        }
    }

    private static boolean sameLayout(List<UpgradeableTool.Spec> a, List<UpgradeableTool.Spec> b) {
        if (a.size() != b.size()) return false;
        for (int i = 0; i < a.size(); i++) {
            UpgradeableTool.Spec x = a.get(i), y = b.get(i);
            if (x.x() != y.x() || x.y() != y.y() || !Objects.equals(x.upgradeType(), y.upgradeType())) return false;
        }
        return true;
    }

    /**
     * O que a ferramenta guarda mudou (servidor): refaz a soma das melhorias e guarda. Uma melhoria pode mudar as casas
     * (a aljava da serra põe as duas de reserva), e aí elas são refeitas.
     */
    private void toolContentsChanged() {
        ItemStack tool = tool();
        if (tool.getItem() instanceof UpgradeableTool upgradeable) upgradeable.recalculateUpgrades(tool, this.player.level());
        rebindTool(tool);
        toolSaved();
    }

    /**
     * Casa da ferramenta ({@code IESlot.WithPredicate} e {@code IESlot.Upgrades}). Sem disposição, fica escondida. A de
     * melhoria aceita só as do tipo da ferramenta, uma de cada, e se a soma ainda as comporta.
     */
    public final class ToolSlot extends Slot {
        private final @Nullable UpgradeableTool.Spec spec;

        ToolSlot(Container container, int slot, @Nullable UpgradeableTool.Spec spec) {
            super(container, slot, spec == null ? 0 : spec.x(), spec == null ? 0 : spec.y(), Slot.Section.CONTAINER);
            this.spec = spec;
        }

        public @Nullable UpgradeableTool.Spec spec() {
            return this.spec;
        }

        @Override
        public boolean isActive() {
            return this.spec != null;
        }

        @Override
        public boolean mayPickup(Player player) {
            return this.spec != null;
        }

        /** A casa de filtro guarda um só ({@code IESlot.WithPredicate}): o capacitor da mochila, a ponta da furadeira. */
        @Override
        public int getMaxStackSize() {
            return this.spec != null && this.spec.upgradeType() == null ? 1 : super.getMaxStackSize();
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            if (this.spec == null || stack.isEmpty()) return false;
            String type = this.spec.upgradeType();
            if (type == null) return this.spec.filter().test(stack);
            for (Slot other : ToolModificationMenu.this.slots) {
                if (other != this && other instanceof ToolSlot tool && tool.spec != null && tool.spec.upgradeType() != null
                        && ItemStack.isSameItem(other.getItem(), stack)) {
                    return false;
                }
            }
            ItemStack tool = tool();
            return stack.getItem() instanceof ToolUpgrade upgrade && upgrade.upgradeTypes(stack).contains(type)
                    && upgrade.canApplyUpgrades(UpgradeableTool.upgrades(tool), stack);
        }
    }
}
