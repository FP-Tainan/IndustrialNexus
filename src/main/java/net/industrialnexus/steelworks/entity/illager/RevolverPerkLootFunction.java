package net.industrialnexus.steelworks.entity.illager;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.item.RevolverPerk;
import net.industrialnexus.steelworks.item.RevolverPerks;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.ValidationContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/**
 * {@code RevolverperkLootFunction} ({@code immersiveengineering:revolverperk}): a peça de revólver que o Comando deixa
 * sai com qualidades sorteadas pela sorte de quem rola, como a do espingardeiro.
 */
public class RevolverPerkLootFunction extends LootItemConditionalFunction {
    public static final MapCodec<RevolverPerkLootFunction> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> commonFields(i).apply(i, RevolverPerkLootFunction::new));

    private RevolverPerkLootFunction(Optional<Holder<LootItemCondition>> condition) {
        super(condition);
    }

    public static void register() {
        Registry.register(BuiltInRegistries.LOOT_FUNCTION_TYPE, Steelworks.id("revolverperk"), MAP_CODEC);
    }

    @Override
    public MapCodec<RevolverPerkLootFunction> codec() {
        return MAP_CODEC;
    }

    @Override
    protected void validateCustom(ValidationContext context) {
    }

    @Override
    public ItemStack run(ItemStack stack, LootContext context) {
        stack.set(SWComponents.REVOLVER_PERKS.get(), new RevolverPerks(RevolverPerk.generateSet(context.getRandom(), context.getLuck())));
        return stack;
    }
}
