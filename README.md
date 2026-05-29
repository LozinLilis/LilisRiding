# 🐴 LilisRiding

> 基于 Spigot 1.12.2 的高性能飞行坐骑插件，为你的服务器带来真实的物理飞行体验。

[![Java](https://img.shields.io/badge/Java-1.8-ED8B00.svg)](https://www.oracle.com/java/)
[![Spigot](https://img.shields.io/badge/Spigot-1.12.2-FFA500.svg)](https://www.spigotmc.org/)
[![Version](https://img.shields.io/badge/Version-1.1.0-blue.svg)]()

---

## ✨ 特性

- **飞行坐骑系统** —— 召唤普通马 / 骷髅马作为坐骑，支持骑乘后切换飞行模式
- **真实物理模拟** ——
  基于双曲正切曲线 $v(t) = v_{\max} \cdot \tanh\left(\frac{t}{\tau} + \operatorname{arctanh}\frac{v_0}{v_{\max}}\right)$
  的飞行速度模型，符合力学直觉
- **交互式 GUI 面板** —— 可视化管理界面，一键召唤、改名、召回
- **粒子特效系统** —— 飞行时生成拖尾光环粒子，支持动态扩散半径与连续渲染
- **智能碰撞保护** —— 俯冲角度 ≥60° 且前方存在实体方块时自动激活无敌状态
- **音效反馈** —— 加速、急刹、着陆均有对应的自然音效
- **权限飞行持久化** —— 通过权限节点控制飞行能力，插件卸载自动还原
- **数据持久化** —— 玩家自定义坐骑名称保存至 YAML 文件
- **Tab 补全** —— 全命令 Tab 补全支持

---

## 📦 依赖

| 依赖                                                     | 版本     | 说明                    |
|--------------------------------------------------------|--------|-----------------------|
| [Spigot / Paper](https://www.spigotmc.org/)            | 1.12.2 | 服务端核心                 |
| [ProtocolLib](https://github.com/dmulloy2/ProtocolLib) | 5.1.0+ | 协议监听，拦截载具操控数据包        |
| [LilisLib](https://github.com/LozinLilis/LilisLib)     | 0.0.1  | 自开发工具库（YAML、Item、NBT） |

---

## 🚀 快速开始

### 安装

1. 确保服务器已安装 **ProtocolLib** 及 **LilisLib**
2. 将 `LilisRiding.jar` 放入 `plugins/` 目录
3. 重启服务器或执行 `plugman load LilisRiding`

### 使用

所有命令统一入口为 `/fly_horse`（别名 `fh`、`lir`），仅 **OP** 可执行。

| 命令                     | 说明                               |
|------------------------|----------------------------------|
| `/fh summon <类型>`      | 召唤坐骑（`horse` / `skeleton_horse`） |
| `/fh summon <类型> <玩家>` | 为指定玩家召唤坐骑                        |
| `/fh rename <名称>`      | 重命名当前坐骑                          |
| `/fh vanish`           | 召回（清除）坐骑                         |
| `/fh ui`               | 打开坐骑管理 GUI                       |
| `/fh reload`           | 重载配置文件并清理所有坐骑实体                  |

### GUI 操作

在 GUI 界面中：

- **左键「召唤」** → 召唤普通马
- **右键「召唤」** → 召唤骷髅马
- **点击「改名」** → 进入聊天输入流程
- **点击「召回」** → 清除当前坐骑

---

## ⚙️ 配置

配置文件路径：`plugins/LilisRiding/config.yml`

```yaml
fly_perm: "manba"                 # 持久飞行权限节点

prefix: "&7[&b坐骑系统&7] "        # 全局消息前缀

飞控间隔: 2                        # 飞行控制更新周期（tick）

基础:
  移动速度: 0.32                   # 地面行走速度
  重量: 80                         # 马匹重量 (kg)，影响加速曲线

飞行:
  初速度: 0.1                      # 初始速度 (m/s)
  动力: 1                          # 推进力 (N)
  制动速度: 1                      # 急刹减速度
  最大速度: 1.2                    # 极限速度 (m/s)
  静默减速: 0.3                    # 松开摇杆后的自然减速
```

> **速度公式**：实际速度由双曲正切模型驱动，最终趋近于 `最大速度`。`动力 / 重量` 比值越大，加速越快。

---

## 🧱 项目结构

```
org.lozin
├── cache/
│   └── EntityCache.java              # 实体缓存管理
├── entity/
│   ├── FlyHorse.java                 # 飞行坐骑实体（召唤/消失/改名/马鞍）
│   ├── FlyableEntity.java            # 可飞行实体抽象基类
│   ├── fly/
│   │   └── FlyController.java        # 飞行物理控制器（核心：速度模型、粒子、音效、碰撞保护）
│   └── manager/
│       └── HorseManager.java         # 坐骑全局生命周期管理
├── lilisriding/
│   ├── Main.java                     # 插件主入口
│   ├── Eventer.java                  # 事件监听器（骑乘、飞行切换、UI交互）
│   ├── command/
│   │   ├── Commands.java             # 命令路由分发
│   │   └── flyhorse/
│   │       ├── C_Summon.java         # /fh summon
│   │       ├── C_Rename.java         # /fh rename
│   │       ├── C_Vanish.java         # /fh vanish
│   │       ├── C_UI.java             # /fh ui
│   │       └── C_Reload.java         # /fh reload
│   └── tab/
│       ├── Tabs.java                 # Tab 补全路由
│       └── flyhorse/
│           ├── T_Summon.java         # summon 补全
│           └── T_Top.java            # 顶层补全
├── particle/
│   └── TrailingParticleCircle.java   # 拖尾光环粒子引擎
├── ui/
│   └── UiFactory.java                # GUI 工厂（坐骑管理面板）
└── utils/
    ├── EntityManager.java            # 实体类型工具
    ├── NMSUtils.java                 # NMS 工具
    └── ...
```

---

## 🔧 构建

```bash
# 需预先安装 Spigot 1.12.2 NMS 至本地 Maven 仓库
mvn clean package
```

构建产物位于 `target/LilisRiding-1.1.0.jar`。

---

## 📄 协议

本项目为自用插件，未声明开源许可证。

---

## 👤 作者

**LozinLilis**

---

> *“抓好了，接下来是飞行时间！”* 🐎✨