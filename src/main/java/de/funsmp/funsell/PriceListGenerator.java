package de.funsmp.funsell;

import org.bukkit.Material;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/** Build-time only generator. It writes explicit per-material numbers; runtime selling only reads prices.yml. */
public final class PriceListGenerator {
    private PriceListGenerator() {}
    public static void main(String[] args) throws IOException {
        Path output = Path.of(args[0]);
        SortedMap<String, String> prices = new TreeMap<>();
        Set<String> excluded = Set.of("AIR","CAVE_AIR","VOID_AIR","WATER","LAVA","BARRIER","BEDROCK",
            "COMMAND_BLOCK","CHAIN_COMMAND_BLOCK","REPEATING_COMMAND_BLOCK","STRUCTURE_BLOCK","STRUCTURE_VOID",
            "JIGSAW","LIGHT","END_PORTAL","NETHER_PORTAL","END_GATEWAY","FIRE","SOUL_FIRE",
            "MOVING_PISTON","PISTON_HEAD","FROSTED_ICE","BUBBLE_COLUMN","POWDER_SNOW",\n            "WHEAT","CARROTS","POTATOES","BEETROOTS","ATTACHED_MELON_STEM","ATTACHED_PUMPKIN_STEM",\n            "MELON_STEM","PUMPKIN_STEM","SWEET_BERRY_BUSH","COCOA","KELP_PLANT","CAVE_VINES",\n            "CAVE_VINES_PLANT","TWISTING_VINES_PLANT","WEEPING_VINES_PLANT","END_PORTAL_FRAME",\n            "SPAWNER","TRIAL_SPAWNER","VAULT","REINFORCED_DEEPSLATE","CANDLE_CAKE");
        for (Material m : Material.values()) {
            if (!isRegularItem(m.name(), excluded)) continue;
            long h = Integer.toUnsignedLong(m.name().hashCode());
            double base = base(m.name());
            // Stable per-item variation (1-37 cents) avoids shared category prices.
            double price = Math.max(0.01, base + ((h % 37) + 1) / 100.0);
            prices.put(m.name(), String.format(Locale.ROOT, "%.2f", price));
        }
        StringBuilder yml = new StringBuilder("# Generated from the target Paper Material registry at build time. Edit freely.\nprices:\n");
        prices.forEach((name, price) -> yml.append("  ").append(name).append(":\n    enabled: true\n    price: ").append(price).append('\n'));
        Files.createDirectories(output.getParent()); Files.writeString(output, yml);
        System.out.println("FunSell price generator: " + prices.size() + " individual item prices generated.");
    }
    private static boolean isRegularItem(String name, Set<String> excluded) {\n        if (excluded.contains(name) || name.startsWith("POTTED_")) return false;\n        return !(name.endsWith("_WALL_TORCH") || name.endsWith("_WALL_SIGN") ||\n            name.endsWith("_WALL_HANGING_SIGN") || name.endsWith("_WALL_BANNER") ||\n            name.endsWith("_WALL_HEAD") || name.endsWith("_WALL_SKULL") ||\n            name.endsWith("_WALL_CORAL_FAN") || name.endsWith("_CANDLE_CAKE"));\n    }\n    private static double base(String n) {
        if (n.contains("NETHERITE")) return 250;
        if (n.equals("DIAMOND") || n.contains("DIAMOND_")) return n.equals("DIAMOND") ? 85 : 12;
        if (n.equals("EMERALD")) return 55;
        if (n.contains("ANCIENT_DEBRIS")) return 65;
        if (n.contains("ELYTRA")) return 180;
        if (n.contains("SHULKER_SHELL")) return 24;
        if (n.contains("TOTEM")) return 120;
        if (n.contains("NETHER_STAR")) return 300;
        if (n.contains("DRAGON_EGG")) return 500;
        if (n.contains("IRON_INGOT")) return 7;
        if (n.contains("GOLD_INGOT")) return 9;
        if (n.contains("COPPER_INGOT")) return 1.8;
        if (n.contains("COAL")) return 1.1;
        if (n.contains("LAPIS")) return 2.2;
        if (n.contains("REDSTONE")) return 1.4;
        if (n.contains("QUARTZ")) return 2.5;
        if (n.contains("AMETHYST")) return 3.5;
        if (n.contains("LOG") || n.contains("WOOD") || n.contains("STEM") || n.contains("HYPHAE")) return 1.2;
        if (n.contains("LEAVES") || n.contains("SAPLING")) return 0.25;
        if (n.contains("DIRT") || n.contains("STONE") || n.contains("COBBLESTONE") || n.contains("GRAVEL") || n.contains("SAND")) return 0.12;
        if (n.contains("WHEAT") || n.contains("CARROT") || n.contains("POTATO") || n.contains("BEETROOT")) return 0.45;
        if (n.contains("SPAWN_EGG")) return 0.01;
        if (n.contains("BLAZE") || n.contains("GHAST") || n.contains("PHANTOM") || n.contains("WITHER")) return 8;
        if (n.contains("ENDER_PEARL") || n.contains("ENDER_EYE")) return 5;
        if (n.contains("FISH") || n.contains("SALMON") || n.contains("COD")) return 0.8;
        if (n.contains("BOW") || n.contains("CROSSBOW") || n.contains("TRIDENT")) return 8;
        if (n.contains("PICKAXE") || n.contains("SWORD") || n.contains("AXE") || n.contains("SHOVEL") || n.contains("HOE")) return 3;
        if (n.contains("CHESTPLATE") || n.contains("LEGGINGS") || n.contains("HELMET") || n.contains("BOOTS")) return 4;
        if (n.contains("BANNER") || n.contains("BED") || n.contains("CANDLE")) return 1.5;
        if (n.contains("CORAL") || n.contains("FLOWER") || n.contains("TULIP") || n.contains("ORCHID")) return 0.35;
        return 0.65;
    }
}
