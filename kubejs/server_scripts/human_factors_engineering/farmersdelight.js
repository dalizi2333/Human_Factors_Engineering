MachineInteractionEvents.configure(event => {
    // 顶面按来向选周围八格或正上方，其余五面正对点击面。
    for (const basket of ['bamboo_basket', 'wooden_basket']) {
        event.setOperationFaces('farmersdelight:' + basket, 'up', 'down', 'north', 'south', 'east', 'west')
    }

    // 地柜前下挖半格看柜门，平地上从正前方看顶面，吊柜前踩半砖看柜门。
    event.setOperationFaces('farmersdelight:*_cabinet', 'front:0.5', 'front_top', 'front:-0.5')
})
