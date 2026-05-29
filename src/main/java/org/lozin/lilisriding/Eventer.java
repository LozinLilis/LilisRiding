package org.lozin.lilisriding;

import net.minecraft.server.v1_12_R1.EntityHorseAbstract;
import net.minecraft.server.v1_12_R1.EntityInsentient;
import org.bukkit.Material;
import org.bukkit.craftbukkit.v1_12_R1.entity.CraftAbstractHorse;
import org.bukkit.craftbukkit.v1_12_R1.entity.CraftEntity;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.lozin.cache.EntityCache;
import org.lozin.entity.FlyHorse;
import org.lozin.entity.fly.FlyController;
import org.lozin.lilisriding.event.UiEve;
import org.lozin.ui.UiFactory;
import org.lozin.utils.Mesa;
import org.spigotmc.event.entity.EntityDismountEvent;
import org.spigotmc.event.entity.EntityMountEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class Eventer implements Listener {
	public static final Map<UUID, Boolean> flightPermMap = new ConcurrentHashMap<>();
	public static String fly_perm;
	public static Map<UUID, UiEve> uiEvents = new ConcurrentHashMap<>();
	
	public static void conFly (Player player) {
		if ( ! s_p_c_f(player) ) {
			player.setAllowFlight(false);
			player.setFlying(false);
		}
	}
	
	public static boolean s_p_c_f (Player player) {
		//player.sendTitle(fly_perm, String.valueOf(player.hasPermission(fly_perm)) + " " + (player.getAllowFlight() ? "能" : "不能") + "飞");
		return player.hasPermission(fly_perm);
	}
	
	@EventHandler
	public void onPlayerLeave (PlayerQuitEvent e) throws Exception {
		FlyHorse.vanish(e.getPlayer().getUniqueId());
		FlyController.off(e.getPlayer());
	}
	
	@EventHandler
	public void onPlayerDeath (PlayerDeathEvent e) throws Exception {
		FlyHorse.vanish(e.getEntity().getUniqueId());
		FlyController.off(e.getEntity());
	}
	
	@EventHandler
	public void onPlayerMount (EntityMountEvent e) {
		Entity entity = e.getEntity();
		if ( ! entity.getType().equals(EntityType.PLAYER) ) return;
		Player player = (Player) entity;
		net.minecraft.server.v1_12_R1.Entity nmsEntity = ((CraftEntity) e.getMount()).getHandle();
		if ( FlyHorse.notFlyHorse(player.getUniqueId(), nmsEntity.getUniqueID()) ) return;
		player.setAllowFlight(true);
		if ( FlyHorse.flyControllers.get(player.getUniqueId()) != null ) FlyController.off(player);
		else FlyHorse.flyControllers.put(player.getUniqueId(), new FlyController((EntityInsentient) nmsEntity, player));
	}
	
	@EventHandler
	public void onPlayerDismount (EntityDismountEvent e) throws Exception {
		Entity entity = e.getEntity();
		if ( ! entity.getType().equals(EntityType.PLAYER) ) return;
		Player player = (Player) entity;
		net.minecraft.server.v1_12_R1.Entity nmsEntity = ((CraftEntity) e.getDismounted()).getHandle();
		if ( nmsEntity == null ) return;
		if ( FlyHorse.entities.get(player.getUniqueId()) == null ) return;
		if ( nmsEntity.getUniqueID() != FlyHorse.entities.get(player.getUniqueId()).getUniqueID() ) return;
		FlyController.off(player);
		if ( ! s_p_c_f(player) ) {
			player.setAllowFlight(false);
		}
		FlyHorse.flyControllers.get(player.getUniqueId()).close();
	}
	
	@EventHandler
	public void onPlayerClickInventory (InventoryClickEvent e) {
		Player player = (Player) e.getWhoClicked();
		if ( ! FlyHorse.entities.containsKey(player.getUniqueId()) ) return;
		if ( e.getClickedInventory() == null ) return;
		InventoryHolder holder = e.getClickedInventory().getHolder();
		if ( ! (holder instanceof Horse) && ! (holder instanceof SkeletonHorse) ) return;
		EntityHorseAbstract horse = ((CraftAbstractHorse) holder).getHandle();
		if ( FlyHorse.notFlyHorse(player.getUniqueId(), horse.getUniqueID()) ) return;
		e.setCancelled(true);
	}
	
	@EventHandler
	public void onHorseDeath (EntityDeathEvent e) throws Exception {
		Entity entity = e.getEntity();
		if ( ! (entity instanceof Horse) && ! (entity instanceof SkeletonHorse) ) return;
		EntityHorseAbstract horse = ((CraftAbstractHorse) entity).getHandle();
		UUID ownerId = horse.getOwnerUUID();
		if ( ownerId == null ) return;
		if ( FlyHorse.entities.get(ownerId) == null ) return;
		if ( ! FlyHorse.entities.get(ownerId).getUniqueID().equals(horse.getUniqueID()) ) return;
		CraftAbstractHorse bukkitEntity = (CraftAbstractHorse) horse.getBukkitEntity();
		bukkitEntity.getInventory().clear();
		bukkitEntity.eject();
		e.setDroppedExp(0);
		e.getDrops().clear();
		FlyHorse.vanish(horse.getUniqueID());
	}
	
	@EventHandler
	public void onPlayerToggleFly (PlayerToggleFlightEvent e) {
		Player player = e.getPlayer();
		Entity entity = player.getVehicle();
		if ( entity == null ) return;
		if ( ! (entity instanceof Horse) && ! (entity instanceof SkeletonHorse) ) return;
		EntityHorseAbstract horse = ((CraftAbstractHorse) entity).getHandle();
		if ( FlyHorse.notFlyHorse(player.getUniqueId(), horse.getUniqueID()) ) return;
		FlyController flyController = FlyHorse.flyControllers.get(player.getUniqueId());
		if ( flyController == null ) return;
		if ( ! flyController.flyingMode ) {
			flyController.flyingMode = true;
			flyController.willLanding = true;
			((CraftAbstractHorse) entity).getInventory().setSaddle(new ItemStack(Material.AIR));
			Mesa.send(player, "&f已开启飞行模式");
			entity.setGravity(false);
			entity.setSilent(true);
		}
		else {
			flyController.flyingMode = false;
			flyController.willLanding = false;
			FlyHorse f = (FlyHorse) EntityCache.get(player.getUniqueId());
			f.applySaddle();
			Mesa.send(player, "&f已关闭飞行模式");
			entity.setGravity(true);
			entity.setSilent(false);
			player.setInvulnerable(false);
		}
	}
	
	@EventHandler
	public void onPlayerClick (InventoryClickEvent e) {
		Player player = (Player) e.getWhoClicked();
		UiEve uiEve = new UiEve(UiFactory.getFac(player), e);
		uiEve.call().handle();
		uiEvents.put(player.getUniqueId(), uiEve);
	}
	
	@EventHandler
	public void onUiClose (InventoryCloseEvent e) {
		Player player = (Player) e.getPlayer();
		UiFactory uiFac = UiFactory.getFac(player);
		if ( uiFac != null ) {
			UiFactory.vanish(player);
		}
	}
}
