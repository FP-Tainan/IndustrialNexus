package net.industrialnexus.steelworks.entity;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import net.industrialnexus.nexus.mixin.LevelExplosionAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A explosão do barril de pólvora ({@code DirectionalMiningExplosion} do IE). Antes de explodir ela olha a esfera de raio
 * 7 em volta: se está enterrada (metade da esfera cheia) num furo (pouco espaço vazio, e nada mais duro que a pedra em
 * quantidade), ela é de desmonte — cratera de raio 3,2 que quebra até resistência 25 e mais duas esferas de raio 4
 * seguindo o furo, que abrem o túnel; se está enterrada sem furo, quebra até a pedra num raio de 3 e o abalo vai a 11; na
 * superfície, a cratera é de 2 e só quebra terra e areia (até 1,75), mas o abalo vai a 16 e derruba o que é fraco (até
 * 0,4: grama, folhas, vidro). Tudo o que quebra cai inteiro, sem a perda das explosões comuns, e quem está perto leva
 * muito mais dano e empurrão que da TNT.
 * <p>
 * Na 26.4 a explosão do jogo não deixa trocar a escolha de blocos, então a conta é feita aqui; os blocos quebram pelo
 * mesmo caminho da explosão do jogo ({@code onExplosionHit}, que pega a TNT e os barris ao lado), com uma explosão do
 * jogo de raio 8 só como contexto.
 */
public final class DirectionalMiningExplosion {
    public static final float SIZE = 8.0F;
    private static final int SCAN = 7;
    private static final float BLASTING_LENGTH = 80.0F;
    private static final float SUBSURFACE_LENGTH = 175.0F;
    private static final int THIRD_VOLUME = 714;
    private static final float MAX_SHOCKWAVE_RESISTANCE = 0.4F;
    private static final float MAX_SURFACE_RESISTANCE = 1.75F;
    private static final float MAX_SUBSURFACE_RESISTANCE = 6.0F;
    private static final float MAX_BLASTING_RESISTANCE = 25.0F;
    private static final float BLASTING_SHAPING_RESISTANCE = 10000.0F;
    private static final int BASE_DAMAGE = 192;

    public enum Mode { BLASTING, SUBSURFACE, SURFACE }

    /** O que a explosão faria: o modo, o bloco do centro, os blocos a quebrar e o raio do abalo (que dá o dano). */
    public record Plan(Mode mode, BlockPos center, Set<BlockPos> toBlow, float shockwave) {}

    private DirectionalMiningExplosion() {}

    /**
     * O bloco do centro, com o arredondamento do IE: em y, o mais perto; em x e z, o de baixo de {@code c - 0.5}. O IE
     * trunca em direção a zero, o que nas coordenadas negativas pega o bloco do lado; aqui é o chão, igual dos dois lados.
     */
    public static BlockPos centerBlock(Vec3 center) {
        return new BlockPos(Mth.floor(center.x - 0.5), (int) (center.y > 0.0 ? center.y + 0.5 : center.y - 0.5), Mth.floor(center.z - 0.5));
    }

    /** O contexto: uma explosão do jogo de raio 8 que quebra sem perda, para a resistência, o dano e o saque. */
    public static ServerExplosion context(ServerLevel level, @org.jetbrains.annotations.Nullable Entity source, Vec3 center) {
        DamageSource damage = level.damageSources().explosion(source, source == null ? null : Explosion.getIndirectSourceEntity(source));
        return new ServerExplosion(level, source, damage, null, center, SIZE, false, Explosion.BlockInteraction.DESTROY);
    }

    /** Só a conta, sem mexer no mundo (as provas olham o plano numa arena pequena demais para o abalo da superfície). */
    public static Plan plan(ServerLevel level, Explosion context, BlockPos center, RandomSource random) {
        int totalBlocks = 0;
        float totalResistance = 0.0F;
        Vec3 weaknesses = Vec3.ZERO;
        Vec3 blastWeaknesses = Vec3.ZERO;
        for (int x = -SCAN; x <= SCAN; x++) {
            for (int y = -SCAN; y <= SCAN; y++) {
                for (int z = -SCAN; z <= SCAN; z++) {
                    double length = Math.sqrt(x * x + y * y + z * z);
                    if (length > SCAN) continue;
                    BlockPos pos = center.offset(x, y, z);
                    BlockState state = level.getBlockState(pos);
                    FluidState fluid = level.getFluidState(pos);
                    if (!state.isAir() || !fluid.isEmpty()) {
                        totalResistance += state.getBlock().getExplosionResistance() + fluid.getExplosionResistance();
                        totalBlocks++;
                    }
                    if (state.canBeReplaced() && fluid.isEmpty()) {
                        Vec3 weakness = new Vec3(x == 0 ? 0.0 : 1.0 / x, y == 0 ? 0.0 : 1.0 / y, z == 0 ? 0.0 : 1.0 / z);
                        weaknesses = weaknesses.add(weakness);
                        if (length < 5.0) blastWeaknesses = blastWeaknesses.add(weakness);
                    }
                }
            }
        }
        Vec3 step = blastWeaknesses.scale((5.0 - Math.sqrt(blastWeaknesses.length() / 8.0)) / blastWeaknesses.length());
        Set<BlockPos> toBlow = new LinkedHashSet<>();
        if (weaknesses.length() < BLASTING_LENGTH && totalBlocks >= THIRD_VOLUME && totalResistance <= BLASTING_SHAPING_RESISTANCE) {
            staged(level, context, center, step, 3.2F, 3.2F, MAX_BLASTING_RESISTANCE, true, toBlow, random);
            return new Plan(Mode.BLASTING, center, toBlow, 3.2F);
        } else if (weaknesses.length() < SUBSURFACE_LENGTH && totalBlocks >= THIRD_VOLUME) {
            staged(level, context, center, null, 3.0F, 11.0F, MAX_SUBSURFACE_RESISTANCE, false, toBlow, random);
            return new Plan(Mode.SUBSURFACE, center, toBlow, 11.0F);
        }
        staged(level, context, center, null, 2.0F, 16.0F, MAX_SURFACE_RESISTANCE, false, toBlow, random);
        return new Plan(Mode.SURFACE, center, toBlow, 16.0F);
    }

    private static void staged(ServerLevel level, Explosion context, BlockPos center, Vec3 step, float crater, float shockwave, float resistance,
                               boolean blasting, Set<BlockPos> toBlow, RandomSource random) {
        int shock = (int) shockwave;
        for (int x = -shock; x <= shock; x++) {
            for (int y = -shock; y <= shock; y++) {
                for (int z = -shock; z <= shock; z++) {
                    double length = Math.sqrt(x * x + y * y + z * z);
                    if (length < crater - 0.9F) schedule(level, center.offset(x, y, z), resistance, 0.0F, toBlow, random);
                    else if (length < crater) schedule(level, center.offset(x, y, z), resistance, 0.1F, toBlow, random);
                    else if (length < shock) schedule(level, center.offset(x, y, z), MAX_SHOCKWAVE_RESISTANCE, 0.0F, toBlow, random);
                }
            }
        }
        if (!blasting) return;
        // o desmonte: duas esferas mais fundas seguindo o furo, a primeira a um passo e a segunda a dois
        sphere(level, center.offset((int) step.x, (int) step.y, (int) step.z), (int) (crater * 1.25F), resistance, toBlow, random);
        sphere(level, center.offset((int) step.x * 2, (int) step.y * 2, (int) step.z * 2), (int) (crater * 1.5F), resistance, toBlow, random);
    }

    private static void sphere(ServerLevel level, BlockPos center, int radius, float resistance, Set<BlockPos> toBlow, RandomSource random) {
        for (int x = -radius; x <= radius; x++) {
            for (int y = -radius; y <= radius; y++) {
                for (int z = -radius; z <= radius; z++) {
                    int length = (int) Math.sqrt(x * x + y * y + z * z);
                    if (length < radius - 0.9F) schedule(level, center.offset(x, y, z), resistance, 0.0F, toBlow, random);
                    else if (length < radius) schedule(level, center.offset(x, y, z), resistance, 0.1F, toBlow, random);
                }
            }
        }
    }

    private static void schedule(ServerLevel level, BlockPos pos, float resistance, float chance, Set<BlockPos> toBlow, RandomSource random) {
        BlockState state = level.getBlockState(pos);
        if (!state.isAir() && state.getBlock().getExplosionResistance() <= resistance && random.nextFloat() > chance) toBlow.add(pos);
    }

    /** Explode no lugar do barril aceso: dano e empurrão, os blocos, e o estrondo para quem está a menos de 64 blocos. */
    public static void detonate(ServerLevel level, Entity source) {
        Vec3 center = source.position();
        ServerExplosion context = context(level, source, center);
        Plan plan = plan(level, context, centerBlock(center), level.getRandom());
        hurtEntities(level, context, source, plan);
        level.gameEvent(source, GameEvent.EXPLODE, center);
        breakBlocks(level, context, plan.toBlow());
        ClientboundExplodePacket packet = new ClientboundExplodePacket(center, 5.0F, plan.toBlow().size(), Optional.of(ParticleTypes.EXPLOSION_EMITTER),
                Optional.of(SoundEvents.GENERIC_EXPLODE), LevelExplosionAccessor.industrialnexus$blockParticles());
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(center) < 4096.0) player.connection.send(packet);
        }
    }

    /** O dano do IE: cai com o quadrado da distância a partir de 192 vezes o cubo da intensidade (o abalo sobre 8). */
    private static void hurtEntities(ServerLevel level, ServerExplosion context, Entity source, Plan plan) {
        float intensity = plan.shockwave() / 8.0F;
        int shock = (int) plan.shockwave();
        BlockPos c = plan.center();
        AABB box = new AABB(c.getX() - shock, c.getY() - shock, c.getZ() - shock, c.getX() + shock, c.getY() + shock, c.getZ() + shock);
        Vec3 center = context.center();
        for (Entity entity : level.getEntities(source, box)) {
            if (entity.ignoreExplosion(context) || entity instanceof ItemEntity) continue;
            double x = entity.getX() - center.x;
            double y = entity.getY() + entity.getBbHeight() / 2.0F - center.y;
            double z = entity.getZ() - center.z;
            float length = (float) Math.sqrt(x * x + y * y + z * z);
            if (length >= intensity * 8.0F) continue;
            float damage = intensity * intensity * intensity / (length * length) * BASE_DAMAGE;
            double knockback = entity instanceof LivingEntity living
                    ? Math.sqrt(damage * (1.0 - living.getAttributeValue(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE)))
                    : damage;
            entity.hurtServer(level, context.getDamageSource(), damage);
            if (entity.isPushedByExplosions()) {
                entity.pushFromExplosion(new Vec3(Math.clamp(x / length * knockback, -5.0, 5.0), Math.clamp(y / length * knockback, -5.0, 5.0),
                        Math.clamp(z / length * knockback, -5.0, 5.0)));
            }
            entity.onExplosionHit(source);
        }
    }

    /** Como a explosão do jogo: em ordem embaralhada, e os itens iguais juntados num monte só (até 16 por monte). */
    private static void breakBlocks(ServerLevel level, ServerExplosion context, Set<BlockPos> toBlow) {
        List<BlockPos> blocks = new ArrayList<>(toBlow);
        for (int i = blocks.size() - 1; i > 0; i--) {
            int j = level.getRandom().nextInt(i + 1);
            BlockPos swap = blocks.get(i);
            blocks.set(i, blocks.get(j));
            blocks.set(j, swap);
        }
        List<Pile> piles = new ArrayList<>();
        for (BlockPos pos : blocks) {
            level.getBlockState(pos).onExplosionHit(level, pos, context, (stack, at) -> {
                for (Pile pile : piles) {
                    pile.merge(stack);
                    if (stack.isEmpty()) return;
                }
                piles.add(new Pile(at, stack));
            });
        }
        for (Pile pile : piles) Block.popResource(level, pile.pos, pile.stack);
    }

    private static final class Pile {
        private final BlockPos pos;
        private ItemStack stack;

        private Pile(BlockPos pos, ItemStack stack) {
            this.pos = pos;
            this.stack = stack;
        }

        private void merge(ItemStack input) {
            if (ItemEntity.areMergable(this.stack, input)) this.stack = ItemEntity.merge(this.stack, input, 16);
        }
    }
}
