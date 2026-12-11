package net.industrialnexus.nexus.mixin;

import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** O nome posto à mão nos recipientes ({@code BaseContainerBEAccess} do IE): o caixote se renomeia pela tela. */
@Mixin(BaseContainerBlockEntity.class)
public interface BaseContainerBlockEntityAccessor {
    @Accessor("name")
    void industrialnexus$setName(@Nullable Component name);
}
