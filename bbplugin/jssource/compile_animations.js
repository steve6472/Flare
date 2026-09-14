function compileAnimation(animation) {
    let timeline = {}
    // console.log(animation);

    for (let animatorUUID in animation.animators) {
        let animator = animation.animators[animatorUUID];
        for (let keyframe of animator.keyframes) {
            let timeString = keyframe.time.toString();

            // Get or return an empty TimelineEntry
            let storeKeyframe = timeline[timeString];
            if (!storeKeyframe) {
                storeKeyframe = (timeline[timeString] = []);
            }

            let elementUUID = keyframe.animator.uuid;

            let foundAnimator = findAnimator(elementUUID, storeKeyframe);
            if (keyframe.channel === "position" || keyframe.channel === "rotation" || keyframe.channel === "scale") {
                foundAnimator.keyframes.push({
                    channel: keyframe.channel,
                    ...storeDataPoints(keyframe.data_points, keyframe.channel),
                    interpolation: keyframe.interpolation
                });
            } else {
                foundAnimator.keyframes.push({
                    channel: keyframe.channel,
                    ...storeDataPoints(keyframe.data_points, keyframe.channel)
                });
            }
        }
    }

    processInfo(timeline);

    return {
        meta: {
            snapping: animation.snapping,
            selected: animation.selected,
            playing: animation.playing,
            scope: animation.scope
        },
        name: animation.name,
        // TODO: animation uuid is useless
        // uuid: animation.uuid,
        length: animation.length,
        timeline: timeline
    }
}

function processInfo(timeline) {
    // Holds "time" : index
    let timeToIndexMap = {}
    let indexToTimeMap = {}

    // Create timeToIndexMap
    let allTimes = [];
    for (let timeString in timeline) {
        allTimes.push(timeString);
    }

    allTimes.sort((a, b) => parseFloat(a) - parseFloat(b));

    let increment = 0;
    for (let time of allTimes) {
        timeToIndexMap[time] = increment;
        indexToTimeMap[increment] = time;
        increment++;
    }
    /*
    {
        "0": {
            "uuid_0": 0,
            "uuid_1": 1
            inc: n
        },
        "1": {
            "uuid_0": 0,
            "uuid_1": 1,
            inc: n
        }
    }
     */
    // Holds "time" : { "element" : index,    inc }
    let timeElementToIndexMap = {}
    for (let timeString in timeline) {
        let timelineEntry = timeline[timeString];

        for (let animator of timelineEntry) {
            let element = animator.element;
            let timeEntry = timeElementToIndexMap[timeString];
            if (!timeEntry) {
                timeEntry = {
                    [element]: 0,
                    inc: 0
                }
                timeElementToIndexMap[timeString] = timeEntry;
            } else {
                let elementEntry = timeEntry[element];
                if (!elementEntry) {
                    timeEntry.inc++;
                    timeEntry[element] = timeEntry.inc;
                } else {
                    throw "found the same element " + element + " at " + timeString;
                }
            }
        }
    }

    function lookupLastIndexByTime(element, timeString) {
        let currentTimeIndex = timeToIndexMap[timeString];
        if (currentTimeIndex === undefined)
            throw "Time index not found for " + timeString;
        // Handle first entry
        if (currentTimeIndex <= 0)
            return currentTimeIndex;
        for (let i = currentTimeIndex - 1; i >= 0; i--) {
            let a = timeElementToIndexMap[indexToTimeMap[i]]
            if (a[element] !== undefined)
                return i;
        }
        console.error("last not found for time " + timeString);
        return currentTimeIndex;
    }

    function lookupNextIndexByTime(element, timeString) {
        let currentTimeIndex = timeToIndexMap[timeString];
        if (currentTimeIndex === undefined)
            throw "Time index not found for " + timeString;
        // Handle last entry
        if (currentTimeIndex + 1 >= allTimes.length)
            return currentTimeIndex;
        for (let i = currentTimeIndex + 1; i < allTimes.length; i++) {
            let a = timeElementToIndexMap[indexToTimeMap[i]]
            if (a[element] !== undefined)
                return i;
        }
        console.error("next not found for time " + timeString);
        return currentTimeIndex;
    }

    function lookupLastIndexByElement(element, timeString) {
        let lastIndex = lookupLastIndexByTime(element, timeString);
        let a = timeElementToIndexMap[indexToTimeMap[lastIndex]];
        return a[element];
    }

    function lookupNextIndexByElement(element, timeString) {
        let lastIndex = lookupNextIndexByTime(element, timeString);
        let a = timeElementToIndexMap[indexToTimeMap[lastIndex]];
        return a[element];
    }

    for (let timeString of allTimes) {
        let timelineEntry = timeline[timeString];

        for (let animator of timelineEntry) {
            let element = animator.element;
            for (let keyframe of animator.keyframes) {
                if (keyframe.channel === "position" || keyframe.channel === "rotation" || keyframe.channel === "scale") {
                    keyframe.info = [
                        timeToIndexMap[timeString],
                        lookupLastIndexByTime(element, timeString),
                        lookupLastIndexByElement(element, timeString),
                        lookupNextIndexByTime(element, timeString),
                        lookupNextIndexByElement(element, timeString)
                    ];
                }
            }
        }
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

function findAnimator(elementUUID, storeKeyframe) {
    let ret;
    for (let animator of storeKeyframe) {
        if (animator.element === elementUUID) {
            ret = animator;
            break;
        }
    }

    if (!ret) {
        ret = {
            element: elementUUID,
            keyframes: []
        }
        storeKeyframe.push(ret);
    }

    return ret;
}