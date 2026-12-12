package net.industrialnexus.steelworks.block.entity;

import net.fabricmc.fabric.api.entity.FakePlayer;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.item.BulletItem;
import net.industrialnexus.steelworks.item.RevolverItem;
import net.industrialnexus.steelworks.item.bullet.Bullet;
import net.industrialnexus.steelworks.menu.TurretMenu;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A torreta de balas ({@code TurretGunBlockEntity} do IE): alcance 16, 5 tiques de carga e 5 de recuo, 32 Flux por
 * tiro. Atira o cartucho da casa de cima (só os que a torreta aceita), guarda a cápsula na de baixo ou a joga fora
 * ao lado do canhão. Pela base, por baixo e por trás, entram cartuchos e saem cápsulas.
 */
public class TurretGunBlockEntity extends TurretBlockEntity implements WorldlyContainer {
    public static final int SLOT_AMMO = 0, SLOT_CASINGS = 1;
    /** {@code turret_gun_consumption}. */
    public static final long SHOT_ENERGY = Voltages.energy(32);
    /** O bloco que diz ao cliente que o ferrolho correu ({@code sendRenderPacket}). */
    private static final int EVENT_CYCLE = 1;
    private static final int[] SLOTS = {SLOT_AMMO, SLOT_CASINGS};
    private static final int[] NONE = {};

    private final NonNullList<ItemStack> inventory = NonNullList.withSize(2, ItemStack.EMPTY);
    private boolean expelCasings;
    /** Só no cliente: os quadros que faltam da corrida do ferrolho. */
    public int cycleRender;

    public TurretGunBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.TURRET_GUN.get(), pos, state);
    }

    @Override
    protected double range() {
        return 16.0;
    }

    @Override
    protected boolean canActivate() {
        return this.stored >= SHOT_ENERGY && !this.inventory.get(SLOT_AMMO).isEmpty();
    }

    @Override
    protected int chargeupTicks() {
        return 5;
    }

    @Override
    protected int activeTicks() {
        return 5;
    }

    @Override
    protected boolean loopActivation() {
        return false;
    }

    @Override
    protected boolean extraOption() {
        return this.expelCasings;
    }

    @Override
    public void setExtraOption(boolean value) {
        this.expelCasings = value;
        setChanged();
    }

    /**
     * {@code activate}: com energia e um cartucho que a torreta aceita, e lugar para a cápsula (ou ejetando), tira um
     * tiro na direção do alvo — o chumbinho espalha os dez com um desvio gaussiano de 0,1 —, guarda ou joga a cápsula
     * e toca o som do cartucho (o do revólver, se não tiver).
     */
    @Override
    protected void activate(ServerLevel level) {
        ItemStack bullets = this.inventory.get(SLOT_AMMO);
        if (!(bullets.getItem() instanceof BulletItem item) || this.stored < SHOT_ENERGY || this.target == null) return;
        Bullet bullet = item.type();
        if (!bullet.validForTurret()) return;
        ItemStack casing = bullet.casing(bullets);
        ItemStack kept = this.inventory.get(SLOT_CASINGS);
        if (!this.expelCasings && !casing.isEmpty() && !kept.isEmpty()
                && !(ItemStack.isSameItem(casing, kept) && kept.getCount() + casing.getCount() <= kept.getMaxStackSize())) {
            return;
        }
        this.stored -= SHOT_ENERGY;
        level.blockEvent(this.worldPosition, getBlockState().getBlock(), EVENT_CYCLE, 0);
        Vec3 direction = gunToTarget(this.target).normalize();
        int count = bullet.projectileCount(null);
        if (count == 1) {
            level.addFreshEntity(bulletEntity(level, item, direction, bullets));
        } else {
            for (int i = 0; i < count; i++) {
                Vec3 spread = direction.add(level.getRandom().nextGaussian() * 0.1, level.getRandom().nextGaussian() * 0.1,
                        level.getRandom().nextGaussian() * 0.1);
                level.addFreshEntity(bulletEntity(level, item, spread, bullets));
            }
        }
        bullets.shrink(1);
        if (bullets.isEmpty()) this.inventory.set(SLOT_AMMO, ItemStack.EMPTY);
        if (!casing.isEmpty()) {
            if (this.expelCasings) {
                // a partícula de redstone do IE sai pelo addParticle do servidor, que não manda nada: não aparece lá também
                double x = this.worldPosition.getX() + 0.5, y = this.worldPosition.getY() + 1.375, z = this.worldPosition.getZ() + 0.5;
                Vec3 side = direction.yRot(-1.57F);
                ItemEntity dropped = new ItemEntity(level, x + side.x, y + side.y, z + side.z, casing.copy());
                dropped.setDeltaMovement(0.0, -0.01, 0.0);
                level.addFreshEntity(dropped);
            } else if (this.inventory.get(SLOT_CASINGS).isEmpty()) {
                this.inventory.set(SLOT_CASINGS, casing.copy());
            } else {
                this.inventory.get(SLOT_CASINGS).grow(casing.getCount());
            }
        }
        SoundEvent sound = bullet.sound();
        level.playSound(null, this.worldPosition, sound != null ? sound : RevolverItem.FIRE, SoundSource.BLOCKS, 1.0F, 1.0F);
        setChanged();
    }

    /** {@code getBulletEntity}: o tiro sai do canhão sem atirador, e o jogador de mentira vira o dono (o dano é o da torreta). */
    private Entity bulletEntity(ServerLevel level, BulletItem item, Vec3 direction, ItemStack bullets) {
        Entity shot = item.createBullet(level, null, gunPosition(), direction, bullets, false);
        if (shot instanceof Projectile projectile) projectile.setOwner(FakePlayer.get(level));
        return shot;
    }

    /** {@code receiveMessageFromServer}: no cliente, o ferrolho corre por 5 quadros. */
    @Override
    public boolean triggerEvent(int id, int param) {
        if (id != EVENT_CYCLE) return super.triggerEvent(id, param);
        if (this.level != null && this.level.isClientSide()) this.cycleRender = 5;
        return true;
    }

    @Override
    public void clientTick(Level level) {
        super.clientTick(level);
        if (this.cycleRender > 0) this.cycleRender--;
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new TurretMenu.Gun(containerId, inventory, this);
    }

    // ── o inventário: cartuchos em cima, cápsulas embaixo ───────────────────────────────

    @Override
    public int getContainerSize() {
        return this.inventory.size();
    }

    @Override
    public boolean isEmpty() {
        return this.inventory.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot) {
        return this.inventory.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        ItemStack removed = ContainerHelper.removeItem(this.inventory, slot, count);
        if (!removed.isEmpty()) setChanged();
        return removed;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(this.inventory, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        this.inventory.set(slot, stack);
        setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return !isRemoved() && player.level().getBlockEntity(this.worldPosition) == this
                && player.distanceToSqr(this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.5, this.worldPosition.getZ() + 0.5) <= 64.0;
    }

    @Override
    public void clearContent() {
        this.inventory.clear();
    }

    /** {@code isStackValid}: em cima, qualquer cartucho (a torreta só confere se aceita na tela e na hora de atirar). */
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot != SLOT_AMMO || stack.getItem() instanceof BulletItem;
    }

    /** {@code registerCapabilities}: por baixo e por trás da base. */
    @Override
    public int[] getSlotsForFace(Direction side) {
        return side == Direction.DOWN || side == facing().getOpposite() ? SLOTS : NONE;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return slot == SLOT_AMMO && canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == SLOT_CASINGS;
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putBoolean("expelCasings", this.expelCasings);
        ContainerHelper.saveAllItems(out, this.inventory);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        this.expelCasings = in.getBooleanOr("expelCasings", false);
        this.inventory.clear();
        ContainerHelper.loadAllItems(in, this.inventory);
    }
}
