package net.industrialnexus.steelworks.item;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.ToolboxBlock;
import net.industrialnexus.steelworks.block.entity.CrateBlockEntity;
import net.industrialnexus.steelworks.item.tool.ToolContents;
import net.industrialnexus.steelworks.menu.ToolboxMenu;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.tooltip.BundleTooltip;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * Caixa de ferramentas do engenheiro ({@code ToolboxItem} e {@code ToolboxHandler} do IE): 23 casas guardadas no
 * item, em quatro grupos — comida, ferramentas, fiação e qualquer coisa. Usada na mão, abre; agachado num bloco, vira
 * bloco; com uma pilha na mão, o botão direito em cima dela na tela guarda a pilha no primeiro grupo que a aceita.
 */
public class ToolboxItem extends Item {
    public static final int SLOT_COUNT = 23;
    public static final TagKey<Item> TOOLS = TagKey.create(Registries.ITEM, Steelworks.id("toolbox/tools"));
    public static final TagKey<Item> FOOD = TagKey.create(Registries.ITEM, Steelworks.id("toolbox/food"));
    public static final TagKey<Item> WIRING = TagKey.create(Registries.ITEM, Steelworks.id("toolbox/wiring"));

    public ToolboxItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    // ── o que vai em cada grupo ({@code ToolboxHandler}) ───────────────────────────────────

    /**
     * Ferramenta: a etiqueta ou o que cava como picareta, machado, pá ou enxada, ou corta como tesoura
     * ({@code ItemAbilities.DEFAULT_*_ACTIONS} do NeoForge, aqui pelas etiquetas da 26.4).
     */
    public static boolean isTool(ItemStack stack) {
        return stack.is(TOOLS) || stack.is(ItemTags.PICKAXES) || stack.is(ItemTags.AXES) || stack.is(ItemTags.SHOVELS)
                || stack.is(ItemTags.HOES) || stack.is(ConventionalItemTags.SHEAR_TOOLS);
    }

    public static boolean isFood(ItemStack stack) {
        return stack.has(DataComponents.FOOD) || stack.is(FOOD);
    }

    public static boolean isWiring(ItemStack stack) {
        return stack.is(WIRING);
    }

    /** {@code ToolboxHandler.ToolboxCategory}: as casas de cada grupo, na ordem em que se procura. */
    public enum Category {
        FOOD(0, 2, ToolboxItem::isFood, "food"),
        TOOL(3, 9, ToolboxItem::isTool, "tool"),
        WIRING(10, 15, ToolboxItem::isWiring, "wire"),
        ANY(16, 22, stack -> true, "any");

        private final int[] slots;
        private final Predicate<ItemStack> accepts;
        private final String key;

        Category(int from, int to, Predicate<ItemStack> accepts, String key) {
            this.slots = IntStream.rangeClosed(from, to).toArray();
            this.accepts = accepts;
            this.key = key;
        }

        public int[] slots() {
            return this.slots;
        }

        public boolean accepts(ItemStack stack) {
            return this.accepts.test(stack);
        }

        /** O nome do grupo, cinza na dica da casa vazia. */
        public net.minecraft.network.chat.MutableComponent label() {
            return Component.translatable("desc.industrialnexus.info.toolbox." + this.key);
        }

        public static Category of(int slot) {
            return slot < 3 ? FOOD : slot < 10 ? TOOL : slot < 16 ? WIRING : ANY;
        }
    }

    /** {@code ToolboxMenu.canInsert}: o que cabe num caixote e é do grupo da casa. */
    public static boolean canInsert(ItemStack stack, int slot) {
        return !stack.isEmpty() && CrateBlockEntity.allowed(stack) && Category.of(slot).accepts(stack);
    }

    // ── na mão ──────────────────────────────────────────────────────────────────────────

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer serverPlayer) open(serverPlayer, hand);
        return InteractionResult.SUCCESS;
    }

    public static void open(ServerPlayer player, InteractionHand hand) {
        ItemStack toolbox = player.getItemInHand(hand);
        player.openMenu(new ExtendedMenuProvider<InteractionHand>() {
            @Override
            public InteractionHand getScreenOpeningData(ServerPlayer opener) {
                return hand;
            }

            @Override
            public Component getDisplayName() {
                return toolbox.getHoverName();
            }

            @Override
            public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player opener) {
                return new ToolboxMenu(containerId, inventory, hand);
            }
        });
    }

    /**
     * Agachado, num bloco: a caixa vira bloco ali (ou no vizinho, se o clicado não pode ser trocado), virada para o
     * jogador, com o conteúdo, o nome e os encantamentos do item. Como no IE, não olha se há alguém no lugar.
     */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !player.isShiftKeyDown()) return super.useOn(context);
        BlockPlaceContext place = new BlockPlaceContext(context);
        if (!place.canPlace()) return InteractionResult.FAIL;
        BlockPos pos = place.getClickedPos();
        ItemStack stack = context.getItemInHand();
        if (!player.mayUseItemAt(pos, context.getClickedFace(), stack)) return super.useOn(context);
        Level level = context.getLevel();
        BlockState toolbox = SWBlocks.TOOLBOX_BLOCK.get().defaultBlockState()
                .setValue(ToolboxBlock.FACING, place.getHorizontalDirection().getOpposite());
        if (!level.setBlockAndUpdate(pos, toolbox)) return InteractionResult.FAIL;
        BlockState placed = level.getBlockState(pos);
        if (placed.is(toolbox.getBlock())) {
            if (level.getBlockEntity(pos) instanceof net.industrialnexus.steelworks.block.entity.ToolboxBlockEntity entity) entity.placedFrom(stack);
            placed.getBlock().setPlacedBy(level, pos, placed, player, stack);
            if (player instanceof ServerPlayer serverPlayer) CriteriaTriggers.PLACED_BLOCK.trigger(serverPlayer, pos, stack);
        }
        BlockSoundSet sounds = placed.getSounds(level);
        sounds.placeSound().ifPresent(sound -> level.playSound(player, pos, sound, SoundSource.BLOCKS, (sounds.volume() + 1.0F) / 2.0F, sounds.pitch() * 0.8F));
        level.gameEvent(GameEvent.BLOCK_PLACE, pos, GameEvent.Context.of(player, placed));
        if (!player.getAbilities().instabuild) stack.shrink(1);
        return InteractionResult.SUCCESS;
    }

    // ── na tela ─────────────────────────────────────────────────────────────────────────

    /** Com uma pilha na mão, o botão direito na caixa guarda o que couber no primeiro grupo que aceita a pilha. */
    @Override
    public boolean overrideOtherStackedOnMe(ItemStack toolbox, ItemStack other, Slot slot, ClickAction action, Player player, SlotAccess carried) {
        if (action != ClickAction.SECONDARY || !slot.allowModification(player) || other.isEmpty()) return false;
        int moved = addItem(toolbox, other);
        if (moved > 0) {
            player.playSound(SoundEvents.BUNDLE_INSERT, 0.8F, 0.8F + player.level().getRandom().nextFloat() * 0.4F);
            other.shrink(moved);
        }
        return true;
    }

    /** {@code addItem}: só o primeiro grupo que aceita; devolve quantos entraram. */
    public static int addItem(ItemStack toolbox, ItemStack other) {
        int[] slots = Arrays.stream(Category.values()).filter(category -> category.accepts(other)).map(Category::slots)
                .findFirst().orElse(new int[0]);
        if (slots.length == 0 || !CrateBlockEntity.allowed(other)) return 0;
        NonNullList<ItemStack> items = ToolContents.items(toolbox);
        int remaining = other.getCount();
        for (int slot : slots) {
            ItemStack inSlot = items.get(slot);
            int limit = Math.min(64, other.getMaxStackSize());
            if (inSlot.isEmpty()) {
                int put = Math.min(remaining, limit);
                items.set(slot, other.copyWithCount(put));
                remaining -= put;
            } else if (ItemStack.isSameItemSameComponents(inSlot, other)) {
                int put = Math.min(remaining, Math.min(64, inSlot.getMaxStackSize()) - inSlot.getCount());
                if (put > 0) {
                    inSlot.grow(put);
                    remaining -= put;
                }
            }
            if (remaining <= 0) break;
        }
        int moved = other.getCount() - remaining;
        if (moved > 0) ToolContents.setAll(toolbox, items);
        return moved;
    }

    /** Não vai dentro de outro recipiente (nem de outra caixa). */
    @Override
    public boolean canFitInsideContainerItems() {
        return false;
    }

    /** A dica de bolsa com o que há dentro. */
    @Override
    public Optional<TooltipComponent> getTooltipImage(ItemStack stack) {
        List<ItemStackTemplate> items = ToolContents.items(stack).stream().filter(item -> !item.isEmpty())
                .map(ItemStackTemplate::fromNonEmptyStack).toList();
        return items.isEmpty() ? super.getTooltipImage(stack) : Optional.of(new BundleTooltip(new BundleContents(items)));
    }
}
