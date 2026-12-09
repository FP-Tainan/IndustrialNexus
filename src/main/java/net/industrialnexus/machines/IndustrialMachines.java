package net.industrialnexus.machines;

import com.mojang.logging.LogUtils;
import net.industrialnexus.energy.fabric.CraftEnergyApi;
import net.industrialnexus.energy.registry.DeferredRegister;
import net.industrialnexus.energy.registry.RegistryObject;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.industrialnexus.machines.fluid.IMFluids;
import net.industrialnexus.machines.item.GuideBookItem;
import net.industrialnexus.machines.item.InfinityDrillItem;
import net.industrialnexus.machines.item.ItemFluidStorage;
import net.industrialnexus.machines.item.MeatFeederItem;
import net.industrialnexus.machines.machine.MachineBlockEntity;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.industrialnexus.machines.registry.IMBlocks;
import net.industrialnexus.machines.registry.IMComponents;
import net.industrialnexus.machines.registry.IMEntities;
import net.industrialnexus.machines.registry.IMItems;
import net.industrialnexus.machines.registry.IMMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.OptionalDispenseItemBehavior;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.slf4j.Logger;

/**
 * Industrial Machines: port do Industrial Foregoing 1.12.13 (Buuz135) para Fabric, com a energia do Craft Energy no
 * lugar da Forge Energy (1 FE/t = 100 CW, 1 FE = 0,1 CWh).
 */
public final class IndustrialMachines implements ModInitializer {
    public static final String MODID = "industrialnexus";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("machines", () -> FabricCreativeModeTab.builder()
            .title(Component.translatable("itemGroup.industrialnexus.machines"))
            .icon(() -> new ItemStack(IMItems.LATEX_PROCESSING_UNIT.get()))
            .displayItems((params, output) -> IMItems.ITEMS.getEntries().forEach(entry -> output.accept(entry.get())))
            .build());

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }

    @Override
    public void onInitialize() {
        // fluidos antes de blocos e itens: a classe põe os blocos e baldes nesses registros
        IMComponents.COMPONENTS.register();
        IMFluids.FLUIDS.register();
        IMBlocks.BLOCKS.register();
        IMEntities.ENTITIES.register();
        IMItems.ITEMS.register();
        IMBlockEntities.BLOCK_ENTITIES.register();
        FabricDefaultAttributeRegistry.register(IMEntities.PINK_SLIME.get(), Monster.createMonsterAttributes());
        IMMenus.MENUS.register();
        TABS.register();
        registerStorages();
        registerItemFluids();
        registerAutoFeeding();
        GuideBookItem.init();
        registerDispenser();
        LOGGER.info("Industrial Machines carregado");
    }

    /** O fertilizante também funciona jogado por um dispenser, como a farinha de osso. */
    private static void registerDispenser() {
        DispenserBlock.registerBehavior(IMItems.FERTILIZER.get(), new OptionalDispenseItemBehavior() {
            @Override
            protected ItemStack execute(BlockSource source, ItemStack stack) {
                ServerLevel level = source.level();
                BlockPos target = source.pos().relative(source.state().getValue(DispenserBlock.FACING));
                setSuccess(BoneMealItem.growCrop(stack, level, target));
                if (isSuccess()) level.levelEvent(2005, target, 0);
                return stack;
            }
        });
    }

    /** Itens que guardam fluido dentro (alimentador de carne). */
    private static void registerItemFluids() {
        FluidStorage.ITEM.registerForItems((stack, context) -> new ItemFluidStorage(context, MeatFeederItem.CAPACITY, MeatFeederItem::isMeat),
                IMItems.MEAT_FEEDER.get());
        FluidStorage.ITEM.registerForItems((stack, context) -> new ItemFluidStorage(context, InfinityDrillItem.FUEL_CAPACITY, InfinityDrillItem::isBiofuel),
                IMItems.INFINITY_DRILL.get());
    }

    /** Com fome, o alimentador de carne do inventário serve um naco por segundo. */
    private static void registerAutoFeeding() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 20 != 0) return;
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
                    if (stack.getItem() instanceof MeatFeederItem && MeatFeederItem.feed(player, stack)) break;
                }
            }
        });
    }

    /** Máquinas: energia, itens e fluidos por todas as faces. */
    private static void registerStorages() {
        BlockEntityType<?>[] machines = IMBlockEntities.machineTypes();
        CraftEnergyApi.NODE.registerForBlockEntities((blockEntity, face) -> ((MachineBlockEntity) blockEntity).energyNode(), machines);
        ItemStorage.SIDED.registerForBlockEntities((blockEntity, face) -> ((MachineBlockEntity) blockEntity).itemStorage(face), machines);
        FluidStorage.SIDED.registerForBlockEntities((blockEntity, face) -> ((MachineBlockEntity) blockEntity).fluidStorage(face), machines);
    }
}
