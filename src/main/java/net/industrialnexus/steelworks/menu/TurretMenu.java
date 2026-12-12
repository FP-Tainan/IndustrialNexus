package net.industrialnexus.steelworks.menu;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.industrialnexus.steelworks.block.entity.TurretBlockEntity;
import net.industrialnexus.steelworks.block.entity.TurretChemBlockEntity;
import net.industrialnexus.steelworks.block.entity.TurretGunBlockEntity;
import net.industrialnexus.steelworks.item.BulletItem;
import net.industrialnexus.steelworks.network.TurretTargetsPayload;
import net.industrialnexus.steelworks.registry.SWMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * As telas das torretas ({@code TurretMenu} do IE): a energia e as opções vão pelos dados da tela, a lista de nomes
 * pelo {@link TurretTargetsPayload} sempre que muda; o que a tela pede volta por {@link #receive}. Toda mudança faz a
 * torreta procurar alvo de novo ({@code resetTarget}).
 */
public abstract class TurretMenu extends SWMenu {
    public static final int MAX_NAME = 30;
    protected final ContainerData data;
    protected final @Nullable TurretBlockEntity turret;
    private final @Nullable ServerPlayer player;
    private List<String> targets = List.of();

    protected TurretMenu(MenuType<?> type, int containerId, Inventory inventory, BlockPos pos, ContainerData data,
                         @Nullable TurretBlockEntity turret) {
        super(type, containerId, pos);
        this.data = data;
        this.turret = turret;
        this.player = turret != null && inventory.player instanceof ServerPlayer server ? server : null;
        addDataSlots(data);
    }

    public int energy() {
        return this.data.get(TurretBlockEntity.DATA_ENERGY) & 0xFFFF;
    }

    public boolean whitelist() {
        return this.data.get(TurretBlockEntity.DATA_WHITELIST) != 0;
    }

    public boolean attackAnimals() {
        return this.data.get(TurretBlockEntity.DATA_ANIMALS) != 0;
    }

    public boolean attackPlayers() {
        return this.data.get(TurretBlockEntity.DATA_PLAYERS) != 0;
    }

    public boolean attackNeutrals() {
        return this.data.get(TurretBlockEntity.DATA_NEUTRALS) != 0;
    }

    /** A opção própria: ejetar as cápsulas (balas) ou acender o fluido (lança-químicos). */
    public boolean extraOption() {
        return this.data.get(TurretBlockEntity.DATA_EXTRA) != 0;
    }

    public List<String> targets() {
        return this.targets;
    }

    /** Cliente: a lista nova que o servidor mandou. */
    public void setTargets(List<String> targets) {
        this.targets = List.copyOf(targets);
    }

    /**
     * {@code receiveMessageFromScreen}: {@code add} põe o nome (o IE 12.4.2 tentava pôr na lista imutável e dava erro;
     * aqui entra), {@code remove} tira pelo número da linha, e as caixas trocam a opção.
     */
    public void receive(String key, int value, String name) {
        if (this.turret == null) return;
        TurretBlockEntity.Config config = this.turret.config();
        switch (key) {
            case "add" -> this.turret.setConfig(config.addToList(name.length() > MAX_NAME ? name.substring(0, MAX_NAME) : name));
            case "remove" -> this.turret.setConfig(config.removeFromList(value));
            case "whitelist" -> this.turret.setConfig(config.withWhitelist(value != 0));
            case "attackAnimals" -> this.turret.setConfig(config.withAttackAnimals(value != 0));
            case "attackPlayers" -> this.turret.setConfig(config.withAttackPlayers(value != 0));
            case "attackNeutrals" -> this.turret.setConfig(config.withAttackNeutrals(value != 0));
            case "extra" -> this.turret.setExtraOption(value != 0);
            default -> {
                return;
            }
        }
        this.turret.resetTarget();
    }

    /** No servidor, a cada tique, a lista vai à tela quando muda. */
    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (this.turret == null || this.player == null) return;
        List<String> now = this.turret.config().targetList();
        if (now.equals(this.targets)) return;
        this.targets = now;
        if (ServerPlayNetworking.canSend(this.player, TurretTargetsPayload.TYPE)) {
            ServerPlayNetworking.send(this.player, new TurretTargetsPayload(this.containerId, now));
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return player.level().getBlockEntity(pos()) instanceof TurretBlockEntity turret && !turret.isRemoved()
                && player.distanceToSqr(pos().getX() + 0.5, pos().getY() + 0.5, pos().getZ() + 0.5) <= 64.0;
    }

    /**
     * {@code GunTurretMenu}: a casa dos cartuchos em (134, 13), só os que a torreta aceita, e a das cápsulas em (134, 49),
     * só de saída. No IE as casas vinham depois do inventário e o clique com Shift as confundia com as duas primeiras
     * do inventário; aqui vêm antes, como nas outras telas.
     */
    public static class Gun extends TurretMenu {
        /** Cliente. */
        public Gun(int containerId, Inventory inventory, BlockPos pos) {
            this(containerId, inventory, pos, new SimpleContainer(2), new SimpleContainerData(TurretBlockEntity.DATA_COUNT), null);
        }

        /** Servidor. */
        public Gun(int containerId, Inventory inventory, TurretGunBlockEntity turret) {
            this(containerId, inventory, turret.getBlockPos(), turret, turret.data(), turret);
        }

        private Gun(int containerId, Inventory inventory, BlockPos pos, Container container, ContainerData data, @Nullable TurretBlockEntity turret) {
            super(SWMenus.TURRET_GUN.get(), containerId, inventory, pos, data, turret);
            addSlot(new Slot(container, TurretGunBlockEntity.SLOT_AMMO, 134, 13, Slot.Section.CONTAINER) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.getItem() instanceof BulletItem bullet && bullet.type().validForTurret();
                }
            });
            addSlot(new Slot(container, TurretGunBlockEntity.SLOT_CASINGS, 134, 49, Slot.Section.CONTAINER) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }
            });
            addPlayerInventory(inventory, 8, 109);
        }
    }

    /** {@code ChemTurretMenu}: sem casas; o tanque vai pelos dados (o id do fluido e a quantidade em CL), e a chama piloto é a opção extra. */
    public static class Chem extends TurretMenu {
        private final ContainerData tank;

        /** Cliente. */
        public Chem(int containerId, Inventory inventory, BlockPos pos) {
            this(containerId, inventory, pos, new SimpleContainerData(TurretBlockEntity.DATA_COUNT), new SimpleContainerData(2), null);
        }

        /** Servidor. */
        public Chem(int containerId, Inventory inventory, TurretChemBlockEntity turret) {
            this(containerId, inventory, turret.getBlockPos(), turret.data(), turret.fluidData(), turret);
        }

        private Chem(int containerId, Inventory inventory, BlockPos pos, ContainerData data, ContainerData tank, @Nullable TurretBlockEntity turret) {
            super(SWMenus.TURRET_CHEM.get(), containerId, inventory, pos, data, turret);
            this.tank = tank;
            addDataSlots(tank);
            addPlayerInventory(inventory, 8, 109);
        }

        /** O id do fluido do tanque, ou -1 vazio. */
        public int fluid() {
            return this.tank.get(0);
        }

        /** Em CL. */
        public int amount() {
            return this.tank.get(1);
        }
    }
}
