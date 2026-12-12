package net.industrialnexus.steelworks.fluid;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Poção líquida ({@code PotionFluid} do IE): um fluido só, que leva a poção no componente de poção do jogo e o tipo de
 * frasco (comum, de arremesso ou persistente) num componente próprio. Não tem bloco: só vive em tanques, canos e no
 * balde de poção.
 */
public class PotionFluid extends Fluid {
    public PotionFluid(Fluid.Properties properties) {
        super(properties);
    }

    /**
     * {@code getFluidStackForType}: a poção como fluido, com o tipo de frasco. A água (ou nenhuma poção) é a água do
     * jogo, em qualquer frasco.
     */
    public static FluidVariant variant(Optional<Holder<Potion>> type, BottleType bottle) {
        if (type.isEmpty() || type.get().is(Potions.WATER)) return FluidVariant.of(Fluids.WATER);
        return FluidVariant.of(SWFluids.POTION.get(), DataComponentPatch.builder()
                .set(DataComponents.POTION_CONTENTS, new PotionContents(type.get()))
                .set(SWComponents.POTION_BOTTLE_TYPE.get(), bottle)
                .build());
    }

    /** {@code getType}: a poção do fluido, ou a água. */
    public static Holder<Potion> type(FluidVariant variant) {
        return variant.getComponents().getOrDefault(DataComponents.POTION_CONTENTS, new PotionContents(Potions.WATER)).potion().orElse(Potions.WATER);
    }

    public static BottleType bottle(FluidVariant variant) {
        return variant.getComponents().getOrDefault(SWComponents.POTION_BOTTLE_TYPE.get(), BottleType.REGULAR);
    }

    /**
     * {@code PotionHelper.getFluidIngredientForType}: o que a receita pede, comparado por
     * {@code SWRecipes.fluidMatches}. A água comum é a água do jogo; o resto, a poção líquida com aquela poção e aquele
     * frasco — também a água de arremesso e a persistente, que nunca existem como fluido (no IE essas receitas também
     * nunca servem).
     */
    public static FluidVariant ingredient(Holder<Potion> type, BottleType bottle) {
        if (type.is(Potions.WATER) && bottle == BottleType.REGULAR) return FluidVariant.of(Fluids.WATER);
        return FluidVariant.of(SWFluids.POTION.get(), DataComponentPatch.builder()
                .set(DataComponents.POTION_CONTENTS, new PotionContents(type))
                .set(SWComponents.POTION_BOTTLE_TYPE.get(), bottle)
                .build());
    }

    /** {@code Utils.deriveFluidStack}: o que tem componente de poção vira 250 CL dela, no frasco do item. */
    public static Optional<FluidVariant> fromItem(ItemStack stack) {
        PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
        if (contents == null) return Optional.empty();
        return Optional.of(variant(contents.potion(), BottleType.fromItem(stack)));
    }

    /**
     * {@code PotionFluidType.getDescription}: o nome da poção pelo frasco ("Poção Arremessável de Força"). Sem a poção
     * (as telas que só recebem o número do fluido), só «Poção».
     */
    public static Component name(FluidVariant variant) {
        PotionContents contents = variant.get(DataComponents.POTION_CONTENTS);
        if (contents == null) return Component.translatable("fluid.industrialnexus.potion");
        return contents.getName(bottle(variant).bottleItem().getDescriptionId() + ".effect.");
    }

    /** {@code addInformation}: os efeitos, com força e duração, e de que mod a poção vem. */
    public static void addInformation(FluidVariant variant, Consumer<Component> tooltip) {
        PotionContents contents = variant.get(DataComponents.POTION_CONTENTS);
        if (contents == null) return;
        List<MobEffectInstance> effects = new ArrayList<>();
        contents.forEachEffect(effects::add, 1.0F);
        if (effects.isEmpty()) {
            tooltip.accept(Component.translatable("effect.none").withStyle(ChatFormatting.GRAY));
        } else {
            for (MobEffectInstance instance : effects) {
                var line = Component.translatable(instance.getDescriptionId());
                if (instance.getAmplifier() > 0) line.append(" ").append(Component.translatable("potion.potency." + instance.getAmplifier()));
                if (instance.getDuration() > 20) {
                    line.append(" (").append(net.minecraft.world.effect.MobEffectUtil.formatDuration(instance, 1.0F, 20.0F)).append(")");
                }
                tooltip.accept(line.withStyle(instance.getEffect().value().getCategory().getTooltipFormatting()));
            }
        }
        contents.potion().flatMap(Holder::unwrapKey).map(ResourceKey::identifier).ifPresent(id -> tooltip.accept(
                Component.translatable("desc.industrialnexus.steelworks.potion_mod", modName(id.getNamespace())).withStyle(ChatFormatting.DARK_GRAY)));
    }

    /** {@code Utils.getModName}. */
    private static String modName(String modId) {
        return net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer(modId).map(mod -> mod.getMetadata().getName()).orElse(modId);
    }

    @Override
    protected boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, FluidState other, Direction direction) {
        return true;
    }

    @Override
    protected Vec3 getFlow(BlockGetter level, BlockPos pos, FluidState fluidState) {
        return Vec3.ZERO;
    }

    @Override
    public int getTickDelay(LevelReader level) {
        return 0;
    }

    @Override
    protected float getExplosionResistance() {
        return 0.0F;
    }

    @Override
    public float getHeight(FluidState fluidState, BlockGetter level, BlockPos pos) {
        return 0.0F;
    }

    @Override
    public float getOwnHeight(FluidState fluidState) {
        return 0.0F;
    }

    @Override
    protected BlockState createLegacyBlock(FluidState fluidState) {
        return Blocks.AIR.defaultBlockState();
    }

    @Override
    public boolean isSource(FluidState fluidState) {
        return true;
    }

    @Override
    public boolean isFalling(FluidState fluidState) {
        return false;
    }

    @Override
    public int getAmount(FluidState fluidState) {
        return 0;
    }

    @Override
    public VoxelShape getShape(FluidState state, BlockGetter level, BlockPos pos) {
        return Shapes.empty();
    }

    /** {@code PotionBottleType}: o frasco de que a poção veio ou para onde vai. */
    public enum BottleType implements StringRepresentable {
        REGULAR(Items.POTION),
        SPLASH(Items.SPLASH_POTION),
        LINGERING(Items.LINGERING_POTION);

        public static final Codec<BottleType> CODEC = StringRepresentable.fromEnum(BottleType::values);
        public static final StreamCodec<ByteBuf, BottleType> STREAM_CODEC = ByteBufCodecs.idMapper(i -> values()[i], Enum::ordinal);

        private final Item bottleItem;

        BottleType(Item bottleItem) {
            this.bottleItem = bottleItem;
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        /** {@code fromItem}: o de arremesso e o persistente pelo item; o resto é comum. */
        public static BottleType fromItem(ItemStack stack) {
            if (stack.is(Items.LINGERING_POTION)) return LINGERING;
            return stack.is(Items.SPLASH_POTION) ? SPLASH : REGULAR;
        }

        public Item bottleItem() {
            return this.bottleItem;
        }
    }
}
