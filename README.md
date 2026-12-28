# 人因工程 · Human Factors Engineering

**Minecraft 1.21.1 · NeoForge 21.1.268 · Java 21（移植测试中）**

把熔炉放在地上，右键炉门，角色会趴下来对准炉口。把熔炉垫高一格，角色就能站着操作。工作台则从上方使用，站在桌角也能顺势低头合成。

人因工程让方块的摆放高度、朝向和周围空间影响操作姿势。主手空手右键触发菜单后，角色先移动并转向操作面，到位后打开方块原有的界面。界面打开期间角色保持位置，关掉界面就能继续走动。主手持物时保留方块原有行为，即使该物品不处理右键也不会触发自动站位。副手可以拿垫脚石。

## 为什么不在 Modrinth 发布

有一说一，这个项目我还真没亲手写过一行代码。玩法和交互规则由我设计，机器也是我在游戏里一台台试的，代码全是 Codex 写的。

[Modrinth 内容规则第 6.2 节](https://modrinth.com/legal/rules) 禁止公开发布主要或全部由生成式 AI 生成的项目。**我不会把人因工程发布到 Modrinth，也请大家不要代投或搬运过去。** 本项目的 [MIT 许可证](LICENSE) 保持不变。

## 安装

1. 把 `human-factors-engineering-1.21.1-0.1.0.jar` 放进实例的 `mods/`。**只玩原版内容，装好 NeoForge 和这个 JAR 即可**。不用下载整合包、安装 KubeJS 或复制示例配置。
2. 联机时，服务端和每位玩家的客户端都安装同一版本的模组。黑名单和站位规则由服务端决定。
3. 启动游戏，在空地上试试单箱、工作台和熔炉。第一次启动会生成 `config/human_factors_engineering-common.toml`。

| 你想做什么 | 从这里开始 |
| --- | --- |
| 某些方块照常开窗，不移动角色 | [TOML 黑名单教程](docs/Configuration.md) · [中文配置样例](config/human_factors_engineering-common.toml) |
| 改操作面、站位高度或多方块入口 | [KubeJS 脚本指南](docs/KubeJS.md) · [按模组拆分的脚本](kubejs/server_scripts/human_factors_engineering/) |
| 联调 1.21.1 | [ATM10 与 GTCEu 8](docs/NeoForge.md) |
| 联机安装、检查握手与多人交互 | [独立服务端复测](docs/Multiplayer.md) |
| 编译、跑独立服务端或接手开发 | [开发交接与回归检查](AGENTS.md) |

## 怎么摆更顺手

| 方块 | 默认操作方式 |
| --- | --- |
| 熔炉、高炉、烟熏炉 | 正对炉门。希望站着用时，把炉子放在一格高的台座上。 |
| 工作台、切石机、三种铁砧 | 俯看顶面。从四边或四角靠近都行，已站在方块上时可以原地俯看。 |
| 单箱、织布机、讲台 | 站在正前方俯看。 |
| 双箱、双陷阱箱 | 点左半或右半都会站在整箱正前方一格，俯看箱盖中缝。移动途中任一半被拆掉、替换或挡住，就取消开箱。 |
| 砂轮 | 落地可用前、顶、背三面，挂墙时从正前方操作轮面或顶面，吊装时用前后两面。点到支架会尝试转到合适的位置。 |

点击的位置和实际操作面可以不同。例如从熔炉侧边右键，角色也会去炉门前。移动沿直线进行，**不会绕墙**。机器四周尽量留出通道，狭窄空间可能发生穿墙或窒息。

**提示「需要副手准备垫脚石」时**，可以先搭好平台，也可以在副手拿一块圆石。目标位置缺少支撑时，模组会尝试临时放下一块，创造模式也会暂扣。正常关窗时会恢复原位置并优先把方块还到副手。垫脚石被拆掉或替换后不再返还，失去支撑会关窗。容器、床等方块不适合用来垫脚。

## 让某些方块保持原样

退出单人游戏或停服后，在配置文件的 `[machineApproach]` 下，将 `"minecraft:furnace"` 加到现有的 `excludedBlocks` 数组里，保存后重新启动。现在普通熔炉会直接打开，工作台仍会自动站位。

只想让双箱原地打开时，设为 `excludeDoubleChests = true`，单箱仍会自动站位。

**黑名单优先于脚本。** 排除某个方块后，它仍可按原有条件开窗，人因工程也会跳过对它的菜单入口限制和站位回调。还可以按方块实体类型、多方块部件或 AE2 终端分别排除，详见[配置教程](docs/Configuration.md)。

## 可选模组与参考包

本体处理方块右键过程中请求打开的受支持菜单，包括没有方块实体的工作台。普通物品存取、背包、实体菜单和纯客户端界面不在这个范围内。模组机器使用自定义开窗方式时，可能需要额外适配。

- **GTCEu Modern 8** 的单方块机器和多方块控制器从正面操作，继承 TieredIOPartMachine 的输入输出部件从顶面操作，包括物品总线、流体仓和能源仓。脚本可以覆盖默认操作面。已成型结构中，部件自己的交互优先。空手右键没有菜单的外壳或线圈，会走到控制器再打开它的菜单。可按结构配置[跳转黑名单](docs/KubeJS.md#gtceu-modern-8-多方块跳转)。
- 装有 **KubeJS 7** 时，可以用 `MachineInteractionEvents.configure` 指定操作面、高度和菜单入口。修改服务端脚本后执行 `/reload`。
- 可用 [KubeJS 多方块接口](docs/KubeJS.md#多方块的站位与视线) 为 Mekanism、沉浸工程、Immersive Convergence、Railcraft、Forestry 和 Extreme Reactors 定义站位、注视点和交互回调。
- **Railcraft Reborn** 的炼焦炉和高炉成型后，空手右键任意炉砖请求菜单，玩家都会走到最近的侧面炉口。炼焦炉站着操作，高炉趴在底层炉口前操作。木制蓄水罐就近选择四侧的中央位置。铁罐和钢罐优先选同一座罐上最近的阀门，没有阀门就找最近的液位计，两者都没有时沿用木罐的规则。脚本可为点中的方块覆盖操作面。
- **AE2** 线缆上的终端按安装面定位。只排除一个终端时，在配置中填写它的部件物品 ID。

本分支的适配目标是 [ATM10](https://www.curseforge.com/minecraft/modpacks/all-the-mods-10) 和 [GTCEu Modern 8.0.0](https://github.com/GregTechCEu/GregTech-Modern/tree/1.21)。GTM 为可选依赖，ATM10 无需额外安装。若安装 GTM，客户端和服务端均要求 8.0.0 或更高版本。详见[联调清单](docs/NeoForge.md)。可选的 `-reference.zip` 包含人因工程的示例脚本、中文配置和许可证，按需选取文件，已有实例请合并配置。不要把参考 ZIP 放进 `mods/`。

## 从源码构建

在项目根目录运行。Linux 或 macOS 下可将 `.\gradlew.bat` 换成 `./gradlew`。

```powershell
.\gradlew.bat buildStandalone
.\gradlew.bat referencePack
```

第一条命令生成 `build/libs/` 下的模组 JAR，第二条生成 `build/distributions/` 下的可选参考包。两项都可以在没有 CMI 压缩包的目录中执行。首次编译会下载 NeoForge 和兼容代码所需的编译依赖。

开发时可运行 `.\gradlew.bat ciCheck` 复现 [GitHub Actions](.github/workflows/ci.yml) 的自动检查。测试范围和联机复测步骤见[开发交接](AGENTS.md#自动化测试)。

## 许可证

本项目的原创代码、文档和参考脚本采用 [MIT 许可证](LICENSE)。分发时请保留版权声明和许可文本。Gradle Wrapper、Minecraft、Forge、CMI 和其他第三方项目各自的许可条款仍然适用。
