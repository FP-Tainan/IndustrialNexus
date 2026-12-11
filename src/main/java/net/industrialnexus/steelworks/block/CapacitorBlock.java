package net.industrialnexus.steelworks.block;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.energy.fabric.CraftEnergyApi;
import net.industrialnexus.steelworks.block.entity.CapacitorBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

/**
 * Capacitores de BT, MT e AT ({@code CapacitorBlockEntity} do IE): guardam energia e a trocam pelas faces conforme a
 * configuração de cada uma, que o martelo troca (nada → entrada → saída). A configuração, que no IE fica no block
 * entity, aqui é estado do bloco: o modelo de cada face sai dela, e o saque a leva para o item.
 */
public class CapacitorBlock extends Block implements EntityBlock {
    /** {@code IEEnums.IOSideConfig}. */
    public enum SideConfig implements StringRepresentable {
        NONE("none"), INPUT("in"), OUTPUT("out");

        private final String name;

        SideConfig(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return this.name;
        }

        public SideConfig next() {
            return values()[(ordinal() + 1) % values().length];
        }
    }

    /** Os números do IE ({@code IEServerConfig.Machines.capacitors}): Flux guardado e Flux por tique de entrada e de saída. */
    public enum Tier {
        LV(220, 100_000, 256), MV(2_400, 1_000_000, 1_024), HV(13_800, 4_000_000, 4_096),
        /** O acumulador criativo ({@code CapacitorCreativeBlockEntity}): o maior inteiro em tudo, e nunca esvazia nem enche. */
        CREATIVE(220, Integer.MAX_VALUE, Integer.MAX_VALUE);

        private final int voltage;
        private final long storage;
        private final long transfer;

        Tier(int voltage, long storage, long transfer) {
            this.voltage = voltage;
            this.storage = storage;
            this.transfer = transfer;
        }

        public boolean creative() {
            return this == CREATIVE;
        }

        /** A tensão do fio da mesma categoria (no criativo, a de fábrica; a escolhida fica no bloco-entidade). */
        public int voltage() {
            return this.voltage;
        }

        /** Flux guardado. */
        public long storage() {
            return this.storage;
        }

        /** Flux por tique, de entrada e de saída. */
        public long transfer() {
            return this.transfer;
        }
    }

    public static final Map<Direction, EnumProperty<SideConfig>> SIDES = new EnumMap<>(Direction.class);

    static {
        for (Direction direction : Direction.values()) SIDES.put(direction, EnumProperty.create(direction.getSerializedName(), SideConfig.class));
    }

    private final Tier tier;

    public CapacitorBlock(Tier tier, Properties properties) {
        super(properties);
        this.tier = tier;
        BlockState state = this.stateDefinition.any();
        // de fábrica: entrada em cima, o resto fechado; o criativo sai por todas as faces
        for (Direction direction : Direction.values()) state = state.setValue(SIDES.get(direction), tier.creative() ? SideConfig.OUTPUT : direction == Direction.UP ? SideConfig.INPUT : SideConfig.NONE);
        registerDefaultState(state);
    }

    public Tier tier() {
        return this.tier;
    }

    public static SideConfig config(BlockState state, Direction side) {
        return state.getValue(SIDES.get(side));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        SIDES.values().forEach(builder::add);
    }

    /**
     * O martelo troca a face clicada; agachado, a oposta ({@code HammerItem} com {@code IConfigurableSides}). Vai pelo
     * evento de uso porque, agachado e com algo na mão, o jogo pula o bloco e vai direto ao item.
     */
    public static void registerHammer() {
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (player.isSpectator() || !player.getItemInHand(hand).is(CEItems.HAMMER.get())) return InteractionResult.PASS;
            BlockState state = level.getBlockState(hit.getBlockPos());
            if (!(state.getBlock() instanceof CapacitorBlock)) return InteractionResult.PASS;
            return toggle(state, level, hit.getBlockPos(), player, hit);
        });
    }

    private static InteractionResult toggle(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            Direction side = player.isShiftKeyDown() ? hit.getDirection().getOpposite() : hit.getDirection();
            SideConfig next = config(state, side).next();
            level.setBlock(pos, state.setValue(SIDES.get(side), next), UPDATE_ALL);
            CraftEnergyApi.markChanged(level, pos);
            player.sendOverlayMessage(Component.translatable("chat.industrialnexus.capacitor." + next.getSerializedName()));
        }
        return InteractionResult.SUCCESS;
    }

    /** No criativo, a mão troca a tensão de saída (220, 1.000, 2.400, 13.800 MV), como o motor criativo; o IE não tem tensão. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!this.tier.creative() || !(level.getBlockEntity(pos) instanceof CapacitorBlockEntity capacitor)) return InteractionResult.PASS;
        if (!level.isClientSide()) {
            capacitor.cycleVoltage();
            player.sendOverlayMessage(Component.translatable("message.industrialnexus.capacitor_creative",
                    net.industrialnexus.energy.api.EnergyUnits.formatVoltage(capacitor.voltage())));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
        return level.getBlockEntity(pos) instanceof CapacitorBlockEntity capacitor ? capacitor.comparatorOutput() : 0;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!oldState.is(this)) CraftEnergyApi.markChanged(level, pos);
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        CraftEnergyApi.markChanged(level, pos);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        BlockState out = state;
        for (Direction direction : Direction.values()) out = out.setValue(SIDES.get(rotation.rotate(direction)), config(state, direction));
        return out;
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        BlockState out = state;
        for (Direction direction : Direction.values()) out = out.setValue(SIDES.get(mirror.mirror(direction)), config(state, direction));
        return out;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CapacitorBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) return null;
        return (BlockEntityTicker<T>) (BlockEntityTicker<BlockEntity>) (tickLevel, pos, tickState, entity) -> {
            if (entity instanceof CapacitorBlockEntity capacitor) capacitor.serverTick();
        };
    }
}
