# 用 KubeJS 调整方块交互

[返回 README](../README.md) · [黑名单配置](Configuration.md) · [按模组拆分的示例](../kubejs/server_scripts/human_factors_engineering/)

人因工程负责让玩家移动到操作位置、转向目标，再打开方块原有的菜单。KubeJS 让你指定操作面、限制菜单入口，或为整台机器指定站位。**只想让某个方块恢复原模组的交互时，改黑名单即可，无需安装 KubeJS。**

| 想实现的效果 | 选用的接口 |
| --- | --- |
| 围着桌子从八个方向操作，也能站在桌子正上方 | [`setOperationFaces`](#操作面) 配 `up` |
| 让站位适应台阶、地柜和吊柜 | [`slab_top`、`front:偏移量`、`setFrontHeightOffsets`](#调整半格高度) |
| 点击不可操作的侧面时自动转到可用位置 | [`setOperationFaces`](#操作面) 或 [`useGrindstone`](#复用砂轮规则) |
| 六面都能操作，点顶面就站在正上方 | [`useClickedFace`](#顶面怎么选) |
| 只准从指定端口打开主机菜单 | [`setMenuAccess`](#限制菜单入口) |
| 点整台机器的任意可开窗部件，都走到同一个控制台 | [Mekanism 占位块和沉浸工程多方块](#多方块的站位与视线) |

## 单独重载交互规则

安装 KubeJS 后，权限等级 2 及以上的玩家或服务端控制台可执行 `/hfe reload`。命令按路径顺序重新读取 `kubejs/server_scripts/human_factors_engineering/` 及子目录里的所有 `.js` 文件，全部成功后一次替换规则。删除脚本会移除对应规则，清空目录会恢复默认规则。目录不存在、读取失败或执行报错时保留上一次的规则，详情见 `logs/latest.log`。

每个文件使用独立的 Rhino 环境，支持普通 JavaScript、`MachineInteractionEvents.configure` 和 `console`。`ServerEvents.tags` 回调会跳过。命令不会刷新配方、标签或 JEI。修改标签、使用其他 KubeJS 全局对象或脚本加载指令时，请执行原版 `/reload`。请把交互规则集中在上述目录，命令检测到其他服务端脚本含有 `MachineInteractionEvents` 时会拒绝替换，以免丢失规则。

## 写第一条规则

示例环境为 Minecraft 1.21.1、NeoForge、人因工程和 KubeJS 7。按 KubeJS 的要求装好其依赖。单人游戏在游戏实例内操作，联机时把规则放在服务端。

1. 新建 `kubejs/server_scripts/human_factors_engineering/hfe_example.js`，写入下方代码。
2. 进入世界，执行 `/hfe reload`。初次安装模组需先重启游戏或服务器。
3. 在空旷平地上放一个熔炉，站在任意一角点它的顶面。玩家会走到炉门正前方，低头看炉顶。点炉门则会对准门的中心。删掉这条规则再 `/hfe reload` 可恢复默认行为。

```js
MachineInteractionEvents.configure(event => {
    event.setOperationFaces('minecraft:furnace', 'front', 'front_top')
})
```

脚本配置的是原菜单打开时的行为。直接存取物品、切换模式等没有请求菜单的操作会照常执行。仅在客户端显示的画面、手持物品界面和实体菜单不适用。给普通方块加一条规则也不会凭空生成 GUI。

### 安装参考脚本

从 [`kubejs/server_scripts/human_factors_engineering/`](../kubejs/server_scripts/human_factors_engineering/) 选取需要的 `.js`，保持目录结构复制到实例。也可使用本项目 `referencePack` 生成的参考包。它只提供本项目的适配示例，相关模组和自定义方块需由目标实例提供。关于适配背景见 [CMI 说明](CMI.md)。

切石机和三种铁砧默认用 `up`，织布机和讲台用 `front_top`，砂轮按安装方式选位。这七个方块的规则已内置，只有自定义操作面时才需要写脚本覆盖。

一个文件可能同时包含附属模组的规则，例如 [`mekanism.js`](../kubejs/server_scripts/human_factors_engineering/mekanism.js) 也涉及 `mekanismgenerators` 和 `mekmm`。

## 操作面

`event.setOperationFaces(方块ID, 面1, 面2, …)` 需要至少一个操作面。可以从任意方向右键。点中的面可用时，优先在该面选位。未命中操作面或同一面有多个站位时，选择距离点击瞬间玩家脚底最近的候选位置，等距时取先写的那个。这里比较的是直线距离。

| 值 | 操作方式 |
| --- | --- |
| `front`、`back` | 正对机器的正面或背面。 |
| `left`、`right` | 机器朝向逆时针或顺时针转 90° 的一侧。朝向竖直时跳过这两个候选。 |
| `up`、`down` | 操作世界顶面或底面。底面站位在方块底面中心下方两格，视线向上。 |
| `north`、`south`、`east`、`west` | 固定的世界方向，不随机器旋转。 |
| `front_top`、`back_top` | 从机器正前方或正后方俯看顶面。没有水平朝向时等同于 `up`。 |
| `slab_top` | 按台阶的实际顶面高度操作。 |
| `prone_top` | 从外圈八格选位，强制趴下看方块中心。适合半格高的面板，只能单独使用。 |
| `front:0.5`、`front:-0.5` | 调整水平正面站位的脚底高度，仍看正面中心。可用其他有限数值。 |
| `perpendicular_to_front` | 取与朝向轴垂直的四面。横放时包括顶面和底面，竖放时包括四周。 |
| `property:subfacing` | 读取指定方块状态属性的实际方向。可替换为 `property:facing` 等。属性不存在或不是方向值时跳过。 |

`front` 通常读取方块状态里的 `facing`、`front` 或 `subfacing` 方向属性，缺少朝向时取 `up`。AE2 的可定向方块优先使用模型正面。沉浸工程本体及实现其多方块接口的部件按水平朝向的反方向取操作侧。`property:facing` 则直接读取属性原值。

没有可用的候选面时，系统通常使用正面。带水平朝向并实现 `LidBlockEntity` 的开盖箱子默认使用 `front_top`，潜影盒除外。显式操作面规则可覆盖这一默认值。

双箱默认使用 `front_top`。点击任一半都会站在整箱正前方，看向箱盖中缝。脚本指定的 `front_top` 和 `back_top` 分别从整箱的正面和背面看向中缝，其他操作面按点中的半边选位。

### 顶面怎么选

```js
MachineInteractionEvents.configure(event => {
    // 无论点击哪一面，最终都从上方操作
    event.setOperationFaces('minecraft:stonecutter', 'up')

    // 六面都能用。点顶面时按来向选择周围八格或正上方
    event.setOperationFaces('farmersdelight:wooden_basket',
        'up', 'down', 'north', 'south', 'east', 'west')

    // 六面都能用。点顶面时固定移到方块正上方
    event.useClickedFace('ae2:controller')

    // NASA 工作台只从正前方俯看。要同时允许正面操作，可再加 front
    event.setOperationFaces('ad_astra:nasa_workbench', 'front_top')
})
```

`up` 的九个站位按来向选取。玩家与方块已在同一竖列时选择正顶位，否则按水平来向每 45° 分一区。普通顶面规则不会逐格搜索绕障。正顶位也会接受支撑和姿势检查。

### 调整半格高度

设方块底面的世界高度为 Y。水平正面站位的脚底基准是 **Y − 1**，普通顶面站位的脚底基准是 **Y**。偏移量以格为单位，正值向上，负值向下。

```js
MachineInteractionEvents.configure(event => {
    event.setFrontHeightOffsets('tconstruct:seared_heater', 0.5)
    event.setFrontHeightOffsets('tconstruct:scorched_alloyer', 0, -0.5)
    event.setOperationFaces('farmersdelight:*_cabinet',
        'front:0.5', 'front_top', 'front:-0.5')
    event.setOperationFaces('craftingstationjei:crafting_station_slab', 'slab_top')
})
```

- **上下两层共用站位。** 加热器在 Y = 64 时，`0.5` 把脚底从 63 抬到 63.5。上方同向的合金炉在 Y = 65，两档分别是 64 和 63.5。站在下挖半格的地面时，两台设备可以共用落脚点。
- **橱柜。** 点柜门时在 Y − 0.5 和 Y − 1.5 之间就近选择。点顶面时站到正前方 Y 处俯看。要混用正面和其他面，就像这里一样写在一次调用里。
- **工作站台阶。** 具有原版台阶属性且为下半砖时，`slab_top` 将脚底和注视点一起降低半格。上半砖、双层台阶或缺少该属性时按 `up` 处理。

`setFrontHeightOffsets(id, 0, -0.5)` 等价于 `setOperationFaces(id, 'front', 'front:-0.5')`。至少提供一个有限数值。朝向竖直时忽略正面高度偏移。上述高度是目标值，实际动作还会根据地面和可用空间调整姿势。

### 复用砂轮规则

`event.useGrindstone('example:titanium_grindstone')` 可复用原版砂轮的选位逻辑。将示例 ID 换成实际方块 ID。方块应有原版水平朝向 `facing` 和安装属性 `face`，磨轮沿轴向占中间 8 像素，两侧支架按所在侧面处理。

| 安装方式 | 可用站位 |
| --- | --- |
| 落地 | 正面、顶面、背面 |
| 挂墙 | 正面、从正前方操作顶面 |
| 吊装 | 正面、背面 |

六面都可点击。先排除身体会被卡住的站位，优先使用已有支撑的位置，再按命中面和距离选位。全部被堵住时取消开窗。缺少对应属性时只按普通的正面、顶面、背面选位。

## 限制菜单入口

有些机器允许点外壳打开主机菜单。`event.setMenuAccess(菜单宿主, 允许点击的方块1, …)` 可以缩小这个范围。**第一个参数是提供菜单的方块 ID，后面才是玩家准星点中的方块 ID。** 宿主位置优先取菜单请求给出的坐标，其次取提供菜单的方块实体位置，最后取实际点击位置。

```js
MachineInteractionEvents.configure(event => {
    // 罐壳、阀门都有可能提供这个菜单，两个宿主都只接受点阀门
    const valve = 'mekanism:dynamic_valve'
    event.setMenuAccess('mekanism:dynamic_tank', valve)
    event.setMenuAccess(valve, valve)
    event.setOperationFaces(valve, 'up')
})
```

宿主和允许点击的方块都支持 `*` 通配。只写 `event.setMenuAccess(host)` 会阻止玩家通过受接管的方块右键打开这个菜单。写 `event.setMenuAccess(host, '*:*')` 则放行所有已有入口。没有配入口规则时默认放行。入口检查通过后，才会选站位或调用多方块回调。原模组仍决定这个方块能否打开菜单。

[黑名单](Configuration.md) 优先于入口限制和站位规则。被排除时直接交回原模组处理，原菜单仍可能正常打开。不要靠 `setMenuAccess` 实现服务器权限控制。

### GTCEu Modern 8 多方块跳转

主手空手右键已成型的结构时，部件自己的交互优先。输入总线、输出仓等照常打开自己的菜单。只有部件返回 `PASS`、未请求菜单、没有自己的菜单提供者，且能唯一确定已加载的控制器时，玩家才会走到控制器的操作面。GT 定义中的任意匹配位置和空气不参与。多个控制器共用一个方块时不跳转。

只让电力高炉从正前方操作顶面时，给控制器注册一个 `front_top` 操作面。直接点击控制器、从线圈或外壳跳转都会使用它。输入输出仓和其他机器保留各自的操作面。

```js
MachineInteractionEvents.configure(event => {
    event.setOperationFaces('gtceu:electric_blast_furnace', 'front_top')
})
```

这里的 `front_top` 固定站在正前方，视线对准控制器方块顶面中心。写成 `'front', 'up'` 会提供两个候选面，由点击面和距离决定选哪个。

给已有机器配置跳转黑名单时，将下面的规则放在服务端脚本中，修改后执行 `/reload`。

```js
MachineInteractionEvents.configure(event => {
    event.setGtRedirectBlacklist('gtceu:electric_blast_furnace', 'gtceu:*_coil_block')
})
```

第一个参数是控制器 ID，后面列出禁止跳转的部件 ID，均支持 `*`。上述例子使高炉线圈不再打开控制器，耐热外壳仍可打开。配置相同控制器时后一次调用覆盖前一次，精确控制器 ID 优先于通配。移除脚本再重载即可恢复。一个控制器需要排除多个部件时请一次列出。

自定义机器也可以在 GT 的 `MultiblockPatternBuilder` 上调用下面的方法。将它放在原有结构定义的 `build()` 之前。启动脚本里的结构修改需要重启。

```js
builder.hfeRedirectBlacklist('gtceu:*_coil_block', 'example:window')
return builder.build()
```

构造器和服务端脚本的排除项同时生效。命中任意一项只阻止跳转，部件自己的 GUI 不受影响。原有 TOML 黑名单仍优先。控制器的 `setMenuAccess` 规则按原始点击方块判断。到达时会再次检查结构、部件、控制器、权限与排除项。

### 特殊菜单

- **AE2** 的线缆终端按实际点到的部件及安装面定位。给 `ae2:cable_bus` 写普通操作面规则不能覆盖终端定位。只排除特定终端用 `excludedTerminals`，填部件物品 ID。排除整个线缆总线也会跳过挂载的终端。更多例子见 [AE2 脚本](../kubejs/server_scripts/human_factors_engineering/ae2.js)。
- **LDLib** 的方块实体菜单和能提供方块位置的 KubeJS 方块菜单沿用通用规则。无法定位到方块的自定义 LDLib 界面不适用。
- **MBD2** 由结构定义决定哪些部件可以转发开窗。点击有独立操作面规则的总线时按总线选位，其余允许转发的位置按控制器选位。途中拆除或重组成型结构会取消该次开窗。可参考 [控制器与总线示例](../kubejs/server_scripts/human_factors_engineering/cmi.js)。

## 多方块的站位与视线

在已装人因工程与 KubeJS 的环境中，各接口独立加载。缺少相应模组时会跳过注册，Mek 和沉浸工程接口还会给出警告。下方示例用 `Platform.isLoaded` 避免该警告。

| 方法 | 第一个参数 | 适用场景 |
| --- | --- | --- |
| `configureMekanismBoundingBlock(id, rule => { … })` | 菜单主机 ID | 主机带 Mekanism 的 `AttributeHasBounding`，点击的是主机或属于它的占位块。 |
| `configureForestryMultiblock(id, rule => { … })` | 点击的 Forestry 部件 | 林业成型农场和大型蜂房。 |
| `configureRailcraftMultiblock(id, rule => { … })` | 点击的 Railcraft 部件 | 已成型的 Railcraft 结构。 |
| `configureExtremeReactorsMultiblock(id, rule => { … })` | 点击的 Extreme Reactors 部件 | 已成型的 ZeroCore 结构。 |
| `configureImmersiveEngineeringMultiblock(id, rule => { … })` | 实际点到的成型方块或部件 ID | IE 锤击成型结构，或能通过 `master()` 找到主块的 IE 多格设备。菜单由该部件或同一结构提供。 |

普通单方块、Mek 的动态储罐等使用通用接口即可。专用规则匹配时优先于普通操作面规则。各接口共用下面的站位和回调。

### 先确定坐标

把主块的**底面中心**当作原点，长度单位为格。`forward` 从主块向操作侧伸出，`up` 向上，`right` 是把前方顺时针转 90° 得到的方向。例如操作侧在北面，正 `right` 就是东面。玩家站在机器正前方面对机器时，机器的右侧在玩家左手边。

| `rule` 字段 | 默认值 | 用法 |
| --- | --- | --- |
| `standAt` | 三轴为 0 | 脚底相对原点的位置，通常要显式设置，避免站进主块。 |
| `lookAt` | 三轴为 0 | 注视点相对原点的位置。玩家从最终姿势的眼睛看向该点。 |
| `lookDirection` | 三轴为 0 | 任一分量非零时改用该方向，忽略 `lookAt`。适合保持固定俯角。 |
| `followFacing` | `true` | 随主块水平朝向旋转。Mek 使用水平 `facing`，IE 使用操作侧。关闭或无水平朝向时以前方为北、右方为东。 |
| `moveFromMainBlock` | `true` | 关闭后，点主块时直接交还原菜单。 |
| `moveFromBoundingBlock` | `true` | 关闭后，点 Mek 占位块或 IE 非主块时直接交还原菜单。 |

三个向量都通过 `.right`、`.up`、`.forward` 分量赋值，支持负数和小数，必须是有限数值。两个移动开关在入口检查后生效，关闭的那类点击会跳过本规则的交互回调。

### Railcraft、林业与极限反应堆

这三套接口按点击的部件 ID 注册，支持同命名空间的 `*` 通配，精确 ID 优先。只在成型结构请求菜单时触发。三者使用固定世界轴，`right` 向东、`forward` 向北，`followFacing` 不改变这两个方向。卸载脚本或无法读取结构时沿用普通操作面规则。

- **Railcraft Reborn** 以实际主块为原点。`click.railcraftParts()` 返回同一座结构的部件数组，包含主块。每项的 `id` 为方块 ID，`right`、`up`、`forward` 为相对主块的偏移。`part.property('type')` 返回方块状态的字符串值，属性不存在时返回 `null`。见 [railcraft.js](../kubejs/server_scripts/human_factors_engineering/railcraft.js)。蒸汽炉对准双门中缝，蒸汽涡轮机就近选择侧面仪表，碎石机趴在最近的出料口前。高低压蒸汽锅炉从底层固体或液体燃烧室的外侧炉口中就近选择，趴下操作。旧配置若仍在 `excludedMultiblocks` 中列出 `railcraft:solid_fueled_firebox`、`railcraft:fluid_fueled_firebox`、`railcraft:low_pressure_steam_boiler_tank` 或 `railcraft:high_pressure_steam_boiler_tank`，需移除相应条目才能启用规则。
- **Forestry** 以点中的部件底面中心为原点。`click.forestryParts()` 返回同一座成型结构的部件数组，字段和 `property(name)` 用法与 Railcraft 相同。[forestry.js](../kubejs/server_scripts/human_factors_engineering/forestry.js) 为大型蜂房优先选最近的滤网，直接点击滤网、湿度调节器或分蜂器时对准该部件。农场优先选最近的控制器。找不到对应部件时，选择最近的侧面中央。走位不会替换原菜单。
- **Extreme Reactors** 以点击的控制器或部件为原点，`isMainBlock` 为 `true`。`click.structureMin()` 和 `click.structureMax()` 返回 ZeroCore 提供的世界坐标边界（含两端的 BlockPos）。[bigreactors.js](../kubejs/server_scripts/human_factors_engineering/bigreactors.js) 使用点击面法线选位。给 IO 部件注册时也要匹配其自身 ID。客户端挥手仍由本体处理。

在 `onInteract` 中设置 `click.prone = true` 可以强制趴下，`false` 保留原有碰撞判定。下面的例子让玩家趴在碎石机出料口前。实际选口和转向逻辑见参考脚本。

```js
MachineInteractionEvents.configure(event => {
    event.configureRailcraftMultiblock('railcraft:crusher', rule => {
        rule.onInteract(click => {
            // 仅示范从正北面的出料口操作，其他入口交还原菜单。
            if (click.clickedFace !== 'north') return click.useNativeMenu()
            const offset = click.clickedOffset
            const parts = click.railcraftParts()
            for (let i = 0; i < parts.length; i++) {
                let p = parts[i]
                if (p.right !== offset.right || p.forward !== offset.forward || p.up !== offset.up) continue
                if (p.property('output') !== 'true') break
                click.prone = true
                click.standAt.right = click.lookAt.right = p.right
                click.standAt.up = p.up
                click.standAt.forward = p.forward + 0.95
                click.lookAt.forward = p.forward + 0.5
                click.lookAt.up = p.up + 0.5
                return
            }
            click.useNativeMenu()
        })
    })
})
```


### Mekanism 示例

数字型采矿机的脚底目标在主机前方两格，视线落在前方 1.5 格、高 1.3 格的屏幕上。点主机或占位块都走到这处。

```js
MachineInteractionEvents.configure(event => {
    if (!Platform.isLoaded('mekanism')) return

    event.configureMekanismBoundingBlock('mekanism:digital_miner', rule => {
        rule.standAt.forward = 2
        rule.lookAt.forward = 1.5
        rule.lookAt.up = 1.3
    })
})
```

更多动态选位示例见 [Mek 脚本](../kubejs/server_scripts/human_factors_engineering/mekanism.js)。

### 沉浸工程示例

沉浸科技（Immersive Technology）使用 Immersive Convergence 多方块接口时，也可以用 `configureImmersiveEngineeringMultiblock`。沉浸工程与 Immersive Convergence 任一加载即可注册。脚本以结构主块的底面中心为原点。高级焦炭炉的主块在底角，炉口中心相对主块向左、向前各一格。固体和液体燃料锅炉燃烧室的炉门则在主块后方两格，参考脚本将落脚点设在炉门外的下半砖上。锅炉储罐将落脚点设在输出口旁的顶层方块内（`standAt.up = 1`），由碰撞检测自动抬升并趴下，视线对准输出口（`lookAt.up = 2`）。蒸馏器沿用红石面板选位，镜像时左右互换。

自动化工程师装配台的斜面中心偏离主块中心 7/16 格。结构镜像时偏移要换边。`mirrored` 标记结构是否镜像，脚本中的固定偏移不会自动翻转。

```js
MachineInteractionEvents.configure(event => {
    if (!Platform.isLoaded('immersiveengineering')) return

    event.configureImmersiveEngineeringMultiblock('immersiveengineering:auto_workbench', rule => {
        rule.standAt.forward = 2
        rule.standAt.up = -1
        rule.lookAt.forward = 1.14645
        rule.lookAt.up = 0.44195
        rule.onInteract(click => {
            const center = click.mirrored ? 7 / 16 : -7 / 16
            click.standAt.right = center
            click.lookAt.right = center
        })
    })
})
```

[沉浸工程脚本](../kubejs/server_scripts/human_factors_engineering/immersiveengineering.js) 还展示了怎样让多台机器共用红石面板，按玩家来向选择正面和两个斜角，以及怎样为炉顶保留四个角。文件里的 `redstonePanel` 和 `eightSides` 是示例自定义的函数。

### 根据本次点击改变站位

`rule.onInteract(click => { … })` 在服务端确认机器请求开窗、入口允许、移动开关开启后执行一次。修改 `click.standAt`、`click.lookAt` 或 `click.lookDirection` 只影响本次操作。以下代码可放进 `rule => { … }` 内，临时记录位置。调试时把它用作该规则唯一的 `onInteract`。

```js
rule.onInteract(click => {
    const p = click.clickedOffset
    console.info(`${click.hostId} 主块 ${click.mainBlockPos} 右 ${p.right} 上 ${p.up} 前 ${p.forward}`)
    click.useNativeMenu()
})
```

| `click` 提供的信息 | 含义 |
| --- | --- |
| `player`、`hostId` | 服务端玩家和匹配专用规则的方块 ID。Mek 取主机，IE 取被点部件。 |
| `mainBlockPos`、`clickedBlockPos`、`isMainBlock` | 主块、被点方块的世界坐标，以及两者是否相同。 |
| `mirrored` | IE 结构的镜像标记，Mek 为 `false`。 |
| `clickedFace`、`faceNormal` | 同一点击面的世界方向字符串（如 `'east'`）和局部法线向量。 |
| `clickedOffset` | 被点方块底面中心相对主块底面中心的局部偏移，适合区分上下层。 |
| `hitOffset`、`playerOffset` | 命中点、右键瞬间玩家脚底相对原点的局部偏移，适合区分左右和来向。 |

- 保持默认行为即可按本次站位移动。`click.cancel()` 拒绝本次开窗，`click.useNativeMenu()` 直接交还原菜单。回调抛出运行时异常或给目标写入非有限数值，会记录错误并取消本次移动开窗。
- `rule.onMenuOpened(click => { … })` 在到位且成功打开被接管的菜单后执行。`rule.onMenuClosed(click => { … })` 在这次固定结束、处理完临时垫脚石后执行。它们收到相同的点击上下文。未开窗、交还原菜单或取消时不会触发这两个回调。
- 每条专用规则的每种回调各保留一个。移动中会复核主机、部件和规则，失效时取消开窗。重载替换规则后，旧规则的关闭回调也会失效。

## 规则覆盖与排错

1. **先看日志。** 在服务端或单人实例查看 `logs/kubejs/server.log`。使用 `kubejs/server_scripts/`，修改后执行 `/reload`。发现 `MachineInteractionEvents` 未定义时，核对人因工程和 KubeJS 是否都已加载。
2. **确认方块 ID。** 用小写的 `命名空间:路径`，可用 `*` 匹配任意长度的字符，例如 `mekanism:*_energy_cube`。写完整注册名。方块通配在重载时展开，拼错的名称可能匹配不到任何方块。
3. **检查覆盖顺序。** 操作面、菜单入口、Mek 定位、IE 定位分别保存。每类内精确 ID 优先于通配，优先级一样时后注册的整条规则覆盖前一条。`setOperationFaces`、`setFrontHeightOffsets`、`useClickedFace` 和 `useGrindstone` 同属操作面类。要提供多个候选，写进同一次调用。
4. **确认重载结果。** 每次重载通过 `MachineInteractionEvents.configure` 重新收集规则。配置监听器抛错时这一轮不会发布新规则，先修复日志指出的脚本和行号。成功重载后，已删除的脚本规则不再生效。
5. **查排除项。** 对照 [TOML 配置说明](Configuration.md) 和 [默认配置](../config/human_factors_engineering-common.toml) 检查实际点击处、菜单宿主和 IE 主块的方块及方块实体类型。Mek 的 `mekanism:bounding_block`、转发请求的结构玻璃、AE2 线缆也可能命中旧黑名单。
6. **核对现场。** 换几个朝向，分别点主块、部件和非操作面。检查脚底有无支撑，必要时在副手准备可用的垫脚方块。用多方块回调调试时先记录 `clickedOffset` 与 `playerOffset`，确认坐标原点、正面及镜像，再确定站位。
