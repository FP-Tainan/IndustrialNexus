package net.industrialnexus.steelworks.entity;

import org.jetbrains.annotations.Nullable;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.industrialnexus.steelworks.Steelworks;
import net.minecraft.world.entity.Entity;

/**
 * O estado do gancho de quem o usa ({@code SkyhookUserData} do IE): segurando à procura de fio, montado, ou os dois. Não
 * se guarda no disco, como no IE.
 */
public final class SkyhookUserData {
    public static final AttachmentType<SkyhookUserData> TYPE = AttachmentRegistry.create(Steelworks.id("skyhook_user"));

    private Status status = Status.NONE;
    public @Nullable SkylineHook hook;

    public static SkyhookUserData of(Entity entity) {
        return entity.getAttachedOrCreate(TYPE, SkyhookUserData::new);
    }

    public void release() {
        if (this.status.release != null) this.status = this.status.release;
    }

    public void dismount() {
        if (this.hook != null) {
            this.hook.discard();
            this.hook = null;
        }
        if (this.status.dismount != null) this.status = this.status.dismount;
    }

    public Status status() {
        return this.status;
    }

    public void startHolding() {
        this.status = Status.HOLDING_CONNECTING;
    }

    public void startRiding() {
        this.status = this.status.mount;
    }

    /** {@code SkyhookStatus}: para onde vai ao desmontar, ao soltar o botão e ao montar. */
    public enum Status {
        NONE(null, null),
        RIDING(NONE, null),
        HOLDING_CONNECTING(null, NONE),
        HOLDING_FAILED(null, NONE),
        HOLDING_RIDING(HOLDING_FAILED, RIDING);

        final @Nullable Status dismount;
        final @Nullable Status release;
        @Nullable Status mount;

        Status(@Nullable Status dismount, @Nullable Status release) {
            this.dismount = dismount;
            this.release = release;
        }

        static {
            NONE.mount = RIDING;
            HOLDING_CONNECTING.mount = HOLDING_RIDING;
        }
    }
}
