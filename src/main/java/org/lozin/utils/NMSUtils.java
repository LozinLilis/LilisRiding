package org.lozin.utils;

import org.bukkit.Bukkit;
import org.lozin.lilislib.tool.string.Logger;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

public class NMSUtils {
	private static final String version;
	private static final String nmsPackage;
	
	static {
		version = Bukkit.getServer().getClass().getPackage().getName().split("\\.")[3];
		nmsPackage = "net.minecraft.server." + version;
	}
	public static Class<?> getNMSClass(String clsName){
		try {
			return Class.forName(nmsPackage + "." + clsName);
		} catch (ClassNotFoundException e) {
			Logger.log("&c[ERROR] &f获取NMS包体失败 -> &d" + clsName + "&f : " + e.getMessage());
			return null;
		}
	}
	public static Class<?> getCraftBukkitClass(String className) {
		try {
			return Class.forName("org.bukkit.craftbukkit." + version + "." + className);
		} catch (ClassNotFoundException e) {
			Logger.log("&c[ERROR] &f获取CraftBukkit包体失败 -> &d" + className + "&f : " + e.getMessage());
			return null;
		}
	}
	// 设置字段的值
	public static void setFieldValue(Object object, String fieldName, Object value) {
		try {
			Field field = object.getClass().getDeclaredField(fieldName);
			field.setAccessible(true);
			field.set(object, value);
		} catch (NoSuchFieldException | IllegalAccessException e) {
			e.printStackTrace();
		}
	}
	
	// 调用方法
	public static Object invokeMethod(Object object, String methodName, Class<?>[] paramTypes, Object... args) {
		try {
			Method method = object.getClass().getDeclaredMethod(methodName, paramTypes);
			method.setAccessible(true);
			return method.invoke(object, args);
		} catch (NoSuchMethodException | IllegalAccessException | InvocationTargetException e) {
			e.printStackTrace();
			return null;
		}
	}
	
	// 调用静态方法
	public static Object invokeStaticMethod(Class<?> clazz, String methodName, Class<?>[] paramTypes, Object... args) {
		try {
			Method method = clazz.getDeclaredMethod(methodName, paramTypes);
			method.setAccessible(true);
			return method.invoke(null, args);
		} catch ( NoSuchMethodException | IllegalAccessException | InvocationTargetException e) {
			e.printStackTrace();
			return null;
		}
	}
	
	// 创建新实例
	public static Object newInstance(Class<?> clazz, Class<?>[] paramTypes, Object... args) {
		try {
			Constructor<?> constructor = clazz.getConstructor(paramTypes);
			return constructor.newInstance(args);
		} catch (NoSuchMethodException | InstantiationException | IllegalAccessException | InvocationTargetException e) {
			e.printStackTrace();
			return null;
		}
	}
}
