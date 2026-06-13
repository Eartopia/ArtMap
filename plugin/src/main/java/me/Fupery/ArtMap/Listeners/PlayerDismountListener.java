package me.Fupery.ArtMap.Listeners;

import me.Fupery.ArtMap.ArtMap;
import me.Fupery.ArtMap.Painting.ArtSession;

import java.io.IOException;
import java.sql.SQLException;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;

import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.EntityDismountEvent;

import me.Fupery.ArtMap.api.Config.Lang;

public class PlayerDismountListener implements RegisteredListener {

    @EventHandler
    public void onPlayerDismount(EntityDismountEvent event) {

        if (event.getEntity().getType() != EntityType.PLAYER) {
            return;
        }
        Player player = (Player) event.getEntity();
        if (ArtMap.instance().getArtistHandler().containsPlayer(player)) {
            ArtSession session = ArtMap.instance().getArtistHandler().getCurrentSession(player);
            try {
                //[#292] don't dismount players that painted within the last second
                if(session.lastPaintActionWithin(1, TimeUnit.SECONDS)) {
                    event.setCancelled(true);
                    return;
                }
                ArtMap.instance().getArtistHandler().removePlayer(player);
            } catch (SQLException | IOException e) {
                ArtMap.instance().getLogger().log(Level.SEVERE, "Database error!", e);
                Lang.GENERIC_ERROR.send(player);
            }
        }
    }

    @Override
    public void unregister() {
        EntityDismountEvent.getHandlerList().unregister(this);
    }
}
