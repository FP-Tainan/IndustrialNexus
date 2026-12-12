package net.industrialnexus.steelworks.item;

import java.util.EnumMap;
import java.util.Map;

import net.industrialnexus.steelworks.Steelworks;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.dispenser.DispenseBehaviorIds;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.block.Block;

/** Os materiais das ferramentas e das armaduras do Steelworks ({@code Lib.MATERIAL_Steel} e {@code IEArmorMaterials}). */
public final class SWMaterials {
    public static final TagKey<Item> STEEL_INGOTS = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "ingots/steel"));
    public static final TagKey<Item> ALUMINUM_PLATES = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "plates/aluminum"));
    /** {@code incorrectDropsSteel}: o que o aço não colhe (o mesmo que o ferro). */
    public static final TagKey<Block> INCORRECT_FOR_STEEL_TOOL = TagKey.create(Registries.BLOCK, Steelworks.id("incorrect_for_steel_tool"));

    /** Aço: 641 usos, velocidade 7, +3 de dano, encantabilidade 10, reparo com lingote de aço. */
    public static final ToolMaterial STEEL = new ToolMaterial(INCORRECT_FOR_STEEL_TOOL, 641, 7.0F, 3.0F, 10, STEEL_INGOTS);

    /** Armadura de aço ({@code IEArmorMaterials.STEEL}): 2/7/6/2, encantabilidade 10, 21 × o fator da peça (231/336/315/273). */
    public static final ArmorMaterial STEEL_ARMOR = armor(21, 2, 7, 6, 2, 10, STEEL_INGOTS, "steel", false);
    /**
     * Traje de Faraday ({@code IEArmorMaterials.FARADAY}): 1/3/2/1, 1 × o fator da peça (11/16/15/13), conserto com
     * chapa de alumínio. No IE a encantabilidade é 0 e não aceita livro; na 26.4 o valor 0 não existe, e o traje fica
     * sem o componente (ver {@link #faradayProperties}).
     */
    public static final ArmorMaterial FARADAY = armor(1, 1, 3, 2, 1, 1, ALUMINUM_PLATES, "faraday", true);

    private SWMaterials() {}

    /** {@code Item.Properties.humanoidArmor} sem o {@code enchantable}. */
    public static Item.Properties faradayProperties(Item.Properties properties, ArmorType type) {
        return properties.durability(type.getDurability(FARADAY.durability()))
                .attributes(FARADAY.createAttributes(type))
                .component(DataComponents.EQUIPPABLE, Equippable.builder(type.getSlot())
                        .setEquipSound(FARADAY.equipSound()).setAsset(FARADAY.assetId()).build())
                .dispensed(DispenseBehaviorIds.EQUIPMENT)
                .repairable(FARADAY.repairIngredient());
    }

    private static ArmorMaterial armor(int durability, int helmet, int chestplate, int leggings, int boots, int enchantment,
                                       TagKey<Item> repair, String asset, boolean chain) {
        Map<ArmorType, Integer> defense = new EnumMap<>(ArmorType.class);
        defense.put(ArmorType.HELMET, helmet);
        defense.put(ArmorType.CHESTPLATE, chestplate);
        defense.put(ArmorType.LEGGINGS, leggings);
        defense.put(ArmorType.BOOTS, boots);
        defense.put(ArmorType.BODY, chestplate);
        @SuppressWarnings("unchecked")
        ResourceKey<? extends Registry<EquipmentAsset>> root = (ResourceKey<? extends Registry<EquipmentAsset>>) EquipmentAssets.ROOT_ID;
        return new ArmorMaterial(durability, defense, enchantment, chain ? SoundEvents.ARMOR_EQUIP_CHAIN : SoundEvents.ARMOR_EQUIP_IRON,
                0.0F, 0.0F, repair, ResourceKey.create(root, Steelworks.id(asset)));
    }
}
