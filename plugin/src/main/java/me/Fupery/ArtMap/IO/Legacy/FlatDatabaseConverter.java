package me.Fupery.ArtMap.IO.Legacy;

import me.Fupery.ArtMap.ArtMap;
import me.Fupery.ArtMap.Command.CommandExport.ArtworkExport;
import me.Fupery.ArtMap.IO.Database.Map;
import me.Fupery.ArtMap.IO.MapArt;
import me.Fupery.ArtMap.api.Config.Lang;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.map.MapView;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Level;

public class FlatDatabaseConverter extends DatabaseConverter {

    private JavaPlugin plugin;

    public FlatDatabaseConverter(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean isNeeded() {
        String dbFileName = "mapList.yml";
        File databaseFile = new File(plugin.getDataFolder(), dbFileName);
        return databaseFile.exists();
    }

    @Override
    public boolean canBeForced() {
        String dbFileName = "mapList.yml.off";
        File databaseFile = new File(plugin.getDataFolder(), dbFileName);
        return databaseFile.exists();
    }

    @Override
    public boolean createExport(boolean force) throws Exception {
        String dbFileName = "mapList.yml";
        if (force) {
            dbFileName = "mapList.yml.off";
        }
        File databaseFile = new File(plugin.getDataFolder(), dbFileName);
        if (!databaseFile.exists())
            return false;
        sendMessage(Lang.CONVERT_FLAT_START);
        sendMessage(Lang.CONVERT_ONCE_HINT);
        List<ArtworkExport> artList = readArtworks(databaseFile);
        this.export(artList);

        File disabledDatabaseFile = new File(plugin.getDataFolder(), dbFileName + ".off");
        if (!databaseFile.renameTo(disabledDatabaseFile)) {
            sendMessage(Lang.CONVERT_FLAT_DISABLE_FAILED);
            return false;
        }
        return true;
    }

    private List<ArtworkExport> readArtworks(File databaseFile) {
        List<ArtworkExport> artList = new ArrayList<>();
        FileConfiguration database = YamlConfiguration.loadConfiguration(databaseFile);
        ConfigurationSection artworks = database.getConfigurationSection("artworks");

        if (artworks == null)
            return artList;

        for (String title : artworks.getKeys(false)) {
            ConfigurationSection map = artworks.getConfigurationSection(title);
            if (map != null) {
                int mapIDValue = map.getInt("mapID");
                OfflinePlayer player = (map.contains("artist"))
                        ? Bukkit.getOfflinePlayer(UUID.fromString(map.getString("artist")))
                        : null;
                String date = map.getString("date");
                MapView mapView = ArtMap.getMap(mapIDValue);
                if (mapView == null) {
                    sendMessage(Lang.CONVERT_MAP_ACCESS_FAILED, title);
                    continue;
                }
                MapArt artwork = new MapArt(mapIDValue, title, player.getUniqueId(), player.getName(), date);
                try {
                    if (ArtMap.instance().getArtDatabase().containsArtwork(artwork, true)) {
                        sendMessage(Lang.CONVERT_ALREADY_EXISTS, title);
                    } else {
                        sendMessage(Lang.CONVERT_ARTWORK_START, title);
                        try {
                            artList.add(new ArtworkExport(artwork, new Map(mapView).compress()));
                        } catch (IOException e) {
                            sendMessage(Lang.CONVERT_ARTWORK_FAILED, title);
                            ArtMap.instance().getLogger().log(Level.SEVERE, "Failure converting: " + title, e);
                        }
                    }
                } catch (SQLException e) {
                    sendMessage(Lang.CONVERT_DATABASE_ERROR);
                    ArtMap.instance().getLogger().log(Level.SEVERE,"Error accessing DB!",e);
                }
            }
        }
        return artList;
    }
}
