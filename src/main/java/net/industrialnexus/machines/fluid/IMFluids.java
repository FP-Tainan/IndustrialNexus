package net.industrialnexus.machines.fluid;

import net.industrialnexus.energy.registry.DeferredRegister;
import net.industrialnexus.energy.registry.RegistryObject;
import net.industrialnexus.machines.IndustrialMachines;
import net.industrialnexus.machines.registry.IMBlocks;
import net.industrialnexus.machines.registry.IMItems;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Fluidos do Industrial Foregoing ({@code FluidsRegistry}): textura cinza tingida pela cor de cada um, bloco no
 * mundo com efeito em quem entra e balde. Precisa carregar antes de {@link IMBlocks} e {@link IMItems} registrarem.
 */
public final class IMFluids {
    public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, IndustrialMachines.MODID);

    /**
     * @param color      cor do fluido (tinge a textura base)
     * @param light      luminosidade do bloco
     * @param effect     efeito em quem entra (null = nenhum)
     * @param duration   duração do efeito em ticks
     * @param amplifier  nível do efeito
     */
    public enum Kind {
        ESSENCE("essence", 0x408000, 15, MobEffects.NIGHT_VISION, 300, 0),
        MILK("milk", 0xF2F2F2, 0, null, 0, 0),
        MEAT("meat", 0x996633, 0, MobEffects.SATURATION, 1, 1),
        LATEX("latex", 0xC2C2A3, 0, MobEffects.SLOWNESS, 300, 5),
        SEWAGE("sewage", 0x993300, 0, MobEffects.POISON, 20, 0),
        SLUDGE("sludge", 0x330033, 0, MobEffects.WITHER, 1, 0),
        BIOFUEL("biofuel", 0x993399, 0, MobEffects.SPEED, 20, 1),
        PINK_SLIME("pink_slime", 0xFF66CC, 0, MobEffects.GLOWING, 200, 0),
        PROTEIN("protein", 0xFF5050, 0, MobEffects.HASTE, 60, 0),
        RAW_ORE("ore_fluid_raw", 0x9C6B4E, 0, null, 0, 0),
        FERMENTED_ORE("ore_fluid_fermented", 0x7A8C3C, 0, null, 0, 0);

        public final String id;
        public final int color;
        public final int light;
        public final @Nullable Holder<MobEffect> effect;
        public final int duration;
        public final int amplifier;

        Kind(String id, int color, int light, @Nullable Holder<MobEffect> effect, int duration, int amplifier) {
            this.id = id;
            this.color = color;
            this.light = light;
            this.effect = effect;
            this.duration = duration;
            this.amplifier = amplifier;
        }
    }

    private static final List<Entry> ALL = new ArrayList<>();
    private static final Entry[] BY_KIND = new Entry[Kind.values().length];

    static {
        // O leite é um só no Industrial Nexus: o do IC2 (IC2Fluids.MILK), que ganhou daqui o tirar efeitos.
        for (Kind kind : Kind.values()) if (kind != Kind.MILK) BY_KIND[kind.ordinal()] = register(kind);
    }

    private IMFluids() {}

    private static Entry register(Kind kind) {
        Entry entry = new Entry(kind);
        net.minecraft.world.level.material.Fluid.Properties fluidProperties = net.minecraft.world.level.material.Fluid.Properties.of()
                .soundEvent(net.minecraft.sounds.SoundEvents.BUCKET_FILL).explosionResistance(100.0F)
                .bucketItem(IMItems.ITEMS.key(kind.id + "_bucket"));
        entry.source = FLUIDS.register(kind.id, () -> new IMFluid(entry, fluidProperties));
        entry.block = IMBlocks.BLOCKS.register(kind.id, () -> {
            BlockBehaviour.Properties properties = BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).setId(IMBlocks.BLOCKS.key(kind.id)).noLootTable()
                    .lightLevel(state -> kind.light);
            return kind == Kind.PINK_SLIME ? new PinkSlimeFluidBlock(entry, properties) : new IMFluidBlock(entry, properties);
        });
        String bucket = kind.id + "_bucket";
        entry.bucket = IMItems.ITEMS.register(bucket, () -> new BucketItem(entry.source.get(),
                new Item.Properties().setId(IMItems.ITEMS.key(bucket)).craftRemainder(Items.BUCKET).stacksTo(1)));
        ALL.add(entry);
        return entry;
    }

    public static List<Entry> all() {
        return Collections.unmodifiableList(ALL);
    }

    public static Entry get(Kind kind) {
        return BY_KIND[kind.ordinal()];
    }

    public static Fluid fluid(Kind kind) {
        if (kind == Kind.MILK) return net.industrialnexus.ic2.fluid.IC2Fluids.MILK.fluid();
        return get(kind).fluid();
    }

    public static @Nullable Entry of(Fluid fluid) {
        for (Entry entry : ALL) {
            if (entry.fluid() == fluid) return entry;
        }
        return null;
    }

    public static final class Entry {
        private final Kind kind;
        private RegistryObject<IMFluid> source;
        private RegistryObject<IMFluidBlock> block;
        private RegistryObject<Item> bucket;

        private Entry(Kind kind) {
            this.kind = kind;
        }

        public Kind kind() {
            return this.kind;
        }

        public String name() {
            return this.kind.id;
        }

        public IMFluid fluid() {
            return this.source.get();
        }

        public RegistryObject<IMFluidBlock> block() {
            return this.block;
        }

        public RegistryObject<Item> bucket() {
            return this.bucket;
        }
    }
}
