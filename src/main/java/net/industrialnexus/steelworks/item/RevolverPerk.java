package net.industrialnexus.steelworks.item;

import java.text.DecimalFormat;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.DoubleBinaryOperator;
import java.util.function.DoublePredicate;
import java.util.function.DoubleFunction;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;

/**
 * As qualidades de um revólver ({@code RevolverItem.RevolverPerk} do IE): cadência, barulho e sorte. Vêm nas peças
 * achadas ou compradas e se juntam na montagem; o nome da peça ganha um adjetivo por qualidade e a cor da raridade.
 */
public enum RevolverPerk implements StringRepresentable {
    COOLDOWN(f -> f > 1.0, f -> prefixed((1.0 - f) * 100.0), (l, r) -> l * r, 1.0, -0.75, -0.05),
    NOISE(f -> f > 1.0, f -> prefixed((f - 1.0) * 100.0), (l, r) -> l * r, 1.0, -0.9, -0.1),
    LUCK(f -> f < 0.0, f -> prefixed(f * 100.0), Double::sum, 0.0, 3.0, 0.5);

    public static final Codec<RevolverPerk> CODEC = StringRepresentable.fromEnum(RevolverPerk::values);
    public static final StreamCodec<ByteBuf, RevolverPerk> STREAM_CODEC = ByteBufCodecs.idMapper(i -> values()[i], RevolverPerk::ordinal);
    /** {@code NUMBERFORMAT_PREFIXED}: sempre com o sinal, sem casas. */
    private static final DecimalFormat PREFIXED = new DecimalFormat("+#;-#");
    /** {@code Lib.RARITY_MASTERWORK}: a obra-prima, em dourado. */
    public static final ChatFormatting MASTERWORK = ChatFormatting.GOLD;

    private final DoublePredicate isBad;
    private final DoubleFunction<String> format;
    private final DoubleBinaryOperator concat;
    private final double median;
    private final double deviation;
    private final double luckScale;

    RevolverPerk(DoublePredicate isBad, DoubleFunction<String> format, DoubleBinaryOperator concat, double median, double deviation,
                 double luckScale) {
        this.isBad = isBad;
        this.format = format;
        this.concat = concat;
        this.median = median;
        this.deviation = deviation;
        this.luckScale = luckScale;
    }

    private static String prefixed(double value) {
        synchronized (PREFIXED) {
            return PREFIXED.format(value);
        }
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** A linha da dica: o valor, em vermelho se for ruim, em azul se for bom. */
    public Component display(double value) {
        return Component.translatable("desc.industrialnexus.revolver.perk." + getSerializedName(), this.format.apply(value))
                .withStyle(this.isBad.test(value) ? ChatFormatting.RED : ChatFormatting.BLUE);
    }

    /** Juntar duas peças: cadência e barulho se multiplicam, a sorte se soma. */
    public double concat(double left, double right) {
        return this.concat.applyAsDouble(left, right);
    }

    /** Quantos níveis acima ou abaixo do comum ({@code dTier}): ±3 no extremo do desvio. */
    private double tier(double value) {
        return (value - this.median) / this.deviation * 3.0;
    }

    /** {@code getFormattedName}: um adjetivo por qualidade, e a cor da raridade pela média. */
    public static Component formattedName(Component name, Map<RevolverPerk, Double> perks) {
        MutableComponent out = name.copy();
        for (Map.Entry<RevolverPerk, Double> entry : perks.entrySet()) {
            double dTier = entry.getKey().tier(entry.getValue());
            int tier = (int) Math.clamp(dTier < 0.0 ? Math.floor(dTier) : Math.ceil(dTier), -3.0, 3.0);
            if (tier == 0) tier = 1;
            out = Component.translatable("desc.industrialnexus.revolver.perk." + entry.getKey().getSerializedName() + ".tier" + tier, out);
        }
        return out.withStyle(rarity(perks));
    }

    /** {@code calculateTier}: de 0 a 5, pela soma dos níveis. */
    public static int rarityTier(Map<RevolverPerk, Double> perks) {
        double average = 0.0;
        for (Map.Entry<RevolverPerk, Double> entry : perks.entrySet()) average += entry.getKey().tier(entry.getValue());
        return (int) Math.ceil(Math.clamp(average + 3.0, 0.0, 6.0) / 6.0 * 5.0);
    }

    private static ChatFormatting rarity(Map<RevolverPerk, Double> perks) {
        return switch (rarityTier(perks)) {
            case 2 -> ChatFormatting.YELLOW;
            case 3 -> ChatFormatting.AQUA;
            case 4 -> ChatFormatting.LIGHT_PURPLE;
            case 5 -> MASTERWORK;
            default -> ChatFormatting.WHITE;
        };
    }

    /** {@code generateLuckInfluencedDouble}: sorteado dentro do desvio, puxado pela sorte, com duas casas. */
    public double generate(RandomSource random, boolean bad, float luck) {
        double number = random.nextDouble() * this.deviation;
        if (bad) number = -number;
        number += this.luckScale * luck;
        number = this.deviation < 0.0 ? Math.max(number, this.deviation) : Math.min(number, this.deviation);
        return (int) ((this.median + number) * 100.0) / 100.0;
    }

    /** {@code generatePerkSet}: uma qualidade boa sorteada e a sorte ruim (se a boa for a sorte, as duas se fundem). */
    public static Map<RevolverPerk, Double> generateSet(RandomSource random, float luck) {
        RevolverPerk good = values()[random.nextInt(values().length)];
        double value = good.generate(random, false, luck);
        EnumMap<RevolverPerk, Double> perks = new EnumMap<>(RevolverPerk.class);
        if (good == LUCK) value = (value + LUCK.generate(random, true, luck)) / 2.0;
        else perks.put(LUCK, LUCK.generate(random, true, luck));
        perks.put(good, value);
        return perks;
    }
}
