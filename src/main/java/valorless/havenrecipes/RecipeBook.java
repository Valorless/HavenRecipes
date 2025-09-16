package valorless.havenrecipes;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.CrafterInventory;
import org.bukkit.inventory.CraftingInventory;
import org.bukkit.inventory.FurnaceInventory;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;


import valorless.valorlessutils.ValorlessUtils.Log;
import valorless.valorlessutils.crafting.Ingredient;
import valorless.valorlessutils.json.JsonUtils;
import valorless.valorlessutils.nbt.NBT;
import valorless.valorlessutils.translate.Translator;
import valorless.valorlessutils.utils.Utils;



public class RecipeBook {
	public enum GUIAction { none, Return, OpenRecipe, Close, NextPage, PrevPage }
	public enum EntryType { CRAFTING, FURNACE, BLAST_FURNACE }
	
	public static class BookEntry {
		
		private String id;
		private String display;
		private String strippedDisplay;
		private ItemStack result;
		private EntryType type = EntryType.CRAFTING;
		private List<String> shape = new ArrayList<String>();
		private List<Ingredient> ingredients = new ArrayList<Ingredient>();
		
		public BookEntry() {}

		public String getDisplay() {
			return display;
		}

		public void setDisplay(String display) {
			this.display = display;
		}

		public String getStrippedDisplay() {
			return strippedDisplay;
		}

		public void setStrippedDisplay(String strippedDisplay) {
			this.strippedDisplay = strippedDisplay;
		}

		public ItemStack getResult() {
			return result;
		}

		public void setResult(ItemStack display) {
			this.result = display;
		}

		public List<String> getShape() {
			return shape;
		}

		public void setShape(List<String> shape) {
			this.shape = shape;
		}

		public List<Ingredient> getIngredients() {
			return ingredients;
		}

		public void setIngredients(List<Ingredient> ingredients) {
			this.ingredients = ingredients;
		}

		public String getId() {
			return id;
		}

		public void setId(String id) {
			this.id = id;
		}

		public EntryType getType() {
			return type;
		}

		public void setType(EntryType type) {
			this.type = type;
		}
		
	}
	
	private static List<BookEntry> entries = new ArrayList<BookEntry>();
	
	public static void Clear() {
		entries.clear();
	}
	
	public static void Sort() {
	    if (!entries.isEmpty()) {
	        entries.sort((o1, o2) -> {
	            String name1 = safeName(o1);
	            String name2 = safeName(o2);
	            return name1.compareTo(name2);
	        });
	    }
	}

	private static String safeName(BookEntry o) {
	    // Replace YourEntryType with the actual type of entries' elements
	    String display = o.getStrippedDisplay();
	    if (display == null || display.isEmpty()) {
	        return o.getResult().getType().toString().toUpperCase(Locale.ROOT);
	    } else {
	        return display.toUpperCase(Locale.ROOT);
	    }
	}
	
	public static void Add(BookEntry entry) {
		entries.add(entry);
	}
	
	public static boolean Contains(String id) {
		for(BookEntry entry : entries) {
			if(entry.getId().equalsIgnoreCase(id)) return true;
		}
		return false;
	}
	
	public static BookEntry Get(String id) {
		for(BookEntry entry : entries) {
			if(entry.getId().equalsIgnoreCase(id)) return entry;
		}
		return null;
	}
	
	public static List<String> GetRecipeNames(){
		List<String> list = new ArrayList<String>();
		for(BookEntry entry : entries) {
			list.add(entry.getId());
		}
		return list;
	}
	
	public static class GUI implements Listener {
		private JavaPlugin plugin;
		private Inventory inv;
		public Player viewer;
		public BookEntry target;
		public int page = 1;
		
		public GUI(Player viewer) {
			Bukkit.getServer().getPluginManager().registerEvents(this, Main.plugin);
			this.plugin = Main.plugin;
			this.viewer = viewer;
			
			try {
				PrepareContent(1);
			} catch (Exception e) {
				e.printStackTrace();
			}
		}
		
		public Inventory getInventory(int page) {
			PrepareContent(page);
			return inv;
		}
		
		void PrepareContent(int page) {
			List<ItemStack> content = new ArrayList<ItemStack>();
			
			for(BookEntry entry : entries) {
				boolean dupe = false;
				ItemStack item = entry.result.clone();
				
				for(ItemStack i : content) {
					//Log.Debug(plugin, item.getType().toString());
					//Log.Debug(plugin, i.getType().toString());
					//if(item.getType().equals(i.getType())) continue;
					if(item.getType().toString().equalsIgnoreCase(i.getType().toString())) 
					{
						List<String> materials = Main.config.GetStringList("duplicate-materials");
						List<String> contains = Main.config.GetStringList("duplicate-contains");
						
						for(String m : materials) {
							if(item.getType() == Material.valueOf(m)) dupe = true;
						}
						
						for(String c : contains) {
							if(item.getType().toString().contains(c)) dupe = true;
						}
						
						/*if(item.getType() == Material.NAME_TAG ||
								item.getType() == Material.PETRIFIED_OAK_SLAB ||
										item.getType() == Material.STRING ||
												item.getType() == Material.IRON_NUGGET ||
														item.getType() == Material.DIAMOND ||
																item.getType() == Material.LEATHER ||
																		item.getType() == Material.NETHERITE_SCRAP ||
																				item.getType().toString().contains("_INGOT") ||
																				item.getType().toString().contains("_HELMET") ||
								item.getType().toString().contains("_BOOTS")) dupe = true;*/
					}
				}
				
				if (dupe) continue;
				
				NBT.SetString(item, "recipe-id", entry.getId());
				NBT.SetString(item, "recipe-display", entry.getDisplay());
				NBT.SetString(item, "recipe-stripped-display", entry.getStrippedDisplay());
				NBT.SetString(item, "recipe-result", JsonUtils.toJson(entry.getResult()));
				NBT.SetString(item, "recipe-shape", JsonUtils.toJson(entry.getShape()));
				NBT.SetString(item, "recipe-ingredients", JsonUtils.toJson(entry.getIngredients()));
				content.add(item);
			}
			
			//inv = Bukkit.createInventory(viewer, 27, "gui-main");
			inv = GUIUtils.CreatePage(viewer, "Recipe Book (A-Z)", page, content, Utils.Clamp(Main.config.GetInt("rows"), 1, 5) + 1);
			
			/*
			for(int i = 0; i < content.size(); i++) {
    			inv.setItem(i, content.get(i));
    		}
			viewer.openInventory(inv);
			*/
		}
		
		void UpdateGUI() {
			
		}
		
		@EventHandler
		public void onInventoryClose(InventoryCloseEvent e) {
			if (!e.getInventory().equals(inv)) return;
			if(e.getInventory().getType() != InventoryType.CHEST) {
	    		Bukkit.getScheduler().scheduleSyncDelayedTask(plugin, new Runnable() {
	        		public void run() {
	        			PrepareContent(page);
	    				viewer.openInventory(inv);
	        		}
	    		}, 1);
			}
		}
		
		@EventHandler
		public void onInventoryClick(InventoryClickEvent e) {
			
			if (!e.getInventory().equals(inv)) return;
			e.setCancelled(true);
			
			if(e.getAction() == InventoryAction.COLLECT_TO_CURSOR) {
				Log.Warning(plugin, "COLLECT_TO_CURSOR - " + e.getWhoClicked().getName());
			}
	        
	        if(e.getRawSlot() >= inv.getSize()) return;
			//Log.Debug(Main.plugin, "dub dub3");

	        ItemStack clickedItem = e.getCurrentItem();        
	        if(clickedItem == null) return;
			//Log.Debug(Main.plugin, "dub dub4");
			GUIAction action = null;
	    	try {
	    		action = GUIAction.valueOf(NBT.GetString(clickedItem, "action"));
	    	} catch(Exception E) {
	    	}
	    	
	    	if(action != null) {
				//Log.Debug(Main.plugin, "dub dub :D");
				if(action.equals(GUIAction.Return)){
					PrepareContent(page);
					viewer.openInventory(inv);
		        	e.setCancelled(true);
		        	return;
				}
				
				if(action.equals(GUIAction.PrevPage)){
					page--;
					PrepareContent(page);
					viewer.openInventory(inv);
		        	e.setCancelled(true);
		        	return;
				}
				
				if(action.equals(GUIAction.NextPage)){
					page++;
					PrepareContent(page);
					viewer.openInventory(inv);
		        	e.setCancelled(true);
		        	return;
				}
				
				if(action.equals(GUIAction.none)){
					e.setCancelled(true);
					return;
				}
	    	}else {
				e.setCancelled(true);
    			Log.Debug(plugin, clickedItem.hasItemMeta() + "");
	    		if(!clickedItem.hasItemMeta()) return;
	    		if(NBT.Has(clickedItem, "recipe-id")){
	    			Log.Debug(plugin, NBT.GetString(clickedItem, "recipe-id"));
	    			BookEntry recipe = GetRecipe(NBT.GetString(clickedItem, "recipe-id"));
	    			if(recipe == null) return;
	    			List<ItemStack> ingredients = Ingredients(recipe);
	    			
	    			String displayName;
	    			if(NBT.Has(clickedItem, "recipe-display")) {
	    				displayName = Lang.Parse(NBT.GetString(clickedItem, "recipe-display"));
	    			}
	    			else if(clickedItem.getItemMeta().hasDisplayName()) {
	    				displayName = clickedItem.getItemMeta().getDisplayName();
	    			}
	    			else {
	    				displayName = Main.translate.Translate(clickedItem.getTranslationKey());
	    			}
	    			
	    			switch (recipe.type) {
	    			case CRAFTING:
	    				Inventory crafting = Bukkit.createInventory(viewer, InventoryType.WORKBENCH, displayName);

	    				crafting.setItem(0, recipe.result);

	    				for (int i = 1; i < ingredients.size()+1; i++) {
	    				    crafting.setItem(i, ingredients.get(i - 1));
	    				}

	    				inv = crafting;
	    				viewer.openInventory(crafting);
	    				break;

	    			case FURNACE:
	    				Inventory furnace = Bukkit.createInventory(viewer, InventoryType.FURNACE, displayName);
	    				
	    				for(ItemStack ing : ingredients) {
	    					//Log.Info(plugin, ing.toString());
	    					if(ing.getType() != Material.AIR) furnace.setItem(0, ing);
	    				}
	    				
	    				//furnace.setItem(0, ingredients.get(0)); // Smelting slot
	    				furnace.setItem(1, new ItemStack(Material.FURNACE)); // Fuel slot
	    				furnace.setItem(2, recipe.result); // Result slot

	    				inv = furnace;
	    				viewer.openInventory(furnace);
	    				break;

	    			case BLAST_FURNACE:
	    				Inventory blasting = Bukkit.createInventory(viewer, InventoryType.BLAST_FURNACE, displayName);
	    				
	    				for(ItemStack ing : ingredients) {
	    					if(ing.getType() != Material.AIR) blasting.setItem(0, ing);
	    				}
	    				
	    				//blasting.setItem(0, ingredients.get(0)); // Smelting slot
	    				blasting.setItem(1, new ItemStack(Material.BLAST_FURNACE)); // Fuel slot
	    				blasting.setItem(2, recipe.result); // Result slot

	    				inv = blasting;
	    				viewer.openInventory(blasting);
	    				break;
	    			}
	    		}
				//Log.Debug(Main.plugin, "dub dub :(");
	    	}
		}
		
	}
	
	static ItemStack RecipeTexture(int customModelData) {
		ItemStack tex = new ItemStack(Material.BARRIER);
		ItemMeta meta = tex.getItemMeta();
		meta.setCustomModelData(customModelData);
		meta.setDisplayName("§r");
		tex.setItemMeta(meta);
		return tex;
	}
	
	static List<ItemStack> Ingredients(BookEntry recipe){
		List<ItemStack> ingredients = new ArrayList<ItemStack>();
		String s = "";
		for(String shap : recipe.getShape()) { s = s + shap;}
		while(s.length() < 9) {
			s = s + "X";
		}
		s = s.replace("_", "X");
		//Log.Warning(Main.plugin, s);
		char[] shape = s.toCharArray();
		for(char c : shape) {
			//String ch = String.valueOf(c);
			if(c == "X".charAt(0)) {
				ingredients.add(new ItemStack(Material.AIR));
				continue;
			}
			for(Ingredient ing : recipe.getIngredients()) {
				if(ing.letter == c) {
					if(ing.item != null) {
						ItemStack itm = ing.item.clone();
						if(ing.amount != 0) itm.setAmount(ing.amount); 
					
						ingredients.add(itm);
					}else {
						ItemStack itm = new ItemStack(ing.material);
						if(ing.amount != 0) itm.setAmount(ing.amount); 
						
						ingredients.add(itm);
					}
				}
			}
		}
		return ingredients;
	}
	
	static BookEntry GetRecipe(String id) {
		for(BookEntry recipe : entries) {
			if(recipe.getId().equalsIgnoreCase(id)) {
				return recipe;
			}
		}
		return null;
	}
	
	static ItemStack CreateButton(GUIAction action) {
		ItemStack button = new ItemStack(Material.BARRIER);
		ItemMeta meta = button.getItemMeta();
		meta.setCustomModelData(80000);
		if(action.equals(RecipeBook.GUIAction.Return)) {
        	meta.setDisplayName(Lang.Get("return"));
        }
		button.setItemMeta(meta);
        
        // Store GUI action in NBT
        NBT.SetString(button, "action", action.toString());
        
        return button;
    }

}

