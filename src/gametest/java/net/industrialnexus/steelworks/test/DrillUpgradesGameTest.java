package net.industrialnexus.steelworks.test;

import java.util.Map;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.machines.item.ItemFluidStorage;
import net.industrialnexus.steelworks.block.WorkbenchBlock;
import net.industrialnexus.steelworks.block.entity.WorkbenchBlockEntity;
import net.industrialnexus.steelworks.item.MiningDrillItem;
import net.industrialnexus.steelworks.item.ToolUpgradeItem;
import net.industrialnexus.steelworks.item.ToolUpgradeItem.Kind;
import net.industrialnexus.steelworks.item.tool.ToolContents;
import net.industrialnexus.steelworks.item.tool.ToolUpgrades;
import net.industrialnexus.steelworks.item.tool.UpgradeableTool;
import net.industrialnexus.steelworks.menu.WorkbenchMenu;
import net.industrialnexus.steelworks.registry.SWBlocks;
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
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Fatia 8d do Steelworks: as melhorias da furadeira ({@code ToolUpgrade.DRILL_*}). Brocas somam 2 de velocidade e 1
 * de dano cada, até três; o tanque grande leva o tanque a 4000 CL e não entra com o multitanque; o ácido dá Fortuna
 * III; a lubrificação só gasta a ponta uma vez em quatro; o tanque de ar deixa cavar e colher debaixo d'água, sem a
 * lentidão. Na prancheta, cada melhoria entra uma vez e a soma acompanha o que está nas casas.
 */
public class DrillUpgradesGameTest {
    private static final long MB = MiningDrillItem.MB;

    private static ItemStack upgrade(Kind kind, int count) {
        return new ItemStack(SWItems.TOOL_UPGRADES.get(kind).get(), count);
    }

    /** Furadeira de aço com o tanque cheio e essas melhorias nas casas 1, 2... */
    private static ItemStack drill(GameTestHelper helper, ItemStack... upgrades) {
        ItemStack drill = new ItemStack(SWItems.MINING_DRILL.get());
        MiningDrillItem.setHead(drill, new ItemStack(SWItems.DRILLHEAD_STEEL.get()));
        for (int i = 0; i < upgrades.length; i++) ToolContents.set(drill, i + 1, upgrades[i]);
        ((UpgradeableTool) drill.getItem()).recalculateUpgrades(drill, helper.getLevel());
        ItemFluidStorage.set(drill, FluidVariant.of(BuiltInRegistries.FLUID.getValue(Identifier.parse("industrialnexus:biodiesel"))),
                MiningDrillItem.capacity(drill) * MB);
        MiningDrillItem.refreshAttributes(drill);
        return drill;
    }

    private static double modifier(ItemStack stack, Holder<Attribute> attribute) {
        double total = 0;
        for (ItemAttributeModifiers.Entry entry : stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY).modifiers()) {
            if (entry.attribute().equals(attribute)) total += entry.modifier().amount();
        }
        return total;
    }

    private static int fortune(GameTestHelper helper, ItemStack stack) {
        return EnchantmentHelper.getItemEnchantmentLevel(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.FORTUNE), stack);
    }

    /** As cinco do IE: pilha de 3 só nas brocas; as ferramentas de cada uma; o tanque grande não entra com o multitanque. */
    @GameTest
    public void theFiveUpgrades(GameTestHelper helper) {
        Map<Kind, Integer> stacks = Map.of(Kind.DRILL_WATERPROOF, 1, Kind.DRILL_LUBE, 1, Kind.DRILL_DAMAGE, 3, Kind.DRILL_FORTUNE, 1, Kind.DRILL_CAPACITY, 1);
        for (Map.Entry<Kind, Integer> entry : stacks.entrySet()) {
            ToolUpgradeItem item = SWItems.TOOL_UPGRADES.get(entry.getKey()).get();
            ItemStack stack = new ItemStack(item);
            helper.assertValueEqual(stack.getMaxStackSize(), entry.getValue(), "a pilha de " + entry.getKey());
            helper.assertTrue(item.upgradeTypes(stack).contains(MiningDrillItem.TYPE), entry.getKey() + " deveria servir na furadeira");
            helper.assertValueEqual(BuiltInRegistries.ITEM.getKey(item).getPath(), "toolupgrade_" + entry.getKey().name().toLowerCase(java.util.Locale.ROOT),
                    "o id de " + entry.getKey());
        }
        ToolUpgradeItem capacity = SWItems.TOOL_UPGRADES.get(Kind.DRILL_CAPACITY).get();
        helper.assertTrue(capacity.upgradeTypes(upgrade(Kind.DRILL_CAPACITY, 1)).containsAll(java.util.Set.of("CHEMTHROWER", "BUZZSAW")),
                "o tanque grande também é da serra e do lança-químicos");
        helper.assertFalse(capacity.canApplyUpgrades(ToolUpgrades.EMPTY.with(ToolUpgrades.MULTITANK), upgrade(Kind.DRILL_CAPACITY, 1)),
                "o tanque grande não entra com o multitanque");
        helper.assertTrue(SWItems.TOOL_UPGRADES.get(Kind.DRILL_LUBE).get().upgradeTypes(upgrade(Kind.DRILL_LUBE, 1)).contains("BUZZSAW"),
                "a lubrificação também é da serra");
        helper.succeed();
    }

    /** Três brocas: velocidade 10 + 6 e dano 7 + 3. */
    @GameTest
    public void augersAddSpeedAndDamage(GameTestHelper helper) {
        ItemStack plain = drill(helper);
        ItemStack augers = drill(helper, upgrade(Kind.DRILL_DAMAGE, 3));
        BlockState stone = Blocks.STONE.defaultBlockState();
        helper.assertValueEqual(plain.getDestroySpeed(stone), 10.0F, "sem brocas");
        helper.assertValueEqual(augers.getDestroySpeed(stone), 16.0F, "com três brocas");
        helper.assertValueEqual(modifier(augers, Attributes.ATTACK_DAMAGE), 10.0, "o dano com três brocas");
        helper.assertValueEqual(drill(helper, upgrade(Kind.DRILL_DAMAGE, 1)).getDestroySpeed(stone), 12.0F, "com uma broca");
        helper.succeed();
    }

    /** O tanque grande leva 4000 CL; o ácido dá Fortuna III; tirando os dois, o tanque volta a 2000 e o que passa vai embora. */
    @GameTest
    public void largeTankAndFortune(GameTestHelper helper) {
        ItemStack drill = drill(helper, upgrade(Kind.DRILL_CAPACITY, 1), upgrade(Kind.DRILL_FORTUNE, 1));
        helper.assertValueEqual(MiningDrillItem.capacity(drill), 4000, "a capacidade com o tanque grande");
        helper.assertValueEqual(ItemFluidStorage.amount(drill), 4000 * MB, "o tanque cheio de 4000 CL");
        helper.assertValueEqual(fortune(helper, drill), 3, "a Fortuna do ácido");

        ItemStack empty = new ItemStack(SWItems.MINING_DRILL.get());
        ToolContents.set(empty, 1, upgrade(Kind.DRILL_CAPACITY, 1));
        ((UpgradeableTool) empty.getItem()).recalculateUpgrades(empty, helper.getLevel());
        SimpleContainer box = new SimpleContainer(empty);
        Storage<FluidVariant> tank = ContainerItemContext.ofSingleSlot(ContainerStorage.of(box, null).getSlot(0)).find(FluidStorage.ITEM);
        try (Transaction tx = Transaction.openOuter()) {
            helper.assertValueEqual(tank.insert(FluidVariant.of(BuiltInRegistries.FLUID.getValue(Identifier.parse("industrialnexus:biodiesel"))),
                    9000 * MB, tx), 4000 * MB, "deveriam entrar 4000 CL");
            tx.commit();
        }

        ToolContents.set(drill, 1, ItemStack.EMPTY);
        ToolContents.set(drill, 2, ItemStack.EMPTY);
        ((UpgradeableTool) drill.getItem()).recalculateUpgrades(drill, helper.getLevel());
        helper.assertValueEqual(MiningDrillItem.capacity(drill), 2000, "a capacidade sem o tanque grande");
        helper.assertValueEqual(ItemFluidStorage.amount(drill), 2000 * MB, "o que passa de 2000 vai embora");
        helper.assertValueEqual(fortune(helper, drill), 0, "sem o ácido, sem Fortuna");
        helper.succeed();
    }

    /** Com a lubrificação, 400 golpes gastam perto de 100 da ponta (uma vez em quatro), e o combustível todo. */
    @GameTest
    public void lubricationSavesTheHead(GameTestHelper helper) {
        ItemStack drill = drill(helper, upgrade(Kind.DRILL_LUBE, 1));
        ServerPlayer player = (ServerPlayer) helper.makeMockServerPlayer(GameType.SURVIVAL);
        Pig pig = helper.spawn(EntityTypes.PIG, new BlockPos(2, 1, 2));
        for (int i = 0; i < 400; i++) drill.hurtEnemy(pig, player);
        int worn = MiningDrillItem.headDamage(drill);
        helper.assertTrue(worn >= 50 && worn <= 160, "a ponta deveria se gastar perto de 100 em 400 golpes, gastou " + worn);
        helper.assertValueEqual(ItemFluidStorage.amount(drill), (MiningDrillItem.CAPACITY - 400) * MB, "o combustível não economiza");
        helper.succeed();
    }

    /**
     * Debaixo d'água sem o tanque de ar a furadeira não cava (velocidade -1, como o evento cancelado do NeoForge) nem
     * colhe; com ele, colhe e cava cinco vezes mais rápido que a conta comum.
     */
    @GameTest
    public void theAirTankWorksUnderwater(GameTestHelper helper) {
        BlockPos feet = helper.absolutePos(new BlockPos(3, 1, 3));
        helper.getLevel().setBlock(feet, Blocks.WATER.defaultBlockState(), Block.UPDATE_ALL);
        helper.getLevel().setBlock(feet.above(), Blocks.WATER.defaultBlockState(), Block.UPDATE_ALL);
        ServerPlayer player = (ServerPlayer) helper.makeMockServerPlayer(GameType.SURVIVAL);
        player.setPos(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5);
        player.baseTick();
        helper.assertTrue(player.isEyeInFluid(FluidTags.WATER), "o jogador deveria estar com os olhos na água");
        BlockState stone = Blocks.STONE.defaultBlockState();

        player.setItemInHand(InteractionHand.MAIN_HAND, drill(helper));
        helper.assertValueEqual(player.getDestroySpeed(stone), -1.0F, "sem o tanque de ar não cava");
        helper.assertFalse(player.hasCorrectToolForDrops(stone), "sem o tanque de ar não colhe");

        player.setItemInHand(InteractionHand.MAIN_HAND, drill(helper, upgrade(Kind.DRILL_WATERPROOF, 1)));
        float plain = 10.0F * (float) player.getAttributeValue(Attributes.BLOCK_BREAK_SPEED);
        plain *= (float) player.getAttributeValue(Attributes.SUBMERGED_MINING_SPEED);
        if (!player.onGround()) plain /= 5.0F;
        helper.assertTrue(Math.abs(player.getDestroySpeed(stone) - plain * 5.0F) < 1.0E-4F,
                "com o tanque, cinco vezes " + plain + ", deu " + player.getDestroySpeed(stone));
        helper.assertTrue(player.hasCorrectToolForDrops(stone), "com o tanque de ar colhe");
        helper.succeed();
    }

    private static WorkbenchBlockEntity workbench(GameTestHelper helper) {
        BlockPos master = helper.absolutePos(new BlockPos(1, 1, 1));
        BlockState state = SWBlocks.ENGINEERS_WORKBENCH.get().defaultBlockState().setValue(WorkbenchBlock.FACING, Direction.NORTH);
        helper.getLevel().setBlock(master, state, Block.UPDATE_ALL);
        helper.getLevel().setBlock(WorkbenchBlock.otherHalf(master, state), state.setValue(WorkbenchBlock.DUMMY, true), Block.UPDATE_ALL);
        return (WorkbenchBlockEntity) helper.getLevel().getBlockEntity(master);
    }

    /** Na prancheta: brocas, tanque de ar e ácido nas três casas; um segundo tanque de ar não entra; tirar as brocas desfaz a soma. */
    @GameTest(maxTicks = 20)
    public void theWorkbenchSumsTheUpgrades(GameTestHelper helper) {
        WorkbenchBlockEntity bench = workbench(helper);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.getInventory().clearContent();
        WorkbenchMenu menu = new WorkbenchMenu(1, player.getInventory(), bench);
        menu.getSlot(0).set(drill(helper));
        int first = WorkbenchMenu.FIRST_TOOL + 1;
        helper.assertFalse(menu.getSlot(first).mayPlace(new ItemStack(SWItems.DRILLHEAD_IRON.get())), "ponta não é melhoria");
        menu.getSlot(first).set(upgrade(Kind.DRILL_DAMAGE, 3));
        menu.getSlot(first + 1).set(upgrade(Kind.DRILL_WATERPROOF, 1));
        helper.assertFalse(menu.getSlot(first + 2).mayPlace(upgrade(Kind.DRILL_WATERPROOF, 1)), "a mesma melhoria não entra duas vezes");
        helper.assertTrue(menu.getSlot(first + 2).mayPlace(upgrade(Kind.DRILL_FORTUNE, 1)), "o ácido entra na terceira");
        menu.getSlot(first + 2).set(upgrade(Kind.DRILL_FORTUNE, 1));

        ItemStack onTable = bench.inventory().getItem(WorkbenchBlockEntity.SLOT_TOOL);
        ToolUpgrades upgrades = UpgradeableTool.upgrades(onTable);
        helper.assertValueEqual(upgrades.getFloat(ToolUpgrades.SPEED), 6.0F, "a velocidade das três brocas");
        helper.assertTrue(upgrades.has(ToolUpgrades.WATERPROOF), "o tanque de ar deveria valer");
        helper.assertValueEqual(fortune(helper, onTable), 3, "a Fortuna do ácido na mesa");
        helper.assertValueEqual(modifier(onTable, Attributes.ATTACK_DAMAGE), 10.0, "o dano com as brocas na mesa");

        menu.getSlot(first).set(ItemStack.EMPTY);
        onTable = bench.inventory().getItem(WorkbenchBlockEntity.SLOT_TOOL);
        helper.assertValueEqual(UpgradeableTool.upgrades(onTable).getFloat(ToolUpgrades.SPEED), 0.0F, "sem as brocas, sem velocidade a mais");
        helper.assertValueEqual(modifier(onTable, Attributes.ATTACK_DAMAGE), 7.0, "sem as brocas, o dano da ponta");
        helper.succeed();
    }
}
