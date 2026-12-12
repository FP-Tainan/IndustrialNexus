package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.Repairable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Fatia 8a do Steelworks: as ferramentas de aço ({@code IETools} com {@code Lib.MATERIAL_Steel}) têm 641 usos, se
 * consertam com lingote de aço, colhem o que o ferro colhe, cavam a 7, batem com o dano do IE, entram nas etiquetas do
 * jogo (encantamento) e descascam, aram e abrem trilha.
 */
public class SteelToolsGameTest {
    private static TagKey<Item> tag(String id) {
        return TagKey.create(Registries.ITEM, Identifier.parse(id));
    }

    private static Item first(String tag) {
        for (Holder<Item> holder : BuiltInRegistries.ITEM.getTagOrEmpty(tag(tag))) return holder.value();
        throw new IllegalStateException("etiqueta vazia: " + tag);
    }

    private static double modifier(ItemStack stack, Holder<Attribute> attribute) {
        double total = 0;
        for (ItemAttributeModifiers.Entry entry : stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY).modifiers()) {
            if (entry.attribute().equals(attribute)) total += entry.modifier().amount();
        }
        return total;
    }

    /** 641 usos, uma por pilha, conserto com lingote de aço; colhe diamante e não obsidiana; 7 de velocidade. */
    @GameTest
    public void theSteelMaterial(GameTestHelper helper) {
        ItemStack ingot = new ItemStack(first("c:ingots/steel"));
        for (Item tool : new Item[]{SWItems.PICKAXE_STEEL.get(), SWItems.SHOVEL_STEEL.get(), SWItems.AXE_STEEL.get(),
                SWItems.HOE_STEEL.get(), SWItems.SWORD_STEEL.get()}) {
            ItemStack stack = new ItemStack(tool);
            helper.assertValueEqual(stack.getMaxDamage(), 641, "os usos de " + tool);
            helper.assertValueEqual(stack.getMaxStackSize(), 1, "a pilha de " + tool);
            Repairable repairable = stack.get(DataComponents.REPAIRABLE);
            helper.assertTrue(repairable != null && repairable.isValidRepairItem(ingot), tool + " deveria se consertar com lingote de aço");
            helper.assertTrue(stack.get(DataComponents.ENCHANTABLE) != null
                    && stack.get(DataComponents.ENCHANTABLE).value() == 10, tool + " deveria ter encantabilidade 10");
        }
        ItemStack pickaxe = new ItemStack(SWItems.PICKAXE_STEEL.get());
        helper.assertTrue(pickaxe.isCorrectToolForDrops(Blocks.DIAMOND_ORE.defaultBlockState()), "a picareta de aço deveria colher diamante");
        helper.assertTrue(pickaxe.isCorrectToolForDrops(Blocks.IRON_ORE.defaultBlockState()), "a picareta de aço deveria colher ferro");
        helper.assertFalse(pickaxe.isCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState()), "a picareta de aço não colhe obsidiana");
        helper.assertValueEqual(pickaxe.getDestroySpeed(Blocks.STONE.defaultBlockState()), 7.0F, "a velocidade na pedra");
        helper.assertValueEqual(new ItemStack(SWItems.SHOVEL_STEEL.get()).getDestroySpeed(Blocks.DIRT.defaultBlockState()), 7.0F, "a pá na terra");
        helper.assertValueEqual(new ItemStack(SWItems.AXE_STEEL.get()).getDestroySpeed(Blocks.OAK_LOG.defaultBlockState()), 7.0F, "o machado na tora");
        helper.succeed();
    }

    /** O dano e a velocidade de ataque do {@code IETools}: o das de ferro, com +3 em vez de +2. */
    @GameTest
    public void theIeAttackNumbers(GameTestHelper helper) {
        Object[][] expected = {
                {SWItems.PICKAXE_STEEL.get(), 4.0, -2.8}, {SWItems.SHOVEL_STEEL.get(), 4.5, -3.0}, {SWItems.AXE_STEEL.get(), 9.0, -3.1},
                {SWItems.HOE_STEEL.get(), 1.0, -1.0}, {SWItems.SWORD_STEEL.get(), 6.0, -2.4}};
        for (Object[] row : expected) {
            ItemStack stack = new ItemStack((Item) row[0]);
            helper.assertTrue(Math.abs(modifier(stack, Attributes.ATTACK_DAMAGE) - (double) row[1]) < 1e-4,
                    "o dano de " + row[0] + ": " + modifier(stack, Attributes.ATTACK_DAMAGE) + " em vez de " + row[1]);
            helper.assertTrue(Math.abs(modifier(stack, Attributes.ATTACK_SPEED) - (double) row[2]) < 1e-4,
                    "a velocidade de " + row[0] + ": " + modifier(stack, Attributes.ATTACK_SPEED) + " em vez de " + row[2]);
        }
        helper.succeed();
    }

    /** As etiquetas do jogo: picaretas, machados…, as de encantamento que saem delas e a dos cristais de ametista. */
    @GameTest
    public void theVanillaTags(GameTestHelper helper) {
        Object[][] expected = {
                {SWItems.PICKAXE_STEEL.get(), "minecraft:pickaxes", "minecraft:enchantable/mining"},
                {SWItems.SHOVEL_STEEL.get(), "minecraft:shovels", "minecraft:enchantable/mining"},
                {SWItems.AXE_STEEL.get(), "minecraft:axes", "minecraft:enchantable/mining"},
                {SWItems.HOE_STEEL.get(), "minecraft:hoes", "minecraft:enchantable/mining"},
                {SWItems.SWORD_STEEL.get(), "minecraft:swords", "minecraft:enchantable/melee_weapon", "minecraft:enchantable/sweeping"}};
        for (Object[] row : expected) {
            ItemStack stack = new ItemStack((Item) row[0]);
            for (int i = 1; i < row.length; i++) helper.assertTrue(stack.is(tag((String) row[i])), row[0] + " deveria estar em " + row[i]);
        }
        helper.assertTrue(new ItemStack(SWItems.PICKAXE_STEEL.get()).is(tag("minecraft:cluster_max_harvestables")),
                "a picareta de aço deveria colher o máximo dos cristais de ametista");
        helper.succeed();
    }

    /** O machado descasca a tora, a enxada ara a terra e a pá abre trilha. */
    @GameTest
    public void stripTillAndPath(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        Object[][] cases = {
                {SWItems.AXE_STEEL.get(), new BlockPos(1, 1, 1), Blocks.OAK_LOG, Blocks.STRIPPED_OAK_LOG},
                {SWItems.HOE_STEEL.get(), new BlockPos(3, 1, 1), Blocks.DIRT, Blocks.FARMLAND},
                {SWItems.SHOVEL_STEEL.get(), new BlockPos(1, 1, 3), Blocks.GRASS_BLOCK, Blocks.DIRT_PATH}};
        for (Object[] row : cases) {
            BlockPos pos = (BlockPos) row[1];
            helper.setBlock(pos, (Block) row[2]);
            ItemStack stack = new ItemStack((Item) row[0]);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            BlockPos abs = helper.absolutePos(pos);
            player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(abs).add(0, 0.5, 0), Direction.UP, abs, false));
            helper.assertBlockPresent((Block) row[3], pos);
        }
        helper.succeed();
    }
}
