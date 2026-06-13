package me.Fupery.ArtMap.Command;

import org.bukkit.command.CommandSender;

import me.Fupery.ArtMap.ArtMap;
import me.Fupery.ArtMap.api.Config.Lang;
import me.Fupery.ArtMap.IO.Legacy.DatabaseConverter;
import me.Fupery.ArtMap.IO.Legacy.FlatDatabaseConverter;
import me.Fupery.ArtMap.IO.Legacy.V2DatabaseConverter;

class CommandConvert extends AsyncCommand {

    CommandConvert() {
		super("artmap.admin", "/art convert [--force]", true);
    }

    @Override
    public void runCommand(CommandSender sender, String[] args, ReturnMessage msg) {
        boolean isForced = false;
        boolean conversionDone = false;
        if(args.length > 1 && args[1].equals("--force")) {
            isForced = true;
        }

        //figure out which conversion we are doing
        DatabaseConverter flat = new FlatDatabaseConverter(ArtMap.instance());
        DatabaseConverter v2 = new V2DatabaseConverter(ArtMap.instance());
        if(flat.isNeeded()) {
            ReturnMessage.send(sender, Lang.CONVERT_FLAT_NEEDED.get(sender));
            conversionDone = flat.createExport(sender, false);
        }
        if(v2.isNeeded()) {
            ReturnMessage.send(sender, Lang.CONVERT_V2_NEEDED.get(sender));
            conversionDone = v2.createExport(sender, false);
        }
        if(isForced && flat.canBeForced()) {
            ReturnMessage.send(sender, Lang.CONVERT_FLAT_FORCED.get(sender));
            conversionDone = flat.createExport(sender, true);
        }
        if(isForced && v2.canBeForced()) {
            ReturnMessage.send(sender, Lang.CONVERT_V2_FORCED.get(sender));
            conversionDone = v2.createExport(sender, true);
        }
        if(conversionDone) {
            ReturnMessage.send(sender, Lang.CONVERT_IMPORT_HINT.get(sender));
        } else {
            ReturnMessage.send(sender, Lang.CONVERT_NOT_NEEDED.get(sender));
        }
    }
}
