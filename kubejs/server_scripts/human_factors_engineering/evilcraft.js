// Both blocks store the placer's horizontal direction. The visible front faces the placer.
MachineInteractionEvents.configure(event => {
    event.setOperationFaces('evilcraft:blood_chest', 'back_top')
    event.setOperationFaces('evilcraft:blood_infuser', 'back')
})
