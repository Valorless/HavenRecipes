package valorless.havenrecipes;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.profile.PlayerProfile;
import org.bukkit.profile.PlayerTextures;
import org.jetbrains.annotations.NotNull;
import org.json.JSONObject;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;

import valorless.valorlessutils.Server;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.URL;
import java.util.Base64;
import java.util.UUID;

public class HeadCreator {

    private HeadCreator() {}

    /**
     * Creates a player skull item.
     *
     * @return The player skull item.
     */
    public static ItemStack createSkull() {
        return new ItemStack(Material.PLAYER_HEAD);
    }

    /**
     * Creates a player skull item with a custom texture from a base64 string.
     *
     * @param base64 The base64 string containing the texture.
     * @return The custom player head item.
     */
    public static ItemStack itemFromBase64(String base64) {
        ItemStack skull = createSkull();
        /*SkullMeta skullMeta = (SkullMeta) skull.getItemMeta();

        if (skullMeta == null) {
        	//Log.Error(Main.plugin, "null");
            return null;
        }
    	//Log.Error(Main.plugin, "skull");

        skull.setItemMeta(skullMeta);

        // Use NBTAPI to set the profile data
        NBTItem nbtItem = new NBTItem(skull);
        NBTCompound skullOwner = nbtItem.addCompound("SkullOwner");

        skullOwner.setString("Id", UUID.randomUUID().toString());
        NBTCompound properties = skullOwner.addCompound("Properties");
        properties.getCompoundList("textures").addCompound().setString("Value", base64);*/
        
        setTextureValue(skull, base64);
        
        //Log.Error(Main.plugin, skull.toString());
        //Log.Error(Main.plugin, nbtItem.getItem().toString());
        return skull;
    }
    
    public static ItemStack itemFromUuid(UUID id) {
    	ItemStack item = new ItemStack(Material.PLAYER_HEAD);
    	SkullMeta meta = (SkullMeta) item.getItemMeta();
		meta.setOwningPlayer(Bukkit.getOfflinePlayer(id));
		item.setItemMeta(meta);

		return item;
	}
    
    public static String extractUrlFromBase64(String base64Texture) {
        // Decode the Base64 string back into the original JSON string
        byte[] decodedBytes = Base64.getDecoder().decode(base64Texture);
        String json = new String(decodedBytes);

        // Parse the JSON string to extract the texture URL
        JSONObject jsonObj = new JSONObject(json);
        String textureUrl = jsonObj
                .getJSONObject("textures")
                .getJSONObject("SKIN")
                .getString("url");

        return textureUrl;
    }
    

    public static String convertUrlToBase64(String textureUrl) {
        // Construct the JSON structure with the texture URL
        String json = "{\"textures\":{\"SKIN\":{\"url\":\"" + textureUrl + "\"}}}";

        // Encode the JSON structure to Base64
        String base64 = Base64.getEncoder().encodeToString(json.getBytes());
        return base64;
    }
    
    public static void setTextureValue(@NotNull ItemStack item, @NotNull String value) {
        if (item.getType() != Material.PLAYER_HEAD) return;
        //if (!(item.getItemMeta() instanceof SkullMeta meta)) return;
        SkullMeta meta = (SkullMeta) item.getItemMeta();
        
        UUID uuid = UUID.nameUUIDFromBytes(value.getBytes());
        
        if(Server.VersionCompare(Main.version, Server.Version.v1_21_1) >= 0) {
        //if(Main.VersionCompare(Main.server, ServerVersion.v1_21_1) >= 0) {
        	try {
            	// Create a new GameProfile with a random UUID and apply the texture
            	PlayerProfile profile = Bukkit.getServer().createPlayerProfile(uuid, "bag");
            	PlayerTextures textures = profile.getTextures();
            	textures.setSkin(new URL(HeadCreator.extractUrlFromBase64(value)));
            	profile.setTextures(textures);

            	// Use the API method to set the profile (this method was introduced in recent Spigot versions)
            	meta.setOwnerProfile(profile);
            }catch(Exception E) {
            	E.printStackTrace();
            }
        }else {
        	try {
        		GameProfile profile = new GameProfile(uuid, "null");
        		profile.getProperties().put("textures", new Property("textures", value));

        		Method method = Reflex.getMethod(meta.getClass(), "setProfile", GameProfile.class);
        		if (method != null) {
        			Reflex.invokeMethod(method, meta, profile);
        		} else {
            		Reflex.setFieldValue(meta, "profile", profile);
        		}
        	}catch(Exception e) {}
        }

        item.setItemMeta(meta);
    }
    
    static class Reflex {
        public static Method getMethod(Class<?> clazz, String name, Class<?>... parameterTypes) {
            try {
                Method method = clazz.getDeclaredMethod(name, parameterTypes);
                method.setAccessible(true);
                return method;
            } catch (NoSuchMethodException e) {
                e.printStackTrace();
                return null;
            }
        }

        public static void invokeMethod(Method method, Object instance, Object... args) {
            try {
                method.invoke(instance, args);
            } catch (IllegalAccessException | InvocationTargetException e) {
                e.printStackTrace();
            }
        }

        public static void setFieldValue(Object instance, String fieldName, Object value) {
            try {
                Field field = instance.getClass().getDeclaredField(fieldName);
                field.setAccessible(true);
                field.set(instance, value);
            } catch (NoSuchFieldException | IllegalAccessException e) {
                e.printStackTrace();
            }
        }
    }
}