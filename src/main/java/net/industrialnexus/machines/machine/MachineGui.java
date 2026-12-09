package net.industrialnexus.machines.machine;

import net.industrialnexus.machines.menu.MachineMenu;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** Botões e textos extras da GUI de uma máquina, além dos slots, tanques e barras. */
public final class MachineGui {
    public record Button(int id, int x, int y, int width, int height, Function<MachineMenu, Component> label) {}

    public record Text(int x, int y, Function<MachineMenu, Component> text, int color) {}

    private final List<Button> buttons = new ArrayList<>();
    private final List<Text> texts = new ArrayList<>();

    public MachineGui button(int id, int x, int y, int width, int height, Function<MachineMenu, Component> label) {
        this.buttons.add(new Button(id, x, y, width, height, label));
        return this;
    }

    public MachineGui text(int x, int y, Function<MachineMenu, Component> text) {
        this.texts.add(new Text(x, y, text, 0x404040));
        return this;
    }

    public List<Button> buttons() {
        return this.buttons;
    }

    public List<Text> texts() {
        return this.texts;
    }
}
