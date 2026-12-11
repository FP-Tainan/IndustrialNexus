package net.industrialnexus.steelworks.world;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.industrialnexus.steelworks.effect.SWEffects;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Os blocos que não deixam monstro nascer por perto ({@code SpawnInterdictionHandler} do IE): a lanterna elétrica acesa
 * e, depois, o holofote. Só conta o nascimento natural ({@code NaturalSpawner}, pelo {@code NaturalSpawnerMixin}); o
 * gerador de monstros e o ovo continuam valendo, como no IE ({@code getSpawner() == null}).
 */
public final class SpawnInterdiction {
    private SpawnInterdiction() {}

    /** {@code ISpawnInterdiction}: o raio ao quadrado (0 quando desligado). */
    public interface Interdictor {
        double interdictionRangeSquared();
    }

    private static final Map<ResourceKey<Level>, Set<BlockEntity>> TILES = new HashMap<>();

    public static void register() {
        ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((entity, level) -> {
            // só guarda a referência: consultar o mundo aqui trava o servidor no carregamento do chunk
            if (entity instanceof Interdictor) TILES.computeIfAbsent(level.dimension(), key -> new LinkedHashSet<>()).add(entity);
        });
        ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register((entity, level) -> {
            Set<BlockEntity> set = TILES.get(level.dimension());
            if (set != null) set.remove(entity);
        });
        ServerLevelEvents.UNLOAD.register((server, level) -> TILES.remove(level.dimension()));
    }

    /**
     * {@code onEnderTeleport}: o enderman e o shulker não se teleportam atordoados (a bobina de Tesla) nem na distância
     * de algum bloco aceso.
     */
    public static boolean teleportBlocked(LivingEntity entity) {
        if (!(entity.level() instanceof ServerLevel level)) return false;
        return entity.hasEffect(SWEffects.stunned()) || blocked(level, entity);
    }

    /** {@code onEnderTeleport} com o destino: também não passa através de concreto com chumbo. */
    public static boolean teleportBlocked(LivingEntity entity, Vec3 target) {
        return teleportBlocked(entity) || leadedBetween(entity, target);
    }

    /**
     * {@code checkForLeadedBlocks}: algum bloco de concreto com chumbo (só o bloco inteiro, como no IE; a laje e a escada
     * não contam) no caminho dos olhos até o destino, pelo {@code Raytracer} do IE (a forma de colisão de cada bloco).
     */
    public static boolean leadedBetween(LivingEntity entity, Vec3 target) {
        Level level = entity.level();
        if (level.isClientSide()) return false;
        for (net.minecraft.core.BlockPos pos : Raytracer.rayTrace(entity.getEyePosition(), target, level)) {
            if (level.getBlockState(pos).is(SWBlocks.CONCRETE_LEADED.get())) return true;
        }
        return false;
    }

    /** {@code shouldCancel}: um monstro na distância de algum bloco aceso não nasce. */
    public static boolean blocked(ServerLevel level, Entity entity) {
        if (entity.getType().getCategory() != MobCategory.MONSTER) return false;
        Set<BlockEntity> set = TILES.get(level.dimension());
        if (set == null) return false;
        Iterator<BlockEntity> it = set.iterator();
        while (it.hasNext()) {
            BlockEntity tile = it.next();
            if (tile.isRemoved() || tile.getLevel() != level) {
                it.remove();
                continue;
            }
            if (!level.isLoaded(tile.getBlockPos())) continue;
            if (Vec3.atCenterOf(tile.getBlockPos()).distanceToSqr(entity.position()) <= ((Interdictor) tile).interdictionRangeSquared()) return true;
        }
        return false;
    }
}
