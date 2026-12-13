# 在 CMI 中联调人因工程

[返回 README](../README.md) · [KubeJS 脚本](KubeJS.md) · [黑名单配置](Configuration.md) · [开发交接](../AGENTS.md)

[机械动力：构件与革新（CMI）整合包介绍](https://github.com/Eternal-Snowstorm/Create-Mechanism-and-Innovation/blob/main/readme/zh_cn.md)由整合包团队维护。人因工程目前以 CMI Beta 2.5.0 为主要适配目标。本项目不提供 CMI 整合包、第三方模组、整合包补丁或测试存档。

已有可运行的 CMI 实例，按第一节操作即可。需要调试 Java 或 Mixin 时，再准备第二节的开发实例。只想测试原版交互请用 `runStandaloneClient`，无需准备 CMI。

## 在已有实例中试用

1. 备份存档和实例里的同名脚本、配置。把人因工程发布 JAR 放到实例的 `mods/`，确认只有一个版本。联机时两端都要装。
2. 打开人因工程的 `-reference.zip`，按实例根目录对齐 `kubejs/` 和 `config/`。把需要的脚本放进 `kubejs/server_scripts/human_factors_engineering/`。单人放在本机实例，联机放在服务端。也可直接从[源码目录](../kubejs/server_scripts/human_factors_engineering/)选取。
3. 首次安装可以采用[中文 TOML 模板](../config/human_factors_engineering-common.toml)，也可以让模组生成配置。已有配置时逐项对照，**保留手动排除项**。双箱、占位方块、代理外壳、线缆总线和结构玻璃的排查见[检查已有配置](Configuration.md#检查已有配置)。
4. 检查脚本目录是否重复注册同一条规则。切石机、三种铁砧、织布机、讲台和砂轮已由本体处理，只有自定义操作面时才需要覆盖。
5. 首次装 JAR 后重启，进入测试世界。只改了服务端脚本时可执行 `/reload`，在 `logs/kubejs/server.log` 核对加载结果。不要把整个 ZIP 放进 `mods/` 或覆盖实例的整个 `kubejs/` 目录。

## 用 Gradle 启动开发实例

使用 Minecraft 1.20.1、Forge 47.4.10 和 Java 17。可用 JDK 21 启动 Gradle。若找不到 Java 17 工具链，设置环境变量 `CMI_JAVA17` 指向本机 JDK 17 的安装目录。

准备自己取得的 `CMI-Beta-250-it.zip`，放在项目根目录，与 `gradlew.bat` 同级。开发任务读取压缩包根部的 `manifest.json` 和 `overrides/`。普通启动器实例目录和源代码 ZIP 不具备相同结构。首次运行需要网络，客户端最大堆为 8 GB。

```powershell
# 在项目根目录运行，每条按需执行
.\gradlew.bat buildStandalone
.\gradlew.bat referencePack
.\gradlew.bat runClient
```

| 任务 | 用途 | 结果 |
| --- | --- | --- |
| `buildStandalone` | 只构建可发布的本体，不读取 CMI 压缩包 | `build/libs/human-factors-engineering-0.1.0.jar` |
| `referencePack` | 单独打包本项目的 TOML 样例与服务端脚本 | `build/distributions/human-factors-engineering-0.1.0-reference.zip` |
| `runClient` | 读取本地 CMI 版本清单、准备资源与补丁并启动开发客户端 | `run/cmi/` |

开发客户端从源码加载本体，不要再往 `run/cmi/mods/` 放一份本体 JAR。开发实例会从压缩包恢复同名的整合包文件，**不要把个人日常实例当作开发目录**。构建逻辑见 [gradle/cmi.gradle](../gradle/cmi.gradle)。

### 脚本改了，为什么没有生效

`runClient` 只给开发实例补齐缺少的人因工程脚本，已有同名文件会保留。因此改了仓库里的脚本，再次启动仍可能用到旧版本。先对比两份文件。以雷达天线为例，可在 PowerShell 中执行以下命令。

```powershell
$rule = 'kubejs/server_scripts/human_factors_engineering/cmi.js'
$live = Join-Path 'run/cmi' $rule
Compare-Object (Get-Content -LiteralPath $rule -Encoding UTF8) (Get-Content -LiteralPath $live -Encoding UTF8)
```

确认实例没有要保留的修改后，执行 `Copy-Item -LiteralPath $rule -Destination $live`，然后在游戏里执行 `/reload`。反过来，如果直接在实例里调试，记得把验证过的修改合并回仓库。参考包只读根目录的脚本和配置。

## 怎么判断联调通过

先检查 `run/cmi/logs/latest.log` 和 `run/cmi/logs/kubejs/server.log`，再进入存档副本，用真正的客户端右键测试。观察角色在哪一格、朝向哪里、菜单是否正确、关窗后能否走动。单独调用 `BlockState.use` 会跳过部分 Forge 右键事件，可能漏掉 MBD2 开窗。

| 检查对象 | 操作和预期 |
| --- | --- |
| 单方块 | 从斜侧点木篮顶面，应留在近侧看篮顶。正上方点顶面应原地俯看。 |
| CMI 主机 | 先按整合包定义完成成型。多元钻探机的三种结构都从主机正面操作，雷达天线从正前方俯看控制台。 |
| 总线和外壳 | 右键可转发的输入或输出总线，角色对准总线顶面，打开所属主机菜单。单独放置总线没有独立 GUI。未开放的外壳沿用结构定义。 |
| Mek 和沉浸工程 | 分别点主机和远端部件，再旋转或镜像重测。数字型采矿机应对准屏幕，电弧炉应对准红石控制箱。 |
| 取消与恢复 | 在存档副本里测试途中拆除结构、开窗时失去支撑、关闭菜单。检查是否残留强制姿势或临时垫脚石。 |

仓库不包含展示存档。请在自己的测试世界中摆放样品。要检查联机行为，另见[独立服务端复测](Multiplayer.md)。

## 开发环境和发布物的边界

- `src/cmiDev/` 只给开发客户端提供模型偏移、渲染兼容和脚本适配。构建会在开发实例中调整部分配方加载、组件 ID 及脚本适配方式，保留原压缩包。
- `src/cmiTools/` 负责开发环境的补丁转换和依赖调整。若启动卡在补丁阶段，先检查整合包版本、清单、下载结果和首条报错。不要把转换后的文件复制到普通游戏实例。
- 对外提供本体 JAR 和可选参考包即可。`run/`、`.gradle/`、`build/cmi/` 和原始整合包压缩文件都留在本机。
