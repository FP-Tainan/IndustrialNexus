package net.industrialnexus.steelworks.fluid;

import net.industrialnexus.ic2.fluid.IC2Fluid;
import net.industrialnexus.ic2.fluid.IC2Fluids;
import net.industrialnexus.steelworks.effect.SWEffects;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;

/**
 * Concreto líquido ({@code ConcreteFluid} do IE): escorre devagar (um passo a cada 20 tiques) e endurece. Cada passo
 * conta um a mais na idade ({@code IEProperties.INT_32}), que o concreto escorrendo herda do vizinho mais velho; com 31
 * ele vira concreto — laje, se era uma lâmina fina (nível 5 a 7), bloco inteiro nos outros casos. A fonte só endurece
 * depois que o que escorreu dela à volta endureceu. Quem estiver dentro fica com os pés no concreto.
 */
public class ConcreteFluid extends IC2Fluid {
    public static final int MAX_AGE = 31;
    public static final IntegerProperty AGE = IntegerProperty.create("age", 0, MAX_AGE);

    public ConcreteFluid(IC2Fluids.Entry entry, Properties properties) {
        super(entry, properties);
    }

    @Override
    protected void createFluidStateDefinition(StateDefinition.Builder<Fluid, FluidState> builder) {
        super.createFluidStateDefinition(builder);
        builder.add(AGE);
    }

    @Override
    public int getTickDelay(LevelReader level) {
        return 20;
    }

    /**
     * {@code getNewLiquid}: o concreto que escorre para cá leva a idade do vizinho de lado mais velho, mais um; o que cai
     * leva também a de cima; e nunca fica mais novo do que já era.
     */
    @Override
    protected FluidState getNewLiquid(ServerLevel level, BlockPos pos, BlockState state) {
        FluidState made = super.getNewLiquid(level, pos, state);
        if (made.getType() != this) return made;
        int age = 0;
        for (Direction side : Direction.Plane.HORIZONTAL) age = Math.max(age, ageOf(level.getFluidState(pos.relative(side))));
        age = Math.min(age + 1, MAX_AGE);
        if (made.isFalling()) age = Math.max(age, ageOf(level.getFluidState(pos.above())));
        age = Math.max(age, ageOf(state.getFluidState()));
        return made.setValue(AGE, age);
    }

    private int ageOf(FluidState state) {
        return state.getType() == this ? state.getValue(AGE) : 0;
    }

    /** {@code tick}: escorre, e depois envelhece um passo ou endurece, pela idade e pelo nível de antes de escorrer. */
    @Override
    public void tick(ServerLevel level, BlockPos pos, BlockState blockState, FluidState fluidState) {
        super.tick(level, pos, blockState, fluidState);
        int age = fluidState.getValue(AGE);
        boolean mayDry = age >= MAX_AGE;
        if (isSource(fluidState)) {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                if (level.getFluidState(pos.relative(side)).getType() == this) mayDry = false;
            }
        }
        if (mayDry) {
            harden(level, pos, fluidState);
            return;
        }
        BlockState here = level.getBlockState(pos);
        if (here.getBlock() instanceof ConcreteFluidBlock) {
            level.setBlockAndUpdate(pos, here.setValue(ConcreteFluidBlock.AGE, Math.min(age + 1, MAX_AGE)));
            level.scheduleTick(pos, this, getTickDelay(level));
        }
    }

    private static void harden(ServerLevel level, BlockPos pos, FluidState state) {
        int legacy = getLegacyLevel(state);
        Block solid = legacy >= 5 && legacy < 8 ? SWBlocks.CONCRETE_SLAB.get() : SWBlocks.CONCRETE.get();
        level.setBlockAndUpdate(pos, solid.defaultBlockState());
        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos))) {
            living.addEffect(new MobEffectInstance(SWEffects.concreteFeet(), MobEffectInstance.INFINITE_DURATION));
        }
    }

    @Override
    protected BlockState createLegacyBlock(FluidState state) {
        BlockState block = super.createLegacyBlock(state);
        return block.hasProperty(ConcreteFluidBlock.AGE) ? block.setValue(ConcreteFluidBlock.AGE, state.getValue(AGE)) : block;
    }

    /** O bloco do concreto líquido: o de líquido com a idade guardada junto do nível ({@code IEFluidBlock}). */
    public static class ConcreteFluidBlock extends LiquidBlock {
        public static final IntegerProperty AGE = ConcreteFluid.AGE;

        public ConcreteFluidBlock(IC2Fluid fluid, Properties properties) {
            super(fluid, properties);
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(AGE);
        }

        @Override
        protected FluidState getFluidState(BlockState state) {
            return super.getFluidState(state).setValue(ConcreteFluid.AGE, state.getValue(AGE));
        }

        /** Lentidão IV enquanto se está dentro ({@link FluidEffects}). */
        @Override
        protected void entityInside(BlockState state, net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos,
                                    net.minecraft.world.entity.Entity entity, net.minecraft.world.entity.InsideBlockEffectApplier effectApplier,
                                    boolean isPrecise) {
            super.entityInside(state, level, pos, entity, effectApplier, isPrecise);
            FluidEffects.entityInside(this, entity);
        }
    }
}
