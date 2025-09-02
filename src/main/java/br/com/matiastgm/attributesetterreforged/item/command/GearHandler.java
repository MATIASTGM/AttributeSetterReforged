package br.com.matiastgm.attributesetterreforged.item.command;

import br.com.matiastgm.attributesetterreforged.item.GearOverrides;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import static com.mojang.brigadier.arguments.DoubleArgumentType.getDouble;
import static com.mojang.brigadier.arguments.IntegerArgumentType.getInteger;

public class GearHandler {

    // ===== SET =====
    public static int execSetDamage(CommandContext<CommandSourceStack> ctx) {
        var src = ctx.getSource();
        ResourceLocation item = ResourceLocationArgument.getId(ctx, "item");
        double v = getDouble(ctx, "value");
        boolean ok = GearOverrides.setBaseDamage(src.getServer(), item, v);
        return ok ? ok(src, "Dano base", item, v) : fail(src, "Dano base", item);
    }

    public static int execSetAttackSpeed(CommandContext<CommandSourceStack> ctx) {
        var src = ctx.getSource();
        ResourceLocation item = ResourceLocationArgument.getId(ctx, "item");
        double v = getDouble(ctx, "value");
        boolean ok = GearOverrides.setAttackSpeed(src.getServer(), item, v);
        return ok ? ok(src, "Velocidade de ataque", item, v) : fail(src, "Velocidade de ataque", item);
    }

    public static int execSetDurability(CommandContext<CommandSourceStack> ctx) {
        var src = ctx.getSource();
        ResourceLocation item = ResourceLocationArgument.getId(ctx, "item");
        int max = getInteger(ctx, "value");
        boolean ok = GearOverrides.setMaxDurability(src.getServer(), item, max);
        return ok ? ok(src, "Durabilidade máxima", item, max) : fail(src, "Durabilidade máxima", item);
    }

    public static int execSetArmor(CommandContext<CommandSourceStack> ctx) {
        var src = ctx.getSource();
        ResourceLocation item = ResourceLocationArgument.getId(ctx, "item");
        double v = getDouble(ctx, "value");
        boolean ok = GearOverrides.setArmor(src.getServer(), item, v);
        return ok ? ok(src, "Armadura", item, v) : fail(src, "Armadura", item);
    }

    public static int execSetArmorToughness(CommandContext<CommandSourceStack> ctx) {
        var src = ctx.getSource();
        ResourceLocation item = ResourceLocationArgument.getId(ctx, "item");
        double v = getDouble(ctx, "value");
        boolean ok = GearOverrides.setArmorToughness(src.getServer(), item, v);
        return ok ? ok(src, "Tenacidade da armadura", item, v) : fail(src, "Tenacidade da armadura", item);
    }

    // ===== REMOVE =====
    public static int execRemoveDamage(CommandContext<CommandSourceStack> ctx) {
        var src = ctx.getSource();
        ResourceLocation item = ResourceLocationArgument.getId(ctx, "item");
        boolean ok = GearOverrides.removeBaseDamage(src.getServer(), item);
        return ok ? removed(src, "Dano base", item) : fail(src, "Dano base", item);
    }

    public static int execRemoveAttackSpeed(CommandContext<CommandSourceStack> ctx) {
        var src = ctx.getSource();
        ResourceLocation item = ResourceLocationArgument.getId(ctx, "item");
        boolean ok = GearOverrides.removeAttackSpeed(src.getServer(), item);
        return ok ? removed(src, "Velocidade de ataque", item) : fail(src, "Velocidade de ataque", item);
    }

    public static int execRemoveDurability(CommandContext<CommandSourceStack> ctx) {
        var src = ctx.getSource();
        ResourceLocation item = ResourceLocationArgument.getId(ctx, "item");
        boolean ok = GearOverrides.removeMaxDurability(src.getServer(), item);
        return ok ? removed(src, "Durabilidade máxima", item) : fail(src, "Durabilidade máxima", item);
    }

    public static int execRemoveArmor(CommandContext<CommandSourceStack> ctx) {
        var src = ctx.getSource();
        ResourceLocation item = ResourceLocationArgument.getId(ctx, "item");
        boolean ok = GearOverrides.removeArmor(src.getServer(), item);
        return ok ? removed(src, "Armadura", item) : fail(src, "Armadura", item);
    }

    public static int execRemoveArmorToughness(CommandContext<CommandSourceStack> ctx) {
        var src = ctx.getSource();
        ResourceLocation item = ResourceLocationArgument.getId(ctx, "item");
        boolean ok = GearOverrides.removeArmorToughness(src.getServer(), item);
        return ok ? removed(src, "Tenacidade da armadura", item) : fail(src, "Tenacidade da armadura", item);
    }

    // ===== LIST / RELOAD / SAVE ===== (mantidos)
    public static int execList(CommandContext<CommandSourceStack> ctx) {
        var src = ctx.getSource();
        var ids = GearOverrides.allItems().stream().sorted(ResourceLocation::compareNamespaced).toList();
        if (ids.isEmpty()) {
            src.sendSuccess(() -> Component.literal("Nenhum item com override."), false);
            return 0;
        }
        src.sendSuccess(() -> Component.literal("Itens com override (" + ids.size() + "):"), false);
        for (var id : ids) src.sendSuccess(() -> Component.literal(" - " + id), false);
        return ids.size();
    }

    public static int execReload(CommandContext<CommandSourceStack> ctx) {
        var src = ctx.getSource();
        GearOverrides.loadAll(src.getServer());
        src.sendSuccess(() -> Component.literal("Overrides recarregados dos arquivos."), true);
        return 1;
    }

    public static int execSave(CommandContext<CommandSourceStack> ctx) {
        var src = ctx.getSource();
        GearOverrides.loadAll(src.getServer());
        src.sendSuccess(() -> Component.literal("Overrides salvos em disco."), true);
        return 1;
    }

    // ===== helpers =====
    private static boolean itemExists(ResourceLocation id) {
        return BuiltInRegistries.ITEM.containsKey(id);
    }

    private static int ok(CommandSourceStack src, String what, ResourceLocation id, double v) {
        if (!itemExists(id)) {
            src.sendFailure(Component.literal("Item não existe: " + id));
            return 0;
        }
        src.sendSuccess(() -> Component.literal(what + " de " + id + " definido para " + v), true);
        return 1;
    }

    private static int ok(CommandSourceStack src, String what, ResourceLocation id, int v) {
        if (!itemExists(id)) {
            src.sendFailure(Component.literal("Item não existe: " + id));
            return 0;
        }
        src.sendSuccess(() -> Component.literal(what + " de " + id + " definido para " + v), true);
        return 1;
    }

    private static int removed(CommandSourceStack src, String what, ResourceLocation id) {
        if (!itemExists(id)) {
            src.sendFailure(Component.literal("Item não existe: " + id));
            return 0;
        }
        src.sendSuccess(() -> Component.literal(what + " de " + id + " removido (voltou ao vanilla)"), true);
        return 1;
    }

    private static int fail(CommandSourceStack src, String what, ResourceLocation id) {
        src.sendFailure(Component.literal("Falha ao ajustar " + what + " de " + id));
        return 0;
    }
}
