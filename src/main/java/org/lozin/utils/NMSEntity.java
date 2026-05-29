package org.lozin.utils;

import lombok.Getter;
import org.bukkit.entity.EntityType;

@Getter
public enum NMSEntity {
	HORSE(NMSUtils.getNMSClass("EntityHorse")),
	SKELETON_HORSE(NMSUtils.getNMSClass("EntityHorseSkeleton")),
	;
	
	private final Class<?> entityClass;
	NMSEntity (Class<?> entityClass) {
		this.entityClass = entityClass;
	}
	public static NMSEntity getByName(String name){
		for (NMSEntity entity : NMSEntity.values()) {
			if (entity.name().equals(name.toUpperCase())) {
				return entity;
			}
		}
		return null;
	}
	public static NMSEntity getByEntityType(EntityType type){
		for (NMSEntity entity : NMSEntity.values()) {
			if ( entity.name().equalsIgnoreCase(type.name())){
				return entity;
			}
		}
		return null;
	}
}
