package net.industrialnexus.nexus.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * O estado de desenho da tela, para o livro-guia entregar o desenho das estruturas em 3D. Na 26.4 só os
 * desenhos do próprio jogo (boneco, livro, estandarte) têm método público para isso.
 */
@Mixin(GuiGraphicsExtractor.class)
public interface GuiGraphicsExtractorAccessor {
    @Accessor("guiRenderState")
    GuiRenderState industrialnexus$guiRenderState();
}
