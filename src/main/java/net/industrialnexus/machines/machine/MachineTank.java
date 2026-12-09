package net.industrialnexus.machines.machine;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.FilteringStorage;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.material.Fluid;

import java.util.function.Predicate;

/**
 * Tanque de uma máquina (18×54 na GUI): um fluido por vez, filtro do que entra e se canos podem colocar ou tirar.
 * A máquina mexe direto com {@link #fill} e {@link #drain}; de fora só pela visão filtrada {@link #exposed()}.
 */
public final class MachineTank extends SingleFluidStorage {
    /** Gotas do Fabric em 1 mB (1 CL). */
    public static final long MB = FluidConstants.BUCKET / 1000;

    private final String name;
    private final DyeColor color;
    private final int x;
    private final int y;
    private final long capacity;
    private final Predicate<FluidVariant> filter;
    private final boolean insertable;
    private final boolean extractable;
    private final Runnable onChanged;
    private final Storage<FluidVariant> exposed;

    MachineTank(String name, long capacityMb, DyeColor color, int x, int y, Predicate<FluidVariant> filter,
                boolean insertable, boolean extractable, Runnable onChanged) {
        this.name = name;
        this.color = color;
        this.x = x;
        this.y = y;
        this.capacity = capacityMb * MB;
        this.filter = filter;
        this.insertable = insertable;
        this.extractable = extractable;
        this.onChanged = onChanged;
        this.exposed = new FilteringStorage<>(this) {
            @Override
            protected boolean canInsert(FluidVariant resource) {
                return MachineTank.this.insertable && MachineTank.this.filter.test(resource);
            }

            @Override
            protected boolean canExtract(FluidVariant resource) {
                return MachineTank.this.extractable;
            }
        };
    }

    @Override
    protected long getCapacity(FluidVariant variant) {
        return this.capacity;
    }

    @Override
    protected boolean canInsert(FluidVariant variant) {
        return this.filter.test(variant);
    }

    @Override
    protected void onFinalCommit() {
        this.onChanged.run();
    }

    /** Coloca {@code droplets} gotas de {@code fluid} (se o tanque estiver vazio ou com o mesmo fluido); devolve quanto entrou. */
    public long fill(Fluid fluid, long droplets) {
        return fill(FluidVariant.of(fluid), droplets);
    }

    /** Como {@link #fill(Fluid, long)}, mas com componentes (o material do fluido de minério, por exemplo). */
    public long fill(FluidVariant incoming, long droplets) {
        if (!isResourceBlank() && !this.variant.equals(incoming)) return 0;
        long moved = Math.min(droplets, this.capacity - this.amount);
        if (moved <= 0) return 0;
        this.variant = incoming;
        this.amount += moved;
        this.onChanged.run();
        return moved;
    }

    /** Tira até {@code droplets} gotas; devolve quanto saiu. */
    public long drain(long droplets) {
        long moved = Math.min(droplets, this.amount);
        if (moved <= 0) return 0;
        this.amount -= moved;
        if (this.amount == 0) this.variant = FluidVariant.blank();
        this.onChanged.run();
        return moved;
    }

    public boolean has(Fluid fluid, long droplets) {
        return !isResourceBlank() && this.variant.isOf(fluid) && this.amount >= droplets;
    }

    /** Tem pelo menos {@code droplets} gotas exatamente deste fluido (com os mesmos componentes). */
    public boolean has(FluidVariant fluid, long droplets) {
        return !isResourceBlank() && this.variant.equals(fluid) && this.amount >= droplets;
    }

    /** Cabem {@code droplets} gotas deste fluido (tanque vazio ou com o mesmo fluido). */
    public boolean accepts(FluidVariant fluid, long droplets) {
        return (isResourceBlank() || this.variant.equals(fluid)) && room() >= droplets;
    }

    public long room() {
        return this.capacity - this.amount;
    }

    public long capacity() {
        return this.capacity;
    }

    public long amountMb() {
        return this.amount / MB;
    }

    public long capacityMb() {
        return this.capacity / MB;
    }

    public String name() {
        return this.name;
    }

    public DyeColor color() {
        return this.color;
    }

    public int x() {
        return this.x;
    }

    public int y() {
        return this.y;
    }

    public Storage<FluidVariant> exposed() {
        return this.exposed;
    }
}
