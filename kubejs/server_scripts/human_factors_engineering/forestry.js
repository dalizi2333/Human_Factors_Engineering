MachineInteractionEvents.configure(event => {
    function operate(click) {
        const parts = click.forestryParts()
        const farm = click.hostId.indexOf('forestry:farm_') === 0
        let minR = Infinity, maxR = -Infinity, minF = Infinity, maxF = -Infinity
        let bottom = Infinity, top = -Infinity
        for (let i = 0; i < parts.length; i++) {
            let p = parts[i]
            minR = Math.min(minR, p.right)
            maxR = Math.max(maxR, p.right)
            minF = Math.min(minF, p.forward)
            maxF = Math.max(maxF, p.forward)
            bottom = Math.min(bottom, p.up)
            top = Math.max(top, p.up)
        }

        let best = Infinity
        function consider(r, y, f, dr, dy, df) {
            const x = r + 0.95 * dr
            const z = f + 0.95 * df
            const feet = dy > 0 ? y + 1 : dy < 0 ? y - 2 : Math.max(y - 1, bottom)
            const dx = x - click.playerOffset.right
            const dz = z - click.playerOffset.forward
            const height = feet - click.playerOffset.up
            const distance = dx*dx + dz*dz + height*height
            if (distance >= best) return
            best = distance
            click.standAt.right = x
            click.standAt.up = feet
            click.standAt.forward = z
            click.lookAt.right = r + 0.5 * dr
            click.lookAt.up = y + 0.5 + 0.5 * dy
            click.lookAt.forward = f + 0.5 * df
            click.prone = dy === 0 && y === bottom
        }

        // 独立菜单以点击的部件为准。其他入口只改变站位，不替换原菜单。
        const own = ['forestry:alveary_sieve', 'forestry:alveary_hygro', 'forestry:alveary_swarmer'].indexOf(click.hostId) >= 0
        for (let i = 0; i < parts.length; i++) {
            let p = parts[i]
            let r = p.right, y = p.up, f = p.forward
            if (own ? (r !== 0 || y !== 0 || f !== 0)
                    : farm ? p.id.indexOf('forestry:farm_control_') !== 0 : p.id !== 'forestry:alveary_sieve') continue
            if (r === minR) consider(r, y, f, -1, 0, 0)
            if (r === maxR) consider(r, y, f, 1, 0, 0)
            if (f === minF) consider(r, y, f, 0, 0, -1)
            if (f === maxF) consider(r, y, f, 0, 0, 1)
            if (r > minR && r < maxR && f > minF && f < maxF) {
                if (y === top) consider(r, y, f, 0, 1, 0)
                if (y === bottom) consider(r, y, f, 0, -1, 0)
            }
        }
        if (best !== Infinity) return
        const midR = (minR + maxR) / 2, midF = (minF + maxF) / 2
        consider(minR, bottom + 1, midF, -1, 0, 0)
        consider(maxR, bottom + 1, midF, 1, 0, 0)
        consider(midR, bottom + 1, minF, 0, 0, -1)
        consider(midR, bottom + 1, maxF, 0, 0, 1)
    }

    for (const pattern of ['alveary_*', 'farm_plain_*', 'farm_control_*',
        'farm_gearbox_*', 'farm_hatch_*', 'farm_valve_*']) {
        event.configureForestryMultiblock('forestry:' + pattern, rule => rule.onInteract(operate))
    }
})
