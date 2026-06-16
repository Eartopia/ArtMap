package me.Fupery.ArtMap.Painting;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Collections;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import me.Fupery.ArtMap.ArtMap;
import me.Fupery.ArtMap.Command.ReturnMessage;
import me.Fupery.ArtMap.api.Config.Lang;
import me.Fupery.ArtMap.api.Exception.ArtMapException;
import me.Fupery.ArtMap.api.Exception.DuplicateArtworkException;
import me.Fupery.ArtMap.api.Exception.PermissionException;
import me.Fupery.ArtMap.Easel.Canvas;
import me.Fupery.ArtMap.Easel.Easel;
import me.Fupery.ArtMap.Easel.EaselEffect;
import me.Fupery.ArtMap.IO.Database.Database.SaveResult;
import me.Fupery.ArtMap.IO.MapArt;
import me.Fupery.ArtMap.IO.TitleFilter;
import me.Fupery.ArtMap.IO.Database.Map;
import me.Fupery.ArtMap.IO.Protocol.In.Packet.ArtistPacket;
import me.Fupery.ArtMap.IO.Protocol.In.Packet.ArtistPacket.PacketInteract.InteractType;
import me.Fupery.ArtMap.IO.Protocol.In.Packet.PacketType;
import me.Fupery.ArtMap.Painting.Brush.BrushAction;
import me.Fupery.ArtMap.Recipe.ArtMaterial;
import me.Fupery.ArtMap.Utils.ItemUtils;
import me.Fupery.ArtMap.api.Painting.IArtistHandler;
import net.wesjd.anvilgui.AnvilGUI;

public class ArtistHandler implements IArtistHandler {

	private final ConcurrentHashMap<UUID, ArtSession> artists;

	public ArtistHandler() {
		artists = new ConcurrentHashMap<>();
	}

	public boolean handlePacket(Player sender, ArtistPacket packet) {
		if (packet == null || sender == null) {
			return true;
		}
		if (artists.containsKey(sender.getUniqueId())) {
			ArtSession session = artists.get(sender.getUniqueId());
			PacketType type = packet.getType();

			if (type == PacketType.LOOK) {
				ArtistPacket.PacketLook packetLook = (ArtistPacket.PacketLook) packet;
				session.updatePosition(packetLook.getYaw(), packetLook.getPitch());
				return true;
				// Handle Save brush
			} else if (type == PacketType.INTERACT && ArtMaterial
					.getCraftItemType(sender.getInventory().getItemInMainHand()) == ArtMaterial.PAINT_BRUSH) {
				return this.handlePaintBrush(sender, session);
			} else if (type == PacketType.INTERACT) {
				InteractType click = ((ArtistPacket.PacketInteract) packet).getInteraction();
				session.paint(sender.getInventory().getItemInMainHand(),
						(click == InteractType.ATTACK) ? BrushAction.LEFT_CLICK : BrushAction.RIGHT_CLICK);
				session.sendMap(sender);
				return false;
			}
		} else {
			try {
				removePlayer(sender);
			} catch (SQLException | IOException e) {
				ArtMap.instance().getLogger().log(Level.SEVERE, "Error exiting art session!", e);
			}
		}
		return true;
	}

	private boolean handlePaintBrush(Player sender, ArtSession session) {
		// check if the paintbrush has been disabled
		if (ArtMap.instance().getConfiguration().DISABLE_PAINTBRUSH) {
			Lang.PAINTBRUSH_DISABLED.send(sender);
			return false;
		}

		if (session.isRecordCoverSession()) {
			ArtMap.instance().getScheduler().runEntity(sender, () -> finishRecordCover(sender, session));
			return true;
		}

		// handle click with paint brush in main hand causes save
		if (sender.isInsideVehicle() && ArtMap.instance().getArtistHandler().containsPlayer(sender)) {
				ArtMap.instance().getScheduler().runEntity(sender, () -> {
					AnvilGUI.Builder builder = new AnvilGUI.Builder();
					builder.plugin(ArtMap.instance()).text(Lang.TITLE_QUESTION.get(sender)).onClick((slot, snapshot) -> {
					//ignore anything that isnt the output slot
					if(slot != AnvilGUI.Slot.OUTPUT) {
						return Collections.emptyList();
						}
						String title = snapshot.getText();
						TitleFilter filter = new TitleFilter(Lang.Filter.ILLEGAL_EXPRESSIONS.get());
						if (title == null || !filter.check(title)) {
							Lang.BAD_TITLE.send(sender);
							return Arrays.asList(AnvilGUI.ResponseAction.close());
						}
						ArtMap.instance().getScheduler().runEntity(sender, () -> saveArtworkSnapshot(sender, session, title));
						return Arrays.asList(AnvilGUI.ResponseAction.close());
					});
				builder.open(sender);
			});
			return true;
		}
		return false;
	}

	private void saveArtworkSnapshot(Player sender, ArtSession session, String title) {
		Easel easel = session.getEasel();
		try {
			Canvas canvas = Canvas.getCanvas(easel.getItem()).orElseThrow(()-> new ArtMapException("Failed to retrieve canvas!"));
			int mapId = canvas.getMapId();
			Integer originalId = canvas instanceof Canvas.CanvasCopy
					? ((Canvas.CanvasCopy) canvas).getOriginalId()
					: null;
			byte[] mapData = ArtMap.instance().getReflection().getMap(ArtMap.getMap(mapId));
			boolean adminAllowed = sender.isOp() || sender.hasPermission("artmap.admin");
			UUID playerId = sender.getUniqueId();
			String playerName = sender.getName();
				ArtMap.instance().getScheduler().ASYNC.run(() -> {
					try {
						SaveResult result = ArtMap.instance().getArtDatabase().saveArtworkSnapshot(mapId, originalId, title,
								playerId, playerName, adminAllowed, mapData);
						finishSavedArtwork(sender, playerId, session, easel, title, mapData, result);
					} catch (DuplicateArtworkException | PermissionException e) {
						ReturnMessage.send(sender, e.getMessage());
					} catch (Exception e) {
						Lang.SAVE_FAILURE.send(sender, title);
						ArtMap.instance().getLogger().log(Level.SEVERE, "Error saving artwork!", e);
					}
				});
			} catch (Exception e) {
				Lang.SAVE_FAILURE.send(sender, title);
				ArtMap.instance().getLogger().log(Level.SEVERE, "Error preparing artwork save!", e);
			}
		}

	public void finishSavedArtwork(Player sender, UUID playerId, ArtSession session, Easel easel, String title, byte[] mapData,
			SaveResult result) {
		if (sender == null || playerId == null || easel == null || result == null) {
			return;
		}
		ArtMap.instance().getScheduler().runRegion(easel.getLocation(), () ->
				finishSavedArtworkOnEaselRegion(sender, playerId, session, easel, title, mapData, result));
	}

	private void finishSavedArtworkOnEaselRegion(Player sender, UUID playerId, ArtSession session, Easel easel, String title,
			byte[] mapData, SaveResult result) {
		try {
			if (result.isUpdatedExisting()) {
				new Map(result.getLiveMapId()).setMap(mapData, true);
			}
			ArtSession activeSession = session != null ? session : artists.get(playerId);
			if (activeSession != null && activeSession.isActive()) {
				artists.remove(playerId, activeSession);
				activeSession.finishSavedArtworkOnEasel();
			} else {
				artists.remove(playerId);
				easel.removeUser();
			}
			easel.setItem(new ItemStack(Material.AIR));
			easel.playEffect(EaselEffect.SAVE_ARTWORK);
			ArtSession completedSession = activeSession;
			ArtMap.instance().getScheduler().runEntity(sender, () ->
					finishSavedArtworkForPlayer(sender, completedSession, title, result));
		} catch (Exception e) {
			Lang.SAVE_FAILURE.send(sender, title);
			ArtMap.instance().getLogger().log(Level.SEVERE, "Error finalizing artwork save!", e);
		}
	}

	private void finishSavedArtworkForPlayer(Player sender, ArtSession session, String title, SaveResult result) {
		try {
			if (session != null) {
				session.finishSavedArtworkForPlayer(sender);
			}
			ArtMap.instance().getProtocolManager().getPacketReceiver().uninjectPlayer(sender);
			ItemUtils.giveItem(sender, result.getArtwork().getMapItem());
			Lang.SAVE_SUCCESS.send(sender, title);
		} catch (Exception e) {
			Lang.SAVE_FAILURE.send(sender, title);
			ArtMap.instance().getLogger().log(Level.SEVERE, "Error finalizing artwork save for player!", e);
		}
	}

	public void addPlayer(final Player player, Easel easel, Map map, int yawOffset)
			throws ReflectiveOperationException, SQLException, IOException {
		ArtSession session = new ArtSession(player, easel, map, yawOffset);
		if (session.start(player)) {
			ArtMap.instance().getProtocolManager().getPacketReceiver().injectPlayer(player);
			artists.put(player.getUniqueId(), session);
			session.setActive(true);
		}
	}

	public boolean addRecordCoverPlayer(final Player player, Easel easel, Map map, int yawOffset, ItemStack recordItem)
			throws ReflectiveOperationException, SQLException, IOException {
		ArtSession session = new ArtSession(player, easel, map, yawOffset, recordItem);
		if (session.start(player)) {
			ArtMap.instance().getProtocolManager().getPacketReceiver().injectPlayer(player);
			artists.put(player.getUniqueId(), session);
			session.setActive(true);
			Lang.RECORD_COVER_STARTED.send(player);
			return true;
		}
		return false;
	}

	public void finishRecordCover(Player sender, ArtSession session) {
		if (sender == null || session == null || !session.isRecordCoverSession()) {
			return;
		}
		UUID playerId = sender.getUniqueId();
		Easel easel = session.getEasel();
		ArtMap.instance().getScheduler().runRegion(easel.getLocation(), () -> {
			try {
				if (artists.get(playerId) != session) {
					return;
				}
				ItemStack finished = session.finishRecordCoverOnEasel(sender);
				artists.remove(playerId, session);
				easel.playEffect(EaselEffect.SAVE_ARTWORK);
				ArtMap.instance().getScheduler().runEntity(sender, () -> {
					try {
						session.finishRecordCoverForPlayer(sender, finished);
					} finally {
						ArtMap.instance().getProtocolManager().getPacketReceiver().uninjectPlayer(sender);
					}
				});
			} catch (Exception e) {
				ArtMap.instance().getScheduler().runEntity(sender, () -> Lang.GENERIC_ERROR.send(sender));
				ArtMap.instance().getLogger().log(Level.SEVERE, "Error saving record cover!", e);
			}
		});
	}

	public Easel getEasel(Player player) {
		if (artists.containsKey(player.getUniqueId())) {
			return artists.get(player.getUniqueId()).getEasel();
		}
		return null;
	}

	public boolean containsPlayer(Player player) {
		if(player==null) {
			return false;
		}
		return (artists.containsKey(player.getUniqueId()));
	}

	public boolean containsPlayer(UUID player) {
		if(player==null) {
			return false;
		}
		return artists.containsKey(player);
	}

	public void removePlayer(final Player player) throws SQLException, IOException {
		if (!containsPlayer(player))
			return;// just for safety :)
		ArtSession session = artists.get(player.getUniqueId());
		if (!session.isActive())
			return;
		artists.remove(player.getUniqueId());
		session.end(player);
		ArtMap.instance().getProtocolManager().getPacketReceiver().uninjectPlayer(player);
	}

	public ArtSession getCurrentSession(Player player) {
		return artists.get(player.getUniqueId());
	}

	public ArtSession getCurrentSession(UUID player) {
		return artists.get(player);
	}

	private void clearPlayers() {
		for (UUID uuid : artists.keySet()) {
			try {
				Player player = Bukkit.getPlayer(uuid);
				if (player != null) {
					removePlayer(player);
				}
			} catch (SQLException | IOException e) {
				ArtMap.instance().getLogger().log(Level.SEVERE,"Error clearing players art session!",e);
			}
		}
	}

	public Set<UUID> getArtists() {
		return artists.keySet();
	}

	public void stop() {
		clearPlayers();
		ArtMap.instance().getProtocolManager().getPacketReceiver().close();
	}
}
