package net.industrialnexus.machines.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Corante artificial ({@code ItemArtificalDye}): sai do misturador de corantes e serve como o corante da cor (tem as
 * tags {@code c:dyes/<cor>}). Também tinge ovelhas não tosquiadas.
 */
public class ArtificialDyeItem extends Item {
    private final DyeColor color;

    public ArtificialDyeItem(Properties properties, DyeColor color) {
        super(properties);
        this.color = color;
    }

    public DyeColor color() {
        return this.color;
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof Sheep sheep) || !sheep.isAlive() || sheep.isSheared() || sheep.getColor() == this.color) return InteractionResult.PASS;
        if (!player.level().isClientSide()) {
            sheep.setColor(this.color);
            stack.shrink(1);
        }
        return InteractionResult.SUCCESS;
    }
}
