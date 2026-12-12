package net.industrialnexus.steelworks.item;

import java.util.List;
import java.util.Objects;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.animal.wolf.WolfVariant;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Lobo autômato ({@code RobotWolfItem}): posto no chão, vira um lobo da variante «robot», domado por quem o pôs, sentado,
 * com 50 de vida e 6 de ataque. Não come — comida e ovo não fazem nada nele —; conserta-se com o martelo numa mão e uma
 * chapa de metal na outra, 16 de vida por chapa. A planta dos autômatos sai às vezes do cofre das câmaras do desafio.
 */
public class RobotWolfItem extends Item {
    /** A variante de lobo ({@code RobotWolfItem.REGISTRY_KEY}), nos dados em {@code wolf_variant/robot.json}. */
    public static final ResourceKey<WolfVariant> VARIANT = ResourceKey.create(Registries.WOLF_VARIANT, Steelworks.id("robot"));
    public static final TagKey<Item> HAMMERS = TagKey.create(Registries.ITEM, Steelworks.id("tools/hammers"));
    public static final TagKey<Item> REPAIRS_AUTOMATON = TagKey.create(Registries.ITEM, Steelworks.id("repairs_automaton"));
    /** A planta que o cofre pode dar ({@code loot_modifiers/trial_vault_blueprint}). */
    public static final String BLUEPRINT_CATEGORY = "automatons";
    public static final float VAULT_BLUEPRINT_CHANCE = 0.062F;

    public RobotWolfItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        Player player = ctx.getPlayer();
        if (!(level instanceof ServerLevel serverLevel) || player == null) return InteractionResult.SUCCESS;
        ItemStack stack = ctx.getItemInHand();
        BlockPos target = ctx.getClickedPos();
        Direction face = ctx.getClickedFace();
        BlockPos spawnPos = level.getBlockState(target).getCollisionShape(level, target).isEmpty() ? target : target.relative(face);
        Wolf wolf = EntityTypes.WOLF.spawn(serverLevel, stack, player, spawnPos, EntitySpawnReason.SPAWN_ITEM_USE, true,
                !Objects.equals(target, spawnPos) && face == Direction.UP);
        if (wolf != null) {
            level.registryAccess().lookupOrThrow(Registries.WOLF_VARIANT).get(VARIANT)
                    .ifPresent(variant -> wolf.setComponent(DataComponents.WOLF_VARIANT, variant));
            wolf.tame(player);
            wolf.setOrderedToSit(true);
            wolf.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(6.0);
            wolf.getAttribute(Attributes.MAX_HEALTH).setBaseValue(50.0);
            wolf.setHealth(50.0F);
            stack.shrink(1);
            level.gameEvent(player, GameEvent.ENTITY_PLACE, target);
        }
        return InteractionResult.CONSUME;
    }

    public static boolean isRobot(Wolf wolf) {
        var variant = wolf.get(DataComponents.WOLF_VARIANT);
        return variant != null && variant.is(VARIANT);
    }

    /**
     * {@code onWolfInteract}: vem antes de tudo o que o bicho faria com o item na mão (guia, etiqueta, ovo, comida). Num
     * lobo autômato, comida e ovo não fazem nada; ferido, o martelo e a chapa — em qualquer das mãos — o consertam.
     * Devolve null quando não é com ele, e o lobo segue como de costume (o corante na coleira, a armadura).
     */
    public static @Nullable InteractionResult interact(Mob mob, Player player, InteractionHand hand) {
        if (!(mob instanceof Wolf wolf) || !isRobot(wolf)) return null;
        ItemStack stack = player.getItemInHand(hand);
        if (wolf.isFood(stack) || stack.getItem() instanceof SpawnEggItem) return InteractionResult.SUCCESS;
        if (wolf.getHealth() >= wolf.getMaxHealth()) return null;
        EquipmentSlot hammerSlot, plateSlot;
        if (player.getMainHandItem().is(HAMMERS) && player.getOffhandItem().is(REPAIRS_AUTOMATON)) {
            hammerSlot = EquipmentSlot.MAINHAND;
            plateSlot = EquipmentSlot.OFFHAND;
        } else if (player.getOffhandItem().is(HAMMERS) && player.getMainHandItem().is(REPAIRS_AUTOMATON)) {
            hammerSlot = EquipmentSlot.OFFHAND;
            plateSlot = EquipmentSlot.MAINHAND;
        } else {
            return null;
        }
        wolf.heal(16.0F);
        player.getItemBySlot(hammerSlot).hurtAndBreak(1, player, hammerSlot);
        player.getItemBySlot(plateSlot).consume(1, player);
        player.playSound(SoundEvents.ANVIL_USE);
        return InteractionResult.SUCCESS;
    }

    /**
     * {@code trial_vault_blueprint}: a tabela rolada no lugar de um cofre das câmaras do desafio (a recompensa e o item
     * que ele mostra) ganha, em 6,2% das vezes, a planta dos autômatos. Só no rolar de cima, como os modificadores de
     * saque do NeoForge — as tabelas que a recompensa chama por dentro não ganham chance própria.
     */
    public static void addVaultBlueprint(List<ItemStack> drops, LootContext context) {
        Vec3 origin = context.getOptional(LootContextParams.ORIGIN);
        if (origin == null || !context.getLevel().getBlockState(BlockPos.containing(origin)).is(Blocks.VAULT)) return;
        if (context.getRandom().nextFloat() >= VAULT_BLUEPRINT_CHANCE) return;
        drops.add(BlueprintItem.typed(SWItems.BLUEPRINT.get(), BLUEPRINT_CATEGORY));
    }
}
