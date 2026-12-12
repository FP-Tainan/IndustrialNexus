package net.industrialnexus.steelworks.wire;

import net.industrialnexus.energy.api.EnergyNode;
import net.industrialnexus.energy.api.EnergySource;
import net.industrialnexus.energy.fabric.EnergyNetworkManager;
import net.industrialnexus.energy.grid.EnergyNetwork;
import net.industrialnexus.energy.grid.GridVertex;
import net.industrialnexus.steelworks.Steelworks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * O que os fios fazem ao mundo em volta ({@code WireCollisions} e {@code WireDamageHandler} do IE): o bloco posto no
 * caminho corta o fio, e o fio desencapado com energia dá choque em quem encosta.
 */
public final class WireHazards {
    /** {@code immersiveengineering:wire_shock}. */
    public static final ResourceKey<DamageType> WIRE_SHOCK = ResourceKey.create(Registries.DAMAGE_TYPE, Steelworks.id("wire_shock"));

    private WireHazards() {}

    // ── bloco no caminho ({@code blocksBreakWires}) ─────────────────────────────────────────────
    /**
     * {@code notifyBlockUpdate}: um bloco com colisão posto (com aviso aos vizinhos) numa casa por onde passa um fio, e
     * que barra o pedaço que está nela, corta o fio; o rolo cai no primeiro vizinho que é ar. Casas com uma ponta do
     * fio não contam.
     */
    public static void blockUpdated(ServerLevel level, BlockPos pos, BlockState state, int flags) {
        if ((flags & Block.UPDATE_NEIGHBORS) == 0) return;
        if (state.getCollisionShape(level, pos).isEmpty()) return;
        WireNetwork network = WireNetwork.get(level);
        List<WireCollisions.Segment> segments = network.collisions().at(pos);
        if (segments.isEmpty()) return;
        Map<Connection, BlockPos> toBreak = new LinkedHashMap<>();
        for (WireCollisions.Segment segment : segments) {
            Connection connection = segment.connection();
            if (toBreak.containsKey(connection)) continue;
            Vec3 start = connection.worldStart();
            Vec3 end = Vec3.atLowerCornerOf(connection.endB().pos()).add(connection.offsetB());
            if (inBlock(start, pos) || inBlock(end, pos)) continue;
            if (!CatenaryTracer.prevents(level, pos, state, segment.from(), segment.to())) continue;
            BlockPos drop = pos;
            for (Direction direction : Direction.values()) {
                if (level.isEmptyBlock(pos.relative(direction))) {
                    drop = pos.relative(direction);
                    break;
                }
            }
            toBreak.put(connection, drop);
        }
        for (Map.Entry<Connection, BlockPos> entry : toBreak.entrySet()) {
            // {@code removeAndDropConnection}
            if (!network.remove(entry.getKey())) continue;
            if (level.getGameRules().get(GameRules.BLOCK_DROPS)) {
                BlockPos at = entry.getValue();
                level.addFreshEntity(new ItemEntity(level, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5,
                        new ItemStack(entry.getKey().type().coil())));
            }
        }
    }

    /** {@code Utils.isVecInBlock} com folga de 0,001. */
    private static boolean inBlock(Vec3 vec, BlockPos pos) {
        double eps = 0.001;
        return vec.x >= pos.getX() - eps && vec.x <= pos.getX() + 1 + eps
                && vec.y >= pos.getY() - eps && vec.y <= pos.getY() + 1 + eps
                && vec.z >= pos.getZ() - eps && vec.z <= pos.getZ() + 1 + eps;
    }

    // ── choque ({@code enableWireDamage}) ───────────────────────────────────────────────────
    /**
     * A cada tique: quem está vivo e encosta num fio desencapado (a caixa dele, crescida pelo raio do fio, toca a
     * curva) leva o dano do IE, {@code fator · energia / transferRate · 8}, com a energia que os geradores da rede do
     * fio oferecem, até o que o fio leva. Quem é invulnerável (criativo, espectador) não leva. O choque gasta essa
     * energia dos geradores e empurra a vítima para trás.
     */
    public static void tick(ServerLevel level) {
        WireNetwork network = WireNetwork.get(level);
        if (network.all().isEmpty()) return;
        for (Connection connection : List.copyOf(network.all())) {
            WireType type = connection.type();
            if (!type.shocking()) continue;
            if (!level.isLoaded(connection.endA().pos()) || !level.isLoaded(connection.endB().pos())) continue;
            WireCollisions.Path path = network.collisions().path(connection);
            if (path == null) continue;
            double radius = type.damageRadius();
            List<LivingEntity> near = level.getEntitiesOfClass(LivingEntity.class, path.bounds().inflate(radius + 1.0),
                    entity -> entity.isAlive() && !(entity instanceof Player player && player.getAbilities().invulnerable));
            if (near.isEmpty()) continue;
            List<EnergySource> sources = null;
            long available = 0;
            for (LivingEntity entity : near) {
                if (!path.touches(entity.getBoundingBox().inflate(radius))) continue;
                if (sources == null) {
                    sources = sources(level, network.conductor(connection), connection.endA().pos());
                    for (EnergySource source : sources) available += Math.max(0, source.availablePower());
                    available = Math.min(available, type.transferRate() * 100L);
                }
                if (available <= 0) break;
                float damage = type.damageFactor() * available / (type.transferRate() * 100.0F) * 8.0F;
                if (damage <= 0.0F) break;
                // o que a vítima veste pode mudar o choque: o traje de Faraday inteiro o anula
                damage = net.industrialnexus.steelworks.item.ElectricEquipment.strike(entity, damage, type.electricLevel(), true);
                if (damage <= 0.0F) continue;
                if (entity.hurtServer(level, level.damageSources().source(WIRE_SHOCK), damage)) {
                    Vec3 look = entity.getLookAngle();
                    knockbackNoSource(entity, damage / 10.0, look.x, look.z);
                    for (EnergySource source : sources) source.drawPower(Math.max(0, source.availablePower()));
                    available = 0;
                }
            }
        }
    }

    /** Os geradores da rede do Craft Energy em que está o fio. */
    private static List<EnergySource> sources(ServerLevel level, EnergyNode wire, BlockPos pos) {
        List<EnergySource> found = new ArrayList<>();
        for (EnergyNetwork<Long> network : EnergyNetworkManager.get(level).networksAt(pos)) {
            boolean contains = false;
            for (GridVertex<Long> vertex : network.vertices()) {
                if (vertex.node() == wire) {
                    contains = true;
                    break;
                }
            }
            if (!contains) continue;
            for (GridVertex<Long> vertex : network.vertices()) {
                if (vertex.node() instanceof EnergySource source) found.add(source);
            }
            break;
        }
        return found;
    }

    /** {@code ApiUtils.knockbackNoSource}. */
    private static void knockbackNoSource(LivingEntity entity, double strength, double xRatio, double zRatio) {
        entity.needsSync = true;
        Vec3 old = entity.getDeltaMovement();
        Vec3 add = new Vec3(xRatio, 0.0, zRatio).normalize().scale(strength);
        entity.setDeltaMovement(old.x / 2.0 - add.x, entity.onGround() ? Math.min(0.4, old.y / 2.0 + strength) : old.y, old.z / 2.0 - add.z);
    }
}
