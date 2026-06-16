package me.Fupery.ArtMap.Command;

import java.util.logging.Level;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import me.Fupery.ArtMap.ArtMap;
import me.Fupery.ArtMap.api.Config.Lang;
import me.Fupery.ArtMap.api.Exception.ArtMapException;
import me.Fupery.ArtMap.api.Exception.DuplicateArtworkException;
import me.Fupery.ArtMap.api.Exception.PermissionException;
import me.Fupery.ArtMap.Easel.Canvas;
import me.Fupery.ArtMap.Easel.Easel;
import me.Fupery.ArtMap.IO.Database.Database.SaveResult;
import me.Fupery.ArtMap.IO.TitleFilter;
import me.Fupery.ArtMap.Painting.ArtSession;

class CommandSave extends AsyncCommand {

    private TitleFilter filter;

    CommandSave() {
        super("artmap.artist", "/art save <title>", false);
        this.filter = new TitleFilter(Lang.Filter.ILLEGAL_EXPRESSIONS.get());
    }

    @Override
    public void runCommand(CommandSender sender, String[] args, ReturnMessage msg) {
        if (ArtMap.instance().getConfiguration().FORCE_GUI) {
            Lang.PAINTBRUSH_FORCED.send(sender);
            return;
        }
        if(args.length<2) {
            Lang.SAVE_USAGE.send(sender);
            return;
        }

        final String title = args[1];

        final Player player = (Player) sender;

        if (!this.filter.check(title)) {
            msg.set(Lang.BAD_TITLE);
            return;
        }

        ArtMap.instance().getScheduler().runEntity(player, () -> {
            if (!ArtMap.instance().getArtistHandler().containsPlayer(player)) {
                Lang.NOT_RIDING_EASEL.send(player);
                return;
            }

            Easel easel = ArtMap.instance().getArtistHandler().getEasel(player);

            if (easel == null) {
                Lang.NOT_RIDING_EASEL.send(player);
                return;
            }
            try {
                ArtSession session = ArtMap.instance().getArtistHandler().getCurrentSession(player);
                if (session == null) {
                    Lang.NOT_RIDING_EASEL.send(player);
                    return;
                }
                if (session.isRecordCoverSession()) {
                    ArtMap.instance().getArtistHandler().finishRecordCover(player, session);
                    return;
                }
                Canvas canvas = Canvas.getCanvas(easel.getItem()).orElseThrow(()-> new ArtMapException("Could not retrieve canvas!"));
                int mapId = canvas.getMapId();
                Integer originalId = canvas instanceof Canvas.CanvasCopy
                        ? ((Canvas.CanvasCopy) canvas).getOriginalId()
                        : null;
                byte[] mapData = ArtMap.instance().getReflection().getMap(ArtMap.getMap(mapId));
                boolean adminAllowed = player.isOp() || player.hasPermission("artmap.admin");
                java.util.UUID playerId = player.getUniqueId();
                String playerName = player.getName();

                ArtMap.instance().getScheduler().ASYNC.run(() -> saveSnapshot(player, playerId, session, easel, title, mapId,
                        originalId, mapData, adminAllowed, playerName));
            } catch (Exception e) {
                Lang.SAVE_FAILURE.send(player, title);
                ArtMap.instance().getLogger().log(Level.SEVERE, "Database error!", e);
            }
        });
    }

    private void saveSnapshot(Player player, java.util.UUID playerId, ArtSession session, Easel easel, String title,
            int mapId, Integer originalId, byte[] mapData, boolean adminAllowed, String playerName) {
        try {
            SaveResult result = ArtMap.instance().getArtDatabase().saveArtworkSnapshot(mapId, originalId, title, playerId,
                    playerName, adminAllowed, mapData);
            ArtMap.instance().getArtistHandler().finishSavedArtwork(player, playerId, session, easel, title, mapData, result);
        } catch (DuplicateArtworkException | PermissionException e) {
            ReturnMessage.send(player, e.getMessage());
        } catch (Exception e) {
            Lang.SAVE_FAILURE.send(player, title);
            ArtMap.instance().getLogger().log(Level.SEVERE, "Database error!", e);
        }
    }
}
