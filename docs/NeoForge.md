# 1.21.1 联调清单

[ATM10 8.7 清单](https://www.curseforge.com/minecraft/modpacks/all-the-mods-10/files/10130060) 中的 KubeJS、Rhino、AE2、Mekanism 和沉浸工程版本已固定为编译依赖。使用 Java 21 和 NeoForge 21.1.268。以下是验收步骤，尚未完成整包实测。旧版 CMI 的启动任务和参考存档只在 1.20.1 分支使用。

1. 在干净的客户端和独立服务端各装同一份 HFE。空手点熔炉、工作台、双箱。先走位，开窗一次，关窗后恢复控制。主手拿木棍再点，允许原地打开。主手空、副手拿石头时检查垫脚石放置与返还。
2. 单独复制 [ATM10](https://www.curseforge.com/minecraft/modpacks/all-the-mods-10) 实例。保留实例的脚本和配置，先只加本体。检查 AE2 线缆终端、Mekanism 加工机、沉浸工程多方块。记录整合包版本、点击方块、实际站位、菜单次数和关窗后移动。再按需合并参考脚本，并在重载后核对 KubeJS 日志。
3. 在另一个实例使用 [GTCEu Modern 8.0.0 开发分支](https://github.com/GregTechCEu/GregTech-Modern/tree/aa41a5245b029e3ba7ff90138413821cfdc4a8a4) 和它要求的依赖。测试单机和多方块控制器的四个朝向，要求站在正面。将物品总线、流体仓、ME 输入输出部件朝向不同方向，均应从顶面操作。普通空手右键走 MachineUIFactory，工具操作、手持物品菜单、无权限和黑名单应保留 GT 行为。移动途中替换机器应取消开窗。8.0.0 正式发布后用正式构建重跑。
4. 独立服务端双人同时操作相邻机器，检查握手、视角、位置和关闭菜单后的控制权。不要将测试实例、第三方 JAR 或存档放进发布包。

## 自动检查边界

GameTest 源集中的 MachineUIFactory、IMuiMachine 和 PosGuiData 是测试替身，只复现 GT 8 两个开窗方法的签名和局部变量。测试验证 Mixin 注入、空手限制和菜单规则，发布包不含这些类。真实机器、ModularUI 同步和多人交互仍需按上面的步骤复测。
