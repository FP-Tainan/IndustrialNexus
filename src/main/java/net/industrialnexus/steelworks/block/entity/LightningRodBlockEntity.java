package net.industrialnexus.steelworks.block.entity;

import net.industrialnexus.energy.api.EnergySource;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Para-raios ({@code LightningRodLogic} do IE): uma torre de cercas de aço em cima da bobina do meio, com só ar acima
 * dela, faz a estrutura levar raios em tempo de chuva. A cada 128 ticks de tempestade (ou de chuva, uma vez em dez) a
 * chance de um raio cresce com a altura da torre, o número de cercas da rede no topo e a altura da estrutura no mundo;
 * o raio cai numa das cercas e enche o para-raios com 16 milhões de Flux, que ele entrega pelos meios dos quatro lados
 * da camada do meio, em alta tensão, a quem estiver encostado (capacitores, de preferência).
 */
public class LightningRodBlockEntity extends StoneMultiblockBlockEntity {
    public static final BlockPos MASTER = new BlockPos(1, 1, 1);
    /** {@code lightning_output}: o que um raio dá. */
    public static final long STRIKE = Voltages.energy(16_000_000);
    /** As cercas que a busca no topo visita, no máximo. */
    private static final int MAX_NET = 256;
    private final Output output = new Output();
    private long stored;
    /** Refeita a cada 256 ticks ({@code fenceNet = null}). */
    private @Nullable FenceNet fences;

    /** A torre: quantas cercas de pé em cima da bobina e todas as cercas ligadas a partir da última. */
    public record FenceNet(int height, List<BlockPos> fences) {
        static final FenceNet INVALID = new FenceNet(0, List.of());

        public boolean valid() {
            return !this.fences.isEmpty();
        }
    }

    public LightningRodBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.LIGHTNING_ROD.get(), pos, state, 0);
    }

    @Override
    public void serverTick() {
        if (!(this.level instanceof ServerLevel server)) return;
        long time = server.getGameTime();
        if (time % 256 == 0) this.fences = null;
        if (this.fences == null) this.fences = fenceNet(server, this.worldPosition);
        if (this.fences.valid() && time % 128 == 0
                && (server.isThundering() || server.isRaining() && server.getRandom().nextInt(10) == 0)) {
            BlockPos at = strikePosition(server);
            if (at != null) strike(server, at);
        }
    }

    /**
     * {@code getAbsoluteStrikePosition}: com {@code i} = altura + cercas da rede e {@code y} a altura da casa de baixo
     * da estrutura, o raio cai com chance {@code i·(y + i) / (4096·altura do mundo)}, numa cerca qualquer da rede.
     */
    private @Nullable BlockPos strikePosition(ServerLevel level) {
        FenceNet net = this.fences;
        if (net == null || !net.valid()) return null;
        int i = net.height() + net.fences().size();
        int originY = this.worldPosition.getY() - MASTER.getY();
        int worldHeight = level.getMaxY() + 1;
        if (level.getRandom().nextInt(4096 * worldHeight) >= i * (originY + i)) return null;
        return net.fences().get(level.getRandom().nextInt(net.fences().size()));
    }

    /** O raio cai na cerca {@code at}: só de efeito, e o para-raios fica cheio. Público para as provas e a cena. */
    public void strike(ServerLevel level, BlockPos at) {
        this.stored = STRIKE;
        setChanged();
        LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
        if (bolt == null) return;
        bolt.snapTo(Vec3.atBottomCenterOf(at));
        bolt.setVisualOnly(true);
        level.addFreshEntity(bolt);
    }

    /**
     * {@code getFenceNet}: de duas casas acima do mestre para cima, cercas de aço seguidas e depois só ar até o teto do
     * mundo (qualquer outra coisa invalida); da última cerca, as cercas ligadas para os lados e para cima, até 256.
     */
    public static FenceNet fenceNet(Level level, BlockPos master) {
        int height = 0;
        boolean broken = false;
        BlockPos last = null;
        for (int y = master.getY() + 2; y < level.getMaxY(); y++) {
            BlockPos pos = new BlockPos(master.getX(), y, master.getZ());
            if (!broken && isFence(level, pos)) {
                height++;
                last = pos;
            } else {
                if (!level.isEmptyBlock(pos)) return FenceNet.INVALID;
                broken = true;
            }
        }
        if (last == null) return FenceNet.INVALID;
        List<BlockPos> open = new ArrayList<>(), closed = new ArrayList<>();
        open.add(last);
        while (!open.isEmpty() && closed.size() < MAX_NET) {
            BlockPos next = open.removeFirst();
            if (closed.contains(next) || !isFence(level, next)) continue;
            closed.add(next);
            for (Direction dir : new Direction[]{Direction.WEST, Direction.EAST, Direction.NORTH, Direction.SOUTH, Direction.UP}) {
                open.add(next.relative(dir));
            }
        }
        return new FenceNet(height, List.copyOf(closed));
    }

    private static boolean isFence(Level level, BlockPos pos) {
        return level.getBlockState(pos).is(SWBlocks.STEEL_FENCE.get());
    }

    public FenceNet fences() {
        if (this.fences == null && this.level != null) this.fences = fenceNet(this.level, this.worldPosition);
        return this.fences == null ? FenceNet.INVALID : this.fences;
    }

    // --- energia ---

    /** A fonte que os meios dos lados da camada do meio mostram. */
    public EnergySource energy() {
        return this.output;
    }

    public long storedEnergy() {
        return this.stored;
    }

    private final class Output implements EnergySource {
        @Override
        public int outputVoltage() {
            return Voltages.HIGH;
        }

        @Override
        public long availablePower() {
            return stored;
        }

        @Override
        public void drawPower(long drawn) {
            if (drawn <= 0) return;
            stored = Math.max(0, stored - drawn);
            setChanged();
        }
    }

    // --- sem tela, sem inventário ---

    @Override
    public boolean hasMenu() {
        return false;
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return null;
    }

    @Override
    public boolean canInsert(int slot, ItemStack stack) {
        return false;
    }

    @Override
    protected boolean canExtract(int slot) {
        return false;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putLong("Energy", this.stored);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.stored = Math.clamp(input.getLongOr("Energy", 0L), 0L, STRIKE);
    }
}
