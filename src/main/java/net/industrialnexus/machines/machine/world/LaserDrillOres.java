package net.industrialnexus.machines.machine.world;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Tabela de minérios da base laser ({@code default_ores.json}): cada minério tem a cor da lente que o favorece e
 * faixas de profundidade (0 a 255, escolhida na GUI) com peso e biomas. Minérios de outros mods entram pela tag
 * {@code c:ores/<material>} e só aparecem se algum mod tiver o minério.
 */
public final class LaserDrillOres {
    public record Band(int minDepth, int maxDepth, int weight, Predicate<Holder<Biome>> biomes) {}

    public record Ore(Supplier<ItemStack> stack, DyeColor lens, List<Band> bands) {}

    /** Nem Nether nem End (o "NS" do original). */
    private static final Predicate<Holder<Biome>> OVERWORLD = biome -> !biome.is(BiomeTags.IS_NETHER) && !biome.is(BiomeTags.IS_END);
    private static final Predicate<Holder<Biome>> NETHER = biome -> biome.is(BiomeTags.IS_NETHER);
    private static final Predicate<Holder<Biome>> END = biome -> biome.is(BiomeTags.IS_END);
    private static final Predicate<Holder<Biome>> BADLANDS = biome -> biome.is(BiomeTags.IS_BADLANDS);
    private static final Predicate<Holder<Biome>> MOUNTAINS = biome -> biome.is(BiomeTags.IS_MOUNTAIN) || biome.is(Biomes.WINDSWEPT_HILLS);
    private static final Predicate<Holder<Biome>> SWAMP = biome -> biome.is(Biomes.SWAMP) || biome.is(Biomes.MANGROVE_SWAMP);
    private static final Predicate<Holder<Biome>> DARK_FOREST = biome -> biome.is(Biomes.DARK_FOREST);
    private static final Predicate<Holder<Biome>> TAIGA = biome -> biome.is(BiomeTags.IS_TAIGA);

    public static final List<Ore> ORES = new ArrayList<>();

    static {
        item(Items.COAL_ORE, DyeColor.BLACK, band(5, 132, 20, OVERWORLD), band(0, 255, 2, OVERWORLD));
        item(Items.IRON_ORE, DyeColor.BROWN, band(5, 68, 20, OVERWORLD), band(0, 255, 2, OVERWORLD));
        item(Items.REDSTONE_ORE, DyeColor.RED, band(5, 16, 28, OVERWORLD), band(0, 255, 3, OVERWORLD));
        item(Items.GOLD_ORE, DyeColor.YELLOW, band(5, 32, 6, OVERWORLD), band(32, 80, 16, BADLANDS), band(0, 255, 1, OVERWORLD));
        item(Items.LAPIS_ORE, DyeColor.BLUE, band(13, 34, 14, OVERWORLD), band(0, 255, 2, OVERWORLD));
        item(Items.EMERALD_ORE, DyeColor.LIME, band(5, 29, 8, MOUNTAINS), band(0, 255, 1, OVERWORLD));
        item(Items.DIAMOND_ORE, DyeColor.LIGHT_BLUE, band(5, 16, 4, OVERWORLD), band(0, 255, 1, OVERWORLD));
        item(Items.NETHER_QUARTZ_ORE, DyeColor.WHITE, band(7, 117, 12, NETHER), band(0, 255, 1, OVERWORLD));
        item(Items.GLOWSTONE, DyeColor.YELLOW, band(7, 117, 8, NETHER), band(0, 255, 1, OVERWORLD));
        // o cobre virou minério do jogo: mesma faixa do oreCopper do original
        item(Items.COPPER_ORE, DyeColor.ORANGE, band(35, 65, 10, OVERWORLD), band(0, 255, 2, OVERWORLD));
        tag("uranium", DyeColor.LIME, band(5, 29, 5, SWAMP), band(0, 255, 1, OVERWORLD));
        tag("sulfur", DyeColor.YELLOW, band(5, 10, 6, OVERWORLD), band(0, 255, 1, OVERWORLD));
        tag("galena", DyeColor.PURPLE, band(15, 30, 6, OVERWORLD), band(0, 255, 1, OVERWORLD));
        tag("iridium", DyeColor.WHITE, band(5, 68, 8, END), band(0, 255, 1, OVERWORLD));
        tag("ruby", DyeColor.RED, band(30, 70, 6, DARK_FOREST), band(0, 255, 1, OVERWORLD));
        tag("sapphire", DyeColor.BLUE, band(30, 70, 6, DARK_FOREST), band(0, 255, 1, OVERWORLD));
        tag("peridot", DyeColor.GREEN, band(30, 70, 6, DARK_FOREST), band(0, 255, 1, OVERWORLD));
        tag("sodalite", DyeColor.BLUE, band(30, 70, 6, DARK_FOREST), band(0, 255, 1, OVERWORLD));
        tag("bauxite", DyeColor.BROWN, band(50, 100, 6, DARK_FOREST));
        tag("pyrite", DyeColor.BROWN, band(50, 100, 6, TAIGA));
        tag("cinnabar", DyeColor.RED, band(0, 255, 1, OVERWORLD));
        tag("tungsten", DyeColor.BLACK, band(20, 70, 6, END));
        tag("sheldonite", DyeColor.WHITE, band(20, 70, 2, END));
        tag("platinum", DyeColor.LIGHT_BLUE, band(5, 16, 2, OVERWORLD));
        tag("tetrahedrite", DyeColor.RED, band(60, 90, 4, OVERWORLD));
        tag("tin", DyeColor.LIGHT_GRAY, band(64, 96, 8, OVERWORLD), band(0, 255, 2, OVERWORLD));
        tag("lead", DyeColor.PURPLE, band(10, 40, 6, OVERWORLD), band(0, 255, 1, OVERWORLD));
        tag("silver", DyeColor.GRAY, band(10, 40, 5, OVERWORLD), band(0, 255, 1, OVERWORLD));
        tag("aluminum", DyeColor.BROWN, band(68, 84, 5, OVERWORLD));
        tag("nickel", DyeColor.BROWN, band(5, 68, 4, OVERWORLD));
        tag("draconium", DyeColor.PURPLE, band(5, 68, 10, END), band(5, 68, 4, NETHER), band(5, 68, 1, OVERWORLD));
        tag("yellorium", DyeColor.YELLOW, band(16, 68, 3, OVERWORLD));
        tag("cobalt", DyeColor.BLUE, band(34, 96, 8, NETHER));
        tag("ardite", DyeColor.YELLOW, band(34, 96, 6, NETHER));
        tag("cobalt", DyeColor.LIGHT_BLUE, band(35, 65, 6, OVERWORLD));
    }

    private LaserDrillOres() {}

    private static Band band(int minDepth, int maxDepth, int weight, Predicate<Holder<Biome>> biomes) {
        return new Band(minDepth, maxDepth, weight, biomes);
    }

    private static void item(Item item, DyeColor lens, Band... bands) {
        ORES.add(new Ore(() -> new ItemStack(item), lens, List.of(bands)));
    }

    private static void tag(String material, DyeColor lens, Band... bands) {
        TagKey<Item> tag = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "ores/" + material));
        ORES.add(new Ore(() -> {
            for (Holder<Item> item : BuiltInRegistries.ITEM.getTagOrEmpty(tag)) return new ItemStack(item);
            return ItemStack.EMPTY;
        }, lens, List.of(bands)));
    }
}
