MachineInteractionEvents.configure(event => {
    event.setOperationFaces('thermal:device_collector', 'up')
    event.setOperationFaces('thermal:device_potion_diffuser', 'up')
    event.setOperationFaces('thermal:energy_cell', 'up')
    event.setOperationFaces('thermal:fluid_cell', 'up')

    // 红色线圈朝向是能量输出面。其余四个侧面加背面均可操作，竖装时也跟随线圈旋转。
    for (const pattern of ['thermal:dynamo_*', 'thermal_extra:dynamo_*']) {
        event.setOperationFaces(pattern, 'perpendicular_to_front', 'back')
    }
})
