package com.quiettone.manhunt;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class QuietManhuntMessages {

    private static final Gson   GSON              = new GsonBuilder().setPrettyPrinting().create();
    private static final List<String> DEFAULT_LANGS = List.of("en_us", "tr_tr");
    private static final Map<String, Map<String, String>> DEFAULT   = new HashMap<>();
    private static final Map<String, Map<String, String>> OVERRIDES = new HashMap<>();
    private static final Set<String> WARNED = ConcurrentHashMap.newKeySet();

    private static Plugin plugin;
    private static Path   configDir;
    private static Config config = new Config();

    private QuietManhuntMessages() {}

    public static void init(Plugin owner) {
        plugin    = owner;
        configDir = owner.getDataFolder().toPath();
        try {
            Files.createDirectories(configDir.resolve("lang"));
            copyDefaultConfig();
            copyDefaultLanguages();
            loadConfig();
            loadLanguages();
        } catch (IOException e) {
            owner.getLogger().warning("Failed to load messages: " + e.getMessage());
        }
    }

    /** Per-player language text. */
    public static String text(Player player, String key, Map<String, String> ph) {
        return resolve(player, key, ph);
    }

    /** Per-player language text for any CommandSender. */
    public static String text(CommandSender sender, String key, Map<String, String> ph) {
        return resolve(sender instanceof Player p ? p : null, key, ph);
    }

    /** Server language text — use for GUIs and broadcasts. */
    public static String s(String key, Map<String, String> ph) {
        return resolve(null, key, ph);
    }

    /** Server language text with no placeholders. */
    public static String s(String key) {
        return resolve(null, key, Map.of());
    }

    /** Sends per-player localised message to every online player. */
    public static void broadcast(String key, Map<String, String> ph) {
        for (Player p : Bukkit.getOnlinePlayers()) {
            p.sendMessage(text(p, key, ph));
        }
    }

    /** Convenience: single placeholder. */
    public static Map<String, String> of(String k, Object v) {
        return Map.of(k, String.valueOf(v));
    }

    /** Convenience: two placeholders. */
    public static Map<String, String> of(String k1, Object v1, String k2, Object v2) {
        return Map.of(k1, String.valueOf(v1), k2, String.valueOf(v2));
    }

    /** Convenience: three placeholders. */
    public static Map<String, String> of(String k1, Object v1, String k2, Object v2, String k3, Object v3) {
        return Map.of(k1, String.valueOf(v1), k2, String.valueOf(v2), k3, String.valueOf(v3));
    }

    /** No placeholders shorthand. */
    public static Map<String, String> no() {
        return Map.of();
    }

    // ── internals ──────────────────────────────────────────────────────────────

    private static String resolve(Player player, String key, Map<String, String> ph) {
        String lang = languageFor(player);
        String msg  = lookup(lang, key);
        if (msg == null) msg = lookup(config.fallbackLanguage, key);
        if (msg == null) {
            warnMissing(key, lang);
            return key;
        }
        for (Map.Entry<String, String> e : ph.entrySet()) {
            msg = msg.replace("{" + e.getKey() + "}", e.getValue());
        }
        return msg;
    }

    @SuppressWarnings("deprecation")
    private static String languageFor(Player player) {
        if ("server".equalsIgnoreCase(config.languageMode) || player == null) {
            return normalizeLanguage(config.serverLanguage);
        }
        return normalizeLanguage(player.getLocale());
    }

    private static String lookup(String lang, String key) {
        String n = normalizeLanguage(lang);
        Map<String, String> ov = OVERRIDES.get(n);
        if (ov != null && ov.containsKey(key)) return ov.get(key);
        Map<String, String> def = DEFAULT.get(n);
        if (def != null && def.containsKey(key)) return def.get(key);
        return null;
    }

    private static String normalizeLanguage(String lang) {
        if (lang == null || lang.isBlank()) return "en_us";
        return lang.toLowerCase(Locale.ROOT);
    }

    private static void copyDefaultConfig() throws IOException {
        Path p = configDir.resolve("config.json");
        if (Files.exists(p)) return;
        try (Writer w = Files.newBufferedWriter(p, StandardCharsets.UTF_8)) {
            GSON.toJson(new Config(), w);
        }
    }

    private static void copyDefaultLanguages() throws IOException {
        for (String lang : DEFAULT_LANGS) {
            Path target = configDir.resolve("lang").resolve(lang + ".json");
            if (Files.exists(target)) continue;
            String resource = "assets/quietmanhunt/lang/" + lang + ".json";
            try (InputStream in = plugin.getResource(resource)) {
                if (in != null) Files.copy(in, target);
            }
        }
    }

    private static void loadConfig() throws IOException {
        Path p = configDir.resolve("config.json");
        try (Reader r = Files.newBufferedReader(p, StandardCharsets.UTF_8)) {
            Config loaded = GSON.fromJson(r, Config.class);
            if (loaded != null) config = loaded;
        }
    }

    private static void loadLanguages() throws IOException {
        DEFAULT.clear();
        OVERRIDES.clear();

        for (String lang : DEFAULT_LANGS) {
            String resource = "assets/quietmanhunt/lang/" + lang + ".json";
            try (InputStream in = plugin.getResource(resource)) {
                if (in != null) DEFAULT.put(lang, parseJson(in));
            }
        }

        Path langDir = configDir.resolve("lang");
        try (var paths = Files.list(langDir)) {
            paths.filter(p -> p.getFileName().toString().endsWith(".json"))
                 .forEach(QuietManhuntMessages::loadOverride);
        }
    }

    private static void loadOverride(Path path) {
        String fname = path.getFileName().toString();
        String lang  = normalizeLanguage(fname.substring(0, fname.length() - ".json".length()));
        try (InputStream in = Files.newInputStream(path)) {
            OVERRIDES.put(lang, parseJson(in));
        } catch (IOException e) {
            plugin.getLogger().warning("Failed to load lang override " + path + ": " + e.getMessage());
        }
    }

    private static Map<String, String> parseJson(InputStream in) throws IOException {
        JsonObject obj = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        Map<String, String> map = new HashMap<>();
        for (Map.Entry<String, JsonElement> e : obj.entrySet()) {
            if (e.getValue().isJsonPrimitive()) map.put(e.getKey(), e.getValue().getAsString());
        }
        return map;
    }

    private static void warnMissing(String key, String lang) {
        if (WARNED.add(lang + ":" + key)) {
            plugin.getLogger().warning("Missing translation '" + key + "' for lang '" + lang + "'");
        }
    }

    private static final class Config {
        String languageMode     = "server";
        String serverLanguage   = "tr_tr";
        String fallbackLanguage = "en_us";
    }
}
