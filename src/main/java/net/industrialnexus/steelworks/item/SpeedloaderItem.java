package net.industrialnexus.steelworks.item;

import java.util.List;
import java.util.Optional;

import net.industrialnexus.steelworks.item.tool.ToolContents;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * O carregador rápido ({@code SpeedloaderItem}): oito câmaras, cheias na mesma tela do tambor (o clique direito a
 * abre) ou na bancada, com os cartuchos em volta dele. Com o revólver vazio na mão, o disparo troca o tambor todo pelos
 * cartuchos do carregador, numa recarga de 3 segundos.
 */
public class SpeedloaderItem extends Item implements BulletContainer {
    public static final int BULLETS = 8;

    public SpeedloaderItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer serverPlayer) RevolverItem.openCylinder(serverPlayer, hand);
        return InteractionResult.SUCCESS;
    }

    @Override
    public int bulletSlots(ItemStack container) {
        return BULLETS;
    }

    @Override
    public int firstBulletSlot() {
        return 0;
    }

    /** {@code isEmpty}: nenhum cartucho dentro. */
    public static boolean isEmpty(ItemStack speedloader) {
        return ToolContents.items(speedloader).stream().noneMatch(stack -> stack.getItem() instanceof BulletItem);
    }

    /** {@code setContainedItems}: as oito câmaras, na ordem. */
    public static void setBullets(ItemStack speedloader, List<ItemStack> bullets) {
        NonNullList<ItemStack> items = NonNullList.withSize(BULLETS, ItemStack.EMPTY);
        for (int i = 0; i < BULLETS && i < bullets.size(); i++) items.set(i, bullets.get(i).copy());
        ToolContents.setAll(speedloader, items);
    }

    /** O tambor desenhado na dica, como o do revólver ({@code RevolverServerTooltip}). */
    @Override
    public Optional<TooltipComponent> getTooltipImage(ItemStack stack) {
        return Optional.of(new RevolverItem.Cylinder(loadedBullets(stack), BULLETS));
    }
}
