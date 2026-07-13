package dev.vatsenator.pd;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.permissions.PermissionAttachment;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.StringUtil;

import java.util.*;

public final class BukkitPluginLoader extends JavaPlugin implements Listener {

     void reload() {
         PERMISSION_ATTACHMENT_MAP.clear();

         reloadConfig();

         List<String> nl = getConfig().getStringList("disabled-permissions");


         List<String> FOR_REMOVAL = new ArrayList<>();
         // to be added
         List<String> FOR_ADDITION = new ArrayList<>();

         for (String item : DISABLED_PERMISSIONS) {
             if (!nl.contains(item)) {
                 FOR_REMOVAL.add(item);
             }
         }

         for (String item : nl) {
             if (!DISABLED_PERMISSIONS.contains(item)) {
                 FOR_ADDITION.add(item);
             }
         }

         for(Player p : Bukkit.getOnlinePlayers()) {

             PermissionAttachment attachment = p.addAttachment(this);
             PERMISSION_ATTACHMENT_MAP.put(p.getName(), attachment);
             for (String permission : FOR_REMOVAL) {
                 attachment.unsetPermission(permission);
             }
             for (String permission : FOR_ADDITION) {
                 attachment.setPermission(permission, false);
             }
         }

         DISABLED_PERMISSIONS = nl;
    }

    private List<String> DISABLED_PERMISSIONS;

    @Override
    public void onEnable() {
        // Plugin startup logic

        saveDefaultConfig();

        FileConfiguration config = getConfig();

        DISABLED_PERMISSIONS = config.getStringList("disabled-permissions");

        PluginCommand pd_pc = getCommand("pd");

        if(!DISABLED_PERMISSIONS.isEmpty() && pd_pc!=null) {

            pd_pc.setExecutor(this);
            pd_pc.setTabCompleter(this);

            Bukkit.getPluginManager().registerEvents(this, this);

        }

        COMPLETIONS.add("reload");
        COMPLETIONS.add("list");

        getLogger().info("PermissionDisabler loaded successfully.");

    }

    private static final Map<String, PermissionAttachment> PERMISSION_ATTACHMENT_MAP = new HashMap<>(50);

    @EventHandler
    void handleJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        PermissionAttachment attachment = player.addAttachment(this);
        for (String permission : DISABLED_PERMISSIONS) {
            attachment.setPermission(permission, false);
        }
        PERMISSION_ATTACHMENT_MAP.put(player.getName(), attachment);
    }

    @EventHandler
    void handleLeave(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        PermissionAttachment attachment = PERMISSION_ATTACHMENT_MAP.get(player.getName());
        for (String permission : DISABLED_PERMISSIONS) {
            attachment.unsetPermission(permission);
        }
        PERMISSION_ATTACHMENT_MAP.remove(event.getPlayer().getName());
    }

    private final String INCORRECT_USAGE_MESSAGE = ChatColor.translateAlternateColorCodes('&',
            "&cIncorrect usage! Use /<command> to see usage"
            );

    private final String USAGE_MESSAGE = ChatColor.translateAlternateColorCodes('&',
            new StringBuilder("&c")
                    .append(getName()).append("&a version &c").append(getDescription().getVersion())
                    .append("&r\n&c/<command> reload &f- &areload disabled permissions from config")
                    .append("&r\n&c/<command> list &f- &aget a list of disabled permissions")
                    .toString()
            );

    private final String RELOADED_MESSAGE = ChatColor.translateAlternateColorCodes('&',
            "&aDisabled permissions reloaded in &c<time>&ams");

    private final String DISABLED_PERMISSIONS_LIST = ChatColor.translateAlternateColorCodes('&',
            "&aDisabled permissions are: ");

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if(args.length==0) {
            sender.sendMessage(USAGE_MESSAGE.replace("<command>", label));
            return true;
        } else if (args.length==1) {
            String subCommand = args[0].toLowerCase();
            if(!COMPLETIONS.contains(subCommand)) {
                sender.sendMessage(INCORRECT_USAGE_MESSAGE.replace("<command>", label));
                return true;
            }
            else if(subCommand.equals("reload")) {
                long reloadStartTime = System.currentTimeMillis();
                reload();
                sender.sendMessage(RELOADED_MESSAGE.replace("<time>", String.valueOf(System.currentTimeMillis()-reloadStartTime)));
            }
            else if (subCommand.equals("list")) {
                sender.sendMessage(DISABLED_PERMISSIONS_LIST);
                sender.sendMessage(Arrays.toString(DISABLED_PERMISSIONS.toArray()));
            }
        } else {
            sender.sendMessage(INCORRECT_USAGE_MESSAGE.replace("<command>", label));
        }
        return true;
    }

    private static final List<String> COMPLETIONS = new ArrayList<>();

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length != 1) {
            return Collections.emptyList();
        }
        List<String> completions = new ArrayList<>();
        StringUtil.copyPartialMatches(args[0], COMPLETIONS, completions);
        return completions;
    }
}
