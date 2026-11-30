package net.aurelia.coinflip;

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
    private static final String PREFIX = ChatColor.DARK_PURPLE + "ᴬᵁᴿᴱᴸᴵᴬ " + ChatColor.GRAY + "» ";
    private static final String MENU_TITLE = ChatColor.DARK_PURPLE + "Aurelia " + ChatColor.LIGHT_PURPLE + "Coinflip";

    @Override
    public void onEnable() {
        if (getCommand("cf") != null) {
            getCommand("cf").setExecutor(this);
            getCommand("cf").setTabCompleter(this);
        }
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("AureliaCoinflip etkinlestirildi. Folia destegi acik.");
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
        if (args[0].equalsIgnoreCase("yardim")) {
            player.sendMessage(PREFIX + ChatColor.WHITE + "/cf " + ChatColor.GRAY + "- Yazı-tura menüsünü açar.");
            player.sendMessage(PREFIX + ChatColor.WHITE + "/cf oyna " + ChatColor.GRAY + "- Oyunu başlatır.");
            return true;
        }
        player.sendMessage(PREFIX + ChatColor.RED + "Bilinmeyen komut. Kullanım: /cf [oyna|yardim]");
        return true;
    }

    private void openMenu(Player player) {
        MenuHolder holder = new MenuHolder();
        Inventory inventory = Bukkit.createInventory(holder, 27, MENU_TITLE);
        holder.setInventory(inventory);

        ItemStack yazı = button(Material.GOLD_INGOT, ChatColor.LIGHT_PURPLE + "YAZI", ChatColor.GRAY + "Yazı seç ve sonucu gör.");
        ItemStack tura = button(Material.IRON_INGOT, ChatColor.WHITE + "TURA", ChatColor.GRAY + "Tura seç ve sonucu gör.");
        ItemStack info = button(Material.BOOK, ChatColor.DARK_PURPLE + "AURELIA COINFLIP", ChatColor.GRAY + "Bahis yok, para kullanılmaz.", ChatColor.GRAY + "Sadece eğlence amaçlı yazı-tura.");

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

        String chosen = slot == 11 ? "YAZI" : "TURA";
        String result = ThreadLocalRandom.current().nextBoolean() ? "YAZI" : "TURA";
        player.closeInventory();
        player.sendMessage("");
        player.sendMessage(PREFIX + ChatColor.WHITE + "Seçimin: " + ChatColor.LIGHT_PURPLE + chosen);
        player.sendMessage(PREFIX + ChatColor.WHITE + "Sonuç: " + (result.equals("YAZI") ? ChatColor.LIGHT_PURPLE : ChatColor.AQUA) + ChatColor.BOLD + result);
        if (chosen.equals(result)) {
            player.sendMessage(PREFIX + ChatColor.GREEN + "Tebrikler! Doğru tahmin ettin.");
        } else {
            player.sendMessage(PREFIX + ChatColor.GRAY + "Bu kez olmadı. Tekrar deneyebilirsin.");
        }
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
    public java.util.List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) return java.util.List.of("oyna", "yardim");
        return java.util.Collections.emptyList();
    }

    private static final class MenuHolder implements InventoryHolder {
        private Inventory inventory;
        void setInventory(Inventory inventory) { this.inventory = inventory; }
        @Override public Inventory getInventory() { return inventory; }
    }
}
