package org.lozin.lilisriding.tab;

import org.bukkit.command.TabCompleter;
import org.lozin.lilisriding.tab.flyhorse.T_Summon;
import org.lozin.lilisriding.tab.flyhorse.T_Top;

import java.util.List;

public class Tabs implements TabCompleter {
	@Override
	public List<String> onTabComplete (org.bukkit.command.CommandSender sender, org.bukkit.command.Command command, String alias, String[] args) {
		if ( command.getName().equalsIgnoreCase("fly_horse") && sender.isOp() ) {
			if ( T_Top.can(args) ) return T_Top.run(args);
			if ( T_Summon.can(args) ) return T_Summon.run(args);
		}
		return null;
	}
}
