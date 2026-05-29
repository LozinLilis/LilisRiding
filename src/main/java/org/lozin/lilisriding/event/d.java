//package org.lozin.lilisriding.event;
//
//import org.bukkit.Bukkit;
//import org.bukkit.Sound;
//import org.bukkit.entity.Player;
//import org.bukkit.event.Event;
//import org.bukkit.event.EventHandler;
//import org.bukkit.event.HandlerList;
//import org.bukkit.event.Listener;
//import org.bukkit.event.inventory.ClickType;
//import org.bukkit.event.inventory.InventoryClickEvent;
//import org.bukkit.event.player.AsyncPlayerChatEvent;
//import org.bukkit.inventory.Inventory;
//import org.bukkit.inventory.ItemStack;
//import org.bukkit.scheduler.BukkitRunnable;
//import org.lozin.lilislib.tool.item.NBTFac;
//import org.lozin.lilislib.tool.string.Mesa;
//import org.lozin.lilisriding.Main;
//import org.lozin.ui.UiFactory;
//
//import java.util.*;
//
//public class UiEve extends Event {
//	public static final Map<Player, LinkedList<BukkitRunnable>> tasks = new HashMap<>();
//	private static final HandlerList handlers = new HandlerList();
//	private final static Map<UUID, Boolean> onChat = new HashMap<>();
//	private static final Map<UUID, Boolean> opMap = new HashMap<>();
//	private static final Map<UUID, Long> currentTime = new HashMap<>();
//	private final Player player;
//	private final int clickedSlot;
//	private final Inventory clickedInventory;
//	private final ItemStack cursorItem = null;
//	private final InventoryClickEvent event;
//	private final ItemStack clickedItem;
//	private final UiFactory ui;
//	private final ClickType clickType;
//	public boolean cancelled = false;
//
//	public UiEve (UiFactory ui, InventoryClickEvent event) {
//		this.event = event;
//		this.player = (Player) event.getWhoClicked();
//		this.clickedSlot = event.getSlot();
//		this.clickedInventory = event.getClickedInventory();
//		this.clickedItem = event.getCurrentItem();
//		this.ui = ui;
//		this.clickType = event.getClick();
//	}
//
//	@Override
//	public HandlerList getHandlers () {
//		return handlers;
//	}
//
//	public UiEve call () {
//		this.player.getServer().getPluginManager().callEvent(this);
//		return this;
//	}
//
//	public void handle () {
//		if ( ! safe() ) return;
//		cancel();
//		summonMethod();
//		renameMethod();
//		killMethod();
//	}
//
//	public boolean safe () {
//		return player != null && clickedInventory != null && player.getOpenInventory() != null && player.getOpenInventory().getTopInventory() == clickedInventory;
//	}
//
//	public void cancel () {
//		this.cancelled = true;
//		event.setCancelled(true);
//	}
//
//	private void summonMethod () {
//		if ( ! hasAction() ) return;
//		if ( clickType == ClickType.LEFT ) {
//			String left_a = NBTFac.getCompound(clickedItem, "lir.action.left");
//			summon(left_a);
//			ui.flush();
//		}
//		else if ( clickType == ClickType.RIGHT ) {
//			String right_a = NBTFac.getCompound(clickedItem, "lir.action.right");
//			summon(right_a);
//			ui.flush();
//		}
//	}
//
//	private void renameMethod () {
//		if ( ! hasAction() ) return;
//		String action = NBTFac.getCompound(clickedItem, "lir.action");
//		if ( ! Objects.equals(action, "rename") ) return;
//		onChat.put(player.getUniqueId(), true);
//		player.closeInventory();
//		Mesa.send(player, "&a[INFO] &f请在 &a30 &f秒内输入想取的名字 &7(输入 cancel 取消)");
//		currentTime.put(player.getUniqueId(), System.currentTimeMillis());
//		BukkitRunnable runnable = new BukkitRunnable() {
//			@Override
//			public void run () {
//				int left = Math.round(30 - (float) (System.currentTimeMillis() - currentTime.get(player.getUniqueId())) / 1000);
//				if ( left <= 5 && left > 0 ) {
//					Mesa.send(player, "&e[WARN] &f请完成输入, 剩余时间 &c" + left + " &f秒");
//					player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BELL, 0.5f, 1.5f);
//				}
//				else if ( left == 10 ) {
//					Mesa.send(player, "&e[WARN] &f请完成输入, 剩余时间 &e" + left + " &f秒");
//					player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BELL, 0.5f, 1.1f);
//				}
//				else if ( left == 15 ) {
//					Mesa.send(player, "&e[WARN] &f请完成输入, 剩余时间 &a" + left + " &f秒");
//					player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BELL, 0.5f, 0.8f);
//				}
//			}
//		};
//		BukkitRunnable runnable2 = new BukkitRunnable() {
//			@Override
//			public void run () {
//				onChat.remove(player.getUniqueId());
//				Mesa.send(player, "&e[WARN] &f输入流已关闭");
//				player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_LAND, 0.5f, 1.1f);
//				runnable.cancel();
//			}
//		};
//		LinkedList<BukkitRunnable> list = new LinkedList<>();
//		list.add(runnable);
//		list.add(runnable2);
//		tasks.put(player, list);
//		runnable.runTaskTimer(Main.instance, 0, 20);
//		runnable2.runTaskLater(Main.instance, 20 * 30);
//	}
//
//	private void killMethod () {
//		if ( ! hasAction() ) return;
//		String action = NBTFac.getCompound(clickedItem, "lir.action");
//		if ( ! action.equals("k") ) return;
//		opMap.put(player.getUniqueId(), player.isOp());
//		player.setOp(true);
//		Bukkit.dispatchCommand(player, "fh vanish");
//		player.setOp(opMap.get(player.getUniqueId()));
//		ui.flush();
//	}
//
//	private boolean hasAction () {
//		return NBTFac.getCompound(clickedItem, "lir.action") != null;
//	}
//
//	private void summon (String type) {
//		if ( type == null ) return;
//		type = type.split("summon_")[1];
//		switch ( type ) {
//			case "horse":
//				Bukkit.dispatchCommand(Bukkit.getServer().getConsoleSender(), "fh summon horse " + player.getName());
//				break;
//			case "skeleton_horse":
//				Bukkit.dispatchCommand(Bukkit.getServer().getConsoleSender(), "fh summon skeleton_horse " + player.getName());
//				break;
//		}
//	}
//
//	public static class TalkListener implements Listener {
//		private final int LIMIT = 20;
//
//		@EventHandler
//		public void onPlayerTalk (AsyncPlayerChatEvent e) {
//			if ( ! onChat.containsKey(e.getPlayer().getUniqueId()) ) return;
//			if ( ! onChat.get(e.getPlayer().getUniqueId()) ) return;
//			if ( e.getMessage().equals("cancel") ) {
//				onChat.put(e.getPlayer().getUniqueId(), false);
//				Mesa.send(e.getPlayer(), "&a[INFO] &f已取消输入");
//				e.setCancelled(true);
//				if ( tasks.get(e.getPlayer()) != null ) {
//					tasks.get(e.getPlayer()).forEach(BukkitRunnable::cancel);
//					tasks.remove(e.getPlayer());
//				}
//				return;
//			}
//			if ( e.getMessage().length() > LIMIT ) {
//				Mesa.send(e.getPlayer(), "&c[ERROR] &f输入文本超 &c" + LIMIT + " &f字符, 请重新输入");
//				Mesa.send(e.getPlayer(), "&a[INFO] &f输入时间已重置");
//				onChat.put(e.getPlayer().getUniqueId(), true);
//				e.setCancelled(true);
//				if ( tasks.get(e.getPlayer()) != null ) {
//					LinkedList<BukkitRunnable> tl = tasks.get(e.getPlayer());
//					tl.get(0).cancel();
//					tl.get(0).runTaskTimer(Main.instance, 0, 20);
//					tl.get(1).cancel();
//					tl.get(1).runTaskLater(Main.instance, 20 * 30);
//					tasks.put(e.getPlayer(), tl);
//				}
//				return;
//			}
//			opMap.put(e.getPlayer().getUniqueId(), e.getPlayer().isOp());
//			e.getPlayer().setOp(true);
//			Bukkit.dispatchCommand(e.getPlayer(), "fh rename " + e.getMessage());
//			e.getPlayer().setOp(opMap.get(e.getPlayer().getUniqueId()));
//			e.setCancelled(true);
//		}
//	}
//}