package org.lozin.lilisriding.command.flyhorse;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.lozin.cache.EntityCache;
import org.lozin.entity.FlyHorse;
import org.lozin.lilislib.tool.string.Mesa;


public class C_Summon {
	public static boolean run (String[] args, CommandSender sender) throws Exception {
		if ( ! can(args) ) return false;
		if ( args.length == 3 ) {
			String name = args[2];
			Player player = Bukkit.getPlayer(name);
			if ( player == null ) {
				Mesa.send(sender, "&7玩家 &f" + name + " &7不存在！");
				return false;
			}
			summon(player, args[1]);
		}
		else if ( args.length == 2 ) {
			summon((Player) sender, args[1]);
		}
		return true;
	}
	
	private static boolean can (String[] args) {
		return args.length >= 2 && args[0].equals("summon");
	}
	
	private static void summon (Player player, String type) throws Exception {
		Location loc = player.getLocation();
		FlyHorse horse = (FlyHorse) EntityCache.get(player.getUniqueId());
		horse.summon(loc, type);
	}
}
