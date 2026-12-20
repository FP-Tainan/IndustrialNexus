package net.industrialnexus.storage.menu;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.industrialnexus.storage.craft.CraftPattern;
import net.industrialnexus.storage.craft.CraftPlanner;
import net.industrialnexus.storage.disk.DiskContents;
import net.industrialnexus.storage.disk.FluidContents;
import net.industrialnexus.storage.network.NetworkFluidStorage;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.network.chat.Component;
import net.industrialnexus.storage.network.StorageNetwork;
import net.industrialnexus.storage.network.StorageNetworks;
import net.industrialnexus.storage.block.StorageTerminalBlock;
import net.industrialnexus.storage.registry.ASMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Menu do terminal de armazenamento. Os itens da rede não são espaços de verdade: o servidor manda a lista inteira
 * ({@link TerminalContentsPayload}) quando ela muda, e cada clique na grade volta como {@link TerminalActionPayload}.
 * Só o inventário do jogador é feito de espaços; shift + clique neles guarda na rede.
 */
public class TerminalMenu extends AbstractContainerMenu {
    public static final int COLUMNS = 9;
    public static final int ROWS = 6;
    public static final int PLAYER_SLOTS = 36;
    public static final int GRID_X = 8;
    public static final int GRID_Y = 18;
    public static final int WIDTH = 195;
    public static final int INVENTORY_Y = 140;

    protected final Player player;
    protected final BlockPos pos;
    private final int rows;
    private final int inventoryY;
    /** Servidor: o que foi mandado por último, para só mandar de novo quando mudar. */
    private @Nullable Map<ItemVariant, Long> sent;
    private List<ItemVariant> sentCraftable = List.of();
    private Map<FluidVariant, Long> sentFluids = Map.of();
    private boolean sentOnline;
    /** Cliente: o que o servidor mandou. */
    private List<DiskContents.Entry> entries = List.of();
    private List<ItemVariant> craftable = List.of();
    private List<FluidContents.Entry> fluids = List.of();
    private boolean online;
    private int revision;
    private Component notice = Component.empty();
    private long noticeTime;

    public TerminalMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(ASMenus.TERMINAL.get(), containerId, inventory, pos, ROWS, INVENTORY_Y);
        addViewSlots();
    }

    public static final int VIEW_X = WIDTH + 5;
    public static final int VIEW_Y = 8;
    /** As casas de Disco de Visão do terminal (nulo nos terminais sem bloco: o sem fio e o disco portátil). */
    private net.minecraft.world.@Nullable Container views;

    /**
     * Põe as casas de Disco de Visão, se o terminal é um bloco. Fica por último na lista de casas, por isso quem
     * estende o menu chama isto no fim do próprio construtor.
     */
    protected void addViewSlots() {
        net.industrialnexus.storage.block.entity.TerminalBlockEntity terminal = net.industrialnexus.storage.block.entity.CableFacadesBlockEntity.find(
                this.player.level(), this.pos, net.industrialnexus.storage.block.entity.TerminalBlockEntity.class);
        if (terminal == null) return;
        this.views = terminal.views();
        for (int i = 0; i < this.views.getContainerSize(); i++) {
            addSlot(new Slot(this.views, i, VIEW_X, VIEW_Y + i * 18, Slot.Section.CONTAINER) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.getItem() instanceof net.industrialnexus.storage.item.ViewDiskItem;
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }
    }

    /** Quantas casas de Disco de Visão esta tela tem. */
    public int viewSlots() {
        return this.views == null ? 0 : this.views.getContainerSize();
    }

    /** O que a grade mostra: tudo, ou só os itens das amostras dos Discos de Visão que estiverem no painel. */
    public Map<ItemVariant, Long> visible(Map<ItemVariant, Long> contents) {
        if (this.views == null) return contents;
        java.util.Set<net.minecraft.world.item.Item> wanted = new java.util.HashSet<>();
        for (int slot = 0; slot < this.views.getContainerSize(); slot++) {
            for (ItemVariant sample : net.industrialnexus.storage.item.ViewDiskItem.samples(this.views.getItem(slot))) wanted.add(sample.getItem());
        }
        if (wanted.isEmpty()) return contents;
        Map<ItemVariant, Long> shown = new java.util.LinkedHashMap<>();
        contents.forEach((variant, amount) -> { if (wanted.contains(variant.getItem())) shown.put(variant, amount); });
        return shown;
    }

    /** Para terminais com outra arrumação: quantas linhas a grade da rede tem e onde começa o inventário do jogador. */
    protected TerminalMenu(MenuType<?> type, int containerId, Inventory inventory, BlockPos pos, int rows, int inventoryY) {
        super(type, containerId);
        this.player = inventory.player;
        this.pos = pos;
        this.rows = rows;
        this.inventoryY = inventoryY;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, inventoryY + row * 18, Slot.Section.INVENTORY));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, inventoryY + 58, Slot.Section.HOTBAR));
        }
    }

    /** Linhas da grade da rede nesta tela. */
    public int rows() {
        return this.rows;
    }

    /** Altura, na tela, da primeira linha do inventário do jogador. */
    public int inventoryY() {
        return this.inventoryY;
    }

    /** Servidor: a fila mandada por último. Cliente: a fila recebida. */
    private List<DiskContents.Entry> queue = List.of();

    public void receiveQueue(List<DiskContents.Entry> queue) {
        this.queue = queue;
    }

    /** A fila de fabricação da rede, resumida por item. */
    public List<DiskContents.Entry> queue() {
        return this.queue;
    }

    // ── cliente ───────────────────────────────────────────────────────────
    public void receive(TerminalContentsPayload payload) {
        this.entries = payload.entries();
        this.craftable = payload.craftable();
        this.fluids = payload.fluids();
        this.online = payload.online();
        this.revision++;
    }

    public List<DiskContents.Entry> entries() {
        return this.entries;
    }

    /** Os fluidos da rede, em gotas. */
    public List<FluidContents.Entry> fluids() {
        return this.fluids;
    }

    /** O que os montadores da rede sabem fabricar. */
    public List<ItemVariant> craftable() {
        return this.craftable;
    }

    public void receiveNotice(Component notice) {
        this.notice = notice;
        this.noticeTime = this.player.level().getGameTime();
    }

    /** O último aviso do servidor, enquanto ainda é novo (5 segundos); depois, vazio. */
    public Component notice() {
        return this.player.level().getGameTime() - this.noticeTime < 100 ? this.notice : Component.empty();
    }

    public boolean online() {
        return this.online;
    }

    /** Sobe a cada lista recebida, para a tela saber quando refazer a ordem e a busca. */
    public int revision() {
        return this.revision;
    }

    // ── servidor ──────────────────────────────────────────────────────────
    protected @Nullable StorageNetwork network() {
        return StorageNetworks.find(this.player.level(), this.pos);
    }

    // De onde vêm e para onde vão os itens da grade. Por padrão é a rede; o disco portátil troca por ele mesmo.
    protected boolean sourceOnline() {
        StorageNetwork network = network();
        return network != null && network.online();
    }

    protected Map<ItemVariant, Long> sourceContents() {
        return network().contents();
    }

    protected long sourceInsert(ItemVariant variant, long amount, boolean simulate) {
        return network().insert(variant, amount, simulate);
    }

    protected long sourceExtract(ItemVariant variant, long amount, boolean simulate) {
        return network().extract(variant, amount, simulate);
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (!(this.player instanceof ServerPlayer serverPlayer)) return;
        StorageNetwork network = network();
        List<DiskContents.Entry> nowQueue = new ArrayList<>();
        if (network != null && network.controller() != null) {
            network.controller().queueSummary().forEach((variant, amount) -> nowQueue.add(new DiskContents.Entry(variant, amount)));
        }
        if (!nowQueue.equals(this.queue) && ServerPlayNetworking.canSend(serverPlayer, TerminalQueuePayload.TYPE)) {
            this.queue = nowQueue;
            ServerPlayNetworking.send(serverPlayer, new TerminalQueuePayload(this.containerId, nowQueue));
        }
        boolean nowOnline = sourceOnline();
        Map<ItemVariant, Long> contents = nowOnline ? Map.copyOf(visible(sourceContents())) : Map.of();
        Map<FluidVariant, Long> nowFluids = nowOnline && network != null ? network.fluidContents() : Map.of();
        List<ItemVariant> nowCraftable = new ArrayList<>();
        if (nowOnline && network != null) {
            for (CraftPattern pattern : network.patterns()) {
                if (!nowCraftable.contains(pattern.output().variant())) nowCraftable.add(pattern.output().variant());
            }
        }
        if (this.sent != null && nowOnline == this.sentOnline && contents.equals(this.sent) && nowCraftable.equals(this.sentCraftable)
                && nowFluids.equals(this.sentFluids)) return;
        this.sentFluids = nowFluids;
        this.sent = contents;
        this.sentCraftable = nowCraftable;
        this.sentOnline = nowOnline;
        List<FluidContents.Entry> fluidList = new ArrayList<>(nowFluids.size());
        nowFluids.forEach((variant, amount) -> fluidList.add(new FluidContents.Entry(variant, amount)));
        List<DiskContents.Entry> list = new ArrayList<>(contents.size());
        contents.forEach((variant, amount) -> list.add(new DiskContents.Entry(variant, amount)));
        ServerPlayNetworking.send(serverPlayer, new TerminalContentsPayload(this.containerId, nowOnline, list, nowCraftable, fluidList));
    }

    /** Um clique na grade (ver as ações em {@link TerminalActionPayload}). */
    public void click(ServerPlayer clicker, int action, ItemVariant variant) {
        StorageNetwork network = network();
        if (action == TerminalActionPayload.CANCEL_QUEUE) {
            if (network != null && network.controller() != null) network.controller().cancelQueue();
            return;
        }
        if (!sourceOnline()) return;
        ItemStack carried = getCarried();
        if (action == TerminalActionPayload.CRAFT_ONE || action == TerminalActionPayload.CRAFT_STACK) {
            if (network != null && !variant.isBlank()) requestCraft(clicker, network, variant,
                    action == TerminalActionPayload.CRAFT_ONE ? 1 : variant.toStack().getMaxStackSize());
            return;
        }
        if (action == TerminalActionPayload.SHIFT) {
            if (variant.isBlank()) return;
            int limit = variant.toStack().getMaxStackSize();
            long available = sourceExtract(variant, limit, true);
            if (available <= 0) return;
            ItemStack moving = variant.toStack((int) available);
            clicker.getInventory().add(moving);
            long moved = available - moving.getCount();
            if (moved > 0) sourceExtract(variant, moved, false);
            return;
        }
        if (!carried.isEmpty()) {
            // botão direito com um balde cheio (ou outro recipiente): despeja o fluido na rede, se houver disco de fluidos
            if (action == TerminalActionPayload.RIGHT && moveFluid(clicker, null)) return;
            long wanted = action == TerminalActionPayload.RIGHT ? 1 : carried.getCount();
            long stored = sourceInsert(ItemVariant.of(carried), wanted, false);
            if (stored <= 0) return;
            carried.shrink((int) stored);
            setCarried(carried.isEmpty() ? ItemStack.EMPTY : carried);
            return;
        }
        if (variant.isBlank()) return;
        int limit = variant.toStack().getMaxStackSize();
        long available = sourceExtract(variant, limit, true);
        long wanted = action == TerminalActionPayload.RIGHT ? (available + 1) / 2 : available;
        long taken = sourceExtract(variant, wanted, false);
        if (taken > 0) setCarried(variant.toStack((int) taken));
    }

    /** Um clique num fluido da grade: enche com ele o recipiente que está no cursor (um balde vazio, por exemplo). */
    public void clickFluid(ServerPlayer clicker, FluidVariant fluid) {
        if (!fluid.isBlank()) moveFluid(clicker, fluid);
    }

    /**
     * Move fluido entre o recipiente do cursor e a rede: com {@code fill} nulo, despeja o recipiente na rede; com um
     * fluido, enche o recipiente com ele. Devolve se algo se moveu.
     */
    private boolean moveFluid(ServerPlayer mover, @Nullable FluidVariant fill) {
        StorageNetwork network = network();
        if (network == null || !network.online() || network.fluidDisks().isEmpty()) return false;
        Storage<FluidVariant> held = ContainerItemContext.ofPlayerCursor(mover, this).find(FluidStorage.ITEM);
        if (held == null) return false;
        NetworkFluidStorage stored = new NetworkFluidStorage(mover.level(), this.pos);
        try (Transaction transaction = Transaction.openOuter()) {
            long moved = fill == null
                    ? StorageUtil.move(held, stored, variant -> true, Long.MAX_VALUE, transaction)
                    : StorageUtil.move(stored, held, fill::equals, Long.MAX_VALUE, transaction);
            if (moved <= 0) return false;
            transaction.commit();
            return true;
        }
    }

    /** Pede uma fabricação à rede e avisa o jogador do que deu. */
    private void requestCraft(ServerPlayer requester, StorageNetwork network, ItemVariant variant, long amount) {
        CraftPlanner.Plan plan = network.requestCraft(variant, amount);
        Component notice = plan.ok()
                ? Component.translatable("gui.industrialnexus.terminal.craft_queued", plan.steps().size())
                : Component.translatable("gui.industrialnexus.terminal.craft_missing",
                        (plan.missing() == null ? variant : plan.missing()).toStack().getHoverName());
        if (ServerPlayNetworking.canSend(requester, TerminalNoticePayload.TYPE)) {
            ServerPlayNetworking.send(requester, new TerminalNoticePayload(this.containerId, notice));
        }
    }

    /** Shift + clique num espaço do jogador: guarda na rede o que couber. */
    @Override
    public ItemStack quickMoveStack(Player mover, int index) {
        if (mover.level().isClientSide()) return ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        if (slot.container == this.views) {
            // um disco de visão volta para o inventário, não vai para a rede
            moveItemStackTo(slot.getItem(), 0, PLAYER_SLOTS, false);
            return ItemStack.EMPTY;
        }
        if (!sourceOnline()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        long stored = sourceInsert(ItemVariant.of(stack), stack.getCount(), false);
        if (stored > 0) {
            stack.shrink((int) stored);
            if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
            else slot.setChanged();
        }
        // vazio para o jogo não repetir o movimento: o que não coube fica onde está
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player viewer) {
        return (viewer.level().getBlockState(this.pos).getBlock() instanceof StorageTerminalBlock
                || net.industrialnexus.storage.block.entity.CableFacadesBlockEntity.find(viewer.level(), this.pos, net.industrialnexus.storage.block.entity.TerminalBlockEntity.class) != null)
                && viewer.distanceToSqr(this.pos.getX() + 0.5, this.pos.getY() + 0.5, this.pos.getZ() + 0.5) <= 64.0;
    }
}
