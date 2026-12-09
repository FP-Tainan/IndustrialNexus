package net.industrialnexus.machines.util;

import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.UUID;

/**
 * Jogador falso das máquinas ({@code IFFakePlayer}, nome "[IM]"): quebra, planta e clica em blocos. Quebrar passa
 * pelo evento do Fabric, então mods de proteção de terreno são respeitados.
 */
public final class IMFakePlayer {
    private static final GameProfile PROFILE = new GameProfile(UUID.fromString("ec5b5875-ebb5-4b47-833b-0de37ac9e6d7"), "[IM]");

    private IMFakePlayer() {}

    public static FakePlayer get(ServerLevel level) {
        return FakePlayer.get(level, PROFILE);
    }

    /** Jogador falso parado no centro de {@code pos}. */
    public static FakePlayer get(ServerLevel level, BlockPos pos) {
        FakePlayer player = get(level);
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        return player;
    }

    /** Se a máquina pode quebrar o bloco (não é ar, nem inquebrável, e nenhuma proteção cancelou). */
    public static boolean canBreak(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.getDestroySpeed(level, pos) < 0) return false;
        return PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(level, get(level, pos), pos, state, level.getBlockEntity(pos));
    }

    /** Drops do bloco como se o jogador falso quebrasse com a mão vazia. */
    public static List<ItemStack> drops(ServerLevel level, BlockPos pos, BlockState state) {
        return drops(level, pos, state, ItemStack.EMPTY);
    }

    /** Drops com uma ferramenta (o addon de fortuna dá uma picareta encantada). */
    public static List<ItemStack> drops(ServerLevel level, BlockPos pos, BlockState state, ItemStack tool) {
        return Block.getDrops(state, level, pos, level.getBlockEntity(pos), get(level, pos), tool);
    }
}
