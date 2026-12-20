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

    /** Um retângulo de enfeite (setas, molduras), desenhado por baixo das casas. */
    public record Rect(int x, int y, int width, int height, int color) {}

    /** Um fundo pronto, de uma folha de 256×256: a tela inteira (painel, molduras, inventário) vem dele. */
    public record Background(String texture, int width, int height) {}

    /** A barra de trabalho tirada da folha do fundo: onde fica na tela e de onde sai na folha. */
    public record Sprite(int x, int y, int u, int v, int width, int height) {}

    private Background background;
    private Sprite progressSprite;

    /** Usa uma textura como fundo; o inventário do jogador fica onde a folha o desenha (84 acima do pé). */
    public MachineGui background(String texture, int width, int height) {
        this.background = new Background(texture, width, height);
        this.extraHeight = height - 84 - MachineMenu.INVENTORY_Y;
        this.bars = false;
        return this;
    }

    public Background background() {
        return this.background;
    }

    public MachineGui progressSprite(int x, int y, int u, int v, int width, int height) {
        this.progressSprite = new Sprite(x, y, u, v, width, height);
        return this;
    }

    public Sprite progressSprite() {
        return this.progressSprite;
    }

    private final List<Rect> rects = new ArrayList<>();
    private boolean bars = true;
    private int extraHeight;
    private Rect progress;

    /** Sem as barras de energia e de trabalho da esquerda. */
    public MachineGui noBars() {
        this.bars = false;
        return this;
    }

    public boolean bars() {
        return this.bars;
    }

    /** A tela fica mais alta, e o inventário do jogador desce o mesmo tanto. */
    public MachineGui taller(int extra) {
        this.extraHeight = extra;
        return this;
    }

    public int extraHeight() {
        return this.extraHeight;
    }

    public MachineGui rect(int x, int y, int width, int height, int color) {
        this.rects.add(new Rect(x, y, width, height, color));
        return this;
    }

    public List<Rect> rects() {
        return this.rects;
    }

    /** Uma barra de trabalho em pé, num lugar escolhido. */
    public MachineGui progress(int x, int y, int width, int height) {
        this.progress = new Rect(x, y, width, height, 0);
        return this;
    }

    public Rect progress() {
        return this.progress;
    }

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
