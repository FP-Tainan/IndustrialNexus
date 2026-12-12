package net.industrialnexus.steelworks.client.render;

import net.minecraft.client.renderer.entity.state.IllagerRenderState;

/** O que o Comando e o Baluarte do IE leem no desenho, além do de todo illager: escudo erguido e mira. */
public class EngineerIllagerRenderState extends IllagerRenderState {
    public boolean blocking;
    public boolean aiming;
}
