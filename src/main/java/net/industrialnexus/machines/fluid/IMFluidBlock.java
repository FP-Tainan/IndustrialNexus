package net.industrialnexus.machines.fluid;

import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Bloco do fluido no mundo ({@code IFCustomFluidBlock}): quem entra ganha o efeito do fluido (essência dá visão
 * noturna, esgoto envenena, lodo murcha...). O leite, que tira todos os efeitos, é o do IC2 ({@code MilkBlock}).
 */
public class IMFluidBlock extends LiquidBlock {
    private final IMFluids.Entry entry;

    public IMFluidBlock(IMFluids.Entry entry, Properties properties) {
        super(entry.fluid(), properties);
        this.entry = entry;
    }

    public IMFluids.Entry entry() {
        return this.entry;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean intersects) {
        super.entityInside(state, level, pos, entity, effects, intersects);
        if (level.isClientSide() || !(entity instanceof LivingEntity living)) return;
        IMFluids.Kind kind = this.entry.kind();
        if (kind.effect != null) {
            living.addEffect(new MobEffectInstance(kind.effect, kind.duration, kind.amplifier));
        }
    }
}
