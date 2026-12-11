package net.industrialnexus.steelworks.client;

import net.industrialnexus.steelworks.block.entity.ArcFurnaceBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;

/**
 * A faísca do forno a arco ({@code SparksParticle} do IE): um dos oito desenhos genéricos do jogo, acesa no escuro,
 * que vive dezesseis tiques passando de amarelo-branco a laranja e vermelho. Nasce direto no cliente, sem tipo
 * registrado: só o forno a usa.
 */
public final class ArcSparkParticle extends SingleQuadParticle {
    private static final int LIFETIME = 16;

    private ArcSparkParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, TextureAtlasSprite sprite) {
        super(level, x, y, z, xd, yd, zd, sprite);
        setLifetime(LIFETIME);
        this.x = x;
        this.y = y;
        this.z = z;
        this.xd = xd;
        this.yd = yd;
        this.zd = zd;
        tint();
    }

    static void spawn(ArcFurnaceBlockEntity furnace, double x, double y, double z, double xd, double yd, double zd) {
        if (!(furnace.getLevel() instanceof ClientLevel level)) return;
        Minecraft minecraft = Minecraft.getInstance();
        int frame = level.getRandom().nextInt(8);
        TextureAtlasSprite sprite = minecraft.getAtlasManager().getAtlasOrThrow(AtlasIds.PARTICLES)
                .getSprite(Identifier.withDefaultNamespace("generic_" + frame));
        minecraft.particleEngine.add(new ArcSparkParticle(level, x, y, z, xd, yd, zd, sprite));
    }

    /** A cor do {@code render} do IE: o verde cai com a idade, o azul some nos quatro primeiros tiques. */
    private void tint() {
        int age = this.age;
        setColor(1.0F, 0.2F + (float) (LIFETIME - age) / LIFETIME, age > 4 ? 0.0F : (float) (4 - age) / 4.0F);
    }

    @Override
    public void tick() {
        super.tick();
        tint();
    }

    @Override
    protected int getLightCoords(float partialTick) {
        return 0xF000F0;
    }

    @Override
    protected Layer getLayer() {
        return Layer.OPAQUE;
    }
}
