package me.Fupery.ArtMap.api.Colour;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import me.Fupery.ArtMap.api.Painting.Pixel;


public abstract class ArtDye {
    private final String localizedName;
    private final String englishName;   //Minecraft servers do not like localized names as recipe keys
    private final ChatColor chatColour;
    private final Material material;
    private final Set<Material> matchingMaterials;

    /**
     * Durability value of -1 indicates that items of any durability will be accepted
     */
    protected ArtDye(String localizedName, String englishName, ChatColor chatColor, Material material) {
        this(localizedName, englishName, chatColor, material, (Material[]) null);
    }

	protected ArtDye(String localizedName, String englishName, ChatColor chatColor, Material material, Material... aliases) {
        this.localizedName = localizedName;
        this.englishName = englishName;
        this.chatColour = chatColor;
        this.material = material;
        EnumSet<Material> accepted = EnumSet.noneOf(Material.class);
        addIfUsable(accepted, material);
        if (aliases != null) {
            for (Material alias : aliases) {
                addIfUsable(accepted, alias);
            }
        }
        this.matchingMaterials = Collections.unmodifiableSet(accepted);
    }

    public abstract void apply(Pixel pixel);

    public abstract byte getDyeColour(byte currentPixelColour);

    public String name() {
        return chatColour + localizedName;
    }

    public String rawName() {
        return localizedName;
    }

    public String englishName() {
        return englishName.toUpperCase();
    }


    public ChatColor getDisplayColour() {
        return chatColour;
    }

    public Material getMaterial() {
        return material;
    }

    public boolean matches(ItemStack item) {
        return item != null && matchingMaterials.contains(item.getType());
    }

    public ItemStack toItem() {
		ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(chatColour + localizedName);
        item.setItemMeta(meta);
        return item;
    }

    public abstract byte getColour();

    private static void addIfUsable(Set<Material> materials, Material material) {
        if (material != null && material != Material.AIR) {
            materials.add(material);
        }
    }
}
