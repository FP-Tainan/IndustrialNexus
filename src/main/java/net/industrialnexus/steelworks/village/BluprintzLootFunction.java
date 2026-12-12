package net.industrialnexus.steelworks.village;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.industrialnexus.steelworks.Steelworks;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.ValidationContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

import java.util.List;
import java.util.Optional;

/**
 * {@code BluprintzLootFunction} ({@code immersiveengineering:secret_bluprintz}): a brincadeira dos baús das casas — uma
 * em oito plantas sai com nome e descrição de prêmio. No IE o texto é fixo em inglês; aqui é traduzido.
 */
public class BluprintzLootFunction extends LootItemConditionalFunction {
    public static final MapCodec<BluprintzLootFunction> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> commonFields(i).apply(i, BluprintzLootFunction::new));

    private BluprintzLootFunction(Optional<Holder<LootItemCondition>> condition) {
        super(condition);
    }

    public static void register() {
        Registry.register(BuiltInRegistries.LOOT_FUNCTION_TYPE, Steelworks.id("secret_bluprintz"), MAP_CODEC);
    }

    @Override
    public MapCodec<BluprintzLootFunction> codec() {
        return MAP_CODEC;
    }

    @Override
    protected void validateCustom(ValidationContext context) {
    }

    @Override
    public ItemStack run(ItemStack stack, LootContext context) {
        stack.set(DataComponents.CUSTOM_NAME, Component.translatable("desc." + Steelworks.MODID + ".bluprintz"));
        stack.set(DataComponents.LORE, new ItemLore(List.of(Component.translatable("desc." + Steelworks.MODID + ".bluprintz.congratulations"),
                Component.translatable("desc." + Steelworks.MODID + ".bluprintz.easter_egg"))));
        return stack;
    }
}
