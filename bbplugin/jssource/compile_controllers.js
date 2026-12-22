function compileController(controller) {
    //console.log(controller);

    let states = {};

    for (let state of controller.states) {
        let animations = {};
        for (let animation of state.animations) {
            // "blend_value" is actually a condition
            animations[findAnimationFromUUID(animation.animation).name] = animation.blend_value;
        }

        let transitions = {};
        for (let transition of state.transitions) {
            // transitions.push({
            //     condition: transition.condition,
            //     target: transition.target,
            //     uuid: transition.uuid
            // });
            transitions[findTargetState(transition.target, controller.states).name] = transition.condition;
        }

        let particles = [];
        for (let particle of state.particles) {
            particles.push({
                bind_to_actor: particle.bind_to_actor,
                effect: particle.effect,
                file: particle.file,
                locator: particle.locator,
                pre_effect_script: particle.pre_effect_script
            });
        }

        let sounds = [];
        for (let sound of state.sounds) {
            sounds.push({
                effect: sound.effect,
                file: sound.file
            });
        }

        states[state.name] = {
            blend_transition: state.blend_transition
        }

        if (state.animations?.length) {
            states[state.name].animations = animations;
        }

        if (state.transitions?.length) {
            states[state.name].transitions = transitions;
        }

        if (state.particles?.length) {
            states[state.name].particles = particles;
        }

        if (state.sounds?.length) {
            states[state.name].sounds = sounds;
        }

        if (state.on_entry?.length) {
            states[state.name].on_entry = state.on_entry;
        }

        if (state.on_entry?.length) {
            states[state.name].on_exit = state.on_exit;
        }
    }

    if (!findTargetState(controller.initial_state, controller.states)) {
        Blockbench.showMessageBox({
            buttons: ['Acknowledge'],
            icon: 'error',
            confirm: 0,
            title: 'Unable to save',
            message: 'Controller ' + controller.name + ' is missing required parameter "initial_state"!'
        });
    }

    return {
        name: controller.name,
        controller: {
            initial_state: findTargetState(controller.initial_state, controller.states).name,
            states: states
        }
    }
}

function findAnimationFromUUID(uuid) {
    for (let animation of Animation.all) {
        if (animation.uuid === uuid) {
            return animation;
        }
    }
}

function findTargetState(uuid, states) {
    for (let state of states) {
        if (state.uuid === uuid) {
            return state;
        }
    }
}