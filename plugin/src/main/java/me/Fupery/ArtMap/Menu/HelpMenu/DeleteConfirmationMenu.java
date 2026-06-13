package me.Fupery.ArtMap.Menu.HelpMenu;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Future;
import java.util.logging.Level;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import me.Fupery.ArtMap.ArtMap;
import me.Fupery.ArtMap.api.Config.Lang;
import me.Fupery.ArtMap.IO.MapArt;
import me.Fupery.ArtMap.Menu.API.ChildMenu;
import me.Fupery.ArtMap.Menu.API.ListMenu;
import me.Fupery.ArtMap.Menu.Button.Button;
import me.Fupery.ArtMap.Menu.Event.MenuCloseReason;
import me.Fupery.ArtMap.Menu.Handler.CacheableMenu;
import me.Fupery.ArtMap.Recipe.ArtItem;

public class DeleteConfirmationMenu extends ListMenu implements ChildMenu {
	private ArtistArtworksMenu parent;
	private boolean adminViewing;
	private MapArt artwork;

	public DeleteConfirmationMenu(ArtistArtworksMenu parent, MapArt artwork, boolean adminViewing) {
		super(Lang.MenuTitle.MENU_DELETE.get(), 0);
		this.parent = parent;
		this.adminViewing = adminViewing;
		this.artwork = artwork;
	}

	public static boolean isPreviewItem(ItemStack item) {
		return item != null && item.getType() == Material.FILLED_MAP && item.hasItemMeta()
				&& item.getItemMeta().hasLore() && item.getItemMeta().getLore().get(0).equals(ArtItem.PREVIEW_KEY);
	}

	@Override
	public CacheableMenu getParent(Player viewer) {
		return parent;
	}

	@Override
	protected Future<List<Button>> getListItems() {
		List<Button> buttons = new ArrayList<>();
		buttons.add(new AcceptButton(this.parent, this.artwork, adminViewing));
		return CompletableFuture.completedFuture(buttons);
	}

	private static class AcceptButton extends Button {

		private final MapArt artwork;
		private final ArtistArtworksMenu artworkMenu;

		private AcceptButton(ArtistArtworksMenu menu, MapArt artwork, boolean adminButton) {
			super(Material.REDSTONE);
			ItemMeta meta = new ItemStack(Material.REDSTONE).getItemMeta();
			meta.setDisplayName(HelpMenu.acceptName());
			List<String> lore = new ArrayList<>();
			lore.add(HelpMenu.acceptText());
			meta.setLore(lore);
			setItemMeta(meta);
			this.artwork = artwork;
			this.artworkMenu = menu;
		}

		@Override
		public void onClick(Player player, ClickType clickType) {

				if (clickType == ClickType.LEFT) {
					ArtMap.instance().getMenuHandler().closeMenu(player, MenuCloseReason.DONE);
					UUID playerId = player.getUniqueId();
					boolean canDelete = this.artwork.getArtist().equals(playerId) || player.hasPermission("artmap.admin");

					ArtMap.instance().getScheduler().ASYNC.run(() -> {
						if (canDelete) {
							try {
								ArtMap.instance().getArtDatabase().deleteArtwork(this.artwork);
								ArtMap.instance().getScheduler().runEntity(player, () -> {
									Lang.DELETED.send(player, this.artwork.getTitle());
									ArtMap.instance().getMenuHandler().openMenu(player, this.artworkMenu);
								});
							} catch (SQLException | NoSuchFieldException | IllegalAccessException e) {
								ArtMap.instance().getLogger().log(Level.SEVERE, "Error deleting artwork!!", e);
								Lang.GENERIC_ERROR.send(player);
							return; 
						}
					} else {
							Lang.NO_PERM.send(player);
							return;
						}
					});
				}
		}
	}
}
