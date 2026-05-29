package org.lozin.lilisriding.command.flyhorse;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.lozin.entity.FlyHorse;
import org.lozin.lilislib.tool.string.Logger;
import org.lozin.lilislib.tool.yaml.YamlFactory;
import org.lozin.lilislib.tool.yaml.YamlService;
import org.lozin.lilisriding.Eventer;
import org.lozin.lilisriding.Main;
import org.lozin.ui.UiFactory;
import org.lozin.utils.Mesa;

import java.util.ArrayList;
import java.util.List;

public class C_Reload {
	public static boolean run (String[] args, org.bukkit.command.CommandSender sender) throws Exception {
		if ( ! can(args) ) return false;
		long start = System.currentTimeMillis();
		Main.instance.reloadConfig();
		Bukkit.getOnlinePlayers().forEach(UiFactory::enhancedVanish);
		YamlFactory.clearCache(Main.instance, null);
		Main.loadFlyPerm();
		Mesa.prefix = YamlService.getString(Main.instance, "config.yml", "prefix");
		List<String> horsesId = (List<String>) YamlService.getList(Main.instance, "lib.yml", "horses");
		for ( World world : Main.instance.getServer().getWorlds() ) {
			world.getEntities().forEach(e -> {
				if ( horsesId.contains(e.getUniqueId().toString()) ) {
					if ( ! e.isDead() ) {
						e.eject();
						e.remove();
						Logger.log("&a[INFO] &f已清除 " + e.getType().name() + " -> &d" + e.getUniqueId().toString());
					}
				}
			});
		}
		YamlService.set(Main.instance, "lib.yml", "horses", new ArrayList<>());
		Eventer.flightPermMap.forEach((uuid, allowFlight) -> {
			Player player = Bukkit.getPlayer(uuid);
			player.setAllowFlight(allowFlight);
		});
		for ( Player player : Bukkit.getOnlinePlayers() ) {
			if ( FlyHorse.flyControllers.containsKey(player.getUniqueId()) ) {
				FlyHorse.flyControllers.get(player.getUniqueId()).close();
			}
		}
		Mesa.send(sender, "&f重载已完成 &8(" + (System.currentTimeMillis() - start) + "ms)");
		return true;
	}
	
	private static boolean can (String[] args) {
		return args.length == 1 && args[0].equalsIgnoreCase("reload");
	}
}
