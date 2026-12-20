package com.pixellith;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.pixellith.Constants.*;

/**
 * Save/Load persistence using compact modified-chunk delta bitsets (2 KB / chunk)
 * and JSON format 1:1 compatible with src/save.js.
 */
public final class SaveManager {
    private SaveManager() {}

    private static final Path SAVE_DIR = Paths.get(System.getProperty("user.home"), ".pixellith10m");
    private static final Path SAVE_FILE = SAVE_DIR.resolve("autosave_v1.json");

    public static final class SavePayload {
        public int version = 2;
        public int seed;
        public double playTime;
        public double camX;
        public double camY;
        public double zoom;
        public boolean goldenFound;
        public Map<String, Object> economy;
        public List<String> achievements;
        public List<String> relicsDiscovered;
        public List<Integer> upgradesCollected;
        public byte[] fog;
        public List<World.ModifiedChunk> chunks;
        public List<int[]> balls;
        public long savedAt;
    }

    public static Map<String, Object> serializeEconomy(Economy econ) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("pixels", econ.pixels);
        m.put("totalEarned", econ.totalEarned);
        m.put("totalBallsBought", econ.totalBallsBought);
        m.put("skillPoints", econ.skillPoints);
        m.put("totalSkillPoints", econ.totalSkillPoints);
        m.put("nextMilestone", econ.nextMilestone);
        m.put("relicStars", econ.relicStars);

        List<Integer> owned = new ArrayList<>(econ.owned.length);
        for (int v : econ.owned) owned.add(v);
        m.put("owned", owned);

        List<Integer> unlocked = new ArrayList<>(econ.unlocked.length);
        for (int v : econ.unlocked) unlocked.add(v);
        m.put("unlocked", unlocked);

        m.put("ballUpgrades", econ.ballUpgrades);
        m.put("globalUpgrades", econ.globalUpgrades);
        m.put("skillNodes", econ.skillNodes);
        m.put("bonusDamageMult", econ.bonusDamageMult);
        m.put("bonusSpeedMult", econ.bonusSpeedMult);
        m.put("bonusValueMult", econ.bonusValueMult);
        m.put("bonusBallCap", econ.bonusBallCap);
        m.put("upgradesFound", econ.upgradesFound);
        m.put("relicsFound", econ.relicsFound);
        m.put("guidingBalls", econ.guidingBalls);
        return m;
    }

    @SuppressWarnings("unchecked")
    public static void deserializeEconomy(Economy econ, Map<String, Object> data) {
        if (data == null) return;
        econ.pixels = asDouble(data.get("pixels"), 0);
        econ.totalEarned = asDouble(data.get("totalEarned"), 0);
        econ.totalBallsBought = asInt(data.get("totalBallsBought"), 0);
        econ.skillPoints = data.containsKey("skillPoints") ? asInt(data.get("skillPoints"), 2) : 2;
        econ.totalSkillPoints = Math.max(econ.skillPoints, asInt(data.get("totalSkillPoints"), econ.skillPoints));
        econ.nextMilestone = Math.max(60, asInt(data.get("nextMilestone"), 60));
        econ.relicStars = asInt(data.get("relicStars"), 0);

        Object ownedObj = data.get("owned");
        if (ownedObj instanceof List<?> list) {
            for (int i = 0; i < Math.min(list.size(), econ.owned.length); i++) {
                econ.owned[i] = asInt(list.get(i), 0);
            }
        }
        Object unlockedObj = data.get("unlocked");
        if (unlockedObj instanceof List<?> list) {
            for (int i = 0; i < Math.min(list.size(), econ.unlocked.length); i++) {
                econ.unlocked[i] = asInt(list.get(i), 0);
            }
            econ.unlocked[BALL_TYPE.STANDARD] = 1;
            econ.unlocked[BALL_TYPE.SMASH] = 1;
            econ.unlocked[BALL_TYPE.DIRECTIONAL] = 1;
            econ.unlocked[BALL_TYPE.POISON] = 1;
        }
        Object buObj = data.get("ballUpgrades");
        if (buObj instanceof List<?> list) {
            for (int i = 0; i < Math.min(list.size(), econ.ballUpgrades.size()); i++) {
                if (list.get(i) instanceof Map<?, ?> bm) {
                    Map<String, Integer> target = econ.ballUpgrades.get(i);
                    for (Map.Entry<?, ?> e : bm.entrySet()) {
                        target.put(String.valueOf(e.getKey()), asInt(e.getValue(), 0));
                    }
                }
            }
        }
        Object guObj = data.get("globalUpgrades");
        if (guObj instanceof Map<?, ?> gm) {
            for (Map.Entry<?, ?> e : gm.entrySet()) {
                econ.globalUpgrades.put(String.valueOf(e.getKey()), asInt(e.getValue(), 0));
            }
        }
        for (SkillTree.SkillNode n : SkillTree.SKILL_NODES) {
            econ.skillNodes.put(n.id, 0);
        }
        Object snObj = data.get("skillNodes");
        if (snObj instanceof Map<?, ?> sm) {
            for (SkillTree.SkillNode n : SkillTree.SKILL_NODES) {
                if (asInt(sm.get(n.id), 0) != 0) {
                    econ.skillNodes.put(n.id, 1);
                }
            }
        }
        econ.recomputeSkillStats();

        econ.bonusDamageMult = asDouble(data.get("bonusDamageMult"), 1.0);
        if (econ.bonusDamageMult == 0) econ.bonusDamageMult = 1.0;
        econ.bonusSpeedMult = asDouble(data.get("bonusSpeedMult"), 1.0);
        if (econ.bonusSpeedMult == 0) econ.bonusSpeedMult = 1.0;
        econ.bonusValueMult = asDouble(data.get("bonusValueMult"), 1.0);
        if (econ.bonusValueMult == 0) econ.bonusValueMult = 1.0;
        econ.bonusBallCap = asInt(data.get("bonusBallCap"), 0);
        econ.upgradesFound = asInt(data.get("upgradesFound"), 0);
        econ.relicsFound = asInt(data.get("relicsFound"), 0);
        econ.guidingBalls = Math.min(econ.maxGuidingBalls, asInt(data.get("guidingBalls"), 0));
    }

    public static String exportSaveJSON(SavePayload payload) {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("version", payload.version);
        root.put("seed", Integer.toUnsignedLong(payload.seed));
        root.put("playTime", payload.playTime);
        root.put("camX", payload.camX);
        root.put("camY", payload.camY);
        root.put("zoom", payload.zoom);
        root.put("goldenFound", payload.goldenFound);
        root.put("economy", payload.economy);
        root.put("achievements", payload.achievements != null ? payload.achievements : List.of());
        root.put("relicsDiscovered", payload.relicsDiscovered != null ? payload.relicsDiscovered : List.of());
        root.put("upgradesCollected", payload.upgradesCollected != null ? payload.upgradesCollected : List.of());

        List<Integer> fogList = new ArrayList<>(payload.fog != null ? payload.fog.length : 0);
        if (payload.fog != null) {
            for (byte b : payload.fog) fogList.add(b & 0xFF);
        }
        root.put("fog", fogList);

        List<Map<String, Object>> chunkList = new ArrayList<>();
        if (payload.chunks != null) {
            for (World.ModifiedChunk mc : payload.chunks) {
                Map<String, Object> cm = new LinkedHashMap<>();
                cm.put("cIdx", mc.cIdx);
                cm.put("b64", Base64.getEncoder().encodeToString(mc.bitset));
                chunkList.add(cm);
            }
        }
        root.put("chunks", chunkList);

        List<List<Integer>> ballsList = new ArrayList<>();
        if (payload.balls != null) {
            for (int[] b : payload.balls) {
                ballsList.add(List.of(b[0], b[1], b[2]));
            }
        }
        root.put("balls", ballsList);
        root.put("savedAt", payload.savedAt);
        return toJson(root);
    }

    @SuppressWarnings("unchecked")
    public static SavePayload importSaveJSON(String jsonStr) {
        Object parsed = parseJson(jsonStr);
        if (!(parsed instanceof Map<?, ?> raw)) {
            throw new IllegalArgumentException("Invalid save JSON");
        }
        SavePayload p = new SavePayload();
        p.version = asInt(raw.get("version"), 2);
        p.seed = (int) asLong(raw.get("seed"), 133742069L);
        p.playTime = asDouble(raw.get("playTime"), 0);
        p.camX = raw.containsKey("camX") ? asDouble(raw.get("camX"), WORLD_W * 0.5) : WORLD_W * 0.5;
        p.camY = raw.containsKey("camY") ? asDouble(raw.get("camY"), WORLD_H * 0.5) : WORLD_H * 0.5;
        p.zoom = raw.containsKey("zoom") ? asDouble(raw.get("zoom"), 11.5) : 11.5;
        p.goldenFound = Boolean.TRUE.equals(raw.get("goldenFound"));

        Object econObj = raw.get("economy");
        if (econObj instanceof Map<?, ?> em) {
            p.economy = (Map<String, Object>) em;
        }

        p.achievements = toStringList(raw.get("achievements"));
        p.relicsDiscovered = toStringList(raw.get("relicsDiscovered"));
        p.upgradesCollected = toIntList(raw.get("upgradesCollected"));

        Object fogObj = raw.get("fog");
        if (fogObj instanceof List<?> fl && !fl.isEmpty()) {
            byte[] fog = new byte[fl.size()];
            for (int i = 0; i < fl.size(); i++) fog[i] = (byte) asInt(fl.get(i), 0);
            p.fog = fog;
        }

        p.chunks = new ArrayList<>();
        Object chunksObj = raw.get("chunks");
        if (chunksObj instanceof List<?> cl) {
            for (Object item : cl) {
                if (item instanceof Map<?, ?> cm) {
                    int cIdx = asInt(cm.get("cIdx"), -1);
                    String b64 = String.valueOf(cm.get("b64"));
                    if (cIdx >= 0 && b64 != null) {
                        p.chunks.add(new World.ModifiedChunk(cIdx, Base64.getDecoder().decode(b64)));
                    }
                }
            }
        }

        Object ballsObj = raw.get("balls");
        if (ballsObj instanceof List<?> bl) {
            p.balls = new ArrayList<>(bl.size());
            for (Object item : bl) {
                if (item instanceof List<?> arr && arr.size() >= 3) {
                    p.balls.add(new int[] {asInt(arr.get(0), 0), asInt(arr.get(1), 0), asInt(arr.get(2), 0)});
                }
            }
        }
        p.savedAt = asLong(raw.get("savedAt"), 0L);
        return p;
    }

    public static boolean saveGameState(SavePayload payload) {
        try {
            Files.createDirectories(SAVE_DIR);
            String json = exportSaveJSON(payload);
            Files.writeString(SAVE_FILE, json, StandardCharsets.UTF_8);
            return true;
        } catch (IOException err) {
            System.err.println("Save failed: " + err.getMessage());
            return false;
        }
    }

    public static SavePayload loadGameState() {
        try {
            if (!Files.exists(SAVE_FILE)) return null;
            String json = Files.readString(SAVE_FILE, StandardCharsets.UTF_8);
            return importSaveJSON(json);
        } catch (Exception err) {
            System.err.println("Load failed: " + err.getMessage());
            return null;
        }
    }

    public static void clearGameState() {
        try {
            Files.deleteIfExists(SAVE_FILE);
        } catch (IOException ignored) {}
    }

    // ── Minimal dependency-free JSON serializer & parser ──

    private static String toJson(Object obj) {
        StringBuilder sb = new StringBuilder(4096);
        writeJson(sb, obj);
        return sb.toString();
    }

    private static void writeJson(StringBuilder sb, Object obj) {
        if (obj == null) {
            sb.append("null");
        } else if (obj instanceof Boolean b) {
            sb.append(b ? "true" : "false");
        } else if (obj instanceof Integer || obj instanceof Long) {
            sb.append(obj);
        } else if (obj instanceof Double d) {
            if (!Double.isFinite(d)) sb.append("null");
            else if (d == Math.rint(d) && Math.abs(d) < 1e15) sb.append((long) d.doubleValue());
            else sb.append(d);
        } else if (obj instanceof Number n) {
            sb.append(n);
        } else if (obj instanceof String s) {
            writeJsonString(sb, s);
        } else if (obj instanceof Map<?, ?> map) {
            sb.append('{');
            boolean first = true;
            for (Map.Entry<?, ?> e : map.entrySet()) {
                if (!first) sb.append(',');
                first = false;
                writeJsonString(sb, String.valueOf(e.getKey()));
                sb.append(':');
                writeJson(sb, e.getValue());
            }
            sb.append('}');
        } else if (obj instanceof Iterable<?> it) {
            sb.append('[');
            boolean first = true;
            for (Object item : it) {
                if (!first) sb.append(',');
                first = false;
                writeJson(sb, item);
            }
            sb.append(']');
        } else {
            writeJsonString(sb, String.valueOf(obj));
        }
    }

    private static void writeJsonString(StringBuilder sb, String s) {
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
                }
            }
        }
        sb.append('"');
    }

    private static Object parseJson(String src) {
        return new JsonParser(src).parse();
    }

    private static final class JsonParser {
        private final String s;
        private int pos;

        JsonParser(String s) {
            this.s = s;
        }

        Object parse() {
            skipWs();
            Object v = parseValue();
            skipWs();
            return v;
        }

        private void skipWs() {
            while (pos < s.length() && Character.isWhitespace(s.charAt(pos))) pos++;
        }

        private Object parseValue() {
            skipWs();
            if (pos >= s.length()) throw new IllegalArgumentException("Unexpected end of JSON");
            char c = s.charAt(pos);
            return switch (c) {
                case '{' -> parseObject();
                case '[' -> parseArray();
                case '"' -> parseString();
                case 't', 'f' -> parseBoolean();
                case 'n' -> parseNull();
                default -> parseNumber();
            };
        }

        private Map<String, Object> parseObject() {
            pos++; // {
            Map<String, Object> m = new LinkedHashMap<>();
            skipWs();
            if (pos < s.length() && s.charAt(pos) == '}') { pos++; return m; }
            while (pos < s.length()) {
                skipWs();
                String key = parseString();
                skipWs();
                if (pos >= s.length() || s.charAt(pos) != ':') throw new IllegalArgumentException("Expected ':'");
                pos++;
                Object val = parseValue();
                m.put(key, val);
                skipWs();
                if (pos < s.length() && s.charAt(pos) == ',') { pos++; continue; }
                if (pos < s.length() && s.charAt(pos) == '}') { pos++; break; }
                throw new IllegalArgumentException("Expected ',' or '}' in object");
            }
            return m;
        }

        private List<Object> parseArray() {
            pos++; // [
            List<Object> list = new ArrayList<>();
            skipWs();
            if (pos < s.length() && s.charAt(pos) == ']') { pos++; return list; }
            while (pos < s.length()) {
                list.add(parseValue());
                skipWs();
                if (pos < s.length() && s.charAt(pos) == ',') { pos++; continue; }
                if (pos < s.length() && s.charAt(pos) == ']') { pos++; break; }
                throw new IllegalArgumentException("Expected ',' or ']' in array");
            }
            return list;
        }

        private String parseString() {
            if (s.charAt(pos) != '"') throw new IllegalArgumentException("Expected '\"'");
            pos++;
            StringBuilder sb = new StringBuilder();
            while (pos < s.length()) {
                char c = s.charAt(pos++);
                if (c == '"') return sb.toString();
                if (c == '\\') {
                    char esc = s.charAt(pos++);
                    switch (esc) {
                        case '"', '\\', '/' -> sb.append(esc);
                        case 'b' -> sb.append('\b');
                        case 'f' -> sb.append('\f');
                        case 'n' -> sb.append('\n');
                        case 'r' -> sb.append('\r');
                        case 't' -> sb.append('\t');
                        case 'u' -> {
                            String hex = s.substring(pos, pos + 4);
                            sb.append((char) Integer.parseInt(hex, 16));
                            pos += 4;
                        }
                        default -> throw new IllegalArgumentException("Invalid escape \\" + esc);
                    }
                } else {
                    sb.append(c);
                }
            }
            throw new IllegalArgumentException("Unterminated string");
        }

        private Boolean parseBoolean() {
            if (s.startsWith("true", pos)) { pos += 4; return Boolean.TRUE; }
            if (s.startsWith("false", pos)) { pos += 5; return Boolean.FALSE; }
            throw new IllegalArgumentException("Invalid boolean");
        }

        private Object parseNull() {
            if (s.startsWith("null", pos)) { pos += 4; return null; }
            throw new IllegalArgumentException("Invalid null");
        }

        private Number parseNumber() {
            int start = pos;
            if (s.charAt(pos) == '-') pos++;
            boolean isFloat = false;
            while (pos < s.length()) {
                char c = s.charAt(pos);
                if (c >= '0' && c <= '9') pos++;
                else if (c == '.' || c == 'e' || c == 'E' || c == '+' || c == '-') { isFloat = true; pos++; }
                else break;
            }
            String num = s.substring(start, pos);
            if (isFloat) return Double.parseDouble(num);
            long lv = Long.parseLong(num);
            if (lv >= Integer.MIN_VALUE && lv <= Integer.MAX_VALUE) return (int) lv;
            return lv;
        }
    }

    private static int asInt(Object o, int def) {
        if (o instanceof Number n) return n.intValue();
        return def;
    }

    private static long asLong(Object o, long def) {
        if (o instanceof Number n) return n.longValue();
        return def;
    }

    private static double asDouble(Object o, double def) {
        if (o instanceof Number n) return n.doubleValue();
        return def;
    }

    private static List<String> toStringList(Object o) {
        List<String> out = new ArrayList<>();
        if (o instanceof List<?> l) {
            for (Object item : l) out.add(String.valueOf(item));
        }
        return out;
    }

    private static List<Integer> toIntList(Object o) {
        List<Integer> out = new ArrayList<>();
        if (o instanceof List<?> l) {
            for (Object item : l) out.add(asInt(item, 0));
        }
        return out;
    }
}
