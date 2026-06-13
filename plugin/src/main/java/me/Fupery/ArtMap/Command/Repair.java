package me.Fupery.ArtMap.Command;

import java.io.FileNotFoundException;
import java.sql.SQLException;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;

import org.bukkit.command.CommandSender;

import me.Fupery.ArtMap.ArtMap;
import me.Fupery.ArtMap.api.Config.Lang;
import me.Fupery.ArtMap.IO.Database.Database.RestorePlan;
import me.Fupery.ArtMap.IO.Database.Map;
import me.Fupery.ArtMap.IO.MapArt;

public class Repair extends AsyncCommand {

    Repair() {
        super(null, "/art repair <-scan|-repair> [name|ID|-all]", true);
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
            msg.message = Lang.REPAIR_USAGE.get();
            return;
        }

        boolean all = "-all".equalsIgnoreCase(args[2]);
        
        switch (args[1]) {
            case "-scan":
                if(all) {
                    msg.message = Lang.REPAIR_SCAN_QUEUED.get(sender);
                    repairAll(false);
                    return;
                }
                msg.message = repair(args[2], false, sender);
                break;
            case "-repair":
                if(all) {
                    msg.message = Lang.REPAIR_REPAIR_QUEUED.get(sender);
                    repairAll(true);
                    return;  
                }
                msg.message = repair(args[2], true, sender);
                break;
            default:
                msg.message = Lang.REPAIR_USAGE.get(sender);
                return;
        }

    }


    private String repair(String input, boolean repair, CommandSender sender) {
        Integer id = null;
        try {
            id = Integer.parseInt(input);
        } catch(NumberFormatException nfe) {
            //likely an artwork name
            Optional<MapArt> art;
            try {
                art = ArtMap.instance().getArtDatabase().getArtwork(input);
            } catch (SQLException e) {
                ArtMap.instance().getLogger().log(Level.SEVERE, "Failed to retrieve artwork!", e);
                return Lang.GENERIC_ERROR.get(sender);
            }
            if(!art.isPresent()) {
                return Lang.MAP_NOT_FOUND.format(sender, input);
            }
            id = art.get().getMapId();
        }
        try {
            boolean repaired = this.repairArtwork(id, repair);
            if(repair) {
                return repaired ? Lang.REPAIR_ARTWORK_REPAIRED.get(sender) : Lang.REPAIR_ARTWORK_FAILED.get(sender);
            } else {
                return repaired ? Lang.REPAIR_ARTWORK_CORRUPTED.get(sender) : Lang.REPAIR_ARTWORK_OK.get(sender);
            }
            
        } catch (FileNotFoundException e) {
            return Lang.MAP_NOT_FOUND.format(sender, input);
        }
        
    }

    private void repairAll(boolean repair) {
        try {
            List<MapArt> arts = ArtMap.instance().getArtDatabase().listMapArt();
            RepairProgress progress = new RepairProgress(arts.size(), repair);
            ArtMap.instance().getLogger().info("Beginning scan of " + progress.total + " artworks");
            repairNext(arts.iterator(), progress);
        } catch (SQLException e) {
            ArtMap.instance().getLogger().log(Level.SEVERE, "Failed to retrieve artwork!", e);
        }

    }

    private void repairNext(Iterator<MapArt> iterator, RepairProgress progress) {
        if (!iterator.hasNext()) {
            String output = progress.repair ? "Repaired" : "Corrupted";
            ArtMap.instance().getLogger().info("Scan Complete: Completed: " + progress.completed + " Good: " + progress.good + " " + output + ": " + progress.repaired + " Failed: " + progress.failed);
            return;
        }
        MapArt art = iterator.next();
        try {
            boolean result = this.repairArtwork(art.getMapId(), progress.repair);
            if(result) {
                progress.repaired++;
            } else {
                progress.good++;
            }
        } catch (FileNotFoundException e) {
            ArtMap.instance().getLogger().log(Level.SEVERE, "Failed to retrieve artwork! :: " + art.getMapId());
            progress.failed++;
        }
        progress.completed++;
        if(progress.lastUpdate + RepairProgress.UPDATE_INTERVAL < System.currentTimeMillis()) {
            progress.lastUpdate = System.currentTimeMillis();
            String output = progress.repair ? "Repaired" : "Corrupted";
            ArtMap.instance().getLogger().info("Scan progress: Completed: " + progress.completed + " Good: " + progress.good + " " + output + ":" + progress.repaired + " Failed: " + progress.failed);
        }
        ArtMap.instance().getScheduler().ASYNC.runLater(() -> repairNext(iterator, progress), 2);
    }

    /**
     * Check wether the specied artwork can be loaded and if repair is true attempt
     * to fix it.
     * 
     * @param id     The Map ID of the artwork to repair
     * @param repair True - Attempt to repair to artwork.
     * @return
     * @throws FileNotFoundException
     */
    private boolean repairArtwork(int id, boolean repair) throws FileNotFoundException {
        Optional<MapArt> art = Optional.empty();
        try {
            art = ArtMap.instance().getArtDatabase().getArtwork(id);
        } catch (SQLException e) {
            return false;
        }
        if(!art.isPresent()) {
            throw new FileNotFoundException("Artwork with the provided ID does not exist. :: " + id);
        }
        Map map = art.get().getMap();
        byte[] currentData = ArtMap.instance().getScheduler().callSync(map::readData);
        if (currentData == null) {
            return false;
        }
        try {
            RestorePlan plan = ArtMap.instance().getArtDatabase().planMapRestore(map, currentData, repair);
            if (plan.getRepairData() != null) {
                Boolean applied = ArtMap.instance().getScheduler().callSync(() -> ArtMap.instance().getArtDatabase().applyRestorePlan(map, plan));
                return applied != null && applied;
            }
            return plan.isCorrupted();
        } catch (SQLException e) {
            ArtMap.instance().getLogger().log(Level.SEVERE, "Failed to inspect artwork!", e);
            return false;
        }
    }

    private static final class RepairProgress {
        private static final long UPDATE_INTERVAL = 30 * 1000;
        private final int total;
        private final boolean repair;
        private int good;
        private int repaired;
        private int failed;
        private int completed;
        private long lastUpdate = Long.MIN_VALUE;

        private RepairProgress(int total, boolean repair) {
            this.total = total;
            this.repair = repair;
        }
    }

}
