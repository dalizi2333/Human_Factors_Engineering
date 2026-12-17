# Human Factors Engineering 开发交接

本分支面向 Minecraft 1.21.1、NeoForge 21.1.268、Java 21。仅主手空手右键请求菜单时走位，副手可持垫脚石。目标是让玩家走到合适的位置再打开方块原有的菜单。只装 NeoForge 和本模组时，原版交互、姿势、垫脚石和黑名单都要能用。当前目标是 ATM10 和 GTCEu Modern 8.0.0 及以上版本，GTM 在两端均为可选依赖，见 [联调清单](docs/NeoForge.md)。下文涉及 CMI 和旧版 Forge 的说明仅供 1.20.1 分支参考。

先按任务阅读 [玩家说明](README.md)、[黑名单配置](docs/Configuration.md)、[KubeJS 接口](docs/KubeJS.md) 或 [CMI 联调](docs/CMI.md)。

## 从干净环境开始

从项目根目录使用 Gradle Wrapper。下表用 PowerShell，其他平台把 `.\gradlew.bat` 换成 `./gradlew`。使用 JDK 21。首次解析依赖需要联网。

| 任务 | 命令 | 查看结果 |
|---|---|---|
| 构建模组 | `.\gradlew.bat buildStandalone` | `build/libs/` 下的发布 JAR |
| 跑完整自动化检查 | `.\gradlew.bat ciCheck` | [自动化测试](#自动化测试)，还需 Node.js 20+ |
| 检查无其他模组时的行为 | `.\gradlew.bat runStandaloneClient` | `run/standalone/logs/latest.log` |
| 启动独立服务端 | `.\gradlew.bat runStandaloneServer` | `run/standalone-server/`，详见[联机复测](docs/Multiplayer.md) |
| 生成可选参考包 | `.\gradlew.bat referencePack` | `build/distributions/` 下的 ZIP |
| CMI 联调 | `.\gradlew.bat runClient` | 自备根目录的 `CMI-Beta-250-it.zip`，检查 `run/cmi/logs/` |

区分编译依赖和运行依赖。检查独立运行时，使用没有其他模组和旧配置的实例。涉及网络、Mixin 或可选依赖时，另用发布 JAR 在独立 Forge 服务端和匹配客户端验证，留意缺类、注入失败、握手失败。

## 去哪里改

可发布的 Java 代码在 `src/main/java/dev/goblincoders/humanfactors/`。资源、Mixin 清单、KubeJS 插件入口和模组元数据在 `src/main/resources/`。玩家可见的新文案同步更新 `zh_cn.json` 和 `en_us.json`。

| 问题 | 优先查看 |
|---|---|
| 点击不触发、开窗两次、误接管其他操作 | `mixin/` 中的 `BlockUseMixin`、`VanillaMenuMixin`、`GtMachineMenuMixin`，再查 `MachineApproach` 的 `withBlockUse` 和 `deferMenu` |
| 排除项、规则优先级、脚本重载 | `ApproachConfig`、`HumanFactorsKubeJSPlugin`、`WorkFaceRules` |
| 操作面、落脚点、视线、砂轮安装方向 | `MachineTargets`，姿势与支撑判定在 `MachineApproach` |
| 固定位置、移动同步、关窗后卡住 | `MachineApproach`、`ApproachMotion`、`ApproachNetwork`、`client/MachineApproachClient`、`TemporaryFooting` |
| 主机、代理方块、镜像、回调 | `MekanismBoundingInteraction`、`ImmersiveEngineeringInteraction`、`OperationStation`。两种集成都复用 `MekanismBoundingBlockRule` |

单台模组机器的操作面先看 `kubejs/server_scripts/human_factors_engineering/` 下对应的脚本。跨机器的选位算法和原版默认行为放在本体。GT 8 的结构跳转查 GtStructure、GtPatternRules 和 GtPatternBuilderMixin。只在原交互 PASS 且没有菜单请求时查询归属。结构黑名单只禁跳转，保留部件菜单。GT 8 的 TieredIOPartMachine 由 GtIoPartMixin 标记，默认顶面。普通机器和控制器使用原生朝向。切石机、三种铁砧、织布机、讲台和砂轮由 `WorkFaceRules.forBlock` 提供默认值，脚本可覆盖，移除脚本后应恢复。参考包无需重复注册。修改接口时同时核对参考脚本、示例与接口文档。

## 保持这些行为

- 从服务端方块右键上下文捕获开窗请求。普通物品存取、玩家背包和没有开窗请求的操作应保持原行为。多方块可能在 Forge 右键事件内先请求菜单，注意与随后方块使用事件去重。
- 区分点中的方块、菜单宿主和最终操作位。黑名单优先于脚本限制、回调和移动，命中时交还原交互。排查时也检查代理方块、主块以及 AE2 线缆和终端。
- 规则重载成功后一次发布，精确 ID 优先于通配。可选模组专用类型放在延迟加载的适配类或插件中，调用前检查相应模组。可选 Mixin 参考 `@Pseudo` 和字符串目标。客户端引用留在客户端入口。
- 服务端按玩家维护移动状态。收到对应序号的到达确认后，复核目标、结构和支撑，再打开一次原菜单。不要在复核时重放 `onInteract`。改变发包格式时同步编码、解码和协议版本。
- 双箱用 `ChestBlock.combine` 获取两半，站位和视线共用箱盖中点。到达时比较两半的方块实体，拆换任一半或挡住箱盖都要取消。默认 `excludeDoubleChests = false`。
- 关窗、失去支撑、超时、死亡和退出时都要释放控制。检查姿势、按键、临时方块和物品数量。垫脚石已被替换时保留新方块，避免重复返还。

## 自动化测试

[GitHub Actions](.github/workflows/ci.yml) 在推送、拉取请求及手动触发时运行 `ciCheck`。用 JDK 21 和 Node.js 22 可以复现 CI，确保 `javap` 与 `node` 在 PATH 中。无需 npm 安装依赖、图形桌面、CMI 压缩包或玩家存档。工作流只做检查，不发布文件。

| 单独运行的 Gradle 任务 | 测试范围 | 排查入口 |
| --- | --- | --- |
| `test` | GT 8 输入输出部件顶面、原版默认规则与覆盖、菜单限制、砂轮朝向、顶面九个站位、移动包编解码、黑名单及参考 TOML 与默认值的一致性 | `src/test/java/` 和 `build/reports/tests/test/index.html` |
| `runGameTestServer` | 验证 GT 8 开窗测试替身与主手限制，在 NeoForge 测试世界放置普通箱和陷阱箱，验证四向双箱、单箱、失效复核、排除开关与通配规则优先级 | `src/gameTest/` 和 `build/gameTest/logs/latest.log` |
| `testReferenceScripts` | Node.js 逐个执行参考脚本的注册入口，按编译后的 Java 事件方法核对调用 | `src/test/js/` 和终端中的脚本名 |
| `verifyPackages` | 构建发布 JAR 和参考 ZIP，逐项核对归档中的文件清单 | `gradle/verification.gradle`、`build/libs/` 和 `build/distributions/` |

新增规则时，纯几何和解析行为优先用 JUnit 验证。需要真实方块实体、邻居更新或注册表时用 GameTest。测试里的临时配置用内存副本，结束后恢复，避免 Forge 的文件监听器干扰下一项。客户端右键、握手、实际开窗、关窗后的移动和多人隔离按[联机复测](docs/Multiplayer.md)验收。脚本涉及 Rhino 或机器回调时再跑 [CMI 联调](docs/CMI.md)。

## 回归检查

按改动选择场景，记录环境、方块 ID、摆放方向、点击面、预期与实际位置、是否开窗、关窗后是否能自由移动。

1. 在**独立环境**用熔炉测正面、工作台测顶面、砂轮测落地／挂墙／吊装。把熔炉加入黑名单后重启，确认能原地打开。副手留空和持有方块时分别测试悬空位置。
2. 安装 **KubeJS** 后覆盖一种原版操作面，执行 `/reload`，核对 `logs/kubejs/server.log`。检查带规则的方块仍能被黑名单排除。
3. 测试**多方块**时分别右键主机和部件，旋转或镜像后重测。移动途中拆掉结构应取消开窗。验证 MBD2 时走客户端实际右键路径，只调用 `BlockState.use` 会漏掉 Forge 事件。

## 联调与发布边界

- `build.gradle` 管本体、独立客户端和服务端。`gradle/cmi.gradle` 将整合包依赖和开发补丁留在 CMI 任务里。改动构建逻辑后，在没有 CMI ZIP 的目录验证 `buildStandalone` 和 `referencePack`，再单独验证 `runClient`。
- 参考脚本和配置以根目录 `kubejs/`、`config/` 为准。联调时先比对实例的同名文件，保留手工修改。修改实例脚本后用 `/reload`，修改 Java 或 Mixin 后重启。
- `src/cmiDev/` 与 `src/cmiTools/` 仅用于开发实例及构建辅助。历史展示存档、`run/hfe-ld-test/` 和 `.gradle/cmi-preflight/` 的临时探针只在部分工作站存在。自动摆机、破坏结构等测试使用存档副本。
- 发布时分开检查本体 JAR 与可选参考包。只分发项目自己的成果。CMI 仅引用介绍和来源，不附整合包、第三方 JAR、解包内容、开发补丁、存档或日志。
