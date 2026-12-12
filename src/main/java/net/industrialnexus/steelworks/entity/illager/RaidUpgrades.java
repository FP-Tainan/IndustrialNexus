package net.industrialnexus.steelworks.entity.illager;

import java.util.List;
import java.util.function.Supplier;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.registry.SWEntities;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.entity.raid.Raider;

/**
 * Os ataques dos engenheiros ({@code EventHandler.onMobSpawn} do IE): quando um invasor entra num ataque e alguém ali
 * tem a conquista de matar um invasor com as armas do IE, o invasor pode dar lugar a um illager do IE — metade dos
 * saqueadores vira Fuzileiro, um em dez vindicadores Baluarte e um em três Comando, um em cinco devastadores Baluarte e um
 * em três invocadores Comando. O novo herda a liderança e a onda, e o velho sai do ataque sem entrar no mundo.
 */
public final class RaidUpgrades {
    /** A conquista {@code main/kill_illager} do IE, sem aba (o Steelworks não tem a árvore de conquistas do IE). */
    public static final Identifier KILL_ILLAGER = Steelworks.id("steelworks/kill_illager");

    private record Upgrade(EntityType<?> type, Supplier<? extends EntityType<? extends Raider>> replacement, float chance) {
        boolean shouldUpgrade(Raider target) {
            return this.type == target.getType() && target.getRandom().nextFloat() <= this.chance;
        }
    }

    private static final List<Upgrade> UPGRADES = List.of(
            new Upgrade(EntityTypes.PILLAGER, SWEntities.FUSILIER, 0.5F),
            new Upgrade(EntityTypes.VINDICATOR, SWEntities.BULWARK, 0.1F),
            new Upgrade(EntityTypes.VINDICATOR, SWEntities.COMMANDO, 0.33F),
            new Upgrade(EntityTypes.RAVAGER, SWEntities.BULWARK, 0.2F),
            new Upgrade(EntityTypes.EVOKER, SWEntities.COMMANDO, 0.33F));

    private RaidUpgrades() {}

    /** {@code canTriggerEngineerRaid}: o jogador está no ataque e tem a conquista. */
    private static boolean canTrigger(Raid raid, ServerPlayer player) {
        ServerLevel level = player.level();
        AdvancementHolder advancement = level.getServer().getAdvancements().get(KILL_ILLAGER);
        return level.getRaidAt(player.blockPosition()) == raid && advancement != null && player.getAdvancements().getOrStartProgress(advancement).isDone();
    }

    /**
     * Chamado pelo ataque no lugar de pôr o invasor no mundo. Devolve verdadeiro se o invasor deu lugar a outro (ou a
     * dois: como no IE, o vindicador pode virar Baluarte e Comando de uma vez) e não deve entrar.
     */
    public static boolean upgrade(Raid raid, ServerLevel level, Raider raider) {
        if (raider instanceof EngineerIllager || !raider.hasActiveRaid()) return false;
        if (level.players().stream().noneMatch(player -> canTrigger(raid, player))) return false;
        boolean replaced = false;
        for (Upgrade upgrade : UPGRADES) {
            if (!upgrade.shouldUpgrade(raider)) continue;
            int wave = raider.getWave();
            // como no IE, o bloco do invasor já posto no lugar: o novo nasce um bloco mais alto e cai
            BlockPos pos = raider.blockPosition();
            Raider replacement = upgrade.replacement().get().create(level, EntitySpawnReason.EVENT);
            if (replacement == null) continue;
            if (raider.isPatrolLeader() && replacement.canBeLeader()) {
                replacement.setPatrolLeader(true);
                raid.setLeader(wave, replacement);
            }
            raid.joinRaid(level, wave, replacement, pos, false);
            raid.removeFromRaid(level, raider, true);
            replaced = true;
        }
        // o que não entrou fica marcado como removido: o ataque não monta ninguém num devastador que não existe
        if (replaced) raider.discard();
        return replaced;
    }
}
