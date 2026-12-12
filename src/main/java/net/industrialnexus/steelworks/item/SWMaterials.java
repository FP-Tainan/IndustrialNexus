package net.industrialnexus.steelworks.item;

import net.industrialnexus.steelworks.Steelworks;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.level.block.Block;

/** Os materiais das ferramentas e das armaduras do Steelworks ({@code Lib.MATERIAL_Steel} e {@code IEArmorMaterials}). */
public final class SWMaterials {
    public static final TagKey<Item> STEEL_INGOTS = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "ingots/steel"));
    /** {@code incorrectDropsSteel}: o que o aço não colhe (o mesmo que o ferro). */
    public static final TagKey<Block> INCORRECT_FOR_STEEL_TOOL = TagKey.create(Registries.BLOCK, Steelworks.id("incorrect_for_steel_tool"));

    /** Aço: 641 usos, velocidade 7, +3 de dano, encantabilidade 10, reparo com lingote de aço. */
    public static final ToolMaterial STEEL = new ToolMaterial(INCORRECT_FOR_STEEL_TOOL, 641, 7.0F, 3.0F, 10, STEEL_INGOTS);

    private SWMaterials() {}
}
