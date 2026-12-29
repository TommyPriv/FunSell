package de.funsmp.funsell;

import net.milkbowl.vault.economy.Economy;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

public final class FunSell extends JavaPlugin implements Listener {
    private static final MiniMessage MM = MiniMessage.miniMessage();
    private Economy economy;
    private final Map<UUID, SellHolder> sessions = new HashMap<>();
    private final Set<Integer> sellSlots = new LinkedHashSet<>();
    private NamespacedKey controlKey;

    @Override public void onEnable() {
        saveDefaultConfig();
        saveResource("messages.yml", false);
        controlKey = new NamespacedKey(this, "control");
        reloadPrices();
        if (!setupEconomy()) getLogger().severe("Vault economy not found. Selling is disabled until Vault and FunEconomy are installed.");
        Bukkit.getPluginManager().registerEvents(this, this);
        Objects.requireNonNull(getCommand("sell")).setExecutor((sender, command, label, args) -> {
            if (!(sender instanceof Player player)) { sender.sendMessage("Players only."); return true; }
            if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
                if (!player.hasPermission("funsell.admin")) { send(player, "no-permission"); return true; }
                reloadConfig(); reloadPrices(); loadMessages(); send(player, "reload"); return true;
            }
            if (args.length != 0) return false;
            if (!player.hasPermission("funsell.use")) { send(player, "no-permission"); return true; }
            if (economy == null) { send(player, "no-economy"); return true; }
            if (player.getGameMode() == org.bukkit.GameMode.CREATIVE || player.getGameMode() == org.bukkit.GameMode.SPECTATOR) { send(player, "no-economy"); return true; }
            open(player); return true;
        });
    }

    private boolean setupEconomy() {
        if (getServer().getPluginManager().getPlugin("Vault") == null) return false;
        RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) return false;
        economy = rsp.getProvider(); return economy != null;
    }

    private void loadMessages() { reloadConfig(); }
    private void reloadPrices() {
        saveResource("prices.yml", false);
        // Prices are generated into the JAR by PriceListGenerator during the Maven build.
        prices.clear();
        var yaml = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(getDataFolder().toPath().resolve("prices.yml").toFile());
        var section = yaml.getConfigurationSection("prices");
        if (section == null) { getLogger().severe("prices.yml has no 'prices' section."); return; }
        int valid = 0;
        for (String key : section.getKeys(false)) {
            if (!section.getBoolean(key + ".enabled", true)) continue;
            double value = section.getDouble(key + ".price", -1);
            if (Material.matchMaterial(key) == null || !Double.isFinite(value) || value < 0) {
                getLogger().warning("Invalid price entry: " + key); continue;
            }
            prices.put(key, BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP)); valid++;
        }
        getLogger().info("Loaded " + valid + " explicit item prices.");
    }
    private final Map<String, BigDecimal> prices = new HashMap<>();

    private void open(Player player) {
        SellHolder holder = new SellHolder(player.getUniqueId());
        int size = getConfig().getInt("gui.size", 54);
        Inventory inv = Bukkit.createInventory(holder, size, MM.deserialize(getConfig().getString("gui.title", "<white>Fun<aqua>Sell")));
        holder.inventory = inv;
        sellSlots.clear();
        for (int slot : getConfig().getIntegerList("gui.sell-slots")) if (slot >= 0 && slot < size) sellSlots.add(slot);
        decorate(inv, getConfig().getInt("gui.confirm-slot", 48), Material.LIME_CONCRETE, "Bestätigen", "confirm");
        decorate(inv, getConfig().getInt("gui.cancel-slot", 50), Material.RED_CONCRETE, "Abbrechen", "cancel");
        decorate(inv, getConfig().getInt("gui.total-slot", 49), Material.GOLD_INGOT, "Gesamt: 0.00", "total");
        sessions.put(player.getUniqueId(), holder);
        player.openInventory(inv);
        send(player, "opened");
        updateTotal(holder);
    }

    private void decorate(Inventory inv, int slot, Material material, String name, String action) {
        if (slot < 0 || slot >= inv.getSize()) return;
        ItemStack item = new ItemStack(material); ItemMeta meta = item.getItemMeta();
        meta.displayName(MM.deserialize("<gold>" + name + "</gold>"));
        meta.getPersistentDataContainer().set(controlKey, PersistentDataType.STRING, action);
        item.setItemMeta(meta); inv.setItem(slot, item);
    }

    @EventHandler public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        SellHolder holder = sessions.get(player.getUniqueId());
        if (holder == null || event.getView().getTopInventory() != holder.inventory) return;
        if (player.getGameMode() == org.bukkit.GameMode.CREATIVE || player.getGameMode() == org.bukkit.GameMode.SPECTATOR) { event.setCancelled(true); return; }
        int raw = event.getRawSlot();
        if (raw < holder.inventory.getSize()) {
            event.setCancelled(true);
            if (raw == getConfig().getInt("gui.confirm-slot", 48)) confirm(player, holder);
            else if (raw == getConfig().getInt("gui.cancel-slot", 50)) player.closeInventory();
            else if (sellSlots.contains(raw) && !event.isShiftClick()
                && event.getClick() != ClickType.NUMBER_KEY && event.getClick() != ClickType.SWAP_OFFHAND
                && event.getClick() != ClickType.DOUBLE_CLICK && event.getClick() != ClickType.MIDDLE
                && event.getAction() != InventoryAction.COLLECT_TO_CURSOR
                && event.getAction() != InventoryAction.CLONE_STACK) {
                event.setCancelled(false);
                Bukkit.getScheduler().runTask(this, () -> updateTotal(holder));
            }
        } else {
            // Prevent shift-clicks and number-key transfers into/out of the transaction inventory.
            if (event.isShiftClick() || event.getClick() == ClickType.NUMBER_KEY || event.getClick() == ClickType.SWAP_OFFHAND) event.setCancelled(true);
        }
    }

    @EventHandler public void onDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        SellHolder holder = sessions.get(player.getUniqueId());
        if (holder == null || event.getView().getTopInventory() != holder.inventory) return;
        if (player.getGameMode() == org.bukkit.GameMode.CREATIVE || player.getGameMode() == org.bukkit.GameMode.SPECTATOR) { event.setCancelled(true); return; }
        for (int raw : event.getRawSlots()) if (raw < holder.inventory.getSize() && !sellSlots.contains(raw)) { event.setCancelled(true); return; }
        Bukkit.getScheduler().runTask(this, () -> updateTotal(holder));
    }

    @EventHandler public void onClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;
        SellHolder holder = sessions.get(player.getUniqueId());
        if (holder == null || event.getInventory() != holder.inventory || holder.processing) return;
        sessions.remove(player.getUniqueId());
        returnItems(player, holder);
        if (!holder.completed) send(player, "cancelled");
    }

    private void confirm(Player player, SellHolder holder) {
        if (holder.processing) return;
        holder.processing = true;
        BigDecimal total = BigDecimal.ZERO; int count = 0;
        for (int slot : sellSlots) {
            ItemStack item = holder.inventory.getItem(slot);
            if (item == null || item.getType().isAir()) continue;
            BigDecimal price = price(item);
            if (price == null) continue;
            total = total.add(price.multiply(BigDecimal.valueOf(item.getAmount()))); count += item.getAmount();
        }
        if (count == 0 || total.signum() <= 0) { holder.processing = false; send(player, "empty"); return; }
        // Vault exposes double amounts. Convert once, and only mutate the GUI after a successful response.
        var response = economy.depositPlayer(player, total.setScale(2, RoundingMode.HALF_UP).doubleValue());
        if (!response.transactionSuccess()) { holder.processing = false; send(player, "no-economy"); return; }
        for (int slot : sellSlots) {
            ItemStack stack = holder.inventory.getItem(slot);
            if (stack != null && price(stack) != null) holder.inventory.setItem(slot, null);
        }
        holder.completed = true;
        holder.processing = false;
        player.closeInventory();
        send(player, "sold", Map.of("amount", String.valueOf(count), "money", total.setScale(2, RoundingMode.HALF_UP).toPlainString()));
    }

    private BigDecimal price(ItemStack item) {
        if (item == null || item.getType().isAir()) return null;
        ItemMeta meta = item.getItemMeta();
        if (getConfig().getBoolean("security.reject-enchanted", true) && !item.getEnchantments().isEmpty()) return null;
        if (getConfig().getBoolean("security.reject-renamed", true) && meta != null && meta.hasDisplayName()) return null;
        if (getConfig().getBoolean("security.reject-damaged", true) && meta instanceof org.bukkit.inventory.meta.Damageable d && d.hasDamage()) return null;
        if (getConfig().getBoolean("security.reject-container-items", true) && meta instanceof org.bukkit.inventory.meta.BlockStateMeta b && b.getBlockState() instanceof org.bukkit.block.Container c && !c.getInventory().isEmpty()) return null;
        if (getConfig().getBoolean("security.reject-special-meta", true) && meta != null &&
            (meta.hasLore() || meta.hasCustomModelData() || meta.hasAttributeModifiers() || meta.isUnbreakable() || !meta.getPersistentDataContainer().isEmpty() ||
             meta instanceof org.bukkit.inventory.meta.BookMeta || meta instanceof org.bukkit.inventory.meta.PotionMeta ||
             meta instanceof org.bukkit.inventory.meta.SkullMeta || meta instanceof org.bukkit.inventory.meta.FireworkMeta)) return null;
        return prices.get(item.getType().name());
    }

    private void updateTotal(SellHolder holder) {
        if (holder.processing) return;
        BigDecimal total = BigDecimal.ZERO;
        for (int slot : sellSlots) {
            ItemStack item = holder.inventory.getItem(slot);
            BigDecimal p = price(item);
            if (p != null) total = total.add(p.multiply(BigDecimal.valueOf(item.getAmount())));
        }
        int slot = getConfig().getInt("gui.total-slot", 49);
        if (slot >= 0 && slot < holder.inventory.getSize()) decorate(holder.inventory, slot, Material.GOLD_INGOT, "Gesamt: " + total.setScale(2, RoundingMode.HALF_UP).toPlainString(), "total");
    }

    private void returnItems(Player player, SellHolder holder) {
        for (int slot : sellSlots) {
            ItemStack item = holder.inventory.getItem(slot);
            if (item == null || item.getType().isAir()) continue;
            holder.inventory.setItem(slot, null);
            Map<Integer, ItemStack> left = player.getInventory().addItem(item);
            left.values().forEach(stack -> player.getWorld().dropItemNaturally(player.getLocation(), stack));
        }
    }

    private void send(Player player, String key) { send(player, key, Map.of()); }
    private void send(Player player, String key, Map<String,String> replacements) {
        var messages = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(getDataFolder().toPath().resolve("messages.yml").toFile());
        String prefix = messages.getString("prefix", "<white>Fun</white><aqua>Sell</aqua> <dark_gray>»</dark_gray> ");
        String msg = messages.getString(key, key);
        for (var entry : replacements.entrySet()) msg = msg.replace("<" + entry.getKey() + ">", entry.getValue());
        player.sendMessage(MM.deserialize(prefix + msg));
    }

    private static final class SellHolder implements InventoryHolder {
        private final UUID owner; private Inventory inventory; private boolean processing; private boolean completed;
        private SellHolder(UUID owner) { this.owner = owner; }
        @Override public Inventory getInventory() { return inventory; }
    }
}
