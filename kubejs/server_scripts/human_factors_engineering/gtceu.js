MachineInteractionEvents.configure(event => {
    // 可选示例：禁止从电力高炉的线圈跳转。外壳仍可跳转，IO 保留自己的菜单。
    event.setGtRedirectBlacklist('gtceu:electric_blast_furnace', 'gtceu:*_coil_block')
})
