MachineInteractionEvents.configure(event => {
    // 只允许直接点击控制终端，保留模块自己的菜单。
    for (const controller of ['exchanger', 'syngas', 'steam_turbine', 'fuel_turbine']) {
        const id = 'advgenerators:' + controller + '_controller'
        event.useClickedFace(id)
        event.setMenuAccess(id, id)
    }
})
