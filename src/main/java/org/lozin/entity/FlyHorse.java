package org.lozin.entity;

import net.minecraft.server.v1_12_R1.*;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.craftbukkit.v1_12_R1.entity.CraftHorse;
import org.bukkit.craftbukkit.v1_12_R1.entity.CraftSkeletonHorse;
import org.lozin.cache.EntityCache;
import org.lozin.entity.fly.FlyController;
import org.lozin.entity.manager.HorseManager;
import org.lozin.lilislib.tool.item.ItemFac;
import org.lozin.lilislib.tool.string.Logger;
import org.lozin.lilislib.tool.yaml.YamlFactory;
import org.lozin.lilislib.tool.yaml.YamlService;
import org.lozin.lilisriding.Main;
import org.lozin.utils.EntityManager;
import org.lozin.utils.Mesa;
import org.lozin.utils.Y;

import java.util.Arrays;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class FlyHorse extends FlyableEntity {
	public static final Map<UUID, Entity> entities = new ConcurrentHashMap<>();
	public static final Map<UUID, FlyController> flyControllers = new ConcurrentHashMap<>();
	
	public FlyHorse (UUID uuid) {
		ownerId = uuid;
		EntityCache.put(uuid, this);
		new YamlFactory(Main.instance, "PlayerData/" + ownerId.toString() + ".yml");
	}
	
	public static void vanish (UUID ownerId) {
		try {
			FlyableEntity._vanish(ownerId);
			if ( entities.containsKey(ownerId) && entities.get(ownerId) != null ) {
				entities.get(ownerId).getBukkitEntity().eject();
				entities.get(ownerId).die();
				entities.get(ownerId).getBukkitEntity().remove();
			}
			entities.remove(ownerId);
			EntityCache.getCache().remove(ownerId);
			if ( flyControllers.containsKey(ownerId) && flyControllers.get(ownerId) != null ) {
				flyControllers.get(ownerId).close();
				flyControllers.remove(ownerId);
			}
		}
		catch ( Exception e ) {
			e.printStackTrace();
		}
	}
	
	public static boolean notFlyHorse (UUID ownerId, UUID entityId) {
		return ! entities.containsKey(ownerId) || ! entities.get(ownerId).getUniqueID().equals(entityId);
	}
	
	
	public FlyHorse rename (String name) {
		if ( nmsEntity == null || entities.get(ownerId).dead ) {
			Mesa.send(Main.getById(ownerId), "&f无法重命名实体, 实体不存在");
			return this;
		}
		this.name = Mesa.parseColor(name);
		this.nmsEntity.setCustomName(this.name);
		this.nmsEntity.setCustomNameVisible(true);
		Mesa.send(Main.getById(ownerId), "&f实体已重命名为 " + name);
		YamlService.set(Main.instance, "PlayerData/" + ownerId + ".yml", "name", name);
		return this;
	}
	
	@Override
	public void summon (Location location, String type) throws Exception {
		
		if ( entities.containsKey(ownerId) ) {
			Entity entity = entities.get(ownerId);
			if ( entity.isAlive() ) {
				entity.die();
			}
			entities.remove(ownerId);
		}
		
		if ( ! EntityManager.containsType(type) ) {
			Logger.log("&c[ERROR] &f实体类型不存在 → &d" + type.toUpperCase());
			return;
		}
		
		nmsEntity = formVirtualEntity(location, type);
		setOptions();
		world.addEntity(nmsEntity);
		entities.put(ownerId, nmsEntity);
		if ( flyControllers.get(ownerId) != null ) {
			flyControllers.get(ownerId).close();
		}
		flyControllers.put(ownerId, new FlyController((EntityInsentient) nmsEntity, Main.getById(ownerId)));
		Mesa.send(Main.getById(ownerId), "&f已召唤坐骑至身边");
		HorseManager.put(nmsEntity.getUniqueID());
	}
	
	@Override
	public void setOptions () {
		String name = Y.getString("PlayerData/" + ownerId.toString() + ".yml", "name");
		nmsEntity.setCustomName(name == null || name.isEmpty() ? Main.getById(ownerId).getDisplayName() + " 的马" : Mesa.parseColor(name));
		nmsEntity.setCustomNameVisible(true);
		EntityHorseAbstract horse = (EntityHorseAbstract) nmsEntity;
		horse.setTamed(true);
		horse.setOwnerUUID(ownerId);
		horse.setTemper(100);
		horse.persistent = false;
		horse.expToDrop = 0;
		horse.deathTicks = 0;
		horse.setNoAI(true);
		horse.setInvulnerable(true);
		horse.getAttributeInstance(GenericAttributes.maxHealth).setValue(100.0f);
		horse.setHealth(100.0f);
		double velocity = Y.getNum("config.yml", "基础.移动速度") == null ? 0.32D : (Double) Y.getNum("config.yml", "基础.移动速度");
		horse.getAttributeInstance(GenericAttributes.MOVEMENT_SPEED).setValue(velocity);
		applySaddle();
	}
	
	public void applySaddle () {
		applySaddle(nmsEntity);
	}
	
	public static void applySaddle (Entity nmsEntity) {
		if ( ! (nmsEntity instanceof EntityHorse) && ! (nmsEntity instanceof EntityHorseSkeleton) ) return;
		ItemFac itemFac = new ItemFac().setName("&a超级马鞍").setLore(Arrays.asList("&7抓好了, 接下来是飞行时间!"));
		itemFac.material = Material.SADDLE;
		org.bukkit.inventory.ItemStack saddle = itemFac.toItem();
		if ( nmsEntity instanceof EntityHorse ) {
			((CraftHorse) nmsEntity.getBukkitEntity()).getInventory().setSaddle(saddle);
		}
		else if ( nmsEntity instanceof EntityHorseSkeleton ) {
			((CraftSkeletonHorse) nmsEntity.getBukkitEntity()).getInventory().setSaddle(saddle);
		}
	}
	
	@Override
	public void die () {
		nmsEntity.die();
	}
	
	
}
