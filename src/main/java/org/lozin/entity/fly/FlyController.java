package org.lozin.entity.fly;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.events.ListenerPriority;
import com.comphenix.protocol.events.PacketAdapter;
import com.comphenix.protocol.events.PacketContainer;
import com.comphenix.protocol.events.PacketEvent;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.server.v1_12_R1.EntityInsentient;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import org.lozin.entity.FlyHorse;
import org.lozin.lilislib.tool.string.Logger;
import org.lozin.lilisriding.Eventer;
import org.lozin.lilisriding.Main;
import org.lozin.particle.TrailingParticleCircle;
import org.lozin.utils.Mesa;
import org.lozin.utils.Y;

import java.util.Random;

@Getter
@Setter
public class FlyController implements AutoCloseable {
	public static final double GRAVITY = 0.08D;  // 重力加速度（米/秒²）
	private final Random random = new Random();
	private final long updateInterval;
	// 速度参数（优化后更符合物理直觉）
	public double maxSpeed;         // 最大飞行速度（米/秒）
	public double baseSpeed;        // 基础滑翔速度（无操作时维持）
	//public double acceleration = 0.6;     // 加速度（加速阶段）
	public double brakeForce;       // 急刹减速度（紧急操作）
	//public double friction = 0.3;         // 空气阻力（松开摇杆后减速）
	public double currentSpeed = 0.0;     // 当前实际速度
	public double targetSpeed = 0.0;      // 目标速度（平滑过渡用）
	public float mass;
	public double idleSpeed;
	public float force;
	// 状态参数
	public boolean flyingMode;            // 飞行模式开关
	public boolean isFlying = false;      // 是否处于飞行状态
	public boolean willLanding = false;
	public long firstFlyTime = 0;         // 飞行起始时间戳（毫秒）
	public double flyTime = 0;            // 已飞行时间（秒）
	public long lastUpdateTime = 0;       // 上次状态更新时间戳
	public double slowedSpeed = 0.0;
	public Vector direction;              // 飞行方向向量（单位向量）
	private EntityInsentient horse;
	private Player rider;
	// 定时任务（状态更新）
	private BukkitRunnable updateTask;
	private Location predictedLoc;
	private int accLevel = - 1;
	private boolean lock = false;
	
	// 声音控制参数（优化高频播放与音调自然度）
	private BukkitRunnable soundTask;
	private long lastSoundTime = 0;       // 上次播放声音的时间戳
	private long soundCooldown = 1000;      // 声音冷却时间（毫秒，降低客户端压力）
	private Sound accelerateSound = Sound.ITEM_ELYTRA_FLYING;  // 加速音效（更贴合高速）
	private TrailingParticleCircle tpc_start;
	private TrailingParticleCircle tpc_start1;
	private TrailingParticleCircle tpc_boost;
	
	public FlyController (EntityInsentient horse, Player rider) {
		this.updateInterval = Y.getNum("config.yml", "飞控间隔") == null ? 2L : Long.parseLong(Y.getNum("config.yml", "飞控间隔").toString());
		this.horse = horse;
		this.rider = rider;
		this.direction = rider.getLocation().getDirection().normalize();  // 初始方向与玩家朝向一致
		this.tpc_start = new TrailingParticleCircle(rider, Particle.END_ROD, 3, 1);
		this.tpc_start1 = new TrailingParticleCircle(rider, Particle.CLOUD, 4.5, 1.5);
		this.tpc_boost = new TrailingParticleCircle(rider, Particle.END_ROD, 2, 2);
		this.updateTask = new BukkitRunnable() {
			@Override
			public void run () {
				if ( flyingMode ) {
					//Mesa.send(rider, "&7当前速度: &b" + String.format("%.2f", currentSpeed));
					if ( accLevel > 0 ) rider.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 10, accLevel));
					if ( currentSpeed < 0.2 ) rider.stopSound(accelerateSound);
					update();
					checkShouldProtect();
					if ( ! isFlying ) {
						tpc_start.stopOnce();
						tpc_start1.stopOnce();
						tpc_boost.stopDurable();
						rider.removePotionEffect(PotionEffectType.SPEED);
					}
					if ( horse.onGround && isFlying && willLanding ) {
						if ( rider.isInvulnerable() && ! rider.getGameMode().equals(GameMode.CREATIVE) ) {
							rider.playSound(rider.getLocation(), Sound.ITEM_TOTEM_USE, 1.0F, 1.0F);
							rider.spawnParticle(Particle.TOTEM, rider.getLocation().add(0, 2, 0), 30, 2, 2, 2, 0.2);
						}
						off(rider);
					}
				}
			}
		};
		this.updateTask.runTaskTimer(Main.instance, 0L, updateInterval);
		this.reg(Main.instance);
		this.init();
	}
	
	/**
	 * 核心状态更新逻辑（每刻执行）
	 */
	public void update () {
		// 基础校验：确保飞行模式激活且玩家/马匹在线
		if ( ! flyingMode || ! isFlying || rider == null || horse == null || rider.getVehicle() == null || rider.getVehicle().getUniqueId() != horse.getUniqueID() ) {
			return;
		}
		// 播放加速音效（优化冷却与音调）
		playAccelerateSoundIfNecessary();
		Bukkit.getScheduler().runTask(Main.instance, this::updateTrailParticles);
		//rider.setInvulnerable(true);  // 防止飞行时受伤
		// 更新飞行时间（仅飞行状态累计）
		flyTime = (System.currentTimeMillis() - firstFlyTime) / 1000.0;
		updateSlowedSpeed();
		// 计算理论速度（考虑加速/减速/目标速度）
		//double calculatedSpeed = calculateTheoreticalSpeed();
		// 平滑过渡到目标速度（使用更自然的缓动函数）
		currentSpeed = smoothSpeedTransition(slowedSpeed, targetSpeed);
		// 应用速度噪声（±3%波动，模拟真实气流）
		double noisySpeed = currentSpeed * (1 + (random.nextDouble() - 0.5) * 0.03);
		// 计算速度向量（方向归一化 + 噪声速度）
		Vector velocity = direction.clone().multiply(noisySpeed);
		// 应用重力（向下速度分量）
		//velocity.setY(velocity.getY() - GRAVITY * TimeUnit.MILLISECONDS.toSeconds(System.currentTimeMillis() - lastUpdateTime));
		// 强制更新位置（避免游戏忽略位置变化）
		horse.getBukkitEntity().setVelocity(velocity);
		horse.positionChanged = true;
		//updatePredictedLocation();
		// 更新轨迹粒子（高速时减少粒子数量避免卡顿）
		lastUpdateTime = System.currentTimeMillis();  // 记录本次更新时间
		
	}
	
	public void checkShouldProtect () {
		if ( horse == null || horse.getBukkitEntity().isDead() || rider == null || rider.isDead() ) return;
		if ( ! isFlying ) return;
		Location loc = horse.getBukkitEntity().getLocation();
		double pitch = rider.getLocation().getPitch();
		Vector ve = rider.getLocation().getDirection().multiply(currentSpeed * 5);
		Location detectedLoc = loc.clone().add(ve);
		Block block = rider.getWorld().getBlockAt(detectedLoc);
		if ( ! block.getType().isSolid() ) {
			return;
		}
		double distance = block.getLocation().distance(loc);
		if ( (pitch <= 90 && pitch >= 60) && rider.getLocation().getY() > block.getLocation().getY() + 5 ) {
			rider.setInvulnerable(true);
			rider.sendTitle("§e§l已激活免伤", "§7距离 §c" + Math.round(distance * 100) / 100 + " §7米", 10, 10, 10);
		}
		else if ( pitch <= 60 ) {
			if ( rider.isInvulnerable() ) rider.setInvulnerable(false);
			if ( horse.getBukkitEntity().getWorld().getBlockAt(horse.getBukkitEntity().getLocation().add(0, - 3, 0)).getType().isSolid() )
				rider.sendTitle("§4§l小心坠机", "", 10, 10, 10);
		}
	}
	
	/**
	 * 关闭飞行模式（重置状态）
	 */
	public static void off (Player rider) {
		FlyController c = FlyHorse.flyControllers.get(rider.getUniqueId());
		if ( c == null ) return;
		if ( c.flyingMode ) Mesa.send(rider, "&f已关闭飞行");
		rider.stopSound(c.accelerateSound);
		rider.removePotionEffect(PotionEffectType.SPEED);
		c.flyingMode = false;
		c.isFlying = false;
		c.willLanding = false;
		c.targetSpeed = 0;
		c.currentSpeed = 0;
		c.firstFlyTime = 0;
		c.flyTime = 0;
		c.accLevel = - 1;
		c.tpc_start.stopOnce();
		c.tpc_start1.stopOnce();
		c.tpc_boost.stopDurable();
		c.horse.getBukkitEntity().setGravity(true);
		c.horse.getBukkitEntity().setSilent(false);
		rider.setFlying(false);
		rider.setInvulnerable(false);
		FlyHorse.applySaddle(c.horse);
	}
	
	/**
	 * 注册协议监听（处理玩家摇杆输入）
	 */
	public void reg (JavaPlugin plugin) {
		ProtocolLibrary.getProtocolManager().addPacketListener(
				new PacketAdapter(plugin, ListenerPriority.NORMAL, PacketType.Play.Client.STEER_VEHICLE) {
					@Override
					public void onPacketReceiving (PacketEvent event) {
						//Bukkit.getScheduler().runTask(plugin, () -> {
						handleSteerPacket(event);
						//});
						
					}
				}
		);
	}
	
	/**
	 * 初始化配置（从配置文件加载参数）
	 */
	private void init () {
		try {
			this.maxSpeed = Double.parseDouble(Y.getNum("config.yml", "飞行.最大速度").toString());
			this.baseSpeed = Double.parseDouble(Y.getNum("config.yml", "飞行.初速度").toString());
			//this.acceleration = Double.parseDouble(Y.getNum("config.yml", "飞行.加速度").toString());
			this.brakeForce = Double.parseDouble(Y.getNum("config.yml", "飞行.制动速度").toString());
			//this.friction = (double) Y.getNum("config.yml", "飞行.空气阻力");
			this.mass = Float.parseFloat(Y.getNum("config.yml", "基础.重量").toString());
			this.idleSpeed = Double.parseDouble(Y.getNum("config.yml", "飞行.静默减速").toString());
			this.force = Float.parseFloat(Y.getNum("config.yml", "飞行.动力").toString());
			Logger.log("&a[INFO] &f读取速度配置成功 -> " + "最大速度 " + this.maxSpeed + " 初速度 " + this.baseSpeed + " 制动速度 " + this.brakeForce + " 静默减速 " + this.idleSpeed + " 动力 " + this.force + " 重量 " + this.mass);
		}
		catch ( Exception e ) {
			this.maxSpeed = 1.2;
			this.baseSpeed = 0.1;
			//this.acceleration = 0.4;
			this.brakeForce = 1;
			//this.friction = 0.2;
			this.mass = 80;
			this.idleSpeed = 0.5;
			this.force = 1;
			Logger.log("&c[ERROR] &f读取速度配置失败, 使用默认参数 : " + e);
		}
	}
	
	/**
	 * 优化后的加速音效播放逻辑
	 */
	private void playAccelerateSoundIfNecessary () {
		Bukkit.getScheduler().runTaskAsynchronously(Main.instance, () -> {
			if ( rider == null || ! rider.isOnline() ) return;
			if ( currentSpeed < 0.2 || System.currentTimeMillis() - lastSoundTime < soundCooldown || currentSpeed <= 0 ) {
				return;
			}
			float pitch = 1.2F - (float) (Math.min(currentSpeed, maxSpeed) / maxSpeed) * 0.8F;
			float volume = 10F + (float) (Math.min(currentSpeed, maxSpeed) / maxSpeed) * 20F;
			rider.playSound(rider.getLocation(), accelerateSound, volume, pitch);
			lastSoundTime = System.currentTimeMillis();  // 更新冷却时
		});
	}
	
	/**
	 * 更新飞行轨迹粒子（高速时减少粒子数量）
	 */
	private void updateTrailParticles () {
		rider.spawnParticle(Particle.CLOUD, rider.getLocation().add(rider.getLocation().getDirection().multiply(currentSpeed)), 10, 4, 4, 4, 0.2);
		rider.spawnParticle(Particle.END_ROD, rider.getLocation().add(rider.getLocation().getDirection().multiply(currentSpeed)), 5, 0, 0, 0, 0.05);
		if ( accLevel >= 3 && ! lock ) {
			tpc_boost.durable(- 1L, 25L);
			rider.spawnParticle(Particle.END_ROD, rider.getLocation().add(rider.getLocation().getDirection().normalize().multiply(currentSpeed)), 10, 0.3, 0.3, 0.3, 0.02);
			lock = true;
		}
	}
	
	private void updateSlowedSpeed () {
		double x_in_arctanh = baseSpeed / maxSpeed;
		double arctanh = Math.log((1 + x_in_arctanh) / (1 - x_in_arctanh)) / 2;
		double tau = Math.sqrt(force / mass) / maxSpeed;
		double y_in_tanh = flyTime / tau + arctanh;
		slowedSpeed = maxSpeed * Math.tanh(y_in_tanh);
	}
	
	/**
	 * 平滑速度过渡（使用缓动函数，避免突变）
	 */
	private double smoothSpeedTransition (double current, double target) {
		double delta = target - current;
		// 加速时：前半段快速接近，后半段放缓（模拟惯性）
		if ( delta > 0 ) {
			return current + delta * 0.5 * (1 - Math.abs(delta) / (maxSpeed - baseSpeed));
		}
		// 减速时：保持平滑（避免急停眩晕感）
		else {
			return current + delta * 0.4;
		}
	}
	
	// 处理玩家摇杆操作（关键优化：松开摇杆不终止飞行）
	private void handleSteerPacket (PacketEvent event) {
		if ( ! flyingMode ) return;
		if ( rider == null || rider.isDead() || rider.getVehicle() == null || horse == null || rider.getVehicle() != horse.getBukkitEntity() )
			return;
		PacketContainer packet = event.getPacket();
		if ( packet.getType() != PacketType.Play.Client.STEER_VEHICLE ) return;
		
		float sideways = packet.getFloat().read(0);  // 左右偏移（-1~1）
		float forward = packet.getFloat().read(1);   // 前推程度（0~1，>0加速；<0减速）
		boolean jump = packet.getBooleans().read(0);
		boolean unmount = packet.getBooleans().read(1);
		
		// 更新飞行方向（根据摇杆左右偏移）
		updateDirection(- sideways);
		
		if ( forward > 0 ) { // 前推加速（阈值避免微小操作）
			Bukkit.getScheduler().runTask(Main.instance, () -> {
				startFlying();
				lastUpdateTime = System.currentTimeMillis();
				accelerate(forward);
			});
		}
		else if ( forward < 0 ) { // 后拉急刹（阈值避免误触）
			if ( currentSpeed > maxSpeed / 2 ) {
				rider.playSound(rider.getLocation(), Sound.ENTITY_BLAZE_HURT, 1.0f, 0.8f);
				rider.spawnParticle(Particle.CLOUD, rider.getLocation(), 200, 4, 4, 4, 0.3);
			}
			emergencyBrake();
			rider.setInvulnerable(false);
			accLevel = - 1;
			tpc_boost.stopDurable();
			isFlying = false;
		}
		else { // 松开摇杆，常规减速（保持飞行状态）
			decelerate();
			accLevel = - 1;
			isFlying = false;
			rider.setInvulnerable(false);
			//rider.stopSound(accelerateSound);
			tpc_boost.stopDurable();
		}
	}
	
	/**
	 * 更新飞行方向（基于玩家摇杆偏移）
	 */
	private void updateDirection (float sideways) {
		Vector riderDir = rider.getLocation().getDirection().normalize();  // 玩家当前朝向
		Vector right = riderDir.getCrossProduct(new Vector(0, 1, 0)).normalize();  // 右方向
		
		// 方向向量 = 前进方向（70%） + 横向偏移（30%），确保可控且自然
		direction = riderDir.multiply(0.7)
				            .add(right.multiply(sideways * 0.6))  // 横向偏移系数调小（更灵敏）
				            .normalize();  // 强制归一化避免方向向量过长
	}
	
	/**
	 * 开始飞行（初始化状态）
	 */
	private void startFlying () {
		
		if ( ! isFlying && flyingMode ) {
			isFlying = true;
			firstFlyTime = System.currentTimeMillis();
			flyTime = 0;
			direction = rider.getLocation().getDirection().normalize();  // 初始方向与玩家一致
			rider.playSound(rider.getLocation(), Sound.ENTITY_PLAYER_BREATH, 5.0F, 0.2F);
			rider.playSound(rider.getLocation(), Sound.ENTITY_PLAYER_BREATH, 5.0F, 0.2F);
			rider.playSound(rider.getLocation(), Sound.ENTITY_PLAYER_BREATH, 5.0F, 0.2F);
			accLevel = - 1;
			lock = false;
			tpc_start.start(20L, rider, o -> {
				if ( accLevel < 3 ) accLevel++;
				rider.playSound(rider.getLocation(), Sound.ENTITY_HORSE_SADDLE, 2.0F, 1.2F);
				if ( accLevel == 3 ) {
					rider.playSound(rider.getLocation(), Sound.ENTITY_EVOCATION_ILLAGER_PREPARE_SUMMON, 20F, 1.5F);
					rider.playSound(rider.getLocation(), Sound.ENTITY_EVOCATION_ILLAGER_PREPARE_SUMMON, 20F, 1.5F);
					rider.playSound(rider.getLocation(), Sound.ENTITY_EVOCATION_ILLAGER_PREPARE_SUMMON, 20F, 1.5F);
				}
			});
			tpc_start1.start(20L);
			lastSoundTime = System.currentTimeMillis();  // 重置声音冷却
		}
	}
	
	/**
	 * 加速逻辑（根据摇杆前推程度）
	 */
	private void accelerate (float forwardFactor) {
		// 理论最大速度 = 基础速度 + 加速度×飞行时间（受限于maxSpeed）
		double theoreticalMax = baseSpeed + Math.sqrt(force / mass) * flyTime;
		targetSpeed = Math.min(theoreticalMax, maxSpeed);  // 目标速度不超过maxSpeed
	}
	
	/**
	 * 紧急刹车（猛烈减速但保持飞行）
	 */
	private void emergencyBrake () {
		targetSpeed = baseSpeed;  // 急刹后目标速度降至基础滑翔速度
		// 叠加反向冲击力（速度瞬间降低40%，模拟急刹效果）
		Vector currentVel = horse.getBukkitEntity().getVelocity();
		horse.getBukkitEntity().setVelocity(currentVel.multiply(0.4));
		currentSpeed *= 0.4;
	}
	
	/**
	 * 常规减速（松开摇杆后滑翔）
	 */
	private void decelerate () {
		if ( ! isFlying ) return;
		BukkitRunnable task = new BukkitRunnable() {
			@Override
			public void run () {
				currentSpeed -= idleSpeed;
				if ( currentSpeed <= 0 ) {
					currentSpeed = 0;
					cancel();
				}
				else {
					currentSpeed -= idleSpeed / ((double) 20 / updateInterval);
					horse.getBukkitEntity().setVelocity(direction.multiply(currentSpeed));
					horse.positionChanged = true;
				}
			}
		};
		task.runTaskTimer(Main.instance, 0, updateInterval);
	}
	
	/**
	 * 计算理论速度（综合加速、急刹、目标速度）
	 */
	@Deprecated
	private double calculateTheoreticalSpeed () {
		// 加速阶段：按加速度提升速度（不超过maxSpeed）
		if ( targetSpeed > currentSpeed ) {
			return Math.min(currentSpeed + 0.2, targetSpeed);
		}
		// 减速阶段：按刹车系数降低速度（不低于baseSpeed）
		else if ( targetSpeed < currentSpeed ) {
			return Math.max(currentSpeed - brakeForce, 0);
		}
		// 稳定阶段：维持当前速度
		return currentSpeed;
	}
	
	/**
	 * 计算下一次播放声音的时间间隔（tick）
	 *
	 * @param volume       音量（决定声音传播距离）
	 * @param currentSpeed 当前飞行速度（米/秒）
	 *
	 * @return 下一次播放声音的时间间隔（tick，1秒=20tick）
	 */
	@Deprecated
	public long getNextSoundTime (double volume, double currentSpeed) {
		double soundDistance = volume * 16;
		double timeSeconds = soundDistance / currentSpeed;
		return (long) timeSeconds * 20;
	}
	
	@Deprecated
	private void updatePredictedLocation () {
		if ( ! isFlying || rider == null || horse == null ) {
			predictedLoc = null;
			return;
		}
		
		// 获取当前飞行参数
		Vector dir = direction.clone();
		long currentTime = System.currentTimeMillis();
		double timeDelta = (currentTime - lastUpdateTime) / 1000.0;  // 时间差（秒）
		
		// 预测垂直方向位移（重力影响）
		double verticalDisplacement = 0.5 * GRAVITY * timeDelta * timeDelta;  // s = 0.5 * a * t²
		
		// 预测水平方向位移（速度×时间，忽略空气阻力简化计算）
		Vector horizontalVelocity = dir.clone().multiply(currentSpeed);
		Vector horizontalDisplacement = horizontalVelocity.multiply(timeDelta);
		
		// 合成总位移（水平+垂直）
		Vector totalDisplacement = horizontalDisplacement.add(new Vector(0, - verticalDisplacement, 0));
		
		// 计算预测位置（当前位置 + 总位移）
		predictedLoc = horse.getBukkitEntity().getLocation().clone().add(totalDisplacement);
		
		// 缓存预测位置（可用于后续逻辑，如粒子效果或避障）
	}
	
	@Override
	public void close () throws Exception {
		// 1. 停止核心状态更新任务
		cancelTask();
		Eventer.conFly(rider);
		FlyHorse.flyControllers.remove(rider.getUniqueId());
		String name = rider.getName();
		
		// 2. 停止所有粒子效果任务
		if ( tpc_start != null ) tpc_start.stopOnce();
		if ( tpc_start1 != null ) tpc_start1.stopOnce();
		if ( tpc_boost != null ) tpc_boost.stopDurable();
		
		// 3. 清理声音资源（停止播放并释放）
		rider.stopSound(accelerateSound); // 停止加速音效
		// 若有其他声音任务（如soundTask），在此停止
		
		// 4. 重置玩家状态（避免残留效果）
		if ( rider != null && rider.isOnline() ) {
			rider.setInvulnerable(false);       // 关闭无敌状态
			rider.setFlying(false);             // 关闭飞行模式
			rider.stopSound(accelerateSound);   // 确保声音停止
		}
		
		if ( horse != null && ! horse.dead ) {
			horse.getBukkitEntity().setGravity(true);  // 恢复重力
			horse.getBukkitEntity().setSilent(false);  // 恢复声音
			FlyHorse.applySaddle(horse);               // 重新应用马鞍（可选）
		}
		
		// 6. 清理状态变量（避免内存泄漏）
		direction = null;
		predictedLoc = null;
		rider = null;
		horse = null;
		Logger.log("&a[INFO] &f飞控资源已主动回收 -> &d" + name);
	}
	
	/**
	 * 取消定时任务（插件卸载时清理）
	 */
	public void cancelTask () {
		if ( updateTask != null && ! updateTask.isCancelled() ) {
			updateTask.cancel();
			updateTask = null;
		}
	}
}