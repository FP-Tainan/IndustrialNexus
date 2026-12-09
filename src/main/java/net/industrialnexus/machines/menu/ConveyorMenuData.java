package net.industrialnexus.machines.menu;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.codec.StreamCodec;

/** O que o cliente recebe ao abrir a GUI de um upgrade de esteira: onde está a esteira e qual lado. */
public record ConveyorMenuData(BlockPos pos, Direction side) {
    public static final StreamCodec<ByteBuf, ConveyorMenuData> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, ConveyorMenuData::pos, Direction.STREAM_CODEC, ConveyorMenuData::side, ConveyorMenuData::new);
}
