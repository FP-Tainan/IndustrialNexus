package net.industrialnexus.steelworks.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.industrialnexus.energy.content.item.EnergyItems;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.client.render.PowerpackLayer;
import net.industrialnexus.steelworks.client.render.PowerpackRenderer;
import net.industrialnexus.steelworks.client.wire.ClientWires;
import net.industrialnexus.steelworks.item.PowerpackItem;
import net.industrialnexus.steelworks.network.PowerpackAntennaPayload;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.industrialnexus.steelworks.wire.Connection;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.InteractionHand;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A mochila acumuladora nas costas ({@code IEBipedLayerRenderer} e {@code ModelPowerpack} do IE): o que o desenho do
 * jogador precisa saber dela, a ligação em que a antena de cada um está presa ({@code PLAYER_ATTACHED_TO} do cliente) e a
 * dica do peitoral com a mochila presa.
 */
public final class PowerpackClient {
    public static final RenderStateDataKey<Worn> WORN = RenderStateDataKey.create(() -> "industrialnexus:powerpack_worn");
    /** {@code ModelPowerpack.PLAYER_ATTACHED_TO}. */
    private static final Map<UUID, Connection> ATTACHED = new HashMap<>();

    private PowerpackClient() {}

    /** A mochila vista nas costas de um jogador. */
    public static final class Worn {
        public boolean active;
        public PowerpackRenderer.Key key = new PowerpackRenderer.Key(false, false, false);
        public boolean banner;
        public final List<PowerpackRenderer.BannerLayer> bannerLayers = new ArrayList<>();
        /** {@code yBodyRotO}, como no IE (o do tique anterior). */
        public float bodyRotO;
        public Vec3 position = Vec3.ZERO;
        public boolean cableRight, cableLeft;
        public @Nullable Connection wire;
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(PowerpackAntennaPayload.TYPE, (payload, context) -> accept(payload));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ATTACHED.clear());
        LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof AvatarRenderer<?> avatar) helper.register(new PowerpackLayer(avatar));
        });
        ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> attachedTooltip(stack, lines));
    }

    /** {@code MessagePowerpackAntenna.process}: acha a ligação entre as duas pontas, ou esquece a do jogador. */
    private static void accept(PowerpackAntennaPayload payload) {
        if (payload.remove()) {
            ATTACHED.remove(payload.player());
            return;
        }
        for (Connection connection : ClientWires.all()) {
            boolean forward = connection.endA().pos().equals(payload.from()) && connection.endB().pos().equals(payload.to());
            boolean backward = connection.endB().pos().equals(payload.from()) && connection.endA().pos().equals(payload.to());
            if (forward || backward) {
                ATTACHED.put(payload.player(), connection);
                return;
            }
        }
    }

    /** A ligação da antena do jogador, do lado do cliente, para as provas de tela. */
    public static @Nullable Connection attached(UUID player) {
        return ATTACHED.get(player);
    }

    /** Ao fim da extração do estado do jogador (e do Fuzileiro, fatia 8s). */
    public static void extract(LivingEntity entity, EntityRenderState state) {
        Worn worn = state.getData(WORN);
        if (worn == null) {
            worn = new Worn();
            state.setData(WORN, worn);
        }
        ItemStack pack = PowerpackItem.worn(entity);
        worn.active = !pack.isEmpty();
        worn.bannerLayers.clear();
        if (!worn.active) return;
        worn.key = PowerpackRenderer.Key.of(pack);
        ItemStack banner = PowerpackItem.banner(pack);
        worn.banner = !banner.isEmpty();
        if (worn.banner) {
            List<BannerPatternLayers.Layer> layers = banner.getOrDefault(DataComponents.BANNER_PATTERNS, BannerPatternLayers.EMPTY).layers();
            for (int i = 0; i < 17 && i < layers.size(); i++) {
                BannerPatternLayers.Layer layer = layers.get(i);
                Identifier asset = layer.pattern().value().assetId();
                worn.bannerLayers.add(new PowerpackRenderer.BannerLayer(
                        asset.withPath(path -> "textures/entity/shield/" + path + ".png"), net.minecraft.util.CommonColors.TEXTURE_TINT_COLORS.pick(layer.color())));
            }
        }
        worn.bodyRotO = entity.yBodyRotO;
        worn.position = entity.position();
        worn.cableRight = worn.cableLeft = false;
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack held = entity.getItemInHand(hand);
            if (held.isEmpty() || !EnergyItems.isEnergyItem(held)) continue;
            boolean right = hand == InteractionHand.MAIN_HAND == (entity.getMainArm() == HumanoidArm.RIGHT);
            if (right) worn.cableRight = true;
            else worn.cableLeft = true;
        }
        worn.wire = worn.key.antenna() ? ATTACHED.get(entity.getUUID()) : null;
    }

    public static @Nullable Worn worn(Object state) {
        return state instanceof EntityRenderState entity && entity.getData(WORN) instanceof Worn worn && worn.active ? worn : null;
    }

    /**
     * A dica do peitoral com a mochila presa ({@code ClientEventHandler.onItemTooltip}): antes da primeira linha vazia (a
     * dos atributos), a mochila, a carga e o aviso de que a estação de carga não a carrega presa.
     */
    private static void attachedTooltip(ItemStack stack, List<Component> lines) {
        ItemStack pack = stack.get(SWComponents.CONTAINED_POWERPACK.get());
        if (pack == null || !(pack.getItem() instanceof PowerpackItem item) || !PowerpackItem.hasStorage(pack)) return;
        int index = IntStream.range(0, lines.size()).filter(i -> lines.get(i) == CommonComponents.EMPTY).findFirst().orElse(lines.size() - 1);
        long unit = Voltages.energy(1);
        lines.add(index++, CommonComponents.EMPTY);
        lines.add(index++, pack.getHoverName().copy().withStyle(ChatFormatting.GRAY));
        lines.add(index++, Component.literal(EnergyItems.getStored(pack) / unit + "/" + item.energyCapacity(pack) / unit + " Flux")
                .withStyle(ChatFormatting.GRAY));
        lines.add(index, Component.translatable("desc.industrialnexus.info.noChargeOnArmor").withStyle(ChatFormatting.DARK_GRAY));
    }
}
