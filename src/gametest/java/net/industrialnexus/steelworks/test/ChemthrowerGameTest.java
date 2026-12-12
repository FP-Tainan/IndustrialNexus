package net.industrialnexus.steelworks.test;

import java.util.List;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.ic2.fluid.IC2Fluids;
import net.industrialnexus.machines.machine.storage.BlackHoleContents.StoredFluid;
import net.industrialnexus.steelworks.block.entity.TeslaCoilBlockEntity;
import net.industrialnexus.steelworks.effect.SWEffects;
import net.industrialnexus.steelworks.entity.ChemthrowerShot;
import net.industrialnexus.steelworks.item.ChemthrowerItem;
import net.industrialnexus.steelworks.item.MiningDrillItem;
import net.industrialnexus.steelworks.item.ToolUpgradeItem;
import net.industrialnexus.steelworks.item.chemthrower.ChemthrowerEffects;
import net.industrialnexus.steelworks.item.tool.ToolContents;
import net.industrialnexus.steelworks.item.tool.ToolUpgrade;
import net.industrialnexus.steelworks.item.tool.UpgradeableTool;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Fatia 8i do Steelworks: o lança-químicos. O jato de oito gotas por tique, os 10 CL por tique, a chama piloto que se
 * liga agachado, o tanque grande, o bocal focado e o multitanque (que não entra com o tanque grande), e o que cada
 * fluido faz: a água apaga, o concreto endurece em concreto de secagem rápida, o herbicida mata folha e grama, e os
 * fluidos que marcam o alvo como inflamável, pegajoso ou condutivo, com o dano maior que isso traz. E os blocos de
 * fluido que marcam quem entra neles.
 */
public class ChemthrowerGameTest {
    private static final long MB = MiningDrillItem.MB;

    private static FluidVariant variant(IC2Fluids.Entry entry) {
        return FluidVariant.of(entry.fluid());
    }

    private static ItemStack filled(FluidVariant fluid, int amount) {
        ItemStack stack = new ItemStack(SWItems.CHEMTHROWER.get());
        ChemthrowerItem.setTank(stack, 0, new StoredFluid(fluid, amount * MB));
        return stack;
    }

    private static ItemStack upgraded(GameTestHelper helper, ItemStack stack, ToolUpgradeItem.Kind... kinds) {
        for (int i = 0; i < kinds.length; i++) ToolContents.set(stack, i, new ItemStack(SWItems.TOOL_UPGRADES.get(kinds[i]).get()));
        SWItems.CHEMTHROWER.get().recalculateUpgrades(stack, helper.getLevel());
        return stack;
    }

    private static ServerPlayer player(GameTestHelper helper, BlockPos at) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.getInventory().clearContent();
        Vec3 pos = Vec3.atBottomCenterOf(helper.absolutePos(at));
        player.snapTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
        return player;
    }

    /** Vira o jogador para o ponto (em coordenadas da arena), pelo rumo absoluto: a arena pode estar girada. */
    private static void aim(GameTestHelper helper, ServerPlayer player, Vec3 target) {
        Vec3 d = helper.absoluteVec(target).subtract(player.getX(), player.getEyeY(), player.getZ());
        float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90.0F;
        float pitch = (float) -(Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG);
        player.snapTo(player.getX(), player.getY(), player.getZ(), yaw, pitch);
    }

    /** O zumbi de 100 de vida e sem armadura, parado; o capacete de couro só o protege do sol. */
    private static Zombie zombie(GameTestHelper helper, BlockPos at) {
        Zombie zombie = helper.spawn(EntityTypes.ZOMBIE, at);
        zombie.setNoAi(true);
        zombie.setBaby(false);
        zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        zombie.getAttribute(Attributes.ARMOR).setBaseValue(0.0);
        zombie.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100.0);
        zombie.setHealth(100.0F);
        return zombie;
    }

    private static BlockHitResult hitTop(GameTestHelper helper, BlockPos at) {
        BlockPos pos = helper.absolutePos(at);
        return new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
    }

    private static List<ChemthrowerShot> shots(GameTestHelper helper, BlockPos around, double radius) {
        return helper.getLevel().getEntitiesOfClass(ChemthrowerShot.class, new AABB(helper.absolutePos(around)).inflate(radius));
    }

    private static void clearShots(GameTestHelper helper) {
        shots(helper, new BlockPos(4, 2, 4), 12).forEach(ChemthrowerShot::discard);
    }

    private static ChemthrowerEffects.Effect effect(Fluid fluid) {
        ChemthrowerEffects.Effect effect = ChemthrowerEffects.get(fluid);
        if (effect == null) throw new IllegalStateException("sem efeito para " + fluid);
        return effect;
    }

    /**
     * O uso começa; cada tique de uso lança oito gotas do fluido do tanque, e soltar tira 10 CL por tique do tanque. Sem
     * fluido para o tempo de uso, o jato para. Agachado, o uso liga e desliga a chama piloto, sem jato.
     */
    @GameTest
    public void theChemthrowerSpraysTenPerTick(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = player(helper, new BlockPos(1, 1, 1));
        ChemthrowerItem item = SWItems.CHEMTHROWER.get();
        ItemStack stack = filled(FluidVariant.of(Fluids.WATER), 1000);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        item.use(level, player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.isUsingItem(), "o uso começa");
        item.onUseTick(level, player, stack, ChemthrowerItem.USE_DURATION - 1);
        List<ChemthrowerShot> out = shots(helper, new BlockPos(1, 2, 1), 3);
        helper.assertValueEqual(out.size(), ChemthrowerItem.SPLIT, "oito gotas por tique");
        helper.assertTrue(out.stream().allMatch(shot -> shot.fluid().getFluid() == Fluids.WATER && shot.getOwner() == player),
                "gotas de água, do jogador");
        clearShots(helper);
        item.releaseUsing(stack, level, player, ChemthrowerItem.USE_DURATION - 20);
        helper.assertValueEqual(ChemthrowerItem.tank(stack, 0).amount(), 800 * MB, "20 tiques gastam 200 CL");
        player.stopUsingItem();
        item.use(level, player, InteractionHand.MAIN_HAND);
        item.onUseTick(level, player, stack, ChemthrowerItem.USE_DURATION - 81);
        helper.assertTrue(!player.isUsingItem() && shots(helper, new BlockPos(1, 2, 1), 3).isEmpty(),
                "81 tiques pediriam 810 CL: o jato para sem lançar nada");
        player.setShiftKeyDown(true);
        helper.assertTrue(!ChemthrowerItem.isIgniteEnabled(stack), "a chama piloto vem desligada");
        item.use(level, player, InteractionHand.MAIN_HAND);
        helper.assertTrue(ChemthrowerItem.isIgniteEnabled(stack) && !player.isUsingItem(), "agachado, liga a chama sem jato");
        item.use(level, player, InteractionHand.MAIN_HAND);
        helper.assertTrue(!ChemthrowerItem.isIgniteEnabled(stack), "e desliga");
        helper.succeed();
    }

    /**
     * Com a chama ligada, só o fluido inflamável sai aceso (e o barulho é o do fogo); a água nunca pega fogo. O gás cai
     * pela metade.
     */
    @GameTest
    public void onlyFlammableFluidsIgnite(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = player(helper, new BlockPos(1, 1, 1));
        ChemthrowerItem item = SWItems.CHEMTHROWER.get();
        ItemStack creosote = filled(variant(IC2Fluids.CREOSOTE), 1000);
        ChemthrowerItem.setIgniteEnabled(creosote, true);
        player.setItemInHand(InteractionHand.MAIN_HAND, creosote);
        item.onUseTick(level, player, creosote, ChemthrowerItem.USE_DURATION - 1);
        helper.assertTrue(shots(helper, new BlockPos(1, 2, 1), 3).stream().allMatch(shot -> shot.isOnFire() && shot.brightness() == 15),
                "o creosoto sai aceso e brilhando");
        clearShots(helper);
        ItemStack water = filled(FluidVariant.of(Fluids.WATER), 1000);
        ChemthrowerItem.setIgniteEnabled(water, true);
        player.setItemInHand(InteractionHand.MAIN_HAND, water);
        item.onUseTick(level, player, water, ChemthrowerItem.USE_DURATION - 1);
        List<ChemthrowerShot> out = shots(helper, new BlockPos(1, 2, 1), 3);
        helper.assertTrue(!out.isEmpty() && out.stream().noneMatch(ChemthrowerShot::isOnFire), "a água não pega fogo");
        helper.assertTrue(Math.abs(out.getFirst().getGravity() - 0.05) < 1.0E-6, "a gota cai como líquido");
        clearShots(helper);
        ChemthrowerShot steam = new ChemthrowerShot(level, 0, 0, 0, variant(IC2Fluids.STEAM));
        helper.assertTrue(Math.abs(Math.abs(steam.getGravity()) - 0.025) < 1.0E-6, "o vapor, gás, cai pela metade");
        helper.assertTrue(ChemthrowerEffects.isFlammable(IC2Fluids.ETHANOL.fluid()) && ChemthrowerEffects.isFlammable(IC2Fluids.BIODIESEL.fluid())
                && !ChemthrowerEffects.isFlammable(IC2Fluids.PHENOLIC_RESIN.fluid()), "inflamáveis: etanol e biodiesel, a resina não");
        helper.succeed();
    }

    /**
     * O tanque leva 2.000 CL, 4.000 com o tanque grande; o bocal e o multitanque são do lança-químicos, e o multitanque
     * não entra com o tanque grande. Sem o multitanque, a rodinha não faz nada; com ele, gira os três tanques.
     */
    @GameTest
    public void theUpgradesFitTheChemthrower(GameTestHelper helper) {
        SimpleContainer box = new SimpleContainer(new ItemStack(SWItems.CHEMTHROWER.get()));
        Storage<FluidVariant> tank = ContainerItemContext.ofSingleSlot(ContainerStorage.of(box, null).getSlot(0)).find(FluidStorage.ITEM);
        helper.assertTrue(tank != null, "o lança-químicos tem tanque");
        try (Transaction tx = Transaction.openOuter()) {
            helper.assertValueEqual(tank.insert(variant(IC2Fluids.PHENOLIC_RESIN), 5000 * MB, tx), 2000 * MB, "entram 2.000 CL de qualquer fluido");
            tx.commit();
        }
        ItemStack big = upgraded(helper, new ItemStack(SWItems.CHEMTHROWER.get()), ToolUpgradeItem.Kind.DRILL_CAPACITY);
        helper.assertValueEqual(ChemthrowerItem.capacity(big), 4000, "o tanque grande dobra");
        ItemStack focus = new ItemStack(SWItems.TOOL_UPGRADES.get(ToolUpgradeItem.Kind.CHEMTHROWER_FOCUS).get());
        ItemStack multitank = new ItemStack(SWItems.TOOL_UPGRADES.get(ToolUpgradeItem.Kind.CHEMTHROWER_MULTITANK).get());
        helper.assertTrue(((ToolUpgrade) focus.getItem()).upgradeTypes(focus).contains(ChemthrowerItem.TYPE)
                && ((ToolUpgrade) multitank.getItem()).upgradeTypes(multitank).contains(ChemthrowerItem.TYPE), "as duas servem nele");
        helper.assertTrue(!((ToolUpgrade) multitank.getItem()).canApplyUpgrades(UpgradeableTool.upgrades(big), multitank),
                "o multitanque não entra com o tanque grande");
        ItemStack multi = upgraded(helper, filled(FluidVariant.of(Fluids.WATER), 500), ToolUpgradeItem.Kind.CHEMTHROWER_MULTITANK);
        helper.assertTrue(UpgradeableTool.upgrades(multi).has(net.industrialnexus.steelworks.item.tool.ToolUpgrades.MULTITANK), "multitanque posto");
        ChemthrowerItem.setTank(multi, 1, new StoredFluid(variant(IC2Fluids.CREOSOTE), 300 * MB));
        ServerPlayer player = player(helper, new BlockPos(1, 1, 1));
        SWItems.CHEMTHROWER.get().onScrollwheel(multi, player, true);
        helper.assertTrue(ChemthrowerItem.tank(multi, 0).amount() == 0 && ChemthrowerItem.tank(multi, 1).amount() == 500 * MB
                && ChemthrowerItem.tank(multi, 2).amount() == 300 * MB, "a rodinha gira os tanques para a frente");
        SWItems.CHEMTHROWER.get().onScrollwheel(multi, player, false);
        helper.assertTrue(ChemthrowerItem.tank(multi, 0).variant().getFluid() == Fluids.WATER
                && ChemthrowerItem.tank(multi, 1).amount() == 300 * MB, "e para trás");
        ItemStack single = filled(FluidVariant.of(Fluids.WATER), 500);
        SWItems.CHEMTHROWER.get().onScrollwheel(single, player, true);
        helper.assertValueEqual(ChemthrowerItem.tank(single, 0).amount(), 500 * MB, "sem o multitanque, nada muda");
        helper.succeed();
    }

    /** A água apaga o zumbi em chamas e afoga o blaze (3 de dano); no bloco, endurece o pó de concreto e apaga o fogo em cima. */
    @GameTest
    public void waterPutsOutFire(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ChemthrowerEffects.Effect water = effect(Fluids.WATER);
        Zombie zombie = zombie(helper, new BlockPos(1, 1, 1));
        zombie.igniteForSeconds(10.0F);
        water.applyToEntity(zombie, null, null, ItemStack.EMPTY, FluidVariant.of(Fluids.WATER));
        helper.assertTrue(!zombie.isOnFire(), "o zumbi se apaga");
        Blaze blaze = helper.spawn(EntityTypes.BLAZE, new BlockPos(5, 1, 5));
        blaze.setNoAi(true);
        float health = blaze.getHealth();
        water.applyToEntity(blaze, null, null, ItemStack.EMPTY, FluidVariant.of(Fluids.WATER));
        helper.assertValueEqual(blaze.getHealth(), health - 3.0F, "o blaze perde 3 de vida");
        helper.setBlock(new BlockPos(3, 1, 1), Blocks.CONCRETE_POWDER.red());
        water.applyToBlock(level, hitTop(helper, new BlockPos(3, 1, 1)), null, null, ItemStack.EMPTY, FluidVariant.of(Fluids.WATER));
        helper.assertBlockPresent(Blocks.CONCRETE.red(), new BlockPos(3, 1, 1));
        helper.setBlock(new BlockPos(3, 1, 3), Blocks.STONE);
        helper.setBlock(new BlockPos(3, 2, 3), Blocks.FIRE);
        helper.assertBlockPresent(Blocks.FIRE, new BlockPos(3, 2, 3));
        water.applyToBlock(level, hitTop(helper, new BlockPos(3, 1, 3)), null, null, ItemStack.EMPTY, FluidVariant.of(Fluids.WATER));
        helper.assertBlockNotPresent(Blocks.FIRE, new BlockPos(3, 2, 3));
        helper.succeed();
    }

    /**
     * Um jato de água de verdade, do lança-químicos na mão até o zumbi em chamas a três blocos: as gotas voam, batem e o
     * apagam.
     */
    @GameTest(maxTicks = 100)
    public void theSprayReachesABurningZombie(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = player(helper, new BlockPos(1, 1, 1));
        Zombie zombie = zombie(helper, new BlockPos(1, 1, 4));
        zombie.igniteForSeconds(1000.0F);
        // a parede atrás do zumbi, para nenhuma gota cair na arena do lado
        for (int x = 0; x < 8; x++) {
            for (int y = 1; y < 6; y++) helper.setBlock(new BlockPos(x, y, 6), Blocks.STONE);
        }
        ItemStack stack = filled(FluidVariant.of(Fluids.WATER), 2000);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        aim(helper, player, new Vec3(1.5, 2.2, 4.5));
        ChemthrowerItem item = SWItems.CHEMTHROWER.get();
        int[] tick = {0};
        helper.onEachTick(() -> {
            if (tick[0] < 40) item.onUseTick(level, player, stack, ChemthrowerItem.USE_DURATION - ++tick[0]);
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(!zombie.isOnFire(), "o zumbi ainda queima");
            clearShots(helper);
        });
    }

    /**
     * O concreto: oito gotas num bloco vazio sobre o chão atingido viram concreto de secagem rápida (sete, não); a gota no
     * zumbi endurece onde ele está e lhe dá pés de concreto, sem prazo. O bloco não deixa nada ao quebrar.
     */
    @GameTest
    public void concreteHardensWhereItLands(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FluidVariant concrete = variant(IC2Fluids.LIQUID_CONCRETE);
        ChemthrowerEffects.Effect effect = effect(concrete.getFluid());
        helper.setBlock(new BlockPos(1, 1, 1), Blocks.STONE);
        Vec3 above = Vec3.atCenterOf(helper.absolutePos(new BlockPos(1, 2, 1)));
        for (int i = 0; i < 7; i++) {
            ChemthrowerShot shot = new ChemthrowerShot(level, above.x, above.y, above.z, concrete);
            shot.setNoGravity(true);
            level.addFreshEntity(shot);
        }
        effect.applyToBlock(level, hitTop(helper, new BlockPos(1, 1, 1)), null, null, ItemStack.EMPTY, concrete);
        helper.assertBlockPresent(Blocks.AIR, new BlockPos(1, 2, 1));
        ChemthrowerShot eighth = new ChemthrowerShot(level, above.x, above.y, above.z, concrete);
        eighth.setNoGravity(true);
        level.addFreshEntity(eighth);
        effect.applyToBlock(level, hitTop(helper, new BlockPos(1, 1, 1)), null, null, ItemStack.EMPTY, concrete);
        helper.assertBlockPresent(SWBlocks.CONCRETE_SPRAYED.get(), new BlockPos(1, 2, 1));
        helper.assertTrue(shots(helper, new BlockPos(1, 2, 1), 0.5).isEmpty(), "as gotas somem no concreto");
        Zombie zombie = zombie(helper, new BlockPos(4, 1, 4));
        effect.applyToEntity(zombie, null, null, ItemStack.EMPTY, concrete);
        helper.assertBlockPresent(SWBlocks.CONCRETE_SPRAYED.get(), new BlockPos(4, 1, 4));
        MobEffectInstance feet = zombie.getEffect(SWEffects.concreteFeet());
        helper.assertTrue(feet != null && feet.isInfiniteDuration(), "pés de concreto, sem prazo");
        helper.assertTrue(Block.getDrops(SWBlocks.CONCRETE_SPRAYED.get().defaultBlockState(), level, helper.absolutePos(new BlockPos(1, 2, 1)), null, null,
                new ItemStack(Items.IRON_PICKAXE)).isEmpty(), "o concreto de secagem rápida não deixa nada");
        helper.succeed();
    }

    /** O herbicida tira as folhas, faz da grama terra (e leva a planta de cima) e da terra arada, terra. */
    @GameTest
    public void herbicideKillsLeavesAndGrass(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FluidVariant herbicide = variant(IC2Fluids.WEED_EX);
        ChemthrowerEffects.Effect effect = effect(herbicide.getFluid());
        helper.setBlock(new BlockPos(1, 1, 1), Blocks.OAK_LEAVES);
        helper.setBlock(new BlockPos(3, 1, 1), Blocks.GRASS_BLOCK);
        helper.setBlock(new BlockPos(3, 2, 1), Blocks.SHORT_GRASS);
        helper.setBlock(new BlockPos(5, 1, 1), Blocks.FARMLAND);
        helper.setBlock(new BlockPos(1, 1, 3), Blocks.STONE);
        for (BlockPos pos : List.of(new BlockPos(1, 1, 1), new BlockPos(3, 1, 1), new BlockPos(5, 1, 1), new BlockPos(1, 1, 3))) {
            effect.applyToBlock(level, hitTop(helper, pos), null, null, ItemStack.EMPTY, herbicide);
        }
        helper.assertBlockPresent(Blocks.AIR, new BlockPos(1, 1, 1));
        helper.assertBlockPresent(Blocks.DIRT, new BlockPos(3, 1, 1));
        helper.assertBlockPresent(Blocks.AIR, new BlockPos(3, 2, 1));
        helper.assertBlockPresent(Blocks.DIRT, new BlockPos(5, 1, 1));
        helper.assertBlockPresent(Blocks.STONE, new BlockPos(1, 1, 3));
        helper.succeed();
    }

    private static void assertEffect(GameTestHelper helper, LivingEntity target, Holder<MobEffect> effect, int duration, int amplifier, String what) {
        MobEffectInstance instance = target.getEffect(effect);
        helper.assertTrue(instance != null && instance.getDuration() == duration && instance.getAmplifier() == amplifier,
                what + ": " + instance);
    }

    /**
     * Os fluidos que marcam o alvo, como no IE: creosoto inflamável I, biodiesel inflamável II, resina fenólica pegajoso II
     * e ácido de redstone condutivo II, todos por 7 segundos. O ácido também envelhece o cobre.
     */
    @GameTest
    public void theChemicalsMarkTheTarget(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        record Case(IC2Fluids.Entry fluid, Holder<MobEffect> effect, int amplifier) {}
        int x = 1;
        for (Case c : List.of(new Case(IC2Fluids.CREOSOTE, SWEffects.flammable(), 0), new Case(IC2Fluids.BIODIESEL, SWEffects.flammable(), 1),
                new Case(IC2Fluids.PHENOLIC_RESIN, SWEffects.sticky(), 1), new Case(IC2Fluids.REDSTONE_ACID, SWEffects.conductive(), 1))) {
            Zombie zombie = zombie(helper, new BlockPos(x, 1, 1));
            x += 2;
            effect(c.fluid().fluid()).applyToEntity(zombie, null, null, ItemStack.EMPTY, variant(c.fluid()));
            assertEffect(helper, zombie, c.effect(), 140, c.amplifier(), c.fluid().name());
        }
        helper.assertTrue(ChemthrowerEffects.get(IC2Fluids.ETHANOL.fluid()) == null, "o etanol só pega fogo");
        Block copper = Blocks.COPPER_BLOCK.weathering().pick(WeatheringCopper.WeatherState.UNAFFECTED);
        helper.setBlock(new BlockPos(1, 1, 4), copper);
        FluidVariant acid = variant(IC2Fluids.REDSTONE_ACID);
        for (int i = 0; i < 1000 && helper.getBlockState(new BlockPos(1, 1, 4)).is(copper); i++) {
            effect(acid.getFluid()).applyToBlock(level, hitTop(helper, new BlockPos(1, 1, 4)), null, null, ItemStack.EMPTY, acid);
        }
        helper.assertBlockPresent(Blocks.COPPER_BLOCK.weathering().pick(WeatheringCopper.WeatherState.EXPOSED), new BlockPos(1, 1, 4));
        helper.succeed();
    }

    /**
     * Fatia 8w: a poção líquida dá os efeitos dela: os demorados por um vigésimo do tempo, os instantâneos inteiros (o
     * dano instantâneo cura o zumbi). O biodiesel de alto cetano deixa inflamável, como o comum.
     */
    @GameTest
    public void thePotionGivesItsEffects(GameTestHelper helper) {
        Zombie zombie = zombie(helper, new BlockPos(1, 1, 1));
        FluidVariant swiftness = net.industrialnexus.steelworks.fluid.PotionFluid.variant(java.util.Optional.of(net.minecraft.world.item.alchemy.Potions.SWIFTNESS), net.industrialnexus.steelworks.fluid.PotionFluid.BottleType.REGULAR);
        effect(swiftness.getFluid()).applyToEntity(zombie, null, null, ItemStack.EMPTY, swiftness);
        assertEffect(helper, zombie, MobEffects.SPEED, 180, 0, "rapidez");
        Zombie hurt = zombie(helper, new BlockPos(3, 1, 1));
        hurt.setHealth(10.0F);
        FluidVariant harming = net.industrialnexus.steelworks.fluid.PotionFluid.variant(java.util.Optional.of(net.minecraft.world.item.alchemy.Potions.HARMING), net.industrialnexus.steelworks.fluid.PotionFluid.BottleType.SPLASH);
        effect(harming.getFluid()).applyToEntity(hurt, null, null, ItemStack.EMPTY, harming);
        helper.assertTrue(hurt.getHealth() > 10.0F, "o dano instantâneo deveria curar o zumbi: " + hurt.getHealth());
        Zombie strong = zombie(helper, new BlockPos(5, 1, 1));
        effect(IC2Fluids.HIGH_POWER_BIODIESEL.fluid()).applyToEntity(strong, null, null, ItemStack.EMPTY, variant(IC2Fluids.HIGH_POWER_BIODIESEL));
        assertEffect(helper, strong, SWEffects.flammable(), 140, 1, "biodiesel de alto cetano");
        helper.assertTrue(ChemthrowerEffects.isFlammable(IC2Fluids.HIGH_POWER_BIODIESEL.fluid()), "o biodiesel de alto cetano pega fogo");
        helper.succeed();
    }

    /**
     * Inflamável aumenta o dano de fogo e condutivo o choque: ×1,5 no nível I, ×2 no II. O resto do dano não muda.
     * Pegajoso tira 0,2 do pulo por nível.
     */
    @GameTest
    public void theWeaknessesRaiseTheDamage(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Zombie plain = zombie(helper, new BlockPos(1, 1, 1));
        plain.hurtServer(level, plain.damageSources().inFire(), 4.0F);
        helper.assertValueEqual(plain.getHealth(), 96.0F, "sem marca, 4 de fogo");
        Zombie flammable = zombie(helper, new BlockPos(3, 1, 1));
        flammable.addEffect(new MobEffectInstance(SWEffects.flammable(), 140, 0));
        flammable.hurtServer(level, flammable.damageSources().inFire(), 4.0F);
        helper.assertValueEqual(flammable.getHealth(), 94.0F, "inflamável I: 6 de fogo");
        Zombie burning = zombie(helper, new BlockPos(5, 1, 1));
        burning.addEffect(new MobEffectInstance(SWEffects.flammable(), 140, 1));
        burning.hurtServer(level, burning.damageSources().inFire(), 4.0F);
        helper.assertValueEqual(burning.getHealth(), 92.0F, "inflamável II: 8 de fogo");
        Zombie generic = zombie(helper, new BlockPos(1, 1, 3));
        generic.addEffect(new MobEffectInstance(SWEffects.flammable(), 140, 1));
        generic.hurtServer(level, generic.damageSources().generic(), 4.0F);
        helper.assertValueEqual(generic.getHealth(), 96.0F, "o golpe comum não muda");
        Zombie conductive = zombie(helper, new BlockPos(3, 1, 3));
        conductive.addEffect(new MobEffectInstance(SWEffects.conductive(), 140, 1));
        DamageSource tesla = new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(TeslaCoilBlockEntity.TESLA));
        conductive.hurtServer(level, tesla, 4.0F);
        helper.assertValueEqual(conductive.getHealth(), 92.0F, "condutivo II: 8 de choque");
        Zombie jumper = zombie(helper, new BlockPos(5, 1, 3));
        jumper.setDeltaMovement(Vec3.ZERO);
        jumper.jumpFromGround();
        double normal = jumper.getDeltaMovement().y;
        Zombie sticky = zombie(helper, new BlockPos(5, 1, 5));
        sticky.addEffect(new MobEffectInstance(SWEffects.sticky(), 140, 1));
        sticky.setDeltaMovement(Vec3.ZERO);
        sticky.jumpFromGround();
        helper.assertTrue(Math.abs(normal - sticky.getDeltaMovement().y - 0.4) < 1.0E-4,
                "pegajoso II tira 0,4 do pulo: " + normal + " → " + sticky.getDeltaMovement().y);
        helper.succeed();
    }

    /** Os blocos de fluido do IE marcam quem entra: creosoto, etanol, biodiesel, concreto, ácido, acetaldeído e resina. */
    @GameTest
    public void theFluidBlocksMarkWhoWadesIn(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        record Case(IC2Fluids.Entry fluid, Holder<MobEffect> effect, int duration, int amplifier) {}
        int x = 1;
        for (Case c : List.of(new Case(IC2Fluids.CREOSOTE, SWEffects.flammable(), 100, 0), new Case(IC2Fluids.ETHANOL, MobEffects.NAUSEA, 70, 0),
                new Case(IC2Fluids.BIODIESEL, SWEffects.flammable(), 100, 1), new Case(IC2Fluids.LIQUID_CONCRETE, MobEffects.SLOWNESS, 20, 3),
                new Case(IC2Fluids.REDSTONE_ACID, SWEffects.conductive(), 100, 1), new Case(IC2Fluids.ACETALDEHYDE, MobEffects.NAUSEA, 70, 0),
                new Case(IC2Fluids.PHENOLIC_RESIN, SWEffects.sticky(), 40, 1))) {
            Zombie zombie = zombie(helper, new BlockPos(x % 8, 1, 1 + x / 8 * 2));
            BlockPos pos = zombie.blockPosition();
            c.fluid().block().get().defaultBlockState().entityInside(level, pos, zombie, InsideBlockEffectApplier.NOOP, true);
            assertEffect(helper, zombie, c.effect(), c.duration(), c.amplifier(), c.fluid().name());
            x += 2;
        }
        Zombie dry = zombie(helper, new BlockPos(1, 1, 6));
        IC2Fluids.WEED_EX.block().get().defaultBlockState().entityInside(level, dry.blockPosition(), dry, InsideBlockEffectApplier.NOOP, true);
        helper.assertTrue(dry.getActiveEffects().isEmpty(), "o herbicida não marca ninguém");
        helper.succeed();
    }
}
