package valorless.havenrecipes.hooks;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

import valorless.havenrecipes.Main;
import valorless.valorlessutils.ValorlessUtils.Log;
import valorless.valorlessutils.config.Config;

public class CustomRecipesHook {
	
	public static void Hook() {
		JavaPlugin plugin = Main.plugin;
		
		Log.Debug(plugin, "Attempting to hook CustomRecipes.");
		if (Bukkit.getPluginManager().getPlugin("CustomRecipes") != null) {
    		Log.Info(plugin, "CustomRecipes integrated!");
		}else {
			Log.Debug(plugin, "CustomRecipes not detected.");
		}
	}
	
	public static boolean isHooked() {
		if (Bukkit.getPluginManager().getPlugin("CustomRecipes") != null) {
    		return true;
		}else {
			return false;
		}
	}
	
	public static JavaPlugin getPlugin() {
		return (JavaPlugin) Bukkit.getPluginManager().getPlugin("CustomRecipes");
	}
	
	public static List<Config> GetRecipes(){
		Log.Debug(Main.plugin, String.format("%s/recipes/", getPlugin().getDataFolder()));
		try {
			List<Config> r = new ArrayList<Config>();
			List<String> recipes = Stream.of(new File(String.format("%s/recipes/", getPlugin().getDataFolder())).listFiles())
					.filter(file -> !file.isDirectory())
					.map(File::getName)
					.collect(Collectors.toList());
			//Log.Debug(Main.plugin, recipes.toString());
			for(int i = 0; i < recipes.size(); i++) {
				//recipes.set(i, recipes.get(i).replace(".yml", ""));
				r.add(new Config(getPlugin(), "/recipes/" + recipes.get(i)));
			}
			//Log.Debug(Main.plugin, r.toString());
			return r;
		} catch (Exception e) {
			e.printStackTrace();
			return new ArrayList<Config>();
		}
	}

}
