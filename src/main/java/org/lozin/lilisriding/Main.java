package org.lozin.lilisriding;

import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.ProtocolManager;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.lozin.entity.manager.HorseManager;
import org.lozin.lilislib.tool.string.Logger;
import org.lozin.lilislib.tool.yaml.YamlFactory;
import org.lozin.lilislib.tool.yaml.YamlService;
import org.lozin.lilisriding.command.Commands;
import org.lozin.lilisriding.event.UiEve;
import org.lozin.lilisriding.tab.Tabs;
import org.lozin.ui.UiFactory;
import org.lozin.utils.Mesa;
import org.lozin.utils.Y;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Getter
public final class Main extends JavaPlugin {
	public static Main instance;
	
	public static Player getById (UUID uuid) {
		return Bukkit.getServer().getPlayer(uuid);
	}
	
	@Override
	public void onEnable () {
		registerHandlers();
		instance = this;
		saveResource("PlayerData/", false);
		HorseManager.init();
		saveDefaultConfig();
		loadFlyPerm();
		ProtocolManager m = ProtocolLibrary.getProtocolManager();
		HorseManager.killAll();
		Mesa.prefix = YamlService.getString(this, "config.yml", "prefix");
	}
	
	private void registerHandlers () {
		getCommand("fly_horse").setExecutor(new Commands());
		getCommand("fly_horse").setTabCompleter(new Tabs());
		Bukkit.getPluginManager().registerEvents(new Eventer(), this);
		Bukkit.getPluginManager().registerEvents(new UiEve.TalkListener(), this);
	}
	
	public static void loadFlyPerm () {
		String fly_perm = Y.getString("config.yml", "fly_perm");
		if ( fly_perm != null ) {
			Eventer.fly_perm = fly_perm;
		}
		else {
			Eventer.fly_perm = "lilis.riding.persist_fly";
		}
	}
	
	@Override
	public void onDisable () {
		Bukkit.getOnlinePlayers().forEach(p -> {
			UiFactory.enhancedVanish(p);
			Eventer.conFly(p);
		});
		YamlFactory.clearCache(this, null);
		List<String> horsesId = (List<String>) YamlService.getList(Main.instance, "lib.yml", "horses");
		for ( World world : Main.instance.getServer().getWorlds() ) {
			world.getEntities().forEach(e -> {
				if ( horsesId.contains(e.getUniqueId().toString()) ) {
					if ( ! e.isDead() ) {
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
	}
}
