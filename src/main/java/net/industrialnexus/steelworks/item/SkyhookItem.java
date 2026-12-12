package net.industrialnexus.steelworks.item;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.industrialnexus.steelworks.entity.SkyhookUserData;
import net.industrialnexus.steelworks.entity.SkylineHelper;
import net.industrialnexus.steelworks.entity.SkylineHook;
import net.industrialnexus.steelworks.item.tool.ToolUpgrades;
import net.industrialnexus.steelworks.item.tool.UpgradeableTool;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.industrialnexus.steelworks.wire.Connection;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/**
 * O gancho do engenheiro ({@code SkyhookItem} do IE): segurando o uso e passando os olhos por um fio, pendura-se nele e
 * corre. Agachado, o uso liga e desliga o limite de velocidade; usado de novo pendurado, solta. Fere como uma espada de
 * pedra; com os ganchos de impacto pesado, quem cai bate como a maça. A empunhadura isolada segura o choque do fio
 * desencapado, pendurado ou segurando o uso.
 */
public class SkyhookItem extends Item implements UpgradeableTool, ElectricEquipment {
    public static final String TYPE = "SKYHOOK";
    public static final int USE_DURATION = 72_000;

    public SkyhookItem(Properties properties) {
        super(properties.stacksTo(1).attributes(ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID, 5.0, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_ID, -2.4, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .build()));
    }

    // ── prancheta ────────────────────────────────────────────────────────────────────────────

    @Override
    public String upgradeType() {
        return TYPE;
    }

    @Override
    public int toolSlots() {
        return 2;
    }

    @Override
    public List<Spec> workbenchSlots(ItemStack tool) {
        return List.of(new Spec(102, 42, stack -> true, TYPE), new Spec(102, 22, stack -> true, TYPE));
    }

    // ── limite de velocidade ─────────────────────────────────────────────────────────────────

    public static boolean shouldLimitSpeed(ItemStack stack) {
        return stack.getOrDefault(SWComponents.SKYHOOK_SPEED_LIMIT.get(), false);
    }

    public static void setLimitSpeed(ItemStack stack, boolean limit) {
        stack.set(SWComponents.SKYHOOK_SPEED_LIMIT.get(), limit);
    }

    /** Troca o limite e devolve o novo. */
    public static boolean toggleSpeedLimit(ItemStack stack) {
        boolean limit = !shouldLimitSpeed(stack);
        setLimitSpeed(stack, limit);
        return limit;
    }

    /** O multiplicador da inclinação: 1, ou 0,5 com o motor de alto torque. */
    public static float slopeModifier(ItemStack stack) {
        ToolUpgrades upgrades = UpgradeableTool.upgrades(stack);
        return Math.max(upgrades.has(ToolUpgrades.SLOPE) ? upgrades.getFloat(ToolUpgrades.SLOPE) : 1.0F, 0.5F);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("desc.industrialnexus.steelworks.flavour.skyhook").withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable(shouldLimitSpeed(stack) ? "desc.industrialnexus.steelworks.flavour.skyhook.speedLimit"
                : "desc.industrialnexus.steelworks.flavour.skyhook.noLimit").withStyle(ChatFormatting.GRAY));
    }

    // ── o golpe da maça ──────────────────────────────────────────────────────────────────────

    private static boolean canSmash(LivingEntity entity) {
        return entity.fallDistance > 1.5 && !entity.isFallFlying()
                && UpgradeableTool.upgrades(entity.getMainHandItem()).has(ToolUpgrades.MACE);
    }

    /** A maça de 2024: 4 por bloco até 3, 2 por bloco até 8, e 1 por bloco dali em diante. */
    @Override
    public float getAttackDamageBonus(Entity target, float damage, DamageSource source) {
        if (source.getDirectEntity() instanceof LivingEntity attacker && canSmash(attacker)) {
            float fallDistance = (float) attacker.fallDistance;
            if (fallDistance <= 3.0F) return 4.0F * fallDistance;
            if (fallDistance <= 8.0F) return 12.0F + 2.0F * (fallDistance - 3.0F);
            return 22.0F + fallDistance - 8.0F;
        }
        return 0.0F;
    }

    @Override
    public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (canSmash(attacker)) attacker.resetFallDistance();
    }

    // ── o uso ────────────────────────────────────────────────────────────────────────────────

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(stack)) return InteractionResult.PASS;
        if (player.isShiftKeyDown()) {
            boolean limit = toggleSpeedLimit(stack);
            player.sendOverlayMessage(Component.translatable(limit ? "chat.industrialnexus.steelworks.skyhook_limited"
                    : "chat.industrialnexus.steelworks.skyhook_unlimited"));
        } else {
            SkyhookUserData data = SkyhookUserData.of(player);
            if (data.hook != null && !level.isClientSide()) {
                data.dismount();
            } else {
                data.startHolding();
                player.startUsingItem(hand);
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** Segurando o uso: o fio que os olhos cruzarem pendura o jogador. */
    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
        SkyhookUserData data = SkyhookUserData.of(user);
        if (data.status() == SkyhookUserData.Status.HOLDING_CONNECTING && level instanceof ServerLevel server) {
            Connection connection = SkylineHelper.connectionMovedThrough(server, user);
            if (connection != null) {
                SkylineHelper.spawnHook(user, connection, user.getUsedItemHand(), shouldLimitSpeed(stack), slopeModifier(stack));
            }
        }
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity user, int remaining) {
        if (!level.isClientSide()) SkyhookUserData.of(user).release();
        return false;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return USE_DURATION;
    }

    /** A empunhadura isolada: o choque do fio não passa a quem vai pendurado ou segura o uso. */
    @Override
    public void onStrike(ItemStack equipped, EquipmentSlot slot, LivingEntity owner, Map<String, Object> cache, Strike strike) {
        if (strike.hurts && strike.wire && UpgradeableTool.upgrades(equipped).has(ToolUpgrades.INSULATED)
                && (owner.getVehicle() instanceof SkylineHook || owner.isUsingItem())) {
            strike.damage = 0.0F;
        }
    }
}
