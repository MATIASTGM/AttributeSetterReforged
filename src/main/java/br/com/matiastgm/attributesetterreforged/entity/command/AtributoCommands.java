package br.com.matiastgm.attributesetterreforged.entity.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraftforge.registries.ForgeRegistries;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

public final class AtributoCommands {

    private AtributoCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(root("atributo"));
        dispatcher.register(root("asr")); // alias
        // atalho para paginação + limit num único comando
        dispatcher.register(literal("asr")
                .requires(src -> src.hasPermission(2))
                .then(literal("listp")
                        .then(argument("page", IntegerArgumentType.integer(1))
                                .then(argument("limit", IntegerArgumentType.integer(1, 100))
                                        .executes(AtributoCommandHandler::execListPageWithLimit)))));
    }

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> root(String name) {
        return literal(name)
                .requires(src -> src.hasPermission(2))

                // set/remove atributos
                .then(literal("set")
                        .then(argument("entidade", ResourceLocationArgument.id())
                                .suggests((c,b)-> SharedSuggestionProvider.suggestResource(ForgeRegistries.ENTITY_TYPES.getKeys(), b))
                                .then(argument("atributo", ResourceLocationArgument.id())
                                        .suggests((c,b)-> SharedSuggestionProvider.suggestResource(ForgeRegistries.ATTRIBUTES.getKeys(), b))
                                        .then(argument("valor", DoubleArgumentType.doubleArg())
                                                .executes(AtributoCommandHandler::execSet)))))
                .then(literal("remove")
                        .then(argument("entidade", ResourceLocationArgument.id())
                                .suggests((c,b)-> SharedSuggestionProvider.suggestResource(ForgeRegistries.ENTITY_TYPES.getKeys(), b))
                                .then(argument("atributo", ResourceLocationArgument.id())
                                        .suggests((c,b)-> SharedSuggestionProvider.suggestResource(ForgeRegistries.ATTRIBUTES.getKeys(), b))
                                        .executes(AtributoCommandHandler::execRemove))))

        // XP
            .then(literal("setxp")
                .then(argument("entidade", ResourceLocationArgument.id())
                        .suggests((c,b)-> SharedSuggestionProvider.suggestResource(ForgeRegistries.ENTITY_TYPES.getKeys(), b))
                        .then(argument("xp", IntegerArgumentType.integer(0))
                                .executes(AtributoCommandHandler::execSetXp))))
                .then(literal("removexp")
                        .then(argument("entidade", ResourceLocationArgument.id())
                                .suggests((c,b)-> SharedSuggestionProvider.suggestResource(ForgeRegistries.ENTITY_TYPES.getKeys(), b))
                                .executes(AtributoCommandHandler::execRemoveXp)))

                // LISTagem
                .then(literal("list")
                        .executes(AtributoCommandHandler::execListDefault)
                        .then(literal("page")
                                .then(argument("page", IntegerArgumentType.integer(1))
                                        .executes(AtributoCommandHandler::execListPage)))
                        .then(literal("filter")
                                .then(argument("text", StringArgumentType.greedyString())
                                        .executes(AtributoCommandHandler::execListFilter)))
                        .then(literal("ns")
                                .then(argument("namespace", StringArgumentType.word())
                                        .executes(AtributoCommandHandler::execListNamespace)))
                        .then(literal("attr")
                                .then(argument("atributo", ResourceLocationArgument.id())
                                        .suggests((c,b)-> SharedSuggestionProvider.suggestResource(ForgeRegistries.ATTRIBUTES.getKeys(), b))
                                        .executes(AtributoCommandHandler::execListByAttribute)))
                        .then(literal("export")
                                .executes(AtributoCommandHandler::execListExport))
                        // detalhe de uma única entidade permanece
                        .then(argument("entidade", ResourceLocationArgument.id())
                                .suggests((c,b)-> SharedSuggestionProvider.suggestResource(ForgeRegistries.ENTITY_TYPES.getKeys(), b))
                                .executes(AtributoCommandHandler::execListOne))
                );
    }
}
