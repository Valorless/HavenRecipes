package valorless.havenrecipes;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.permissions.Permission;

import com.nexomc.nexo.api.NexoItems;

import valorless.havenrecipes.RecipeBook.BookEntry;
import valorless.havenrecipes.RecipeBook.EntryType;
import valorless.havenrecipes.hooks.CustomRecipesHook;
import valorless.havenrecipes.hooks.NexoHook;
import valorless.valorlessutils.ValorlessUtils.Log;
import valorless.valorlessutils.config.Config;
import valorless.valorlessutils.crafting.CraftRecipe;
import valorless.valorlessutils.crafting.CraftRecipe.RecipeType;
import valorless.valorlessutils.crafting.Ingredient;
import valorless.valorlessutils.json.JsonUtils;
import valorless.valorlessutils.nbt.NBT;

public class Crafting implements Listener {

	public static List<NamespacedKey> Recipes = new ArrayList<NamespacedKey>();
	public static List<CraftRecipe> CraftRecipes = new ArrayList<CraftRecipe>();
	
	@SuppressWarnings("deprecation")
	public static void PrepareRecipes() {
		if(Main.config.GetBool("enabled") == false) return;
		
		List<String> recipes = GetRecipes();
		RecipeBook.Clear();
		Log.Debug(Main.plugin, "Recipes: " + recipes.size());
		int recipeCount = 0;
		
		for(String name : recipes) {
			Config recipe = new Config(Main.plugin, String.format("recipes/%s.yml", name));
			if(!recipe.HasKey("recipe-book")) {
				recipe.Set("recipe-book", true);
				recipe.SaveConfig();
			}
			
			if(recipe.GetBool("enabled") == true) {
				RecipeType type;
				if(recipe.HasKey("recipe-type")) {
					if(recipe.GetString("recipe-type").equalsIgnoreCase("SHAPED")) {
						type = RecipeType.Shaped;
					}
					else if(recipe.GetString("recipe-type").equalsIgnoreCase("SHAPELESS")) {
						type = RecipeType.Shapeless;
					}
					else {
						Log.Warning(Main.plugin, "Could not add recipe '" + name + "', it does not have a valid recipe-type!");
						continue;
					}
				}else {
					type = RecipeType.Shaped;
				}
				NamespacedKey key = new NamespacedKey(Main.plugin, name);
				ItemStack result = PrepareResult(name, recipe);
				
				ShapedRecipe shapedRecipe = new ShapedRecipe(key, result);
				List<String> shape = recipe.GetStringList("shape");
				for(String s : shape) { s = s.replace("X", " "); }
				shapedRecipe.shape(shape.get(0), shape.get(1), shape.get(2));
					
				List<Ingredient> ingredients = PrepareIngredients(recipe);
				
				CraftRecipe r = new CraftRecipe(Main.plugin, name, type, ingredients, result, shape);
				
				if(recipe.HasKey("permission")) {
					Permission perm = new Permission(recipe.GetString("permission"));					
					r.SetPermission(perm);
				}

				Recipes.add(key);
				CraftRecipes.add(r);
				r.Add();
				//Log.Info(Main.plugin, String.format("Recipe '%s' added.", key.toString()));
				
				if(recipe.GetBool("recipe-book") == false) continue;
				
				// Recipe Book
				BookEntry book = new BookEntry();
				book.setId(name);
				book.setDisplay(recipe.GetString("displayname"));
				book.setStrippedDisplay(Lang.RemoveColorFormatting(recipe.GetString("displayname")));
				book.setResult(result);
				book.setShape(shape);
				book.setIngredients(ingredients);
				RecipeBook.Add(book);
				recipeCount++;
			}
		}
		
		if(CustomRecipesHook.isHooked()) {
			Log.Debug(Main.plugin, "Attempting to fetch CustomRecipes recipes.");
			for(Config recipe : CustomRecipesHook.GetRecipes()) {
				Log.Debug(Main.plugin, recipe.GetFile().getFile().getName());
				String name = recipe.GetFile().getFile().getName().replace(".yml", "");
				if(recipe.GetBool(name + ".Enabled") == true) {
				
					ItemStack result = PrepareCustomRecipeResult(name, recipe);
				
					List<String> shape = recipe.GetStringList(name + ".ItemCrafting");
					
					List<Ingredient> ingredients = PrepareCustomRecipeIngredients(name, recipe);
				
				
					// Recipe Book
					BookEntry book = new BookEntry();
					book.setId(name);
					book.setDisplay(recipe.GetString("displayname"));
					book.setStrippedDisplay(Lang.RemoveColorFormatting(recipe.GetString("displayname")));
					book.setResult(result);
					book.setShape(shape);
					book.setIngredients(ingredients);
					RecipeBook.Add(book);
					recipeCount++;
				}
			}
		}
		
		if(NexoHook.isHooked()) {
			for(String conf : GetNexoRecipes("shaped")) {
				Config config = new Config(NexoHook.getPlugin(), conf);
				for(ConfigurationSection recipe : NexoHook.GetRecipes(config)) {
					if(config.HasKey(recipe.getName())) {
						if(!config.HasKey(recipe.getName() + ".shape")) continue;
						String id = recipe.getName().replaceAll("[0-9]","");
						ItemStack result = NexoResult(recipe);
						String displayName = "";
						if(result.hasItemMeta()) {
							if(result.getItemMeta().hasDisplayName()) displayName = result.getItemMeta().getDisplayName();
							else if(result.getItemMeta().hasItemName()) displayName = result.getItemMeta().getItemName();
							else displayName = NameUtils.prettifyMaterialName(result.getType());
						}else displayName = NameUtils.prettifyMaterialName(result.getType());
											
						List<String> shape = recipe.getStringList("shape");
						//Log.Warning(Main.plugin, shape.toString());
						List<Ingredient> ingredients = new ArrayList<>();
						
						//ingredients.add(new Ingredient("A", Material.ANVIL));
						ConfigurationSection ingredientsSection = recipe.getConfigurationSection("ingredients");
				        for (String ingredientLetter : Objects.requireNonNull(ingredientsSection).getKeys(false)) {
				            ConfigurationSection itemSection = ingredientsSection.getConfigurationSection(ingredientLetter);
				            if (itemSection  == null) continue;
				            RecipeChoice recipeChoice = NexoRecipeChoice(itemSection);
				            if (recipeChoice == null) continue;
				            ingredients.add(new Ingredient(ingredientLetter.charAt(0) + "", recipeChoice.getItemStack()));
				        }
						
				        if(RecipeBook.GetRecipeNames().contains(id)) continue; // Skip
				        
						// Recipe Book
						BookEntry book = new BookEntry();
						book.setId(id);
						book.setDisplay(displayName);
						book.setStrippedDisplay(Lang.RemoveColorFormatting(displayName));
						book.setResult(result);
						book.setShape(shape);
						book.setIngredients(ingredients);
						RecipeBook.Add(book);
						recipeCount++;
						Log.Info(Main.plugin, String.format("Crafting Recipe 'nexo:%s' added.", id.toLowerCase()));
						//Log.Debug(Main.plugin, id);
						
					}
				}
			}
			for(String conf : GetNexoRecipes("shapeless")) {
				Config config = new Config(NexoHook.getPlugin(), conf);
				for(ConfigurationSection recipe : NexoHook.GetRecipes(config)) {
					if(config.HasKey(recipe.getName())) {
						if(!config.HasKey(recipe.getName() + ".shape")) continue;
						String id = recipe.getName().replaceAll("[0-9]","");
						ItemStack result = NexoResult(recipe);
						String displayName = "";
						if(result.hasItemMeta()) {
							if(result.getItemMeta().hasDisplayName()) displayName = result.getItemMeta().getDisplayName();
							else if(result.getItemMeta().hasItemName()) displayName = result.getItemMeta().getItemName();
							else displayName = NameUtils.prettifyMaterialName(result.getType());
						}else displayName = NameUtils.prettifyMaterialName(result.getType());
						
						List<String> shape = new ArrayList<>();
						
						if(!recipe.contains("shape")) continue; //skip
						
						
						try {
							shape = recipe.getStringList("shape");
							if(shape.size() == 0) continue; //skip
						}catch(Exception e) {
							Log.Error(Main.plugin, String.format("Failed to load recipe '%s', null or invalid shape!", id));
							continue;
						}
						//Log.Warning(Main.plugin, shape.toString());
						List<Ingredient> ingredients = new ArrayList<>();
						
						//ingredients.add(new Ingredient("A", Material.ANVIL));
						ConfigurationSection ingredientsSection = recipe.getConfigurationSection("ingredients");
				        for (String ingredientLetter : Objects.requireNonNull(ingredientsSection).getKeys(false)) {
				            ConfigurationSection itemSection = ingredientsSection.getConfigurationSection(ingredientLetter);
				            if (itemSection  == null) continue;
				            RecipeChoice recipeChoice = NexoRecipeChoice(itemSection);
				            if (recipeChoice == null) continue;
				            ingredients.add(new Ingredient(ingredientLetter.charAt(0) + "", recipeChoice.getItemStack()));
				        }
						
				        if(RecipeBook.GetRecipeNames().contains(id)) continue; // Skip
				        
						// Recipe Book
						BookEntry book = new BookEntry();
						book.setId(id);
						book.setDisplay(displayName);
						book.setStrippedDisplay(Lang.RemoveColorFormatting(displayName));
						book.setResult(result);
						book.setShape(shape);
						book.setIngredients(ingredients);
						RecipeBook.Add(book);
						recipeCount++;
						Log.Info(Main.plugin, String.format("Crafting Recipe 'nexo:%s' added.", id.toLowerCase()));
					}
				}
			}
			

			for(String conf : GetNexoRecipes("furnace")) {
				Config config = new Config(NexoHook.getPlugin(), conf);
				for(ConfigurationSection recipe : NexoHook.GetRecipes(config)) {
					if(config.HasKey(recipe.getName())) {
						String id = recipe.getName().replaceAll("[0-9]","");
						ItemStack result = NexoResult(recipe);
						String displayName = "";
						if(result.hasItemMeta()) {
							if(result.getItemMeta().hasDisplayName()) displayName = result.getItemMeta().getDisplayName();
							else if(result.getItemMeta().hasItemName()) displayName = result.getItemMeta().getItemName();
							else displayName = NameUtils.prettifyMaterialName(result.getType());
						}else displayName = NameUtils.prettifyMaterialName(result.getType());
						
						List<Ingredient> ingredients = new ArrayList<>();
						ingredients.add(new Ingredient("A", NexoInput(recipe)));
						
						List<String> shape = new ArrayList<>();
						shape.add("XXX");
						shape.add("XAX");
						shape.add("XXX");
						
				        if(RecipeBook.GetRecipeNames().contains(id)) continue; // Skip
				        
						// Recipe Book
						BookEntry book = new BookEntry();
						book.setId(id);
						book.setDisplay(displayName);
						book.setStrippedDisplay(Lang.RemoveColorFormatting(displayName));
						book.setResult(result);
						book.setIngredients(ingredients);
						book.setShape(shape);
						book.setType(EntryType.FURNACE);
						RecipeBook.Add(book);
						recipeCount++;
						Log.Info(Main.plugin, String.format("Furnace Recipe 'nexo:%s' added.", id.toLowerCase()));
						//Log.Debug(Main.plugin, id);
					}
				}
			}
			
			for(String conf : GetNexoRecipes("blasting")) {
				Config config = new Config(NexoHook.getPlugin(), conf);
				for(ConfigurationSection recipe : NexoHook.GetRecipes(config)) {
					if(config.HasKey(recipe.getName())) {
						String id = recipe.getName().replaceAll("[0-9]","");
						ItemStack result = NexoResult(recipe);
						String displayName = "";
						if(result.hasItemMeta()) {
							if(result.getItemMeta().hasDisplayName()) displayName = result.getItemMeta().getDisplayName();
							else if(result.getItemMeta().hasItemName()) displayName = result.getItemMeta().getItemName();
							else displayName = NameUtils.prettifyMaterialName(result.getType());
						}else displayName = NameUtils.prettifyMaterialName(result.getType());
						
						List<Ingredient> ingredients = new ArrayList<>();
						ingredients.add(new Ingredient("A", NexoInput(recipe)));
						
						List<String> shape = new ArrayList<>();
						shape.add("XXX");
						shape.add("XAX");
						shape.add("XXX");
						
				        if(RecipeBook.GetRecipeNames().contains(id)) continue; // Skip
				        
						// Recipe Book
						BookEntry book = new BookEntry();
						book.setId(id);
						book.setDisplay(displayName);
						book.setStrippedDisplay(Lang.RemoveColorFormatting(displayName));
						book.setResult(result);
						book.setIngredients(ingredients);
						book.setShape(shape);
						book.setType(EntryType.BLAST_FURNACE);
						RecipeBook.Add(book);
						recipeCount++;
						Log.Info(Main.plugin, String.format("Blasting Recipe 'nexo:%s' added.", id.toLowerCase()));
						//Log.Debug(Main.plugin, id);
					}
				}
			}
			
			for(String conf : GetNexoRecipes("stonecutting")) {
				Config config = new Config(NexoHook.getPlugin(), conf);
				for(ConfigurationSection recipe : NexoHook.GetRecipes(config)) {
					if(config.HasKey(recipe.getName())) {
						//String id = recipe.getName().replaceAll("[0-9]","");
						String id = recipe.getName();
						if(config.HasKey(id + ".skip") && config.GetBool(id + ".skip") == true) continue;
						ItemStack result = NexoResult(recipe);
						String displayName = "";
						if(result.hasItemMeta()) {
							if(result.getItemMeta().hasDisplayName()) displayName = result.getItemMeta().getDisplayName();
							else if(result.getItemMeta().hasItemName()) displayName = result.getItemMeta().getItemName();
							else displayName = NameUtils.prettifyMaterialName(result.getType());
						}else displayName = NameUtils.prettifyMaterialName(result.getType());
						
						List<Ingredient> ingredients = new ArrayList<>();
						try {
							ingredients.add(new Ingredient("A", NexoInput(recipe)));
						} catch(Exception e) {
							Log.Error(Main.plugin, String.format("Failed to load stonecutting recipe '%s', invalid input!", recipe.getName()));
							Log.Error(Main.plugin, conf);
							e.printStackTrace();
							continue;
						}
						
						List<String> shape = new ArrayList<>();
						shape.add("XXX");
						shape.add("XAX");
						shape.add("XXX");
						
				        if(RecipeBook.GetRecipeNames().contains(id)) continue; // Skip
				        
						// Recipe Book
						BookEntry book = new BookEntry();
						book.setId(id);
						book.setDisplay(displayName);
						book.setStrippedDisplay(Lang.RemoveColorFormatting(displayName));
						book.setResult(result);
						book.setIngredients(ingredients);
						book.setShape(shape);
						book.setType(EntryType.STONECUTTING);
						RecipeBook.Add(book);
						recipeCount++;
						Log.Info(Main.plugin, String.format("Stonecutting Recipe 'nexo:%s' added.", id.toLowerCase()));
						//Log.Debug(Main.plugin, id);
					}
				}
			}
		}
		Log.Info(Main.plugin, String.format("Loaded %s recipes into the Recipe Book.", recipeCount));
		
		RecipeBook.Sort();
	}
	
	public static List<String> GetRecipes(){
		try {
			List<String> recipes = Stream.of(new File(String.format("%s/recipes/", Main.plugin.getDataFolder())).listFiles())
					.filter(file -> !file.isDirectory() && file.getName().endsWith(".yml"))
					.map(File::getName)
					.collect(Collectors.toList());
			for(int i = 0; i < recipes.size(); i++) {
				recipes.set(i, recipes.get(i).replace(".yml", ""));
			}
			return recipes;
		} catch (Exception e) {
			return new ArrayList<String>();
		}
	}
	

	
	public static List<String> GetNexoRecipes(String folder){
		try {
			List<String> recipes = Stream.of(new File(String.format("%s/recipes/%s", NexoHook.getPlugin().getDataFolder(), folder)).listFiles())
					.filter(file -> !file.isDirectory() && file.getName().endsWith(".yml"))
					.map(File::getName)
					.collect(Collectors.toList());
			for(int i = 0; i < recipes.size(); i++) {
				recipes.set(i, String.format("recipes/%s/%s", folder, recipes.get(i)));
			}
			return recipes;
		} catch (Exception e) {
			return new ArrayList<String>();
		}
	}
	
	@SuppressWarnings("deprecation")
	static ItemStack PrepareResult(String name, Config recipe) {
		try {
			ItemStack item = new ItemStack(Material.AIR);
		
		if(recipe.HasKey("custom-item")) {
			String json = recipe.GetString("custom-item").replace("◊", "'");
			item = JsonUtils.fromJson(json);
			item.setAmount(recipe.GetInt("amount"));
			return item;
			// No need to continue, when dealing with already established items.
		}
		
		if(recipe.HasKey("material")) item.setType(recipe.GetMaterial("material"));
		
		if(recipe.HasKey("amount")) item.setAmount(recipe.GetInt("amount"));
		
		ItemMeta meta = item.getItemMeta();
		if(recipe.HasKey("displayname")) meta.setDisplayName(Lang.Parse(recipe.GetString("displayname")));
		
		if(recipe.HasKey("lore")) { 
			List<String> lore = new ArrayList<String>();
        	for (String l : recipe.GetStringList("lore")) {
        		lore.add(Lang.Parse(l));
        	}
        	meta.setLore(lore);
		}
        
		if(recipe.HasKey("enchants")) { 
			List<String> enchants = recipe.GetStringList("enchants");
        	for(String enchant : enchants) {
        		String[] e = enchant.split(":");
        		try {
        			meta.addEnchant(Enchantment.getByName(e[0]), Integer.parseInt(e[1]), true);
        		}catch(Exception ex) {
        			Log.Error(Main.plugin, String.format("Enchantment '%s' does not exist."
        				+ "\nPlease check https://hub.spigotmc.org/javadocs/bukkit/org/bukkit/enchantments/Enchantment.html for available enchantments.", e[0]));
        		}
        	}
		}
        

		if(recipe.HasKey("attributes")) { 
			List<String> attributes = recipe.GetStringList("attributes");
        	for(String attri : attributes) {
        		String[] a = attri.split(":");
        		try {
        		meta.addAttributeModifier(Attribute.valueOf(a[0]), GetModifier(Attribute.valueOf(a[0]), a[1], Double.valueOf(a[2])));
        		}catch(Exception ex) {
        			Log.Error(Main.plugin, String.format("Attribute '%s' does not exist."
        				+ "\nPlease check https://hub.spigotmc.org/javadocs/spigot/org/bukkit/attribute/Attribute.html for available attributes.", a[0]));
        		}
        	}
		}
        
		if(recipe.HasKey("custom-model-data")) meta.setCustomModelData(recipe.GetInt("custom-model-data"));
		
		item.setItemMeta(meta);
		
		//NBT
		if(recipe.GetConfigurationSection("nbt") != null) {
			Object[] tags = recipe.GetConfigurationSection("nbt").getKeys(false).toArray();
			for(Object tag : tags) {
				Log.Debug(Main.plugin, String.valueOf(tag));
				String type = recipe.GetString("nbt." + tag + ".type");
				String value = recipe.GetString("nbt." + tag + ".value");
				SetTag(item, String.valueOf(tag), type, value);
			}
		}
		//Log.Debug(Main.plugin, item.toString());
		return item;
		}catch(Exception e) {
			Log.Error(Main.plugin, String.format("Failed to load recipe '%s'.", name));
			e.printStackTrace();
		}
		return new ItemStack(Material.DIRT);
		
	}
	
	static List<Ingredient> PrepareIngredients(Config recipe) {
		List<Ingredient> ingredients = new ArrayList<Ingredient>();
		Object[] ings = recipe.GetConfigurationSection("ingredients").getKeys(false).toArray();
		for(Object ingredient : ings) {
			String letter = String.valueOf(ingredient);
			Material material = Material.getMaterial(recipe.GetString("ingredients." + ingredient + ".material"));	
			Ingredient i = new Ingredient(letter, material);
			if(recipe.HasKey("ingredients." + ingredient + ".amount")) {
				i.SetAmount(recipe.GetInt("ingredients." + ingredient + ".amount"));
			}
			ingredients.add(i);
		}
		return ingredients;
	}
	
	@SuppressWarnings("unused")
	public static void RemoveRecipes() {
		if(Recipes.size() != 0) {
    		for(NamespacedKey recipe : Recipes) {
    			//Bukkit.removeRecipe(recipe);
    		}
    		for(CraftRecipe recipe : CraftRecipes) {
    			recipe.Remove();
    		}
    		Recipes.clear();
    	}
	}
	
    public static AttributeModifier GetModifier(Attribute attribute, String slot, double amount) {
    	String type = attribute.toString().replace("_", ".").toLowerCase();
    	return new AttributeModifier(UUID.randomUUID(), type, amount, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlot.valueOf(slot));
    }
    
    public static void SetTag(ItemStack item, String name, String type, String value) {
    	if(type.equalsIgnoreCase("string")) {
    		try {
    			NBT.SetString(item, name, value);
    		}catch(Exception e) {
    			Log.Error(Main.plugin, String.format("String of NBT tag '%s' is invalid! (%s)", name, value));
    		}
    	}
    	else if(type.equalsIgnoreCase("boolean")) {
    		try {
    			NBT.SetBool(item, name, Boolean.valueOf(value));
			}catch(Exception e) {
				Log.Error(Main.plugin, String.format("Boolean of NBT tag '%s' is invalid! (%s)", name, value));
			}
    	}
    	else if(type.equalsIgnoreCase("integer")) {
    		try {
    			NBT.SetInt(item, name, Integer.parseInt(value));
			}catch(Exception e) {
				Log.Error(Main.plugin, String.format("Integer of NBT tag '%s' is invalid! (%s)", name, value));
			}
    	}
    	else if(type.equalsIgnoreCase("float")) {
    		try {
    			NBT.SetFloat(item, name, Float.parseFloat(value));
			}catch(Exception e) {
				Log.Error(Main.plugin, String.format("Float of NBT tag '%s' is invalid! (%s)", name, value));
			}
    	}
    	else if(type.equalsIgnoreCase("double")) {
    		try {
    			NBT.SetDouble(item, name, Double.valueOf(value));
			}catch(Exception e) {
				Log.Error(Main.plugin, String.format("Double of NBT tag '%s' is invalid! (%s)", name, value));
			}
    	}
    	else if(type.equalsIgnoreCase("uuid")) {
    		try {
    			NBT.SetUUID(item, name, UUID.fromString(value));
    		}catch(Exception e) {
    			Log.Error(Main.plugin, String.format("UUID of NBT tag '%s' is invalid! (%s)", name, value));
    		}
    	}
    	else {
    		Log.Error(Main.plugin, String.format("Could not set NBT tag '%s' (type: %s). Is the type correct?", name, type));
    	}
    }
	
	@EventHandler
	public void onCraftItem (CraftItemEvent event) {
		Log.Debug(Main.plugin, event.getInventory().getType().toString());
		Log.Debug(Main.plugin, event.getRecipe().toString());
	}
	
	@SuppressWarnings("deprecation")
	static ItemStack PrepareCustomRecipeResult(String name, Config recipe) {
		try {
			ItemStack item = new ItemStack(Material.AIR);
		
		if(recipe.HasKey(name + ".Item")) item.setType(Material.valueOf(recipe.GetString(name + ".Item").toUpperCase()));
		
		if(recipe.HasKey(name + ".Amount")) item.setAmount(recipe.GetInt(name + ".Amount"));
		
		ItemMeta meta = item.getItemMeta();
		if(recipe.HasKey(name + ".Name")) meta.setDisplayName(Lang.Parse(recipe.GetString(name + ".Name")));
		
		if(recipe.HasKey(name + ".Lore")) { 
			List<String> lore = new ArrayList<String>();
        	for (String l : recipe.GetStringList(name + ".Lore")) {
        		lore.add(Lang.Parse(l));
        	}
        	meta.setLore(lore);
		}
        
		if(recipe.HasKey(name + ".Enchantments")) { 
			List<String> enchants = recipe.GetStringList(name + ".Enchantments");
        	for(String enchant : enchants) {
        		String[] e = enchant.split(":");
        		try {
        			meta.addEnchant(Enchantment.getByName(e[0]), Integer.parseInt(e[1]), true);
        		}catch(Exception ex) {
        			Log.Error(Main.plugin, String.format("Enchantment '%s' does not exist."
        				+ "\nPlease check https://hub.spigotmc.org/javadocs/bukkit/org/bukkit/enchantments/Enchantment.html for available enchantments.", e[0]));
        		}
        	}
		}
        

		if(recipe.HasKey(name + ".Attribute")) { 
			List<String> attributes = recipe.GetStringList(name + ".Attribute");
        	for(String attri : attributes) {
        		String[] a = attri.split(":");
        		try {
        		meta.addAttributeModifier(Attribute.valueOf(a[0]), GetModifier(Attribute.valueOf(a[0]), a[2], Double.valueOf(a[1])));
        		}catch(Exception ex) {
        			Log.Error(Main.plugin, String.format("Attribute '%s' does not exist."
        				+ "\nPlease check https://hub.spigotmc.org/javadocs/spigot/org/bukkit/attribute/Attribute.html for available attributes.", a[0]));
        		}
        	}
		}
        
		if(recipe.HasKey(name + ".Custom-Model-Data")) {
			int cmd = Integer.valueOf(recipe.GetString(name + ".Custom-Model-Data"));
			meta.setCustomModelData(cmd);
		}
		
		item.setItemMeta(meta);
		
		//Log.Debug(Main.plugin, item.toString());
		return item;
		}catch(Exception e) {
			Log.Error(Main.plugin, String.format("Failed to load recipe '%s'.", name));
			e.printStackTrace();
		}
		return new ItemStack(Material.DIRT);
		
	}
	
	static List<Ingredient> PrepareCustomRecipeIngredients(String name, Config recipe) {
		List<Ingredient> ingredients = new ArrayList<Ingredient>();
		Object[] ings = recipe.GetConfigurationSection(name + ".Ingredients").getKeys(false).toArray();
		for(Object ingredient : ings) {
			String letter = String.valueOf(ingredient);
			Material material = Material.getMaterial(recipe.GetString(name + ".Ingredients." + ingredient + ".Material"));	
			Ingredient i = new Ingredient(letter, material);
			if(recipe.HasKey(name + ".Ingredients." + ingredient + ".Amount")) {
				i.SetAmount(recipe.GetInt(name + ".Ingredients." + ingredient + ".Amount"));
			}
			if(recipe.HasKey(name + ".Ingredients." + ingredient + ".Identifier")) {
				String id = recipe.GetString(name + ".Ingredients." + ingredient + ".Identifier");
				
				if(Main.config.HasKey("custom-identifier." + id)) {
					String value = Main.config.GetString("custom-identifier." + id);
					i.item = PrepareCustomRecipeResult(value, new Config(CustomRecipesHook.getPlugin(), "/recipes/" + value + ".yml"));
				}
				
				//Log.Debug(Main.plugin, Main.config.GetConfigurationSection("custom-identifier").toString());
				
				/*
				if(id.equalsIgnoreCase("AMETHYST_GEM")) {
					i.item = PrepareCustomRecipeResult("AmethystGem", new Config(CustomRecipesHook.getPlugin(), "/recipes/" + "AmethystGem.yml"));
				}
				else if(id.equalsIgnoreCase("EMERALD_DIAMOND")) {
					i.item = PrepareCustomRecipeResult("EmeraldDiamond", new Config(CustomRecipesHook.getPlugin(), "/recipes/" + "EmeraldDiamond.yml"));
				}
				else if(id.equalsIgnoreCase("ENDENITE_CRYSTAL")) {
					i.item = PrepareCustomRecipeResult("EndeniteCrystal", new Config(CustomRecipesHook.getPlugin(), "/recipes/" + "EndeniteCrystal.yml"));
				}
				else if(id.equalsIgnoreCase("EBONITE_CHUNK")) {
					i.item = PrepareCustomRecipeResult("EboniteChunk", new Config(CustomRecipesHook.getPlugin(), "/recipes/" + "EboniteChunk.yml"));
				}*/
			}
			ingredients.add(i);
		}
		return ingredients;
	}
	
	protected static ItemStack NexoResult(ConfigurationSection section) {
        ConfigurationSection resultSection = section.getConfigurationSection("result");
        if (resultSection == null) return null;
        ItemStack result;
        int amount = resultSection.getInt("amount", 1);

        if (resultSection.get("nexo_item") != null)
            result = NexoItems.itemFromId(resultSection.getString("nexo_item")).build();
        else if (resultSection.get("minecraft_type") != null) {
            Material material = Material.getMaterial(resultSection.getString("minecraft_type", "AIR").toUpperCase());
            if (material == null || material.isAir()) {
            	Log.Error(Main.plugin, "Input material is null or air! " + resultSection.getString("minecraft_type"));
            	return null;
            }
            result = new ItemStack(material);
        }
        else if (resultSection.contains("tag")) {
            Material material = Material.PAPER;
            if (material == null || material.isAir()) return null;
            result = new ItemStack(material);
            ItemMeta meta = result.getItemMeta();
            meta.setDisplayName(resultSection.getString("tag", "§cError: No Tag"));
            result.setItemMeta(meta);
        } else result = resultSection.getItemStack("minecraft_item");

        if (result != null) result.setAmount(amount);
        if (result == null) {
        	ItemStack error = new ItemStack(Material.BARRIER);
			ItemMeta meta = error.getItemMeta();
			meta.setDisplayName("§cError: Invalid Input");
			error.setItemMeta(meta);
        	return error;
        }
        return result;
    }
	
	protected static ItemStack NexoInput(ConfigurationSection section) {
        ConfigurationSection resultSection = section.getConfigurationSection("input");
        if (resultSection == null) return null;
        ItemStack result;
        int amount = resultSection.getInt("amount", 1);

        if (resultSection.get("nexo_item") != null)
            result = NexoItems.itemFromId(resultSection.getString("nexo_item")).build();
        else if (resultSection.get("minecraft_type") != null) {
            Material material = Material.getMaterial(resultSection.getString("minecraft_type", "AIR").toUpperCase());
            if (material == null || material.isAir()) {
            	Log.Error(Main.plugin, "Input material is null or air! " + resultSection.getString("minecraft_type"));
            	return null;
            }
            result = new ItemStack(material);
        }
        else if (resultSection.contains("tag")) {
            Material material = Material.PAPER;
            if (material == null || material.isAir()) return null;
            result = new ItemStack(material);
            ItemMeta meta = result.getItemMeta();
            meta.setDisplayName(resultSection.getString("tag", "§cError: No Tag"));
            result.setItemMeta(meta);
        } else result = resultSection.getItemStack("minecraft_item");

        if (result != null) result.setAmount(amount);
        if (result == null) {
        	ItemStack error = new ItemStack(Material.BARRIER);
			ItemMeta meta = error.getItemMeta();
			meta.setDisplayName("§cError: Invalid Input");
			error.setItemMeta(meta);
        	return error;
        }
        return result;
    }
	
	protected static RecipeChoice NexoRecipeChoice(ConfigurationSection ingredientSection) {

        if (ingredientSection.contains("nexo_item"))
            return new RecipeChoice.ExactChoice(NexoItems.itemFromId(ingredientSection.getString("nexo_item")).build());

        if (ingredientSection.contains("minecraft_type")) {
            Material material = Material.getMaterial(ingredientSection.getString("minecraft_type", "AIR"));
            if (material == null || material.isAir()) return null;
            return new RecipeChoice.MaterialChoice(material);
        }

        ItemStack itemStack = ingredientSection.getItemStack("minecraft_item");
        if (itemStack == null) return null;
        return new RecipeChoice.ExactChoice(itemStack);

    }

}