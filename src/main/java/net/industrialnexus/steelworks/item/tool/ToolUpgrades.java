package net.industrialnexus.steelworks.item.tool;

import java.util.HashMap;
import java.util.Map;

import com.mojang.serialization.Codec;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * O que as melhorias postas na prancheta dão à ferramenta ({@code UpgradeData} do IE), por efeito. Os efeitos de sim
 * ou não valem 1 quando presentes; os de número guardam a soma.
 */
public record ToolUpgrades(Map<String, Float> values) {
    // os efeitos do IE ({@code UpgradeEffect}) que as ferramentas já portadas leem
    /** Pressurized Air Tank: a furadeira trabalha debaixo d'água. */
    public static final String WATERPROOF = "waterproof";
    /** Advanced Lubrication System: a ponta só se gasta uma vez em quatro. */
    public static final String OILED = "oiled";
    /** Rock Softening Acid: Fortuna III. */
    public static final String FORTUNE = "fortune";
    public static final String SPEED = "speed";
    public static final String DAMAGE = "damage";
    public static final String CAPACITY = "capacity";
    /** Bocal focado do lança-químicos: menos espalhamento, mais alcance. */
    public static final String FOCUS = "focus";
    /** Multitanque do lança-químicos: não convive com o tanque grande. */
    public static final String MULTITANK = "multitank";
    /** Aljava de lâminas: a serra circular leva duas lâminas de reserva. */
    public static final String SPAREBLADES = "spareblades";
    /** Revólver: o multiplicador da espera entre disparos (1 sem nada; as qualidades das peças mudam). */
    public static final String COOLDOWN = "cooldown";
    /** Revólver: o multiplicador do barulho do disparo (1 sem nada). */
    public static final String NOISE = "noise";
    /** Revólver: a sorte de quem o segura. */
    public static final String LUCK = "luck";
    /** Revólver: câmaras a mais no tambor (o carregador estendido dá 6). */
    public static final String BULLETS = "bullets";
    /** Revólver: o dano do golpe (a baioneta). */
    public static final String MELEE = "melee";
    /** Revólver: os tubos elétricos atordoam quem leva o tiro. */
    public static final String ELECTRO = "electro";
    /** A mira de precisão. */
    public static final String SCOPE = "scope";
    /** Motor de alto torque do gancho: o multiplicador da inclinação (1 sem nada, 0,5 com ele). */
    public static final String SLOPE = "slope_modifier";
    /** Empunhadura isolada do gancho: o choque do fio não passa. */
    public static final String INSULATED = "insulated";
    /** Ganchos de impacto pesado: o golpe de quem cai fere como a maça. */
    public static final String MACE = "mace";
    /** O clarão do escudo; o valor é o que falta da recarga ({@code Cooldown}). */
    public static final String FLASH = "flash";
    /** O choque do escudo; o valor é o que falta da recarga. */
    public static final String SHOCK = "shock";
    /**
     * A luva magnética do escudo; o valor é a casa de onde ela tirou o escudo, ou -1 ({@code PrevSlot}). O eletroímã
     * portátil da mochila é o mesmo efeito do IE, sempre em -1.
     */
    public static final String MAGNET = "prevSlot";
    /** A antena de carga da mochila acumuladora. */
    public static final String ANTENNA = "antenna";
    /** O carregador por indução da mochila. */
    public static final String INDUCTION = "induction";
    /** A bobina de Tesla em miniatura da mochila. */
    public static final String TESLA = "tesla";

    public static final ToolUpgrades EMPTY = new ToolUpgrades(Map.of());
    public static final Codec<ToolUpgrades> CODEC = Codec.unboundedMap(Codec.STRING, Codec.FLOAT).xmap(ToolUpgrades::new, ToolUpgrades::values);
    public static final StreamCodec<ByteBuf, ToolUpgrades> STREAM_CODEC = ByteBufCodecs.<ByteBuf, String, Float, Map<String, Float>>map(
            HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.FLOAT).map(ToolUpgrades::new, ToolUpgrades::values);

    public ToolUpgrades {
        values = Map.copyOf(values);
    }

    public boolean has(String effect) {
        return this.values.containsKey(effect);
    }

    public float getFloat(String effect) {
        return this.values.getOrDefault(effect, 0.0F);
    }

    public int getInt(String effect) {
        return (int) getFloat(effect);
    }

    public boolean isEmpty() {
        return this.values.isEmpty();
    }

    /** Este efeito somado ao que já havia (as melhorias que se acumulam). */
    public ToolUpgrades add(String effect, float value) {
        Map<String, Float> out = new HashMap<>(this.values);
        out.merge(effect, value, Float::sum);
        return new ToolUpgrades(out);
    }

    /** Este efeito com este valor, por cima do que havia ({@code with(efeito, valor)} do IE). */
    public ToolUpgrades set(String effect, float value) {
        Map<String, Float> out = new HashMap<>(this.values);
        out.put(effect, value);
        return new ToolUpgrades(out);
    }

    /** Este efeito ligado (os de sim ou não). */
    public ToolUpgrades with(String effect) {
        Map<String, Float> out = new HashMap<>(this.values);
        out.put(effect, 1.0F);
        return new ToolUpgrades(out);
    }
}
