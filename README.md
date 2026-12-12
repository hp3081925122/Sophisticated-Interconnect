# Sophisticated Interconnect

Minecraft 1.20.1 · Forge · Java 17。需要精妙背包和精妙核心，可搭配 Refined Storage 1、Applied Energistics 2 或 Tom's Simple Storage。

## 使用

- 手持次元拾取或次元磁吸升级，潜行右键已供电的 RS 控制器、AE2 网络节点或 Tom's 物品栏连接器，再装入背包。
- 贴身拾取时优先使用启用且匹配的已绑定次元拾取升级。远程吸附使用磁吸升级自己的绑定。网络未加载、拒收或容量不足时，剩余物品尝试放进背包。模组不会主动加载目标区块。
- 手持装有次元卸货升级的背包，潜行右键目标。RS 和 AE2 只尝试点击的方块。Tom's 和普通容器走精妙背包原生卸货。RS 写入需要插入权限。
- 旧版绑定只有坐标，升级后需重新绑定一次。拆除并替换目标方块后也需重新绑定。原方块仍在但其网络拓扑改变时，绑定跟随该方块。
- 配置文件 `SophisticatedInterconnect-common.toml` 的 `dimensionalMagnetRange` 默认 5 格，可设 1 至 64。每轮最多分别处理 64 个物品与经验球，大范围仍会增加实体查询成本。

## 开发与回归

使用 Java 17 执行 `.\gradlew.bat compileJava processResources`。开发客户端默认加载三个兼容模组，可用 `-Pnetworks=rs`、`-Pnetworks=ae2`、`-Pnetworks=toms` 或 `-Pnetworks=none` 隔离运行。

执行 `.\gradlew.bat runGameTestServer` 可在开发专服验证拾取、磁吸、卸货、经验转换和绑定限制。测试需要同时启用 RS 与 AE2。Tom's 1.7.1 在 Forge 开发专服的 DistExecutor 校验中会尝试加载客户端类，因此开发专服默认仅加载 RS 和 AE2。这个设置不影响客户端和发布包。

使用开发测试模组时，将 `-PtestMods=目录` 指向包含 Forge 版 self_mcp 0.3.0 的目录，并指定 `-PtestWorld=sophisticatedinterconnect-regression`。在专用测试存档中运行 `mctest.py run mctest/binding_test.py`。脚本会清空测试角色背包并重建测试区域。

## 来源与许可

本项目参考并改编了空枝霁雨（KZJY-Lve）的 [More Backpack Upgrades](https://github.com/KZJY-Lve/More-Backpack-Upgrades) 源码。将精妙背包升级与存储网络连接的原始创意归原模组及其作者所有。hp 负责本项目的版本适配、兼容扩展和维护。本项目沿用原模组的 [GNU LGPL 2.1](LICENSE)。

Sophisticated Interconnect uses and adapts code from [More Backpack Upgrades](https://github.com/KZJY-Lve/More-Backpack-Upgrades) by KZJY-Lve. The original concept belongs to that mod and its author. This project retains the original GNU LGPL 2.1 license.

请勿与原模组同时安装。升级旧存档前请先备份，只有坐标的旧升级需重新绑定。
