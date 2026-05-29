package org.lozin.lilisriding.tab.flyhorse;

import java.util.ArrayList;
import java.util.List;

public class T_Top {
	public static boolean can (String[] args) {
		return args.length == 1;
	}
	
	public static List<String> run (String[] args) {
		List<String> list = new ArrayList<>();
		list.add("summon");
		list.add("rename");
		list.add("vanish");
		list.add("ui");
		list.add("reload");
		return list;
	}
}
