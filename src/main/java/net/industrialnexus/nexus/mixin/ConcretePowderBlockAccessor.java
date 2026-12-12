package net.industrialnexus.nexus.mixin;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ConcretePowderBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** O concreto em que o pó vira: o lança-químicos com água endurece o pó ({@code ConcretePowderBlockAccess} do IE). */
@Mixin(ConcretePowderBlock.class)
public interface ConcretePowderBlockAccessor {
    @Accessor("concrete")
    Block industrialnexus$concrete();
}
