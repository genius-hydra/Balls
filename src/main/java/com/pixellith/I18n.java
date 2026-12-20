package com.pixellith;

import java.util.List;
import java.util.Map;

/**
 * Multi-language UI strings (English, Español, Français, Deutsch, 日本語).
 * 1:1 port of src/i18n.js.
 */
public final class I18n {
    private I18n() {}

    public static final class LangOption {
        public final String code;
        public final String label;

        public LangOption(String code, String label) {
            this.code = code;
            this.label = label;
        }
    }

    public static final List<LangOption> LANGS = List.of(
        new LangOption("en", "English"),
        new LangOption("es", "Español"),
        new LangOption("fr", "Français"),
        new LangOption("de", "Deutsch"),
        new LangOption("ja", "日本語")
    );

    private static final Map<String, Map<String, String>> DICT = Map.of(
        "en", Map.ofEntries(
            Map.entry("pixels", "Pixels"),
            Map.entry("perSec", "per sec"),
            Map.entry("balls", "Balls"),
            Map.entry("destroyed", "Destroyed"),
            Map.entry("explored", "Explored"),
            Map.entry("tabBalls", "Balls"),
            Map.entry("tabUpgrades", "Upgrades"),
            Map.entry("tabCodex", "Codex"),
            Map.entry("tabStats", "Stats"),
            Map.entry("buy", "Buy"),
            Map.entry("unlock", "Unlock"),
            Map.entry("max", "MAX"),
            Map.entry("play", "Enter World"),
            Map.entry("resume", "Resume Mining"),
            Map.entry("newSeed", "New Seed"),
            Map.entry("toolMine", "Mine"),
            Map.entry("toolLaunch", "Launch"),
            Map.entry("toolBomb", "Pulse"),
            Map.entry("settings", "Settings"),
            Map.entry("save", "Save"),
            Map.entry("saved", "Game Saved"),
            Map.entry("paused", "Paused"),
            Map.entry("masterVol", "Master Volume"),
            Map.entry("musicVol", "Music Volume"),
            Map.entry("sfxVol", "SFX Volume"),
            Map.entry("graphics", "Graphics"),
            Map.entry("language", "Language"),
            Map.entry("goldenTitle", "GOLDEN PIXEL DISCOVERED"),
            Map.entry("goldenSub", "Amid 10,240,000 pixels, you uncovered the one true Golden Pixel."),
            Map.entry("continueEndless", "Continue Mining")
        ),
        "es", Map.ofEntries(
            Map.entry("pixels", "Píxeles"),
            Map.entry("perSec", "por seg"),
            Map.entry("balls", "Bolas"),
            Map.entry("destroyed", "Destruidos"),
            Map.entry("explored", "Explorado"),
            Map.entry("tabBalls", "Bolas"),
            Map.entry("tabUpgrades", "Mejoras"),
            Map.entry("tabCodex", "Códice"),
            Map.entry("tabStats", "Datos"),
            Map.entry("buy", "Comprar"),
            Map.entry("unlock", "Abrir"),
            Map.entry("max", "MÁX"),
            Map.entry("play", "Entrar"),
            Map.entry("resume", "Continuar"),
            Map.entry("newSeed", "Nueva Semilla"),
            Map.entry("toolMine", "Minar"),
            Map.entry("toolLaunch", "Lanzar"),
            Map.entry("toolBomb", "Pulso"),
            Map.entry("settings", "Ajustes"),
            Map.entry("save", "Guardar"),
            Map.entry("saved", "Guardado"),
            Map.entry("paused", "Pausa"),
            Map.entry("masterVol", "Volumen General"),
            Map.entry("musicVol", "Música"),
            Map.entry("sfxVol", "Efectos"),
            Map.entry("graphics", "Gráficos"),
            Map.entry("language", "Idioma"),
            Map.entry("goldenTitle", "PÍXEL DORADO ENCONTRADO"),
            Map.entry("goldenSub", "Entre 10,240,000 píxeles, descubriste el único Píxel Dorado."),
            Map.entry("continueEndless", "Seguir Minando")
        ),
        "fr", Map.ofEntries(
            Map.entry("pixels", "Pixels"),
            Map.entry("perSec", "par sec"),
            Map.entry("balls", "Billes"),
            Map.entry("destroyed", "Détruits"),
            Map.entry("explored", "Exploré"),
            Map.entry("tabBalls", "Billes"),
            Map.entry("tabUpgrades", "Amélior."),
            Map.entry("tabCodex", "Codex"),
            Map.entry("tabStats", "Stats"),
            Map.entry("buy", "Acheter"),
            Map.entry("unlock", "Débloquer"),
            Map.entry("max", "MAX"),
            Map.entry("play", "Entrer"),
            Map.entry("resume", "Reprendre"),
            Map.entry("newSeed", "Nouvelle Graine"),
            Map.entry("toolMine", "Miner"),
            Map.entry("toolLaunch", "Lancer"),
            Map.entry("toolBomb", "Onde"),
            Map.entry("settings", "Paramètres"),
            Map.entry("save", "Sauver"),
            Map.entry("saved", "Sauvegardé"),
            Map.entry("paused", "Pause"),
            Map.entry("masterVol", "Volume Global"),
            Map.entry("musicVol", "Musique"),
            Map.entry("sfxVol", "Effets"),
            Map.entry("graphics", "Graphismes"),
            Map.entry("language", "Langue"),
            Map.entry("goldenTitle", "PIXEL D’OR DÉCOUVERT"),
            Map.entry("goldenSub", "Parmi 10 240 000 pixels, vous avez trouvé le Pixel d’Or unique."),
            Map.entry("continueEndless", "Continuer")
        ),
        "de", Map.ofEntries(
            Map.entry("pixels", "Pixel"),
            Map.entry("perSec", "pro Sek"),
            Map.entry("balls", "Kugeln"),
            Map.entry("destroyed", "Zerstört"),
            Map.entry("explored", "Erkundet"),
            Map.entry("tabBalls", "Kugeln"),
            Map.entry("tabUpgrades", "Upgrades"),
            Map.entry("tabCodex", "Kodex"),
            Map.entry("tabStats", "Statistik"),
            Map.entry("buy", "Kaufen"),
            Map.entry("unlock", "Freisch."),
            Map.entry("max", "MAX"),
            Map.entry("play", "Welt betreten"),
            Map.entry("resume", "Weiterspielen"),
            Map.entry("newSeed", "Neuer Seed"),
            Map.entry("toolMine", "Abbauen"),
            Map.entry("toolLaunch", "Werfen"),
            Map.entry("toolBomb", "Impuls"),
            Map.entry("settings", "Optionen"),
            Map.entry("save", "Speichern"),
            Map.entry("saved", "Gespeichert"),
            Map.entry("paused", "Pausiert"),
            Map.entry("masterVol", "Gesamtlautstärke"),
            Map.entry("musicVol", "Musik"),
            Map.entry("sfxVol", "Effekte"),
            Map.entry("graphics", "Grafik"),
            Map.entry("language", "Sprache"),
            Map.entry("goldenTitle", "GOLDENES PIXEL ENTDECKT"),
            Map.entry("goldenSub", "Unter 10.240.000 Pixeln hast du das eine Goldene Pixel gefunden."),
            Map.entry("continueEndless", "Weitermachen")
        ),
        "ja", Map.ofEntries(
            Map.entry("pixels", "ピクセル"),
            Map.entry("perSec", "毎秒"),
            Map.entry("balls", "ボール"),
            Map.entry("destroyed", "破壊数"),
            Map.entry("explored", "探索率"),
            Map.entry("tabBalls", "ボール"),
            Map.entry("tabUpgrades", "強化"),
            Map.entry("tabCodex", "図鑑"),
            Map.entry("tabStats", "統計"),
            Map.entry("buy", "購入"),
            Map.entry("unlock", "解放"),
            Map.entry("max", "MAX"),
            Map.entry("play", "ワールド開始"),
            Map.entry("resume", "再開"),
            Map.entry("newSeed", "新シード"),
            Map.entry("toolMine", "採掘"),
            Map.entry("toolLaunch", "発射"),
            Map.entry("toolBomb", "パルス"),
            Map.entry("settings", "設定"),
            Map.entry("save", "保存"),
            Map.entry("saved", "保存しました"),
            Map.entry("paused", "一時停止"),
            Map.entry("masterVol", "マスター音量"),
            Map.entry("musicVol", "BGM音量"),
            Map.entry("sfxVol", "効果音"),
            Map.entry("graphics", "画質"),
            Map.entry("language", "言語"),
            Map.entry("goldenTitle", "ゴールデンピクセル発見"),
            Map.entry("goldenSub", "1,024万ピクセルの中から唯一の黄金ピクセルを発見しました。"),
            Map.entry("continueEndless", "採掘を続ける")
        )
    );

    public static String t(String lang, String key) {
        Map<String, String> m = DICT.get(lang);
        if (m != null && m.containsKey(key)) return m.get(key);
        Map<String, String> en = DICT.get("en");
        return en.getOrDefault(key, key);
    }
}
