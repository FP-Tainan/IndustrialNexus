package net.industrialnexus.steelworks.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.industrialnexus.steelworks.entity.FluorescentTubeEntity;
import net.industrialnexus.steelworks.item.tool.ConfigurableTool;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Lâmpada fluorescente ({@code FluorescentTubeItem}): posta em cima de um bloco, fica de pé num suporte de ferro
 * ({@link FluorescentTubeEntity}) e acende no campo de uma bobina de Tesla. Na mão também acende, no choque ou no campo, e
 * apaga 35 tiques depois. A cor sai das três barras da prancheta.
 */
public class FluorescentTubeItem extends Item implements ConfigurableTool, ElectricEquipment {
    /** {@code LitState}: aceso com {@code strength} (de 0 a 1) por mais {@code time} tiques. */
    public record LitState(float strength, int time) {
        public static final Codec<LitState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.FLOAT.fieldOf("strength").forGetter(LitState::strength),
                Codec.INT.fieldOf("time").forGetter(LitState::time)
        ).apply(instance, LitState::new));
        public static final StreamCodec<ByteBuf, LitState> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.FLOAT, LitState::strength, ByteBufCodecs.VAR_INT, LitState::time, LitState::new);
    }

    /** A cor ({@code Color4}, sem a transparência, que é sempre 1), cada canal de 0 a 1. */
    public record Colour(float r, float g, float b) {
        public static final Colour WHITE = new Colour(1.0F, 1.0F, 1.0F);
        public static final Codec<Colour> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.FLOAT.fieldOf("r").forGetter(Colour::r),
                Codec.FLOAT.fieldOf("g").forGetter(Colour::g),
                Codec.FLOAT.fieldOf("b").forGetter(Colour::b)
        ).apply(instance, Colour::new));
        public static final StreamCodec<ByteBuf, Colour> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.FLOAT, Colour::r, ByteBufCodecs.FLOAT, Colour::g, ByteBufCodecs.FLOAT, Colour::b, Colour::new);

        /** {@code getRGBInt}: cada canal vezes {@code factor}, cortado para inteiro. */
        public int rgb(float factor) {
            return ((int) (this.r * factor * 255.0F) << 16) + ((int) (this.g * factor * 255.0F) << 8) + (int) (this.b * factor * 255.0F);
        }
    }

    /** Quantos tiques a lâmpada fica acesa depois do choque ou do campo. */
    public static final int LIT_TIME = 35;

    public FluorescentTubeItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    /** Em cima de um bloco, de pé, virada para onde o jogador olha. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (context.getClickedFace() != Direction.UP || player == null) return super.useOn(context);
        Level level = context.getLevel();
        if (!level.isClientSide()) {
            ItemStack stack = context.getItemInHand();
            Vec3 look = player.getLookAngle();
            float angle = (float) Math.toDegrees(Math.atan2(look.x, look.z));
            FluorescentTubeEntity tube = new FluorescentTubeEntity(level, stack.copy(), angle);
            Vec3 click = context.getClickLocation();
            tube.setPos(click.x, click.y + 1.5, click.z);
            level.addFreshEntity(tube);
            if (!player.getAbilities().instabuild) stack.shrink(1);
        }
        return InteractionResult.SUCCESS;
    }

    public static Colour colour(ItemStack stack) {
        return stack.getOrDefault(SWComponents.TUBE_COLOUR.get(), Colour.WHITE);
    }

    public static void setColour(ItemStack stack, Colour colour) {
        stack.set(SWComponents.TUBE_COLOUR.get(), colour);
    }

    public static boolean isLit(ItemStack stack) {
        return stack.has(SWComponents.TUBE_LIT.get());
    }

    public static void setLit(ItemStack stack, float strength) {
        stack.set(SWComponents.TUBE_LIT.get(), new LitState(Math.clamp(strength, 0.0F, 1.0F), LIT_TIME));
    }

    // ── ajuste na prancheta ─────────────────────────────────────────────────────────────────

    @Override
    public boolean canConfigure(ItemStack stack) {
        return true;
    }

    @Override
    public List<BooleanOption> booleanOptions(ItemStack stack) {
        return List.of();
    }

    @Override
    public List<FloatOption> floatOptions(ItemStack stack) {
        Colour colour = colour(stack);
        return List.of(new FloatOption("red", 60, 20, colour.r(), 0.0F, 1.0F),
                new FloatOption("green", 60, 40, colour.g(), 0.0F, 1.0F),
                new FloatOption("blue", 60, 60, colour.b(), 0.0F, 1.0F));
    }

    /** O IE escreve o nome cru da opção ({@code red}); aqui ele vem traduzido. */
    @Override
    public Component optionName(ItemStack stack, String name, boolean isFloat) {
        return Component.translatable("gui.industrialnexus.steelworks.colour." + name);
    }

    @Override
    public void applyOption(ItemStack stack, String name, Object value) {
        if (!(value instanceof Float channel)) return;
        Colour colour = colour(stack);
        colour = switch (name) {
            case "red" -> new Colour(channel, colour.g(), colour.b());
            case "green" -> new Colour(colour.r(), channel, colour.b());
            case "blue" -> new Colour(colour.r(), colour.g(), channel);
            default -> colour;
        };
        setColour(stack, colour);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(EarmuffsItem.colourLine("desc.industrialnexus.steelworks.colour", colour(stack).rgb(1.0F)));
    }

    // ── choque ──────────────────────────────────────────────────────────────────────────────

    /** Qualquer choque ou o campo da bobina acende ({@code setLit} com o nível da fonte; o campo, abaixo de 0, dá 0). */
    @Override
    public void onStrike(ItemStack equipped, EquipmentSlot slot, LivingEntity owner, Map<String, Object> cache, Strike strike) {
        setLit(equipped, strike.level);
    }

    /** Apaga sozinha: um tique a menos de cada vez, no servidor. */
    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, @Nullable EquipmentSlot slot) {
        LitState state = stack.get(SWComponents.TUBE_LIT.get());
        if (state == null) return;
        if (state.time() > 1) stack.set(SWComponents.TUBE_LIT.get(), new LitState(state.strength(), state.time() - 1));
        else stack.remove(SWComponents.TUBE_LIT.get());
    }
}
