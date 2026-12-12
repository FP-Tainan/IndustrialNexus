package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.item.EarmuffsItem;
import net.industrialnexus.steelworks.item.GliderItem;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * O protetor de ouvido na cabeça e o planador nas costas ({@code IEBipedLayerRenderer} do IE), em todo bicho de corpo
 * humano, no suporte de armadura e no jogador. O protetor é a armação por baixo e as conchas tingidas por cima; o
 * planador é a mochila dobrada e, planando, a asa aberta.
 */
public class WornGearLayer<S extends HumanoidRenderState, M extends EntityModel<? super S>> extends RenderLayer<S, M> {
    public static final ModelLayerLocation EARMUFFS_LAYER = new ModelLayerLocation(Steelworks.id("earmuffs"), "main");
    public static final ModelLayerLocation GLIDER_LAYER = new ModelLayerLocation(Steelworks.id("glider"), "main");
    private static final Identifier EARMUFF_OVERLAY = Steelworks.id("textures/entity/steelworks/earmuffs_overlay.png");
    private static final Identifier EARMUFF_TEXTURE = Steelworks.id("textures/entity/steelworks/earmuffs.png");
    private static final Identifier GLIDER_TEXTURE = Steelworks.id("textures/entity/steelworks/glider.png");
    /** O que o desenho precisa saber de cada um: a cor do protetor (ou nada) e se está de planador. */
    public static final net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey<Gear> GEAR =
            net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey.create(() -> "industrialnexus:worn_gear");

    public static final class Gear {
        public boolean earmuffs;
        public int colour;
        public boolean glider;
    }

    private final EarmuffsModel earmuffs;
    private final GliderModel glider;

    public WornGearLayer(RenderLayerParent<S, M> parent, EntityModelSet models) {
        super(parent);
        this.earmuffs = new EarmuffsModel(models.bakeLayer(EARMUFFS_LAYER));
        this.glider = new GliderModel(models.bakeLayer(GLIDER_LAYER));
    }

    public static void registerLayers() {
        ModelLayerRegistry.registerModelLayer(EARMUFFS_LAYER, EarmuffsModel::createLayer);
        ModelLayerRegistry.registerModelLayer(GLIDER_LAYER, GliderModel::createLayer);
    }

    /** Ao fim da extração do estado de qualquer bicho (os estados são reaproveitados: sempre se escreve tudo). */
    public static void extract(LivingEntity entity, net.minecraft.client.renderer.entity.state.LivingEntityRenderState state) {
        Gear gear = state.getData(GEAR);
        if (gear == null) {
            gear = new Gear();
            state.setData(GEAR, gear);
        }
        ItemStack muffs = EarmuffsItem.worn(entity);
        gear.earmuffs = !muffs.isEmpty();
        gear.colour = gear.earmuffs ? EarmuffsItem.colour(muffs) : 0;
        gear.glider = entity.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof GliderItem;
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector collector, int light, S state, float yRot, float xRot) {
        Gear gear = state.getData(GEAR);
        if (gear == null) return;
        if (gear.earmuffs) {
            collector.submitModel(this.earmuffs, state, pose, RenderTypes.entityCutout(EARMUFF_OVERLAY), light, OverlayTexture.NO_OVERLAY,
                    -1, null, state.outlineColor);
            collector.submitModel(this.earmuffs, state, pose, RenderTypes.entityCutout(EARMUFF_TEXTURE), light, OverlayTexture.NO_OVERLAY,
                    0xFF000000 | gear.colour, null, state.outlineColor);
        }
        if (gear.glider) {
            collector.submitModel(this.glider, state, pose, RenderTypes.entityTranslucentCull(GLIDER_TEXTURE), light, OverlayTexture.NO_OVERLAY,
                    -1, null, state.outlineColor);
        }
    }

    /** {@code ModelEarmuffs}: o arco por cima da cabeça, as hastes e as conchas dos dois lados; só a cabeça aparece. */
    public static class EarmuffsModel extends HumanoidModel<HumanoidRenderState> {
        public EarmuffsModel(ModelPart root) {
            super(root, RenderTypes::entityCutout);
            this.hat.visible = false;
            this.body.visible = false;
            this.leftLeg.visible = false;
            this.rightLeg.visible = false;
        }

        public static LayerDefinition createLayer() {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition root = mesh.getRoot();
            PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
            head.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
            for (String name : new String[] {"body", "right_arm", "left_arm", "right_leg", "left_leg"}) {
                root.addOrReplaceChild(name, CubeListBuilder.create(), PartPose.ZERO);
            }
            PartDefinition part0 = head.addOrReplaceChild("part0", CubeListBuilder.create().texOffs(0, 16).addBox(-4.5F, -8.5F, 0.0F, 9.0F, 1.0F, 1.0F),
                    PartPose.ZERO);
            part0.addOrReplaceChild("part1", CubeListBuilder.create().texOffs(0, 18).addBox(-4.5F, -7.5F, 0.0F, 1.0F, 4.0F, 1.0F), PartPose.ZERO);
            part0.addOrReplaceChild("part2", CubeListBuilder.create().texOffs(0, 18).addBox(3.5F, -7.5F, 0.0F, 1.0F, 4.0F, 1.0F), PartPose.ZERO);
            PartDefinition part3 = head.addOrReplaceChild("part3", CubeListBuilder.create().texOffs(0, 16).addBox(-4.5F, -8.5F, -1.5F, 9.0F, 1.0F, 1.0F),
                    PartPose.ZERO);
            part3.addOrReplaceChild("part4", CubeListBuilder.create().texOffs(0, 18).addBox(-4.5F, -7.5F, -1.5F, 1.0F, 4.0F, 1.0F), PartPose.ZERO);
            part3.addOrReplaceChild("part5", CubeListBuilder.create().texOffs(0, 18).addBox(3.5F, -7.5F, -1.5F, 1.0F, 4.0F, 1.0F), PartPose.ZERO);
            head.addOrReplaceChild("part6", CubeListBuilder.create().texOffs(20, 24).addBox(-4.375F, -5.5F, -1.75F, 1.0F, 4.0F, 3.0F), PartPose.ZERO);
            PartDefinition coloured0 = head.addOrReplaceChild("coloured0",
                    CubeListBuilder.create().texOffs(20, 16).addBox(-4.875F, -6.5F, -1.75F, 1.0F, 5.0F, 3.0F), PartPose.ZERO);
            coloured0.addOrReplaceChild("coloured1", CubeListBuilder.create().texOffs(28, 16).addBox(-5.25F, -5.0F, -1.25F, 1.0F, 3.0F, 2.0F),
                    PartPose.ZERO);
            head.addOrReplaceChild("part7", CubeListBuilder.create().texOffs(20, 24).addBox(3.375F, -5.5F, -1.75F, 1.0F, 4.0F, 3.0F), PartPose.ZERO);
            PartDefinition coloured2 = head.addOrReplaceChild("coloured2",
                    CubeListBuilder.create().texOffs(20, 16).addBox(3.875F, -6.5F, -1.75F, 1.0F, 5.0F, 3.0F), PartPose.ZERO);
            coloured2.addOrReplaceChild("coloured3", CubeListBuilder.create().texOffs(28, 16).addBox(4.25F, -5.0F, -1.25F, 1.0F, 3.0F, 2.0F),
                    PartPose.ZERO);
            return LayerDefinition.create(mesh, 64, 32);
        }
    }

    /** {@code ModelGlider}: a mochila nas costas e, planando, a asa com a armação. */
    public static class GliderModel extends HumanoidModel<HumanoidRenderState> {
        private final ModelPart wing;

        public GliderModel(ModelPart root) {
            super(root, RenderTypes::entityTranslucentCull);
            this.wing = this.body.getChild("glider");
        }

        @Override
        public void setupAnim(HumanoidRenderState state) {
            super.setupAnim(state);
            this.wing.visible = state.isFallFlying;
        }

        public static LayerDefinition createLayer() {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition root = mesh.getRoot();
            PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
            head.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
            for (String name : new String[] {"right_arm", "left_arm", "right_leg", "left_leg"}) {
                root.addOrReplaceChild(name, CubeListBuilder.create(), PartPose.ZERO);
            }
            PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 30).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F),
                    PartPose.ZERO);
            PartDefinition glider = body.addOrReplaceChild("glider", CubeListBuilder.create()
                    .texOffs(24, 30).addBox(-6.0F, 10.0F, 3.0F, 12.0F, 2.0F, 2.0F)
                    .texOffs(0, 28).addBox(-15.0F, 22.0F, 5.0F, 30.0F, 1.0F, 1.0F)
                    .texOffs(24, 36).addBox(-8.0F, 10.0F, -4.0F, 2.0F, 2.0F, 8.0F)
                    .texOffs(24, 36).addBox(6.0F, 10.0F, -4.0F, 2.0F, 2.0F, 8.0F)
                    .texOffs(0, 0).addBox(-15.0F, -6.0F, 5.5F, 30.0F, 28.0F, 0.0F), PartPose.ZERO);
            glider.addOrReplaceChild("frame_right", CubeListBuilder.create().texOffs(0, 28).addBox(-3.25F, -15.1F, 5.0F, 30.0F, 1.0F, 1.0F),
                    PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, 0.0F, 0.0F, -1.2392F));
            glider.addOrReplaceChild("frame_left", CubeListBuilder.create().texOffs(0, 28).addBox(-26.75F, -15.1F, 5.0F, 30.0F, 1.0F, 1.0F),
                    PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, 0.0F, 0.0F, 1.2392F));
            glider.addOrReplaceChild("crossbar_left", CubeListBuilder.create().texOffs(0, 28).addBox(-21.0F, -11.8F, 5.0F, 29.0F, 1.0F, 1.0F),
                    PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, 0.0F, 0.0F, 0.7854F));
            glider.addOrReplaceChild("crossbar_right", CubeListBuilder.create().texOffs(0, 28).addBox(-8.0F, -11.8F, 5.0F, 29.0F, 1.0F, 1.0F),
                    PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, 0.0F, 0.0F, -0.7854F));
            return LayerDefinition.create(mesh, 64, 48);
        }
    }
}
