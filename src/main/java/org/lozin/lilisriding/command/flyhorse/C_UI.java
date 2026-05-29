package org.lozin.lilisriding.command.flyhorse;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.lozin.ui.UiFactory;

public class C_UI {
	public static boolean run (String[] args, CommandSender sender) {
		if ( ! can(args) ) return false;
		if ( ! (sender instanceof Player) ) return false;
		Player player = (Player) sender;
		UiFactory f = UiFactory.getFac(player).insertButtons();
		player.openInventory(f.inv);
		return true;
	}
	
	private static boolean can (String[] args) {
		return args.length == 1 && args[0].equals("ui");
	}
}
