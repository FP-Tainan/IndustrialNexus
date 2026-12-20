package net.industrialnexus.storage.menu;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.industrialnexus.storage.AdvancedStorage;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** Cliente → servidor: um clique num fluido da grade do terminal, para encher o que está no cursor. */
public record TerminalFluidPayload(int containerId, FluidVariant fluid) implements CustomPacketPayload {
    public static final Type<TerminalFluidPayload> TYPE = new Type<>(AdvancedStorage.id("terminal_fluid"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TerminalFluidPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, TerminalFluidPayload::containerId,
            FluidVariant.PACKET_CODEC, TerminalFluidPayload::fluid,
            TerminalFluidPayload::new);

    public void apply(ServerPlayer player) {
        if (player.containerMenu instanceof TerminalMenu menu && menu.containerId == this.containerId) {
            menu.clickFluid(player, this.fluid);
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
