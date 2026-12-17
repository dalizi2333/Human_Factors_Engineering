# ATM9 Expert 0.8.1

[整合包清单](https://www.curseforge.com/minecraft/modpacks/all-the-mods-9-expert/files/10233170) 使用 Minecraft 1.20.1 和 Forge 47.4.10。KubeJS、Rhino、AE2、Mekanism、沉浸工程与本分支的编译依赖一致。MBD2 只用于可选适配，无需加入整合包。本分支暂不做 GTCEu Modern 专项适配，不对整合包中的 GTM 设版本限制。GTM 8 的 ModularUI 和多方块跳转仅在 1.21.1 分支开发。

1. 使用 Java 17 构建 buildStandalone，复制整合包实例后只加入本体。保留原来的配置、任务和 KubeJS 脚本。
2. 测试熔炉、AE2 终端和 Mekanism 机器，分别空手、主手拿木棍、主手拿扳手、副手放石头。仅主手空手请求菜单时应自动站位。扳手和物品存取保留原交互。
3. 在副本中按需加入单个参考脚本，重载后对照脚本日志检查多方块。不要整目录覆盖实例脚本。
4. 记录方块 ID、朝向、点击面、菜单次数、到达与关窗后位置。清单匹配不代表已在游戏内验证。
