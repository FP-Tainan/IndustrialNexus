package net.industrialnexus.steelworks.client;

import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.industrialnexus.steelworks.client.render.CrateWornLayer;
import net.industrialnexus.steelworks.item.CrateItem;
import net.industrialnexus.steelworks.network.IncognitoSyncPayload;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.EquipmentSlot;
import org.jetbrains.annotations.Nullable;

/**
 * O caixote vestido no desenho ({@code IEBipedLayerRenderer} e {@code onRenderLivingPre} do IE). Agachado com o caixote
 * no peito, o jogador fica sem cabeça e sem braços e com o caixote no tronco; com o disfarce completo, desenha-se só o
 * caixote, encaixado na casa do chão onde ele está, sem sombra.
 */
public final class CrateDisguiseClient {
    /** O que o desenho do jogador precisa saber do caixote, guardado no estado de desenho. */
    public static final RenderStateDataKey<Worn> WORN = RenderStateDataKey.create(() -> "industrialnexus:crate_worn");
    private static final IntSet INCOGNITO = new IntOpenHashSet();
    private static final BlockDisplayContext DISPLAY = BlockDisplayContext.create();
    private static @Nullable BlockModelResolver resolver;

    private CrateDisguiseClient() {}

    public static final class Worn {
        public boolean active;
        public boolean incognito;
        public final BlockModelRenderState block = new BlockModelRenderState();
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(IncognitoSyncPayload.TYPE, (payload, context) -> {
            if (payload.incognito()) INCOGNITO.add(payload.entityId());
            else INCOGNITO.remove(payload.entityId());
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> INCOGNITO.clear());
        LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof AvatarRenderer<?> avatar) {
                resolver = context.getBlockModelResolver();
                helper.register(new CrateWornLayer(avatar));
            }
        });
    }

    public static boolean incognito(int entityId) {
        return INCOGNITO.contains(entityId);
    }

    /** Ao fim da extração do estado do jogador. */
    public static void extract(Avatar entity, AvatarRenderState state) {
        Worn worn = state.getData(WORN);
        if (worn == null) {
            worn = new Worn();
            state.setData(WORN, worn);
        }
        worn.active = resolver != null && entity.isCrouching() && entity.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof CrateItem;
        worn.incognito = worn.active && INCOGNITO.contains(entity.getId());
        if (worn.active) resolver.update(worn.block, ((CrateItem) entity.getItemBySlot(EquipmentSlot.CHEST).getItem()).getBlock().defaultBlockState(), DISPLAY);
        else worn.block.clear();
    }

    public static @Nullable Worn worn(Object state) {
        return state instanceof AvatarRenderState avatar && avatar.getData(WORN) instanceof Worn worn && worn.active ? worn : null;
    }
}
