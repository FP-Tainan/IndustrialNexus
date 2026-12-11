package net.industrialnexus.steelworks.wire;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.DyeColor;

/**
 * As cores dos 16 canais de redstone. Na 26.4 o {@code DyeColor} já não traz RGB; ficam aqui os valores da 1.21 que o
 * IE usa: a cor de tinta ({@code getTextureDiffuseColor}, a da faixa do conector), a de texto ({@code getTextColor},
 * a dos botões da tela) e a de fogos ({@code getFireworkColor}, a dos cabos do quadro de interruptores).
 */
public final class ChannelColors {
    private static final int[] DIFFUSE = {0xF9FFFE, 0xF9801D, 0xC74EBD, 0x3AB3DA, 0xFED83D, 0x80C71F, 0xF38BAA, 0x474F52,
            0x9D9D97, 0x169C9C, 0x8932B8, 0x3C44AA, 0x835432, 0x5E7C16, 0xB02E26, 0x1D1D21};
    private static final int[] TEXT = {0xFFFFFF, 0xFF681F, 0xFF00FF, 0x9AC0CD, 0xFFFF00, 0xBFFF00, 0xFF69B4, 0x808080,
            0xD3D3D3, 0x00FFFF, 0xA020F0, 0x0000FF, 0x8B4513, 0x00FF00, 0xFF0000, 0x000000};
    private static final int[] FIREWORK = {0xF0F0F0, 0xEB8844, 0xC354CD, 0x6689D3, 0xDECF2A, 0x41CD34, 0xD88198, 0x434343,
            0xABABAB, 0x287697, 0x7B2FBE, 0x253192, 0x51301A, 0x3B511A, 0xB3312C, 0x1E1B1B};

    private ChannelColors() {
    }

    public static int diffuse(DyeColor color) {
        return DIFFUSE[color.getId()];
    }

    public static int text(DyeColor color) {
        return TEXT[color.getId()];
    }

    public static int firework(DyeColor color) {
        return FIREWORK[color.getId()];
    }

    /** {@code Lib.getRedstoneColorComponent}: um quadradinho na cor do canal e o nome dele (o preto, um pouco mais claro). */
    public static MutableComponent name(DyeColor color) {
        Style style = Style.EMPTY.withColor(color == DyeColor.BLACK ? 0x2D2C38 : diffuse(color));
        return Component.empty().append(Component.literal("█ ").withStyle(style)).append(Component.translatable("color.minecraft." + color.getName()));
    }
}
