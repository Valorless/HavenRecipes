package valorless.havenrecipes.hooks;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.plugin.java.JavaPlugin;
import valorless.havenrecipes.Main;
import valorless.valorlessutils.ValorlessUtils.Log;
import valorless.valorlessutils.config.Config;

public class NexoHook {
   public static void Hook() {
      JavaPlugin plugin = Main.plugin;
      Log.Debug(plugin, "Attempting to hook Nexo.");
      if (Bukkit.getPluginManager().getPlugin("Nexo") != null) {
         Log.Info(plugin, "Nexo integrated!");
      } else {
         Log.Debug(plugin, "Nexo not detected.");
      }

   }

   public static boolean isHooked() {
      return Bukkit.getPluginManager().getPlugin("Nexo") != null;
   }

   public static JavaPlugin getPlugin() {
      return (JavaPlugin)Bukkit.getPluginManager().getPlugin("Nexo");
   }

   
   @SuppressWarnings("rawtypes")
   public static List<ConfigurationSection> GetRecipes(Config config) {
      List<ConfigurationSection> list = new ArrayList<ConfigurationSection>();
      Iterator keys = config.GetFile().getConfig().getKeys(false).iterator();

      Object o;
      while(keys.hasNext()) {
         o = keys.next();
         list.add(config.GetConfigurationSection(o.toString()));
      }

      keys = config.GetFile().getConfig().getKeys(false).iterator();

      while(keys.hasNext()) {
         o = keys.next();
         list.add(config.GetConfigurationSection(o.toString()));
      }

      return list;
   }
   
}