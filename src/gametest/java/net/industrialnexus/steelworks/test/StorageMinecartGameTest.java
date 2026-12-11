package net.industrialnexus.steelworks.test;

import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.industrialnexus.ic2.fluid.StoredFluid;
import net.industrialnexus.ic2.registry.IC2Components;
import net.industrialnexus.steelworks.entity.BarrelMinecart;
import net.industrialnexus.steelworks.entity.CrateMinecart;
import net.industrialnexus.steelworks.registry.SWEntities;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DetectorRailBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Fatia 7ag do Steelworks: os carrinhos de mina com caixote e barril. Postos pelo item (como o trilho e o distribuidor
 * fazem), recebem o que o item leva; quebrados, viram um item só com o conteúdo dentro; o funil enche o do caixote (sem
 * caixa de shulker); o do caixote reforçado aguenta a explosão que desfaz o comum; o do barril enche com balde, com as
 * recusas do barril de madeira; e o trilho detector lê o quanto ele está cheio.
 */
public class StorageMinecartGameTest {
    private static final BlockPos RAIL = new BlockPos(3, 1, 3);

    /** Um trilho em {@code rel} e o carrinho que {@code stack} põe nele, pelo mesmo caminho do item e do distribuidor. */
    private static <T extends AbstractMinecart> T cart(GameTestHelper helper, BlockPos rel, ItemStack stack, Class<T> kind) {
        helper.setBlock(rel.below(), Blocks.STONE);
        helper.setBlock(rel, Blocks.RAIL);
        BlockPos abs = helper.absolutePos(rel);
        AbstractMinecart cart = AbstractMinecart.createMinecart(helper.getLevel(), abs.getX() + 0.5, abs.getY() + 0.0625, abs.getZ() + 0.5,
                EntitySpawnReason.DISPENSER, stack, null);
        if (!kind.isInstance(cart)) throw helper.assertionException("o item deveria pôr um " + kind.getSimpleName() + ": " + cart);
        helper.getLevel().addFreshEntity(cart);
        return kind.cast(cart);
    }

    private static List<ItemStack> drops(GameTestHelper helper, BlockPos rel) {
        BlockPos abs = helper.absolutePos(rel);
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(2.5)).stream().map(ItemEntity::getItem).toList();
    }

    private static int count(List<ItemStack> stacks, Item item) {
        return stacks.stream().filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    private static int count(AbstractMinecart cart, Item item) {
        int total = 0;
        if (cart instanceof CrateMinecart crate) {
            for (int i = 0; i < crate.getContainerSize(); i++) if (crate.getItem(i).is(item)) total += crate.getItem(i).getCount();
        }
        return total;
    }

    private static void breakCart(GameTestHelper helper, AbstractMinecart cart) {
        cart.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 100.0F);
    }

    private static ItemStack withFluid(Item item, FluidVariant fluid, long buckets) {
        ItemStack stack = new ItemStack(item);
        stack.set(IC2Components.STORED_FLUID.get(), new StoredFluid(fluid, buckets * FluidConstants.BUCKET));
        return stack;
    }

    /** O item leva o conteúdo para o carrinho e, quebrado o carrinho, volta a levá-lo, sem nada espalhado. */
    @GameTest
    public void crateCartCarriesItsLoad(GameTestHelper helper) {
        ItemStack stack = new ItemStack(SWItems.MINECART_WOODEN_CRATE.get());
        stack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.COBBLESTONE, 64), new ItemStack(Items.IRON_INGOT, 5))));
        CrateMinecart cart = cart(helper, RAIL, stack, CrateMinecart.class);
        helper.assertFalse(cart.reinforced(), "o do caixote de madeira não é o reforçado");
        helper.assertTrue(cart.getDisplayBlockState().is(net.industrialnexus.steelworks.registry.SWBlocks.CRATE.get()), "dentro vai o caixote: " + cart.getDisplayBlockState());
        helper.assertTrue(count(cart, Items.COBBLESTONE) == 64 && count(cart, Items.IRON_INGOT) == 5, "o carrinho deveria receber o que o item leva");
        cart.setItem(2, new ItemStack(Items.GOLD_INGOT, 3));
        breakCart(helper, cart);
        helper.assertTrue(cart.isRemoved(), "o carrinho deveria se desfazer");
        List<ItemStack> drops = drops(helper, RAIL);
        helper.assertTrue(count(drops, Items.COBBLESTONE) == 0 && count(drops, Items.GOLD_INGOT) == 0, "nada deveria cair solto: " + drops);
        ItemStack item = drops.stream().filter(s -> s.is(SWItems.MINECART_WOODEN_CRATE.get())).findFirst()
                .orElseThrow(() -> helper.assertionException("o carrinho deveria cair como item: " + drops));
        List<ItemStack> inside = item.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItemCopyStream().toList();
        helper.assertTrue(count(inside, Items.COBBLESTONE) == 64 && count(inside, Items.IRON_INGOT) == 5 && count(inside, Items.GOLD_INGOT) == 3,
                "o item deveria levar o conteúdo: " + inside);
        helper.assertValueEqual(drops.size(), 1, "itens caídos");
        helper.succeed();
    }

    /** O funil em cima enche o carrinho como enche um baú; a caixa de shulker não entra, como no caixote. */
    @GameTest(maxTicks = 100)
    public void hopperFillsTheCrateCart(GameTestHelper helper) {
        CrateMinecart cart = cart(helper, RAIL, new ItemStack(SWItems.MINECART_REINFORCED_CRATE.get()), CrateMinecart.class);
        helper.setBlock(RAIL.above(), Blocks.HOPPER);
        HopperBlockEntity hopper = helper.getBlockEntity(RAIL.above(), HopperBlockEntity.class);
        hopper.setItem(0, new ItemStack(Items.SHULKER_BOX));
        hopper.setItem(1, new ItemStack(Items.COBBLESTONE, 3));
        helper.assertFalse(cart.canPlaceItem(0, new ItemStack(Items.SHULKER_BOX)), "a caixa de shulker não entra no caixote");
        helper.succeedWhen(() -> {
            helper.assertTrue(count(cart, Items.COBBLESTONE) == 3, "o funil deveria passar as pedras: " + count(cart, Items.COBBLESTONE));
            helper.assertTrue(count(cart, Items.SHULKER_BOX) == 0 && hopper.getItem(0).is(Items.SHULKER_BOX), "a caixa de shulker fica no funil");
        });
    }

    /** A explosão desfaz o carrinho do caixote comum (que cai com o conteúdo) e não toca no do reforçado. */
    @GameTest
    public void reinforcedCartShrugsOffExplosions(GameTestHelper helper) {
        BlockPos woodenAt = new BlockPos(1, 1, 3), reinforcedAt = new BlockPos(5, 1, 3);
        ItemStack woodenStack = new ItemStack(SWItems.MINECART_WOODEN_CRATE.get());
        woodenStack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIAMOND, 2))));
        CrateMinecart wooden = cart(helper, woodenAt, woodenStack, CrateMinecart.class);
        CrateMinecart reinforced = cart(helper, reinforcedAt, new ItemStack(SWItems.MINECART_REINFORCED_CRATE.get()), CrateMinecart.class);
        helper.assertTrue(reinforced.reinforced(), "o do caixote reforçado");
        Vec3 center = Vec3.atCenterOf(helper.absolutePos(new BlockPos(3, 1, 3)));
        helper.getLevel().explode(null, center.x, center.y, center.z, 2.0F, Level.ExplosionInteraction.NONE);
        helper.assertTrue(wooden.isRemoved(), "o carrinho do caixote comum deveria se desfazer");
        helper.assertFalse(reinforced.isRemoved(), "o do reforçado deveria ficar");
        helper.assertValueEqual(reinforced.getDamage(), 0.0F, "estrago no reforçado");
        List<ItemStack> drops = drops(helper, woodenAt);
        helper.assertTrue(count(drops, Items.DIAMOND) == 0, "nada deveria cair solto: " + drops);
        helper.assertTrue(drops.stream().anyMatch(s -> s.is(SWItems.MINECART_WOODEN_CRATE.get())
                && count(s.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItemCopyStream().toList(), Items.DIAMOND) == 2),
                "o carrinho deveria cair com os diamantes: " + drops);
        helper.succeed();
    }

    /** O balde enche o barril do carrinho; o de madeira recusa lava, o de metal não; quebrado, o fluido vai no item. */
    @GameTest
    public void barrelCartTakesBuckets(GameTestHelper helper) {
        BarrelMinecart wooden = cart(helper, RAIL, new ItemStack(SWItems.MINECART_WOODEN_BARREL.get()), BarrelMinecart.class);
        BarrelMinecart metal = cart(helper, new BlockPos(1, 1, 1), new ItemStack(SWItems.MINECART_METAL_BARREL.get()), BarrelMinecart.class);
        helper.assertFalse(wooden.metal(), "o de madeira");
        helper.assertTrue(metal.metal() && metal.getDisplayBlockState().is(net.industrialnexus.steelworks.registry.SWBlocks.METAL_BARREL.get()), "o de metal");
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        wooden.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
        helper.assertValueEqual(wooden.barrel().amount(), FluidConstants.BUCKET, "fluido no barril de madeira");
        helper.assertTrue(wooden.barrel().fluid().isOf(Fluids.WATER), "água no barril de madeira");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.LAVA_BUCKET));
        wooden.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
        helper.assertTrue(wooden.barrel().amount() == FluidConstants.BUCKET && wooden.barrel().fluid().isOf(Fluids.WATER),
                "o barril de madeira não deveria aceitar lava");
        metal.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
        helper.assertTrue(metal.barrel().amount() == FluidConstants.BUCKET && metal.barrel().fluid().isOf(Fluids.LAVA), "o de metal aceita lava");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        helper.assertFalse(wooden.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO).consumesAction(), "sem recipiente, o clique passa");
        breakCart(helper, wooden);
        List<ItemStack> drops = drops(helper, RAIL);
        ItemStack item = drops.stream().filter(s -> s.is(SWItems.MINECART_WOODEN_BARREL.get())).findFirst()
                .orElseThrow(() -> helper.assertionException("o carrinho deveria cair como item: " + drops));
        StoredFluid stored = item.get(IC2Components.STORED_FLUID.get());
        helper.assertTrue(stored != null && stored.variant().isOf(Fluids.WATER) && stored.amount() == FluidConstants.BUCKET,
                "o item deveria levar a água: " + stored);
        helper.succeed();
    }

    /** No trilho detector, o comparador lê o barril do carrinho: 6 de 12 baldes dão 7. */
    @GameTest(maxTicks = 60)
    public void detectorRailReadsTheBarrel(GameTestHelper helper) {
        helper.setBlock(RAIL.below(), Blocks.STONE);
        helper.setBlock(RAIL, Blocks.DETECTOR_RAIL);
        BlockPos abs = helper.absolutePos(RAIL);
        AbstractMinecart cart = AbstractMinecart.createMinecart(helper.getLevel(), abs.getX() + 0.5, abs.getY() + 0.0625, abs.getZ() + 0.5,
                EntitySpawnReason.DISPENSER, withFluid(SWItems.MINECART_WOODEN_BARREL.get(), FluidVariant.of(Fluids.WATER), 6), null);
        helper.getLevel().addFreshEntity(cart);
        helper.succeedWhen(() -> {
            var state = helper.getLevel().getBlockState(abs);
            helper.assertTrue(state.getValue(DetectorRailBlock.POWERED), "o trilho deveria sentir o carrinho");
            int signal = state.getAnalogOutputSignal(helper.getLevel(), abs, Direction.NORTH);
            helper.assertValueEqual(signal, 7, "sinal do comparador");
        });
    }

    /** O distribuidor põe o carrinho no trilho da frente, com o que o item leva. */
    @GameTest(maxTicks = 60)
    public void dispenserLaysTheCart(GameTestHelper helper) {
        BlockPos dispenserAt = new BlockPos(3, 1, 3);
        helper.setBlock(dispenserAt, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.UP));
        helper.setBlock(dispenserAt.above(), Blocks.RAIL);
        helper.getBlockEntity(dispenserAt, DispenserBlockEntity.class)
                .setItem(0, withFluid(SWItems.MINECART_METAL_BARREL.get(), FluidVariant.of(Fluids.LAVA), 2));
        helper.setBlock(dispenserAt.below(), Blocks.REDSTONE_BLOCK);
        helper.succeedWhen(() -> {
            List<BarrelMinecart> carts = helper.getEntities(SWEntities.MINECART_METAL_BARREL.get(), dispenserAt.above(), 1.5);
            helper.assertValueEqual(carts.size(), 1, "carrinhos no trilho");
            helper.assertTrue(carts.get(0).barrel().amount() == 2 * FluidConstants.BUCKET && carts.get(0).barrel().fluid().isOf(Fluids.LAVA),
                    "o carrinho deveria levar a lava do item");
            helper.assertTrue(helper.getBlockEntity(dispenserAt, DispenserBlockEntity.class).isEmpty(), "o distribuidor deveria ficar vazio");
        });
    }
}
