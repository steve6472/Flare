function parseAnimation(animation) {
    let animationBase = new Blockbench.Animation();
    // animationBase.uuid = animation.uuid;
    animationBase.name = animation.name;
    animationBase.length = animation.length;

    for (let timeKey in animation.timeline) {
        let entry = animation.timeline[timeKey];
        for (let animator of entry) {
            let theAnimator = animationBase.animators[animator.element];
            if (!theAnimator) {
                let outlinerNode = getElementByUUID(animator.element, Outliner.root);
                // No element associated means effects
                if (!outlinerNode) {
                    theAnimator = (animationBase.animators[animator.element] = new EffectAnimator(animationBase));
                } else if (outlinerNode instanceof NullObject) {
                    theAnimator = (animationBase.animators[animator.element] = new NullObjectAnimator(animator.element, animationBase, animation.name));
                } else {
                    theAnimator = (animationBase.animators[animator.element] = new BoneAnimator(animator.element, animationBase, animation.name));
                }
            }

            for (let keyframe of animator.keyframes) {
                theAnimator.addKeyframe({
                    channel: keyframe.channel,
                    data_points: parseDatapoints(keyframe),
                    time: parseFloat(timeKey),
                    interpolation: keyframe.interpolation
                });
            }
        }
    }

    animationBase.add(false);
    return animationBase;
}

function getElementByUUID(uuid, start) {
    for (let element of start) {
        if (element instanceof Group) {
            let ret = getElementByUUID(uuid, element.children);
            if (ret)
                return ret;
        }
        if (element.uuid === uuid)
            return element;
    }
    return null;
}

function parseDatapoints(keyframe) {
    if (keyframe.channel === "particle") {
        return keyframe.values;
    } else if (keyframe.channel === "sound") {
        return keyframe.values;
    } else if (keyframe.channel === "timeline") {
        return [{script: keyframe.value}];
    } else if (keyframe.channel === "position" || keyframe.channel === "rotation" || keyframe.channel === "scale") {
        if (keyframe.value) {
            return [{
                x: keyframe.value.x,
                y: keyframe.value.y,
                z: keyframe.value.z
            }];
        } else if (keyframe.pre && keyframe.post) {
            return [{
                x: keyframe.pre.x,
                y: keyframe.pre.y,
                z: keyframe.pre.z
            }, {
                x: keyframe.post.x,
                y: keyframe.post.y,
                z: keyframe.post.z
            }];
        } else {
            throw "Invalid datapoint";
        }
    }
}