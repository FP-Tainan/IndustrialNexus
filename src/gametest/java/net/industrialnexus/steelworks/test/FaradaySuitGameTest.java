package net.industrialnexus.steelworks.test;

import java.util.Map;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.steelworks.block.TeslaCoilBlock;
import net.industrialnexus.steelworks.block.entity.TeslaCoilBlockEntity;
import net.industrialnexus.steelworks.item.ElectricEquipment;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.effect.SWEffects;
import net.industrialnexus.steelworks.registry.SWItems;
import net.industrialnexus.steelworks.wire.WireType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.enchantment.Repairable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Fatia 8b do Steelworks: a armadura de aço e o traje de Faraday ({@code IEArmorMaterials}, {@code FaradaySuitItem}).
 * O traje inteiro anula o choque de fio e o da bobina em meia força; a bobina em força total o derrete.
 */
public class FaradaySuitGameTest {
    private static final ArmorType[] PIECES = {ArmorType.HELMET, ArmorType.CHESTPLATE, ArmorType.LEGGINGS, ArmorType.BOOTS};

    private static TagKey<Item> tag(String id) {
        return TagKey.create(Registries.ITEM, Identifier.parse(id));
    }

    private static Item first(String tag) {
        for (Holder<Item> holder : BuiltInRegistries.ITEM.getTagOrEmpty(tag(tag))) return holder.value();
        throw new IllegalStateException("etiqueta vazia: " + tag);
    }

    private static double armor(ItemStack stack) {
        double total = 0;
        for (ItemAttributeModifiers.Entry entry : stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY).modifiers()) {
            if (entry.attribute().equals(Attributes.ARMOR)) total += entry.modifier().amount();
        }
        return total;
    }

    /** Veste {@code count} peças do traje, do capacete para baixo. */
    static void dress(Mob mob, int count) {
        for (int i = 0; i < count; i++) {
            mob.setItemSlot(PIECES[i].getSlot(), new ItemStack(SWItems.FARADAY_SUIT.get(PIECES[i]).get()));
        }
    }

    /** Proteção, durabilidade, conserto e encantamento das duas; só a de aço entra nas etiquetas de armadura do jogo. */
    @GameTest
    public void theArmorNumbers(GameTestHelper helper) {
        int[] steelDefense = {2, 7, 6, 2}, steelUses = {231, 336, 315, 273};
        int[] faradayDefense = {1, 3, 2, 1}, faradayUses = {11, 16, 15, 13};
        String[] armorTags = {"minecraft:head_armor", "minecraft:chest_armor", "minecraft:leg_armor", "minecraft:foot_armor"};
        ItemStack ingot = new ItemStack(first("c:ingots/steel")), plate = new ItemStack(first("c:plates/aluminum"));
        for (int i = 0; i < PIECES.length; i++) {
            ItemStack steel = new ItemStack(SWItems.STEEL_ARMOR.get(PIECES[i]).get());
            ItemStack faraday = new ItemStack(SWItems.FARADAY_SUIT.get(PIECES[i]).get());
            helper.assertValueEqual(armor(steel), (double) steelDefense[i], "a proteção de " + steel);
            helper.assertValueEqual(armor(faraday), (double) faradayDefense[i], "a proteção de " + faraday);
            helper.assertValueEqual(steel.getMaxDamage(), steelUses[i], "os usos de " + steel);
            helper.assertValueEqual(faraday.getMaxDamage(), faradayUses[i], "os usos de " + faraday);
            Repairable steelRepair = steel.get(DataComponents.REPAIRABLE), faradayRepair = faraday.get(DataComponents.REPAIRABLE);
            helper.assertTrue(steelRepair != null && steelRepair.isValidRepairItem(ingot), steel + " deveria se consertar com lingote de aço");
            helper.assertTrue(faradayRepair != null && faradayRepair.isValidRepairItem(plate), faraday + " deveria se consertar com chapa de alumínio");
            helper.assertTrue(steel.get(DataComponents.ENCHANTABLE) != null && steel.get(DataComponents.ENCHANTABLE).value() == 10,
                    steel + " deveria ter encantabilidade 10");
            helper.assertTrue(faraday.get(DataComponents.ENCHANTABLE) == null, faraday + " não deveria aceitar encantamento");
            helper.assertTrue(steel.is(tag(armorTags[i])), steel + " deveria estar em " + armorTags[i]);
            helper.assertFalse(faraday.is(tag(armorTags[i])), faraday + " não deveria estar em " + armorTags[i] + " (livros)");
            // no IE só a de aço leva acabamento
            helper.assertTrue(steel.is(tag("minecraft:trimmable_armor")), steel + " deveria aceitar acabamento");
            helper.assertFalse(faraday.is(tag("minecraft:trimmable_armor")), faraday + " não leva acabamento");
            for (ItemStack stack : new ItemStack[]{steel, faraday}) {
                helper.assertTrue(stack.is(tag("c:armors")), stack + " deveria estar em c:armors");
                helper.assertTrue(stack.get(DataComponents.EQUIPPABLE) != null
                        && stack.get(DataComponents.EQUIPPABLE).slot() == PIECES[i].getSlot(), stack + " deveria vestir no lugar certo");
            }
        }
        helper.succeed();
    }

    /** As contas do {@code onStrike}: só o traje inteiro anula; acima de 1,75 cada peça soma 20% e perde 2. */
    @GameTest
    public void theStrikeRules(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Pig full = helper.spawnWithNoFreeWill(EntityTypes.PIG, new BlockPos(1, 2, 1));
        dress(full, 4);
        helper.assertValueEqual(ElectricEquipment.strike(full, 10.0F, ElectricEquipment.wireLevel(2)), 0.0F, "fio de aço no traje inteiro");
        helper.assertValueEqual(ElectricEquipment.strike(full, 10.0F, ElectricEquipment.TESLA_LOW), 0.0F, "bobina fraca no traje inteiro");
        Pig partial = helper.spawnWithNoFreeWill(EntityTypes.PIG, new BlockPos(3, 2, 1));
        dress(partial, 3);
        helper.assertValueEqual(ElectricEquipment.strike(partial, 10.0F, ElectricEquipment.wireLevel(0)), 10.0F, "fio de cobre sem as botas");
        float melted = ElectricEquipment.strike(full, 10.0F, ElectricEquipment.TESLA_HIGH);
        helper.assertTrue(Math.abs(melted - 10.0F * 1.2F * 1.2F * 1.2F * 1.2F) < 1e-3, "bobina forte no traje inteiro: " + melted);
        for (ArmorType piece : PIECES) {
            helper.assertValueEqual(full.getItemBySlot(piece.getSlot()).getDamageValue(), 2, "o desgaste de " + piece.getName());
        }
        helper.succeed();
    }

    /** O fio de cobre desencapado com o gerador aceso não fere o porco de traje inteiro. */
    @GameTest(maxTicks = 200)
    public void theSuitStopsWireShock(GameTestHelper helper) {
        Pig pig = WireHazardGameTest.shockScene(helper, WireType.COPPER);
        dress(pig, 4);
        helper.runAtTickTime(180, () -> {
            helper.assertTrue(pig.getHealth() >= pig.getMaxHealth(), "o traje deveria anular o choque do fio: " + pig.getHealth());
            helper.succeed();
        });
    }

    /** Sem as botas, o fio dá choque. */
    @GameTest(maxTicks = 200)
    public void aMissingPieceLetsTheShockThrough(GameTestHelper helper) {
        Pig pig = WireHazardGameTest.shockScene(helper, WireType.COPPER);
        dress(pig, 3);
        helper.succeedWhen(() -> {
            if (pig.getHealth() >= pig.getMaxHealth()) helper.fail("o porco sem as botas ainda não levou choque");
        });
    }

    /** Bobina de pé, carregada e ligada; a meia força se troca com a chave de fenda antes de ligar. */
    private static TeslaCoilBlockEntity coil(GameTestHelper helper, BlockPos abs, boolean lowPower) {
        ServerLevel level = helper.getLevel();
        BlockState state = SWBlocks.TESLA_COIL.get().defaultBlockState().setValue(TeslaCoilBlock.FACING, Direction.UP);
        level.setBlock(abs, state, Block.UPDATE_ALL);
        state.getBlock().setPlacedBy(level, abs, state, null, ItemStack.EMPTY);
        TeslaCoilBlockEntity placed = (TeslaCoilBlockEntity) level.getBlockEntity(abs);
        if (lowPower) {
            ServerPlayer player = helper.makeMockServerPlayerInLevel();
            player.setShiftKeyDown(true);
            placed.screwdriver(player);
            // longe: o jogador de mentira também é alvo
            player.setPos(player.position().add(0.0, 80.0, 0.0));
            helper.assertTrue(placed.lowPower(), "a chave de fenda deveria passar a bobina à meia força");
        }
        level.setBlock(abs.west(), Blocks.REDSTONE_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
        TeslaCoilBlockEntity coil = (TeslaCoilBlockEntity) level.getBlockEntity(abs);
        coil.setStoredEnergy(TeslaCoilBlockEntity.CAPACITY);
        return coil;
    }

    private static Mob still(GameTestHelper helper, Mob mob, Vec3 at) {
        mob.setNoAi(true);
        mob.setPos(at);
        helper.getLevel().addFreshEntity(mob);
        return mob;
    }

    /** Na meia força, a bobina atordoa o porco de traje inteiro, mas não o fere. */
    @GameTest(maxTicks = 200)
    public void lowPowerTeslaSparesTheSuit(GameTestHelper helper) {
        BlockPos abs = helper.absolutePos(new BlockPos(4, 1, 4));
        coil(helper, abs, true);
        Mob pig = still(helper, EntityTypes.PIG.create(helper.getLevel(), EntitySpawnReason.MOB_SUMMONED), Vec3.atBottomCenterOf(abs).add(2.0, 0.0, 0.0));
        dress(pig, 4);
        helper.succeedWhen(() -> {
            helper.assertTrue(pig.hasEffect(SWEffects.stunned()), "a bobina ainda não disparou");
            helper.assertTrue(pig.getHealth() >= pig.getMaxHealth(), "o traje deveria anular a bobina fraca: " + pig.getHealth());
        });
    }

    /** Na força total, o traje derrete: o golem de traje inteiro perde 6 · 1,2⁴ e cada peça perde durabilidade. */
    @GameTest(maxTicks = 200)
    public void highPowerTeslaMeltsTheSuit(GameTestHelper helper) {
        BlockPos abs = helper.absolutePos(new BlockPos(4, 1, 4));
        coil(helper, abs, false);
        Mob golem = still(helper, EntityTypes.IRON_GOLEM.create(helper.getLevel(), EntitySpawnReason.MOB_SUMMONED),
                Vec3.atBottomCenterOf(abs).add(2.5, 0.0, 0.0));
        dress(golem, 4);
        float start = golem.getHealth();
        helper.succeedWhen(() -> {
            helper.assertTrue(golem.getHealth() < start, "a bobina ainda não feriu o golem");
            float lost = start - golem.getHealth();
            helper.assertTrue(lost > TeslaCoilBlockEntity.DAMAGE * 1.5F, "o traje derretido deveria somar dano: " + lost);
            for (ArmorType piece : PIECES) {
                helper.assertTrue(golem.getItemBySlot(piece.getSlot()).getDamageValue() >= 2, "o desgaste de " + piece.getName());
            }
        });
    }
}
