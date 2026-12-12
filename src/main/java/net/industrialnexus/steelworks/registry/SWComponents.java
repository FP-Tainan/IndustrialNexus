package net.industrialnexus.steelworks.registry;

import net.industrialnexus.steelworks.wire.WireLink;
import com.mojang.serialization.Codec;
import net.industrialnexus.energy.registry.DeferredRegister;
import net.industrialnexus.energy.registry.RegistryObject;
import net.industrialnexus.steelworks.Steelworks;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;

/** Componentes de dados dos itens do Steelworks ({@code IEApiDataComponents}). */
public final class SWComponents {
    public static final DeferredRegister<DataComponentType<?>> COMPONENTS = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, Steelworks.MODID);

    /** A categoria das receitas de uma planta do engenheiro ({@code BLUEPRINT_TYPE}), como {@code components}. */
    public static final RegistryObject<DataComponentType<String>> BLUEPRINT = COMPONENTS.register("blueprint",
            () -> DataComponentType.<String>builder().persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8).build());

    /** A primeira ponta de um fio sendo esticado ({@code WIRE_LINK}). */
    public static final RegistryObject<DataComponentType<WireLink>> WIRE_LINK = COMPONENTS.register("wire_link",
            () -> DataComponentType.<WireLink>builder().persistent(WireLink.CODEC).networkSynchronized(WireLink.STREAM_CODEC).build());

    /** As velas de um moinho quebrado ({@code WINDMILL_BLADES}). */
    public static final RegistryObject<DataComponentType<Integer>> WINDMILL_SAILS = COMPONENTS.register("windmill_sails",
            () -> DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());

    /** A casa de onde o canhão elétrico tira a munição ({@code RAILGUN_AMMO_SLOT}): 0 e 1 as mãos, 2 em diante o inventário. */
    public static final RegistryObject<DataComponentType<Integer>> RAILGUN_AMMO_SLOT = COMPONENTS.register("railgun_ammo_slot",
            () -> DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());

    /** A chama piloto e os tanques de reserva do lança-químicos ({@code CHEMTHROWER_DATA}). */
    public static final RegistryObject<DataComponentType<net.industrialnexus.steelworks.item.ChemthrowerItem.Data>> CHEMTHROWER_DATA = COMPONENTS.register("chemthrower_data",
            () -> DataComponentType.<net.industrialnexus.steelworks.item.ChemthrowerItem.Data>builder()
                    .persistent(net.industrialnexus.steelworks.item.ChemthrowerItem.Data.CODEC)
                    .networkSynchronized(net.industrialnexus.steelworks.item.ChemthrowerItem.Data.STREAM_CODEC).build());

    /** O gancho limita a velocidade sozinho ({@code SKYHOOK_SPEED_LIMIT}). */
    public static final RegistryObject<DataComponentType<Boolean>> SKYHOOK_SPEED_LIMIT = COMPONENTS.register("skyhook_speed_limit",
            () -> DataComponentType.<Boolean>builder().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());

    /** A altura a mais em que o balão vai ser posto, de 0 a 4 ({@code BALLOON_OFFSET}). */
    public static final RegistryObject<DataComponentType<Integer>> BALLOON_OFFSET = COMPONENTS.register("balloon_offset",
            () -> DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());

    /** As pistas das ferramentas de prospecção, por veio ({@code SURVEY_HINTS}). */
    public static final RegistryObject<DataComponentType<java.util.List<net.industrialnexus.steelworks.item.SurveyToolsItem.VeinEntry>>> SURVEY_DATA =
            COMPONENTS.register("survey_data", () -> DataComponentType.<java.util.List<net.industrialnexus.steelworks.item.SurveyToolsItem.VeinEntry>>builder()
                    .persistent(net.industrialnexus.steelworks.item.SurveyToolsItem.VeinEntry.CODEC.listOf())
                    .networkSynchronized(net.industrialnexus.steelworks.item.SurveyToolsItem.VeinEntry.STREAM_CODEC.apply(ByteBufCodecs.list())).build());

    /** Os filtros do roteador de itens quebrado ({@code IBlockEntityDrop} do {@code SorterBlockEntity}). */
    public static final RegistryObject<DataComponentType<net.industrialnexus.steelworks.block.entity.SorterBlockEntity.Filters>> SORTER_FILTER =
            COMPONENTS.register("sorter_filter", () -> DataComponentType.<net.industrialnexus.steelworks.block.entity.SorterBlockEntity.Filters>builder()
                    .persistent(net.industrialnexus.steelworks.block.entity.SorterBlockEntity.Filters.CODEC)
                    .networkSynchronized(net.industrialnexus.steelworks.block.entity.SorterBlockEntity.Filters.STREAM_CODEC).build());

    /** Os filtros do roteador de fluidos quebrado ({@code IBlockEntityDrop} do {@code FluidSorterBlockEntity}). */
    public static final RegistryObject<DataComponentType<net.industrialnexus.steelworks.block.entity.FluidSorterBlockEntity.Filters>> FLUID_SORTER_FILTER =
            COMPONENTS.register("fluid_sorter_filter", () -> DataComponentType.<net.industrialnexus.steelworks.block.entity.FluidSorterBlockEntity.Filters>builder()
                    .persistent(net.industrialnexus.steelworks.block.entity.FluidSorterBlockEntity.Filters.CODEC)
                    .networkSynchronized(net.industrialnexus.steelworks.block.entity.FluidSorterBlockEntity.Filters.STREAM_CODEC).build());

    /** O que a sonda viu ({@code CORESAMPLE}). */
    public static final RegistryObject<DataComponentType<net.industrialnexus.steelworks.item.CoresampleItem.Data>> CORESAMPLE = COMPONENTS.register("coresample",
            () -> DataComponentType.<net.industrialnexus.steelworks.item.CoresampleItem.Data>builder()
                    .persistent(net.industrialnexus.steelworks.item.CoresampleItem.Data.CODEC)
                    .networkSynchronized(net.industrialnexus.steelworks.item.CoresampleItem.Data.STREAM_CODEC).build());

    /** Num mapa, os veios de cada marca de testemunho ({@code CORESAMPLE_MAP_DATA}). */
    public static final RegistryObject<DataComponentType<java.util.Map<String, java.util.List<net.minecraft.resources.Identifier>>>> CORESAMPLE_MAP_DATA =
            COMPONENTS.register("coresample_map_data", () -> DataComponentType.<java.util.Map<String, java.util.List<net.minecraft.resources.Identifier>>>builder()
                    .persistent(Codec.unboundedMap(Codec.STRING, net.minecraft.resources.Identifier.CODEC.listOf()))
                    .networkSynchronized(ByteBufCodecs.<io.netty.buffer.ByteBuf, String, java.util.List<net.minecraft.resources.Identifier>, java.util.Map<String, java.util.List<net.minecraft.resources.Identifier>>>map(
                            java.util.HashMap::new, ByteBufCodecs.STRING_UTF8, net.minecraft.resources.Identifier.STREAM_CODEC.apply(ByteBufCodecs.list()))).build());

    /** A instrução gravada num circuito lógico ({@code CIRCUIT_INSTRUCTION}). */
    public static final RegistryObject<DataComponentType<net.industrialnexus.steelworks.logic.LogicCircuit.Instruction>> CIRCUIT_INSTRUCTION =
            COMPONENTS.register("circuit_instruction", () -> DataComponentType.<net.industrialnexus.steelworks.logic.LogicCircuit.Instruction>builder()
                    .persistent(net.industrialnexus.steelworks.logic.LogicCircuit.Instruction.CODEC)
                    .networkSynchronized(net.industrialnexus.steelworks.logic.LogicCircuit.Instruction.STREAM_CODEC).build());

    /** Os circuitos de uma unidade lógica quebrada ({@code CIRCUIT_INSTRUCTIONS}), que voltam às casas ao pô-la. */
    public static final RegistryObject<DataComponentType<java.util.List<net.industrialnexus.steelworks.logic.LogicCircuit.Instruction>>> CIRCUIT_INSTRUCTIONS =
            COMPONENTS.register("circuit_instructions", () -> DataComponentType.<java.util.List<net.industrialnexus.steelworks.logic.LogicCircuit.Instruction>>builder()
                    .persistent(net.industrialnexus.steelworks.logic.LogicCircuit.Instruction.CODEC.listOf())
                    .networkSynchronized(net.industrialnexus.steelworks.logic.LogicCircuit.Instruction.STREAM_CODEC.apply(ByteBufCodecs.list())).build());

    /** A tampa da esteira ({@code DEFAULT_COVER}): o bloco de andaime ou de vidro que vai por cima ao pôr a esteira. */
    public static final RegistryObject<DataComponentType<net.minecraft.world.level.block.Block>> CONVEYOR_COVER = COMPONENTS.register("conveyor_cover",
            () -> DataComponentType.<net.minecraft.world.level.block.Block>builder()
                    .persistent(net.minecraft.core.registries.BuiltInRegistries.BLOCK.byNameCodec())
                    .networkSynchronized(ByteBufCodecs.registry(Registries.BLOCK)).build());

    /** O que uma ferramenta guarda dentro ({@code GENERIC_ITEMS}): a ponta e as melhorias da furadeira. */
    public static final RegistryObject<DataComponentType<net.minecraft.world.item.component.ItemContainerContents>> TOOL_CONTENTS =
            COMPONENTS.register("tool_contents", () -> DataComponentType.<net.minecraft.world.item.component.ItemContainerContents>builder()
                    .persistent(net.minecraft.world.item.component.ItemContainerContents.CODEC)
                    .networkSynchronized(net.minecraft.world.item.component.ItemContainerContents.STREAM_CODEC).cacheEncoding().build());

    /** A soma das melhorias de uma ferramenta ({@code UPGRADE_DATA}). */
    public static final RegistryObject<DataComponentType<net.industrialnexus.steelworks.item.tool.ToolUpgrades>> TOOL_UPGRADES =
            COMPONENTS.register("tool_upgrades", () -> DataComponentType.<net.industrialnexus.steelworks.item.tool.ToolUpgrades>builder()
                    .persistent(net.industrialnexus.steelworks.item.tool.ToolUpgrades.CODEC)
                    .networkSynchronized(net.industrialnexus.steelworks.item.tool.ToolUpgrades.STREAM_CODEC).build());

    /** A furadeira cava um bloco só ({@code DRILL_SINGLEBLOCK}). */
    public static final RegistryObject<DataComponentType<Boolean>> DRILL_SINGLE_BLOCK = COMPONENTS.register("drill_single_block",
            () -> DataComponentType.<Boolean>builder().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());

    /** As qualidades de uma peça ou de um revólver ({@code REVOLVER_PERKS}). */
    public static final RegistryObject<DataComponentType<net.industrialnexus.steelworks.item.RevolverPerks>> REVOLVER_PERKS =
            COMPONENTS.register("revolver_perks", () -> DataComponentType.<net.industrialnexus.steelworks.item.RevolverPerks>builder()
                    .persistent(net.industrialnexus.steelworks.item.RevolverPerks.CODEC)
                    .networkSynchronized(net.industrialnexus.steelworks.item.RevolverPerks.STREAM_CODEC).build());

    /** O tipo do frasco do cartucho de poção: de arremesso ou persistente (sem o componente, o de beber). */
    public static final RegistryObject<DataComponentType<net.industrialnexus.steelworks.item.bullet.PotionBullet.Kind>> POTION_BULLET_KIND =
            COMPONENTS.register("potion_bullet_kind", () -> DataComponentType.<net.industrialnexus.steelworks.item.bullet.PotionBullet.Kind>builder()
                    .persistent(net.industrialnexus.steelworks.item.bullet.PotionBullet.Kind.CODEC)
                    .networkSynchronized(net.industrialnexus.steelworks.item.bullet.PotionBullet.Kind.STREAM_CODEC).build());

    /** O frasco da poção líquida ({@code POTION_BOTTLE_TYPE}): comum, de arremesso ou persistente. */
    public static final RegistryObject<DataComponentType<net.industrialnexus.steelworks.fluid.PotionFluid.BottleType>> POTION_BOTTLE_TYPE =
            COMPONENTS.register("potion_bottle_type", () -> DataComponentType.<net.industrialnexus.steelworks.fluid.PotionFluid.BottleType>builder()
                    .persistent(net.industrialnexus.steelworks.fluid.PotionFluid.BottleType.CODEC)
                    .networkSynchronized(net.industrialnexus.steelworks.fluid.PotionFluid.BottleType.STREAM_CODEC).build());

    /** As esperas do revólver ({@code REVOLVER_COOLDOWN}). */
    public static final RegistryObject<DataComponentType<net.industrialnexus.steelworks.item.RevolverItem.Cooldowns>> REVOLVER_COOLDOWN =
            COMPONENTS.register("revolver_cooldown", () -> DataComponentType.<net.industrialnexus.steelworks.item.RevolverItem.Cooldowns>builder()
                    .persistent(net.industrialnexus.steelworks.item.RevolverItem.Cooldowns.CODEC)
                    .networkSynchronized(net.industrialnexus.steelworks.item.RevolverItem.Cooldowns.STREAM_CODEC).build());

    /** A mochila acumuladora presa no peitoral ({@code CONTAINED_POWERPACK}). */
    public static final RegistryObject<DataComponentType<net.minecraft.world.item.ItemStack>> CONTAINED_POWERPACK =
            COMPONENTS.register("contained_powerpack", () -> DataComponentType.<net.minecraft.world.item.ItemStack>builder()
                    .persistent(net.minecraft.world.item.ItemStack.CODEC)
                    .networkSynchronized(net.minecraft.world.item.ItemStack.STREAM_CODEC).build());

    /** O que o protetor de ouvido abafa e quanto ({@code EARMUFF_DATA}). */
    public static final RegistryObject<DataComponentType<net.industrialnexus.steelworks.item.EarmuffsItem.EarmuffData>> EARMUFF_DATA =
            COMPONENTS.register("earmuff_data", () -> DataComponentType.<net.industrialnexus.steelworks.item.EarmuffsItem.EarmuffData>builder()
                    .persistent(net.industrialnexus.steelworks.item.EarmuffsItem.EarmuffData.CODEC)
                    .networkSynchronized(net.industrialnexus.steelworks.item.EarmuffsItem.EarmuffData.STREAM_CODEC).build());

    /** O protetor de ouvido preso no capacete ({@code CONTAINED_EARMUFF}). */
    public static final RegistryObject<DataComponentType<net.minecraft.world.item.ItemStack>> CONTAINED_EARMUFF =
            COMPONENTS.register("contained_earmuff", () -> DataComponentType.<net.minecraft.world.item.ItemStack>builder()
                    .persistent(net.minecraft.world.item.ItemStack.CODEC)
                    .networkSynchronized(net.minecraft.world.item.ItemStack.STREAM_CODEC).build());

    /** A cor da lâmpada fluorescente ({@code COLOR}). */
    public static final RegistryObject<DataComponentType<net.industrialnexus.steelworks.item.FluorescentTubeItem.Colour>> TUBE_COLOUR =
            COMPONENTS.register("tube_colour", () -> DataComponentType.<net.industrialnexus.steelworks.item.FluorescentTubeItem.Colour>builder()
                    .persistent(net.industrialnexus.steelworks.item.FluorescentTubeItem.Colour.CODEC)
                    .networkSynchronized(net.industrialnexus.steelworks.item.FluorescentTubeItem.Colour.STREAM_CODEC).build());

    /** A lâmpada fluorescente acesa na mão ({@code FLUORESCENT_TUBE_LIT}). */
    public static final RegistryObject<DataComponentType<net.industrialnexus.steelworks.item.FluorescentTubeItem.LitState>> TUBE_LIT =
            COMPONENTS.register("tube_lit", () -> DataComponentType.<net.industrialnexus.steelworks.item.FluorescentTubeItem.LitState>builder()
                    .persistent(net.industrialnexus.steelworks.item.FluorescentTubeItem.LitState.CODEC)
                    .networkSynchronized(net.industrialnexus.steelworks.item.FluorescentTubeItem.LitState.STREAM_CODEC).build());

    /** A configuração da torreta quebrada ({@code TURRET_DATA}). */
    public static final RegistryObject<DataComponentType<net.industrialnexus.steelworks.block.entity.TurretBlockEntity.Config>> TURRET_DATA =
            COMPONENTS.register("turret_data", () -> DataComponentType.<net.industrialnexus.steelworks.block.entity.TurretBlockEntity.Config>builder()
                    .persistent(net.industrialnexus.steelworks.block.entity.TurretBlockEntity.Config.CODEC)
                    .networkSynchronized(net.industrialnexus.steelworks.block.entity.TurretBlockEntity.Config.STREAM_CODEC).build());

    private SWComponents() {}
}
