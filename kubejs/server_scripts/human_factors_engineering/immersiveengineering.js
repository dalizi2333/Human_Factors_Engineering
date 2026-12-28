// 沉浸工程和沉浸工业
MachineInteractionEvents.configure(event => {
    // 普通高炉和焦炉的主块都在炉体中心。整座炉子共用正面中央炉口，站在基座同一高度。
    const furnaceMouth = rule => {
        rule.standAt.forward = 2 + 6 / 16
        rule.standAt.up = -1
        rule.lookAt.forward = 1.5
        rule.lookAt.up = 0.5
    }
    event.configureImmersiveEngineeringMultiblock('immersiveengineering:blast_furnace', furnaceMouth)
    event.configureImmersiveEngineeringMultiblock('immersiveengineering:coke_oven', furnaceMouth)

    // 自动化工程师装配台整机共用斜木板正前方的唯一站位。
    // 模型板宽 30/16，中心偏离主块中心 7/16。视线取 45° 斜面上下沿的中点。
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

    // 装配机的九宫格在机器右侧，面板比外壳内缩 3/16 格，下面是红石端口。
    // 点击整机任意部件都看向九宫格，沿面板横向选正面或两侧斜位。
    event.configureImmersiveEngineeringMultiblock('immersiveengineering:assembler', rule => {
        rule.standAt.right = 2 + 6 / 16
        rule.standAt.up = -1
        rule.lookAt.right = 1 + 5 / 16
        rule.lookAt.up = 0.5
        rule.onInteract(click => {
            const offset = click.playerOffset.forward
            click.standAt.forward = Math.abs(offset) <= 0.5 ? 0 : offset > 0 ? 1 : -1
        })
    })

    // 大国工匠同款交互方式：熟练地拧动急停旋钮。
    // 更巧的是，这个红石接口插上拉杆还真能用来急停。
    // right、forward 是控制箱所在格相对主块的偏移。按面板横向来选正面或两角，给红石线留位置。
    const redstonePanel = (id, panel) => {
        event.configureImmersiveEngineeringMultiblock(id, rule => {
            rule.standAt.up = panel.baseMaster ? 0 : -1
            rule.lookAt.up = rule.standAt.up + 1.5
            rule.onInteract(click => {
                const mirror = click.mirrored ? -1 : 1
                const x = panel.right * mirror
                const z = panel.forward
                const side = panel.face === 'right' || panel.face === 'left'
                const normal = side ? (panel.face === 'left' ? -mirror : mirror) : panel.face === 'back' ? -1 : 1
                const offset = side ? click.playerOffset.forward - z : click.playerOffset.right - x
                const step = Math.abs(offset) <= 0.5 ? 0 : offset > 0 ? 1 : -1
                const distance = normal * (1 + 6 / 16)
                click.standAt.right = x + (side ? distance : step)
                click.standAt.forward = z + (side ? step : distance)
                click.lookAt.right = x + (side ? normal / 2 : 0)
                click.lookAt.forward = z + (side ? 0 : normal / 2)
            })
        })
    }
    redstonePanel('immersiveengineering:arc_furnace', { right: 2, forward: 2, face: 'front' })
    redstonePanel('immersiveengineering:fermenter', { right: -1, forward: 1, face: 'front' })
    redstonePanel('immersiveengineering:squeezer', { right: -1, forward: 1, face: 'front' })
    redstonePanel('immersiveengineering:mixer', { right: -1, forward: 1, face: 'front' })
    redstonePanel('immersiveengineering:refinery', { right: -2, forward: 0, face: 'front' })
    redstonePanel('immersiveindustry:car_kiln', { right: 1, forward: 0, face: 'right' })
    redstonePanel('immersiveindustry:chemical_reactor', { right: 0, forward: -1, face: 'back' })
    redstonePanel('immersiveindustry:industrial_electrolyzer', { right: 0, forward: 2, face: 'front' })
    redstonePanel('immersiveindustry:rotary_kiln', { right: 1, forward: 2, face: 'right' })

    // 合金窑主块在正面左下角。炉口跨两块砖的接缝，中心离底边约 10 像素。
    // 脚底低一格，平地自动趴下，挖低操作区后可以站立。
    event.configureImmersiveEngineeringMultiblock('immersiveengineering:alloy_smelter', rule => {
        rule.standAt.right = -0.5
        rule.standAt.forward = 1
        rule.standAt.up = -1
        rule.lookAt.right = -0.5
        rule.lookAt.forward = 0.5
        rule.lookAt.up = 10 / 16
    })

    // 四周留给输入输出管线，两种分拣器都从顶部操作。
    event.setOperationFaces('immersiveengineering:sorter', 'up')
    event.setOperationFaces('immersiveengineering:fluid_sorter', 'up')
    // 计量分配器沿朝向轴进出物品，横放、竖放都把这两个端面留给管线。
    event.setOperationFaces('immersiveengineering:item_batcher', 'perpendicular_to_front')

    // 工程师工作台沿用原版工作台的顶面九点选位。
    event.setOperationFaces('immersiveengineering:craftingtable', 'up')

    // forward 指向玩家。玩家面对桌面时，副块在玩家右边，即机器的负 right 方向。
    // 站在桌前一格，点击任一半都对准同一处桌面。
    const desk = (id, right, height) => {
        event.configureImmersiveEngineeringMultiblock('immersiveengineering:' + id, rule => {
            rule.standAt.forward = 1
            rule.standAt.right = right
            rule.lookAt.right = right
            rule.lookAt.up = height
        })
    }
    // 绿垫在模型 X = 6/16 到 22/16，中心距主块中心 6/16。
    desk('circuit_table', -6 / 16, 1 + 1 / 32)
    // 避开左侧台钳，选右边空桌面，向拼缝靠四分之一格。
    desk('workbench', -12 / 16, 1)

    // 只取外圈八格，正上方或正下方也不站到机器中心。
    const eightSides = (feet, aim, offset, centerRight, centerForward) => rule => {
        rule.followFacing = centerRight !== 0 || centerForward !== 0
        rule.lookAt.right = centerRight
        rule.lookAt.forward = centerForward
        rule.standAt.up = feet
        rule.lookAt.up = aim
        rule.onInteract(click => {
            const x = click.playerOffset.right - centerRight
            const z = click.playerOffset.forward - centerForward
            const slope = 0.4142135623730951 // tan(22.5°)
            click.standAt.right = centerRight + (Math.abs(x) > Math.abs(z) * slope ? (x > 0 ? offset : -offset) : 0)
            click.standAt.forward = centerForward + (Math.abs(z) >= Math.abs(x) * slope ? (z < 0 ? -offset : offset) : 0)
        })
    }
    // 玻璃罩三格共用底座，视线落在中间格底面中心。
    event.configureImmersiveEngineeringMultiblock('immersiveengineering:cloche', eightSides(0, 1, 1, 0, 0))
    // 强化高炉主块在第二层。漏斗底部的炉肩宽 6/16，外沿距中心 14/16。
    // 每轴从外沿内收 1/32，留出玩家半宽 0.3 格，视线仍对准漏斗口。
    event.configureImmersiveEngineeringMultiblock('immersiveengineering:advanced_blast_furnace', eightSides(2, 3, 27 / 32, 0, 0))

    // 高级焦炭炉主块在底角，炉口中心在左一格、前一格。炉肩高 3¼ 格。
    event.configureImmersiveEngineeringMultiblock('immersivetechnology:advanced_coke_oven',
        eightSides(3.25, 4, 7 / 8, -1, 1))

    // 固、液燃烧室的炉门在主块后两格，站在炉门外的下半砖上，瞄准两层交界处。
    for (const fuel of ['solid', 'liquid']) {
        event.configureImmersiveEngineeringMultiblock('immersivetechnology:boiler_' + fuel, rule => {
            rule.standAt.forward = -3
            rule.standAt.up = -0.5
            rule.lookAt.forward = -2.5
            rule.lookAt.up = 1
        })
    }

    // 罐顶输出口在 (0, 2, 1)，主块在 (2, 1, 2)。落脚点设在相邻顶层方块内，自动抬升趴在罐顶，给管道留位。
    event.configureImmersiveEngineeringMultiblock('immersivetechnology:boiler_tank', rule => {
        rule.standAt.forward = -1
        rule.standAt.up = 1
        rule.lookAt.forward = -1
        rule.lookAt.up = 2
        rule.onInteract(click => {
            const side = click.mirrored ? -1 : 1
            click.standAt.right = side
            click.lookAt.right = 2 * side
        })
    })

    // 蒸馏器的红石控制块在结构坐标 (2, 1, 2)，主块在 (1, 1, 1)。
    redstonePanel('immersivetechnology:distiller', { right: -1, forward: 1, face: 'front' })
    redstonePanel('immersivetechnology:melting_crucible', { right: -1, forward: 1, face: 'front' })
    // 太阳能塔主块在底角，红石控制块位于结构坐标 (2, 1, 1)。
    redstonePanel('immersivetechnology:solar_tower', { right: -2, forward: 1, face: 'left', baseMaster: true })

    // 沉浸原油的主块在底层。焦炭塔按模型上的红石工程块定位。
    redstonePanel('immersivepetroleum:distillation_tower', { right: 2, forward: 1, face: 'right', baseMaster: true })
    redstonePanel('immersivepetroleum:coker_unit', { right: 3, forward: 2, face: 'front', baseMaster: true })
    redstonePanel('immersivepetroleum:hydrotreater', { right: 1, forward: 1, face: 'front', baseMaster: true })
    redstonePanel('immersivepetroleum:derrick', { right: 2, forward: -1, face: 'right', baseMaster: true })

    // 炼钢坩埚四边留给预热器。四角台阶高 1/16，坩埚壁外沿距中心 18/16。
    // 站在台阶靠外处，给玩家半宽 0.3 格留出余量，俯视坩埚口。
    event.configureImmersiveEngineeringMultiblock('immersiveindustry:crucible', rule => {
        rule.followFacing = false
        rule.standAt.up = 2 + 1 / 16
        rule.lookAt.up = 3
        rule.onInteract(click => {
            const offset = 23 / 16
            click.standAt.right = click.playerOffset.right < 0 ? -offset : offset
            click.standAt.forward = click.playerOffset.forward < 0 ? -offset : offset
        })
    })

    /*
    // 调试焦炉时用下面的注册替换上面的 furnaceMouth 注册，输出坐标并保留原菜单行为。
    event.configureImmersiveEngineeringMultiblock('immersiveengineering:coke_oven', rule => {
        rule.onInteract(click => {
            const p = click.clickedOffset
            console.info(`${click.hostId} 主块 ${click.mainBlockPos} 右 ${p.right} 上 ${p.up} 前 ${p.forward} 镜像 ${click.mirrored}`)
            click.useNativeMenu()
        })
    })
    */
})
