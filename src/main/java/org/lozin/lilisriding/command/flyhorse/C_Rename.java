package org.lozin.lilisriding.command.flyhorse;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.lozin.cache.EntityCache;
import org.lozin.entity.FlyHorse;

import java.util.Arrays;

public class C_Rename {
	public static boolean run (String[] args, CommandSender sender) {
		if ( ! can(args) || ! (sender instanceof Player) ) return false;
		Player player = (Player) sender;
		FlyHorse horse = (FlyHorse) EntityCache.get(player.getUniqueId());
		horse.setOwnerId(player.getUniqueId());
		horse.rename(Arrays.stream(args).skip(1).reduce((a, b) -> a + " " + b).orElse(player.getName() + " 的马"));
		return true;
	}
	
	private static boolean can (String[] args) {
		return args.length >= 2 && args[0].equals("rename");
	}
}
