package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.client.PowerpackClient;
import net.industrialnexus.steelworks.entity.illager.Fusilier;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.monster.illager.IllagerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.IllagerRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.IllagerRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.monster.illager.AbstractIllager;

/**
 * O Fuzileiro ({@code FusilierRenderer} do IE): o desenho do saqueador com o chapéu à mostra, o braço do canhão erguido
 * quando parado, o que leva nas mãos e a mochila acumuladora nas costas, com o cabo até o canhão.
 */
public class FusilierRenderer extends IllagerRenderer<Fusilier, IllagerRenderState> {
    private static final Identifier TEXTURE = Steelworks.id("textures/entity/illager/fusilier.png");

    public FusilierRenderer(EntityRendererProvider.Context context) {
        super(context, new IllagerModel<>(context.bakeLayer(ModelLayers.PILLAGER)) {
            @Override
            public void setupAnim(IllagerRenderState state) {
                super.setupAnim(state);
                if (state.armPose == AbstractIllager.IllagerArmPose.NEUTRAL) this.root().getChild("right_arm").xRot = -0.87266F;
            }
        }, 0.5F);
        this.model.getHat().visible = true;
        this.addLayer(new ItemInHandLayer<>(this));
        this.addLayer(new PowerpackOnIllager(this));
    }

    @Override
    public void extractRenderState(Fusilier entity, IllagerRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        PowerpackClient.extract(entity, state);
    }

    @Override
    public Identifier getTextureLocation(IllagerRenderState state) {
        return TEXTURE;
    }

    @Override
    public IllagerRenderState createRenderState() {
        return new IllagerRenderState();
    }

    /** {@code IEBipedLayerRenderer} no illager: só a mochila (protetor de ouvido e planador não vão nele). */
    private static final class PowerpackOnIllager extends RenderLayer<IllagerRenderState, IllagerModel<IllagerRenderState>> {
        PowerpackOnIllager(RenderLayerParent<IllagerRenderState, IllagerModel<IllagerRenderState>> parent) {
            super(parent);
        }

        @Override
        public void submit(PoseStack pose, SubmitNodeCollector collector, int light, IllagerRenderState state, float yRot, float xRot) {
            PowerpackClient.Worn worn = PowerpackClient.worn(state);
            if (worn == null) return;
            ModelPart root = getParentModel().root();
            PowerpackLayer.submitWorn(pose, collector, light, worn, false, root.getChild("right_arm"), root.getChild("left_arm"));
        }
    }
}
