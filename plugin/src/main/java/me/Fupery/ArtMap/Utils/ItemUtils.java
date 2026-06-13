package me.Fupery.ArtMap.Utils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.MapMeta;
import org.bukkit.persistence.PersistentDataType;

import me.Fupery.ArtMap.api.Exception.ArtMapException;

public class ItemUtils {

    protected ItemUtils() {
        //this is a static class so hide the constructor
    }

    public static void giveItem(Player player, ItemStack item) {
        Map<Integer, ItemStack> leftovers = player.getInventory().addItem(item);
        for (ItemStack leftOver : leftovers.values()) {
            if (leftOver != null && leftOver.getAmount() > 0) {
                player.getWorld().dropItemNaturally(player.getLocation(), leftOver);
            }
        }
    }

    public static boolean hasKey(ItemStack itemStack, String key) {
        if (itemStack != null && itemStack.hasItemMeta()) {
            ItemMeta itemMeta = itemStack.getItemMeta();
            if (itemMeta.getPersistentDataContainer().has(markerKey(key), PersistentDataType.BYTE)) {
                return true;
            }
            return itemMeta.hasLore() && itemMeta.getLore().contains(key);
        }
        return false;
    }

    public static ItemStack addKey(ItemStack item, String key) {
        ItemMeta meta = item.getItemMeta();
        if(meta == null) {
            return null;
        }
        meta.getPersistentDataContainer().set(markerKey(key), PersistentDataType.BYTE, (byte) 1);
        List<String> lore = meta.getLore();
        if (lore != null && lore.remove(key)) {
            meta.setLore(lore.isEmpty() ? null : new ArrayList<>(lore));
        }
        item.setItemMeta(meta);
        return item;
    }

    private static NamespacedKey markerKey(String key) {
        return new NamespacedKey("artmap", "marker_" + sanitize(key));
    }

    private static String sanitize(String key) {
        String sanitized = key == null ? "" : key.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9/._-]", "_");
        if (sanitized.isEmpty()) {
            return "empty";
        }
        return sanitized.length() > 64 ? sanitized.substring(0, 64) : sanitized;
    }

	/**
     * Handle 1.13 maps having their ID as part of the meta data.
     * 
     * @param item The Map Item to get the id of.
     * @return The ID of the map or Empty if the mapview isnt present.
     * @throws ArtMapException 
     */
    public static Optional<Integer> getMapID(ItemStack item) throws ArtMapException {
		if (item.getType() != Material.FILLED_MAP) {
			throw new ArtMapException("Tried to get the map id of an item that is not a map.");
		}

        MapMeta meta = (MapMeta) item.getItemMeta();
        if(null == meta) {
            throw new ArtMapException("Tried to get the map id but the map doesn't have a map meta?");
        }
        if(meta.hasMapView() && meta.getMapView() != null) {
            return Optional.of(meta.getMapView().getId());
        } else {
            return Optional.empty();
        }
	}
}
