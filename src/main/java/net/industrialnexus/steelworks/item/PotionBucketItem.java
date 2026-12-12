package net.industrialnexus.steelworks.item;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.FullItemFluidStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.base.InsertionOnlyStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.industrialnexus.steelworks.fluid.PotionFluid;
import net.industrialnexus.steelworks.fluid.SWFluids;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.Optional;

/**
 * Balde de poção ({@code PotionBucketItem} do IE): leva um balde de poção líquida comum. Não se bebe nem se derrama;
 * só se esvazia em tanques e máquinas. O balde vazio enche dele num tanque de poção.
 */
public class PotionBucketItem extends Item {
    public PotionBucketItem(Properties properties) {
        super(properties.stacksTo(1).component(DataComponents.POTION_CONTENTS, PotionContents.EMPTY));
    }

    /** {@code forPotion}: a água é o balde de água do jogo. */
    public static ItemStack forPotion(@Nullable Holder<Potion> type) {
        if (type == null || type.is(Potions.WATER)) return new ItemStack(Items.WATER_BUCKET);
        ItemStack result = new ItemStack(SWItems.POTION_BUCKET.get());
        result.set(DataComponents.POTION_CONTENTS, new PotionContents(type));
        return result;
    }

    /** {@code getName}: «Balde de Poção de Força», pelo nome da poção comum. */
    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable(getDescriptionId(), potionName(stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).potion()));
    }

    private static Component potionName(Optional<Holder<Potion>> potion) {
        return new PotionContents(potion, Optional.empty(), java.util.List.of(), Optional.empty()).getName(Items.POTION.getDescriptionId() + ".effect.");
    }

    /**
     * O que o IE registra: a aba de comidas e bebidas leva um balde de cada poção, menos a água, pela ordem do nome; o
     * tanque do balde; e o balde vazio enchendo de poção ({@code PotionFluidType.getBucket}).
     */
    public static void register() {
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FOOD_AND_DRINKS).register(PotionBucketItem::fillCreativeTab);
        FluidStorage.ITEM.registerForItems((stack, context) -> {
            if (!context.getItemVariant().isOf(SWItems.POTION_BUCKET.get())) return null;
            PotionContents contents = context.getItemVariant().getComponents().getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
            FluidVariant fluid = PotionFluid.variant(contents.potion(), PotionFluid.BottleType.REGULAR);
            return new FullItemFluidStorage(context, Items.BUCKET, fluid, FluidConstants.BUCKET);
        }, SWItems.POTION_BUCKET.get());
        FluidStorage.combinedItemApiProvider(Items.BUCKET).register(EmptyBucket::new);
    }

    /** {@code fillCreativeTab}. */
    private static void fillCreativeTab(CreativeModeTab.Output output) {
        BuiltInRegistries.POTION.listElements()
                .filter(potion -> !potion.is(Potions.WATER))
                .sorted(Comparator.comparing(potion -> potionName(Optional.of(potion)).getString()))
                .forEach(potion -> output.accept(forPotion(potion)));
    }

    /**
     * O balde vazio recebendo poção líquida: um balde inteiro vira o balde daquela poção, de qualquer frasco (o balde
     * só guarda a poção, como o do IE). Só a poção; os outros fluidos são do balde do Fabric.
     */
    private record EmptyBucket(ContainerItemContext context) implements InsertionOnlyStorage<FluidVariant> {
        @Override
        public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            StoragePreconditions.notBlankNotNegative(resource, maxAmount);
            if (!resource.isOf(SWFluids.POTION.get()) || maxAmount < FluidConstants.BUCKET) return 0;
            if (!this.context.getItemVariant().isOf(Items.BUCKET)) return 0;
            ItemStack filled = forPotion(PotionFluid.type(resource));
            if (this.context.exchange(ItemVariant.of(filled), 1, transaction) == 1) return FluidConstants.BUCKET;
            return 0;
        }

        @Override
        public java.util.Iterator<net.fabricmc.fabric.api.transfer.v1.storage.StorageView<FluidVariant>> iterator() {
            return java.util.Collections.emptyIterator();
        }
    }
}
