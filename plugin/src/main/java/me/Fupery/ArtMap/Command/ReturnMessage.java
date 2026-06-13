package me.Fupery.ArtMap.Command;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import me.Fupery.ArtMap.ArtMap;
import me.Fupery.ArtMap.api.Config.Lang;

public class ReturnMessage implements Runnable {

    String message;
    private CommandSender sender;
    private Lang localizedMessage;
    private Object[] localizedArgs = new Object[0];

    ReturnMessage(CommandSender sender, String message) {
        this.sender = sender;
        this.message = message;
    }

    @Override
    public void run() {
        if (localizedMessage != null) {
            localizedMessage.send(sender, localizedArgs);
            return;
        }
        send(sender, message);
    }

    void set(Lang message, Object... args) {
        this.message = null;
        this.localizedMessage = message;
        this.localizedArgs = args == null ? new Object[0] : args.clone();
    }

    boolean hasMessage() {
        return localizedMessage != null || message != null;
    }

    public static void send(CommandSender sender, Lang message, Object... args) {
        if (sender != null && message != null) {
            message.send(sender, args);
        }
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
