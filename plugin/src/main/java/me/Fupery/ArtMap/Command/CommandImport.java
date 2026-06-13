package me.Fupery.ArtMap.Command;

import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.lang.reflect.Type;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Level;
import java.util.stream.Collectors;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import me.Fupery.ArtMap.ArtMap;
import me.Fupery.ArtMap.Command.CommandExport.ArtworkExport;
import me.Fupery.ArtMap.api.Config.Lang;

class CommandImport extends AsyncCommand {

    CommandImport() {
        super(null, "/art import <-all|-artist|-title> [name] <import_file_name>.json", true);
    }

    @Override
    public void runCommand(CommandSender sender, String[] args, ReturnMessage msg) {
        if (!sender.hasPermission("artmap.admin")) {
            msg.message = Lang.NO_PERM.get();
            return;
        }

        // args[0] is export
        if (args.length < 3) {
            // TODO: need usage
            msg.message = Lang.COMMAND_IMPORT.get();
            return;
        }

        List<ArtworkExport> artToImport = new LinkedList<>();
        String importFilename = null;

        // get the import file name
        switch (args[1]) {
        case "-all":
            importFilename = args[2];
            break;
        case "-artist":
        case "-title":
            if (args.length < 4) {
                // TODO: need usage
                msg.message = Lang.COMMAND_IMPORT.get();
                return;
            }
            importFilename = args[3];
            break;
        default:
            // TODO: need usage
            msg.message = Lang.COMMAND_IMPORT.get();
            return;
        }

        File importFile = new File(ArtMap.instance().getDataFolder(), importFilename);
        if(!importFile.exists()) {
            importFilename+=".json";
        }
        //add .json and look again
        importFile = new File(ArtMap.instance().getDataFolder(), importFilename);
        if (!importFile.exists()) {
            ReturnMessage.send(sender, Lang.IMPORT_FILE_MISSING.get(sender));
            return;
        }
        try (FileReader reader = new FileReader(importFile)) {
            Gson gson = ArtMap.instance().getGson(true);
            Type collectionType = new TypeToken<List<ArtworkExport>>() {
            }.getType();
            artToImport = gson.fromJson(reader, collectionType);
        } catch (IOException e) {
            ReturnMessage.send(sender, Lang.GENERIC_ERROR.get(sender));
            ArtMap.instance().getLogger().log(Level.SEVERE, "Failure reading import!", e);
            return;
        }

        if (artToImport == null) {
            artToImport = new LinkedList<>();
        }
        ReturnMessage.send(sender, Lang.IMPORT_AVAILABLE.format(sender, artToImport.size()));
        switch (args[1]) {
        case "-all":
            this.delayedImport(sender,artToImport);
            break;
        case "-artist":
            if (args.length < 4) {
                // TODO: need usage
                msg.message = Lang.COMMAND_IMPORT.get();
                return;
            }
            List<ArtworkExport> byArtist = new LinkedList<>();
            try {
                UUID id = UUID.fromString(args[2]);
                byArtist = artToImport.stream().filter(art -> {
                    return art.getArtist().equals(id);
                }).collect(Collectors.toList());
            } catch (Exception exp) {
                // its a name then
                Player p = ArtMap.instance().getScheduler().callSync(() -> Bukkit.getPlayer(args[2]));
                if(p==null) {
                    if(sender != null) {
                        ReturnMessage.send(sender, Lang.PLAYER_NOT_FOUND.format(sender, args[2]));
                        return;
                    }
                }
                byArtist = artToImport.stream().filter(art -> {
                    return art.getArtist().equals(p.getUniqueId());
                }).collect(Collectors.toList());
            }
            this.delayedImport(sender,byArtist);
            break;
        case "-title":
            if (args.length < 4) {
                // TODO: need usage
                msg.message = Lang.COMMAND_IMPORT.get();
                return;
            }
            String title = args[2];
            List<ArtworkExport> byTitle = artToImport.stream().filter(art -> {
                return art.getTitle().equals(title);
            }).collect(Collectors.toList());
            this.delayedImport(sender,byTitle);
            break;
        default:
            // TODO: need usage
            msg.message = Lang.COMMAND_IMPORT.get();
            return;
        }
        ReturnMessage.send(sender, Lang.IMPORT_QUEUED.get(sender));
    }

    //Slows the import down a bit to keep from lagging the main thread (10 per second)
    private void delayedImport(CommandSender sender,List<ArtworkExport> arts) {
        long delayConfig = ArtMap.instance().getConfig().getInt("importDelay");
        ArtMap.instance().getLogger().info("Delay="+delayConfig);
        //0 if not set so move to 100 default
        final long delay = delayConfig<=0 ? 100 : delayConfig;
        int delayTicks = (int) Math.max(1L, (delay + 49L) / 50L);
        scheduleImport(sender, arts.iterator(), delayTicks);
    }

    private void scheduleImport(CommandSender sender, Iterator<ArtworkExport> iterator, int delayTicks) {
        if (!iterator.hasNext()) {
            return;
        }
        iterator.next().importArtwork(sender);
        if (iterator.hasNext()) {
            ArtMap.instance().getScheduler().ASYNC.runLater(() -> scheduleImport(sender, iterator, delayTicks), delayTicks);
        }
    }
}
