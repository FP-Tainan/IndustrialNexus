package net.industrialnexus.storage.craft;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.industrialnexus.storage.disk.DiskContents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Uma receita de bancada gravada num padrão: o que havia em cada casa da grade 3 × 3 e o que ela dá. Os ingredientes
 * são exatos: gravado com tábua de carvalho, o padrão só usa tábua de carvalho.
 *
 * <p>Um padrão de <b>processamento</b> não é receita de bancada: as casas são só a lista do que mandar para uma
 * máquina (um item por casa) e o resultado é o que o jogador disse que ela devolve.
 */
public record CraftPattern(List<Cell> cells, DiskContents.Entry output, boolean processing) {
    public static final Codec<CraftPattern> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Cell.CODEC.listOf().fieldOf("cells").forGetter(CraftPattern::cells),
            DiskContents.Entry.CODEC.fieldOf("output").forGetter(CraftPattern::output),
            Codec.BOOL.optionalFieldOf("processing", false).forGetter(CraftPattern::processing)).apply(instance, CraftPattern::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, CraftPattern> STREAM_CODEC = StreamCodec.composite(
            Cell.STREAM_CODEC.apply(ByteBufCodecs.list()), CraftPattern::cells,
            DiskContents.Entry.STREAM_CODEC, CraftPattern::output,
            ByteBufCodecs.BOOL, CraftPattern::processing, CraftPattern::new);

    public CraftPattern {
        cells = List.copyOf(cells);
    }

    /** Um padrão de bancada. */
    public CraftPattern(List<Cell> cells, DiskContents.Entry output) {
        this(cells, output, false);
    }

    /** A grade como a bancada do jogo a entende, com um item em cada casa ocupada. */
    public CraftingInput input() {
        List<ItemStack> stacks = new ArrayList<>(9);
        for (int i = 0; i < 9; i++) stacks.add(ItemStack.EMPTY);
        for (Cell cell : this.cells) stacks.set(cell.slot(), cell.variant().toStack());
        return CraftingInput.of(3, 3, stacks);
    }

    /** Quanto de cada ingrediente uma fabricação gasta. */
    public Map<ItemVariant, Long> needs() {
        Map<ItemVariant, Long> needs = new LinkedHashMap<>();
        for (Cell cell : this.cells) needs.merge(cell.variant(), 1L, Long::sum);
        return needs;
    }

    /** Uma casa ocupada da grade (0 a 8, da esquerda para a direita, de cima para baixo). */
    public record Cell(int slot, ItemVariant variant) {
        public static final Codec<Cell> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.intRange(0, 8).fieldOf("slot").forGetter(Cell::slot),
                ItemVariant.CODEC.fieldOf("variant").forGetter(Cell::variant)).apply(instance, Cell::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, Cell> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Cell::slot, ItemVariant.PACKET_CODEC, Cell::variant, Cell::new);
    }
}
