MachineInteractionEvents.configure(event => {
    // 正面留给工作目标，两个等级都从顶部操作。
    for (const machine of [
        'blockbreaker', 'blockplacer', 'blockswapper', 'clicker',
        'dropper', 'fluidcollector', 'fluidplacer', 'sensor'
    ]) {
        event.setOperationFaces('justdirethings:' + machine + 't1', 'up')
        event.setOperationFaces('justdirethings:' + machine + 't2', 'up')
    }

    event.setOperationFaces('justdirethings:itemcollector', 'up')
    event.setOperationFaces('justdirethings:energytransmitter', 'up')
    event.setOperationFaces('justdirethings:experienceholder', 'up')
})
