package net.industrialnexus.steelworks.item;

import net.industrialnexus.steelworks.Steelworks;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Lâmina da serra circular ({@code SawbladeItem}, {@code RockcutterItem} e {@code GrindingDiskItem} do IE). Sozinha não
 * faz nada: posta na serra pela prancheta, dá a velocidade, o dano, o que a serra corta bem e o que mais ela faz.
 * <ul>
 *   <li>a lâmina de serra corta o que é de machado e derruba árvores inteiras;</li>
 *   <li>a corta-rocha tira pedra, vidro e gelo inteiros, como o Toque Suave;</li>
 *   <li>o disco de desbaste corta metal depressa, se gasta dez vezes no resto, descasca troncos, raspa e desencera o
 *   cobre como um machado e corta o arame farpado.</li>
 * </ul>
 * Não se encanta. A ponta da furadeira guarda o desgaste num número dela; a lâmina usa a durabilidade do jogo, como no IE.
 */
public class SawbladeItem extends Item {
    /** {@code mineable/rockcutter} e {@code mineable/grinding_disk} do IE. */
    public static final TagKey<Block> ROCKCUTTER_HARVESTABLE = TagKey.create(Registries.BLOCK, Steelworks.id("mineable/rockcutter"));
    public static final TagKey<Block> GRINDING_DISK_HARVESTABLE = TagKey.create(Registries.BLOCK, Steelworks.id("mineable/grinding_disk"));

    /**
     * As três do IE: durabilidade, velocidade, dano, a textura na malha da serra, o que cortam bem, o desgaste fora disso,
     * se derrubam árvores e se tiram o bloco inteiro ({@code getExtraEnchantments}: Toque Suave I).
     */
    public enum Kind {
        SAWBLADE(10000, 8.0F, 9.0F, "sawblade_blade", BlockTags.MINEABLE_WITH_AXE, 3, true, false),
        ROCKCUTTER(5000, 8.0F, 9.0F, "rockcutter_blade", ROCKCUTTER_HARVESTABLE, 3, false, true),
        GRINDING_DISK(4000, 20.0F, 9.0F, "grindingdisk_blade", GRINDING_DISK_HARVESTABLE, 10, false, true);

        final int durability;
        final float speed;
        final float damage;
        final Identifier texture;
        final TagKey<Block> materials;
        final int ineffectiveWear;
        final boolean fellsTrees;
        final boolean silkTouch;

        Kind(int durability, float speed, float damage, String texture, TagKey<Block> materials, int ineffectiveWear, boolean fellsTrees,
             boolean silkTouch) {
            this.durability = durability;
            this.speed = speed;
            this.damage = damage;
            this.texture = Steelworks.id("textures/item/steelworks/" + texture + ".png");
            this.materials = materials;
            this.ineffectiveWear = ineffectiveWear;
            this.fellsTrees = fellsTrees;
            this.silkTouch = silkTouch;
        }
    }

    private final Kind kind;

    public SawbladeItem(Kind kind, Properties properties) {
        super(properties.durability(kind.durability));
        this.kind = kind;
    }

    public Kind kind() {
        return this.kind;
    }

    /** {@code getSawbladeSpeed}. */
    public float speed() {
        return this.kind.speed;
    }

    /** {@code getSawbladeDamage}. */
    public float damage() {
        return this.kind.damage;
    }

    /** A textura da lâmina na malha da serra ({@code getSawbladeTexture}). */
    public Identifier texture() {
        return this.kind.texture;
    }

    /** {@code getSawbladeMaterials}. */
    public boolean cutsWell(BlockState state) {
        return state.is(this.kind.materials);
    }

    /** {@code getSawbladeDamageFromBlock}: 1 no que corta bem; 3, ou 10 no disco, no resto. */
    public int wearFrom(boolean effective) {
        return effective ? 1 : this.kind.ineffectiveWear;
    }

    /** {@code canSawbladeFellTree}. */
    public boolean fellsTrees() {
        return this.kind.fellsTrees;
    }

    /** {@code getExtraEnchantments}: Toque Suave I na corta-rocha e no disco. */
    public boolean silkTouch() {
        return this.kind.silkTouch;
    }

    /** {@code SHEARS_CARVE}: a lâmina de serra entalha abóboras, como a tesoura. */
    public boolean carvesPumpkins() {
        return this.kind == Kind.SAWBLADE;
    }

    /** {@code AXE_STRIP}, {@code AXE_SCRAPE}, {@code AXE_WAX_OFF} e {@code WIRECUTTER_DIG}: só o disco de desbaste. */
    public boolean grinds() {
        return this.kind == Kind.GRINDING_DISK;
    }
}
