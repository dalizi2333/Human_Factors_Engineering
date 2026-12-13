MachineInteractionEvents.configure(event => {
    event.setOperationFaces('neoecoae:integrated_working_station', 'front', 'up')

    // 通讯接口和舱口可能接有管道。使用工作台式顶面选位，避免正对接口时与管道重叠。
    for (const block of [
        'storage_interface',
        'computation_interface',
        'crafting_interface',
        'input_hatch',
        'output_hatch',
        // 大型集成工作站的两个冷却液仓通过 LDLib 开菜单，均按工作台顶面选位。
        'large_integrated_working_station_input_hatch',
        'large_integrated_working_station_output_hatch'
    ]) {
        event.setOperationFaces(`neoecoae:${block}`, 'up')
    }
})
