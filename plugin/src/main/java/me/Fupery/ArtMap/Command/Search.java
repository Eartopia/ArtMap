package me.Fupery.ArtMap.Command;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Level;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import me.Fupery.ArtMap.ArtMap;
import me.Fupery.ArtMap.api.Config.Lang;
import me.Fupery.ArtMap.IO.MapArt;
import me.Fupery.ArtMap.Menu.API.TextPagination;
import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;

public class Search extends AsyncCommand {
    private static final int MAX_RENDERED_RESULTS = 200;

    Search() {
        super(null, "/art search [--player <playername> | --mine] <searchterm>", false);
    }

    @Override
    public void runCommand(CommandSender sender, String[] args, ReturnMessage msg) {
        // args[0] is search
        if (args.length < 2) {
            msg.set(Lang.SEARCH_USAGE);
            return;
        }
        Player pSender = (Player) sender;
        ArtMap.instance().getScheduler().runEntity(pSender, () -> {
            UUID senderId = pSender.getUniqueId();
            String senderName = pSender.getName();
            boolean admin = pSender.hasPermission("artmap.admin");
            ArtMap.instance().getScheduler().ASYNC.run(() -> executeSearch(pSender, args, senderId, senderName, admin));
        });
    }

    private void executeSearch(Player pSender, String[] args, UUID senderId, String senderName, boolean admin) {
        String searchTerm = "";
        String playerName = null;
        UUID playerId = null;
        boolean mine = false;

        if("--mine".equals(args[1].trim())) {
            mine = true;
            if(args.length>2) {
                searchTerm = args[2].trim();
            }
            playerId = senderId;
        } else if("--player".equals(args[1].trim())) {
            if (args.length < 3) {
                ReturnMessage.send(pSender, Lang.SEARCH_USAGE);
                return;
            }
            playerName = args[2].trim();
            Optional<UUID> optPlayerId = ArtMap.instance().getHeadsCache().getPlayerUUID(playerName);
            if(!optPlayerId.isPresent()) {
                ReturnMessage.send(pSender, Lang.PLAYER_NOT_FOUND, playerName);
                return;
            } else {
                playerId = optPlayerId.get();
            }
            if(args.length>3) {
                searchTerm = args[3].trim();
            }
        } else {
            searchTerm = args[1];
        }

        
        List<MapArt> art = new ArrayList<>();
        try {
            art = ArtMap.instance().getArtDatabase().searchArtworks(searchTerm,playerId);
        } catch (SQLException e) {
            Lang.GENERIC_ERROR.send(pSender);
            ArtMap.instance().getLogger().log(Level.SEVERE,"SQL Exception on search.",e);
            return;
        }

        List<String> artists = new ArrayList<>();
        if(!mine && playerName == null) {
            artists = ArtMap.instance().getArtDatabase().searchArtists(searchTerm);
        }
        SearchResult result = new SearchResult(artists, art, mine, playerName);
        ArtMap.instance().getScheduler().runEntity(pSender,
                () -> sendSearchResult(pSender, result, senderId, senderName, admin));
    }

    private void sendSearchResult(Player pSender, SearchResult result, UUID senderId, String senderName, boolean admin) {
        List<TextComponent> text = new ArrayList<>();
        int renderedResults = 0;

        if(!result.mine && result.playerName == null) {
            text.add(new TextComponent(Lang.SEARCH_ARTISTS.get(pSender) + ": " + result.artists.size()));
            //clickable links for each artist
            for(String artist : result.artists) {
                if (renderedResults >= MAX_RENDERED_RESULTS) {
                    break;
                }
                text.add(this.clickableArtist(pSender, artist));
                renderedResults++;
            }
        }
        text.add(new TextComponent(Lang.SEARCH_ARTWORKS.get(pSender) + ": " + result.artworks.size()));
        //clickable links for each artwork
        for(MapArt artwork : result.artworks) {
            if (renderedResults >= MAX_RENDERED_RESULTS) {
                break;
            }
            text.add(this.clickableArtwork(pSender, artwork, senderName, admin));
            renderedResults++;
        }
        if (result.artists.size() + result.artworks.size() > renderedResults) {
            text.add(new TextComponent(Lang.SEARCH_TRUNCATED.format(pSender, MAX_RENDERED_RESULTS)));
        }

        TextPagination pages = new TextPagination(text.toArray(new TextComponent[text.size()]), Lang.SEARCH_TITLE.get(pSender), senderId);
        Page.startPagination(pSender, pages);
    }

    private TextComponent clickableArtist(Player viewer, String artist) {
        TextComponent text = new TextComponent("[ "+ artist + " ]");
        text.setBold(true);
        text.setColor(ChatColor.GRAY);
        text.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/artmap search --player " + artist));
        text.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new BaseComponent[]{ new TextComponent(Lang.SEARCH_ARTIST_HOVER.get(viewer)) }));
        return text;
    }

    private TextComponent clickableArtwork(Player user, MapArt art, String userName, boolean admin) {
        TextComponent text = new TextComponent(art.getTitle());
        text.setColor(ChatColor.AQUA);
        text.addExtra(ChatColor.WHITE + Lang.SEARCH_BY.get(user) + ChatColor.GRAY + art.getArtistName());
        int textLen = art.getTitle().length() + art.getArtistName().length();
        StringBuilder sb = new StringBuilder();
        for(int i=textLen; i<(50-textLen); i++) {
            sb.append(".");
        }
        text.addExtra(ChatColor.DARK_GRAY+sb.toString());
        TextComponent previewButton = new TextComponent(" [" + Lang.SEARCH_PREVIEW_BUTTON.get(user) + "] ");
        previewButton.setColor(ChatColor.YELLOW);
        previewButton.setBold(true);
        previewButton.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Arrays.asList(new TextComponent(Lang.SEARCH_PREVIEW_HOVER.get(user))).toArray(new BaseComponent[0])));
        previewButton.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/art preview \"" + art.getTitle() + "\""));
        text.addExtra(previewButton);
        if(admin) {
            //"/art give <player> <easel|canvas|paintbrush|artwork:<title>> [amount]"
            TextComponent giveButton = new TextComponent(" [" + Lang.SEARCH_GIVE_BUTTON.get(user) + "] ");
            giveButton.setColor(ChatColor.DARK_GREEN);
            giveButton.setBold(true);
            giveButton.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Arrays.asList(new TextComponent(Lang.SEARCH_GIVE_HOVER.get(user))).toArray(new BaseComponent[0])));
            giveButton.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/art give " + userName + " \"artwork:" + art.getTitle() +"\""));
            text.addExtra(giveButton);
        }
        return text;
    }

    private static final class SearchResult {
        private final List<String> artists;
        private final List<MapArt> artworks;
        private final boolean mine;
        private final String playerName;

        private SearchResult(List<String> artists, List<MapArt> artworks, boolean mine, String playerName) {
            this.artists = artists;
            this.artworks = artworks;
            this.mine = mine;
            this.playerName = playerName;
        }
    }

}
