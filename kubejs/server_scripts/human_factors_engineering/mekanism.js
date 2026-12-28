MachineInteractionEvents.configure(event => {
    event.setOperationFaces('mekanism:chemical_infuser', 'up')
    event.setOperationFaces('mekanism:electrolytic_separator', 'up')
    event.setOperationFaces('mekanism:*_energy_cube', 'up')
    event.setOperationFaces('mekanism:quantum_entangloporter', 'up')
    event.setOperationFaces('mekanism:logistical_sorter', 'up')
    event.setOperationFaces('mekmm:ambient_gas_collector', 'up')

    // 观察窗延伸到顶面。两种高度共用同一侧，点顶部时站在窗前俯视。
    for (const id of ['mekanism:antiprotonic_nucleosynthesizer', 'mekmm:replicator', 'mekmm:fluid_replicator']) {
        event.setOperationFaces(id, 'front', 'front_top')
    }
    event.setOperationFaces('mekanism:resistive_heater', 'front', 'back')
    event.setOperationFaces('mekanism:fuelwood_heater', 'left', 'right')
    event.setOperationFaces('mekanismgenerators:heat_generator', 'back')
    event.setOperationFaces('mekanismgenerators:bio_generator', 'back', 'back_top')
    event.setOperationFaces('mekanismgenerators:gas_burning_generator', 'up')
    // 小太阳能板仅半格高，趴在周围八格之一看板面。
    event.setOperationFaces('mekanismgenerators:solar_generator', 'prone_top')

    // 小风机从叶轮背面检修电机。机舱轴心高 72 像素，后盖距中轴约 8 像素。
    event.configureMekanismBoundingBlock('mekanismgenerators:wind_generator', rule => {
        rule.standAt.forward = -1
        rule.standAt.up = 3
        rule.lookAt.forward = -8 / 16
        rule.lookAt.up = 72 / 16
        // 在后排三格中就近站位。斜后方看侧盖，避开叶轮所在的正侧方。
        rule.onInteract(click => {
            const x = click.playerOffset.right
            if (Math.abs(x) <= 0.5) return
            const side = x > 0 ? 1 : -1
            click.standAt.right = side
            click.lookAt.right = side * 3.5 / 16
            click.lookAt.forward = -0.5 / 16
        })
    })

    // 高级太阳能的白色转轴在离底面 2.75 格处，正背两端均可操作。
    event.configureMekanismBoundingBlock('mekanismgenerators:advanced_solar_generator', rule => {
        rule.standAt.up = 1
        rule.lookAt.up = 2.75
        rule.onInteract(click => {
            const side = click.playerOffset.forward < 0 ? -1 : 1
            click.standAt.forward = side
            click.lookAt.forward = side * 3 / 16
        })
    })
    event.setOperationFaces('mekanism:thermal_evaporation_controller', 'front')
    event.setOperationFaces('mekanism:dynamic_valve', 'up')
    event.setOperationFaces('mekanism:*_chemical_tank', 'up')

    // 无线充电站从周围八格垫高一格操作，统一看向顶端中央。正上、正下点击也留在外圈。
    event.configureMekanismBoundingBlock('mekmm:wireless_charging_station', rule => {
        rule.followFacing = false
        rule.standAt.up = 1
        rule.lookAt.up = 45 / 16
        rule.onInteract(click => {
            const from = click.playerOffset
            const x = from.right
            const z = from.forward
            const slope = 0.4142135623730951 // tan(22.5 deg)
            click.standAt.right = Math.abs(x) > Math.abs(z) * slope ? (x > 0 ? 1 : -1) : 0
            click.standAt.forward = Math.abs(z) >= Math.abs(x) * slope ? (z < 0 ? -1 : 1) : 0
        })
    })

    // 点罐底或任意占位块都按最高一格的顶面选位。固定北为前，保持与工作台相同的八分区边界。
    const configureTankTop = (host, height) => {
        event.configureMekanismBoundingBlock(host, rule => {
            rule.followFacing = false
            rule.standAt.up = height - 1
            rule.lookAt.up = height
            rule.onInteract(click => {
                const from = click.playerOffset
                const x = from.right
                const z = -from.forward
                if (Math.floor(x + 0.5) === 0 && Math.floor(z + 0.5) === 0) return
                // tan(22.5°)，两个分量都越过分界时选斜角。
                const slope = 0.4142135623730951
                if (Math.abs(x) >= Math.abs(z) * slope) click.standAt.right = x > 0 ? 1 : -1
                if (Math.abs(z) >= Math.abs(x) * slope) click.standAt.forward = z > 0 ? -1 : 1
            })
        })
    }
    configureTankTop('mekmm:*_mid_chemical_tank', 2)
    configureTankTop('mekmm:*_max_chemical_tank', 3)
    // 聚变主机的四个侧面是框架，控制面板在顶面。
    event.setOperationFaces('mekanismgenerators:fusion_reactor_controller', 'up')

    // 站位和视线都以主机底面中心为原点，单位为格。
    // 两张桌子都只站在键盘前一格。屏幕在桌面后部，按倾斜 22.5° 后的屏幕中心瞄准。
    event.configureMekanismBoundingBlock('mekanism:modification_station', rule => {
        rule.standAt.forward = 1
        rule.lookAt.up = 1.36529
        rule.lookAt.forward = -0.17297
    })
    event.configureMekanismBoundingBlock('mekanism:security_desk', rule => {
        rule.standAt.forward = 1
        rule.lookAt.up = 1.26901
        rule.lookAt.forward = -0.15336
    })

    event.configureMekanismBoundingBlock('mekanism:digital_miner', rule => {
        rule.standAt.forward = 2
        rule.lookAt.up = 1.3
        rule.lookAt.forward = 1.5
    })
    // 双屏向机身中线偏 1 像素。玩家面向机器时，机器的右侧在玩家左手边。
    const configureStackedScreens = (host, screenRight) => {
        event.configureMekanismBoundingBlock(host, rule => {
            rule.lookAt.right = screenRight
            rule.lookAt.forward = 23 / 16
            rule.lookAt.up = 23 / 16
            rule.standAt.right = screenRight
            rule.standAt.forward = 2
            // 保持机底高度，按实际眼高低头看下方命令屏。
        })
    }
    configureStackedScreens('mekmm:large_heat_generator', -15 / 16)
    configureStackedScreens('mekmm:large_solar_neutron_activator', -15 / 16)
    configureStackedScreens('mekmm:large_antiprotonic_nucleosynthesizer', 15 / 16)

    // 大回旋只有玩家左手边的屏幕配有键盘。点右屏或机身也到左屏操作。
    event.configureMekanismBoundingBlock('mekmm:large_rotary_condensentrator', rule => {
        rule.standAt.right = 12 / 16
        rule.standAt.forward = 2
        rule.lookAt.right = 12 / 16
        rule.lookAt.forward = 23 / 16
        rule.lookAt.up = 27 / 16
    })

    // 大型燃气发电机只有中间一块操作屏，两翼是仪表。
    event.configureMekanismBoundingBlock('mekmm:large_gas_burning_generator', rule => {
        rule.standAt.forward = 2
        rule.lookAt.forward = 22 / 16
        rule.lookAt.up = 24 / 16
    })

    // 三联屏共用正中操作位。点任意一块屏幕或机身都站在中屏前，视线对准中屏中心。
    // 中屏高 1.125 格，脚下沉半格后，站姿眼高约 1.12 格。
    for (const host of ['mekmm:large_pigment_mixer', 'mekmm:large_chemical_infuser',
        'mekmm:large_electrolytic_separator']) {
        event.configureMekanismBoundingBlock(host, rule => {
            rule.standAt.forward = 2
            rule.standAt.up = -0.5
            rule.lookAt.forward = 17.75 / 16
            rule.lookAt.up = 18 / 16
        })
    }
    // 风机的操作台在 facing 的背面，随主机一同旋转。
    event.configureMekanismBoundingBlock('mekmm:large_wind_generator', rule => {
        rule.standAt.forward = -4
        rule.lookAt.forward = -3.0325
        rule.lookAt.up = 23 / 16
    })

    // 点上半块的侧面就站到那一侧。点底座、顶面或底面时，选四面中离玩家最近的一侧。
    const standByUpperWindow = click => {
        const feet = click.standAt
        if (click.clickedOffset.up === 1 && click.faceNormal.up === 0) {
            feet.right = click.faceNormal.right
            feet.forward = click.faceNormal.forward
        } else {
            const from = click.playerOffset
            if (Math.abs(from.right) > Math.abs(from.forward)) {
                feet.right = from.right > 0 ? 1 : -1
                feet.forward = 0
            } else {
                feet.right = 0
                feet.forward = from.forward < 0 ? -1 : 1
            }
        }
    }

    // 前排三格就近选位。正面有线缆时仍可正对操作，由通用碰撞判定决定是否趴下。
    event.configureMekanismBoundingBlock('mekanism:solar_neutron_activator', rule => {
        rule.standAt.forward = 1
        rule.lookAt.up = 15 / 16
        rule.lookAt.forward = 2 / 16
        rule.onInteract(click => {
            const x = click.playerOffset.right
            click.standAt.right = Math.abs(x) <= 0.5 ? 0 : (x < 0 ? -1 : 1)
        })
    })

    // 震源背面接电，左右有交叉支架，从敞开的正面看中央振动杆。
    event.configureMekanismBoundingBlock('mekanism:seismic_vibrator', rule => {
        rule.standAt.forward = 1
        rule.lookAt.up = 21.5 / 16
        rule.lookAt.forward = 2 / 16
    })

    // 从前方低头看搅拌轴与托盘的交点，避开后侧立柱。
    event.configureMekanismBoundingBlock('mekanism:pigment_mixer', rule => {
        rule.standAt.forward = 1
        rule.lookAt.up = 18 / 16
        rule.lookAt.forward = 1 / 16
    })

    // 离心工厂保留原有的固定俯角。
    event.configureMekanismBoundingBlock('mekmm:*_centrifuging_factory', rule => {
        rule.onInteract(click => {
            standByUpperWindow(click)
            click.lookDirection.right = -click.standAt.right * 0.5
            click.lookDirection.up = -0.31
            click.lookDirection.forward = -click.standAt.forward * 0.5
        })
    })

    // 按模型瞄准玻璃外表面中心。centerY 从主机底面量起，radius 是玻璃到中轴的距离。
    const configureUpperWindow = (host, window) => {
        event.configureMekanismBoundingBlock(host, rule => {
            rule.lookAt.up = window.centerY
            rule.onInteract(click => {
                standByUpperWindow(click)
                click.lookAt.right = click.standAt.right * window.radius
                click.lookAt.forward = click.standAt.forward * window.radius
            })
        })
    }
    configureUpperWindow('mekmm:*_planting_factory', { centerY: 21.5 / 16, radius: 6 / 16 })
    configureUpperWindow('mekmm:planting_station', { centerY: 22 / 16, radius: 6 / 16 })
    configureUpperWindow('mekanism:isotopic_centrifuge', { centerY: 21.5 / 16, radius: 4 / 16 })

    // 玻璃可能把菜单请求转给壳体或端口。按实际点击的部件限制入口。
    for (const [menuHosts, ports] of [
        [['mekanismgenerators:fission_reactor_casing', 'mekanismgenerators:fission_reactor_port'],
            ['mekanismgenerators:fission_reactor_port']],
        [['mekanismgenerators:fission_reactor_logic_adapter'],
            ['mekanismgenerators:fission_reactor_logic_adapter']],
        [['mekanismgenerators:fusion_reactor_logic_adapter'],
            ['mekanismgenerators:fusion_reactor_logic_adapter']],
        [['mekanismgenerators:turbine_casing', 'mekanismgenerators:turbine_valve', 'mekanismgenerators:turbine_vent'],
            ['mekanismgenerators:turbine_valve', 'mekanismgenerators:turbine_vent']],
        [['mekanism:boiler_casing', 'mekanism:boiler_valve'], ['mekanism:boiler_valve']],
        [['mekanism:induction_casing', 'mekanism:induction_port'], ['mekanism:induction_port']],
        [['mekanism:sps_casing', 'mekanism:sps_port'], ['mekanism:sps_port']]
    ]) {
        for (const host of menuHosts) {
            if (ports.length === 1) event.setMenuAccess(host, ports[0])
            else event.setMenuAccess(host, ports[0], ports[1])
        }
        for (const port of ports) event.setOperationFaces(port, 'up')
    }

    // dalizi2333 觉得“储罐只有阀门可以交互会更合理”。
    // 结构玻璃可能把开菜单请求转给罐壳或阀门，所以两个菜单宿主都配同一条规则。
    event.setMenuAccess('mekanism:dynamic_tank', 'mekanism:dynamic_valve')
    event.setMenuAccess('mekanism:dynamic_valve', 'mekanism:dynamic_valve')

    // 取消下面三行的注释，可从成型罐壳的六个面打开 GUI。
    // event.setMenuAccess('mekanism:dynamic_tank', 'mekanism:dynamic_valve', 'mekanism:dynamic_tank')
    // event.setMenuAccess('mekanism:dynamic_valve', 'mekanism:dynamic_valve', 'mekanism:dynamic_tank')
    // event.useClickedFace('mekanism:dynamic_tank')
})
