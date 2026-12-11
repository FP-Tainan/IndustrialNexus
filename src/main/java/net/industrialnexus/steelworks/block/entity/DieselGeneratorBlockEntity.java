package net.industrialnexus.steelworks.block.entity;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage;
import net.industrialnexus.energy.api.EnergySource;
import net.industrialnexus.ic2.fluid.StoredFluid;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.block.StoneMultiblockBlock;
import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/**
 * Gerador a diesel ({@code DieselGeneratorLogic} do IE): queima o combustível do tanque de 24 baldes e oferece 4.096 FE
 * por tique (em energia do Craft Energy, alta tensão) por cima dos três blocos geradores de trás. Como no IE, só queima
 * nos tiques em que alguém puxou: sem consumidor, não gasta nada. A cada 10 tiques de queima gasta {@code 10000 /
 * burnTime} mB (biodiesel: um balde em 250 tiques). Sem tela; o radiador da frente gira a hélice e solta fumaça.
 */
public class DieselGeneratorBlockEntity extends StoneMultiblockBlockEntity implements RedstoneControlled, net.industrialnexus.steelworks.logic.MachineInterface.Connection {
    public static final BlockPos MASTER = new BlockPos(1, 1, 2);
    public static final BlockPos REDSTONE = new BlockPos(2, 1, 2);
    /** Os canos das pontas de trás, que recebem combustível por fora. */
    public static final BlockPos LEFT_INPUT = new BlockPos(0, 0, 4);
    public static final BlockPos RIGHT_INPUT = new BlockPos(2, 0, 4);
    /** Os blocos geradores de cima: a energia sai pela face de cima de cada um. */
    public static final int OUTPUT_Y = 1, OUTPUT_Z = 4;
    /** {@code dieselGen_output}: FE por tique. */
    public static final long OUTPUT = Voltages.energy(4096);
    public static final long TANK = 24 * FluidConstants.BUCKET;
    /** {@code SMOKE_POSITION}, nas coordenadas do molde. */
    private static final Vec3 SMOKE = new Vec3(2.1875, 3.25, 2.1875);
    /** {@code tickClient}: a hélice anda 18° por tique a toda, e leva 80 tiques para ganhar ou perder a velocidade. */
    private static final float FAN_STEP = 18.0F;
    private static final int FAN_FADE = 80;

    /** O ronco do gerador ({@code MultiblockSound} do IE), ligado pelo cliente. */
    public static Consumer<DieselGeneratorBlockEntity> clientSound = generator -> {};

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
        protected boolean canInsert(FluidVariant variant) {
            return SWRecipes.generatorFuel(variant.getFluid()) != null;
        }

        @Override
        protected void onFinalCommit() {
            setChanged();
        }
    };
    /** O que a rede puxou desde o último tique do servidor. */
    private long drawn;
    private int consumeTick;
    private boolean redstoneInverted;
    private boolean lastActive;
    private final Output output = new Output();
    private float fanRotation, fanStep;
    private int fanFadeIn, fanFadeOut;
    private boolean clientActive;

    public DieselGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.DIESEL_GENERATOR.get(), pos, state, 0);
    }

    // --- trabalho ---

    private @Nullable SWRecipes.GeneratorFuel fuel() {
        return this.tank.amount > 0 ? SWRecipes.generatorFuel(this.tank.variant.getFluid()) : null;
    }

    private boolean canRun() {
        return enabled() && fuel() != null;
    }

    /**
     * {@code tickServer}: se a rede puxou energia desde o último tique, com redstone deixando e combustível, conta o tique
     * de queima; a cada 10 tiques gasta o combustível, e o que faltar encurta a próxima espera.
     */
    @Override
    public void serverTick() {
        if (!(this.level instanceof ServerLevel server)) return;
        boolean active = false;
        SWRecipes.GeneratorFuel fuel = fuel();
        if (this.drawn > 0 && enabled() && fuel != null) {
            active = true;
            this.consumeTick--;
            if (this.consumeTick <= 0) {
                long toConsume = 10000L / fuel.burnTime() * FluidConstants.BUCKET / 1000;
                long consumed = Math.min(toConsume, this.tank.amount);
                this.tank.amount -= consumed;
                if (this.tank.amount <= 0) this.tank.variant = FluidVariant.blank();
                this.consumeTick = (int) (10.0F * consumed / toConsume);
            }
            setChanged();
        }
        this.drawn = 0;
        if (active != this.lastActive) {
            this.lastActive = active;
            setActive(active);
            BlockState state = getBlockState();
            server.sendBlockUpdated(this.worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    // --- energia ---

    public EnergySource energy() {
        return this.output;
    }

    private final class Output implements EnergySource {
        @Override
        public int outputVoltage() {
            return Voltages.HIGH;
        }

        /** A energia do tique, enquanto houver combustível e a redstone deixar; a queima é contada no tique seguinte. */
        @Override
        public long availablePower() {
            return canRun() ? Math.max(0, OUTPUT - drawn) : 0;
        }

        @Override
        public void drawPower(long power) {
            if (power > 0) drawn += power;
        }
    }

    // --- combustível ---

    /** O tanque visto pelos canos das pontas de trás: só aceita combustível. */
    public Storage<FluidVariant> fluidInput() {
        return this.tank;
    }

    public FluidVariant fluid() {
        return this.tank.variant;
    }

    public long fluidAmount() {
        return this.tank.amount;
    }

    /** Para as provas e a cena: o combustível já no tanque. */
    public void setFluid(Fluid fluid, long amount) {
        this.tank.variant = amount <= 0 || fluid == Fluids.EMPTY ? FluidVariant.blank() : FluidVariant.of(fluid);
        this.tank.amount = Math.clamp(amount, 0, TANK);
        setChanged();
    }

    // --- redstone ---

    public boolean enabled() {
        return this.level != null && this.redstoneInverted == this.level.hasNeighborSignal(world(REDSTONE));
    }

    @Override
    public boolean isRedstonePart(BlockPos local) {
        return local.equals(REDSTONE);
    }

    @Override
    public boolean redstoneEnables() {
        return this.redstoneInverted;
    }

    @Override
    public void toggleRedstone() {
        this.redstoneInverted = !this.redstoneInverted;
        setChanged();
    }

    // --- sem tela, sem inventário ---

    @Override
    public boolean hasMenu() {
        return false;
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return null;
    }

    @Override
    public boolean canInsert(int slot, ItemStack stack) {
        return false;
    }

    @Override
    protected boolean canExtract(int slot) {
        return false;
    }

    // --- cliente ---

    /** {@code tickClient}: a hélice ganha e perde velocidade em 80 tiques; trabalhando, fumaça a cada 2 tiques. */
    @Override
    public void clientTick() {
        boolean active = isActive();
        if (active != this.clientActive) {
            this.clientActive = active;
            if (active) this.fanFadeIn = FAN_FADE;
            else this.fanFadeOut = FAN_FADE;
        }
        if (active || this.fanFadeIn > 0 || this.fanFadeOut > 0) {
            float step = active ? FAN_STEP : 0.0F;
            if (this.fanFadeIn > 0) step -= (float) this.fanFadeIn-- / FAN_FADE * FAN_STEP;
            if (this.fanFadeOut > 0) step += (float) this.fanFadeOut-- / FAN_FADE * FAN_STEP;
            this.fanStep = step;
            this.fanRotation = (this.fanRotation + step) % 360.0F;
        } else {
            this.fanStep = 0.0F;
        }
        if (active && this.level != null && this.level.getGameTime() % 2 == 0) {
            Vec3 smoke = block().structure().toWorld(this.worldPosition, facing(), SMOKE);
            double dx = this.level.getRandom().nextDouble() / 32.0 - 1.0 / 64.0, dz = this.level.getRandom().nextDouble() / 32.0 - 1.0 / 64.0;
            this.level.addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, smoke.x, smoke.y, smoke.z, dx, 0.0625, dz);
        }
        clientSound.accept(this);
    }

    /** O giro da hélice no quadro, em graus. */
    public float fanRotation(float partialTick) {
        return this.fanRotation + this.fanStep * partialTick;
    }

    public boolean working() {
        return isActive();
    }

    public Direction facing() {
        return getBlockState().getValue(StoneMultiblockBlock.FACING);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("ConsumeTick", this.consumeTick);
        output.putBoolean("RedstoneInverted", this.redstoneInverted);
        if (this.tank.amount > 0) output.store("Tank", StoredFluid.CODEC, new StoredFluid(this.tank.variant, this.tank.amount));
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.consumeTick = input.getIntOr("ConsumeTick", 0);
        this.redstoneInverted = input.getBooleanOr("RedstoneInverted", false);
        StoredFluid fluid = input.read("Tank", StoredFluid.CODEC).orElse(null);
        this.tank.variant = fluid == null ? FluidVariant.blank() : fluid.variant();
        this.tank.amount = fluid == null ? 0 : Math.min(TANK, fluid.amount());
    }

    /** Interface de máquina ({@code mifHandler} do IE): ligado e o tanque. */
    @Override
    public java.util.List<net.industrialnexus.steelworks.logic.MachineInterface.Check> machineChecks() {
        return java.util.List.of(
                net.industrialnexus.steelworks.logic.MachineInterface.Check.active(this::isActive),
                net.industrialnexus.steelworks.logic.MachineInterface.Check.fill(net.industrialnexus.steelworks.logic.MachineInterface.FLUID_INPUT, () -> net.industrialnexus.steelworks.logic.MachineInterface.tankFill(this.tank)));
    }
}
