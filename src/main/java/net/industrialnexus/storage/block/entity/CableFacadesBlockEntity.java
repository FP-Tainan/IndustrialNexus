package net.industrialnexus.storage.block.entity;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.industrialnexus.buildcraft.transport.plug.FacadeItem;
import net.industrialnexus.machines.machine.MachineBlockEntity;
import net.industrialnexus.machines.machine.MachineHost;
import net.industrialnexus.storage.block.BusBlock;
import net.industrialnexus.storage.block.PartShapes;
import net.industrialnexus.storage.block.StorageTerminalBlock;
import net.industrialnexus.storage.menu.PartFacePayload;
import net.industrialnexus.storage.network.StorageNetworks;
import net.industrialnexus.storage.registry.ASBlockEntities;
import net.industrialnexus.storage.registry.ASBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * O que um cabo de dados carrega nas faces. Todo cabo tem esta entidade; vazia, não faz nada.
 *
 * <p><b>Fachadas:</b> uma placa fina por face com a aparência de um bloco. Não atrapalham a rede.
 *
 * <p><b>Peças:</b> barramentos, planos e terminais presos a uma face, apontando para o bloco vizinho. Cada peça é o
 * block entity de sempre daquele aparelho, só que guardado aqui em vez de num bloco só dele: tem o estado do bloco da
 * peça (com a frente na face), é salvo junto com o cabo e roda a cada tique. É assim que duas ou mais peças dividem o
 * mesmo bloco. Uma face tem fachada ou peça, não as duas.
 */
public class CableFacadesBlockEntity extends BlockEntity implements MachineHost {
    /** No cliente: a face da peça cuja tela o servidor acabou de mandar abrir, por posição. */
    public static final Map<BlockPos, Direction> CLIENT_FACE = new ConcurrentHashMap<>();

    private record Part(BlockState state, BlockEntity entity) {}

    private final Map<Direction, BlockState> looks = new EnumMap<>(Direction.class);
    private final Map<Direction, Part> parts = new EnumMap<>(Direction.class);
    /** Lidas do disco antes de o mundo existir: viram peças em {@link #setLevel}. */
    private final Map<Direction, BlockState> loadedStates = new EnumMap<>(Direction.class);
    private final Map<Direction, CompoundTag> loadedData = new EnumMap<>(Direction.class);

    public CableFacadesBlockEntity(BlockPos pos, BlockState state) {
        super(ASBlockEntities.CABLE_FACADES.get(), pos, state);
    }

    // ── fachadas ─────────────────────────────────────────────────────────

    public @Nullable BlockState look(Direction face) {
        return this.looks.get(face);
    }

    /** Sem fachada e sem peça. */
    public boolean isEmpty() {
        return this.looks.isEmpty() && this.parts.isEmpty();
    }

    /** Põe uma fachada na face; falso se a face já tem fachada ou peça. */
    public boolean attach(Direction face, BlockState look) {
        if (this.looks.containsKey(face) || this.parts.containsKey(face)) return false;
        this.looks.put(face, look);
        sync();
        return true;
    }

    /** Tira a fachada da face e devolve a aparência dela, ou nulo se não tinha. */
    public @Nullable BlockState remove(Direction face) {
        BlockState look = this.looks.remove(face);
        if (look != null) sync();
        return look;
    }

    // ── peças ────────────────────────────────────────────────────────────

    /** Que blocos podem virar peça de cabo. */
    public static boolean hostable(Block block) {
        return block == ASBlocks.IMPORT_BUS.get() || block == ASBlocks.EXPORT_BUS.get() || block == ASBlocks.STORAGE_BUS.get()
                || block == ASBlocks.FLUID_IMPORT_BUS.get() || block == ASBlocks.FLUID_EXPORT_BUS.get()
                || block == ASBlocks.PLACEMENT_PLANE.get() || block == ASBlocks.BREAKING_PLANE.get()
                || block == ASBlocks.STORAGE_TERMINAL.get() || block == ASBlocks.CRAFTING_TERMINAL.get();
    }

    /** O estado da peça com a frente na face, ou nulo se o bloco não serve ali (terminal não vai em cima nem embaixo). */
    public static @Nullable BlockState partState(Block block, Direction face) {
        if (!hostable(block)) return null;
        if (block instanceof StorageTerminalBlock) {
            return face.getAxis().isVertical() ? null : block.defaultBlockState().setValue(StorageTerminalBlock.FACING, face);
        }
        return block.defaultBlockState().setValue(BusBlock.FACING, face);
    }

    /** O block entity do tipo pedido nesta posição: o do próprio bloco ou o de uma peça presa ao cabo dali. */
    public static <T> @Nullable T find(Level level, BlockPos pos, Class<T> type) {
        BlockEntity found = level.getBlockEntity(pos);
        if (type.isInstance(found)) return type.cast(found);
        return found instanceof CableFacadesBlockEntity host ? host.partOf(type) : null;
    }

    public int partCount() {
        return this.parts.size();
    }

    public @Nullable BlockState partState(Direction face) {
        Part part = this.parts.get(face);
        return part == null ? null : part.state();
    }

    public @Nullable BlockEntity part(Direction face) {
        Part part = this.parts.get(face);
        return part == null ? null : part.entity();
    }

    public <T> @Nullable T partOf(Class<T> type) {
        for (Part part : this.parts.values()) if (type.isInstance(part.entity())) return type.cast(part.entity());
        return null;
    }

    public <T> List<T> partsOf(Class<T> type) {
        List<T> found = new ArrayList<>();
        for (Part part : this.parts.values()) if (type.isInstance(part.entity())) found.add(type.cast(part.entity()));
        return found;
    }

    /** A face da peça em que o clique pegou, ou nulo se pegou no cabo. */
    public @Nullable Direction partAt(Vec3 hit) {
        Vec3 local = hit.subtract(this.worldPosition.getX(), this.worldPosition.getY(), this.worldPosition.getZ());
        for (Direction face : this.parts.keySet()) {
            if (PartShapes.plate(face).bounds().inflate(0.01).contains(local)) return face;
        }
        return null;
    }

    private Part create(BlockState state) {
        BlockEntity entity = ((EntityBlock) state.getBlock()).newBlockEntity(this.worldPosition, state);
        if (this.level != null) entity.setLevel(this.level);
        return new Part(state, entity);
    }

    /** Prende uma peça na face; falso se a face já tem peça ou fachada. */
    public boolean attachPart(Direction face, BlockState state) {
        if (this.parts.containsKey(face) || this.looks.containsKey(face)) return false;
        this.parts.put(face, create(state));
        partsChanged();
        return true;
    }

    /** Solta a peça da face: o que ela guardava cai, e ela mesma cai como item. Falso se não tinha. */
    public boolean removePart(Direction face) {
        Part part = this.parts.remove(face);
        if (part == null) return false;
        drop(part);
        partsChanged();
        return true;
    }

    private void drop(Part part) {
        part.entity().preRemoveSideEffects(this.worldPosition, part.state());
        part.entity().setRemoved();
        if (this.level != null) Block.popResource(this.level, this.worldPosition, new ItemStack(part.state().getBlock()));
    }

    private void partsChanged() {
        sync();
        if (this.level != null && !this.level.isClientSide()) StorageNetworks.changed(this.level);
    }

    /** Um tique de servidor para cada peça que é máquina. */
    public void tickParts() {
        if (this.parts.isEmpty()) return;
        for (Part part : this.parts.values()) {
            if (part.entity() instanceof MachineBlockEntity machine) machine.serverTick();
        }
    }

    /** Abre para o jogador a tela da peça da face. */
    public void openPart(Direction face, ServerPlayer player) {
        Part part = this.parts.get(face);
        if (part == null) return;
        if (part.entity() instanceof MachineBlockEntity machine) {
            ServerPlayNetworking.send(player, new PartFacePayload(this.worldPosition, face.get3DDataValue()));
            player.openMenu(machine);
        } else if (part.state().getBlock() instanceof StorageTerminalBlock terminal) {
            terminal.open(player, this.worldPosition);
        }
    }

    /** No cliente: a máquina da face que o servidor avisou; sem aviso, a primeira que houver. */
    @Override
    public MachineBlockEntity hostedMachine() {
        Direction face = CLIENT_FACE.get(this.worldPosition);
        if (face != null && part(face) instanceof MachineBlockEntity machine) return machine;
        return partOf(MachineBlockEntity.class);
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        materialize();
    }

    /** As peças lidas do disco viram block entities de verdade assim que há um mundo para elas. */
    private void materialize() {
        if (this.level == null || this.loadedStates.isEmpty()) return;
        for (Map.Entry<Direction, BlockState> entry : this.loadedStates.entrySet()) {
            if (!(entry.getValue().getBlock() instanceof EntityBlock)) continue;
            Part part = create(entry.getValue());
            CompoundTag data = this.loadedData.get(entry.getKey());
            if (data != null) part.entity().loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, this.level.registryAccess(), data));
            this.parts.put(entry.getKey(), part);
        }
        this.loadedStates.clear();
        this.loadedData.clear();
    }

    private void sync() {
        setChanged();
        if (this.level != null) this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), 3);
    }

    /** Quebrado o cabo, as fachadas e as peças caem como itens. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level == null) return;
        for (BlockState look : this.looks.values()) Block.popResource(this.level, pos, FacadeItem.stack(look, false));
        this.looks.clear();
        for (Part part : this.parts.values()) drop(part);
        this.parts.clear();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        for (Direction face : Direction.values()) {
            BlockState look = this.looks.get(face);
            if (look != null) output.store("facade_" + face.getName(), BlockState.CODEC, look);
            Part part = this.parts.get(face);
            if (part != null) {
                output.store("part_" + face.getName(), BlockState.CODEC, part.state());
                if (this.level != null) output.store("part_data_" + face.getName(), CompoundTag.CODEC, part.entity().saveWithoutMetadata(this.level.registryAccess()));
            } else if (this.loadedStates.containsKey(face)) {
                output.store("part_" + face.getName(), BlockState.CODEC, this.loadedStates.get(face));
                if (this.loadedData.containsKey(face)) output.store("part_data_" + face.getName(), CompoundTag.CODEC, this.loadedData.get(face));
            }
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.looks.clear();
        this.loadedStates.clear();
        this.loadedData.clear();
        Map<Direction, Part> before = new EnumMap<>(this.parts);
        this.parts.clear();
        for (Direction face : Direction.values()) {
            input.read("facade_" + face.getName(), BlockState.CODEC).ifPresent(look -> this.looks.put(face, look));
            input.read("part_" + face.getName(), BlockState.CODEC).ifPresent(state -> {
                // no cliente as atualizações chegam com o mundo já posto: a peça que não mudou de bloco continua a mesma
                Part old = before.get(face);
                if (old != null && old.state() == state) this.parts.put(face, old);
                else this.loadedStates.put(face, state);
            });
            if (this.loadedStates.containsKey(face)) input.read("part_data_" + face.getName(), CompoundTag.CODEC).ifPresent(data -> this.loadedData.put(face, data));
        }
        materialize();
    }
}
