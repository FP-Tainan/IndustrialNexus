package net.industrialnexus.steelworks.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;
import net.industrialnexus.steelworks.item.tool.ConfigurableTool;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.component.TooltipDisplay;

/**
 * Protetor de ouvido ({@code EarmuffsItem}): na cabeça, ou preso num capacete, abafa os sons das categorias marcadas. Na
 * prancheta se marca o que abafar e o limiar de ruído; tinge-se como a armadura de couro.
 */
public class EarmuffsItem extends Item implements ConfigurableTool {
    /** {@code MIN_MULTIPLIER}: o som nunca cai abaixo de 5%. */
    public static final float MIN_MULTIPLIER = 0.05F;
    /** {@code MAX_REDUCTION}: o limiar de ruído vai até 95%. */
    public static final float MAX_REDUCTION = 0.95F;
    /** A cor de fábrica ({@code Color4.fromRGB(4746388)}). */
    public static final int DEFAULT_COLOUR = 0x486C94;
    /** {@code affectedSoundCategories}, na ordem das caixinhas. */
    public static final List<String> CATEGORIES = List.of("ambient", "weather", "record", "block", "neutral", "hostile", "player");

    public EarmuffsItem(Properties properties) {
        super(properties.stacksTo(1).equippable(EquipmentSlot.HEAD)
                .component(SWComponents.EARMUFF_DATA.get(), EarmuffData.DEFAULT)
                .component(DataComponents.DYED_COLOR, new DyedItemColor(DEFAULT_COLOUR))
                .component(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT.withHidden(DataComponents.DYED_COLOR, true)));
    }

    /** {@code EARMUFF_GETTERS}: o da cabeça, ou o que está preso no capacete. */
    public static ItemStack worn(LivingEntity entity) {
        ItemStack head = entity.getItemBySlot(EquipmentSlot.HEAD);
        if (head.getItem() instanceof EarmuffsItem) return head;
        ItemStack contained = head.get(SWComponents.CONTAINED_EARMUFF.get());
        return contained == null ? ItemStack.EMPTY : contained;
    }

    public static int colour(ItemStack stack) {
        return DyedItemColor.getOrDefault(stack, DEFAULT_COLOUR) & 0xFFFFFF;
    }

    /** {@code FontUtils.withAppendColoredColour}: «Cor: » em cinza e o código na própria cor. */
    public static Component colourLine(String key, int colour) {
        StringBuilder hex = new StringBuilder(Integer.toHexString(colour & 0xFFFFFF));
        while (hex.length() < 6) hex.insert(0, "0");
        return Component.translatable(key).withStyle(ChatFormatting.GRAY)
                .append(Component.literal("#" + hex.toString().toUpperCase(Locale.ROOT)).withStyle(style -> style.withColor(TextColor.fromRgb(colour))));
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(colourLine("desc.industrialnexus.steelworks.colour", colour(stack)));
    }

    public static EarmuffData data(ItemStack stack) {
        return stack.getOrDefault(SWComponents.EARMUFF_DATA.get(), EarmuffData.DEFAULT);
    }

    @Override
    public boolean canConfigure(ItemStack stack) {
        return true;
    }

    /** As caixinhas: quatro por coluna, colunas de 55 de largura. */
    @Override
    public List<BooleanOption> booleanOptions(ItemStack stack) {
        List<BooleanOption> options = new ArrayList<>();
        EarmuffData data = data(stack);
        for (int i = 0; i < CATEGORIES.size(); i++) {
            String category = CATEGORIES.get(i);
            options.add(new BooleanOption(category, 60 + i / 4 * 55, 32 + 10 * (i % 4), data.affectedCategories().contains(category)));
        }
        return options;
    }

    /** A barra mostra quanto o som cai (95% menos o volume que fica). */
    @Override
    public List<FloatOption> floatOptions(ItemStack stack) {
        return List.of(new FloatOption("reductionValue", 60, 20, MAX_REDUCTION - data(stack).volumeMod(), 0.0F, MAX_REDUCTION));
    }

    @Override
    public Component optionName(ItemStack stack, String name, boolean isFloat) {
        return Component.translatable(isFloat ? "gui.industrialnexus.steelworks.earmuffs.noisegate"
                : "gui.industrialnexus.steelworks.earmuffs.soundcategory." + name);
    }

    /**
     * {@code applyConfigOption}. A barra manda quanto o som cai, e o volume que fica é 95% menos isso; o IE guardava o
     * valor da barra direto como volume, e o protetor abafava menos quanto mais alto se punha o limiar.
     */
    @Override
    public void applyOption(ItemStack stack, String name, Object value) {
        EarmuffData old = data(stack);
        if (value instanceof Boolean on) {
            Set<String> categories = new HashSet<>(old.affectedCategories());
            if (on) categories.add(name);
            else categories.remove(name);
            stack.set(SWComponents.EARMUFF_DATA.get(), new EarmuffData(old.volumeMod(), categories));
        } else if (value instanceof Float reduction) {
            float clamped = Math.clamp(reduction, 0.0F, MAX_REDUCTION);
            stack.set(SWComponents.EARMUFF_DATA.get(), new EarmuffData(MAX_REDUCTION - clamped, old.affectedCategories()));
        }
    }

    /** {@code EarmuffData}: o volume que fica (10% de fábrica) e as categorias abafadas (todas de fábrica). */
    public record EarmuffData(float volumeMod, Set<String> affectedCategories) {
        public static final EarmuffData DEFAULT = new EarmuffData(0.1F, new LinkedHashSet<>(CATEGORIES));
        public static final Codec<EarmuffData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.FLOAT.fieldOf("volumeMod").forGetter(EarmuffData::volumeMod),
                Codec.STRING.listOf().<Set<String>>xmap(Set::copyOf, List::copyOf)
                        .fieldOf("affectedCategories").forGetter(EarmuffData::affectedCategories)
        ).apply(instance, EarmuffData::new));
        public static final StreamCodec<ByteBuf, EarmuffData> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.FLOAT, EarmuffData::volumeMod,
                ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()).<Set<String>>map(Set::copyOf, List::copyOf), EarmuffData::affectedCategories,
                EarmuffData::new);

        public EarmuffData {
            affectedCategories = Set.copyOf(affectedCategories);
        }
    }
}
