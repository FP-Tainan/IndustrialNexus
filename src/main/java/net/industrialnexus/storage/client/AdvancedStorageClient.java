package net.industrialnexus.storage.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.industrialnexus.nexus.client.ClientRegistries;
import net.industrialnexus.storage.menu.TerminalContentsPayload;
import net.industrialnexus.storage.menu.TerminalMenu;
import net.industrialnexus.storage.menu.TerminalNoticePayload;
import net.industrialnexus.storage.registry.ASMenus;

/** Registros do lado do cliente do Armazenamento Avançado: a tela do terminal e a lista que o servidor manda. */
public final class AdvancedStorageClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientRegistries.menu(ASMenus.TERMINAL.get(), TerminalScreen<TerminalMenu>::new);
        ClientRegistries.menu(ASMenus.CRAFTING_TERMINAL.get(), CraftingTerminalScreen::new);
        ClientRegistries.menu(ASMenus.PATTERN_ACCESS.get(), PatternAccessScreen::new);
        ClientRegistries.blockEntity(net.industrialnexus.storage.registry.ASBlockEntities.STORAGE_MONITOR.get(), StorageMonitorRenderer::new);
        ClientRegistries.blockEntity(net.industrialnexus.storage.registry.ASBlockEntities.CABLE_FACADES.get(), CableFacadesRenderer::new);
        ClientPlayNetworking.registerGlobalReceiver(net.industrialnexus.storage.menu.PartFacePayload.TYPE, (payload, context) ->
                net.industrialnexus.storage.block.entity.CableFacadesBlockEntity.CLIENT_FACE.put(payload.pos(), net.minecraft.core.Direction.from3DDataValue(payload.face())));
        ClientPlayNetworking.registerGlobalReceiver(TerminalNoticePayload.TYPE, (payload, context) -> {
            if (context.player().containerMenu instanceof TerminalMenu menu && menu.containerId == payload.containerId()) {
                menu.receiveNotice(payload.notice());
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(net.industrialnexus.storage.menu.TerminalQueuePayload.TYPE, (payload, context) -> {
            if (context.player().containerMenu instanceof TerminalMenu menu && menu.containerId == payload.containerId()) {
                menu.receiveQueue(payload.queue());
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(TerminalContentsPayload.TYPE, (payload, context) -> {
            if (context.player().containerMenu instanceof TerminalMenu menu && menu.containerId == payload.containerId()) {
                menu.receive(payload);
            }
        });
    }
}
