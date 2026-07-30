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