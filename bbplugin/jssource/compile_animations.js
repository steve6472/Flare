function compileAnimation(animation) {
    let animators = {}

    for (let animatorUUID in animation.animators) {
        let animator = animation.animators[animatorUUID];
        let channels = {};
        let hasTimelineEntry = false;

        for (let keyframe of animator.keyframes) {
            let timeString = keyframe.time.toString();
            let channel = channels[keyframe.channel];
            if (!channel) {
                channel = (channels[keyframe.channel] = {});
            }
            hasTimelineEntry = true;

            if (keyframe.channel === "position" || keyframe.channel === "rotation" || keyframe.channel === "scale") {
                channel[timeString] = {
                    ...storeDataPoints(keyframe.data_points, keyframe.channel),
                    interpolation: keyframe.interpolation
                };
                if (keyframe.interpolation === "bezier") {
                    channel[timeString]["bezier_data"] = {
                        linked: keyframe.bezier_linked,
                        left_time: keyframe.bezier_left_time,
                        left_value: keyframe.bezier_left_value,
                        right_time: keyframe.bezier_right_time,
                        right_value: keyframe.bezier_right_value
                    }
                }
            } else {
                channel[timeString] = {
                    ...storeDataPoints(keyframe.data_points, keyframe.channel)
                };
            }
        }

        if (!hasTimelineEntry)
            continue;

        animators[animatorUUID] = {
            rotation_glbal: animator.rotation_glbal,
            quaternion_interpolation: animator.quaternion_interpolation,
            ...channels
        };
    }

    return {
        meta: {
            snapping: animation.snapping,
            selected: animation.selected,
            playing: animation.playing,
            scope: animation.scope
        },
        name: animation.name,
        length: animation.length,
        loop: animation.loop,
        animators: animators
    }
}

function storeDataPoints(dataPoints, channel) {
    if (channel === "particle") {
        let values = [];

        for (let point of dataPoints) {
            values.push({
                effect: point.effect,
                locator: point.locator,
                script: point.script,
                file: point.file
            });
        }
        return {values: values};
    } else if (channel === "sound") {
        let values = [];

        for (let point of dataPoints) {
            values.push({
                effect: point.effect,
                locator: point.locator,
                file: point.file
            });
        }
        return {values: values};
    } else if (channel === "timeline") {
        return {value: dataPoints[0].script};
    } else if (channel === "position" || channel === "rotation" || channel === "scale") {
        if (dataPoints.length === 1) {
            return {
                value: {
                    x: ensureNumber(dataPoints[0].x),
                    y: ensureNumber(dataPoints[0].y),
                    z: ensureNumber(dataPoints[0].z)
                }
            }
        } else if (dataPoints.length === 2) {
            return {
                pre: {
                    x: ensureNumber(dataPoints[0].x),
                    y: ensureNumber(dataPoints[0].y),
                    z: ensureNumber(dataPoints[0].z)
                },
                post: {
                    x: ensureNumber(dataPoints[1].x),
                    y: ensureNumber(dataPoints[1].y),
                    z: ensureNumber(dataPoints[1].z)
                }
            }
        } else {
            throw "Invalid datapoint length";
        }
    }
}