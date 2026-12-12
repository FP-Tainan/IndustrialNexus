package net.industrialnexus.steelworks.item.bullet;

import java.util.LinkedHashMap;
import java.util.Map;

import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.item.ItemStack;

/**
 * Os cartuchos do Steelworks ({@code IEBullets}). Os números são os de fábrica da configuração do IE. Os outros tipos
 * (perfurante, chumbinho, explosivo, prata, sopro de dragão, frasco, sinalizador, fogos, teleguiado e matilha) vêm na
 * fatia da munição.
 */
public final class Bullets {
    private static final Map<String, Bullet> REGISTRY = new LinkedHashMap<>();

    public static final ResourceKey<DamageType> REVOLVER_CASULL = damage("revolver_casull");
    public static final ResourceKey<DamageType> REVOLVER_CASULL_TURRET = damage("revolver_casull_turret");

    /** Cartucho Casull: chumbo simples, 10 de dano ({@code bulletDamage_Casull}). */
    public static final Bullet CASULL = register("casull", new DamagingBullet(REVOLVER_CASULL, REVOLVER_CASULL_TURRET, () -> 10.0, false, false,
            () -> new ItemStack(SWItems.EMPTY_CASING.get())));

    private Bullets() {}

    private static ResourceKey<DamageType> damage(String name) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, Steelworks.id(name));
    }

    private static <B extends Bullet> B register(String name, B bullet) {
        REGISTRY.put(name, bullet);
        return bullet;
    }

    /** Os tipos, pelo nome do IE ({@code casull}, ...); o item é {@code bullet_<nome>}. */
    public static Map<String, Bullet> all() {
        return REGISTRY;
    }
}
