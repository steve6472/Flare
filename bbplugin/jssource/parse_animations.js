function parseAnimation(animation) {
    let animationBase = new Blockbench.Animation();
    // animationBase.uuid = animation.uuid;
    animationBase.name = animation.name;
    animationBase.length = animation.length;
    animationBase.loop = animation.loop ?? "once";

    const channels = ["position", "rotation", "scale", "particle", "sound", "timeline"];

    for (let elementUUID in animation.animators) {
        let animator = animation.animators[elementUUID];
        let theAnimator = animationBase.animators[elementUUID];
        if (!theAnimator) {
            let outlinerNode = getElementByUUID(elementUUID, Outliner.root);
            // No element associated means effects
            if (!outlinerNode) {
                theAnimator = (animationBase.animators[elementUUID] = new EffectAnimator(animationBase));
            } else if (outlinerNode instanceof NullObject) {
                theAnimator = (animationBase.animators[elementUUID] = new NullObjectAnimator(elementUUID, animationBase, animation.name));
            } else {
                theAnimator = (animationBase.animators[elementUUID] = new BoneAnimator(elementUUID, animationBase, animation.name));
            }
        }

        for (let channel of channels) {
            let channelObj = animator[channel];
            if (!channelObj) {
                continue;
            }

            for (let time in channelObj) {
                let entry = channelObj[time];
                theAnimator.addKeyframe({
                    channel: channel,
                    data_points: parseDatapoints({
                        channel: channel,
                        ...entry
                    }),
                    time: parseFloat(time),
                    interpolation: entry.interpolation,
                    bezier_linked: entry.bezier_data?.linked,
                    bezier_left_time: entry.bezier_data?.left_time,
                    bezier_left_value: entry.bezier_data?.left_value,
                    bezier_right_time: entry.bezier_data?.right_time,
                    bezier_right_value: entry.bezier_data?.right_value,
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