package net.industrialnexus.storage.craft;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Monta a fila de fabricações de um pedido. Trabalha sobre uma cópia do estoque da rede: o que já existe é usado, o
 * que falta é fabricado antes (se houver padrão), e o que nem existe nem tem padrão faz o pedido ser recusado. Nada
 * sai da rede aqui: o plano só diz quanto do estoque de hoje ele gasta ({@code uses}), e o controlador separa isso.
 */
public final class CraftPlanner {
    /** Um pedido não passa deste número de fabricações. */
    public static final int MAX_STEPS = 4_096;
    private static final int MAX_DEPTH = 32;

    /** A fila, na ordem em que deve ser feita; ou, se o pedido não fecha, o primeiro item que falta. */
    public record Plan(List<CraftPattern> steps, @Nullable ItemVariant missing, Map<ItemVariant, Long> uses) {
        public Plan(List<CraftPattern> steps, @Nullable ItemVariant missing) {
            this(steps, missing, Map.of());
        }

        public boolean ok() {
            return this.missing == null;
        }
    }

    private final Map<ItemVariant, Long> stock;
    /** O que ainda resta do estoque de verdade (sem o que o próprio plano fabrica), e quanto dele o plano gasta. */
    private final Map<ItemVariant, Long> raw;
    private final Map<ItemVariant, Long> uses = new java.util.LinkedHashMap<>();
    private final Map<ItemVariant, CraftPattern> patterns = new HashMap<>();
    private final List<CraftPattern> steps = new ArrayList<>();
    private final Set<ItemVariant> making = new HashSet<>();
    private @Nullable ItemVariant missing;

    private CraftPlanner(Map<ItemVariant, Long> stock, List<CraftPattern> patterns) {
        this.stock = new HashMap<>(stock);
        this.raw = new HashMap<>(stock);
        // o primeiro padrão de cada item vence
        for (CraftPattern pattern : patterns) this.patterns.putIfAbsent(pattern.output().variant(), pattern);
    }

    /** Planeja fabricar pelo menos {@code amount} de {@code variant}, sem contar o que a rede já tem dele. */
    public static Plan plan(Map<ItemVariant, Long> stock, List<CraftPattern> patterns, ItemVariant variant, long amount) {
        CraftPlanner planner = new CraftPlanner(stock, patterns);
        boolean ok = planner.craft(variant, amount, 0);
        return new Plan(ok ? List.copyOf(planner.steps) : List.of(), ok ? null : planner.missing, ok ? Map.copyOf(planner.uses) : Map.of());
    }

    /** Garante {@code amount} do item no estoque de mentira e já o gasta. */
    private boolean take(ItemVariant variant, long amount, int depth) {
        long have = this.stock.getOrDefault(variant, 0L);
        if (have < amount && !craft(variant, amount - have, depth)) return false;
        this.stock.merge(variant, -amount, Long::sum);
        // o que já existia é gasto antes do que o plano fabrica
        long fromRaw = Math.min(this.raw.getOrDefault(variant, 0L), amount);
        if (fromRaw > 0) {
            this.raw.merge(variant, -fromRaw, Long::sum);
            this.uses.merge(variant, fromRaw, Long::sum);
        }
        return true;
    }

    /** Fabrica até o estoque de mentira ganhar pelo menos {@code amount} do item. */
    private boolean craft(ItemVariant variant, long amount, int depth) {
        CraftPattern pattern = this.patterns.get(variant);
        // sem padrão, fundo demais, ou o item entra na própria receita: não dá
        if (pattern == null || depth > MAX_DEPTH || !this.making.add(variant)) {
            if (this.missing == null) this.missing = variant;
            return false;
        }
        long perCraft = Math.max(1, pattern.output().amount());
        long crafts = (amount + perCraft - 1) / perCraft;
        try {
            for (long i = 0; i < crafts; i++) {
                for (CraftPattern.Cell cell : pattern.cells()) {
                    if (!take(cell.variant(), 1, depth + 1)) return false;
                }
                if (this.steps.size() >= MAX_STEPS) {
                    if (this.missing == null) this.missing = variant;
                    return false;
                }
                this.steps.add(pattern);
                this.stock.merge(variant, perCraft, Long::sum);
            }
            return true;
        } finally {
            this.making.remove(variant);
        }
    }
}
