package me.Fupery.ArtMap;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.map.MapPalette;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.Arrays;
import java.util.ArrayList;
import java.util.List;

public final class EartopiaRecordCoverItem {

    public static final int MAP_SIZE = 128;
    public static final int MAP_PIXELS = MAP_SIZE * MAP_SIZE;
    private static final int CENTER = 64;
    private static final double LABEL_RADIUS = 30.0D;
    private static final double RECORD_RADIUS = 58.0D;
    private static final PlainTextComponentSerializer PLAIN_TEXT = PlainTextComponentSerializer.plainText();
    private static final List<String> COVER_STATUS_MARKERS = List.of(
            "album picture:",
            "picture:",
            "그림:",
            "絵:",
            "图像",
            "圖像",
            "hình:"
    );

    private static final NamespacedKey BLANK_RECORD_KEY = new NamespacedKey("eartopia", "blank_record");
    private static final NamespacedKey BLANK_RECORD_ID_KEY = new NamespacedKey("eartopia", "blank_record_id");
    private static final NamespacedKey COVER_CUSTOM_KEY = new NamespacedKey("eartopia", "record_cover_custom");
    private static final NamespacedKey COVER_ART_ID_KEY = new NamespacedKey("eartopia", "record_cover_art_id");
    private static final NamespacedKey COVER_PIXELS_KEY = new NamespacedKey("eartopia", "record_cover_pixels");

    private EartopiaRecordCoverItem() {
    }

    public static boolean isBlankRecord(ItemStack item) {
        if (item == null || item.getType() == Material.AIR || !item.hasItemMeta()) {
            return false;
        }
        PersistentDataContainer data = item.getItemMeta().getPersistentDataContainer();
        Byte marker = data.get(BLANK_RECORD_KEY, PersistentDataType.BYTE);
        String id = data.get(BLANK_RECORD_ID_KEY, PersistentDataType.STRING);
        return marker != null && marker == (byte) 1 && id != null && !id.isBlank();
    }

    public static ItemStack prepareForPainting(ItemStack item) {
        ItemStack copy = item.clone();
        copy.setAmount(1);
        return copy;
    }

    public static ItemStack withCover(ItemStack item, byte[] pixels, Component pictureLore) {
        if (!isBlankRecord(item) || !validPixels(pixels)) {
            return item;
        }
        ItemStack copy = item.clone();
        copy.setAmount(1);
        ItemMeta meta = copy.getItemMeta();
        PersistentDataContainer data = meta.getPersistentDataContainer();
        String blankId = data.get(BLANK_RECORD_ID_KEY, PersistentDataType.STRING);
        data.set(COVER_CUSTOM_KEY, PersistentDataType.BYTE, (byte) 1);
        data.set(COVER_ART_ID_KEY, PersistentDataType.STRING, blankId == null || blankId.isBlank() ? "" : "record:" + blankId);
        data.set(COVER_PIXELS_KEY, PersistentDataType.BYTE_ARRAY, Arrays.copyOf(pixels, pixels.length));
        meta.lore(updatedLore(meta.lore(), pictureLore));
        copy.setItemMeta(meta);
        return copy;
    }

    public static byte[] template(byte defaultColour) {
        byte[] pixels = new byte[MAP_PIXELS];
        Arrays.fill(pixels, MapPalette.TRANSPARENT);
        for (int y = 0; y < MAP_SIZE; y++) {
            for (int x = 0; x < MAP_SIZE; x++) {
                double distance = distanceFromCenter(x, y);
                int index = x + y * MAP_SIZE;
                if (distance > RECORD_RADIUS) {
                    pixels[index] = MapPalette.TRANSPARENT;
                } else if (distance <= LABEL_RADIUS) {
                    pixels[index] = MapPalette.WHITE;
                } else {
                    int groove = (int) Math.floor(distance) % 5;
                    int shade = 20 + groove * 5;
                    pixels[index] = MapPalette.matchColor(shade, shade + 2, shade + 6);
                }
            }
        }
        // Keep a visible center even if the runtime palette treats white as too stark.
        pixels[CENTER + CENTER * MAP_SIZE] = defaultColour == MapPalette.TRANSPARENT ? MapPalette.WHITE : MapPalette.WHITE;
        return pixels;
    }

    public static boolean isPaintableMapPixel(int x, int y) {
        return x >= 0
                && x < MAP_SIZE
                && y >= 0
                && y < MAP_SIZE
                && distanceFromCenter(x, y) <= LABEL_RADIUS;
    }

    public static boolean isPaintableBufferPixel(int x, int y, int resolutionFactor) {
        int mapX = x * resolutionFactor + Math.max(0, resolutionFactor / 2);
        int mapY = y * resolutionFactor + Math.max(0, resolutionFactor / 2);
        return isPaintableMapPixel(mapX, mapY);
    }

    public static boolean validPixels(byte[] pixels) {
        return pixels != null && pixels.length == MAP_PIXELS;
    }

    private static double distanceFromCenter(int x, int y) {
        double dx = x - CENTER + 0.5D;
        double dy = y - CENTER + 0.5D;
        return Math.sqrt(dx * dx + dy * dy);
    }

    private static List<Component> updatedLore(List<Component> currentLore, Component pictureLore) {
        List<Component> updated = new ArrayList<>();
        if (currentLore != null) {
            for (Component line : currentLore) {
                if (!isCoverStatusLine(line)) {
                    updated.add(line);
                }
            }
        }
        if (pictureLore != null) {
            updated.add(pictureLore);
        }
        return List.copyOf(updated);
    }

    private static boolean isCoverStatusLine(Component line) {
        if (line == null) {
            return false;
        }
        String plain = PLAIN_TEXT.serialize(line).toLowerCase(java.util.Locale.ROOT);
        return COVER_STATUS_MARKERS.stream().anyMatch(plain::contains);
    }
}
