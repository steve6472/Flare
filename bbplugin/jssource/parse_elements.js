function parseVec3(vec3) {
    return [vec3[0] * blockSize, vec3[1] * blockSize, vec3[2] * blockSize];
}

function rotationToDegrees(vec3) {
    return [Math.radToDeg(vec3[0]), Math.radToDeg(vec3[1]), Math.radToDeg(vec3[2])]
}

function parseBounding(element, bounding) {
    if (element.collision) {
        bounding.function.push('collision');
    }
    if (element.hitbox) {
        bounding.function.push('hitbox');
    }
}

function parseMesh(element, textureMap) {
    let meta = element.meta;

    let vertices = {};

    function vertexKey(vec3) {
        return "" + vec3[0] + "," + vec3[1] + "," + vec3[2];
    }

    for (let tri of element.tris) {
        vertices[vertexKey(parseVec3(tri.vertices[0]))] = parseVec3(tri.vertices[0]);
        vertices[vertexKey(parseVec3(tri.vertices[1]))] = parseVec3(tri.vertices[1]);
        vertices[vertexKey(parseVec3(tri.vertices[2]))] = parseVec3(tri.vertices[2]);
    }

    let mesh = new Mesh({
        name: meta.name,
        color: Number(meta.color),
        visibility: meta.visibility,
        // Flare will not support smooth shading
        shading: 'flat',

        origin: parseVec3(element.origin),
        rotation: rotationToDegrees(element.rotation),
        vertices: vertices
    }, element.uuid);

    function parseUv(uv, mapAccess) {
        return [
            uv[0] * (mapAccess ? (textureMap[mapAccess].uv_width) : Project.texture_width),
            uv[1] * (mapAccess ? (textureMap[mapAccess].uv_height) : Project.texture_height)
        ];
    }

    let index = 0;
    let lastTri;
    for (let tri of element.tris) {
        // Make quad
        if (lastTri) {
            let texture;
            let mapAccess;
            if (tri.texture) {
                texture = textureMap[tri.texture].uuid;
                mapAccess = tri.texture;
            } else if (tri.uuid) {
                texture = tri.uuid;
                mapAccess = tri.uuid;
            }

            let quad = meta.quads[""+(index - 1)];

            let uv = {};
            uv[vertexKey(parseVec3(lastTri.vertices[quad[0]]))] = parseUv(lastTri.uvs[quad[0]]);
            uv[vertexKey(parseVec3(lastTri.vertices[quad[1]]))] = parseUv(lastTri.uvs[quad[1]]);
            uv[vertexKey(parseVec3(lastTri.vertices[quad[2]]))] = parseUv(lastTri.uvs[quad[2]]);
            uv[vertexKey(parseVec3(tri.vertices[2]))] = parseUv(tri.uvs[2]);
            /*if (tri.texture) {
                console.log(tri.vertices);
                console.log(lastTri.vertices);
                console.log(tri.uvs);
                console.log(lastTri.uvs);
                console.log(quad);
            }*/

            mesh.faces["face_" + index] = new MeshFace(mesh, {
                vertices: [
                    vertexKey(parseVec3(lastTri.vertices[quad[0]])),
                    vertexKey(parseVec3(lastTri.vertices[quad[1]])),
                    vertexKey(parseVec3(lastTri.vertices[quad[2]])),
                    vertexKey(parseVec3(tri.vertices[2]))
                ],
                uv: uv,
                texture: texture
            });
            lastTri = null;
            index++;
            continue;
        }

        // Detect if we should make quad
        if (meta.quads[""+index]) {
            lastTri = tri;
            index++;
            continue;
        }

        // Make normal triangle
        let texture;
        let mapAccess;
        if (tri.texture) {
            texture = textureMap[tri.texture].uuid;
            mapAccess = tri.texture;
        } else if (tri.uuid) {
            texture = tri.uuid;
            mapAccess = tri.uuid;
        }

        let uv = {};
        uv[vertexKey(parseVec3(tri.vertices[0]))] = parseUv(tri.uvs[0], mapAccess);
        uv[vertexKey(parseVec3(tri.vertices[1]))] = parseUv(tri.uvs[1], mapAccess);
        uv[vertexKey(parseVec3(tri.vertices[2]))] = parseUv(tri.uvs[2], mapAccess);

        mesh.faces["face_" + index] = new MeshFace(mesh, {
            vertices: [vertexKey(parseVec3(tri.vertices[0])), vertexKey(parseVec3(tri.vertices[1])), vertexKey(parseVec3(tri.vertices[2]))],
            uv: uv,
            texture: texture
        });

        index++;
    }

    mesh.locked = meta.locked;
    mesh.selected = meta.selected;
    return mesh;
}

function parseCube(element, textureMap) {
    let meta = element.meta;
    let cube = new Cube({
        name: meta.name,
        color: Number(meta.color),
        visibility: meta.visibility,

        from: parseVec3(element.from),
        to: parseVec3(element.to),
        inflate: element.inflate * blockSize,
        origin: parseVec3(element.origin),
        rotation: rotationToDegrees(element.rotation),
        faces: {}
    }, element.uuid);

    for (let faceName of FACE_NAMES) {
        let face = element.faces[faceName];
        if (face) {
            if (face.uuid) {
                cube.faces[faceName].uv = [
                    face.uv[0] * textureMap[face.uuid].uv_width,
                    face.uv[1] * textureMap[face.uuid].uv_height,
                    face.uv[2] * textureMap[face.uuid].uv_width,
                    face.uv[3] * textureMap[face.uuid].uv_height
                ];
                cube.faces[faceName].rotation = face.rotation ?? 0;
                cube.faces[faceName].texture = face.uuid;
            } else if (!face.texture) {
                cube.faces[faceName].uv = [0, 0, 1, 1];
                cube.faces[faceName].rotation = 0;
            } else {
                cube.faces[faceName].uv = [
                    face.uv[0] * textureMap[face.texture].uv_width,
                    face.uv[1] * textureMap[face.texture].uv_height,
                    face.uv[2] * textureMap[face.texture].uv_width,
                    face.uv[3] * textureMap[face.texture].uv_height
                ];
                cube.faces[faceName].rotation = face.rotation ?? 0;
                cube.faces[faceName].texture = textureMap[face.texture].uuid;
            }
        } else {
            cube.faces[faceName].texture = null;
        }
    }

    cube.locked = meta.locked;
    cube.selected = meta.selected;
    return cube;
}

function parseBoundingBox(element) {
    let meta = element.meta;
    let boundingBox = new BoundingBox({
        name: meta.name,
        color: Number(meta.color),
        visibility: meta.visibility,

        from: parseVec3(element.from),
        to: parseVec3(element.to)
    }, element.uuid);
    parseBounding(element, boundingBox);

    boundingBox.locked = meta.locked;
    boundingBox.selected = meta.selected;
    // Because idk how to not make this stupid
    boundingBox.color = Number(meta.color);
    boundingBox.visibility = meta.visibility;
    return boundingBox;
}

function parseBoundingSphere(element) {
    let meta = element.meta;
    let boundingSphere = new BoundingSphere({
        name: meta.name,
        color: Number(meta.color),
        visibility: meta.visibility,

        position: parseVec3(element.position),
        radius: element.radius * blockSize
    }, element.uuid);
    parseBounding(element, boundingSphere);

    boundingSphere.locked = meta.locked;
    boundingSphere.selected = meta.selected;
    // Because idk how to not make this stupid
    boundingSphere.color = Number(meta.color);
    boundingSphere.visibility = meta.visibility;
    return boundingSphere;
}

function parseBoundingCapsule(element) {
    let meta = element.meta;
    let boundingCapsule = new BoundingCapsule({
        name: meta.name,
        color: Number(meta.color),
        visibility: meta.visibility,

        position: parseVec3(element.position),
        radius: element.radius * blockSize,
        height: element.height * blockSize
    }, element.uuid);
    parseBounding(element, boundingCapsule);

    boundingCapsule.locked = meta.locked;
    boundingCapsule.selected = meta.selected;
    // Because idk how to not make this stupid
    boundingCapsule.color = Number(meta.color);
    boundingCapsule.visibility = meta.visibility;
    return boundingCapsule;
}

function parseGroup(element, textureMap) {
    let meta = element.meta;
    let group = new Group({
        name: meta.name,
        selected: meta.selected,
        visibility: meta.visibility,
        color: Number(meta.color),

        origin: parseVec3(element.origin),
        rotation: rotationToDegrees(element.rotation)
    });

    for (let child of element.elements) {
        group.children.push(parseElement(child, textureMap));
    }

    group.uuid = element.uuid;

    return group;
}

function parseLocator(element) {
    let meta = element.meta;
    let locator = new Locator({name: meta.name, from: parseVec3(element.position)}, element.uuid);

    locator.selected = meta.selected;
    locator.visibility = meta.visibility;
    locator.locked = meta.locked;
    locator.rotation = rotationToDegrees(element.rotation);
    locator.ignore_inherited_scale = element.ignore_inherited_scale;

    return locator;
}

function parseNullObject(element) {
    let meta = element.meta;
    let locator = new NullObject({name: meta.name, position: parseVec3(element.position)}, element.uuid);

    locator.selected = meta.selected;
    locator.visibility = meta.visibility;
    locator.locked = meta.locked;
    locator.ik_target = element.ik_target;
    locator.ik_source = element.ik_source;
    locator.lock_ik_target_rotation = element.lock_ik_target_rotation;

    return locator;
}

function parseElement(element, textureMap) {
    if (element.type === 'cube') {
        return parseCube(element, textureMap);
    } else if (element.type === 'mesh') {
        return parseMesh(element, textureMap);
    } else if (element.type === 'bounding_box') {
        return parseBoundingBox(element);
    }  else if (element.type === 'bounding_sphere') {
        return parseBoundingSphere(element);
    } else if (element.type === 'bounding_capsule') {
        return parseBoundingCapsule(element);
    } else if (element.type === 'group') {
        return parseGroup(element, textureMap);
    } else if (element.type === 'locator') {
        return parseLocator(element);
    } else if (element.type === 'null_object') {
        return parseNullObject(element);
    }
    console.error("Tried to parse an unknown element type: " + element.type, element);
}