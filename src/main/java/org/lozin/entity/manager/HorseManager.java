package org.lozin.entity.manager;

import org.bukkit.World;
import org.lozin.lilislib.tool.string.Logger;
import org.lozin.lilislib.tool.yaml.YamlService;
import org.lozin.lilisriding.Main;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class HorseManager {
	public static void init () {
		Main.instance.saveResource("lib.yml", false);
	}
	
	public static void put (UUID uuid) {
		List<String> horsesId = (List<String>) YamlService.getList(Main.instance, "lib.yml", "horses");
		synchronized ( horsesId ) {
			horsesId.add(uuid.toString());
			YamlService.set(Main.instance, "lib.yml", "horses", horsesId);
		}
	}
	
	public static void killAll () {
		List<String> horsesId = (List<String>) YamlService.getList(Main.instance, "lib.yml", "horses");
		for ( World world : Main.instance.getServer().getWorlds() ) {
			world.getEntities().forEach(e -> {
				if ( horsesId.contains(e.getUniqueId().toString()) ) {
					try {
						e.eject();
						e.remove();
						Logger.log("&a[INFO] &f已清除 " + e.getType().name() + " -> &d" + e.getUniqueId().toString());
					}
					catch ( Exception ex ) {
						Logger.log("&c[ERROR] &f清除 " + e.getType().name() + " -> &d" + e.getUniqueId().toString() + " 时出错 : " + ex.getMessage());
					}
				}
			});
		}
		YamlService.set(Main.instance, "lib.yml", "horses", new ArrayList<>());
	}
}
