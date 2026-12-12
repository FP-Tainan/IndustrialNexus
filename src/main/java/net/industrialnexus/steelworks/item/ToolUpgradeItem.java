package net.industrialnexus.steelworks.item;

import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;
import java.util.function.Consumer;

import org.jetbrains.annotations.Nullable;

import net.industrialnexus.steelworks.item.tool.ToolUpgrade;
import net.industrialnexus.steelworks.item.tool.ToolUpgrades;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/**
 * As melhorias de ferramenta do IE ({@code ToolUpgradeItem} e o enum {@code ToolUpgrade}): cada uma diz em que
 * ferramentas entra, quantas cabem na pilha, se pode entrar por cima do que já está e o que soma.
 */
public class ToolUpgradeItem extends Item implements ToolUpgrade {
    /** As do IE, na ordem dele; as das outras ferramentas entram com elas. */
    public enum Kind {
        DRILL_WATERPROOF(Set.of(MiningDrillItem.TYPE), (upgrade, current) -> current.with(ToolUpgrades.WATERPROOF)),
        DRILL_LUBE(Set.of(MiningDrillItem.TYPE, BuzzsawItem.TYPE), (upgrade, current) -> current.with(ToolUpgrades.OILED)),
        DRILL_DAMAGE(Set.of(MiningDrillItem.TYPE), 3, null,
                (upgrade, current) -> current.add(ToolUpgrades.SPEED, upgrade.getCount() * 2.0F).add(ToolUpgrades.DAMAGE, upgrade.getCount())),
        DRILL_FORTUNE(Set.of(MiningDrillItem.TYPE), (upgrade, current) -> current.with(ToolUpgrades.FORTUNE)),
        DRILL_CAPACITY(Set.of(MiningDrillItem.TYPE, ChemthrowerItem.TYPE, BuzzsawItem.TYPE), 1, (upgrade, current) -> !current.has(ToolUpgrades.MULTITANK),
                (upgrade, current) -> current.add(ToolUpgrades.CAPACITY, 2000)),
        // fatia 8i: o bocal focado do lança-químicos
        CHEMTHROWER_FOCUS(Set.of(ChemthrowerItem.TYPE), (upgrade, current) -> current.with(ToolUpgrades.FOCUS)),
        // fatia 8g: as do revólver; a mira serve também ao canhão elétrico (fatia 8h)
        REVOLVER_BAYONET(Set.of(RevolverItem.TYPE), (upgrade, current) -> current.add(ToolUpgrades.MELEE, 6.0F)),
        REVOLVER_MAGAZINE(Set.of(RevolverItem.TYPE), 1, (upgrade, current) -> !current.has(ToolUpgrades.BULLETS),
                (upgrade, current) -> current.add(ToolUpgrades.BULLETS, 6)),
        REVOLVER_ELECTRO(Set.of(RevolverItem.TYPE), (upgrade, current) -> current.with(ToolUpgrades.ELECTRO)),
        RAILGUN_SCOPE(Set.of(RailgunItem.TYPE, RevolverItem.TYPE), (upgrade, current) -> current.with(ToolUpgrades.SCOPE)),
        // fatia 8h: os dissipadores do canhão elétrico (metade do tempo de carga)
        RAILGUN_CAPACITORS(Set.of(RailgunItem.TYPE), (upgrade, current) -> current.add(ToolUpgrades.SPEED, 1.0F)),
        // fatia 8i: o multitanque (três fluidos; não entra com o tanque grande)
        CHEMTHROWER_MULTITANK(Set.of(ChemthrowerItem.TYPE), 1, (upgrade, current) -> !current.has(ToolUpgrades.CAPACITY),
                (upgrade, current) -> current.with(ToolUpgrades.MULTITANK)),
        // fatia 8e: a aljava de lâminas da serra circular
        BUZZSAW_SPAREBLADES(Set.of(BuzzsawItem.TYPE), 1, null, (upgrade, current) -> current.with(ToolUpgrades.SPAREBLADES)),
        // fatia 8l: as da mochila acumuladora; a antena e a bobina disputam o mesmo lugar no alto da mochila
        POWERPACK_ANTENNA(Set.of(PowerpackItem.TYPE), 1, (upgrade, current) -> !current.has(ToolUpgrades.TESLA),
                (upgrade, current) -> current.with(ToolUpgrades.ANTENNA)),
        POWERPACK_INDUCTION(Set.of(PowerpackItem.TYPE), (upgrade, current) -> current.with(ToolUpgrades.INDUCTION)),
        POWERPACK_TESLA(Set.of(PowerpackItem.TYPE), 1, (upgrade, current) -> !current.has(ToolUpgrades.ANTENNA),
                (upgrade, current) -> current.with(ToolUpgrades.TESLA)),
        POWERPACK_MAGNET(Set.of(PowerpackItem.TYPE), (upgrade, current) -> current.set(ToolUpgrades.MAGNET, -1.0F)),
        // fatia 8j: as do gancho
        SKYHOOK_SLOPE(Set.of(SkyhookItem.TYPE), (upgrade, current) -> current.set(ToolUpgrades.SLOPE, 0.5F)),
        SKYHOOK_INSULATION(Set.of(SkyhookItem.TYPE), (upgrade, current) -> current.with(ToolUpgrades.INSULATED)),
        SKYHOOK_MACE(Set.of(SkyhookItem.TYPE), (upgrade, current) -> current.with(ToolUpgrades.MACE)),
        // fatia 8k: as do escudo; o clarão e o choque começam sem recarga, a luva sem casa guardada
        SHIELD_FLASH(Set.of(PlatedShieldItem.TYPE), (upgrade, current) -> current.set(ToolUpgrades.FLASH, 0.0F)),
        SHIELD_SHOCK(Set.of(PlatedShieldItem.TYPE), (upgrade, current) -> current.set(ToolUpgrades.SHOCK, 0.0F)),
        SHIELD_MAGNET(Set.of(PlatedShieldItem.TYPE), (upgrade, current) -> current.set(ToolUpgrades.MAGNET, -1.0F));

        final Set<String> toolset;
        final int stackSize;
        final @Nullable BiPredicate<ItemStack, ToolUpgrades> applyCheck;
        final BiFunction<ItemStack, ToolUpgrades, ToolUpgrades> function;

        Kind(Set<String> toolset, BiFunction<ItemStack, ToolUpgrades, ToolUpgrades> function) {
            this(toolset, 1, null, function);
        }

        Kind(Set<String> toolset, int stackSize, @Nullable BiPredicate<ItemStack, ToolUpgrades> applyCheck,
                BiFunction<ItemStack, ToolUpgrades, ToolUpgrades> function) {
            this.toolset = toolset;
            this.stackSize = stackSize;
            this.applyCheck = applyCheck;
            this.function = function;
        }
    }

    private final Kind kind;

    public ToolUpgradeItem(Kind kind, Item.Properties properties) {
        super(properties.stacksTo(kind.stackSize));
        this.kind = kind;
    }

    public Kind kind() {
        return this.kind;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("desc.industrialnexus.steelworks.flavour." + BuiltInRegistries.ITEM.getKey(this).getPath())
                .withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, context, display, tooltip, flag);
    }

    @Override
    public Set<String> upgradeTypes(ItemStack upgrade) {
        return this.kind.toolset;
    }

    @Override
    public boolean canApplyUpgrades(ToolUpgrades current, ItemStack upgrade) {
        return this.kind.applyCheck == null || this.kind.applyCheck.test(upgrade, current);
    }

    @Override
    public ToolUpgrades applyUpgrades(ToolUpgrades current, ItemStack upgrade) {
        return this.kind.function.apply(upgrade, current);
    }
}
