
package net.aurelia.coinflip;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;
import java.util.Map;
import java.util.HashMap;
import java.util.concurrent.ThreadLocalRandom;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

public final class AureliaCoinflip extends JavaPlugin implements Listener, TabExecutor {

    private static final String PREFIX =
            ChatColor.LIGHT_PURPLE + "ᴀᴜʀᴇʟɪᴀ " + ChatColor.GRAY + "» ";

    private static final String MENU_TITLE =
            ChatColor.DARK_PURPLE + "Aurelia " + ChatColor.LIGHT_PURPLE + "Coinflip";

    private static final int DAILY_LIMIT = 20;

    private final Map<UUID, Integer> dailyPlays = new HashMap<>();
    private final Map<UUID, String> playDates = new HashMap<>();

    private LocalDate getToday() {
        return LocalDate.now(ZoneId.of("Europe/Istanbul"));
    }

    @Override
    public void onEnable() {
        saveDefaultConfig();

        loadPlayerData();

        if (getCommand("cf") != null) {
            getCommand("cf").setExecutor(this);
            getCommand("cf").setTabCompleter(this);
        }

        getServer().getPluginManager().registerEvents(this, this);

        getLogger().info("AureliaCoinflip etkinlestirildi. Folia destegi acik.");
    }

    @Override
    public void onDisable() {
        savePlayerData();
    }

    private void loadPlayerData() {
        if (!getConfig().isConfigurationSection("player-data")) return;

        for (String key : getConfig().getConfigurationSection("player-data").getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(key);

                dailyPlays.put(uuid,
                        getConfig().getInt("player-data." + key + ".plays", 0));

                playDates.put(uuid,
                        getConfig().getString("player-data." + key + ".date", ""));
            } catch (IllegalArgumentException exception) {
                getLogger().warning("Gecersiz oyuncu UUID verisi: " + key);
            }
        }
    }

    private void savePlayerData() {
        for (UUID uuid : dailyPlays.keySet()) {
            String path = "player-data." + uuid;

            getConfig().set(path + ".plays", dailyPlays.get(uuid));
            getConfig().set(path + ".date", playDates.get(uuid));
        }

        saveConfig();
    }

    private int getRemainingPlays(UUID uuid) {
        String today = getToday().toString();
        String savedDate = playDates.get(uuid);

        if (!today.equals(savedDate)) {
            dailyPlays.put(uuid, 0);
            playDates.put(uuid, today);
            savePlayerData();
        }

        return DAILY_LIMIT - dailyPlays.getOrDefault(uuid, 0);
    }

    private boolean usePlay(Player player) {
        UUID uuid = player.getUniqueId();

        int remaining = getRemainingPlays(uuid);

        if (remaining <= 0) {
            player.sendMessage(PREFIX + ChatColor.RED
                    + "Gunluk 20 oyun hakkini doldurdun. Yarin tekrar deneyebilirsin.");
            return false;
        }

        dailyPlays.put(uuid, dailyPlays.getOrDefault(uuid, 0) + 1);
        playDates.put(uuid, getToday().toString());

        savePlayerData();

        return true;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Bu komut oyuncular tarafindan kullanilabilir.");
            return true;
        }

        if (args.length == 0 || args[0].equalsIgnoreCase("oyna")) {
            openMenu(player);
            return true;
        }

        if (args[0].equalsIgnoreCase("hak")) {
            int remaining = getRemainingPlays(player.getUniqueId());

            player.sendMessage(PREFIX + ChatColor.WHITE
                    + "Kalan gunluk oyun hakkin: "
                    + ChatColor.LIGHT_PURPLE + remaining
                    + ChatColor.WHITE + "/" + DAILY_LIMIT);
            return true;
        }

        if (args[0].equalsIgnoreCase("yardim")) {
            player.sendMessage(PREFIX + ChatColor.WHITE + "/cf "
                    + ChatColor.GRAY + "- Yazi-tura menusunu acar.");
            player.sendMessage(PREFIX + ChatColor.WHITE + "/cf hak "
                    + ChatColor.GRAY + "- Kalan oyun hakkini gosterir.");
            player.sendMessage(PREFIX + ChatColor.WHITE + "/cf yardim "
                    + ChatColor.GRAY + "- Yardim menusu.");
            return true;
        }

        player.sendMessage(PREFIX + ChatColor.RED
                + "Bilinmeyen komut. Kullanim: /cf [oyna|hak|yardim]");
        return true;
    }

    private void openMenu(Player player) {
        int remaining = getRemainingPlays(player.getUniqueId());

        MenuHolder holder = new MenuHolder();
        Inventory inventory = Bukkit.createInventory(holder, 27, MENU_TITLE);
        holder.setInventory(inventory);

        ItemStack yazı = button(
                Material.GOLD_INGOT,
                ChatColor.LIGHT_PURPLE + "YAZI",
                ChatColor.GRAY + "Yazi sec ve sonucu gor."
        );

        ItemStack tura = button(
                Material.IRON_INGOT,
                ChatColor.WHITE + "TURA",
                ChatColor.GRAY + "Tura sec ve sonucu gor."
        );

        ItemStack info = button(
                Material.BOOK,
                ChatColor.DARK_PURPLE + "AURELIA COINFLIP",
                ChatColor.GRAY + "Bahis yok, para kullanilmaz.",
                ChatColor.GRAY + "Sadece eglence amacli yazi-tura.",
                ChatColor.WHITE + " ",
                ChatColor.LIGHT_PURPLE + "Gunluk hakkin: "
                        + ChatColor.WHITE + remaining + "/" + DAILY_LIMIT
        );

        inventory.setItem(11, yazı);
        inventory.setItem(13, info);
        inventory.setItem(15, tura);

        player.openInventory(inventory);
    }

    @EventHandler
    public void onMenuClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof MenuHolder)) return;

        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) return;

        int slot = event.getRawSlot();

        if (slot != 11 && slot != 15) return;

        if (!usePlay(player)) {
            player.closeInventory();
            return;
        }

        String chosen = slot == 11 ? "YAZI" : "TURA";

        String result = ThreadLocalRandom.current().nextBoolean()
                ? "YAZI" : "TURA";

        player.closeInventory();

        player.sendMessage("");
        player.sendMessage(PREFIX + ChatColor.WHITE
                + "Secimin: " + ChatColor.LIGHT_PURPLE + chosen);

        player.sendMessage(PREFIX + ChatColor.WHITE
                + "Sonuc: "
                + (result.equals("YAZI") ? ChatColor.LIGHT_PURPLE : ChatColor.AQUA)
                + ChatColor.BOLD + result);

        if (chosen.equals(result)) {
            player.sendMessage(PREFIX + ChatColor.GREEN
                    + "Tebrikler! Dogru tahmin ettin.");
        } else {
            player.sendMessage(PREFIX + ChatColor.GRAY
                    + "Bu kez olmadi. Tekrar deneyebilirsin.");
        }

        player.sendMessage(PREFIX + ChatColor.WHITE
                + "Kalan hakkin: " + ChatColor.LIGHT_PURPLE
                + getRemainingPlays(player.getUniqueId()) + "/" + DAILY_LIMIT);

        player.sendMessage("");
    }

    private ItemStack button(Material material, String name, String... lore) {
        ItemStack item = new ItemStack(material);

        ItemMeta meta = item.getItemMeta();

        if (meta != null) {
            meta.setDisplayName(name);
            meta.setLore(java.util.Arrays.asList(lore));
            item.setItemMeta(meta);
        }

        return item;
    }

    @Override
    public java.util.List<String> onTabComplete(
            CommandSender sender,
            Command command,
            String alias,
            String[] args
    ) {
        if (args.length == 1) {
            return java.util.List.of("oyna", "hak", "yardim");
        }

        return java.util.Collections.emptyList();
    }

    private static final class MenuHolder implements InventoryHolder {
        private Inventory inventory;

        void setInventory(Inventory inventory) {
            this.inventory = inventory;
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }
}
