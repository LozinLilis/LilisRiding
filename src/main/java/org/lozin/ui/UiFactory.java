package org.lozin.ui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.lozin.entity.FlyHorse;
import org.lozin.lilislib.tool.item.ItemFac;
import org.lozin.lilislib.tool.item.NBTFac;
import org.lozin.lilislib.tool.yaml.YamlService;
import org.lozin.lilisriding.Main;
import org.lozin.utils.Mesa;

import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class UiFactory {
	private static final Map<UUID, UiFactory> fac = new ConcurrentHashMap<>();
	public Player player;
	public Inventory inv;
	public Set<Integer> registeredSlots = ConcurrentHashMap.newKeySet();
	
	public UiFactory (Player player) {
		this.player = player;
		this.inv = Bukkit.createInventory(null, 9, Mesa.parseColor("&0&l坐骑管理系统"));
		fac.put(player.getUniqueId(), this);
	}
	
	public static UiFactory getFac (Player player) {
		return fac.get(player.getUniqueId()) == null ? new UiFactory(player) : fac.get(player.getUniqueId());
	}
	
	public static void vanish (Player player) {
		if ( fac.containsKey(player.getUniqueId()) ) {
			if ( fac.get(player.getUniqueId()) != null ) {
				Inventory inv = fac.get(player.getUniqueId()).inv;
				if ( player.getOpenInventory().getTopInventory().equals(inv) ) {
					for ( ItemStack item : inv.getContents() ) {
						if ( item != null && item.getType() != Material.AIR && NBTFac.getCompound(item, "lir.action") == null ) {
							if ( player.getInventory().firstEmpty() != - 1 ) player.getInventory().addItem(item);
							else player.getWorld().dropItemNaturally(player.getLocation(), item);
							inv.remove(item);
						}
					}
					//if ( player.getOpenInventory() != null ) player.closeInventory();
				}
			}
		}
	}
	
	public static void enhancedVanish (Player player) {
		if ( fac.containsKey(player.getUniqueId()) ) {
			if ( fac.get(player.getUniqueId()) != null ) {
				Inventory inv = fac.get(player.getUniqueId()).inv;
				if ( player.getOpenInventory().getTopInventory().equals(inv) ) {
					for ( ItemStack item : inv.getContents() ) {
						if ( item != null && item.getType() != Material.AIR && NBTFac.getCompound(item, "lir.action") == null ) {
							if ( player.getInventory().firstEmpty() != - 1 ) player.getInventory().addItem(item);
							else player.getWorld().dropItemNaturally(player.getLocation(), item);
							inv.remove(item);
						}
					}
					player.closeInventory();
				}
			}
		}
	}
	
	public void flush () {
		insertButtons();
	}
	
	public UiFactory insertButtons () {
		this.inv.setItem(2, summonButton());
		this.inv.setItem(4, renameButton());
		this.inv.setItem(6, killButton());
		registeredSlots.addAll(Arrays.asList(2, 4, 6));
		return this;
	}
	
	private ItemStack summonButton () {
		ItemFac fac = new ItemFac();
		fac.setName("&f&l召唤");
		fac.setLore(Arrays.asList(" ", "&7左键 &a普通马 &f| &e骷髅马 &7右键"));
		fac.material = Material.MONSTER_EGG;
		ItemStack item = fac.toItem();
		ItemStack i2 = NBTFac.setCompound(item, "lir.action.left", "summon_horse");
		return NBTFac.setCompound(i2, "lir.action.right", "summon_skeleton_horse");
	}
	
	private ItemStack renameButton () {
		ItemFac fac = new ItemFac();
		boolean e = isHorseExist();
		fac.setName("&f&l改名" + (e ? "" : "&c&l (当前不可用)"));
		fac.setLore(Arrays.asList(
				" ",
				"&7当前名称: &f" + getHorseName() + (e ? "" : " &c(未召唤)"),
				" ",
				"&f[&8点击后进入输入流程&f]"
		));
		fac.material = e ? Material.NAME_TAG : Material.BARRIER;
		fac.glow = true;
		ItemStack item = fac.toItem();
		if ( e ) return NBTFac.setCompound(item, "lir.action", "rename");
		return NBTFac.setCompound(item, "lir.action", "_rename");
	}
	
	private ItemStack killButton () {
		ItemFac fac = new ItemFac();
		fac.setName("&f&l召回").setLore(Arrays.asList(" ", "&f[&8点击召回坐骑&f]"));
		fac.material = Material.PAPER;
		if ( ! isHorseExist() ) {
			fac.setName("&f&l召回 &c&l(当前不可用)");
			fac.material = Material.BARRIER;
			return NBTFac.setCompound(fac.toItem(), "lir.action", "_k");
		}
		ItemStack item = fac.toItem();
		return NBTFac.setCompound(item, "lir.action", "k");
	}
	
	private boolean isHorseExist () {
		return FlyHorse.entities.get(player.getUniqueId()) != null && FlyHorse.entities.get(player.getUniqueId()).isAlive();
	}
	
	private String getHorseName () {
		return YamlService.getString(Main.instance, "PlayerData/" + player.getUniqueId().toString() + ".yml", "name");
	}
}
