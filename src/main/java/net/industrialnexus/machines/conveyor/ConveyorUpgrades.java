package net.industrialnexus.machines.conveyor;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.machines.machine.MachineTank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Os sete upgrades de esteira do Industrial Foregoing. */
public final class ConveyorUpgrades {
    /** Placa do meio da esteira, onde agem os upgrades de centro. */
    private static final AABB CENTER = new AABB(0.1875, 0.0625, 0.1875, 0.8125, 0.075, 0.8125);
    public static final int BUTTON_FIRST = 101;
    public static final int BUTTON_SECOND = 102;
    public static final int BUTTON_THIRD = 103;
    public static final int BUTTON_FOURTH = 104;

    private ConveyorUpgrades() {}

    private static AABB centerBox(BlockPos pos) {
        return CENTER.move(pos).inflate(0.01);
    }

    /** Põe o item no armazenamento; devolve o que sobrou (ou vazio). */
    private static ItemStack insert(Storage<ItemVariant> storage, ItemStack stack) {
        try (Transaction transaction = Transaction.openOuter()) {
            long inserted = storage.insert(ItemVariant.of(stack), stack.getCount(), transaction);
            if (inserted <= 0) return stack;
            transaction.commit();
            return stack.copyWithCount(stack.getCount() - (int) inserted);
        }
    }

    // ── extração ──────────────────────────────────────────────────────────
    /** Tira 4 itens a cada segundo (meio segundo com pó luminoso) do inventário ao lado e põe na esteira; puxa fluido também. */
    public static final class Extraction extends ConveyorUpgrade {
        public static final int MAX_LOOSE_ITEMS = 20;
        private final List<ItemEntity> spawned = new ArrayList<>();

        public Extraction(ConveyorBlockEntity conveyor, Direction side) {
            super(ConveyorUpgradeType.EXTRACTION, conveyor, side);
        }

        public boolean fast() {
            return this.values[0] != 0;
        }

        @Override
        public void tick(Level level) {
            if (!(level instanceof ServerLevel)) return;
            this.spawned.removeIf(item -> !item.isAlive() || item.getItem().isEmpty());
            if (this.spawned.size() >= MAX_LOOSE_ITEMS) return;
            BlockPos pos = pos();
            BlockPos target = pos.relative(this.side);
            if (level.getGameTime() % (fast() ? 10 : 20) == 0) {
                Storage<ItemVariant> storage = ItemStorage.SIDED.find(level, target, this.side.getOpposite());
                if (storage != null) extractItems(level, pos, storage);
            }
            Storage<FluidVariant> fluids = FluidStorage.SIDED.find(level, target, this.side.getOpposite());
            if (fluids != null) {
                try (Transaction transaction = Transaction.openOuter()) {
                    if (StorageUtil.move(fluids, this.conveyor.tank(), this::acceptsFluid, 250 * MachineTank.MB, transaction) > 0) transaction.commit();
                }
            }
        }

        private void extractItems(Level level, BlockPos pos, Storage<ItemVariant> storage) {
            try (Transaction transaction = Transaction.openOuter()) {
                for (StorageView<ItemVariant> view : storage.nonEmptyViews()) {
                    ItemVariant resource = view.getResource();
                    if (!acceptsItem(resource.toStack())) continue;
                    long extracted = view.extract(resource, 4, transaction);
                    if (extracted <= 0) continue;
                    transaction.commit();
                    ItemEntity item = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, resource.toStack((int) extracted));
                    item.setDeltaMovement(Vec3.ZERO);
                    item.setPickUpDelay(40);
                    level.addFreshEntity(item);
                    this.spawned.add(item);
                    return;
                }
            }
        }

        @Override
        public boolean activate(Player player, ItemStack stack) {
            if (fast() || !stack.is(Items.GLOWSTONE_DUST)) return false;
            if (!player.level().isClientSide()) {
                this.values[0] = 1;
                stack.shrink(1);
                this.conveyor.syncUpgrades();
            }
            return true;
        }

        @Override
        public List<ItemStack> drops() {
            List<ItemStack> drops = super.drops();
            if (fast()) drops.add(new ItemStack(Items.GLOWSTONE_DUST));
            return drops;
        }
    }

    // ── inserção ──────────────────────────────────────────────────────────
    /** Põe no inventário ao lado os itens que passam perto daquele lado (ou em qualquer ponto, no modo área toda). */
    public static final class Insertion extends ConveyorUpgrade {
        public Insertion(ConveyorBlockEntity conveyor, Direction side) {
            super(ConveyorUpgradeType.INSERTION, conveyor, side);
        }

        public boolean fullArea() {
            return this.values[0] != 0;
        }

        private AABB workBox() {
            double near = fullArea() ? 0.875 : 0.125;
            double far = fullArea() ? 0.125 : 0.875;
            AABB box = switch (this.side) {
                case NORTH -> new AABB(0.125, 0, -0.125, 0.875, 0.5625, near);
                case SOUTH -> new AABB(0.125, 0, far, 0.875, 0.5625, 1.125);
                case WEST -> new AABB(-0.125, 0, 0.125, near, 0.5625, 0.875);
                default -> new AABB(far, 0, 0.125, 1.125, 0.5625, 0.875);
            };
            return box.move(pos()).inflate(0.01);
        }

        @Override
        public void handleEntity(Entity entity) {
            Level level = level();
            if (level == null || level.isClientSide() || !(entity instanceof ItemEntity item) || item.isRemoved()) return;
            if (!workBox().intersects(item.getBoundingBox()) || !acceptsEntity(item)) return;
            Storage<ItemVariant> storage = ItemStorage.SIDED.find(level, pos().relative(this.side), this.side.getOpposite());
            if (storage == null) return;
            ItemStack rest = insert(storage, item.getItem());
            if (rest.isEmpty()) item.discard();
            else item.setItem(rest);
        }

        @Override
        public void tick(Level level) {
            if (level.isClientSide() || level.getGameTime() % 2 != 0 || this.conveyor.tank().amount <= 0) return;
            Storage<FluidVariant> fluids = FluidStorage.SIDED.find(level, pos().relative(this.side), this.side.getOpposite());
            if (fluids == null) return;
            try (Transaction transaction = Transaction.openOuter()) {
                if (StorageUtil.move(this.conveyor.tank(), fluids, this::acceptsFluid, 50 * MachineTank.MB, transaction) > 0) transaction.commit();
            }
        }

        @Override
        public void handleButton(int id) {
            super.handleButton(id);
            if (id == BUTTON_FIRST) this.values[0] = fullArea() ? 0 : 1;
        }
    }

    // ── detecção ──────────────────────────────────────────────────────────
    /** Sinal de redstone 15 enquanto houver entidade (que passe no filtro) no meio da esteira; pode inverter. */
    public static final class Detection extends ConveyorUpgrade {
        private boolean hasEntity;

        public Detection(ConveyorBlockEntity conveyor, Direction side) {
            super(ConveyorUpgradeType.DETECTION, conveyor, side);
        }

        public boolean inverted() {
            return this.values[0] != 0;
        }

        @Override
        public void tick(Level level) {
            if (level.isClientSide()) return;
            List<Entity> entities = level.getEntities((Entity) null, centerBox(pos()), entity -> true);
            boolean found = !entities.isEmpty() && this.whitelist == entities.stream().anyMatch(entity -> !acceptsEntity(entity) != this.whitelist);
            if (inverted()) found = !found;
            if (found != this.hasEntity) {
                this.hasEntity = found;
                this.conveyor.notifyRedstone();
            }
        }

        @Override
        public int redstone() {
            return this.hasEntity ? 15 : 0;
        }

        @Override
        public void handleButton(int id) {
            super.handleButton(id);
            if (id == BUTTON_FIRST) this.values[0] = inverted() ? 0 : 1;
        }
    }

    // ── pulo ──────────────────────────────────────────────────────────────
    /** Lança as entidades para cima e para a frente (velocidades de 0 a 1 ajustáveis). */
    public static final class Bouncing extends ConveyorUpgrade {
        public Bouncing(ConveyorBlockEntity conveyor, Direction side) {
            super(ConveyorUpgradeType.BOUNCING, conveyor, side);
            this.values[0] = 100;
            this.values[1] = 100;
        }

        @Override
        public void handleEntity(Entity entity) {
            if (!acceptsEntity(entity)) return;
            Direction facing = this.conveyor.facing();
            double horizontal = this.values[0] / 100.0;
            double vertical = this.values[1] / 100.0;
            Vec3 motion = entity.getDeltaMovement();
            entity.setDeltaMovement(new Vec3(horizontal * facing.getStepX(), vertical != 0 ? vertical : motion.y, horizontal * facing.getStepZ()));
            if (vertical != 0) {
                entity.fallDistance = 3;
                if (entity instanceof ItemEntity) entity.setOnGround(false);
            }
            Level level = level();
            if (level != null && !level.isClientSide()) level.playSound(null, pos(), SoundEvents.SLIME_JUMP, SoundSource.AMBIENT, 0.5F, 1.0F);
        }

        @Override
        public void handleButton(int id) {
            super.handleButton(id);
            switch (id) {
                case BUTTON_FIRST -> this.values[0] = Math.min(100, this.values[0] + 5);
                case BUTTON_SECOND -> this.values[0] = Math.max(0, this.values[0] - 5);
                case BUTTON_THIRD -> this.values[1] = Math.min(100, this.values[1] + 5);
                case BUTTON_FOURTH -> this.values[1] = Math.max(0, this.values[1] - 5);
                default -> {
                }
            }
        }
    }

    // ── queda ─────────────────────────────────────────────────────────────
    /** Põe os itens no inventário embaixo da esteira ou deixa as entidades caírem através dela (se houver espaço). */
    public static final class Dropping extends ConveyorUpgrade {
        public Dropping(ConveyorBlockEntity conveyor, Direction side) {
            super(ConveyorUpgradeType.DROPPING, conveyor, side);
        }

        @Override
        public void handleEntity(Entity entity) {
            Level level = level();
            if (level == null || level.isClientSide() || entity instanceof Player || !acceptsEntity(entity)) return;
            BlockPos pos = pos();
            if (entity instanceof ItemEntity item && centerBox(pos).intersects(item.getBoundingBox())) {
                Storage<ItemVariant> below = ItemStorage.SIDED.find(level, pos.below(), Direction.UP);
                if (below != null) {
                    ItemStack rest = insert(below, item.getItem());
                    if (rest.isEmpty()) item.discard();
                    else item.setItem(rest);
                }
            }
            if (entity.isRemoved()) return;
            BlockPos target = pos.below((int) Math.ceil(entity.getBbHeight()));
            for (int y = target.getY(); y < pos.getY(); y++) {
                if (!level.getBlockState(new BlockPos(pos.getX(), y, pos.getZ())).isAir()) return;
            }
            entity.setDeltaMovement(Vec3.ZERO);
            entity.teleportTo(target.getX() + 0.5, target.getY() - 0.1, target.getZ() + 0.5);
            entity.setOnGround(false);
        }
    }

    // ── teleporte ─────────────────────────────────────────────────────────
    /** Teleporta as entidades para a frente (1 a 8 blocos) e para cima ou para baixo (-8 a 8). */
    public static final class Blinking extends ConveyorUpgrade {
        public Blinking(ConveyorBlockEntity conveyor, Direction side) {
            super(ConveyorUpgradeType.BLINKING, conveyor, side);
            this.values[0] = 1;
        }

        @Override
        public void handleEntity(Entity entity) {
            Level level = level();
            if (level == null || level.isClientSide() || !acceptsEntity(entity)) return;
            Direction facing = this.conveyor.facing();
            BlockPos target = pos().offset(this.values[0] * facing.getStepX(), this.values[1], this.values[0] * facing.getStepZ());
            entity.teleportTo(target.getX() + 0.5, target.getY() + 0.25, target.getZ() + 0.5);
            level.playSound(null, target, SoundEvents.ENDERMAN_TELEPORT, SoundSource.AMBIENT, 0.5F, 1.0F);
        }

        @Override
        public void handleButton(int id) {
            super.handleButton(id);
            switch (id) {
                case BUTTON_FIRST -> this.values[0] = Math.min(8, this.values[0] + 1);
                case BUTTON_SECOND -> this.values[0] = Math.max(1, this.values[0] - 1);
                case BUTTON_THIRD -> this.values[1] = Math.min(8, this.values[1] + 1);
                case BUTTON_FOURTH -> this.values[1] = Math.max(-8, this.values[1] - 1);
                default -> {
                }
            }
        }
    }

    // ── divisão ───────────────────────────────────────────────────────────
    /**
     * Desvia entidades para o seu lado. Os divisores da mesma esteira se revezam no sentido horário, cada um levando
     * {@code proporção} entidades seguidas antes de passar a vez.
     */
    public static final class Splitting extends ConveyorUpgrade {
        private final Set<Integer> handling = new HashSet<>();

        public Splitting(ConveyorBlockEntity conveyor, Direction side) {
            super(ConveyorUpgradeType.SPLITTING, conveyor, side);
            this.values[0] = 1;
            this.values[1] = 1;
            this.values[2] = side.get3DDataValue();
        }

        public int ratio() {
            return this.values[0];
        }

        private Direction nextFacing() {
            return Direction.from3DDataValue(this.values[2]);
        }

        @Override
        public void handleEntity(Entity entity) {
            Level level = level();
            if (level == null) return;
            if (!level.isClientSide() && !this.conveyor.entityFilter().contains(entity.getId()) && nextFacing() == this.side) {
                this.handling.add(entity.getId());
                this.conveyor.entityFilter().add(entity.getId());
                passTurn();
            }
            if (this.handling.contains(entity.getId())) {
                ConveyorBlockEntity.move(entity, this.side, pos(), this.conveyor.type(), this.conveyor.fast());
            }
        }

        @Override
        public void tick(Level level) {
            if (this.handling.isEmpty()) return;
            AABB box = new AABB(pos()).inflate(0.04);
            this.handling.removeIf(id -> {
                Entity entity = level.getEntity(id);
                boolean gone = entity == null || !entity.getBoundingBox().intersects(box);
                if (gone) this.conveyor.entityFilter().remove(id);
                return gone;
            });
        }

        /** Gasta uma da proporção; zerou, passa a vez para o próximo divisor no sentido horário. */
        private void passTurn() {
            this.values[1]--;
            if (this.values[1] > 0) {
                this.conveyor.syncUpgrades();
                return;
            }
            this.values[1] = this.values[0];
            Direction next = nextFacing().getClockWise();
            for (int step = 0; step < 4 && !(this.conveyor.upgrade(next) instanceof Splitting); step++) next = next.getClockWise();
            if (!(this.conveyor.upgrade(next) instanceof Splitting)) next = this.side;
            for (ConveyorUpgrade upgrade : this.conveyor.upgrades()) {
                if (upgrade instanceof Splitting splitting) splitting.values[2] = next.get3DDataValue();
            }
            this.conveyor.syncUpgrades();
        }

        @Override
        public void onRemoved() {
            if (nextFacing() == this.side) passTurn();
        }

        @Override
        public void handleButton(int id) {
            if (id == BUTTON_FIRST) this.values[0] = Math.min(64, this.values[0] + 1);
            else if (id == BUTTON_SECOND) this.values[0] = Math.max(1, this.values[0] - 1);
            else return;
            this.values[1] = this.values[0];
        }
    }
}
