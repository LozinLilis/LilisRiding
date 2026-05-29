package org.lozin.lilisriding.command.flyhorse;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.lozin.entity.FlyHorse;
import org.lozin.lilislib.tool.string.Mesa;

public class C_Vanish {
	public static boolean run (String[] args, CommandSender sender) throws Exception {
		if ( ! can(args) || ! (sender instanceof Player) ) return false;
		Player player = (Player) sender;
		if ( ! FlyHorse.entities.containsKey(player.getUniqueId()) || FlyHorse.entities.get(player.getUniqueId()).dead ) {
			Mesa.send(player, "&f你还未召出坐骑 或 坐骑不存在");
			return true;
		}
		FlyHorse.vanish(player.getUniqueId());
		Mesa.send(player, "&f已召回坐骑");
		return true;
	}
	
	public static boolean can (String[] args) {
		return args.length == 1 && args[0].equals("vanish");
	}
}
