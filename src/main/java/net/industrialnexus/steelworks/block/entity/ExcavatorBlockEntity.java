package net.industrialnexus.steelworks.block.entity;

import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.energy.api.EnergySink;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.StoneMultiblockBlock;
import net.industrialnexus.steelworks.mineral.MineralVein;
import net.industrialnexus.steelworks.mineral.Minerals;
import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Escavadeira ({@code ExcavatorLogic}): o motor gasta {@link #CONSUMPTION} Flux por tique para girar a roda de caçambas
 * encaixada nos braços. Quando uma caçamba passa embaixo, ela cava primeiro o que estiver no caminho (só o que sai sem
 * ferramenta, como faz o jogador falso do IE de mão vazia: terra, areia, cascalho), e senão tira do veio mineral sob o
 * centro da roda um minério da mistura — ou um rejeito, pela chance de falha da mistura e pela distância ao centro do
 * veio —, gastando o veio. Em cima, a caçamba despeja na saída de trás do motor. A caixa de redstone do motor desliga.
 */
public class ExcavatorBlockEntity extends StoneMultiblockBlockEntity implements RedstoneControlled, net.industrialnexus.steelworks.logic.MachineInterface.Connection {
    public static final BlockPos MASTER = new BlockPos(1, 1, 5);
    public static final BlockPos REDSTONE = new BlockPos(0, 1, 5);
    /** As três tomadas do motor, que recebem pela face de fora ({@code RelativeBlockFace.LEFT}). */
    public static final Set<BlockPos> ENERGY = Set.of(new BlockPos(2, 0, 4), new BlockPos(2, 1, 4), new BlockPos(2, 2, 4));
    /** Atrás da casa de gatilho: o inventário ou o chão onde cai o que a roda despeja. */
    public static final BlockPos OUTPUT = new BlockPos(1, 1, 6);
    public static final BlockPos WHEEL_CENTER = new BlockPos(1, 1, 1);
    private static final Vec3 WHEEL_CENTER_TOP = Vec3.atCenterOf(WHEEL_CENTER.above(2));
    private static final Vec3 DIG_POSITION = Vec3.atCenterOf(WHEEL_CENTER.below(3));
    private static final Vec3 HOPPER = Vec3.atCenterOf(WHEEL_CENTER.above().west());
    private static final Vec3 SOUND = new Vec3(0.5, 1.5, 1.5);
    /** Onde a caçamba de baixo cava o que estiver no caminho, na ordem do IE. */
    private static final List<BlockPos> DIG_POSITIONS;
    static {
        BlockPos below = WHEEL_CENTER.offset(0, -4, 0);
        DIG_POSITIONS = List.of(below, below.offset(0, 0, 1), below.offset(0, 0, 2), below.offset(0, 0, -1), below.offset(0, 0, -2),
                below.offset(1, 0, 1), below.offset(-1, 0, 1), below.offset(1, 0, 0), below.offset(-1, 0, 0), below.offset(1, 0, -1),
                below.offset(-1, 0, -1));
    }
    public static final long CAPACITY = Voltages.energy(64_000);
    /** Flux por tique ({@code excavator_consumption} do IE). */
    public static final int CONSUMPTION = 4096;
    private static final SoundEvent ORE_DUMP = SoundEvent.createVariableRangeEvent(Steelworks.id("ore_dump"));
    /** Som em laço enquanto cava; o cliente põe aqui o que toca. */
    public static Consumer<ExcavatorBlockEntity> clientSound = excavator -> {};

    private long stored;
    private boolean redstoneInverted;
    private final Input input = new Input();

    public ExcavatorBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.EXCAVATOR.get(), pos, state, 0);
    }

    // --- trabalho ---

    @Override
    public void serverTick() {
        if (!(this.level instanceof ServerLevel server)) return;
        BucketWheelBlockEntity wheel = wheel();
        // sem roda o IE não mexe em nada, nem no "ligada"
        if (wheel == null) return;
        boolean reverse = wheel.facing().getCounterClockWise() != facing();
        if (wheel.reverseRotation() != reverse) {
            wheel.setReverseRotation(reverse);
            wheel.setChanged();
        }
        boolean active = isActive();
        if (wheel.active() != active) wheel.setActive(active, true);
        float rotation = wheel.rotation;
        int target = rotation % 45.0F > 40.0F ? Math.round(rotation / 360.0F * 8.0F) % 8 : -1;
        if (!enabled()) {
            changeActive(false);
            return;
        }
        BlockPos wheelPos = world(WHEEL_CENTER);
        MineralVein vein = Minerals.randomVein(server, wheelPos);
        SWRecipes.MineralMix mix = vein != null ? vein.mineral() : null;
        long cost = Voltages.energy(CONSUMPTION);
        if (this.stored < cost) {
            changeActive(false);
            return;
        }
        this.stored -= cost;
        setChanged();
        changeActive(true);
        if (target < 0) return;
        boolean changed = false;
        int targetDown = (target + 4) % 8;
        if (wheel.dig(targetDown).isEmpty()) {
            ItemStack blocking = digBlocksInTheWay(server);
            if (!blocking.isEmpty()) {
                wheel.setDig(targetDown, blocking);
                changed = true;
            } else if (mix != null) {
                if (fillBucket(server, vein, mix, wheelPos, wheel, targetDown)) changed = true;
                Minerals.get(server).deplete(vein);
            }
        }
        ItemStack dumped = wheel.dig(target);
        if (!dumped.isEmpty()) {
            output(dumped.copy());
            if (Block.byItem(dumped.getItem()) != Blocks.AIR) {
                spawnParticles(server, dumped);
                Vec3 hopper = toWorld(HOPPER);
                server.playSound(null, hopper.x, hopper.y, hopper.z, ORE_DUMP, SoundSource.BLOCKS, 0.875F, 1.0F);
            }
            wheel.setDig(target, ItemStack.EMPTY);
            changed = true;
        }
        if (changed) wheel.sync();
    }

    private void changeActive(boolean active) {
        if (isActive() != active) setActive(active);
    }

    /** A roda, se estiver formada nos braços: o mestre dela é o bloco de aço do centro. */
    public @Nullable BucketWheelBlockEntity wheel() {
        return this.level != null && this.level.getBlockEntity(world(WHEEL_CENTER)) instanceof BucketWheelBlockEntity wheel ? wheel : null;
    }

    private ItemStack digBlocksInTheWay(ServerLevel server) {
        for (BlockPos local : DIG_POSITIONS) {
            ItemStack dug = digBlock(server, world(local));
            if (!dug.isEmpty()) return dug;
        }
        return ItemStack.EMPTY;
    }

    /**
     * Cava um bloco como o jogador falso do IE: só se ele sair sem ferramenta (o falso está de mão vazia), com o saque de
     * uma picareta de ferro com toque suave. O primeiro item vai para a caçamba; o resto cai ali.
     */
    private static ItemStack digBlock(ServerLevel server, BlockPos pos) {
        BlockState state = server.getBlockState(pos);
        if (state.isAir() || state.getDestroySpeed(server, pos) == -1.0F || state.requiresCorrectToolForDrops()) return ItemStack.EMPTY;
        server.setBlock(pos, state.getFluidState().createLegacyBlock(), Block.UPDATE_ALL);
        state.getBlock().destroy(server, pos, state);
        ItemStack tool = new ItemStack(Items.IRON_PICKAXE);
        tool.enchant(server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
        List<ItemStack> items = Block.getDrops(state, server, pos, null, null, tool);
        for (int i = 1; i < items.size(); i++) {
            Vec3 center = Vec3.atCenterOf(pos);
            server.addFreshEntity(new ItemEntity(server, center.x, center.y, center.z, items.get(i).copy()));
        }
        server.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(state));
        return items.isEmpty() ? ItemStack.EMPTY : items.getFirst();
    }

    private boolean fillBucket(ServerLevel server, MineralVein vein, SWRecipes.MineralMix mix, BlockPos wheelPos,
                               BucketWheelBlockEntity wheel, int targetDown) {
        if (vein.isDepleted()) return false;
        RandomSource random = server.getRandom();
        ItemStack ore = mix.randomOre(random);
        if (ore.isEmpty()) return false;
        if (random.nextFloat() < mix.failChance() || random.nextFloat() < vein.failChance(wheelPos)) {
            wheel.setDig(targetDown, mix.randomSpoil(random));
        } else {
            wheel.setDig(targetDown, ore);
        }
        if (wheel.dig(targetDown).getItem() instanceof BlockItem blockItem) {
            Vec3 at = toWorld(DIG_POSITION);
            blockItem.getBlock().defaultBlockState().getSounds(server).breakSound().ifPresent(sound ->
                    server.playSound(null, at.x, at.y, at.z, sound, SoundSource.BLOCKS, 1.0F, 1.0F));
        }
        return true;
    }

    /** {@code DroppingMultiblockOutput}: no inventário atrás do motor, ou solto ali indo para fora. */
    private void output(ItemStack stack) {
        BlockPos pos = world(OUTPUT);
        Direction facing = facing();
        Storage<ItemVariant> target = ItemStorage.SIDED.find(this.level, pos, facing.getOpposite());
        if (target != null) {
            try (Transaction transaction = Transaction.openOuter()) {
                long inserted = target.insert(ItemVariant.of(stack), stack.getCount(), transaction);
                transaction.commit();
                stack.shrink((int) inserted);
            }
        }
        if (stack.isEmpty()) return;
        ItemEntity item = new ItemEntity(this.level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack.copy());
        item.setDeltaMovement(0.075 * facing.getStepX(), 0.025, 0.075 * facing.getStepZ());
        this.level.addFreshEntity(item);
    }

    /**
     * A chuva de pedaços do despejo, do topo da roda para o lado da saída. O IE soma o empurrão de baixo ao z em vez do
     * do lado ({@code topCenterAbs.z + dirY}); fica igual.
     */
    private void spawnParticles(ServerLevel server, ItemStack stack) {
        Direction outputDir = facing().getCounterClockWise();
        Vec3 top = toWorld(WHEEL_CENTER_TOP);
        double dirX = 0.375 * outputDir.getStepX(), dirY = -0.5, dirZ = 0.375 * outputDir.getStepZ();
        server.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, stack.getItem()), top.x + dirX, top.y - 1.0, top.z + dirY,
                128, dirX, dirY, dirZ, 0.075);
    }

    private Vec3 toWorld(Vec3 local) {
        return block().structure().toWorld(this.worldPosition, facing(), local);
    }

    public Direction facing() {
        return getBlockState().getValue(StoneMultiblockBlock.FACING);
    }

    public boolean working() {
        return isActive();
    }

    /** De onde sai o som da esteira de minério. */
    public Vec3 soundPosition() {
        return toWorld(SOUND);
    }

    @Override
    public void clientTick() {
        if (isActive()) clientSound.accept(this);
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

    // --- sem tela, sem inventário ---

    @Override
    public boolean hasMenu() {
        return false;
    }

    @Override
    public @org.jetbrains.annotations.Nullable net.minecraft.world.inventory.AbstractContainerMenu createMenu(int id,
            net.minecraft.world.entity.player.Inventory inventory, net.minecraft.world.entity.player.Player player) {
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

    // --- salvar ---

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putLong("Energy", this.stored);
        output.putBoolean("RedstoneInverted", this.redstoneInverted);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.stored = Math.clamp(input.getLongOr("Energy", 0L), 0L, CAPACITY);
        this.redstoneInverted = input.getBooleanOr("RedstoneInverted", false);
    }

    /** Interface de máquina ({@code mifHandler} do IE): só se está ligada. */
    @Override
    public java.util.List<net.industrialnexus.steelworks.logic.MachineInterface.Check> machineChecks() {
        return java.util.List.of(
                net.industrialnexus.steelworks.logic.MachineInterface.Check.active(this::isActive));
    }
}
