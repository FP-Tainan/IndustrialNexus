package net.industrialnexus.steelworks.block.entity;

import net.industrialnexus.energy.api.EnergySink;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.menu.ResonanzObserverMenu;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Observador ressonante ({@code ChunkLoaderLogic} do IE): com o sinal liberado e ao menos 128 Flux guardados, queima uma
 * folha de papel a cada 60 segundos e segura os chunks num raio de 32 blocos em volta do mestre. Os 128 Flux só saem
 * quando queima a folha: o IE confere o gasto a cada tique e só tira na troca. Sem papel, sem energia ou com sinal,
 * solta os chunks (sem energia ou com sinal, também perde o que restava da folha).
 */
public class ResonanzObserverBlockEntity extends StoneMultiblockBlockEntity implements RedstoneControlled {
    public static final BlockPos MASTER = new BlockPos(1, 2, 1);
    /** A casa que lê o sinal ({@code REDSTONE_POS} do IE): o canto de cerca da frente, ao lado do painel. */
    public static final BlockPos REDSTONE = new BlockPos(0, 1, 2);
    /** Energia pela face de fora da engenharia leve de um lado; papel pela do outro. */
    public static final BlockPos ENERGY = new BlockPos(2, 1, 1);
    public static final BlockPos PAPER_INPUT = new BlockPos(0, 1, 1);
    /** O sensor de sculk calibrado, de onde saem as vibrações da tela. */
    public static final BlockPos CRYSTAL = new BlockPos(1, 3, 1);
    public static final long CAPACITY = Voltages.energy(32_000);
    /** O {@code resonanz_observer_consumption} do IE. */
    public static final int CONSUMPTION = 128;
    /** O {@code resonanz_observer_paper_duration} do IE: 60 segundos por folha. */
    public static final int PAPER_TICKS = 60 * 20;
    /** O {@code resonanz_observer_radius} do IE. */
    public static final int RADIUS = 32;
    public static final TagKey<Item> PAPER = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "paper"));
    public static final int DATA_ENERGY = 0, DATA_REFRESH = 1, DATA_COUNT = 2;

    private long stored;
    private int refreshTimer;
    private boolean redstoneInverted;
    /** Se já se anotou nos chunks depois de carregar: os tíquetes voltam do disco, a conta de quem segura, não. */
    private boolean claimed;
    private final Input input = new Input();

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_ENERGY -> (int) (stored / Voltages.energy(1));
                case DATA_REFRESH -> refreshTimer;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public ResonanzObserverBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.RESONANZ_OBSERVER.get(), pos, state, 1);
    }

    @Override
    public void serverTick() {
        if (!(this.level instanceof ServerLevel server)) return;
        if (!this.claimed) {
            this.claimed = true;
            if (this.refreshTimer > 0) forceChunks(server, true);
        }
        long cost = Voltages.energy(CONSUMPTION);
        if (enabled() && this.stored >= cost) {
            if (this.refreshTimer > 0) this.refreshTimer--;
            if (this.refreshTimer <= 0) {
                ItemStack paper = this.inventory.getItem(0);
                if (!paper.isEmpty()) {
                    paper.shrink(1);
                    this.inventory.setChanged();
                    this.stored -= cost;
                    this.refreshTimer = PAPER_TICKS;
                    forceChunks(server, true);
                } else {
                    forceChunks(server, false);
                }
            }
            setChanged();
        } else if (this.refreshTimer > 0) {
            this.refreshTimer = 0;
            forceChunks(server, false);
            setChanged();
        }
        boolean active = this.refreshTimer > 0;
        if (active != isActive()) setActive(active);
    }

    private void forceChunks(ServerLevel server, boolean add) {
        if (add) ResonanzTickets.hold(server, this.worldPosition, chunks(this.worldPosition));
        else ResonanzTickets.release(server, this.worldPosition);
    }

    /**
     * Os chunks em volta do mestre ({@code getChunks} do IE): do chunk de x − 32 até o anterior ao de x + 32, e o mesmo
     * em z. O fim fica de fora como no IE, então de um lado o raio pode faltar.
     */
    public static List<ChunkPos> chunks(BlockPos master) {
        int minX = SectionPos.blockToSectionCoord(master.getX() - RADIUS), maxX = SectionPos.blockToSectionCoord(master.getX() + RADIUS);
        int minZ = SectionPos.blockToSectionCoord(master.getZ() - RADIUS), maxZ = SectionPos.blockToSectionCoord(master.getZ() + RADIUS);
        List<ChunkPos> chunks = new ArrayList<>();
        for (int x = minX; x < maxX; x++) {
            for (int z = minZ; z < maxZ; z++) chunks.add(new ChunkPos(x, z));
        }
        return chunks;
    }

    /** Um bloco que o observador mantém andando e onde ele está, para a lista da tela. */
    public record Nearby(Component name, List<BlockPos> positions) {
        public static final StreamCodec<RegistryFriendlyByteBuf, Nearby> STREAM_CODEC = StreamCodec.composite(
                ComponentSerialization.STREAM_CODEC, Nearby::name,
                BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list()), Nearby::positions,
                Nearby::new);

        /** {@code getDisplayString}: "3x Fornalha". */
        public String display() {
            return this.positions.size() + "x " + this.name.getString();
        }
    }

    /**
     * Os blocos com tique no servidor nos chunks do observador, fora ele mesmo, juntos por bloco e pela ordem do nome
     * ({@code getNearbyBlockEntities} e {@code ChunkLoaderMenu} do IE). Chunk que não está carregado fica de fora.
     */
    public List<Nearby> nearby() {
        if (!(this.level instanceof ServerLevel server)) return List.of();
        Map<Block, List<BlockPos>> byBlock = new LinkedHashMap<>();
        for (ChunkPos chunk : chunks(this.worldPosition)) {
            LevelChunk loaded = server.getChunkSource().getChunkNow(chunk.x(), chunk.z());
            if (loaded == null) continue;
            for (BlockEntity entity : loaded.getBlockEntities().values()) {
                if (entity.getBlockPos().equals(this.worldPosition) || entity.getBlockState().getTicker(server, entity.getType()) == null) continue;
                byBlock.computeIfAbsent(entity.getBlockState().getBlock(), block -> new ArrayList<>()).add(entity.getBlockPos());
            }
        }
        return byBlock.entrySet().stream()
                .sorted(Comparator.comparing(entry -> entry.getKey().getName().getString()))
                .map(entry -> new Nearby(entry.getKey().getName(), List.copyOf(entry.getValue())))
                .toList();
    }

    public int refreshTimer() {
        return this.refreshTimer;
    }

    public Direction facing() {
        return getBlockState().getValue(net.industrialnexus.steelworks.block.StoneMultiblockBlock.FACING);
    }

    public boolean working() {
        return isActive();
    }

    public ContainerData data() {
        return this.data;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        // o {@code onRemoved} do IE: desmontado, solta os chunks
        if (this.level instanceof ServerLevel server) ResonanzTickets.release(server, this.worldPosition);
        super.preRemoveSideEffects(pos, state);
    }

    // --- redstone ---

    public boolean enabled() {
        return this.level != null && this.redstoneInverted == this.level.hasNeighborSignal(world(REDSTONE));
    }

    @Override
    public boolean isRedstonePart(BlockPos local) {
        return REDSTONE.equals(local);
    }

    @Override
    public boolean redstoneEnables() {
        return this.redstoneInverted;
    }

    @Override
    public void toggleRedstone() {
        this.redstoneInverted = !this.redstoneInverted;
        setChanged();
    }

    // --- energia ---

    public EnergySink energy() {
        return this.input;
    }

    public long storedEnergy() {
        return this.stored;
    }

    public void setStoredEnergy(long energy) {
        this.stored = Math.clamp(energy, 0L, CAPACITY);
        setChanged();
    }

    private final class Input implements EnergySink {
        @Override
        public int nominalVoltage() {
            return Voltages.LOW;
        }

        @Override
        public long powerDemand() {
            return Math.max(0, CAPACITY - stored);
        }

        @Override
        public void receivePower(long power, int voltage) {
            if (power <= 0) return;
            stored += Math.min(power, CAPACITY - stored);
            setChanged();
        }
    }

    // --- papel ---

    @Override
    public boolean canInsert(int slot, ItemStack stack) {
        return stack.is(PAPER);
    }

    @Override
    protected boolean canExtract(int slot) {
        return false;
    }

    /** O papel entra pela tomada do lado e não sai por ela ({@code WrappingItemHandler} só de entrada). */
    public net.fabricmc.fabric.api.transfer.v1.storage.Storage<net.fabricmc.fabric.api.transfer.v1.item.ItemVariant> paperInput() {
        return slots(0);
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new ResonanzObserverMenu(id, inventory, this);
    }

    // --- salvar ---

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putLong("Energy", this.stored);
        output.putInt("RefreshTimer", this.refreshTimer);
        output.putBoolean("RedstoneInverted", this.redstoneInverted);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.stored = Math.clamp(input.getLongOr("Energy", 0L), 0L, CAPACITY);
        this.refreshTimer = input.getIntOr("RefreshTimer", 0);
        this.redstoneInverted = input.getBooleanOr("RedstoneInverted", false);
    }
}
