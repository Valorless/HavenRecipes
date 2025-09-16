package valorless.havenrecipes;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;

import valorless.havenrecipes.RecipeBook.BookEntry;

public class TabCompletion implements TabCompleter {

	@Override
	public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
		List<String> completions = new ArrayList<>();

		if (args.length == 1) {
			List<String> subCommands = new ArrayList<>();
			if (sender.hasPermission("havenrecipe.export")) {
				subCommands.add("export");
			}
			if (sender.hasPermission("havenrecipe.reload")) {
				subCommands.add("reload");
			}
			if(sender.hasPermission("havenrecipes.give")) {
				subCommands.add("give");
			}

			StringUtil.copyPartialMatches(args[0], subCommands, completions);
		}
		else if(args.length == 2) {
			String cmd = args[1];
			if (args[0].equalsIgnoreCase("give") && sender.hasPermission("havenbags.give")) {
				List<String> recipes = RecipeBook.GetRecipeNames();
				StringUtil.copyPartialMatches(cmd, recipes, completions);
			}
		}
		else if(args.length == 3) {
			String cmd = args[2];
			if (args[0].equalsIgnoreCase("give") && sender.hasPermission("havenbags.give")) {
				List<String> playerNames = getOnlinePlayerNames();
				StringUtil.copyPartialMatches(cmd, playerNames, completions);
			}
		}
		else if(args.length == 4) {
			String cmd = args[3];
			if (args[0].equalsIgnoreCase("give") && sender.hasPermission("havenbags.give")) {
				List<String> sizes = new ArrayList<String>();
				sizes.add("1");
				sizes.add("64");
				StringUtil.copyPartialMatches(cmd, sizes, completions);
			}
		}
		return completions;
	}

	private List<String> getOnlinePlayerNames() {
		List<String> playerNames = new ArrayList<>();
		for (Player player : Bukkit.getOnlinePlayers()) {
			playerNames.add(player.getName());
		}
		return playerNames;
	}
}