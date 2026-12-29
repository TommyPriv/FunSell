package de.funsmp.funsell;

import org.bukkit.Material;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/** Build-time only generator. Runtime selling only reads the generated explicit prices.yml. */
public final class PriceListGenerator {
    private PriceListGenerator() {}

    public static void main(String[] args) throws IOException {
        if (args.length != 1) throw new IllegalArgumentException("Expected output path");
        Path output = Path.of(args[0]);
        SortedMap<String, String> prices = new TreeMap<>();
        Set<String> excluded = Set.of(
            "AIR", "CAVE_AIR", "VOID_AIR", "WATER", "LAVA", "BARRIER", "BEDROCK",
            "COMMAND_BLOCK", "CHAIN_COMMAND_BLOCK", "REPEATING_COMMAND_BLOCK", "STRUCTURE_BLOCK",
            "STRUCTURE_VOID", "JIGSAW", "LIGHT", "END_PORTAL", "NETHER_PORTAL", "END_GATEWAY",
            "FIRE", "SOUL_FIRE", "MOVING_PISTON", "PISTON_HEAD", "FROSTED_ICE", "BUBBLE_COLUMN",
            "POWDER_SNOW", "WHEAT", "CARROTS", "POTATOES", "BEETROOTS",
            "ATTACHED_MELON_STEM", "ATTACHED_PUMPKIN_STEM", "MELON_STEM", "PUMPKIN_STEM",
            "SWEET_BERRY_BUSH", "COCOA", "KELP_PLANT", "CAVE_VINES", "CAVE_VINES_PLANT",
            "TWISTING_VINES_PLANT", "WEEPING_VINES_PLANT", "END_PORTAL_FRAME", "SPAWNER",
            "TRIAL_SPAWNER", "VAULT", "REINFORCED_DEEPSLATE", "CANDLE_CAKE",\n            "BUDDING_AMETHYST", "CHORUS_PLANT", "DIRT_PATH", "FARMLAND", "FROGSPAWN",\n            "INFESTED_CHISELED_STONE_BRICKS", "INFESTED_COBBLESTONE", "INFESTED_CRACKED_STONE_BRICKS",\n            "INFESTED_DEEPSLATE", "INFESTED_MOSSY_STONE_BRICKS", "INFESTED_STONE", "INFESTED_STONE_BRICKS",\n            "PITCHER_CROP", "BIG_DRIPLEAF_STEM", "MUSHROOM_STEM", "TORCHFLOWER_CROP",\n            "SUSPICIOUS_GRAVEL", "SUSPICIOUS_SAND", "REDSTONE_WIRE", "TRIPWIRE", "WALL_TORCH"
        );

        for (Material material : Material.values()) {
            String name = material.name();
            if (!isRegularItem(name, excluded)) continue;
            long hash = Integer.toUnsignedLong(name.hashCode());
            double base = base(name);
            // Stable one-time cent variation gives every material an individual explicit value.
            double price = Math.max(0.01, base + ((hash % 37) + 1) / 100.0);
            if (!Double.isFinite(price) || price < 0 || prices.putIfAbsent(name, String.format(Locale.ROOT, "%.2f", price)) != null) {
                throw new IllegalStateException("Invalid or duplicate generated price: " + name);
            }
        }

        StringBuilder yml = new StringBuilder("# Generated from Paper's Material enum during the Maven build. Edit freely.\nprices:\n");
        prices.forEach((name, price) -> yml.append("  ").append(name)
            .append(":\n    enabled: true\n    price: ").append(price).append('\n'));
        Files.createDirectories(output.getParent());
        Files.writeString(output, yml);
        System.out.println("FunSell price generator: " + prices.size() + " individual item prices generated.");
    }

    private static boolean isRegularItem(String name, Set<String> excluded) {
        if (name.startsWith("LEGACY_") || excluded.contains(name) || name.startsWith("POTTED_")) return false;
        return !(name.endsWith("_WALL_TORCH") || name.endsWith("_WALL_SIGN")
            || name.endsWith("_WALL_HANGING_SIGN") || name.endsWith("_WALL_BANNER")
            || name.endsWith("_WALL_HEAD") || name.endsWith("_WALL_SKULL")
            || name.endsWith("_WALL_CORAL_FAN") || name.endsWith("_WALL_FAN") || name.endsWith("_CANDLE_CAKE"));
    }

    private static double base(String name) {
        if (name.contains("NETHERITE")) return 250;
        if (name.equals("DIAMOND")) return 85;
        if (name.contains("DIAMOND_")) return 12;
        if (name.equals("EMERALD")) return 55;
        if (name.contains("ANCIENT_DEBRIS")) return 65;
        if (name.contains("ELYTRA")) return 180;
        if (name.contains("SHULKER_SHELL")) return 24;
        if (name.contains("TOTEM")) return 120;
        if (name.contains("NETHER_STAR")) return 300;
        if (name.contains("DRAGON_EGG")) return 500;
        if (name.contains("IRON_INGOT")) return 7;
        if (name.contains("GOLD_INGOT")) return 9;
        if (name.contains("COPPER_INGOT")) return 1.8;
        if (name.contains("COAL")) return 1.1;
        if (name.contains("LAPIS")) return 2.2;
        if (name.contains("REDSTONE")) return 1.4;
        if (name.contains("QUARTZ")) return 2.5;
        if (name.contains("AMETHYST")) return 3.5;
        if (name.contains("LOG") || name.contains("WOOD") || name.contains("STEM") || name.contains("HYPHAE")) return 1.2;
        if (name.contains("LEAVES") || name.contains("SAPLING")) return 0.25;
        if (name.contains("DIRT") || name.contains("STONE") || name.contains("COBBLESTONE") || name.contains("GRAVEL") || name.contains("SAND")) return 0.12;
        if (name.contains("WHEAT") || name.contains("CARROT") || name.contains("POTATO") || name.contains("BEETROOT")) return 0.45;
        if (name.contains("SPAWN_EGG")) return 0.01;
        if (name.contains("BLAZE") || name.contains("GHAST") || name.contains("PHANTOM") || name.contains("WITHER")) return 8;
        if (name.contains("ENDER_PEARL") || name.contains("ENDER_EYE")) return 5;
        if (name.contains("FISH") || name.contains("SALMON") || name.contains("COD")) return 0.8;
        if (name.contains("BOW") || name.contains("CROSSBOW") || name.contains("TRIDENT")) return 8;
        if (name.contains("PICKAXE") || name.contains("SWORD") || name.contains("AXE") || name.contains("SHOVEL") || name.contains("HOE")) return 3;
        if (name.contains("CHESTPLATE") || name.contains("LEGGINGS") || name.contains("HELMET") || name.contains("BOOTS")) return 4;
        if (name.contains("BANNER") || name.contains("BED") || name.contains("CANDLE")) return 1.5;
        if (name.contains("CORAL") || name.contains("FLOWER") || name.contains("TULIP") || name.contains("ORCHID")) return 0.35;
        return 0.65;
    }
}
