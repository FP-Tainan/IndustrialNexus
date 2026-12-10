package net.industrialnexus.nexus.client;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.core.WritableRegistry;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * Na 26.4 as telas de menu e os renderizadores viraram registros do cliente ({@link BuiltInClientRegistries}),
 * e os registros do Fabric ({@code BlockEntityRendererRegistry}, {@code EntityRendererRegistry}) saíram.
 * Os quatro inicializadores de cliente passam por aqui.
 */
public final class ClientRegistries {
    private ClientRegistries() {}

    @SuppressWarnings("unchecked")
    public static <M extends AbstractContainerMenu, U extends Screen & MenuAccess<M>> void menu(MenuType<? extends M> type,
                                                                                                MenuScreens.ScreenConstructor<M, U> screen) {
        MenuScreens.register((WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>) BuiltInClientRegistries.MENU_SCREEN, type, screen);
    }

    @SuppressWarnings("unchecked")
    public static <T extends BlockEntity, S extends BlockEntityRenderState> void blockEntity(BlockEntityType<? extends T> type,
                                                                                             BlockEntityRendererProvider<T, S> renderer) {
        BlockEntityRenderers.register((WritableRegistry<BlockEntityRendererProvider<?, ?>>) BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, type, renderer);
    }

    public static <T extends Entity> void entity(net.minecraft.world.entity.EntityType<? extends T> type, EntityRendererProvider<T> renderer) {
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, type, renderer);
    }
}
