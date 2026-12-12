package net.industrialnexus.steelworks.test.client;

import java.util.List;
import net.industrialnexus.steelworks.wire.WireType;
import net.industrialnexus.steelworks.wire.WireConnectable;
import net.industrialnexus.steelworks.block.TransformerBlock;
import net.industrialnexus.steelworks.wire.WireNetwork;
import net.industrialnexus.steelworks.wire.ConnectorKind;
import net.industrialnexus.steelworks.wire.ConnectionPoint;
import net.industrialnexus.steelworks.wire.Connection;
import net.industrialnexus.steelworks.block.entity.ConnectorBlockEntity;
import net.industrialnexus.steelworks.block.BreakerBlock;
import net.industrialnexus.steelworks.block.CapacitorBlock;
import net.industrialnexus.steelworks.block.DynamoBlock;
import net.industrialnexus.steelworks.block.WatermillBlock;
import net.industrialnexus.steelworks.block.WindmillBlock;
import net.industrialnexus.steelworks.block.entity.WindmillBlockEntity;
import net.industrialnexus.steelworks.block.FurnaceHeaterBlock;
import net.industrialnexus.steelworks.block.deco.LampBlock;
import net.industrialnexus.steelworks.block.deco.WarningSignBlock;
import net.industrialnexus.steelworks.block.deco.WindowBlock;
import net.industrialnexus.steelworks.block.entity.FurnaceHeaterBlockEntity;
import net.industrialnexus.steelworks.block.ConnectorBlock;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.industrialnexus.steelworks.block.PreheaterBlock;
import net.industrialnexus.steelworks.block.entity.AlloyKilnBlockEntity;
import net.industrialnexus.steelworks.block.entity.ImprovedBlastFurnaceBlockEntity;
import net.industrialnexus.steelworks.block.entity.PreheaterBlockEntity;
import net.industrialnexus.steelworks.multiblock.StoneMultiblock;
import net.industrialnexus.steelworks.block.entity.CokeOvenBlockEntity;
import net.industrialnexus.steelworks.block.entity.CrudeBlastFurnaceBlockEntity;
import net.industrialnexus.steelworks.block.CraftingTableBlock;
import net.industrialnexus.steelworks.block.WorkbenchBlock;
import net.industrialnexus.steelworks.block.entity.CraftingTableBlockEntity;
import net.industrialnexus.steelworks.block.entity.WorkbenchBlockEntity;
import net.industrialnexus.steelworks.item.BlueprintItem;
import net.industrialnexus.steelworks.registry.SWItems;
import net.industrialnexus.steelworks.multiblock.SWMultiblocks;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * A coqueria e o alto-forno bruto montados no céu, acesos, fotografados de frente e de quina, e as duas telas no meio
 * do trabalho. As fotos vão para {@code build/run/clientGameTest/screenshots}.
 *
 * <p>Olhando para o sul, o leste fica à esquerda da foto: o alto-forno (x de 1 a 3) aparece à esquerda, a coqueria
 * (x de -3 a -1) à direita, e o bloco de ouro (x = -5) na ponta direita. As frentes olham para o norte, para a câmara.
 */
public class SteelworksClientTest implements FabricClientGameTest {
    private static final BlockPos OVEN = new BlockPos(-2, 201, 3);
    private static final BlockPos FURNACE = new BlockPos(2, 201, 3);
    /** Canto de baixo, à esquerda de quem olha a frente, do forno de liga (x de 5 a 6, z de 3 a 4). */
    private static final BlockPos KILN = new BlockPos(5, 200, 3);
    /**
     * Mestre do alto-forno aprimorado, mais ao norte, com a frente para o norte: as casas vão de x = -1 a 1 e de
     * z = -15 (frente) a -13; os pré-aquecedores ficam em x = 2 e x = -2, e os baús das saídas em z = -12 e -16.
     */
    private static final BlockPos IMPROVED = new BlockPos(0, 201, -14);
    /**
     * Mestre da prancheta, virada para o sul (para a câmara): a outra metade fica a oeste, em x = -6. A bancada de
     * trabalho fica em x = -3, também virada para o sul.
     */
    private static final BlockPos WORKBENCH = new BlockPos(-5, 200, -6);

    /** A furadeira das fotos com três brocas, o tanque de ar e o ácido nas casas de melhoria. */
    private static ItemStack upgradedDrillForShot(net.minecraft.server.level.ServerLevel level) {
        ItemStack drill = drillForShot();
        var upgrades = SWItems.TOOL_UPGRADES;
        net.industrialnexus.steelworks.item.tool.ToolContents.set(drill, 1,
                new ItemStack(upgrades.get(net.industrialnexus.steelworks.item.ToolUpgradeItem.Kind.DRILL_DAMAGE).get(), 3));
        net.industrialnexus.steelworks.item.tool.ToolContents.set(drill, 2,
                new ItemStack(upgrades.get(net.industrialnexus.steelworks.item.ToolUpgradeItem.Kind.DRILL_WATERPROOF).get()));
        net.industrialnexus.steelworks.item.tool.ToolContents.set(drill, 3,
                new ItemStack(upgrades.get(net.industrialnexus.steelworks.item.ToolUpgradeItem.Kind.DRILL_FORTUNE).get()));
        ((net.industrialnexus.steelworks.item.tool.UpgradeableTool) drill.getItem()).recalculateUpgrades(drill, level);
        return drill;
    }

    /** O revólver das fotos: cinco Casull, a cápsula vazia do último disparo e duas câmaras vazias. */
    private static ItemStack revolverForShot() {
        ItemStack revolver = new ItemStack(SWItems.REVOLVER.get());
        java.util.List<ItemStack> bullets = new java.util.ArrayList<>();
        for (int i = 0; i < 5; i++) bullets.add(new ItemStack(SWItems.BULLET_CASULL.get()));
        bullets.add(ItemStack.EMPTY);
        bullets.add(ItemStack.EMPTY);
        bullets.add(new ItemStack(SWItems.EMPTY_CASING.get()));
        net.industrialnexus.steelworks.item.RevolverItem.setBullets(revolver, bullets, false);
        return revolver;
    }

    /** O revólver com duas melhorias da fatia 8g. */
    private static ItemStack upgradedRevolverForShot(net.minecraft.server.level.ServerLevel level, net.industrialnexus.steelworks.item.ToolUpgradeItem.Kind first,
            net.industrialnexus.steelworks.item.ToolUpgradeItem.Kind second) {
        ItemStack revolver = revolverForShot();
        net.industrialnexus.steelworks.item.tool.ToolContents.set(revolver, 0, new ItemStack(SWItems.TOOL_UPGRADES.get(first).get()));
        net.industrialnexus.steelworks.item.tool.ToolContents.set(revolver, 1, new ItemStack(SWItems.TOOL_UPGRADES.get(second).get()));
        SWItems.REVOLVER.get().recalculateUpgrades(revolver, level);
        return revolver;
    }

    /** O canhão elétrico da fatia 8h, carregado, com as melhorias pedidas. */
    /** O lança-químicos com 1.500 CL de creosoto (com a chama acesa, se pedido) e as melhorias dadas. */
    private static ItemStack chemthrowerForShot(net.minecraft.server.level.ServerLevel level, boolean ignite,
            net.industrialnexus.steelworks.item.ToolUpgradeItem.Kind... upgrades) {
        ItemStack chemthrower = new ItemStack(SWItems.CHEMTHROWER.get());
        for (int i = 0; i < upgrades.length; i++) {
            net.industrialnexus.steelworks.item.tool.ToolContents.set(chemthrower, i, new ItemStack(SWItems.TOOL_UPGRADES.get(upgrades[i]).get()));
        }
        SWItems.CHEMTHROWER.get().recalculateUpgrades(chemthrower, level);
        net.industrialnexus.steelworks.item.ChemthrowerItem.setTank(chemthrower, 0, new net.industrialnexus.machines.machine.storage.BlackHoleContents.StoredFluid(
                net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(net.industrialnexus.ic2.fluid.IC2Fluids.CREOSOTE.fluid()),
                1500 * net.industrialnexus.steelworks.item.MiningDrillItem.MB));
        net.industrialnexus.steelworks.item.ChemthrowerItem.setIgniteEnabled(chemthrower, ignite);
        return chemthrower;
    }

    private static ItemStack railgunForShot(net.minecraft.server.level.ServerLevel level, net.industrialnexus.steelworks.item.ToolUpgradeItem.Kind... upgrades) {
        ItemStack railgun = new ItemStack(SWItems.RAILGUN.get());
        net.industrialnexus.energy.content.item.EnergyItems.setStored(railgun, net.industrialnexus.steelworks.item.RailgunItem.CAPACITY);
        for (int i = 0; i < upgrades.length; i++) {
            net.industrialnexus.steelworks.item.tool.ToolContents.set(railgun, i, new ItemStack(SWItems.TOOL_UPGRADES.get(upgrades[i]).get()));
        }
        SWItems.RAILGUN.get().recalculateUpgrades(railgun, level);
        return railgun;
    }

    /** A munição da fatia 8g, uma de cada, com o frasco de lentidão de arremesso e o sinalizador verde. */
    private static java.util.List<ItemStack> ammoForShot() {
        ItemStack potion = new ItemStack(SWItems.BULLET_POTION.get());
        potion.set(net.minecraft.core.component.DataComponents.POTION_CONTENTS,
                new net.minecraft.world.item.alchemy.PotionContents(net.minecraft.world.item.alchemy.Potions.SLOWNESS));
        potion.set(net.industrialnexus.steelworks.registry.SWComponents.POTION_BULLET_KIND.get(),
                net.industrialnexus.steelworks.item.bullet.PotionBullet.Kind.SPLASH);
        ItemStack flare = new ItemStack(SWItems.BULLET_FLARE.get());
        flare.set(net.minecraft.core.component.DataComponents.DYED_COLOR, new net.minecraft.world.item.component.DyedItemColor(0x2CA30B));
        return java.util.List.of(new ItemStack(SWItems.BULLET_ARMOR_PIERCING.get()), new ItemStack(SWItems.BULLET_BUCKSHOT.get()),
                new ItemStack(SWItems.BULLET_HE.get()), new ItemStack(SWItems.BULLET_SILVER.get()), new ItemStack(SWItems.BULLET_DRAGONS_BREATH.get()),
                potion, flare, new ItemStack(SWItems.BULLET_FIREWORK.get()), new ItemStack(SWItems.BULLET_HOMING.get()),
                new ItemStack(SWItems.BULLET_WOLFPACK.get()), new ItemStack(SWItems.EMPTY_SHELL.get()));
    }

    /** A serra das fotos: lâmina de serra, tanque cheio, aljava com a corta-rocha e o disco, e o lubrificador. */
    private static ItemStack buzzsawForShot(net.minecraft.server.level.ServerLevel level) {
        ItemStack saw = new ItemStack(SWItems.BUZZSAW.get());
        var upgrades = SWItems.TOOL_UPGRADES;
        net.industrialnexus.steelworks.item.tool.ToolContents.set(saw, 0, new ItemStack(SWItems.SAWBLADE.get()));
        net.industrialnexus.steelworks.item.tool.ToolContents.set(saw, 1,
                new ItemStack(upgrades.get(net.industrialnexus.steelworks.item.ToolUpgradeItem.Kind.BUZZSAW_SPAREBLADES).get()));
        net.industrialnexus.steelworks.item.tool.ToolContents.set(saw, 2,
                new ItemStack(upgrades.get(net.industrialnexus.steelworks.item.ToolUpgradeItem.Kind.DRILL_LUBE).get()));
        net.industrialnexus.steelworks.item.tool.ToolContents.set(saw, 3, new ItemStack(SWItems.ROCKCUTTER.get()));
        net.industrialnexus.steelworks.item.tool.ToolContents.set(saw, 4, new ItemStack(SWItems.GRINDINGDISK.get()));
        net.industrialnexus.machines.item.ItemFluidStorage.set(saw,
                net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(BuiltInRegistries.FLUID.getValue(Identifier.parse("industrialnexus:biodiesel"))),
                1300 * net.industrialnexus.steelworks.item.MiningDrillItem.MB);
        ((net.industrialnexus.steelworks.item.tool.UpgradeableTool) saw.getItem()).recalculateUpgrades(saw, level);
        return saw;
    }

    /** A furadeira das fotos: ponta de aço e tanque cheio de biodiesel. */
    /**
     * A mochila das fotos da 8l: um capacitor de baixa tensão com 50.000 Flux, a antena e a indução, e um estandarte
     * vermelho com a diagonal amarela da esquerda e a faixa preta no alto (o detalhe torto mostra o lado certo).
     */
    /** Uma lâmpada fluorescente da cor pedida, para as fotos da 8m. */
    private static ItemStack tubeForShot(float r, float g, float b) {
        ItemStack tube = new ItemStack(SWItems.FLUORESCENT_TUBE.get());
        net.industrialnexus.steelworks.item.FluorescentTubeItem.setColour(tube, new net.industrialnexus.steelworks.item.FluorescentTubeItem.Colour(r, g, b));
        return tube;
    }

    /** As camadas de um estandarte: cada uma «cor:estampa», com as estampas do Nexus. */
    /** A caixa de ferramentas da foto: comida, ferramentas, fiação e lingotes; a terceira casa de comida fica vazia. */
    private static ItemStack toolboxForShot() {
        ItemStack toolbox = new ItemStack(SWItems.TOOLBOX.get());
        Object[][] contents = {{0, "minecraft:bread", 12}, {1, "minecraft:cooked_beef", 8}, {3, "minecraft:iron_pickaxe", 1},
                {4, "industrialnexus:hammer", 1}, {5, "minecraft:spyglass", 1}, {6, "industrialnexus:cutter", 1},
                {10, "industrialnexus:wire_coil_copper", 16}, {11, "industrialnexus:connector_lv", 8}, {12, "industrialnexus:wire_coil_electrum", 4},
                {16, "industrialnexus:ingot_steel", 32}};
        for (Object[] c : contents) {
            net.industrialnexus.steelworks.item.tool.ToolContents.set(toolbox, (Integer) c[0], new ItemStack(
                    net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse((String) c[1])), (Integer) c[2]));
        }
        return toolbox;
    }

    private static net.minecraft.world.level.block.entity.BannerPatternLayers layers(net.minecraft.server.level.ServerLevel level, String[] specs) {
        var patterns = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.BANNER_PATTERN);
        var builder = new net.minecraft.world.level.block.entity.BannerPatternLayers.Builder();
        for (String spec : specs) {
            String[] parts = spec.split(":");
            builder.add(patterns.getOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BANNER_PATTERN,
                    net.industrialnexus.steelworks.Steelworks.id(parts[1]))), net.minecraft.world.item.DyeColor.byName(parts[0], net.minecraft.world.item.DyeColor.WHITE));
        }
        return builder.build();
    }

    /** O protetor de ouvido das fotos da 8m, tingido de vermelho. */
    private static ItemStack redEarmuffs() {
        ItemStack muffs = new ItemStack(SWItems.EARMUFFS.get());
        muffs.set(net.minecraft.core.component.DataComponents.DYED_COLOR, new net.minecraft.world.item.component.DyedItemColor(0xB02E26));
        return muffs;
    }

    private static ItemStack powerpackForShot(net.minecraft.server.level.ServerLevel level) {
        ItemStack pack = new ItemStack(SWItems.POWERPACK.get());
        ItemStack capacitor = new ItemStack(SWBlocks.CAPACITOR_LV.get());
        capacitor.set(net.industrialnexus.energy.content.CEComponents.STORED_ENERGY.get(), net.industrialnexus.machines.energy.Voltages.energy(50_000));
        net.industrialnexus.steelworks.item.tool.ToolContents.set(pack, 0, capacitor);
        var patterns = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.BANNER_PATTERN);
        ItemStack banner = new ItemStack(net.minecraft.world.item.Items.BANNER.pick(net.minecraft.world.item.DyeColor.RED));
        banner.set(net.minecraft.core.component.DataComponents.BANNER_PATTERNS, new net.minecraft.world.level.block.entity.BannerPatternLayers.Builder()
                .add(patterns.getOrThrow(net.minecraft.world.level.block.entity.BannerPatterns.DIAGONAL_LEFT), net.minecraft.world.item.DyeColor.YELLOW)
                .add(patterns.getOrThrow(net.minecraft.world.level.block.entity.BannerPatterns.STRIPE_TOP), net.minecraft.world.item.DyeColor.BLACK)
                .build());
        net.industrialnexus.steelworks.item.tool.ToolContents.set(pack, 1, banner);
        net.industrialnexus.steelworks.item.tool.ToolContents.set(pack, 2,
                new ItemStack(SWItems.TOOL_UPGRADES.get(net.industrialnexus.steelworks.item.ToolUpgradeItem.Kind.POWERPACK_ANTENNA).get()));
        net.industrialnexus.steelworks.item.tool.ToolContents.set(pack, 3,
                new ItemStack(SWItems.TOOL_UPGRADES.get(net.industrialnexus.steelworks.item.ToolUpgradeItem.Kind.POWERPACK_INDUCTION).get()));
        SWItems.POWERPACK.get().recalculateUpgrades(pack, level);
        return pack;
    }

    private static ItemStack drillForShot() {
        ItemStack drill = new ItemStack(SWItems.MINING_DRILL.get());
        net.industrialnexus.steelworks.item.MiningDrillItem.setHead(drill, new ItemStack(SWItems.DRILLHEAD_STEEL.get()));
        net.industrialnexus.machines.item.ItemFluidStorage.set(drill,
                net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(BuiltInRegistries.FLUID.getValue(Identifier.parse("industrialnexus:biodiesel"))),
                net.industrialnexus.steelworks.item.MiningDrillItem.CAPACITY * net.industrialnexus.steelworks.item.MiningDrillItem.MB);
        net.industrialnexus.steelworks.item.MiningDrillItem.refreshAttributes(drill);
        return drill;
    }
    private static final BlockPos CRAFTING_TABLE = new BlockPos(-3, 200, -6);

    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
            singleplayer.getConnection().waitForChunksRender();
            singleplayer.getServer().runCommand("time set noon");
            context.runOnClient(minecraft -> {
                minecraft.getLanguageManager().setSelected("pt_br");
                minecraft.getLanguageManager().onResourceManagerReload(minecraft.getResourceManager());
            });
            // primeiro o chão e as caixas, depois o jogador, em criativo e voando: sem isso ele cai antes de haver
            // chão, a queda acumula e mata na foto seguinte
            singleplayer.getServer().runOnServer(SteelworksClientTest::build);
            singleplayer.getServer().runCommand("gamemode creative @a");
            singleplayer.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
            });
            singleplayer.getServer().runCommand("tp @a 0.5 201 -5.5 0 8");
            context.runOnClient(minecraft -> { if (!minecraft.gui.hud.isHidden()) minecraft.gui.hud.toggle(); });
            context.waitTicks(20);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_frente");

            singleplayer.getServer().runCommand("tp @a 7.5 205 -3.5 49 30");
            context.waitTicks(10);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_quina");

            singleplayer.getServer().runCommand("tp @a -6.5 204 9.5 225 25");
            context.waitTicks(10);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_costas");

            // o aprimorado aceso: fumaça no funil e as hélices girando
            singleplayer.getServer().runOnServer(SteelworksClientTest::refillHeaters);
            singleplayer.getServer().runCommand("tp @a 0.5 202 -21.5 0 12");
            context.waitTicks(15);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_aprimorado_frente");

            singleplayer.getServer().runCommand("tp @a 5.5 204 -19.5 45 25");
            context.waitTicks(10);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_aprimorado_quina");

            singleplayer.getServer().runCommand("tp @a -4.5 204 -8.5 220 25");
            context.waitTicks(10);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_aprimorado_costas");

            // de perto, a hélice do pré-aquecedor do leste (x = 2), virada para fora
            singleplayer.getServer().runCommand("tp @a 4.5 200 -13.5 90 40");
            context.waitTicks(10);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_preaquecedor_helice");

            context.runOnClient(minecraft -> { if (minecraft.gui.hud.isHidden()) minecraft.gui.hud.toggle(); });
            singleplayer.getServer().runCommand("tp @a 0.5 201 -18.5 0 10");
            context.waitTicks(5);
            singleplayer.getServer().runOnServer(server -> {
                refillHeaters(server);
                server.getPlayerList().getPlayers().getFirst().getInventory().setItem(1, new ItemStack(SWBlocks.BLAST_FURNACE_PREHEATER.get()));
                server.getPlayerList().getPlayers().getFirst().openMenu((ImprovedBlastFurnaceBlockEntity) server.overworld().getBlockEntity(IMPROVED));
            });
            context.waitTicks(5);
            context.takeScreenshot("steelworks_tela_aprimorado");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            context.waitTicks(3);

            // a tela fecha sozinha a mais de 8 blocos do forno (stillValid): chega perto antes de abrir
            singleplayer.getServer().runCommand("tp @a 0.5 201 -1.5 0 10");
            context.waitTicks(5);
            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .openMenu((CokeOvenBlockEntity) server.overworld().getBlockEntity(OVEN)));
            context.waitTicks(5);
            context.takeScreenshot("steelworks_tela_coqueria");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            context.waitTicks(3);

            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .openMenu((CrudeBlastFurnaceBlockEntity) server.overworld().getBlockEntity(FURNACE)));
            context.waitTicks(5);
            context.takeScreenshot("steelworks_tela_alto_forno");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            context.waitTicks(3);

            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .openMenu(kiln(server.overworld())));
            context.waitTicks(5);
            context.takeScreenshot("steelworks_tela_forno_liga");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            context.waitTicks(3);

            // fatia 4b: a prancheta com a planta e as entradas na mesa, e a bancada ao lado
            context.runOnClient(minecraft -> { if (!minecraft.gui.hud.isHidden()) minecraft.gui.hud.toggle(); });
            singleplayer.getServer().runCommand("tp @a -4.0 201.5 -9.0 0 32");
            context.waitTicks(10);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_prancheta");
            singleplayer.getServer().runCommand("tp @a -7.5 201.5 -3.5 225 35");
            context.waitTicks(10);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_prancheta_costas");
            // o desenho da planta: no IE as linhas têm 0,004 bloco de espessura e somem de longe; de cima do papel
            // (que fica na metade de fora, perto da borda sul), com campo de visão de 30°
            context.runOnClient(minecraft -> minecraft.options.fov().set(30));
            singleplayer.getServer().runCommand("tp @a -5.73 201.08 -5.4 0 90");
            context.waitTicks(10);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_prancheta_desenho");
            context.runOnClient(minecraft -> minecraft.options.fov().set(70));
            context.runOnClient(minecraft -> { if (minecraft.gui.hud.isHidden()) minecraft.gui.hud.toggle(); });

            singleplayer.getServer().runCommand("tp @a -4.0 201.5 -9.0 0 32");
            context.waitTicks(3);
            singleplayer.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                player.getInventory().setItem(0, new ItemStack(SWBlocks.ENGINEERS_WORKBENCH.get()));
                player.getInventory().setItem(1, new ItemStack(SWBlocks.ENGINEERS_CRAFTING_TABLE.get()));
                player.getInventory().setItem(2, BlueprintItem.typed(SWItems.BLUEPRINT.get(), "components"));
                player.openMenu((WorkbenchBlockEntity) server.overworld().getBlockEntity(WORKBENCH));
            });
            context.waitTicks(5);
            // ao abrir, o cursor fica no meio da janela, longe das saídas: as saídas sem balão
            context.takeScreenshot("steelworks_tela_prancheta_saidas");
            // tela de 176×168 no meio de 427×240 (escala 2): canto em (125, 36); a placa de circuito, primeira
            // saída, tem o meio em (126, 29) dentro da tela
            context.getInput().setCursorPos(2 * (125 + 126), 2 * (36 + 29));
            context.waitTicks(3);
            context.takeScreenshot("steelworks_tela_prancheta");
            context.getInput().setCursorPos(0, 0);
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            context.waitTicks(3);

            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .openMenu((CraftingTableBlockEntity) server.overworld().getBlockEntity(CRAFTING_TABLE)));
            context.waitTicks(5);
            context.takeScreenshot("steelworks_tela_bancada");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            context.waitTicks(3);

            // fatia 5a: os fios entre os pilares (BT, MT, AT com relé, estruturais), e os itens na barra
            singleplayer.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                int slot = 0;
                for (ConnectorKind kind : List.of(ConnectorKind.LV, ConnectorKind.LV_RELAY, ConnectorKind.MV, ConnectorKind.HV,
                        ConnectorKind.HV_RELAY, ConnectorKind.STRUCTURAL)) {
                    player.getInventory().setItem(slot++, new ItemStack(SWBlocks.CONNECTORS.get(kind).get()));
                }
                for (WireType type : List.of(WireType.COPPER, WireType.ELECTRUM_INSULATED, WireType.ROPE)) {
                    player.getInventory().setItem(slot++, new ItemStack(SWItems.WIRE_COILS.get(type).get()));
                }
            });
            singleplayer.getServer().runCommand("tp @a -1.0 203.5 9.0 0 12");
            context.waitTicks(10);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_fios");
            context.runOnClient(minecraft -> { if (!minecraft.gui.hud.isHidden()) minecraft.gui.hud.toggle(); });
            singleplayer.getServer().runCommand("tp @a 5.5 204.5 11.5 40 22");
            context.waitTicks(10);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_fios_conectores");
            singleplayer.getServer().runCommand("tp @a -1.0 207.5 12.0 0 40");
            context.waitTicks(10);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_fios_de_cima");
            // os estruturais do lado sul, e o fio de cobre de perto (é fino: 1/32 de bloco)
            singleplayer.getServer().runCommand("tp @a -1.0 204.0 23.5 180 12");
            context.waitTicks(10);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_fios_estruturais");
            singleplayer.getServer().runCommand("tp @a 1.0 202.9 12.4 20 12");
            context.waitTicks(10);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_fios_perto");
            // fatia 5b: BT → transformador de MT → MT → transformador de AT → AT, vistos do sul
            singleplayer.getServer().runCommand("tp @a -0.5 204.0 35.5 180 14");
            context.waitTicks(10);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_transformadores");
            singleplayer.getServer().runCommand("tp @a 1.5 203.5 31.0 200 20");
            context.waitTicks(10);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_transformadores_perto");
            // disjuntores na parede (desligado, ligado, de redstone) e um no chão, vistos do sul
            singleplayer.getServer().runCommand("tp @a 0.5 202.2 47.5 180 10");
            context.waitTicks(10);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_disjuntores");
            singleplayer.getServer().runCommand("tp @a -2.0 201.8 43.6 180 14");
            context.waitTicks(10);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_disjuntores_perto");
            singleplayer.getServer().runCommand("tp @a 3.5 201.7 43.9 180 8");
            context.waitTicks(10);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_disjuntor_redstone");
            singleplayer.getServer().runCommand("tp @a 1.5 200.6 46.3 180 40");
            context.waitTicks(10);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_disjuntor_chao");
            // fatia 6a: capacitores de BT, MT e AT com faces configuradas de jeitos diferentes; 7bg: o criativo a leste
            singleplayer.getServer().runCommand("tp @a -2.0 201.2 49.4 180 26");
            context.waitTicks(10);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_capacitores");
            // fatia 6b: o moinho de vento com oito velas e a roda d'água no canal, vistos do sul, girando
            singleplayer.getServer().runCommand("tp @a -1.0 205.0 80.0 180 4");
            context.waitTicks(60);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_moinho_e_roda");
            singleplayer.getServer().runCommand("tp @a 9.5 203.5 67.5 150 18");
            context.waitTicks(10);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_roda_dagua");
            singleplayer.getServer().runCommand("tp @a 3.0 207.0 70.0 138 0");
            context.waitTicks(10);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_moinho_perto");
            // fatia 6c: o termoelétrico entre magma e gelo azul, e o aquecedor ligado entre duas fornalhas acesas
            singleplayer.getServer().runCommand("tp @a 13.5 202.0 78.5 145 22");
            context.waitTicks(10);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_calor");
            // fatia 4b: a decoração de metal, vista do sul
            singleplayer.getServer().runCommand("tp @a -7.0 203.5 86.5 180 18");
            context.waitTicks(10);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_decoracao");
            singleplayer.getServer().runCommand("tp @a -9.5 201.6 77.5 200 10");
            context.waitTicks(10);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_decoracao_placas");
            // fatia 7a: o britador trabalhando, de frente pela quina e de cima por trás (funis e tambores)
            singleplayer.getServer().runCommand("tp @a 7.5 203.5 99.5 140 20");
            context.waitTicks(10);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_britador");
            singleplayer.getServer().runCommand("tp @a 2.5 206.5 89.0 0 55");
            context.waitTicks(10);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_britador_tambores");
            // fatia 7b: o tanque de chapa com água pela metade e o silo com pedregulho, de frente; depois as etiquetas de perto
            singleplayer.getServer().runCommand("tp @a 10.5 204.5 104.5 180 16");
            context.waitTicks(10);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_tanque_silo");
            singleplayer.getServer().runCommand("tp @a 10.5 203.6 98.0 200 8");
            context.waitTicks(10);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_tanque_silo_perto");
            // fatia 7c: as esteiras de cima e do sudeste, com itens andando; depois a rampa e o painel de perto
            singleplayer.getServer().runOnServer(SteelworksClientTest::loadConveyors);
            singleplayer.getServer().runCommand("tp @a 22.5 204.0 100.5 140 32");
            context.waitTicks(4);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_esteiras");
            singleplayer.getServer().runCommand("tp @a 19.0 202.2 98.0 160 30");
            context.waitTicks(4);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_esteiras_perto");
            // fatia 7d: a prensa com o pistão embaixo, golpeando o lingote; depois, de perto, o lingote andando
            singleplayer.getServer().runOnServer(SteelworksClientTest::feedPress);
            singleplayer.getServer().runCommand("tp @a 16.5 202.6 104.5 180 14");
            context.waitTicks(27);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_prensa");
            context.waitTicks(40);
            singleplayer.getServer().runOnServer(SteelworksClientTest::feedPress);
            singleplayer.getServer().runCommand("tp @a 18.2 202.4 101.8 145 28");
            context.waitTicks(10);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_prensa_perto");
            // fatia 7e: a serraria com uma tora já descascada na lâmina e outra entrando
            singleplayer.getServer().runOnServer(server -> feedSawmill(server, Items.OAK_LOG));
            // outra madeira só entra quando a última andou metade do caminho
            context.waitTicks(42);
            singleplayer.getServer().runOnServer(server -> feedSawmill(server, Items.BIRCH_LOG));
            singleplayer.getServer().runCommand("tp @a 17.5 203.2 115.5 180 28");
            context.waitTicks(6);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_serraria");
            singleplayer.getServer().runCommand("tp @a 20.6 202.6 111.2 140 40");
            context.waitTicks(6);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_serraria_perto");
            // fatia 7f: o para-raios com a torre, no instante do raio
            singleplayer.getServer().runCommand("tp @a 10.5 203.0 117.5 180 8");
            context.waitTicks(4);
            singleplayer.getConnection().waitForChunksRender();
            singleplayer.getServer().runOnServer(SteelworksClientTest::strikeRod);
            context.waitTicks(2);
            context.takeScreenshot("steelworks_para_raios");
            // fatia 7h: barris e canos
            singleplayer.getServer().runCommand("tp @a 18.5 203.2 128.5 180 22");
            context.waitTicks(4);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_barris_canos");
            singleplayer.getServer().runCommand("tp @a 20.2 202.6 125.4 140 28");
            context.waitTicks(4);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_barris_canos_perto");
            // fatia 7i: a espremedora trabalhando, de frente e de perto pelo lado da saída, e a tela dela
            singleplayer.getServer().runCommand("tp @a 25.5 203.4 128.5 180 20");
            for (int i = 0; i < 3; i++) {
                singleplayer.getServer().runOnServer(SteelworksClientTest::chargeSqueezer);
                context.waitTicks(7);
            }
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_espremedora");
            singleplayer.getServer().runCommand("tp @a 29.6 202.9 125.8 132 26");
            singleplayer.getServer().runOnServer(SteelworksClientTest::chargeSqueezer);
            context.waitTicks(11);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_espremedora_perto");
            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .openMenu((net.industrialnexus.steelworks.block.entity.SqueezerBlockEntity) server.overworld().getBlockEntity(SQUEEZER)));
            context.waitTicks(5);
            context.takeScreenshot("steelworks_tela_espremedora");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            context.waitTicks(3);
            // fatia 7j: o fermentador de etanol de frente e de lado, e a tela dele
            singleplayer.getServer().runCommand("tp @a 31.5 203.4 128.5 180 20");
            singleplayer.getServer().runOnServer(SteelworksClientTest::chargeFermenter);
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_fermentador");
            singleplayer.getServer().runCommand("tp @a 35.6 202.9 125.8 132 26");
            singleplayer.getServer().runOnServer(SteelworksClientTest::chargeFermenter);
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_fermentador_perto");
            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .openMenu((net.industrialnexus.steelworks.block.entity.FermenterBlockEntity) server.overworld().getBlockEntity(FERMENTER)));
            context.waitTicks(5);
            context.takeScreenshot("steelworks_tela_fermentador");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            context.waitTicks(3);
            // fatia 7k: a refinaria de frente e de lado, e a tela dela
            singleplayer.getServer().runCommand("tp @a 38.5 204.2 130.5 180 22");
            singleplayer.getServer().runOnServer(SteelworksClientTest::chargeRefinery);
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_refinaria");
            singleplayer.getServer().runCommand("tp @a 43.6 203.6 127.4 135 24");
            singleplayer.getServer().runOnServer(SteelworksClientTest::chargeRefinery);
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_refinaria_perto");
            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .openMenu((net.industrialnexus.steelworks.block.entity.RefineryBlockEntity) server.overworld().getBlockEntity(REFINERY)));
            context.waitTicks(5);
            context.takeScreenshot("steelworks_tela_refinaria");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            context.waitTicks(3);
            // fatia 7l: o gerador a diesel trabalhando (alguém puxa a energia a cada tique), do lado dos geradores e do radiador
            singleplayer.getServer().runCommand("tp @a 49.5 204.5 128.5 145 25");
            for (int i = 0; i < 30; i++) {
                singleplayer.getServer().runOnServer(SteelworksClientTest::drawDiesel);
                context.waitTicks(1);
            }
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_gerador_diesel");
            singleplayer.getServer().runCommand("tp @a 47.5 203.8 114.5 35 22");
            for (int i = 0; i < 20; i++) {
                singleplayer.getServer().runOnServer(SteelworksClientTest::drawDiesel);
                context.waitTicks(1);
            }
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_gerador_diesel_radiador");
            // fatia 7m: o misturador trabalhando, com concreto líquido embaixo e água em cima na cuba; a cuba de perto; a tela
            singleplayer.getServer().runCommand("tp @a 57.5 203.5 126.5 156 31");
            singleplayer.getServer().runOnServer(SteelworksClientTest::pourConcrete);
            for (int i = 0; i < 20; i++) {
                singleplayer.getServer().runOnServer(SteelworksClientTest::chargeMixer);
                context.waitTicks(1);
            }
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_misturador");
            singleplayer.getServer().runCommand("tp @a 56.8 203.2 123.2 141 50");
            for (int i = 0; i < 10; i++) {
                singleplayer.getServer().runOnServer(SteelworksClientTest::chargeMixer);
                context.waitTicks(1);
            }
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_misturador_cuba");
            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .openMenu((net.industrialnexus.steelworks.block.entity.MixerBlockEntity) server.overworld().getBlockEntity(MIXER)));
            context.waitTicks(5);
            context.takeScreenshot("steelworks_tela_misturador");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            context.waitTicks(3);
            // fatia 8w: o tanque do misturador com três poções (rapidez, força de arremesso e cura persistente), cada
            // uma com a cor dela
            singleplayer.getServer().runOnServer(SteelworksClientTest::fillMixerWithPotions);
            context.waitTicks(10);
            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .openMenu((net.industrialnexus.steelworks.block.entity.MixerBlockEntity) server.overworld().getBlockEntity(MIXER)));
            context.waitTicks(5);
            context.takeScreenshot("steelworks_tela_misturador_pocoes");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            context.waitTicks(3);
            // fatia 7n: a bomba de pressão bebendo da poça e mandando pelo cano até a saída, que enche o tanquinho; a
            // bomba de perto, com as faces de entrada e saída
            singleplayer.getServer().runCommand("tp @a 64.5 202 128 180 30");
            for (int i = 0; i < 40; i++) {
                singleplayer.getServer().runOnServer(SteelworksClientTest::chargePump);
                context.waitTicks(1);
            }
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_bomba_de_pressao");
            singleplayer.getServer().runCommand("tp @a 63.8 201.2 125.0 153 32");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_bomba_de_pressao_perto");
            // fatia 7o: a envasadora enchendo baldes e endurecendo pó de concreto na esteira; de perto, o tanque de vidro
            // com a água e o elevador debaixo do bico
            singleplayer.getServer().runCommand("tp @a 78.2 203.0 126.6 152 27");
            for (int i = 0; i < 50; i++) {
                singleplayer.getServer().runOnServer(SteelworksClientTest::feedBottling);
                context.waitTicks(1);
            }
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_envasadora");
            singleplayer.getServer().runCommand("tp @a 76.4 202.3 124.6 162 33");
            for (int i = 0; i < 12; i++) {
                singleplayer.getServer().runOnServer(SteelworksClientTest::feedBottling);
                context.waitTicks(1);
            }
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_envasadora_perto");
            // fatia 7p: o forno a arco com as doze entradas trabalhando (faíscas e fumaça), logo depois de terminar a
            // primeira leva, com o metal escorrendo no caldeirão; de perto, a bica; e a tela
            singleplayer.getServer().runCommand("tp @a 81.5 205.5 129.5 -144 28");
            for (int i = 0; i < 108; i++) {
                singleplayer.getServer().runOnServer(SteelworksClientTest::chargeArcFurnace);
                context.waitTicks(1);
            }
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_forno_a_arco");
            singleplayer.getServer().runCommand("tp @a 88.5 202.0 127.5 146 36");
            for (int i = 0; i < 6; i++) {
                singleplayer.getServer().runOnServer(SteelworksClientTest::chargeArcFurnace);
                context.waitTicks(1);
            }
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_forno_a_arco_perto");
            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .openMenu((net.industrialnexus.steelworks.block.entity.ArcFurnaceBlockEntity) server.overworld().getBlockEntity(ARC_FURNACE)));
            // carregado até o fim: acima de 32.767 Flux a barra mostra se a leitura sem sinal funciona
            for (int i = 0; i < 5; i++) {
                singleplayer.getServer().runOnServer(SteelworksClientTest::chargeArcFurnace);
                context.waitTicks(1);
            }
            context.takeScreenshot("steelworks_tela_forno_a_arco");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            context.waitTicks(3);
            // fatia 7q: a montadora com a esteira da frente para a câmera e o baú atrás; depois de umas rodadas, a tela
            // com as tábuas e os gravetos guardados nas saídas e a tocha apagada, por falta de carvão
            singleplayer.getServer().runCommand("tp @a 97.5 203.0 127.5 145 30");
            for (int i = 0; i < 100; i++) {
                singleplayer.getServer().runOnServer(SteelworksClientTest::chargeAssembler);
                context.waitTicks(1);
            }
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_montadora");
            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .openMenu((net.industrialnexus.steelworks.block.entity.AssemblerBlockEntity) server.overworld().getBlockEntity(ASSEMBLER)));
            for (int i = 0; i < 5; i++) {
                singleplayer.getServer().runOnServer(SteelworksClientTest::chargeAssembler);
                context.waitTicks(1);
            }
            context.takeScreenshot("steelworks_tela_montadora");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            context.waitTicks(3);
            // fatia 7r: a sonda de testemunho girando no meio da descida, dois testemunhos nos suportes (um com faixas
            // de ferro bandado e galena, outro sem veio) e, na barra, o testemunho, as ferramentas e a sonda; de perto,
            // a mira num testemunho mostra os veios dele
            singleplayer.getServer().runOnServer(SteelworksClientTest::startDrill);
            singleplayer.getServer().runCommand("tp @a 106.5 201.0 127.5 165 22");
            context.waitTicks(55);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_sonda_de_testemunho");
            singleplayer.getServer().runCommand("tp @a 107.5 200.0 124.3 180 32");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_testemunho_na_mira");
            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().getInventory().clearContent());
            // fatia 7s: a escavadeira cavando o veio de ferro bandado, a roda girando com as caçambas cheias subindo da
            // vala; de perto, pelo lado das tomadas, a roda entre os braços
            for (int i = 0; i < 160; i++) {
                singleplayer.getServer().runOnServer(SteelworksClientTest::chargeExcavator);
                context.waitTicks(1);
            }
            singleplayer.getServer().runCommand("tp @a 124.5 206.0 131.5 145 28");
            context.waitTicks(4);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_escavadeira");
            singleplayer.getServer().runCommand("tp @a 121.5 202.5 121.5 90 10");
            for (int i = 0; i < 10; i++) {
                singleplayer.getServer().runOnServer(SteelworksClientTest::chargeExcavator);
                context.waitTicks(1);
            }
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_roda_de_cacambas");
            // fatia 7t: o observador ressonante trabalhando (a folha correndo atrás das janelas) e a tela dele, com a lista
            // das máquinas da cena que ele mantém andando
            for (int i = 0; i < 5; i++) {
                singleplayer.getServer().runOnServer(SteelworksClientTest::chargeObserver);
                context.waitTicks(1);
            }
            singleplayer.getServer().runCommand("tp @a 132.5 202.5 124.5 156 18");
            context.waitTicks(4);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_observador_ressonante");
            // a folha fica atrás, no andar de baixo: vista de perto pelo norte
            singleplayer.getServer().runCommand("tp @a 131.5 200 116.2 30 8");
            context.waitTicks(4);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_observador_ressonante_folha");
            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .openMenu((net.industrialnexus.steelworks.block.entity.ResonanzObserverBlockEntity) server.overworld().getBlockEntity(OBSERVER)));
            context.waitTicks(5);
            context.takeScreenshot("steelworks_tela_observador");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            context.waitTicks(3);
            // fatia 7u: as redomas de cultivo, cada uma com uma planta e um jeito de crescer, a portinhola para a câmara
            singleplayer.getServer().runOnServer(SteelworksClientTest::chargeCloches);
            context.waitTicks(3);
            singleplayer.getServer().runOnServer(SteelworksClientTest::growCloches);
            singleplayer.getServer().runCommand("tp @a 144.5 203 128.5 180 14");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_redomas");
            singleplayer.getServer().runCommand("tp @a 140 202.2 124.2 180 6");
            context.waitTicks(4);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_redomas_perto");
            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .openMenu((net.industrialnexus.steelworks.block.entity.GardenClocheBlockEntity) server.overworld().getBlockEntity(CLOCHES[0])));
            context.waitTicks(5);
            context.takeScreenshot("steelworks_tela_redoma");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            context.waitTicks(3);
            // fatia 7v: fios de redstone em canais diferentes, a sonda num baú, as lâmpadas e as telas da chave de fenda
            singleplayer.getServer().runCommand("tp @a 163.5 204 132.5 180 28");
            context.waitTicks(20);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_fios_redstone");
            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().getInventory()
                    .setSelectedItem(new net.minecraft.world.item.ItemStack(SWItems.SCREWDRIVER.get())));
            singleplayer.getServer().runCommand("tp @a 162.5 201.6 125.5 180 55");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_fios_redstone_perto");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(new net.industrialnexus.steelworks.client.screen.RedstoneConnectorScreen(
                    (net.industrialnexus.steelworks.block.entity.RedstoneConnectorBlockEntity) minecraft.level.getBlockEntity(RS_RED),
                    net.minecraft.network.chat.Component.empty())));
            context.waitTicks(3);
            context.takeScreenshot("steelworks_tela_conector_redstone");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(new net.industrialnexus.steelworks.client.screen.RedstoneProbeScreen(
                    (net.industrialnexus.steelworks.block.entity.RedstoneProbeBlockEntity) minecraft.level.getBlockEntity(RS_PROBE),
                    net.minecraft.network.chat.Component.empty())));
            context.waitTicks(3);
            context.takeScreenshot("steelworks_tela_sonda");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            // fatia 7w: a célula de estado guardando o verde-limão e os temporizadores, de longe, de perto e as telas
            singleplayer.getServer().runCommand("tp @a 177.5 204 132.5 180 30");
            context.waitTicks(20);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_logica_redstone");
            singleplayer.getServer().runCommand("tp @a 176.5 201.7 128 180 50");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_logica_redstone_perto");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(new net.industrialnexus.steelworks.client.screen.RedstoneStateCellScreen(
                    (net.industrialnexus.steelworks.block.entity.RedstoneStateCellBlockEntity) minecraft.level.getBlockEntity(RL_CELL),
                    net.minecraft.network.chat.Component.empty())));
            context.waitTicks(3);
            context.takeScreenshot("steelworks_tela_celula_de_estado");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(new net.industrialnexus.steelworks.client.screen.RedstoneTimerScreen(
                    (net.industrialnexus.steelworks.block.entity.RedstoneTimerBlockEntity) minecraft.level.getBlockEntity(RL_TIMER),
                    net.minecraft.network.chat.Component.empty())));
            context.waitTicks(3);
            context.takeScreenshot("steelworks_tela_temporizador");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            // fatia 7x: o quadro de interruptores, a mira no borne da esquerda e a tela com os dois cabos
            // o giro do tp não pegou de primeira nesta foto: o tp vai duas vezes
            singleplayer.getServer().runCommand("tp @a 178.3125 200.88 119.5 180 49.7");
            context.waitTicks(5);
            singleplayer.getServer().runCommand("tp @a 178.3125 200.88 119.5 180 49.7");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_quadro_mira");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(new net.industrialnexus.steelworks.client.screen.RedstoneSwitchboardScreen(
                    (net.industrialnexus.steelworks.block.entity.RedstoneSwitchboardBlockEntity) minecraft.level.getBlockEntity(RL_BOARD),
                    net.minecraft.network.chat.Component.empty())));
            context.waitTicks(3);
            context.takeScreenshot("steelworks_tela_quadro");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().getInventory()
                    .setSelectedItem(net.minecraft.world.item.ItemStack.EMPTY));
            context.waitTicks(3);
            // fatia 7y: a unidade lógica e a bancada de longe, de perto, e as duas telas
            singleplayer.getServer().runCommand("tp @a 190.5 204 133.5 180 30");
            context.waitTicks(20);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_circuitos_logicos");
            singleplayer.getServer().runCommand("tp @a 190.5 201.4 124.2 180 38");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_unidade_logica_perto");
            // a tela fecha sozinha a mais de 8 blocos: abre daqui, perto da unidade
            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .openMenu((net.industrialnexus.steelworks.block.entity.LogicUnitBlockEntity) server.overworld().getBlockEntity(LU_UNIT)));
            context.waitTicks(5);
            context.takeScreenshot("steelworks_tela_unidade_logica");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            context.waitTicks(3);
            singleplayer.getServer().runCommand("tp @a 189.5 201.2 130.2 180 34");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_bancada_de_circuitos");
            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .openMenu((net.industrialnexus.steelworks.block.entity.CircuitTableBlockEntity) server.overworld().getBlockEntity(LU_TABLE)));
            context.waitTicks(5);
            // tela de 234×182 no meio de 427×240 (escala 2): canto em (96, 29). O OU é a terceira linha da lista (58, 16)
            context.getInput().setCursorPos(2 * (96 + 70), 2 * (29 + 16 + 2 * 9 + 4));
            context.getInput().pressMouse(0);
            context.waitTicks(2);
            // as duas entradas ficam em (111, 18) e (131, 18): a primeira vira vermelho (V roda verde-limão, verde, vermelho), a segunda R3
            context.getInput().setCursorPos(2 * (96 + 111 + 9), 2 * (29 + 18 + 9));
            typeOnScreen(context, "vvv");
            context.getInput().setCursorPos(2 * (96 + 131 + 9), 2 * (29 + 18 + 9));
            typeOnScreen(context, "3");
            // a saída, em (121, 56), um clique: laranja
            context.getInput().setCursorPos(2 * (96 + 121 + 9), 2 * (29 + 56 + 9));
            context.getInput().pressMouse(0);
            // o nome, no campo em (172, 10)
            context.getInput().setCursorPos(2 * (96 + 190), 2 * (29 + 15));
            context.getInput().pressMouse(0);
            typeOnScreen(context, "Porta");
            context.waitTicks(3);
            // o mouse na saída (194, 56): o balão mostra o circuito pronto
            context.getInput().setCursorPos(2 * (96 + 194 + 8), 2 * (29 + 56 + 8));
            context.waitTicks(3);
            context.takeScreenshot("steelworks_tela_bancada_de_circuitos");
            context.getInput().setCursorPos(0, 0);
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            context.waitTicks(3);
            // fatia 7z: a interface de máquina na prensa, do norte; depois a tela, com a caixa da verificação da 2ª linha aberta
            singleplayer.getServer().runCommand("tp @a 16.5 202.2 94.6 0 30");
            context.waitTicks(10);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_interface_de_maquina");
            context.runOnClient(minecraft -> net.industrialnexus.steelworks.block.MachineInterfaceBlock.configScreen.accept(
                    (net.industrialnexus.steelworks.block.entity.MachineInterfaceBlockEntity) minecraft.level.getBlockEntity(MI_POS)));
            context.waitTicks(5);
            // 186 de altura no meio de 240: topo em 27; a 2ª linha em y + 34, a caixa da verificação em x + 50
            int miLeft = context.computeOnClient(minecraft -> ((net.industrialnexus.steelworks.client.screen.MachineInterfaceScreen) minecraft.gui.screen()).guiLeft());
            context.getInput().setCursorPos(2 * (miLeft + 60), 2 * (27 + 42));
            context.getInput().pressMouse(0);
            context.waitTicks(2);
            // a terceira escolha (Energia Armazenada) sob o mouse, em laranja
            context.getInput().setCursorPos(2 * (miLeft + 60), 2 * (27 + 34 + 8 + 2 * 9 + 4));
            context.waitTicks(3);
            context.takeScreenshot("steelworks_tela_interface_de_maquina");
            context.getInput().setCursorPos(0, 0);
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            context.waitTicks(3);
            // fatia 7aa: as duas torres de rádio de frente, a lâmpada da direita acesa pelo vermelho da esquerda; depois a tela
            singleplayer.getServer().runOnServer(SteelworksClientTest::powerRadioTowers);
            singleplayer.getServer().runCommand("tp @a 212.5 207.0 143.5 180 -2");
            context.waitTicks(20);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_torres_de_radio");
            singleplayer.getServer().runCommand("tp @a 214.5 202.5 131.5 180 18");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_torre_de_radio_perto");
            singleplayer.getServer().runOnServer(server -> {
                var tower = (net.industrialnexus.steelworks.block.entity.RadioTowerBlockEntity) server.overworld()
                        .getBlockEntity(RT_RIGHT.offset(net.industrialnexus.steelworks.block.entity.RadioTowerBlockEntity.MASTER));
                tower.clicked(RT_RIGHT.offset(net.industrialnexus.steelworks.block.entity.RadioTowerBlockEntity.IO));
                server.getPlayerList().getPlayers().getFirst().openMenu(tower);
            });
            context.waitTicks(5);
            // a menos de 8 blocos da tomada clicada; tela de 240×150 no meio de 427×240: canto em (93, 45); o botão laranja em (32, 78)
            context.getInput().setCursorPos(2 * (93 + 32 + 8), 2 * (45 + 78 + 8));
            context.waitTicks(3);
            context.takeScreenshot("steelworks_tela_torre_de_radio");
            // o balão da energia fica no alto e deixa à vista o mapinha com a torre da esquerda
            context.getInput().setCursorPos(2 * (93 + 224), 2 * (45 + 30));
            context.waitTicks(3);
            context.takeScreenshot("steelworks_tela_torre_de_radio_mapa");
            context.getInput().setCursorPos(0, 0);
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            context.waitTicks(3);
            // fatia 7ab: os dois caixotes, a mira no reforçado mostrando o nome, e a tela dele
            singleplayer.getServer().runCommand("tp @a 220.5 200.0 130.5 180 20");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            // as fotos saem sem o HUD; nesta ele fica, para a mira mostrar o nome do caixote
            boolean hudHidden = context.computeOnClient(minecraft -> minecraft.gui.hud.isHidden());
            if (hudHidden) context.runOnClient(minecraft -> minecraft.gui.hud.toggle());
            context.waitTicks(2);
            context.takeScreenshot("steelworks_caixotes");
            if (hudHidden) context.runOnClient(minecraft -> minecraft.gui.hud.toggle());
            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .openMenu((net.industrialnexus.steelworks.block.entity.CrateBlockEntity) server.overworld().getBlockEntity(CRATE_NAMED)));
            context.waitTicks(5);
            context.takeScreenshot("steelworks_tela_caixote");
            // fechar de verdade: com o menu do caixote ainda aberto no servidor, a armadura não chega ao cliente
            context.runOnClient(minecraft -> minecraft.player.closeContainer());
            context.waitTicks(3);
            // fatia 7ac: agachado com o caixote no peito (sem cabeça nem braços, o caixote no tronco); parado assim, o
            // disfarce completa e só se vê o caixote na casa do chão, com o efeito no canto da tela
            // no chão e sem voar: no criativo, o shift voando desce em vez de agachar
            singleplayer.getServer().runCommand("tp @a 220.5 200.0 130.5 0 0");
            singleplayer.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
                player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new net.minecraft.world.item.ItemStack(SWItems.CRATE.get()));
            });
            context.waitTicks(5);
            context.runOnClient(minecraft -> minecraft.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
            context.getInput().holdKey(options -> options.keyShift);
            context.waitTicks(8);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_caixote_vestido");
            context.waitTicks(55);
            boolean hudOff = context.computeOnClient(minecraft -> minecraft.gui.hud.isHidden());
            if (hudOff) context.runOnClient(minecraft -> minecraft.gui.hud.toggle());
            context.waitTicks(2);
            context.takeScreenshot("steelworks_caixote_incognito");
            if (hudOff) context.runOnClient(minecraft -> minecraft.gui.hud.toggle());
            context.getInput().releaseKey(options -> options.keyShift);
            context.runOnClient(minecraft -> minecraft.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.item.ItemStack.EMPTY));
            context.waitTicks(3);
            // fatia 7ad: o patamar de passarelas visto de cima, do sudeste, e as escadas de lado, rente ao chão; voando de
            // novo, como antes do disfarce, para as fotos do alto não caírem
            singleplayer.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
            });
            singleplayer.getServer().runCommand("tp @a 233.5 204.0 134.5 135 25");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_passarelas");
            singleplayer.getServer().runCommand("tp @a 222.5 200.0 132.5 -115 8");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_passarelas_escadas");
            // fatia 7ae: a estante vista do sudeste; a mira no reforçado com nome (o nome aparece embaixo da mira); a tela
            // do andar do meio, com o reforçado e a caixa de shulker vermelha
            singleplayer.getServer().runCommand("tp @a 236.5 202.5 131.5 150 15");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_estante");
            singleplayer.getServer().runCommand("tp @a 232.7 200.9 129.5 180 0");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            boolean shelfHud = context.computeOnClient(minecraft -> minecraft.gui.hud.isHidden());
            if (shelfHud) context.runOnClient(minecraft -> minecraft.gui.hud.toggle());
            context.waitTicks(2);
            context.takeScreenshot("steelworks_estante_mira");
            if (shelfHud) context.runOnClient(minecraft -> minecraft.gui.hud.toggle());
            singleplayer.getServer().runOnServer(server -> {
                if (server.overworld().getBlockEntity(SHELF_ORIGIN) instanceof net.industrialnexus.steelworks.block.entity.ShelfBlockEntity shelf) {
                    shelf.clicked(SHELF_ORIGIN.offset(1, 2, 1));
                    server.getPlayerList().getPlayers().getFirst().openMenu(shelf);
                }
            });
            context.waitTicks(5);
            context.takeScreenshot("steelworks_tela_estante");
            context.runOnClient(minecraft -> minecraft.player.closeContainer());
            context.waitTicks(3);
            // fatia 7af: a parede com os isoladores vista do sul, e de perto pelo norte (o de MT nos tijolos e o de AT nas tábuas)
            singleplayer.getServer().runCommand("tp @a 236.5 203.5 132.5 58 18");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_isoladores");
            singleplayer.getServer().runCommand("tp @a 229.5 201.4 141.8 172 8");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_isoladores_perto");
            // fatia 7ag: os quatro carrinhos no trilho, e a tela do caixote no carrinho
            singleplayer.getServer().runCommand("tp @a 234.5 202.6 151.5 120 24");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_carrinhos");
            // a tela do carrinho fecha a mais de 8 blocos, como a do carrinho com baú
            singleplayer.getServer().runCommand("tp @a 225.5 200 150.5 160 40");
            context.waitTicks(3);
            singleplayer.getServer().runOnServer(server -> {
                var crateCarts = server.overworld().getEntitiesOfClass(net.industrialnexus.steelworks.entity.CrateMinecart.class,
                        new net.minecraft.world.phys.AABB(222, 199, 145, 234, 203, 150), cart -> !cart.reinforced());
                if (crateCarts.isEmpty()) throw new IllegalStateException("o carrinho com caixote sumiu");
                server.getPlayerList().getPlayers().getFirst().openMenu(crateCarts.getFirst());
            });
            context.waitTicks(5);
            context.takeScreenshot("steelworks_tela_carrinho");
            context.runOnClient(minecraft -> minecraft.player.closeContainer());
            context.waitTicks(3);
            // fatia 7ah: as duas mesas giratórias (a da direita girou o degrau para o leste), e as setas de meia volta na
            // face sul da da esquerda, com o martelo na mão
            singleplayer.getServer().runCommand("tp @a 229.0 202.4 158.5 160 28");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_mesa_giratoria");
            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(net.industrialnexus.energy.content.CEItems.HAMMER.get())));
            // o item posto pelo servidor não chega a tempo à mão do cliente; as setas só olham a mão do cliente
            context.runOnClient(minecraft -> minecraft.player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,
                    new ItemStack(net.industrialnexus.energy.content.CEItems.HAMMER.get())));
            singleplayer.getServer().runCommand("tp @a 226.5 200 155.6 180 35");
            context.waitTicks(25);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_mesa_giratoria_setas");
            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY));
            context.runOnClient(minecraft -> minecraft.player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY));
            context.waitTicks(3);
            // fatia 7ai: o roteador com o funil e os baús, e a tela dele com os filtros
            singleplayer.getServer().runCommand("tp @a 233.6 201.6 157.2 146 28");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_roteador");
            singleplayer.getServer().runOnServer(server -> {
                if (!(server.overworld().getBlockEntity(ROUTER) instanceof net.industrialnexus.steelworks.block.entity.SorterBlockEntity sorter)) {
                    throw new IllegalStateException("o roteador sumiu");
                }
                server.getPlayerList().getPlayers().getFirst().openMenu(sorter);
            });
            context.waitTicks(5);
            context.takeScreenshot("steelworks_tela_roteador");
            context.runOnClient(minecraft -> minecraft.player.closeContainer());
            context.waitTicks(3);
            // fatia 7aj: o roteador de fluidos com os caldeirões, e a tela dele com água, lava e creosoto
            singleplayer.getServer().runCommand("tp @a 226.5 201.8 159.6 150 30");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_roteador_fluidos");
            singleplayer.getServer().runOnServer(server -> {
                if (!(server.overworld().getBlockEntity(FLUID_ROUTER) instanceof net.industrialnexus.steelworks.block.entity.FluidSorterBlockEntity sorter)) {
                    throw new IllegalStateException("o roteador de fluidos sumiu");
                }
                server.getPlayerList().getPlayers().getFirst().openMenu(sorter);
            });
            context.waitTicks(5);
            context.takeScreenshot("steelworks_tela_roteador_fluidos");
            context.runOnClient(minecraft -> minecraft.player.closeContainer());
            context.waitTicks(3);
            // fatia 7ak: o loteador entre o funil e o baú, e a tela dele com os filtros, a espera e as cores
            singleplayer.getServer().runCommand("tp @a 228.5 201.9 159.8 180 32");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_loteador");
            singleplayer.getServer().runOnServer(server -> {
                if (!(server.overworld().getBlockEntity(BATCHER) instanceof net.industrialnexus.steelworks.block.entity.ItemBatcherBlockEntity batcher)) {
                    throw new IllegalStateException("o loteador sumiu");
                }
                server.getPlayerList().getPlayers().getFirst().openMenu(batcher);
            });
            context.waitTicks(5);
            context.takeScreenshot("steelworks_tela_loteador");
            context.runOnClient(minecraft -> minecraft.player.closeContainer());
            context.waitTicks(3);
            // fatia 7al: as calhas — a torre com o funil, a de cobre aberta para a esteira, o canto e as coloridas atrás
            singleplayer.getServer().runCommand("tp @a 227.5 203.4 169.5 180 30");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_calhas");
            // de cima: a parede oeste da de cobre aberta para a esteira, e a rampa do canto vermelho para o leste
            singleplayer.getServer().runCommand("tp @a 227.5 204.5 163.5 180 80");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_calhas_de_cima");
            // fatia 7am: a escotilha de itens no baú, de perto
            singleplayer.getServer().runCommand("tp @a 233.2 201.0 168.2 160 22");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_escotilha");
            // fatia 7an: a válvula de cano com a seta para o leste e a alavanca ao sul
            singleplayer.getServer().runCommand("tp @a 227.6 202.3 179.2 141 28");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_valvula");
            // fatia 7ao: as cortinas na parede (branca e vermelha) e a fila tingida presa na viga
            singleplayer.getServer().runCommand("tp @a 225.5 203.0 193.5 180 24");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_cortinas");
            // fatia 7ap: as estações de carga de perto (o vidro, o topo em rampa e a bateria dentro)
            singleplayer.getServer().runCommand("tp @a 229.4 200.6 187.9 168 35");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_estacao_de_carga");
            // fatia 7aq: o eletroímã (a face de cima vira a frente) com os itens juntados diante dele
            singleplayer.getServer().runCommand("tp @a 225.5 201.8 200.5 180 30");
            context.waitTicks(40);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_eletroima");
            // fatia 7ar: as sirenes de perto (as bocas das cornetas e a escora do suporte vêm do renderizador)
            singleplayer.getServer().runCommand("tp @a 223.9 201.5 196.4 150 22");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_sirenes");
            // a tela da chave de fenda, com a caixa do som aberta e a cigarra sob o mouse
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(new net.industrialnexus.steelworks.client.screen.SirenScreen(
                    (net.industrialnexus.steelworks.block.entity.SirenBlockEntity) minecraft.level.getBlockEntity(new BlockPos(222, 200, 194)),
                    net.minecraft.network.chat.Component.empty())));
            context.waitTicks(3);
            int sirenLeft = context.computeOnClient(minecraft -> (minecraft.getWindow().getGuiScaledWidth() - 118) / 2);
            int sirenTop = context.computeOnClient(minecraft -> (minecraft.getWindow().getGuiScaledHeight() - 120) / 2);
            context.getInput().setCursorPos(2 * (sirenLeft + 72), 2 * (sirenTop + 30));
            context.getInput().pressMouse(0);
            context.waitTicks(2);
            context.getInput().setCursorPos(2 * (sirenLeft + 72), 2 * (sirenTop + 22 + 8 + 2 * 9 + 4));
            context.waitTicks(3);
            context.takeScreenshot("steelworks_tela_sirene");
            context.getInput().setCursorPos(0, 0);
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            // fatia 7as: as lanternas acesas pelo gerador, a de pé e a virada
            singleplayer.getServer().runCommand("tp @a 226.6 201.4 212.4 180 12");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_lanternas_eletricas");
            // fatia 7at: o holofote aceso de perto, com a cabeça inclinada e girada
            singleplayer.getServer().runCommand("tp @a 227.2 201.3 213.6 220 25");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_holofote");
            // fatia 7au: a fileira de arame farpado, os postes e o rolo solto
            singleplayer.getServer().runCommand("tp @a 228.5 202.0 222.5 142 28");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_arame_farpado");
            // fatia 7av: a bobina de Tesla de pé dando o raio no porco, e a deitada na parede
            singleplayer.getServer().runCommand("tp @a 232.5 201.0 233.5 124 12"); // fora da caixa de alcance: o jogador também seria alvo
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.waitFor(minecraft -> minecraft.level != null && minecraft.level.getBlockEntity(TESLA) instanceof
                    net.industrialnexus.steelworks.block.entity.TeslaCoilBlockEntity coil && !coil.effects.isEmpty(), 120);
            context.waitTicks(1);
            context.takeScreenshot("steelworks_bobina_de_tesla");
            // fatia 7aw: as verticais e a divisora com itens andando, de sudoeste; depois a cunha e o pedaço de baixo de perto
            singleplayer.getServer().runOnServer(SteelworksClientTest::loadLifts);
            singleplayer.getServer().runCommand("tp @a 237.5 204.0 235.5 222 24");
            context.waitTicks(6);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_esteiras_vertical_divisora");
            singleplayer.getServer().runCommand("tp @a 240.0 202.2 233.5 210 34");
            context.waitTicks(4);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_esteiras_vertical_divisora_perto");
            // fatia 7ax: as extratoras, uma puxando do baú de trás (o braço entra 1 px nele), outra do barril à esquerda
            singleplayer.getServer().runCommand("tp @a 243.0 202.5 237.0 221 23");
            context.waitTicks(30);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_esteira_extratora");
            // fatia 7ay: a decoração de pedra, do sul: a fachada de clínquer, os concretos, as lâminas, escadas e muros
            singleplayer.getServer().runCommand("tp @a 260.5 204.0 240.5 180 22");
            context.waitTicks(6);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_decoracao_de_pedra");
            // fatia 7az: a madeira tratada, do sul: a parede com as duas portas e a janela, alçapões, portão, andaime, serragem
            singleplayer.getServer().runCommand("tp @a 274.5 203.5 240.5 180 20");
            context.waitTicks(6);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_madeira_tratada");
            // fatia 7ba: os suportes de parede, de perto: três pilares com um embaixo e um em cima, um de pé e um no teto
            singleplayer.getServer().runCommand("tp @a 274.5 202.0 230.5 180 15");
            context.waitTicks(6);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_suportes_de_parede");
            // fatia 7bb: os postes, do sul: braços em linha, um virado para baixo, suportes ligados às partes do meio
            singleplayer.getServer().runCommand("tp @a 288.5 203.5 238.5 180 10");
            context.waitTicks(6);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_postes");
            // de lado (sudeste), para os braços ao norte e ao sul aparecerem de perfil
            singleplayer.getServer().runCommand("tp @a 296.5 205.0 238.5 135 15");
            context.waitTicks(6);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_postes_de_lado");
            // fatia 7bc: lajes de metal, almofadas de salto e o cânhamo no vaso
            singleplayer.getServer().runCommand("tp @a 302.5 203.0 240.5 180 25");
            context.waitTicks(6);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_lajes_almofada_vaso");
            // fatia 7bd: as placas dos três materiais, de pé, na parede e penduradas, e as telas de edição
            singleplayer.getServer().runCommand("tp @a 315.5 202.5 239.5 180 8");
            context.waitTicks(6);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_placas");
            singleplayer.getServer().runCommand("tp @a 315.5 201.0 235.5 180 10");
            context.waitTicks(4);
            context.takeScreenshot("steelworks_placas_perto");
            // a tela de edição fecha sozinha se o jogador estiver longe da placa: chega a três blocos de cada uma
            for (Object[] edit : new Object[][]{{new BlockPos(318, 200, 231), "steelworks_placa_tela"}, {new BlockPos(315, 203, 229), "steelworks_placa_pendurada_tela"}}) {
                BlockPos at = (BlockPos) edit[0];
                singleplayer.getServer().runCommand("tp @a " + (at.getX() + 0.5) + " " + (at.getY() - 1) + " " + (at.getZ() + 3.5) + " 180 0");
                context.waitTicks(3);
                singleplayer.getServer().runOnServer(server -> {
                    var player = server.getPlayerList().getPlayers().getFirst();
                    BlockPos pos = (BlockPos) edit[0];
                    var sign = (net.minecraft.world.level.block.entity.SignBlockEntity) server.overworld().getBlockEntity(pos);
                    ((net.minecraft.world.level.block.SignBlock) server.overworld().getBlockState(pos).getBlock())
                            .openTextEdit(player, sign, net.minecraft.world.level.block.entity.SignTextSlot.FRONT);
                });
                context.waitTicks(5);
                context.takeScreenshot((String) edit[1]);
                context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
                context.waitTicks(3);
            }
            // fatia 7be: um barril aceso piscando no chão, e o cubo de pedra com o furo antes e depois do desmonte
            singleplayer.getServer().runOnServer(server -> {
                var lit = new net.industrialnexus.steelworks.entity.GunpowderBarrelEntity(server.overworld(), new BlockPos(343, 200, 243), null,
                        SWBlocks.GUNPOWDER_BARREL.get().defaultBlockState());
                lit.setCountdown(400);
                server.overworld().addFreshEntity(lit);
            });
            singleplayer.getServer().runCommand("tp @a 334.5 205.0 255.5 180 5");
            context.waitTicks(8);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_barril_antes");
            singleplayer.getServer().runOnServer(server -> {
                // o aceso da superfície sai antes de explodir: o abalo dele chega a 16 blocos
                server.overworld().getEntities(net.industrialnexus.steelworks.registry.SWEntities.EXPLOSIVE.get(), entity -> true)
                        .forEach(net.minecraft.world.entity.Entity::discard);
                var buried = new net.industrialnexus.steelworks.entity.GunpowderBarrelEntity(server.overworld(), MINE_CENTER, null,
                        SWBlocks.GUNPOWDER_BARREL.get().defaultBlockState());
                buried.setCountdown(5);
                server.overworld().addFreshEntity(buried);
            });
            context.waitTicks(15);
            singleplayer.getServer().runOnServer(server -> server.overworld().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                    new net.minecraft.world.phys.AABB(320, 190, 215, 350, 225, 260)).forEach(net.minecraft.world.entity.Entity::discard));
            context.waitTicks(3);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_barril_tunel");
            // fatia 7bf: as estantes de plantas na parede e no chão, e a mira na planta do meio (o tipo dela embaixo da mira)
            singleplayer.getServer().runCommand("tp @a 356.5 200.0 232.5 180 15");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_estante_de_plantas");
            singleplayer.getServer().runCommand("tp @a 354.5 200.0 228.5 180 2.5");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            boolean plansHud = context.computeOnClient(minecraft -> minecraft.gui.hud.isHidden());
            if (plansHud) context.runOnClient(minecraft -> minecraft.gui.hud.toggle());
            context.waitTicks(2);
            context.takeScreenshot("steelworks_estante_de_plantas_mira");
            if (plansHud) context.runOnClient(minecraft -> minecraft.gui.hud.toggle());
            // fatia 7bh: as rampas de braços estruturais vistas de sudeste, e de lado (o perfil da rampa de quatro)
            singleplayer.getServer().runCommand("tp @a 381.5 203.0 239.5 135 14");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_bracos_estruturais");
            singleplayer.getServer().runCommand("tp @a 363.5 200.0 231.0 -90 8");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_bracos_estruturais_lado");
            // fatia 7bi: dois transformadores de MT pendurados em postes, com a linha de eletro entre eles, e um de perto
            singleplayer.getServer().runCommand("tp @a 392.5 201.0 236.5 180 4");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_transformador_de_poste");
            singleplayer.getServer().runCommand("tp @a 391.5 201.4 231.5 146 8");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_transformador_de_poste_perto");
            // fatia 7bj: o transformador de corrente no meio de uma linha de cobre, de frente e de perto
            singleplayer.getServer().runCommand("tp @a 405.5 200.0 233.5 180 6");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_transformador_de_corrente");
            singleplayer.getServer().runCommand("tp @a 407.0 200.0 230.0 145 20");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_transformador_de_corrente_perto");
            // fatia 7bk: três balões no ar (faixas em pé, deitadas e sem tinta), dois presos por corda, e um de perto
            singleplayer.getServer().runCommand("tp @a 418.5 200.0 235.5 180 -12");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_baloes");
            singleplayer.getServer().runCommand("tp @a 416.5 202.0 230.5 160 6");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_baloes_perto");
            // fatia 7bl: esteiras tingidas — seis cores numa linha, uma rampa e os outros tipos — e a linha de perto
            singleplayer.getServer().runCommand("tp @a 432.5 205.0 238.5 180 38");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_esteiras_tingidas");
            singleplayer.getServer().runCommand("tp @a 430.5 201.5 229.0 200 55");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_esteiras_tingidas_perto");
            // fatia 7bm: esteiras cobertas — seis tampas numa linha, os outros tipos, uma rampa — e a esteira coberta na mão
            singleplayer.getServer().runCommand("tp @a 446.5 205.0 238.5 180 38");
            singleplayer.getServer().runCommand("item replace entity @a weapon.mainhand with industrialnexus:conveyor_basic"
                    + "[industrialnexus:conveyor_cover=\"industrialnexus:steel_scaffolding\"]");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_esteiras_cobertas");
            singleplayer.getServer().runCommand("item replace entity @a weapon.mainhand with air");
            singleplayer.getServer().runCommand("tp @a 444.5 201.8 230.0 200 40");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_esteiras_cobertas_perto");
            // fatia 8a: as ferramentas de aço na barra, e a picareta na mão do boneco do inventário
            String[] steelTools = {"pickaxe_steel", "shovel_steel", "axe_steel", "hoe_steel", "sword_steel"};
            for (int i = 0; i < steelTools.length; i++) {
                singleplayer.getServer().runCommand("item replace entity @a hotbar." + i + " with industrialnexus:" + steelTools[i]);
            }
            // no criativo o inventário abre a aba do criativo: no chão e em sobrevivência, com o mouse no canto
            singleplayer.getServer().runCommand("tp @a 446.5 201.0 223.5 0 10");
            singleplayer.getServer().runCommand("gamemode survival @a");
            context.runOnClient(minecraft -> minecraft.player.getInventory().setSelectedSlot(0));
            context.waitTicks(5);
            context.getInput().setCursorPos(0, 0);
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(
                    new net.minecraft.client.gui.screens.inventory.InventoryScreen(minecraft.player)));
            context.waitTicks(5);
            context.takeScreenshot("steelworks_ferramentas_de_aco");
            context.runOnClient(minecraft -> minecraft.player.closeContainer());
            singleplayer.getServer().runCommand("gamemode creative @a");
            // de volta ao criativo, voando, como as fotos seguintes esperam
            singleplayer.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
            });
            // fatia 8b: a armadura de aço, com a espada, e o traje de Faraday em dois suportes
            singleplayer.getServer().runCommand("summon minecraft:armor_stand 449.5 200 234.5 {Rotation:[180f,0f],ShowArms:1b,equipment:{"
                    + "head:{id:\"industrialnexus:armor_steel_helmet\"},chest:{id:\"industrialnexus:armor_steel_chestplate\"},"
                    + "legs:{id:\"industrialnexus:armor_steel_leggings\"},feet:{id:\"industrialnexus:armor_steel_boots\"},mainhand:{id:\"industrialnexus:sword_steel\"}}}");
            singleplayer.getServer().runCommand("summon minecraft:armor_stand 451.5 200 234.5 {Rotation:[180f,0f],ShowArms:1b,equipment:{"
                    + "head:{id:\"industrialnexus:armor_faraday_helmet\"},chest:{id:\"industrialnexus:armor_faraday_chestplate\"},"
                    + "legs:{id:\"industrialnexus:armor_faraday_leggings\"},feet:{id:\"industrialnexus:armor_faraday_boots\"}}}");
            singleplayer.getServer().runCommand("tp @a 450.5 201.4 231.5 0 12");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_armaduras");
            // fatia 8c: a furadeira com ponta de aço na mão, de frente em terceira pessoa (o outro braço erguido)
            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().getInventory().setItem(8, drillForShot()));
            context.runOnClient(minecraft -> minecraft.player.getInventory().setSelectedSlot(8));
            // sem a interface o jogo não desenha a mão; a troca de item leva uns tiques para subir a mão, e o chat sai
            context.runOnClient(minecraft -> { if (minecraft.gui.hud.isHidden()) minecraft.gui.hud.toggle(); });
            context.runOnClient(minecraft -> minecraft.gui.hud.getChat().clearMessages(false));
            context.waitTicks(40);
            context.takeScreenshot("steelworks_furadeira_na_mao");
            context.runOnClient(minecraft -> { if (!minecraft.gui.hud.isHidden()) minecraft.gui.hud.toggle(); });
            // virado para o norte, a câmara da frente fica do lado oposto aos suportes (que tapariam o jogador)
            context.runOnClient(minecraft -> { minecraft.player.setYRot(180.0F); minecraft.player.setYHeadRot(180.0F); minecraft.player.setYBodyRot(180.0F); });
            context.runOnClient(minecraft -> minecraft.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
            context.waitTicks(5);
            context.takeScreenshot("steelworks_furadeira_terceira_pessoa");
            context.runOnClient(minecraft -> minecraft.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
            // de lado, num suporte virado para o oeste: a furadeira tem de apontar para a frente dele (a esquerda da foto)
            singleplayer.getServer().runCommand("summon minecraft:armor_stand 456.5 200 229.5 {Rotation:[90f,0f],ShowArms:1b,NoBasePlate:1b,NoGravity:1b,Tags:[\"furadeira\"]}");
            singleplayer.getServer().runOnServer(server -> server.overworld().getEntities(net.minecraft.world.entity.EntityTypes.ARMOR_STAND,
                    stand -> stand.entityTags().contains("furadeira")).forEach(stand -> stand.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, drillForShot())));
            singleplayer.getServer().runCommand("tp @a 456.5 200.9 233.0 180 0");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_furadeira_de_lado");
            // fatia 8d: a mesma, com três brocas, o tanque de ar e o ácido (as peças aparecem na malha)
            singleplayer.getServer().runOnServer(server -> server.overworld().getEntities(net.minecraft.world.entity.EntityTypes.ARMOR_STAND,
                    stand -> stand.entityTags().contains("furadeira")).forEach(stand -> stand.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,
                    upgradedDrillForShot(server.overworld()))));
            context.waitTicks(5);
            context.takeScreenshot("steelworks_furadeira_melhorada_de_lado");
            // fatia 8e: a serra circular no mesmo suporte, com a aljava cheia e o lubrificador
            singleplayer.getServer().runOnServer(server -> server.overworld().getEntities(net.minecraft.world.entity.EntityTypes.ARMOR_STAND,
                    stand -> stand.entityTags().contains("furadeira")).forEach(stand -> stand.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,
                    buzzsawForShot(server.overworld()))));
            context.waitTicks(5);
            context.takeScreenshot("steelworks_serra_de_lado");
            // e na mão, com o mostrador do tanque no canto (1300 de 2000 CL)
            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().getInventory()
                    .setItem(8, buzzsawForShot(server.overworld())));
            context.runOnClient(minecraft -> { if (minecraft.gui.hud.isHidden()) minecraft.gui.hud.toggle(); });
            context.runOnClient(minecraft -> minecraft.gui.hud.getChat().clearMessages(false));
            context.waitTicks(40);
            context.takeScreenshot("steelworks_serra_na_mao");
            // fatia 8f: o revólver na mão, com o tambor no canto da tela
            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().getInventory().setItem(8, revolverForShot()));
            context.waitTicks(20);
            context.takeScreenshot("steelworks_revolver_na_mao");
            // o tambor aberto (agachado, clique direito): a armação abre na mão, por trás da tela
            singleplayer.getServer().runOnServer(server -> net.industrialnexus.steelworks.item.RevolverItem.openCylinder(
                    server.getPlayerList().getPlayers().getFirst(), net.minecraft.world.InteractionHand.MAIN_HAND));
            context.waitTicks(5);
            context.takeScreenshot("steelworks_tela_revolver");
            context.runOnClient(minecraft -> minecraft.player.closeContainer());
            context.waitTicks(3);
            // apontando, de frente: o braço segue a cabeça
            context.runOnClient(minecraft -> { if (!minecraft.gui.hud.isHidden()) minecraft.gui.hud.toggle(); });
            context.runOnClient(minecraft -> minecraft.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
            context.waitTicks(5);
            context.takeScreenshot("steelworks_revolver_terceira_pessoa");
            context.runOnClient(minecraft -> minecraft.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
            // e no suporte, de lado
            singleplayer.getServer().runCommand("item replace entity @a hotbar.8 with air");
            singleplayer.getServer().runOnServer(server -> server.overworld().getEntities(net.minecraft.world.entity.EntityTypes.ARMOR_STAND,
                    stand -> stand.entityTags().contains("furadeira")).forEach(stand -> stand.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,
                    revolverForShot())));
            context.waitTicks(5);
            context.takeScreenshot("steelworks_revolver_de_lado");
            // fatia 8g: no suporte, com a baioneta e o carregador estendido
            singleplayer.getServer().runOnServer(server -> server.overworld().getEntities(net.minecraft.world.entity.EntityTypes.ARMOR_STAND,
                    stand -> stand.entityTags().contains("furadeira")).forEach(stand -> stand.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,
                    upgradedRevolverForShot(server.overworld(), net.industrialnexus.steelworks.item.ToolUpgradeItem.Kind.REVOLVER_BAYONET,
                            net.industrialnexus.steelworks.item.ToolUpgradeItem.Kind.REVOLVER_MAGAZINE))));
            context.waitTicks(5);
            context.takeScreenshot("steelworks_revolver_baioneta_de_lado");
            // o sinalizador: sobe devagar, estoura aos 40 tiques e desce soltando faíscas verdes
            singleplayer.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                net.minecraft.world.phys.Vec3 at = player.getEyePosition().add(player.getLookAngle().scale(4.0)).add(0.0, 0.5, 0.0);
                ItemStack green = ammoForShot().get(6);
                var flare = new net.industrialnexus.steelworks.entity.RevolverShotFlare(server.overworld(), at.x, at.y, at.z, 0.0, 0.0, 0.0, green);
                flare.setDeltaMovement(0.0, 0.02, 0.0);
                server.overworld().addFreshEntity(flare);
            });
            context.waitTicks(46);
            context.takeScreenshot("steelworks_sinalizador");
            context.runOnClient(minecraft -> { if (minecraft.gui.hud.isHidden()) minecraft.gui.hud.toggle(); });
            context.runOnClient(minecraft -> minecraft.gui.hud.getChat().clearMessages(false));
            // a munição na barra, e o carregador rápido na mão com o tambor no canto (a barra de antes volta depois)
            ItemStack[] hotbar = new ItemStack[8];
            singleplayer.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                for (int i = 0; i < 8; i++) hotbar[i] = player.getInventory().getItem(i).copy();
                java.util.List<ItemStack> ammo = ammoForShot();
                for (int i = 0; i < 8; i++) player.getInventory().setItem(i, ammo.get(i + 3));
                ItemStack speedloader = new ItemStack(SWItems.SPEEDLOADER.get());
                net.industrialnexus.steelworks.item.SpeedloaderItem.setBullets(speedloader, net.minecraft.core.NonNullList.of(ItemStack.EMPTY,
                        ammo.subList(0, 8).toArray(ItemStack[]::new)));
                player.getInventory().setItem(8, speedloader);
            });
            context.waitTicks(20);
            context.takeScreenshot("steelworks_municao_e_carregador");
            // a luneta: o revólver com a mira e as válvulas, e o zoom ligado
            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().getInventory().setItem(8,
                    upgradedRevolverForShot(server.overworld(), net.industrialnexus.steelworks.item.ToolUpgradeItem.Kind.RAILGUN_SCOPE,
                            net.industrialnexus.steelworks.item.ToolUpgradeItem.Kind.REVOLVER_ELECTRO)));
            context.waitTicks(10);
            context.takeScreenshot("steelworks_revolver_luneta_na_mao");
            context.runOnClient(minecraft -> net.industrialnexus.steelworks.client.ZoomClient.toggle(minecraft.player));
            context.waitTicks(10);
            context.takeScreenshot("steelworks_luneta");
            context.runOnClient(minecraft -> net.industrialnexus.steelworks.client.ZoomClient.toggle(minecraft.player));
            // fatia 8h: o canhão elétrico na mão, com varetas de aço na outra; o quadro no canto mostra a munição e a carga
            singleplayer.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                player.getInventory().setItem(8, railgunForShot(server.overworld()));
                player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, new ItemStack(SWItems.STICKS.get("steel").get(), 16));
            });
            context.waitTicks(20);
            context.takeScreenshot("steelworks_canhao_na_mao");
            // carregando, com o botão de usar seguro (solto, o jogo larga o uso): em 25 tiques a carga vai a 62, e soltar
            // antes dos 40 não dispara
            context.getInput().holdKey(options -> options.keyUse);
            context.waitTicks(25);
            context.takeScreenshot("steelworks_canhao_carregando");
            context.getInput().releaseKey(options -> options.keyUse);
            context.waitTicks(2);
            // em voo, parados no ar e de lado: a vareta de aço (à esquerda) e o disco de serra girando (à direita)
            singleplayer.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                net.minecraft.world.phys.Vec3 at = player.getEyePosition().add(player.getLookAngle().scale(2.5)).add(0.0, 0.2, 0.0);
                var rod = new net.industrialnexus.steelworks.entity.RailgunShot(server.overworld(), player, 0.0F, 0.0F,
                        new ItemStack(SWItems.STICKS.get("steel").get()));
                var blade = new net.industrialnexus.steelworks.entity.SawbladeShot(server.overworld(), player, 0.0F, 0.0F,
                        new ItemStack(SWItems.SAWBLADE.get()));
                rod.snapTo(at.x - 0.9, at.y, at.z, 90.0F, 0.0F);
                blade.snapTo(at.x + 0.9, at.y, at.z, 90.0F, 0.0F);
                for (var shot : java.util.List.<net.minecraft.world.entity.projectile.arrow.AbstractArrow>of(rod, blade)) {
                    shot.setDeltaMovement(0.001, 0.0, 0.0);
                    shot.setNoGravity(true);
                    shot.addTag("tiro_parado");
                    server.overworld().addFreshEntity(shot);
                }
            });
            context.waitTicks(6);
            context.takeScreenshot("steelworks_canhao_tiros");
            singleplayer.getServer().runCommand("kill @e[tag=tiro_parado]");
            // de frente, em terceira pessoa: o braço que segura o canhão vai erguido
            context.runOnClient(minecraft -> { if (!minecraft.gui.hud.isHidden()) minecraft.gui.hud.toggle(); });
            context.runOnClient(minecraft -> minecraft.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
            context.waitTicks(5);
            context.takeScreenshot("steelworks_canhao_terceira_pessoa");
            context.runOnClient(minecraft -> minecraft.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
            // no suporte, de lado: o comum (com a tampa do cano) e o com a luneta e os dissipadores (sem a tampa)
            singleplayer.getServer().runCommand("item replace entity @a hotbar.8 with air");
            singleplayer.getServer().runCommand("item replace entity @a weapon.offhand with air");
            singleplayer.getServer().runOnServer(server -> server.overworld().getEntities(net.minecraft.world.entity.EntityTypes.ARMOR_STAND,
                    stand -> stand.entityTags().contains("furadeira")).forEach(stand -> stand.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,
                    railgunForShot(server.overworld()))));
            context.waitTicks(5);
            context.takeScreenshot("steelworks_canhao_de_lado");
            singleplayer.getServer().runOnServer(server -> server.overworld().getEntities(net.minecraft.world.entity.EntityTypes.ARMOR_STAND,
                    stand -> stand.entityTags().contains("furadeira")).forEach(stand -> stand.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,
                    railgunForShot(server.overworld(), net.industrialnexus.steelworks.item.ToolUpgradeItem.Kind.RAILGUN_SCOPE,
                            net.industrialnexus.steelworks.item.ToolUpgradeItem.Kind.RAILGUN_CAPACITORS))));
            context.waitTicks(5);
            context.takeScreenshot("steelworks_canhao_melhorado_de_lado");
            // fatia 8i: o lança-químicos na mão, com creosoto e a chama piloto acesa; o quadro no canto mostra o tanque, a
            // chama e o nome do fluido, e em cima à direita os três efeitos novos
            context.runOnClient(minecraft -> { if (minecraft.gui.hud.isHidden()) minecraft.gui.hud.toggle(); });
            singleplayer.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, ItemStack.EMPTY);
                player.getInventory().setItem(8, chemthrowerForShot(server.overworld(), true));
                for (var effect : java.util.List.of(net.industrialnexus.steelworks.effect.SWEffects.flammable(),
                        net.industrialnexus.steelworks.effect.SWEffects.conductive(), net.industrialnexus.steelworks.effect.SWEffects.sticky())) {
                    player.addEffect(new net.minecraft.world.effect.MobEffectInstance(effect, 2400, 1));
                }
            });
            context.waitTicks(20);
            context.takeScreenshot("steelworks_lanca_quimicos_na_mao");
            singleplayer.getServer().runCommand("effect clear @a");
            // o jato aceso, para o céu (a gota acesa queimaria o suporte), com o botão de usar seguro: as gotas de creosoto
            // em chamas, e o ponteiro descendo
            // o rumo e o lugar ficam com o cliente, que manda no próprio jogador; o jato empurra quem está no ar
            double[] look = new double[4];
            context.runOnClient(minecraft -> {
                look[0] = minecraft.player.getXRot();
                look[1] = minecraft.player.getX();
                look[2] = minecraft.player.getY();
                look[3] = minecraft.player.getZ();
                minecraft.player.setXRot(-35.0F);
            });
            context.waitTicks(3);
            context.getInput().holdKey(options -> options.keyUse);
            context.waitTicks(8);
            context.takeScreenshot("steelworks_lanca_quimicos_jato");
            context.getInput().releaseKey(options -> options.keyUse);
            context.waitTicks(2);
            singleplayer.getServer().runCommand("kill @e[type=industrialnexus:chemthrower_shot]");
            context.runOnClient(minecraft -> {
                minecraft.player.setXRot((float) look[0]);
                minecraft.player.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
                minecraft.player.setPos(look[1], look[2], look[3]);
            });
            context.waitTicks(3);
            // de frente, em terceira pessoa: o braço da outra mão segura o tanque, como na furadeira
            context.runOnClient(minecraft -> { if (!minecraft.gui.hud.isHidden()) minecraft.gui.hud.toggle(); });
            context.runOnClient(minecraft -> minecraft.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
            context.waitTicks(5);
            context.takeScreenshot("steelworks_lanca_quimicos_terceira_pessoa");
            context.runOnClient(minecraft -> minecraft.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
            // no suporte, de lado: com o tanque grande e com o multitanque
            singleplayer.getServer().runCommand("item replace entity @a hotbar.8 with air");
            singleplayer.getServer().runOnServer(server -> server.overworld().getEntities(net.minecraft.world.entity.EntityTypes.ARMOR_STAND,
                    stand -> stand.entityTags().contains("furadeira")).forEach(stand -> stand.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,
                    chemthrowerForShot(server.overworld(), false, net.industrialnexus.steelworks.item.ToolUpgradeItem.Kind.DRILL_CAPACITY))));
            context.waitTicks(5);
            context.takeScreenshot("steelworks_lanca_quimicos_tanque_grande");
            singleplayer.getServer().runOnServer(server -> server.overworld().getEntities(net.minecraft.world.entity.EntityTypes.ARMOR_STAND,
                    stand -> stand.entityTags().contains("furadeira")).forEach(stand -> stand.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,
                    chemthrowerForShot(server.overworld(), false, net.industrialnexus.steelworks.item.ToolUpgradeItem.Kind.CHEMTHROWER_MULTITANK,
                            net.industrialnexus.steelworks.item.ToolUpgradeItem.Kind.CHEMTHROWER_FOCUS))));
            context.waitTicks(5);
            context.takeScreenshot("steelworks_lanca_quimicos_multitanque");
            // o concreto de secagem rápida, três blocos à frente dos olhos (o que estava ali volta depois)
            net.minecraft.core.BlockPos[] sprayedAt = new net.minecraft.core.BlockPos[1];
            net.minecraft.world.level.block.state.BlockState[] sprayedWas = new net.minecraft.world.level.block.state.BlockState[1];
            singleplayer.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                sprayedAt[0] = net.minecraft.core.BlockPos.containing(player.getEyePosition().add(player.getLookAngle().scale(3.0)));
                sprayedWas[0] = server.overworld().getBlockState(sprayedAt[0]);
                server.overworld().setBlockAndUpdate(sprayedAt[0], SWBlocks.CONCRETE_SPRAYED.get().defaultBlockState());
            });
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_concreto_projetado");
            singleplayer.getServer().runOnServer(server -> server.overworld().setBlockAndUpdate(sprayedAt[0], sprayedWas[0]));
            // fatia 8j: o gancho do engenheiro. Um fio de cobre nivelado entre um poste de tijolo de pedra (oeste) e um de
            // tronco (leste), e o jogador pendurado no meio, de frente e de costas em terceira pessoa
            singleplayer.getServer().runOnServer(server -> {
                buildSkyhookLine(server.overworld());
                server.getPlayerList().getPlayers().getFirst().getInventory().setItem(8, new ItemStack(SWItems.SKYHOOK.get()));
            });
            singleplayer.getServer().runCommand("tp @a 464.5 204.2 231.5 180 0");
            context.runOnClient(minecraft -> { if (minecraft.gui.hud.isHidden()) minecraft.gui.hud.toggle(); });
            context.waitTicks(10);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_gancho_na_mao");
            singleplayer.getServer().runCommand("tp @a 464.5 204.2 229.5 180 0");
            context.waitTicks(5);
            singleplayer.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                var line = WireNetwork.get(server.overworld()).at(new ConnectionPoint(SKYHOOK_WEST, 0)).getFirst();
                net.industrialnexus.steelworks.entity.SkylineHelper.spawnHook(player, line, net.minecraft.world.InteractionHand.MAIN_HAND, false, 1.0F);
            });
            context.waitTicks(20);
            context.runOnClient(minecraft -> { if (!minecraft.gui.hud.isHidden()) minecraft.gui.hud.toggle(); });
            context.runOnClient(minecraft -> minecraft.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
            context.waitTicks(5);
            context.takeScreenshot("steelworks_gancho_pendurado");
            context.runOnClient(minecraft -> minecraft.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
            context.waitTicks(5);
            context.takeScreenshot("steelworks_gancho_pendurado_costas");
            context.runOnClient(minecraft -> minecraft.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().stopRiding());
            context.waitTicks(3);
            // a coisa que boiava perto do meio do fio na foto do gancho na mão: quem está ali, no servidor e no cliente
            singleplayer.getServer().runOnServer(server -> server.overworld().getEntities((net.minecraft.world.entity.Entity) null,
                    new net.minecraft.world.phys.AABB(456, 199, 222, 473, 212, 236), e -> true).forEach(e ->
                    System.out.println("[8k-objeto] servidor: " + e.getType().builtInRegistryHolder().key().identifier() + " em " + e.position())));
            context.runOnClient(minecraft -> minecraft.level.getEntities((net.minecraft.world.entity.Entity) null,
                    new net.minecraft.world.phys.AABB(456, 199, 222, 473, 212, 236), e -> true).forEach(e ->
                    System.out.println("[8k-objeto] cliente: " + e.getType().builtInRegistryHolder().key().identifier() + " em " + e.position())));
            // fatia 8k: o escudo de placas pesadas, com a lâmpada (esfriando pela metade, sem carga para voltar) e os
            // emissores, na mão secundária; o mostrador no canto esquerdo; aparando em primeira e terceira pessoa; e a
            // vista de quem está ofuscado
            singleplayer.getServer().runCommand("item replace entity @a hotbar.8 with air");
            singleplayer.getServer().runCommand("tp @a 464.5 200 233.5 180 0");
            singleplayer.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                ItemStack shield = new ItemStack(SWItems.SHIELD.get());
                net.industrialnexus.steelworks.item.tool.ToolContents.set(shield, 0,
                        new ItemStack(SWItems.TOOL_UPGRADES.get(net.industrialnexus.steelworks.item.ToolUpgradeItem.Kind.SHIELD_FLASH).get()));
                net.industrialnexus.steelworks.item.tool.ToolContents.set(shield, 1,
                        new ItemStack(SWItems.TOOL_UPGRADES.get(net.industrialnexus.steelworks.item.ToolUpgradeItem.Kind.SHIELD_SHOCK).get()));
                SWItems.SHIELD.get().recalculateUpgrades(shield, server.overworld());
                shield.set(net.industrialnexus.steelworks.registry.SWComponents.TOOL_UPGRADES.get(),
                        net.industrialnexus.steelworks.item.tool.UpgradeableTool.upgrades(shield)
                                .set(net.industrialnexus.steelworks.item.tool.ToolUpgrades.FLASH, 20.0F));
                player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, shield);
            });
            context.runOnClient(minecraft -> minecraft.player.getInventory().setSelectedSlot(8));
            context.runOnClient(minecraft -> { if (minecraft.gui.hud.isHidden()) minecraft.gui.hud.toggle(); });
            context.waitTicks(10);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_escudo_na_mao");
            context.getInput().holdKey(options -> options.keyUse);
            context.waitTicks(10);
            context.takeScreenshot("steelworks_escudo_aparando");
            context.runOnClient(minecraft -> { if (!minecraft.gui.hud.isHidden()) minecraft.gui.hud.toggle(); });
            context.runOnClient(minecraft -> minecraft.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
            context.waitTicks(5);
            context.takeScreenshot("steelworks_escudo_aparando_frente");
            context.getInput().releaseKey(options -> options.keyUse);
            context.waitTicks(3);
            context.takeScreenshot("steelworks_escudo_frente");
            context.runOnClient(minecraft -> minecraft.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().addEffect(
                    new net.minecraft.world.effect.MobEffectInstance(net.industrialnexus.steelworks.effect.SWEffects.flashed(), 100, 1)));
            context.waitTicks(50);
            context.takeScreenshot("steelworks_ofuscado");
            singleplayer.getServer().runCommand("effect clear @a");
            singleplayer.getServer().runCommand("item replace entity @a weapon.offhand with air");
            context.waitTicks(3);
            singleplayer.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                for (int i = 0; i < 8; i++) player.getInventory().setItem(i, hotbar[i]);
            });
            context.runOnClient(minecraft -> { if (!minecraft.gui.hud.isHidden()) minecraft.gui.hud.toggle(); });
            singleplayer.getServer().runCommand("item replace entity @a hotbar.8 with air");
            context.runOnClient(minecraft -> minecraft.player.getInventory().setSelectedSlot(0));
            // fatia 8l: a mochila acumuladora nas costas, com a antena, a indução e um estandarte vermelho (só os padrões
            // aparecem, como no IE: a faixa amarela na diagonal da esquerda e a preta no alto); o escudo com a lâmpada na
            // mão e o canhão de trilhos na secundária, um cabo de cobre até cada mão; de costas, de frente, agachado, e
            // debaixo do fio de cobre do gancho, com a antena curvada até ele
            singleplayer.getServer().runCommand("tp @a 464.5 200 233.5 180 0");
            singleplayer.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, powerpackForShot(server.overworld()));
                ItemStack shield = new ItemStack(SWItems.SHIELD.get());
                net.industrialnexus.steelworks.item.tool.ToolContents.set(shield, 0,
                        new ItemStack(SWItems.TOOL_UPGRADES.get(net.industrialnexus.steelworks.item.ToolUpgradeItem.Kind.SHIELD_FLASH).get()));
                SWItems.SHIELD.get().recalculateUpgrades(shield, server.overworld());
                player.getInventory().setItem(8, shield);
                player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, new ItemStack(SWItems.RAILGUN.get()));
            });
            context.runOnClient(minecraft -> minecraft.player.getInventory().setSelectedSlot(8));
            context.runOnClient(minecraft -> { if (!minecraft.gui.hud.isHidden()) minecraft.gui.hud.toggle(); });
            context.runOnClient(minecraft -> minecraft.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
            context.waitTicks(10);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_mochila_costas");
            context.runOnClient(minecraft -> minecraft.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
            context.waitTicks(5);
            context.takeScreenshot("steelworks_mochila_frente");
            context.runOnClient(minecraft -> minecraft.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
            context.getInput().holdKey(options -> options.keyShift);
            context.waitTicks(5);
            context.takeScreenshot("steelworks_mochila_agachado");
            context.getInput().releaseKey(options -> options.keyShift);
            // de três quartos: a câmara virada 45° com a cabeça, o corpo parado no norte; o pano do estandarte de lado
            context.waitTicks(3);
            context.runOnClient(minecraft -> {
                var player = minecraft.player;
                player.setYRot(225.0F);
                player.yRotO = 225.0F;
                player.setYHeadRot(225.0F);
                player.yHeadRotO = 225.0F;
                player.yBodyRot = 180.0F;
                player.yBodyRotO = 180.0F;
            });
            context.waitTicks(2);
            context.takeScreenshot("steelworks_mochila_tres_quartos");
            // debaixo do fio: um bloco de pedra quatro abaixo de onde o fio passa, no meio do vão
            int[] antennaFloor = new int[1];
            singleplayer.getServer().runOnServer(server -> {
                buildSkyhookLine(server.overworld());
                var collisions = WireNetwork.get(server.overworld()).collisions();
                for (int y = 210; y > 203; y--) {
                    if (!collisions.at(new BlockPos(464, y, 229)).isEmpty()) {
                        antennaFloor[0] = y - 4;
                        break;
                    }
                }
                System.out.println("[8l] o fio passa em y " + (antennaFloor[0] + 4));
                server.overworld().setBlock(new BlockPos(464, antennaFloor[0], 229), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
            });
            singleplayer.getServer().runCommand("tp @a 464.5 " + (antennaFloor[0] + 1) + " 229.5 160 0");
            context.waitTicks(20);
            singleplayer.getServer().runOnServer(server -> System.out.println("[8l] antena presa: "
                    + (net.industrialnexus.steelworks.item.PowerpackItem.attachedWire(server.getPlayerList().getPlayers().getFirst()) != null)));
            context.takeScreenshot("steelworks_mochila_antena");
            context.runOnClient(minecraft -> minecraft.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
            context.waitTicks(5);
            context.takeScreenshot("steelworks_mochila_antena_frente");
            // longe do fio a antena solta; e a mochila sai
            singleplayer.getServer().runCommand("tp @a 464.5 200 233.5 180 0");
            context.waitTicks(5);
            singleplayer.getServer().runOnServer(server -> server.overworld().setBlock(new BlockPos(464, antennaFloor[0], 229),
                    Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS));
            singleplayer.getServer().runCommand("item replace entity @a armor.chest with air");
            singleplayer.getServer().runCommand("item replace entity @a weapon.offhand with air");
            singleplayer.getServer().runCommand("item replace entity @a hotbar.8 with air");
            context.runOnClient(minecraft -> minecraft.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
            context.runOnClient(minecraft -> minecraft.player.getInventory().setSelectedSlot(0));
            context.waitTicks(3);
            // fatia 8m: o galão (com creosoto), o protetor de ouvido tingido de vermelho e o planador na barra; o protetor na
            // cabeça, de frente, e preso num capacete de ferro; o volume das categorias que ele abafa; e o planador dobrado
            // nas costas e aberto, planando
            singleplayer.getServer().runCommand("tp @a 464.5 200 233.5 180 0");
            singleplayer.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                ItemStack can = new ItemStack(SWItems.JERRYCAN.get());
                net.industrialnexus.machines.item.ItemFluidStorage.set(can, net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(
                        net.minecraft.core.registries.BuiltInRegistries.FLUID.getValue(net.industrialnexus.steelworks.Steelworks.id("creosote"))),
                        7000 * net.industrialnexus.steelworks.item.MiningDrillItem.MB);
                player.getInventory().setItem(6, can);
                player.getInventory().setItem(7, redEarmuffs());
                player.getInventory().setItem(8, new ItemStack(SWItems.GLIDER.get()));
            });
            context.runOnClient(minecraft -> minecraft.player.getInventory().setSelectedSlot(7));
            context.runOnClient(minecraft -> { if (minecraft.gui.hud.isHidden()) minecraft.gui.hud.toggle(); });
            context.waitTicks(10);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_itens_galao_protetor_planador");
            context.runOnClient(minecraft -> { if (!minecraft.gui.hud.isHidden()) minecraft.gui.hud.toggle(); });
            context.runOnClient(minecraft -> minecraft.player.getInventory().setSelectedSlot(0));
            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, redEarmuffs()));
            context.runOnClient(minecraft -> minecraft.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
            context.waitTicks(5);
            context.takeScreenshot("steelworks_protetor_frente");
            context.runOnClient(minecraft -> System.out.println("[8m] volume com o protetor: blocos "
                    + net.industrialnexus.steelworks.client.EarmuffsClient.multiplier(net.minecraft.sounds.SoundSource.BLOCKS) + ", música "
                    + net.industrialnexus.steelworks.client.EarmuffsClient.multiplier(net.minecraft.sounds.SoundSource.MUSIC)));
            singleplayer.getServer().runOnServer(server -> {
                ItemStack helmet = new ItemStack(net.minecraft.world.item.Items.IRON_HELMET);
                helmet.set(net.industrialnexus.steelworks.registry.SWComponents.CONTAINED_EARMUFF.get(), redEarmuffs());
                server.getPlayerList().getPlayers().getFirst().setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, helmet);
            });
            context.waitTicks(5);
            context.takeScreenshot("steelworks_protetor_no_capacete");
            singleplayer.getServer().runCommand("item replace entity @a armor.head with air");
            singleplayer.getServer().runCommand("item replace entity @a armor.chest with " + net.industrialnexus.steelworks.Steelworks.MODID + ":glider");
            context.runOnClient(minecraft -> minecraft.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
            context.waitTicks(5);
            context.runOnClient(minecraft -> System.out.println("[8m] volume sem o protetor: blocos "
                    + net.industrialnexus.steelworks.client.EarmuffsClient.multiplier(net.minecraft.sounds.SoundSource.BLOCKS)));
            context.takeScreenshot("steelworks_planador_dobrado");
            // planando: bem alto, sem voo de criativo, a asa abre
            singleplayer.getServer().runCommand("tp @a 464.5 240 233.5 180 10");
            context.waitTicks(3);
            singleplayer.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
                player.startFallFlying();
            });
            context.runOnClient(minecraft -> {
                minecraft.player.getAbilities().flying = false;
                minecraft.player.startFallFlying();
            });
            context.waitTicks(8);
            context.runOnClient(minecraft -> System.out.println("[8m] planando no cliente: " + minecraft.player.isFallFlying()));
            context.takeScreenshot("steelworks_planador_aberto");
            context.runOnClient(minecraft -> minecraft.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
            context.waitTicks(2);
            context.takeScreenshot("steelworks_planador_aberto_frente");
            singleplayer.getServer().runCommand("item replace entity @a armor.chest with air");
            singleplayer.getServer().runCommand("tp @a 464.5 200 233.5 180 0");
            for (int slot : new int[] {6, 7, 8}) singleplayer.getServer().runCommand("item replace entity @a hotbar." + slot + " with air");
            context.runOnClient(minecraft -> minecraft.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
            context.waitTicks(5);
            // fatia 8m, 2ª parte: o kit, a lâmpada e duas figuras na barra; cinco estandartes com as estampas do IE e o
            // escudo com o martelo; a tela do kit com a furadeira e com a lâmpada; e as lâmpadas acesas pela bobina de Tesla
            singleplayer.getServer().runOnServer(server -> {
                var level = server.overworld();
                var player = server.getPlayerList().getPlayers().getFirst();
                player.getInventory().setItem(5, new ItemStack(SWItems.MAINTENANCE_KIT.get()));
                player.getInventory().setItem(6, tubeForShot(0.2F, 0.9F, 1.0F));
                player.getInventory().setItem(7, new ItemStack(SWItems.BANNER_PATTERNS.get("hammer").get()));
                player.getInventory().setItem(8, new ItemStack(SWItems.BANNER_PATTERNS.get("wolf").get()));
                String[][] banners = {
                        {"white", "black:hammer"}, {"yellow", "black:warning", "black:warning_electric"},
                        {"brown", "white:wolf_l", "light_gray:wolf_r"}, {"blue", "white:ornate", "white:screwdriver_head"},
                        {"orange", "gray:bevels", "white:windmill"}};
                for (int i = 0; i < banners.length; i++) {
                    BlockPos at = new BlockPos(462 + i, 200, 230);
                    var color = net.minecraft.world.item.DyeColor.byName(banners[i][0], net.minecraft.world.item.DyeColor.WHITE);
                    // de frente para o jogador, ao sul (giro 0, como se postos por ele; o de fábrica, 8, olha para o norte)
                    level.setBlock(at, Blocks.BANNER.pick(color).defaultBlockState()
                            .setValue(net.minecraft.world.level.block.BannerBlock.ROTATION, 0), Block.UPDATE_ALL);
                    if (level.getBlockEntity(at) instanceof net.minecraft.world.level.block.entity.BannerBlockEntity banner) {
                        ItemStack stack = new ItemStack(net.minecraft.world.item.Items.BANNER.pick(color));
                        stack.set(net.minecraft.core.component.DataComponents.BANNER_PATTERNS, layers(level, java.util.Arrays.copyOfRange(banners[i], 1, banners[i].length)));
                        banner.applyComponentsFromItemStack(stack);
                        banner.setChanged();
                        level.sendBlockUpdated(at, banner.getBlockState(), banner.getBlockState(), Block.UPDATE_ALL);
                    }
                }
            });
            context.runOnClient(minecraft -> minecraft.player.getInventory().setSelectedSlot(6));
            context.runOnClient(minecraft -> { if (minecraft.gui.hud.isHidden()) minecraft.gui.hud.toggle(); });
            context.waitTicks(10);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_itens_kit_lampada_figuras");
            context.runOnClient(minecraft -> { if (!minecraft.gui.hud.isHidden()) minecraft.gui.hud.toggle(); });
            context.runOnClient(minecraft -> minecraft.player.getInventory().setSelectedSlot(0));
            context.waitTicks(3);
            context.takeScreenshot("steelworks_estandartes");
            singleplayer.getServer().runCommand("tp @a 463.5 200 226.5 0 0");
            context.waitTicks(5);
            // de trás: as estampas de ferramenta, de aviso e do lobo do IE só pintam a frente do pano
            context.takeScreenshot("steelworks_estandartes_de_tras");
            singleplayer.getServer().runCommand("tp @a 464.5 200 233.5 180 0");
            context.waitTicks(3);
            singleplayer.getServer().runOnServer(server -> {
                ItemStack shield = new ItemStack(net.minecraft.world.item.Items.SHIELD);
                shield.set(net.minecraft.core.component.DataComponents.BASE_COLOR, net.minecraft.world.item.DyeColor.RED);
                shield.set(net.minecraft.core.component.DataComponents.BANNER_PATTERNS, layers(server.overworld(), new String[] {"white:hammer", "black:bevels"}));
                server.getPlayerList().getPlayers().getFirst().setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, shield);
            });
            // de costas para os estandartes: a câmara da frente fica no campo aberto, ao sul
            singleplayer.getServer().runCommand("tp @a 464.5 200 233.5 0 0");
            context.runOnClient(minecraft -> minecraft.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
            // aparando, o escudo vira a frente (com as estampas) para a câmara
            context.getInput().holdKey(options -> options.keyUse);
            context.waitTicks(10);
            context.takeScreenshot("steelworks_escudo_martelo");
            context.getInput().releaseKey(options -> options.keyUse);
            context.waitTicks(3);
            context.runOnClient(minecraft -> minecraft.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
            singleplayer.getServer().runCommand("item replace entity @a hotbar.0 with air");
            // o kit na mão: aberto com a furadeira (a ponta e as três casas de melhoria) e com a lâmpada (as três barras)
            context.runOnClient(minecraft -> minecraft.player.getInventory().setSelectedSlot(5));
            context.waitTicks(3);
            singleplayer.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                net.industrialnexus.steelworks.item.MaintenanceKitItem.open(player, net.minecraft.world.InteractionHand.MAIN_HAND);
                player.containerMenu.getSlot(0).set(upgradedDrillForShot(server.overworld()));
                player.containerMenu.broadcastChanges();
            });
            context.waitTicks(5);
            context.takeScreenshot("steelworks_tela_kit_furadeira");
            context.runOnClient(minecraft -> minecraft.player.closeContainer());
            context.waitTicks(3);
            singleplayer.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                System.out.println("[8m] o kit depois da furadeira: " + player.getMainHandItem().getDamageValue() + " de "
                        + player.getMainHandItem().getMaxDamage() + " gastos (no criativo não gasta: " + player.hasInfiniteMaterials() + "); a furadeira voltou: "
                        + player.getInventory().contains(stack -> stack.is(SWItems.MINING_DRILL.get())));
                net.industrialnexus.steelworks.item.MaintenanceKitItem.open(player, net.minecraft.world.InteractionHand.MAIN_HAND);
                player.containerMenu.getSlot(0).set(tubeForShot(1.0F, 0.45F, 0.1F));
                player.containerMenu.broadcastChanges();
            });
            context.waitTicks(5);
            context.takeScreenshot("steelworks_tela_kit_lampada");
            context.runOnClient(minecraft -> minecraft.player.closeContainer());
            context.waitTicks(3);
            singleplayer.getServer().runCommand("clear @a " + net.industrialnexus.steelworks.Steelworks.MODID + ":mining_drill");
            for (int slot : new int[] {5, 7, 8}) singleplayer.getServer().runCommand("item replace entity @a hotbar." + slot + " with air");
            singleplayer.getServer().runCommand("clear @a " + net.industrialnexus.steelworks.Steelworks.MODID + ":fluorescent_tube");
            // as lâmpadas de pé em volta da bobina de Tesla (cheia de novo) e uma na mão, do lugar da foto da 7av: fora do
            // alcance do raio, dentro do campo
            singleplayer.getServer().runOnServer(server -> {
                var level = server.overworld();
                if (level.getBlockEntity(TESLA) instanceof net.industrialnexus.steelworks.block.entity.TeslaCoilBlockEntity coil) {
                    coil.setStoredEnergy(net.industrialnexus.steelworks.block.entity.TeslaCoilBlockEntity.CAPACITY);
                }
                float[][] tubes = {{222.5F, 226.5F, 1.0F, 1.0F, 1.0F}, {224.5F, 226.0F, 1.0F, 0.45F, 0.1F},
                        {228.5F, 232.5F, 0.2F, 0.9F, 1.0F}, {229.5F, 226.5F, 1.0F, 0.2F, 0.8F}};
                for (float[] t : tubes) {
                    var tube = new net.industrialnexus.steelworks.entity.FluorescentTubeEntity(level, tubeForShot(t[2], t[3], t[4]), 0.0F);
                    tube.setPos(t[0], 200.0, t[1]);
                    level.addFreshEntity(tube);
                }
                server.getPlayerList().getPlayers().getFirst().getInventory().setItem(6, tubeForShot(1.0F, 1.0F, 1.0F));
                // sem o voo (a cena do planador o tirou), o jogador cairia no vazio: um bloco para ficar de pé
                level.setBlock(new BlockPos(232, 200, 233), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
            });
            context.runOnClient(minecraft -> minecraft.player.getInventory().setSelectedSlot(6));
            singleplayer.getServer().runCommand("tp @a 232.5 201.0 233.5 124 12");
            context.runOnClient(minecraft -> { if (minecraft.gui.hud.isHidden()) minecraft.gui.hud.toggle(); });
            context.waitTicks(20);
            singleplayer.getConnection().waitForChunksRender();
            // um ciclo inteiro da bobina (32 tiques) com o jogador no campo: a lâmpada da mão acende junto com as postas
            context.waitTicks(34);
            singleplayer.getConnection().waitForChunksRender();
            context.waitFor(minecraft -> minecraft.level != null && minecraft.level.getBlockEntity(TESLA) instanceof
                    net.industrialnexus.steelworks.block.entity.TeslaCoilBlockEntity coil && !coil.effects.isEmpty(), 120);
            context.waitTicks(2);
            context.runOnClient(minecraft -> System.out.println("[8m] lâmpadas acesas no cliente: " + minecraft.level.getEntitiesOfClass(
                    net.industrialnexus.steelworks.entity.FluorescentTubeEntity.class, new net.minecraft.world.phys.AABB(218, 198, 222, 234, 206, 237),
                    net.industrialnexus.steelworks.entity.FluorescentTubeEntity::active).size() + " de 4; a da mão acesa: "
                    + net.industrialnexus.steelworks.item.FluorescentTubeItem.isLit(minecraft.player.getMainHandItem())));
            context.takeScreenshot("steelworks_lampadas_na_bobina");
            context.runOnClient(minecraft -> { if (!minecraft.gui.hud.isHidden()) minecraft.gui.hud.toggle(); });
            singleplayer.getServer().runCommand("kill @e[type=" + net.industrialnexus.steelworks.Steelworks.MODID + ":fluorescent_tube]");
            singleplayer.getServer().runOnServer(server -> server.overworld().setBlock(new BlockPos(232, 200, 233), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL));
            singleplayer.getServer().runCommand("item replace entity @a hotbar.6 with air");
            context.runOnClient(minecraft -> minecraft.player.getInventory().setSelectedSlot(0));
            singleplayer.getServer().runCommand("tp @a 464.5 200 233.5 180 0");
            context.waitTicks(5);
            // fatia 8n: a caixa de ferramentas — duas postas diante dos estandartes (uma de frente, uma de lado) e uma na
            // mão; a tela aberta da mão, inteira (escala 1, com a tampa), com a dica da casa de comida vazia; e, na escala
            // de sempre, a dica de bolsa da caixa presa na barra
            BlockPos[] toolboxes = {new BlockPos(463, 200, 232), new BlockPos(465, 200, 232)};
            singleplayer.getServer().runOnServer(server -> {
                var level = server.overworld();
                level.setBlock(toolboxes[0], SWBlocks.TOOLBOX_BLOCK.get().defaultBlockState()
                        .setValue(net.industrialnexus.steelworks.block.ToolboxBlock.FACING, net.minecraft.core.Direction.SOUTH), Block.UPDATE_ALL);
                level.setBlock(toolboxes[1], SWBlocks.TOOLBOX_BLOCK.get().defaultBlockState()
                        .setValue(net.industrialnexus.steelworks.block.ToolboxBlock.FACING, net.minecraft.core.Direction.EAST), Block.UPDATE_ALL);
                server.getPlayerList().getPlayers().getFirst().getInventory().setItem(5, toolboxForShot());
            });
            context.runOnClient(minecraft -> minecraft.player.getInventory().setSelectedSlot(5));
            singleplayer.getServer().runCommand("tp @a 464.5 200 234.5 180 35");
            context.runOnClient(minecraft -> { if (minecraft.gui.hud.isHidden()) minecraft.gui.hud.toggle(); });
            context.waitTicks(10);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_caixa_de_ferramentas");
            context.runOnClient(minecraft -> { if (!minecraft.gui.hud.isHidden()) minecraft.gui.hud.toggle(); });
            int[] guiScale = new int[1];
            context.runOnClient(minecraft -> {
                guiScale[0] = minecraft.options.guiScale().get();
                minecraft.options.guiScale().set(1);
                minecraft.resizeGui();
            });
            singleplayer.getServer().runOnServer(server -> net.industrialnexus.steelworks.item.ToolboxItem.open(
                    server.getPlayerList().getPlayers().getFirst(), net.minecraft.world.InteractionHand.MAIN_HAND));
            context.waitTicks(5);
            // escala 1 em 854×480: a tela de 176×238 tem o canto em (339, 121); a terceira casa de comida, vazia, em (48, 42)
            context.getInput().setCursorPos(339 + 48 + 8, 121 + 42 + 8);
            context.waitTicks(3);
            context.runOnClient(minecraft -> System.out.println("[8n] tela da caixa aberta: " + (minecraft.gui.screen()
                    instanceof net.industrialnexus.steelworks.client.screen.ToolboxScreen) + "; casas com algo: "
                    + minecraft.player.containerMenu.slots.stream().limit(23).filter(s -> s.hasItem()).count() + " de 23"));
            context.takeScreenshot("steelworks_tela_caixa_de_ferramentas");
            context.runOnClient(minecraft -> {
                minecraft.options.guiScale().set(guiScale[0]);
                minecraft.resizeGui();
            });
            context.waitTicks(3);
            // escala 2 em 427×240: o canto em (125, 1); a caixa na barra (casa 5) em (98, 215)
            context.getInput().setCursorPos(2 * (125 + 98 + 8), 2 * (1 + 215 + 8));
            context.waitTicks(3);
            context.takeScreenshot("steelworks_tela_caixa_dica_de_bolsa");
            context.getInput().setCursorPos(0, 0);
            context.runOnClient(minecraft -> minecraft.player.closeContainer());
            context.waitTicks(3);
            singleplayer.getServer().runOnServer(server -> {
                for (BlockPos at : toolboxes) server.overworld().setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            });
            singleplayer.getServer().runCommand("item replace entity @a hotbar.5 with air");
            context.runOnClient(minecraft -> minecraft.player.getInventory().setSelectedSlot(0));
            singleplayer.getServer().runCommand("tp @a 464.5 200 233.5 180 0");
            context.waitTicks(5);
            // fatia 8o: a torreta de balas — duas diante dos estandartes; a da esquerda, parada e virada para o leste (o
            // cano de perfil), com cartuchos e cápsulas, tem a tela aberta com a lista de nomes e a dica do botão de
            // ejetar; a da direita, virada para o jogador, com a redstone invertida e sem cartuchos, mira no creeper
            // parado a nordeste (o canhão gira para ele, sem atirar)
            BlockPos idleTurret = new BlockPos(462, 200, 231), aimingTurret = new BlockPos(465, 200, 231);
            singleplayer.getServer().runOnServer(server -> {
                var level = server.overworld();
                var player = server.getPlayerList().getPlayers().getFirst();
                for (BlockPos at : new BlockPos[]{idleTurret, aimingTurret}) {
                    BlockState state = SWBlocks.TURRET_GUN.get().defaultBlockState().setValue(net.industrialnexus.steelworks.block.TurretBlock.FACING,
                            at == idleTurret ? net.minecraft.core.Direction.EAST : net.minecraft.core.Direction.SOUTH);
                    level.setBlock(at, state, Block.UPDATE_ALL);
                    state.getBlock().setPlacedBy(level, at, state, player, ItemStack.EMPTY);
                }
                var idle = (net.industrialnexus.steelworks.block.entity.TurretGunBlockEntity) level.getBlockEntity(idleTurret);
                idle.setConfig(idle.config().addToList("Wolfgang Amadeus Mozart da Silva").addToList("Creeper"));
                idle.setItem(0, new ItemStack(SWItems.BULLET_CASULL.get(), 48));
                idle.setItem(1, new ItemStack(SWItems.EMPTY_CASING.get(), 16));
                var aiming = (net.industrialnexus.steelworks.block.entity.TurretGunBlockEntity) level.getBlockEntity(aimingTurret);
                aiming.setStoredEnergy(net.industrialnexus.steelworks.block.entity.TurretBlockEntity.CAPACITY);
                aiming.setConfig(aiming.config().withRedstoneControlInverted(true));
                var creeper = net.minecraft.world.entity.EntityTypes.CREEPER.create(level, net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
                creeper.setNoAi(true);
                creeper.setPos(468.0, 200.0, 230.5);
                level.addFreshEntity(creeper);
            });
            // o chão acaba em z 234: mais para trás o jogador cai
            singleplayer.getServer().runCommand("tp @a 464.0 200 234.6 190 20");
            context.waitTicks(30);
            singleplayer.getConnection().waitForChunksRender();
            context.runOnClient(minecraft -> {
                var turret = (net.industrialnexus.steelworks.block.entity.TurretBlockEntity) minecraft.level.getBlockEntity(aimingTurret);
                var idle = (net.industrialnexus.steelworks.block.entity.TurretBlockEntity) minecraft.level.getBlockEntity(idleTurret);
                System.out.println("[8o] torreta ligada mirando: " + (turret.target() != null) + "; guinada " + turret.rotationYaw
                        + ", arfagem " + turret.rotationPitch + "; a parada: guinada " + idle.rotationYaw);
            });
            context.takeScreenshot("steelworks_torretas");
            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .openMenu((net.industrialnexus.steelworks.block.entity.TurretGunBlockEntity) server.overworld().getBlockEntity(idleTurret)));
            context.waitTicks(5);
            // escala 2 em 427×240: a tela de 176×190 tem o canto em (125, 25); o botão de ejetar em (134, 31)
            context.getInput().setCursorPos(2 * (125 + 134 + 8), 2 * (25 + 31 + 8));
            context.waitTicks(3);
            context.runOnClient(minecraft -> System.out.println("[8o] tela da torreta aberta: " + (minecraft.gui.screen()
                    instanceof net.industrialnexus.steelworks.client.screen.TurretScreen<?>) + "; nomes na lista: "
                    + (minecraft.player.containerMenu instanceof net.industrialnexus.steelworks.menu.TurretMenu menu ? menu.targets() : "?")));
            context.takeScreenshot("steelworks_tela_torreta");
            context.getInput().setCursorPos(0, 0);
            context.runOnClient(minecraft -> minecraft.player.closeContainer());
            context.waitTicks(3);
            singleplayer.getServer().runOnServer(server -> {
                var level = server.overworld();
                for (BlockPos at : new BlockPos[]{idleTurret, aimingTurret}) {
                    if (level.getBlockEntity(at) instanceof net.industrialnexus.steelworks.block.entity.TurretGunBlockEntity turret) turret.clearContent();
                    level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                }
            });
            singleplayer.getServer().runCommand("kill @e[type=minecraft:creeper]");
            singleplayer.getServer().runCommand("tp @a 464.5 200 233.5 180 0");
            context.waitTicks(5);
            // fatia 8p: a lança-químicos — virada para o jogador, com a redstone invertida e meio tanque de água, mirando só
            // no creeper chamado «Alvo», a leste: o canhão gira e o jato sai em gotas; a tela com o tanque (a dica do
            // nome e da quantidade) e a chama piloto ligada
            BlockPos chemTurret = new BlockPos(463, 200, 231);
            singleplayer.getServer().runOnServer(server -> {
                var level = server.overworld();
                var player = server.getPlayerList().getPlayers().getFirst();
                BlockState state = SWBlocks.TURRET_CHEM.get().defaultBlockState()
                        .setValue(net.industrialnexus.steelworks.block.TurretBlock.FACING, net.minecraft.core.Direction.SOUTH);
                level.setBlock(chemTurret, state, Block.UPDATE_ALL);
                state.getBlock().setPlacedBy(level, chemTurret, state, player, ItemStack.EMPTY);
                var chem = (net.industrialnexus.steelworks.block.entity.TurretChemBlockEntity) level.getBlockEntity(chemTurret);
                chem.setConfig(net.industrialnexus.steelworks.block.entity.TurretBlockEntity.Config.DEFAULT.withWhitelist(true)
                        .withTargetList(java.util.List.of("Alvo")).withRedstoneControlInverted(true));
                chem.setStoredEnergy(net.industrialnexus.steelworks.block.entity.TurretBlockEntity.CAPACITY);
                chem.setFluid(net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(net.minecraft.world.level.material.Fluids.WATER),
                        2 * net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET);
                chem.setExtraOption(true);
                var creeper = net.minecraft.world.entity.EntityTypes.CREEPER.create(level, net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
                creeper.setNoAi(true);
                creeper.setCustomName(net.minecraft.network.chat.Component.literal("Alvo"));
                creeper.setPos(467.5, 200.0, 231.5);
                level.addFreshEntity(creeper);
            });
            singleplayer.getServer().runCommand("tp @a 464.0 200 234.6 190 20");
            context.waitTicks(25);
            singleplayer.getConnection().waitForChunksRender();
            context.runOnClient(minecraft -> {
                var turret = (net.industrialnexus.steelworks.block.entity.TurretBlockEntity) minecraft.level.getBlockEntity(chemTurret);
                long drops = minecraft.level.getEntitiesOfClass(net.industrialnexus.steelworks.entity.ChemthrowerShot.class,
                        new net.minecraft.world.phys.AABB(chemTurret).inflate(8)).size();
                System.out.println("[8p] lança-químicos mirando: " + (turret.target() != null) + "; guinada " + turret.rotationYaw
                        + "; gotas no ar: " + drops);
            });
            context.takeScreenshot("steelworks_torreta_quimica");
            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .openMenu((net.industrialnexus.steelworks.block.entity.TurretChemBlockEntity) server.overworld().getBlockEntity(chemTurret)));
            context.waitTicks(5);
            // escala 2 em 427×240: a tela de 176×190 tem o canto em (125, 25); o tanque em (134, 16), de 16×47
            context.getInput().setCursorPos(2 * (125 + 134 + 8), 2 * (25 + 16 + 30));
            context.waitTicks(3);
            context.runOnClient(minecraft -> System.out.println("[8p] tela da lança-químicos aberta: " + (minecraft.gui.screen()
                    instanceof net.industrialnexus.steelworks.client.screen.TurretScreen.Chem) + "; tanque: "
                    + (minecraft.player.containerMenu instanceof net.industrialnexus.steelworks.menu.TurretMenu.Chem menu ? menu.amount() : -1)));
            context.takeScreenshot("steelworks_tela_torreta_quimica");
            context.getInput().setCursorPos(0, 0);
            context.runOnClient(minecraft -> minecraft.player.closeContainer());
            context.waitTicks(3);
            singleplayer.getServer().runOnServer(server -> server.overworld().setBlock(chemTurret, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL));
            singleplayer.getServer().runCommand("kill @e[type=minecraft:creeper]");
            singleplayer.getServer().runCommand("kill @e[type=" + net.industrialnexus.steelworks.Steelworks.MODID + ":chemthrower_shot]");
            singleplayer.getServer().runCommand("tp @a 464.5 200 233.5 180 0");
            context.waitTicks(5);
            // fatia 8q: os aldeões do IE — os quatro de frente, cada um com a roupa da profissão e o distintivo do nível; a
            // tela de trocas do espingardeiro com as trocas dos cinco níveis, rolada até as peças de revólver, com a dica de
            // uma delas; e a casa do engenheiro da aldeia da planície, posta no ar a noroeste, vista de sudoeste com o
            // engenheiro na porta (a porta dá para oeste)
            net.minecraft.world.entity.npc.villager.Villager[] smith = new net.minecraft.world.entity.npc.villager.Villager[1];
            singleplayer.getServer().runOnServer(server -> {
                var level = server.overworld();
                String[] names = {"engineer", "machinist", "electrician", "gunsmith"};
                for (int i = 0; i < names.length; i++) {
                    var villager = net.minecraft.world.entity.EntityTypes.VILLAGER.create(level, net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
                    villager.setNoAi(true);
                    villager.setVillagerData(villager.getVillagerData().withProfession(server.registryAccess(), net.minecraft.resources.ResourceKey.create(
                            net.minecraft.core.registries.Registries.VILLAGER_PROFESSION, net.industrialnexus.steelworks.Steelworks.id(names[i]))).withLevel(i + 2));
                    villager.snapTo(461.4 + 1.4 * i, 200.0, 231.5, 0.0F, 0.0F);
                    villager.setYHeadRot(0.0F);
                    villager.setYBodyRot(0.0F);
                    level.addFreshEntity(villager);
                    if (i == 3) smith[0] = villager;
                }
                // as trocas do espingardeiro nível por nível, como ele ganharia subindo
                var gunsmith = smith[0];
                gunsmith.setVillagerData(gunsmith.getVillagerData().withLevel(1));
                gunsmith.getOffers();
                for (int l = 2; l <= 5; l++) {
                    gunsmith.setVillagerData(gunsmith.getVillagerData().withLevel(l));
                    net.industrialnexus.steelworks.village.SWVillagers.addTrades(gunsmith);
                }
            });
            singleplayer.getServer().runCommand("tp @a 463.5 200 234.6 180 8");
            context.waitTicks(20);
            singleplayer.getConnection().waitForChunksRender();
            context.runOnClient(minecraft -> System.out.println("[8q] aldeões na cena: " + minecraft.level.getEntitiesOfClass(
                    net.minecraft.world.entity.npc.villager.Villager.class, new net.minecraft.world.phys.AABB(464, 200, 231, 464, 200, 231).inflate(4))
                    .stream().map(v -> v.getVillagerData().profession().unwrapKey().map(k -> k.identifier().getPath()).orElse("?")
                            + "@" + v.getVillagerData().level()).toList()));
            context.runOnClient(minecraft -> minecraft.particleEngine.clearParticles());
            context.takeScreenshot("steelworks_aldeoes");
            singleplayer.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                smith[0].setTradingPlayer(player);
                smith[0].openTradingScreen(player, smith[0].getDisplayName(), smith[0].getVillagerData().level());
            });
            context.waitTicks(5);
            // escala 2 em 427×240: a tela de 276×166 tem o canto em (75, 37); a lista desce três (as peças do nível 5 ficam
            // na sexta e na sétima linha) e o cursor vai no resultado da sexta (x 73, y 20 + 20 × 5 no canto da tela)
            context.getInput().setCursorPos(2 * (75 + 40), 2 * (37 + 80));
            context.getInput().scroll(-3);
            context.waitTicks(2);
            context.getInput().setCursorPos(2 * (75 + 73 + 8), 2 * (37 + 20 + 100 + 8));
            context.waitTicks(3);
            context.runOnClient(minecraft -> System.out.println("[8q] tela de trocas aberta: " + (minecraft.gui.screen()
                    instanceof net.minecraft.client.gui.screens.inventory.MerchantScreen) + "; trocas: "
                    + (minecraft.player.containerMenu instanceof net.minecraft.world.inventory.MerchantMenu menu ? menu.getOffers().stream()
                    .map(o -> net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(o.getResult().getItem()).getPath()).toList() : "?")));
            context.takeScreenshot("steelworks_tela_troca_espingardeiro");
            context.getInput().setCursorPos(0, 0);
            context.runOnClient(minecraft -> minecraft.player.closeContainer());
            context.waitTicks(3);
            singleplayer.getServer().runCommand("kill @e[type=minecraft:villager]");
            // a casa: no ar, a noroeste do palco; o bloco de encaixe vira ar como na aldeia
            singleplayer.getServer().runCommand("place template industrialnexus:village/houses/plains_engineer 440 199 205");
            singleplayer.getServer().runCommand("fill 440 199 205 449 209 213 minecraft:air replace minecraft:jigsaw");
            singleplayer.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                boolean turntable = false;
                for (BlockPos at : BlockPos.betweenClosed(440, 199, 205, 449, 209, 213))
                    turntable |= server.overworld().getBlockState(at).is(SWBlocks.TURNTABLE.get());
                System.out.println("[8q] casa do engenheiro posta, com o torno: " + turntable);
                var engineer = net.minecraft.world.entity.EntityTypes.VILLAGER.create(server.overworld(), net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
                engineer.setNoAi(true);
                engineer.setNoGravity(true);
                engineer.setVillagerData(engineer.getVillagerData().withProfession(server.registryAccess(), net.industrialnexus.steelworks.village.SWVillagers.ENGINEER).withLevel(3));
                engineer.snapTo(440.5, 200.0, 209.5, 90.0F, 0.0F);
                engineer.setYHeadRot(60.0F);
                engineer.setYBodyRot(90.0F);
                server.overworld().addFreshEntity(engineer);
            });
            singleplayer.getServer().runCommand("tp @a 431.5 202.5 219.5 233 8");
            context.waitTicks(20);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_casa_engenheiro");
            singleplayer.getServer().runCommand("fill 440 199 205 449 209 213 minecraft:air");
            singleplayer.getServer().runCommand("kill @e[type=minecraft:villager]");
            singleplayer.getServer().runCommand("kill @e[type=minecraft:item]");
            singleplayer.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
            });
            singleplayer.getServer().runCommand("tp @a 464.5 200 233.5 180 0");
            context.waitTicks(5);
            // fatia 8r: três lobos autômatos no mesmo piso, de frente para a câmara — à esquerda um domado de armadura,
            // no meio o que o item acabou de pôr (sentado, coleira tingida de azul), à direita um selvagem
            singleplayer.getServer().runOnServer(server -> {
                var level = server.overworld();
                var player = server.getPlayerList().getPlayers().getFirst();
                var robot = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.WOLF_VARIANT)
                        .getOrThrow(net.industrialnexus.steelworks.item.RobotWolfItem.VARIANT);
                BlockPos floor = new BlockPos(463, 199, 231);
                ItemStack item = new ItemStack(net.industrialnexus.steelworks.registry.SWItems.ROBOT_WOLF.get());
                item.useOn(new net.minecraft.world.item.context.UseOnContext(player, net.minecraft.world.InteractionHand.MAIN_HAND,
                        new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(floor).add(0, 0.5, 0), net.minecraft.core.Direction.UP, floor, false)));
                for (var placed : level.getEntitiesOfClass(net.minecraft.world.entity.animal.wolf.Wolf.class, new net.minecraft.world.phys.AABB(floor.above()).inflate(1))) {
                    placed.setNoAi(true);
                    placed.setInSittingPose(true);
                    placed.setComponent(net.minecraft.core.component.DataComponents.WOLF_COLLAR, net.minecraft.world.item.DyeColor.BLUE);
                    placed.snapTo(463.5, 200.0, 231.5, 0.0F, 0.0F);
                    placed.setYHeadRot(0.0F);
                    placed.setYBodyRot(0.0F);
                }
                for (int side = -1; side <= 1; side += 2) {
                    var wolf = net.minecraft.world.entity.EntityTypes.WOLF.create(level, net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
                    wolf.setNoAi(true);
                    wolf.setComponent(net.minecraft.core.component.DataComponents.WOLF_VARIANT, robot);
                    if (side < 0) {
                        wolf.tame(player);
                        wolf.setItemSlot(net.minecraft.world.entity.EquipmentSlot.BODY, new ItemStack(net.minecraft.world.item.Items.WOLF_ARMOR));
                    }
                    wolf.snapTo(463.5 + 1.6 * side, 200.0, 231.5, -20.0F * side, 0.0F);
                    wolf.setYHeadRot(-20.0F * side);
                    wolf.setYBodyRot(-20.0F * side);
                    level.addFreshEntity(wolf);
                }
            });
            singleplayer.getServer().runCommand("tp @a 463.5 200 234.4 180 20");
            context.waitTicks(20);
            singleplayer.getConnection().waitForChunksRender();
            context.runOnClient(minecraft -> System.out.println("[8r] lobos na cena: " + minecraft.level.getEntitiesOfClass(
                    net.minecraft.world.entity.animal.wolf.Wolf.class, new net.minecraft.world.phys.AABB(463.5, 200, 231.5, 463.5, 200, 231.5).inflate(3))
                    .stream().sorted(java.util.Comparator.comparingDouble(net.minecraft.world.entity.Entity::getX))
                    .map(w -> (net.industrialnexus.steelworks.item.RobotWolfItem.isRobot(w) ? "robot" : "outro")
                            + (w.isTame() ? "/domado" : "/selvagem") + (w.isInSittingPose() ? "/sentado" : "")
                            + (w.isWearingBodyArmor() ? "/armadura" : "")).toList()));
            // a fumaça que sobra da cena da torreta química passa por aqui; o clique sai sem ela
            context.runOnClient(minecraft -> minecraft.particleEngine.clearParticles());
            context.takeScreenshot("steelworks_lobos_automatos");
            singleplayer.getServer().runCommand("kill @e[type=minecraft:wolf]");
            // fatia 8s: três Fuzileiros no mesmo piso, de frente para a câmara — à esquerda à toa (o braço do canhão
            // erguido), no meio mirando, à direita comemorando; no pacífico o monstro some, então a dificuldade sobe só aqui
            net.minecraft.world.Difficulty[] difficulty = new net.minecraft.world.Difficulty[1];
            singleplayer.getServer().runOnServer(server -> {
                difficulty[0] = server.overworld().getDifficulty();
                server.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
                var level = server.overworld();
                for (int i = 0; i < 3; i++) {
                    var fusilier = net.industrialnexus.steelworks.registry.SWEntities.FUSILIER.get().create(level, net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
                    fusilier.snapTo(461.7 + 1.8 * i, 200.0, 231.5, 20.0F * (1 - i), 0.0F);
                    fusilier.finalizeSpawn(level, level.getCurrentDifficultyAt(fusilier.blockPosition()), net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED, null);
                    fusilier.setNoAi(true);
                    fusilier.setYHeadRot(20.0F * (1 - i));
                    fusilier.setYBodyRot(20.0F * (1 - i));
                    if (i == 1) fusilier.setAimingRailgun(true);
                    if (i == 2) fusilier.setCelebrating(true);
                    level.addFreshEntity(fusilier);
                }
            });
            // fora do piso da cena não há chão: a câmara fica no ar, voando, só nesta foto
            singleplayer.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
            });
            singleplayer.getServer().runCommand("tp @a 463.5 201 236.0 180 8");
            context.waitTicks(20);
            singleplayer.getConnection().waitForChunksRender();
            context.runOnClient(minecraft -> System.out.println("[8s] fuzileiros na cena: " + minecraft.level.getEntitiesOfClass(
                    net.industrialnexus.steelworks.entity.illager.Fusilier.class, new net.minecraft.world.phys.AABB(463.5, 200, 231.5, 463.5, 200, 231.5).inflate(3))
                    .stream().sorted(java.util.Comparator.comparingDouble(net.minecraft.world.entity.Entity::getX))
                    .map(f -> f.getArmPose() + "/" + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(f.getMainHandItem().getItem()).getPath()
                            + "/" + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(f.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).getItem()).getPath())
                    .toList()));
            context.runOnClient(minecraft -> minecraft.particleEngine.clearParticles());
            context.takeScreenshot("steelworks_fuzileiros");
            // e de costas: a mochila e o cabo até o canhão
            singleplayer.getServer().runOnServer(server -> {
                for (var f : server.overworld().getEntitiesOfClass(net.industrialnexus.steelworks.entity.illager.Fusilier.class,
                        new net.minecraft.world.phys.AABB(463.5, 200, 231.5, 463.5, 200, 231.5).inflate(3))) {
                    float yaw = 180.0F + (float) (f.getX() - 463.5) * 15.0F;
                    f.snapTo(f.getX(), f.getY(), f.getZ(), yaw, 0.0F);
                    f.setYHeadRot(yaw);
                    f.setYBodyRot(yaw);
                }
            });
            context.waitTicks(10);
            context.takeScreenshot("steelworks_fuzileiros_costas");
            singleplayer.getServer().runCommand("kill @e[type=industrialnexus:fusilier]");
            // fatia 8t: no mesmo piso, ainda voando — Comando de escudo erguido, Comando mirando o revólver, Baluarte de
            // escudo erguido (o lança-químicos na pose de sempre) e Baluarte comemorando (o lança-químicos para o alto)
            singleplayer.getServer().runOnServer(server -> {
                var level = server.overworld();
                float[] yaws = { 25.0F, 10.0F, -10.0F, -25.0F };
                for (int i = 0; i < 4; i++) {
                    var type = i < 2 ? net.industrialnexus.steelworks.registry.SWEntities.COMMANDO.get() : net.industrialnexus.steelworks.registry.SWEntities.BULWARK.get();
                    net.industrialnexus.steelworks.entity.illager.EngineerIllager mob = type.create(level, net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
                    mob.snapTo(461.1 + 1.6 * i, 200.0, 231.5, yaws[i], 0.0F);
                    mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED, null);
                    mob.setNoAi(true);
                    mob.setYHeadRot(yaws[i]);
                    mob.setYBodyRot(yaws[i]);
                    level.addFreshEntity(mob);
                    if (i == 0 || i == 2) mob.startUsingItem(net.minecraft.world.InteractionHand.OFF_HAND);
                    if (mob instanceof net.industrialnexus.steelworks.entity.illager.Commando commando && i == 1) commando.setAiming(true);
                    if (i == 3) mob.setCelebrating(true);
                }
            });
            context.waitTicks(20);
            singleplayer.getConnection().waitForChunksRender();
            context.runOnClient(minecraft -> System.out.println("[8t] comandos e baluartes na cena: " + minecraft.level.getEntitiesOfClass(
                    net.industrialnexus.steelworks.entity.illager.EngineerIllager.class, new net.minecraft.world.phys.AABB(463.5, 200, 231.5, 463.5, 200, 231.5).inflate(4))
                    .stream().sorted(java.util.Comparator.comparingDouble(net.minecraft.world.entity.Entity::getX))
                    .map(m -> m.getType().toShortString() + "/" + m.getArmPose() + (m.isBlocking() ? "/escudo" : "")
                            + (m instanceof net.industrialnexus.steelworks.entity.illager.Commando c && c.isAiming() ? "/mirando" : "")
                            + "/" + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(m.getMainHandItem().getItem()).getPath()
                            + "+" + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(m.getOffhandItem().getItem()).getPath())
                    .toList()));
            context.runOnClient(minecraft -> minecraft.particleEngine.clearParticles());
            context.takeScreenshot("steelworks_comandos_baluartes");
            // e de lado, todos virados para a direita da câmara: o braço esticado da mira e o escudo à frente
            singleplayer.getServer().runOnServer(server -> {
                for (var m : server.overworld().getEntitiesOfClass(net.industrialnexus.steelworks.entity.illager.EngineerIllager.class,
                        new net.minecraft.world.phys.AABB(463.5, 200, 231.5, 463.5, 200, 231.5).inflate(4))) {
                    m.snapTo(m.getX(), m.getY(), m.getZ(), -90.0F, 0.0F);
                    m.setYHeadRot(-90.0F);
                    m.setYBodyRot(-90.0F);
                }
            });
            context.waitTicks(10);
            context.takeScreenshot("steelworks_comandos_baluartes_lado");
            singleplayer.getServer().runCommand("kill @e[type=industrialnexus:commando]");
            singleplayer.getServer().runCommand("kill @e[type=industrialnexus:bulwark]");
            singleplayer.getServer().runCommand("kill @e[type=minecraft:item]");
            singleplayer.getServer().runOnServer(server -> server.setDifficulty(difficulty[0], true));
            singleplayer.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
            });
            singleplayer.getServer().runCommand("tp @a 464.5 200 233.5 180 0");
            context.waitTicks(5);
            // e na prancheta: deitada sobre a mesa, e a tela com a casa da ponta e as três de melhoria
            ItemStack[] benchTool = new ItemStack[1];
            singleplayer.getServer().runOnServer(server -> {
                var bench = (WorkbenchBlockEntity) server.overworld().getBlockEntity(WORKBENCH);
                benchTool[0] = bench.inventory().getItem(0).copy();
                bench.inventory().setItem(0, drillForShot());
                bench.setChanged();
                server.overworld().sendBlockUpdated(WORKBENCH, bench.getBlockState(), bench.getBlockState(), 3);
            });
            singleplayer.getServer().runCommand("tp @a -4.0 201.5 -9.0 0 32");
            context.waitTicks(5);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_furadeira_na_prancheta");
            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .openMenu((WorkbenchBlockEntity) server.overworld().getBlockEntity(WORKBENCH)));
            context.waitTicks(5);
            context.takeScreenshot("steelworks_tela_prancheta_furadeira");
            context.runOnClient(minecraft -> minecraft.player.closeContainer());
            context.waitTicks(3);
            singleplayer.getServer().runOnServer(server -> {
                var bench = (WorkbenchBlockEntity) server.overworld().getBlockEntity(WORKBENCH);
                bench.inventory().setItem(0, upgradedDrillForShot(server.overworld()));
                bench.setChanged();
                server.getPlayerList().getPlayers().getFirst().openMenu(bench);
            });
            context.waitTicks(5);
            context.takeScreenshot("steelworks_tela_prancheta_melhorias");
            context.runOnClient(minecraft -> minecraft.player.closeContainer());
            context.waitTicks(3);
            // fatia 8e: a serra com a aljava: a lâmina vai para o lado e as duas reservas aparecem
            singleplayer.getServer().runOnServer(server -> {
                var bench = (WorkbenchBlockEntity) server.overworld().getBlockEntity(WORKBENCH);
                bench.inventory().setItem(0, buzzsawForShot(server.overworld()));
                bench.setChanged();
                server.getPlayerList().getPlayers().getFirst().openMenu(bench);
            });
            context.waitTicks(5);
            context.takeScreenshot("steelworks_tela_prancheta_serra");
            context.runOnClient(minecraft -> minecraft.player.closeContainer());
            context.waitTicks(3);
            // fatia 8m: o protetor de ouvido na prancheta: sem as entradas, as sete caixinhas (discos desmarcado) e o limiar
            singleplayer.getServer().runOnServer(server -> {
                var bench = (WorkbenchBlockEntity) server.overworld().getBlockEntity(WORKBENCH);
                ItemStack muffs = redEarmuffs();
                SWItems.EARMUFFS.get().applyOption(muffs, "record", false);
                bench.inventory().setItem(0, muffs);
                bench.setChanged();
                server.getPlayerList().getPlayers().getFirst().openMenu(bench);
            });
            context.waitTicks(5);
            context.takeScreenshot("steelworks_tela_prancheta_protetor");
            context.runOnClient(minecraft -> minecraft.player.closeContainer());
            context.waitTicks(3);
            singleplayer.getServer().runOnServer(server -> {
                var bench = (WorkbenchBlockEntity) server.overworld().getBlockEntity(WORKBENCH);
                bench.inventory().setItem(0, benchTool[0]);
                bench.setChanged();
            });
            for (int i = 0; i < steelTools.length; i++) {
                singleplayer.getServer().runCommand("item replace entity @a hotbar." + i + " with air");
            }
            context.getInput().setCursorPos(0, 0);
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            context.waitTicks(2);
            // fatia 7g: a prancheta automática trabalhando, com três peças na esteira, e a tela dela
            singleplayer.getServer().runCommand("tp @a 10.5 203.5 127.5 180 25");
            for (int i = 0; i < 10; i++) {
                singleplayer.getServer().runOnServer(SteelworksClientTest::chargeWorkbench);
                context.waitTicks(20);
            }
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_prancheta_automatica");
            singleplayer.getServer().runCommand("tp @a 13.5 203.2 125.5 143 22");
            context.waitTicks(4);
            singleplayer.getConnection().waitForChunksRender();
            context.takeScreenshot("steelworks_prancheta_automatica_perto");
            singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .openMenu((net.industrialnexus.steelworks.block.entity.AutomatedWorkbenchBlockEntity) server.overworld().getBlockEntity(AUTOMATED_WORKBENCH)));
            context.waitTicks(5);
            context.takeScreenshot("steelworks_tela_prancheta_automatica");
            context.runOnClient(minecraft -> minecraft.setScreenAndShow(null));
            context.waitTicks(3);
            context.runOnClient(minecraft -> { if (minecraft.gui.hud.isHidden()) minecraft.gui.hud.toggle(); });
        }
    }

    /**
     * Fatia 5a: pilares de pedra ao sul, com os conectores em cima e os fios entre eles. BT em z = 14 (com relés
     * presos nos lados dos pilares e fio isolado), MT em z = 16, AT em z = 18 passando por um relé no meio, e os
     * estruturais em z = 20.
     */
    private static void buildWires(ServerLevel level) {
        for (int x = -7; x <= 7; x++) {
            for (int z = 11; z <= 23; z++) level.setBlock(new BlockPos(x, 199, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        }
        BlockPos lvA = post(level, -5, 14, 2, ConnectorKind.LV), lvB = post(level, 3, 14, 2, ConnectorKind.LV);
        link(level, WireType.COPPER, lvA, lvB);
        BlockPos relayA = side(level, new BlockPos(-4, 200, 14), Direction.WEST, ConnectorKind.LV_RELAY);
        BlockPos relayB = side(level, new BlockPos(2, 200, 14), Direction.EAST, ConnectorKind.LV_RELAY);
        link(level, WireType.COPPER_INSULATED, relayA, relayB);
        BlockPos mvA = post(level, -5, 16, 3, ConnectorKind.MV), mvB = post(level, 3, 16, 3, ConnectorKind.MV);
        link(level, WireType.ELECTRUM, mvA, mvB);
        BlockPos mvRelayA = side(level, new BlockPos(-4, 201, 16), Direction.WEST, ConnectorKind.MV_RELAY);
        BlockPos mvRelayB = side(level, new BlockPos(2, 201, 16), Direction.EAST, ConnectorKind.MV_RELAY);
        link(level, WireType.ELECTRUM_INSULATED, mvRelayA, mvRelayB);
        BlockPos hvA = post(level, -5, 18, 4, ConnectorKind.HV), hvRelay = post(level, -1, 18, 4, ConnectorKind.HV_RELAY);
        BlockPos hvB = post(level, 3, 18, 4, ConnectorKind.HV);
        link(level, WireType.STEEL, hvA, hvRelay);
        link(level, WireType.STEEL, hvRelay, hvB);
        BlockPos sA = post(level, -5, 20, 3, ConnectorKind.STRUCTURAL), sMid = post(level, -1, 20, 3, ConnectorKind.STRUCTURAL);
        BlockPos sB = post(level, 3, 20, 3, ConnectorKind.STRUCTURAL);
        link(level, WireType.ROPE, sA, sMid);
        link(level, WireType.STRUCTURAL_STEEL, sMid, sB);
        buildTransformers(level);
        buildBreakers(level);
    }

    /**
     * Fatia 5b, disjuntores: parede de pedra em z = 40 com três disjuntores na face sul (desligado, ligado e o de
     * redstone, no giro que o IE dá na parede), ligados em fila por fio de cobre entre dois pilares de BT, e um de
     * alavanca no chão, girado, à frente.
     */
    private static void buildBreakers(ServerLevel level) {
        for (int x = -7; x <= 7; x++) {
            for (int z = 35; z <= 48; z++) level.setBlock(new BlockPos(x, 199, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
            if (Math.abs(x) <= 5) for (int y = 200; y <= 202; y++) level.setBlock(new BlockPos(x, y, 40), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        }
        BlockPos off = breaker(level, SWBlocks.BREAKER_SWITCH.get(), new BlockPos(-4, 201, 41), Direction.NORTH, 2, false);
        BlockPos on = breaker(level, SWBlocks.BREAKER_SWITCH.get(), new BlockPos(-1, 201, 41), Direction.NORTH, 2, true);
        BlockPos redstone = breaker(level, SWBlocks.REDSTONE_BREAKER.get(), new BlockPos(3, 201, 41), Direction.NORTH, 2, true);
        breaker(level, SWBlocks.BREAKER_SWITCH.get(), new BlockPos(1, 200, 44), Direction.DOWN, 1, false);
        BlockPos west = post(level, -7, 44, 2, ConnectorKind.LV), east = post(level, 7, 44, 2, ConnectorKind.LV);
        linkPoints(level, WireType.COPPER, new ConnectionPoint(west, 0), new ConnectionPoint(off, 0));
        linkPoints(level, WireType.COPPER, new ConnectionPoint(off, 1), new ConnectionPoint(on, 0));
        linkPoints(level, WireType.COPPER, new ConnectionPoint(on, 1), new ConnectionPoint(redstone, 0));
        linkPoints(level, WireType.COPPER, new ConnectionPoint(redstone, 1), new ConnectionPoint(east, 0));
        // capacitores: de BT como de fábrica, de MT com entrada ao sul e nada em cima, de AT com saída ao sul e em cima
        level.setBlock(new BlockPos(-5, 200, 45), SWBlocks.CAPACITOR_LV.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(-3, 200, 45), SWBlocks.CAPACITOR_MV.get().defaultBlockState()
                .setValue(CapacitorBlock.SIDES.get(Direction.SOUTH), CapacitorBlock.SideConfig.INPUT)
                .setValue(CapacitorBlock.SIDES.get(Direction.UP), CapacitorBlock.SideConfig.NONE), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(-1, 200, 45), SWBlocks.CAPACITOR_HV.get().defaultBlockState()
                .setValue(CapacitorBlock.SIDES.get(Direction.SOUTH), CapacitorBlock.SideConfig.OUTPUT)
                .setValue(CapacitorBlock.SIDES.get(Direction.UP), CapacitorBlock.SideConfig.OUTPUT), Block.UPDATE_ALL);
        // o criativo como de fábrica (saída em todas as faces), com a de cima trocada para entrada
        level.setBlock(new BlockPos(1, 200, 45), SWBlocks.CAPACITOR_CREATIVE.get().defaultBlockState()
                .setValue(CapacitorBlock.SIDES.get(Direction.UP), CapacitorBlock.SideConfig.INPUT), Block.UPDATE_ALL);
        buildMills(level);
    }

    /**
     * Fatia 6b, em z = 60: o moinho de vento a oeste, virado para o sul, com oito velas e o dínamo atrás num pilar; a
     * roda d'água a leste, também virada para o sul, sobre um canal de pedra em y = 200 que corre para leste por baixo
     * dela (roda de peito), com o dínamo atrás do centro.
     */
    private static void buildMills(ServerLevel level) {
        for (int x = -14; x <= 12; x++) {
            for (int z = 50; z <= 82; z++) level.setBlock(new BlockPos(x, 199, z), Blocks.GRASS_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
        }
        BlockPos windmill = new BlockPos(-6, 207, 60);
        for (int y = 200; y < 207; y++) level.setBlock(new BlockPos(-6, y, 59), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(windmill.north(), SWBlocks.DYNAMO.get().defaultBlockState().setValue(DynamoBlock.FACING, Direction.SOUTH), Block.UPDATE_ALL);
        level.setBlock(windmill, SWBlocks.WINDMILL.get().defaultBlockState().setValue(WindmillBlock.FACING, Direction.SOUTH), Block.UPDATE_ALL);
        if (level.getBlockEntity(windmill) instanceof WindmillBlockEntity mill) {
            for (int i = 0; i < WindmillBlockEntity.MAX_SAILS; i++) mill.addSail();
            mill.recompute();
        }
        // canal: fundo em y = 199 (pedra), paredes de pedra em z = 59 e 61, a fonte na ponta oeste
        for (int x = 0; x <= 11; x++) {
            level.setBlock(new BlockPos(x, 199, 60), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(new BlockPos(x, 200, 59), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(new BlockPos(x, 200, 61), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_ALL);
        }
        level.setBlock(new BlockPos(0, 200, 60), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_ALL);
        BlockPos wheel = new BlockPos(5, 203, 60);
        BlockState state = SWBlocks.WATERMILL.get().defaultBlockState().setValue(WatermillBlock.FACING, Direction.SOUTH);
        level.setBlock(wheel, state, Block.UPDATE_ALL);
        state.getBlock().setPlacedBy(level, wheel, state, null, net.minecraft.world.item.ItemStack.EMPTY);
        for (int y = 200; y < 203; y++) level.setBlock(new BlockPos(5, y, 58), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(5, 203, 59), SWBlocks.DYNAMO.get().defaultBlockState().setValue(DynamoBlock.FACING, Direction.SOUTH), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(1, 200, 60), Blocks.WATER.defaultBlockState(), Block.UPDATE_ALL);
        buildHeat(level);
        buildDeco(level);
        buildCrusher(level);
        buildStorage(level);
        buildConveyors(level);
        buildPress(level);
        buildSawmill(level);
        buildLightningRod(level);
        buildAutomatedWorkbench(level);
        buildFluids(level);
        buildSqueezer(level);
        buildFermenter(level);
        buildRefinery(level);
        buildDieselGenerator(level);
        buildMixer(level);
        buildPump(level);
        buildBottling(level);
        buildArcFurnace(level);
        buildAssembler(level);
        buildMinerals(level);
        buildExcavator(level);
        buildObserver(level);
        buildCloches(level);
        buildRedstoneWires(level);
        buildRedstoneLogic(level);
        buildLogicCircuits(level);
        buildMachineInterface(level);
        buildRadioTowers(level);
        buildCrates(level);
        buildCatwalks(level);
        buildShelf(level);
        buildFeedthroughs(level);
        buildMinecarts(level);
        buildTurntables(level);
        buildRouter(level);
        buildFluidRouter(level);
        buildBatcher(level);
        buildChutes(level);
        buildHatch(level);
        buildValve(level);
        buildCurtains(level);
        buildChargers(level);
        buildMagnet(level);
        buildLanterns(level);
        buildRazorWire(level);
        buildTeslaCoil(level);
        buildLifts(level);
        buildExtractors(level);
        buildStoneDeco(level);
        buildTreatedWood(level);
        buildWallmounts(level);
        buildPosts(level);
        buildMiscDeco(level);
        buildSigns(level);
        buildMine(level);
        buildBlueprintShelves(level);
        buildStructuralArms(level);
        buildPostTransformers(level);
        buildCurrentTransformer(level);
        buildBalloons(level);
        buildDyedConveyors(level);
        buildCoveredConveyors(level);
    }

    /**
     * Fatia 7bm, num piso de x 440–452, z 222–236: seis esteiras para o leste em z 226, cobertas de andaime de aço,
     * andaime de aço gradeado, andaime de alumínio, andaime de madeira tratada, vidro e vidro verde-limão; em z 229 a
     * vertical (para o sul), a divisora, a extratora e a soltadora, cobertas; em z 232 uma rampa coberta subindo para
     * uma esteira coberta no alto.
     */
    private static void buildCoveredConveyors(ServerLevel level) {
        for (int x = 440; x <= 452; x++) for (int z = 222; z <= 236; z++) level.setBlock(new BlockPos(x, 199, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        var facing = net.industrialnexus.steelworks.block.conveyor.ConveyorBlock.FACING;
        var slope = net.industrialnexus.steelworks.block.conveyor.ConveyorBlock.SLOPE;
        Block steel = SWBlocks.SCAFFOLDING.get("steel_scaffolding").get();
        java.util.Map<BlockPos, BlockState> belts = new java.util.LinkedHashMap<>();
        java.util.Map<BlockPos, Block> covers = new java.util.HashMap<>();
        Block[] row = {steel, SWBlocks.SCAFFOLDING.get("steel_scaffolding_grate").get(), SWBlocks.SCAFFOLDING.get("aluminum_scaffolding").get(),
                SWBlocks.TREATED_SCAFFOLD.get(), Blocks.GLASS, Blocks.STAINED_GLASS.lime()};
        BlockState east = SWBlocks.CONVEYOR_BASIC.get().defaultBlockState().setValue(facing, Direction.EAST);
        for (int i = 0; i < row.length; i++) {
            belts.put(new BlockPos(442 + i, 200, 226), east);
            covers.put(new BlockPos(442 + i, 200, 226), row[i]);
        }
        Block[] kinds = {SWBlocks.CONVEYOR_VERTICAL.get(), SWBlocks.CONVEYOR_SPLITTER.get(), SWBlocks.CONVEYOR_EXTRACT.get(), SWBlocks.CONVEYOR_DROPPER.get()};
        Block[] kindCovers = {steel, SWBlocks.SCAFFOLDING.get("aluminum_scaffolding_grate").get(), Blocks.GLASS, steel};
        for (int i = 0; i < kinds.length; i++) {
            BlockPos pos = new BlockPos(442 + 2 * i, 200, 229);
            belts.put(pos, kinds[i].defaultBlockState().setValue(facing, kinds[i] == SWBlocks.CONVEYOR_VERTICAL.get() ? Direction.SOUTH : Direction.EAST));
            covers.put(pos, kindCovers[i]);
        }
        belts.put(new BlockPos(442, 200, 232), east.setValue(slope, net.industrialnexus.steelworks.block.conveyor.ConveyorBlock.Slope.UP));
        belts.put(new BlockPos(443, 201, 232), east);
        covers.put(new BlockPos(442, 200, 232), steel);
        covers.put(new BlockPos(443, 201, 232), steel);
        level.setBlock(new BlockPos(443, 200, 232), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_ALL);
        belts.forEach((pos, state) -> level.setBlock(pos, state, Block.UPDATE_ALL));
        belts.keySet().forEach(pos -> {
            BlockState state = level.getBlockState(pos);
            var block = (net.industrialnexus.steelworks.block.conveyor.ConveyorBlock) state.getBlock();
            level.setBlock(pos, block.withWalls(state, level, pos), Block.UPDATE_ALL);
            ((net.industrialnexus.steelworks.block.conveyor.ConveyorBlockEntity) level.getBlockEntity(pos)).setCover(covers.get(pos));
        });
    }

    /**
     * Fatia 7bl, num piso de x 426–438, z 222–236: seis esteiras para o leste em z 226 (vermelha, laranja, amarela,
     * verde-limão, azul e roxa); em z 229 a de redstone, a vertical, a divisora, a extratora e a soltadora, cada uma
     * de uma cor; em z 232 uma rampa amarela subindo para uma esteira amarela no alto.
     */
    private static void buildDyedConveyors(ServerLevel level) {
        for (int x = 426; x <= 438; x++) for (int z = 222; z <= 236; z++) level.setBlock(new BlockPos(x, 199, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        var facing = net.industrialnexus.steelworks.block.conveyor.ConveyorBlock.FACING;
        var slope = net.industrialnexus.steelworks.block.conveyor.ConveyorBlock.SLOPE;
        java.util.Map<BlockPos, BlockState> belts = new java.util.LinkedHashMap<>();
        java.util.Map<BlockPos, net.minecraft.world.item.DyeColor> colours = new java.util.HashMap<>();
        net.minecraft.world.item.DyeColor[] row = {net.minecraft.world.item.DyeColor.RED, net.minecraft.world.item.DyeColor.ORANGE,
                net.minecraft.world.item.DyeColor.YELLOW, net.minecraft.world.item.DyeColor.LIME, net.minecraft.world.item.DyeColor.BLUE,
                net.minecraft.world.item.DyeColor.PURPLE};
        BlockState east = SWBlocks.CONVEYOR_BASIC.get().defaultBlockState().setValue(facing, Direction.EAST);
        for (int i = 0; i < row.length; i++) {
            belts.put(new BlockPos(428 + i, 200, 226), east);
            colours.put(new BlockPos(428 + i, 200, 226), row[i]);
        }
        Block[] kinds = {SWBlocks.CONVEYOR_REDSTONE.get(), SWBlocks.CONVEYOR_VERTICAL.get(), SWBlocks.CONVEYOR_SPLITTER.get(),
                SWBlocks.CONVEYOR_EXTRACT.get(), SWBlocks.CONVEYOR_DROPPER.get()};
        net.minecraft.world.item.DyeColor[] kindColours = {net.minecraft.world.item.DyeColor.MAGENTA, net.minecraft.world.item.DyeColor.CYAN,
                net.minecraft.world.item.DyeColor.PINK, net.minecraft.world.item.DyeColor.LIGHT_BLUE, net.minecraft.world.item.DyeColor.GREEN};
        for (int i = 0; i < kinds.length; i++) {
            BlockPos pos = new BlockPos(428 + 2 * i, 200, 229);
            belts.put(pos, kinds[i].defaultBlockState().setValue(facing, kinds[i] == SWBlocks.CONVEYOR_VERTICAL.get() ? Direction.SOUTH : Direction.EAST));
            colours.put(pos, kindColours[i]);
        }
        belts.put(new BlockPos(428, 200, 232), east.setValue(slope, net.industrialnexus.steelworks.block.conveyor.ConveyorBlock.Slope.UP));
        belts.put(new BlockPos(429, 201, 232), east);
        colours.put(new BlockPos(428, 200, 232), net.minecraft.world.item.DyeColor.YELLOW);
        colours.put(new BlockPos(429, 201, 232), net.minecraft.world.item.DyeColor.YELLOW);
        level.setBlock(new BlockPos(429, 200, 232), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_ALL);
        belts.forEach((pos, state) -> level.setBlock(pos, state, Block.UPDATE_ALL));
        belts.keySet().forEach(pos -> {
            BlockState state = level.getBlockState(pos);
            var block = (net.industrialnexus.steelworks.block.conveyor.ConveyorBlock) state.getBlock();
            level.setBlock(pos, block.withWalls(state, level, pos), Block.UPDATE_ALL);
            ((net.industrialnexus.steelworks.block.conveyor.ConveyorBlockEntity) level.getBlockEntity(pos)).setDye(colours.get(pos));
        });
    }

    /**
     * Fatia 7bk, num piso de x 412–424, z 222–236: um balão de faixas em pé vermelho e amarelo em (415, 203, 227),
     * um de faixas deitadas azul e branco em (418, 204, 227) e um sem tinta em (421, 202, 227). Os dois primeiros presos
     * por corda a conectores estruturais em pilares de pedra ao sul.
     */
    private static void buildBalloons(ServerLevel level) {
        for (int x = 412; x <= 424; x++) for (int z = 222; z <= 236; z++) level.setBlock(new BlockPos(x, 199, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        BlockPos[] balloons = {new BlockPos(415, 203, 227), new BlockPos(418, 204, 227), new BlockPos(421, 202, 227)};
        for (BlockPos pos : balloons) level.setBlock(pos, SWBlocks.BALLOON.get().defaultBlockState(), Block.UPDATE_ALL);
        var red = (net.industrialnexus.steelworks.block.entity.BalloonBlockEntity) level.getBlockEntity(balloons[0]);
        red.dye(0, net.minecraft.world.item.DyeColor.RED);
        red.dye(1, net.minecraft.world.item.DyeColor.YELLOW);
        var blue = (net.industrialnexus.steelworks.block.entity.BalloonBlockEntity) level.getBlockEntity(balloons[1]);
        blue.dye(0, net.minecraft.world.item.DyeColor.BLUE);
        blue.dye(1, net.minecraft.world.item.DyeColor.WHITE);
        blue.toggleStyle();
        for (int i = 0; i < 2; i++) {
            BlockPos pillar = balloons[i].atY(200).south(3);
            level.setBlock(pillar, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
            BlockPos connector = side(level, pillar.above(), Direction.DOWN, ConnectorKind.STRUCTURAL);
            wireBetween(level, WireType.ROPE, balloons[i], 0, connector, 0);
        }
    }

    /**
     * Fatia 7bj, num piso de x 400–410, z 222–234: o transformador de corrente em (405, 200, 227), de frente para o sul,
     * entre dois pilares de pedra com conectores de BT (x 401 e 409); cobre de cada conector até um lado do alto. Do
     * lado leste, um comparador encostado na base.
     */
    private static void buildCurrentTransformer(ServerLevel level) {
        for (int x = 400; x <= 410; x++) for (int z = 222; z <= 234; z++) level.setBlock(new BlockPos(x, 199, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        BlockPos meter = new BlockPos(405, 200, 227);
        BlockState state = SWBlocks.CURRENT_TRANSFORMER.get().defaultBlockState()
                .setValue(net.industrialnexus.steelworks.block.CurrentTransformerBlock.FACING, Direction.SOUTH);
        level.setBlock(meter, state, Block.UPDATE_ALL);
        level.setBlock(meter.above(), state.setValue(net.industrialnexus.steelworks.block.CurrentTransformerBlock.DUMMY, true), Block.UPDATE_ALL);
        BlockPos[] connectors = new BlockPos[2];
        int[] xs = {409, 401};
        for (int i = 0; i < 2; i++) {
            for (int y = 200; y <= 201; y++) level.setBlock(new BlockPos(xs[i], y, 227), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
            connectors[i] = side(level, new BlockPos(xs[i], 202, 227), Direction.DOWN, ConnectorKind.LV);
            // virado para o sul, o ponto 0 é o do leste e o 1 o do oeste
            wireBetween(level, WireType.COPPER, meter, i, connectors[i], 0);
        }
        level.setBlock(meter.east(), Blocks.COMPARATOR.defaultBlockState()
                .setValue(net.minecraft.world.level.block.ComparatorBlock.FACING, Direction.WEST), Block.UPDATE_ALL); // lê o que fica a oeste
    }

    /**
     * Fatia 7bi, num piso de x 386–398, z 222–236: postes de aço em x 388 e 396 (z 228), cada um com um transformador
     * de MT pendurado do lado de dentro, na parte 2; eletro entre os isoladores de cima, e cobre do de baixo até um
     * conector de BT: o do oeste num pilar de pedra ao sul, o do leste num pilar ao norte.
     */
    private static void buildPostTransformers(ServerLevel level) {
        for (int x = 386; x <= 398; x++) for (int z = 222; z <= 236; z++) level.setBlock(new BlockPos(x, 199, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        var slave = net.industrialnexus.steelworks.block.deco.PostBlock.POST_SLAVE;
        BlockPos[] hung = {new BlockPos(389, 202, 228), new BlockPos(395, 202, 228)};
        Direction[] toPost = {Direction.WEST, Direction.EAST};
        for (int i = 0; i < 2; i++) {
            BlockPos base = hung[i].relative(toPost[i]).atY(200);
            for (int y = 0; y <= 3; y++) level.setBlock(base.above(y), SWBlocks.STEEL_POST.get().defaultBlockState().setValue(slave, y), Block.UPDATE_ALL);
            level.setBlock(hung[i], SWBlocks.POST_TRANSFORMER.get().defaultBlockState()
                    .setValue(net.industrialnexus.steelworks.block.PostTransformerBlock.FACING, toPost[i]), Block.UPDATE_ALL);
        }
        BlockPos lvWest = side(level, new BlockPos(391, 201, 232), Direction.DOWN, ConnectorKind.LV);
        BlockPos lvEast = side(level, new BlockPos(393, 202, 224), Direction.DOWN, ConnectorKind.LV);
        level.setBlock(lvWest.below(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(lvEast.below(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(lvEast.below(2), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        wireBetween(level, WireType.ELECTRUM, hung[0], 0, hung[1], 0);
        wireBetween(level, WireType.COPPER, hung[0], 1, lvWest, 0);
        wireBetween(level, WireType.COPPER, hung[1], 1, lvEast, 0);
    }

    private static final BlockPos SKYHOOK_WEST = new BlockPos(458, 206, 229);
    private static final BlockPos SKYHOOK_EAST = new BlockPos(470, 206, 229);

    /**
     * Fatia 8j, num piso de x 456–472, z 224–234: dois postes, de tijolo de pedra a oeste e de tronco a leste, com um
     * conector de BT no alto de cada, ligados por um fio de cobre de 12 blocos.
     */
    private static void buildSkyhookLine(ServerLevel level) {
        for (int x = 456; x <= 472; x++) for (int z = 224; z <= 234; z++) level.setBlock(new BlockPos(x, 199, z), Blocks.GRASS_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
        for (int y = 200; y < 206; y++) {
            level.setBlock(new BlockPos(SKYHOOK_WEST.getX(), y, 229), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_CLIENTS);
            level.setBlock(new BlockPos(SKYHOOK_EAST.getX(), y, 229), Blocks.OAK_LOG.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        for (BlockPos pos : List.of(SKYHOOK_WEST, SKYHOOK_EAST)) {
            level.setBlock(pos, SWBlocks.CONNECTORS.get(ConnectorKind.LV).get().defaultBlockState()
                    .setValue(ConnectorBlock.FACING, net.minecraft.core.Direction.DOWN), Block.UPDATE_CLIENTS);
        }
        if (WireNetwork.get(level).at(new ConnectionPoint(SKYHOOK_WEST, 0)).isEmpty()) {
            wireBetween(level, WireType.COPPER, SKYHOOK_WEST, 0, SKYHOOK_EAST, 0);
        }
    }

    /** Um fio entre dois pontos quaisquer (conector, transformador), com os deslocamentos de cada lado. */
    private static void wireBetween(ServerLevel level, WireType type, BlockPos a, int indexA, BlockPos b, int indexB) {
        var entityA = (net.industrialnexus.steelworks.wire.WireConnectable) level.getBlockEntity(a);
        var entityB = (net.industrialnexus.steelworks.wire.WireConnectable) level.getBlockEntity(b);
        ConnectionPoint pointA = new ConnectionPoint(a, indexA), pointB = new ConnectionPoint(b, indexB);
        WireNetwork.get(level).add(new Connection(type, pointA, pointB, entityA.connectionOffset(pointA, pointB, type),
                entityB.connectionOffset(pointB, pointA, type)));
    }

    /**
     * Fatia 7bh, num piso de x 364–382, z 222–238: uma rampa de quatro braços de aço (x 368, z 233 a 230) subindo para o
     * norte até uma plataforma de pedra, uma de dois de alumínio ao lado, uma de quatro de aço pendurada numa viga em
     * y 204 e, soltos, um braço de cada virado para leste.
     */
    private static void buildStructuralArms(ServerLevel level) {
        for (int x = 364; x <= 382; x++) for (int z = 222; z <= 238; z++) level.setBlock(new BlockPos(x, 199, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        for (int x = 366; x <= 372; x++) for (int z = 224; z <= 229; z++) level.setBlock(new BlockPos(x, 200, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        for (int z = 229; z <= 234; z++) level.setBlock(new BlockPos(375, 204, z), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(new BlockPos(375, 203, 229), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_CLIENTS);
        for (int z = 233; z >= 230; z--) {
            arm(level, SWBlocks.STEEL_SLOPE.get(), new BlockPos(368, 200, z), net.minecraft.core.Direction.NORTH, false);
            arm(level, SWBlocks.STEEL_SLOPE.get(), new BlockPos(375, 203, z), net.minecraft.core.Direction.NORTH, true);
        }
        arm(level, SWBlocks.ALUMINUM_SLOPE.get(), new BlockPos(370, 200, 231), net.minecraft.core.Direction.NORTH, false);
        arm(level, SWBlocks.ALUMINUM_SLOPE.get(), new BlockPos(370, 200, 230), net.minecraft.core.Direction.NORTH, false);
        arm(level, SWBlocks.STEEL_SLOPE.get(), new BlockPos(378, 200, 233), net.minecraft.core.Direction.EAST, false);
        arm(level, SWBlocks.ALUMINUM_SLOPE.get(), new BlockPos(378, 200, 235), net.minecraft.core.Direction.EAST, false);
    }

    /** Um braço estrutural, com os vizinhos avisados para a rampa se juntar. */
    private static void arm(ServerLevel level, Block block, BlockPos pos, net.minecraft.core.Direction facing, boolean ceiling) {
        level.setBlock(pos, block.defaultBlockState().setValue(net.industrialnexus.steelworks.block.StructuralArmBlock.FACING, facing)
                .setValue(net.industrialnexus.steelworks.block.StructuralArmBlock.CEILING, ceiling), Block.UPDATE_ALL);
    }

    /**
     * Fatia 7bf, num piso de x 350–362, z 222–234: uma parede de tijolos em z 224 com três estantes de plantas presas nela
     * (cheia, pela metade e vazia, de oeste para leste) e, no chão, uma deitada virada para cima e uma de pé virada para leste.
     */
    private static void buildBlueprintShelves(ServerLevel level) {
        for (int x = 350; x <= 362; x++) for (int z = 222; z <= 234; z++) level.setBlock(new BlockPos(x, 199, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        for (int x = 351; x <= 361; x++) for (int y = 200; y <= 203; y++) level.setBlock(new BlockPos(x, y, 224), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_CLIENTS);
        String[] kinds = net.industrialnexus.steelworks.item.BlueprintItem.CATEGORIES.toArray(String[]::new);
        shelf(level, new BlockPos(352, 201, 225), net.minecraft.core.Direction.SOUTH, kinds, 0, 1, 2, 3, 4, 5, 6, 7, 8);
        shelf(level, new BlockPos(354, 201, 225), net.minecraft.core.Direction.SOUTH, kinds, 0, 2, 4, 7);
        shelf(level, new BlockPos(356, 201, 225), net.minecraft.core.Direction.SOUTH, kinds);
        shelf(level, new BlockPos(358, 200, 229), net.minecraft.core.Direction.UP, kinds, 0, 4, 8);
        shelf(level, new BlockPos(360, 200, 228), net.minecraft.core.Direction.EAST, kinds, 1, 3, 5);
    }

    /** Uma estante virada para {@code facing}, com plantas das categorias em rodízio nas vagas {@code slots}. */
    private static void shelf(ServerLevel level, BlockPos pos, net.minecraft.core.Direction facing, String[] kinds, int... slots) {
        level.setBlock(pos, SWBlocks.BLUEPRINT_SHELF.get().defaultBlockState().setValue(net.industrialnexus.steelworks.block.BlueprintShelfBlock.FACING, facing),
                Block.UPDATE_CLIENTS);
        if (!(level.getBlockEntity(pos) instanceof net.industrialnexus.steelworks.block.entity.BlueprintShelfBlockEntity shelf)) return;
        for (int i = 0; i < slots.length; i++) {
            // a vaga do meio da segunda estante (a da mira) leva os moldes
            String kind = slots[i] == 4 ? "molds" : kinds[i % kinds.length];
            shelf.put(slots[i], net.industrialnexus.steelworks.item.BlueprintItem.typed(net.industrialnexus.steelworks.registry.SWItems.BLUEPRINT.get(), kind));
        }
    }

    /** O centro do cubo de pedra da fatia 7be, no fundo do furo que vai até a face sul. */
    private static final BlockPos MINE_CENTER = new BlockPos(334, 206, 232);

    /**
     * Fatia 7be, num piso de x 323–345, z 222–252: um cubo de pedra de 15 (x 327–341, y 199–213, z 225–239) com um furo
     * reto do centro até a face sul, e um barril de pólvora ao lado de um barril de madeira.
     */
    private static void buildMine(ServerLevel level) {
        for (int x = 323; x <= 345; x++) for (int z = 222; z <= 252; z++) level.setBlock(new BlockPos(x, 199, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        for (int x = 327; x <= 341; x++) {
            for (int y = 199; y <= 213; y++) {
                for (int z = 225; z <= 239; z++) {
                    boolean hole = x == MINE_CENTER.getX() && y == MINE_CENTER.getY() && z >= MINE_CENTER.getZ();
                    level.setBlock(new BlockPos(x, y, z), (hole ? Blocks.AIR : Blocks.STONE).defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
        level.setBlock(new BlockPos(325, 200, 241), SWBlocks.GUNPOWDER_BARREL.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(new BlockPos(324, 200, 241), SWBlocks.WOODEN_BARREL.get().defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    /**
     * Fatia 7bd, num piso de x 310–322, z 224–236: uma parede de pedra em z 226 com as placas de parede em z 227, as de pé
     * em z 231, uma viga em y 204 com as penduradas embaixo (a de alumínio presa, com a corrente em V) e uma pendurada de
     * parede ao lado de uma pedra. Madeira tratada, aço e alumínio, nessa ordem de oeste para leste.
     */
    private static void buildSigns(ServerLevel level) {
        for (int x = 310; x <= 322; x++) for (int z = 224; z <= 236; z++) level.setBlock(new BlockPos(x, 199, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        for (int x = 311; x <= 320; x++) {
            for (int y = 200; y <= 203; y++) level.setBlock(new BlockPos(x, y, 226), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(new BlockPos(x, 204, 229), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_ALL);
        }
        var signs = List.of(SWBlocks.TREATED_WOOD_SIGNS, SWBlocks.STEEL_SIGNS, SWBlocks.ALUMINUM_SIGNS);
        String[][] text = {{"Steelworks", "Madeira", "tratada"}, {"Steelworks", "Aço", ""}, {"Steelworks", "Alumínio", ""}};
        net.minecraft.world.item.DyeColor[] colors = {net.minecraft.world.item.DyeColor.BLACK, net.minecraft.world.item.DyeColor.WHITE,
                net.minecraft.world.item.DyeColor.RED};
        for (int i = 0; i < 3; i++) {
            var set = signs.get(i);
            int x = 312 + 3 * i;
            BlockPos standing = new BlockPos(x, 200, 231), wall = new BlockPos(x + 1, 201, 227), hanging = new BlockPos(x, 203, 229);
            level.setBlock(standing, set.sign().get().defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(wall, set.wall().get().defaultBlockState().setValue(net.minecraft.world.level.block.WallSignBlock.FACING, Direction.SOUTH), Block.UPDATE_ALL);
            level.setBlock(hanging, set.hanging().get().defaultBlockState()
                    .setValue(net.minecraft.world.level.block.CeilingHangingSignBlock.ATTACHED, i == 2), Block.UPDATE_ALL);
            var lines = java.util.Arrays.stream(new String[]{text[i][0], text[i][1], text[i][2], ""})
                    .map(s -> (net.minecraft.network.chat.Component) net.minecraft.network.chat.Component.literal(s)).toList();
            var signText = new net.minecraft.world.level.block.entity.SignText(lines, lines, colors[i], i == 1);
            for (BlockPos pos : List.of(standing, wall, hanging)) {
                ((net.minecraft.world.level.block.entity.SignBlockEntity) level.getBlockEntity(pos)).setText(signText,
                        net.minecraft.world.level.block.entity.SignTextSlot.FRONT);
            }
        }
        // as de carvalho, com o mesmo texto, para comparar com as do jogo
        var oakLines = java.util.Arrays.stream(new String[]{"Carvalho", "do jogo", "", ""})
                .map(s -> (net.minecraft.network.chat.Component) net.minecraft.network.chat.Component.literal(s)).toList();
        BlockPos oakStanding = new BlockPos(311, 200, 233), oakHanging = new BlockPos(320, 203, 229);
        level.setBlock(oakStanding, Blocks.OAK_SIGN.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(oakHanging, Blocks.OAK_HANGING_SIGN.defaultBlockState(), Block.UPDATE_ALL);
        for (BlockPos pos : List.of(oakStanding, oakHanging)) {
            ((net.minecraft.world.level.block.entity.SignBlockEntity) level.getBlockEntity(pos)).setText(
                    new net.minecraft.world.level.block.entity.SignText(oakLines, oakLines, net.minecraft.world.item.DyeColor.BLACK, false),
                    net.minecraft.world.level.block.entity.SignTextSlot.FRONT);
        }
        level.setBlock(new BlockPos(321, 202, 231), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(320, 202, 231), SWBlocks.STEEL_SIGNS.wallHanging().get().defaultBlockState()
                .setValue(net.minecraft.world.level.block.WallHangingSignBlock.FACING, Direction.SOUTH), Block.UPDATE_ALL);
    }

    /**
     * Fatia 7bc, num piso de x 296–308, z 224–236: as oito lajes de metal, dobradas em z 228, em cima em z 229 e embaixo
     * em z 230 (as mais baixas na frente, para a câmara do sul ver as três); em z 233 duas almofadas (uma sobre a outra) e dois vasos com cânhamo, um no chão e um na laje.
     */
    private static void buildMiscDeco(ServerLevel level) {
        for (int x = 296; x <= 308; x++) for (int z = 224; z <= 236; z++) level.setBlock(new BlockPos(x, 199, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        int x = 298;
        for (var slab : SWBlocks.STORAGE_SLAB.values()) {
            BlockState state = slab.get().defaultBlockState();
            level.setBlock(new BlockPos(x, 200, 230), state, Block.UPDATE_ALL);
            level.setBlock(new BlockPos(x, 200, 229), state.setValue(SlabBlock.TYPE, SlabType.TOP), Block.UPDATE_ALL);
            level.setBlock(new BlockPos(x, 200, 228), state.setValue(SlabBlock.TYPE, SlabType.DOUBLE), Block.UPDATE_ALL);
            x++;
        }
        level.setBlock(new BlockPos(299, 200, 233), SWBlocks.CUSHION.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(299, 201, 233), SWBlocks.CUSHION.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(302, 200, 233), SWBlocks.POTTED_HEMP.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(304, 200, 233), SWBlocks.STORAGE_SLAB.get("steel").get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(304, 201, 233), SWBlocks.POTTED_HEMP.get().defaultBlockState(), Block.UPDATE_ALL);
    }

    /**
     * Fatia 7bb, num piso de x 282–294, z 224–236: em z = 230, o poste de madeira em x 284 com braços a leste e a oeste
     * (o do oeste virado para baixo por uma pedra embaixo), o de aço em x 288 com um suporte ligado a cada parte do meio
     * e um braço ao norte, e o de alumínio em x 292 com um braço a leste.
     */
    private static void buildPosts(ServerLevel level) {
        for (int x = 282; x <= 294; x++) for (int z = 224; z <= 236; z++) level.setBlock(new BlockPos(x, 199, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        var slave = net.industrialnexus.steelworks.block.deco.PostBlock.POST_SLAVE;
        var offset = net.industrialnexus.steelworks.block.deco.PostBlock.HORIZONTAL_OFFSET;
        java.util.List<BlockPos> parts = new java.util.ArrayList<>();
        Object[][] posts = {{SWBlocks.TREATED_POST.get(), 284, new Direction[]{Direction.EAST, Direction.WEST}},
                {SWBlocks.STEEL_POST.get(), 288, new Direction[]{Direction.NORTH}}, {SWBlocks.ALUMINUM_POST.get(), 292, new Direction[]{Direction.SOUTH}}};
        for (Object[] post : posts) {
            Block block = (Block) post[0];
            int x = (Integer) post[1];
            for (int i = 0; i <= 3; i++) {
                BlockPos pos = new BlockPos(x, 200 + i, 230);
                level.setBlock(pos, block.defaultBlockState().setValue(slave, i), Block.UPDATE_ALL);
                parts.add(pos);
            }
            for (Direction side : (Direction[]) post[2]) {
                BlockPos arm = new BlockPos(x, 203, 230).relative(side);
                level.setBlock(arm, block.defaultBlockState().setValue(slave, 3)
                        .setValue(offset, net.industrialnexus.steelworks.block.deco.PostBlock.HorizontalOffset.get(side)), Block.UPDATE_ALL);
                parts.add(arm);
            }
        }
        level.setBlock(new BlockPos(283, 202, 230), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        var mountFacing = net.industrialnexus.steelworks.block.deco.WallmountBlock.FACING;
        var mountOrientation = net.industrialnexus.steelworks.block.deco.WallmountBlock.ORIENTATION;
        level.setBlock(new BlockPos(289, 201, 230), SWBlocks.STEEL_WALLMOUNT.get().defaultBlockState().setValue(mountFacing, Direction.WEST)
                .setValue(mountOrientation, net.industrialnexus.steelworks.block.deco.WallmountBlock.Orientation.SIDE_UP), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(287, 202, 230), SWBlocks.STEEL_WALLMOUNT.get().defaultBlockState().setValue(mountFacing, Direction.EAST)
                .setValue(mountOrientation, net.industrialnexus.steelworks.block.deco.WallmountBlock.Orientation.SIDE_DOWN), Block.UPDATE_ALL);
        // as ligações que o desenho mostra: refeitas com tudo no lugar (o setBlock não refaz as do próprio bloco)
        for (int pass = 0; pass < 2; pass++) for (BlockPos pos : parts) {
            level.setBlock(pos, net.industrialnexus.steelworks.block.deco.PostBlock.withLinks(level.getBlockState(pos), level, pos), Block.UPDATE_ALL);
        }
    }

    /**
     * Fatia 7ba, no piso da 7az: pilares de pedra de dois blocos em z = 225 (x 270 de madeira, 273 de aço, 276 de
     * alumínio), cada um com um suporte de lado embaixo e outro de lado em cima em z = 226; em x 278 um de pé no chão e em
     * x 279 um de pé pendurado num bloco.
     */
    private static void buildWallmounts(ServerLevel level) {
        var orientation = net.industrialnexus.steelworks.block.deco.WallmountBlock.ORIENTATION;
        var facing = net.industrialnexus.steelworks.block.deco.WallmountBlock.FACING;
        Block[] mounts = {SWBlocks.TREATED_WALLMOUNT.get(), SWBlocks.STEEL_WALLMOUNT.get(), SWBlocks.ALUMINUM_WALLMOUNT.get()};
        for (int i = 0; i < mounts.length; i++) {
            int x = 270 + 3 * i;
            for (int y = 200; y <= 201; y++) level.setBlock(new BlockPos(x, y, 225), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
            BlockState mount = mounts[i].defaultBlockState().setValue(facing, Direction.NORTH);
            level.setBlock(new BlockPos(x, 200, 226), mount.setValue(orientation, net.industrialnexus.steelworks.block.deco.WallmountBlock.Orientation.SIDE_DOWN), Block.UPDATE_ALL);
            level.setBlock(new BlockPos(x, 201, 226), mount.setValue(orientation, net.industrialnexus.steelworks.block.deco.WallmountBlock.Orientation.SIDE_UP), Block.UPDATE_ALL);
        }
        level.setBlock(new BlockPos(278, 200, 226), SWBlocks.STEEL_WALLMOUNT.get().defaultBlockState().setValue(facing, Direction.SOUTH)
                .setValue(orientation, net.industrialnexus.steelworks.block.deco.WallmountBlock.Orientation.VERT_UP), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(279, 202, 226), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(279, 201, 226), SWBlocks.ALUMINUM_WALLMOUNT.get().defaultBlockState().setValue(facing, Direction.SOUTH)
                .setValue(orientation, net.industrialnexus.steelworks.block.deco.WallmountBlock.Orientation.VERT_DOWN), Block.UPDATE_ALL);
    }

    /**
     * Fatia 7az, num piso de pedra de x 268–280, z 224–236, a leste da 7ay: em z = 230 uma parede de madeira tratada de
     * x 269 a 273 com a porta lisa (fechada) em 270, a janela em 271 e a porta emoldurada (aberta) em 272; andaime em 275–276
     * e aglomerado em 278. Em z = 232, os dois alçapões (o emoldurado aberto) e o portão entre duas cercas; em z = 234, a
     * serragem com 1, 3, 5, 7 e 9 camadas.
     */
    private static void buildTreatedWood(ServerLevel level) {
        for (int x = 268; x <= 280; x++) for (int z = 224; z <= 236; z++) level.setBlock(new BlockPos(x, 199, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        BlockState plank = SWBlocks.TREATED_WOOD.get("horizontal").get().defaultBlockState();
        for (int x = 269; x <= 273; x++) for (int y = 200; y <= 202; y++) level.setBlock(new BlockPos(x, y, 230), plank, Block.UPDATE_ALL);
        var doorHalf = net.minecraft.world.level.block.DoorBlock.HALF;
        var lower = net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER;
        var upper = net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER;
        BlockState door = SWBlocks.TREATED_DOOR.get().defaultBlockState().setValue(net.minecraft.world.level.block.DoorBlock.FACING, Direction.NORTH);
        level.setBlock(new BlockPos(270, 200, 230), door.setValue(doorHalf, lower), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(270, 201, 230), door.setValue(doorHalf, upper), Block.UPDATE_ALL);
        BlockState framed = SWBlocks.TREATED_DOOR_FRAMED.get().defaultBlockState().setValue(net.minecraft.world.level.block.DoorBlock.FACING, Direction.NORTH)
                .setValue(net.minecraft.world.level.block.DoorBlock.OPEN, true);
        level.setBlock(new BlockPos(272, 200, 230), framed.setValue(doorHalf, lower), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(272, 201, 230), framed.setValue(doorHalf, upper), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(271, 201, 230), SWBlocks.TREATED_WINDOW.get().defaultBlockState()
                .setValue(net.industrialnexus.steelworks.block.deco.WindowBlock.FACING, Direction.SOUTH), Block.UPDATE_ALL);
        for (int x = 275; x <= 276; x++) for (int y = 200; y <= 201; y++) level.setBlock(new BlockPos(x, y, 230), SWBlocks.TREATED_SCAFFOLD.get().defaultBlockState(), Block.UPDATE_ALL);
        for (int y = 200; y <= 201; y++) level.setBlock(new BlockPos(278, y, 230), SWBlocks.FIBERBOARD.get().defaultBlockState(), Block.UPDATE_ALL);
        var trapFacing = net.minecraft.world.level.block.TrapDoorBlock.FACING;
        level.setBlock(new BlockPos(269, 200, 232), SWBlocks.TREATED_TRAPDOOR.get().defaultBlockState().setValue(trapFacing, Direction.SOUTH), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(270, 200, 232), SWBlocks.TREATED_TRAPDOOR_FRAMED.get().defaultBlockState().setValue(trapFacing, Direction.SOUTH), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(271, 200, 232), SWBlocks.TREATED_TRAPDOOR_FRAMED.get().defaultBlockState().setValue(trapFacing, Direction.SOUTH)
                .setValue(net.minecraft.world.level.block.TrapDoorBlock.OPEN, true), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(273, 200, 232), SWBlocks.TREATED_FENCE.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(274, 200, 232), SWBlocks.TREATED_FENCE_GATE.get().defaultBlockState()
                .setValue(net.minecraft.world.level.block.FenceGateBlock.FACING, Direction.SOUTH), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(275, 200, 232), SWBlocks.TREATED_FENCE.get().defaultBlockState(), Block.UPDATE_ALL);
        for (int i = 0; i < 5; i++) {
            level.setBlock(new BlockPos(270 + 2 * i, 200, 234), SWBlocks.SAWDUST.get().defaultBlockState()
                    .setValue(net.industrialnexus.steelworks.block.deco.SawdustBlock.LAYERS, 1 + 2 * i), Block.UPDATE_ALL);
        }
    }

    /**
     * Fatia 7ay, num piso de pedra de x 254–266, z 224–236: em z = 230, uma fachada de clínquer de x 255 a 259 com os
     * cunhais nas quinas, uma janela de vidro de escória no meio com peitoril embaixo e em cima; à direita, duas fiadas
     * com os concretos e os de cânhamo. Na frente (z = 232) a fileira de muros e as lâminas, os cascalhos; em z = 233
     * escadas e lajes.
     */
    private static void buildStoneDeco(ServerLevel level) {
        for (int x = 254; x <= 266; x++) for (int z = 224; z <= 236; z++) level.setBlock(new BlockPos(x, 199, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        for (int x = 255; x <= 259; x++) for (int y = 200; y <= 203; y++) {
            level.setBlock(new BlockPos(x, y, 230), SWBlocks.CLINKER_BRICK.get().defaultBlockState(), Block.UPDATE_ALL);
        }
        var quoinFacing = net.industrialnexus.steelworks.block.deco.HorizontalFacingBlock.FACING;
        for (int y = 200; y <= 203; y++) {
            level.setBlock(new BlockPos(255, y, 230), SWBlocks.CLINKER_BRICK_QUOIN.get().defaultBlockState().setValue(quoinFacing, Direction.SOUTH), Block.UPDATE_ALL);
            level.setBlock(new BlockPos(259, y, 230), SWBlocks.CLINKER_BRICK_QUOIN.get().defaultBlockState().setValue(quoinFacing, Direction.EAST), Block.UPDATE_ALL);
        }
        var sillFacing = net.industrialnexus.steelworks.block.deco.VerticalFacingBlock.FACING;
        level.setBlock(new BlockPos(257, 200, 230), SWBlocks.CLINKER_BRICK_SILL.get().defaultBlockState().setValue(sillFacing, Direction.UP), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(257, 203, 230), SWBlocks.CLINKER_BRICK_SILL.get().defaultBlockState().setValue(sillFacing, Direction.DOWN), Block.UPDATE_ALL);
        for (int y = 201; y <= 202; y++) level.setBlock(new BlockPos(257, y, 230), SWBlocks.SLAG_GLASS.get().defaultBlockState(), Block.UPDATE_ALL);
        Block[][] samples = {
                {SWBlocks.CONCRETE.get(), SWBlocks.CONCRETE_TILE.get(), SWBlocks.CONCRETE_BRICK.get(), SWBlocks.CONCRETE_BRICK_CRACKED.get(), SWBlocks.CONCRETE_PILLAR.get()},
                {SWBlocks.CONCRETE_CHISELED.get(), SWBlocks.CONCRETE_LEADED.get(), SWBlocks.CONCRETE_REINFORCED.get(), SWBlocks.CONCRETE_REINFORCED_TILE.get(), SWBlocks.SLAG_BRICK.get()},
                {SWBlocks.HEMPCRETE.get(), SWBlocks.HEMPCRETE_BRICK.get(), SWBlocks.HEMPCRETE_BRICK_CRACKED.get(), SWBlocks.HEMPCRETE_CHISELED.get(), SWBlocks.HEMPCRETE_PILLAR.get()}};
        for (int row = 0; row < samples.length; row++) {
            for (int i = 0; i < samples[row].length; i++) level.setBlock(new BlockPos(261 + i, 200 + row, 230), samples[row][i].defaultBlockState(), Block.UPDATE_ALL);
        }
        String[] walls = {"slag_brick", "clinker_brick", "hempcrete", "hempcrete_brick", "concrete"};
        for (int i = 0; i < walls.length; i++) level.setBlock(new BlockPos(255 + i, 200, 232), SWBlocks.STONE_WALL.get(walls[i]).get().defaultBlockState(), Block.UPDATE_ALL);
        Block[] front = {SWBlocks.CONCRETE_SHEET.get(), SWBlocks.CONCRETE_QUARTER.get(), SWBlocks.CONCRETE_THREE_QUARTER.get(), SWBlocks.SLAG_GRAVEL.get(), SWBlocks.GRIT_SAND.get()};
        for (int i = 0; i < front.length; i++) level.setBlock(new BlockPos(261 + i, 200, 232), front[i].defaultBlockState(), Block.UPDATE_ALL);
        String[] stairs = {"concrete", "concrete_tile", "concrete_leaded", "hempcrete", "slag_brick"};
        for (int i = 0; i < stairs.length; i++) {
            level.setBlock(new BlockPos(255 + i, 200, 234), SWBlocks.STONE_STAIRS.get(stairs[i]).get().defaultBlockState()
                    .setValue(net.minecraft.world.level.block.StairBlock.FACING, Direction.NORTH), Block.UPDATE_ALL);
        }
        String[] slabs = {"concrete_reinforced", "clinker_brick", "hempcrete_brick", "concrete_brick", "slag_brick"};
        for (int i = 0; i < slabs.length; i++) level.setBlock(new BlockPos(261 + i, 200, 234), SWBlocks.STONE_SLAB.get(slabs[i]).get().defaultBlockState(), Block.UPDATE_ALL);
    }

    /**
     * Fatia 7ax, no mesmo piso da 7aw: em z = 232, um baú com lingotes, a extratora para o leste puxando dele (por trás),
     * uma esteira e um barril no fim; em z = 234, outra extratora para o leste puxando do barril cheio ao norte, à esquerda
     * dela (sem a parede desse lado).
     */
    private static void buildExtractors(ServerLevel level) {
        var facing = net.industrialnexus.steelworks.block.conveyor.ConveyorBlock.FACING;
        BlockState extractor = SWBlocks.CONVEYOR_EXTRACT.get().defaultBlockState().setValue(facing, Direction.EAST);
        level.setBlock(new BlockPos(245, 200, 232), Blocks.CHEST.defaultBlockState()
                .setValue(net.minecraft.world.level.block.ChestBlock.FACING, Direction.SOUTH), Block.UPDATE_ALL);
        if (level.getBlockEntity(new BlockPos(245, 200, 232)) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest) {
            chest.setItem(0, new ItemStack(Items.IRON_INGOT, 64));
        }
        level.setBlock(new BlockPos(246, 200, 232), extractor, Block.UPDATE_ALL);
        level.setBlock(new BlockPos(247, 200, 232), SWBlocks.CONVEYOR_BASIC.get().defaultBlockState().setValue(facing, Direction.EAST), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(248, 200, 232), Blocks.BARREL.defaultBlockState()
                .setValue(net.minecraft.world.level.block.BarrelBlock.FACING, Direction.WEST), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(246, 200, 233), Blocks.BARREL.defaultBlockState()
                .setValue(net.minecraft.world.level.block.BarrelBlock.FACING, Direction.UP), Block.UPDATE_ALL);
        if (level.getBlockEntity(new BlockPos(246, 200, 233)) instanceof net.minecraft.world.level.block.entity.BarrelBlockEntity barrel) {
            barrel.setItem(0, new ItemStack(Items.COPPER_INGOT, 64));
        }
        level.setBlock(new BlockPos(246, 200, 234), extractor.setValue(net.industrialnexus.steelworks.block.conveyor.ExtractConveyorBlock.EXTRACT,
                net.minecraft.world.level.block.Rotation.COUNTERCLOCKWISE_90), Block.UPDATE_ALL);
    }

    /**
     * Fatia 7aw, sobre o piso de pedra de x 239–249, z 224–234: na linha de z = 228, duas esteiras para o leste entram
     * numa vertical de dois andares, que joga numa esteira no alto (com pilar de tijolo embaixo); a x 246, uma vertical
     * virada para o norte recebe pelo oeste (o pedaço de baixo aparece, sem a parede desse lado); na linha de z = 231,
     * duas esteiras entram na divisora, com uma esteira saindo para cada lado.
     */
    private static void buildLifts(ServerLevel level) {
        for (int x = 239; x <= 249; x++) for (int z = 224; z <= 234; z++) level.setBlock(new BlockPos(x, 199, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        var facing = net.industrialnexus.steelworks.block.conveyor.ConveyorBlock.FACING;
        BlockState east = SWBlocks.CONVEYOR_BASIC.get().defaultBlockState().setValue(facing, Direction.EAST);
        BlockState liftEast = SWBlocks.CONVEYOR_VERTICAL.get().defaultBlockState().setValue(facing, Direction.EAST);
        level.setBlock(new BlockPos(243, 200, 228), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(243, 201, 228), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(242, 200, 228), liftEast, Block.UPDATE_ALL);
        level.setBlock(new BlockPos(242, 201, 228), liftEast, Block.UPDATE_ALL);
        level.setBlock(new BlockPos(240, 200, 228), east, Block.UPDATE_ALL);
        level.setBlock(new BlockPos(241, 200, 228), east, Block.UPDATE_ALL);
        level.setBlock(new BlockPos(243, 202, 228), east, Block.UPDATE_ALL);
        level.setBlock(new BlockPos(244, 202, 228), east, Block.UPDATE_ALL);
        level.setBlock(new BlockPos(246, 200, 228), SWBlocks.CONVEYOR_VERTICAL.get().defaultBlockState().setValue(facing, Direction.NORTH), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(245, 200, 228), east, Block.UPDATE_ALL);
        level.setBlock(new BlockPos(240, 200, 231), east, Block.UPDATE_ALL);
        level.setBlock(new BlockPos(241, 200, 231), east, Block.UPDATE_ALL);
        level.setBlock(new BlockPos(242, 200, 231), SWBlocks.CONVEYOR_SPLITTER.get().defaultBlockState().setValue(facing, Direction.EAST), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(242, 200, 230), east.setValue(facing, Direction.NORTH), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(242, 200, 232), east.setValue(facing, Direction.SOUTH), Block.UPDATE_ALL);
    }

    /** Itens nas esteiras da fatia 7aw, postos logo antes da foto: um subindo, um na esteira do alto, dois chegando na divisora. */
    private static void loadLifts(net.minecraft.server.MinecraftServer server) {
        ServerLevel level = server.overworld();
        net.minecraft.world.item.Item[] items = {Items.IRON_INGOT, Items.COPPER_INGOT, Items.GOLD_INGOT, Items.REDSTONE, Items.COAL};
        double[][] spots = {{242.7, 200.9, 228.5}, {243.4, 202.2, 228.5}, {241.2, 200.2, 231.5}, {240.4, 200.2, 231.5}, {245.3, 200.2, 228.5}};
        for (int i = 0; i < spots.length; i++) {
            var item = new net.minecraft.world.entity.item.ItemEntity(level, spots[i][0], spots[i][1], spots[i][2], new ItemStack(items[i]));
            item.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
            level.addFreshEntity(item);
        }
    }

    /** Fatia 7av: a bobina de Tesla de pé, ligada pela redstone, e o porco que ela acerta. */
    private static final BlockPos TESLA = new BlockPos(225, 200, 229);

    /**
     * Fatia 7av: a bobina de pé, cheia e ligada pelo bloco de redstone a oeste, acerta um porco parado e invencível a três
     * blocos (o raio sai igual); outra, sem energia, deitada na parede de pedra, com a ponta para o leste.
     */
    private static void buildTeslaCoil(ServerLevel level) {
        for (int x = 221; x <= 230; x++) {
            for (int z = 225; z <= 234; z++) level.setBlock(new BlockPos(x, 199, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        }
        BlockState up = SWBlocks.TESLA_COIL.get().defaultBlockState();
        level.setBlock(TESLA, up, Block.UPDATE_ALL);
        up.getBlock().setPlacedBy(level, TESLA, up, null, net.minecraft.world.item.ItemStack.EMPTY);
        level.setBlock(TESLA.west(), Blocks.REDSTONE_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
        if (level.getBlockEntity(TESLA) instanceof net.industrialnexus.steelworks.block.entity.TeslaCoilBlockEntity coil) {
            coil.setStoredEnergy(net.industrialnexus.steelworks.block.entity.TeslaCoilBlockEntity.CAPACITY);
        }
        net.minecraft.world.entity.animal.pig.Pig pig = net.minecraft.world.entity.EntityTypes.PIG.create(level,
                net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
        if (pig != null) {
            pig.setNoAi(true);
            pig.setPermanentlyInvulnerable(true);
            pig.setPos(228.5, 200.0, 229.5);
            pig.setYRot(90.0F);
            level.addFreshEntity(pig);
        }
        for (int y = 200; y <= 202; y++) level.setBlock(new BlockPos(222, y, 233), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        BlockState east = up.setValue(net.industrialnexus.steelworks.block.TeslaCoilBlock.FACING, Direction.EAST);
        BlockPos lying = new BlockPos(223, 201, 233);
        level.setBlock(lying, east, Block.UPDATE_ALL);
        east.getBlock().setPlacedBy(level, lying, east, null, net.minecraft.world.item.ItemStack.EMPTY);
    }

    /**
     * Fatia 7au: uma fileira de cinco arames farpados no chão (postes nas pontas), dois empilhados sobre a ponta oeste
     * (postes de cabeça para baixo) e um solto no ar, virado para o leste (só o rolo).
     */
    private static void buildRazorWire(ServerLevel level) {
        for (int x = 221; x <= 230; x++) {
            for (int z = 215; z <= 222; z++) level.setBlock(new BlockPos(x, 199, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        }
        BlockState north = SWBlocks.RAZOR_WIRE.get().defaultBlockState().setValue(net.industrialnexus.steelworks.block.RazorWireBlock.FACING, Direction.NORTH);
        for (int x = 223; x <= 227; x++) level.setBlock(new BlockPos(x, 200, 218), north, Block.UPDATE_ALL);
        level.setBlock(new BlockPos(223, 201, 218), north, Block.UPDATE_ALL);
        level.setBlock(new BlockPos(224, 201, 218), north, Block.UPDATE_ALL);
        level.setBlock(new BlockPos(229, 202, 216), SWBlocks.RAZOR_WIRE.get().defaultBlockState()
                .setValue(net.industrialnexus.steelworks.block.RazorWireBlock.FACING, Direction.EAST), Block.UPDATE_ALL);
    }

    /** Fatia 7w: a entrada vermelha, a célula, o temporizador no chão (amarelo) e o da parede (ciano). */
    private static final BlockPos RL_INPUT = new BlockPos(174, 200, 120);
    private static final BlockPos RL_CELL = new BlockPos(177, 200, 121);
    private static final BlockPos RL_LIME = new BlockPos(180, 200, 121);
    private static final BlockPos RL_TIMER = new BlockPos(176, 200, 125);
    private static final BlockPos RL_YELLOW = new BlockPos(180, 200, 125);
    private static final BlockPos RL_WALL_TIMER = new BlockPos(174, 200, 126);
    /** Fatia 7x: o quadro, virado para o norte, e a saída azul que ele alimenta. */
    private static final BlockPos RL_BOARD = new BlockPos(178, 200, 118);
    private static final BlockPos RL_BLUE = new BlockPos(182, 200, 119);

    /**
     * Fatia 7w, a leste dos fios de redstone: a entrada (com o bloco de redstone) grava a célula, que solta no verde-limão
     * (lâmpada acesa); o temporizador do chão pulsa no amarelo; o da parede, preso na pedra a oeste, fica no ciano.
     */
    private static void buildRedstoneLogic(ServerLevel level) {
        for (int x = 172; x <= 183; x++) {
            for (int z = 117; z <= 128; z++) level.setBlock(new BlockPos(x, 199, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        }
        level.setBlock(RL_INPUT, redstoneConnector(false, net.minecraft.world.item.DyeColor.RED), Block.UPDATE_ALL);
        level.setBlock(RL_LIME, redstoneConnector(true, net.minecraft.world.item.DyeColor.LIME), Block.UPDATE_ALL);
        level.setBlock(RL_YELLOW, redstoneConnector(true, net.minecraft.world.item.DyeColor.YELLOW), Block.UPDATE_ALL);
        level.setBlock(RL_CELL, SWBlocks.REDSTONE_STATE_CELL.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(RL_TIMER, SWBlocks.REDSTONE_TIMER.get().defaultBlockState()
                .setValue(net.industrialnexus.steelworks.block.RedstoneConnectorBlock.CHANNEL, net.minecraft.world.item.DyeColor.YELLOW), Block.UPDATE_ALL);
        level.setBlock(RL_WALL_TIMER.west(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(RL_WALL_TIMER, SWBlocks.REDSTONE_TIMER.get().defaultBlockState()
                .setValue(net.industrialnexus.steelworks.block.RedstoneConnectorBlock.FACING, Direction.WEST)
                .setValue(net.industrialnexus.steelworks.block.RedstoneConnectorBlock.CHANNEL, net.minecraft.world.item.DyeColor.CYAN), Block.UPDATE_ALL);
        if (level.getBlockEntity(RL_CELL) instanceof net.industrialnexus.steelworks.block.entity.RedstoneStateCellBlockEntity cell) {
            cell.configure("redstoneChannelSet", net.minecraft.world.item.DyeColor.RED.getId());
            cell.configure("redstoneChannelReset", net.minecraft.world.item.DyeColor.BLUE.getId());
            cell.configure("redstoneChannel", net.minecraft.world.item.DyeColor.LIME.getId());
        }
        level.setBlock(RL_INPUT.west(), Blocks.REDSTONE_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
        for (BlockPos lamp : new BlockPos[]{RL_LIME.east(), RL_YELLOW.east()}) level.setBlock(lamp, Blocks.REDSTONE_LAMP.defaultBlockState(), Block.UPDATE_ALL);
        linkPoints(level, WireType.REDSTONE, new ConnectionPoint(RL_INPUT, 0), new ConnectionPoint(RL_CELL, 0));
        linkPoints(level, WireType.REDSTONE, new ConnectionPoint(RL_CELL, 0), new ConnectionPoint(RL_LIME, 0));
        linkPoints(level, WireType.REDSTONE, new ConnectionPoint(RL_TIMER, 0), new ConnectionPoint(RL_YELLOW, 0));
        // o quadro: a rede da entrada (vermelho e o verde-limão da célula) passa ao azul, e o verde-limão vai invertido ao laranja
        level.setBlock(RL_BOARD, SWBlocks.REDSTONE_SWITCHBOARD.get().defaultBlockState()
                .setValue(net.industrialnexus.steelworks.block.RedstoneSwitchboardBlock.FACING, Direction.NORTH), Block.UPDATE_ALL);
        level.setBlock(RL_BLUE, redstoneConnector(true, net.minecraft.world.item.DyeColor.BLUE), Block.UPDATE_ALL);
        level.setBlock(RL_BLUE.east(), Blocks.REDSTONE_LAMP.defaultBlockState(), Block.UPDATE_ALL);
        if (level.getBlockEntity(RL_BOARD) instanceof net.industrialnexus.steelworks.block.entity.RedstoneSwitchboardBlockEntity board) {
            board.addSetting(new net.industrialnexus.steelworks.block.entity.RedstoneSwitchboardBlockEntity.Setting(
                    net.minecraft.world.item.DyeColor.RED, false, net.minecraft.world.item.DyeColor.BLUE));
            board.addSetting(new net.industrialnexus.steelworks.block.entity.RedstoneSwitchboardBlockEntity.Setting(
                    net.minecraft.world.item.DyeColor.LIME, true, net.minecraft.world.item.DyeColor.ORANGE));
        }
        linkPoints(level, WireType.REDSTONE, new ConnectionPoint(RL_INPUT, 0), new ConnectionPoint(RL_BOARD, 1));
        linkPoints(level, WireType.REDSTONE, new ConnectionPoint(RL_BOARD, 0), new ConnectionPoint(RL_BLUE, 0));
    }

    /** Fatia 7y: a unidade lógica com o conector de interface em cima, as entradas, as saídas e a bancada de circuitos. */
    private static final BlockPos LU_UNIT = new BlockPos(190, 200, 121);
    private static final BlockPos LU_RED = new BlockPos(187, 200, 119);
    private static final BlockPos LU_WHITE = new BlockPos(187, 200, 123);
    private static final BlockPos LU_LIME = new BlockPos(193, 200, 119);
    private static final BlockPos LU_BLUE = new BlockPos(193, 200, 123);
    private static final BlockPos LU_TABLE = new BlockPos(190, 200, 126);
    /** Fatia 7aa: as duas torres de rádio (origem do molde), a da esquerda transmitindo e a da direita ouvindo. */
    private static final BlockPos RT_LEFT = new BlockPos(205, 200, 120), RT_RIGHT = new BlockPos(215, 200, 120);
    /** Fatia 7z: a interface de máquina ao norte da caixa de redstone da prensa da cena, e as duas saídas. */
    private static final BlockPos MI_POS = new BlockPos(16, 200, 98), MI_LIME = new BlockPos(14, 200, 97), MI_BLUE = new BlockPos(18, 200, 97);

    /**
     * Fatia 7y, a leste do quadro: a entrada vermelha (com o bloco de redstone) e a branca (apagada) chegam ao conector de
     * interface; cinco circuitos — azul = vermelho, R0 = NÃO vermelho, verde-limão = R0 OU branco, laranja = vermelho OUX
     * branco, R1 = vermelho E R0 — acendem a lâmpada do azul e deixam a do verde-limão apagada. Atrás, a bancada.
     */
    private static void buildLogicCircuits(ServerLevel level) {
        for (int x = 185; x <= 195; x++) {
            for (int z = 117; z <= 129; z++) level.setBlock(new BlockPos(x, 199, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        }
        level.setBlock(LU_RED, redstoneConnector(false, net.minecraft.world.item.DyeColor.RED), Block.UPDATE_ALL);
        level.setBlock(LU_RED.west(), Blocks.REDSTONE_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(LU_WHITE, redstoneConnector(false, net.minecraft.world.item.DyeColor.WHITE), Block.UPDATE_ALL);
        level.setBlock(LU_LIME, redstoneConnector(true, net.minecraft.world.item.DyeColor.LIME), Block.UPDATE_ALL);
        level.setBlock(LU_BLUE, redstoneConnector(true, net.minecraft.world.item.DyeColor.BLUE), Block.UPDATE_ALL);
        for (BlockPos lamp : new BlockPos[]{LU_LIME.east(), LU_BLUE.east()}) level.setBlock(lamp, Blocks.REDSTONE_LAMP.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(LU_UNIT, SWBlocks.LOGIC_UNIT.get().defaultBlockState()
                .setValue(net.industrialnexus.steelworks.block.LogicUnitBlock.FACING, Direction.SOUTH), Block.UPDATE_ALL);
        level.setBlock(LU_UNIT.above(), SWBlocks.CONNECTOR_BUNDLED.get().defaultBlockState()
                .setValue(net.industrialnexus.steelworks.block.BundledConnectorBlock.FACING, Direction.DOWN), Block.UPDATE_ALL);
        if (level.getBlockEntity(LU_UNIT) instanceof net.industrialnexus.steelworks.block.entity.LogicUnitBlockEntity unit) {
            var circuits = java.util.List.of(
                    circuit(net.industrialnexus.steelworks.logic.LogicCircuit.Operator.SET, "BLUE", "RED"),
                    circuit(net.industrialnexus.steelworks.logic.LogicCircuit.Operator.NOT, "R0", "RED"),
                    circuit(net.industrialnexus.steelworks.logic.LogicCircuit.Operator.OR, "LIME", "R0", "WHITE"),
                    circuit(net.industrialnexus.steelworks.logic.LogicCircuit.Operator.XOR, "ORANGE", "RED", "WHITE"),
                    circuit(net.industrialnexus.steelworks.logic.LogicCircuit.Operator.AND, "R1", "RED", "R0"));
            for (int i = 0; i < circuits.size(); i++) unit.inventory().setItem(i, net.industrialnexus.steelworks.item.LogicCircuitItem.build(circuits.get(i)));
        }
        for (BlockPos point : new BlockPos[]{LU_RED, LU_WHITE, LU_LIME, LU_BLUE}) {
            linkPoints(level, WireType.REDSTONE, new ConnectionPoint(point, 0), new ConnectionPoint(LU_UNIT.above(), 0));
        }
        BlockState table = SWBlocks.CIRCUIT_TABLE.get().defaultBlockState().setValue(WorkbenchBlock.FACING, Direction.NORTH);
        level.setBlock(LU_TABLE, table, Block.UPDATE_ALL);
        level.setBlock(WorkbenchBlock.otherHalf(LU_TABLE, table), table.setValue(WorkbenchBlock.DUMMY, true), Block.UPDATE_ALL);
        if (level.getBlockEntity(LU_TABLE) instanceof net.industrialnexus.steelworks.block.entity.CircuitTableBlockEntity bench) {
            bench.inventory().setItem(0, new ItemStack(SWItems.CIRCUIT_BOARD.get(), 4));
            bench.inventory().setItem(1, new ItemStack(SWItems.ELECTRON_TUBE.get(), 3));
            bench.inventory().setItem(2, new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(
                    net.minecraft.resources.Identifier.fromNamespaceAndPath("industrialnexus", "wire_copper")), 8));
            bench.energy().setStored(net.industrialnexus.steelworks.block.entity.CircuitTableBlockEntity.CAPACITY);
        }
    }

    /**
     * Letras direto na tela aberta: nas provas do 26.4, o {@code typeChar} da Fabric não chega à tela (o
     * {@code KeyboardHandler} descarta a letra quando a janela não confere).
     */
/**
     * Fatia 7z, ao norte da prensa: a interface de máquina na caixa de redstone dela, o conector de interface em cima e
     * dois conectores de saída com lâmpadas. Energia cheia no comparador acende o verde-limão; "100% Cheio" na entrada
     * deixa o azul apagado. A máquina ouve o laranja.
     */
    private static void buildMachineInterface(ServerLevel level) {
        for (int x = 13; x <= 19; x++) {
            for (int z = 96; z <= 98; z++) level.setBlock(new BlockPos(x, 199, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        }
        level.setBlock(MI_POS, SWBlocks.MACHINE_INTERFACE.get().defaultBlockState()
                .setValue(net.industrialnexus.steelworks.block.MachineInterfaceBlock.FACING, Direction.SOUTH), Block.UPDATE_ALL);
        level.setBlock(MI_POS.above(), SWBlocks.CONNECTOR_BUNDLED.get().defaultBlockState()
                .setValue(net.industrialnexus.steelworks.block.BundledConnectorBlock.FACING, Direction.DOWN), Block.UPDATE_ALL);
        level.setBlock(MI_LIME, redstoneConnector(true, net.minecraft.world.item.DyeColor.LIME), Block.UPDATE_ALL);
        level.setBlock(MI_LIME.west(), Blocks.REDSTONE_LAMP.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(MI_BLUE, redstoneConnector(true, net.minecraft.world.item.DyeColor.BLUE), Block.UPDATE_ALL);
        level.setBlock(MI_BLUE.east(), Blocks.REDSTONE_LAMP.defaultBlockState(), Block.UPDATE_ALL);
        for (BlockPos point : new BlockPos[]{MI_LIME, MI_BLUE}) {
            linkPoints(level, WireType.REDSTONE, new ConnectionPoint(point, 0), new ConnectionPoint(MI_POS.above(), 0));
        }
        if (level.getBlockEntity(MI_POS) instanceof net.industrialnexus.steelworks.block.entity.MachineInterfaceBlockEntity entity) {
            // a prensa oferece: 0 ligada, 1 entrada de itens, 2 energia; condições: 0 comparador ... 5 cheio (sim/não: 0 sim, 1 não)
            entity.configure("config_0", new net.industrialnexus.steelworks.block.entity.MachineInterfaceBlockEntity.Config(2, 0, net.minecraft.world.item.DyeColor.LIME).encode());
            entity.configure("config_1", new net.industrialnexus.steelworks.block.entity.MachineInterfaceBlockEntity.Config(0, 1, net.minecraft.world.item.DyeColor.RED).encode());
            entity.configure("config_2", new net.industrialnexus.steelworks.block.entity.MachineInterfaceBlockEntity.Config(1, 5, net.minecraft.world.item.DyeColor.BLUE).encode());
            entity.configure("input_color", net.minecraft.world.item.DyeColor.ORANGE.getId());
        }
    }

    /**
     * Fatia 7aa, a leste de tudo: duas torres de rádio da planta do livro em 142 kHz. O vermelho de um bloco de redstone
     * entra pela tomada do meio da esquerda e sai pela da direita, acendendo a lâmpada; a energia é posta na hora da foto.
     */
    private static void buildRadioTowers(ServerLevel level) {
        for (int x = 203; x <= 221; x++) {
            for (int z = 118; z <= 130; z++) level.setBlock(new BlockPos(x, 199, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        }
        for (BlockPos origin : new BlockPos[]{RT_LEFT, RT_RIGHT}) {
            buildPlan(level, "radio_tower", origin);
            if (!SWMultiblocks.RADIO_TOWER.tryForm(level, origin.offset(net.industrialnexus.steelworks.block.entity.RadioTowerBlockEntity.TRIGGER), Direction.SOUTH)) {
                throw new IllegalStateException("a torre de rádio da cena não formou");
            }
            level.setBlock(origin.offset(net.industrialnexus.steelworks.block.entity.RadioTowerBlockEntity.IO).above(), SWBlocks.CONNECTOR_BUNDLED.get().defaultBlockState()
                    .setValue(net.industrialnexus.steelworks.block.BundledConnectorBlock.FACING, Direction.DOWN), Block.UPDATE_ALL);
        }
        if (level.getBlockEntity(RT_RIGHT.offset(net.industrialnexus.steelworks.block.entity.RadioTowerBlockEntity.MASTER))
                instanceof net.industrialnexus.steelworks.block.entity.RadioTowerBlockEntity tower) {
            // memórias diferentes nas cores, para o balão da tela
            int[] saved = {142, 200, 256, 310, 175, 142, 142, 142, 142, 142, 142, 142, 142, 142, 142, 384};
            for (int i = 0; i < 16; i++) {
                tower.menuButton(saved[i]);
                tower.menuButton(net.industrialnexus.steelworks.block.entity.RadioTowerBlockEntity.SAVE_BUTTON + i);
            }
            tower.menuButton(net.industrialnexus.steelworks.block.entity.RadioTowerBlockEntity.DEFAULT_FREQUENCY);
        }
        BlockPos input = new BlockPos(206, 200, 128), output = new BlockPos(217, 200, 128);
        level.setBlock(input, redstoneConnector(false, net.minecraft.world.item.DyeColor.RED), Block.UPDATE_ALL);
        level.setBlock(input.west(), Blocks.REDSTONE_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(output, redstoneConnector(true, net.minecraft.world.item.DyeColor.RED), Block.UPDATE_ALL);
        level.setBlock(output.east(), Blocks.REDSTONE_LAMP.defaultBlockState(), Block.UPDATE_ALL);
        linkPoints(level, WireType.REDSTONE, new ConnectionPoint(input, 0),
                new ConnectionPoint(RT_LEFT.offset(net.industrialnexus.steelworks.block.entity.RadioTowerBlockEntity.IO).above(), 0));
        linkPoints(level, WireType.REDSTONE, new ConnectionPoint(output, 0),
                new ConnectionPoint(RT_RIGHT.offset(net.industrialnexus.steelworks.block.entity.RadioTowerBlockEntity.IO).above(), 0));
    }

/** Fatia 7ab: um caixote comum e um reforçado com nome, ao lado das torres de rádio, com coisas dentro. */
    private static final BlockPos CRATE_PLAIN = new BlockPos(219, 200, 127), CRATE_NAMED = new BlockPos(220, 200, 127);

    private static void buildCrates(ServerLevel level) {
        level.setBlock(CRATE_PLAIN, SWBlocks.CRATE.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(CRATE_NAMED, SWBlocks.REINFORCED_CRATE.get().defaultBlockState(), Block.UPDATE_ALL);
        if (level.getBlockEntity(CRATE_NAMED) instanceof net.industrialnexus.steelworks.block.entity.CrateBlockEntity crate) {
            crate.rename("Minérios");
            crate.setItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.RAW_IRON, 48));
            crate.setItem(1, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.RAW_COPPER, 23));
            crate.setItem(9, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.RAW_GOLD, 7));
            crate.setItem(13, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COAL, 64));
        }
    }

    /**
     * Fatia 7ad: um patamar de passarelas um bloco acima do chão (aço pintado de amarelo e com uma faixa vermelha, alumínio
     * sem tinta e madeira tratada), grade em volta e as três escadas subindo do sul; a de aço só com a grade da esquerda.
     */
    private static void buildCatwalks(ServerLevel level) {
        // chão de pedra emendado no das torres de rádio (que vai até x = 221)
        for (int x = 222; x <= 237; x++) {
            for (int z = 123; z <= 133; z++) level.setBlock(new BlockPos(x, 199, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        }
        for (int x = 226; x <= 229; x++) {
            for (int z = 126; z <= 129; z++) {
                net.minecraft.world.level.block.state.BlockState state = (x <= 227 ? SWBlocks.STEEL_CATWALK : x == 228
                        ? SWBlocks.ALUMINUM_CATWALK : SWBlocks.TREATED_CATWALK).get().defaultBlockState();
                if (x <= 227) state = state.setValue(net.industrialnexus.steelworks.block.deco.CatwalkBlock.DYE,
                        z == 127 ? net.minecraft.world.item.DyeColor.RED : net.minecraft.world.item.DyeColor.YELLOW);
                state = state.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.NORTH, z == 126)
                        .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WEST, x == 226)
                        .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.EAST, x == 229)
                        .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.SOUTH, z == 129 && x == 227);
                level.setBlock(new BlockPos(x, 201, z), state, Block.UPDATE_ALL);
            }
        }
        for (int x : new int[]{226, 229}) level.setBlock(new BlockPos(x, 200, 126), SWBlocks.STEEL_FENCE.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(226, 200, 130), SWBlocks.STEEL_CATWALK_STAIRS.get().defaultBlockState()
                .setValue(net.industrialnexus.steelworks.block.deco.CatwalkBlock.DYE, net.minecraft.world.item.DyeColor.YELLOW)
                .setValue(net.industrialnexus.steelworks.block.deco.CatwalkStairsBlock.RAILING_LEFT, true), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(228, 200, 130), SWBlocks.ALUMINUM_CATWALK_STAIRS.get().defaultBlockState()
                .setValue(net.industrialnexus.steelworks.block.deco.CatwalkStairsBlock.RAILING_LEFT, true)
                .setValue(net.industrialnexus.steelworks.block.deco.CatwalkStairsBlock.RAILING_RIGHT, true), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(229, 200, 130), SWBlocks.TREATED_CATWALK_STAIRS.get().defaultBlockState()
                .setValue(net.industrialnexus.steelworks.block.deco.CatwalkStairsBlock.RAILING_RIGHT, true), Block.UPDATE_ALL);
    }

    /**
     * Fatia 7ae: a estante de caixotes ao lado das passarelas, montada pela planta do livro com a frente para o sul e
     * formada pelo martelo, com caixotes, um reforçado com nome, caixas de shulker de cores e vagas vazias.
     */
    private static final BlockPos SHELF_ORIGIN = new BlockPos(231, 200, 126);

    private static void buildShelf(ServerLevel level) {
        net.industrialnexus.nexus.GuideStructures.Structure plan = net.industrialnexus.nexus.GuideStructures.ALL.get("shelf");
        for (int y = 0; y < plan.sizeY(); y++) {
            for (int z = 0; z < plan.sizeZ(); z++) {
                for (int x = 0; x < plan.sizeX(); x++) {
                    String state = plan.at(x, y, z);
                    if (state == null) continue;
                    try {
                        level.setBlock(SHELF_ORIGIN.offset(x, y, z), net.minecraft.commands.arguments.blocks.BlockStateParser.parseForBlock(
                                net.minecraft.core.registries.BuiltInRegistries.BLOCK, state, false).blockState(), Block.UPDATE_ALL);
                    } catch (com.mojang.brigadier.exceptions.CommandSyntaxException error) {
                        throw new IllegalStateException(error);
                    }
                }
            }
        }
        if (!net.industrialnexus.steelworks.multiblock.SWMultiblocks.SHELF.tryForm(level,
                SHELF_ORIGIN.offset(net.industrialnexus.steelworks.block.entity.ShelfBlockEntity.TRIGGER), net.minecraft.core.Direction.SOUTH)) {
            throw new IllegalStateException("a estante da cena não formou");
        }
        if (!(level.getBlockEntity(SHELF_ORIGIN) instanceof net.industrialnexus.steelworks.block.entity.ShelfBlockEntity shelf)) return;
        net.minecraft.world.item.ItemStack named = new net.minecraft.world.item.ItemStack(SWItems.REINFORCED_CRATE.get());
        named.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Minérios"));
        named.set(net.minecraft.core.component.DataComponents.CONTAINER, net.minecraft.world.item.component.ItemContainerContents.fromItems(java.util.List.of(
                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.RAW_IRON, 48), new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.RAW_GOLD, 9))));
        Object[][] spots = {{1, 2, 1, named}, {0, 1, 1, SWItems.CRATE.get()}, {1, 1, 1, SWItems.CRATE.get()}, {3, 1, 1, SWItems.REINFORCED_CRATE.get()},
                {2, 2, 1, net.minecraft.world.level.block.Blocks.DYED_SHULKER_BOX.pick(net.minecraft.world.item.DyeColor.RED)},
                {3, 2, 1, SWItems.CRATE.get()}, {0, 3, 1, net.minecraft.world.level.block.Blocks.DYED_SHULKER_BOX.pick(net.minecraft.world.item.DyeColor.LIGHT_BLUE)},
                {2, 3, 1, net.minecraft.world.level.block.Blocks.SHULKER_BOX}, {3, 3, 1, SWItems.CRATE.get()}, {1, 2, 0, SWItems.CRATE.get()},
                {2, 2, 0, net.minecraft.world.level.block.Blocks.DYED_SHULKER_BOX.pick(net.minecraft.world.item.DyeColor.LIME)}};
        for (Object[] spot : spots) {
            net.minecraft.world.item.ItemStack stack = spot[3] instanceof net.minecraft.world.item.ItemStack given ? given
                    : new net.minecraft.world.item.ItemStack((net.minecraft.world.level.ItemLike) spot[3]);
            shelf.put(net.industrialnexus.steelworks.block.entity.ShelfBlockEntity.crateIndex(new BlockPos((int) spot[0], (int) spot[1], (int) spot[2])), stack);
        }
    }

    /**
     * Fatia 7af: uma parede de tijolos de pedra com quatro isoladores de passagem, montados pelo martelo: o de BT em tijolo
     * de pedra (some na parede), o de MT em tijolos, o de AT em tábuas de carvalho e o de redstone em tijolo musgoso. Os
     * fios vão a relés (e conectores de redstone) no chão dos dois lados.
     */
    /** Fatia 7ag: os quatro carrinhos num trilho; o do caixote de madeira com carga, os dos barris com água e lava. */
    private static void buildMinecarts(ServerLevel level) {
        for (int x = 222; x <= 233; x++) {
            for (int z = 145; z <= 149; z++) level.setBlock(new BlockPos(x, 199, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        }
        for (int x = 222; x <= 233; x++) {
            level.setBlock(new BlockPos(x, 200, 147), Blocks.RAIL.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.RAIL_SHAPE,
                            net.minecraft.world.level.block.state.properties.RailShape.EAST_WEST), Block.UPDATE_ALL);
        }
        ItemStack crate = new ItemStack(SWItems.MINECART_WOODEN_CRATE.get());
        crate.set(net.minecraft.core.component.DataComponents.CONTAINER, net.minecraft.world.item.component.ItemContainerContents.fromItems(
                java.util.List.of(new ItemStack(Items.IRON_INGOT, 32), new ItemStack(Items.COAL, 64), ItemStack.EMPTY, new ItemStack(Items.GOLD_INGOT, 7))));
        ItemStack water = new ItemStack(SWItems.MINECART_WOODEN_BARREL.get());
        water.set(net.industrialnexus.ic2.registry.IC2Components.STORED_FLUID.get(), new net.industrialnexus.ic2.fluid.StoredFluid(
                net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(net.minecraft.world.level.material.Fluids.WATER), 6 * net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET));
        ItemStack lava = new ItemStack(SWItems.MINECART_METAL_BARREL.get());
        lava.set(net.industrialnexus.ic2.registry.IC2Components.STORED_FLUID.get(), new net.industrialnexus.ic2.fluid.StoredFluid(
                net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(net.minecraft.world.level.material.Fluids.LAVA), 3 * net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET));
        ItemStack[] carts = {crate, new ItemStack(SWItems.MINECART_REINFORCED_CRATE.get()), water, lava};
        for (int i = 0; i < carts.length; i++) {
            var cart = net.minecraft.world.entity.vehicle.minecart.AbstractMinecart.createMinecart(level, 224.5 + i * 2.5, 200.0625, 147.5,
                    net.minecraft.world.entity.EntitySpawnReason.DISPENSER, carts[i], null);
            if (cart == null) throw new IllegalStateException("o item não pôs o carrinho: " + carts[i]);
            level.addFreshEntity(cart);
        }
    }

    /**
     * Fatia 7ah: duas mesas giratórias de frente para cima, com um degrau em cima de cada; a da direita levou um sinal pelo
     * leste e girou o degrau. O lado sul da da esquerda está em meia volta, para as setas longas.
     */
    private static final BlockPos TURNTABLE_LEFT = new BlockPos(226, 200, 153);
    private static void buildTurntables(ServerLevel level) {
        for (int x = 222; x <= 233; x++) {
            for (int z = 151; z <= 157; z++) level.setBlock(new BlockPos(x, 199, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        }
        for (BlockPos table : new BlockPos[]{TURNTABLE_LEFT, TURNTABLE_LEFT.east(3)}) {
            level.setBlock(table, SWBlocks.TURNTABLE.get().defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(table.above(), Blocks.OAK_STAIRS.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.StairBlock.FACING, net.minecraft.core.Direction.NORTH), Block.UPDATE_ALL);
        }
        level.setBlock(TURNTABLE_LEFT.east(4), Blocks.REDSTONE_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
        if (level.getBlockEntity(TURNTABLE_LEFT) instanceof net.industrialnexus.steelworks.block.entity.TurntableBlockEntity table) {
            table.cycle(net.minecraft.core.Direction.SOUTH);
        }
    }

    /**
     * Fatia 7ai: o roteador de itens, com um funil em cima e baús a leste, ao norte e ao sul. Os filtros: lingotes a leste
     * (por rótulo), um tronco ao norte (por rótulo, o dos troncos), pedregulho em cima; o sul ignora o desgaste.
     */
    private static final BlockPos ROUTER = new BlockPos(231, 200, 154);
    private static void buildRouter(ServerLevel level) {
        level.setBlock(ROUTER, SWBlocks.SORTER.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(ROUTER.above(), Blocks.HOPPER.defaultBlockState(), Block.UPDATE_ALL);
        for (net.minecraft.core.Direction side : new net.minecraft.core.Direction[]{net.minecraft.core.Direction.EAST,
                net.minecraft.core.Direction.NORTH, net.minecraft.core.Direction.SOUTH}) {
            level.setBlock(ROUTER.relative(side), Blocks.CHEST.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.ChestBlock.FACING, side), Block.UPDATE_ALL);
        }
        if (!(level.getBlockEntity(ROUTER) instanceof net.industrialnexus.steelworks.block.entity.SorterBlockEntity sorter)) return;
        var east = net.minecraft.core.Direction.EAST;
        var north = net.minecraft.core.Direction.NORTH;
        net.minecraft.world.item.Item[] ingots = {Items.IRON_INGOT, Items.GOLD_INGOT, Items.COPPER_INGOT};
        for (int i = 0; i < ingots.length; i++) {
            sorter.filter().setItem(net.industrialnexus.steelworks.block.entity.SorterBlockEntity.slotId(east, i), new ItemStack(ingots[i]));
        }
        sorter.setConfig(east, new net.industrialnexus.steelworks.block.entity.SorterBlockEntity.FilterConfig(true, false, false));
        sorter.filter().setItem(net.industrialnexus.steelworks.block.entity.SorterBlockEntity.slotId(north, 0), new ItemStack(Items.OAK_LOG));
        sorter.setConfig(north, new net.industrialnexus.steelworks.block.entity.SorterBlockEntity.FilterConfig(true, false, false));
        sorter.setSelectedTag(net.industrialnexus.steelworks.block.entity.SorterBlockEntity.slotId(north, 0),
                net.minecraft.resources.Identifier.withDefaultNamespace("logs"));
        sorter.filter().setItem(net.industrialnexus.steelworks.block.entity.SorterBlockEntity.slotId(net.minecraft.core.Direction.UP, 4),
                new ItemStack(Items.COBBLESTONE));
        sorter.setConfig(net.minecraft.core.Direction.SOUTH, new net.industrialnexus.steelworks.block.entity.SorterBlockEntity.FilterConfig(false, true, true));
    }

    /**
     * Fatia 7aj: o roteador de fluidos, com caldeirões a oeste (água), ao norte (lava) e ao sul (vazio). Os filtros: água
     * a oeste, lava ao norte, creosoto em cima; o sul não compara os componentes.
     */
    private static final BlockPos FLUID_ROUTER = new BlockPos(224, 200, 156);
    private static void buildFluidRouter(ServerLevel level) {
        level.setBlock(FLUID_ROUTER, SWBlocks.FLUID_SORTER.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(FLUID_ROUTER.west(), Blocks.WATER_CAULDRON.defaultBlockState()
                .setValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL, 3), Block.UPDATE_ALL);
        level.setBlock(FLUID_ROUTER.north(), Blocks.LAVA_CAULDRON.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(FLUID_ROUTER.south(), Blocks.CAULDRON.defaultBlockState(), Block.UPDATE_ALL);
        if (!(level.getBlockEntity(FLUID_ROUTER) instanceof net.industrialnexus.steelworks.block.entity.FluidSorterBlockEntity sorter)) return;
        sorter.setFilter(net.industrialnexus.steelworks.block.entity.FluidSorterBlockEntity.slotId(net.minecraft.core.Direction.WEST, 0),
                net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(net.minecraft.world.level.material.Fluids.WATER));
        sorter.setFilter(net.industrialnexus.steelworks.block.entity.FluidSorterBlockEntity.slotId(net.minecraft.core.Direction.NORTH, 1),
                net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(net.minecraft.world.level.material.Fluids.LAVA));
        sorter.setFilter(net.industrialnexus.steelworks.block.entity.FluidSorterBlockEntity.slotId(net.minecraft.core.Direction.UP, 4),
                net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(net.industrialnexus.ic2.fluid.IC2Fluids.CREOSOTE.fluid()));
        sorter.setSortWithComponents(net.minecraft.core.Direction.SOUTH, false);
    }

    /**
     * Fatia 7ak: o loteador de itens de frente para o leste, com um funil atrás e um baú na frente, parado por um bloco de
     * redstone embaixo para o lote ficar à vista. Filtros: 4 ferros, 2 ouros e 8 redstones; cores vermelha, vermelha e azul.
     */
    private static final BlockPos BATCHER = new BlockPos(228, 200, 156);
    private static void buildBatcher(ServerLevel level) {
        level.setBlock(BATCHER.below(), Blocks.REDSTONE_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(BATCHER, SWBlocks.ITEM_BATCHER.get().defaultBlockState()
                .setValue(net.industrialnexus.steelworks.block.ItemBatcherBlock.FACING, net.minecraft.core.Direction.EAST), Block.UPDATE_ALL);
        level.setBlock(BATCHER.west(), Blocks.HOPPER.defaultBlockState()
                .setValue(net.minecraft.world.level.block.HopperBlock.FACING, net.minecraft.core.Direction.EAST), Block.UPDATE_ALL);
        level.setBlock(BATCHER.east(), Blocks.CHEST.defaultBlockState()
                .setValue(net.minecraft.world.level.block.ChestBlock.FACING, net.minecraft.core.Direction.SOUTH), Block.UPDATE_ALL);
        if (!(level.getBlockEntity(BATCHER) instanceof net.industrialnexus.steelworks.block.entity.ItemBatcherBlockEntity batcher)) return;
        batcher.filters().setItem(0, new ItemStack(Items.IRON_INGOT, 4));
        batcher.filters().setItem(1, new ItemStack(Items.GOLD_INGOT, 2));
        batcher.filters().setItem(2, new ItemStack(Items.REDSTONE, 8));
        batcher.buffers().setItem(0, new ItemStack(Items.IRON_INGOT, 6));
        batcher.buffers().setItem(1, new ItemStack(Items.GOLD_INGOT, 1));
        batcher.buffers().setItem(2, new ItemStack(Items.REDSTONE, 8));
        batcher.setColor(0, net.minecraft.world.item.DyeColor.RED);
        batcher.setColor(1, net.minecraft.world.item.DyeColor.RED);
        batcher.setColor(2, net.minecraft.world.item.DyeColor.BLUE);
    }

    /**
     * Fatia 7al: as calhas. À esquerda, uma torre de ferro e aço sobre um baú, com um funil em cima; no meio, a de cobre com
     * uma esteira entrando pelo oeste (a parede daquele lado some); à direita, o canto vermelho virado para um baú. Atrás,
     * uma fila de calhas coloridas.
     */
    private static final BlockPos CHUTES = new BlockPos(223, 200, 163);
    private static void buildChutes(ServerLevel level) {
        for (int x = 222; x <= 233; x++) {
            for (int z = 159; z <= 166; z++) level.setBlock(new BlockPos(x, 199, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        }
        java.util.function.Function<String, net.minecraft.world.level.block.state.BlockState> chute =
                kind -> SWBlocks.CHUTES.get(kind).get().defaultBlockState();
        level.setBlock(CHUTES, Blocks.CHEST.defaultBlockState()
                .setValue(net.minecraft.world.level.block.ChestBlock.FACING, net.minecraft.core.Direction.SOUTH), Block.UPDATE_ALL);
        level.setBlock(CHUTES.above(), chute.apply("iron"), Block.UPDATE_ALL);
        level.setBlock(CHUTES.above(2), chute.apply("steel"), Block.UPDATE_ALL);
        level.setBlock(CHUTES.above(3), Blocks.HOPPER.defaultBlockState()
                .setValue(net.minecraft.world.level.block.HopperBlock.FACING, net.minecraft.core.Direction.DOWN), Block.UPDATE_ALL);
        BlockPos copper = CHUTES.east(3);
        level.setBlock(copper.west(), SWBlocks.CONVEYOR_BASIC.get().defaultBlockState()
                .setValue(net.industrialnexus.steelworks.block.conveyor.ConveyorBlock.FACING, net.minecraft.core.Direction.EAST), Block.UPDATE_ALL);
        level.setBlock(copper, chute.apply("copper"), Block.UPDATE_ALL);
        BlockPos corner = CHUTES.east(6);
        level.setBlock(corner, chute.apply("red").setValue(net.industrialnexus.steelworks.block.ChuteBlock.DIAGONAL, true)
                .setValue(net.industrialnexus.steelworks.block.ChuteBlock.FACING, net.minecraft.core.Direction.EAST), Block.UPDATE_ALL);
        level.setBlock(corner.above(), chute.apply("aluminum"), Block.UPDATE_ALL);
        level.setBlock(corner.east(), Blocks.CHEST.defaultBlockState()
                .setValue(net.minecraft.world.level.block.ChestBlock.FACING, net.minecraft.core.Direction.SOUTH), Block.UPDATE_ALL);
        String[] colors = {"white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "cyan", "purple", "blue"};
        for (int i = 0; i < colors.length; i++) level.setBlock(new BlockPos(223 + i, 200, 160), chute.apply(colors[i]), Block.UPDATE_ALL);
    }

    /** Fatia 7am: a escotilha de itens presa na face sul de um baú, no canto do chão das calhas. */
    private static final BlockPos HATCH_CHEST = new BlockPos(232, 200, 165);
    private static void buildHatch(ServerLevel level) {
        level.setBlock(HATCH_CHEST, Blocks.CHEST.defaultBlockState()
                .setValue(net.minecraft.world.level.block.ChestBlock.FACING, net.minecraft.core.Direction.WEST), Block.UPDATE_ALL);
        level.setBlock(HATCH_CHEST.south(), SWBlocks.ITEM_HATCH.get().defaultBlockState()
                .setValue(net.industrialnexus.steelworks.block.HatchBlock.FACING, net.minecraft.core.Direction.SOUTH), Block.UPDATE_ALL);
    }

    /**
     * Fatia 7an: a válvula de cano entre dois canos, com a seta para o leste; o barril de cima despeja e o de baixo, do
     * outro lado, recebe. Uma alavanca no lado sul mostra a peça de ligação.
     */
    private static final BlockPos VALVE = new BlockPos(225, 201, 176);
    private static void buildValve(ServerLevel level) {
        for (int x = 222; x <= 229; x++) {
            for (int z = 174; z <= 179; z++) level.setBlock(new BlockPos(x, 199, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        }
        level.setBlock(VALVE.west().above(), SWBlocks.WOODEN_BARREL.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(VALVE.west(), SWBlocks.FLUID_PIPE.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(VALVE, SWBlocks.PIPE_VALVE.get().defaultBlockState()
                .setValue(net.industrialnexus.steelworks.block.PipeValveBlock.FACING, net.minecraft.core.Direction.EAST), Block.UPDATE_ALL);
        level.setBlock(VALVE.east(), SWBlocks.FLUID_PIPE.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(VALVE.east().below(), SWBlocks.WOODEN_BARREL.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(VALVE.south(), Blocks.LEVER.defaultBlockState()
                .setValue(net.minecraft.world.level.block.LeverBlock.FACE, net.minecraft.world.level.block.state.properties.AttachFace.WALL)
                .setValue(net.minecraft.world.level.block.LeverBlock.FACING, net.minecraft.core.Direction.SOUTH), Block.UPDATE_ALL);
        if (level.getBlockEntity(VALVE.west().above()) instanceof net.industrialnexus.steelworks.block.entity.BarrelBlockEntity barrel) {
            barrel.setFluid(net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(net.minecraft.world.level.material.Fluids.WATER),
                    8 * net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET);
        }
    }

    /**
     * Fatia 7ao: cortinas de tiras. Uma parede de tijolos com dois buracos de esteira, cada um tapado por uma cortina presa
     * na parede (branca e vermelha); na frente, uma viga com cortinas coloridas presas no teto.
     */
    private static void buildCurtains(ServerLevel level) {
        for (int x = 221; x <= 230; x++) {
            for (int z = 180; z <= 190; z++) level.setBlock(new BlockPos(x, 199, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
            for (int y = 200; y <= 202; y++) level.setBlock(new BlockPos(x, y, 182), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_ALL);
            if (x >= 222 && x <= 229) level.setBlock(new BlockPos(x, 201, 188), Blocks.SMOOTH_STONE.defaultBlockState(), Block.UPDATE_ALL);
        }
        for (int hole : new int[]{224, 227}) {
            level.setBlock(new BlockPos(hole, 200, 182), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            for (int z = 181; z <= 183; z++) {
                level.setBlock(new BlockPos(hole, 200, z), SWBlocks.CONVEYOR_BASIC.get().defaultBlockState()
                        .setValue(net.industrialnexus.steelworks.block.conveyor.ConveyorBlock.FACING, net.minecraft.core.Direction.SOUTH), Block.UPDATE_ALL);
            }
        }
        curtain(level, new BlockPos(224, 201, 183), false, -1);
        curtain(level, new BlockPos(227, 201, 183), false, 0xB02E26);
        int[] colours = {-1, 0xF9801D, 0x80C71F, 0x3AB3DA, 0x3C44AA, 0x8932B8, 0xB02E26, 0xFED83D};
        for (int i = 0; i < colours.length; i++) curtain(level, new BlockPos(222 + i, 200, 188), true, colours[i]);
    }

    /** Fatia 7ap: duas estações de carga viradas para o sul, a da esquerda com uma bateria pela metade carregando. */
    private static void buildChargers(ServerLevel level) {
        for (int x = 228; x <= 229; x++) {
            level.setBlock(new BlockPos(x, 200, 185), SWBlocks.CHARGING_STATION.get().defaultBlockState()
                    .setValue(net.industrialnexus.steelworks.block.ChargingStationBlock.FACING, net.minecraft.core.Direction.SOUTH), Block.UPDATE_ALL);
        }
        if (level.getBlockEntity(new BlockPos(228, 200, 185)) instanceof net.industrialnexus.steelworks.block.entity.ChargingStationBlockEntity station) {
            net.minecraft.world.item.ItemStack battery = new net.minecraft.world.item.ItemStack(net.industrialnexus.ic2.registry.IC2AutoItems.RE_BATTERY.get());
            net.industrialnexus.energy.content.item.EnergyItems.setStored(battery,
                    ((net.industrialnexus.energy.content.item.EnergyItem) battery.getItem()).energyCapacity(battery) / 2);
            station.setStoredEnergy(net.industrialnexus.steelworks.block.entity.ChargingStationBlockEntity.CAPACITY);
            station.inventory().setItem(0, battery);
        }
    }

    /**
     * Fatia 7aq: um eletroímã virado para o sul num chão só dele (z 193–202), longe das esteiras e calhas das outras
     * cenas, com seis itens soltos que ele junta na frente.
     */
    private static void buildMagnet(ServerLevel level) {
        for (int x = 221; x <= 230; x++) {
            for (int z = 193; z <= 202; z++) level.setBlock(new BlockPos(x, 199, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        }
        // fatia 7ar: uma sirene de pé no chão e outra presa numa parede ao norte
        for (int x = 221; x <= 224; x++) for (int y = 200; y <= 202; y++) level.setBlock(new BlockPos(x, y, 193), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(222, 200, 194), SWBlocks.SIREN.get().defaultBlockState()
                .setValue(net.industrialnexus.steelworks.block.SirenBlock.FACING, net.minecraft.core.Direction.UP), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(223, 201, 194), SWBlocks.SIREN.get().defaultBlockState()
                .setValue(net.industrialnexus.steelworks.block.SirenBlock.FACING, net.minecraft.core.Direction.NORTH), Block.UPDATE_ALL);
        BlockPos magnet = new BlockPos(225, 200, 195);
        level.setBlock(magnet, SWBlocks.ELECTROMAGNET.get().defaultBlockState()
                .setValue(net.industrialnexus.steelworks.block.ElectromagnetBlock.FACING, net.minecraft.core.Direction.SOUTH), Block.UPDATE_ALL);
        if (level.getBlockEntity(magnet) instanceof net.industrialnexus.steelworks.block.entity.ElectromagnetBlockEntity entity) {
            entity.setStoredEnergy(net.industrialnexus.steelworks.block.entity.ElectromagnetBlockEntity.CAPACITY);
        }
        net.minecraft.world.item.Item[] kinds = {net.minecraft.world.item.Items.IRON_INGOT, net.minecraft.world.item.Items.GOLD_INGOT,
                net.minecraft.world.item.Items.COPPER_INGOT, net.minecraft.world.item.Items.REDSTONE, net.minecraft.world.item.Items.COAL,
                net.minecraft.world.item.Items.COBBLESTONE};
        double[][] spots = {{222.5, 199.5}, {228.5, 200.5}, {225.5, 201.5}, {223.5, 197.5}, {227.5, 198.5}, {224.5, 200.5}};
        for (int i = 0; i < kinds.length; i++) {
            net.minecraft.world.entity.item.ItemEntity item = new net.minecraft.world.entity.item.ItemEntity(level, spots[i][0], 200.0, spots[i][1],
                    new net.minecraft.world.item.ItemStack(kinds[i]));
            item.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
            item.setNoPickUpDelay();
            level.addFreshEntity(item);
        }
    }

    /**
     * Fatia 7as: um gerador do IC2 com carvão para muito tempo, um conector em cima e duas lanternas elétricas em fila:
     * a primeira de pé no chão, a segunda virada pelo martelo (o fio prende em cima). Parede atrás para o contraste.
     */
    private static void buildLanterns(ServerLevel level) {
        for (int x = 221; x <= 230; x++) {
            for (int z = 205; z <= 212; z++) level.setBlock(new BlockPos(x, 199, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
            for (int y = 200; y <= 204; y++) level.setBlock(new BlockPos(x, y, 206), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_ALL);
        }
        BlockPos generator = new BlockPos(222, 200, 208);
        level.setBlock(generator, net.industrialnexus.ic2.registry.IC2AutoBlocks.GENERATOR.get().defaultBlockState(), Block.UPDATE_ALL);
        if (level.getBlockEntity(generator) instanceof net.industrialnexus.ic2.block.entity.MachineBlockEntity machine) {
            machine.getInventory().setItem(1, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COAL, 64));
        }
        BlockPos connector = generator.above();
        level.setBlock(connector, SWBlocks.CONNECTORS.get(ConnectorKind.LV).get().defaultBlockState().setValue(ConnectorBlock.FACING, Direction.DOWN), Block.UPDATE_ALL);
        BlockPos standing = new BlockPos(225, 200, 208), flipped = new BlockPos(228, 202, 208);
        level.setBlock(standing, SWBlocks.ELECTRIC_LANTERN.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(flipped, SWBlocks.ELECTRIC_LANTERN.get().defaultBlockState()
                .setValue(net.industrialnexus.steelworks.block.ElectricLanternBlock.FACING, Direction.UP), Block.UPDATE_ALL);
        linkPoints(level, WireType.COPPER, new ConnectionPoint(connector, 0), new ConnectionPoint(standing, 0));
        linkPoints(level, WireType.COPPER, new ConnectionPoint(standing, 0), new ConnectionPoint(flipped, 0));
        // fatia 7at: o holofote no chão, ligado pela lanterna virada, com redstone ao lado; a cabeça inclinada a 45° e
        // girada dois passos
        BlockPos floodlight = new BlockPos(229, 200, 211);
        level.setBlock(floodlight, SWBlocks.FLOODLIGHT.get().defaultBlockState()
                .setValue(net.industrialnexus.steelworks.block.FloodlightBlock.FACING, Direction.UP), Block.UPDATE_ALL);
        level.setBlock(floodlight.east(), Blocks.REDSTONE_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
        if (level.getBlockEntity(floodlight) instanceof net.industrialnexus.steelworks.block.entity.FloodlightBlockEntity entity) {
            entity.placed(Direction.UP, 180.0F, 0.0F);
            for (int i = 0; i < 4; i++) entity.turnX(false);
            for (int i = 0; i < 2; i++) entity.turnY(false);
        }
        linkPoints(level, WireType.COPPER, new ConnectionPoint(flipped, 0), new ConnectionPoint(floodlight, 0));
    }

    private static void curtain(ServerLevel level, BlockPos pos, boolean ceiling, int colour) {
        net.minecraft.world.level.block.state.BlockState state = SWBlocks.STRIP_CURTAIN.get().defaultBlockState()
                .setValue(net.industrialnexus.steelworks.block.StripCurtainBlock.FACING, net.minecraft.core.Direction.NORTH)
                .setValue(net.industrialnexus.steelworks.block.StripCurtainBlock.CEILING_ATTACHED, ceiling);
        level.setBlock(pos, state, Block.UPDATE_ALL);
        if (colour != -1 && level.getBlockEntity(pos) instanceof net.industrialnexus.steelworks.block.entity.StripCurtainBlockEntity entity) {
            net.minecraft.world.item.ItemStack dyed = new net.minecraft.world.item.ItemStack(SWBlocks.STRIP_CURTAIN.get());
            dyed.set(net.minecraft.core.component.DataComponents.DYED_COLOR, new net.minecraft.world.item.component.DyedItemColor(colour));
            entity.applyComponentsFromItemStack(dyed);
            entity.setChanged();
            level.sendBlockUpdated(pos, state, state, Block.UPDATE_ALL);
        }
    }

    private static void buildFeedthroughs(ServerLevel level) {
        for (int x = 222; x <= 237; x++) {
            for (int z = 134; z <= 142; z++) level.setBlock(new BlockPos(x, 199, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        }
        for (int x = 224; x <= 234; x++) {
            for (int y = 200; y <= 202; y++) level.setBlock(new BlockPos(x, y, 138), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_ALL);
        }
        Object[][] holes = {
                {225, ConnectorKind.LV, ConnectorKind.LV_RELAY, WireType.COPPER, Blocks.STONE_BRICKS},
                {228, ConnectorKind.MV, ConnectorKind.MV_RELAY, WireType.ELECTRUM, Blocks.BRICKS},
                {231, ConnectorKind.HV, ConnectorKind.HV_RELAY, WireType.STEEL, Blocks.OAK_PLANKS},
                {233, null, null, WireType.REDSTONE, Blocks.MOSSY_STONE_BRICKS}};
        for (Object[] hole : holes) {
            int x = (int) hole[0];
            WireType type = (WireType) hole[3];
            level.setBlock(new BlockPos(x, 201, 138), ((Block) hole[4]).defaultBlockState(), Block.UPDATE_ALL);
            BlockPos south = new BlockPos(x, 201, 137), north = new BlockPos(x, 201, 139);
            BlockPos southEnd = new BlockPos(x, 200, 135), northEnd = new BlockPos(x, 200, 141);
            if (hole[1] instanceof ConnectorKind kind) {
                ConnectorKind relay = (ConnectorKind) hole[2];
                side(level, south, Direction.SOUTH, kind);
                side(level, north, Direction.NORTH, kind);
                side(level, southEnd, Direction.DOWN, relay);
                side(level, northEnd, Direction.DOWN, relay);
            } else {
                BlockState redstone = SWBlocks.CONNECTOR_REDSTONE.get().defaultBlockState();
                level.setBlock(south, redstone.setValue(net.industrialnexus.steelworks.block.RedstoneConnectorBlock.FACING, Direction.SOUTH), Block.UPDATE_ALL);
                level.setBlock(north, redstone.setValue(net.industrialnexus.steelworks.block.RedstoneConnectorBlock.FACING, Direction.NORTH), Block.UPDATE_ALL);
                level.setBlock(southEnd, redstone.setValue(net.industrialnexus.steelworks.block.RedstoneConnectorBlock.FACING, Direction.DOWN), Block.UPDATE_ALL);
                level.setBlock(northEnd, redstone.setValue(net.industrialnexus.steelworks.block.RedstoneConnectorBlock.FACING, Direction.DOWN)
                        .setValue(net.industrialnexus.steelworks.block.RedstoneConnectorBlock.OUTPUT, true)
                        .setValue(net.industrialnexus.steelworks.block.RedstoneConnectorBlock.CHANNEL, net.minecraft.world.item.DyeColor.RED), Block.UPDATE_ALL);
            }
            linkPoints(level, type, new ConnectionPoint(southEnd, 0), new ConnectionPoint(south, 0));
            linkPoints(level, type, new ConnectionPoint(north, 0), new ConnectionPoint(northEnd, 0));
            if (!net.industrialnexus.steelworks.wire.Feedthroughs.tryForm(level, south)) {
                throw new IllegalStateException("o isolador de passagem da cena não formou em x = " + x);
            }
        }
    }

    /** Energia cheia nas duas torres (elas gastam 128 por batida e a cena corre minutos antes da foto). */
    private static void powerRadioTowers(net.minecraft.server.MinecraftServer server) {
        for (BlockPos origin : new BlockPos[]{RT_LEFT, RT_RIGHT}) {
            if (server.overworld().getBlockEntity(origin.offset(net.industrialnexus.steelworks.block.entity.RadioTowerBlockEntity.MASTER))
                    instanceof net.industrialnexus.steelworks.block.entity.RadioTowerBlockEntity tower) {
                tower.setStoredEnergy(origin == RT_LEFT ? net.industrialnexus.steelworks.block.entity.RadioTowerBlockEntity.CAPACITY
                        : net.industrialnexus.steelworks.block.entity.RadioTowerBlockEntity.CAPACITY * 3 / 5);
            }
        }
    }

        private static void typeOnScreen(ClientGameTestContext context, String text) {
        context.runOnClient(minecraft -> text.chars().forEach(c -> minecraft.gui.screen().charTyped(new net.minecraft.client.input.CharacterEvent(c))));
    }

    private static net.industrialnexus.steelworks.logic.LogicCircuit.Instruction circuit(net.industrialnexus.steelworks.logic.LogicCircuit.Operator operator,
            String output, String... inputs) {
        var registers = java.util.Arrays.stream(inputs).map(net.industrialnexus.steelworks.logic.LogicCircuit.Register::valueOf).toList();
        return new net.industrialnexus.steelworks.logic.LogicCircuit.Instruction(operator,
                net.industrialnexus.steelworks.logic.LogicCircuit.Register.valueOf(output), registers);
    }

    /** Fatia 7v: a entrada vermelha (com um bloco de redstone a oeste), as saídas e a sonda presa num baú. */
    private static final BlockPos RS_INPUT = new BlockPos(158, 200, 120);
    private static final BlockPos RS_RED = new BlockPos(162, 200, 123);
    private static final BlockPos RS_LIME = new BlockPos(158, 200, 125);
    private static final BlockPos RS_PROBE = new BlockPos(166, 200, 120);
    private static final BlockPos RS_YELLOW = new BlockPos(167, 200, 125);

    private static BlockState redstoneConnector(boolean output, net.minecraft.world.item.DyeColor channel) {
        return SWBlocks.CONNECTOR_REDSTONE.get().defaultBlockState().setValue(net.industrialnexus.steelworks.block.RedstoneConnectorBlock.FACING, Direction.DOWN)
                .setValue(net.industrialnexus.steelworks.block.RedstoneConnectorBlock.OUTPUT, output)
                .setValue(net.industrialnexus.steelworks.block.RedstoneConnectorBlock.CHANNEL, channel);
    }

    /**
     * Fatia 7v, a leste das redomas: a entrada no vermelho leva o sinal à saída vermelha (lâmpada acesa) e não à verde
     * (apagada); a sonda lê o baú, manda no amarelo (outra lâmpada acesa) e recebe o vermelho.
     */
    private static void buildRedstoneWires(ServerLevel level) {
        for (int x = 156; x <= 170; x++) {
            for (int z = 117; z <= 129; z++) level.setBlock(new BlockPos(x, 199, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        }
        level.setBlock(RS_PROBE.below(), Blocks.CHEST.defaultBlockState(), Block.UPDATE_ALL);
        if (level.getBlockEntity(RS_PROBE.below()) instanceof net.minecraft.world.Container chest) {
            for (int slot = 0; slot < 20; slot++) chest.setItem(slot, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COBBLESTONE, 64));
        }
        level.setBlock(RS_INPUT, redstoneConnector(false, net.minecraft.world.item.DyeColor.RED), Block.UPDATE_ALL);
        level.setBlock(RS_RED, redstoneConnector(true, net.minecraft.world.item.DyeColor.RED), Block.UPDATE_ALL);
        level.setBlock(RS_LIME, redstoneConnector(true, net.minecraft.world.item.DyeColor.LIME), Block.UPDATE_ALL);
        level.setBlock(RS_YELLOW, redstoneConnector(true, net.minecraft.world.item.DyeColor.YELLOW), Block.UPDATE_ALL);
        level.setBlock(RS_PROBE, SWBlocks.CONNECTOR_PROBE.get().defaultBlockState()
                .setValue(net.industrialnexus.steelworks.block.RedstoneProbeBlock.FACING, Direction.DOWN)
                .setValue(net.industrialnexus.steelworks.block.RedstoneProbeBlock.CHANNEL, net.minecraft.world.item.DyeColor.RED)
                .setValue(net.industrialnexus.steelworks.block.RedstoneProbeBlock.SENDING, net.minecraft.world.item.DyeColor.YELLOW), Block.UPDATE_ALL);
        level.setBlock(RS_INPUT.west(), Blocks.REDSTONE_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
        for (BlockPos lamp : new BlockPos[]{RS_RED.east(), RS_LIME.east(), RS_YELLOW.east(), RS_PROBE.east()}) {
            level.setBlock(lamp, Blocks.REDSTONE_LAMP.defaultBlockState(), Block.UPDATE_ALL);
        }
        linkPoints(level, WireType.REDSTONE, new ConnectionPoint(RS_INPUT, 0), new ConnectionPoint(RS_RED, 0));
        linkPoints(level, WireType.REDSTONE, new ConnectionPoint(RS_INPUT, 0), new ConnectionPoint(RS_LIME, 0));
        linkPoints(level, WireType.REDSTONE, new ConnectionPoint(RS_INPUT, 0), new ConnectionPoint(RS_PROBE, 0));
        linkPoints(level, WireType.REDSTONE, new ConnectionPoint(RS_PROBE, 0), new ConnectionPoint(RS_YELLOW, 0));
    }

    /** As redomas da cena, de oeste para leste, em (137..151, 200, 120); a portinhola (o lado oposto ao FACING) para o sul. */
    private static final BlockPos[] CLOCHES = new BlockPos[8];
    static {
        for (int i = 0; i < CLOCHES.length; i++) CLOCHES[i] = new BlockPos(137 + 2 * i, 200, 120);
    }
    /** Semente, solo, fluido e quanto da receita ela já cresceu, uma por redoma: um de cada jeito de desenhar. */
    private static final Object[][] CLOCHE_PLANTS = {
            {net.minecraft.world.item.Items.WHEAT_SEEDS, net.minecraft.world.item.Items.DIRT, net.minecraft.world.level.material.Fluids.WATER, 0.9F},
            {net.minecraft.world.item.Items.PUMPKIN_SEEDS, net.minecraft.world.item.Items.DIRT, net.minecraft.world.level.material.Fluids.WATER, 0.85F},
            {net.minecraft.world.item.Items.SUNFLOWER, net.minecraft.world.item.Items.DIRT, net.minecraft.world.level.material.Fluids.WATER, 0.9F},
            {net.minecraft.world.item.Items.BAMBOO, net.minecraft.world.item.Items.DIRT, net.minecraft.world.level.material.Fluids.WATER, 0.6F},
            {null, net.minecraft.world.item.Items.DIRT, net.minecraft.world.level.material.Fluids.WATER, 0.95F},
            {net.minecraft.world.item.Items.RED_MUSHROOM, net.minecraft.world.item.Items.MYCELIUM, net.minecraft.world.level.material.Fluids.WATER, 0.8F},
            {net.minecraft.world.item.Items.CRIMSON_FUNGUS, net.minecraft.world.item.Items.CRIMSON_NYLIUM, net.minecraft.world.level.material.Fluids.LAVA, 0.8F},
            {net.minecraft.world.item.Items.CHORUS_FLOWER, net.minecraft.world.item.Items.END_STONE, net.minecraft.world.level.material.Fluids.WATER, 0.7F},
    };

    /** Fatia 7u, a leste do observador: oito redomas sobre um chão de pedra. */
    private static void buildCloches(ServerLevel level) {
        for (int x = 135; x <= 153; x++) {
            for (int z = 117; z <= 130; z++) level.setBlock(new BlockPos(x, 199, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        }
        BlockState state = SWBlocks.GARDEN_CLOCHE.get().defaultBlockState()
                .setValue(net.industrialnexus.steelworks.block.GardenClocheBlock.FACING, Direction.NORTH);
        for (BlockPos pos : CLOCHES) {
            level.setBlock(pos, state, Block.UPDATE_ALL);
            state.getBlock().setPlacedBy(level, pos, state, null, net.minecraft.world.item.ItemStack.EMPTY);
        }
    }

    /** Energia, fluido, solo, semente e fertilizante industrial em cada redoma; a dose sai na batida seguinte. */
    private static void chargeCloches(net.minecraft.server.MinecraftServer server) {
        for (int i = 0; i < CLOCHES.length; i++) {
            if (!(server.overworld().getBlockEntity(CLOCHES[i]) instanceof net.industrialnexus.steelworks.block.entity.GardenClocheBlockEntity cloche)) continue;
            Object[] plant = CLOCHE_PLANTS[i];
            net.minecraft.world.item.Item seed = plant[0] == null ? SWItems.HEMP_SEEDS.get() : (net.minecraft.world.item.Item) plant[0];
            cloche.energy().setStored(cloche.energy().capacity());
            cloche.inventory().setItem(net.industrialnexus.steelworks.block.entity.GardenClocheBlockEntity.SLOT_SEED, new net.minecraft.world.item.ItemStack(seed));
            cloche.inventory().setItem(net.industrialnexus.steelworks.block.entity.GardenClocheBlockEntity.SLOT_SOIL,
                    new net.minecraft.world.item.ItemStack((net.minecraft.world.item.Item) plant[1]));
            cloche.inventory().setItem(net.industrialnexus.steelworks.block.entity.GardenClocheBlockEntity.SLOT_FERTILIZER,
                    new net.minecraft.world.item.ItemStack(SWItems.INDUSTRIAL_FERTILIZER.get(), 8));
            cloche.setFluid((net.minecraft.world.level.material.Fluid) plant[2], net.industrialnexus.steelworks.block.entity.GardenClocheBlockEntity.TANK);
        }
    }

    /** Cada planta no ponto de crescimento da tabela. */
    private static void growCloches(net.minecraft.server.MinecraftServer server) {
        for (int i = 0; i < CLOCHES.length; i++) {
            if (!(server.overworld().getBlockEntity(CLOCHES[i]) instanceof net.industrialnexus.steelworks.block.entity.GardenClocheBlockEntity cloche)) continue;
            var recipe = cloche.recipe();
            if (recipe == null) throw new IllegalStateException("a redoma " + i + " da cena não tem receita");
            cloche.setGrowth(recipe.time() * (Float) CLOCHE_PLANTS[i][3]);
        }
        // a redoma, a lâmpada e o fertilizante na barra, para ver os itens
        var inventory = server.getPlayerList().getPlayers().getFirst().getInventory();
        inventory.setItem(3, new net.minecraft.world.item.ItemStack(SWBlocks.GARDEN_CLOCHE.get()));
        inventory.setItem(4, new net.minecraft.world.item.ItemStack(SWItems.LIGHT_BULB.get()));
        inventory.setItem(5, new net.minecraft.world.item.ItemStack(SWItems.INDUSTRIAL_FERTILIZER.get()));
    }

    /** O mestre do observador ressonante da cena: a casa (1, 2, 1) da planta posta em (129, 200, 118), frente para o sul. */
    private static final BlockPos OBSERVER = new BlockPos(130, 202, 119);

    /** Fatia 7t, a leste da escavadeira: o observador ressonante sobre um chão de pedra. */
    private static void buildObserver(ServerLevel level) {
        for (int x = 127; x <= 133; x++) {
            for (int z = 116; z <= 125; z++) level.setBlock(new BlockPos(x, 199, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        }
        buildPlan(level, "resonanz_observer", new BlockPos(129, 200, 118));
        if (!SWMultiblocks.RESONANZ_OBSERVER.tryForm(level, new BlockPos(130, 201, 120), Direction.SOUTH)) {
            throw new IllegalStateException("o observador da cena não formou");
        }
    }

    /** Energia cheia e papel no observador. */
    private static void chargeObserver(net.minecraft.server.MinecraftServer server) {
        if (server.overworld().getBlockEntity(OBSERVER) instanceof net.industrialnexus.steelworks.block.entity.ResonanzObserverBlockEntity observer) {
            observer.setStoredEnergy(net.industrialnexus.steelworks.block.entity.ResonanzObserverBlockEntity.CAPACITY);
            if (observer.inventory().getItem(0).isEmpty()) observer.inventory().setItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.PAPER, 16));
        }
    }

    private static final BlockPos EXCAVATOR = new BlockPos(116, 201, 125);

    /**
     * Fatia 7s, a leste da sonda: a escavadeira com a frente (a traseira do motor) para o sul, a planta do livro com a
     * casa (0, 0, 0) em (115, 198, 118), a roda descendo numa vala no chão de pedra e um veio de ferro bandado sob o
     * centro dela (116, 121). Um baú atrás do motor recebe o que a roda despeja. A energia só entra na hora das fotos.
     */
    private static void buildExcavator(ServerLevel level) {
        for (int x = 112; x <= 126; x++) {
            for (int z = 114; z <= 132; z++) {
                for (int y = 196; y <= 199; y++) level.setBlock(new BlockPos(x, y, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        // a vala da roda: ar onde ela gira abaixo do chão
        for (int z = 117; z <= 125; z++) {
            for (int y = 197; y <= 199; y++) level.setBlock(new BlockPos(116, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
        buildPlan(level, "excavator_demo", new BlockPos(115, 198, 118));
        if (!SWMultiblocks.EXCAVATOR.tryForm(level, EXCAVATOR, Direction.SOUTH)) throw new IllegalStateException("a escavadeira da cena não formou");
        level.setBlock(new BlockPos(116, 201, 126), Blocks.CHEST.defaultBlockState(), Block.UPDATE_ALL);
        net.industrialnexus.steelworks.mineral.Minerals minerals = net.industrialnexus.steelworks.mineral.Minerals.get(level);
        for (net.industrialnexus.steelworks.mineral.MineralVein vein : minerals.veins()) {
            long dx = vein.pos().x() - 116, dz = vein.pos().z() - 121;
            if (dx * dx + dz * dz < (long) (vein.radius() + 8) * (vein.radius() + 8)) minerals.removeVein(vein);
        }
        minerals.addVein(new net.industrialnexus.steelworks.mineral.MineralVein(new net.minecraft.server.level.ColumnPos(116, 121),
                net.industrialnexus.steelworks.Steelworks.id("banded_iron"), 20));
    }

    /** Energia cheia na escavadeira a cada tique. */
    private static void chargeExcavator(net.minecraft.server.MinecraftServer server) {
        if (server.overworld().getBlockEntity(EXCAVATOR) instanceof net.industrialnexus.steelworks.block.entity.ExcavatorBlockEntity excavator) {
            excavator.setStoredEnergy(net.industrialnexus.steelworks.block.entity.ExcavatorBlockEntity.CAPACITY);
        }
    }

    private static final BlockPos DRILL = new BlockPos(105, 200, 122);

    /**
     * Fatia 7r, a leste da montadora: a sonda de testemunho sobre a pedra e dois testemunhos nos suportes, o da direita
     * virado para o sul com dois veios e o de trás, de lado, sem veio nenhum.
     */
    private static void buildMinerals(ServerLevel level) {
        for (int x = 101; x <= 111; x++) {
            for (int z = 117; z <= 128; z++) {
                level.setBlock(new BlockPos(x, 198, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
                level.setBlock(new BlockPos(x, 199, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        BlockState drill = SWBlocks.SAMPLE_DRILL.get().defaultBlockState();
        level.setBlock(DRILL, drill, Block.UPDATE_ALL);
        drill.getBlock().setPlacedBy(level, DRILL, drill, null, net.minecraft.world.item.ItemStack.EMPTY);
        var dimension = level.dimension();
        placeSample(level, new BlockPos(107, 200, 122), Direction.SOUTH, new net.industrialnexus.steelworks.item.CoresampleItem.Data(
                new net.industrialnexus.steelworks.item.CoresampleItem.Position(dimension, 107, 122),
                java.util.List.of(new net.industrialnexus.steelworks.item.CoresampleItem.VeinSample(
                                net.industrialnexus.steelworks.Steelworks.id("banded_iron"), 2_400, 0.82, 0.6),
                        new net.industrialnexus.steelworks.item.CoresampleItem.VeinSample(
                                net.industrialnexus.steelworks.Steelworks.id("galena"), 900, 0.4, 0.4)),
                0));
        placeSample(level, new BlockPos(109, 200, 120), Direction.EAST, new net.industrialnexus.steelworks.item.CoresampleItem.Data(
                new net.industrialnexus.steelworks.item.CoresampleItem.Position(dimension, 109, 120), java.util.List.of(), 0));
    }

    private static void placeSample(ServerLevel level, BlockPos pos, Direction facing, net.industrialnexus.steelworks.item.CoresampleItem.Data data) {
        level.setBlock(pos, SWBlocks.CORESAMPLE.get().defaultBlockState()
                .setValue(net.industrialnexus.steelworks.block.CoresampleBlock.FACING, facing), Block.UPDATE_ALL);
        if (level.getBlockEntity(pos) instanceof net.industrialnexus.steelworks.block.entity.CoresampleBlockEntity sample) sample.setSample(data);
    }

    /** Carrega e liga a sonda, e põe na barra do jogador o testemunho da cena, as ferramentas e a sonda. */
    private static void startDrill(net.minecraft.server.MinecraftServer server) {
        var player = server.getPlayerList().getPlayers().getFirst();
        if (server.overworld().getBlockEntity(DRILL) instanceof net.industrialnexus.steelworks.block.entity.SampleDrillBlockEntity drill) {
            drill.energy().setStored(drill.energy().capacity());
            drill.interact(player);
        }
        if (server.overworld().getBlockEntity(new BlockPos(107, 200, 122)) instanceof net.industrialnexus.steelworks.block.entity.CoresampleBlockEntity sample) {
            player.getInventory().setItem(0, sample.makeStack());
        }
        player.getInventory().setItem(1, new net.minecraft.world.item.ItemStack(net.industrialnexus.steelworks.registry.SWItems.SURVEY_TOOLS.get()));
        player.getInventory().setItem(2, new net.minecraft.world.item.ItemStack(SWBlocks.SAMPLE_DRILL.get()));
        player.getInventory().setSelectedSlot(3);
    }

    private static final BlockPos MIXER = new BlockPos(54, 201, 121);

    /**
     * Fatia 7m, a leste do gerador a diesel: o misturador com a frente para o sul (casa (0, 0, 0) do molde em
     * (53, 200, 120)), dois baldes de concreto líquido embaixo e três de água em cima na cuba, areia, cascalho, argila e
     * redstone nas casas (dois processos: concreto e ácido). Na frente à esquerda, uma poça de concreto líquido cercada
     * de concreto, com uma laje do lado. A energia só entra na hora das fotos.
     */
    private static void buildMixer(ServerLevel level) {
        BlockPos origin = new BlockPos(53, 200, 120);
        for (int x = 51; x <= 57; x++) {
            for (int z = 118; z <= 127; z++) {
                level.setBlock(new BlockPos(x, 198, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
                level.setBlock(new BlockPos(x, 199, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        buildPlan(level, "mixer", origin);
        if (!SWMultiblocks.MIXER.tryForm(level, origin.offset(1, 1, 1), Direction.SOUTH)) {
            throw new IllegalStateException("o misturador da cena não formou");
        }
        if (!(level.getBlockEntity(MIXER) instanceof net.industrialnexus.steelworks.block.entity.MixerBlockEntity mixer)) {
            throw new IllegalStateException("o misturador da cena não tem mestre");
        }
        long bucket = net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET;
        mixer.addFluid(net.industrialnexus.ic2.fluid.IC2Fluids.LIQUID_CONCRETE.fluid(), 2 * bucket);
        mixer.addFluid(net.minecraft.world.level.material.Fluids.WATER, 3 * bucket);
        mixer.inventory().setItem(0, new ItemStack(net.minecraft.world.item.Items.SAND, 6));
        mixer.inventory().setItem(1, new ItemStack(net.minecraft.world.item.Items.GRAVEL, 3));
        mixer.inventory().setItem(2, new ItemStack(net.minecraft.world.item.Items.CLAY_BALL, 3));
        mixer.inventory().setItem(5, new ItemStack(net.minecraft.world.item.Items.REDSTONE, 4));
        // a poça: concreto líquido num buraco de concreto, e uma laje ao lado
        BlockState concrete = SWBlocks.CONCRETE.get().defaultBlockState();
        for (BlockPos pos : new BlockPos[]{new BlockPos(52, 200, 124), new BlockPos(54, 200, 125), new BlockPos(53, 200, 126),
                new BlockPos(52, 200, 125), new BlockPos(53, 200, 124)}) {
            level.setBlock(pos, concrete, Block.UPDATE_ALL);
        }
        level.setBlock(new BlockPos(55, 200, 125), SWBlocks.CONCRETE_SLAB.get().defaultBlockState(), Block.UPDATE_ALL);
    }

    private static final BlockPos PUMP = new BlockPos(62, 200, 122);

    /**
     * Fatia 7n, a leste do misturador: uma poça de três fontes de água; em cima da do meio, a bomba de pressão (entrada
     * por baixo, saída a leste, sinal de um bloco de redstone ao norte); três canos até a saída de fluido, que entra pelo
     * oeste e sai pelo leste num tanquinho de dois por dois cercado de vidro, com dois baldes para começar.
     */
    private static void buildPump(ServerLevel level) {
        for (int x = 59; x <= 70; x++) {
            for (int z = 118; z <= 127; z++) {
                level.setBlock(new BlockPos(x, 198, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
                level.setBlock(new BlockPos(x, 199, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        for (int x = 61; x <= 63; x++) level.setBlock(new BlockPos(x, 199, 122), Blocks.WATER.defaultBlockState(), Block.UPDATE_ALL);
        BlockState pump = SWBlocks.PRESSURE_PUMP.get().defaultBlockState();
        for (Direction side : net.industrialnexus.steelworks.block.FluidPumpBlock.CONFIGURABLE) {
            pump = pump.setValue(CapacitorBlock.SIDES.get(side), CapacitorBlock.SideConfig.NONE);
        }
        pump = pump.setValue(CapacitorBlock.SIDES.get(Direction.DOWN), CapacitorBlock.SideConfig.INPUT)
                .setValue(CapacitorBlock.SIDES.get(Direction.EAST), CapacitorBlock.SideConfig.OUTPUT);
        level.setBlock(PUMP, pump, Block.UPDATE_ALL);
        level.setBlock(PUMP.above(), pump.setValue(net.industrialnexus.steelworks.block.FluidPumpBlock.DUMMY, true), Block.UPDATE_ALL);
        level.setBlock(PUMP.north(), Blocks.REDSTONE_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
        for (int x = 63; x <= 65; x++) level.setBlock(new BlockPos(x, 200, 122), SWBlocks.FLUID_PIPE.get().defaultBlockState(), Block.UPDATE_ALL);
        BlockState outlet = SWBlocks.FLUID_PLACER.get().defaultBlockState();
        for (Direction side : Direction.values()) outlet = outlet.setValue(CapacitorBlock.SIDES.get(side), CapacitorBlock.SideConfig.NONE);
        outlet = outlet.setValue(CapacitorBlock.SIDES.get(Direction.WEST), CapacitorBlock.SideConfig.INPUT)
                .setValue(CapacitorBlock.SIDES.get(Direction.EAST), CapacitorBlock.SideConfig.OUTPUT);
        BlockPos outletPos = new BlockPos(66, 200, 122);
        level.setBlock(outletPos, outlet, Block.UPDATE_ALL);
        for (int x = 66; x <= 69; x++) {
            for (int z = 121; z <= 124; z++) {
                boolean inside = x >= 67 && x <= 68 && z >= 122 && z <= 123;
                if (!inside && !(x == 66 && z == 122)) level.setBlock(new BlockPos(x, 200, z), Blocks.GLASS.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        if (level.getBlockEntity(outletPos) instanceof net.industrialnexus.steelworks.block.entity.FluidPlacerBlockEntity placer) {
            placer.setFluid(net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(net.minecraft.world.level.material.Fluids.WATER),
                    2 * net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET);
        }
    }

    private static final BlockPos BOTTLING = new BlockPos(75, 201, 121);

    /**
     * Fatia 7o, a leste da bomba de pressão: a envasadora da planta do livro com a frente para o sul (casa (0, 0, 0) do
     * molde em (74, 200, 121)), seis baldes de água no tanque, uma esteira trazendo da esquerda e um baú na saída.
     */
    private static void buildBottling(ServerLevel level) {
        BlockPos origin = new BlockPos(74, 200, 121);
        for (int x = 72; x <= 80; x++) {
            for (int z = 118; z <= 127; z++) {
                level.setBlock(new BlockPos(x, 198, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
                level.setBlock(new BlockPos(x, 199, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        buildPlan(level, "bottling_machine", origin);
        BlockState east = SWBlocks.CONVEYOR_BASIC.get().defaultBlockState()
                .setValue(net.industrialnexus.steelworks.block.conveyor.ConveyorBlock.FACING, Direction.EAST);
        level.setBlock(origin.offset(-1, 0, 1), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(origin.offset(-1, 1, 1), east, Block.UPDATE_ALL);
        level.setBlock(origin.offset(3, 0, 1), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(origin.offset(3, 1, 1), Blocks.CHEST.defaultBlockState(), Block.UPDATE_ALL);
        if (!SWMultiblocks.BOTTLING_MACHINE.tryForm(level, origin.offset(1, 1, 1), Direction.SOUTH)) {
            throw new IllegalStateException("a envasadora da cena não formou");
        }
        if (level.getBlockEntity(BOTTLING) instanceof net.industrialnexus.steelworks.block.entity.BottlingMachineBlockEntity bottling) {
            bottling.setFluid(net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(net.minecraft.world.level.material.Fluids.WATER),
                    6 * net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET);
        } else {
            throw new IllegalStateException("a envasadora da cena não tem mestre");
        }
    }

    /** Energia e, quando há vaga, um balde ou um pó de concreto na esteira da envasadora (como se viessem pela esteira). */
    private static int bottlingFed;

    private static void feedBottling(net.minecraft.server.MinecraftServer server) {
        if (!(server.overworld().getBlockEntity(BOTTLING) instanceof net.industrialnexus.steelworks.block.entity.BottlingMachineBlockEntity bottling)) return;
        bottling.setStoredEnergy(net.industrialnexus.steelworks.block.entity.BottlingMachineBlockEntity.CAPACITY);
        net.minecraft.world.item.Item item = bottlingFed % 2 == 0 ? Items.BUCKET : Items.CONCRETE_POWDER.lightBlue();
        try (net.fabricmc.fabric.api.transfer.v1.transaction.Transaction transaction = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            if (bottling.insertion().insert(net.fabricmc.fabric.api.transfer.v1.item.ItemVariant.of(item), 1, transaction) > 0) {
                transaction.commit();
                bottlingFed++;
            }
        }
    }

    private static final BlockPos ARC_FURNACE = new BlockPos(86, 201, 122);

    /**
     * Fatia 7p, a leste da envasadora: o forno a arco da planta do livro com a frente para o sul (casa (0, 0, 0) do molde
     * em (84, 200, 120)), os três eletrodos, quatro pós de ferro em cada entrada, pó de coque e um lingote de estanho nos
     * aditivos, e um baú na frente do caldeirão e outro atrás. A energia só entra na hora das fotos.
     */
    private static void buildArcFurnace(ServerLevel level) {
        BlockPos origin = new BlockPos(84, 200, 120);
        for (int x = 82; x <= 91; x++) {
            for (int z = 117; z <= 128; z++) {
                level.setBlock(new BlockPos(x, 198, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
                level.setBlock(new BlockPos(x, 199, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        buildPlan(level, "arc_furnace", origin);
        level.setBlock(origin.offset(2, 0, 5), Blocks.CHEST.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(origin.offset(2, 0, -1), Blocks.CHEST.defaultBlockState(), Block.UPDATE_ALL);
        if (!SWMultiblocks.ARC_FURNACE.tryForm(level, origin.offset(2, 0, 4), Direction.SOUTH)) {
            throw new IllegalStateException("o forno a arco da cena não formou");
        }
        if (!(level.getBlockEntity(ARC_FURNACE) instanceof net.industrialnexus.steelworks.block.entity.ArcFurnaceBlockEntity furnace)) {
            throw new IllegalStateException("o forno a arco da cena não tem mestre");
        }
        var inventory = furnace.inventory();
        net.minecraft.world.item.Item dust = BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.fromNamespaceAndPath("industrialnexus", "dust_iron"));
        for (int slot = 0; slot < 12; slot++) inventory.setItem(slot, new net.minecraft.world.item.ItemStack(dust, 4));
        inventory.setItem(12, new net.minecraft.world.item.ItemStack(
                BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.fromNamespaceAndPath("industrialnexus", "dust_coke")), 16));
        inventory.setItem(13, new net.minecraft.world.item.ItemStack(
                BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.fromNamespaceAndPath("industrialnexus", "ingot_tin")), 5));
        for (int i = 0; i < 3; i++) {
            net.minecraft.world.item.ItemStack electrode = new net.minecraft.world.item.ItemStack(SWItems.GRAPHITE_ELECTRODE.get());
            electrode.setDamageValue(i * 20_000);
            inventory.setItem(23 + i, electrode);
        }
    }

    /** Energia cheia a cada tique: as doze entradas juntas gastam 6.144 Flux por tique. */
    private static void chargeArcFurnace(net.minecraft.server.MinecraftServer server) {
        if (server.overworld().getBlockEntity(ARC_FURNACE) instanceof net.industrialnexus.steelworks.block.entity.ArcFurnaceBlockEntity furnace) {
            furnace.setStoredEnergy(net.industrialnexus.steelworks.block.entity.ArcFurnaceBlockEntity.CAPACITY);
        }
    }

    private static final BlockPos ASSEMBLER = new BlockPos(94, 201, 122);

    /**
     * Fatia 7q, a leste do forno a arco: a montadora da planta do livro com a frente para o sul (casa (0, 0, 0) do molde
     * em (93, 200, 121)), o baú atrás da esteira de trás, uma esteira chegando na da frente e os moldes de tábuas,
     * gravetos e tochas, com toras nos ingredientes e água num tanque. A energia só entra na hora das fotos.
     */
    private static void buildAssembler(ServerLevel level) {
        BlockPos origin = new BlockPos(93, 200, 121);
        for (int x = 92; x <= 99; x++) {
            for (int z = 117; z <= 128; z++) {
                level.setBlock(new BlockPos(x, 198, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
                level.setBlock(new BlockPos(x, 199, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        buildPlan(level, "assembler", origin);
        level.setBlock(origin.offset(1, 1, -1), Blocks.CHEST.defaultBlockState(), Block.UPDATE_ALL);
        if (!SWMultiblocks.ASSEMBLER.tryForm(level, origin.offset(1, 1, 2), Direction.SOUTH)) {
            throw new IllegalStateException("a montadora da cena não formou");
        }
        level.setBlock(origin.offset(1, 1, 3), SWBlocks.CONVEYOR_BASIC.get().defaultBlockState()
                .setValue(net.industrialnexus.steelworks.block.conveyor.ConveyorBlock.FACING, Direction.NORTH), Block.UPDATE_ALL);
        if (!(level.getBlockEntity(ASSEMBLER) instanceof net.industrialnexus.steelworks.block.entity.AssemblerBlockEntity assembler)) {
            throw new IllegalStateException("a montadora da cena não tem mestre");
        }
        var patterns = assembler.patterns();
        patterns.setItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.OAK_LOG));
        patterns.setItem(10, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.OAK_PLANKS));
        patterns.setItem(13, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.OAK_PLANKS));
        patterns.setItem(20, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COAL));
        patterns.setItem(23, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STICK));
        for (int pattern = 0; pattern < 3; pattern++) assembler.recalculate(pattern);
        assembler.inventory().setItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.OAK_LOG, 12));
        assembler.inventory().setItem(1, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COBBLESTONE, 40));
        assembler.setFluid(0, net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(net.minecraft.world.level.material.Fluids.WATER),
                5 * net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET);
        assembler.setFluid(2, net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(net.minecraft.world.level.material.Fluids.LAVA),
                2 * net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET);
    }

    /** Energia cheia a cada tique. */
    private static void chargeAssembler(net.minecraft.server.MinecraftServer server) {
        if (server.overworld().getBlockEntity(ASSEMBLER) instanceof net.industrialnexus.steelworks.block.entity.AssemblerBlockEntity assembler) {
            assembler.setStoredEnergy(net.industrialnexus.steelworks.block.entity.AssemblerBlockEntity.CAPACITY);
        }
    }

    /** Dá energia à bomba da cena, para ela beber e pôr pressão durante as fotos. */
    private static void chargePump(net.minecraft.server.MinecraftServer server) {
        if (server.overworld().getBlockEntity(PUMP) instanceof net.industrialnexus.steelworks.block.entity.FluidPumpBlockEntity pump) {
            pump.setStoredEnergy(net.industrialnexus.steelworks.block.entity.FluidPumpBlockEntity.CAPACITY);
        }
    }

    /** O concreto líquido da poça vai na hora das fotos: posto no começo da cena, já teria endurecido. */
    private static void pourConcrete(net.minecraft.server.MinecraftServer server) {
        server.overworld().setBlock(new BlockPos(53, 200, 125),
                net.industrialnexus.ic2.fluid.IC2Fluids.LIQUID_CONCRETE.block().get().defaultBlockState(), Block.UPDATE_ALL);
    }

    /** Enche o misturador da cena, para ele trabalhar durante as fotos. */
    /** Fatia 8w: troca o que há no tanque do misturador por três poções, para a foto da tela. */
    private static void fillMixerWithPotions(net.minecraft.server.MinecraftServer server) {
        if (!(server.overworld().getBlockEntity(MIXER) instanceof net.industrialnexus.steelworks.block.entity.MixerBlockEntity mixer)) return;
        mixer.tank().clear();
        long bucket = net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET;
        mixer.tank().fill(net.industrialnexus.steelworks.fluid.PotionFluid.variant(java.util.Optional.of(net.minecraft.world.item.alchemy.Potions.SWIFTNESS),
                net.industrialnexus.steelworks.fluid.PotionFluid.BottleType.REGULAR), 2 * bucket);
        mixer.tank().fill(net.industrialnexus.steelworks.fluid.PotionFluid.variant(java.util.Optional.of(net.minecraft.world.item.alchemy.Potions.STRENGTH),
                net.industrialnexus.steelworks.fluid.PotionFluid.BottleType.SPLASH), 2 * bucket);
        mixer.tank().fill(net.industrialnexus.steelworks.fluid.PotionFluid.variant(java.util.Optional.of(net.minecraft.world.item.alchemy.Potions.HEALING),
                net.industrialnexus.steelworks.fluid.PotionFluid.BottleType.LINGERING), 2 * bucket);
        mixer.setChanged();
        net.minecraft.world.level.block.state.BlockState state = mixer.getBlockState();
        server.overworld().sendBlockUpdated(MIXER, state, state, net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
    }

    private static void chargeMixer(net.minecraft.server.MinecraftServer server) {
        if (server.overworld().getBlockEntity(MIXER) instanceof net.industrialnexus.steelworks.block.entity.MixerBlockEntity mixer) {
            mixer.setStoredEnergy(net.industrialnexus.steelworks.block.entity.MixerBlockEntity.CAPACITY);
        }
    }

    private static final BlockPos DIESEL = new BlockPos(44, 201, 121);

    /**
     * Fatia 7l, a leste da refinaria: o gerador a diesel com os geradores para o sul (casa (0, 0, 0) do molde em
     * (43, 200, 119)) e oito baldes de biodiesel no tanque. Nas fotos, alguém puxa a energia a cada tique.
     */
    private static void buildDieselGenerator(ServerLevel level) {
        BlockPos origin = new BlockPos(43, 200, 119);
        for (int x = 42; x <= 47; x++) {
            for (int z = 117; z <= 126; z++) level.setBlock(new BlockPos(x, 198, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        }
        buildPlan(level, "diesel_generator", origin);
        if (!SWMultiblocks.DIESEL_GENERATOR.tryForm(level, origin.offset(1, 1, 4), Direction.SOUTH)) {
            throw new IllegalStateException("o gerador a diesel da cena não formou");
        }
        if (!(level.getBlockEntity(DIESEL) instanceof net.industrialnexus.steelworks.block.entity.DieselGeneratorBlockEntity generator)) {
            throw new IllegalStateException("o gerador a diesel da cena não tem mestre");
        }
        generator.setFluid(net.industrialnexus.ic2.fluid.IC2Fluids.BIODIESEL.fluid(), 8 * net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET);
    }

    /** Puxa a energia do tique do gerador a diesel da cena, para ele trabalhar durante as fotos. */
    private static void drawDiesel(net.minecraft.server.MinecraftServer server) {
        if (server.overworld().getBlockEntity(DIESEL) instanceof net.industrialnexus.steelworks.block.entity.DieselGeneratorBlockEntity generator) {
            generator.energy().drawPower(generator.energy().availablePower());
        }
    }

    private static final BlockPos REFINERY = new BlockPos(38, 201, 122);

    /**
     * Fatia 7k, a leste do fermentador: a refinaria com a frente para o sul (casa (0, 0, 0) do molde em (36, 200, 120)),
     * óleo vegetal e etanol nos tanques, salitre na tela, e um cano na frente da engenharia pesada de baixo descendo num
     * barril de metal. A energia só entra na hora das fotos.
     */
    private static void buildRefinery(ServerLevel level) {
        BlockPos origin = new BlockPos(36, 200, 120);
        for (int x = 35; x <= 41; x++) {
            for (int z = 118; z <= 126; z++) level.setBlock(new BlockPos(x, 198, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        }
        buildPlan(level, "refinery", origin);
        level.setBlock(origin.offset(2, -1, 3), SWBlocks.METAL_BARREL.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(origin.offset(2, 0, 3), SWBlocks.FLUID_PIPE.get().defaultBlockState(), Block.UPDATE_ALL);
        if (!SWMultiblocks.REFINERY.tryForm(level, origin.offset(2, 1, 2), Direction.SOUTH)) {
            throw new IllegalStateException("a refinaria da cena não formou");
        }
        if (!(level.getBlockEntity(REFINERY) instanceof net.industrialnexus.steelworks.block.entity.RefineryBlockEntity refinery)) {
            throw new IllegalStateException("a refinaria da cena não tem mestre");
        }
        long bucket = net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET;
        refinery.setFluid(0, net.industrialnexus.ic2.fluid.IC2Fluids.PLANT_OIL.fluid(), 16 * bucket);
        refinery.setFluid(1, net.industrialnexus.ic2.fluid.IC2Fluids.ETHANOL.fluid(), 11 * bucket);
        refinery.inventory().setItem(net.industrialnexus.steelworks.block.entity.RefineryBlockEntity.CATALYST,
                new ItemStack(net.industrialnexus.steelworks.registry.SWItems.DUST_SALTPETER.get()));
    }

    /** Enche a refinaria da cena, para ela trabalhar durante as fotos. */
    private static void chargeRefinery(net.minecraft.server.MinecraftServer server) {
        if (server.overworld().getBlockEntity(REFINERY) instanceof net.industrialnexus.steelworks.block.entity.RefineryBlockEntity refinery) {
            refinery.setStoredEnergy(net.industrialnexus.steelworks.block.entity.RefineryBlockEntity.CAPACITY);
        }
    }

    private static final BlockPos FERMENTER = new BlockPos(31, 201, 122);

    /**
     * Fatia 7j, a leste da espremedora: o fermentador de etanol com a frente para o sul (casa (0, 0, 0) do molde em
     * (30, 200, 121)), maçãs e cana nas entradas, etanol no tanque, e um cano à direita do cano de baixo descendo num
     * barril de metal. A energia só entra na hora das fotos.
     */
    private static void buildFermenter(ServerLevel level) {
        BlockPos origin = new BlockPos(30, 200, 121);
        for (int x = 29; x <= 34; x++) {
            for (int z = 119; z <= 126; z++) level.setBlock(new BlockPos(x, 198, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        }
        buildPlan(level, "ethanol_fermenter", origin);
        level.setBlock(origin.offset(3, -1, 1), SWBlocks.METAL_BARREL.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(origin.offset(3, 0, 1), SWBlocks.FLUID_PIPE.get().defaultBlockState(), Block.UPDATE_ALL);
        if (!SWMultiblocks.FERMENTER.tryForm(level, origin.offset(1, 1, 1), Direction.SOUTH)) {
            throw new IllegalStateException("o fermentador da cena não formou");
        }
        if (!(level.getBlockEntity(FERMENTER) instanceof net.industrialnexus.steelworks.block.entity.FermenterBlockEntity fermenter)) {
            throw new IllegalStateException("o fermentador da cena não tem mestre");
        }
        for (int i = 0; i < 4; i++) fermenter.inventory().setItem(i, new ItemStack(i % 2 == 0 ? Items.APPLE : Items.SUGAR_CANE, 32));
        fermenter.inventory().setItem(6, new ItemStack(Items.HONEY_BOTTLE, 3));
        fermenter.setFluid(net.industrialnexus.ic2.fluid.IC2Fluids.ETHANOL.fluid(), 18 * net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET);
    }

    /** Enche o fermentador da cena, para ele trabalhar durante as fotos. */
    private static void chargeFermenter(net.minecraft.server.MinecraftServer server) {
        if (server.overworld().getBlockEntity(FERMENTER) instanceof net.industrialnexus.steelworks.block.entity.FermenterBlockEntity fermenter) {
            fermenter.setStoredEnergy(net.industrialnexus.steelworks.block.entity.FermenterBlockEntity.CAPACITY);
        }
    }

    private static final BlockPos SQUEEZER = new BlockPos(25, 201, 122);

    /**
     * Fatia 7i, a leste dos barris: a espremedora com a frente para o sul (casa (0, 0, 0) do molde em (24, 200, 121)),
     * sementes nas entradas, óleo no tanque, e um cano à direita do cano de baixo descendo num barril de madeira.
     * A energia só entra na hora das fotos ({@link #chargeSqueezer}).
     */
    private static void buildSqueezer(ServerLevel level) {
        BlockPos origin = new BlockPos(24, 200, 121);
        for (int x = 23; x <= 28; x++) {
            for (int z = 119; z <= 126; z++) level.setBlock(new BlockPos(x, 198, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        }
        buildPlan(level, "squeezer", origin);
        level.setBlock(origin.offset(3, -1, 1), SWBlocks.WOODEN_BARREL.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(origin.offset(3, 0, 1), SWBlocks.FLUID_PIPE.get().defaultBlockState(), Block.UPDATE_ALL);
        if (!SWMultiblocks.SQUEEZER.tryForm(level, origin.offset(1, 1, 1), Direction.SOUTH)) {
            throw new IllegalStateException("a espremedora da cena não formou");
        }
        if (!(level.getBlockEntity(SQUEEZER) instanceof net.industrialnexus.steelworks.block.entity.SqueezerBlockEntity squeezer)) {
            throw new IllegalStateException("a espremedora da cena não tem mestre");
        }
        for (int i = 0; i < 4; i++) squeezer.inventory().setItem(i, new ItemStack(i % 2 == 0 ? Items.WHEAT_SEEDS : Items.PUMPKIN_SEEDS, 48));
        squeezer.inventory().setItem(5, new ItemStack(Items.BEETROOT_SEEDS, 16));
        squeezer.setFluid(net.industrialnexus.ic2.fluid.IC2Fluids.PLANT_OIL.fluid(), 14 * net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET);
    }

    /** Enche a espremedora da cena, para o pistão andar durante as fotos. */
    private static void chargeSqueezer(net.minecraft.server.MinecraftServer server) {
        if (server.overworld().getBlockEntity(SQUEEZER) instanceof net.industrialnexus.steelworks.block.entity.SqueezerBlockEntity squeezer) {
            squeezer.setStoredEnergy(net.industrialnexus.steelworks.block.entity.SqueezerBlockEntity.CAPACITY);
        }
    }

    /**
     * Fatia 7h, a leste da prancheta automática: um barril de metal no alto, com água, despejando num cano em T que
     * desce num barril de madeira e corre a leste (trecho reto liso no meio, flanges nas pontas) até outro barril de
     * madeira; um ramal para o sul termina num cano com tampa.
     */
    private static void buildFluids(ServerLevel level) {
        for (int x = 14; x <= 22; x++) {
            for (int z = 119; z <= 126; z++) level.setBlock(new BlockPos(x, 199, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        }
        level.setBlock(new BlockPos(16, 200, 122), SWBlocks.WOODEN_BARREL.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(21, 200, 122), SWBlocks.WOODEN_BARREL.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(16, 202, 122), SWBlocks.METAL_BARREL.get().defaultBlockState(), Block.UPDATE_ALL);
        for (int x = 16; x <= 21; x++) level.setBlock(new BlockPos(x, 201, 122), SWBlocks.FLUID_PIPE.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(18, 201, 123), SWBlocks.FLUID_PIPE.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(18, 201, 124), SWBlocks.FLUID_PIPE.get().defaultBlockState(), Block.UPDATE_ALL);
        if (level.getBlockEntity(new BlockPos(16, 202, 122)) instanceof net.industrialnexus.steelworks.block.entity.BarrelBlockEntity barrel) {
            barrel.setFluid(net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(net.minecraft.world.level.material.Fluids.WATER),
                    12 * net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET);
        }
    }

    private static final BlockPos AUTOMATED_WORKBENCH = new BlockPos(10, 201, 122);

    /**
     * Fatia 7g, ao sul do para-raios: a prancheta automática com a frente para o sul (casa (0, 0, 0) do molde em
     * (9, 200, 121)), a planta de componentes com o componente de ferro escolhido, chapas e cobre, e um baú na saída.
     * A energia só entra na hora das fotos ({@link #chargeWorkbench}).
     */
    private static void buildAutomatedWorkbench(ServerLevel level) {
        BlockPos origin = new BlockPos(9, 200, 121);
        buildPlan(level, "automated_workbench", origin);
        level.setBlock(origin.offset(3, 1, 1), Blocks.CHEST.defaultBlockState(), Block.UPDATE_ALL);
        if (!SWMultiblocks.AUTOMATED_WORKBENCH.tryForm(level, origin.offset(1, 1, 2), Direction.SOUTH)) {
            throw new IllegalStateException("a prancheta automática da cena não formou");
        }
        if (!(level.getBlockEntity(AUTOMATED_WORKBENCH) instanceof net.industrialnexus.steelworks.block.entity.AutomatedWorkbenchBlockEntity bench)) {
            throw new IllegalStateException("a prancheta automática da cena não tem mestre");
        }
        ItemStack blueprint = net.industrialnexus.steelworks.item.BlueprintItem.typed(net.industrialnexus.steelworks.registry.SWItems.BLUEPRINT.get(), "components");
        bench.inventory().setItem(0, blueprint);
        var recipes = net.industrialnexus.steelworks.recipe.SWRecipes.Blueprint.of(blueprint);
        for (int i = 0; i < recipes.size(); i++) {
            if (recipes.get(i).result() == net.industrialnexus.steelworks.registry.SWItems.COMPONENT_IRON.get()) bench.setSelected(i);
        }
        bench.inventory().setItem(1, new ItemStack(net.industrialnexus.energy.content.CEItems.PLATE_IRON.get(), 64));
        bench.inventory().setItem(2, new ItemStack(Items.COPPER_INGOT, 32));
    }

    /** Enche a prancheta automática da cena, para a esteira andar durante as fotos. */
    private static void chargeWorkbench(net.minecraft.server.MinecraftServer server) {
        if (server.overworld().getBlockEntity(AUTOMATED_WORKBENCH) instanceof net.industrialnexus.steelworks.block.entity.AutomatedWorkbenchBlockEntity bench) {
            bench.setStoredEnergy(net.industrialnexus.steelworks.block.entity.AutomatedWorkbenchBlockEntity.CAPACITY);
        }
    }

    /**
     * Fatia 7f, a oeste da serraria: o para-raios com a frente para o sul (casa (0, 0, 0) do molde em (9, 200, 107)),
     * uma torre de cinco cercas de aço com dois braços no topo e um capacitor de alta tensão encostado atrás.
     */
    private static void buildLightningRod(ServerLevel level) {
        BlockPos origin = new BlockPos(9, 200, 107);
        buildPlan(level, "lightning_rod", origin);
        for (int y = 3; y < 8; y++) level.setBlock(origin.offset(1, y, 1), SWBlocks.STEEL_FENCE.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(origin.offset(0, 7, 1), SWBlocks.STEEL_FENCE.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(origin.offset(2, 7, 1), SWBlocks.STEEL_FENCE.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(origin.offset(1, 1, -1), SWBlocks.CAPACITOR_HV.get().defaultBlockState()
                .setValue(net.industrialnexus.steelworks.block.CapacitorBlock.SIDES.get(Direction.SOUTH),
                        net.industrialnexus.steelworks.block.CapacitorBlock.SideConfig.INPUT), Block.UPDATE_ALL);
        if (!SWMultiblocks.LIGHTNING_ROD.tryForm(level, origin.offset(1, 1, 2), Direction.SOUTH)) {
            throw new IllegalStateException("o para-raios da cena não formou");
        }
    }

    /** Um raio na cerca de cima da torre do para-raios da fatia 7f. */
    private static void strikeRod(net.minecraft.server.MinecraftServer server) {
        if (server.overworld().getBlockEntity(new BlockPos(10, 201, 108)) instanceof net.industrialnexus.steelworks.block.entity.LightningRodBlockEntity rod) {
            rod.strike(server.overworld(), new BlockPos(10, 207, 108));
        }
    }

    /**
     * Fatia 7e, ao sul da prensa: a serraria da planta do livro com a frente para o sul (casa (0, 0, 0) do molde em
     * (15, 200, 107)), com lâmina e energia; uma esteira trazendo da esquerda, um baú na saída e outro para a serragem.
     */
    private static void buildSawmill(ServerLevel level) {
        BlockPos origin = new BlockPos(15, 200, 107);
        buildPlan(level, "sawmill", origin);
        level.setBlock(origin.offset(-1, 0, 1), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(origin.offset(-1, 1, 1), SWBlocks.CONVEYOR_BASIC.get().defaultBlockState()
                .setValue(net.industrialnexus.steelworks.block.conveyor.ConveyorBlock.FACING, Direction.EAST), Block.UPDATE_ALL);
        level.setBlock(origin.offset(5, 0, 1), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(origin.offset(5, 1, 1), Blocks.CHEST.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(origin.offset(3, 0, 3), Blocks.CHEST.defaultBlockState(), Block.UPDATE_ALL);
        if (!SWMultiblocks.SAWMILL.tryForm(level, origin.offset(2, 0, 2), Direction.SOUTH)) {
            throw new IllegalStateException("a serraria da cena não formou");
        }
        if (level.getBlockEntity(origin.offset(2, 1, 1)) instanceof net.industrialnexus.steelworks.block.entity.SawmillBlockEntity saw) {
            saw.setBlade(new ItemStack(net.industrialnexus.steelworks.registry.SWItems.SAWBLADE.get()));
            saw.setStoredEnergy(net.industrialnexus.steelworks.block.entity.SawmillBlockEntity.CAPACITY);
        }
    }

    /** Toras direto na fila da serraria da fatia 7e (como se tivessem chegado pela esteira). */
    private static void feedSawmill(net.minecraft.server.MinecraftServer server, net.minecraft.world.item.Item log) {
        if (server.overworld().getBlockEntity(new BlockPos(17, 201, 108)) instanceof net.industrialnexus.steelworks.block.entity.SawmillBlockEntity saw) {
            saw.setStoredEnergy(net.industrialnexus.steelworks.block.entity.SawmillBlockEntity.CAPACITY);
            saw.accept(new ItemStack(log), false);
        }
    }

    /**
     * Fatia 7d, ao sul das esteiras: a prensa da planta do livro com a frente para o sul (casa (0, 0, 0) do molde em
     * (15, 200, 99)), com o molde de placa e energia; uma esteira trazendo da esquerda e outra levando a um baú.
     */
    private static void buildPress(ServerLevel level) {
        BlockPos origin = new BlockPos(15, 200, 99);
        buildPlan(level, "metal_press", origin);
        BlockState east = SWBlocks.CONVEYOR_BASIC.get().defaultBlockState()
                .setValue(net.industrialnexus.steelworks.block.conveyor.ConveyorBlock.FACING, Direction.EAST);
        level.setBlock(origin.offset(-1, 1, 0), east, Block.UPDATE_ALL);
        level.setBlock(origin.offset(3, 1, 0), east, Block.UPDATE_ALL);
        level.setBlock(origin.offset(4, 1, 0), Blocks.CHEST.defaultBlockState(), Block.UPDATE_ALL);
        for (int x = -1; x <= 4; x++) level.setBlock(origin.offset(x, 0, 0), x >= 0 && x <= 2 ? level.getBlockState(origin.offset(x, 0, 0))
                : Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_ALL);
        if (!SWMultiblocks.METAL_PRESS.tryForm(level, origin.offset(1, 1, 0), Direction.SOUTH)) {
            throw new IllegalStateException("a prensa da cena não formou");
        }
        if (level.getBlockEntity(origin.offset(1, 1, 0)) instanceof net.industrialnexus.steelworks.block.entity.MetalPressBlockEntity press) {
            press.setMold(new ItemStack(net.industrialnexus.steelworks.registry.SWItems.MOLDS.get("plate").get()));
            press.setStoredEnergy(net.industrialnexus.steelworks.block.entity.MetalPressBlockEntity.CAPACITY);
        }
    }

    /** Um lingote direto na fila da prensa da fatia 7d (como se tivesse chegado pela esteira). */
    private static void feedPress(net.minecraft.server.MinecraftServer server) {
        if (server.overworld().getBlockEntity(new BlockPos(16, 201, 99)) instanceof net.industrialnexus.steelworks.block.entity.MetalPressBlockEntity press) {
            press.setStoredEnergy(net.industrialnexus.steelworks.block.entity.MetalPressBlockEntity.CAPACITY);
            press.accept(new ItemStack(Items.IRON_INGOT), false);
        }
    }

    /**
     * Fatia 7c, a leste do silo, tudo com a frente para o leste: na linha de z = 93, duas planas, a rampa de subida, uma
     * plana no alto, a de descida, a soltadora e um barril no fim; uma esteira vinda do sul despeja na segunda (a
     * parede dela se abre); na linha de z = 96, três de redstone, a última parada por um bloco de redstone à frente.
     */
    private static void buildConveyors(ServerLevel level) {
        java.util.Map<BlockPos, BlockState> belts = new java.util.LinkedHashMap<>();
        BlockState east = SWBlocks.CONVEYOR_BASIC.get().defaultBlockState()
                .setValue(net.industrialnexus.steelworks.block.conveyor.ConveyorBlock.FACING, Direction.EAST);
        var slope = net.industrialnexus.steelworks.block.conveyor.ConveyorBlock.SLOPE;
        belts.put(new BlockPos(15, 200, 93), east);
        belts.put(new BlockPos(16, 200, 93), east);
        belts.put(new BlockPos(17, 200, 93), east.setValue(slope, net.industrialnexus.steelworks.block.conveyor.ConveyorBlock.Slope.UP));
        belts.put(new BlockPos(18, 201, 93), east);
        belts.put(new BlockPos(19, 200, 93), east.setValue(slope, net.industrialnexus.steelworks.block.conveyor.ConveyorBlock.Slope.DOWN));
        belts.put(new BlockPos(20, 200, 93), SWBlocks.CONVEYOR_DROPPER.get().defaultBlockState()
                .setValue(net.industrialnexus.steelworks.block.conveyor.ConveyorBlock.FACING, Direction.EAST));
        belts.put(new BlockPos(16, 200, 94), east.setValue(net.industrialnexus.steelworks.block.conveyor.ConveyorBlock.FACING, Direction.NORTH));
        BlockState redstone = SWBlocks.CONVEYOR_REDSTONE.get().defaultBlockState()
                .setValue(net.industrialnexus.steelworks.block.conveyor.ConveyorBlock.FACING, Direction.EAST);
        for (int x = 15; x <= 17; x++) belts.put(new BlockPos(x, 200, 96), redstone);
        level.setBlock(new BlockPos(18, 200, 93), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_ALL);
        belts.forEach((pos, state) -> level.setBlock(pos, state, Block.UPDATE_ALL));
        level.setBlock(new BlockPos(21, 200, 93), Blocks.BARREL.defaultBlockState()
                .setValue(net.minecraft.world.level.block.BarrelBlock.FACING, Direction.WEST), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(18, 200, 96), Blocks.REDSTONE_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
        // as paredes e o sinal de cada uma, já com as vizinhas no lugar
        belts.keySet().forEach(pos -> {
            BlockState state = level.getBlockState(pos);
            var block = (net.industrialnexus.steelworks.block.conveyor.ConveyorBlock) state.getBlock();
            level.setBlock(pos, block.withWalls(state.setValue(net.industrialnexus.steelworks.block.conveyor.ConveyorBlock.POWERED,
                    level.hasNeighborSignal(pos)), level, pos), Block.UPDATE_ALL);
        });
    }

    /** Itens em cima das esteiras da fatia 7c, postos logo antes da foto para ainda estarem andando. */
    private static void loadConveyors(net.minecraft.server.MinecraftServer server) {
        ServerLevel level = server.overworld();
        net.minecraft.world.item.Item[] items = {Items.IRON_INGOT, Items.COPPER_INGOT, Items.GOLD_INGOT, Items.REDSTONE, Items.COAL};
        double[][] spots = {{15.3, 200.2, 93.5}, {16.1, 200.2, 93.5}, {16.5, 200.2, 94.6}, {17.6, 200.2, 96.5}, {16.6, 200.2, 96.5}};
        for (int i = 0; i < spots.length; i++) {
            var item = new net.minecraft.world.entity.item.ItemEntity(level, spots[i][0], spots[i][1], spots[i][2], new ItemStack(items[i]));
            item.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
            level.addFreshEntity(item);
        }
    }

    /** Monta a planta {@code key} do livro com a casa (0, 0, 0) em {@code origin}. */
    private static void buildPlan(ServerLevel level, String key, BlockPos origin) {
        net.industrialnexus.nexus.GuideStructures.Structure plan = net.industrialnexus.nexus.GuideStructures.ALL.get(key);
        for (int y = 0; y < plan.sizeY(); y++) {
            for (int z = 0; z < plan.sizeZ(); z++) {
                for (int x = 0; x < plan.sizeX(); x++) {
                    String state = plan.at(x, y, z);
                    if (state == null) continue;
                    try {
                        level.setBlock(origin.offset(x, y, z), net.minecraft.commands.arguments.blocks.BlockStateParser
                                .parseForBlock(BuiltInRegistries.BLOCK, state, false).blockState(), Block.UPDATE_ALL);
                    } catch (com.mojang.brigadier.exceptions.CommandSyntaxException error) {
                        throw new IllegalStateException(error);
                    }
                }
            }
        }
    }

    /**
     * Fatia 7b, a leste do britador: o tanque de chapa (casa (0, 0, 0) em (7, 200, 92)) com água pela metade e o silo
     * (em (11, 200, 92)) com 1.234 pedregulhos, os dois formados pelo martelo com a frente para o sul.
     */
    private static void buildStorage(ServerLevel level) {
        BlockPos tankOrigin = new BlockPos(7, 200, 92);
        BlockPos siloOrigin = new BlockPos(11, 200, 92);
        buildPlan(level, "sheetmetal_tank", tankOrigin);
        buildPlan(level, "silo", siloOrigin);
        if (!SWMultiblocks.SHEETMETAL_TANK.tryForm(level, tankOrigin.offset(1, 1, 2), Direction.SOUTH)
                || !SWMultiblocks.SILO.tryForm(level, siloOrigin.offset(1, 1, 2), Direction.SOUTH)) {
            throw new IllegalStateException("o tanque ou o silo da cena não formou");
        }
        if (level.getBlockEntity(tankOrigin.offset(1, 0, 1)) instanceof net.industrialnexus.steelworks.block.entity.SheetmetalTankBlockEntity tank) {
            try (var transaction = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
                tank.tank().insert(net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(net.minecraft.world.level.material.Fluids.WATER),
                        256_000 * net.industrialnexus.steelworks.block.entity.SheetmetalTankBlockEntity.MB, transaction);
                transaction.commit();
            }
        }
        if (level.getBlockEntity(siloOrigin.offset(1, 0, 1)) instanceof net.industrialnexus.steelworks.block.entity.SiloBlockEntity silo) {
            try (var transaction = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
                silo.storage().insert(net.fabricmc.fabric.api.transfer.v1.item.ItemVariant.of(Items.COBBLESTONE), 1234, transaction);
                transaction.commit();
            }
        }
    }

    /**
     * Fatia 7a, ao sul de tudo: o britador da planta do livro com a frente para o sul (casa (0, 0, 0) do molde em
     * (0, 200, 92)), formado pelo martelo, com energia e minério na fila para os tambores girarem; um baú na saída.
     */
    private static void buildCrusher(ServerLevel level) {
        BlockPos origin = new BlockPos(0, 200, 92);
        net.industrialnexus.nexus.GuideStructures.Structure plan = net.industrialnexus.nexus.GuideStructures.ALL.get("crusher");
        for (int y = 0; y < plan.sizeY(); y++) {
            for (int z = 0; z < plan.sizeZ(); z++) {
                for (int x = 0; x < plan.sizeX(); x++) {
                    String state = plan.at(x, y, z);
                    if (state == null) continue;
                    try {
                        level.setBlock(origin.offset(x, y, z), net.minecraft.commands.arguments.blocks.BlockStateParser
                                .parseForBlock(BuiltInRegistries.BLOCK, state, false).blockState(), Block.UPDATE_ALL);
                    } catch (com.mojang.brigadier.exceptions.CommandSyntaxException error) {
                        throw new IllegalStateException(error);
                    }
                }
            }
        }
        if (!SWMultiblocks.CRUSHER.tryForm(level, origin.offset(2, 1, 2), Direction.SOUTH)) {
            throw new IllegalStateException("o britador da cena não formou");
        }
        level.setBlock(origin.offset(2, 0, 3), Blocks.CHEST.defaultBlockState(), Block.UPDATE_ALL);
        if (level.getBlockEntity(origin.offset(2, 1, 1)) instanceof net.industrialnexus.steelworks.block.entity.CrusherBlockEntity crusher) {
            crusher.setStoredEnergy(net.industrialnexus.steelworks.block.entity.CrusherBlockEntity.CAPACITY);
            crusher.accept(new ItemStack(Items.IRON_ORE, 64));
        }
    }

    /**
     * Fatia 4b, a sudoeste: um muro de pedra em z = 72 com placas de aviso (uma brilhando) e uma luminária de gaiola
     * acesa; cerca de aço com portão e lanterna; andaimes de aço e de alumínio, a escada coberta, janelas, a porta de aço
     * e os blocos de decoração.
     */
    private static void buildDeco(ServerLevel level) {
        for (int x = -13; x <= -1; x++) {
            for (int y = 200; y <= 202; y++) level.setBlock(new BlockPos(x, y, 72), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_ALL);
        }
        String[] signs = {"attention", "electric", "hot", "magnet", "falling", "cat", "creeper", "arrow_right"};
        for (int i = 0; i < signs.length; i++) {
            BlockState sign = SWBlocks.WARNING_SIGNS.get(signs[i]).get().defaultBlockState().setValue(WarningSignBlock.FACING, Direction.NORTH)
                    .setValue(WarningSignBlock.GLOWING, i == 1);
            level.setBlock(new BlockPos(-13 + i, 201, 73), sign, Block.UPDATE_ALL);
        }
        level.setBlock(new BlockPos(-4, 202, 73), SWBlocks.CAGELAMP.get().defaultBlockState().setValue(LampBlock.FACING, Direction.SOUTH)
                .setValue(LampBlock.INVERTED, true).setValue(LampBlock.ACTIVE, true), Block.UPDATE_ALL);
        // cerca de aço com portão, e a lanterna em cima de um poste
        for (int x = -13; x <= -9; x++) {
            BlockPos pos = new BlockPos(x, 200, 80);
            level.setBlock(pos, (x == -11 ? SWBlocks.STEEL_FENCE_GATE.get() : SWBlocks.STEEL_FENCE.get()).defaultBlockState(), Block.UPDATE_ALL);
        }
        for (int x = -13; x <= -9; x++) {
            BlockPos pos = new BlockPos(x, 200, 80);
            level.setBlock(pos, Block.updateFromNeighbourShapes(level.getBlockState(pos), level, pos), Block.UPDATE_ALL);
        }
        level.setBlock(new BlockPos(-13, 201, 80), SWBlocks.LANTERN.get().defaultBlockState().setValue(LampBlock.FACING, Direction.UP), Block.UPDATE_ALL);
        // andaimes: aço e alumínio, os três tampos, uma laje e uma escada; a escada coberta ao lado
        String[] types = {"", "_grate", "_treated"};
        for (int i = 0; i < 3; i++) {
            level.setBlock(new BlockPos(-6, 200 + i, 76), SWBlocks.SCAFFOLDING.get("steel_scaffolding" + types[i]).get().defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(new BlockPos(-5, 200 + i, 76), SWBlocks.SCAFFOLDING.get("aluminum_scaffolding" + types[i]).get().defaultBlockState(), Block.UPDATE_ALL);
        }
        level.setBlock(new BlockPos(-4, 200, 77), net.minecraft.core.registries.BuiltInRegistries.BLOCK
                .getValue(net.minecraft.resources.Identifier.fromNamespaceAndPath("industrialnexus", "steel_scaffolding_stairs")).defaultBlockState()
                .setValue(net.minecraft.world.level.block.StairBlock.FACING, Direction.WEST), Block.UPDATE_ALL);
        for (int y = 200; y <= 202; y++) {
            level.setBlock(new BlockPos(-7, y, 76), SWBlocks.METAL_LADDER_STEEL.get().defaultBlockState()
                    .setValue(net.minecraft.world.level.block.LadderBlock.FACING, Direction.SOUTH), Block.UPDATE_ALL);
        }
        // janelas, porta e blocos
        level.setBlock(new BlockPos(-10, 201, 76), SWBlocks.STEEL_WINDOW.get().defaultBlockState().setValue(WindowBlock.FACING, Direction.SOUTH), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(-11, 201, 76), SWBlocks.ALUMINUM_WINDOW.get().defaultBlockState().setValue(WindowBlock.FACING, Direction.SOUTH), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(-12, 201, 76), SWBlocks.REINFORCED_WINDOW.get().defaultBlockState().setValue(WindowBlock.FACING, Direction.SOUTH), Block.UPDATE_ALL);
        BlockState door = SWBlocks.STEEL_DOOR.get().defaultBlockState().setValue(net.minecraft.world.level.block.DoorBlock.FACING, Direction.SOUTH);
        level.setBlock(new BlockPos(-9, 200, 76), door, Block.UPDATE_ALL);
        level.setBlock(new BlockPos(-9, 201, 76), door.setValue(net.minecraft.world.level.block.DoorBlock.HALF,
                net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(-3, 200, 75), SWBlocks.GENERATOR_BLOCK.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(-2, 200, 75), SWBlocks.RADIATOR_BLOCK.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(-3, 201, 75), SWBlocks.RESONANZ_ENGINEERING.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(-2, 201, 75), SWBlocks.STEEL_TRAPDOOR.get().defaultBlockState(), Block.UPDATE_ALL);
    }

    /**
     * Fatia 6c, a sudeste dos moinhos: o gerador termoelétrico entre um bloco de magma e um de gelo azul, e o
     * aquecedor externo, cheio e com a tomada para o sul, entre duas fornalhas com ferro bruto e sem combustível.
     */
    private static void buildHeat(ServerLevel level) {
        level.setBlock(new BlockPos(8, 200, 75), Blocks.MAGMA_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(9, 200, 75), SWBlocks.THERMOELECTRIC_GENERATOR.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(10, 200, 75), Blocks.BLUE_ICE.defaultBlockState(), Block.UPDATE_ALL);
        BlockPos heater = new BlockPos(10, 200, 72);
        level.setBlock(heater, SWBlocks.FURNACE_HEATER.get().defaultBlockState().setValue(FurnaceHeaterBlock.FACING, Direction.SOUTH), Block.UPDATE_ALL);
        if (level.getBlockEntity(heater) instanceof FurnaceHeaterBlockEntity be) be.setStoredEnergy(Long.MAX_VALUE);
        for (BlockPos furnace : new BlockPos[]{heater.west(), heater.east()}) {
            level.setBlock(furnace, Blocks.FURNACE.defaultBlockState().setValue(net.minecraft.world.level.block.AbstractFurnaceBlock.FACING, Direction.SOUTH),
                    Block.UPDATE_ALL);
            if (level.getBlockEntity(furnace) instanceof net.minecraft.world.level.block.entity.FurnaceBlockEntity be)
                be.setItem(0, new ItemStack(Items.RAW_IRON, 64));
        }
    }

    private static BlockPos breaker(ServerLevel level, BreakerBlock block, BlockPos pos, Direction facing, int rotation, boolean active) {
        level.setBlock(pos, block.defaultBlockState().setValue(BreakerBlock.FACING, facing).setValue(BreakerBlock.ROTATION, rotation)
                .setValue(BreakerBlock.ACTIVE, active), Block.UPDATE_ALL);
        return pos;
    }

    /**
     * Fatia 5b, em z = 28: pilar de BT a oeste, o transformador de MT (virado para o norte: o fio de MT entra pela
     * direita e o modelo espelha), o de AT (virado para o sul, sem espelho) e o pilar de AT a leste.
     */
    private static void buildTransformers(ServerLevel level) {
        for (int x = -7; x <= 7; x++) {
            for (int z = 24; z <= 34; z++) level.setBlock(new BlockPos(x, 199, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        }
        BlockPos lv = post(level, -6, 28, 2, ConnectorKind.LV);
        BlockPos mv = transformer(level, SWBlocks.TRANSFORMER.get(), new BlockPos(-2, 200, 28), Direction.NORTH);
        BlockPos hv = transformer(level, SWBlocks.TRANSFORMER_HV.get(), new BlockPos(2, 200, 28), Direction.SOUTH);
        BlockPos hvPost = post(level, 6, 28, 4, ConnectorKind.HV);
        linkPoints(level, WireType.COPPER, new ConnectionPoint(lv, 0), new ConnectionPoint(mv, 1));
        linkPoints(level, WireType.ELECTRUM, new ConnectionPoint(mv, 0), new ConnectionPoint(hv, 0));
        linkPoints(level, WireType.STEEL, new ConnectionPoint(hv, 1), new ConnectionPoint(hvPost, 0));
    }

    private static BlockPos transformer(ServerLevel level, TransformerBlock block, BlockPos pos, Direction facing) {
        BlockState state = block.defaultBlockState().setValue(TransformerBlock.FACING, facing);
        for (int i = 0; i < 3; i++) level.setBlock(pos.above(i), state.setValue(TransformerBlock.PART, i), Block.UPDATE_ALL);
        return pos;
    }

    private static void linkPoints(ServerLevel level, WireType type, ConnectionPoint a, ConnectionPoint b) {
        WireConnectable entityA = WireConnectable.find(level, a.pos()), entityB = WireConnectable.find(level, b.pos());
        WireNetwork.get(level).add(new Connection(type, a, b, entityA.connectionOffset(a, b, type), entityB.connectionOffset(b, a, type)));
    }

    /** Pilar de pedra de {@code height} blocos com o conector em cima, virado para baixo. */
    private static BlockPos post(ServerLevel level, int x, int z, int height, ConnectorKind kind) {
        for (int y = 0; y < height; y++) level.setBlock(new BlockPos(x, 200 + y, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        BlockPos top = new BlockPos(x, 200 + height, z);
        level.setBlock(top, SWBlocks.CONNECTORS.get(kind).get().defaultBlockState().setValue(ConnectorBlock.FACING, Direction.DOWN), Block.UPDATE_ALL);
        return top;
    }

    /** Conector preso no lado de um pilar: {@code facing} aponta para a pedra. */
    private static BlockPos side(ServerLevel level, BlockPos pos, Direction facing, ConnectorKind kind) {
        level.setBlock(pos, SWBlocks.CONNECTORS.get(kind).get().defaultBlockState().setValue(ConnectorBlock.FACING, facing), Block.UPDATE_ALL);
        return pos;
    }

    private static void link(ServerLevel level, WireType type, BlockPos a, BlockPos b) {
        ConnectorBlockEntity entityA = (ConnectorBlockEntity) level.getBlockEntity(a), entityB = (ConnectorBlockEntity) level.getBlockEntity(b);
        ConnectionPoint pointA = new ConnectionPoint(a, 0), pointB = new ConnectionPoint(b, 0);
        WireNetwork.get(level).add(new Connection(type, pointA, pointB, entityA.connectionOffset(pointA, pointB, type),
                entityB.connectionOffset(pointB, pointA, type)));
    }

    /** Chão de pedra, as duas caixas formadas com a frente para o norte e trabalho dentro das duas. */
    private static void build(MinecraftServer server) {
        ServerLevel level = server.overworld();
        for (int x = -7; x <= 7; x++) {
            for (int z = -22; z <= 10; z++) {
                level.setBlock(new BlockPos(x, 199, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        level.setBlock(new BlockPos(-5, 200, 3), Blocks.GOLD_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
        // fatia 4: o ouro atrás do vidro isolante (tem de aparecer através dele) e os blocos de engenharia à esquerda
        level.setBlock(new BlockPos(-5, 200, 2), SWBlocks.INSULATING_GLASS.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(-6, 200, 2), SWBlocks.INSULATING_GLASS_SLAB.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(4, 200, -2), SWBlocks.BASIC_ENGINEERING.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(5, 200, -2), SWBlocks.LIGHT_ENGINEERING.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(6, 200, -2), SWBlocks.HEAVY_ENGINEERING.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(7, 200, -2), SWBlocks.RS_ENGINEERING.get().defaultBlockState(), Block.UPDATE_ALL);
        box(level, OVEN, SWBlocks.COKE_BRICK.get());
        box(level, FURNACE, SWBlocks.BLAST_BRICK.get());
        SWMultiblocks.COKE_OVEN.tryForm(level, OVEN.north(), Direction.NORTH);
        SWMultiblocks.CRUDE_BLAST_FURNACE.tryForm(level, FURNACE.north(), Direction.NORTH);

        // um lote inteiro (16 coques, 8000 mB) e o segundo pela metade: a chama da tela fica no meio
        CokeOvenBlockEntity oven = (CokeOvenBlockEntity) level.getBlockEntity(OVEN);
        oven.inventory().setItem(CokeOvenBlockEntity.INPUT_SLOT, new ItemStack(Items.COAL, 32));
        for (int tick = 0; tick < 6002 + 3000; tick++) oven.serverTick();

        CrudeBlastFurnaceBlockEntity furnace = (CrudeBlastFurnaceBlockEntity) level.getBlockEntity(FURNACE);
        furnace.inventory().setItem(CrudeBlastFurnaceBlockEntity.INPUT_SLOT, new ItemStack(Items.IRON_INGOT, 10));
        furnace.inventory().setItem(CrudeBlastFurnaceBlockEntity.FUEL_SLOT,
                new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("industrialnexus", "coke")), 4));
        for (int tick = 0; tick < 700; tick++) furnace.serverTick();

        for (int x = 5; x <= 6; x++) {
            for (int y = 200; y <= 201; y++) {
                for (int z = 3; z <= 4; z++) level.setBlock(new BlockPos(x, y, z), SWBlocks.KILN_BRICK.get().defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        SWMultiblocks.ALLOY_KILN.tryForm(level, KILN, Direction.NORTH);
        AlloyKilnBlockEntity kiln = kiln(level);
        kiln.inventory().setItem(AlloyKilnBlockEntity.INPUT_A, new ItemStack(Items.COPPER_INGOT, 4));
        kiln.inventory().setItem(AlloyKilnBlockEntity.INPUT_B, new ItemStack(BuiltInRegistries.ITEM.getValue(
                Identifier.fromNamespaceAndPath("industrialnexus", "ingot_nickel")), 4));
        kiln.inventory().setItem(AlloyKilnBlockEntity.FUEL_SLOT, new ItemStack(Items.COAL, 3));
        for (int tick = 0; tick < 300; tick++) kiln.serverTick();

        buildImproved(level);
        buildDesks(level);
        buildWires(level);
    }

    /** A prancheta com a planta de componentes e o bastante para dois tubos; a bancada com uma receita na grade. */
    private static void buildDesks(ServerLevel level) {
        BlockState bench = SWBlocks.ENGINEERS_WORKBENCH.get().defaultBlockState().setValue(WorkbenchBlock.FACING, Direction.SOUTH);
        level.setBlock(WORKBENCH, bench, Block.UPDATE_ALL);
        level.setBlock(WorkbenchBlock.otherHalf(WORKBENCH, bench), bench.setValue(WorkbenchBlock.DUMMY, true), Block.UPDATE_ALL);
        WorkbenchBlockEntity workbench = (WorkbenchBlockEntity) level.getBlockEntity(WORKBENCH);
        workbench.inventory().setItem(0, BlueprintItem.typed(SWItems.BLUEPRINT.get(), "components"));
        workbench.inventory().setItem(1, new ItemStack(Items.GLASS, 2));
        workbench.inventory().setItem(2, new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("industrialnexus", "plate_nickel")), 2));
        workbench.inventory().setItem(3, new ItemStack(SWItems.WIRES.get("copper").get(), 2));
        workbench.inventory().setItem(4, new ItemStack(Items.REDSTONE, 2));

        level.setBlock(CRAFTING_TABLE, SWBlocks.ENGINEERS_CRAFTING_TABLE.get().defaultBlockState()
                .setValue(CraftingTableBlock.FACING, Direction.SOUTH), Block.UPDATE_ALL);
        CraftingTableBlockEntity table = (CraftingTableBlockEntity) level.getBlockEntity(CRAFTING_TABLE);
        for (int slot : new int[]{0, 1, 3, 4}) table.grid().set(slot, new ItemStack(Items.OAK_PLANKS, 3));
        table.storage().setItem(0, new ItemStack(Items.IRON_INGOT, 24));
        table.storage().setItem(10, new ItemStack(Items.COPPER_INGOT, 17));
        table.setChanged();
    }

    /** O alto-forno aprimorado com o funil, um pré-aquecedor de cada lado (de costas para ele) e baús nas saídas. */
    private static void buildImproved(ServerLevel level) {
        StoneMultiblock structure = SWMultiblocks.IMPROVED_BLAST_FURNACE;
        for (int x = 0; x < 3; x++) {
            for (int y = 0; y < 3; y++) {
                for (int z = 0; z < 3; z++) {
                    level.setBlock(structure.toWorld(IMPROVED, Direction.NORTH, new BlockPos(x, y, z)),
                            SWBlocks.REINFORCED_BLAST_BRICK.get().defaultBlockState(), Block.UPDATE_ALL);
                }
            }
        }
        level.setBlock(structure.toWorld(IMPROVED, Direction.NORTH, new BlockPos(1, 3, 1)), Blocks.HOPPER.defaultBlockState(), Block.UPDATE_ALL);
        structure.tryForm(level, structure.toWorld(IMPROVED, Direction.NORTH, new BlockPos(1, 1, 2)), Direction.NORTH);
        for (int side = 0; side < 2; side++) {
            BlockPos base = structure.toWorld(IMPROVED, Direction.NORTH, ImprovedBlastFurnaceBlockEntity.HEATERS[side]);
            Direction towards = base.getX() > IMPROVED.getX() ? Direction.WEST : Direction.EAST;
            for (int part = 0; part < 3; part++) {
                level.setBlock(base.above(part), SWBlocks.BLAST_FURNACE_PREHEATER.get().defaultBlockState()
                        .setValue(PreheaterBlock.FACING, towards).setValue(PreheaterBlock.PART, part), Block.UPDATE_ALL);
            }
        }
        level.setBlock(structure.toWorld(IMPROVED, Direction.NORTH, new BlockPos(1, 0, -1)), Blocks.CHEST.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(structure.toWorld(IMPROVED, Direction.NORTH, new BlockPos(1, 0, 3)), Blocks.CHEST.defaultBlockState(), Block.UPDATE_ALL);
        refillHeaters(level.getServer());
        ImprovedBlastFurnaceBlockEntity furnace = (ImprovedBlastFurnaceBlockEntity) level.getBlockEntity(IMPROVED);
        furnace.inventory().setItem(ImprovedBlastFurnaceBlockEntity.INPUT_SLOT, new ItemStack(Items.IRON_INGOT, 12));
        furnace.inventory().setItem(ImprovedBlastFurnaceBlockEntity.FUEL_SLOT,
                new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("industrialnexus", "coke")), 6));
        for (int tick = 0; tick < 150; tick++) furnace.serverTick();
    }

    /** Enche os dois pré-aquecedores (cada um gasta 3.200 CW por batida e guarda só 250 batidas). */
    private static void refillHeaters(MinecraftServer server) {
        ServerLevel level = server.overworld();
        for (BlockPos local : ImprovedBlastFurnaceBlockEntity.HEATERS) {
            BlockPos base = SWMultiblocks.IMPROVED_BLAST_FURNACE.toWorld(IMPROVED, Direction.NORTH, local);
            if (level.getBlockEntity(base) instanceof PreheaterBlockEntity heater) heater.energy().setStored(heater.energy().capacity());
        }
    }

    /** O mestre do forno de liga, onde quer que tenha ficado na caixa. */
    private static AlloyKilnBlockEntity kiln(ServerLevel level) {
        for (BlockPos pos : BlockPos.betweenClosed(KILN, KILN.offset(1, 1, 1))) {
            if (level.getBlockEntity(pos) instanceof AlloyKilnBlockEntity kiln) return kiln;
        }
        throw new IllegalStateException("o forno de liga não se formou");
    }

    private static void box(ServerLevel level, BlockPos center, Block brick) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    level.setBlock(center.offset(dx, dy, dz), brick.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
        }
    }
}
