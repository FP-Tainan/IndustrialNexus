package net.industrialnexus.steelworks.item;

import net.industrialnexus.steelworks.item.tool.ToolContents;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;

/**
 * O que guarda cartuchos em câmaras e abre a tela do tambor ({@code IBulletContainer} do IE): o revólver e o
 * carregador rápido. As câmaras moram no conteúdo do item, a partir de {@link #firstBulletSlot()}.
 */
public interface BulletContainer {
    /** Quantas câmaras há. */
    int bulletSlots(ItemStack container);

    /** A casa do conteúdo onde fica a primeira câmara (no revólver, depois das duas de melhoria). */
    int firstBulletSlot();

    /** As câmaras, a partir da primeira. */
    default NonNullList<ItemStack> loadedBullets(ItemStack container) {
        NonNullList<ItemStack> all = ToolContents.items(container);
        NonNullList<ItemStack> bullets = NonNullList.withSize(bulletSlots(container), ItemStack.EMPTY);
        for (int i = 0; i < bullets.size() && firstBulletSlot() + i < all.size(); i++) bullets.set(i, all.get(firstBulletSlot() + i));
        return bullets;
    }
}
