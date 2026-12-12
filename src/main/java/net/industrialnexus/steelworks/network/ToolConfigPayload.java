package net.industrialnexus.steelworks.network;

import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.item.tool.ConfigurableTool;
import net.industrialnexus.steelworks.menu.WorkbenchMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Uma opção da ferramenta mudada na tela, do cliente para o servidor ({@code MessageBlockEntitySync} da prancheta e
 * {@code MessageMaintenanceKit}): vale para a ferramenta na primeira casa do menu aberto. Sem {@code isFloat} é a
 * caixinha (0 ou 1); com ele, o valor da barra.
 */
public record ToolConfigPayload(int containerId, String key, boolean isFloat, float value) implements CustomPacketPayload {
    public static final Type<ToolConfigPayload> TYPE = new Type<>(Steelworks.id("tool_config"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ToolConfigPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ToolConfigPayload::containerId,
            ByteBufCodecs.stringUtf8(64), ToolConfigPayload::key,
            ByteBufCodecs.BOOL, ToolConfigPayload::isFloat,
            ByteBufCodecs.FLOAT, ToolConfigPayload::value,
            ToolConfigPayload::new);

    /** Menus que ajustam a ferramenta da primeira casa: a prancheta e o kit de manutenção. */
    public interface ConfigMenu {
    }

    public void apply(ServerPlayer player) {
        AbstractContainerMenu menu = player.containerMenu;
        if (menu.containerId != this.containerId || !(menu instanceof ConfigMenu) || !menu.stillValid(player)) return;
        Slot slot = menu.getSlot(0);
        ItemStack stack = slot.getItem();
        if (!(stack.getItem() instanceof ConfigurableTool tool) || !tool.canConfigure(stack)) return;
        tool.applyOption(stack, this.key, this.isFloat ? (Object) this.value : (Object) (this.value != 0.0F));
        slot.setChanged();
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
