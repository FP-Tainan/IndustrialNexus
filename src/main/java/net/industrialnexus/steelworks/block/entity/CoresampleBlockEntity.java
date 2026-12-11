package net.industrialnexus.steelworks.block.entity;

import net.industrialnexus.steelworks.item.CoresampleItem;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.component.MapDecorations;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** O testemunho posto: guarda os dados do item e os devolve ao quebrar ou recolher. */
public class CoresampleBlockEntity extends BlockEntity {
    /** {@code CORESAMPLE_MAP_PREFIX}. */
    public static final String MAP_PREFIX = "ie:coresample_";

    private CoresampleItem.Data sample = CoresampleItem.Data.EMPTY;

    public CoresampleBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.CORESAMPLE.get(), pos, state);
    }

    public CoresampleItem.Data sample() {
        return this.sample;
    }

    public void setSample(CoresampleItem.Data sample) {
        this.sample = sample;
        setChanged();
        if (this.level != null) this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    public ItemStack makeStack() {
        ItemStack stack = new ItemStack(SWItems.CORESAMPLE.get());
        stack.set(SWComponents.CORESAMPLE.get(), this.sample);
        return stack;
    }

    /** Agachado: o testemunho sai do chão e cai aos pés de quem pegou. */
    public void pickUp(Player player) {
        if (this.level == null) return;
        ItemEntity item = new ItemEntity(this.level, player.getX(), player.getY(), player.getZ(), makeStack(), 0, 0, 0);
        this.level.removeBlock(this.worldPosition, false);
        this.level.addFreshEntity(item);
    }

    /**
     * Com um mapa preenchido: põe ou tira o alvo no lugar da amostra (o mapa tem de ser da mesma dimensão e o lugar,
     * caber nele). O mapa guarda também os veios de cada marca, que aparecem ao mirar o mapa numa moldura.
     */
    public void toggleOnMap(ItemStack map, Player player) {
        if (this.level == null) return;
        MapItemSavedData data = MapItem.getSavedData(map, this.level);
        if (data == null) return;
        if (data.dimension != this.sample.position().dimension()) {
            player.sendSystemMessage(Component.translatable("chat.industrialnexus.steelworks.coresample.map_dimension"));
            return;
        }
        String ident = MAP_PREFIX + new net.minecraft.server.level.ColumnPos(this.sample.position().x(), this.sample.position().z());
        MapDecorations old = map.getOrDefault(DataComponents.MAP_DECORATIONS, MapDecorations.EMPTY);
        Map<String, List<Identifier>> minerals = new HashMap<>(map.getOrDefault(SWComponents.CORESAMPLE_MAP_DATA.get(), Map.of()));
        if (old.decorations().containsKey(ident)) {
            Map<String, MapDecorations.Entry> decorations = new HashMap<>(old.decorations());
            decorations.remove(ident);
            map.set(DataComponents.MAP_DECORATIONS, new MapDecorations(decorations));
            minerals.remove(ident);
            map.set(SWComponents.CORESAMPLE_MAP_DATA.get(), Map.copyOf(minerals));
            return;
        }
        double sampleX = this.sample.position().x() + 0.5, sampleZ = this.sample.position().z() + 0.5;
        int scale = 1 << data.scale;
        float distX = (float) (sampleX - data.centerX) / scale, distZ = (float) (sampleZ - data.centerZ) / scale;
        if (distX >= -63 && distX <= 63 && distZ >= -63 && distZ <= 63) {
            minerals.put(ident, this.sample.veins().stream().map(CoresampleItem.VeinSample::mineral).toList());
            map.set(SWComponents.CORESAMPLE_MAP_DATA.get(), Map.copyOf(minerals));
            map.set(DataComponents.MAP_DECORATIONS, old.withDecoration(ident,
                    new MapDecorations.Entry(MapDecorationTypes.TARGET_POINT, sampleX, sampleZ, 180)));
        } else {
            player.sendSystemMessage(Component.translatable("chat.industrialnexus.steelworks.coresample.map_fail"));
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        this.sample = components.getOrDefault(SWComponents.CORESAMPLE.get(), CoresampleItem.Data.EMPTY);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(SWComponents.CORESAMPLE.get(), this.sample);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("coresample", CoresampleItem.Data.CODEC, this.sample);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.sample = input.read("coresample", CoresampleItem.Data.CODEC).orElse(CoresampleItem.Data.EMPTY);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        return saveCustomOnly(registries);
    }
}
