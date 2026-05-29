package org.lozin.cache;

import lombok.Getter;
import org.lozin.entity.FlyHorse;
import org.lozin.entity.FlyableEntity;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class EntityCache {
	@Getter
	protected static final Map<UUID, FlyableEntity> cache = new ConcurrentHashMap<>();
	
	public static FlyableEntity get (UUID uuid) {
		return cache.containsKey(uuid) ? cache.get(uuid) : new FlyHorse(uuid);
	}
	
	public static void put (UUID uuid, FlyableEntity entity) {
		cache.put(uuid, entity);
	}
	
}
