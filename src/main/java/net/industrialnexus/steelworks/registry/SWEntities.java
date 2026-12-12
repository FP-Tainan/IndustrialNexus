package net.industrialnexus.steelworks.registry;

import net.industrialnexus.energy.registry.DeferredRegister;
import net.industrialnexus.energy.registry.RegistryObject;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.entity.BarrelMinecart;
import net.industrialnexus.steelworks.entity.CrateMinecart;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/** Entidades do Steelworks ({@code IEEntityTypes}). */
public final class SWEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Steelworks.MODID);

    // fatia 7ag: os carrinhos de mina com caixote e barril, do tamanho do carrinho com baú
    public static final RegistryObject<EntityType<CrateMinecart>> MINECART_WOODEN_CRATE = cart("minecart_wooden_crate", CrateMinecart::new);
    public static final RegistryObject<EntityType<CrateMinecart>> MINECART_REINFORCED_CRATE = cart("minecart_reinforced_crate", CrateMinecart::new);
    public static final RegistryObject<EntityType<BarrelMinecart>> MINECART_WOODEN_BARREL = cart("minecart_wooden_barrel", BarrelMinecart::new);
    public static final RegistryObject<EntityType<BarrelMinecart>> MINECART_METAL_BARREL = cart("minecart_metal_barrel", BarrelMinecart::new);

    // fatia 7be: o barril de pólvora aceso, do tamanho e com o rastreio da TNT acesa
    public static final RegistryObject<EntityType<net.industrialnexus.steelworks.entity.GunpowderBarrelEntity>> EXPLOSIVE = ENTITIES.register("explosive",
            () -> EntityType.Builder.<net.industrialnexus.steelworks.entity.GunpowderBarrelEntity>of(net.industrialnexus.steelworks.entity.GunpowderBarrelEntity::new,
                    MobCategory.MISC).noLootTable().fireImmune().sized(0.98F, 0.98F).eyeHeight(0.15F).clientTrackingRange(10).updateInterval(10)
                    .build(ENTITIES.key("explosive")));

    // fatia 8f: o tiro do revólver, do tamanho do IE
    public static final RegistryObject<EntityType<net.industrialnexus.steelworks.entity.RevolverShot>> REVOLVER_SHOT = ENTITIES.register("revolver_shot",
            () -> EntityType.Builder.<net.industrialnexus.steelworks.entity.RevolverShot>of(net.industrialnexus.steelworks.entity.RevolverShot::new,
                    MobCategory.MISC).noLootTable().sized(0.125F, 0.125F).build(ENTITIES.key("revolver_shot")));
    // fatia 8g: o sinalizador, o teleguiado e os seis da matilha
    public static final RegistryObject<EntityType<net.industrialnexus.steelworks.entity.RevolverShotFlare>> REVOLVER_SHOT_FLARE = ENTITIES.register("revolver_shot_flare",
            () -> EntityType.Builder.<net.industrialnexus.steelworks.entity.RevolverShotFlare>of(net.industrialnexus.steelworks.entity.RevolverShotFlare::new,
                    MobCategory.MISC).noLootTable().sized(0.125F, 0.125F).build(ENTITIES.key("revolver_shot_flare")));
    public static final RegistryObject<EntityType<net.industrialnexus.steelworks.entity.RevolverShotHoming>> REVOLVER_SHOT_HOMING = ENTITIES.register("revolver_shot_homing",
            () -> EntityType.Builder.<net.industrialnexus.steelworks.entity.RevolverShotHoming>of(net.industrialnexus.steelworks.entity.RevolverShotHoming::new,
                    MobCategory.MISC).noLootTable().sized(0.125F, 0.125F).build(ENTITIES.key("revolver_shot_homing")));
    public static final RegistryObject<EntityType<net.industrialnexus.steelworks.entity.WolfpackShot>> WOLFPACK_SHOT = ENTITIES.register("revolver_shot_wolfpack",
            () -> EntityType.Builder.<net.industrialnexus.steelworks.entity.WolfpackShot>of(net.industrialnexus.steelworks.entity.WolfpackShot::new,
                    MobCategory.MISC).noLootTable().sized(0.125F, 0.125F).build(ENTITIES.key("revolver_shot_wolfpack")));
    // fatia 8h: a vareta do canhão elétrico e o disco de serra que ele dispara
    public static final RegistryObject<EntityType<net.industrialnexus.steelworks.entity.RailgunShot>> RAILGUN_SHOT = ENTITIES.register("railgun_shot",
            () -> EntityType.Builder.<net.industrialnexus.steelworks.entity.RailgunShot>of(net.industrialnexus.steelworks.entity.RailgunShot::new,
                    MobCategory.MISC).noLootTable().sized(0.5F, 0.5F).build(ENTITIES.key("railgun_shot")));
    public static final RegistryObject<EntityType<net.industrialnexus.steelworks.entity.SawbladeShot>> SAWBLADE = ENTITIES.register("sawblade",
            () -> EntityType.Builder.<net.industrialnexus.steelworks.entity.SawbladeShot>of(net.industrialnexus.steelworks.entity.SawbladeShot::new,
                    MobCategory.MISC).noLootTable().sized(0.75F, 0.2F).build(ENTITIES.key("sawblade")));

    // fatia 8i: a gota do lança-químicos
    public static final RegistryObject<EntityType<net.industrialnexus.steelworks.entity.ChemthrowerShot>> CHEMTHROWER_SHOT = ENTITIES.register("chemthrower_shot",
            () -> EntityType.Builder.<net.industrialnexus.steelworks.entity.ChemthrowerShot>of(net.industrialnexus.steelworks.entity.ChemthrowerShot::new,
                    MobCategory.MISC).noLootTable().sized(0.125F, 0.125F).build(ENTITIES.key("chemthrower_shot")));

    // fatia 8j: o gancho que corre no fio
    public static final RegistryObject<EntityType<net.industrialnexus.steelworks.entity.SkylineHook>> SKYLINE_HOOK = ENTITIES.register("skyline_hook",
            () -> EntityType.Builder.<net.industrialnexus.steelworks.entity.SkylineHook>of(net.industrialnexus.steelworks.entity.SkylineHook::new,
                    MobCategory.MISC).noLootTable().sized(0.125F, 0.125F).build(ENTITIES.key("skyline_hook")));

    // fatia 8m: a lâmpada fluorescente posta, do tamanho do IE
    public static final RegistryObject<EntityType<net.industrialnexus.steelworks.entity.FluorescentTubeEntity>> FLUORESCENT_TUBE = ENTITIES.register("fluorescent_tube",
            () -> EntityType.Builder.<net.industrialnexus.steelworks.entity.FluorescentTubeEntity>of(net.industrialnexus.steelworks.entity.FluorescentTubeEntity::new,
                    MobCategory.MISC).noLootTable().sized(0.75F, 1.75F).build(ENTITIES.key("fluorescent_tube")));

    // fatia 8s: o Fuzileiro, do tamanho do saqueador (sem a altura de montaria dele, como no IE)
    public static final RegistryObject<EntityType<net.industrialnexus.steelworks.entity.illager.Fusilier>> FUSILIER = ENTITIES.register("fusilier",
            () -> EntityType.Builder.<net.industrialnexus.steelworks.entity.illager.Fusilier>of(net.industrialnexus.steelworks.entity.illager.Fusilier::new,
                    MobCategory.MONSTER).canSpawnFarFromPlayer().sized(0.6F, 1.95F).clientTrackingRange(8).build(ENTITIES.key("fusilier")));

    // fatia 8t: o Comando, do tamanho do Fuzileiro, e o Baluarte, mais largo e mais alto
    public static final RegistryObject<EntityType<net.industrialnexus.steelworks.entity.illager.Commando>> COMMANDO = ENTITIES.register("commando",
            () -> EntityType.Builder.<net.industrialnexus.steelworks.entity.illager.Commando>of(net.industrialnexus.steelworks.entity.illager.Commando::new,
                    MobCategory.MONSTER).canSpawnFarFromPlayer().sized(0.6F, 1.95F).clientTrackingRange(8).build(ENTITIES.key("commando")));
    public static final RegistryObject<EntityType<net.industrialnexus.steelworks.entity.illager.Bulwark>> BULWARK = ENTITIES.register("bulwark",
            () -> EntityType.Builder.<net.industrialnexus.steelworks.entity.illager.Bulwark>of(net.industrialnexus.steelworks.entity.illager.Bulwark::new,
                    MobCategory.MONSTER).canSpawnFarFromPlayer().sized(0.7F, 2.25F).clientTrackingRange(8).build(ENTITIES.key("bulwark")));

    private SWEntities() {}

    private static <T extends net.minecraft.world.entity.Entity> RegistryObject<EntityType<T>> cart(String name, EntityType.EntityFactory<T> factory) {
        return ENTITIES.register(name, () -> EntityType.Builder.of(factory, MobCategory.MISC).noLootTable().sized(0.98F, 0.7F)
                .passengerAttachments(0.1875F).clientTrackingRange(8).build(ENTITIES.key(name)));
    }
}
