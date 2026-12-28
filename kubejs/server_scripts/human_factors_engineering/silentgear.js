MachineInteractionEvents.configure(event => {
    event.setOperationFaces('silentgear:metal_alloyer', 'front_top')
})

ServerEvents.tags('block', event => {
    if (Platform.isLoaded('silentgear')) {
        event.add('human_factors_engineering:forward_use_above', 'silentgear:metal_alloyer')
    }
})
