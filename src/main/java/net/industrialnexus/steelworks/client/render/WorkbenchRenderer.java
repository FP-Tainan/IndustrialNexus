package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.WorkbenchBlockEntity;
import net.industrialnexus.steelworks.item.BlueprintItem;
import net.industrialnexus.steelworks.recipe.SWRecipes;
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
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Prancheta ({@code workbench.obj.ie} com {@code WorkbenchCallbacks} e {@code ModWorkbenchRenderer}): a mesa inteira,
 * o papel da planta quando há uma no espaço 0, o desenho das receitas dela e os itens das entradas deitados sobre o tampo.
 */
public class WorkbenchRenderer implements BlockEntityRenderer<WorkbenchBlockEntity, WorkbenchRenderer.State> {
    private static final Identifier TEXTURE = Steelworks.id("textures/block/steelworks/wooden_device/workbench.png");
    private static final Identifier BLUEPRINT = Steelworks.id("textures/block/steelworks/multiblocks/autoworkbench_blueprint.png");

    public static final class State extends BlockEntityRenderState {
        Direction facing = Direction.NORTH;
        boolean blueprint;
        final List<ItemStackRenderState> items = new ArrayList<>();
        final List<Integer> slots = new ArrayList<>();
        /** Quantas receitas a planta tem (até 9) e os desenhos das que deram desenho, na ordem. */
        int recipeCount;
        final List<BlueprintDrawing.Lines> drawings = new ArrayList<>();
        /** Outra coisa que não planta no espaço da esquerda (a furadeira), deitada na mesa no lugar das entradas. */
        final ItemStackRenderState tool = new ItemStackRenderState();
    }

    private final ObjMesh table;
    private final @Nullable ObjMesh paper;
    private final ItemModelResolver resolver;

    public WorkbenchRenderer(BlockEntityRendererProvider.Context context) {
        Map<String, ObjMesh> groups = ObjMesh.loadGroups(Steelworks.id("models/steelworks/workbench.obj"));
        this.table = groups.get("cube0");
        this.paper = groups.get("blueprint");
        this.resolver = context.itemModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(WorkbenchBlockEntity workbench, State state, float partialTick, Vec3 cameraPos,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(workbench, state, crumbling);
        state.facing = workbench.facing();
        ItemStack tool = workbench.inventory().getItem(WorkbenchBlockEntity.SLOT_TOOL);
        state.blueprint = tool.getItem() instanceof BlueprintItem;
        state.recipeCount = 0;
        state.drawings.clear();
        // o desenho só de perto, como no IE (distância ao quadrado menor que 120)
        if (state.blueprint && cameraPos.distanceToSqr(Vec3.atCenterOf(workbench.getBlockPos())) < 120.0) {
            String category = BlueprintItem.category(tool);
            List<SWRecipes.Blueprint> recipes = category == null || category.isEmpty() ? List.of() : SWRecipes.blueprints(category);
            state.recipeCount = Math.min(recipes.size(), 9);
            for (int i = 0; i < state.recipeCount; i++) {
                BlueprintDrawing.Lines lines = BlueprintDrawing.of(recipes.get(i).output(), workbench.getLevel(), this.resolver);
                if (lines != null) state.drawings.add(lines);
            }
        }
        state.items.clear();
        state.slots.clear();
        state.tool.clear();
        // com uma ferramenta na mesa o IE a desenha no lugar das entradas
        if (!tool.isEmpty() && !state.blueprint) {
            this.resolver.updateForTopItem(state.tool, tool, ItemDisplayContext.FIXED, workbench.getLevel(), null, 0);
            return;
        }
        for (int slot = 1; slot < WorkbenchBlockEntity.SIZE; slot++) {
            ItemStack stack = workbench.inventory().getItem(slot);
            if (stack.isEmpty()) continue;
            ItemStackRenderState item = new ItemStackRenderState();
            this.resolver.updateForTopItem(item, stack, ItemDisplayContext.FIXED, workbench.getLevel(), null, slot);
            if (item.isEmpty()) continue;
            state.items.add(item);
            state.slots.add(slot);
        }
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        int light = state.lightCoords;
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        // a malha tem a frente ao norte; os estados do IE giram como os modelos de bloco
        pose.rotate(new Quaternionf().rotateY((float) Math.toRadians(180.0F - state.facing.toYRot())));
        pose.pushPose();
        pose.translate(-0.5F, -0.5F, -0.5F);
        collector.submitCustomGeometry(pose, RenderTypes.entityCutout(TEXTURE), (matrix, consumer) -> this.table.draw(matrix, consumer, light));
        if (state.blueprint && this.paper != null) {
            collector.submitCustomGeometry(pose, RenderTypes.entityCutout(BLUEPRINT), (matrix, consumer) -> this.paper.draw(matrix, consumer, light));
        }
        pose.popPose();
        if (!state.drawings.isEmpty()) drawBlueprint(state, pose, collector, light);
        if (!state.tool.isEmpty()) {
            pose.pushPose();
            pose.translate(0.0F, 0.5625F, 0.0F);
            pose.rotate(new Quaternionf().rotateY((float) Math.PI).rotateX((float) (Math.PI / 2)));
            pose.translate(-0.875F, 0.0F, 0.0F);
            pose.scale(0.75F, 0.75F, 0.75F);
            state.tool.submit(pose, collector, light, OverlayTexture.NO_OVERLAY, 0);
            pose.popPose();
        }
        for (int i = 0; i < state.items.size(); i++) {
            int slot = state.slots.get(i);
            double dX, dZ;
            if (slot < 5) {
                dX = -0.5 + (slot == 2 ? -0.0625 : slot == 4 ? 0.03215 : 0.0);
                dZ = slot * 0.25 - 0.625;
            } else {
                dX = -1.25;
                dZ = -0.125 + (slot - 5) * -0.25;
            }
            pose.pushPose();
            pose.rotate(new Quaternionf().rotateY((float) Math.PI).rotateX((float) (Math.PI / 2)));
            pose.translate(dX, dZ, -0.515);
            pose.scale(0.25F, 0.25F, 0.25F);
            state.items.get(i).submit(pose, collector, light, OverlayTexture.NO_OVERLAY, 0);
            pose.popPose();
        }
        pose.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    /**
     * Os desenhos das receitas sobre o papel ({@code buildVBO} do IE): até 9, em duas fileiras, o papel girado 22,5°.
     * Com mais de 4 receitas a fileira de cima leva duas (ou três) a menos que o total e o desenho encolhe.
     */
    private static void drawBlueprint(State state, PoseStack pose, SubmitNodeCollector collector, int light) {
        int count = state.recipeCount;
        int perRow = count > 6 ? count - 3 : count > 4 ? count - 2 : count == 1 ? 2 : count == 2 ? 3 : count;
        pose.pushPose();
        pose.translate(0.0F, 0.502F, 0.0F);
        pose.rotate(new Quaternionf().rotateY((float) (-Math.PI / 8)).rotateX((float) (-Math.PI / 2)));
        pose.translate(0.39F, count > 4 ? 0.72F : 0.78F, 0.0F);
        float scale = count > 4 ? 0.009375F : 0.012F;
        pose.scale(scale, -scale, scale);
        for (int rendered = 0; rendered < state.drawings.size(); rendered++) {
            BlueprintDrawing.Lines lines = state.drawings.get(rendered);
            double dX = rendered < perRow ? 0.93725 / scale - perRow * 16.6 + rendered * 16.6 : 0.70375 / scale - rendered % perRow * 16.6;
            double dY = rendered < perRow ? 0.0 : -0.15625;
            pose.pushPose();
            pose.translate((float) dX, (float) (dY / scale), 0.0F);
            float texScale = lines.textureScale() / 16.0F;
            pose.scale(1.0F / texScale, 1.0F / texScale, 1.0F / texScale);
            collector.submitCustomGeometry(pose, RenderTypes.entityCutout(BlueprintDrawing.WHITE), (matrix, consumer) -> lines.draw(matrix, consumer, light));
            pose.popPose();
        }
        pose.popPose();
    }
}
