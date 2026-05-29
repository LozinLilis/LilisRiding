package org.lozin.entity;

import lombok.Getter;
import lombok.Setter;
import net.minecraft.server.v1_12_R1.Entity;
import net.minecraft.server.v1_12_R1.EntityHorse;
import net.minecraft.server.v1_12_R1.EntityHorseSkeleton;
import net.minecraft.server.v1_12_R1.World;
import org.bukkit.Location;
import org.bukkit.craftbukkit.v1_12_R1.CraftWorld;
import org.bukkit.entity.EntityType;
import org.lozin.cache.EntityCache;
import org.lozin.lilislib.tool.string.Logger;
import org.lozin.lilislib.tool.string.Mesa;
import org.lozin.lilislib.tool.yaml.YamlService;
import org.lozin.lilisriding.Main;
import org.lozin.utils.EntityManager;

import java.util.UUID;

@Getter
@Setter
public abstract class FlyableEntity {
	protected UUID uuid;
	protected Location location;
	protected World world;
	protected Entity nmsEntity;
	protected UUID ownerId;
	protected Float flySpeed;
	protected Float runSpeed;
	protected Float jumpForce;
	protected String id;
	protected String race;
	protected String name;
	protected String desc;
	
	public FlyableEntity () {}
	
	public static void _vanish (UUID ownerId) {
		if ( EntityCache.getCache() == null || EntityCache.getCache().isEmpty() ) return;
		if ( EntityCache.getCache().containsKey(ownerId) ) {
			EntityCache.get(ownerId).getNmsEntity().getBukkitEntity().eject();
			EntityCache.get(ownerId).getNmsEntity().die();
			EntityCache.getCache().remove(ownerId);
		}
	}
	
	public abstract void summon (Location location, String type) throws Exception;
	
	public abstract void die ();
	
	public Entity formVirtualEntity (Location loc, String type) {
		this.location = loc.add(0.2, 0.2, 0.2);
		EntityType et = EntityManager.getEntityType(type);
		if ( et == null ) {
			Logger.log("&c[ERROR] &f实体类型不存在 → &d" + type.toUpperCase());
			return null;
		}
		try {
			CraftWorld cw = (CraftWorld) location.getWorld();
			this.world = cw.getHandle();
			Entity entity = newNmsEntity(et);
			entity.setLocation(location.getX(), location.getY(), location.getZ(), location.getYaw(), location.getPitch());
			return entity;
		}
		catch ( Exception e ) {
			Logger.log("&c[ERROR] &f无法创建实体 → &d" + type.toUpperCase() + "&f : " + e.getMessage());
			return null;
		}
	}
	
	public Entity newNmsEntity (EntityType type) {
		try {
			switch ( type ) {
				case SKELETON_HORSE:
				default:
					return new EntityHorseSkeleton(world);
				case HORSE:
					return new EntityHorse(world);
			}
		}
		catch ( Exception e ) {
			return new EntityHorseSkeleton(world);
		}
	}
	
	public abstract void setOptions ();
	
	public FlyableEntity rename (String name) {
		if ( nmsEntity == null ) {
			Mesa.send(Main.getById(ownerId), "&c[ERROR] &f无法重命名实体&f : " + "实体数据不存在");
			return this;
		}
		this.name = Mesa.parseColor(name);
		this.nmsEntity.setCustomName(this.name);
		this.nmsEntity.setCustomNameVisible(true);
		Mesa.send(Main.getById(ownerId), "&a[SUCCESS] &f实体已重命名为 " + name);
		YamlService.set(Main.instance, "PlayerData/" + ownerId + ".yml", "name", name);
		return this;
	}
}
