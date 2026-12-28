MachineInteractionEvents.configure(event => {
    for (const controller of [
        'basic_reactorcontroller', 'reinforced_reactorcontroller',
        'basic_turbinecontroller', 'reinforced_turbinecontroller',
        'energizercontroller', 'fluidizercontroller', 'reprocessorcontroller'
    ]) {
        let id = 'bigreactors:' + controller
        // 未成型或 ZeroCore 不提供结构信息时仍沿用点击面。
        event.useClickedFace(id)
        event.configureExtremeReactorsMultiblock(id, rule => {
            rule.onInteract(click => {
                const n = click.faceNormal
                click.standAt.right = n.right * 0.95
                click.standAt.forward = n.forward * 0.95
                click.standAt.up = n.up > 0 ? 1 : n.up < 0 ? -2 : -1
                click.lookAt.right = n.right * 0.5
                click.lookAt.forward = n.forward * 0.5
                click.lookAt.up = 0.5 + n.up * 0.5
            })
        })
    }
})
