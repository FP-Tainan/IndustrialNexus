package net.industrialnexus.steelworks.block.entity;

import net.industrialnexus.energy.api.EnergyNode;
import net.industrialnexus.energy.api.EnergySink;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.block.RazorWireBlock;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.industrialnexus.steelworks.wire.Connection;
import net.industrialnexus.steelworks.wire.ConnectionPoint;
import net.industrialnexus.steelworks.wire.WireConnectable;
import net.industrialnexus.steelworks.wire.WireNetwork;
import net.industrialnexus.steelworks.wire.WireNode;
import net.industrialnexus.steelworks.wire.WireType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiConsumer;

/**
 * O arame farpado como ponto de fio ({@code RazorWireBlockEntity} do IE): aceita fios de baixa tensão, deixa a energia
 * passar e, energizado, pede 64 Flux por tique. Cada tique com energia dá choque em quem estiver no arame e, a cada
 * 8 Flux, um bloco a mais da fileira para cada lado.
 */
public class RazorWireBlockEntity extends BlockEntity implements WireConnectable {
    /** {@code getRequestedEnergy}: 64 Flux por tique. */
    public static final long REQUEST = Voltages.energy(64);
    /** {@code insertEnergy}: cada 8 Flux alcançam mais um arame da fileira. */
    public static final long PER_BLOCK = Voltages.energy(8);

    private final WireNode node = new WireNode(WireType.Category.LV, 0, WireType.COPPER.wireCurrent());
    private final Input input = new Input();

    public RazorWireBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.RAZOR_WIRE.get(), pos, state);
    }

    public Direction facing() {
        return getBlockState().getBlock() instanceof RazorWireBlock ? getBlockState().getValue(RazorWireBlock.FACING) : Direction.NORTH;
    }

    /**
     * {@code insertEnergy}: a fileira de arames vizinhos alcançada por esta energia (até {@code energia / 8} para cada
     * lado) dá choque de 2 em tudo que está vivo dentro dela.
     */
    public void shock(long power) {
        if (!(this.level instanceof ServerLevel server)) return;
        int maxReach = (int) (power / PER_BLOCK);
        Direction facing = facing();
        Direction dir = facing.getClockWise();
        if (dir.getAxisDirection() == Direction.AxisDirection.NEGATIVE) dir = dir.getOpposite();
        int widthP = 0, widthN = 0;
        boolean connectP = true, connectN = true;
        for (int i = 1; i <= maxReach; i++) {
            BlockPos posP = this.worldPosition.relative(dir, i);
            if (connectP && server.isLoaded(posP) && server.getBlockEntity(posP) instanceof RazorWireBlockEntity) widthP++;
            else connectP = false;
            BlockPos posN = this.worldPosition.relative(dir, -i);
            if (connectN && server.isLoaded(posN) && server.getBlockEntity(posN) instanceof RazorWireBlockEntity) widthN++;
            else connectN = false;
        }
        boolean alongX = facing.getAxis() == Direction.Axis.Z;
        AABB box = new AABB(alongX ? -widthN : 0.0, 0.0, alongX ? 0.0 : -widthN, alongX ? 1 + widthP : 1.0, 1.0, alongX ? 1.0 : 1 + widthP)
                .move(this.worldPosition);
        for (LivingEntity entity : server.getEntitiesOfClass(LivingEntity.class, box)) {
            entity.hurtServer(server, server.damageSources().source(RazorWireBlock.RAZOR_SHOCK), 2.0F);
        }
    }

    // ── fios ─────────────────────────────────────────────────────────────────────────────

    public ConnectionPoint point() {
        return new ConnectionPoint(this.worldPosition, 0);
    }

    @Override
    public ConnectionPoint targetPoint(BlockPos pos, Vec3 hit, WireType type) {
        return point();
    }

    /** {@code canConnectCable}: fio de baixa tensão, quantos forem. */
    @Override
    public boolean canConnect(ConnectionPoint point, WireType type, int existing) {
        return type.category() == WireType.Category.LV;
    }

    /**
     * {@code getConnectionOffset}: no alto do poste, se há poste; no alto do rolo, se o fio vem de cima; senão, embaixo,
     * na beirada do lado de onde o fio vem.
     */
    @Override
    public Vec3 connectionOffset(ConnectionPoint here, ConnectionPoint other, WireType type) {
        BlockPos otherPos = other.pos();
        int xDif = otherPos.getX() - this.worldPosition.getX();
        int yDif = otherPos.getY() - this.worldPosition.getY();
        int zDif = otherPos.getZ() - this.worldPosition.getZ();
        Direction facing = facing();
        boolean wallL = this.level != null && RazorWireBlock.wall(this.level, this.worldPosition, facing, true);
        boolean wallR = this.level != null && RazorWireBlock.wall(this.level, this.worldPosition, facing, false);
        if (this.level != null && RazorWireBlock.onGround(this.level, this.worldPosition) && (wallL || wallR)) {
            boolean wallN = facing != Direction.NORTH && facing != Direction.EAST ? wallR : wallL;
            return new Vec3(facing.getStepX() != 0 ? 0.5 : (xDif < 0 && wallN ? 0.125 : 0.875), 0.9375,
                    facing.getStepZ() != 0 ? 0.5 : (zDif < 0 && wallN ? 0.125 : 0.875));
        } else if (yDif > 0) {
            return new Vec3(facing.getStepX() != 0 ? 0.5 : (xDif < 0 ? 0.40625 : 0.59375), 0.9375,
                    facing.getStepZ() != 0 ? 0.5 : (zDif < 0 ? 0.40625 : 0.59375));
        }
        boolean right = (float) facing.getClockWise().getAxisDirection().getStep()
                == Math.copySign(1.0F, facing.getStepX() != 0 ? (float) zDif : (float) xDif);
        int faceX = facing.getStepX();
        int faceZ = facing.getStepZ();
        return new Vec3(faceX != 0 ? 0.5 + (right ? 0.0 : faceX * 0.1875) : (xDif < 0 ? 0 : 1), 0.046875,
                faceZ != 0 ? 0.5 + (right ? 0.0 : faceZ * 0.1875) : (zDif < 0 ? 0 : 1));
    }

    @Override
    public @Nullable EnergyNode wireNode(int index) {
        return index == 0 ? this.node : null;
    }

    /** {@code isSink}: do ponto de fio sai também a entrada do arame. */
    @Override
    public void internalLinks(ConnectionPoint point, BiConsumer<BlockPos, EnergyNode> out) {
        out.accept(this.worldPosition, this.input);
    }

    /** Quebrado, os fios saem e cada um cai como um rolo no lugar. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (!(this.level instanceof ServerLevel server)) return;
        for (Connection connection : WireNetwork.get(server).removeAll(pos)) {
            Block.popResource(server, pos, new ItemStack(connection.type().coil()));
        }
    }

    /** {@code getRequestedEnergy} e {@code insertEnergy}: pede 64 sempre e não guarda nada; o que chega vira choque. */
    private final class Input implements EnergySink {
        @Override
        public int nominalVoltage() {
            return Voltages.LOW;
        }

        @Override
        public long powerDemand() {
            return REQUEST;
        }

        @Override
        public void receivePower(long power, int voltage) {
            if (power > 0) shock(power);
        }
    }
}
