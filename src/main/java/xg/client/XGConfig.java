package xg.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

/** Simple settings saved to config/xgclient.json */
public class XGConfig {
    public static boolean hud = true;
    public static boolean fps = true;
    public static boolean cps = true;
    public static boolean coords = true;
    public static boolean ping = true;
    public static boolean keystrokes = true;
    public static boolean toggleSprint = true;
    public static boolean fullbright = false;
    public static boolean zoom = true;
    public static boolean presetApplied = false;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("xgclient.json");
    }

    private static boolean b(JsonObject o, String key, boolean def) {
        return o.has(key) ? o.get(key).getAsBoolean() : def;
    }

    public static void load() {
        try {
            Path p = file();
            if (!Files.exists(p)) return;
            JsonObject o = JsonParser.parseString(Files.readString(p)).getAsJsonObject();
            hud = b(o, "hud", hud);
            fps = b(o, "fps", fps);
            cps = b(o, "cps", cps);
            coords = b(o, "coords", coords);
            ping = b(o, "ping", ping);
            keystrokes = b(o, "keystrokes", keystrokes);
            toggleSprint = b(o, "toggleSprint", toggleSprint);
            fullbright = b(o, "fullbright", fullbright);
            zoom = b(o, "zoom", zoom);
            presetApplied = b(o, "presetApplied", presetApplied);
        } catch (Exception ignored) {
        }
    }

    public static void save() {
        try {
            JsonObject o = new JsonObject();
            o.addProperty("hud", hud);
            o.addProperty("fps", fps);
            o.addProperty("cps", cps);
            o.addProperty("coords", coords);
            o.addProperty("ping", ping);
            o.addProperty("keystrokes", keystrokes);
            o.addProperty("toggleSprint", toggleSprint);
            o.addProperty("fullbright", fullbright);
            o.addProperty("zoom", zoom);
            o.addProperty("presetApplied", presetApplied);
            Files.writeString(file(), GSON.toJson(o));
        } catch (Exception ignored) {
        }
    }
}
