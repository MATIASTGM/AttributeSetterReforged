package br.com.matiastgm.attributesetterreforged.command;

import br.com.matiastgm.attributesetterreforged.AttributeOverrides;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Predicate;

public final class AtributoCommandHandler {
    private AtributoCommandHandler() {}

    // ========= CONFIG PAGINAÇÃO =========
    private static final int DEFAULT_LIMIT = 10;
    private static final int MAX_LIMIT = 100;

    // ========= ATRIBUTOS =========
    public static int execSet(CommandContext<CommandSourceStack> ctx) {
        ResourceLocation ent = ResourceLocationArgument.getId(ctx, "entidade");
        ResourceLocation attr = ResourceLocationArgument.getId(ctx, "atributo");
        double val = DoubleArgumentType.getDouble(ctx, "valor");

        boolean ok = AttributeOverrides.set(ctx.getSource().getServer(), ent, attr, val);
        if (!ok) { fail(ctx, "Entidade ou atributo inválido."); return 0; }
        ok(ctx, "Override salvo: %s | %s = %s".formatted(ent, attr, val));
        return 1;
    }

    public static int execRemove(CommandContext<CommandSourceStack> ctx) {
        ResourceLocation ent = ResourceLocationArgument.getId(ctx, "entidade");
        ResourceLocation attr = ResourceLocationArgument.getId(ctx, "atributo");

        boolean ok = AttributeOverrides.remove(ctx.getSource().getServer(), ent, attr);
        if (!ok) { fail(ctx, "Nada para remover."); return 0; }
        ok(ctx, "Override removido: %s | %s".formatted(ent, attr));
        return 1;
    }

    // ========= XP =========
    public static int execSetXp(CommandContext<CommandSourceStack> ctx) {
        ResourceLocation ent = ResourceLocationArgument.getId(ctx, "entidade");
        int xp = IntegerArgumentType.getInteger(ctx, "xp");

        boolean ok = AttributeOverrides.setXp(ctx.getSource().getServer(), ent, xp);
        if (!ok) { fail(ctx, "Entidade inválida."); return 0; }
        ok(ctx, "XP de %s = %d".formatted(ent, xp));
        return 1;
    }

    public static int execRemoveXp(CommandContext<CommandSourceStack> ctx) {
        ResourceLocation ent = ResourceLocationArgument.getId(ctx, "entidade");

        boolean ok = AttributeOverrides.removeXp(ctx.getSource().getServer(), ent);
        if (!ok) { fail(ctx, "Nada para remover."); return 0; }
        ok(ctx, "XP removido de %s".formatted(ent));
        return 1;
    }

    // ========= LIST (detalhe de entidade) =========
    public static int execListOne(CommandContext<CommandSourceStack> ctx) {
        ResourceLocation ent = ResourceLocationArgument.getId(ctx, "entidade");
        var map = AttributeOverrides.of(ent);
        var xp  = AttributeOverrides.xpOf(ent);

        if (map.isEmpty() && xp == null) {
            ok(ctx, "Sem overrides para " + ent);
            return 1;
        }
        msg(ctx, "Overrides de " + ent + ":");
        map.forEach((attr, val) -> msg(ctx, "  " + attr + " = " + val));
        if (xp != null) msg(ctx, "  xp_drop = " + xp);
        return 1;
    }

    // ========= LIST (paginado) =========
    public static int execListDefault(CommandContext<CommandSourceStack> ctx) {
        return showList(ctx, 1, DEFAULT_LIMIT, e -> true, "Todos");
    }

    public static int execListPage(CommandContext<CommandSourceStack> ctx) {
        int page = IntegerArgumentType.getInteger(ctx, "page");
        return showList(ctx, page, DEFAULT_LIMIT, e -> true, "Todos");
    }

    public static int execListPageWithLimit(CommandContext<CommandSourceStack> ctx) {
        int page  = IntegerArgumentType.getInteger(ctx, "page");
        int limit = IntegerArgumentType.getInteger(ctx, "limit");
        limit = Math.max(1, Math.min(limit, MAX_LIMIT));
        return showList(ctx, page, limit, e -> true, "Todos");
    }

    public static int execListFilter(CommandContext<CommandSourceStack> ctx) {
        String text = StringArgumentType.getString(ctx, "text").toLowerCase(Locale.ROOT).trim();
        Predicate<ResourceLocation> pred = rl -> rl.toString().toLowerCase(Locale.ROOT).contains(text);
        return showList(ctx, 1, DEFAULT_LIMIT, pred, "Filtro: \"" + text + "\"");
    }

    public static int execListNamespace(CommandContext<CommandSourceStack> ctx) {
        String ns = StringArgumentType.getString(ctx, "namespace").toLowerCase(Locale.ROOT).trim();
        Predicate<ResourceLocation> pred = rl -> rl.getNamespace().equalsIgnoreCase(ns);
        return showList(ctx, 1, DEFAULT_LIMIT, pred, "Namespace: " + ns);
    }

    public static int execListByAttribute(CommandContext<CommandSourceStack> ctx) {
        ResourceLocation attrId = ResourceLocationArgument.getId(ctx, "atributo");
        Predicate<ResourceLocation> pred = rl -> AttributeOverrides.hasAttribute(rl, attrId);
        return showList(ctx, 1, DEFAULT_LIMIT, pred, "Com atributo: " + attrId);
    }

    public static int execListExport(CommandContext<CommandSourceStack> ctx) {
        var ids = new ArrayList<>(AttributeOverrides.allEntities());
        ids.sort(Comparator.comparing(ResourceLocation::toString));

        String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        Path out = ctx.getSource().getServer().getFile("config").toPath()
                .resolve("attributesetterreforged").resolve("_exports")
                .resolve("list_" + ts + ".txt");
        try {
            Files.createDirectories(out.getParent());
            try (BufferedWriter w = Files.newBufferedWriter(out, StandardOpenOption.CREATE_NEW)) {
                w.write("# AttributeSetterReforged - Export " + ts + System.lineSeparator());
                w.write("# Total de entidades com dados: " + ids.size() + System.lineSeparator());
                for (ResourceLocation ent : ids) {
                    int ac = AttributeOverrides.attributesCount(ent);
                    Integer xp = AttributeOverrides.xpOf(ent);
                    w.write(ent + " | attrs=" + ac + (xp != null ? " | xp=" + xp : "") + System.lineSeparator());
                }
            }
            ok(ctx, "Exportado para: " + out.toString());
        } catch (IOException e) {
            fail(ctx, "Falha ao exportar: " + e.getMessage());
            return 0;
        }
        return 1;
    }

    // ========= Render da listagem com navegação =========
    private static int showList(CommandContext<CommandSourceStack> ctx, int page, int limit,
                                java.util.function.Predicate<ResourceLocation> filter, String subtitle) {
        var ids = new java.util.ArrayList<ResourceLocation>();
        for (ResourceLocation rl : AttributeOverrides.allEntities()) {
            if (filter.test(rl)) ids.add(rl);
        }
        ids.sort(java.util.Comparator.comparing(ResourceLocation::toString));

        final int total  = ids.size();
        final int pages  = Math.max(1, (int) Math.ceil(total / (double) limit));
        final int curPage = Math.max(1, Math.min(page, pages));
        final int from   = (curPage - 1) * limit;
        final int to     = Math.min(total, from + limit);

        msg(ctx, "§7[ASR] " + subtitle + " — total: " + total + " | pág " + curPage + "/" + pages + " | limit " + limit);

        for (int i = from; i < to; i++) {
            ResourceLocation ent = ids.get(i);
            int ac = AttributeOverrides.attributesCount(ent);
            Integer xp = AttributeOverrides.xpOf(ent);

            var line = net.minecraft.network.chat.Component
                    .literal("• " + ent + "  (attrs: " + ac + (xp != null ? ", xp:" + xp : "") + ")")
                    .withStyle(style -> style
                            .withClickEvent(new net.minecraft.network.chat.ClickEvent(
                                    net.minecraft.network.chat.ClickEvent.Action.RUN_COMMAND, "/asr list " + ent))
                            .withHoverEvent(new net.minecraft.network.chat.HoverEvent(
                                    net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT,
                                    net.minecraft.network.chat.Component.literal("Clique para ver detalhes de " + ent)))
                    );
            ctx.getSource().sendSuccess(() -> line, false);
        }

        final int prevPage = Math.max(1, curPage - 1);
        final int nextPage = Math.min(pages, curPage + 1);

        final MutableComponent navBar = net.minecraft.network.chat.Component.empty();
        if (curPage > 1) {
            MutableComponent prev = net.minecraft.network.chat.Component.literal("[<< Prev]")
                    .withStyle(style -> style
                            .withClickEvent(new net.minecraft.network.chat.ClickEvent(
                                    net.minecraft.network.chat.ClickEvent.Action.RUN_COMMAND, "/asr list page " + prevPage))
                            .withHoverEvent(new net.minecraft.network.chat.HoverEvent(
                                    net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT,
                                    net.minecraft.network.chat.Component.literal("Ir para página " + prevPage))))
                    ;
            navBar.append(prev).append("  ");
        }
        if (curPage < pages) {
            MutableComponent next = net.minecraft.network.chat.Component.literal("[Next >>]")
                    .withStyle(style -> style
                            .withClickEvent(new net.minecraft.network.chat.ClickEvent(
                                    net.minecraft.network.chat.ClickEvent.Action.RUN_COMMAND, "/asr list page " + nextPage))
                            .withHoverEvent(new net.minecraft.network.chat.HoverEvent(
                                    net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT,
                                    net.minecraft.network.chat.Component.literal("Ir para página " + nextPage))))
                    ;
            navBar.append(next);
        }
        if (!navBar.getString().isEmpty()) {
            ctx.getSource().sendSuccess(() -> navBar, false);
        }

        msg(ctx, "§8Dicas: /asr list filter <texto> | /asr list ns <namespace> | /asr list attr <id> | /asr listp <page> <limit> | /asr list export");
        return 1;
    }

    // ========= util de mensagem =========
    private static void ok(CommandContext<CommandSourceStack> ctx, String text) {
        ctx.getSource().sendSuccess(() -> Component.literal(text), true);
    }
    private static void msg(CommandContext<CommandSourceStack> ctx, String text) {
        ctx.getSource().sendSuccess(() -> Component.literal(text), false);
    }
    private static void fail(CommandContext<CommandSourceStack> ctx, String text) {
        ctx.getSource().sendFailure(Component.literal(text));
    }
}
