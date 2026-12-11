package net.industrialnexus.steelworks.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.industrialnexus.steelworks.block.entity.CoresampleBlockEntity;
import net.industrialnexus.steelworks.mineral.Minerals;
import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.text.DecimalFormat;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Testemunho de sondagem ({@code CoresampleItem} do IE): o que a sonda viu numa coluna — cada veio com a parte dele na
 * amostra, a saturação e o rendimento que ainda se espera, a dimensão, o lugar e há quanto tempo. Agachado, põe-se no
 * chão, num suporte de madeira.
 */
public class CoresampleItem extends Item {
    /** O mundo do cliente, para a dica (o contexto da dica do 26.4 não tem mundo); nulo no servidor. */
    public static Supplier<@Nullable Level> clientLevel = () -> null;

    public CoresampleItem(Properties properties) {
        super(properties.component(SWComponents.CORESAMPLE.get(), Data.EMPTY));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        info(stack.getOrDefault(SWComponents.CORESAMPLE.get(), Data.EMPTY), tooltip, ChatFormatting.GRAY, clientLevel.get(), true, true);
    }

    /** {@code getCoresampleInfo}: as linhas da dica, e (sem rendimento nem data) as do testemunho posto. */
    public static void info(Data data, Consumer<Component> list, ChatFormatting base, @Nullable Level level, boolean showYield, boolean showTimestamp) {
        if (level == null) return;
        DecimalFormat percent = new DecimalFormat("0.00");
        if (!data.veins().isEmpty()) {
            for (VeinSample vein : data.veins()) {
                list.accept(Component.literal(percent.format(vein.percentage() * 100) + "% ")
                        .append(Component.translatable(SWRecipes.MineralMix.translationKey(vein.mineral()))).withStyle(base));
                if (!showYield) continue;
                list.accept(Component.literal("  ").append(Component.translatable("desc.industrialnexus.steelworks.coresample.saturation",
                        percent.format(vein.saturation() * 100))).withStyle(ChatFormatting.DARK_GRAY));
                MutableComponent yield = Component.literal("  ");
                if (Minerals.YIELD == 0) {
                    yield.append(Component.translatable("desc.industrialnexus.steelworks.coresample.infinite"));
                } else {
                    SWRecipes.MineralMix mix = SWRecipes.mineral(vein.mineral());
                    int left = Minerals.YIELD - vein.depletion();
                    if (mix != null) left = (int) (left * (1 - mix.failChance()));
                    yield.append(Component.translatable("desc.industrialnexus.steelworks.coresample.yield", left));
                }
                list.accept(yield.withStyle(ChatFormatting.DARK_GRAY));
            }
        } else {
            list.accept(Component.translatable("desc.industrialnexus.steelworks.coresample.no_mineral").withStyle(base));
        }
        list.accept(dimensionName(data.position().dimension()).withStyle(base));
        list.accept(Component.translatable("desc.industrialnexus.steelworks.coresample.pos", data.position().x(), data.position().z()).withStyle(base));
        if (showTimestamp) {
            long age = level.getGameTime() - data.timestamp();
            if (age < 0) {
                list.accept(Component.translatable("desc.industrialnexus.steelworks.coresample.future").withStyle(ChatFormatting.RED));
            } else {
                list.accept(Component.translatable("desc.industrialnexus.steelworks.coresample.timestamp", age(age)).withStyle(base));
            }
        }
    }

    /** O nome da dimensão: o IE tira o "the_" e põe maiúsculas; aqui, traduzido quando é das três do jogo. */
    private static MutableComponent dimensionName(ResourceKey<Level> dimension) {
        String path = dimension.identifier().getPath();
        String plain = path.toLowerCase(java.util.Locale.ROOT).startsWith("the_") ? path.substring(4) : path;
        StringBuilder camel = new StringBuilder();
        for (String word : plain.split("_")) {
            if (!word.isEmpty()) camel.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return Component.translatableWithFallback("desc.industrialnexus.steelworks.dimension." + path, camel.toString());
    }

    /** {@code TimestampFormat.DHM}: dias, horas e minutos de jogo (um dia são 24 horas reais de tiques). */
    public static Component age(long ticks) {
        long[] cuts = {1_728_000, 72_000, 1_200};
        String[] keys = {"day", "hour", "minute"};
        MutableComponent out = Component.empty();
        boolean any = false;
        for (int i = 0; i < cuts.length; i++) {
            if (ticks < cuts[i]) continue;
            out.append(Component.translatable("desc.industrialnexus.steelworks.time." + keys[i], Long.toString(ticks / cuts[i])));
            ticks %= cuts[i];
            any = true;
        }
        return any ? out : Component.translatable("desc.industrialnexus.steelworks.time.minute", "0");
    }

    /** Agachado, põe o testemunho no chão, virado para quem pôs. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !player.isShiftKeyDown()) return super.useOn(context);
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction side = context.getClickedFace();
        BlockPlaceContext place = new BlockPlaceContext(context);
        if (!level.getBlockState(pos).canBeReplaced(place)) pos = pos.relative(side);
        ItemStack stack = context.getItemInHand();
        if (stack.isEmpty() || !player.mayUseItemAt(pos, side, stack) || !level.getBlockState(pos).canBeReplaced(place)) return InteractionResult.FAIL;
        BlockState state = SWBlocks.CORESAMPLE.get().defaultBlockState()
                .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, player.getDirection().getOpposite());
        if (level.setBlock(pos, state, Block.UPDATE_ALL)) {
            if (level.getBlockEntity(pos) instanceof CoresampleBlockEntity sample) sample.setSample(stack.getOrDefault(SWComponents.CORESAMPLE.get(), Data.EMPTY));
            var sound = state.getSounds(level);
            BlockPos at = pos;
            sound.placeSound().ifPresent(event -> level.playSound(player, at, event.value(), SoundSource.BLOCKS, (sound.volume() + 1) / 2, sound.pitch() * 0.8F));
            stack.shrink(1);
        }
        return InteractionResult.SUCCESS;
    }

    /** A dimensão e a coluna onde a sonda tirou a amostra ({@code SamplePosition}). */
    public record Position(ResourceKey<Level> dimension, int x, int z) {
        public static final Codec<Position> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceKey.codec(Registries.DIMENSION).fieldOf("dimension").forGetter(Position::dimension),
                Codec.INT.fieldOf("x").forGetter(Position::x),
                Codec.INT.fieldOf("z").forGetter(Position::z)
        ).apply(i, Position::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, Position> STREAM_CODEC = StreamCodec.composite(
                ResourceKey.streamCodec(Registries.DIMENSION), Position::dimension, ByteBufCodecs.VAR_INT, Position::x,
                ByteBufCodecs.VAR_INT, Position::z, Position::new);
        public static final Position NONE = new Position(Level.OVERWORLD, 0, 0);
    }

    /**
     * Um veio na amostra ({@code VeinSample}): o quanto já se tirou dele, a saturação (um menos a chance de rejeito ali)
     * e a parte dele no peso da coluna.
     */
    public record VeinSample(Identifier mineral, int depletion, double saturation, double percentage) {
        public static final Codec<VeinSample> CODEC = RecordCodecBuilder.create(i -> i.group(
                Identifier.CODEC.fieldOf("mineral").forGetter(VeinSample::mineral),
                Codec.INT.fieldOf("depletion").forGetter(VeinSample::depletion),
                Codec.DOUBLE.fieldOf("saturation").forGetter(VeinSample::saturation),
                Codec.DOUBLE.fieldOf("percentage").forGetter(VeinSample::percentage)
        ).apply(i, VeinSample::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, VeinSample> STREAM_CODEC = StreamCodec.composite(
                Identifier.STREAM_CODEC, VeinSample::mineral, ByteBufCodecs.VAR_INT, VeinSample::depletion,
                ByteBufCodecs.DOUBLE, VeinSample::saturation, ByteBufCodecs.DOUBLE, VeinSample::percentage, VeinSample::new);
    }

    /** O que vai no item ({@code ItemData}). */
    public record Data(Position position, List<VeinSample> veins, long timestamp) {
        public static final Codec<Data> CODEC = RecordCodecBuilder.create(i -> i.group(
                Position.CODEC.fieldOf("position").forGetter(Data::position),
                VeinSample.CODEC.listOf().fieldOf("veins").forGetter(Data::veins),
                Codec.LONG.fieldOf("timestamp").forGetter(Data::timestamp)
        ).apply(i, Data::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, Data> STREAM_CODEC = StreamCodec.composite(
                Position.STREAM_CODEC, Data::position, VeinSample.STREAM_CODEC.apply(ByteBufCodecs.list()), Data::veins,
                ByteBufCodecs.VAR_LONG, Data::timestamp, Data::new);
        public static final Data EMPTY = new Data(Position.NONE, List.of(), 0);
    }
}
