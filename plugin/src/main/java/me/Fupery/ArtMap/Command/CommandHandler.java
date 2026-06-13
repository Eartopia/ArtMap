package me.Fupery.ArtMap.Command;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.logging.Level;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.Command;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.MapMeta;
import org.bukkit.map.MapCanvas;
import org.bukkit.map.MapRenderer;
import org.bukkit.map.MapView;
import org.bukkit.map.MapView.Scale;

import me.Fupery.ArtMap.ArtMap;
import me.Fupery.ArtMap.api.Config.Lang;
import me.Fupery.ArtMap.Event.PlayerOpenMenuEvent;
import me.Fupery.ArtMap.IO.MapArt;
import me.Fupery.ArtMap.Menu.Handler.MenuHandler;
import me.Fupery.ArtMap.Recipe.ArtItem;
import me.Fupery.ArtMap.Recipe.ArtMaterial;
import me.Fupery.ArtMap.Utils.ItemUtils;

public class CommandHandler implements CommandExecutor, TabCompleter {

    private final HashMap<String, AsyncCommand> commands;
	private static final List<String> ROOT_COMMANDS = Arrays.asList(
			"help", "save", "clear", "delete", "preview", "search", "page", "give", "palette",
			"import", "export", "convert", "repair"
	);

    public CommandHandler() {
        commands = new HashMap<>();
        //Commands are dispatched through the sender's safe scheduler context.

		commands.put("save", new CommandSave());

		commands.put("clear", new CommandClear());

		commands.put("delete", new CommandDelete());

		commands.put("preview", new CommandPreview());

		commands.put("import", new CommandImport());

		commands.put("export", new CommandExport());

		commands.put("test", new CommandTest());

		commands.put("convert", new CommandConvert());

		commands.put("repair", new Repair());

		commands.put("search", new Search());

		commands.put("page", new Page());

			commands.put("palette", new AsyncCommand("artmap.admin", "/art palette", true, true) {
			@Override
			public void runCommand(CommandSender sender, String[] args, ReturnMessage msg) {
				MapView mapView = Bukkit.getServer().createMap(((Player) sender).getWorld());
				mapView.getRenderers().clear();
				mapView.setScale(Scale.CLOSEST);
				mapView.addRenderer(new MapRenderer() {
					boolean done = false;
					@Override
					public void render(MapView view, MapCanvas canvas, Player player) {
						if (!done) {
							for (int y = 0; y < 128; y++) {
								for (int x = 0; x < 128; x++) {
									if (x < 64) {
										canvas.setPixel(x, y, (byte) (y));
									} else {
										canvas.setPixel(x, y, (byte) (y + 128));
									}
								}
							}
							done = true;
						}
					}
				});
				ItemStack map = new ItemStack(Material.FILLED_MAP, 1);
				MapMeta meta = (MapMeta) map.getItemMeta();
				meta.setMapView(mapView);
				map.setItemMeta(meta);
				((Player) sender).getInventory().setItemInMainHand(map);
			}
		});
		
		commands.put("give", new AsyncCommand("artmap.admin", "/art give <player> <easel|canvas|paintbrush|unsaved:<id>|artwork:<title>> [amount]", true) {
			@Override
			public void runCommand(CommandSender sender, String[] args, ReturnMessage msg) {
				if (args.length < 3) {
					msg.message = Lang.style(this.usage);
					return;
				}
					Player player = ArtMap.instance().getScheduler().callSync(() -> Bukkit.getPlayer(args[1]));
					if (player != null) {
						ItemStack item = null;
						if (args[2].equalsIgnoreCase("easel")) {
							item = ArtMap.instance().getScheduler().callSync(() -> ArtMaterial.EASEL.getItem());
						} else if (args[2].equalsIgnoreCase("canvas")) {
							item = ArtMap.instance().getScheduler().callSync(() -> ArtMaterial.CANVAS.getItem());
						} else if (args[2].equalsIgnoreCase("paintbrush")) {
							item = ArtMap.instance().getScheduler().callSync(() -> ArtMaterial.PAINT_BRUSH.getItem());
					} else if (args[2].contains("unsaved:")) {
						String[] strings = args[2].split(":");
						if (strings.length > 1) {
							int id = Integer.parseInt(strings[1]);
								try {
									if(!ArtMap.instance().getArtDatabase().containsUnsavedArtwork(id)) {
										ReturnMessage.send(sender, Lang.GIVE_UNSAVED_NOT_FOUND.get(sender));
										return;
									}
									item = ArtMap.instance().getScheduler().callSync(() -> new ArtItem.InProgressArtworkItem(id, player.getName()).toItemStack());
								} catch( Exception e) {
									ReturnMessage.send(sender, Lang.GENERIC_ERROR.get(sender));
									ArtMap.instance().getLogger().log(Level.SEVERE, "Error retrieving art!", e);
								}
						}
					} else if (args[2].contains("artwork:")) {
						String[] strings = args[2].split(":");
						if (strings.length > 1) {
							String title = strings[1];
							try {
									Optional<MapArt> art = ArtMap.instance().getArtDatabase().getArtwork(title);
									if (!art.isPresent()) {
										ReturnMessage.send(sender, Lang.MAP_NOT_FOUND.format(sender, title));
										return;
									}
									MapArt artwork = art.get();
									item = ArtMap.instance().getScheduler().callSync(artwork::getMapItem);
								} catch( Exception e) {
									ReturnMessage.send(sender, Lang.GENERIC_ERROR.get(sender));
									ArtMap.instance().getLogger().log(Level.SEVERE, "Error retrieving art!", e);
								}
						}
					}
					if (item == null) {
						ReturnMessage.send(sender, Lang.style(this.usage));
						return;
					}
					if (args.length > 3) {
						int amount;
						try {
							amount = Integer.parseInt(args[3]);
						} catch (NumberFormatException exception) {
							ReturnMessage.send(sender, Lang.style(this.usage));
							return;
						}
						if (amount > 1) {
							item.setAmount(amount);
						}
						}
						ItemStack finalItem = item;
						ArtMap.instance().getScheduler().runEntity(player, () -> ItemUtils.giveItem(player, finalItem));
						return;
					}
					ReturnMessage.send(sender, Lang.PLAYER_NOT_FOUND.format(sender, args[1]));
				}
			});

        //convenience commands
			commands.put("help", new AsyncCommand("artmap.menu", "/art [help]", true, true) {
            @Override
            public void runCommand(CommandSender sender, String[] args, ReturnMessage msg) {
                if (sender instanceof Player) {
                    ArtMap.instance().getScheduler().SYNC.run(() -> {
                        if (args.length > 0) {
							Lang.Array.CONSOLE_HELP.send(sender);
							return;
                        }
                        PlayerOpenMenuEvent event = new PlayerOpenMenuEvent((Player) sender);
                        Bukkit.getServer().getPluginManager().callEvent(event);
                        MenuHandler menuHandler = ArtMap.instance().getMenuHandler();
                        menuHandler.openMenu(((Player) sender), menuHandler.MENU.HELP.get(((Player) sender)));
                    });
                } else {
                    Lang.Array.CONSOLE_HELP.send(sender);
                }
            }
        });
    }

    @Override
    public boolean onCommand(CommandSender sender, org.bukkit.command.Command command, String label, String[] args) {
		// handle quoted arguements since spigot does not
		String[] fixedArgs = fixQuotedArgs(args);

		if (fixedArgs.length > 0) {

			if (commands.containsKey(fixedArgs[0].toLowerCase())) {
				commands.get(fixedArgs[0].toLowerCase()).runPlayerCommand(sender, fixedArgs);
            } else {
                Lang.HELP.send(sender);
            }

        } else {
			commands.get("help").runPlayerCommand(sender, fixedArgs);
        }
		return true;
    }

	@Override
	public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
		if (args.length == 1) {
			String prefix = args[0].toLowerCase(Locale.ROOT);
			ArrayList<String> matches = new ArrayList<>();
			for (String subcommand : ROOT_COMMANDS) {
				if (subcommand.startsWith(prefix) && commands.containsKey(subcommand)) {
					matches.add(subcommand);
				}
			}
			return matches;
		}
		if (args.length == 2 && "search".equalsIgnoreCase(args[0])) {
			String prefix = args[1].toLowerCase(Locale.ROOT);
			ArrayList<String> matches = new ArrayList<>();
			for (String option : Arrays.asList("--mine", "--player")) {
				if (option.startsWith(prefix)) {
					matches.add(option);
				}
			}
			return matches;
		}
		if (args.length == 3 && "give".equalsIgnoreCase(args[0])) {
			String prefix = args[2].toLowerCase(Locale.ROOT);
			ArrayList<String> matches = new ArrayList<>();
			for (String option : Arrays.asList("easel", "canvas", "paintbrush", "artwork:", "unsaved:")) {
				if (option.startsWith(prefix)) {
					matches.add(option);
				}
			}
			return matches;
		}
		return Collections.emptyList();
	}

	/**
	 * Combines "" arguments.
	 * 
	 * @param args The original args.
	 * @return The combined args.
	 */
	public static String[] fixQuotedArgs(String[] args) {
		ArrayList<String> newArgs = new ArrayList<>();
		String combined = null;
		for (String arg : args) {
			// handle quoted single word
			if (arg.startsWith("\"") && arg.endsWith("\"")) {
				newArgs.add(arg.replace("\"", ""));
				continue;
			}

			// start combine
			if (combined == null && arg.contains("\"")) {
				combined = arg.replace("\"", "");
				continue;
			}
			// end combine
			if (combined != null && arg.contains("\"")) {
				combined += " " + arg.replace("\"", "");
				newArgs.add(combined);
				combined = null;
				continue;
			}

			// add to combined if its not null otherwise its a lone arg
			if (combined != null) {
				combined += " " + arg;
			} else {
				newArgs.add(arg);
			}
		}
		if (combined != null) {
			newArgs.add(combined);
		}
		return newArgs.toArray(new String[0]);
	}

}
