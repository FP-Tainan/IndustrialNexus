package net.industrialnexus.steelworks.client.render;

import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.entity.illager.Commando;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.monster.illager.IllagerModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.IllagerRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.monster.illager.AbstractIllager;

/**
 * O Comando ({@code CommandoRenderer} do IE): o desenho do saqueador com a pele do IE e o chapéu à mostra; o braço do
 * escudo à frente quando bloqueia, e o do revólver esticado, seguindo a cabeça, quando mira.
 */
public class CommandoRenderer extends IllagerRenderer<Commando, EngineerIllagerRenderState> {
    private static final Identifier TEXTURE = Steelworks.id("textures/entity/illager/commando.png");

    public CommandoRenderer(EntityRendererProvider.Context context) {
        super(context, new IllagerModel<>(context.bakeLayer(ModelLayers.PILLAGER)) {
            @Override
            public void setupAnim(EngineerIllagerRenderState state) {
                super.setupAnim(state);
                boolean leftHanded = state.mainArm == HumanoidArm.LEFT;
                ModelPart rightArm = this.root().getChild("right_arm");
                ModelPart leftArm = this.root().getChild("left_arm");
                ModelPart head = this.root().getChild("head");
                if (state.blocking) {
                    if (leftHanded) {
                        rightArm.xRot = rightArm.xRot * 0.5F - 0.9424779F;
                        rightArm.yRot = (float) (-Math.PI / 6);
                    } else {
                        leftArm.xRot = leftArm.xRot * 0.5F - 0.9424779F;
                        leftArm.yRot = (float) (Math.PI / 6);
                    }
                }
                if (state.armPose == AbstractIllager.IllagerArmPose.NEUTRAL && state.aiming) {
                    if (leftHanded) {
                        leftArm.xRot = -1.39626F + head.xRot;
                        leftArm.yRot = 0.08726F + head.yRot;
                    } else {
                        rightArm.xRot = -1.39626F + head.xRot;
                        rightArm.yRot = -0.08726F + head.yRot;
                    }
                }
            }
        }, 0.5F);
        this.model.getHat().visible = true;
        this.addLayer(new ItemInHandLayer<>(this));
    }

    @Override
    public void extractRenderState(Commando entity, EngineerIllagerRenderState state, float partialTicks) {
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
