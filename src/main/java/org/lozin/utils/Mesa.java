package org.lozin.utils;

import org.bukkit.command.CommandSender;

import java.util.List;

public class Mesa {
	
	public static String prefix;
	
	public static <T extends CommandSender, Player, ConsoleSender> void send (T p, List<String> str) {
		for ( String s : str ) {
			send(p, s);
		}
	}
	
	public static <T extends CommandSender, Player, ConsoleSender> void send (T p, String str) {
		org.lozin.lilislib.tool.string.Mesa.send(p, prefix + str);
	}
	
	public static <T extends CommandSender, Player, ConsoleSender> void send (T p, String[] str) {
		for ( String s : str ) {
			send(p, s);
		}
	}
	
	public static String parseColor (String str) {
		return str.replaceAll("&", "§").replaceAll("§§", "&");
	}
}
