package net.industrialnexus.nexus.mixin;

import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.industrialnexus.steelworks.block.GunpowderBarrelBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * O fogo acende o barril de pólvora do Steelworks (o {@code onCaughtFire} do IE). O fogo do jogo só acende a TNT, e
 * depois de já ter trocado o bloco por fogo ou ar: aqui o bloco é lembrado na entrada e, se era um barril que o fogo
 * consumiu, ele vira o barril aceso.
 */
@Mixin(FireBlock.class)
public abstract class FireBlockMixin {
    @Inject(method = "checkBurnOut", at = @At("HEAD"))
    private void industrialnexus$rememberBarrel(Level level, BlockPos pos, int chance, RandomSource random, int age, CallbackInfo info,
                                                @Share("burnt") LocalRef<BlockState> burnt) {
        burnt.set(level.getBlockState(pos));
    }

    @Inject(method = "checkBurnOut", at = @At("RETURN"))
    private void industrialnexus$primeBarrel(Level level, BlockPos pos, int chance, RandomSource random, int age, CallbackInfo info,
                                             @Share("burnt") LocalRef<BlockState> burnt) {
        BlockState before = burnt.get();
        if (before != null && before.getBlock() instanceof GunpowderBarrelBlock && !level.getBlockState(pos).is(before.getBlock())) {
            GunpowderBarrelBlock.prime(level, pos, before, null);
        }
    }
}
