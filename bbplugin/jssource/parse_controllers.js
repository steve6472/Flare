function parseController(controller, controllerName) {
    //console.log(controller);

    let animationController = new AnimationController({
        name: controllerName
    });

    for (let stateName in controller.states) {
        let readState = controller.states[stateName];

        let animations = [];
        for (let animationName in readState.animations) {
            animations.push({
                [animationName]: readState.animations[animationName]
            });
        }

        let transitions = [];
        for (let stateName in readState.transitions) {
            transitions.push({
                [stateName]: readState.transitions[stateName]
            });
        }

        let state = new AnimationControllerState(animationController, {
            name: stateName,
            animations: animations,
            transitions: transitions,
            sounds: readState.sounds ?? [],
            particles: readState.particles ?? [],
            on_entry: readState.on_entry ?? "",
            on_exit: readState.on_exit ?? "",
            blend_transition: readState.blend_transition
        });

        if (state.name === controller.initial_state) {
            animationController.initial_state = state.uuid;
        }
    }

    animationController.add(false);
    return animationController;
}

function findAnimationFromName(name) {
    for (let animation of Animation.all) {
        if (animation.name === name) {
            return animation;
        }
    }
}