package br.com.matiastgm.attributesetterreforged.entity;

import br.com.matiastgm.attributesetterreforged.AttributeSetterReforged;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

public final class AttributeOverrides {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    // Atributos base por entidade
    private static final Map<ResourceLocation, Map<ResourceLocation, Double>> OVERRIDES = new HashMap<>();
    // XP por entidade
    private static final Map<ResourceLocation, Integer> XP_OVERRIDES = new HashMap<>();

    // --------- Caminhos ---------
    private static Path rootDir(MinecraftServer server) {
        return server.getFile("config").toPath()
                .resolve("attributesetterreforged");
    }
    private static Path entitiesDir(MinecraftServer server) {
        return rootDir(server).resolve("entities");
    }
    private static Path fileFor(MinecraftServer server, ResourceLocation entityId) {
        String name = entityId.getNamespace() + "_" + entityId.getPath() + ".json";
        return entitiesDir(server).resolve(name);
    }

    // === Helpers de listagem/consulta ===
    public static Set<ResourceLocation> allEntities() {
        // união de entidades que têm atributos OU xp
        java.util.LinkedHashSet<ResourceLocation> s = new java.util.LinkedHashSet<>(OVERRIDES.keySet());
        s.addAll(XP_OVERRIDES.keySet());
        return java.util.Collections.unmodifiableSet(s);
    }

    public static int attributesCount(ResourceLocation ent) {
        var m = OVERRIDES.get(ent);
        return (m == null) ? 0 : m.size();
    }

    public static boolean hasAttribute(ResourceLocation ent, ResourceLocation attrId) {
        var m = OVERRIDES.get(ent);
        return m != null && m.containsKey(attrId);
    }


    // --------- API pública ---------
    public static void loadAll(MinecraftServer server) {
        OVERRIDES.clear();
        XP_OVERRIDES.clear();

        Path dir = entitiesDir(server);
        try {
            Files.createDirectories(dir);
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir, "*.json")) {
                for (Path p : stream) {
                    loadOne(p);
                }
            }
        } catch (IOException e) {
            AttributeSetterReforged.LOGGER.error("Falha ao ler overrides: {}", e.getMessage(), e);
        }
    }

    public static boolean set(MinecraftServer server, ResourceLocation entityId,
                              ResourceLocation attrId, double baseValue) {
        EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(entityId);
        Attribute attr = ForgeRegistries.ATTRIBUTES.getValue(attrId);
        if (type == null || attr == null) return false;

        OVERRIDES.computeIfAbsent(entityId, k -> new HashMap<>()).put(attrId, baseValue);
        saveEntity(server, entityId);
        return true;
    }

    public static boolean remove(MinecraftServer server, ResourceLocation entityId,
                                 ResourceLocation attrId) {
        Map<ResourceLocation, Double> map = OVERRIDES.get(entityId);
        if (map == null) return false;
        boolean removed = (map.remove(attrId) != null);
        if (removed) {
            if (map.isEmpty()) OVERRIDES.remove(entityId);
            saveEntity(server, entityId);
        }
        return removed;
    }

    public static Map<ResourceLocation, Map<ResourceLocation, Double>> all() {
        Map<ResourceLocation, Map<ResourceLocation, Double>> copy = new LinkedHashMap<>();
        for (var e : OVERRIDES.entrySet()) {
            copy.put(e.getKey(), Collections.unmodifiableMap(e.getValue()));
        }
        return Collections.unmodifiableMap(copy);
    }

    public static Map<ResourceLocation, Double> of(ResourceLocation entityId) {
        Map<ResourceLocation, Double> m = OVERRIDES.get(entityId);
        return (m == null) ? Map.of() : Collections.unmodifiableMap(m);
    }

    public static void applyTo(LivingEntity living) {
        ResourceLocation entId = ForgeRegistries.ENTITY_TYPES.getKey(living.getType());
        if (entId == null) return;

        Map<ResourceLocation, Double> map = OVERRIDES.get(entId);
        if (map == null || map.isEmpty()) return;

        for (var e : map.entrySet()) {
            Attribute attr = ForgeRegistries.ATTRIBUTES.getValue(e.getKey());
            if (attr == null) continue;

            AttributeInstance inst = living.getAttribute(attr);
            if (inst == null) continue; // a entidade não possui esse atributo
            inst.setBaseValue(e.getValue());

            // Se for max_health, sincroniza a vida atual
            if (attr.equals(Attributes.MAX_HEALTH)) {
                double max = inst.getValue();
                if (living.getHealth() < max) {
                    living.setHealth((float) max);
                }
            }
        }
    }

    // --------- XP ---------
    public static Integer xpOf(ResourceLocation entityId) {
        return XP_OVERRIDES.get(entityId);
    }

    public static boolean setXp(MinecraftServer server, ResourceLocation entityId, int xp) {
        if (ForgeRegistries.ENTITY_TYPES.getValue(entityId) == null) return false;
        XP_OVERRIDES.put(entityId, Math.max(0, xp));
        saveEntity(server, entityId);
        return true;
    }

    public static boolean removeXp(MinecraftServer server, ResourceLocation entityId) {
        boolean removed = (XP_OVERRIDES.remove(entityId) != null);
        if (removed) saveEntity(server, entityId);
        return removed;
    }

    // --------- Carregar / Salvar ---------
    private static void loadOne(Path file) {
        try (BufferedReader r = Files.newBufferedReader(file)) {
            JsonObject obj = GSON.fromJson(r, JsonObject.class);
            if (obj == null) return;

            String baseName = file.getFileName().toString();
            int dot = baseName.lastIndexOf('.');
            String base = (dot >= 0) ? baseName.substring(0, dot) : baseName;

            ResourceLocation entId = parseEntityIdFromFilename(base);
            if (entId == null) return;

            // atributos
            Map<ResourceLocation, Double> map = new HashMap<>();
            for (String key : obj.keySet()) {
                if ("xp_drop".equals(key)) continue;
                ResourceLocation attrId = ResourceLocation.tryParse(key);
                if (attrId == null) continue;
                try {
                    map.put(attrId, obj.get(key).getAsDouble());
                } catch (Exception ignored) {}
            }
            if (!map.isEmpty()) OVERRIDES.put(entId, map);

            // xp opcional
            if (obj.has("xp_drop")) {
                try {
                    int xp = obj.get("xp_drop").getAsInt();
                    XP_OVERRIDES.put(entId, Math.max(0, xp));
                } catch (Exception ignored) {}
            }
        } catch (Exception e) {
            AttributeSetterReforged.LOGGER.warn("Erro lendo {}: {}", file, e.getMessage());
        }
    }

    private static ResourceLocation parseEntityIdFromFilename(String base) {
        if (base.contains(":")) return ResourceLocation.tryParse(base);
        int i = base.indexOf('_');
        if (i > 0 && i < base.length() - 1) {
            return new ResourceLocation(base.substring(0, i), base.substring(i + 1));
        }
        return null;
    }

    private static void saveEntity(MinecraftServer server, ResourceLocation entityId) {
        Path dir = entitiesDir(server);
        Path file = fileFor(server, entityId);
        try {
            Files.createDirectories(dir);

            Map<ResourceLocation, Double> map = OVERRIDES.get(entityId);
            Integer xp = XP_OVERRIDES.get(entityId);

            // Se não há nada para essa entidade, apaga o arquivo (limpeza)
            if ((map == null || map.isEmpty()) && xp == null) {
                try { Files.deleteIfExists(file); } catch (IOException ignored) {}
                return;
            }

            JsonObject obj = new JsonObject();
            if (map != null) {
                for (var e : map.entrySet()) {
                    obj.addProperty(e.getKey().toString(), e.getValue());
                }
            }
            if (xp != null) {
                obj.addProperty("xp_drop", Math.max(0, xp));
            }

            saveJsonAtomically(file, obj);
        } catch (IOException e) {
            AttributeSetterReforged.LOGGER.error("Falha ao salvar {}: {}", file, e.getMessage(), e);
        }
    }

    private static void saveJsonAtomically(Path file, JsonObject obj) throws IOException {
        Path tmp = Files.createTempFile(file.getParent(), file.getFileName().toString(), ".tmp");
        try (BufferedWriter w = Files.newBufferedWriter(tmp, StandardOpenOption.TRUNCATE_EXISTING)) {
            GSON.toJson(obj, w);
        }
        try {
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
