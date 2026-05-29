package org.lozin.lilisriding.command;

import org.bukkit.command.CommandExecutor;
import org.lozin.lilisriding.command.flyhorse.*;

public class Commands implements CommandExecutor {
	@Override
	public boolean onCommand (org.bukkit.command.CommandSender sender, org.bukkit.command.Command command, String label, String[] args) {
		if ( command.getName().equalsIgnoreCase("fly_horse") && sender.isOp() ) {
			
			
			try {
				if ( C_Summon.run(args, sender) ) return true;
				if ( C_Rename.run(args, sender) ) return true;
				if ( C_Vanish.run(args, sender) ) return true;
				if ( C_UI.run(args, sender) ) return true;
				if ( C_Reload.run(args, sender) ) return true;
			}
			catch ( Exception e ) {
				throw new RuntimeException(e);
			}
			
		}
		return false;
	}
}
