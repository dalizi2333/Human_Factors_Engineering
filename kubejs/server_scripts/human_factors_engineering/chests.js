MachineInteractionEvents.configure(event => {
    // 逐个模组限定箱型，避免覆盖血能箱、匠魂箱和带专用操作面的机器。
    for (const id of [
        'ae2:sky_stone_chest', 'ae2:smooth_sky_stone_chest',
        'ars_nouveau:archwood_chest', 'enderchests:ender_chest', 'enderio:vacuum_chest',
        'forestry:*_chest', 'framedblocks:framed_chest',
        'lootr:lootr_chest', 'lootr:lootr_trapped_chest', 'lootr:lootr_inventory',
        'mekanism:personal_chest', 'pneumaticcraft:reinforced_chest',
        'projecte:alchemical_chest', 'twilightforest:*_chest'
    ]) {
        event.setOperationFaces(id, 'front_top')
    }
})
