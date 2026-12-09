package net.industrialnexus.machines.registry;

import net.industrialnexus.energy.registry.DeferredRegister;
import net.industrialnexus.energy.registry.RegistryObject;
import net.industrialnexus.machines.IndustrialMachines;
import net.industrialnexus.machines.entity.PinkSlimeEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/** Entidades do Industrial Machines. */
public final class IMEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, IndustrialMachines.MODID);

    /** Mesmo tamanho do slime vanilla. */
    public static final RegistryObject<EntityType<PinkSlimeEntity>> PINK_SLIME = ENTITIES.register("pink_slime",
            () -> EntityType.Builder.<PinkSlimeEntity>of(PinkSlimeEntity::new, MobCategory.MONSTER).sized(0.52F, 0.52F).eyeHeight(0.325F)
                    .spawnDimensionsScale(4.0F).clientTrackingRange(10).build(ENTITIES.key("pink_slime")));

    private IMEntities() {}
}
