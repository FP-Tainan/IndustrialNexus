package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.StoneMultiblockBlock;
import net.industrialnexus.steelworks.block.entity.SiloBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

/**
 * Silo ({@code SiloRenderer} e o modelo {@code silo_split} do IE): a malha {@code silo.obj} e, nas quatro faces, a
 * etiqueta do que tem dentro — o ícone do item e, embaixo, quantos são, em cinza.
 */
public class SiloRenderer implements BlockEntityRenderer<SiloBlockEntity, SiloRenderer.State> {
    private static final Identifier TEXTURE = Steelworks.id("textures/block/steelworks/multiblocks/silo.png");
    private static final float FACE = 1.501F;
    private static final float TEXT_SCALE = 0.28125F / 16.0F;
    private static final int TEXT_COLOR = 0xFF888888;
    private static final BlockPos[] LIGHT_PROBES = {new BlockPos(1, 7, 1), new BlockPos(1, 5, 3), new BlockPos(1, 5, -1),
            new BlockPos(-1, 5, 1), new BlockPos(3, 5, 1), new BlockPos(1, 0, 2)};

    public static final class State extends BlockEntityRenderState {
        Direction facing = Direction.SOUTH;
        final ItemStackRenderState item = new ItemStackRenderState();
        String label = "";
        float labelWidth;
    }

    private final ObjMesh body;
    private final ItemModelResolver items;

    public SiloRenderer(BlockEntityRendererProvider.Context context) {
        this.body = ObjMesh.load(Steelworks.id("models/steelworks/silo.obj"));
        this.items = context.itemModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(SiloBlockEntity silo, State state, float partialTick, Vec3 cameraPos,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(silo, state, crumbling);
        BlockState block = silo.getBlockState();
        state.facing = block.getBlock() instanceof StoneMultiblockBlock ? block.getValue(StoneMultiblockBlock.FACING) : Direction.SOUTH;
        boolean empty = silo.item().isBlank() || silo.count() <= 0;
        this.items.updateForTopItem(state.item, empty ? net.minecraft.world.item.ItemStack.EMPTY : silo.item().toStack(),
                ItemDisplayContext.GUI, silo.getLevel(), null, (int) silo.getBlockPos().asLong());
        state.label = empty ? "" : Long.toString(silo.count());
        state.labelWidth = Minecraft.getInstance().font.width(state.label) * TEXT_SCALE;
        Level level = silo.getLevel();
        if (level != null) state.lightCoords = SheetmetalTankRenderer.probeLight(level, silo::world, LIGHT_PROBES);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        int light = state.lightCoords;
        pose.pushPose();
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.rotate(new Quaternionf().rotateY((float) Math.toRadians(-state.facing.toYRot())));
        pose.translate(-0.5F, 0.0F, -0.5F);
        collector.submitCustomGeometry(pose, RenderTypes.entityCutout(TEXTURE), (matrix, consumer) -> this.body.draw(matrix, consumer, light));
        pose.popPose();
        if (state.item.isEmpty()) return;
        FormattedCharSequence text = FormattedCharSequence.forward(state.label, Style.EMPTY);
        for (int side = 0; side < 4; side++) {
            pose.pushPose();
            pose.translate(0.5F, 5.0F, 0.5F);
            pose.rotate(new Quaternionf().rotateY((float) (side * Math.PI / 2)));
            pose.translate(0.0F, 0.0F, FACE);
            // o ícone, achatado contra a face como no IE (só a matriz de posição; as normais ficam)
            pose.pushPose();
            pose.translate(0.0F, -0.375F, 0.0F);
            pose.last().pose().scale(0.5F, 0.5F, 0.001F);
            state.item.submit(pose, collector, light, OverlayTexture.NO_OVERLAY, 0);
            pose.popPose();
            // a quantidade, embaixo
            pose.pushPose();
            pose.translate(-state.labelWidth / 2.0F, -11.0F / 16.0F, 0.001F / 16.0F);
            pose.scale(TEXT_SCALE, -TEXT_SCALE, 1.0F / 16.0F);
            collector.submitText(pose, 0.0F, 0.0F, text, true, Font.DisplayMode.NORMAL, light, TEXT_COLOR, 0, 0);
            pose.popPose();
            pose.popPose();
        }
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }
}
