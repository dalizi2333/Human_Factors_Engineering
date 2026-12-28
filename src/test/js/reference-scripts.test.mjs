import assert from 'node:assert/strict'
import { execFileSync } from 'node:child_process'
import { readdirSync, readFileSync } from 'node:fs'
import { test } from 'node:test'
import { runInNewContext } from 'node:vm'

// Read the compiled API without loading Forge or KubeJS. Exercise registration
// only, leaving click callbacks and Rhino-specific behavior to in-game tests.
const api = execFileSync('javap', [
    '-public', '-classpath', 'build/classes/java/main',
    'dev.goblincoders.humanfactors.HumanFactorsKubeJSPlugin$WorkFacesEvent'
], { encoding: 'utf8' })
const event = Object.create(null)
for (const [, method, signature] of api.matchAll(/public void (\w+)\(([^)]*)\);/g)) {
    event[method] = (pattern, ...args) => {
        assert.match(pattern, /^[a-z0-9_.*-]+:[a-z0-9_./*-]+$/, method)
        if (signature.includes('java.util.function.Consumer')) {
            assert.equal(args.length, 1, method)
            assert.equal(typeof args[0], 'function', method)
        } else if (signature.endsWith('...')) {
            const type = signature.endsWith('double...') ? 'number' : 'string'
            for (const arg of args) assert.equal(typeof arg, type, method)
        } else {
            assert.equal(args.length, 0, method)
        }
    }
}
Object.freeze(event)

const directory = 'kubejs/server_scripts/human_factors_engineering'
const scripts = readdirSync(directory).filter(name => name.endsWith('.js'))
assert.ok(scripts.length, 'No reference scripts found')
for (const name of scripts) {
    test(name, () => {
        let configured = false
        const MachineInteractionEvents = {
            configure(register) {
                register(event)
                configured = true
            }
        }
        const tags = []
        const ServerEvents = {
            tags(type, register) {
                assert.equal(type, 'block')
                register({ add: (tag, block) => tags.push([tag, block]) })
            }
        }
        const Platform = { isLoaded: id => id === 'silentgear' }
        runInNewContext(readFileSync(`${directory}/${name}`, 'utf8'),
            { MachineInteractionEvents, ServerEvents, Platform }, { filename: name, timeout: 1000 })
        if (name === 'silentgear.js') {
            assert.deepEqual(tags, [['human_factors_engineering:forward_use_above', 'silentgear:metal_alloyer']])
        }
        assert.ok(configured, 'Expected MachineInteractionEvents.configure')
    })
}

test('ATM machine work faces and boiler access', () => {
    const calls = new Map()
    const capture = { ...event }
    for (const method of ['setOperationFaces', 'setMenuAccess', 'useClickedFace']) {
        capture[method] = (id, ...args) => calls.set(method + '/' + id, args)
    }
    const MachineInteractionEvents = { configure: register => register(capture) }
    for (const name of ['ad_astra.js', 'advanced_ae.js', 'advgenerators.js', 'ae2.js', 'apotheosis.js', 'aquaculture.js',
        'bigreactors.js', 'chests.js', 'cookingforblockheads.js', 'deepresonance.js', 'draconicevolution.js', 'elevatorid.js',
        'envirocore.js', 'envirotech.js', 'farmingforblockheads.js', 'immersivetechnology.js',
        'industrialforegoing.js', 'itemcollectors.js', 'justdirethings.js', 'mekanism.js',
        'mob_grinding_utils.js', 'mysticalagriculture.js', 'pneumaticcraft.js', 'railcraft.js']) {
        runInNewContext(readFileSync(`${directory}/${name}`, 'utf8'),
            { MachineInteractionEvents }, { filename: name, timeout: 1000 })
    }
    for (const id of ['ae2:wireless_access_point', 'apotheosis:library', 'aquaculture:tackle_box',
        'railcraft:advanced_item_loader', 'railcraft:advanced_detector']) {
        assert.deepEqual(calls.get('setOperationFaces/' + id), ['up'], id)
    }
    for (const id of ['farmingforblockheads:market', 'forestry:*_chest', 'lootr:lootr_inventory',
        'mysticalagriculture:enchanter', 'pneumaticcraft:pneumatic_door_base',
        'pneumaticcraft:reinforced_chest', 'twilightforest:*_chest']) {
        assert.deepEqual(calls.get('setOperationFaces/' + id), ['front_top'], id)
    }
    for (const id of ['mob_grinding_utils:entity_spawner', 'mysticalagriculture:tinkering_table',
        'pneumaticcraft:advanced_liquid_compressor', 'pneumaticcraft:vacuum_trap']) {
        assert.deepEqual(calls.get('setOperationFaces/' + id), ['up'], id)
    }
    assert.deepEqual(calls.get('setOperationFaces/mob_grinding_utils:fan'), ['left', 'right'])
    assert.deepEqual(calls.get('setOperationFaces/mob_grinding_utils:saw'), ['back', 'perpendicular_to_front'])
    for (const oven of ['oven', '*_oven']) {
        assert.deepEqual(calls.get('setOperationFaces/cookingforblockheads:' + oven), ['front_top'])
    }
    assert.deepEqual(calls.get('setOperationFaces/cookingforblockheads:cabinet'),
        ['front:0.5', 'front_top', 'front:-0.5'])
    for (const tier of ['basic', 'advanced']) {
        assert.deepEqual(calls.get('setOperationFaces/itemcollectors:' + tier + '_collector'), ['up'])
    }
    for (const machine of ['blockbreaker', 'blockplacer', 'blockswapper', 'clicker', 'dropper',
        'fluidcollector', 'fluidplacer', 'sensor']) {
        for (const tier of ['t1', 't2']) {
            const id = 'justdirethings:' + machine + tier
            assert.deepEqual(calls.get('setOperationFaces/' + id), ['up'], id)
        }
    }
    assert.ok(!calls.has('setOperationFaces/justdirethings:generatort1'))
    assert.deepEqual(calls.get('setOperationFaces/deepresonance:laser'), ['left', 'right'])
    assert.deepEqual(calls.get('setOperationFaces/elevatorid:elevator_*'), ['up'])
    assert.deepEqual(calls.get('setOperationFaces/envirocore:memory_programmer'), ['up'])
    assert.deepEqual(calls.get('setOperationFaces/envirotech:*_void_miner_ccu'), ['up'])
    for (const id of ['industrialforegoing:block_breaker', 'industrialforegoing:block_placer',
        'industrialforegoing:fluid_collector', 'industrialforegoing:fluid_placer',
        'immersivetechnology:trash_item', 'immersivetechnology:trash_fluid', 'immersivetechnology:trash_energy']) {
        assert.deepEqual(calls.get('setOperationFaces/' + id), ['up'], id)
    }
    for (const gate of ['fluid_gate', 'flux_gate']) {
        assert.deepEqual(calls.get('setOperationFaces/draconicevolution:' + gate), ['perpendicular_to_front'])
    }
    assert.deepEqual(calls.get('setOperationFaces/ad_astra:water_pump'), ['up'])
    assert.deepEqual(calls.get('setOperationFaces/ad_astra:nasa_workbench'), ['front_top'])
    assert.deepEqual(calls.get('setOperationFaces/ad_astra_giselle_addon:automation_nasa_workbench'), ['front_top'])
    assert.deepEqual(calls.get('setOperationFaces/advanced_ae:reaction_chamber'), ['up'])
    assert.deepEqual(calls.get('setOperationFaces/mekanism:boiler_valve'), ['up'])
    for (const type of ['exchanger', 'syngas', 'steam_turbine', 'fuel_turbine']) {
        const id = 'advgenerators:' + type + '_controller'
        assert.ok(calls.has('useClickedFace/' + id), id)
        assert.deepEqual(calls.get('setMenuAccess/' + id), [id])
    }
    for (const host of ['boiler_casing', 'boiler_valve']) {
        assert.deepEqual(calls.get('setMenuAccess/mekanism:' + host), ['mekanism:boiler_valve'])
    }
    for (const type of ['basic_reactor', 'reinforced_reactor', 'basic_turbine',
        'reinforced_turbine', 'energizer', 'fluidizer', 'reprocessor']) {
        assert.ok(calls.has('useClickedFace/bigreactors:' + type + 'controller'), type)
    }
})

test('Immersive Technology stations use the machine master as origin', () => {
    const rules = new Map()
    const capture = { ...event, configureImmersiveEngineeringMultiblock: (id, fn) => rules.set(id, fn) }
    const MachineInteractionEvents = { configure: register => register(capture) }
    runInNewContext(readFileSync(`${directory}/immersiveengineering.js`, 'utf8'), { MachineInteractionEvents })
    function station(id, right, forward, mirrored = false) {
        const standAt = { right: 0, forward: 0, up: 0 }
        const lookAt = { ...standAt }
        let interact
        const rule = { standAt, lookAt, onInteract: fn => { interact = fn } }
        rules.get(id)(rule)
        interact?.({ standAt, lookAt, playerOffset: { right, forward }, mirrored })
        return [standAt, lookAt].map(v => [v.right, v.up, v.forward])
    }
    for (const fuel of ['solid', 'liquid']) {
        assert.deepEqual(station('immersivetechnology:boiler_' + fuel, 1, 2),
            [[0, -0.5, -3], [0, 1, -2.5]])
    }
    for (const sign of [-1, 1]) {
        assert.deepEqual(station('immersivetechnology:distiller', sign, 3, sign === 1),
            [[sign, -1, 2.375], [sign, 0.5, 1.5]])
    }
    for (const flip of [1, -1]) {
        const mirrored = flip < 0
        for (const from of [-4, 4]) {
            assert.deepEqual(station('immersivetechnology:boiler_tank', from, 3, mirrored),
                [[flip, 1, -1], [2 * flip, 2, -1]])
        }
        for (const [id, right, up, forward] of [
            ['immersivetechnology:melting_crucible', -1, -1, 1],
            ['immersivepetroleum:coker_unit', 3, 0, 2],
            ['immersivepetroleum:hydrotreater', 1, 0, 1]
        ]) {
            const x = right * flip
            assert.deepEqual(station(id, x, 4, mirrored),
                [[x, up, forward + 1.375], [x, up + 1.5, forward + 0.5]])
        }
        for (const step of [-1, 0, 1]) {
            assert.deepEqual(station('immersivetechnology:solar_tower', -4 * flip, 1 + step, mirrored),
                [[-3.375 * flip, 0, 1 + step], [-2.5 * flip, 1.5, 1]])
        }
        for (const [name, z] of [['distillation_tower', 1], ['derrick', -1]]) {
            for (const step of [-1, 0, 1]) {
                assert.deepEqual(station('immersivepetroleum:' + name, 4 * flip, z + step, mirrored),
                    [[3.375 * flip, 0, z + step], [2.5 * flip, 1.5, z]])
            }
        }
    }
    for (const x of [-1, 0, 1]) for (const z of [-1, 0, 1]) {
        if (!x && !z) continue
        assert.deepEqual(station('immersivetechnology:advanced_coke_oven', -1 + x, 1 + z),
            [[-1 + x * 7 / 8, 3.25, 1 + z * 7 / 8], [-1, 4, 1]])
    }
    assert.deepEqual(station('immersiveengineering:advanced_blast_furnace', 0, 3),
        [[0, 2, 27 / 32], [0, 3, 0]])
})

function panelCallback(script, method, id) {
    const rules = new Map()
    const capture = { ...event, [method]: (key, fn) => rules.set(key, fn) }
    const MachineInteractionEvents = { configure: register => register(capture) }
    runInNewContext(readFileSync(`${directory}/${script}.js`, 'utf8'), { MachineInteractionEvents })
    let callback
    rules.get(id)({ onInteract(fn) { callback = fn } })
    return callback
}

test('Railcraft doors, turbine windows and low crusher outlets rotate with the assembly', () => {
    function station(machine, parts, right, forward) {
        const click = { standAt: {}, lookAt: {}, railcraftParts: () => parts, playerOffset: { right, forward },
            useNativeMenu() { this.native = true } }
        panelCallback('railcraft', 'configureRailcraftMultiblock', 'railcraft:' + machine)(click)
        return click
    }
    for (const [facing, r, f] of [['east', 1, 0], ['south', 0, -1], ['west', -1, 0], ['north', 0, 1]]) {
        const doors = ['left', 'right'].map((side, i) => ({
            right: -2 + f*i, forward: 3 - r*i, up: 1,
            property: key => key === 'type' ? 'door_top_' + side : facing
        }))
        const rear = doors.map(p => ({...p, right: p.right - r, forward: p.forward - f}))
        const oven = station('steam_oven', doors.concat(rear), 8, 5)
        assert.deepEqual(oven.standAt, { right: -2 + f/2 + 0.95*r, forward: 3 - r/2 + 0.95*f, up: 0 })
        assert.deepEqual(oven.lookAt, { right: -2 + f/2 + 0.5*r, forward: 3 - r/2 + 0.5*f, up: 1 })
        for (const machine of ['steam_turbine', 'crusher']) {
            const low = machine === 'crusher'
            const parts = [1, -1].map(sign => ({
                right: sign*r, forward: sign*f, up: low ? 0 : 1,
                property: key => key === (low ? 'output' : 'type') ? (low ? 'true' : 'window') : null
            }))
            const click = station(machine, parts, 4*r, 4*f)
            assert.equal(click.prone, low)
            assert.deepEqual(click.standAt, { right: r*1.95, forward: f*1.95, up: 0 })
            assert.deepEqual(click.lookAt, { right: r*1.5, forward: f*1.5, up: low ? 0.5 : 1.5 })
        }
    }
    assert.equal(station('steam_oven', [], 0, 0).native, true)
    assert.equal(station('crusher', [], 0, 0).native, true)
})

test('Extreme Reactors panels follow the clicked face', () => {
    const interact = panelCallback('bigreactors', 'configureExtremeReactorsMultiblock', 'bigreactors:basic_reactorcontroller')
    for (const [right, up, forward, y] of [[1,0,0,-1], [0,0,-1,-1], [0,1,0,1], [0,-1,0,-2]]) {
        const click = { standAt: {}, lookAt: {}, faceNormal: {right, up, forward} }
        interact(click)
        assert.deepEqual(click.standAt, { right: right*0.95, forward: forward*0.95, up: y })
        assert.deepEqual(click.lookAt, { right: right/2, forward: forward/2, up: 0.5 + up/2 })
    }
})

test('Boilers use only exposed firebox faces, including corners and single-block bases', () => {
    for (const pressure of ['low', 'high']) {
        const id = 'railcraft:' + pressure + '_pressure_steam_boiler_tank'
        for (const fuel of ['solid', 'fluid']) {
            const firebox = 'railcraft:' + fuel + '_fueled_firebox'
            for (const size of [1, 2, 3]) {
                const parts = []
                for (let right = 0; right < size; right++) {
                    for (let forward = 0; forward < size; forward++) {
                        parts.push({right, forward, up: -1, id: firebox}, {right, forward, up: 0, id})
                    }
                }
                for (const [dr, df] of [[1,0], [-1,0], [0,1], [0,-1]]) {
                    const r = dr > 0 ? size - 1 : 0
                    const f = df > 0 ? size - 1 : 0
                    for (const host of [id, firebox]) {
                        const click = {standAt: {}, lookAt: {}, railcraftParts: () => parts,
                            playerOffset: {right: r + dr*4, forward: f + df*4}}
                        panelCallback('railcraft', 'configureRailcraftMultiblock', host)(click)
                        assert.equal(click.prone, true)
                        assert.deepEqual(click.standAt, {right: r + dr*0.95, forward: f + df*0.95, up: -1})
                        assert.deepEqual(click.lookAt, {right: r + dr*0.5, forward: f + df*0.5, up: -0.5})
                    }
                }
            }
        }
    }
})

test('Forestry prioritizes filters and controllers but preserves independent part menus', () => {
    function station(farm, extra, host = farm ? 'farm_plain_brick' : 'alveary_plain') {
        const parts = [{id: 'wall', right: -1, up: -1, forward: 0}, {id: 'wall', right: 1, up: 1, forward: 2}, ...extra]
        const click = {standAt: {}, lookAt: {}, forestryParts: () => parts, hostId: 'forestry:' + host,
            playerOffset: {right: 0, forward: -3, up: -1}}
        panelCallback('forestry', 'configureForestryMultiblock', farm ? 'forestry:farm_plain_*' : 'forestry:alveary_*')(click)
        return click
    }
    for (const farm of [false, true]) {
        const id = farm ? 'forestry:farm_control_brick' : 'forestry:alveary_sieve'
        const far = {id, right: 0, up: 0, forward: 2}
        const near = {id, right: 1, up: 0, forward: 1}
        assert.deepEqual(station(farm, [far]).standAt, {right: 0, up: -1, forward: 2.95})
        assert.deepEqual(station(farm, [far, near]).standAt, {right: 1.95, up: -1, forward: 1})
        assert.deepEqual(station(farm, []).standAt, {right: 0, up: -1, forward: -0.95})
    }
    for (const host of ['alveary_hygro', 'alveary_swarmer', 'alveary_sieve']) {
        const clicked = {id: 'forestry:' + host, right: 0, up: 0, forward: 0}
        const filter = {id: 'forestry:alveary_sieve', right: 0, up: 0, forward: 2}
        assert.deepEqual(station(false, [filter, clicked], host).lookAt, {right: 0, up: 0.5, forward: -0.5})
    }
})
