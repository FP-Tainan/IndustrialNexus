package net.industrialnexus.steelworks.command;

import net.minecraft.commands.arguments.IntegerArgument;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.industrialnexus.steelworks.mineral.MineralVein;
import net.industrialnexus.steelworks.mineral.Minerals;
import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.commands.arguments.coordinates.ColumnPosArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ColumnPos;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.phys.Vec3;

import java.text.DecimalFormat;

/**
 * {@code /steelworks mineral} ({@code CommandMineral} do IE, que lá é {@code /ie mineral}): a lista das misturas, os
 * veios de uma coluna, pôr um veio novo e mudar o esgotamento dos veios de uma coluna.
 */
public final class MineralCommand {
    private MineralCommand() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) ->
                dispatcher.register(Commands.literal("steelworks").then(create())));
    }

    /** O nível 2 do IE; o 26.4 só aceita o verificador da Mojang (uma lambda derruba o carregamento dos comandos). */
    private static final net.minecraft.server.permissions.PermissionCheck GAMEMASTER =
            new net.minecraft.server.permissions.PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER);

    public static LiteralArgumentBuilder<CommandSourceStack> create() {
        return Commands.literal("mineral")
                .then(Commands.literal("list").executes(ctx -> {
                    StringBuilder text = new StringBuilder();
                    int i = 0;
                    for (SWRecipes.MineralMix mix : SWRecipes.MINERAL.all()) text.append(i++ > 0 ? ", " : "").append(mix.id());
                    ctx.getSource().sendSuccess(() -> Component.literal(text.toString()), true);
                    return 1;
                }))
                .then(Commands.literal("get").requires(Commands.hasPermission(GAMEMASTER))
                        .executes(ctx -> {
                            var pos = ctx.getSource().getPlayerOrException().blockPosition();
                            get(ctx, new ColumnPos(pos.getX(), pos.getZ()));
                            return 1;
                        })
                        .then(Commands.argument("location", ColumnPosArgument.columnPos()).executes(ctx -> {
                            get(ctx, ColumnPosArgument.getColumnPos(ctx, "location"));
                            return 1;
                        })))
                .then(Commands.literal("put").requires(Commands.hasPermission(GAMEMASTER))
                        .then(Commands.argument("mineral", IdentifierArgument.id())
                                .suggests(net.minecraft.commands.suggestions.SuggestionProviders.serverOnly((server, ctx, builder) ->
                                        SuggestionContext.suggestResource(SWRecipes.MINERAL.all().stream().map(SWRecipes.MineralMix::id), builder)))
                                .then(Commands.argument("radius", IntegerArgument.integer(8, 64))
                                        .executes(ctx -> {
                                            put(ctx, column(ctx.getSource().getPosition()));
                                            return 1;
                                        })
                                        .then(Commands.argument("pos", ColumnPosArgument.columnPos()).executes(ctx -> {
                                            put(ctx, ColumnPosArgument.getColumnPos(ctx, "pos"));
                                            return 1;
                                        })))))
                .then(Commands.literal("setDepletion").requires(Commands.hasPermission(GAMEMASTER))
                        .then(Commands.argument("depletion", IntegerArgument.integer(0, Minerals.YIELD))
                                .executes(ctx -> {
                                    setDepletion(ctx, column(ctx.getSource().getPosition()));
                                    return 1;
                                })
                                .then(Commands.argument("pos", ColumnPosArgument.columnPos()).executes(ctx -> {
                                    setDepletion(ctx, ColumnPosArgument.getColumnPos(ctx, "pos"));
                                    return 1;
                                }))));
    }

    private static void get(CommandContext<CommandSourceStack> ctx, ColumnPos pos) {
        CommandSourceStack source = ctx.getSource();
        Minerals.WorldInfo info = Minerals.get(source.getLevel()).info(pos);
        MutableComponent out = Component.literal("");
        if (info.totalWeight() != 0) {
            DecimalFormat percent = new DecimalFormat("0.00");
            out.append(Component.translatable("chat.industrialnexus.steelworks.mineral.get", pos.x(), pos.z()));
            for (Minerals.WorldInfo.Entry entry : info.veins()) {
                MineralVein vein = entry.vein();
                double percentage = entry.weight() / (double) info.totalWeight();
                out.append(Component.literal("\n " + percent.format(percentage * 100) + "% ")
                        .append(Component.translatable(SWRecipes.MineralMix.translationKey(vein.mineralId()))).withStyle(ChatFormatting.GRAY));
                MutableComponent detail = Component.literal("\n  ").append(Component.translatable("chat.industrialnexus.steelworks.mineral.get.pos",
                        vein.pos().x(), vein.pos().z(), vein.radius())).append("\n  ");
                if (Minerals.YIELD == 0) detail.append(Component.translatable("desc.industrialnexus.steelworks.coresample.infinite"));
                else detail.append(Component.translatable("desc.industrialnexus.steelworks.coresample.yield", Minerals.YIELD - vein.depletion()));
                out.append(detail.withStyle(ChatFormatting.GRAY));
            }
        } else {
            out.append(Component.translatable("chat.industrialnexus.steelworks.mineral.get.none", pos.x(), pos.z()));
        }
        source.sendSuccess(() -> out, true);
    }

    private static void put(CommandContext<CommandSourceStack> ctx, ColumnPos pos) {
        CommandSourceStack source = ctx.getSource();
        Identifier id = IdentifierArgument.getId(ctx, "mineral");
        int radius = IntegerArgument.getInteger(ctx, "radius");
        if (SWRecipes.mineral(id) == null) {
            source.sendSuccess(() -> Component.translatable("chat.industrialnexus.steelworks.mineral.put.invalid_mineral", id.toString()), true);
            return;
        }
        Minerals.get(source.getLevel()).addVein(new MineralVein(pos, id, radius));
        source.sendSuccess(() -> Component.translatable("chat.industrialnexus.steelworks.mineral.put.success", id.toString(), radius, pos.x(), pos.z()), true);
    }

    private static void setDepletion(CommandContext<CommandSourceStack> ctx, ColumnPos pos) {
        CommandSourceStack source = ctx.getSource();
        Minerals minerals = Minerals.get(source.getLevel());
        Minerals.WorldInfo info = minerals.info(pos);
        if (info.totalWeight() > 0) {
            int depletion = IntegerArgument.getInteger(ctx, "depletion");
            for (Minerals.WorldInfo.Entry entry : info.veins()) minerals.setDepletion(entry.vein(), depletion);
            source.sendSuccess(() -> Component.translatable("chat.industrialnexus.steelworks.mineral.set_depletion.success", depletion), true);
        } else {
            source.sendSuccess(() -> Component.translatable("chat.industrialnexus.steelworks.mineral.set_depletion.no_mineral", pos.x(), pos.z()), true);
        }
    }

    private static ColumnPos column(Vec3 vec) {
        return new ColumnPos((int) vec.x, (int) vec.z);
    }
}
