package net.industrialnexus.steelworks.wire;

import net.industrialnexus.energy.api.EnergyNode;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Bloco onde fios prendem ({@code IImmersiveConnectable} do IE): conectores, relés e transformadores. Fica no block
 * entity; num bloco de várias casas, no da casa mestre ({@link Part}).
 */
public interface WireConnectable {
    /** O ponto que o rolo usa ao clicar em {@code hit} (relativo a {@code pos}, a casa clicada), ou {@code null}. */
    @Nullable ConnectionPoint targetPoint(BlockPos pos, Vec3 hit, WireType type);

    /** Se o ponto aceita mais este fio ({@code canConnectCable}): o tipo certo e lugar para mais um. */
    boolean canConnect(ConnectionPoint point, WireType type, int existing);

    /** Onde o fio prende no bloco, relativo ao canto ({@code getConnectionOffset}). */
    Vec3 connectionOffset(ConnectionPoint here, ConnectionPoint other, WireType type);

    /** O nó do Craft Energy deste ponto, ou {@code null} se ele não leva energia. */
    @Nullable EnergyNode wireNode(int index);

    /** A casa em que o nó do ponto fica na rede do Craft Energy (a do ponto, salvo no transformador). */
    default BlockPos wireNodePos(ConnectionPoint point) {
        return point.pos();
    }

    /** Casas que o fio deste ponto pode atravessar sem contar como obstrução ({@code getIgnored}). */
    default Set<BlockPos> wireIgnored(ConnectionPoint point) {
        return Set.of(point.pos());
    }

    /**
     * Ligações por dentro do bloco a partir do nó do ponto {@code point} ({@code getInternalConnections}): o disjuntor
     * ligado toca o nó do outro ponto. O nó do outro lado vai com a casa em que fica na rede.
     */
    default void internalLinks(ConnectionPoint point, BiConsumer<BlockPos, EnergyNode> out) {
    }

    /**
     * Pontos deste bloco que {@code point} toca por dentro, para a rede de redstone ({@code getInternalConnections} na
     * {@code LocalWireNetwork}): o disjuntor ligado une as duas pontas.
     */
    default void internalPoints(ConnectionPoint point, Consumer<ConnectionPoint> out) {
    }

    /** Um fio foi posto ou tirado num ponto deste bloco (só no servidor). */
    default void wiresChanged() {
    }

    /** Bloco de várias casas: os fios prendem no block entity da casa mestre. */
    interface Part {
        BlockPos wireMaster(BlockPos pos, BlockState state);

        /** Com o nível, para o bloco que guarda a casa no block entity (o isolador de passagem). */
        default BlockPos wireMaster(net.minecraft.world.level.BlockGetter level, BlockPos pos, BlockState state) {
            return wireMaster(pos, state);
        }
    }

    /** O conectável da casa {@code pos}, indo à casa mestre se o bloco tiver várias. */
    static @Nullable WireConnectable find(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof Part part) pos = part.wireMaster(level, pos, state);
        return level.getBlockEntity(pos) instanceof WireConnectable connectable ? connectable : null;
    }
}
