# 重矛 (Heavy Spear) Mod — Minecraft 26.4.1 (Fabric / Java 25)

这是一个兼容 **Minecraft 26.4.1**、使用 **Java 25** 与 **Fabric**（无混淆官方映射 `net.fabricmc.fabric-loom`）编写的 Mod。

## 核心内容

1. **新物品：重矛 (`heavyspear:heavy_spear`)**
   - 融合了原版**重锤 (Mace)** 与**矛 (Spear)** 的特性（包含 `kinetic_weapon`、`piercing_weapon`、`attack_range`、`use_effects` 等 26.4.1 战斗数据组件）。
   - 适配重锤与矛的**全部附魔**：致密（Density）、破甲（Breach）、风爆（Wind Burst）、突刺（Lunge）、锋利/亡灵杀手/节肢杀手、火焰附加、击退、抢夺、耐久、经验修补、消失诅咒。
   - 耐久 `2500`，免疫火焰和岩浆，可用沉重核心修复。
   - **风爆效果**：
     - 攻击时**下落高度 ≧ 3 格**，触发风爆冲击波（击退周围敌人 + 粒子音效 + 向上弹起 + 重置摔落伤害）。
     - **使用鞘翅向下俯冲**并命中目标时，同样触发风爆效果。
     - 若附魔了**风爆（Wind Burst）**，弹起高度、冲击半径和击退强度会随等级进一步增强。

2. **新物品：沉重模板 (`heavyspear:heavy_upgrade_smithing_template`)**
   - 可在**试炼密室不祥宝库**中概率获得（15%）。
   - 也支持合成（钻石 + 旋风棒 + 凝灰岩砖）及模板复制（7 钻石 + 1 凝灰岩砖 + 1 沉重模板 → 2 沉重模板）。

3. **锻造台配方**
   - 模板槽：**沉重模板** (`heavyspear:heavy_upgrade_smithing_template`)
   - 装备槽：**下界合金矛** (`minecraft:netherite_spear`)
   - 材料槽：**沉重核心** (`minecraft:heavy_core`)
   - 产物：**重矛** (`heavyspear:heavy_spear`)（保留原下界合金矛上的所有附魔与组件）

## 本地构建方法（需要 Java 25 与联网环境）

1. 确保本机已安装 **JDK 25** 与 **Gradle**（推荐 Gradle 9.x，或使用 IDE 如 IntelliJ IDEA 直接打开本项目目录）。
2. 在项目根目录运行：
   ```bash
   gradle build
   ```
3. 构建完成后，在 `build/libs/` 目录下找到 `heavy-spear-1.0.0+26.4.1.jar`，将其放入 Minecraft 26.4.1 的 `mods/` 文件夹即可。
4. 运行前置：**Fabric Loader `>= 0.20.1`** 与 **Fabric API `0.170.1+26.4.1`**。

> **说明**：如果 Fabric Loom 或 Fabric API 在你构建当天有更新的小版本，只需修改 `gradle.properties` 中的 `loom_version` / `loader_version` / `fabric_api_version` 即可。
