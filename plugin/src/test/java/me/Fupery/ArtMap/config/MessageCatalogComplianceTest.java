package me.Fupery.ArtMap.config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.Test;

import me.Fupery.ArtMap.api.Config.Lang;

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

    @Test
    public void sharedUiGlyphsParseAsPrivateUseCharacters() {
        for (String locale : REQUIRED_LOCALES) {
            YamlConfiguration catalog = load(locale);
            int taggedValues = 0;
            for (String key : keys(catalog)) {
                String value = value(catalog, key);
                if (!value.contains("<font:eartopia:ui>")) {
                    continue;
                }
                taggedValues++;
                assertFalse(locale + " must not preserve glyph escapes literally for " + key,
                        value.contains("\\uE"));
                assertTrue(locale + " must parse a shared UI private-use glyph for " + key,
                        value.chars().anyMatch(MessageCatalogComplianceTest::isSharedUiGlyph));
            }
            assertTrue(locale + " should apply shared UI glyphs to broad chat/status surfaces",
                    taggedValues >= 80);
            assertTrue(locale + " must use success glyphs",
                    value(catalog, "SAVE_SUCCESS").contains("\uE716"));
            assertTrue(locale + " must use error glyphs",
                    value(catalog, "SAVE_FAILURE").contains("\uE712"));
            assertTrue(locale + " must use notice glyphs",
                    value(catalog, "HELP").contains("\uE721"));
            assertTrue(locale + " must use warning glyphs",
                    value(catalog, "TITLE_USED").contains("\uE717"));
        }
    }

    @Test
    public void noContextFallbackStripsRichTextAndGlyphs() throws Exception {
        Method plainFallback = Lang.class.getDeclaredMethod("plainFallback", String.class);
        plainFallback.setAccessible(true);

        String plain = (String) plainFallback.invoke(null,
                "<gray>[</gray><gradient:#8FC7FF:#B8E6C9>Eartopia Art</gradient><gray>]</gray> "
                        + "<font:eartopia:ui>\uE712</font> "
                        + "<gradient:#D98C8C:#D6B56D>You do not have permission to do this.</gradient>");

        assertEquals("[Eartopia Art] You do not have permission to do this.", plain);
        assertFalse(plain.contains("<font:eartopia:ui>"));
        assertFalse(plain.contains("<gradient:"));
        assertFalse(plain.chars().anyMatch(MessageCatalogComplianceTest::isSharedUiGlyph));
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

    private static boolean isSharedUiGlyph(int codePoint) {
        return codePoint >= 0xE700 && codePoint <= 0xE7FF;
    }
}
