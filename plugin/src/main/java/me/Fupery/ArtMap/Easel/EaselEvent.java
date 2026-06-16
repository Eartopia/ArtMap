package me.Fupery.ArtMap.Easel;

import java.sql.SQLException;
import java.util.Optional;
import java.util.logging.Level;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import me.Fupery.ArtMap.ArtMap;
import me.Fupery.ArtMap.EartopiaRecordCoverItem;
import me.Fupery.ArtMap.api.Config.Lang;
import me.Fupery.ArtMap.IO.MapArt;
import me.Fupery.ArtMap.IO.Database.Map;
import me.Fupery.ArtMap.Recipe.ArtItem;
import me.Fupery.ArtMap.Recipe.ArtMaterial;
import me.Fupery.ArtMap.Utils.ItemUtils;
import me.Fupery.ArtMap.api.Easel.ClickType;
import me.Fupery.ArtMap.api.Exception.ArtMapException;

public final class EaselEvent {
	private final Easel easel;
	private final ClickType click;
	private final Player player;

	public EaselEvent(Easel easel, ClickType click, Player player) {
		this.easel = easel;
		this.click = click;
		this.player = player;
	}

	public void callEvent() {
		if (!player.hasPermission("artmap.artist")) {
			Lang.NO_PERM.send(player);
			return;
		}
		if (easel.isBeingUsed()) {
			Lang.ActionBar.ELSE_USING.send(player);
			easel.playEffect(EaselEffect.USE_DENIED);
			return;
		}
		if (ArtMap.instance().getPreviewManager().endPreview(player))
			return;

		switch (click) {
			case LEFT_CLICK:
				Lang.ActionBar.EASEL_HELP.send(player);
				return;
			case RIGHT_CLICK:
				if (easel.getItem().getType() == Material.FILLED_MAP) {
					// If the easel has a canvas, player rides the easel
					try {
						Optional<Integer> mapId = ItemUtils.getMapID(easel.getItem());
						if(mapId.isPresent()) {
							ArtMap.instance().getArtistHandler().addPlayer(player, easel,
								new Map(mapId.get()),
								EaselPart.getYawOffset(easel.getFacing()));
						} else {
							ArtMap.instance().getLogger().warning("Broken map on easel for player " + player.getName());
							Lang.ERROR_ON_EASEL.send(player);
						}
					} catch (Exception e) {
						ArtMap.instance().getLogger().log(Level.SEVERE, "Failure having player mount the Easel!", e);
					}
					return;
				} else if (easel.getItem().getType() != Material.AIR) {
					// remove items that were added while instance is unloaded etc.
					try {
						easel.removeItem();
					} catch (SQLException | ArtMapException e) {
						ArtMap.instance().getLogger().log(Level.SEVERE, "Unexpected item on Easel!", e);
					}
					return;
				}
				ItemStack itemInHand = player.getInventory().getItemInMainHand();
				if (EartopiaRecordCoverItem.isBlankRecord(itemInHand)) {
					Map map = null;
					try {
						map = ArtMap.instance().getArtDatabase().createMap();
						byte defaultColour = ArtMap.instance().getDyePalette().getDefaultColour().getColour();
						byte[] template = EartopiaRecordCoverItem.template(defaultColour);
						map.setMap(template, true);
						ArtMap.instance().getArtDatabase().saveInProgressArt(map, template);
					} catch (Exception e) {
						cleanupTemporaryRecordMap(map);
						Lang.GENERIC_ERROR.send(player);
						ArtMap.instance().getLogger().log(Level.SEVERE, "Error creating record cover map!", e);
						return;
					}
					if (map == null) {
						Lang.GENERIC_ERROR.send(player);
						return;
					}
					ItemStack recordItem = EartopiaRecordCoverItem.prepareForPainting(itemInHand);
					map.update(player);
					ItemStack removedRecord = null;
					try {
						removedRecord = mountCanvas(itemInHand, new Canvas(map, player.getName()));
						boolean started = ArtMap.instance().getArtistHandler().addRecordCoverPlayer(player, easel, map,
								EaselPart.getYawOffset(easel.getFacing()), recordItem);
						if (!started) {
							throw new IllegalStateException("Record cover session did not start");
						}
					} catch (Exception e) {
						if (removedRecord != null) {
							ItemUtils.giveItem(player, removedRecord);
						}
						try {
							easel.removeItem();
						} catch (SQLException | ArtMapException cleanupError) {
							ArtMap.instance().getLogger().log(Level.WARNING, "Failed to clean up record cover canvas after start failure.", cleanupError);
						}
						try {
							ArtMap.instance().getArtDatabase().deleteInProgressArt(map);
						} catch (Exception cleanupError) {
							ArtMap.instance().getLogger().log(Level.FINE, "Failed to delete temporary record cover map.", cleanupError);
						}
						Lang.GENERIC_ERROR.send(player);
						ArtMap.instance().getLogger().log(Level.SEVERE, "Failure starting record cover session!", e);
					}
					return;
				}
				ArtMaterial material = ArtMaterial.getCraftItemType(itemInHand);

				if (material == ArtMaterial.CANVAS) {
					// Mount a canvas on the easel
					Map map = null;
					try {
						map = ArtMap.instance().getArtDatabase().createMap();
					} catch (NoSuchFieldException | IllegalAccessException e) {
						Lang.GENERIC_ERROR.send(player);
						ArtMap.instance().getLogger().log(Level.SEVERE, "Error creating map!", e);
					}
				if (map == null) {
					Lang.GENERIC_ERROR.send(player);
					return;
				}
				map.update(player);
				mountCanvas(itemInHand, new Canvas(map,player.getName()));
			} else if (ArtItem.isArtwork(itemInHand)) {
				// Edit an artwork on the easel
				ArtMap.instance().getScheduler().ASYNC.run(() -> {
					Optional<MapArt> art;
					int id;
					boolean unsaved;
					try {
						id = ItemUtils.getMapID(itemInHand).orElseThrow(()-> new ArtMapException("Artwork does not have a mapview!"));
						art = ArtMap.instance().getArtDatabase().getArtwork(id);
						unsaved = ArtMap.instance().getArtDatabase().containsUnsavedArtwork(id);
					} catch(Exception e) {
						ArtMap.instance().getScheduler().runEntity(player, () -> Lang.GENERIC_ERROR.send(player));
						ArtMap.instance().getLogger().log(Level.SEVERE, "Error placing art on easel for edit!",e );
						return;
					}
					ArtMap.instance().getScheduler().runEntity(player, () -> {
						if (art.isPresent()) {
							if (!player.getUniqueId().equals(art.get().getArtistPlayer().getUniqueId()) && !player.hasPermission("artmap.admin")) {
								Lang.ActionBar.NO_EDIT_PERM.send(player);
								easel.playEffect(EaselEffect.USE_DENIED);
								return;
							}
							try {
								Canvas canvas = new Canvas.CanvasCopy(art.get().getMap().cloneMap(), art.get());
								mountCanvas(itemInHand, canvas);
							} catch (Exception e) {
								Lang.GENERIC_ERROR.send(player);
								ArtMap.instance().getLogger().log(Level.SEVERE, "Error placing art on easel for edit!",e );
							}
						} else if ( unsaved ) {
							Canvas canvas = new Canvas(id, player.getName());
							mountCanvas(itemInHand, canvas);
						} else {
							Lang.ActionBar.NEED_CANVAS.send(player);
							easel.playEffect(EaselEffect.USE_DENIED);
						}
					});
				});
			} else {
				Lang.ActionBar.NEED_CANVAS.send(player);
				easel.playEffect(EaselEffect.USE_DENIED);
			}
			return;

		case SHIFT_RIGHT_CLICK:
			easel.breakEasel();
		}
	}

	private ItemStack mountCanvas(ItemStack itemInHand, Canvas canvas) {
		easel.mountCanvas(canvas);
		ItemStack removed = itemInHand.clone();
		removed.setAmount(1);
		player.getInventory().removeItem(removed);
		return removed;
	}

	private void cleanupTemporaryRecordMap(Map map) {
		if (map == null) {
			return;
		}
		try {
			ArtMap.instance().getArtDatabase().deleteInProgressArt(map);
		} catch (Exception cleanupError) {
			ArtMap.instance().getLogger().log(Level.FINE, "Failed to delete temporary record cover map.", cleanupError);
		}
	}
}
