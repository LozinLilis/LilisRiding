package org.lozin.utils;

import org.lozin.lilislib.tool.yaml.YamlService;
import org.lozin.lilisriding.Main;

import java.util.List;
import java.util.Map;

public class Y {
	public static Object get (String relativePath, String path) {
		return YamlService.get(Main.instance, relativePath, path);
	}
	
	public static String getString (String relativePath, String path) {
		return YamlService.getString(Main.instance, relativePath, path);
	}
	
	public static Number getNum (String relativePath, String path) {
		return YamlService.getNumber(Main.instance, relativePath, path);
	}
	
	public static Boolean getBool (String relativePath, String path) {
		return YamlService.getBoolean(Main.instance, relativePath, path);
	}
	
	public static List<?> getList (String relativePath, String path) {
		return YamlService.getList(Main.instance, relativePath, path);
	}
	
	public static Map<?, ?> getMap (String relativePath, String path) {
		return YamlService.getMap(Main.instance, relativePath, path);
	}
}
