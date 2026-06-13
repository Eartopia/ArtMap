package me.Fupery.ArtMap.Command;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import me.Fupery.ArtMap.ArtMap;

public class ReturnMessage implements Runnable {

    String message;
    private CommandSender sender;

    ReturnMessage(CommandSender sender, String message) {
        this.sender = sender;
        this.message = message;
    }

    @Override
    public void run() {
        send(sender, message);
    }

    public static void send(CommandSender sender, String message) {
        if (sender != null && message != null && !message.isEmpty()) {
            if (sender instanceof Player) {
                ArtMap.instance().getScheduler().runEntity((Player) sender, () -> sender.sendMessage(message));
            } else {
                ArtMap.instance().getScheduler().SYNC.run(() -> sender.sendMessage(message));
            }
        }
    }
}
