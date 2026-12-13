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
        runInNewContext(readFileSync(`${directory}/${name}`, 'utf8'),
            { MachineInteractionEvents }, { filename: name, timeout: 1000 })
        assert.ok(configured, 'Expected MachineInteractionEvents.configure')
    })
}
