package net.industrialnexus.machines.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderingRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.industrialnexus.machines.IndustrialMachines;
import net.industrialnexus.machines.client.renderer.BlackHoleLabelRenderer;
import net.industrialnexus.machines.client.renderer.ConveyorRenderer;
import net.industrialnexus.machines.client.renderer.LaserDrillRenderer;
import net.industrialnexus.machines.client.renderer.WorkingAreaRenderer;
import net.industrialnexus.machines.client.renderer.PinkSlimeRenderer;
import net.industrialnexus.machines.client.screen.ConveyorUpgradeScreen;
import net.industrialnexus.machines.client.screen.GuideBookScreen;
import net.industrialnexus.machines.item.GuideBookItem;
import net.industrialnexus.machines.client.screen.MachineScreen;
import net.industrialnexus.machines.conveyor.ConveyorBlockEntity;
import net.industrialnexus.machines.fluid.IMFluids;
import net.industrialnexus.machines.machine.MachineBlockEntity;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.industrialnexus.machines.registry.IMBlocks;
import net.industrialnexus.machines.registry.IMEntities;
import net.industrialnexus.machines.registry.IMMenus;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** Registros do lado do cliente: telas, fluidos e entidades. */
public final class IndustrialMachinesClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        GuideBookItem.opener = () -> net.minecraft.client.Minecraft.getInstance().setScreenAndShow(new GuideBookScreen());
        MenuScreens.register(IMMenus.MACHINE.get(), MachineScreen::new);
        MenuScreens.register(IMMenus.CONVEYOR_UPGRADE.get(), ConveyorUpgradeScreen::new);
        BlockEntityRendererRegistry.register(IMBlockEntities.CONVEYOR.get(), ConveyorRenderer::new);
        BlockEntityRendererRegistry.register(IMBlockEntities.BLACK_HOLE_LABEL.get(), BlackHoleLabelRenderer::new);
        // prévia da área em todas as máquinas (aparece com um addon de alcance na mão)
        for (BlockEntityType<?> type : IMBlockEntities.machineTypes()) {
            @SuppressWarnings("unchecked")
            BlockEntityType<MachineBlockEntity> machine = (BlockEntityType<MachineBlockEntity>) type;
            BlockEntityRendererRegistry.register(machine, WorkingAreaRenderer::new);
        }
        // a perfuratriz não tem área: o renderizador dela é o feixe até a base
        BlockEntityRendererRegistry.register(IMBlockEntities.LASER_DRILL.get(), LaserDrillRenderer::new);
        EntityRendererRegistry.register(IMEntities.PINK_SLIME.get(), PinkSlimeRenderer::new);

        // esteira: a faixa do meio pega a cor guardada no block entity
        BlockColorRegistry.register(List.of(new BlockTintSource() {
            @Override
            public int color(BlockState state) {
                return -1;
            }

            @Override
            public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
                return level.getBlockEntity(pos) instanceof ConveyorBlockEntity conveyor ? 0xFF000000 | conveyor.color() : -1;
            }
        }), IMBlocks.CONVEYOR.get());

        // fluidos: textura cinza do Industrial Foregoing tingida com a cor de cada um
        for (IMFluids.Entry entry : IMFluids.all()) {
            int color = 0xFF000000 | entry.kind().color;
            FluidRenderingRegistry.register(entry.fluid(), entry.flowing(), new FluidModel.Unbaked(
                    new Material(IndustrialMachines.id("block/fluid/base_still"), true),
                    new Material(IndustrialMachines.id("block/fluid/base_flow"), true), null, state -> color));
        }
    }
}
