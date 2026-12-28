MachineInteractionEvents.configure(event => {
    event.setOperationFaces('cookingforblockheads:cooking_table', 'front_top')
    event.setOperationFaces('cookingforblockheads:oven', 'front_top')
    event.setOperationFaces('cookingforblockheads:*_oven', 'front_top')
    event.setOperationFaces('cookingforblockheads:counter', 'front_top')
    event.setOperationFaces('cookingforblockheads:cabinet', 'front:0.5', 'front_top', 'front:-0.5')
})
