package net.industrialnexus.steelworks.block;

import java.util.List;
import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.steelworks.block.entity.CrateBlockEntity;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Caixote ({@code CrateBlock} do IE). Clique abre, se não estiver lacrado; agachado com o martelo, cada batida (uma a
 * cada meio segundo) aperta o lacre, e na sexta o caixote fica lacrado. Bater num caixote aberto avisa que ele não está
 * lacrado. Pistões empurram, mas não o quebram (a caixa de shulker estoura).
 */
public class CrateBlock extends Block implements EntityBlock {
    /** Meio segundo entre as marteladas ({@code addCooldown(…, 10)}). */
    public static final int HAMMER_COOLDOWN = 10;

    public CrateBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CrateBlockEntity crate)) return InteractionResult.PASS;
        if (!level.isClientSide() && crate.canOpen(player)) player.openMenu(crate);
        return InteractionResult.SUCCESS;
    }

    /**
     * O martelo com o jogador agachado ({@code interact}). Vai pelo evento de uso porque, agachado com algo na mão, o jogo
     * não chega a perguntar ao bloco.
     */
    public static void registerHammer() {
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            ItemStack stack = player.getItemInHand(hand);
            if (player.isSpectator() || !player.isShiftKeyDown() || !stack.is(CEItems.HAMMER.get())) return InteractionResult.PASS;
            BlockPos pos = hit.getBlockPos();
            if (!(level.getBlockEntity(pos) instanceof CrateBlockEntity crate)) return InteractionResult.PASS;
            if (player.getCooldowns().isOnCooldown(stack) || crate.isSealed()) return InteractionResult.FAIL;
            if (!level.isClientSide()) {
                if (crate.hammer()) player.sendOverlayMessage(Component.translatable("chat.industrialnexus.steelworks.crate_sealed"));
                level.playSound(null, pos, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, player.getSoundSource(), 1.0F, 1.0F);
            }
            player.getCooldowns().addCooldown(stack, HAMMER_COOLDOWN);
            return InteractionResult.SUCCESS;
        });
    }

    @Override
    protected void attack(BlockState state, Level level, BlockPos pos, Player player) {
        if (level.getBlockEntity(pos) instanceof CrateBlockEntity crate && !crate.isSealed()) {
            player.sendOverlayMessage(Component.translatable("chat.industrialnexus.steelworks.crate_unsealed"));
        }
    }

    /** O saque pega o conteúdo pelo nome dinâmico das caixas de shulker, mas só do caixote lacrado ({@code drop_inv}). */
    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof CrateBlockEntity crate && crate.isSealed()) {
            params = params.withDynamicDrop(ShulkerBoxBlock.CONTENTS, output -> {
                for (int i = 0; i < crate.getContainerSize(); i++) output.accept(crate.getItem(i));
            });
        }
        // o caixote cheio não se veste (fatia 7ac)
        List<ItemStack> drops = super.getDrops(state, params);
        drops.forEach(net.industrialnexus.steelworks.item.CrateItem::updateEquippable);
        return drops;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
        return AbstractContainerMenu.getRedstoneSignalFromBlockEntity(level.getBlockEntity(pos));
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CrateBlockEntity(pos, state);
    }
}
