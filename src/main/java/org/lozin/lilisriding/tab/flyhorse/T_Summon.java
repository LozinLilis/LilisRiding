package org.lozin.lilisriding.tab.flyhorse;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class T_Summon {
	public static boolean can (String[] args) {
		return args.length >= 2 && args[0].equals("summon");
	}
	
	public static List<String> run (String[] args) {
		if ( args.length == 2 ) {
			List<String> list = new ArrayList<>();
			list.add("horse");
			list.add("skeleton_horse");
			return list;
		}
		if ( args.length == 3 )
			return Bukkit.getOnlinePlayers().stream().map(Player::getDisplayName).collect(Collectors.toList());
		return new ArrayList<>();
	}
	
}
