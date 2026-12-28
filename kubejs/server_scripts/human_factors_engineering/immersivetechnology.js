MachineInteractionEvents.configure(event => {
    for (const type of ['item', 'fluid', 'energy']) {
        event.setOperationFaces('immersivetechnology:trash_' + type, 'up')
    }
})
