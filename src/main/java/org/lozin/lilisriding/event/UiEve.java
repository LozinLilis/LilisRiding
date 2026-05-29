package org.lozin.lilisriding.event;

import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.lozin.entity.FlyHorse;
import org.lozin.lilislib.tool.item.NBTFac;
import org.lozin.lilisriding.Eventer;
import org.lozin.lilisriding.Main;
import org.lozin.ui.UiFactory;
import org.lozin.utils.Mesa;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class UiEve extends Event {
	
	private static final int RENAME_DURATION = 30; // 改名输入超时时间（秒）
	private static final int[] WARNING_TIMES = {15, 10, 5, 4, 3, 2, 1}; // 警告时间点（秒）
	private static final Sound WARNING_SOUNDS = Sound.BLOCK_NOTE_PLING;
	private static final float WARNING_PITCHES = 0.8f; // 警告音音高
	private static final String[] WARN_COLORS = {"a", "b", "e", "e", "c", "c", "4"};
	
	// 线程安全的状态存储
	private static final Map<Player, LinkedList<BukkitRunnable>> TASKS = new ConcurrentHashMap<>(); // 玩家任务列表
	private static final Map<UUID, Boolean> ON_CHAT = new HashMap<>(); // 玩家是否在输入状态
	private static final Map<UUID, Long> INPUT_START_TIME = new HashMap<>(); // 输入开始时间
	private static final Map<UUID, Boolean> opMap = new HashMap<>();
	private final HandlerList handlers = new HandlerList();
	private final Player player;
	private final InventoryClickEvent event;
	private final UiFactory ui;
	private final Inventory inv;
	private final ClickType clickType;
	private final ItemStack clickedItem;
	
	public UiEve (UiFactory ui, InventoryClickEvent event) {
		this.ui = ui;
		this.event = event;
		this.player = (Player) event.getWhoClicked();
		this.clickedItem = event.getCurrentItem(); // 可能为null
		this.clickType = event.getClick();
		this.inv = event.getInventory();
	}
	
	@Override
	public HandlerList getHandlers () {
		return handlers;
	}
	
	public UiEve call () {
		Bukkit.getPluginManager().callEvent(this);
		return this;
	}
	
	public void handle () {
		//player.sendMessage("Clicked : " + inv + " =? " + ui.inv);
		if ( ! safe() ) return;
		if ( hasValidAction() ) event.setCancelled(true);
		cancelCurrentTasks(); // 处理前先取消所有旧任务
		summonMethod();
		renameMethod();
		killMethod();
	}
	
	/**
	 * 安全校验：确保玩家和库存状态有效
	 */
	public boolean safe () {
		return player != null
				       && event != null
				       && event.getClickedInventory() != null
				       && player.getOpenInventory() != null
				       && player.getOpenInventory().getTopInventory() != null;
	}
	
	/**
	 * 检查是否有有效
	 */
	private boolean hasValidAction () {
		return clickedItem != null
				       && NBTFac.getCompound(clickedItem, "lir.action") != null;
	}
	
	/**
	 * 取消当前玩家的所有任务并清理状态
	 */
	private void cancelCurrentTasks () {
		LinkedList<BukkitRunnable> tasks = TASKS.get(player);
		if ( tasks != null ) {
			tasks.forEach(runnable -> {
				runnable.cancel();
				runnable = null;
			});
			TASKS.remove(player);
		}
		ON_CHAT.remove(player.getUniqueId());
		INPUT_START_TIME.remove(player.getUniqueId());
	}
	
	/**
	 * 召唤按钮逻辑
	 */
	private void summonMethod () {
		if ( ! hasValidAction() ) return;
		
		String action = NBTFac.getCompound(clickedItem, "lir.action");
		if ( action == null ) return;
		
		if ( clickType == ClickType.LEFT ) {
			String leftAction = NBTFac.getCompound(clickedItem, "lir.action.left");
			if ( leftAction != null ) summon(leftAction);
		}
		else if ( clickType == ClickType.RIGHT ) {
			String rightAction = NBTFac.getCompound(clickedItem, "lir.action.right");
			if ( rightAction != null ) summon(rightAction);
		}
		// 刷新界面
		Bukkit.getScheduler().runTask(Main.instance, ui::flush);
	}
	
	/**
	 * 改名按钮逻辑
	 */
	private void renameMethod () {
		if ( ! hasValidAction() ) return;
		
		String action = NBTFac.getCompound(clickedItem, "lir.action");
		if ( ! "rename".equals(action) ) return;
		
		// 取消玩家所有旧任务
		cancelCurrentTasks();
		
		// 初始化输入状态
		ON_CHAT.put(player.getUniqueId(), true);
		INPUT_START_TIME.put(player.getUniqueId(), System.currentTimeMillis());
		player.closeInventory();
		Mesa.send(player, "&f请在 &a" + RENAME_DURATION + " &f秒内输入名称 &8(输入cancel取消)");
		
		// 创建警告任务（每秒检查一次）
		BukkitRunnable warningTask = new BukkitRunnable() {
			@Override
			public void run () {
				if ( ! ON_CHAT.getOrDefault(player.getUniqueId(), false) || ! player.isOnline() ) {
					cancelCurrentTasks();
					return;
				}
				int left = Math.round(30 - (float) (System.currentTimeMillis() - INPUT_START_TIME.get(player.getUniqueId())) / 1000);
				for ( int i = 0; i < WARNING_TIMES.length; i++ ) {
					if ( left == WARNING_TIMES[i] ) {
						Mesa.send(player, "&f剩余时间 &" + WARN_COLORS[i] + left + " &f秒");
						player.playSound(player.getLocation(), WARNING_SOUNDS, 0.5f, WARNING_PITCHES);
					}
				}
			}
		};
		
		// 创建超时任务（30秒后自动关闭）
		BukkitRunnable timeoutTask = new BukkitRunnable() {
			@Override
			public void run () {
				if ( ON_CHAT.containsKey(player.getUniqueId()) && ON_CHAT.get(player.getUniqueId()) ) {
					ON_CHAT.put(player.getUniqueId(), false);
					Mesa.send(player, "&f输入超时，已关闭");
					player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_LAND, 0.5f, 1.1f);
					cancelCurrentTasks();
				}
			}
		};
		
		// 启动任务（使用CopyOnWriteArrayList保证线程安全）
		LinkedList<BukkitRunnable> taskList = new LinkedList<>();
		taskList.add(warningTask);
		taskList.add(timeoutTask);
		TASKS.put(player, taskList);
		
		warningTask.runTaskTimer(Main.instance, 0, 20);       // 每秒执行
		timeoutTask.runTaskLater(Main.instance, RENAME_DURATION * 20L); // 30秒后执行
	}
	
	/**
	 * 召回按钮逻辑
	 */
	private void killMethod () {
		if ( ! hasValidAction() ) return;
		
		String action = NBTFac.getCompound(clickedItem, "lir.action");
		if ( ! "k".equals(action) ) return;
		
		Bukkit.getScheduler().runTask(Main.instance, () -> {
			FlyHorse.vanish(player.getUniqueId());
			ui.flush();
		});
	}
	
	/**
	 * 执行召唤逻辑
	 */
	private void summon (String type) {
		if ( type == null ) return;
		type = type.split("summon_")[1];
		String finalType = type;
		Bukkit.getScheduler().runTask(Main.instance, () -> {
			switch ( finalType ) {
				case "horse":
					Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "fh summon horse " + player.getName());
					break;
				case "skeleton_horse":
					Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "fh summon skeleton_horse " + player.getName());
					break;
				default:
					Mesa.send(player, "&f未知坐骑类型: " + finalType);
			}
		});
	}
	
	/**
	 * 异步聊天事件监听器
	 */
	public static class TalkListener implements Listener {
		@EventHandler
		public void onPlayerTalk (AsyncPlayerChatEvent e) {
			Player player = e.getPlayer();
			UUID uuid = player.getUniqueId();
			
			// 检查是否在输入状态且在线
			if ( ! ON_CHAT.containsKey(uuid) || ! ON_CHAT.get(uuid) || ! player.isOnline() ) {
				return;
			}
			
			String message = e.getMessage().trim();
			if ( "cancel".equalsIgnoreCase(message) ) {
				// 取消输入
				ON_CHAT.put(uuid, false);
				Mesa.send(player, "&f已取消输入");
				e.setCancelled(true);
				// 清理任务
				UiEve instance = Eventer.uiEvents.get(uuid); // 实际应通过依赖注入获取实例
				instance.cancelCurrentTasks();
				return;
			}
			
			// 检查消息长度
			if ( message.length() > 20 ) {
				Mesa.send(player, "&f输入超过20字符，请重新输入");
				Mesa.send(player, "&f输入时间已重置");
				ON_CHAT.put(uuid, true);
				e.setCancelled(true);
				// 重置任务
				UiEve instance = Eventer.uiEvents.get(uuid);
				instance.cancelCurrentTasks();
				instance.renameMethod(); // 重新启动输入流程
				return;
			}
			
			// 执行改名命令
			Bukkit.getScheduler().runTask(Main.instance, () -> {
				boolean wasOp = player.isOp();
				opMap.put(uuid, wasOp);
				player.setOp(true);
				Bukkit.dispatchCommand(player, "fh rename " + message);
				player.setOp(wasOp);
				e.setCancelled(true);
				UiEve instance = Eventer.uiEvents.get(uuid);
				instance.cancelCurrentTasks();
			});
		}
	}
}