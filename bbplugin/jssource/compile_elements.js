function compileVec3(vec3) {
    return [vec3[0] / blockSize, vec3[1] / blockSize, vec3[2] / blockSize];
}

function rotationToRadians(vec3) {
    return [Math.degToRad(vec3[0]), Math.degToRad(vec3[1]), Math.degToRad(vec3[2])]
}

function normalizeUv(uv, texture) {
    if (uv.length === 4)
        return [uv[0] / texture.uv_width, uv[1] / texture.uv_height, uv[2] / texture.uv_width, uv[3] / texture.uv_height];
    else
        return [uv[0] / texture.uv_width, uv[1] / texture.uv_height];
}

function exportNode(element) {
    return {
        name: element.name,
        color: element.color,
        locked: element.locked,
        visibility: element.visibility,
        selected: element.selected
    }
}

function exportBounding(element) {
    return {
        collision: element.function.includes('collision'),
        hitbox: element.function.includes('hitbox')
    }
}

function compileMesh(element) {
    function makeTri(face) {
        let ret;
        let uvs;
        let texture = Project.textures.filter(t => t.uuid === face.texture)[0];
        if (texture) {
            let textureKey = extractTextureKey(texture.path);
            // Texture is saved outside of a module or has other error
            ret = (!textureKey) ? {uuid: texture.uuid} : {texture: textureKey};

            uvs = [
                normalizeUv(face.uv[face.vertices[0]], texture),
                normalizeUv(face.uv[face.vertices[1]], texture),
                normalizeUv(face.uv[face.vertices[2]], texture)
            ];
        } else {
            let fakeTexture = {
                uv_width: Project.texture_width,
                uv_height: Project.texture_height
            }

            uvs = [
                normalizeUv(face.uv[face.vertices[0]], fakeTexture),
                normalizeUv(face.uv[face.vertices[1]], fakeTexture),
                normalizeUv(face.uv[face.vertices[2]], fakeTexture)
            ];
        }

        return {
            vertices: [
                compileVec3(element.vertices[face.vertices[0]]),
                compileVec3(element.vertices[face.vertices[1]]),
                compileVec3(element.vertices[face.vertices[2]])
            ],
            uvs: uvs,
            ...ret
        }
    }

    let tris = [];
    let quads = {};

    for (let key in element.faces) {
        let face = element.faces[key];
        if (face.vertices.length === 3) {
            tris.push(makeTri(face));
        } else if (face.vertices.length === 4) {
            let sortedVertices = face.getSortedVertices();
            // TODO: possible storage optimization, store pair of [first-tri-index to order-type] instead of order
            quads[tris.length] = [sortedVertices.indexOf(face.vertices[0]), sortedVertices.indexOf(face.vertices[1]), sortedVertices.indexOf(face.vertices[2])];
            tris.push(makeTri(new MeshFace(undefined, {
                vertices: [sortedVertices[0], sortedVertices[1], sortedVertices[2]],
                uv: face.uv,
                texture: face.texture
            })));
            tris.push(makeTri(new MeshFace(undefined, {
                vertices: [sortedVertices[0], sortedVertices[2], sortedVertices[3]],
                uv: face.uv,
                texture: face.texture
            })));

        } else
        {
            Blockbench.showQuickMessage('Model failed to export<br>' + 'Mesh \'' + element.name + '\' has invalid vertex count: ' + face.vertices.length);
            throw 'Mesh has invalid face, vertex count: ' + face.vertices.length;
        }
    }

    return {
        type: element.type,
        uuid: element.uuid,
        meta: {
            ...exportNode(element),
            allow_mirror_modeling: element.allow_mirror_modeling,
            quads: quads
        },
        origin: compileVec3(element.origin),
        rotation: rotationToRadians(element.rotation),
        tris: tris
    }
}

function compileCube(element) {
    function compileFaces(faces) {
        let ret = {};

        function compileFace(face) {
            if (!face.texture) {
                return {}
            }

            let texture = Project.textures.filter(t => t.uuid === face.texture)[0];
            let textureKey = extractTextureKey(texture.path);
            let ret;

            // Texture is saved outside of a module or has other error
            if (!textureKey) {
                ret = {
                    uv: normalizeUv(face.uv, texture),
                    uuid: texture.uuid
                }
            } else {
                ret = {
                    uv: normalizeUv(face.uv, texture),
                    texture: textureKey
                }
            }

            if (face.rotation > 0)
                ret.rotation = face.rotation;

            return ret;
        }

        for (let faceName of FACE_NAMES) {
            if (faces[faceName] && faces[faceName].texture != null) {
                ret[faceName] = compileFace(faces[faceName]);
            }
        }

        return ret;
    }

    return {
        type: element.type,
        uuid: element.uuid,
        meta: {
            ...exportNode(element),
            box_uv: element.box_uv,
            autouv: element.autouv
        },
        from: compileVec3(element.from),
        to: compileVec3(element.to),
        inflate: element.inflate / blockSize,
        origin: compileVec3(element.origin),
        rotation: rotationToRadians(element.rotation),
        faces: compileFaces(element.faces)
    }
}

function compileBoundingBox(element) {
    return {
        type: element.type,
        uuid: element.uuid,
        meta: {
            ...exportNode(element)
        },
        ...exportBounding(element),
        from: compileVec3(element.from),
        to: compileVec3(element.to),
    }
}

function compileBoundingSphere(element) {
    return {
        type: element.type,
        uuid: element.uuid,
        meta: {
            ...exportNode(element)
        },
        ...exportBounding(element),
        position: compileVec3(element.position),
        radius: element.radius / blockSize
    }
}

function compileBoundingCapsule(element) {
    return {
        type: element.type,
        uuid: element.uuid,
        meta: {
            ...exportNode(element)
        },
        ...exportBounding(element),
        position: compileVec3(element.position),
        radius: element.radius / blockSize,
        height: element.height / blockSize
    }
}

function compileGroup(element) {
    let ret = {
        type: element.type,
        uuid: element.uuid,
        meta: {
            ...exportNode(element),
            isOpen: element.isOpen
        },
        origin: compileVec3(element.origin),
        rotation: rotationToRadians(element.rotation),
        elements: []
    };

    for (let el of element.children) {
        ret.elements.push(compileElement(el));
    }
    return ret;
}

function compileLocator(element) {
    return {
        type: element.type,
        uuid: element.uuid,
        meta: {
            ...exportNode(element)
        },
        position: compileVec3(element.position),
        rotation: rotationToRadians(element.rotation),
        ignore_inherited_scale: element.ignore_inherited_scale
    };
}

function compileNullObject(element) {
    return {
        type: element.type,
        uuid: element.uuid,
        meta: {
            ...exportNode(element)
        },
        position: compileVec3(element.position),
        ik_target: element.ik_target,
        ik_source: element.ik_source,
        lock_ik_target_rotation: element.lock_ik_target_rotation
    };
}

function compileElement(element) {
    if (!element.export) return void 0;
    if (element instanceof Cube) {
        return compileCube(element);
    } else if (element instanceof Mesh) {
        return compileMesh(element);
    } else if (element instanceof BoundingBox) {
        return compileBoundingBox(element);
    } else if (element instanceof BoundingSphere) {
        return compileBoundingSphere(element);
    } else if (element instanceof BoundingCapsule) {
        return compileBoundingCapsule(element);
    } else if (element instanceof Group) {
        return compileGroup(element);
    } else if (element instanceof Locator) {
        return compileLocator(element);
    } else if (element instanceof NullObject) {
        return compileNullObject(element);
    }
}