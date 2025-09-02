package br.com.matiastgm.attributesetterreforged.item.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

import static com.mojang.brigadier.arguments.DoubleArgumentType.doubleArg;
import static com.mojang.brigadier.arguments.IntegerArgumentType.integer;
import static net.minecraft.commands.arguments.ResourceLocationArgument.id;

public class GearCommands {

    private static final SuggestionProvider<CommandSourceStack> ITEMS = (ctx, builder) ->
            SharedSuggestionProvider.suggestResource(
                    BuiltInRegistries.ITEM.keySet().stream(), builder
            );

    // propriedades suportadas para /asr gear set|remove <prop> ...
    private static final String P_DAMAGE = "damage";
    private static final String P_ATTACK_SPEED = "attack_speed";
    private static final String P_MAX_DURABILITY = "max_durability";
    private static final String P_ARMOR = "armor";
    private static final String P_ARMOR_TOUGHNESS = "armor_toughness";

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("asr")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.literal("gear")
                                .then(registerSet())
                                .then(registerRemove())
                                .then(Commands.literal("list").executes(GearHandler::execList))
                                .then(Commands.literal("reload").executes(GearHandler::execReload))
                                .then(Commands.literal("save").executes(GearHandler::execSave))
                        )
        );

        // (opcional) manter atalhos antigos se você já os tinha:
        // /asr gear setdamage <item> <v>, etc. – não vou repetir aqui pra não poluir.
    }

    private static ArgumentBuilder<CommandSourceStack, ?> registerSet() {
        return Commands.literal("set")
                // /asr gear set damage <item> <valor>
                .then(Commands.literal(P_DAMAGE)
                        .then(Commands.argument("item", id()).suggests(ITEMS)
                                .then(Commands.argument("value", doubleArg(-1_000_000.0, 1_000_000.0))
                                        .executes(GearHandler::execSetDamage))))
        // /asr gear set attack_speed <item> <valor>
                .then(Commands.literal(P_ATTACK_SPEED)
                .then(Commands.argument("item", id()).suggests(ITEMS)
                        .then(Commands.argument("value", doubleArg(-1_000_000.0, 1_000_000.0))
                                .executes(GearHandler::execSetAttackSpeed))))
        // /asr gear set max_durability <item> <valor>
                .then(Commands.literal(P_MAX_DURABILITY)
                .then(Commands.argument("item", id()).suggests(ITEMS)
                        .then(Commands.argument("value", integer(1, 10_000_000))
                                .executes(GearHandler::execSetDurability))))
        // /asr gear set armor <item> <valor>
                .then(Commands.literal(P_ARMOR)
                .then(Commands.argument("item", id()).suggests(ITEMS)
                        .then(Commands.argument("value", doubleArg(-1_000_000.0, 1_000_000.0))
                                .executes(GearHandler::execSetArmor))))
        // /asr gear set armor_toughness <item> <valor>
                .then(Commands.literal(P_ARMOR_TOUGHNESS)
                .then(Commands.argument("item", id()).suggests(ITEMS)
                        .then(Commands.argument("value", doubleArg(-1_000_000.0, 1_000_000.0))
                                .executes(GearHandler::execSetArmorToughness))));
    }

    private static ArgumentBuilder<CommandSourceStack, ?> registerRemove() {
        return Commands.literal("remove")
                .then(Commands.literal(P_DAMAGE)
                        .then(Commands.argument("item", id()).suggests(ITEMS)
                                .executes(GearHandler::execRemoveDamage)))
                .then(Commands.literal(P_ATTACK_SPEED)
                .then(Commands.argument("item", id()).suggests(ITEMS)
                        .executes(GearHandler::execRemoveAttackSpeed)))
                .then(Commands.literal(P_MAX_DURABILITY)
                .then(Commands.argument("item", id()).suggests(ITEMS)
                        .executes(GearHandler::execRemoveDurability)))
                .then(Commands.literal(P_ARMOR)
                .then(Commands.argument("item", id()).suggests(ITEMS)
                        .executes(GearHandler::execRemoveArmor)))
                .then(Commands.literal(P_ARMOR_TOUGHNESS)
                .then(Commands.argument("item", id()).suggests(ITEMS)
                        .executes(GearHandler::execRemoveArmorToughness)));
    }
}
