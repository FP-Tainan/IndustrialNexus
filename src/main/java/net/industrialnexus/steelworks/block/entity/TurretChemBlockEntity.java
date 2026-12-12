package net.industrialnexus.steelworks.block.entity;

import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalFluidTags;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.FilteringStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage;
import net.industrialnexus.ic2.fluid.StoredFluid;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.entity.ChemthrowerShot;
import net.industrialnexus.steelworks.item.ChemthrowerItem;
import net.industrialnexus.steelworks.item.MiningDrillItem;
import net.industrialnexus.steelworks.item.chemthrower.ChemthrowerEffects;
import net.industrialnexus.steelworks.menu.TurretMenu;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A torreta lança-químicos ({@code TurretChemBlockEntity} do IE): alcance 8, 10 tiques de carga e depois um jato por
 * tique enquanto houver alvo; cada jato gasta 32 Flux e 10 CL do tanque de 4000 e solta oito gotas do fluido, como o
 * lança-químicos. Com a chama piloto ligada, o fluido inflamável sai aceso. O fluido entra por baixo e por trás da base.
 */
public class TurretChemBlockEntity extends TurretBlockEntity {
    public static final long TANK = 4 * FluidConstants.BUCKET;
    public static final int TANK_MB = 4000;
    /** {@code turret_chem_consumption}. */
    public static final long SHOT_ENERGY = Voltages.energy(32);
    /** {@code chemthrower_consumption}: o mesmo do lança-químicos, por jato. */
    public static final long SHOT_FLUID = ChemthrowerItem.CONSUMPTION * MiningDrillItem.MB;
    private static final int SPLIT = 8;

    private final SingleVariantStorage<FluidVariant> tank = new SingleVariantStorage<>() {
        @Override
        protected FluidVariant getBlankVariant() {
            return FluidVariant.blank();
        }

        @Override
        protected long getCapacity(FluidVariant variant) {
            return TANK;
        }

        @Override
        protected void onFinalCommit() {
            setChanged();
        }
    };
    /** {@code makeFluidInput}: só entra. */
    private final Storage<FluidVariant> input = FilteringStorage.insertOnlyOf(this.tank);
    private boolean ignite;
    /** O tanque na tela: o id do fluido (ou -1) e a quantidade em CL. */
    private final ContainerData fluidData = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> tank.isResourceBlank() ? -1 : BuiltInRegistries.FLUID.getId(tank.variant.getFluid());
                case 1 -> (int) (tank.amount / MiningDrillItem.MB);
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {}

        @Override
        public int getCount() {
            return 2;
        }
    };

    public TurretChemBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.TURRET_CHEM.get(), pos, state);
    }

    @Override
    protected double range() {
        return 8.0;
    }

    @Override
    protected boolean canActivate() {
        return this.tank.amount > 0 && this.stored >= SHOT_ENERGY;
    }

    @Override
    protected int chargeupTicks() {
        return 10;
    }

    @Override
    protected int activeTicks() {
        return 1;
    }

    @Override
    protected boolean loopActivation() {
        return true;
    }

    @Override
    protected boolean extraOption() {
        return this.ignite;
    }

    @Override
    public void setExtraOption(boolean value) {
        this.ignite = value;
        setChanged();
    }

    /**
     * {@code activate}: com 10 CL e 32 Flux, solta oito gotas na direção do alvo, a 0,875 do canhão — o gás espalha
     * mais (0,15 contra 0,05) e vai à metade da velocidade —, acesas se a chama estiver ligada e o fluido for
     * inflamável. O chiado toca a cada quatro tiques.
     */
    @Override
    protected void activate(ServerLevel level) {
        if (this.tank.isResourceBlank() || this.target == null) return;
        FluidVariant fluid = this.tank.variant;
        if (SHOT_FLUID > this.tank.amount || this.stored < SHOT_ENERGY) return;
        this.tank.amount -= SHOT_FLUID;
        if (this.tank.amount <= 0) this.tank.variant = FluidVariant.blank();
        this.stored -= SHOT_ENERGY;
        Vec3 direction = gunToTarget(this.target).normalize();
        boolean gas = ChemthrowerEffects.is(fluid.getFluid(), ConventionalFluidTags.GASEOUS);
        float scatter = gas ? 0.15F : 0.05F;
        float speed = gas ? 0.5F : 1.0F;
        boolean lit = ChemthrowerEffects.isFlammable(fluid.getFluid()) && this.ignite;
        FakePlayer fakePlayer = FakePlayer.get(level);
        Vec3 gun = gunPosition();
        for (int i = 0; i < SPLIT; i++) {
            Vec3 spread = direction.add(level.getRandom().nextGaussian() * scatter, level.getRandom().nextGaussian() * scatter,
                    level.getRandom().nextGaussian() * scatter);
            ChemthrowerShot shot = new ChemthrowerShot(level, gun.x + direction.x * 0.875, gun.y + direction.y * 0.875,
                    gun.z + direction.z * 0.875, fluid);
            shot.setOwner(fakePlayer);
            shot.setDeltaMovement(spread.scale(speed));
            if (lit) shot.igniteForSeconds(10.0F);
            level.addFreshEntity(shot);
        }
        if (this.tick % 4 == 0) {
            level.playSound(null, this.worldPosition, lit ? ChemthrowerItem.SPRAY_FIRE : ChemthrowerItem.SPRAY, SoundSource.BLOCKS, 0.5F,
                    lit ? 1.5F : 0.75F);
        }
        setChanged();
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new TurretMenu.Chem(containerId, inventory, this);
    }

    public ContainerData fluidData() {
        return this.fluidData;
    }

    /** {@code registerCapabilities}: por baixo e por trás da base (e sem lado, como no IE). */
    public @Nullable Storage<FluidVariant> storage(@Nullable Direction side) {
        return side == null || side == Direction.DOWN || side == facing().getOpposite() ? this.input : null;
    }

    public FluidVariant fluid() {
        return this.tank.variant;
    }

    public long amount() {
        return this.tank.amount;
    }

    public void setFluid(FluidVariant variant, long amount) {
        this.tank.variant = amount <= 0 ? FluidVariant.blank() : variant;
        this.tank.amount = Math.clamp(amount, 0, TANK);
        setChanged();
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putBoolean("ignite", this.ignite);
        if (this.tank.amount > 0) out.store("Fluid", StoredFluid.CODEC, new StoredFluid(this.tank.variant, this.tank.amount));
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        this.ignite = in.getBooleanOr("ignite", false);
        StoredFluid fluid = in.read("Fluid", StoredFluid.CODEC).orElse(null);
        if (fluid == null) setFluid(FluidVariant.blank(), 0);
        else setFluid(fluid.variant(), fluid.amount());
    }
}
