MachineInteractionEvents.configure(event => {
    event.setOperationFaces('railcraft:advanced_item_loader', 'up')
    event.setOperationFaces('railcraft:advanced_detector', 'up')
    event.setOperationFaces('railcraft:train_dispenser', 'up')

    // 以主块为原点，right 向东、forward 向北。目标是面板所在方块的底面中心。
    function panel(click, right, up, forward, dr, df, prone) {
        click.standAt.right = right + 0.95 * dr
        click.standAt.forward = forward + 0.95 * df
        click.standAt.up = prone ? up : up - 1
        click.lookAt.right = right + 0.5 * dr
        click.lookAt.forward = forward + 0.5 * df
        click.lookAt.up = up + 0.5
        click.prone = prone
    }

    function nearestPanel(property, value, prone) {
        return rule => rule.onInteract(click => {
            const parts = click.railcraftParts()
            let best = null
            let distance = Infinity
            let sumR = 0, sumF = 0
            for (let i = 0; i < parts.length; i++) {
                let p = parts[i]
                sumR += p.right
                sumF += p.forward
                if (p.property(property) !== value) continue
                let r = click.playerOffset.right - p.right
                let f = click.playerOffset.forward - p.forward
                let d = r*r + f*f
                if (d < distance) {
                    distance = d
                    best = p
                }
            }
            if (!best) return click.useNativeMenu()
            const dr = Math.sign(best.right - sumR / parts.length)
            const df = Math.sign(best.forward - sumF / parts.length)
            if (Math.abs(dr) + Math.abs(df) !== 1) return click.useNativeMenu()
            panel(click, best.right, best.up, best.forward, dr, df, prone)
        })
    }

    // 蒸汽炉正面两扇门的中缝，视线落在把手高度。
    event.configureRailcraftMultiblock('railcraft:steam_oven', rule => {
        rule.onInteract(click => {
            const parts = click.railcraftParts()
            let left = null, right = null
            let dr = 0, df = 0, outer = -Infinity
            // 前后两层都可能标着 door_top_*，只取沿 facing 最靠外的门板。
            for (let i = 0; i < parts.length; i++) {
                let p = parts[i]
                let type = p.property('type')
                if (type !== 'door_top_left' && type !== 'door_top_right') continue
                let front = p.property('facing')
                let r = front === 'east' ? 1 : front === 'west' ? -1 : 0
                let f = front === 'north' ? 1 : front === 'south' ? -1 : 0
                if (!r && !f) continue
                let depth = r * p.right + f * p.forward
                if (depth > outer) {
                    outer = depth
                    dr = r
                    df = f
                    left = right = null
                }
                if (depth !== outer || dr !== r || df !== f) continue
                if (type === 'door_top_left') left = p
                else right = p
            }
            if (!left || !right) return click.useNativeMenu()

            panel(click, (left.right + right.right) / 2, left.up,
                (left.forward + right.forward) / 2, dr, df, false)
            click.lookAt.up = left.up
        })
    })

    event.configureRailcraftMultiblock('railcraft:steam_turbine', nearestPanel('type', 'window', false))
    event.configureRailcraftMultiblock('railcraft:crusher', nearestPanel('output', 'true', true))

    // 只把底层燃烧室朝外的面作为操作位。角块有两个炉口，中央块没有。
    function boiler(click) {
        const parts = click.railcraftParts()
        let minR = Infinity, maxR = -Infinity, minF = Infinity, maxF = -Infinity
        for (let i = 0; i < parts.length; i++) {
            let p = parts[i]
            minR = Math.min(minR, p.right)
            maxR = Math.max(maxR, p.right)
            minF = Math.min(minF, p.forward)
            maxF = Math.max(maxF, p.forward)
        }
        let best = Infinity
        function consider(p, dr, df) {
            const r = p.right + 0.95 * dr - click.playerOffset.right
            const f = p.forward + 0.95 * df - click.playerOffset.forward
            const distance = r*r + f*f
            if (distance >= best) return
            best = distance
            panel(click, p.right, p.up, p.forward, dr, df, true)
        }
        for (let i = 0; i < parts.length; i++) {
            let p = parts[i]
            if (p.id !== 'railcraft:solid_fueled_firebox' && p.id !== 'railcraft:fluid_fueled_firebox') continue
            if (p.right === minR) consider(p, -1, 0)
            if (p.right === maxR) consider(p, 1, 0)
            if (p.forward === minF) consider(p, 0, -1)
            if (p.forward === maxF) consider(p, 0, 1)
        }
        if (best === Infinity) click.useNativeMenu()
    }
    for (const id of ['solid_fueled_firebox', 'fluid_fueled_firebox',
        'low_pressure_steam_boiler_tank', 'high_pressure_steam_boiler_tank']) {
        event.configureRailcraftMultiblock('railcraft:' + id, rule => rule.onInteract(boiler))
    }

})
