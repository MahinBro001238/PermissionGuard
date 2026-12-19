package com.mahin;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.permissions.Permission;
import org.bukkit.permissions.PermissionAttachment;
import java.io.File;
import java.net.HttpURLConnection;
import java.net.URI;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.UUID;
public class Plugin extends JavaPlugin implements Listener {
    private String UpdateString = "Unable to check for updates";
    private Map<UUID, PermissionAttachment> PermissionAttachments = new HashMap<>();
    private String DefaultGroup = null;
    private Map<String, GroupConfiguration> groups = new HashMap<>();
    private Map<UUID, PlayerConfiguration> players = new HashMap<>();
    private class GroupConfiguration {
        public int weight;
        public Map<String, Boolean> permissions;
        public GroupConfiguration(int weight, Map<String, Boolean> permissions) {
            this.weight = weight;
            this.permissions = permissions;
        }
    }
    private class PlayerConfiguration {
        public String name;
        public List<String> groups;
        public Map<String, Boolean> permissions;
        public PlayerConfiguration(String name, List<String> groups, Map<String, Boolean> permissions) {
            this.name = name;
            this.groups = groups;
            this.permissions = permissions;
        }
    }
    @Override
    public void onEnable() {
        File DataFolder = getDataFolder();
        File DataFile = new File(DataFolder, "data.yml");
        if (!DataFile.exists()) {
            if (!DataFolder.isDirectory()) {
                DataFolder.mkdir();
            }
            try {
                DataFile.createNewFile();
            }
            catch (Exception e) {
                getLogger().severe("Failed to create data.yml: " + e.getMessage());
                Bukkit.getPluginManager().disablePlugin(this);
                return;
            }
        }
        FileConfiguration data = new YamlConfiguration();
        data.options().pathSeparator('/');
        try {
            data.load(DataFile);
        }
        catch (Exception e) {
            getLogger().severe("Failed to load data.yml: " + e.getMessage());
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }
        ConfigurationSection GroupsSection = data.getConfigurationSection("groups");
        if (GroupsSection != null) {
            Map<String, Integer> weights = new HashMap<>();
            for (String group : GroupsSection.getKeys(false)) {
                ConfigurationSection GroupSection = GroupsSection.getConfigurationSection(group);
                if (!GroupSection.contains("weight")) {
                    getLogger().severe("Group " + group + " is missing required field: weight");
                    Bukkit.getPluginManager().disablePlugin(this);
                    return;
                }
                int weight = GroupSection.getInt("weight");
                for (Map.Entry<String, Integer> entry : weights.entrySet()) {
                    if (weight == entry.getValue()) {
                        getLogger().severe("Group " + group + " has the same weight as " + entry.getKey() + ": " + weight);
                        Bukkit.getPluginManager().disablePlugin(this);
                        return;
                    }
                }
                if (weight == 0) {
                    DefaultGroup = group;
                }
                weights.put(group, weight);
                if (!GroupSection.contains("permissions")) {
                    getLogger().severe("Group " + group + " is missing required field: permissions");
                    Bukkit.getPluginManager().disablePlugin(this);
                    return;
                }
                Map<String, Boolean> permissions = new LinkedHashMap<>();
                ConfigurationSection PermissionsSection = GroupSection.getConfigurationSection("permissions");
                for (String permission : PermissionsSection.getKeys(false)) {
                    if (permission.indexOf('*') != permission.lastIndexOf('*')) {
                        getLogger().severe("Group " + group + " has a permission with more than one '*': " + permission);
                        Bukkit.getPluginManager().disablePlugin(this);
                        return;
                    }
                    String value = PermissionsSection.getString(permission);
                    if (!value.equals("true") && !value.equals("false")) {
                        getLogger().severe("Permission " + permission + " for group " + group + " must be true or false: " + value);
                        Bukkit.getPluginManager().disablePlugin(this);
                        return;
                    }
                    permissions.put(permission, value.equals("true"));
                }
                groups.put(group, new GroupConfiguration(weight, permissions));
            }
        }
        ConfigurationSection PlayersSection = data.getConfigurationSection("players");
        if (PlayersSection != null) {
            for (String player : PlayersSection.getKeys(false)) {
                UUID PlayerUUID;
                try {
                    PlayerUUID = UUID.fromString(player);
                }
                catch (Exception e) {
                    getLogger().severe("Invalid player UUID: " + player);
                    Bukkit.getPluginManager().disablePlugin(this);
                    return;
                }
                ConfigurationSection PlayerSection = PlayersSection.getConfigurationSection(player);
                if (!PlayerSection.contains("name")) {
                    getLogger().severe("Player " + player + " is missing required field: name");
                    Bukkit.getPluginManager().disablePlugin(this);
                    return;
                }
                List<String> PlayerGroups = PlayerSection.getStringList("groups");
                int LengthPlayerGroups = PlayerGroups.size();
                if (LengthPlayerGroups > 1) {
                    for (int i=0; i<LengthPlayerGroups - 1; i++) {
                        boolean swapped = false;
                        for (int j=0; j<LengthPlayerGroups - 1 - i; j++) {
                            String FirstGroupName = PlayerGroups.get(j);
                            GroupConfiguration FirstGroup = groups.get(FirstGroupName);
                            if (FirstGroup == null) {
                                getLogger().severe("Player " + player + " refers to an unknown group: " + FirstGroupName);
                                Bukkit.getPluginManager().disablePlugin(this);
                                return;
                            }
                            String SecondGroupName = PlayerGroups.get(j+1);
                            GroupConfiguration SecondGroup = groups.get(SecondGroupName);
                            if (SecondGroup == null) {
                                getLogger().severe("Player " + player + " refers to an unknown group: " + SecondGroupName);
                                Bukkit.getPluginManager().disablePlugin(this);
                                return;
                            }
                            if (FirstGroup.weight > SecondGroup.weight) {
                                PlayerGroups.set(j, SecondGroupName);
                                PlayerGroups.set(j+1, FirstGroupName);
                                swapped = true;
                            }
                            else if (FirstGroup.weight == SecondGroup.weight) {
                                getLogger().severe("Player " + player + " has duplicate groups: " + FirstGroupName);
                                Bukkit.getPluginManager().disablePlugin(this);
                                return;
                            }
                        }
                        if (!swapped) {
                            break;
                        }
                    }
                }
                else if (LengthPlayerGroups == 1) {
                    String GroupName = PlayerGroups.get(0);
                    if (groups.get(GroupName) == null) {
                        getLogger().severe("Player " + player + " refers to an unknown group: " + GroupName);
                        Bukkit.getPluginManager().disablePlugin(this);
                        return;
                    }
                }
                Map<String, Boolean> permissions = new LinkedHashMap<>();
                ConfigurationSection PermissionsSection = PlayerSection.getConfigurationSection("permissions");
                if (PermissionsSection != null) {
                    for (String permission : PermissionsSection.getKeys(false)) {
                        if (permission.indexOf('*') != permission.lastIndexOf('*')) {
                            getLogger().severe("Player " + player + " has a permission with more than one '*': " + permission);
                            Bukkit.getPluginManager().disablePlugin(this);
                            return;
                        }
                        String value = PermissionsSection.getString(permission);
                        if (!value.equals("true") && !value.equals("false")) {
                            getLogger().severe("Permission " + permission + " for player " + player + " must be true or false: " + value);
                            Bukkit.getPluginManager().disablePlugin(this);
                            return;
                        }
                        permissions.put(permission, value.equals("true"));
                    }
                }
                players.put(PlayerUUID, new PlayerConfiguration(PlayerSection.getString("name"), PlayerGroups, permissions));
            }
        }
        Bukkit.getPluginManager().registerEvents(this, this);
        new Metrics(this, 36065);
        String VersionString = "";
        int VersionInteger = 0;
        HttpURLConnection GithubRequest = null;
        Scanner scanner = null;
        try {
            GithubRequest = (HttpURLConnection) new URI("https://api.github.com/repos/MahinBro001238/PermissionGuard/releases/latest").toURL().openConnection();
            GithubRequest.setConnectTimeout(5000);
            GithubRequest.setReadTimeout(5000);
            scanner = new Scanner(GithubRequest.getInputStream());
            VersionString = scanner.useDelimiter("\\A").next().split("\"tag_name\":\"v")[1].split("\"")[0];
            scanner.close();
            GithubRequest.disconnect();
            VersionInteger = Integer.parseInt(VersionString.replace(".", ""));
        }
        catch (Exception e) {
            if (GithubRequest != null) {
                GithubRequest.disconnect();
            }
            if (scanner != null) {
                scanner.close();
            }
        }
        if (VersionInteger > 100) {
            UpdateString = "There is a new version available: v" + VersionString;
        }
        else if (VersionInteger == 100) {
            UpdateString = "You are using the latest version";
        }
        else {
            UpdateString = "Unable to check for updates";
        }
        getLogger().info("=============================================");
        getLogger().info("Permission Guard v1.0.0");
        getLogger().info("Made by MahinBro001238");
        getLogger().info("Licensed under the Apache License 2.0");
        getLogger().info("For support: https://discord.gg/8yrbGUCFFD");
        getLogger().info(UpdateString);
        getLogger().info("Permission Guard has been enabled");
        getLogger().info("=============================================");
    }
    @EventHandler
    public void OnPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        UUID PlayerUUID = player.getUniqueId();
        PermissionAttachment PermissionAttachment = player.addAttachment(this);
        if (players.containsKey(PlayerUUID)) {
            PlayerConfiguration PlayerConfiguration = players.get(PlayerUUID);
            PlayerConfiguration.name = player.getName();
            players.put(PlayerUUID, PlayerConfiguration);
            for (Map.Entry<String, Boolean> permission : PlayerConfiguration.permissions.entrySet()) {
                if (permission.getKey().contains("*")) {
                    String[] PermissionParts = permission.getKey().split("\\*", -1);
                    for (Permission RegisteredPermission : Bukkit.getPluginManager().getPermissions()) {
                        String PermissionName = RegisteredPermission.getName();
                        if (PermissionName.startsWith(PermissionParts[0]) && PermissionName.endsWith(PermissionParts[1])) {
                            PermissionAttachment.setPermission(PermissionName, permission.getValue());
                        }
                    }
                }
                else {
                    PermissionAttachment.setPermission(permission.getKey(), permission.getValue());
                }
            }
            for (String GroupName : PlayerConfiguration.groups) {
                GroupConfiguration group = groups.get(GroupName);
                for (Map.Entry<String, Boolean> permission : group.permissions.entrySet()) {
                    if (permission.getKey().contains("*")) {
                        String[] PermissionParts = permission.getKey().split("\\*", -1);
                        for (Permission RegisteredPermission : Bukkit.getPluginManager().getPermissions()) {
                            String PermissionName = RegisteredPermission.getName();
                            if (PermissionName.startsWith(PermissionParts[0]) && PermissionName.endsWith(PermissionParts[1])) {
                                PermissionAttachment.setPermission(PermissionName, permission.getValue());
                            }
                        }
                    }
                    else {
                        PermissionAttachment.setPermission(permission.getKey(), permission.getValue());
                    }
                }
            }
        }
        else {
            if (DefaultGroup != null) {
                GroupConfiguration group = groups.get(DefaultGroup);
                for (Map.Entry<String, Boolean> permission : group.permissions.entrySet()) {
                    if (permission.getKey().contains("*")) {
                        String[] PermissionParts = permission.getKey().split("\\*", -1);
                        for (Permission RegisteredPermission : Bukkit.getPluginManager().getPermissions()) {
                            String PermissionName = RegisteredPermission.getName();
                            if (PermissionName.startsWith(PermissionParts[0]) && PermissionName.endsWith(PermissionParts[1])) {
                                PermissionAttachment.setPermission(PermissionName, permission.getValue());
                            }
                        }
                    }
                    else {
                        PermissionAttachment.setPermission(permission.getKey(), permission.getValue());
                    }
                }
            }
        }
        PermissionAttachments.put(PlayerUUID, PermissionAttachment);
        if (UpdateString.startsWith("There is a new version available: v") && player.hasPermission("permissionguard.pg")) {
            player.sendMessage(ChatColor.YELLOW + "[Permission Guard] " + UpdateString);
        }
    }
    @EventHandler
    public void OnPlayerQuit(PlayerQuitEvent event) {
        PermissionAttachments.remove(event.getPlayer().getUniqueId());
    }
    @Override
    public void onDisable() {
        getLogger().info("Permission Guard v1.0.0 has been disabled");
    }
}