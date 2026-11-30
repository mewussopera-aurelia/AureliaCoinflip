
package net.aurelia.coinflip;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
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
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

public final class AureliaCoinflip extends JavaPlugin implements Listener, TabExecutor {

    private static final String PREFIX =
            ChatColor.LIGHT_PURPLE + "ᴀᴜʀᴇʟɪᴀ " + ChatColor.GRAY + "» ";

    private static final String MENU_TITLE =
            ChatColor.DARK_PURPLE + "ᴀᴜʀᴇʟɪᴀ ᴄᴏɪɴғʟɪᴘ";

    private static final int DAILY_LIMIT = 20;
    private static final int DAILY_ROOM_LIMIT = 5;
    private static final int MAX_ROOM_CAPACITY = 20;
    private static final int CHAMPIONSHIP_ROUNDS = 10;
    private static final double CHAMPION_REWARD = 1_000_000.0;

    private Economy economy;

    private final Map<UUID, Integer> dailyPlays = new HashMap<>();
    private final Map<UUID, String> playDates = new HashMap<>();

    private final Map<UUID, Integer> dailyRoomEntries = new HashMap<>();
    private final Map<UUID, String> roomEntryDates = new HashMap<>();

    private final Map<UUID, Room> rooms = new HashMap<>();
    private final Map<UUID, UUID> memberRooms = new HashMap<>();
    private final Map<UUID, Set<UUID>> invitations = new HashMap<>();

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

        setupEconomy();

        getLogger().info("AureliaCoinflip etkinlestirildi.");
    }

    @Override
    public void onDisable() {
        savePlayerData();
        rooms.clear();
        memberRooms.clear();
        invitations.clear();
    }

    private boolean setupEconomy() {
        if (Bukkit.getPluginManager().getPlugin("Vault") == null) {
            getLogger().warning("Vault bulunamadi! Sampiyonluk odemeleri kullanilamaz.");
            return false;
        }

        RegisteredServiceProvider<Economy> registration =
                getServer().getServicesManager().getRegistration(Economy.class);

        if (registration == null) {
            getLogger().warning("Vault ekonomi saglayicisi bulunamadi!");
            return false;
        }

        economy = registration.getProvider();
        getLogger().info("Vault ekonomi baglantisi basarili.");
        return true;
    }

    private synchronized void loadPlayerData() {
        if (!getConfig().isConfigurationSection("player-data")) return;

        for (String key : getConfig().getConfigurationSection("player-data").getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(key);

                dailyPlays.put(uuid,
                        getConfig().getInt("player-data." + key + ".plays", 0));

                playDates.put(uuid,
                        getConfig().getString("player-data." + key + ".date", ""));

                dailyRoomEntries.put(uuid,
                        getConfig().getInt("player-data." + key + ".room-entries", 0));

                roomEntryDates.put(uuid,
                        getConfig().getString("player-data." + key + ".room-date", ""));

            } catch (IllegalArgumentException exception) {
                getLogger().warning("Gecersiz oyuncu UUID verisi: " + key);
            }
        }
    }

    private synchronized void savePlayerData() {
        Set<UUID> allPlayers = new HashSet<>();
        allPlayers.addAll(dailyPlays.keySet());
        allPlayers.addAll(dailyRoomEntries.keySet());

        for (UUID uuid : allPlayers) {
            String path = "player-data." + uuid;

            getConfig().set(path + ".plays", dailyPlays.getOrDefault(uuid, 0));
            getConfig().set(path + ".date", playDates.getOrDefault(uuid, ""));

            getConfig().set(path + ".room-entries",
                    dailyRoomEntries.getOrDefault(uuid, 0));

            getConfig().set(path + ".room-date",
                    roomEntryDates.getOrDefault(uuid, ""));
        }

        saveConfig();
    }

    private synchronized int getRemainingPlays(UUID uuid) {
        String today = getToday().toString();

        if (!today.equals(playDates.get(uuid))) {
            dailyPlays.put(uuid, 0);
            playDates.put(uuid, today);
            savePlayerData();
        }

        return Math.max(0,
                DAILY_LIMIT - dailyPlays.getOrDefault(uuid, 0));
    }

    private synchronized boolean usePlay(Player player) {
        UUID uuid = player.getUniqueId();

        if (getRemainingPlays(uuid) <= 0) {
            player.sendMessage(PREFIX + ChatColor.RED
                    + "ɢüɴʟüᴋ 20 ᴏʏᴜɴ ʜᴀᴋᴋɪɴɪ ᴅᴏʟᴅᴜʀᴅᴜɴ!");
            return false;
        }

        dailyPlays.put(uuid,
                dailyPlays.getOrDefault(uuid, 0) + 1);

        playDates.put(uuid, getToday().toString());

        savePlayerData();
        return true;
    }

    private synchronized int getRemainingRoomEntries(UUID uuid) {
        String today = getToday().toString();

        if (!today.equals(roomEntryDates.get(uuid))) {
            dailyRoomEntries.put(uuid, 0);
            roomEntryDates.put(uuid, today);
            savePlayerData();
        }

        return Math.max(0,
                DAILY_ROOM_LIMIT - dailyRoomEntries.getOrDefault(uuid, 0));
    }

    private synchronized boolean useRoomEntry(Player player) {
        UUID uuid = player.getUniqueId();

        if (getRemainingRoomEntries(uuid) <= 0) {
            player.sendMessage(PREFIX + ChatColor.RED
                    + "ɢüɴʟüᴋ 5 ᴏᴅᴀ ᴋᴀᴛɪʟɪᴍ ʜᴀᴋᴋɪɴɪ ᴅᴏʟᴅᴜʀᴅᴜɴ!");
            return false;
        }

        dailyRoomEntries.put(uuid,
                dailyRoomEntries.getOrDefault(uuid, 0) + 1);

        roomEntryDates.put(uuid, getToday().toString());

        savePlayerData();
        return true;
    }

    @Override
    public synchronized boolean onCommand(
            CommandSender sender,
            Command command,
            String label,
            String[] args
    ) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Bu komut oyuncular tarafindan kullanilabilir.");
            return true;
        }

        if (args.length == 0 || args[0].equalsIgnoreCase("oyna")) {
            openMainMenu(player);
            return true;
        }

        if (args[0].equalsIgnoreCase("hak")) {
            player.sendMessage(PREFIX + ChatColor.WHITE
                    + "ᴋᴀʟᴀɴ ᴏʏᴜɴ ʜᴀᴋᴋɪɴ: "
                    + ChatColor.LIGHT_PURPLE
                    + getRemainingPlays(player.getUniqueId())
                    + "/" + DAILY_LIMIT);

            player.sendMessage(PREFIX + ChatColor.WHITE
                    + "ᴋᴀʟᴀɴ ᴏᴅᴀ ᴋᴀᴛɪʟɪᴍɪ: "
                    + ChatColor.LIGHT_PURPLE
                    + getRemainingRoomEntries(player.getUniqueId())
                    + "/" + DAILY_ROOM_LIMIT);
            return true;
        }

        if (args[0].equalsIgnoreCase("oda")) {
            openMainMenu(player);
            return true;
        }

        if (args[0].equalsIgnoreCase("davetler")) {
            openInvitations(player);
            return true;
        }

        if (args[0].equalsIgnoreCase("yardim")) {
            player.sendMessage(PREFIX + ChatColor.WHITE + "/cf "
                    + ChatColor.GRAY + "- ᴀɴᴀ ᴍᴇɴü");
            player.sendMessage(PREFIX + ChatColor.WHITE + "/cf oda "
                    + ChatColor.GRAY + "- ᴏᴅᴀ ᴍᴇɴüѕü");
            player.sendMessage(PREFIX + ChatColor.WHITE + "/cf davetler "
                    + ChatColor.GRAY + "- ɢᴇʟᴇɴ ᴅᴀᴠᴇᴛʟᴇʀ");
            player.sendMessage(PREFIX + ChatColor.WHITE + "/cf hak "
                    + ChatColor.GRAY + "- ᴋᴀʟᴀɴ ᴏʏᴜɴ ᴠᴇ ᴏᴅᴀ ʜᴀᴋᴋɪ");
            return true;
        }

        player.sendMessage(PREFIX + ChatColor.RED
                + "ʙɪʟɪɴᴍᴇʏᴇɴ ᴋᴏᴍᴜᴛ!");
        return true;
    }

    private void openMainMenu(Player player) {
        GuiHolder holder = new GuiHolder("MAIN", null);
        Inventory inv = createGui(holder, 27, MENU_TITLE);

        inv.setItem(11, button(Material.CHEST,
                ChatColor.LIGHT_PURPLE + "ᴏᴅᴀᴍ",
                ChatColor.GRAY + "ᴏᴅᴀ ᴏʟᴜşᴛᴜʀ ᴠᴇʏᴀ ʏöɴᴇᴛ"));

        inv.setItem(13, button(Material.COMPASS,
                ChatColor.LIGHT_PURPLE + "ᴀçɪᴋ ᴏᴅᴀʟᴀʀ",
                ChatColor.GRAY + "ᴅɪğᴇʀ ᴏʏᴜɴᴄᴜʟᴀʀɪɴ ᴏᴅᴀʟᴀʀɪɴɪ ɢöʀ"));

        inv.setItem(15, button(Material.WRITABLE_BOOK,
                ChatColor.LIGHT_PURPLE + "ᴅᴀᴠᴇᴛʟᴇʀ",
                ChatColor.GRAY + "ɢᴇʟᴇɴ ᴏᴅᴀ ᴅᴀᴠᴇᴛʟᴇʀɪɴɪ ɢöʀ"));

        player.openInventory(inv);
    }

    private void openRoomSettings(Player player) {
        UUID owner = memberRooms.get(player.getUniqueId());

        if (owner == null) {
            if (!useRoomEntry(player)) return;

            Room room = new Room(player.getUniqueId(), player.getName());
            rooms.put(player.getUniqueId(), room);
            memberRooms.put(player.getUniqueId(), player.getUniqueId());
            owner = player.getUniqueId();
        }

        Room room = rooms.get(owner);

        if (room == null) return;

        if (!room.owner.equals(player.getUniqueId())) {
            openRoom(player, room);
            return;
        }

        GuiHolder holder = new GuiHolder("SETTINGS", owner);
        Inventory inv = createGui(holder, 27,
                "§5ᴀᴜʀᴇʟɪᴀ » ᴏᴅᴀ ᴀʏᴀʀʟᴀʀɪ");

        inv.setItem(10, button(Material.ENDER_EYE,
                room.publicRoom ? "§aᴀçɪᴋ ᴏᴅᴀ" : "§cöᴢᴇʟ ᴏᴅᴀ",
                "§7ᴅᴇğɪşᴛɪʀᴍᴇᴋ ɪçɪɴ ᴛɪᴋʟᴀ"));

        inv.setItem(12, button(Material.CHEST,
                "§dᴏʏᴜɴᴄᴜ ᴋᴀᴘᴀѕɪᴛᴇѕɪ",
                "§7ᴍᴇᴠᴄᴜᴛ: §f" + room.capacity,
                "§7ᴍᴀᴋѕɪᴍᴜᴍ: §f20",
                "§7ᴅᴇğɪşᴛɪʀᴍᴇᴋ ɪçɪɴ ᴛɪᴋʟᴀ"));

        inv.setItem(14, button(Material.PLAYER_HEAD,
                "§dᴏʏᴜɴᴄᴜ ᴅᴀᴠᴇᴛ ᴇᴛ",
                "§7çᴇᴠʀɪᴍɪçɪ ᴏʏᴜɴᴄᴜ ѕᴇç"));

        inv.setItem(16, button(Material.ARROW,
                "§fᴏᴅᴀʏᴀ ᴅöɴ"));

        inv.setItem(22, button(Material.BARRIER,
                "§cᴏᴅᴀʏɪ ᴋᴀᴘᴀᴛ",
                "§7ᴏᴅᴀʏɪ ѕᴏɴʟᴀɴᴅɪʀ"));

        player.openInventory(inv);
    }

    private void openRoom(Player player, Room room) {
        GuiHolder holder = new GuiHolder("ROOM", room.owner);
        Inventory inv = createGui(holder, 27,
                "§5ᴀᴜʀᴇʟɪᴀ » " + room.name);

        inv.setItem(10, button(Material.GOLD_INGOT,
                "§dʏᴀᴢɪ",
                "§7ʏᴀᴢɪ ᴛᴀʜᴍɪɴɪɴɪ ѕᴇç"));

        inv.setItem(16, button(Material.IRON_INGOT,
                "§fᴛᴜʀᴀ",
                "§7ᴛᴜʀᴀ ᴛᴀʜᴍɪɴɪɴɪ ѕᴇç"));

        inv.setItem(13, button(Material.BOOK,
                "§dᴏᴅᴀ ʙɪʟɢɪѕɪ",
                "§7ѕᴀʜɪᴘ: §f" + room.ownerName,
                "§7ᴏʏᴜɴᴄᴜ: §f" + room.members.size()
                        + "/" + room.capacity,
                "§7ᴛᴜʀ: §f" + Math.min(room.round, CHAMPIONSHIP_ROUNDS)
                        + "/" + CHAMPIONSHIP_ROUNDS,
                "§7ᴘᴜᴀɴɪɴ: §f"
                        + room.points.getOrDefault(player.getUniqueId(), 0),
                room.overtime ? "§eᴇᴋ ᴛᴜʀ: ʙᴇʀᴀʙᴇʀʟɪᴋ" : "§7ᴏʏᴜɴ ᴅᴇᴠᴀᴍ ᴇᴅɪʏᴏʀ"));

        inv.setItem(22, button(Material.OAK_DOOR,
                "§cᴏᴅᴀᴅᴀɴ ᴀʏʀɪʟ"));

        if (room.owner.equals(player.getUniqueId())) {
            inv.setItem(26, button(Material.COMPARATOR,
                    "§dᴏᴅᴀ ᴀʏᴀʀʟᴀʀɪ"));
        }

        player.openInventory(inv);
    }

    private void openRoomList(Player player) {
        GuiHolder holder = new GuiHolder("ROOM_LIST", null);
        Inventory inv = createGui(holder, 54,
                "§5ᴀᴜʀᴇʟɪᴀ » ᴀçɪᴋ ᴏᴅᴀʟᴀʀ");

        int slot = 10;

        for (Room room : rooms.values()) {
            if (!room.publicRoom) continue;
            if (room.members.size() >= room.capacity) continue;
            if (slot > 43) break;

            inv.setItem(slot, button(Material.PAPER,
                    "§d" + room.name,
                    "§7ѕᴀʜɪᴘ: §f" + room.ownerName,
                    "§7ᴏʏᴜɴᴄᴜ: §f" + room.members.size()
                            + "/" + room.capacity,
                    "§aᴋᴀᴛɪʟᴍᴀᴋ ɪçɪɴ ᴛɪᴋʟᴀ"));

            holder.targets.put(slot, room.owner);
            slot++;
            if (slot == 17) slot = 19;
            if (slot == 26) slot = 28;
            if (slot == 35) slot = 37;
        }

        inv.setItem(49, button(Material.ARROW, "§fɢᴇʀɪ"));
        player.openInventory(inv);
    }

    private void openPlayerInvites(Player player) {
        UUID owner = memberRooms.get(player.getUniqueId());
        Room room = owner == null ? null : rooms.get(owner);

        if (room == null || !room.owner.equals(player.getUniqueId())) return;

        GuiHolder holder = new GuiHolder("PLAYER_INVITES", owner);
        Inventory inv = createGui(holder, 54,
                "§5ᴀᴜʀᴇʟɪᴀ » ᴏʏᴜɴᴄᴜ ᴅᴀᴠᴇᴛ ᴇᴛ");

        int slot = 10;

        for (Player target : Bukkit.getOnlinePlayers()) {
            if (target.getUniqueId().equals(player.getUniqueId())) continue;
            if (memberRooms.containsKey(target.getUniqueId())) continue;

            inv.setItem(slot, button(Material.PLAYER_HEAD,
                    "§d" + target.getName(),
                    "§7ᴅᴀᴠᴇᴛ ɢöɴᴅᴇʀᴍᴇᴋ ɪçɪɴ ᴛɪᴋʟᴀ"));

            holder.targets.put(slot, target.getUniqueId());
            slot++;
            if (slot == 17) slot = 19;
            if (slot == 26) slot = 28;
            if (slot == 35) slot = 37;
            if (slot > 43) break;
        }

        inv.setItem(49, button(Material.ARROW, "§fɢᴇʀɪ"));
        player.openInventory(inv);
    }

    private void openInvitations(Player player) {
        GuiHolder holder = new GuiHolder("INVITATIONS", null);
        Inventory inv = createGui(holder, 54,
                "§5ᴀᴜʀᴇʟɪᴀ » ɢᴇʟᴇɴ ᴅᴀᴠᴇᴛʟᴇʀ");

        Set<UUID> received = invitations.getOrDefault(
                player.getUniqueId(), new LinkedHashSet<>());

        int slot = 10;

        for (UUID ownerId : new HashSet<>(received)) {
            Room room = rooms.get(ownerId);

            if (room == null) continue;

            inv.setItem(slot, button(Material.LIME_DYE,
                    "§a" + room.name,
                    "§7ѕᴀʜɪᴘ: §f" + room.ownerName,
                    "§aᴋᴀʙᴜʟ ᴇᴛ"));

            holder.inviteActions.put(slot,
                    new InviteAction(ownerId, true));

            inv.setItem(slot + 1, button(Material.RED_DYE,
                    "§cʀᴇᴅᴅᴇᴛ",
                    "§7ʙᴜ ᴅᴀᴠᴇᴛɪ ʀᴇᴅᴅᴇᴛ"));

            holder.inviteActions.put(slot + 1,
                    new InviteAction(ownerId, false));

            slot += 2;
            if (slot == 18) slot = 19;
            if (slot == 27) slot = 28;
            if (slot == 36) slot = 37;
            if (slot > 43) break;
        }

        inv.setItem(49, button(Material.ARROW, "§fɢᴇʀɪ"));
        player.openInventory(inv);
    }

    @EventHandler
    public synchronized void onMenuClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof GuiHolder holder)) return;

        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) return;

        int slot = event.getRawSlot();

        if (slot < 0 || slot >= event.getInventory().getSize()) return;

        switch (holder.type) {
            case "MAIN" -> {
                if (slot == 11) {
                    openRoomSettings(player);
                } else if (slot == 13) {
                    openRoomList(player);
                } else if (slot == 15) {
                    openInvitations(player);
                }
            }

            case "SETTINGS" -> handleSettingsClick(player, holder, slot);
            case "ROOM" -> handleRoomClick(player, holder, slot);
            case "ROOM_LIST" -> handleRoomListClick(player, holder, slot);
            case "PLAYER_INVITES" -> handlePlayerInviteClick(player, holder, slot);
            case "INVITATIONS" -> handleInvitationClick(player, holder, slot);
        }
    }

    private void handleSettingsClick(Player player, GuiHolder holder, int slot) {
        Room room = rooms.get(holder.owner);

        if (room == null) return;
        if (!room.owner.equals(player.getUniqueId())) return;

        if (slot == 10) {
            room.publicRoom = !room.publicRoom;
            openRoomSettings(player);

        } else if (slot == 12) {
            room.capacity = room.capacity >= MAX_ROOM_CAPACITY
                    ? 2 : room.capacity + 2;
            openRoomSettings(player);

        } else if (slot == 14) {
            openPlayerInvites(player);

        } else if (slot == 16) {
            openRoom(player, room);

        } else if (slot == 22) {
            closeRoom(room);
            player.closeInventory();
            player.sendMessage(PREFIX + ChatColor.RED
                    + "ᴏᴅᴀɴ ᴋᴀᴘᴀᴛɪʟᴅɪ.");
        }
    }

    private void handleRoomClick(Player player, GuiHolder holder, int slot) {
        Room room = rooms.get(holder.owner);

        if (room == null) return;

        if (slot == 10) {
            playRoom(player, room, "YAZI");
        } else if (slot == 16) {
            playRoom(player, room, "TURA");
        } else if (slot == 22) {
            leaveRoom(player, room);
        } else if (slot == 26 && room.owner.equals(player.getUniqueId())) {
            openRoomSettings(player);
        }
    }

    private void handleRoomListClick(Player player, GuiHolder holder, int slot) {
        UUID owner = holder.targets.get(slot);

        if (owner == null) {
            if (slot == 49) openMainMenu(player);
            return;
        }

        Room room = rooms.get(owner);

        if (room == null || !room.publicRoom) {
            player.sendMessage(PREFIX + ChatColor.RED + "ᴏᴅᴀ ʙᴜʟᴜɴᴀᴍᴀᴅɪ.");
            openRoomList(player);
            return;
        }

        joinRoom(player, room);
    }

    private void handlePlayerInviteClick(Player player, GuiHolder holder, int slot) {
        UUID targetId = holder.targets.get(slot);

        if (targetId == null) {
            if (slot == 49) openRoomSettings(player);
            return;
        }

        Room room = rooms.get(holder.owner);
        Player target = Bukkit.getPlayer(targetId);

        if (room == null || target == null) {
            player.sendMessage(PREFIX + ChatColor.RED
                    + "ᴏʏᴜɴᴄᴜ ᴄᴇᴠʀɪᴍɪçɪ ᴅᴇğɪʟ.");
            openRoomSettings(player);
            return;
        }

        if (room.members.size() >= room.capacity) {
            player.sendMessage(PREFIX + ChatColor.RED + "ᴏᴅᴀ ᴅᴏʟᴜ!");
            return;
        }

        invitations.computeIfAbsent(targetId,
                key -> new LinkedHashSet<>()).add(room.owner);

        sendToPlayer(target, PREFIX + ChatColor.LIGHT_PURPLE
                + room.ownerName + " ѕᴀɴᴀ ᴏᴅᴀ ᴅᴀᴠᴇᴛɪ ɢöɴᴅᴇʀᴅɪ! /cf davetler");

        player.sendMessage(PREFIX + ChatColor.GREEN
                + "ᴅᴀᴠᴇᴛ ɢöɴᴅᴇʀɪʟᴅɪ: " + target.getName());

        openRoomSettings(player);
    }

    private void handleInvitationClick(Player player, GuiHolder holder, int slot) {
        InviteAction action = holder.inviteActions.get(slot);

        if (action == null) {
            if (slot == 49) openMainMenu(player);
            return;
        }

        Set<UUID> received = invitations.get(player.getUniqueId());

        if (received != null) {
            received.remove(action.owner);
        }

        if (!action.accept) {
            player.sendMessage(PREFIX + ChatColor.RED + "ᴅᴀᴠᴇᴛ ʀᴇᴅᴅᴇᴅɪʟᴅɪ.");
            openInvitations(player);
            return;
        }

        Room room = rooms.get(action.owner);

        if (room == null) {
            player.sendMessage(PREFIX + ChatColor.RED + "ᴏᴅᴀ ᴀʀᴛɪᴋ ᴍᴇᴠᴄᴜᴛ ᴅᴇğɪʟ.");
            openInvitations(player);
            return;
        }

        joinRoom(player, room);
    }

    private void joinRoom(Player player, Room room) {
        UUID uuid = player.getUniqueId();

        if (memberRooms.containsKey(uuid)) {
            player.sendMessage(PREFIX + ChatColor.RED
                    + "ᴢᴀᴛᴇɴ ʙɪʀ ᴏᴅᴀᴅᴀѕɪɴ.");
            return;
        }

        if (room.members.size() >= room.capacity) {
            player.sendMessage(PREFIX + ChatColor.RED + "ᴏᴅᴀ ᴅᴏʟᴜ!");
            return;
        }

        if (!useRoomEntry(player)) return;

        room.members.add(uuid);
        memberRooms.put(uuid, room.owner);

        player.sendMessage(PREFIX + ChatColor.GREEN
                + "ᴏᴅᴀʏᴀ ᴋᴀᴛɪʟᴅɪɴ!");
        openRoom(player, room);
    }

    private void leaveRoom(Player player, Room room) {
        UUID uuid = player.getUniqueId();

        if (room.owner.equals(uuid)) {
            closeRoom(room);
            player.closeInventory();
            player.sendMessage(PREFIX + ChatColor.RED
                    + "ᴏᴅᴀ ѕᴀʜɪʙɪ ᴀʏʀɪʟᴅɪ. ᴏᴅᴀ ᴋᴀᴘᴀᴛɪʟᴅɪ.");
            return;
        }

        room.members.remove(uuid);
        room.choices.remove(uuid);
        room.points.remove(uuid);
        room.overtimePlayers.remove(uuid);
        memberRooms.remove(uuid);

        player.closeInventory();
        player.sendMessage(PREFIX + ChatColor.GRAY + "ᴏᴅᴀᴅᴀɴ ᴀʏʀɪʟᴅɪɴ.");

        notifyRoom(room, player.getName() + " ᴏᴅᴀᴅᴀɴ ᴀʏʀɪʟᴅɪ.");

        if (room.overtime && room.overtimePlayers.size() == 1) {
            finishChampionship(room, room.overtimePlayers.iterator().next());
        } else {
            resolveRoundIfReady(room);
        }
    }

    private void closeRoom(Room room) {
        for (UUID member : new HashSet<>(room.members)) {
            memberRooms.remove(member);

            Player target = Bukkit.getPlayer(member);

            if (target != null) {
                sendToPlayer(target, PREFIX + ChatColor.RED
                        + "ᴏᴅᴀ ѕᴀʜɪʙɪ ᴛᴀʀᴀғɪɴᴅᴀɴ ᴋᴀᴘᴀᴛɪʟᴅɪ.");
            }
        }

        rooms.remove(room.owner);

        for (Set<UUID> set : invitations.values()) {
            set.remove(room.owner);
        }
    }

    private void playRoom(Player player, Room room, String choice) {
        UUID uuid = player.getUniqueId();

        if (!room.members.contains(uuid)) return;

        if (room.finished) {
            player.sendMessage(PREFIX + ChatColor.RED
                    + "ʙᴜ ᴏᴅᴀᴅᴀ ᴏʏᴜɴ ᴛᴀᴍᴀᴍʟᴀɴᴅɪ. ʏᴇɴɪ ᴏᴅᴀ ᴏʟᴜşᴛᴜʀ.");
            return;
        }

        if (room.overtime && !room.overtimePlayers.contains(uuid)) {
            player.sendMessage(PREFIX + ChatColor.YELLOW
                    + "ᴇᴋ ᴛᴜʀᴅᴀ ѕᴀᴅᴇᴄᴇ ᴇşɪᴛ ᴘᴜᴀɴʟɪ ᴏʏᴜɴᴄᴜʟᴀʀ ᴏʏɴᴀʀ.");
            return;
        }

        if (room.choices.containsKey(uuid)) {
            player.sendMessage(PREFIX + ChatColor.YELLOW
                    + "ʙᴜ ᴛᴜʀᴅᴀ ᴢᴀᴛᴇɴ ѕᴇçɪᴍ ʏᴀᴘᴛɪɴ.");
            return;
        }

        if (economy == null) {
            player.sendMessage(PREFIX + ChatColor.RED
                    + "ᴠᴀᴜʟᴛ ᴇᴋᴏɴᴏᴍɪ ʙᴜʟᴜɴᴀᴍᴀᴅɪ. ʏöɴᴇᴛɪᴄɪʏᴇ ʙɪʟᴅɪʀ.");
            return;
        }

        if (!usePlay(player)) return;

        room.choices.put(uuid, choice);

        player.sendMessage(PREFIX + ChatColor.LIGHT_PURPLE
                + "ѕᴇçɪᴍɪɴ ᴀʟɪɴᴅɪ. ᴅɪğᴇʀ ᴏʏᴜɴᴄᴜʟᴀʀ ʙᴇᴋʟᴇɴɪʏᴏʀ...");

        resolveRoundIfReady(room);
    }

    private void resolveRoundIfReady(Room room) {
        if (room.finished) return;

        List<UUID> active = new ArrayList<>();

        Set<UUID> candidates = room.overtime
                ? room.overtimePlayers
                : room.members;

        for (UUID member : candidates) {
            if (Bukkit.getPlayer(member) != null) {
                active.add(member);
            }
        }

        if (active.size() < 2) return;

        if (!room.choices.keySet().containsAll(active)) return;

        String result = ThreadLocalRandom.current().nextBoolean()
                ? "YAZI" : "TURA";

        if (room.overtime) {
            resolveOvertime(room, active, result);
            return;
        }

        room.round++;

        notifyRoom(room,
                "§d" + room.round + ". ᴛᴜʀ ѕᴏɴᴜᴄᴜ: §f" + result);

        for (UUID member : active) {
            String choice = room.choices.get(member);

            if (result.equals(choice)) {
                room.points.put(member,
                        room.points.getOrDefault(member, 0) + 1);

                Player target = Bukkit.getPlayer(member);

                if (target != null) {
                    sendToPlayer(target, PREFIX + ChatColor.GREEN
                            + "ᴅᴏğʀᴜ ᴛᴀʜᴍɪɴ! +1 ᴘᴜᴀɴ. ᴛᴏᴘʟᴀᴍ: "
                            + room.points.get(member));
                }
            } else {
                Player target = Bukkit.getPlayer(member);

                if (target != null) {
                    sendToPlayer(target, PREFIX + ChatColor.RED
                            + "ʙᴜ ᴛᴜʀ ᴏʟᴍᴀᴅɪ.");
                }
            }
        }

        room.choices.clear();

        if (room.round >= CHAMPIONSHIP_ROUNDS) {
            determineFinalists(room, active);
        } else {
            notifyRoom(room, "§dѕɪʀᴀᴅᴀᴋɪ ᴛᴜʀ: §f"
                    + (room.round + 1) + "/" + CHAMPIONSHIP_ROUNDS);
        }
    }

    private void determineFinalists(Room room, List<UUID> active) {
        int highest = Integer.MIN_VALUE;

        for (UUID uuid : active) {
            highest = Math.max(highest,
                    room.points.getOrDefault(uuid, 0));
        }

        Set<UUID> leaders = new LinkedHashSet<>();

        for (UUID uuid : active) {
            if (room.points.getOrDefault(uuid, 0) == highest) {
                leaders.add(uuid);
            }
        }

        if (leaders.size() == 1) {
            finishChampionship(room, leaders.iterator().next());
            return;
        }

        room.overtime = true;
        room.overtimePlayers.clear();
        room.overtimePlayers.addAll(leaders);

        notifyRoom(room, "§e10 ᴛᴜʀ ᴛᴀᴍᴀᴍʟᴀɴᴅɪ! ᴘᴜᴀɴʟᴀʀ ᴇşɪᴛ.");
        notifyRoom(room, "§dᴇᴋ ᴛᴜʀ ʙᴀşʟɪʏᴏʀ! §fѕᴀᴅᴇᴄᴇ ᴇşɪᴛ ᴘᴜᴀɴʟɪʟᴀʀ ᴏʏɴᴀʀ.");
    }

    private void resolveOvertime(Room room, List<UUID> active, String result) {
        notifyRoom(room, "§eᴇᴋ ᴛᴜʀ ѕᴏɴᴜᴄᴜ: §f" + result);

        List<UUID> correctPlayers = new ArrayList<>();

        for (UUID member : active) {
            if (result.equals(room.choices.get(member))) {
                correctPlayers.add(member);
            }
        }

        room.choices.clear();

        if (correctPlayers.size() == 1) {
            finishChampionship(room, correctPlayers.get(0));
            return;
        }

        if (correctPlayers.isEmpty()) {
            notifyRoom(room, "§eᴇᴋ ᴛᴜʀᴅᴀ ᴋɪᴍѕᴇ ᴅᴏğʀᴜ ᴛᴀʜᴍɪɴ ʏᴀᴘᴀᴍᴀᴅɪ. ʏᴇɴɪ ᴇᴋ ᴛᴜʀ!");
        } else {
            notifyRoom(room, "§eʙɪʀᴅᴇɴ ғᴀᴢʟᴀ ᴅᴏğʀᴜ ᴛᴀʜᴍɪɴ ᴠᴀʀ. ʏᴇɴɪ ᴇᴋ ᴛᴜʀ!");
        }
    }

    private void finishChampionship(Room room, UUID championId) {
        if (room.finished) return;

        room.finished = true;

        OfflinePlayer champion = Bukkit.getOfflinePlayer(championId);

        EconomyResponse response =
                economy.depositPlayer(champion, CHAMPION_REWARD);

        if (response.transactionSuccess()) {
            String championName = champion.getName() == null
                    ? championId.toString()
                    : champion.getName();

            notifyRoom(room, "§d§lᴀᴜʀᴇʟɪᴀ Şᴀᴍᴘɪʏᴏɴᴜ: §f" + championName);
            notifyRoom(room, "§aŞᴀᴍᴘɪʏᴏɴᴀ 1.000.000 ᴏʏᴜɴ ᴘᴀʀᴀѕɪ ᴠᴇʀɪʟᴅɪ!");
            notifyRoom(room, "§7ʙᴜ ᴏᴅᴀᴅᴀᴋɪ ᴛᴜʀɴᴜᴠᴀ ᴛᴀᴍᴀᴍʟᴀɴᴅɪ.");

            getLogger().info("AureliaCoinflip: " + championName
                    + " oyuncusuna 1.000.000 sampiyon odulu verildi.");

        } else {
            notifyRoom(room, "§cŞᴀᴍᴘɪʏᴏɴ ʙᴇʟɪʀʟᴇɴᴅɪ ᴀɴᴄᴀ ᴘᴀʀᴀ ᴏᴅᴇᴍᴇѕɪ ʙᴀşᴀʀɪѕɪᴢ!");
            notifyRoom(room, "§cʟüᴛғᴇɴ ʏöɴᴇᴛɪᴄɪʏᴇ ʙɪʟᴅɪʀɪɴ.");
            getLogger().severe("Sampiyon odemesi basarisiz: "
                    + response.errorMessage);
        }
    }

    private void notifyRoom(Room room, String message) {
        for (UUID member : room.members) {
            Player target = Bukkit.getPlayer(member);

            if (target != null) {
                sendToPlayer(target, PREFIX + ChatColor.WHITE + message);
            }
        }
    }

    private void sendToPlayer(Player target, String message) {
        target.getScheduler().run(this,
                task -> target.sendMessage(message), null);
    }

    private Inventory createGui(GuiHolder holder, int size, String title) {
        Inventory inv = Bukkit.createInventory(holder, size, title);
        holder.inventory = inv;
        return inv;
    }

    private ItemStack button(Material material, String name, String... lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();

        if (meta != null) {
            meta.setDisplayName(ChatColor.translateAlternateColorCodes('&', name));
            meta.setLore(Arrays.asList(lore));
            item.setItemMeta(meta);
        }

        return item;
    }

    @Override
    public List<String> onTabComplete(
            CommandSender sender,
            Command command,
            String alias,
            String[] args
    ) {
        if (args.length == 1) {
            return Arrays.asList("oyna", "hak", "oda", "davetler", "yardim");
        }

        return Collections.emptyList();
    }

    private static final class Room {
        final UUID owner;
        final String ownerName;
        final String name;

        final Set<UUID> members = new LinkedHashSet<>();
        final Map<UUID, String> choices = new HashMap<>();
        final Map<UUID, Integer> points = new HashMap<>();
        final Set<UUID> overtimePlayers = new LinkedHashSet<>();

        boolean publicRoom = true;
        boolean overtime = false;
        boolean finished = false;

        int capacity = 4;
        int round = 0;

        Room(UUID owner, String ownerName) {
            this.owner = owner;
            this.ownerName = ownerName;
            this.name = ownerName + " Odasi";
            members.add(owner);
        }
    }

    private static final class InviteAction {
        final UUID owner;
        final boolean accept;

        InviteAction(UUID owner, boolean accept) {
            this.owner = owner;
            this.accept = accept;
        }
    }

    private static final class GuiHolder implements InventoryHolder {
        final String type;
        final UUID owner;

        final Map<Integer, UUID> targets = new HashMap<>();
        final Map<Integer, InviteAction> inviteActions = new HashMap<>();

        Inventory inventory;

        GuiHolder(String type, UUID owner) {
            this.type = type;
            this.owner = owner;
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }
}
