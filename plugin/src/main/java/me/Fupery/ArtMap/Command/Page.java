package me.Fupery.ArtMap.Command;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import me.Fupery.ArtMap.api.Config.Lang;
import me.Fupery.ArtMap.Menu.API.TextPagination;

/**
 * Page command handles pagination requests from other commands.
 */
public class Page extends AsyncCommand {

    private static Map<UUID,TextPagination> pageMap = new HashMap<>();

    Page() {
        //artmap page <playerid> <page>
        super(null, "/art page <playerid> <page>", false, true);
    }

    public static void startPagination(Player player, TextPagination pages) {
        pageMap.put(player.getUniqueId(), pages);
        pages.sendPlayerPage(player, 1);
    }

    @Override
    public void runCommand(CommandSender sender, String[] args, ReturnMessage msg) {
        // args[0] is export
        if (args.length < 3) {
            msg.message = Lang.PAGE_SYNTAX_INVALID.get(sender);
            return;
        }

        UUID playerId = null;
        int pageNum = 1;
        try {
            playerId = UUID.fromString(args[1]);
            pageNum = Integer.parseInt(args[2]);
        } catch(Exception e) {
            msg.message = Lang.PAGE_FORMAT_INVALID.get(sender);
            return;
        }

        Player player = Bukkit.getPlayer(playerId);
        if(player == null) {
            msg.message = Lang.PAGE_PLAYER_NOT_FOUND.get(sender);
            return;
        }

        TextPagination pages = pageMap.get(playerId);
        if(pages == null) {
            msg.message = Lang.PAGE_EXPIRED.get(sender);
            return;
        }
        pages.sendPlayerPage(player, pageNum);
    }

}
