package net.industrialnexus.machines.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.industrialnexus.machines.item.AddonItem;
import net.industrialnexus.machines.machine.MachineBlockEntity;
import net.industrialnexus.machines.machine.WorkingAreaMachineBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Mostra a área de trabalho da máquina (as 12 arestas da caixa) enquanto o jogador segura um addon de alcance, para
 * dar para ver até onde ela pega antes de instalar o addon.
 */
public class WorkingAreaRenderer implements BlockEntityRenderer<MachineBlockEntity, WorkingAreaRenderer.State> {
    private static final Identifier BEAM = Identifier.withDefaultNamespace("textures/entity/beacon_beam.png");
    private static final float WIDTH = 1.0F / 16.0F;
    private static final int COLOR = 0xFF40E0D0;

    public static final class State extends BlockEntityRenderState {
        boolean visible;
        double minX, maxX, minY, maxY, minZ, maxZ;
    }

    public WorkingAreaRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    /** Só aparece com um addon de alcance na mão. */
    private static boolean holdingRangeAddon() {
        Player player = Minecraft.getInstance().player;
        if (player == null) return false;
        for (ItemStack stack : new ItemStack[] {player.getMainHandItem(), player.getOffhandItem()}) {
            if (stack.getItem() instanceof AddonItem addon && addon.type() == AddonItem.Type.RANGE) return true;
        }
        return false;
    }

    @Override
    public void extractRenderState(MachineBlockEntity machine, State state, float partialTick, Vec3 cameraPos,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(machine, state, crumbling);
        state.visible = machine instanceof WorkingAreaMachineBlockEntity && holdingRangeAddon();
        if (!state.visible) return;
        AABB area = ((WorkingAreaMachineBlockEntity) machine).workingArea();
        BlockPos pos = machine.getBlockPos();
        state.minX = area.minX - pos.getX();
        state.maxX = area.maxX - pos.getX();
        state.minY = area.minY - pos.getY();
        state.maxY = area.maxY - pos.getY();
        state.minZ = area.minZ - pos.getZ();
        state.maxZ = area.maxZ - pos.getZ();
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.visible) return;
        double[] xs = {state.minX, state.maxX};
        double[] ys = {state.minY, state.maxY};
        double[] zs = {state.minZ, state.maxZ};
        for (double y : ys) {
            for (double z : zs) edge(pose, collector, new Vec3(state.minX, y, z), new Vec3(state.maxX, y, z));
        }
        for (double x : xs) {
            for (double z : zs) edge(pose, collector, new Vec3(x, state.minY, z), new Vec3(x, state.maxY, z));
        }
        for (double x : xs) {
            for (double y : ys) edge(pose, collector, new Vec3(x, y, state.minZ), new Vec3(x, y, state.maxZ));
        }
    }

    private static void edge(PoseStack pose, SubmitNodeCollector collector, Vec3 from, Vec3 to) {
        IMBeam.beam(pose, collector, BEAM, from, to, WIDTH, COLOR);
    }

    @Override
    public int getViewDistance() {
        return 48;
    }
}
