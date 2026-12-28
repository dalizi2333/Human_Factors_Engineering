MachineInteractionEvents.configure(event => {
    event.setOperationFaces('ae2:wireless_access_point', 'up')
    event.setOperationFaces('ae2:cell_workbench', 'up')

    // 只限制右键 CPU 本体。终端查看合成状态不受影响。
    const monitor = 'ae2:crafting_monitor'
    for (const host of [
        monitor, 'ae2:crafting_unit', 'ae2:crafting_accelerator',
        'ae2:*_crafting_storage', 'extendedae_plus:*x_crafting_accelerator'
    ]) {
        event.setMenuAccess(host, monitor)
    }
    event.setOperationFaces(monitor, 'property:facing')

    // 链接仓和控制器都正对实际点击面，不避开环框或相邻控制器。
    const chamber = 'ae2:quantum_link'
    event.setMenuAccess('ae2:quantum_ring', chamber)
    event.setMenuAccess(chamber, chamber)
    event.useClickedFace(chamber)
    event.useClickedFace('ae2:controller')
})
