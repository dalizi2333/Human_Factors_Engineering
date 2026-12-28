MachineInteractionEvents.configure(event => {
    // 灵歌附魔台的书放在台面，朝向只决定模型旋转。
    event.setOperationFaces('eidolon:soul_enchanter', 'up')
    event.setOperationFaces('eidolon:research_table', 'front_top')
    event.setOperationFaces('eidolon:scriptorium', 'front_top')
})
