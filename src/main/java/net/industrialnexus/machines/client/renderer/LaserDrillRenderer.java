package net.industrialnexus.machines.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.industrialnexus.machines.machine.IMMachineBlock;
import net.industrialnexus.machines.machine.world.LaserBaseBlockEntity;
import net.industrialnexus.machines.machine.world.LaserDrillBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Feixe da perfuratriz laser até a base ({@code LaserDrillSpecialRender}), pulsando conforme o trabalho da base. */
public class LaserDrillRenderer implements BlockEntityRenderer<LaserDrillBlockEntity, LaserDrillRenderer.State> {
    private static final Identifier BEAM = Identifier.withDefaultNamespace("textures/entity/beacon_beam.png");

    public static final class State extends BlockEntityRenderState {
        boolean active;
        Direction facing = Direction.NORTH;
        float progress;
    }

    public LaserDrillRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(LaserDrillBlockEntity drill, State state, float partialTick, Vec3 cameraPos,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(drill, state, crumbling);
        LaserBaseBlockEntity base = drill.laserBase();
        state.active = base != null;
        if (base == null) return;
        BlockState block = drill.getBlockState();
        state.facing = block.hasProperty(IMMachineBlock.FACING) ? block.getValue(IMMachineBlock.FACING) : Direction.NORTH;
        state.progress = (float) base.currentWork() / LaserBaseBlockEntity.WORK_NEEDED;
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.active) return;
        Direction toBase = state.facing.getOpposite();
        Vec3 from = new Vec3(0.5 + toBase.getStepX() * 0.3, 0.5, 0.5 + toBase.getStepZ() * 0.3);
        Vec3 to = new Vec3(0.5 + toBase.getStepX() * 2.0, 0.5, 0.5 + toBase.getStepZ() * 2.0);
        // quanto mais perto de sair um minério, mais claro o feixe
        int red = 0xFF;
        int green = (int) (0x40 + 0xA0 * Math.min(1.0F, state.progress));
        IMBeam.beam(pose, collector, BEAM, from, to, 0.18F, 0xFF000000 | red << 16 | green << 8 | 0x30);
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 64;
    }
}
