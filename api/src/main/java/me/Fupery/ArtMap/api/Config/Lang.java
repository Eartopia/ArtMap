package me.Fupery.ArtMap.api.Config;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import com.astatine.eartopia.i18n.api.EartopiaI18n;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import me.Fupery.ArtMap.api.IArtMap;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;

public enum Lang implements LangSet<String> {

    COMMAND_SAVE, COMMAND_DELETE, COMMAND_PREVIEW, COMMAND_RESTORE, COMMAND_BACKUP, COMMAND_LOOKUP, COMMAND_EXPORT, COMMAND_IMPORT, COMMAND_REPAIR, COMMAND_CLEAR, HELP, GENERIC_ERROR,
    EXPORT_USAGE, EXPORT_START, EXPORT_COMPLETE, EXPORT_EXISTS, EXPORT_MISSING_MAP, IMPORT_USAGE, TEST_USAGE, IMPORT_FILE_MISSING, IMPORT_AVAILABLE, IMPORT_QUEUED,
    CONVERT_FLAT_NEEDED, CONVERT_V2_NEEDED, CONVERT_FLAT_FORCED, CONVERT_V2_FORCED, CONVERT_IMPORT_HINT, CONVERT_NOT_NEEDED, CONVERT_UPGRADE_NOTICE,
    CONVERT_EXPORT_EMPTY, CONVERT_EXPORT_COMPLETE, CONVERT_EXPORT_WRITE_FAILED, CONVERT_EXPORT_CREATE_FAILED, CONVERT_FLAT_START, CONVERT_V2_START,
    CONVERT_ONCE_HINT, CONVERT_FLAT_DISABLE_FAILED, CONVERT_MAP_ACCESS_FAILED, CONVERT_ALREADY_EXISTS, CONVERT_ARTWORK_START, CONVERT_ARTWORK_FAILED,
    CONVERT_DATABASE_ERROR, CONVERT_V2_MOVE_FAILED,
    REPAIR_SCAN_QUEUED, REPAIR_REPAIR_QUEUED, REPAIR_ARTWORK_REPAIRED, REPAIR_ARTWORK_FAILED, REPAIR_ARTWORK_CORRUPTED, REPAIR_ARTWORK_OK,
    PAGE_SYNTAX_INVALID, PAGE_FORMAT_INVALID, PAGE_PLAYER_NOT_FOUND, PAGE_EXPIRED, GIVE_USAGE, GIVE_UNSAVED_NOT_FOUND, ARTIST_HEADS_LOADING, SAVE_USAGE,
    SAVE_SUCCESS, SAVE_FAILURE, DELETED, DELETE_USAGE, PREVIEW_USAGE, PREVIEWING, NEED_CANVAS, NO_CONSOLE, PLAYER_NOT_FOUND, NO_PERM, NOT_RIDING_EASEL, NOT_YOUR_EASEL, REPAIR_USAGE, ERROR_ON_EASEL,
    BREAK_CANVAS, MAP_NOT_FOUND, NO_ARTWORKS, NO_CRAFT_PERM, BAD_TITLE, MISSING_TITLE, TITLE_USED, EMPTY_HAND_PREVIEW, SAVE_ARTWORK, SAVE_ARTWORK_2, 
    INVALID_DATA_TABLES, CANNOT_BUILD_DATABASE, MAP_ID_MISSING, RESTORED_SUCCESSFULY, BUTTON_CLICK, BUTTON_CLOSE, BUTTON_BACK, RECIPE_BUTTON, RECIPE_PLAYER_MAP_COPY, RECIPE_PLAYER_MAP_COPY_MISSING,
    ADMIN_RECIPE, RECIPE_HELP, RECIPE_EASEL_NAME, RECIPE_CANVAS_NAME, RECIPE_PAINT_BRUSH_NAME, RECIPE_ARTWORK_ARTIST, BUTTON_RENAME_NAME, BUTTON_DELETE_NAME, 
    BUTTON_ACCEPT_NAME, BUTTON_RENAME_TEXT, BUTTON_DELETE_TEXT, BUTTON_ACCEPT_TEXT, RENAMED, TITLE_QUESTION, PAINTBRUSH_GROUND, PAINTBRUSH_FORCED, PAINTBRUSH_DISABLED,
    ITEM_NAME_PAINTBUCKET, ITEM_NAME_COMPASS, ITEM_NAME_FEATHER, ITEM_NAME_COAL, ITEM_NAKE_FEATHER, ITEM_NAME_SPONGE,
    DYE_BLACK, DYE_RED, DYE_GREEN, DYE_BROWN, DYE_BLUE, DYE_PURPLE, DYE_CYAN, DYE_SILVER, DYE_GRAY, DYE_PINK, DYE_LIME,
    DYE_YELLOW, DYE_LIGHT_BLUE, DYE_MAGENTA, DYE_ORANGE, DYE_WHITE, DYE_CREAM, DYE_COFFEE, DYE_GRAPHITE, DYE_GUNPOWDER,
    DYE_MAROON, DYE_AQUA, DYE_GRASS, DYE_GOLD, DYE_VOID, DYE_COAL, DYE_FEATHER, DYE_ICE, DYE_LEAVES, DYE_SNOW, DYE_BLACK_TERRACOTTA, DYE_RED_TERRACOTTA, 
    DYE_GREEN_TERRACOTTA, DYE_BROWN_TERRACOTTA, DYE_BLUE_TERRACOTTA, DYE_PURPLE_TERRACOTTA, DYE_CYAN_TERRACOTTA, DYE_LIGHT_GRAY_TERRACOTTA, 
    DYE_GRAY_TERRACOTTA, DYE_PINK_TERRACOTTA, DYE_LIME_TERRACOTTA, DYE_YELLOW_TERRACOTTA, DYE_LIGHT_BLUE_TERRACOTTA, DYE_MAGENTA_TERRACOTTA, 
    DYE_ORANGE_TERRACOTTA, DYE_WHITE_TERRACOTTA, DYE_STONE, DYE_LIGHT_GRAY, DYE_BRICK, DYE_LAPIS, DYE_EMERALD, DYE_LIGHT_WOOD, DYE_WATER, DYE_DARK_WOOD,
    DYE_CRIMSON_NYLIUM, DYE_CRIMSON_STEM, DYE_CRIMSON_HYPHAE, DYE_WARPNED_NYLIUM, DYE_WARPED_STEM, DYE_WARPED_HYPHAE, DYE_WARPED_WART_BLOCK,
    DYE_DEEPSLATE, DYE_RAW_IRON, DYE_GLOW_LICHEN,
	    SEARCH_USAGE, SEARCH_PREVIEW_BUTTON, SEARCH_PREVIEW_HOVER, SEARCH_GIVE_BUTTON, SEARCH_GIVE_HOVER, SEARCH_ARTIST_HOVER, SEARCH_ARTISTS, SEARCH_ARTWORKS, SEARCH_TITLE, SEARCH_TRUNCATED, SEARCH_PAGE,
    SEARCH_PAGE_SEPERATOR, SEARCH_BY, ITEM_SPONGE_MESSAGE, ARTKIT_NEXT, ARTKIT_PREV, ARTKIT_PANEL_OPEN, ARTKIT_PANEL_CLOSE,
    ARTKIT_PANEL_OPENED, ARTKIT_PANEL_CLOSED, ARTKIT_SELECTED_TOOL, ARTKIT_NO_TOOL, ARTKIT_BRUSH_SIZE, ARTKIT_BRUSH_SIZE_CHANGED,
    ARTKIT_TOOL_SELECTED, ARTKIT_FILL_COLOR_SELECTED, ARTKIT_TOOL_TINT, ARTKIT_TOOL_SHADE, ARTKIT_TOOL_ROTATE, ARTKIT_TOOL_FILL,
    ARTKIT_TOOL_DROPPER, ARTKIT_TOOL_SAVE, RECORD_COVER_STARTED, RECORD_COVER_SAVED, RECORD_COVER_PICTURE_INCLUDED_LORE;

    public static final String PREFIX = LegacyStyle.gradient("[Eartopia Art] ") + ChatColor.RESET;
    private static final LegacyComponentSerializer LEGACY_SERIALIZER = LegacyComponentSerializer.legacySection();
    private static final ThreadLocal<CommandSender> RENDER_CONTEXT = new ThreadLocal<>();
    private static JavaPlugin javaPlugin;
    private static EartopiaI18n i18n;
    //private static final char EIGHT_POINTED_STAR = '\u2737';
    //private static final char SIX_PETALLED_FLORETTE = '\u273E';
    private String message = String.format("'%s' NOT FOUND", name());

    public static void load(IArtMap plugin, Configuration configuration) {
        bindI18n(plugin);
        LangLoader loader = new LangLoader(plugin, configuration);
        //Load basic messages
        for (Lang key : Lang.values()) {
            key.message = LegacyStyle.message(loader.loadString(key.name()));
        }

        //Load Menus
        for (MenuTitle key : MenuTitle.values()) {
            key.message = LegacyStyle.title(loader.loadString(key.name()));
        }
        
        //Load array messages
        for (Array key : Array.values()) {
            key.messages = LegacyStyle.messages(loader.loadArray(key.name()));
        }

        //Load array messages
        for (ActionBar key : ActionBar.values()) {
            key.messages = LegacyStyle.messages(loader.loadArray(key.name()));
        }

        loader.save();
        Filter.ILLEGAL_EXPRESSIONS.expressions = loader.loadRegex("ILLEGAL_EXPRESSIONS");
    }

    public static void close(IArtMap plugin) {
        if (javaPlugin == null || i18n == null) {
            return;
        }
        try {
            i18n.translations().unregister(javaPlugin);
        } catch (IllegalStateException ignored) {
            // Provider is already disabled; it cannot retain this plugin's bundle.
        } finally {
            i18n = null;
            javaPlugin = null;
        }
    }

    @Override
    public void send(CommandSender sender) {
        sendLocalized(sender, name(), message, Collections.emptyMap());
    }

    public void send(CommandSender sender, Object... args) {
        sendLocalized(sender, name(), message, placeholderMap(args), args);
    }

    @Override
    public String get() {
        CommandSender sender = RENDER_CONTEXT.get();
        return sender == null ? plainFallback(message) : localize(sender, name(), message);
    }

    public String get(CommandSender sender) {
        return localize(sender, name(), message);
    }

    public String format(CommandSender sender, Object... args) {
        return localize(sender, name(), message, placeholderMap(args), args);
    }

    public Component component(CommandSender sender, Object... args) {
        return localizeComponent(sender, name(), message, placeholderMap(args), args);
    }

    public static String style(String raw) {
        return LegacyStyle.message(raw);
    }

    public static <T> T withSender(CommandSender sender, Supplier<T> supplier) {
        CommandSender previous = RENDER_CONTEXT.get();
        RENDER_CONTEXT.set(sender);
        try {
            return supplier.get();
        } finally {
            if (previous == null) {
                RENDER_CONTEXT.remove();
            } else {
                RENDER_CONTEXT.set(previous);
            }
        }
    }

    public static void withSender(CommandSender sender, Runnable runnable) {
        withSender(sender, () -> {
            runnable.run();
            return null;
        });
    }

    public enum MenuTitle implements LangSet<String> {
        MENU_RECIPE, MENU_ARTIST, MENU_ARTWORKS, MENU_DYES, MENU_HELP, MENU_TOOLS, RECIPE_HEADER, MENU_DELETE, MENU_ARTWORK, MENU_HEADER;

        private String message = String.format("'%s' NOT FOUND", name());

        @Override
        public void send(CommandSender sender) {
            sendLocalized(sender, name(), message, Collections.emptyMap());
        }

        public void send(CommandSender sender, Object... args) {
            sendLocalized(sender, name(), message, placeholderMap(args), args);
        }

        @Override
        public String get() {
            CommandSender sender = RENDER_CONTEXT.get();
            return sender == null ? plainFallback(message) : localize(sender, name(), message);
       }

        public String get(CommandSender sender) {
            return localize(sender, name(), message);
       }

        public String format(CommandSender sender, Object... args) {
            return localize(sender, name(), message, placeholderMap(args), args);
       }
    }

    public enum Array implements LangSet<String[]> {
        HELP_GETTING_STARTED, HELP_RECIPES, HELP_TOOLS, HELP_DYES, HELP_LIST, HELP_CLOSE, INFO_DYES, INFO_RECIPES,
        INFO_TOOLS, TOOL_DYE, TOOL_PAINTBUCKET, TOOL_COAL, TOOL_FEATHER, TOOL_COMPASS, RECIPE_EASEL, RECIPE_CANVAS,
		TOOL_BUCKET, TOOL_SPONGE, RECIPE_PAINT_BRUSH, CONSOLE_HELP;

        private String[] messages = null;

         @Override
        public void send(CommandSender sender) {
            deliver(sender, () -> {
                String[] localized = localizeArray(sender, name(), messages);
                if (localized != null) sender.sendMessage(localized);
            });
        }

        @Override
        public String[] get() {
            CommandSender sender = RENDER_CONTEXT.get();
            if (sender != null) {
                return localizeArray(sender, name(), messages);
            }
            return Arrays.copyOf(messages, messages.length);
       }

        public String[] get(CommandSender sender) {
            return localizeArray(sender, name(), messages);
       }
    }

    public enum ActionBar implements LangSet<String[]> {
        EASEL_HELP, NEED_CANVAS, PAINTING, SAVE_USAGE, ELSE_USING,
        NO_PERM_ACTION, NO_EDIT_PERM, INVALID_POS;

        private String[] messages = null;

        @Override
        public void send(CommandSender sender) {
            if (messages != null && sender instanceof Player) {
                Player p = (Player) sender;
                deliver(sender, () -> {
                    Component localized = localizeComponent(sender, name(), String.join("\n", messages), Collections.emptyMap());
                    if (localized != null) sendActionBar(p, localized);
                });
            }
        }

        @Override
        public String[] get() {
            return Arrays.copyOf(messages, messages.length);
        }
    }

    public enum Filter implements LangSet<String[]> {
        ILLEGAL_EXPRESSIONS;

        private String[] expressions = null;

        @Override
        public void send(CommandSender sender) {
            //redundant
        }

        @Override
        public String[] get() {
            return Arrays.copyOf(expressions, expressions.length);
        }
    }

    private static void bindI18n(IArtMap plugin) {
        if (!(plugin instanceof JavaPlugin)) {
            i18n = null;
            javaPlugin = null;
            return;
        }
        javaPlugin = (JavaPlugin) plugin;
        try {
            i18n = EartopiaI18n.get(plugin);
            i18n.translations().register(javaPlugin);
        } catch (RuntimeException exception) {
            i18n = null;
            plugin.getLogger().warning("EartopiaI18n is not available; using bundled ArtMap fallback text.");
        }
    }

    private static String localize(CommandSender sender, String key, String fallback) {
        return localize(sender, key, fallback, Collections.emptyMap());
    }

    private static String localize(CommandSender sender, String key, String fallback, Map<String, String> placeholders, Object... fallbackArgs) {
        Component component = localizeComponent(sender, key, fallback, placeholders, fallbackArgs);
        return component == null ? null : formatLegacyPlaceholders(LEGACY_SERIALIZER.serialize(component), fallbackArgs);
    }

    private static Component localizeComponent(CommandSender sender, String key, String fallback, Map<String, String> placeholders, Object... fallbackArgs) {
        if (i18n == null || javaPlugin == null) {
            return LEGACY_SERIALIZER.deserialize(formatFallback(fallback, fallbackArgs));
        }
        if (!canRenderForSenderNow(sender)) {
            return LEGACY_SERIALIZER.deserialize(formatFallback(fallback, fallbackArgs));
        }
        try {
            return i18n.translator().render(javaPlugin, sender, key, placeholders);
        } catch (RuntimeException exception) {
            return LEGACY_SERIALIZER.deserialize(formatFallback(fallback, fallbackArgs));
        }
    }

    private static Map<String, String> placeholderMap(Object... args) {
        if (args == null || args.length == 0) {
            return Collections.emptyMap();
        }
        Map<String, String> placeholders = new LinkedHashMap<>();
        for (int i = 0; i < args.length; i++) {
            placeholders.put("arg" + i, String.valueOf(args[i]));
        }
        return placeholders;
    }

    private static String formatFallback(String template, Object... args) {
        if (template == null || args == null || args.length == 0) {
            return template;
        }
        return formatLegacyPlaceholders(template, args);
    }

    private static String plainFallback(String message) {
        if (message == null) {
            return null;
        }
        return ChatColor.stripColor(stripMiniMessageTags(message))
                .replaceAll("[\\uE700-\\uE7FF]", "")
                .replaceAll(" {2,}", " ")
                .strip();
    }

    private static String stripMiniMessageTags(String message) {
        return message.replaceAll("<[^>]+>", "");
    }

    private static String formatLegacyPlaceholders(String template, Object... args) {
        if (template == null || args == null || args.length == 0) {
            return template;
        }
        StringBuilder formatted = new StringBuilder(template.length());
        int argIndex = 0;
        for (int i = 0; i < template.length(); i++) {
            char current = template.charAt(i);
            if (current == '%' && argIndex < args.length) {
                int conversion = skipLegacyColorCodes(template, i + 1);
                if (conversion < template.length() && template.charAt(conversion) == 's') {
                    formatted.append(String.valueOf(args[argIndex++]));
                    i = conversion;
                    continue;
                }
            }
            formatted.append(current);
        }
        return formatted.toString();
    }

    private static int skipLegacyColorCodes(String text, int index) {
        int cursor = index;
        while (cursor + 1 < text.length() && text.charAt(cursor) == ChatColor.COLOR_CHAR) {
            cursor += 2;
        }
        return cursor;
    }

    private static String[] localizeArray(CommandSender sender, String key, String[] fallback) {
        String joinedFallback = fallback == null ? "" : String.join("\n", fallback);
        String localized = localize(sender, key, joinedFallback);
        if (localized == null) {
            return new String[0];
        }
        return localized.split("\\R", -1);
    }

    private static void sendLocalized(CommandSender sender, String key, String fallback, Map<String, String> placeholders, Object... fallbackArgs) {
        deliver(sender, () -> {
            if (sender instanceof Player) {
                Component component = localizeComponent(sender, key, fallback, placeholders, fallbackArgs);
                if (component != null) sendComponent(sender, component);
            } else {
                String text = plainText(localize(sender, key, fallback, placeholders, fallbackArgs));
                if (text != null && !text.isEmpty()) sender.sendMessage(text);
            }
        });
    }

    private static void sendComponent(CommandSender sender, Component component) {
        try {
            Method method = sender.getClass().getMethod("sendMessage", Component.class);
            method.invoke(sender, component);
            return;
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // Spigot compile/runtime fallback. Paper/ShreddedPaper preserves the Component font path.
        }
        sender.sendMessage(LEGACY_SERIALIZER.serialize(component));
    }

    private static void sendActionBar(Player player, Component component) {
        try {
            Method method = player.getClass().getMethod("sendActionBar", Component.class);
            method.invoke(player, component);
            return;
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // Spigot compile/runtime fallback. Paper/ShreddedPaper preserves the Component font path.
        }
        player.spigot().sendMessage(ChatMessageType.ACTION_BAR,
                TextComponent.fromLegacyText(LEGACY_SERIALIZER.serialize(component)));
    }

    private static String plainText(String text) {
        if (text == null) {
            return "";
        }
        return ChatColor.stripColor(text)
                .replaceAll("<[^>]+>", "")
                .replaceAll("[\\uE700-\\uE7FF]", "")
                .replaceAll(" {2,}", " ")
                .strip();
    }

    private static void deliver(CommandSender sender, Runnable delivery) {
        if (sender == null || delivery == null) {
            return;
        }
        if (javaPlugin == null || !javaPlugin.isEnabled()) {
            delivery.run();
            return;
        }
        if (deliverWithEntityScheduler(sender, delivery)) {
            return;
        }
        if (!Bukkit.isPrimaryThread()) {
            Bukkit.getScheduler().runTask(javaPlugin, delivery);
            return;
        }
        delivery.run();
    }

    private static boolean canRenderForSenderNow(CommandSender sender) {
        if (!(sender instanceof Player)) {
            return true;
        }
        Boolean owned = isOwnedByCurrentRegion((Player) sender);
        if (owned != null) {
            return owned;
        }
        return Bukkit.isPrimaryThread();
    }

    private static Boolean isOwnedByCurrentRegion(Player player) {
        try {
            Method method = Bukkit.class.getMethod("isOwnedByCurrentRegion", Entity.class);
            return (Boolean) method.invoke(null, player);
        } catch (ReflectiveOperationException | RuntimeException exception) {
            return null;
        }
    }

    private static boolean deliverWithEntityScheduler(CommandSender sender, Runnable delivery) {
        if (!(sender instanceof Player)) {
            return false;
        }
        try {
            Method getScheduler = sender.getClass().getMethod("getScheduler");
            Object scheduler = getScheduler.invoke(sender);
            Method execute = scheduler.getClass().getMethod("execute",
                    org.bukkit.plugin.Plugin.class, Runnable.class, Runnable.class, long.class);
            execute.invoke(scheduler, javaPlugin, delivery, null, 1L);
            return true;
        } catch (ReflectiveOperationException | RuntimeException exception) {
            return false;
        }
    }

    private static final class LegacyStyle {
        private static final int[][] STOPS = {
                {0x8F, 0xC7, 0xFF},
                {0xB8, 0xE6, 0xC9}
        };

        private LegacyStyle() {
        }

        static String title(String raw) {
            return gradient(clean(raw));
        }

        static String message(String raw) {
            return gradient(clean(raw));
        }

        static String[] messages(String[] raw) {
            if (raw == null) {
                return new String[0];
            }
            List<String> styled = new ArrayList<>(raw.length);
            for (String line : raw) {
                styled.add(message(line));
            }
            return styled.toArray(new String[0]);
        }

        static String gradient(String text) {
            if (text == null || text.isEmpty()) {
                return text == null ? "" : text;
            }
            String clean = clean(text);
            int visible = visibleLength(clean);
            if (visible == 0) {
                return clean;
            }
            StringBuilder builder = new StringBuilder(clean.length() * 8);
            int index = 0;
            for (int i = 0; i < clean.length(); i++) {
                char current = clean.charAt(i);
                if (current == '%' && i + 1 < clean.length() && clean.charAt(i + 1) == 's') {
                    builder.append("%s");
                    i++;
                    continue;
                }
                if (Character.isWhitespace(current)) {
                    builder.append(current);
                    continue;
                }
                int[] rgb = interpolate(index++, Math.max(visible - 1, 1));
                appendHex(builder, rgb).append(current);
            }
            return builder.toString();
        }

        private static String clean(String text) {
            if (text == null) {
                return "";
            }
            return ChatColor.stripColor(text).replace("ArtMap", "Eartopia Art");
        }

        private static int visibleLength(String text) {
            int visible = 0;
            for (int i = 0; i < text.length(); i++) {
                if (text.charAt(i) == '%' && i + 1 < text.length() && text.charAt(i + 1) == 's') {
                    i++;
                    continue;
                }
                if (!Character.isWhitespace(text.charAt(i))) {
                    visible++;
                }
            }
            return visible;
        }

        private static int[] interpolate(int index, int max) {
            double ratio = Math.min(1.0, Math.max(0.0, index / (double) max));
            int[] start = STOPS[0];
            int[] end = STOPS[1];
            return new int[] {
                    (int) Math.round(start[0] + (end[0] - start[0]) * ratio),
                    (int) Math.round(start[1] + (end[1] - start[1]) * ratio),
                    (int) Math.round(start[2] + (end[2] - start[2]) * ratio)
            };
        }

        private static StringBuilder appendHex(StringBuilder builder, int[] rgb) {
            String hex = String.format("%02x%02x%02x", rgb[0], rgb[1], rgb[2]);
            builder.append(ChatColor.COLOR_CHAR).append('x');
            for (int i = 0; i < hex.length(); i++) {
                builder.append(ChatColor.COLOR_CHAR).append(hex.charAt(i));
            }
            return builder;
        }
    }
}
