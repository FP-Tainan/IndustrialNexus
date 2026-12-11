package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.ic2.block.entity.MachineBlockEntity;
import net.industrialnexus.ic2.registry.IC2AutoBlocks;
import net.industrialnexus.steelworks.block.ConnectorBlock;
import net.industrialnexus.steelworks.block.RazorWireBlock;
import net.industrialnexus.steelworks.block.entity.RazorWireBlockEntity;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWItems;
import net.industrialnexus.steelworks.wire.ConnectionPoint;
import net.industrialnexus.steelworks.wire.ConnectorKind;
import net.industrialnexus.steelworks.wire.WireNetwork;
import net.industrialnexus.steelworks.wire.WireType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/**
 * Fatia 7au: o arame farpado do IE. Tudo em coordenadas absolutas (o rumo do rolo é o do mundo, e a arena pode vir
 * girada); o chão debaixo de cada peça é posto à mão.
 */
public class RazorWireGameTest {
    private static final int GENERATOR_FUEL_SLOT = 1;

    private static BlockPos razor(GameTestHelper helper, BlockPos abs, Direction facing) {
        helper.getLevel().setBlock(abs, SWBlocks.RAZOR_WIRE.get().defaultBlockState().setValue(RazorWireBlock.FACING, facing), Block.UPDATE_ALL);
        return abs;
    }

    private static Pig pig(GameTestHelper helper, BlockPos abs) {
        Pig pig = EntityTypes.PIG.create(helper.getLevel(), EntitySpawnReason.MOB_SUMMONED);
        helper.assertTrue(pig != null, "deveria criar o porco");
        pig.setPos(Vec3.atBottomCenterOf(abs));
        helper.getLevel().addFreshEntity(pig);
        return pig;
    }

    private static boolean hurtBy(LivingEntity entity, ResourceKey<DamageType> type) {
        return entity.getLastDamageSource() != null && entity.getLastDamageSource().is(type);
    }

    private static void useOn(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos abs, Direction face) {
        player.setPos(Vec3.atCenterOf(abs).add(1.5, 0.0, 0.0));
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs), face, abs, false);
        player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND, hit);
    }

    /**
     * Quem entra anda a um quinto e se corta: 1,5 sem nada, 1 com botas, 0,5 com botas e calças. Um porco por conta (o
     * tempo de invencibilidade depois de um golpe não se zera de fora); a lentidão se mede num porco invencível, porque
     * o golpe sem direção do vanilla ainda empurra para um lado qualquer, no IE também.
     */
    @GameTest
    public void cutsAndSlowsWhatWalksIn(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = razor(helper, helper.absolutePos(new BlockPos(2, 1, 2)), Direction.NORTH);
        BlockState state = level.getBlockState(pos);
        Pig still = pig(helper, pos.east(2));
        still.setPermanentlyInvulnerable(true);
        still.setDeltaMovement(1.0, 0.5, -1.0);
        state.entityInside(level, pos, still, InsideBlockEffectApplier.NOOP, true);
        Vec3 motion = still.getDeltaMovement();
        helper.assertTrue(motion.distanceTo(new Vec3(0.2, 0.5, -0.2)) < 1e-9, "deveria andar a um quinto na horizontal: " + motion);
        Pig bare = pig(helper, pos.east(2).south());
        state.entityInside(level, pos, bare, InsideBlockEffectApplier.NOOP, true);
        helper.assertTrue(bare.getHealth() == bare.getMaxHealth() - 1.5F, "sem nada, deveria tirar 1,5: " + bare.getHealth());
        helper.assertTrue(hurtBy(bare, RazorWireBlock.RAZOR_WIRE), "deveria ser o corte do arame");
        Pig booted = pig(helper, pos.east(2).north());
        booted.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
        state.entityInside(level, pos, booted, InsideBlockEffectApplier.NOOP, true);
        float lost = booted.getMaxHealth() - booted.getHealth();
        helper.assertTrue(lost > 0.9F && lost <= 1.0F, "com botas, deveria tirar 1: " + lost);
        Pig dressed = pig(helper, pos.east(3));
        dressed.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
        dressed.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.LEATHER_LEGGINGS));
        state.entityInside(level, pos, dressed, InsideBlockEffectApplier.NOOP, true);
        lost = dressed.getMaxHealth() - dressed.getHealth();
        helper.assertTrue(lost > 0.4F && lost <= 0.5F, "com botas e calças, deveria tirar 0,5: " + lost);
        helper.succeed();
    }

    /**
     * Só os postes bloqueiam: nas pontas de uma fileira no chão, do lado sem vizinho cheio; no meio e no ar, nada;
     * empilhado sobre um arame no chão, também.
     */
    @GameTest
    public void postsAtTheEndsOfARow(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos west = helper.absolutePos(new BlockPos(1, 1, 2));
        for (int i = 0; i < 3; i++) {
            level.setBlock(west.east(i).below(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
            razor(helper, west.east(i), Direction.NORTH);
        }
        BlockPos middle = west.east(), east = west.east(2);
        helper.assertTrue(collision(level, middle).isEmpty(), "no meio da fileira, nada deveria bloquear");
        helper.assertTrue(collision(level, west).bounds().equals(new AABB(0.0, 0.0, 0.0, 0.1875, 1.0, 1.0)),
                "na ponta oeste, o poste deveria estar na beirada oeste: " + collision(level, west).bounds());
        helper.assertTrue(collision(level, east).bounds().equals(new AABB(0.8125, 0.0, 0.0, 1.0, 1.0, 1.0)),
                "na ponta leste, na beirada leste: " + collision(level, east).bounds());
        // um bloco cheio ao lado dispensa o poste
        level.setBlock(east.east(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        helper.assertTrue(collision(level, east).isEmpty(), "encostado na pedra, não deveria ter poste");
        // empilhado: os postes de cabeça para baixo, dos dois lados
        BlockPos top = razor(helper, west.above(), Direction.NORTH);
        helper.assertTrue(RazorWireBlock.stacked(level, top), "deveria contar como empilhado");
        helper.assertTrue(collision(level, top).bounds().equals(new AABB(0.0, 0.0, 0.0, 1.0, 1.0, 1.0)),
                "empilhado e sozinho, deveria ter os dois postes: " + collision(level, top).bounds());
        // solto no ar, sem chão
        BlockPos floating = razor(helper, helper.absolutePos(new BlockPos(1, 4, 4)), Direction.EAST);
        helper.assertFalse(RazorWireBlock.onGround(level, floating), "no ar, não está no chão");
        helper.assertTrue(collision(level, floating).isEmpty(), "no ar, nada deveria bloquear");
        // virado para o leste, os postes ficam no norte e no sul
        BlockPos turned = razor(helper, helper.absolutePos(new BlockPos(4, 1, 4)), Direction.EAST);
        level.setBlock(turned.below(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        helper.assertTrue(collision(level, turned).bounds().equals(new AABB(0.0, 0.0, 0.0, 1.0, 1.0, 1.0))
                        && collision(level, turned).toAabbs().size() == 2, "virado ao leste, dois postes: " + collision(level, turned).toAabbs());
        helper.assertTrue(collision(level, turned).toAabbs().stream().allMatch(box -> box.minX == 0.0 && box.maxX == 1.0),
                "virado ao leste, os postes correm de oeste a leste: " + collision(level, turned).toAabbs());
        helper.succeed();
    }

    private static VoxelShape collision(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(level, pos, CollisionContext.empty());
    }

    /** Só o cortador tira o arame; o martelo gira o rolo um quarto de volta, agachado para o outro lado. */
    @GameTest
    public void onlyTheCutterTakesItDownAndTheHammerTurnsIt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(2, 1, 2));
        level.setBlock(pos.below(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        razor(helper, pos, Direction.NORTH);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
        helper.assertTrue(level.getBlockState(pos).getDestroyProgress(player, level, pos) == 0.0F, "a picareta não deveria tirar o arame");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.assertTrue(level.getBlockState(pos).getDestroyProgress(player, level, pos) == 0.0F, "a mão não deveria tirar o arame");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(CEItems.CUTTER.get()));
        helper.assertTrue(level.getBlockState(pos).getDestroyProgress(player, level, pos) > 0.0F, "o cortador deveria tirar o arame");
        ItemStack hammer = new ItemStack(CEItems.HAMMER.get());
        useOn(helper, player, hammer, pos, Direction.UP);
        helper.assertTrue(level.getBlockState(pos).getValue(RazorWireBlock.FACING) == Direction.EAST, "o martelo deveria girar para a direita");
        player.setShiftKeyDown(true);
        useOn(helper, player, hammer, pos, Direction.UP);
        helper.assertTrue(level.getBlockState(pos).getValue(RazorWireBlock.FACING) == Direction.NORTH, "agachado, para a esquerda");
        player.setShiftKeyDown(false);
        useOn(helper, player, hammer, pos, Direction.DOWN);
        helper.assertTrue(level.getBlockState(pos).getValue(RazorWireBlock.FACING) == Direction.WEST, "na face de baixo, para a esquerda");
        helper.succeed();
    }

    /** Energizado, dá choque de 2 em quem estiver na fileira, a um arame a mais para cada lado por 8 Flux. */
    @GameTest
    public void shockReachesAlongTheRow(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos west = helper.absolutePos(new BlockPos(1, 1, 2));
        for (int i = 0; i < 3; i++) razor(helper, west.east(i), Direction.NORTH);
        RazorWireBlockEntity middle = (RazorWireBlockEntity) level.getBlockEntity(west.east());
        helper.assertTrue(middle != null, "o arame do meio deveria ter a entidade");
        Pig inEast = pig(helper, west.east(2));
        Pig outside = pig(helper, west.east().north(2));
        middle.shock(RazorWireBlockEntity.PER_BLOCK - 1);
        helper.assertTrue(inEast.getHealth() == inEast.getMaxHealth(), "com menos de 8 Flux, só o próprio arame deveria dar choque");
        middle.shock(RazorWireBlockEntity.PER_BLOCK);
        helper.assertTrue(inEast.getHealth() == inEast.getMaxHealth() - 2.0F, "com 8 Flux, o arame vizinho deveria dar choque de 2: " + inEast.getHealth());
        helper.assertTrue(hurtBy(inEast, RazorWireBlock.RAZOR_SHOCK), "deveria ser o choque do arame");
        helper.assertTrue(outside.getHealth() == outside.getMaxHealth(), "fora da fileira, nada");
        // o choque atravessa a armadura; o corte, não
        helper.assertTrue(level.damageSources().source(RazorWireBlock.RAZOR_SHOCK).is(DamageTypeTags.BYPASSES_ARMOR), "o choque deveria atravessar a armadura");
        helper.assertFalse(level.damageSources().source(RazorWireBlock.RAZOR_WIRE).is(DamageTypeTags.BYPASSES_ARMOR), "o corte não deveria atravessar a armadura");
        helper.succeed();
    }

    /**
     * O gerador liga o arame por um fio BT isolado (o desencapado daria o seu próprio choque): o porco preso nele
     * primeiro só se corta; com o gerador aceso, leva também o choque. O gerador fica em cima da gaiola, com o conector
     * pendurado embaixo, e o fio desce reto até o alto do rolo.
     */
    @GameTest(maxTicks = 300)
    public void generatorElectrifiesTheWire(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos generator = new BlockPos(4, 4, 3);
        helper.setBlock(generator, IC2AutoBlocks.GENERATOR.get());
        helper.setBlock(generator.below(), SWBlocks.CONNECTORS.get(ConnectorKind.LV).get().defaultBlockState().setValue(ConnectorBlock.FACING, Direction.UP));
        BlockPos pos = helper.absolutePos(new BlockPos(4, 1, 3));
        level.setBlock(pos.below(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        razor(helper, pos, Direction.NORTH);
        // uma gaiola de pedra de dois de altura em volta, para o porco não sair
        for (Direction side : Direction.Plane.HORIZONTAL) {
            level.setBlock(pos.relative(side), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(pos.relative(side).above(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        }
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack coil = new ItemStack(SWItems.WIRE_COILS.get(WireType.COPPER_INSULATED).get(), 4);
        useOn(helper, player, coil, helper.absolutePos(generator.below()), Direction.DOWN);
        useOn(helper, player, coil, pos, Direction.UP);
        helper.assertTrue(WireNetwork.get(level).at(pos).size() == 1, "o fio deveria prender no arame");
        Pig pig = pig(helper, pos);
        pig.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0);
        pig.setHealth(200.0F);
        boolean[] seen = new boolean[3];
        helper.onEachTick(() -> {
            if (hurtBy(pig, RazorWireBlock.RAZOR_WIRE)) seen[0] = true;
            if (hurtBy(pig, RazorWireBlock.RAZOR_SHOCK)) seen[1] = true;
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(seen[0], "o porco deveria se cortar no arame");
            if (!seen[2]) {
                helper.assertFalse(seen[1], "sem energia, não deveria haver choque");
                helper.getBlockEntity(generator, MachineBlockEntity.class).getInventory().setItem(GENERATOR_FUEL_SLOT, new ItemStack(Items.COAL));
                seen[2] = true;
            }
            helper.assertTrue(seen[1], "o arame energizado deveria dar choque");
        });
    }

    /** Só aceita fio BT; o fio prende no alto do poste, no alto do rolo (vindo de cima) ou embaixo, na beirada. */
    @GameTest
    public void takesLowVoltageAtTheRightSpot(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos ground = helper.absolutePos(new BlockPos(2, 1, 2));
        level.setBlock(ground.below(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        razor(helper, ground, Direction.NORTH);
        RazorWireBlockEntity onGround = (RazorWireBlockEntity) level.getBlockEntity(ground);
        ConnectionPoint here = onGround.point();
        helper.assertTrue(onGround.canConnect(here, WireType.COPPER, 3), "fio de cobre deveria prender");
        for (WireType other : List.of(WireType.ELECTRUM, WireType.STEEL, WireType.REDSTONE)) {
            helper.assertFalse(onGround.canConnect(here, other, 0), "não deveria aceitar " + other);
        }
        Vec3 east = onGround.connectionOffset(here, new ConnectionPoint(ground.east(5), 0), WireType.COPPER);
        helper.assertTrue(east.equals(new Vec3(0.875, 0.9375, 0.5)), "de leste, no alto do poste leste: " + east);
        Vec3 west = onGround.connectionOffset(here, new ConnectionPoint(ground.west(5), 0), WireType.COPPER);
        helper.assertTrue(west.equals(new Vec3(0.125, 0.9375, 0.5)), "de oeste, no alto do poste oeste: " + west);
        BlockPos air = razor(helper, helper.absolutePos(new BlockPos(2, 4, 4)), Direction.NORTH);
        RazorWireBlockEntity floating = (RazorWireBlockEntity) level.getBlockEntity(air);
        ConnectionPoint there = floating.point();
        Vec3 fromEast = floating.connectionOffset(there, new ConnectionPoint(air.east(5), 0), WireType.COPPER);
        helper.assertTrue(fromEast.equals(new Vec3(1.0, 0.046875, 0.5)), "no ar, de leste, embaixo na beirada: " + fromEast);
        Vec3 fromWest = floating.connectionOffset(there, new ConnectionPoint(air.west(5), 0), WireType.COPPER);
        helper.assertTrue(fromWest.equals(new Vec3(0.0, 0.046875, 0.3125)), "no ar, de oeste, embaixo e mais para o norte: " + fromWest);
        Vec3 fromAbove = floating.connectionOffset(there, new ConnectionPoint(air.above(3).east(2), 0), WireType.COPPER);
        helper.assertTrue(fromAbove.equals(new Vec3(0.59375, 0.9375, 0.5)), "no ar, de cima, no alto do rolo: " + fromAbove);
        helper.succeed();
    }
}
