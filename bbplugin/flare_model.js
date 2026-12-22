let format;
let codec;
let addTextureEvent;
let onRenderFrameEvent;
let switchProjectEvent;
let onConvertEvent;

let renderedObjects = [];

// Used to convert to 0..1 base range
const blockSize = 16;
const FACE_NAMES = ['north', 'east', 'south', 'west', 'up', 'down'];
const FORMAT_ID = 'flare_model';
const JSON_INDENTATION = '    ';

// TODO: automatically set UV Size for texture to its size

function ensureNumber(input) {
    return isNaN(Number(input)) ? input : Number(input);
}

function isNumber(n) {
    return !isNaN(parseFloat(n)) && !isNaN(n - 0);
}

let shapeProperty;
let collisionRadiusProperty;
let collisionHalfHeight;

function isWrongFormat() {
    return Project.format && Project.format.id !== format.id;
}

function setupProperties() {
    shapeProperty = new Property(Locator, 'enum', 'collision_shape', {
        condition: () => !isWrongFormat(),
        default: 'none',
        values: ['none', 'sphere', 'capsule'],
        exposed: true,
        inputs: {
            element_panel: {
                input: {
                    label: 'Shape Type',
                    type: 'select',
                    options: {
                        none: 'None',
                        sphere: 'Sphere',
                        capsule: 'Capsule'
                    }
                }
            }
        }
    });

    collisionRadiusProperty = new Property(Locator, 'number', 'collision_radius', {
        condition: () => !isWrongFormat(),
        default: 1,
        exposed: true,
        inputs: {
            element_panel: {
                input: {
                    label: 'Radius',
                    type: 'num_slider',
                    min: 0.5,
                    step: 0.5
                }
            }
        }
    });

    collisionHalfHeight = new Property(Locator, 'number', 'collision_half_height', {
        condition: () => !isWrongFormat(),
        default: 1,
        exposed: true,
        inputs: {
            element_panel: {
                input: {
                    label: 'Half Height',
                    type: 'num_slider',
                    min: 0.5,
                    step: 0.5
                }
            }
        }
    });
}

function deleteProperties() {
    shapeProperty.delete();
    collisionRadiusProperty.delete();
    collisionHalfHeight.delete();
}
// noinspection JSUnusedGlobalSymbols,TypeScriptUMDGlobal

let BoundingSphere;
let boundingSphereAddAction;

function boundingSphereSetupElements() {
    BoundingSphere = class BoundingSphere extends OutlinerElement {
        constructor(data, uuid) {
            // noinspection JSCheckFunctionSignatures
            super(data, uuid);

            this.color = Math.floor(Math.random()*markerColors.length);
            this.visibility = true;

            for (let key in BoundingSphere.properties) {
                BoundingSphere.properties[key].reset(this);
            }
            if (data && typeof data === 'object') {
                this.extend(data);
            }
        }

        get origin() {
            return this.position;
        }
        getWorldCenter() {
            // noinspection JSUnresolvedReference
            return THREE.fastWorldPosition(this.mesh, Reusable.vec2);
        }

        extend(object) {
            for (let key in BoundingSphere.properties) {
                BoundingSphere.properties[key].merge(this, object)
            }
            if (typeof object.vertices == 'object') {
                for (let key in object.vertices) {
                    this.vertices[key] = object.vertices[key].slice();
                }
            }
            this.sanitizeName();
            return this;
        }

        getUndoCopy() {
            let copy = new BoundingSphere(this)
            copy.uuid = this.uuid;
            delete copy.parent;
            return copy;
        }
        getSaveCopy() {
            let el = {}
            for (let key in BoundingSphere.properties) {
                BoundingSphere.properties[key].copy(this, el)
            }
            el.type = 'bounding_sphere';
            el.uuid = this.uuid
            return el;
        }

        static behavior = {
            movable: true,
            rotatable: false,
            scalable: false
        }
    }

    BoundingSphere.prototype.title = 'Bounding Sphere';
    BoundingSphere.prototype.type = 'bounding_sphere';
    BoundingSphere.prototype.icon = 'fas fa-circle';
    BoundingSphere.prototype.movable = true;
    BoundingSphere.prototype.rotatable = true;
    BoundingSphere.prototype.needsUniqueName = false;
    BoundingSphere.prototype.color = 0;
    BoundingSphere.prototype.menu = new Menu([
        '_',
        ...Outliner.control_menu_group,
        '_',
        'rename',
        'delete',
        {
            name: 'Color',
            icon: 'color_lens',
            children() {
                return markerColors.map((color, i) => {return {
                    icon: 'bubble_chart',
                    color: color.standard,
                    name: color.name || 'cube.color.'+color.id,
                    click(element) {
                        element.forSelected((obj) => {
                            obj.color = i;
                            updateSelection();
                        }, 'Change color');
                    }
                }});
            }
        }
    ]);

    BoundingSphere.prototype.buttons = [
        Outliner.buttons.export,
        Outliner.buttons.locked,
        Outliner.buttons.visibility,
    ];

    new Property(BoundingSphere, 'string', 'name', {default: 'bounding_sphere'})
    new Property(BoundingSphere, 'vector', 'position')
    new Property(BoundingSphere, 'vector', 'rotation');
    new Property(BoundingSphere, 'vector', 'scale', {default: [1, 1, 1]});
    new Property(BoundingSphere, 'boolean', 'visibility', {default: true});
    new Property(BoundingSphere, 'number', 'radius', {
        condition: {formats: [FORMAT_ID]},
        default: 0.5,
        exposed: true,
        inputs: {
            element_panel: {
                input: {
                    label: 'Radius',
                    type: 'num_slider',
                    min: 0.5,
                    step: 0.5
                },
                onChange() {
                    updateSelection();
                }
            }
        }
    });
    new Property(BoundingSphere, 'array', 'function', {
        inputs: {
            element_panel: {
                input: {type: 'multi_select', label: 'Function', options: {
                        collision: 'Collision',
                        hitbox: 'Hitbox',
                    }}
            }
        }
    });

    OutlinerElement.registerType(BoundingSphere, 'bounding_sphere');

    const materials = {};
    function getMaterial(element) {
        if (!materials[element.color]) {
            let marker_color = markerColors[element.color % markerColors.length];
            materials[element.color] = {
                default: new THREE.LineBasicMaterial({color: new THREE.Color().set(marker_color.standard)}),
                selected: new THREE.LineBasicMaterial({color: new THREE.Color().set(marker_color.pastel)}),
            };
        }
        return materials[element.color];
    }

    new NodePreviewController(BoundingSphere, {
        setup(element) {
            // noinspection JSUnresolvedReference
            let mesh = new THREE.LineSegments(new THREE.WireframeGeometry(new THREE.SphereGeometry(1)), Canvas.emptyMaterials[0]);
            Project.nodes_3d[element.uuid] = mesh;
            mesh.name = element.uuid;
            mesh.type = element.type;
            mesh.isElement = true;
            // noinspection JSUnresolvedReference
            mesh.visible = element.visibility;
            mesh.rotation.order = Format.euler_order;

            this.updateTransform(element);
            this.updateGeometry(element);

            this.dispatchEvent('setup', {element});
        },
        updateTransform(element) {
            NodePreviewController.prototype.updateTransform.call(this, element);

            this.dispatchEvent('update_transform', {element});
        },
        updateGeometry(element) {
            this.dispatchEvent('update_geometry', {element});
        },
        updateSelection(element) {
            let mesh = element.mesh;
            let materials = getMaterial(element);
            mesh.material = element.selected ? materials.selected : materials.default;
            // noinspection JSUnresolvedReference
            mesh.scale.setScalar(element.radius);

            this.dispatchEvent('update_selection', {element});
        },
        updateVisibility(element) {
            // noinspection JSUnresolvedReference
            element.mesh.visible = (Modes.paint || Modes.display) ? false : element.visibility;

            this.dispatchEvent('update_visibility', {element});
        }
    });

    boundingSphereAddAction = new Action('add_bounding_sphere', {
        name: 'Add Bounding Sphere',
        icon: 'fa-circle',
        category: 'edit',
        condition: {modes: ['edit'], formats: [FORMAT_ID]},
        click() {
            Undo.initEdit({outliner: true, elements: [], selection: true});
            let boundingSphere = new BoundingSphere().init()
            let group = getCurrentGroup();
            if (group) {
                boundingSphere.addTo(group);
                if (settings.inherit_parent_color.value)boundingSphere.color = group.color;
            }

            unselectAll();
            boundingSphere.select();
            Undo.finishEdit('Add bounding sphere', {outliner: true, elements: Outliner.selected, selection: true});
            // noinspection JSCheckFunctionSignatures
            Blockbench.dispatchEvent( 'add_bounding_sphere', {object: boundingSphere} );

            return boundingSphere;
        }
    });
    BARS.defineActions(boundingSphereAddAction);
    BarItems.add_element.side_menu.addAction(boundingSphereAddAction);
}

function boundingSphereDeleteElements() {
    boundingSphereAddAction.delete();
}
// noinspection JSUnusedGlobalSymbols,TypeScriptUMDGlobal

let BoundingCapsule;
let boundingCapsuleAddAction;

function boundingCapsuleSetupElements() {
    BoundingCapsule = class BoundingCapsule extends OutlinerElement {
        constructor(data, uuid) {
            // noinspection JSCheckFunctionSignatures
            super(data, uuid);

            for (let key in BoundingCapsule.properties) {
                BoundingCapsule.properties[key].reset(this);
            }
            if (data && typeof data === 'object') {
                this.extend(data);
            }
            this.color = Math.floor(Math.random()*markerColors.length);
            this.visibility = true;
        }

        get origin() {
            return this.position;
        }
        getWorldCenter() {
            // noinspection JSUnresolvedReference
            return THREE.fastWorldPosition(this.mesh, Reusable.vec2);
        }

        extend(object) {
            for (let key in BoundingCapsule.properties) {
                BoundingCapsule.properties[key].merge(this, object)
            }
            if (typeof object.vertices == 'object') {
                for (let key in object.vertices) {
                    this.vertices[key] = object.vertices[key].slice();
                }
            }
            this.sanitizeName();
            return this;
        }

        getUndoCopy() {
            let copy = new BoundingCapsule(this)
            copy.uuid = this.uuid;
            delete copy.parent;
            return copy;
        }
        getSaveCopy() {
            let el = {}
            for (let key in BoundingCapsule.properties) {
                BoundingCapsule.properties[key].copy(this, el)
            }
            el.type = 'bounding_capsule';
            el.uuid = this.uuid
            return el;
        }

        static behavior = {
            movable: true,
            rotatable: false,
            scalable: false
        }
    }

    BoundingCapsule.prototype.title = 'Bounding Capsule';
    BoundingCapsule.prototype.type = 'bounding_capsule';
    BoundingCapsule.prototype.icon = 'fas fa-capsules';
    BoundingCapsule.prototype.movable = true;
    BoundingCapsule.prototype.rotatable = true;
    BoundingCapsule.prototype.needsUniqueName = false;
    BoundingCapsule.prototype.color = 0;
    BoundingCapsule.prototype.menu = new Menu([
        '_',
        ...Outliner.control_menu_group,
        '_',
        'rename',
        'delete',
        {
            name: 'Color',
            icon: 'color_lens',
            children() {
                return markerColors.map((color, i) => {return {
                    icon: 'bubble_chart',
                    color: color.standard,
                    name: color.name || 'cube.color.'+color.id,
                    click(element) {
                        element.forSelected((obj) => {
                            obj.color = i;
                            updateSelection();
                        }, 'Change color');
                    }
                }});
            }
        }
    ]);

    BoundingCapsule.prototype.buttons = [
        Outliner.buttons.export,
        Outliner.buttons.locked,
        Outliner.buttons.visibility,
    ];

    new Property(BoundingCapsule, 'string', 'name', {default: 'bounding_capsule'})
    new Property(BoundingCapsule, 'vector', 'position')
    new Property(BoundingCapsule, 'vector', 'rotation');
    new Property(BoundingCapsule, 'vector', 'scale', {default: [1, 1, 1]});
    new Property(BoundingCapsule, 'boolean', 'visibility', {default: true});
    new Property(BoundingCapsule, 'number', 'radius', {
        condition: {formats: [FORMAT_ID]},
        default: 0.5,
        exposed: true,
        inputs: {
            element_panel: {
                input: {
                    label: 'Radius',
                    type: 'num_slider',
                    min: 0.5,
                    step: 0.5
                },
                onChange() {
                    updateSelection();
                }
            }
        }
    });
    new Property(BoundingCapsule, 'number', 'height', {
        condition: {formats: [FORMAT_ID]},
        default: 1,
        exposed: true,
        inputs: {
            element_panel: {
                input: {
                    label: 'Height',
                    type: 'num_slider',
                    min: 0.5,
                    step: 0.5
                },
                onChange() {
                    updateSelection();
                }
            }
        }
    });
    new Property(BoundingCapsule, 'array', 'function', {
        inputs: {
            element_panel: {
                input: {type: 'multi_select', label: 'Function', options: {
                        collision: 'Collision',
                        hitbox: 'Hitbox',
                    }}
            }
        }
    });

    OutlinerElement.registerType(BoundingCapsule, 'bounding_capsule');

    const materials = {};
    function getMaterial(element) {
        if (!materials[element.color]) {
            let marker_color = markerColors[element.color % markerColors.length];
            materials[element.color] = {
                default: new THREE.LineBasicMaterial({color: new THREE.Color().set(marker_color.standard)}),
                selected: new THREE.LineBasicMaterial({color: new THREE.Color().set(marker_color.pastel)}),
            };
        }
        return materials[element.color];
    }

    new NodePreviewController(BoundingCapsule, {
        setup(element) {
            let mesh = new THREE.LineSegments(new THREE.WireframeGeometry(new THREE.CylinderGeometry(1, 1, 1)), Canvas.emptyMaterials[0]);
            Project.nodes_3d[element.uuid] = mesh;
            mesh.name = element.uuid;
            mesh.type = element.type;
            mesh.isElement = true;
            // noinspection JSUnresolvedReference
            mesh.visible = element.visibility;
            mesh.rotation.order = Format.euler_order;

            // noinspection JSUnresolvedReference
            let topHemisphere = new THREE.LineSegments(
                new THREE.WireframeGeometry(
                    new THREE.SphereGeometry(1, 8, 3, 0, 2*Math.PI, 0, Math.PI/2)
                ),
                Canvas.emptyMaterials[0]
            );
            topHemisphere.no_export = true;
            topHemisphere.name = element.uuid + '_top_hemisphere';
            // noinspection JSUnresolvedReference
            topHemisphere.visible = element.visibility;
            topHemisphere.translateY(0.5);
            mesh.add(topHemisphere);

            // noinspection JSUnresolvedReference
            let bottomHemisphere = new THREE.LineSegments(
                new THREE.WireframeGeometry(
                    new THREE.SphereGeometry(1, 8, 3, 0, 2*Math.PI, Math.PI/2, Math.PI / 2)
                ),
                Canvas.emptyMaterials[0]
            );
            bottomHemisphere.no_export = true;
            bottomHemisphere.name = element.uuid + '_bottom_hemisphere';
            // noinspection JSUnresolvedReference
            bottomHemisphere.visible = element.visibility;
            bottomHemisphere.translateY(-0.5);
            mesh.add(bottomHemisphere);

            this.updateTransform(element);
            this.updateGeometry(element);

            this.dispatchEvent('setup', {element});
        },
        updateTransform(element) {
            NodePreviewController.prototype.updateTransform.call(this, element);

            this.dispatchEvent('update_transform', {element});
        },
        updateGeometry(element) {
            this.dispatchEvent('update_geometry', {element});
        },
        updateSelection(element) {
            let mesh = element.mesh;
            let materials = getMaterial(element);
            let material = element.selected ? materials.selected : materials.default;
            mesh.material = material;
            mesh.getObjectByName(element.uuid + "_top_hemisphere").material = material;
            mesh.getObjectByName(element.uuid + "_bottom_hemisphere").material = material;
            // noinspection JSUnresolvedReference
            mesh.scale.set(element.radius, element.height, element.radius);
            //mesh.getObjectByName(element.uuid + "_top_hemisphere").position.set(0, element.half_height / 2, 0);

            this.dispatchEvent('update_selection', {element});
        },
        updateVisibility(element) {
            // noinspection JSUnresolvedReference
            element.mesh.visible = (Modes.paint || Modes.display) ? false : element.visibility;

            this.dispatchEvent('update_visibility', {element});
        }
    });

    boundingCapsuleAddAction = new Action('add_bounding_capsule', {
        name: 'Add Bounding Capsule',
        icon: 'fa-capsules',
        category: 'edit',
        condition: {modes: ['edit'], formats: [FORMAT_ID]},
        click() {
            Undo.initEdit({outliner: true, elements: [], selection: true});
            let boundingCapsule = new BoundingCapsule().init()
            let group = getCurrentGroup();
            if (group) {
                boundingCapsule.addTo(group);
                if (settings.inherit_parent_color.value)boundingCapsule.color = group.color;
            }

            unselectAll();
            boundingCapsule.select();
            Undo.finishEdit('Add bounding capsule', {outliner: true, elements: Outliner.selected, selection: true});
            // noinspection JSCheckFunctionSignatures
            Blockbench.dispatchEvent( 'add_bounding_capsule', {object: boundingCapsule} );

            return boundingCapsule;
        }
    });
    BARS.defineActions(boundingCapsuleAddAction);
    BarItems.add_element.side_menu.addAction(boundingCapsuleAddAction);
}

function boundingCapsuleDeleteElements() {
    boundingCapsuleAddAction.delete();
}

function setupElements() {
    boundingSphereSetupElements();
    boundingCapsuleSetupElements();
}

function deleteElements() {
    boundingSphereDeleteElements();
    boundingCapsuleDeleteElements();
}

BBPlugin.register('flare_model', {
    title: 'Flare Model',
    author: 'steve6472',
    icon: 'icon',
    description: 'Used by projects using the Flare render engine',
    version: '0.0.1',
    variant: 'both',
    await_loading: true,
    onload() {
        setupFormat();
        addTextureEvent = Blockbench.on(
            'add_texture',
            (texture) => verifyTexture(texture.texture.path, true));
        settings.dialog_save_codec.set(false);
        onRenderFrameEvent = Blockbench.on(
            'render_frame',
            () => render()
        );
        switchProjectEvent = Blockbench.on(
            'select_project',
            () => clearRender()
        );
        onConvertEvent = Blockbench.on(
            'convert_format',
            (event) => {
                if (event.old_format.euler_order !== 'ZYX' || event.format.euler_order !== 'XYZ')
                    return;

                function fixElementRotation(element) {
                    let rotation_euler = new THREE.Euler(0, 0, 0, 'ZYX').fromArray(element.rotation.map(Math.degToRad));
                    rotation_euler.reorder('XYZ');
                    element.rotation.V3_set(rotation_euler.toArray().map(r => Math.roundTo(Math.radToDeg(r), 4)));

                    if (element.children) {
                        for (let el of element.children) {
                            fixElementRotation(el);
                        }
                    }
                }

                for (let element of Outliner.root) {
                    fixElementRotation(element);
                }

                let shouldShowKeyframeWarning = false;
                for (let animation of Animation.all) {
                    for (let animatorUUID in animation.animators) {
                        for (let keyframe of animation.animators[animatorUUID].keyframes) {
                            if (keyframe.channel !== "rotation") {
                                continue;
                            }

                            if (!isNumber(keyframe.data_points[0].x) || !isNumber(keyframe.data_points[0].y) || !isNumber(keyframe.data_points[0].z)) {
                                shouldShowKeyframeWarning = true;
                            } else {
                                for (let i = 0; i < keyframe.data_points.length; i++) {
                                    let rotation_euler = new THREE.Euler(
                                        Math.degToRad(keyframe.data_points[i].x),
                                        Math.degToRad(keyframe.data_points[i].y),
                                        Math.degToRad(keyframe.data_points[i].z),
                                        'ZYX');
                                    rotation_euler.reorder('XYZ');
                                    keyframe.data_points[i].x = Math.roundTo(Math.radToDeg(rotation_euler.x), 4);
                                    keyframe.data_points[i].y = Math.roundTo(Math.radToDeg(rotation_euler.y), 4);
                                    keyframe.data_points[i].z = Math.roundTo(Math.radToDeg(rotation_euler.z), 4);
                                }
                            }
                        }
                    }
                }

                if (shouldShowKeyframeWarning) {
                    Blockbench.showMessageBox({
                        buttons: ['Acknowledge'],
                        icon: 'warning',
                        confirm: 0,
                        title: 'Conversion not fully possible',
                        message: 'Can not fully convert all keyframes, they may contain non-numbers or molang'
                    });
                }
            }
        );
        setupElements();
        setupProperties();
    },
    onunload() {
        format.delete();
        codec.export_action.delete();
        codec.delete();
        addTextureEvent.delete();
        onRenderFrameEvent.delete();
        deleteElements();
        deleteProperties();

        Project.export_path = '';

        clearRender();
    }
});

function clearRender() {
    renderedObjects.forEach(object => {
        Canvas.scene.remove(object);
    });
    renderedObjects.length = 0;
}

function addGeo(geo, element) {
    geo.translateX(element.position[0]);
    geo.translateY(element.position[1]);
    geo.translateZ(element.position[2]);
    geo.rotateZ(Math.degToRad(element.rotation[0]));
    geo.rotateY(Math.degToRad(element.rotation[1]));
    geo.rotateX(Math.degToRad(element.rotation[2]));
    renderedObjects.push(geo);
    Canvas.scene.add(geo);
}

function render() {
    if (Project.format && Project.format.id !== format.id) {
        return;
    }

    clearRender();

    for (let element of Outliner.root) {
        if (element instanceof Locator) {

            if (element.collision_shape === 'sphere') {
                let geometry = new THREE.SphereGeometry(element.collision_radius / 2);
                let wireframe = new THREE.WireframeGeometry(geometry);
                let geo = new THREE.LineSegments(wireframe);
                addGeo(geo, element);

            } else if (element.collision_shape === 'capsule') {
                let topHemisphere = new THREE.SphereGeometry(element.collision_radius / 2, 8, 3, 0, 2*Math.PI, 0, Math.PI/2);
                let topHemisphereWire = new THREE.WireframeGeometry(topHemisphere);
                let topHemisphereGeo = new THREE.LineSegments(topHemisphereWire);
                topHemisphereGeo.translateY(element.collision_half_height / 2);
                addGeo(topHemisphereGeo, element);

                let bottomHemisphere = new THREE.SphereGeometry(element.collision_radius / 2, 8, 3, 0, 2*Math.PI, Math.PI/2, Math.PI / 2);
                let bottomHemisphereWire = new THREE.WireframeGeometry(bottomHemisphere);
                let bottomHemisphereGeo = new THREE.LineSegments(bottomHemisphereWire);
                bottomHemisphereGeo.translateY(-element.collision_half_height / 2);
                addGeo(bottomHemisphereGeo, element);

                let cylinder = new THREE.CylinderGeometry(element.collision_radius / 2, element.collision_radius / 2, element.collision_half_height);
                let cylinderWire = new THREE.WireframeGeometry(cylinder);
                let cylinderGeo = new THREE.LineSegments(cylinderWire);
                addGeo(cylinderGeo, element);
            }
        }
    }
}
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
function extractTextureKey(path) {
    if (!verifyTexture(path, false))
        return false;
    let pathArr = path.split(osfs);

    function findModulesRoot() {
        let pattern = ['modules', null, null, 'textures', 'model'];
        if (pathArr.length < pattern)
            return false;

        mainLoop: for (let i = 0; i < pathArr.length - pattern.length; i++) {
            for (let j = 0; j < pattern.length; j++) {
                if (pattern[j] != null && pathArr[i + j] !== pattern[j]) {
                    continue mainLoop;
                }
            }
            return i;
        }
    }

    let rootIndex = findModulesRoot();
    if (!rootIndex)
        return false;

    let filename = pathArr[pathArr.length - 1].split('.')[0];
    let namespace = pathArr[rootIndex + 2];
    let inModulePath = '';
    for (let i = rootIndex + 5; i < pathArr.length - 1; i++) {
        inModulePath += pathArr[i] + '/';
    }
    return namespace + ":" + inModulePath + filename;
}

function verifyTexture(path, showDialogs) {
    if (Project.format.id !== format.id || !path)
        return true;

    if (!path.endsWith('.png')) {
        if (showDialogs) Blockbench.showMessageBox({
            buttons: ['Acknowledge'],
            icon: 'folder_open',
            confirm: 0,
            title: 'Invalid Texture Extension',
            message: 'Textures have to end with .png and be of PNG type'
        });
        return false;
    }

    if (!(path.includes(osfs+'modules'+osfs) && path.includes(osfs+'textures'+osfs))) {
        if (showDialogs) Blockbench.showMessageBox({
            buttons: ['Acknowledge'],
            icon: 'folder_open',
            confirm: 0,
            title: 'Invalid Texture',
            message: 'The imported texture is not contained in a module.\n' +
                'Flare can only load textures inside the texture folder of a module.'
        });
        return false;
    }

    if (!path.includes(osfs+'model'+osfs)) {
        if (showDialogs) Blockbench.showMessageBox({
            buttons: ['Acknowledge'],
            icon: 'folder_open',
            confirm: 0,
            title: 'Invalid Model Texture',
            message: 'Model textures have to be under the textures'+osfs+'model directory.<br><br>' +
                '(Otherwise they will not be included within the model atlas and won\'t be rendered)'
        });
        return false;
    }
    return true;
}

function setupFormat() {
    codec = setupCodec();
    format = new ModelFormat(FORMAT_ID, {

        // FormatOptions
        name: 'Flare Model',
        description: 'Model for the Flare render engine',
        show_on_start_screen: true,
        target: ['Flare', 'Orbiter'],
        codec: codec,

        // FormatFeatures
        box_uv: false,
        optional_box_uv: true,
        single_texture: false,
        per_group_texture: false,
        per_texture_uv_size: true,
        texture_wrap_default: 'limited',
        model_identifier: false,
        parent_model_id: false,
        animated_textures: true,
        bone_rig: true,
        armature_rig: false,
        centered_grid: true,
        block_size: blockSize,
        forward_direction: '-z',
        rotate_cubes: true,
        stretch_cubes: true,
        integer_size: false,
        meshes: true,
        // TODO: try to support splines
        splines: false,
        texture_meshes: false,
        // TODO: support for billboards :)
        billboards: false,
        bounding_boxes: true,
        locators: true,
        pbr: false,
        rotation_limit: false,
        rotation_snap: false,
        euler_order: 'XYZ',
        // I just wanna see what this is lol
        uv_rotation: true,
        java_face_properties: false,
        select_texture_for_particles: false,
        texture_mcmeta: false,
        // What is this
        bone_binding_expression: true,
        // also what is this
        animation_files: false,
        // Allows folder + namespace in texture settings
        texture_folder: false,
        // This somewhy removes the outliner...
        //image_editor: true,
        edit_mode: true,
        paint_mode: true,
        // MC - display options such as slot, ground, fixed...
        display_mode: false,
        animation_mode: true,
        pose_mode: false,
        animation_controllers: true,
        animation_loop_wrapping: true,
        // This needs to be false so we can smootly interpolate rotation keyframes
        quaternion_interpolation: false,
        // This needs to be true so we can smootly interpolate rotation keyframes
        per_animator_rotation_interpolation: true,
        // should prob. be false
        box_uv_float_size: false,
        java_cube_shading_properties: false,
        cullfaces: false,
        node_name_regex: false,
        render_sides: 'front'
    });
    codec.format = format;
}

/*
 * Codec
 */

function setupCodec() {
    let codec = new Codec('flare_model', {
        name: 'Flare Model',
        extension: 'fm',
        remember: true,
        support_partial_export: false,
        load_filter: {
            type: 'json',
            extensions: ['fm']
        },

        load(model, file, args = {}) {
            if (args.import_to_current_project) {
                return;
            }

            setupProject(format);

            this.parse(model, file.path, args);

            if (file.path && isApp && this.remember && !file.no_file) {
                Project.export_path = file.path;
                let pathSplit = file.path.split(osfs);
                Project.name = pathSplit[pathSplit.length - 1].split(".")[0];
                addRecentProject({
                    name: Project.name + ".fm",
                    path: Project.export_path,
                    icon: Format.icon
                });
                let project = Project;
                setTimeout(() => {
                    if (Project === project) { // noinspection JSIgnoredPromiseFromCall
                        updateRecentProjectThumbnail();
                    }
                }, 500);
            }

            Settings.updateSettingsInProfiles();
        },
        compile(options) {
            let model = {
                meta: {
                    uv_size: [Project.texture_width, Project.texture_height]
                },
                elements: [],
                animations: [],
                controllers: {},
                textures: []
            }

            if (Interface.Panels.variable_placeholders.inside_vue._data.text) {
                model.global_variables = Interface.Panels.variable_placeholders.inside_vue._data.text.split("\n");
            }

            for (let texture of Project.textures) {
                let key = extractTextureKey(texture.path);
                if (key) {
                    model.textures.push({
                        key: key,
                        path: texture.path,
                        uuid: texture.uuid,
                        name: texture.name,
                        uv_width: texture.uv_width,
                        uv_height: texture.uv_height
                    });
                } else {
                    model.textures.push({
                        path: texture.path,
                        uuid: texture.uuid,
                        name: texture.name,
                        uv_width: texture.uv_width,
                        uv_height: texture.uv_height
                    })
                }
            }

            for (let element of Outliner.root) {
                let compiled = compileElement(element);
                if (compiled) model.elements.push(compiled);
            }

            for (let animation of Animation.all) {
                let compiled = compileAnimation(animation);
                if (compiled) model.animations.push(compiled);
            }

            for (let controller of AnimationController.all) {
                let compiled = compileController(controller);
                if (compiled) {
                    model.controllers[compiled.name] = compiled.controller;
                }
            }

            return compileJSON(model, {
                indentation: JSON_INDENTATION,
                final_newline: false
            });
        },
        parse(model, path, args = {}) {
            let elements = [];
            let textures = [];
            let animations = [];
            let controllers = [];
            let meta = model.meta;

            if (model.global_variables) {
                Interface.Panels.variable_placeholders.inside_vue._data.text = model.global_variables.join("\n");
            }

            Project.texture_width = meta?.uv_size?.[0] ?? 16;
            Project.texture_height = meta?.uv_size?.[1] ?? 16;

            let textureMap = {};
            for (let data of model.textures) {
                let texture = new Texture({
                    path: data.path,
                    uuid: data.uuid,
                    name: data.name
                }, data.uuid);
                texture.uv_width = data.uv_width;
                texture.uv_height = data.uv_height;
                textures.push(texture);
                texture.loadContentFromPath(texture.path);
                texture.add(false);
                if (data.key)
                    textureMap[data.key] = texture;
                else if (data.uuid)
                    textureMap[data.uuid] = texture;
            }

            for (let element of model.elements) {
                elements.push(parseElement(element, textureMap));
            }

            function add(element, parent) {
                element.addTo(parent).init();

                if (element instanceof Group) {
                    for (let child of element.children) {
                        add(child, element);
                    }
                }
            }

            for (let element of elements) {
                add(element, 'root');
            }

            for (let animation of model.animations) {
                animations.push(parseAnimation(animation));
            }

            for (let controller in model.controllers) {
                controllers.push(parseController(model.controllers[controller], controller));
            }

            return {elements, textures, animations, controllers};
        },

        async export(options) {
            if (Object.keys(this.export_options).length) {
                let result = await this.promptExportOptions();
                if (result === null) return;
            }

            Blockbench.export({
                resource_id: 'model',
                type: this.name,
                extensions: [this.extension],
                name: this.fileName(),
                startpath: this.startPath(),
                content: this.compile(options)
            }, (path) => {
                this.afterDownload(path);
                Project.export_path = path;
            });
        }
    });

    codec.export_action = new Action('export_flare_model', {
        name: 'Export Flare Model',
        description: 'Export an fm file',
        icon: 'error',
        category: 'file',
        click: function () {
            codec.export();
        }
    });
    MenuBar.addAction(codec.export_action, 'file.export');

    return codec;
}
