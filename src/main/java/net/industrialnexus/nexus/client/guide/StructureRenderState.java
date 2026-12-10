package net.industrialnexus.nexus.client.guide;

import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Uma estrutura do livro-guia pronta para desenhar: os blocos ({@code [y][z][x]}, {@code null} para ar), quantas
 * camadas aparecem, os ângulos da vista e a área da tela.
 */
public record StructureRenderState(
        @Nullable BlockState[][][] blocks,
        int layers,
        float yaw,
        float pitch,
        int x0,
        int y0,
        int x1,
        int y1,
        float scale,
        @Nullable ScreenRectangle scissorArea,
        @Nullable ScreenRectangle bounds
) implements PictureInPictureRenderState {
    public StructureRenderState(@Nullable BlockState[][][] blocks, int layers, float yaw, float pitch,
                                int x0, int y0, int x1, int y1, float scale, @Nullable ScreenRectangle scissorArea) {
        this(blocks, layers, yaw, pitch, x0, y0, x1, y1, scale, scissorArea,
                PictureInPictureRenderState.getBounds(x0, y0, x1, y1, scissorArea));
    }
}
