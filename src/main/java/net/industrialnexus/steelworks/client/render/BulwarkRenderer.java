package net.industrialnexus.steelworks.client.render;

import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.entity.illager.Bulwark;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.monster.illager.IllagerModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.IllagerRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;

/**
 * O Baluarte ({@code BulwarkRenderer} do IE): o molde de illager com a armadura por cima (peito, braços e pernas com uma
 * segunda camada), o chapéu à mostra; o braço do escudo à frente quando bloqueia, e o do lança-químicos sempre um pouco
 * erguido.
 */
public class BulwarkRenderer extends IllagerRenderer<Bulwark, EngineerIllagerRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Steelworks.id("bulwark"), "main");
    private static final Identifier TEXTURE = Steelworks.id("textures/entity/illager/bulwark.png");

    public BulwarkRenderer(EntityRendererProvider.Context context) {
        super(context, new IllagerModel<>(context.bakeLayer(LAYER)) {
            @Override
            public void setupAnim(EngineerIllagerRenderState state) {
                super.setupAnim(state);
                boolean leftHanded = state.mainArm == HumanoidArm.LEFT;
                ModelPart rightArm = this.root().getChild("right_arm");
                ModelPart leftArm = this.root().getChild("left_arm");
                if (state.blocking) {
                    if (leftHanded) {
                        rightArm.xRot = rightArm.xRot * 0.5F - 1.11701F;
                        rightArm.yRot = (float) (-Math.PI / 4);
                    } else {
                        leftArm.xRot = leftArm.xRot * 0.5F - 1.11701F;
                        leftArm.yRot = (float) (Math.PI / 4);
                    }
                }
                if (leftHanded) leftArm.xRot = -0.523599F;
                else rightArm.xRot = -0.523599F;
            }
        }, 0.5F);
        this.model.getHat().visible = true;
        this.addLayer(new ItemInHandLayer<>(this));
    }

    /** {@code createBodyLayer} do IE: o molde de illager com chapéu mais largo e as camadas da armadura. */
    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -10.0F, -4.0F, 8.0F, 10.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        head.addOrReplaceChild("hat",
                CubeListBuilder.create().texOffs(32, 0).addBox(-4.0F, -10.0F, -4.0F, 8.0F, 12.0F, 8.0F, new CubeDeformation(0.5F)), PartPose.ZERO);
        head.addOrReplaceChild("nose",
                CubeListBuilder.create().texOffs(24, 0).addBox(-1.0F, -1.0F, -6.0F, 2.0F, 4.0F, 2.0F), PartPose.offset(0.0F, -2.0F, 0.0F));
        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(16, 20).addBox(-4.0F, 0.0F, -3.0F, 8.0F, 12.0F, 6.0F)
                .texOffs(0, 38).addBox(-4.0F, 0.0F, -3.0F, 8.0F, 12.0F, 6.0F, new CubeDeformation(1.0F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition arms = root.addOrReplaceChild("arms", CubeListBuilder.create()
                .texOffs(44, 22).addBox(-8.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F)
                .texOffs(40, 38).addBox(-4.0F, 2.0F, -2.0F, 8.0F, 4.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, 3.0F, -1.0F, -0.75F, 0.0F, 0.0F));
        arms.addOrReplaceChild("left_shoulder",
                CubeListBuilder.create().texOffs(44, 22).mirror().addBox(4.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F), PartPose.ZERO);
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(0, 22).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.5F))
                .texOffs(44, 22).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(1.0F)),
                PartPose.offset(-2.0F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(0, 22).mirror().addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.5F))
                .texOffs(44, 22).mirror().addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(1.0F)),
                PartPose.offset(2.0F, 12.0F, 0.0F));
        root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(28, 40).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.5F))
                .texOffs(44, 40).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(1.0F)),
                PartPose.offset(-5.0F, 2.0F, 0.0F));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(28, 40).mirror().addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.5F))
                .texOffs(44, 40).mirror().addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(1.0F)),
                PartPose.offset(5.0F, 2.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void extractRenderState(Bulwark entity, EngineerIllagerRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.blocking = entity.isBlocking();
        state.aiming = entity.isAiming();
    }

    @Override
    public Identifier getTextureLocation(EngineerIllagerRenderState state) {
        return TEXTURE;
    }

    @Override
    public EngineerIllagerRenderState createRenderState() {
        return new EngineerIllagerRenderState();
    }
}
