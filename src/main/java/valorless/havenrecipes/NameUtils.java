package valorless.havenrecipes;

import org.bukkit.Material;

public class NameUtils {
    // Convert names like "NETHERITE_INGOT" to "Netherite Ingot"
    public static String prettifyMaterialName(String name) {
        if (name == null || name.isEmpty()) return "";
        String[] parts = name.toLowerCase().split("_");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            String p = parts[i];
            if (p.isEmpty()) continue;
            sb.append(Character.toUpperCase(p.charAt(0)));
            if (p.length() > 1) sb.append(p.substring(1));
            if (i < parts.length - 1) sb.append(' ');
        }
        return sb.toString();
    }

    public static String prettifyMaterialName(Material material) {
        return material == null ? "null" : prettifyMaterialName(material.name());
    }
}
