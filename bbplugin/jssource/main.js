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

//#include properties.js
//#include elements.js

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

//#include rendering.js
//#include compile_elements.js
//#include compile_animations.js
//#include compile_controllers.js
//#include parse_elements.js
//#include parse_animations.js
//#include parse_controllers.js
//#include textures.js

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