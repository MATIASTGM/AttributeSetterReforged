package br.com.matiastgm.attributesetterreforged.item;

import br.com.matiastgm.attributesetterreforged.AttributeSetterReforged;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.*;
import java.util.stream.Collectors;

public class GearOverrides {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    // Já existentes
    private static final Map<ResourceLocation, Double> BASE_DAMAGE   = Collections.synchronizedMap(new HashMap<>());
    private static final Map<ResourceLocation, Double> ATTACK_SPEED  = Collections.synchronizedMap(new HashMap<>());
    private static final Map<ResourceLocation, Integer> MAX_DURABILITY = Collections.synchronizedMap(new HashMap<>());

    // Novos
    private static final Map<ResourceLocation, Double> ARMOR = Collections.synchronizedMap(new HashMap<>());
    private static final Map<ResourceLocation, Double> ARMOR_TOUGHNESS = Collections.synchronizedMap(new HashMap<>());

    // ====== API de consulta ======
    public static Double baseDamageOf(ResourceLocation id)    { return BASE_DAMAGE.get(id); }
    public static Double attackSpeedOf(ResourceLocation id)   { return ATTACK_SPEED.get(id); }
    public static Integer maxDurabilityOf(ResourceLocation id){ return MAX_DURABILITY.get(id); }
    public static Double armorOf(ResourceLocation id)         { return ARMOR.get(id); }
    public static Double armorToughnessOf(ResourceLocation id){ return ARMOR_TOUGHNESS.get(id); }

    // ====== API de alteração + persistência imediata ======
    public static boolean setBaseDamage(MinecraftServer server, ResourceLocation id, double v) {
        if (!isValidItem(id)) return false;
        BASE_DAMAGE.put(id, v);
        saveItem(server, id);
        return true;
    }
    public static boolean removeBaseDamage(MinecraftServer server, ResourceLocation id) {
        if (!isValidItem(id)) return false;
        BASE_DAMAGE.remove(id);
        saveItem(server, id);
        return true;
    }

    public static boolean setAttackSpeed(MinecraftServer server, ResourceLocation id, double v) {
        if (!isValidItem(id)) return false;
        ATTACK_SPEED.put(id, v);
        saveItem(server, id);
        return true;
    }
    public static boolean removeAttackSpeed(MinecraftServer server, ResourceLocation id) {
        if (!isValidItem(id)) return false;
        ATTACK_SPEED.remove(id);
        saveItem(server, id);
        return true;
    }

    public static boolean setMaxDurability(MinecraftServer server, ResourceLocation id, int v) {
        if (!isValidItem(id)) return false;
        MAX_DURABILITY.put(id, v);
        saveItem(server, id);
        return true;
    }
    public static boolean removeMaxDurability(MinecraftServer server, ResourceLocation id) {
        if (!isValidItem(id)) return false;
        MAX_DURABILITY.remove(id);
        saveItem(server, id);
        return true;
    }

    // NOVOS: armor / armor_toughness
    public static boolean setArmor(MinecraftServer server, ResourceLocation id, double v) {
        if (!isValidItem(id)) return false;
        ARMOR.put(id, v);
        saveItem(server, id);
        return true;
    }
    public static boolean removeArmor(MinecraftServer server, ResourceLocation id) {
        if (!isValidItem(id)) return false;
        ARMOR.remove(id);
        saveItem(server, id);
        return true;
    }

    public static boolean setArmorToughness(MinecraftServer server, ResourceLocation id, double v) {
        if (!isValidItem(id)) return false;
        ARMOR_TOUGHNESS.put(id, v);
        saveItem(server, id);
        return true;
    }
    public static boolean removeArmorToughness(MinecraftServer server, ResourceLocation id) {
        if (!isValidItem(id)) return false;
        ARMOR_TOUGHNESS.remove(id);
        saveItem(server, id);
        return true;
    }

    // ====== util ======
    private static boolean isValidItem(ResourceLocation id) {
        return BuiltInRegistries.ITEM.containsKey(id);
    }

    public static Set<ResourceLocation> allItems() {
        Set<ResourceLocation> ids = new HashSet<>();
        ids.addAll(BASE_DAMAGE.keySet());
        ids.addAll(ATTACK_SPEED.keySet());
        ids.addAll(MAX_DURABILITY.keySet());
        ids.addAll(ARMOR.keySet());
        ids.addAll(ARMOR_TOUGHNESS.keySet());
        return ids;
    }

    // ====== IO ======
    private static Path dir(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT) // raiz do mundo
                .resolve("asr").resolve("gear");
    }

    private static Path fileFor(MinecraftServer server, ResourceLocation id) {
        // Nome do arquivo: namespace_path.json (ex: minecraft_iron_chestplate.json)
        String base = id.getNamespace() + "_" + id.getPath().replace('/', '_') + ".json";
        return dir(server).resolve(base);
    }

    public static void loadAll(MinecraftServer server) {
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
                        .forEach(p -> loadOne(p));
            }
        } catch (Exception e) {
            AttributeSetterReforged.LOGGER.warn("Falha listando overrides: {}", e.getMessage());
        }
    }

    public static void saveAll(MinecraftServer server) {
        for (var id : allItems()) {
            saveItem(server, id);
        }
    }

    private static void loadOne(Path file) {
        try {
            String txt = Files.readString(file);
            JsonObject root = GSON.fromJson(txt, JsonObject.class);
            if (root == null) return;

            // tenta descobrir o item pelo próprio arquivo
            String base = file.getFileName().toString();
            if (base.endsWith(".json")) base = base.substring(0, base.length() - 5);
            ResourceLocation itemId = parseIdFromFilename(base);
            if (itemId == null) {
                // fallback: tenta por campos
                if (root.has("item")) {
                    itemId = ResourceLocation.tryParse(root.get("item").getAsString());
                }
            }
            if (itemId == null) return;

            if (root.has("damage"))           BASE_DAMAGE.put(itemId, root.get("damage").getAsDouble());
            if (root.has("attack_speed"))     ATTACK_SPEED.put(itemId, root.get("attack_speed").getAsDouble());
            if (root.has("max_durability"))   MAX_DURABILITY.put(itemId, Math.max(1, root.get("max_durability").getAsInt()));
            if (root.has("armor"))            ARMOR.put(itemId, root.get("armor").getAsDouble());
            if (root.has("armor_toughness"))  ARMOR_TOUGHNESS.put(itemId, root.get("armor_toughness").getAsDouble());
        } catch (Exception e) {
            AttributeSetterReforged.LOGGER.warn("Erro lendo {}: {}", file, e.getMessage());
        }
    }

    private static void saveItem(MinecraftServer server, ResourceLocation id) {
        Path file = fileFor(server, id);
        try {
            Files.createDirectories(file.getParent());
            boolean hasAny =
                    BASE_DAMAGE.containsKey(id) ||
                            ATTACK_SPEED.containsKey(id) ||
                            MAX_DURABILITY.containsKey(id) ||
                            ARMOR.containsKey(id) ||
                            ARMOR_TOUGHNESS.containsKey(id);

            if (!hasAny) { Files.deleteIfExists(file); return; }

            JsonObject root = new JsonObject();
            root.addProperty("item", id.toString());
            if (BASE_DAMAGE.containsKey(id))        root.addProperty("damage", BASE_DAMAGE.get(id));
            if (ATTACK_SPEED.containsKey(id))       root.addProperty("attack_speed", ATTACK_SPEED.get(id));
            if (MAX_DURABILITY.containsKey(id))     root.addProperty("max_durability", MAX_DURABILITY.get(id));
            if (ARMOR.containsKey(id))              root.addProperty("armor", ARMOR.get(id));
            if (ARMOR_TOUGHNESS.containsKey(id))    root.addProperty("armor_toughness", ARMOR_TOUGHNESS.get(id));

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
        if (i > 0 && i < base.length() - 1) return new ResourceLocation(base.substring(0, i), base.substring(i + 1));
        return null;
    }
}
