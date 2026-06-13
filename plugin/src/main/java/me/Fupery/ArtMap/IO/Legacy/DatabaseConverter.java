package me.Fupery.ArtMap.IO.Legacy;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.lang.reflect.Type;
import java.util.Arrays;
import java.util.List;
import java.util.logging.Level;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import org.bukkit.command.CommandSender;

import me.Fupery.ArtMap.ArtMap;
import me.Fupery.ArtMap.Command.CommandExport.ArtworkExport;
import me.Fupery.ArtMap.api.Config.Lang;

public abstract class DatabaseConverter {

    protected CommandSender sender;

    public abstract boolean isNeeded();

    public abstract boolean canBeForced();

    protected abstract boolean createExport(boolean force) throws Exception;

    public boolean createExport(CommandSender sender, boolean force) {
        this.sender = sender;
        try {
            return this.createExport(force);
        } catch (Exception e) {
            Lang.CONVERT_EXPORT_CREATE_FAILED.send(sender);
            ArtMap.instance().getLogger().log(Level.SEVERE, "Failure creating export!",e);
            return false;
        }
    }

    protected boolean export(List<ArtworkExport> export) throws Exception {
        if(export.isEmpty()) {
            sendMessage(Lang.CONVERT_EXPORT_EMPTY);
            return false;
        }

        File exportFile = File.createTempFile("conversion_", ".json", ArtMap.instance().getDataFolder());
        try (FileWriter writer = new FileWriter(exportFile);) {
            Gson gson = ArtMap.instance().getGson(true);
            Type collectionType = new TypeToken<List<ArtworkExport>>() {
            }.getType();
            gson.toJson(export, collectionType, writer);
            writer.flush();
            writer.close();
            sendMessage(Lang.CONVERT_EXPORT_COMPLETE, export.size(), exportFile.getName());
            return true;
        } catch (IOException e) {
            ArtMap.instance().getLogger().log(Level.WARNING, "Failure writing art export file.", e);
            sendMessage(Lang.CONVERT_EXPORT_WRITE_FAILED);
            return false;
        }

    }

    protected void sendMessage(Lang message, Object... args) {
        ArtMap.instance().getLogger().info("Legacy conversion message " + message.name() + " " + Arrays.toString(args));
        message.send(sender, args);
    }

}
