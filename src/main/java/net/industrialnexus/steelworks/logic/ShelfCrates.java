package net.industrialnexus.steelworks.logic;

import java.util.HashMap;
import java.util.Map;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.registry.SWItems;
import net.industrialnexus.steelworks.wire.ChannelColors;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.Nullable;

/**
 * O que cabe na estante ({@code ShelfLogic.CRATE_VARIANTS} do IE): os dois caixotes e todas as caixas de shulker. Cada
 * um com a textura que veste na estante e, na tela, o fundo do caixote ou o da caixa de shulker tingido.
 */
public final class ShelfCrates {
    /** @param screenOffset quanto descer na textura da tela (0 para caixote, 69 para shulker)
     *  @param color cor do fundo na tela; -1 para nenhuma */
    public record Variant(Identifier texture, int screenOffset, int color) {
    }

    private static @Nullable Map<Item, Variant> variants;

    private ShelfCrates() {
    }

    public static @Nullable Variant of(Item item) {
        return all().get(item);
    }

    public static boolean isCrate(Item item) {
        return all().containsKey(item);
    }

    private static Map<Item, Variant> all() {
        if (variants == null) {
            Map<Item, Variant> map = new HashMap<>();
            map.put(SWItems.CRATE.get(), new Variant(Steelworks.id("textures/block/steelworks/multiblocks/shelf_crate.png"), 0, -1));
            map.put(SWItems.REINFORCED_CRATE.get(),
                    new Variant(Steelworks.id("textures/block/steelworks/multiblocks/shelf_crate_reinforced.png"), 0, -1));
            map.put(Blocks.SHULKER_BOX.asItem(), new Variant(Identifier.withDefaultNamespace("textures/block/shulker_box.png"), 69, 0x503750));
            for (DyeColor dye : DyeColor.values()) {
                map.put(Blocks.DYED_SHULKER_BOX.pick(dye).asItem(), shulker(dye));
            }
            variants = map;
        }
        return variants;
    }

    private static Variant shulker(DyeColor dye) {
        return new Variant(Identifier.withDefaultNamespace("textures/block/" + dye.getName() + "_shulker_box.png"), 69, ChannelColors.text(dye));
    }
}
