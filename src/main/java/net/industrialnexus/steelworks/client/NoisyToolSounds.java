package net.industrialnexus.steelworks.client;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import org.jetbrains.annotations.Nullable;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.industrialnexus.steelworks.item.tool.NoisyTool;
import net.industrialnexus.steelworks.network.NoisyToolPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;

/**
 * O barulho das ferramentas com motor ({@code NoisyToolSoundHandler} e {@code NoisyToolSoundGroup} do IE). Cada mão de
 * cada bicho com uma ferramenta ligada tem um grupo: o motor parado em laço, trabalhando em laço enquanto cava, um
 * resto de 19 tiques ao parar de cavar, um golpe de 5 tiques, e o som do bloco cavado, preso a ele. O jogador da tela
 * se ouve sozinho; os outros chegam pelo {@link NoisyToolPayload}.
 */
public final class NoisyToolSounds {
    private static final int ATTACK_DURATION = 5;
    private static final int FADE_DURATION = 19;
    private static final Map<LivingEntity, Map<EquipmentSlot, Group>> GROUPS = new HashMap<>();
    /** O jogador da tela estava cavando no tique anterior (o {@code LeftClickBlock} do cliente). */
    private static boolean wasDestroying;

    private NoisyToolSounds() {}

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(NoisyToolSounds::tick);
        ClientPlayNetworking.registerGlobalReceiver(NoisyToolPayload.TYPE, (payload, context) -> {
            ClientLevel level = context.client().level;
            if (level == null || !(level.getEntity(payload.entityId()) instanceof LivingEntity holder)) return;
            switch (payload.action()) {
                case NoisyToolPayload.ATTACK -> handleAttack(holder);
                case NoisyToolPayload.START -> handleHarvest(holder, payload.pos());
                default -> handleHarvest(holder, null);
            }
        });
        // {@code clientSideAttackCheck}: o golpe do próprio jogador
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide() && entity instanceof LivingEntity && NoisyTool.isAbleNoisyTool(player.getItemBySlot(EquipmentSlot.MAINHAND))) {
                handleAttack(player);
            }
            return InteractionResult.PASS;
        });
        // {@code stopLeavingSoundSource} e {@code leaveLevel}
        ClientEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
            if (entity instanceof LivingEntity living) {
                Map<EquipmentSlot, Group> groups = GROUPS.remove(living);
                if (groups != null) groups.values().forEach(group -> group.switchMotorOnOff(false));
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> GROUPS.clear());
    }

    /** {@code toolHeldCheck} para cada bicho do mundo, e o cavar do jogador da tela ({@code harvestCheck}). */
    private static void tick(Minecraft minecraft) {
        ClientLevel level = minecraft.level;
        if (level == null) {
            GROUPS.clear();
            return;
        }
        for (Entity entity : level.entitiesForRendering()) {
            if (!(entity instanceof LivingEntity holder)) continue;
            Group main = group(holder, EquipmentSlot.MAINHAND);
            Group off = group(holder, EquipmentSlot.OFFHAND);
            if (main != null) main.switchMotorOnOff(true);
            if (off != null) off.switchMotorOnOff(true);
        }
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.gameMode == null) return;
        boolean destroying = minecraft.gameMode.isDestroying() && minecraft.hitResult instanceof BlockHitResult;
        if (destroying && !player.isCreative() && NoisyTool.isAbleNoisyTool(player.getMainHandItem())) {
            handleHarvest(player, ((BlockHitResult) minecraft.hitResult).getBlockPos());
        } else if (wasDestroying) {
            handleHarvest(player, null);
        }
        wasDestroying = destroying;
    }

    private static @Nullable Map<EquipmentSlot, Group> groups(LivingEntity holder) {
        Map<EquipmentSlot, Group> groups = GROUPS.get(holder);
        if (groups == null && (NoisyTool.isAbleNoisyTool(holder.getMainHandItem()) || NoisyTool.isAbleNoisyTool(holder.getOffhandItem()))) {
            groups = new EnumMap<>(EquipmentSlot.class);
            GROUPS.put(holder, groups);
        }
        return groups;
    }

    /** {@code getSafeNTSG}: o grupo da mão, criado quando a ferramenta liga e largado quando ela sai da mão. */
    private static @Nullable Group group(LivingEntity holder, EquipmentSlot slot) {
        Map<EquipmentSlot, Group> groups = groups(holder);
        if (groups == null) return null;
        Group group = groups.get(slot);
        ItemStack hand = holder.getItemBySlot(slot);
        int hotbar = slot == EquipmentSlot.MAINHAND && holder instanceof Player player ? player.getInventory().getSelectedSlot() : -1;
        if (group != null) {
            if (!group.checkItemValid(hand, hotbar)) {
                groups.remove(slot);
                group = null;
                if (groups.isEmpty()) GROUPS.remove(holder);
            }
        } else if (NoisyTool.isAbleNoisyTool(hand)) {
            group = new Group(hand, holder, hotbar);
            groups.put(slot, group);
        }
        return group;
    }

    private static void handleHarvest(LivingEntity holder, @Nullable BlockPos target) {
        Group group = group(holder, EquipmentSlot.MAINHAND);
        if (group != null) group.updateHarvestState(target);
    }

    private static void handleAttack(LivingEntity holder) {
        Group group = group(holder, EquipmentSlot.MAINHAND);
        if (group != null) group.triggerAttack();
    }

    private static void play(AbstractTickableSoundInstance sound) {
        Minecraft.getInstance().getSoundManager().play(sound);
    }

    private enum MotorState { OFF, IDLE, BUSY, FADING, ATTACK, TRANSITION }

    /** {@code NoisyToolSoundGroup}: os sons de uma mão. */
    private static final class Group {
        private final NoisyTool item;
        private ItemStack stack;
        private final int hotbarSlot;
        private final LivingEntity holder;
        /** O jogador da tela larga o bloco 4 tiques depois de parar; os outros só com o recado de parar. */
        private final int harvestTimeoutGrace;
        private MotorState motor = MotorState.OFF;
        private @Nullable BlockPos target;
        private long lastTick;

        Group(ItemStack stack, LivingEntity holder, int hotbarSlot) {
            this.stack = stack;
            this.item = (NoisyTool) stack.getItem();
            this.holder = holder;
            this.hotbarSlot = hotbarSlot;
            this.harvestTimeoutGrace = holder.equals(Minecraft.getInstance().player) ? 4 : 2400;
        }

        boolean checkItemValid(ItemStack hand, int hotbar) {
            if (this.hotbarSlot == hotbar && itemMatches(hand) && this.item.ableToMakeNoise(hand)) return true;
            switchMotorOnOff(false);
            return false;
        }

        private boolean itemMatches(ItemStack hand) {
            if (this.stack == hand) return true;
            if (this.item.noisySameStack(this.stack, hand)) {
                this.stack = hand;
                return true;
            }
            return false;
        }

        void triggerAttack() {
            switchMotorState(true, true, true);
        }

        void switchMotorOnOff(boolean on) {
            switchMotorState(on, false, true);
        }

        private void switchMotorState(boolean on, boolean attack, boolean propagate) {
            MotorState next;
            if (!on) next = MotorState.OFF;
            else if (attack) next = MotorState.ATTACK;
            else if (this.target != null) next = MotorState.BUSY;
            else if (this.motor != MotorState.BUSY && this.motor != MotorState.FADING) next = MotorState.IDLE;
            else next = MotorState.FADING;
            if ((this.motor == next || propagate && this.motor == MotorState.ATTACK) && next != MotorState.ATTACK) return;
            this.motor = next;
            switch (next) {
                case OFF -> {
                    if (propagate) updateHarvestState(null, false);
                }
                case IDLE -> play(new MotorLooping(this, this.item.idleSound(this.stack), next));
                case BUSY -> play(new MotorLooping(this, this.item.busySound(this.stack), next));
                case FADING -> play(new MotorFinite(this, this.item.fadingSound(this.stack), next, FADE_DURATION));
                case ATTACK -> {
                    if (propagate) updateHarvestState(null, false);
                    play(new MotorFinite(this, this.item.attackSound(this.stack), next, ATTACK_DURATION));
                }
                default -> {}
            }
        }

        void updateHarvestState(@Nullable BlockPos target) {
            updateHarvestState(target, true);
        }

        private void updateHarvestState(@Nullable BlockPos target, boolean propagate) {
            this.lastTick = this.holder.level().getGameTime();
            if (this.motor != MotorState.BUSY) this.lastTick += this.harvestTimeoutGrace;
            if (Objects.equals(this.target, target)) return;
            this.target = target;
            if (target != null) {
                if (propagate) switchMotorState(true, false, false);
                play(new Harvest(this, target));
            }
        }
    }

    private abstract static class ToolSound extends AbstractTickableSoundInstance {
        protected final Group group;

        ToolSound(Group group, SoundEvent sound) {
            super(sound, SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
            this.group = group;
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }
    }

    /** O som do bloco sendo cavado, no meio dele, enquanto o grupo ainda cava esse bloco. */
    private static final class Harvest extends ToolSound {
        private final BlockPos pos;

        Harvest(Group group, BlockPos pos) {
            super(group, group.item.harvestSound(group.stack));
            this.pos = pos;
            this.x = pos.getX() + 0.5;
            this.y = pos.getY() + 0.5;
            this.z = pos.getZ() + 0.5;
            this.looping = true;
        }

        @Override
        public void tick() {
            if (isStopped()) return;
            Group g = this.group;
            if (g.target != null && (g.holder.level().getGameTime() > g.lastTick || g.holder.level().getBlockState(g.target).isAir())) {
                g.target = null;
            }
            if (g.target == null || !this.pos.equals(g.target)) stop();
        }
    }

    /** O motor, na altura da cintura de quem segura, enquanto o estado do grupo é o dele. */
    private abstract static class Motor extends ToolSound {
        protected final MotorState state;

        Motor(Group group, SoundEvent sound, MotorState state) {
            super(group, sound);
            // como no IE, a posição vem antes do estado: o golpe e o resto ainda não sabem que são golpe e resto
            updateCoordinates();
            this.state = state;
        }

        protected void updateCoordinates() {
            this.x = this.group.holder.getX();
            this.y = this.group.holder.getY() + 0.5;
            this.z = this.group.holder.getZ();
        }

        @Override
        public void tick() {
            if (isStopped()) return;
            if (this.group.motor == this.state) updateCoordinates();
            else stop();
        }
    }

    private static final class MotorLooping extends Motor {
        MotorLooping(Group group, SoundEvent sound, MotorState state) {
            super(group, sound, state);
            this.looping = true;
        }
    }

    /** O golpe e o resto do motor: duram um tanto e depois o grupo volta a escolher o laço. */
    private static final class MotorFinite extends Motor {
        private final long lastTick;

        MotorFinite(Group group, SoundEvent sound, MotorState state, int duration) {
            super(group, sound, state);
            this.lastTick = group.holder.level().getGameTime() + duration;
            group.lastTick = this.lastTick;
        }

        @Override
        protected void updateCoordinates() {
            super.updateCoordinates();
            if (this.state != MotorState.ATTACK && this.state != MotorState.FADING) return;
            if (this.lastTick != this.group.lastTick) stop();
            else if (this.group.holder.level().getGameTime() > this.lastTick) this.group.motor = MotorState.TRANSITION;
        }
    }
}
