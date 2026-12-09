package net.industrialnexus.nexus.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.ic2.fluid.IC2Fluids;
import net.industrialnexus.ic2.registry.IC2AutoItems;
import net.industrialnexus.machines.fluid.IMFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** O que só existe porque os quatro mods viraram um: as peças que eram repetidas e agora são uma só. */
public class NexusGameTest {
    private static boolean exists(String path) {
        return BuiltInRegistries.ITEM.containsKey(Identifier.fromNamespaceAndPath("industrialnexus", path));
    }

    /** Uma chave inglesa, um livro-guia, um balde de leite (o do jogo) e as engrenagens do BuildCraft. */
    @GameTest(maxTicks = 20)
    public void repeatedItemsAreGone(GameTestHelper helper) {
        for (String gone : new String[]{"bc_wrench", "guide", "machines_guide_book", "milk_bucket"}) {
            if (exists(gone)) helper.fail("não deveria existir mais: " + gone);
        }
        for (String kept : new String[]{"wrench", "guide_book", "gear_iron", "gear_gold", "gear_diamond"}) {
            if (!exists(kept)) helper.fail("deveria existir: " + kept);
        }
        helper.succeed();
    }

    /** A chave do IC2 gira uma fornalha como a do BuildCraft girava, e sem gastar: só nas máquinas do IC2 ela gasta. */
    @GameTest(maxTicks = 20)
    public void ic2WrenchDoesWhatTheBuildCraftWrenchDid(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, Blocks.FURNACE.defaultBlockState().setValue(FurnaceBlock.FACING, Direction.NORTH));
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack wrench = new ItemStack(IC2AutoItems.WRENCH.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
        player.getAbilities().instabuild = false; // no criativo o jogo não gasta durabilidade nenhuma
        BlockPos absolute = helper.absolutePos(pos);
        wrench.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false)));
        helper.assertBlockProperty(pos, FurnaceBlock.FACING, Direction.EAST);
        if (wrench.getDamageValue() != 0) helper.fail("girar bloco que não é do IC2 não gasta a chave");
        helper.succeed();
    }

    /** O leite é um só: o do IC2 enche a coletora do Industrial Foregoing e tira os efeitos de quem entra nele. */
    @GameTest(maxTicks = 60)
    public void oneMilkThatClearsEffects(GameTestHelper helper) {
        if (IMFluids.fluid(IMFluids.Kind.MILK) != IC2Fluids.MILK.fluid()) helper.fail("o leite do Industrial Foregoing deveria ser o do IC2");
        BlockPos pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos.below(), Blocks.STONE);
        helper.setBlock(pos, IC2Fluids.MILK.block().get());
        Pig pig = helper.spawn(EntityTypes.PIG, pos);
        pig.setPersistenceRequired();
        pig.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 6000));
        helper.succeedWhen(() -> {
            if (!pig.getActiveEffects().isEmpty()) helper.fail("o porco ainda está lento");
        });
    }
}
