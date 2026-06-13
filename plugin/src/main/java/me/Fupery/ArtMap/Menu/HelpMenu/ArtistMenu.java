package me.Fupery.ArtMap.Menu.HelpMenu;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Future;
import java.util.logging.Level;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.meta.SkullMeta;

import me.Fupery.ArtMap.ArtMap;
import me.Fupery.ArtMap.api.Config.Lang;
import me.Fupery.ArtMap.api.Exception.HeadFetchException;
import me.Fupery.ArtMap.Menu.API.ChildMenu;
import me.Fupery.ArtMap.Menu.API.ListMenu;
import me.Fupery.ArtMap.Menu.API.SoundCompat;
import me.Fupery.ArtMap.Menu.Button.Button;
import me.Fupery.ArtMap.Menu.Handler.CacheableMenu;

public class ArtistMenu extends ListMenu implements ChildMenu {

	private final Player viewer;
	private static boolean haveWarnedUser = false;
	private volatile List<UUID> loadedArtists = Collections.emptyList();
	private volatile int notCached;

	public ArtistMenu(Player viewer) {
		super(ChatColor.BLUE + Lang.MenuTitle.MENU_ARTIST.get(), ArtMap.instance().getMenuHandler().MENU.HELP, 0);
		this.viewer = viewer;
	}

	@Override
	public CacheableMenu getParent(Player viewer) {
		return ArtMap.instance().getMenuHandler().MENU.HELP.get(viewer);
	}

	@Override
	protected Future<List<Button>> getListItems() {
		List<Button> buttons = new LinkedList<>();

		ArtworkListButton playerButton = createArtistButton(viewer.getUniqueId());
		for (UUID artist : loadedArtists) {
			ArtworkListButton button = createArtistButton(artist);
			if (button != null) {
				buttons.add(button);
			}
		}
		buttons.sort((Button o1, Button o2) -> ((ArtworkListButton) o1).artistName.toLowerCase()
				.compareTo(((ArtworkListButton) o2).artistName.toLowerCase()));
		if (playerButton != null) {
			buttons.add(0, playerButton);
		}
		return CompletableFuture.completedFuture(buttons);
	}

	@Override
	public void onMenuOpenEvent(Player viewer) {
		if (notCached > 1 && !haveWarnedUser) {
			viewer.sendMessage(Lang.ARTIST_HEADS_LOADING.format(viewer, notCached));
			haveWarnedUser = true;
		}
	}

	@Override
	protected void preload(Player player) {
		try {
			loadedArtists = ArtMap.instance().getArtDatabase().listArtists(this.viewer.getUniqueId());
			notCached = Math.max(0, loadedArtists.size() - ArtMap.instance().getHeadsCache().getCacheSize());
		} catch (SQLException e) {
			loadedArtists = Collections.emptyList();
			notCached = 0;
			ArtMap.instance().getLogger().log(Level.SEVERE, "Database error!", e);
		}
	}

	private ArtworkListButton createArtistButton(UUID artist) {
		try {
			return new ArtworkListButton(artist, ArtMap.instance().getHeadsCache().isHeadCached(artist));
		} catch (HeadFetchException e) {
			try {
				return new ArtworkListButton(artist, false);
			} catch (HeadFetchException ignored) {
				return null;
			}
		}
	}

	public Player getViewer() {
		return Bukkit.getPlayer(this.viewer.getUniqueId());
	}

	private ArtistMenu getMenu() {
		return this;
	}

	public class ArtworkListButton extends Button {

		final UUID artist;
		String artistName;
		//TODO: Fix this when we rearrange the database.  Get the artist name from the database and not try and pull it off the meta
		public ArtworkListButton(UUID artist, boolean loadHeads) throws HeadFetchException {
			super(Material.PLAYER_HEAD);
			this.artist = artist;

			SkullMeta meta = (SkullMeta) getItemMeta();
			this.artistName = artist.toString();
			meta.setDisplayName(artist.toString());
			if(loadHeads) {
				meta = (SkullMeta) ArtMap.instance().getHeadsCache().getHead(artist).getItemMeta();
				this.artistName = meta.getDisplayName();
			}
			meta.setLore(Collections.singletonList(HelpMenu.CLICK));
			setItemMeta(meta.clone());
		}

		@Override
		public void onClick(Player player, ClickType clickType) {
			SoundCompat.UI_BUTTON_CLICK.play(player);
			ArtMap.instance().getMenuHandler().openMenu(player,
			        new ArtistArtworksMenu(getMenu(), this.artist, this.artistName, player.hasPermission("artmap.admin"), 0));
		}
	}
}
