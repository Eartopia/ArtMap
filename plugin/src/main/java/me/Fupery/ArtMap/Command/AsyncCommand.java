package me.Fupery.ArtMap.Command;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import me.Fupery.ArtMap.ArtMap;
import me.Fupery.ArtMap.api.Config.Lang;

abstract class AsyncCommand {

    protected final String usage;
    private final String permission;
    private final boolean consoleAllowed;
    private final boolean ownerThreadCommand;

    AsyncCommand(String permission, String usage, boolean consoleAllowed) {
        this(permission, usage, consoleAllowed, false);
    }

    AsyncCommand(String permission, String usage, boolean consoleAllowed, boolean ownerThreadCommand) {
        this.permission = permission;
        this.consoleAllowed = consoleAllowed;
        this.ownerThreadCommand = ownerThreadCommand;

        if (usage == null) {
            throw new IllegalArgumentException("Usage must not be null");
        }
        this.usage = usage;
    }

    void runPlayerCommand(final CommandSender sender, final String args[]) {
        if (permission != null && !sender.hasPermission(permission)) {
            ReturnMessage.send(sender, Lang.NO_PERM.get(sender));
            return;
        }
        if (!consoleAllowed && !(sender instanceof Player)) {
            ReturnMessage.send(sender, Lang.NO_CONSOLE.get(sender));
            return;
        }

        Runnable commandTask = () -> {
            ReturnMessage returnMsg = new ReturnMessage(sender, null);
            runCommand(sender, args, returnMsg);
            if (returnMsg.message != null) {
                returnMsg.run();
            }
        };

        if (ownerThreadCommand && sender instanceof Player) {
            ArtMap.instance().getScheduler().runEntity((Player) sender, commandTask);
        } else if (ownerThreadCommand) {
            ArtMap.instance().getScheduler().SYNC.run(commandTask);
        } else {
            ArtMap.instance().getScheduler().ASYNC.run(commandTask);
        }
    }

    public abstract void runCommand(CommandSender sender, String[] args, ReturnMessage msg);
}
