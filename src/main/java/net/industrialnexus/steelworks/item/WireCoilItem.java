package net.industrialnexus.steelworks.item;

import net.industrialnexus.steelworks.registry.SWComponents;
import net.industrialnexus.steelworks.wire.CatenaryTracer;
import net.industrialnexus.steelworks.wire.Connection;
import net.industrialnexus.steelworks.wire.ConnectionPoint;
import net.industrialnexus.steelworks.wire.WireConnectable;
import net.industrialnexus.steelworks.wire.WireLink;
import net.industrialnexus.steelworks.wire.WireNetwork;
import net.industrialnexus.steelworks.wire.WireType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Rolo de fio ({@code WireCoilItem} do IE): o primeiro clique num conector guarda a ponta no rolo; o segundo, em outro
 * conector, estica o fio se o tipo servir, se couber no comprimento, se não houver já um fio ali e se nada barrar a
 * curva. Cada fio gasta um rolo (no criativo, nenhum).
 */
public class WireCoilItem extends Item {
    private final WireType type;

    public WireCoilItem(WireType type, Properties properties) {
        super(properties);
        this.type = type;
    }

    public WireType type() {
        return this.type;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        if (this.type.category() == WireType.Category.REDSTONE) {
            tooltip.accept(Component.translatable("desc.industrialnexus.wire.redstone").withStyle(ChatFormatting.GRAY));
            tooltip.accept(Component.translatable("desc.industrialnexus.wire.construction1").withStyle(ChatFormatting.GRAY));
        } else if (this.type.category() == WireType.Category.STRUCTURE) {
            tooltip.accept(Component.translatable("desc.industrialnexus.wire.construction0").withStyle(ChatFormatting.GRAY));
            tooltip.accept(Component.translatable("desc.industrialnexus.wire.construction1").withStyle(ChatFormatting.GRAY));
        }
        WireLink link = stack.get(SWComponents.WIRE_LINK.get());
        if (link != null) {
            String dimension = link.dimension().identifier().getPath();
            if (dimension.toLowerCase(Locale.ROOT).startsWith("the_")) dimension = dimension.substring(4);
            BlockPos pos = link.point().pos();
            tooltip.accept(Component.translatable("desc.industrialnexus.wire.attached_to", pos.getX(), pos.getY(), pos.getZ(), camelCase(dimension)));
        }
    }

    private static String camelCase(String path) {
        StringBuilder out = new StringBuilder();
        for (String part : path.split("_")) {
            if (part.isEmpty()) continue;
            out.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return out.toString();
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        BlockPos pos = context.getClickedPos();
        WireConnectable here = player == null ? null : WireConnectable.find(level, pos);
        if (here == null) return InteractionResult.PASS;
        ItemStack stack = context.getItemInHand();
        Vec3 hit = context.getClickLocation().subtract(Vec3.atLowerCornerOf(pos));
        ConnectionPoint pointHere = here.targetPoint(pos, hit, this.type);
        WireNetwork network = level instanceof ServerLevel server ? WireNetwork.get(server) : null;
        if (pointHere == null || !here.canConnect(pointHere, this.type, network == null ? 0 : network.at(pointHere).size())) {
            if (!level.isClientSide()) player.sendOverlayMessage(Component.translatable("chat.industrialnexus.wire.wrong_cable"));
            return InteractionResult.FAIL;
        }
        if (network == null) return InteractionResult.SUCCESS;

        WireLink link = stack.get(SWComponents.WIRE_LINK.get());
        if (link == null) {
            stack.set(SWComponents.WIRE_LINK.get(), new WireLink(pointHere, level.dimension()));
            return InteractionResult.SUCCESS;
        }
        String warning = connect(level, network, player, stack, link, pointHere, here);
        if (warning != null) player.sendOverlayMessage(Component.translatable("chat.industrialnexus.wire." + warning));
        stack.remove(SWComponents.WIRE_LINK.get());
        return InteractionResult.SUCCESS;
    }

    /** Estica o fio da ponta guardada até {@code pointHere}; devolve o aviso, ou {@code null} se deu certo. */
    private String connect(Level level, WireNetwork network, Player player, ItemStack stack, WireLink link,
                           ConnectionPoint pointHere, WireConnectable here) {
        ConnectionPoint pointThere = link.point();
        BlockPos posThere = pointThere.pos();
        int distanceSq = (int) Math.ceil(posThere.distSqr(pointHere.pos()));
        int maxLength = this.type.maxLength();
        if (!link.dimension().equals(level.dimension())) return "wrong_dimension";
        if (posThere.equals(pointHere.pos())) return "same_connection";
        if (distanceSq > maxLength * maxLength) return "too_far";
        BlockEntity entityThere = level.isLoaded(posThere) ? level.getBlockEntity(posThere) : null;
        if (!(entityThere instanceof WireConnectable there)
                || !there.canConnect(pointThere, this.type, network.at(pointThere).size())) return "invalid_point";
        if (network.connected(pointHere, pointThere)) return "connection_exists";

        Connection connection = new Connection(this.type, pointHere, pointThere,
                here.connectionOffset(pointHere, pointThere, this.type), there.connectionOffset(pointThere, pointHere, this.type));
        Set<BlockPos> ignored = new HashSet<>(here.wireIgnored(pointHere));
        ignored.addAll(there.wireIgnored(pointThere));
        if (!CatenaryTracer.obstructions(level, connection, ignored).isEmpty()) return "cant_see";
        network.add(connection);
        if (!player.hasInfiniteMaterials()) stack.shrink(1);
        return null;
    }
}
