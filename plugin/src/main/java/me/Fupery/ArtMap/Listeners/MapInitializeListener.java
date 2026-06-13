package me.Fupery.ArtMap.Listeners;

import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.logging.Level;

import org.bukkit.event.EventHandler;
import org.bukkit.event.server.MapInitializeEvent;
import org.bukkit.scheduler.BukkitRunnable;

import me.Fupery.ArtMap.ArtMap;
import me.Fupery.ArtMap.IO.Database.Database.RestorePlan;
import me.Fupery.ArtMap.IO.Database.Map;

public class MapInitializeListener extends BukkitRunnable implements RegisteredListener {

    private static final Queue<Integer> mapQueue = new ConcurrentLinkedQueue<>();
    private static final Set<Integer> queuedMaps = ConcurrentHashMap.newKeySet();
    private static BukkitRunnable runnable = null;

    private synchronized void createRunner() {
        if(runnable == null) {
            ArtMap.instance().getLogger().info("Created Artmap map initialize queue task.");
            this.runTaskTimer(ArtMap.instance(), 0, 20);
            runnable = this;
        }
    }

    @EventHandler
    public void onMapInitialize(MapInitializeEvent event) {
        createRunner();
        Integer mapId = event.getMap().getId();
        if(queuedMaps.add(mapId)) {
            mapQueue.add(mapId);
        }
    }

    @Override
    public void unregister() {
        MapInitializeEvent.getHandlerList().unregister(this);
        if (runnable != null) {
            runnable.cancel();
            runnable = null;
        }
        mapQueue.clear();
        queuedMaps.clear();
    }

    @Override
    public void run() {
        Integer mapId = mapQueue.poll();
        if(mapId == null) {
            return;
        }
        queuedMaps.remove(mapId);
        ArtMap.instance().getScheduler().ASYNC.run(() -> restoreInitializedMap(mapId));
    }

    private void restoreInitializedMap(Integer mapId) {
        int stop = 0;
        try {
            if (!ArtMap.instance().getArtDatabase().containsArtwork(mapId)) {
                return;
            }
            stop = 1;
            Map map = new Map(mapId);
            byte[] currentData = ArtMap.instance().getScheduler().callSync(map::readData);
            if (currentData == null) {
                return;
            }
            stop = 2;
            RestorePlan plan = ArtMap.instance().getArtDatabase().planMapRestore(map, currentData, true);
            if (plan.getRepairData() != null) {
                ArtMap.instance().getScheduler().callSync(() -> ArtMap.instance().getArtDatabase().applyRestorePlan(map, plan));
            }
        } catch (Exception e) {
            ArtMap.instance().getLogger().log(Level.SEVERE, "Error with map restore! Stop="+stop, e);
        }
    }
}
