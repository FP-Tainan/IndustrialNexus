package net.industrialnexus.machines.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntitySpawnRequest;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Ferramenta de captura ({@code MobImprisonmentToolItem}): clique num mob para guardá-lo (menos jogadores e chefes) e
 * clique num bloco para soltá-lo. O duplicador de mobs e o trocador de aldeão usam o mob guardado.
 */
public class MobImprisonmentToolItem extends Item {
    private static final String ENTITY = "entity";

    public MobImprisonmentToolItem(Properties properties) {
        super(properties);
    }

    public static boolean containsEntity(ItemStack stack) {
        return stack.getItem() instanceof MobImprisonmentToolItem
                && stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().contains(ENTITY);
    }

    private static CompoundTag entityTag(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getCompoundOrEmpty(ENTITY);
    }

    /** Id do mob guardado, como {@code minecraft:villager} ("" se vazia). */
    public static String entityId(ItemStack stack) {
        return containsEntity(stack) ? entityTag(stack).getStringOr("id", "") : "";
    }

    public static Optional<EntityType<?>> entityType(ItemStack stack) {
        Identifier id = Identifier.tryParse(entityId(stack));
        return id == null || !containsEntity(stack) ? Optional.empty() : BuiltInRegistries.ENTITY_TYPE.getOptional(id);
    }

    /** Guarda o mob na ferramenta e tira ele do mundo. */
    public static boolean capture(ItemStack stack, LivingEntity target) {
        if (containsEntity(stack) || target instanceof Player || !target.isAlive() || target instanceof EnderDragon
                || target instanceof WitherBoss || !target.getType().canSerialize()) {
            return false;
        }
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, target.level().registryAccess());
        if (!target.save(output)) return false;
        CompoundTag tag = new CompoundTag();
        tag.put(ENTITY, output.buildResult());
        CustomData.set(DataComponents.CUSTOM_DATA, stack, tag);
        target.discard();
        return true;
    }

    /**
     * Cria o mob guardado, sem pôr no mundo. {@code exact} copia tudo (vida, nome, trocas...); sem ele sai um mob novo
     * da mesma espécie.
     */
    public static @Nullable Entity createEntity(ItemStack stack, Level level, boolean exact) {
        if (!containsEntity(stack)) return null;
        if (exact) {
            ValueInput input = TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), entityTag(stack));
            return EntityType.create(input, level, new EntitySpawnRequest(EntitySpawnReason.LOAD, false)).orElse(null);
        }
        return entityType(stack).<Entity>map(type -> type.create(level, EntitySpawnReason.SPAWNER)).orElse(null);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (containsEntity(stack) || target instanceof Player) return InteractionResult.PASS;
        if (player.level().isClientSide()) return InteractionResult.SUCCESS;
        if (!capture(stack, target)) return InteractionResult.PASS;
        player.swing(hand, net.minecraft.world.item.component.SwingAnimation.DEFAULT, false);
        // no criativo o jogo passa uma cópia: devolve a ferramenta cheia para a mão
        player.setItemInHand(hand, stack);
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        ItemStack stack = context.getItemInHand();
        if (!containsEntity(stack)) return InteractionResult.PASS;
        Level level = context.getLevel();
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        Entity entity = createEntity(stack, level, true);
        if (entity == null) return InteractionResult.FAIL;
        BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
        entity.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.0F, 0.0F);
        stack.remove(DataComponents.CUSTOM_DATA);
        level.addFreshEntity(entity);
        if (entity instanceof Mob mob) mob.playAmbientSound();
        return InteractionResult.SUCCESS;
    }

    @Override
    public Component getName(ItemStack stack) {
        Component base = super.getName(stack);
        return entityType(stack).<Component>map(type -> Component.empty().append(base).append(" (").append(type.getDescription()).append(")"))
                .orElse(base);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        Optional<EntityType<?>> type = entityType(stack);
        if (type.isEmpty()) {
            tooltip.accept(Component.translatable("tooltip.industrialnexus.mob_imprisonment_tool.empty").withStyle(ChatFormatting.GRAY));
            return;
        }
        tooltip.accept(Component.translatable("tooltip.industrialnexus.mob_imprisonment_tool.mob", type.get().getDescription()).withStyle(ChatFormatting.GRAY));
        String health = String.format(Locale.ROOT, "%.1f", entityTag(stack).getFloatOr("Health", 0.0F));
        tooltip.accept(Component.translatable("tooltip.industrialnexus.mob_imprisonment_tool.health", health).withStyle(ChatFormatting.GRAY));
    }
}
