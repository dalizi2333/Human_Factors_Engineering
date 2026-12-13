MachineInteractionEvents.configure(event => {
    // 顶面按来向选周围八格或正上方，其余五面正对点击面。
    event.setOperationFaces('fluidlogistics:copper_basket', 'up', 'down', 'north', 'south', 'east', 'west')
})
