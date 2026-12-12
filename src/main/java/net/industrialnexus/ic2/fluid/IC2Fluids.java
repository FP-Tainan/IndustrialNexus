package net.industrialnexus.ic2.fluid;

import net.industrialnexus.energy.registry.DeferredRegister;
import net.industrialnexus.energy.registry.RegistryObject;
import net.industrialnexus.ic2.IC2Reborn;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Os fluidos do IC2 ({@code ic2.core.ref.FluidName}, sem os metais derretidos): cada um tem
 * bloco no mundo, célula e — os líquidos — balde. Gases (ar, vapor, biogás...) só vão em células.
 */
public final class IC2Fluids {
    public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, IC2Reborn.MODID);
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, IC2Reborn.MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, IC2Reborn.MODID);

    private static final List<Entry> ALL = new ArrayList<>();

    public static final Entry AIR = gas("air");
    public static final Entry BIOGAS = gas("biogas");
    public static final Entry BIOMASS = liquid("biomass", true);
    public static final Entry CONSTRUCTION_FOAM = liquid("construction_foam", true);
    public static final Entry COOLANT = liquid("coolant", true);
    public static final Entry DISTILLED_WATER = liquid("distilled_water", true);
    public static final Entry HOT_COOLANT = liquid("hot_coolant", true);
    public static final Entry HOT_WATER = liquid("hot_water", true);
    public static final Entry PAHOEHOE_LAVA = liquid("pahoehoe_lava", true);
    public static final Entry STEAM = gas("steam");
    public static final Entry SUPERHEATED_STEAM = gas("superheated_steam");
    public static final Entry UU_MATTER = liquid("uu_matter", true);
    /** A célula de Weed-EX já existe ({@code ic2weed_ex_cell}). */
    public static final Entry WEED_EX = register("weed_ex", true, false);
    public static final Entry OXYGEN = gas("oxygen");
    public static final Entry HYDROGEN = gas("hydrogen");
    public static final Entry HEAVY_WATER = liquid("heavy_water", true);
    public static final Entry DEUTERIUM = gas("deuterium");
    public static final Entry CREOSOTE = liquid("creosote", true);
    /** Do Steelworks ({@code plantoil} do IE): sai da espremedora; balde, sem célula. */
    public static final Entry PLANT_OIL = register("plant_oil", true, false);
    /** Do Steelworks ({@code ethanol} do IE): sai do fermentador de etanol; balde, sem célula. */
    public static final Entry ETHANOL = register("ethanol", true, false);
    /** Do Steelworks: a refinaria faz de óleo vegetal e etanol; queima no gerador a diesel. */
    public static final Entry BIODIESEL = register("biodiesel", true, false);
    /**
     * Do Steelworks ({@code high_power_biodiesel} do IE): a refinaria faz de biodiesel com um pouco de poção de força;
     * queima mais no gerador a diesel. Tem as texturas do biodiesel, como no IE.
     */
    public static final Entry HIGH_POWER_BIODIESEL = register("high_power_biodiesel", true, false);
    /** Do Steelworks: a refinaria faz de etanol com uma chapa de prata. */
    public static final Entry ACETALDEHYDE = register("acetaldehyde", true, false);
    /** Do Steelworks ({@code phenolic_resin} do IE): a refinaria faz de acetaldeído e creosoto. */
    public static final Entry PHENOLIC_RESIN = register("phenolic_resin", true, false);
    /** Do Steelworks ({@code concrete} do IE): o misturador faz de água, areia, cascalho e argila; endurece em concreto. */
    public static final Entry LIQUID_CONCRETE = register("liquid_concrete", true, false,
            net.industrialnexus.steelworks.fluid.ConcreteFluid::new, net.industrialnexus.steelworks.fluid.ConcreteFluid.ConcreteFluidBlock::new);
    /** Do Steelworks: o misturador faz de água e redstone; vai nos capacitores. */
    public static final Entry REDSTONE_ACID = register("redstone_acid", true, false);
    /** Sem balde próprio para não confundir com o balde de leite do Minecraft. */
    public static final Entry MILK = liquid("milk", false);

    private IC2Fluids() {}

    public static List<Entry> all() {
        return Collections.unmodifiableList(ALL);
    }

    private static Entry gas(String name) {
        return register(name, false, true);
    }

    private static Entry liquid(String name, boolean bucket) {
        return register(name, bucket, true);
    }

    private static Entry register(String name, boolean bucket, boolean cell) {
        return register(name, bucket, cell, IC2Fluid::new, null);
    }

    /** Com o fluido e o bloco de líquido próprios (o concreto do Steelworks, que guarda a idade). */
    private static Entry register(String name, boolean bucket, boolean cell,
                                  java.util.function.BiFunction<Entry, net.minecraft.world.level.material.Fluid.Properties, IC2Fluid> fluidFactory,
                                  java.util.function.@Nullable BiFunction<IC2Fluid, BlockBehaviour.Properties, LiquidBlock> blockFactory) {
        Entry entry = new Entry(name);
        net.minecraft.world.level.material.Fluid.Properties fluidProperties = net.minecraft.world.level.material.Fluid.Properties.of()
                .soundEvent(net.minecraft.sounds.SoundEvents.BUCKET_FILL).explosionResistance(100.0F);
        if (bucket) fluidProperties.bucketItem(ITEMS.key(name + "_bucket"));
        entry.source = FLUIDS.register(name, () -> fluidFactory.apply(entry, fluidProperties));
        entry.block = BLOCKS.register(name, () -> {
            BlockBehaviour.Properties properties = BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).setId(BLOCKS.key(name)).noLootTable();
            if (blockFactory != null) return blockFactory.apply(entry.source.get(), properties);
            // o que os fluidos do Steelworks fazem com quem entra (FluidEffects); os outros não fazem nada
            return "milk".equals(name) ? new MilkBlock(entry.source.get(), properties) : new LiquidBlock(entry.source.get(), properties) {
                @Override
                protected void entityInside(net.minecraft.world.level.block.state.BlockState state, net.minecraft.world.level.Level level,
                                            net.minecraft.core.BlockPos pos, net.minecraft.world.entity.Entity entity,
                                            net.minecraft.world.entity.InsideBlockEffectApplier effectApplier, boolean isPrecise) {
                    super.entityInside(state, level, pos, entity, effectApplier, isPrecise);
                    net.industrialnexus.steelworks.fluid.FluidEffects.entityInside(this, entity);
                }
            };
        });
        if (bucket) {
            String id = name + "_bucket";
            entry.bucket = ITEMS.register(id, () -> new BucketItem(entry.source.get(),
                    new Item.Properties().setId(ITEMS.key(id)).craftRemainder(Items.BUCKET).stacksTo(1)));
        }
        if (cell) {
            String id = name + "_cell";
            entry.cell = ITEMS.register(id, () -> new Item(new Item.Properties().setId(ITEMS.key(id))));
        }
        ALL.add(entry);
        return entry;
    }

    public static final class Entry {
        private final String name;
        private RegistryObject<IC2Fluid> source;
        private RegistryObject<LiquidBlock> block;
        private @Nullable RegistryObject<Item> bucket;
        private @Nullable RegistryObject<Item> cell;

        private Entry(String name) {
            this.name = name;
        }

        public String name() {
            return this.name;
        }

        /** O fluido (o que vai nos tanques); parado e escorrendo são estados dele. */
        public IC2Fluid fluid() {
            return this.source.get();
        }

        public RegistryObject<LiquidBlock> block() {
            return this.block;
        }

        public @Nullable RegistryObject<Item> bucket() {
            return this.bucket;
        }

        public @Nullable RegistryObject<Item> cell() {
            return this.cell;
        }
    }
}
