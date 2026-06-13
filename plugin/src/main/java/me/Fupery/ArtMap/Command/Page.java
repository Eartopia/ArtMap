package me.Fupery.ArtMap.Command;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import me.Fupery.ArtMap.ArtMap;
import me.Fupery.ArtMap.api.Config.Lang;
import me.Fupery.ArtMap.Menu.API.TextPagination;

/**
 * Page command handles pagination requests from other commands.
 */
public class Page extends AsyncCommand {

    private static final Map<UUID,TextPagination> pageMap = new ConcurrentHashMap<>();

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
            msg.set(Lang.PAGE_SYNTAX_INVALID);
            return;
        }

        UUID playerId = null;
        int pageNum = 1;
        try {
            playerId = UUID.fromString(args[1]);
            pageNum = Integer.parseInt(args[2]);
        } catch(Exception e) {
            msg.set(Lang.PAGE_FORMAT_INVALID);
            return;
        }

        Player player = Bukkit.getPlayer(playerId);
        if(player == null) {
            msg.set(Lang.PAGE_PLAYER_NOT_FOUND);
            return;
        }

        TextPagination pages = pageMap.get(playerId);
        if(pages == null) {
            msg.set(Lang.PAGE_EXPIRED);
            return;
        }
        int requestedPage = pageNum;
        ArtMap.instance().getScheduler().runEntity(player, () -> pages.sendPlayerPage(player, requestedPage));
    }

}
