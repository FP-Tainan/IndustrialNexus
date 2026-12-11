package net.industrialnexus.steelworks.block;

import net.industrialnexus.steelworks.entity.GunpowderBarrelEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.FireChargeItem;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.pattern.BlockInWorld;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Barril de pólvora ({@code GunpowderBarrelBlock} do IE): acende como a TNT — redstone, isqueiro, carga de fogo, flecha
 * em chamas, fogo ao lado ou outra explosão — e vira um {@link GunpowderBarrelEntity}, que explode em mina direcional.
 * <p>
 * No IE ele estende a {@code TntBlock} e todo acendimento passa pelo {@code onCaughtFire} dele. Na 26.4 a TntBlock acende
 * a TNT do jogo por um método estático ({@code TntBlock.prime}), que o fogo chama para qualquer {@code TntBlock}; por isso
 * aqui é um bloco próprio com os mesmos caminhos, e o fogo chega por um mixin ({@code FireBlockMixin}).
 */
public class GunpowderBarrelBlock extends Block {
    public GunpowderBarrelBlock(Properties properties) {
        super(properties);
    }

    /**
     * Acende o barril em {@code pos} (o {@code onCaughtFire} do IE): o barril aceso nasce no lugar, com o som da TNT. Quem
     * chama tira o bloco. Respeita a regra do mundo que desliga a TNT, como a TntBlock da 26.4.
     */
    public static boolean prime(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity igniter) {
        if (!(level instanceof ServerLevel server) || !server.getGameRules().get(GameRules.TNT_EXPLODES)) return false;
        GunpowderBarrelEntity explosive = new GunpowderBarrelEntity(server, pos, igniter, state);
        server.addFreshEntity(explosive);
        server.playSound(null, explosive.getX(), explosive.getY(), explosive.getZ(), SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.0F, 1.0F);
        server.gameEvent(igniter, GameEvent.PRIME_FUSE, pos);
        return true;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!oldState.is(state.getBlock()) && level.hasNeighborSignal(pos) && prime(level, pos, state, null)) level.removeBlock(pos, false);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, @Nullable Orientation orientation, boolean movedByPiston) {
        if (level.hasNeighborSignal(pos) && prime(level, pos, state, null)) level.removeBlock(pos, false);
    }

    /** Pego por outra explosão: acende com um pavio curto, de um oitavo a três oitavos do normal. */
    @Override
    public void wasExploded(ServerLevel level, BlockPos pos, Explosion explosion) {
        if (!level.getGameRules().get(GameRules.TNT_EXPLODES)) return;
        GunpowderBarrelEntity explosive = new GunpowderBarrelEntity(level, pos, explosion.getIndirectSourceEntity(), defaultBlockState());
        int fuse = GunpowderBarrelEntity.FUSE;
        explosive.setCountdown(level.getRandom().nextInt(fuse / 4) + fuse / 8);
        level.addFreshEntity(explosive);
    }

    /** O barril pego numa explosão vira o barril aceso, não cai como item. */
    @Override
    public boolean dropFromExplosion(Explosion explosion) {
        return false;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                          BlockHitResult hit) {
        if (!stack.is(Items.FLINT_AND_STEEL) && !stack.is(Items.FIRE_CHARGE)) return super.useItemOn(stack, state, level, pos, player, hand, hit);
        if (player.gameMode() == GameType.ADVENTURE && !stack.canBreakBlockInAdventureMode(new BlockInWorld(level, pos, false))) {
            return InteractionResult.PASS;
        }
        if (prime(level, pos, state, player)) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL_IMMEDIATE);
            Item item = stack.getItem();
            if (stack.is(Items.FLINT_AND_STEEL)) {
                FlintAndSteelItem.playSound(level, pos, player.getSoundSource());
                stack.hurtAndBreak(1, player, hand.asEquipmentSlot());
            } else {
                FireChargeItem.playSound(level, pos);
                stack.consume(1, player);
            }
            player.awardStat(Stats.ITEM_USED.get(item));
        }
        return InteractionResult.SUCCESS;
    }

    /** Flecha em chamas acende o barril. */
    @Override
    protected void onProjectileHit(Level level, BlockState state, BlockHitResult hit, Projectile projectile) {
        if (level instanceof ServerLevel server) {
            BlockPos pos = hit.getBlockPos();
            Entity owner = projectile.getOwner();
            if (projectile.isOnFire() && projectile.mayInteract(server, pos)
                    && prime(level, pos, state, owner instanceof LivingEntity living ? living : null)) {
                level.removeBlock(pos, false);
            }
        }
    }
}
