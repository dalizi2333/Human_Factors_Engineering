MachineInteractionEvents.configure(event => {
    // Titanium 把抽屉显示物品的那一面记在 subfacing。
    event.setOperationFaces('functionalstorage:*', 'property:subfacing')
})
