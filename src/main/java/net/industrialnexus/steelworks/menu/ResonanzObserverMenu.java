package net.industrialnexus.steelworks.menu;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.industrialnexus.steelworks.block.entity.ResonanzObserverBlockEntity;
import net.industrialnexus.steelworks.network.ResonanzNearbyPayload;
import net.industrialnexus.steelworks.registry.SWMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Tela do observador ressonante ({@code ChunkLoaderMenu} do IE): a casa do papel, o inventário mais abaixo (a tela tem
 * 241 de altura), a energia, o tempo que resta da folha e a lista do que ele mantém andando.
 */
public class ResonanzObserverMenu extends SWMenu {
    private final ContainerData data;
    private final @Nullable ResonanzObserverBlockEntity observer;
    private final @Nullable ServerPlayer player;
    private List<ResonanzObserverBlockEntity.Nearby> nearby = List.of();

    /** Cliente: dados vazios, preenchidos pela sincronização; a lista chega pelo {@link ResonanzNearbyPayload}. */
    public ResonanzObserverMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory, new SimpleContainer(1), new SimpleContainerData(ResonanzObserverBlockEntity.DATA_COUNT), pos, null);
    }

    public ResonanzObserverMenu(int containerId, Inventory inventory, ResonanzObserverBlockEntity observer) {
        this(containerId, inventory, observer.inventory(), observer.data(), observer.getBlockPos(), observer);
    }

    private ResonanzObserverMenu(int containerId, Inventory inventory, Container machine, ContainerData data, BlockPos pos,
                                 @Nullable ResonanzObserverBlockEntity observer) {
        super(SWMenus.RESONANZ_OBSERVER.get(), containerId, pos);
        this.data = data;
        this.observer = observer;
        this.player = observer != null && inventory.player instanceof ServerPlayer server ? server : null;
        addMachineSlot(machine, 0, 124, 94, stack -> stack.is(ResonanzObserverBlockEntity.PAPER));
        addPlayerInventory(inventory, 8, 160);
        addDataSlots(data);
    }

    public int energy() {
        return this.data.get(ResonanzObserverBlockEntity.DATA_ENERGY);
    }

    public int refreshTimer() {
        return this.data.get(ResonanzObserverBlockEntity.DATA_REFRESH);
    }

    public List<ResonanzObserverBlockEntity.Nearby> nearby() {
        return this.nearby;
    }

    /** Cliente: a lista nova que o servidor mandou. */
    public void setNearby(List<ResonanzObserverBlockEntity.Nearby> nearby) {
        this.nearby = nearby;
    }

    /** No servidor, a cada tique, a lista vai à tela quando muda. */
    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (this.observer == null || this.player == null) return;
        List<ResonanzObserverBlockEntity.Nearby> now = this.observer.nearby();
        if (now.equals(this.nearby)) return;
        this.nearby = now;
        if (ServerPlayNetworking.canSend(this.player, ResonanzNearbyPayload.TYPE)) {
            ServerPlayNetworking.send(this.player, new ResonanzNearbyPayload(this.containerId, now));
        }
    }
}
