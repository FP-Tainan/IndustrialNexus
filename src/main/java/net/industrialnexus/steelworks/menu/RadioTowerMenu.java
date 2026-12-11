package net.industrialnexus.steelworks.menu;

import java.util.List;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.industrialnexus.steelworks.block.entity.RadioTowerBlockEntity;
import net.industrialnexus.steelworks.network.RadioTowerNearbyPayload;
import net.industrialnexus.steelworks.registry.SWMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Tela da torre de rádio ({@code RadioTowerMenu} do IE): sem casas; a energia, a frequência, as 16 salvas e o alcance
 * vão pelos dados da tela, e as torres que ela ouve pelo {@link RadioTowerNearbyPayload}. A régua e os botões de salvar
 * voltam como botões do menu ({@link RadioTowerBlockEntity#menuButton}). Vale enquanto o jogador estiver a 8 blocos da
 * casa em que clicou, como no IE — o mestre fica 8 blocos acima do chão.
 */
public class RadioTowerMenu extends SWMenu {
    private final ContainerData data;
    private final @Nullable RadioTowerBlockEntity tower;
    private final @Nullable ServerPlayer player;
    private final BlockPos clicked;
    private List<Vec3> nearby = List.of();

    /** Cliente: dados vazios, preenchidos pela sincronização. */
    public RadioTowerMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory, new SimpleContainerData(RadioTowerBlockEntity.DATA_COUNT), pos, null);
    }

    public RadioTowerMenu(int containerId, Inventory inventory, RadioTowerBlockEntity tower) {
        this(containerId, inventory, tower.data(), tower.getBlockPos(), tower);
    }

    private RadioTowerMenu(int containerId, Inventory inventory, ContainerData data, BlockPos pos, @Nullable RadioTowerBlockEntity tower) {
        super(SWMenus.RADIO_TOWER.get(), containerId, pos);
        this.data = data;
        this.tower = tower;
        this.player = tower != null && inventory.player instanceof ServerPlayer server ? server : null;
        this.clicked = tower != null ? tower.clickedPos() : pos;
        addDataSlots(data);
    }

    public int energy() {
        return this.data.get(RadioTowerBlockEntity.DATA_ENERGY) & 0xFFFF;
    }

    public int frequency() {
        return this.data.get(RadioTowerBlockEntity.DATA_FREQUENCY);
    }

    /** Cliente: a régua muda o número na hora, antes de o servidor confirmar. */
    public void setFrequency(int frequency) {
        this.data.set(RadioTowerBlockEntity.DATA_FREQUENCY, frequency);
    }

    public int saved(int color) {
        return this.data.get(RadioTowerBlockEntity.DATA_SAVED + color);
    }

    public void setSaved(int color, int frequency) {
        this.data.set(RadioTowerBlockEntity.DATA_SAVED + color, frequency);
    }

    public int range() {
        return this.data.get(RadioTowerBlockEntity.DATA_RANGE);
    }

    public List<Vec3> nearby() {
        return this.nearby;
    }

    /** Cliente: a lista nova que o servidor mandou. */
    public void setNearby(List<Vec3> nearby) {
        this.nearby = nearby;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        return this.tower != null && this.tower.menuButton(id);
    }

    /** No servidor, a cada tique, a lista de torres vai à tela quando muda. */
    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (this.tower == null || this.player == null) return;
        List<Vec3> now = this.tower.nearbyForScreen();
        if (now.equals(this.nearby)) return;
        this.nearby = now;
        if (ServerPlayNetworking.canSend(this.player, RadioTowerNearbyPayload.TYPE)) {
            ServerPlayNetworking.send(this.player, new RadioTowerNearbyPayload(this.containerId, now));
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return player.level().getBlockEntity(pos()) instanceof RadioTowerBlockEntity
                && player.distanceToSqr(this.clicked.getX() + 0.5, this.clicked.getY() + 0.5, this.clicked.getZ() + 0.5) <= 64.0;
    }
}
