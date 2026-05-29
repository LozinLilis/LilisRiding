package org.lozin.utils;

import org.bukkit.entity.EntityType;

import java.util.Optional;

public class EntityManager {
	public static boolean containsType(String type){
		return getEntityType(type) != null;
	}

	public static EntityType getEntityType(String type){
		for (EntityType entityType : EntityType.values()) {
			if (entityType.name().equalsIgnoreCase(type)) {
				return entityType;
			}
		}
		return null;
	}
	public static Object newNMSEntity(EntityType type){
		return Optional.ofNullable(NMSEntity.getByEntityType(type)).map(NMSEntity::getEntityClass).orElse(null);
	}
}
