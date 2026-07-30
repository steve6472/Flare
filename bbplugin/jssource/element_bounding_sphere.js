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