package br.com.matiastgm.attributesetterreforged.item;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;

import java.util.Set;

/**
 * Fachada pública para leitura/alteração dos overrides.
 * Mantém 100% da API já usada pelo mod.
 */
public class GearOverrides {

    // ====== API de consulta ======
    public static Double  baseDamageOf(ResourceLocation id)     { return GearOverrideStore.getBaseDamage(id); }
    public static Double  attackSpeedOf(ResourceLocation id)    { return GearOverrideStore.getAttackSpeed(id); }
    public static Integer maxDurabilityOf(ResourceLocation id)  { return GearOverrideStore.getMaxDurability(id); }
    public static Double  armorOf(ResourceLocation id)          { return GearOverrideStore.getArmor(id); }
    public static Double  armorToughnessOf(ResourceLocation id) { return GearOverrideStore.getArmorToughness(id); }

    public static Set<ResourceLocation> allItems() {
        return GearOverrideStore.allItems();
    }

    // ====== API de alteração (salva na hora) ======
    public static boolean setBaseDamage(MinecraftServer server, ResourceLocation id, double v) {
        if (!isValidItem(id)) return false;
        GearOverrideStore.putBaseDamage(id, v);
        GearOverrideStore.saveItem(server, id);
        return true;
    }

    public static boolean removeBaseDamage(MinecraftServer server, ResourceLocation id) {
        if (!isValidItem(id)) return false;
        GearOverrideStore.removeBaseDamage(id);
        GearOverrideStore.saveItem(server, id);
        return true;
    }

    public static boolean setAttackSpeed(MinecraftServer server, ResourceLocation id, double v) {
        if (!isValidItem(id)) return false;
        GearOverrideStore.putAttackSpeed(id, v);
        GearOverrideStore.saveItem(server, id);
        return true;
    }

    public static boolean removeAttackSpeed(MinecraftServer server, ResourceLocation id) {
        if (!isValidItem(id)) return false;
        GearOverrideStore.removeAttackSpeed(id);
        GearOverrideStore.saveItem(server, id);
        return true;
    }

    public static boolean setMaxDurability(MinecraftServer server, ResourceLocation id, int v) {
        if (!isValidItem(id)) return false;
        GearOverrideStore.putMaxDurability(id, v);
        GearOverrideStore.saveItem(server, id);
        return true;
    }

    public static boolean removeMaxDurability(MinecraftServer server, ResourceLocation id) {
        if (!isValidItem(id)) return false;
        GearOverrideStore.removeMaxDurability(id);
        GearOverrideStore.saveItem(server, id);
        return true;
    }

    public static boolean setArmor(MinecraftServer server, ResourceLocation id, double v) {
        if (!isValidItem(id)) return false;
        GearOverrideStore.putArmor(id, v);
        GearOverrideStore.saveItem(server, id);
        return true;
    }

    public static boolean removeArmor(MinecraftServer server, ResourceLocation id) {
        if (!isValidItem(id)) return false;
        GearOverrideStore.removeArmor(id);
        GearOverrideStore.saveItem(server, id);
        return true;
    }

    public static boolean setArmorToughness(MinecraftServer server, ResourceLocation id, double v) {
        if (!isValidItem(id)) return false;
        GearOverrideStore.putArmorToughness(id, v);
        GearOverrideStore.saveItem(server, id);
        return true;
    }

    public static boolean removeArmorToughness(MinecraftServer server, ResourceLocation id) {
        if (!isValidItem(id)) return false;
        GearOverrideStore.removeArmorToughness(id);
        GearOverrideStore.saveItem(server, id);
        return true;
    }

    // ====== IO (delegado) ======
    public static void loadAll(MinecraftServer server) { GearOverrideStore.loadAll(server); }
    public static void saveAll(MinecraftServer server) { GearOverrideStore.saveAll(server); }

    // ====== util ======
    private static boolean isValidItem(ResourceLocation id) {
        return BuiltInRegistries.ITEM.containsKey(id);
    }
}
