MachineInteractionEvents.configure(event => {
    // 工作站、工匠砧和输导孔从顶面操作，站位不受方块朝向限制。
    for (const block of [
        'crafting_station', 'part_builder', 'tinker_station',
        'tinkers_anvil', 'scorched_anvil', 'modifier_worktable', 'seared_duct', 'scorched_duct'
    ]) {
        event.setOperationFaces('tconstruct:' + block, 'up')
    }

    // 抽屉和加热器炉口位置较低。普通正面站位上移半格，脚底比方块底面低半格。
    for (const block of ['tinkers_chest', 'part_chest', 'cast_chest', 'seared_heater']) {
        event.setFrontHeightOffsets('tconstruct:' + block, 0.5)
    }

    // 上层可以在平地正对操作。下挖半格时，和同向的下层加热器共用站位。
    for (const block of ['seared_melter', 'scorched_alloyer']) {
        event.setFrontHeightOffsets('tconstruct:' + block, 0, -0.5)
    }
})
