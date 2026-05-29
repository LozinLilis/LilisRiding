package org.lozin.particle;

import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import org.lozin.lilisriding.Main;

import java.util.function.Consumer;

public class TrailingParticleCircle {
	
	private final Player player;
	private final Particle particle;
	private final double maxRadius;
	private final double expandSpeed;
	private double currentRadius;
	private BukkitRunnable taskOnce;
	private BukkitRunnable taskDurable;
	
	public TrailingParticleCircle (Player player, Particle particle, double maxRadius, double expandSpeed) {
		this.player = player;
		this.particle = particle;
		this.maxRadius = maxRadius;
		this.expandSpeed = expandSpeed;
		this.currentRadius = 0;
	}
	
	public void durable (Long duration, Long interval) {
		if ( taskDurable != null && ! taskDurable.isCancelled() ) taskDurable.cancel();
		taskDurable = new BukkitRunnable() {
			
			private final Long time = System.currentTimeMillis();
			
			@Override
			public void run () {
				if ( duration != - 1 && System.currentTimeMillis() - time >= duration ) {
					cancel();
				}
				updateParticleCircle(true);
			}
		};
		taskDurable.runTaskTimer(Main.instance, 0, interval);
	}
	
	private void updateParticleCircle (Boolean continuous) {
		Location playerLoc = player.getLocation().clone();
		
		// 获取三维面朝方向向量（自动处理yaw/pitch）
		Vector forwardDir = playerLoc.getDirection();
		// 后背方向为面朝方向的反方向（归一化）
		Vector backDir = forwardDir.multiply(- 1).normalize();
		
		// 计算两个正交于后背方向的基向量（用于构建圆形平面）
		Vector[] orthogonalBases = calculateOrthogonalBases(backDir);
		Vector u = orthogonalBases[0];
		Vector v = orthogonalBases[1];
		
		// 优化粒子分布（72个粒子更平滑）
		int particleCount = 72;
		for ( int i = 0; i < particleCount; i++ ) {
			double angle = (i * 360.0 / particleCount) * Math.PI / 180;
			
			// 计算粒子在圆形平面上的偏移（u和v的线性组合）
			Vector offset = u.clone()
					                .multiply(Math.cos(angle) * currentRadius)
					                .add(v.clone().multiply(Math.sin(angle) * currentRadius));
			
			// 调整粒子位置：位于玩家后方0.3米处（避免被模型遮挡）
			Location particleLoc = playerLoc.clone().add(offset);
			//.add(backDir.clone().multiply(0.3))  // 后退0.3米到后背位置
			
			
			// 生成粒子（精确到粒子位置）
			player.getWorld().spawnParticle(
					particle,
					particleLoc,
					1,
					0, 0, 0,  // 无随机偏移
					0         // 无速度
			);
		}
		
		// 控制扩散范围
		currentRadius = Math.min(currentRadius + expandSpeed, maxRadius);
		if ( currentRadius > maxRadius && ! continuous ) stopOnce();
	}
	
	/**
	 * 计算两个正交于目标向量的单位基向量
	 *
	 * @param target 目标向量（后背方向）
	 *
	 * @return 正交基向量数组 [u, v]
	 */
	private Vector[] calculateOrthogonalBases (Vector target) {
		Vector[] bases = new Vector[2];
		Vector up = new Vector(0, 1, 0);  // 初始向上向量
		
		// 计算第一个正交向量u
		bases[0] = target.getCrossProduct(up).normalize();
		// 处理目标向量与up平行的特殊情况（玩家面朝正上/正下）
		if ( bases[0].lengthSquared() == 0 ) {
			up = new Vector(1, 0, 0);  // 换用东方向作为基准
			bases[0] = target.getCrossProduct(up).normalize();
		}
		
		// 计算第二个正交向量v（与u和target都正交）
		bases[1] = target.getCrossProduct(bases[0]).normalize();
		return bases;
	}
	
	public void stopOnce () {
		if ( taskOnce != null && ! taskOnce.isCancelled() ) {
			taskOnce.cancel();
			taskOnce = null;
		}
		currentRadius = 0;
	}
	
	public void stopDurable () {
		if ( taskDurable != null && ! taskDurable.isCancelled() ) {
			taskDurable.cancel();
			taskDurable = null;
		}
		currentRadius = 0;
	}
	
	public <V> void start (Long interval, V v, Consumer<V> soundPlayer) {
		if ( taskOnce != null && ! taskOnce.isCancelled() ) taskOnce.cancel();
		taskOnce = new BukkitRunnable() {
			@Override
			public void run () {
				updateParticleCircle();
				if ( soundPlayer != null ) soundPlayer.accept(v);
			}
		};
		taskOnce.runTaskTimer(player.getServer().getPluginManager().getPlugins()[0], 0L, interval == null ? 1L : interval);
	}
	
	private void updateParticleCircle () {
		Location playerLoc = player.getLocation().clone();
		
		// 获取三维面朝方向向量（自动处理yaw/pitch）
		Vector forwardDir = playerLoc.getDirection();
		// 后背方向为面朝方向的反方向（归一化）
		Vector backDir = forwardDir.multiply(- 1).normalize();
		
		// 计算两个正交于后背方向的基向量（用于构建圆形平面）
		Vector[] orthogonalBases = calculateOrthogonalBases(backDir);
		Vector u = orthogonalBases[0];
		Vector v = orthogonalBases[1];
		
		// 优化粒子分布（72个粒子更平滑）
		int particleCount = 72;
		for ( int i = 0; i < particleCount; i++ ) {
			double angle = (i * 360.0 / particleCount) * Math.PI / 180;
			
			// 计算粒子在圆形平面上的偏移（u和v的线性组合）
			Vector offset = u.clone()
					                .multiply(Math.cos(angle) * currentRadius)
					                .add(v.clone().multiply(Math.sin(angle) * currentRadius));
			
			// 调整粒子位置：位于玩家后方0.3米处（避免被模型遮挡）
			Location particleLoc = playerLoc.clone()
					                       .add(backDir.clone().multiply(0.1))  // 后退0.3米到后背位置
					                       .add(offset);
			
			// 生成粒子（精确到粒子位置）
			player.getWorld().spawnParticle(
					particle,
					particleLoc,
					1,
					0, 0, 0,  // 无随机偏移
					0         // 无速度
			);
		}
		
		// 控制扩散范围
		currentRadius += expandSpeed;
		if ( currentRadius > maxRadius ) stopOnce();
	}
	
	public void start (Long interval) {
		if ( taskOnce != null && ! taskOnce.isCancelled() ) taskOnce.cancel();
		taskOnce = new BukkitRunnable() {
			@Override
			public void run () {
				updateParticleCircle();
			}
		};
		taskOnce.runTaskTimer(player.getServer().getPluginManager().getPlugins()[0], 0L, interval == null ? 1L : interval);
	}
	
	public void start () {
		if ( taskOnce != null && ! taskOnce.isCancelled() ) taskOnce.cancel();
		taskOnce = new BukkitRunnable() {
			@Override
			public void run () {
				updateParticleCircle();
			}
		};
		taskOnce.runTaskTimer(player.getServer().getPluginManager().getPlugins()[0], 0L, 1L);
	}
}