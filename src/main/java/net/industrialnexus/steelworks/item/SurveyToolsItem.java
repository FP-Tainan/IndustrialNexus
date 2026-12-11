package net.industrialnexus.steelworks.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.mineral.MineralVein;
import net.industrialnexus.steelworks.mineral.Minerals;
import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ColumnPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;

import java.util.ArrayList;
import java.util.List;

/**
 * Ferramentas de prospecção mineral ({@code SurveyToolsItem} do IE): segurando sobre rocha ou terra por 50 tiques,
 * sorteiam um dos veios da coluna e contam dele — a primeira vez, só o nome; a segunda, para que lado fica o centro;
 * da terceira em diante, também a distância. As pistas ficam no item, por veio, e um ponto a menos de 4 blocos de
 * outro já anotado não conta.
 */
public class SurveyToolsItem extends Item {
    /** {@code IETags.surveyToolTargets}. */
    public static final TagKey<Block> TARGETS = TagKey.create(Registries.BLOCK, Steelworks.id("survey_tool_targets"));
    public static final int USE_TIME = 50;

    public SurveyToolsItem(Properties properties) {
        super(properties.durability(300));
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.BOW;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return USE_TIME;
    }

    /** {@code onItemUseFirst}: só começa sobre um bloco do rótulo. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;
        if (!context.getLevel().getBlockState(context.getClickedPos()).is(TARGETS)) {
            player.sendOverlayMessage(Component.translatable("chat.industrialnexus.steelworks.survey.wrong_block"));
            return InteractionResult.FAIL;
        }
        player.startUsingItem(context.getHand());
        return InteractionResult.CONSUME;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!(entity instanceof ServerPlayer player)) return stack;
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.NONE);
        survey(stack, player, hit.getBlockPos());
        return stack;
    }

    /** A leitura em {@code pos}: a pista no bate-papo, anotada no item, com o som de página e um ponto de desgaste. */
    public static void survey(ItemStack stack, ServerPlayer player, BlockPos pos) {
        ServerLevel level = player.level();
        MineralVein vein = Minerals.randomVein(level, pos);
        if (vein == null || vein.mineral() == null) {
            player.sendOverlayMessage(Component.translatable("chat.industrialnexus.steelworks.survey.no_vein"));
            return;
        }
        List<Hint> oldHints = hints(stack, level.dimension(), vein.pos());
        for (Hint hint : oldHints) {
            int dx = hint.x() - pos.getX(), dz = hint.z() - pos.getZ();
            if (dx * dx + dz * dz < 16) {
                player.sendOverlayMessage(Component.translatable("chat.industrialnexus.steelworks.survey.too_close"));
                return;
            }
        }
        Component name = Component.translatable(SWRecipes.MineralMix.translationKey(vein.mineralId()));
        float toX = vein.pos().x() - pos.getX(), toZ = vein.pos().z() - pos.getZ();
        Component response;
        if (toX == 0 && toZ == 0) {
            response = Component.translatable("chat.industrialnexus.steelworks.survey.hint.center", name);
        } else {
            double angle = Math.toDegrees(Math.atan2(toZ, toX));
            int segment = (int) ((angle + 270) % 360 / 45);
            Component direction = Component.translatable("chat.industrialnexus.steelworks.survey.direction." + segment);
            response = switch (oldHints.size()) {
                case 0 -> Component.translatable("chat.industrialnexus.steelworks.survey.hint.1", name);
                case 1 -> Component.translatable("chat.industrialnexus.steelworks.survey.hint.2", name, direction);
                default -> Component.translatable("chat.industrialnexus.steelworks.survey.hint.3", name,
                        Math.round(Math.sqrt(toX * toX + toZ * toZ)), direction);
            };
        }
        player.sendSystemMessage(response);
        addHint(stack, level.dimension(), vein.pos(), new Hint(pos.getX(), pos.getZ(), response));
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOOK_PAGE_TURN, SoundSource.NEUTRAL, 1,
                1 + (level.getRandom().nextFloat() - level.getRandom().nextFloat()) * 0.4F);
        stack.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
    }

    /** {@code getVeinData}: as pistas já anotadas do veio. */
    public static List<Hint> hints(ItemStack stack, ResourceKey<Level> dimension, ColumnPos vein) {
        for (VeinEntry entry : stack.getOrDefault(SWComponents.SURVEY_DATA.get(), List.<VeinEntry>of())) {
            if (entry.x() == vein.x() && entry.z() == vein.z() && entry.level().equals(dimension)) return entry.hinted();
        }
        return List.of();
    }

    /** {@code addHintedPosition}. */
    public static void addHint(ItemStack stack, ResourceKey<Level> dimension, ColumnPos vein, Hint hint) {
        List<VeinEntry> entries = new ArrayList<>(stack.getOrDefault(SWComponents.SURVEY_DATA.get(), List.<VeinEntry>of()));
        boolean found = false;
        for (int i = 0; i < entries.size(); i++) {
            VeinEntry entry = entries.get(i);
            if (entry.x() == vein.x() && entry.z() == vein.z() && entry.level().equals(dimension)) {
                List<Hint> hinted = new ArrayList<>(entry.hinted());
                hinted.add(hint);
                entries.set(i, new VeinEntry(entry.x(), entry.z(), entry.level(), List.copyOf(hinted)));
                found = true;
                break;
            }
        }
        if (!found) entries.add(new VeinEntry(vein.x(), vein.z(), dimension, List.of(hint)));
        stack.set(SWComponents.SURVEY_DATA.get(), List.copyOf(entries));
    }

    /** Um ponto prospectado e a pista que ele deu ({@code HintedPosition}). */
    public record Hint(int x, int z, Component text) {
        public static final Codec<Hint> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.fieldOf("x").forGetter(Hint::x),
                Codec.INT.fieldOf("z").forGetter(Hint::z),
                ComponentSerialization.CODEC.fieldOf("hint_text").forGetter(Hint::text)
        ).apply(i, Hint::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, Hint> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Hint::x, ByteBufCodecs.VAR_INT, Hint::z, ComponentSerialization.STREAM_CODEC, Hint::text, Hint::new);
    }

    /** As pistas de um veio ({@code VeinEntry}): o centro e a dimensão dele. */
    public record VeinEntry(int x, int z, ResourceKey<Level> level, List<Hint> hinted) {
        public static final Codec<VeinEntry> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.fieldOf("x").forGetter(VeinEntry::x),
                Codec.INT.fieldOf("z").forGetter(VeinEntry::z),
                ResourceKey.codec(Registries.DIMENSION).fieldOf("level").forGetter(VeinEntry::level),
                Hint.CODEC.listOf().fieldOf("hinted").forGetter(VeinEntry::hinted)
        ).apply(i, VeinEntry::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, VeinEntry> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, VeinEntry::x, ByteBufCodecs.VAR_INT, VeinEntry::z,
                ResourceKey.streamCodec(Registries.DIMENSION), VeinEntry::level,
                Hint.STREAM_CODEC.apply(ByteBufCodecs.list()), VeinEntry::hinted, VeinEntry::new);
    }
}
