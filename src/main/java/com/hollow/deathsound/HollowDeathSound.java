package com.hollow.deathsound;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.SoundCategory;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

public final class HollowDeathSound extends JavaPlugin implements Listener {

    /** Minecraft'in kendi Warden olum sesi (kaynak paketi gerekmez). */
    private static final String SOUND = "entity.warden.death";

    @Override
    public void onEnable() {
        saveDefaultConfig();
        Bukkit.getPluginManager().registerEvents(this, this);
        getLogger().info("HollowDeathSound aktif (Warden olum sesi).");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(EntityDeathEvent e) {
        // PlayerDeathEvent de EntityDeathEvent'tir; oyuncu tipli botlar (Carpet fake player, Citizens NPC) da Player'dir.
        if (!(e.getEntity() instanceof Player dead)) return;
        boolean bot = isBot(dead);
        if (bot && !getConfig().getBoolean("play-for-bots", true)) return;
        if (!bot && !getConfig().getBoolean("play-for-players", true)) return;
        playDeathSound(dead.getLocation());
    }

    private boolean isBot(Player p) {
        return p.hasMetadata("NPC") || !p.isConnected() || Bukkit.getPlayer(p.getUniqueId()) != p;
    }

    private void playDeathSound(Location at) {
        boolean global = getConfig().getString("mode", "GLOBAL").equalsIgnoreCase("GLOBAL");
        double radius = getConfig().getDouble("nearby-radius", 48);
        float volume = (float) getConfig().getDouble("volume", 1.0);
        float pitch = (float) getConfig().getDouble("pitch", 1.0);
        for (Player listener : Bukkit.getOnlinePlayers()) {
            if (global) {
                listener.playSound(listener.getLocation(), SOUND, SoundCategory.PLAYERS, volume, pitch);
            } else if (listener.getWorld().equals(at.getWorld())
                    && listener.getLocation().distanceSquared(at) <= radius * radius) {
                listener.playSound(at, SOUND, SoundCategory.PLAYERS, volume, pitch);
            }
        }
    }

    private Component msg(String key) {
        return LegacyComponentSerializer.legacyAmpersand().deserialize(getConfig().getString("messages." + key, key));
    }

    @Override
    public boolean onCommand(CommandSender s, Command c, String label, String[] a) {
        if (!s.hasPermission("hollowdeathsound.admin")) {
            s.sendMessage(msg("no-permission"));
            return true;
        }
        if (a.length == 0) {
            s.sendMessage(msg("usage"));
            return true;
        }
        switch (a[0].toLowerCase()) {
            case "reload" -> {
                reloadConfig();
                s.sendMessage(msg("reloaded"));
            }
            case "test" -> {
                if (s instanceof Player p) {
                    s.sendMessage(msg("test"));
                    p.playSound(p.getLocation(), SOUND, SoundCategory.PLAYERS,
                            (float) getConfig().getDouble("volume", 1.0), (float) getConfig().getDouble("pitch", 1.0));
                }
            }
            default -> s.sendMessage(msg("usage"));
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command c, String l, String[] a) {
        return a.length == 1 ? List.of("reload", "test") : List.of();
    }
}
