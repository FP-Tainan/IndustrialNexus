package net.industrialnexus.steelworks.test;

import java.util.List;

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
import net.industrialnexus.steelworks.item.DrillheadItem;
import net.industrialnexus.steelworks.item.MiningDrillItem;
import net.industrialnexus.steelworks.item.tool.ToolContents;
import net.industrialnexus.steelworks.menu.WorkbenchMenu;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.Repairable;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;

/**
 * Fatia 8c do Steelworks: a furadeira de mineração ({@code DrillItem}) e as pontas ({@code DrillheadItem}). Só aceita
 * biodiesel; sem ponta ou sem combustível não serve; a ponta de aço cava 3×3 e a de ferro 2×2, puxando para o lado do
 * golpe; agachado ou no modo de um bloco, só um; cada bloco gasta 1 da ponta (3 no que não é de picareta nem pá) e
 * 1 CL; a ponta gasta para o buraco; debaixo d'água não dá drop. Na prancheta, as casas da ponta e das melhorias.
 */
public class MiningDrillGameTest {
    private static final long MB = MiningDrillItem.MB;

    private static Fluid fluid(String id) {
        return BuiltInRegistries.FLUID.getValue(Identifier.parse(id));
    }

    /** Uma furadeira com essa ponta e o tanque cheio de biodiesel. */
    private static ItemStack drill(Item head, boolean fuel) {
        ItemStack drill = new ItemStack(SWItems.MINING_DRILL.get());
        if (head != null) MiningDrillItem.setHead(drill, new ItemStack(head));
        if (fuel) ItemFluidStorage.set(drill, FluidVariant.of(fluid("industrialnexus:biodiesel")), MiningDrillItem.CAPACITY * MB);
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

    /** Os números das pontas do IE: aço a 10 com dano 7 e 10000 usos, ferro a 9 com dano 6 e 6000; consertam com o lingote. */
    @GameTest
    public void theHeadsAndTheTool(GameTestHelper helper) {
        ItemStack steel = drill(SWItems.DRILLHEAD_STEEL.get(), true);
        ItemStack iron = drill(SWItems.DRILLHEAD_IRON.get(), true);
        BlockState stone = Blocks.STONE.defaultBlockState();
        helper.assertValueEqual(steel.getDestroySpeed(stone), 10.0F, "a velocidade da ponta de aço");
        helper.assertValueEqual(iron.getDestroySpeed(stone), 9.0F, "a velocidade da ponta de ferro");
        helper.assertTrue(steel.isCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState()), "a de aço colhe como diamante (obsidiana)");
        helper.assertFalse(iron.isCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState()), "a de ferro não colhe obsidiana");
        helper.assertTrue(iron.isCorrectToolForDrops(Blocks.DIAMOND_ORE.defaultBlockState()), "a de ferro colhe diamante");
        helper.assertTrue(steel.isCorrectToolForDrops(Blocks.DIRT.defaultBlockState()), "o que é de pá também é da furadeira");
        helper.assertFalse(steel.isCorrectToolForDrops(Blocks.OAK_LOG.defaultBlockState()), "o que é de machado não é");
        helper.assertValueEqual(modifier(steel, Attributes.ATTACK_DAMAGE), 7.0, "o dano da ponta de aço");
        helper.assertValueEqual(modifier(iron, Attributes.ATTACK_DAMAGE), 6.0, "o dano da ponta de ferro");
        helper.assertValueEqual(modifier(steel, Attributes.ATTACK_SPEED), -2.5, "a velocidade de golpe");
        helper.assertValueEqual(new ItemStack(SWItems.DRILLHEAD_STEEL.get()).getMaxDamage(), 10000, "os usos da ponta de aço");
        helper.assertValueEqual(new ItemStack(SWItems.DRILLHEAD_IRON.get()).getMaxDamage(), 6000, "os usos da ponta de ferro");
        Repairable repair = new ItemStack(SWItems.DRILLHEAD_STEEL.get()).get(DataComponents.REPAIRABLE);
        helper.assertTrue(repair != null && repair.isValidRepairItem(new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse("industrialnexus:ingot_steel")))),
                "a ponta de aço se conserta com lingote de aço");
        // sem ponta ou sem combustível, é um bloco de ferro na mão
        for (ItemStack useless : List.of(drill(null, true), drill(SWItems.DRILLHEAD_STEEL.get(), false))) {
            helper.assertFalse(MiningDrillItem.canToolBeUsed(useless), "sem ponta ou sem combustível não deveria servir");
            helper.assertValueEqual(useless.getDestroySpeed(stone), 1.0F, "a velocidade sem poder usar");
            helper.assertFalse(useless.isCorrectToolForDrops(stone), "sem poder usar não colhe");
            helper.assertValueEqual(modifier(useless, Attributes.ATTACK_DAMAGE), 0.0, "sem poder usar não tem dano");
        }
        helper.assertFalse(new ItemStack(SWItems.MINING_DRILL.get()).isEnchantable(), "a furadeira não se encanta");
        helper.succeed();
    }

    /** O tanque leva 2000 CL e só de combustível de furadeira: o biodiesel entra, a água não. */
    @GameTest
    public void onlyBiodieselGoesIn(GameTestHelper helper) {
        SimpleContainer box = new SimpleContainer(new ItemStack(SWItems.MINING_DRILL.get()));
        ContainerItemContext context = ContainerItemContext.ofSingleSlot(ContainerStorage.of(box, null).getSlot(0));
        Storage<FluidVariant> tank = context.find(FluidStorage.ITEM);
        helper.assertTrue(tank != null, "a furadeira deveria ter tanque");
        try (Transaction tx = Transaction.openOuter()) {
            helper.assertValueEqual(tank.insert(FluidVariant.of(fluid("minecraft:water")), 1000 * MB, tx), 0L, "a água não deveria entrar");
            helper.assertValueEqual(tank.insert(FluidVariant.of(fluid("industrialnexus:biodiesel")), 5000 * MB, tx), 2000 * MB,
                    "deveriam entrar 2000 CL de biodiesel");
            tx.commit();
        }
        helper.assertValueEqual(ItemFluidStorage.amount(box.getItem(0)), 2000 * MB, "o tanque cheio");
        helper.succeed();
    }

    /** Um jogador sobrevivente olhando para o meio de uma parede, ao longo de X absoluto (a arena pode estar girada). */
    private record Wall(ServerPlayer player, BlockPos center) {}

    private static Wall wall(GameTestHelper helper, Block around, Block middle, ItemStack drill, double aimY, double aimZ) {
        BlockPos center = helper.absolutePos(new BlockPos(4, 3, 4));
        for (int dy = -1; dy <= 1; dy++) {
            for (int dz = -1; dz <= 1; dz++) {
                helper.getLevel().setBlock(center.offset(0, dy, dz), (dy == 0 && dz == 0 ? middle : around).defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        helper.getLevel().setBlock(center.east(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        ServerPlayer player = (ServerPlayer) helper.makeMockServerPlayer(GameType.SURVIVAL);
        Vec3 target = new Vec3(center.getX(), center.getY() + aimY, center.getZ() + aimZ);
        player.setPos(center.getX() - 2.0, target.y - player.getEyeHeight(), target.z);
        // (o lookAt do ServerPlayer manda pacote, e o jogador de mentira não tem ligação)
        Vec3 look = target.subtract(player.getEyePosition());
        player.setYRot((float) (Math.toDegrees(Math.atan2(look.z, look.x)) - 90.0));
        player.setXRot((float) -Math.toDegrees(Math.atan2(look.y, look.horizontalDistance())));
        player.setYHeadRot(player.getYRot());
        player.setItemInHand(InteractionHand.MAIN_HAND, drill);
        return new Wall(player, center);
    }

    private static int broken(GameTestHelper helper, BlockPos center) {
        int count = 0;
        for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) if (helper.getLevel().getBlockState(center.offset(0, dy, dz)).isAir()) count++;
        return count;
    }

    /** A ponta de aço tira os nove da parede, um só de fundo; cada um gasta 1 da ponta e 1 CL. */
    @GameTest
    public void theSteelHeadDigsThreeByThree(GameTestHelper helper) {
        Wall wall = wall(helper, Blocks.STONE, Blocks.STONE, drill(SWItems.DRILLHEAD_STEEL.get(), true), 0.5, 0.5);
        wall.player().gameMode.destroyBlock(wall.center());
        ItemStack drill = wall.player().getMainHandItem();
        helper.assertValueEqual(broken(helper, wall.center()), 9, "os blocos tirados da parede");
        helper.assertTrue(helper.getLevel().getBlockState(wall.center().east()).is(Blocks.STONE), "o de trás deveria ficar (um de fundo)");
        helper.assertValueEqual(MiningDrillItem.headDamage(drill), 9, "o desgaste da ponta");
        helper.assertValueEqual(ItemFluidStorage.amount(drill), (MiningDrillItem.CAPACITY - 9) * MB, "o combustível gasto");
        helper.succeed();
    }

    /** A ponta de ferro faz 2×2, para o lado da face onde o golpe caiu (aqui, embaixo e para trás em Z). */
    @GameTest
    public void theIronHeadLeansToTheHit(GameTestHelper helper) {
        Wall wall = wall(helper, Blocks.STONE, Blocks.STONE, drill(SWItems.DRILLHEAD_IRON.get(), true), 0.25, 0.25);
        wall.player().gameMode.destroyBlock(wall.center());
        BlockPos c = wall.center();
        helper.assertValueEqual(broken(helper, c), 4, "os blocos tirados da parede");
        for (BlockPos pos : List.of(c, c.below(), c.north(), c.below().north())) {
            helper.assertTrue(helper.getLevel().getBlockState(pos).isAir(), "deveria ter tirado " + pos);
        }
        helper.succeed();
    }

    /** Agachado, ou no modo de um bloco só, sai só o do meio. */
    @GameTest
    public void sneakingOrSingleModeDigsOne(GameTestHelper helper) {
        Wall sneaking = wall(helper, Blocks.STONE, Blocks.STONE, drill(SWItems.DRILLHEAD_STEEL.get(), true), 0.5, 0.5);
        sneaking.player().setShiftKeyDown(true);
        sneaking.player().gameMode.destroyBlock(sneaking.center());
        helper.assertValueEqual(broken(helper, sneaking.center()), 1, "agachado");
        ItemStack single = drill(SWItems.DRILLHEAD_STEEL.get(), true);
        single.set(SWComponents.DRILL_SINGLE_BLOCK.get(), true);
        Wall mode = wall(helper, Blocks.STONE, Blocks.STONE, single, 0.5, 0.5);
        mode.player().gameMode.destroyBlock(mode.center());
        helper.assertValueEqual(broken(helper, mode.center()), 1, "no modo de um bloco");
        helper.assertValueEqual(MiningDrillItem.headDamage(mode.player().getMainHandItem()), 1, "um bloco, um de desgaste");
        helper.succeed();
    }

    /** Cavando terra no meio da pedra, a pedra fica: só sai o que não é bem mais duro que o do meio. */
    @GameTest
    public void harderBlocksAroundStay(GameTestHelper helper) {
        Wall wall = wall(helper, Blocks.STONE, Blocks.DIRT, drill(SWItems.DRILLHEAD_STEEL.get(), true), 0.5, 0.5);
        wall.player().gameMode.destroyBlock(wall.center());
        helper.assertValueEqual(broken(helper, wall.center()), 1, "só a terra");
        Wall soft = wall(helper, Blocks.DIRT, Blocks.STONE, drill(SWItems.DRILLHEAD_STEEL.get(), true), 0.5, 0.5);
        soft.player().gameMode.destroyBlock(soft.center());
        helper.assertValueEqual(broken(helper, soft.center()), 9, "a terra em volta da pedra sai junto");
        helper.succeed();
    }

    /** O que não é de picareta nem de pá gasta 3 e não abre buraco; a ponta gasta no fim para o buraco. */
    @GameTest
    public void wrongBlocksAndWornHeads(GameTestHelper helper) {
        Wall planks = wall(helper, Blocks.OAK_PLANKS, Blocks.OAK_PLANKS, drill(SWItems.DRILLHEAD_STEEL.get(), true), 0.5, 0.5);
        planks.player().gameMode.destroyBlock(planks.center());
        helper.assertValueEqual(broken(helper, planks.center()), 1, "tábuas: só a do meio");
        helper.assertValueEqual(MiningDrillItem.headDamage(planks.player().getMainHandItem()), 3, "tábua gasta 3");

        ItemStack worn = drill(SWItems.DRILLHEAD_STEEL.get(), true);
        ItemStack head = MiningDrillItem.head(worn);
        head.setDamageValue(DrillheadItem.wornDamage(head) - 1);
        MiningDrillItem.setHead(worn, head);
        Wall last = wall(helper, Blocks.STONE, Blocks.STONE, worn, 0.5, 0.5);
        last.player().gameMode.destroyBlock(last.center());
        helper.assertValueEqual(broken(helper, last.center()), 1, "com a ponta no fim, só o do meio");
        helper.assertFalse(MiningDrillItem.canToolBeUsed(last.player().getMainHandItem()), "a ponta gasta não serve mais");
        // no 26.4 o dano igual ao máximo não é válido: a ponta gasta para um antes e continua na furadeira
        ItemStack spent = MiningDrillItem.head(last.player().getMainHandItem());
        helper.assertTrue(spent.is(SWItems.DRILLHEAD_STEEL.get()), "a ponta gasta continua na furadeira");
        helper.assertValueEqual(spent.getDamageValue(), DrillheadItem.wornDamage(spent), "o dano da ponta gasta");
        last.player().gameMode.destroyBlock(last.center().above());
        helper.assertValueEqual(MiningDrillItem.head(last.player().getMainHandItem()).getDamageValue(), DrillheadItem.wornDamage(spent),
                "gasta, ela não passa do dano de gasta");
        helper.succeed();
    }

    /** O golpe gasta 1 da ponta e 1 CL ({@code hurtEnemy}). */
    @GameTest
    public void hittingWearsTheHead(GameTestHelper helper) {
        ItemStack drill = drill(SWItems.DRILLHEAD_STEEL.get(), true);
        ServerPlayer player = (ServerPlayer) helper.makeMockServerPlayer(GameType.SURVIVAL);
        Pig pig = helper.spawn(EntityTypes.PIG, new BlockPos(2, 1, 2));
        drill.hurtEnemy(pig, player);
        helper.assertValueEqual(MiningDrillItem.headDamage(drill), 1, "o desgaste do golpe");
        helper.assertValueEqual(ItemFluidStorage.amount(drill), (MiningDrillItem.CAPACITY - 1) * MB, "o combustível do golpe");
        helper.succeed();
    }

    /** Com a cabeça debaixo d'água a furadeira não colhe nada ({@code handleUnderwaterDrill}). */
    @GameTest
    public void underwaterItGivesNothing(GameTestHelper helper) {
        BlockPos feet = helper.absolutePos(new BlockPos(3, 1, 3));
        helper.getLevel().setBlock(feet, Blocks.WATER.defaultBlockState(), Block.UPDATE_ALL);
        helper.getLevel().setBlock(feet.above(), Blocks.WATER.defaultBlockState(), Block.UPDATE_ALL);
        ServerPlayer player = (ServerPlayer) helper.makeMockServerPlayer(GameType.SURVIVAL);
        player.setPos(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5);
        player.setItemInHand(InteractionHand.MAIN_HAND, drill(SWItems.DRILLHEAD_STEEL.get(), true));
        player.baseTick();
        helper.assertTrue(player.isEyeInFluid(net.minecraft.tags.FluidTags.WATER), "o jogador deveria estar com os olhos na água");
        helper.assertFalse(player.hasCorrectToolForDrops(Blocks.STONE.defaultBlockState()), "debaixo d'água não deveria colher");
        helper.assertFalse(player.hasCorrectToolForDrops(Blocks.DIRT.defaultBlockState()), "nem terra");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
        helper.assertTrue(player.hasCorrectToolForDrops(Blocks.STONE.defaultBlockState()), "a picareta comum continua colhendo");
        helper.succeed();
    }

    private static WorkbenchBlockEntity workbench(GameTestHelper helper) {
        BlockPos master = helper.absolutePos(new BlockPos(1, 1, 1));
        BlockState state = SWBlocks.ENGINEERS_WORKBENCH.get().defaultBlockState().setValue(WorkbenchBlock.FACING, Direction.NORTH);
        helper.getLevel().setBlock(master, state, Block.UPDATE_ALL);
        helper.getLevel().setBlock(WorkbenchBlock.otherHalf(master, state), state.setValue(WorkbenchBlock.DUMMY, true), Block.UPDATE_ALL);
        return (WorkbenchBlockEntity) helper.getLevel().getBlockEntity(master);
    }

    /**
     * A furadeira na prancheta: as entradas somem, aparecem a casa da ponta em (98, 22) e três de melhoria embaixo. A
     * ponta posta vai para dentro do item; um lingote não entra na casa da ponta; tirar a furadeira a leva com a ponta.
     */
    @GameTest(maxTicks = 20)
    public void theWorkbenchMountsTheHead(GameTestHelper helper) {
        WorkbenchBlockEntity bench = workbench(helper);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.getInventory().clearContent();
        WorkbenchMenu menu = new WorkbenchMenu(1, player.getInventory(), bench);
        helper.assertFalse(menu.toolMode(), "sem nada na mesa não há casas de ferramenta");
        menu.getSlot(0).set(drill(null, true));
        helper.assertTrue(menu.toolMode(), "a furadeira deveria mostrar as casas dela");
        helper.assertFalse(menu.getSlot(WorkbenchMenu.FIRST_INPUT).isActive(), "as entradas da planta somem");
        int[][] places = {{98, 22}, {78, 52}, {98, 52}, {118, 52}};
        for (int i = 0; i < places.length; i++) {
            var slot = menu.getSlot(WorkbenchMenu.FIRST_TOOL + i);
            helper.assertTrue(slot.isActive() && slot.x == places[i][0] && slot.y == places[i][1], "a casa " + i + " no lugar do IE: " + slot.x + "," + slot.y);
        }
        helper.assertFalse(menu.getSlot(WorkbenchMenu.FIRST_TOOL + 4).isActive(), "a quinta casa fica escondida");
        helper.assertFalse(menu.getSlot(WorkbenchMenu.FIRST_TOOL).mayPlace(new ItemStack(Items.IRON_INGOT)), "lingote não é ponta");
        helper.assertFalse(menu.getSlot(WorkbenchMenu.FIRST_TOOL + 1).mayPlace(new ItemStack(SWItems.DRILLHEAD_STEEL.get())),
                "ponta não é melhoria");

        menu.getSlot(WorkbenchMenu.FIRST_TOOL).set(new ItemStack(SWItems.DRILLHEAD_STEEL.get()));
        ItemStack onTable = bench.inventory().getItem(WorkbenchBlockEntity.SLOT_TOOL);
        helper.assertTrue(MiningDrillItem.head(onTable).is(SWItems.DRILLHEAD_STEEL.get()), "a ponta deveria ir para dentro da furadeira");
        helper.assertTrue(MiningDrillItem.canToolBeUsed(onTable), "com ponta e combustível ela serve");
        helper.assertValueEqual(modifier(onTable, Attributes.ATTACK_DAMAGE), 7.0, "o dano chega com a ponta");

        menu.clicked(0, 0, ContainerInput.PICKUP, player);
        ItemStack carried = menu.getCarried();
        helper.assertTrue(carried.is(SWItems.MINING_DRILL.get()) && MiningDrillItem.head(carried).is(SWItems.DRILLHEAD_STEEL.get()),
                "tirar a furadeira a leva com a ponta");
        helper.assertFalse(menu.toolMode(), "sem a furadeira as casas somem");
        helper.assertTrue(menu.getSlot(WorkbenchMenu.FIRST_INPUT).isActive(), "e as entradas voltam");
        helper.assertTrue(ToolContents.items(bench.inventory().getItem(WorkbenchBlockEntity.SLOT_TOOL)).isEmpty(), "a mesa fica vazia");
        helper.succeed();
    }
}
