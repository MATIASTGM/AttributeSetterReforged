package br.com.matiastgm.attributesetterreforged.item;

import br.com.matiastgm.attributesetterreforged.AttributeSetterReforged;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.fml.loading.FMLPaths;

import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.*;

/**
 * Camada interna: cache em memória + persistência em disco.
 * Caminho: config/attributesetterreforged/item/*.json
 *
 * Pacote-privado de propósito; use via GearOverrides.
 */
final class GearOverrideStore {

    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .disableHtmlEscaping()
            .create();

    // caches
    private static final Map<ResourceLocation, Double>  BASE_DAMAGE      = Collections.synchronizedMap(new HashMap<>());
    private static final Map<ResourceLocation, Double>  ATTACK_SPEED     = Collections.synchronizedMap(new HashMap<>());
    private static final Map<ResourceLocation, Integer> MAX_DURABILITY   = Collections.synchronizedMap(new HashMap<>());
    private static final Map<ResourceLocation, Double>  ARMOR            = Collections.synchronizedMap(new HashMap<>());
    private static final Map<ResourceLocation, Double>  ARMOR_TOUGHNESS  = Collections.synchronizedMap(new HashMap<>());

    private GearOverrideStore() {}

    // ===== getters usados pela fachada =====
    static Double  getBaseDamage(ResourceLocation id)     { return BASE_DAMAGE.get(id); }
    static Double  getAttackSpeed(ResourceLocation id)    { return ATTACK_SPEED.get(id); }
    static Integer getMaxDurability(ResourceLocation id)  { return MAX_DURABILITY.get(id); }
    static Double  getArmor(ResourceLocation id)          { return ARMOR.get(id); }
    static Double  getArmorToughness(ResourceLocation id) { return ARMOR_TOUGHNESS.get(id); }

    // ===== mutators usados pela fachada =====
    static void putBaseDamage(ResourceLocation id, double v)     { BASE_DAMAGE.put(id, v); }
    static void removeBaseDamage(ResourceLocation id)            { BASE_DAMAGE.remove(id); }
    static void putAttackSpeed(ResourceLocation id, double v)    { ATTACK_SPEED.put(id, v); }
    static void removeAttackSpeed(ResourceLocation id)           { ATTACK_SPEED.remove(id); }
    static void putMaxDurability(ResourceLocation id, int v)     { MAX_DURABILITY.put(id, v); }
    static void removeMaxDurability(ResourceLocation id)         { MAX_DURABILITY.remove(id); }
    static void putArmor(ResourceLocation id, double v)          { ARMOR.put(id, v); }
    static void removeArmor(ResourceLocation id)                 { ARMOR.remove(id); }
    static void putArmorToughness(ResourceLocation id, double v) { ARMOR_TOUGHNESS.put(id, v); }
    static void removeArmorToughness(ResourceLocation id)        { ARMOR_TOUGHNESS.remove(id); }

    static Set<ResourceLocation> allItems() {
        Set<ResourceLocation> ids = new HashSet<>();
        ids.addAll(BASE_DAMAGE.keySet());
        ids.addAll(ATTACK_SPEED.keySet());
        ids.addAll(MAX_DURABILITY.keySet());
        ids.addAll(ARMOR.keySet());
        ids.addAll(ARMOR_TOUGHNESS.keySet());
        return ids;
    }

    // ===================== IO (em config/) =====================
    /** Pasta base: config/attributesetterreforged/item */
    private static Path baseDir() {
        return FMLPaths.CONFIGDIR.get()
                .resolve("attributesetterreforged")
                .resolve("item");
    }

    /** Mantém assinatura com server por compat, mas usa config/ */
    private static Path dir(@SuppressWarnings("unused") MinecraftServer server) {
        return baseDir();
    }

    /** Nome do arquivo: namespace_path.json (ex.: minecraft_iron_chestplate.json) */
    private static Path fileFor(MinecraftServer server, ResourceLocation id) {
        String base = id.getNamespace() + "_" + id.getPath().replace('/', '_') + ".json";
        return dir(server).resolve(base);
    }

    static void loadAll(MinecraftServer server) {
        BASE_DAMAGE.clear();
        ATTACK_SPEED.clear();
        MAX_DURABILITY.clear();
        ARMOR.clear();
        ARMOR_TOUGHNESS.clear();

        Path d = dir(server);
        try {
            if (!Files.isDirectory(d)) return;
            try (var s = Files.list(d)) {
                s.filter(p -> p.getFileName().toString().endsWith(".json"))
                        .forEach(GearOverrideStore::loadOne);
            }
        } catch (Exception e) {
            AttributeSetterReforged.LOGGER.warn("Falha listando overrides: {}", e.getMessage());
        }
    }

    static void saveAll(MinecraftServer server) {
        for (var id : allItems()) {
            saveItem(server, id);
        }
    }

    private static void loadOne(Path file) {
        try {
            String txt = Files.readString(file);
            JsonObject root = GSON.fromJson(txt, JsonObject.class);
            if (root == null) return;

            // Descobre o item pelo nome do arquivo (ou campo "item")
            String base = file.getFileName().toString();
            if (base.endsWith(".json")) base = base.substring(0, base.length() - 5);
            ResourceLocation itemId = parseIdFromFilename(base);
            if (itemId == null && root.has("item")) {
                itemId = ResourceLocation.tryParse(root.get("item").getAsString());
            }
            if (itemId == null) return;

            if (root.has("damage"))          BASE_DAMAGE.put(itemId, root.get("damage").getAsDouble());
            if (root.has("attack_speed"))    ATTACK_SPEED.put(itemId, root.get("attack_speed").getAsDouble());
            if (root.has("max_durability"))  MAX_DURABILITY.put(itemId, Math.max(1, root.get("max_durability").getAsInt()));
            if (root.has("armor"))           ARMOR.put(itemId, root.get("armor").getAsDouble());
            if (root.has("armor_toughness")) ARMOR_TOUGHNESS.put(itemId, root.get("armor_toughness").getAsDouble());
        } catch (Exception e) {
            AttributeSetterReforged.LOGGER.warn("Erro lendo {}: {}", file, e.getMessage());
        }
    }

    static void saveItem(MinecraftServer server, ResourceLocation id) {
        Path file = fileFor(server, id);
        try {
            Files.createDirectories(file.getParent());
            boolean hasAny =
                    BASE_DAMAGE.containsKey(id) ||
                            ATTACK_SPEED.containsKey(id) ||
                            MAX_DURABILITY.containsKey(id) ||
                            ARMOR.containsKey(id) ||
                            ARMOR_TOUGHNESS.containsKey(id);

            if (!hasAny) {
                Files.deleteIfExists(file);
                return;
            }

            JsonObject root = new JsonObject();
            root.addProperty("item", id.toString());
            if (BASE_DAMAGE.containsKey(id))       root.addProperty("damage", BASE_DAMAGE.get(id));
            if (ATTACK_SPEED.containsKey(id))      root.addProperty("attack_speed", ATTACK_SPEED.get(id));
            if (MAX_DURABILITY.containsKey(id))    root.addProperty("max_durability", MAX_DURABILITY.get(id));
            if (ARMOR.containsKey(id))             root.addProperty("armor", ARMOR.get(id));
            if (ARMOR_TOUGHNESS.containsKey(id))   root.addProperty("armor_toughness", ARMOR_TOUGHNESS.get(id));

            String pretty = GSON.toJson(root);
            Path tmp = file.resolveSibling(file.getFileName().toString() + ".tmp");
            Files.writeString(tmp, pretty);

            try {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (Exception e) {
            AttributeSetterReforged.LOGGER.warn("Falha ao salvar {}: {}", file, e.getMessage());
        }
    }

    private static ResourceLocation parseIdFromFilename(String base) {
        if (base.contains(":")) return ResourceLocation.tryParse(base);
        int i = base.indexOf('_');
        if (i > 0 && i < base.length() - 1) {
            return new ResourceLocation(base.substring(0, i), base.substring(i + 1));
        }
        return null;
    }
}
