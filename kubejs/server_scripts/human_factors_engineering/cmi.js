MachineInteractionEvents.configure(event => {
    // 物品、流体、气体、能量及钻探机冷却总线均从顶面操作，站位不限方向。
    event.setOperationFaces('cmi:*_input_bus', 'up')
    event.setOperationFaces('cmi:*_output_bus', 'up')

    // 三种钻探结构共用同一个控制器。
    for (const controller of [
        'chemical_reactor', 'reinforced_chemical_reactor', 'electrolyzer',
        'electronic_blast_furnace', 'reinforced_coke_oven', 'multi_type_driller'
    ]) {
        event.setOperationFaces('cmi:' + controller, 'front')
    }

    // 雷达天线的控制台朝上，站在正前方低头操作。
    event.setOperationFaces('cmi:radar_antenna', 'front_top')
})
