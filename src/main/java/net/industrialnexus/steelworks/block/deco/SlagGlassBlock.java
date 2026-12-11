package net.industrialnexus.steelworks.block.deco;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Vidro de escória: um bloco comum do IE que não tampa a vista ({@code IEBaseBlock} com {@code noOcclusion}) e com
 * {@code setLightOpacity(8)}: corta oito níveis da luz que o atravessa, mas deixa a luz do céu descer, como todo bloco
 * do IE que não é cheio. Sem a emenda do vidro: entre dois blocos as faces continuam desenhadas.
 */
public class SlagGlassBlock extends Block {
    public SlagGlassBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected int getLightDampening(BlockState state) {
        return 8;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state) {
        return true;
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1.0F;
    }
}
