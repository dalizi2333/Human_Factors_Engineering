# 用黑名单保留方块的原有交互

想让某个方块照常打开界面，且不再移动玩家，就把它加入黑名单。**黑名单优先于所有人因工程脚本**，命中时连同站位回调和 `setMenuAccess` 限制一起跳过。方块自身的开窗条件和权限检查仍然有效。

## 让熔炉照常打开

1. 第一次启动后，找到 `config/human_factors_engineering-common.toml`。单人游戏改当前实例的文件，联机改服务端的文件。这个配置对该实例下的所有存档生效，无需安装 KubeJS。
2. 退出游戏或停止服务端，备份文件。在 `[machineApproach]` 下找到 `excludedBlocks`，把 `"minecraft:furnace"` 加进现有数组，条目间用半角逗号分隔。使用[带中文注释的默认配置](../config/human_factors_engineering-common.toml)时，可以直接取消熔炉示例行的注释。
3. 保存并重新启动，空手右键普通熔炉。它应直接打开，工作台仍会触发站位。删除刚加的条目即可恢复。

如果只玩原版，也可以使用下面这份最小配置。它会清空默认的模组排除项，已有模组的实例建议保留原列表，按上面的步骤追加。

```toml
[machineApproach]
excludedBlocks = ["minecraft:furnace"]
excludedBlockEntities = []
excludedTerminals = []
excludedMultiblocks = []
excludeDoubleChests = false
```

## 按什么排除

| 设置项 | 填写内容 | 适用场景 |
| --- | --- | --- |
| `excludedBlocks` | 方块 ID | 只排除某个方块，或用 `"example:*"` 排除一个模组的方块。 |
| `excludedBlockEntities` | 方块实体类型 ID | 排除共用同一种方块实体的多个方块。没有方块实体的工作台等请用 `excludedBlocks`。 |
| `excludedTerminals` | AE2 终端部件的物品 ID | 用 `["ae2:terminal"]` 单独排除 ME 终端，保留 ME 合成终端。 |
| `excludedMultiblocks` | 主机、部件或占位方块的方块 ID | 便于集中维护多方块名单。此列表与 `excludedBlocks` 合并判断，不要求结构已经成型。 |
| `excludeDoubleChests` | 布尔值，默认 `false` | 设为 `true` 时，普通双箱和双陷阱箱原地打开。单箱仍按其他规则处理。 |

四个列表都用小写注册名，包含命名空间。星号 `*` 可以匹配零个或多个字符，匹配范围是完整 ID。例如 `"minecraft:*furnace"` 同时匹配普通熔炉和高炉，烟熏炉的 ID 为 `minecraft:smoker`，需要另加。列表可以留空 `[]`。若想临时关闭所有方块接管，可在 `excludedBlocks` 中追加 `"*:*"`。

## 为什么删掉一条后仍然没有移动

一次交互可能涉及两个位置。人因工程检查**点到的方块**和**实际提供菜单的方块**，各自的方块 ID、方块实体类型任一匹配就保留原交互。精确的脚本规则也无法抵消通配符排除。

- **Mekanism** 的数字型采矿机要同时检查主机和 `mekanism:bounding_block`。如果只想让动态储罐从阀门开窗，请保留脚本的菜单限制，并让罐体和阀门都不命中黑名单。排除罐体反而会让点击罐体时沿用 Mekanism 原有行为。
- **沉浸工程** 的多方块还会检查能识别到的主块。从其他部件右键时，主块上的排除仍然有效。
- **AE2** 终端挂在线缆上。把 `ae2:cable_bus` 加进方块或方块实体名单，会让挂载的终端一起跳过接管。只想排除一种终端时，用 `excludedTerminals`。

## 检查已有配置

已有实例会保留写入 TOML 的值。按需对照[默认配置](../config/human_factors_engineering-common.toml)，保留自己有意添加的条目。添加脚本或执行 `/reload` 都不会自动移除已有的排除项。

| 希望恢复接管的对象 | 需要检查的配置 |
| --- | --- |
| 双箱 | 设为 `excludeDoubleChests = false`，再核对方块及方块实体名单。若另行排除了 `minecraft:chest`，普通单箱和双箱都会原地打开。 |
| AE2 线缆终端 | 在 `excludedBlocks` 和 `excludedBlockEntities` 中，将过宽的 `"*:*cable*"` 缩小为 `"*:*cable"` 和 `"*:cable_duct"`。 |
| AE2 合成监控器、Mek 占位块或转发菜单的结构玻璃 | 在两个方块 ID 列表和方块实体名单中检查 `ae2:crafting_monitor`、`mekanism:bounding_block` 以及对应玻璃的注册名和通配符。 |
| MBD2 代理外壳 | 在方块和方块实体名单中，将 `"mbd2:*"` 缩小为 `"mbd2:fake_machine"`。 |

需要改变玩家站在哪一面、允许从哪个部件开窗时，参阅 [KubeJS 脚本指南](KubeJS.md)。
