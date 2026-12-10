package net.industrialnexus.nexus.mixin;

import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** A idade do item no chão: a esteira do Steelworks a segura enquanto ele anda ({@code ItemAgeAccessor} do IE). */
@Mixin(ItemEntity.class)
public interface ItemEntityAccessor {
    @Accessor("age")
    void industrialnexus$setAge(int age);
}
