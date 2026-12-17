package net.industrialnexus.storage.item;

import net.industrialnexus.storage.world.MeteoriteStore;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/**
 * Bússola de Meteorito: usada na mão, diz a distância e o rumo do meteorito mais perto, até 2048 blocos. Só conhece
 * os meteoritos que caíram depois que ela existe no mundo, e só o mundo comum tem meteoritos.
 */
public class MeteoriteCompassItem extends Item {
    public static final int RANGE = 2048;
    private static final String[] HEADINGS = {"s", "sw", "w", "nw", "n", "ne", "e", "se"};

    public MeteoriteCompassItem(Properties properties) {
        super(properties);
    }

    /** O rumo de {@code from} até {@code target} em oito pontos: "n", "ne", "e"... (sul é +z, leste é +x). */
    public static String heading(BlockPos from, BlockPos target) {
        double angle = Math.toDegrees(Math.atan2(-(target.getX() - from.getX()), target.getZ() - from.getZ()));
        return HEADINGS[Math.floorMod(Math.round((float) angle / 45.0F), 8)];
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        BlockPos from = player.blockPosition();
        BlockPos target = server.dimension() == Level.OVERWORLD ? MeteoriteStore.of(server).nearest(from, RANGE) : null;
        if (target == null) {
            player.sendOverlayMessage(Component.translatable("message.industrialnexus.meteorite_compass.none"));
        } else {
            int distance = (int) Math.round(Math.sqrt(from.distSqr(new BlockPos(target.getX(), from.getY(), target.getZ()))));
            player.sendOverlayMessage(distance < 8 ? Component.translatable("message.industrialnexus.meteorite_compass.here")
                    : Component.translatable("message.industrialnexus.meteorite_compass.found", distance,
                            Component.translatable("message.industrialnexus.meteorite_compass." + heading(from, target))));
        }
        return InteractionResult.SUCCESS;
    }
}
