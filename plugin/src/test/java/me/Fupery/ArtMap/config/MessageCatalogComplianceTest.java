package me.Fupery.ArtMap.config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.Test;

public class MessageCatalogComplianceTest {

    private static final List<String> REQUIRED_LOCALES = Arrays.asList(
            "en_US", "ko_KR", "ja_JP", "zh_CN", "zh_TW", "vi_VN");
    private static final Set<String> ALLOWED_SHARED_KEYS = new LinkedHashSet<>(Arrays.asList(
            "prefix",
            "COMMAND_SAVE", "COMMAND_DELETE", "COMMAND_PREVIEW", "COMMAND_RESTORE", "COMMAND_BACKUP",
            "COMMAND_LOOKUP", "COMMAND_EXPORT", "COMMAND_IMPORT", "COMMAND_REPAIR", "COMMAND_CLEAR",
            "MENU_HEADER", "ILLEGAL_EXPRESSIONS"));
    private static final List<String> LOCALIZED_SENTINELS = Arrays.asList(
            "INVALID_DATA_TABLES", "SAVE_ARTWORK", "SEARCH_PREVIEW_HOVER", "MENU_RECIPE",
            "BUTTON_DELETE_TEXT", "HELP_GETTING_STARTED", "INFO_DYES", "TOOL_PAINTBUCKET",
            "RECIPE_EASEL", "CONSOLE_HELP", "DYE_BLUE", "DYE_WHITE", "CONVERT_EXPORT_COMPLETE");
    private static final List<String> ENGLISH_LEFTOVERS = Arrays.asList(
            "Getting Started", "Click to", "Left-Click", "Right-Click", "Choose a",
            "Invalid data tables", "A broken map", "Paint Brush", "Console Commands",
            "You cannot", "You do not", "Recipe for", "Dyes for painting");

    @Test
    public void requiredLocalesHaveTheEnglishFallbackKeySet() {
        YamlConfiguration english = load("en_US");
        Set<String> expected = keys(english);

        for (String locale : REQUIRED_LOCALES) {
            YamlConfiguration catalog = load(locale);
            assertEquals(locale + " message keys must match en_US", expected, keys(catalog));
        }
    }

    @Test
    public void translatedCatalogsDoNotMirrorEnglishFallbackText() {
        YamlConfiguration english = load("en_US");

        for (String locale : REQUIRED_LOCALES) {
            if ("en_US".equals(locale)) {
                continue;
            }
            YamlConfiguration catalog = load(locale);
            for (String key : LOCALIZED_SENTINELS) {
                assertFalse(locale + " must localize " + key,
                        value(english, key).equals(value(catalog, key)));
            }
            for (String key : keys(english)) {
                if (ALLOWED_SHARED_KEYS.contains(key)) {
                    continue;
                }
                assertFalse(locale + " still mirrors English fallback for " + key,
                        value(english, key).equals(value(catalog, key)));
            }
            for (String phrase : ENGLISH_LEFTOVERS) {
                assertFalse(locale + " still contains English phrase: " + phrase,
                        catalog.saveToString().contains(phrase));
            }
        }
    }

    private static YamlConfiguration load(String locale) {
        File file = messagesDirectory().resolve(locale + ".yml").toFile();
        assertTrue("Missing message catalog " + file.getAbsolutePath(), file.isFile());
        return YamlConfiguration.loadConfiguration(file);
    }

    private static Path messagesDirectory() {
        Path multiModulePath = Paths.get("plugin/src/main/resources/messages");
        if (Files.isDirectory(multiModulePath)) {
            return multiModulePath;
        }
        return Paths.get("src/main/resources/messages");
    }

    private static Set<String> keys(YamlConfiguration configuration) {
        return new LinkedHashSet<>(configuration.getKeys(false));
    }

    private static String value(YamlConfiguration configuration, String key) {
        return configuration.getString(key, "");
    }
}
