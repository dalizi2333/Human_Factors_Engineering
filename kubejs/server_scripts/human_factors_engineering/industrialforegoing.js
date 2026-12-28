MachineInteractionEvents.configure(event => {
    for (const machine of ['block_breaker', 'block_placer', 'fluid_collector', 'fluid_placer']) {
        event.setOperationFaces('industrialforegoing:' + machine, 'up')
    }
})
