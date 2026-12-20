package net.industrialnexus.steelworks.item;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import net.industrialnexus.steelworks.Steelworks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Ponta da furadeira ({@code DrillheadItem}): dá o nível de mineração, a velocidade, o dano e o tamanho do buraco. O
 * desgaste é a durabilidade comum do jogo (no IE é um dano sem máximo), para a bigorna consertá-la com o lingote,
 * como o manual diz.
 *
 * <p>Gasta, a ponta fica na furadeira com dano {@code máximo - 1}, e não com o máximo: no 26.4 uma pilha com dano igual
 * ao máximo não é válida, e a ponta sumiria da furadeira ao ser lida de volta. Por isso ela serve {@link #uses} vezes,
 * uma a menos que a durabilidade.
 */
public class DrillheadItem extends Item {
    /** O que muda entre as pontas ({@code DrillHeadPerm}); o nível de mineração vai pelo rótulo do que ela não tira. */
    public record Perm(String name, TagKey<Item> repair, int size, int depth, TagKey<Block> incorrect, String level, float speed,
                       float attack, int maxDamage, Identifier texture) {}

    public static final Perm STEEL = new Perm("steel", SWMaterials.STEEL_INGOTS, 3, 1, BlockTags.INCORRECT_FOR_DIAMOND_TOOL, "diamond",
            10.0F, 7.0F, 10000, Steelworks.id("textures/item/steelworks/drill_diesel.png"));
    public static final Perm IRON = new Perm("iron", TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "ingots/iron")), 2, 1,
            BlockTags.INCORRECT_FOR_IRON_TOOL, "iron", 9.0F, 6.0F, 6000, Steelworks.id("textures/item/steelworks/drill_iron.png"));

    private final Perm perms;

    public DrillheadItem(Perm perms, Properties properties) {
        super(properties.stacksTo(1).durability(perms.maxDamage()).repairable(perms.repair()));
        this.perms = perms;
    }

    public Perm perms() {
        return this.perms;
    }

    /** Quantas vezes a ponta serve, nova: a durabilidade menos o dano em que ela fica gasta. */
    public static int uses(ItemStack head) {
        return wornDamage(head);
    }

    /** O dano da ponta gasta, o maior que uma pilha válida aceita. */
    public static int wornDamage(ItemStack head) {
        return head.getMaxDamage() - 1;
    }

    /** Quantas vezes a ponta ainda serve (0 quando gasta). */
    public static int usesLeft(ItemStack head) {
        return Math.max(0, wornDamage(head) - head.getDamageValue());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("desc.industrialnexus.drillhead.size", this.perms.size(), this.perms.depth()).withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("desc.industrialnexus.drillhead.level",
                Component.translatable("desc.industrialnexus.drillhead.level." + this.perms.level())).withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("desc.industrialnexus.drillhead.speed", format(this.perms.speed())).withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("desc.industrialnexus.drillhead.damage", format(this.perms.attack())).withStyle(ChatFormatting.GRAY));
        int max = uses(stack);
        int left = usesLeft(stack);
        tooltip.accept(Component.translatable("desc.industrialnexus.info.durability").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(left + "/" + max).withStyle(status((float) left / max))));
    }

    /** A cor do que resta ({@code DrillItem.appendHoverText}): vermelho abaixo de 10%, laranja de 30, amarelo de 60. */
    static ChatFormatting status(float quote) {
        return quote < 0.1 ? ChatFormatting.RED : quote < 0.3 ? ChatFormatting.GOLD : quote < 0.6 ? ChatFormatting.YELLOW : ChatFormatting.GREEN;
    }

    /** {@code Utils.formatDouble(x, "0.###")}. */
    private static String format(float value) {
        return new java.text.DecimalFormat("0.###", java.text.DecimalFormatSymbols.getInstance(java.util.Locale.ROOT)).format(value);
    }

    /**
     * Os blocos em volta do que se cavou ({@code getExtraBlocksDug}): um quadrado do tamanho da ponta, de frente para a
     * face atingida, tantos de fundo quanto ela vai. Nas pontas de lado par o quadrado puxa para o lado da face onde o
     * golpe caiu. Só entram os que a furadeira tira, que dão drop e que não são bem mais duros que o do meio.
     *
     * @param center o bloco do meio como era (o jogo já o tirou do mundo quando a furadeira é avisada)
     */
    public List<BlockPos> extraBlocksDug(Level level, Player player, BlockHitResult hit, BlockState center) {
        Direction side = hit.getDirection();
        Direction.Axis axis = side.getAxis();
        int diameter = this.perms.size();
        int depth = this.perms.depth();
        BlockPos hitPos = hit.getBlockPos();
        BlockPos start = hitPos;
        float maxHardness = 1.0F;
        if (!center.isAir()) maxHardness = center.getDestroyProgress(player, level, hitPos) * 0.4F;
        if (maxHardness < 0.0F) maxHardness = 0.0F;
        if (diameter % 2 == 0) {
            float hx = (float) hit.getLocation().x - hitPos.getX();
            float hy = (float) hit.getLocation().y - hitPos.getY();
            float hz = (float) hit.getLocation().z - hitPos.getZ();
            if (axis == Direction.Axis.Y && hx < 0.5 || axis == Direction.Axis.Z && hx < 0.5) start = start.offset(-diameter / 2, 0, 0);
            if (axis != Direction.Axis.Y && hy < 0.5) start = start.offset(0, -diameter / 2, 0);
            if (axis == Direction.Axis.Y && hz < 0.5 || axis == Direction.Axis.X && hz < 0.5) start = start.offset(0, 0, -diameter / 2);
        } else {
            start = start.offset(-(axis == Direction.Axis.X ? 0 : diameter / 2), -(axis == Direction.Axis.Y ? 0 : diameter / 2),
                    -(axis == Direction.Axis.Z ? 0 : diameter / 2));
        }
        List<BlockPos> out = new ArrayList<>();
        for (int dd = 0; dd < depth; dd++) {
            for (int dw = 0; dw < diameter; dw++) {
                for (int dh = 0; dh < diameter; dh++) {
                    BlockPos pos = start.offset(axis == Direction.Axis.X ? dd : dw, axis == Direction.Axis.Y ? dd : dh,
                            axis == Direction.Axis.Y ? dh : axis == Direction.Axis.X ? dw : dd);
                    if (pos.equals(hitPos)) continue;
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir()) continue;
                    float hardness = state.getDestroyProgress(player, level, pos);
                    if (player.hasCorrectToolForDrops(state) && MiningDrillItem.isEffective(state) && hardness >= maxHardness) out.add(pos);
                }
            }
        }
        return out;
    }
}
