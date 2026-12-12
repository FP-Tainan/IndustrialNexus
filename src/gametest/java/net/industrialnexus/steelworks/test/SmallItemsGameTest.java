package net.industrialnexus.steelworks.test;

import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.industrialnexus.machines.item.ItemFluidStorage;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.WorkbenchBlock;
import net.industrialnexus.steelworks.block.entity.WorkbenchBlockEntity;
import net.industrialnexus.steelworks.item.EarmuffsItem;
import net.industrialnexus.steelworks.item.GliderItem;
import net.industrialnexus.steelworks.item.MiningDrillItem;
import net.industrialnexus.steelworks.menu.WorkbenchMenu;
import net.industrialnexus.steelworks.network.ToolConfigPayload;
import net.industrialnexus.steelworks.recipe.EarmuffsAttachRecipe;
import net.industrialnexus.steelworks.recipe.FluidStackIngredient;
import net.industrialnexus.steelworks.recipe.JerrycanRefillRecipe;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Fatia 8m do Steelworks, primeira parte: o galão de 10 baldes, que despeja no chão, vale como balde nas receitas de
 * bancada (o fluido como ingrediente) e enche a furadeira pela bancada; o protetor de ouvido, que se prende ao capacete
 * e se ajusta na prancheta; e o planador, que se gasta pela conta do IE.
 */
public class SmallItemsGameTest {
    private static final long MB = MiningDrillItem.MB;

    private static Fluid fluid(String name) {
        return BuiltInRegistries.FLUID.getValue(Steelworks.id(name));
    }

    private static ItemStack jerrycan(Fluid fluid, long mb) {
        ItemStack can = new ItemStack(SWItems.JERRYCAN.get());
        if (mb > 0) ItemFluidStorage.set(can, FluidVariant.of(fluid), mb * MB);
        return can;
    }

    /** Jogador de mentira que se gasta: sem o criativo, o desgaste conta. */
    private static ServerPlayer player(GameTestHelper helper, Vec3 feet) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        player.getAbilities().invulnerable = false;
        player.getAbilities().instabuild = false;
        player.getAbilities().mayfly = false;
        player.getAbilities().flying = false;
        player.getInventory().clearContent();
        player.snapTo(feet.x, feet.y, feet.z, 0.0F, 0.0F);
        return player;
    }

    private static Optional<RecipeHolder<CraftingRecipe>> recipe(GameTestHelper helper, CraftingInput input) {
        return helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel());
    }

    /** O galão: 10.000 mB de qualquer fluido, pelo tanque que canos e máquinas veem; e a dica mostra o que tem. */
    @GameTest(maxTicks = 20)
    public void theJerrycanHoldsTenBuckets(GameTestHelper helper) {
        ItemStack can = jerrycan(Fluids.WATER, 0);
        Storage<FluidVariant> storage = ContainerItemContext.withConstant(can).find(FluidStorage.ITEM);
        helper.assertTrue(storage != null, "o galão tem tanque");
        long inserted;
        try (var transaction = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            inserted = storage.insert(FluidVariant.of(fluid("creosote")), 20_000 * MB, transaction);
        }
        helper.assertValueEqual(inserted, 10_000 * MB, "cabem 10 baldes");
        long capacity = 0;
        for (StorageView<FluidVariant> view : storage) capacity += view.getCapacity();
        helper.assertValueEqual(capacity, 10_000 * MB, "capacidade do galão");
        helper.succeed();
    }

    /** Usado no chão, o galão despeja um balde na casa da face; num bloco com tanque, não despeja. */
    @GameTest(maxTicks = 20)
    public void theJerrycanPoursOnTheGround(GameTestHelper helper) {
        BlockPos floor = helper.absolutePos(new BlockPos(1, 1, 1));
        helper.getLevel().setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
        ServerPlayer player = player(helper, Vec3.atCenterOf(floor.above(2)));
        ItemStack can = jerrycan(Fluids.WATER, 3000);
        player.setItemInHand(InteractionHand.MAIN_HAND, can);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false);
        InteractionResult result = can.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        helper.assertTrue(result.consumesAction(), "o galão despejou");
        helper.assertTrue(helper.getLevel().getFluidState(floor.above()).is(net.minecraft.tags.FluidTags.WATER), "água em cima da pedra");
        helper.assertValueEqual(ItemFluidStorage.amount(player.getMainHandItem()) / MB, 2000L, "um balde a menos");
        helper.succeed();
    }

    /**
     * O fluido como ingrediente: o balde e o galão com ao menos um balde servem; o galão com menos, outro fluido ou um
     * balde vazio, não. O alvaiade sai com o galão de etanol, e o galão volta com 1.000 mB a menos; com o balde, o balde
     * volta vazio.
     */
    @GameTest(maxTicks = 20)
    public void theFluidIngredientTakesBucketsAndJerrycans(GameTestHelper helper) {
        Fluid ethanol = fluid("ethanol");
        FluidStackIngredient ingredient = new FluidStackIngredient(ethanol, 1000);
        helper.assertTrue(ingredient.test(new ItemStack(BuiltInRegistries.ITEM.getValue(Steelworks.id("ethanol_bucket")))), "balde de etanol serve");
        helper.assertTrue(ingredient.test(jerrycan(ethanol, 1000)), "galão com um balde serve");
        helper.assertFalse(ingredient.test(jerrycan(ethanol, 999)), "galão com menos de um balde não serve");
        helper.assertFalse(ingredient.test(jerrycan(fluid("creosote"), 5000)), "galão de outro fluido não serve");
        helper.assertFalse(ingredient.test(new ItemStack(Items.WATER_BUCKET)), "balde de água não serve");
        helper.assertFalse(ingredient.test(new ItemStack(Items.BUCKET)), "balde vazio não serve");

        ItemStack lead = new ItemStack(BuiltInRegistries.ITEM.getValue(Steelworks.id("dust_lead")));
        ItemStack flesh = new ItemStack(Items.ROTTEN_FLESH);
        CraftingInput withCan = CraftingInput.of(3, 2, java.util.List.of(jerrycan(ethanol, 4000), flesh.copy(), flesh.copy(), flesh.copy(), lead.copy(),
                ItemStack.EMPTY));
        RecipeHolder<CraftingRecipe> leadWhite = recipe(helper, withCan).orElse(null);
        helper.assertTrue(leadWhite != null, "o alvaiade sai com o galão de etanol");
        ItemStack result = leadWhite.value().assemble(withCan);
        helper.assertTrue(result.is(Items.DYE.pick(net.minecraft.world.item.DyeColor.WHITE)) && result.getCount() == 16, "16 tinturas brancas");
        NonNullList<ItemStack> remaining = leadWhite.value().getRemainingItems(withCan);
        ItemStack back = remaining.stream().filter(stack -> stack.is(SWItems.JERRYCAN.get())).findFirst().orElse(ItemStack.EMPTY);
        helper.assertValueEqual(ItemFluidStorage.amount(back) / MB, 3000L, "o galão volta com um balde a menos");

        CraftingInput withBucket = CraftingInput.of(3, 2, java.util.List.of(new ItemStack(BuiltInRegistries.ITEM.getValue(Steelworks.id("ethanol_bucket"))),
                flesh.copy(), flesh.copy(), flesh.copy(), lead.copy(), ItemStack.EMPTY));
        helper.assertTrue(recipe(helper, withBucket).isPresent(), "o alvaiade sai com o balde de etanol");
        NonNullList<ItemStack> bucketBack = leadWhite.value().getRemainingItems(withBucket);
        helper.assertTrue(bucketBack.stream().anyMatch(stack -> stack.is(Items.BUCKET)), "o balde volta vazio");
        helper.succeed();
    }

    /**
     * O galão enche a furadeira pela bancada: o que couber (2.000 mB) vai para ela e o galão fica com o resto; a furadeira
     * cheia não combina, e um terceiro item desfaz o par.
     */
    @GameTest(maxTicks = 20)
    public void theJerrycanRefillsTheDrill(GameTestHelper helper) {
        Fluid biodiesel = fluid("biodiesel");
        ItemStack can = jerrycan(biodiesel, 5000);
        ItemStack drill = new ItemStack(SWItems.MINING_DRILL.get());
        CraftingInput input = CraftingInput.of(2, 1, java.util.List.of(can, drill));
        helper.assertTrue(JerrycanRefillRecipe.INSTANCE.matches(input, helper.getLevel()), "galão com a furadeira vazia combina");
        ItemStack filled = JerrycanRefillRecipe.INSTANCE.assemble(input);
        helper.assertTrue(filled.is(SWItems.MINING_DRILL.get()), "sai a furadeira");
        helper.assertValueEqual(ItemFluidStorage.amount(filled) / MB, (long) MiningDrillItem.CAPACITY, "a furadeira sai cheia");
        ItemStack left = JerrycanRefillRecipe.INSTANCE.getRemainingItems(input).get(0);
        helper.assertValueEqual(ItemFluidStorage.amount(left) / MB, 5000L - MiningDrillItem.CAPACITY, "o galão fica com o resto");
        helper.assertFalse(JerrycanRefillRecipe.INSTANCE.matches(CraftingInput.of(2, 1, java.util.List.of(can, filled)), helper.getLevel()),
                "furadeira cheia não combina");
        helper.assertFalse(JerrycanRefillRecipe.INSTANCE.matches(CraftingInput.of(3, 1, java.util.List.of(can, drill, new ItemStack(Items.STICK))),
                helper.getLevel()), "um terceiro item desfaz o par");
        helper.assertFalse(JerrycanRefillRecipe.INSTANCE.matches(CraftingInput.of(2, 1, java.util.List.of(jerrycan(fluid("creosote"), 5000), drill)),
                helper.getLevel()), "creosoto não é combustível de furadeira");
        helper.succeed();
    }

    /**
     * O protetor de ouvido com um capacete fica preso; o capacete sozinho solta e devolve o protetor; a abóbora não é
     * capacete; e o protetor preso no capacete vale como posto na cabeça.
     */
    @GameTest(maxTicks = 20)
    public void theEarmuffsAttachToTheHelmet(GameTestHelper helper) {
        ItemStack muffs = new ItemStack(SWItems.EARMUFFS.get());
        ItemStack helmet = new ItemStack(Items.IRON_HELMET);
        CraftingInput attach = CraftingInput.of(2, 1, java.util.List.of(muffs, helmet));
        helper.assertTrue(EarmuffsAttachRecipe.INSTANCE.matches(attach, helper.getLevel()), "protetor e capacete combinam");
        ItemStack fitted = EarmuffsAttachRecipe.INSTANCE.assemble(attach);
        helper.assertTrue(fitted.is(Items.IRON_HELMET) && fitted.has(SWComponents.CONTAINED_EARMUFF.get()), "capacete com o protetor");
        helper.assertFalse(EarmuffsAttachRecipe.INSTANCE.matches(CraftingInput.of(2, 1, java.util.List.of(muffs, fitted)), helper.getLevel()),
                "capacete que já tem protetor não leva outro");
        helper.assertFalse(EarmuffsAttachRecipe.INSTANCE.matches(CraftingInput.of(2, 1, java.util.List.of(muffs, new ItemStack(Items.CARVED_PUMPKIN))),
                helper.getLevel()), "abóbora não é capacete");
        CraftingInput detach = CraftingInput.of(1, 1, java.util.List.of(fitted));
        helper.assertTrue(EarmuffsAttachRecipe.INSTANCE.matches(detach, helper.getLevel()), "capacete sozinho solta");
        helper.assertFalse(EarmuffsAttachRecipe.INSTANCE.assemble(detach).has(SWComponents.CONTAINED_EARMUFF.get()), "capacete solto");
        helper.assertTrue(EarmuffsAttachRecipe.INSTANCE.getRemainingItems(detach).get(0).is(SWItems.EARMUFFS.get()), "o protetor volta na grade");

        ServerPlayer player = player(helper, Vec3.atCenterOf(helper.absolutePos(new BlockPos(1, 1, 1))));
        player.setItemSlot(EquipmentSlot.HEAD, fitted);
        helper.assertTrue(EarmuffsItem.worn(player).is(SWItems.EARMUFFS.get()), "o protetor preso vale na cabeça");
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
     * Na prancheta o protetor esconde as entradas e se ajusta pela mensagem da tela: a caixinha tira uma categoria, e a
     * barra (quanto o som cai) deixa o volume em 95% menos ela. Fora do menu aberto, a mensagem não vale.
     */
    @GameTest(maxTicks = 20)
    public void theWorkbenchConfiguresTheEarmuffs(GameTestHelper helper) {
        WorkbenchBlockEntity bench = workbench(helper);
        ServerPlayer player = player(helper, Vec3.atCenterOf(helper.absolutePos(new BlockPos(1, 1, 2))));
        WorkbenchMenu menu = new WorkbenchMenu(7, player.getInventory(), bench);
        ItemStack muffs = new ItemStack(SWItems.EARMUFFS.get());
        helper.assertTrue(menu.getSlot(0).mayPlace(muffs), "o protetor entra na prancheta");
        menu.getSlot(0).set(muffs);
        helper.assertTrue(menu.inputsHidden(), "as entradas somem");
        helper.assertFalse(menu.getSlot(WorkbenchMenu.FIRST_INPUT).isActive(), "a primeira entrada some");

        new ToolConfigPayload(7, "block", false, 0.0F).apply(player);
        helper.assertTrue(EarmuffsItem.data(menu.getSlot(0).getItem()).affectedCategories().contains("block"), "sem o menu aberto, nada muda");
        player.containerMenu = menu;
        new ToolConfigPayload(7, "block", false, 0.0F).apply(player);
        new ToolConfigPayload(7, "reductionValue", true, 0.5F).apply(player);
        EarmuffsItem.EarmuffData data = EarmuffsItem.data(bench.inventory().getItem(WorkbenchBlockEntity.SLOT_TOOL));
        helper.assertFalse(data.affectedCategories().contains("block"), "blocos desmarcado");
        helper.assertTrue(data.affectedCategories().contains("hostile"), "monstros continua marcado");
        helper.assertTrue(Math.abs(data.volumeMod() - 0.45F) < 1.0E-4F, "volume que fica: 95% - 50% = " + data.volumeMod());
        helper.assertTrue(Math.abs(SWItems.EARMUFFS.get().floatOptions(muffs).get(0).value() - 0.5F) < 1.0E-4F, "a barra mostra 50%");
        player.containerMenu = player.inventoryMenu;
        helper.succeed();
    }

    /** O planador se veste pelo uso só com o peito vazio. */
    @GameTest(maxTicks = 20)
    public void theGliderEquipsOnUse(GameTestHelper helper) {
        ServerPlayer player = player(helper, Vec3.atCenterOf(helper.absolutePos(new BlockPos(1, 1, 1))));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SWItems.GLIDER.get()));
        helper.assertTrue(player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND).consumesAction(), "veste o planador");
        helper.assertTrue(player.getItemBySlot(EquipmentSlot.CHEST).is(SWItems.GLIDER.get()), "planador no peito");
        helper.assertTrue(player.getMainHandItem().isEmpty(), "a mão ficou vazia");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SWItems.GLIDER.get()));
        helper.assertFalse(player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND).consumesAction(),
                "com o peito ocupado não troca");
        helper.succeed();
    }

    /**
     * Planando com o planador: a cada 20 tiques se gasta 1 devagar e 3 acima de 1,5 bloco por tique (o élitro do jogo
     * gastaria 1 nos dois casos); quase quebrado, não plana mais.
     */
    @GameTest(maxTicks = 100)
    public void theGliderWearsByTheIERule(GameTestHelper helper) {
        int slow = glide(helper, new BlockPos(1, 3, 1), 0.5);
        int fast = glide(helper, new BlockPos(3, 3, 1), 2.0);
        helper.assertValueEqual(slow, 2, "devagar: 1 a cada 20 tiques");
        helper.assertValueEqual(fast, 6, "rápido: 3 a cada 20 tiques");
        ItemStack worn = new ItemStack(SWItems.GLIDER.get());
        worn.setDamageValue(worn.getMaxDamage() - 1);
        helper.assertFalse(net.minecraft.world.entity.LivingEntity.canGlideUsing(worn, EquipmentSlot.CHEST), "quase quebrado não plana");
        helper.assertTrue(net.minecraft.world.entity.LivingEntity.canGlideUsing(new ItemStack(SWItems.GLIDER.get()), EquipmentSlot.CHEST),
                "inteiro plana");
        helper.succeed();
    }

    /** Quanto o planador se gasta em 40 tiques de voo à velocidade dada, segurando o jogador no ar. */
    private static int glide(GameTestHelper helper, BlockPos at, double speed) {
        Vec3 feet = Vec3.atBottomCenterOf(helper.absolutePos(at));
        ServerPlayer player = player(helper, feet);
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(SWItems.GLIDER.get()));
        player.setOnGround(false);
        helper.assertTrue(player.tryToStartFallFlying(), "começa a planar");
        for (int tick = 0; tick < 40; tick++) {
            player.snapTo(feet.x, feet.y, feet.z, 0.0F, 0.0F);
            player.setOnGround(false);
            player.setDeltaMovement(speed, 0.0, 0.0);
            player.tickCount++;
            player.doTick();
        }
        int damage = player.getItemBySlot(EquipmentSlot.CHEST).getDamageValue();
        player.discard();
        return damage;
    }
}
