package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.StoneMultiblockBlock;
import net.industrialnexus.steelworks.block.entity.AutomatedWorkbenchBlockEntity;
import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.minecraft.client.Minecraft;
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
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Prancheta automática ({@code AutoWorkbenchRenderer} e o modelo {@code auto_workbench_split} do IE): a malha
 * {@code auto_workbench.obj} com as esteiras animadas e as peças de {@code auto_workbench_animated.obj.ie} — a planta na
 * mesa (só com planta), o elevador que sobe a peça, a broca que gira sobre ela, o braço da prensa que desce e a chapa
 * que ele levanta. As peças andam pelas esteiras na ordem e nos tempos do IE, e o desenho da receita escolhida aparece
 * na planta, como na prancheta de mão. Tudo nas coordenadas do mestre com a frente do molde em +z.
 */
public class AutomatedWorkbenchRenderer implements BlockEntityRenderer<AutomatedWorkbenchBlockEntity, AutomatedWorkbenchRenderer.State> {
    private static final Identifier WORKBENCH = Steelworks.id("textures/block/steelworks/multiblocks/autoworkbench.png");
    private static final Identifier BLUEPRINT = Steelworks.id("textures/block/steelworks/multiblocks/autoworkbench_blueprint.png");
    private static final Identifier ASSEMBLER = Steelworks.id("textures/block/steelworks/multiblocks/assembler.png");
    private static final Identifier CONVEYOR = Steelworks.id("textures/block/steelworks/conveyor/conveyor.png");
    /** Quadros da tira da esteira, um por tick ({@code conveyor.png.mcmeta}). */
    private static final int FRAMES = 16;
    private static final float ITEM_SCALE = 0.3125F;
    private static final BlockPos[] LIGHT_PROBES = {new BlockPos(1, 2, 1), new BlockPos(1, 1, 3), new BlockPos(-1, 1, 1),
            new BlockPos(3, 1, 1), new BlockPos(1, 1, -1), new BlockPos(0, 2, 0), new BlockPos(2, 2, 1)};

    /** Um item na esteira: onde está (a partir do meio do mestre) e o giro em X, em radianos. */
    record Placed(ItemStackRenderState item, float x, float y, float z, float angle) {}

    public static final class State extends BlockEntityRenderState {
        Direction facing = Direction.SOUTH;
        int frame;
        boolean blueprint;
        float lift, drill, press, liftPress;
        final List<Placed> items = new ArrayList<>();
        @Nullable BlueprintDrawing.Lines drawing;
    }

    private final Map<String, ObjMesh> body;
    private final Map<String, ObjMesh> parts;
    private final ItemModelResolver resolver;

    public AutomatedWorkbenchRenderer(BlockEntityRendererProvider.Context context) {
        this.body = ObjMesh.loadMaterials(Steelworks.id("models/steelworks/auto_workbench.obj"));
        this.parts = ObjMesh.loadGroups(Steelworks.id("models/steelworks/auto_workbench_animated.obj"));
        this.resolver = context.itemModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(AutomatedWorkbenchBlockEntity workbench, State state, float partialTick, Vec3 cameraPos,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(workbench, state, crumbling);
        BlockState block = workbench.getBlockState();
        state.facing = block.getBlock() instanceof StoneMultiblockBlock ? block.getValue(StoneMultiblockBlock.FACING) : Direction.SOUTH;
        Level level = workbench.getLevel();
        state.frame = level == null ? 0 : (int) (level.getGameTime() % FRAMES);
        ItemStack blueprint = workbench.blueprint();
        state.blueprint = !blueprint.isEmpty();
        state.lift = state.drill = state.press = state.liftPress = 0.0F;
        state.items.clear();
        int seed = (int) workbench.getBlockPos().asLong(), used = 0;
        List<AutomatedWorkbenchBlockEntity.Process> queue = workbench.queue();
        for (AutomatedWorkbenchBlockEntity.Process process : queue) {
            float tick = process.tick() + (workbench.working() ? partialTick : 0.0F);
            if (process.tick() <= 0 || process.tick() >= AutomatedWorkbenchBlockEntity.TIME) continue;
            float timer = tick / AutomatedWorkbenchBlockEntity.TIME * 180.0F;
            if (timer <= 9.0F) continue;
            float[] at = animate(timer, state);
            List<ItemStack> display = process.display();
            if (display.isEmpty()) continue;
            if (display.size() < 2) {
                state.items.add(new Placed(item(display.getFirst(), level, seed + used++), at[0], at[1], at[2], at[3]));
                continue;
            }
            // vários materiais em linhas de dois, cada linha entrando quatro ticks depois da anterior
            int size = display.size();
            int lines = (int) Math.ceil(size / 2.0F);
            float spacer = (lines - 1) * 0.234375F;
            for (int d = 0; d < size; d++) {
                float oX = (size > 2 ? -0.3125F : 0.0F) + (lines - d / 2) * 0.0625F + (d % 2) * 0.3125F;
                float oZ = -spacer / 2.0F + (d / 2) * 0.234375F;
                float x = at[0] + oX, y = at[1], z = at[2] + oZ;
                float sub = timer - (d / 2 * 4);
                // o IE passa o ângulo (já em radianos) por toRadians de novo: na esteira os materiais ficam quase em pé
                float degrees = at[3];
                if (sub <= 24.0F) {
                    degrees = 67.5F;
                    if (sub <= 19.0F) {
                        z = -0.75F + (19.0F - sub) / 10.0F * 0.5F;
                        y = -0.09375F + (19.0F - sub) / 10.0F * 0.21875F;
                    } else {
                        z = -1.0F + (oZ - (24.0F - sub) / 5.0F * oZ);
                        y = -0.34375F + (24.0F - sub) / 5.0F * 0.25F;
                    }
                }
                state.items.add(new Placed(item(display.get(d), level, seed + used++), x, y, z, (float) Math.toRadians(degrees)));
            }
        }
        // o desenho da receita escolhida na planta, para quem está a menos de ~31 blocos
        state.drawing = null;
        SWRecipes.Blueprint recipe = workbench.selectedRecipe();
        var player = Minecraft.getInstance().player;
        if (recipe != null && player != null && player.distanceToSqr(Vec3.atCenterOf(workbench.getBlockPos())) < 1000.0) {
            state.drawing = BlueprintDrawing.of(recipe.output(), level, this.resolver);
        }
        if (level != null) state.lightCoords = SheetmetalTankRenderer.probeLight(level, workbench::world, LIGHT_PROBES);
    }

    private ItemStackRenderState item(ItemStack stack, @Nullable Level level, int seed) {
        ItemStackRenderState render = new ItemStackRenderState();
        this.resolver.updateForTopItem(render, stack, ItemDisplayContext.FIXED, level, null, seed);
        return render;
    }

    /**
     * {@code AutoWorkbenchRenderer.render}: onde está a peça aos {@code timer} de 180 — desce da mesa para a esteira,
     * anda até o elevador, sobe e é furada, segue pela curva até a prensa, é soldada e sai — e de quebra a altura do
     * elevador, o giro da broca e a descida da prensa. Devolve x, y, z e o giro em X.
     */
    private static float[] animate(float timer, State state) {
        float x = -1.0F, y = -0.34375F, z = -0.9375F, angle = (float) (Math.PI / 2);
        if (timer <= 24.0F) {
            angle = (float) (Math.PI * 3.0 / 8.0);
            if (timer <= 19.0F) {
                z += 0.25F + (19.0F - timer) / 10.0F * 0.5F;
                y += 0.25F + (19.0F - timer) / 10.0F * 0.21875F;
            } else {
                z += (24.0F - timer) / 5.0F * 0.25F;
                y += (24.0F - timer) / 5.0F * 0.25F;
            }
        } else if (timer <= 40.0F) {
            x += (timer - 24.0F) / 16.0F;
        } else if (timer <= 100.0F) {
            x += 1.0F;
            float drillStep;
            if (timer <= 60.0F) {
                state.lift = (timer - 40.0F) / 20.0F * 0.3125F;
                drillStep = 4.0F + (60.0F - timer) * 4.0F;
            } else if (timer <= 80.0F) {
                state.lift = 0.3125F;
                drillStep = 4.0F;
            } else {
                state.lift = (100.0F - timer) / 20.0F * 0.3125F;
                drillStep = 4.0F + (timer - 80.0F) * 4.0F;
            }
            if (drillStep > 0.0F) state.drill = timer % drillStep / drillStep * 2.0F * (float) Math.PI;
            y += Math.max(0.0F, state.lift - 0.0625F);
        } else if (timer <= 116.0F) {
            x += 1.0F;
            z += (timer - 100.0F) / 16.0F;
        } else if (timer <= 132.0F) {
            x += 1.0F + (timer - 116.0F) / 16.0F;
            z += 1.0F;
        } else if (timer <= 172.0F) {
            x += 2.0F;
            z += 1.0F;
            if (timer <= 142.0F) state.press = (timer - 132.0F) / 10.0F;
            else if (timer <= 162.0F) state.press = 1.0F;
            else state.press = (172.0F - timer) / 10.0F;
            state.liftPress = state.press * 0.0625F;
            y += state.liftPress;
        } else {
            x += 2.0F + (timer - 172.0F) / 16.0F;
            z += 1.0F;
        }
        return new float[]{x, y, z, angle};
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        int light = state.lightCoords;
        pose.pushPose();
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.rotate(new Quaternionf().rotateY((float) Math.toRadians(-state.facing.toYRot())));
        pose.translate(-0.5F, 0.0F, -0.5F);
        float vScale = 1.0F / FRAMES, vOffset = state.frame / (float) FRAMES;
        this.body.forEach((material, mesh) -> {
            Identifier texture = switch (material) {
                case "assembler" -> ASSEMBLER;
                case "conveyor" -> CONVEYOR;
                default -> WORKBENCH;
            };
            if (material.equals("conveyor")) {
                collector.submitCustomGeometry(pose, RenderTypes.entityCutout(texture), (matrix, consumer) -> mesh.draw(matrix, consumer, light, vScale, vOffset));
            } else {
                collector.submitCustomGeometry(pose, RenderTypes.entityCutout(texture), (matrix, consumer) -> mesh.draw(matrix, consumer, light));
            }
        });
        // as peças móveis giram em volta do meio do mestre, como no IE
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        if (state.blueprint) part(pose, collector, "blueprint", BLUEPRINT, light);
        pose.pushPose();
        pose.translate(0.0F, state.lift, 0.0F);
        part(pose, collector, "lift", WORKBENCH, light);
        pose.popPose();
        pose.pushPose();
        pose.translate(0.0F, 0.0F, -0.9375F);
        pose.rotate(new Quaternionf().rotateY(state.drill));
        part(pose, collector, "drill", WORKBENCH, light);
        pose.popPose();
        pose.pushPose();
        pose.translate(0.0F, -0.21875F, -0.59375F);
        pose.rotate(new Quaternionf().rotateX(state.press * (float) (Math.PI / 2)));
        part(pose, collector, "press", WORKBENCH, light);
        pose.popPose();
        pose.pushPose();
        pose.translate(0.0F, state.liftPress, 0.0F);
        part(pose, collector, "pressLift", WORKBENCH, light);
        pose.popPose();
        for (Placed placed : state.items) {
            if (placed.item().isEmpty()) continue;
            pose.pushPose();
            pose.translate(placed.x(), placed.y(), placed.z());
            pose.rotate(new Quaternionf().rotateX(placed.angle()));
            pose.scale(ITEM_SCALE, ITEM_SCALE, 0.5F);
            placed.item().submit(pose, collector, light, OverlayTexture.NO_OVERLAY, 0);
            pose.popPose();
        }
        BlueprintDrawing.Lines drawing = state.drawing;
        if (drawing != null && state.blueprint) {
            pose.pushPose();
            pose.translate(-0.195F, 0.125F, 0.97F);
            pose.rotate(new Quaternionf().rotateX((float) (-Math.PI / 4)));
            float scale = 0.5F / drawing.textureScale();
            pose.scale(scale, -scale, scale);
            pose.translate(0.5F, 0.5F, 0.5F);
            collector.submitCustomGeometry(pose, RenderTypes.entityCutout(BlueprintDrawing.WHITE), (matrix, consumer) -> drawing.draw(matrix, consumer, light));
            pose.popPose();
        }
        pose.popPose();
        pose.popPose();
    }

    /** Uma peça da malha animada, desenhada a partir do canto do mestre ({@code renderModelPart}). */
    private void part(PoseStack pose, SubmitNodeCollector collector, String name, Identifier texture, int light) {
        ObjMesh mesh = this.parts.get(name);
        if (mesh == null) return;
        pose.pushPose();
        pose.translate(-0.5F, -0.5F, -0.5F);
        collector.submitCustomGeometry(pose, RenderTypes.entityCutout(texture), (matrix, consumer) -> mesh.draw(matrix, consumer, light));
        pose.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }
}
