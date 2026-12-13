MachineInteractionEvents.configure(event => {
    event.setOperationFaces('craftingstationjei:crafting_station', 'up')
    // 下半砖的桌面和站位一起下沉半格，上半砖和双层沿用整格高度。
    event.setOperationFaces('craftingstationjei:crafting_station_slab', 'slab_top')
})
