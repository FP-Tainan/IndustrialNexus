package net.industrialnexus.steelworks.client;

import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.entity.SkylineHook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/**
 * O gancho correndo no fio ({@code SkyhookSound} do IE): em laço enquanto ele existe, mais alto e mais agudo quanto mais
 * depressa vai (até três quartos).
 */
public final class SkyhookSound extends AbstractTickableSoundInstance {
    public static final SoundEvent SOUND = SoundEvent.createVariableRangeEvent(Steelworks.id("skyhook"));
    private final SkylineHook hook;
    private float speed = 0.01F;

    private SkyhookSound(SkylineHook hook) {
        super(SOUND, SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
        this.hook = hook;
        this.looping = true;
        this.delay = 0;
        this.attenuation = Attenuation.LINEAR;
        update();
    }

    static void install() {
        SkylineHook.clientSound = hook -> Minecraft.getInstance().getSoundManager().play(new SkyhookSound(hook));
    }

    private void update() {
        this.x = (float) this.hook.getX();
        this.y = (float) this.hook.getY();
        this.z = (float) this.hook.getZ();
        this.volume = Math.min(this.speed, 0.75F);
        this.pitch = Math.min(0.5F * this.speed, 0.75F);
    }

    @Override
    public void tick() {
        if (!this.hook.isAlive()) {
            stop();
            return;
        }
        this.speed = Math.max((float) this.hook.getSpeed(), 0.01F);
        update();
    }
}
