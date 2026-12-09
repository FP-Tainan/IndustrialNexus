package net.industrialnexus.ic2.test;

import net.industrialnexus.energy.content.item.MultimeterItem;
import net.industrialnexus.energy.network.MultimeterReadingPayload;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.ic2.registry.IC2AutoBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;

/** O multímetro do Craft Energy lê as máquinas do IC2, e é o único multímetro do mod. */
public class MultimeterGameTest {
    @GameTest(maxTicks = 20)
    public void craftEnergyMultimeterReadsIc2Machines(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, IC2AutoBlocks.MACERATOR.get());
        MultimeterReadingPayload reading = MultimeterItem.measure(helper.getLevel(), helper.absolutePos(pos));
        if (!reading.units().containsAll(java.util.List.of("MV", "RA", "CW"))) helper.fail("o multímetro deveria mostrar MV, RA e CW do macerador: " + reading.units());
        // no Industrial Nexus há um multímetro só, e é o do Craft Energy
        if (!(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("industrialnexus", "multimeter")) instanceof MultimeterItem)) {
            helper.fail("o multímetro vem do Craft Energy");
        }
        helper.succeed();
    }
}
