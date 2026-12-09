package net.industrialnexus.machines.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.machines.machine.MachineTank;
import net.industrialnexus.machines.machine.processing.DyeMixerBlockEntity;
import net.industrialnexus.machines.machine.processing.FluidCrafterBlockEntity;
import net.industrialnexus.machines.machine.processing.FrosterBlockEntity;
import net.industrialnexus.machines.machine.processing.MaterialStoneworkFactoryBlockEntity;
import net.industrialnexus.machines.machine.processing.OreDictionaryConverterBlockEntity;
import net.industrialnexus.machines.machine.processing.WaterCondensatorBlockEntity;
import net.industrialnexus.machines.registry.IMBlocks;
import net.industrialnexus.machines.registry.IMItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;

/** Sessão 8: corantes, congelador, fábrica de pedra, fabricante com fluidos, condensador e conversor de materiais. */
public class ProcessingGameTest {
    private static final BlockPos POS = new BlockPos(1, 1, 1);

    /** Corante vermelho + lente vermelha = corante artificial vermelho. */
    @GameTest(maxTicks = 60)
    public void dyeMixerMakesArtificialDye(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.DYE_MIXER.get());
        DyeMixerBlockEntity mixer = helper.getBlockEntity(POS, DyeMixerBlockEntity.class);
        mixer.energy().setStored(mixer.energy().capacity());
        mixer.dyes().container().setItem(0, new ItemStack(Items.DYE.red(), 2));
        mixer.lens().container().setItem(0, new ItemStack(IMItems.LASER_LENSES.get(DyeColor.RED.getId()).get()));
        Item artificial = IMItems.ARTIFICIAL_DYES.get(DyeColor.RED.getId()).get();
        helper.succeedWhen(() -> {
            if (!mixer.output().getItem(0).is(artificial)) helper.fail("ainda sem corante artificial");
        });
    }

    /** No modo gelo, 1.000 CL de água viram um gelo. */
    @GameTest(maxTicks = 150)
    public void frosterMakesIce(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.FROSTER.get());
        FrosterBlockEntity froster = helper.getBlockEntity(POS, FrosterBlockEntity.class);
        froster.energy().setStored(froster.energy().capacity());
        froster.addons().setItem(0, new ItemStack(IMItems.SPEED_UPGRADE_2.get()));
        froster.water().fill(Fluids.WATER, 8_000 * MachineTank.MB);
        froster.handleButton(FrosterBlockEntity.BUTTON_NEXT, null);
        froster.handleButton(FrosterBlockEntity.BUTTON_NEXT, null);
        if (froster.mode() != FrosterBlockEntity.Mode.ICE) helper.fail("dois cliques deveriam dar o modo gelo");
        helper.succeedWhen(() -> {
            if (!froster.output().getItem(0).is(Items.ICE)) helper.fail("ainda sem gelo");
            if (froster.water().amountMb() > 7_000) helper.fail("deveria gastar 1.000 CL de água");
        });
    }

    /** Gera pedregulho e mói em cascalho na coluna seguinte. */
    @GameTest(maxTicks = 100)
    public void stoneworkFactoryGrindsCobblestone(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.MATERIAL_STONEWORK_FACTORY.get());
        MaterialStoneworkFactoryBlockEntity factory = helper.getBlockEntity(POS, MaterialStoneworkFactoryBlockEntity.class);
        factory.energy().setStored(factory.energy().capacity());
        factory.setMode(0, MaterialStoneworkFactoryBlockEntity.Mode.GRIND);
        helper.succeedWhen(() -> {
            boolean gravel = false;
            for (int slot = 0; slot < factory.group(1).size(); slot++) gravel |= factory.group(1).getItem(slot).is(Items.GRAVEL);
            if (!gravel) helper.fail("ainda sem cascalho");
        });
    }

    /** Balde de água + terra = barro, pagando a água com o tanque e mantendo o balde. */
    @GameTest(maxTicks = 120)
    public void fluidCrafterUsesTankFluid(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.FLUID_CRAFTER.get());
        FluidCrafterBlockEntity crafter = helper.getBlockEntity(POS, FluidCrafterBlockEntity.class);
        crafter.tank().fill(Fluids.WATER, 3_000 * MachineTank.MB);
        crafter.grid().container().setItem(0, new ItemStack(Items.WATER_BUCKET));
        crafter.grid().container().setItem(1, new ItemStack(Items.DIRT, 2));
        helper.succeedWhen(() -> {
            if (!crafter.output().getItem(0).is(Items.MUD)) helper.fail("ainda sem barro");
            if (!crafter.grid().getItem(0).is(Items.WATER_BUCKET)) helper.fail("o balde deveria ficar na grade");
            if (crafter.tank().amountMb() != 2_000) helper.fail("deveria gastar 1.000 CL, sobra " + crafter.tank().amountMb());
            if (crafter.grid().getItem(1).getCount() != 1) helper.fail("deveria gastar uma terra");
        });
    }

    /** Duas fontes de água encostadas enchem o tanque. */
    @GameTest(maxTicks = 40)
    public void waterCondensatorCollectsWater(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.WATER_CONDENSATOR.get());
        helper.setBlock(POS.east(), Blocks.WATER);
        helper.setBlock(POS.west(), Blocks.WATER);
        WaterCondensatorBlockEntity condensator = helper.getBlockEntity(POS, WaterCondensatorBlockEntity.class);
        helper.succeedWhen(() -> {
            if (condensator.water().amountMb() < 2 * WaterCondensatorBlockEntity.PER_SOURCE) helper.fail("ainda sem água");
        });
    }

    /** O filtro de lingote de ferro usa a tag c:ingots/... e recusa ouro. */
    @GameTest(maxTicks = 20)
    public void oreConverterUsesMaterialTag(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.OREDICTIONARY_CONVERTER.get());
        OreDictionaryConverterBlockEntity converter = helper.getBlockEntity(POS, OreDictionaryConverterBlockEntity.class);
        converter.filter().container().setItem(0, new ItemStack(Items.IRON_INGOT));
        TagKey<Item> tag = OreDictionaryConverterBlockEntity.materialTag(new ItemStack(Items.IRON_INGOT));
        if (tag == null || !tag.location().toString().startsWith("c:ingots/")) helper.fail("tag errada: " + tag);
        if (converter.change().canInsert(new ItemStack(Items.GOLD_INGOT))) helper.fail("ouro não tem a tag do ferro");
        helper.succeed();
    }
}
