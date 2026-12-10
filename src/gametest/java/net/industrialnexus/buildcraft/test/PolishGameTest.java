package net.industrialnexus.buildcraft.test;

import net.industrialnexus.buildcraft.BuildCraftReborn;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.triggers.Criterion;
import net.minecraft.advancements.triggers.EnterBlockTrigger;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;

/** Sessão 15: conquistas e receitas novas carregam no servidor. */
public class PolishGameTest {
    private static final String[] ADVANCEMENTS = {"root", "wrenched", "gears", "engine", "pipe_dream", "pipe_logic", "logic_transportation",
            "fluid_storage", "laser_power", "precision_crafting", "shaping_the_world", "architect", "guide", "black_gold"};
    private static final String[] RECIPES = {"facade", "architect_table", "pipe_items_stripes", "filtered_buffer", "library"};

    @GameTest(maxTicks = 20)
    public void advancementsAndRecipesLoad(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        for (String id : ADVANCEMENTS) {
            // no Industrial Nexus as conquistas do BuildCraft moram em advancement/buildcraft/
            if (server.getAdvancements().get(BuildCraftReborn.id("buildcraft/" + id)) == null) helper.fail("conquista não carregou: " + id);
        }
        for (String id : RECIPES) {
            if (server.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, BuildCraftReborn.id(id))).isEmpty()) {
                helper.fail("receita não carregou: " + id);
            }
        }
        helper.succeed();
    }

    /**
     * No 26.4 o campo do enter_block virou "blocks"; o antigo "block" é ignorado calado
     * e a conquista passa a valer para qualquer bloco (era dada ao entrar no mundo).
     */
    @GameTest(maxTicks = 20)
    public void stickyDippingOnlyCountsOil(GameTestHelper helper) {
        AdvancementHolder holder = helper.getLevel().getServer().getAdvancements().get(BuildCraftReborn.id("buildcraft/sticky_dipping"));
        if (holder == null) helper.fail("conquista não carregou: sticky_dipping");
        Criterion<?> criterion = holder.value().criteria().get("oil");
        if (criterion == null || !(criterion.triggerInstance() instanceof EnterBlockTrigger.TriggerInstance instance)) {
            helper.fail("o critério do petróleo deveria ser de entrar em bloco");
            return;
        }
        if (instance.block().isEmpty() || instance.block().get().stream().noneMatch(block -> block.is(BuildCraftReborn.id("oil")))) {
            helper.fail("a conquista deveria valer só para o petróleo");
        }
        helper.succeed();
    }
}
