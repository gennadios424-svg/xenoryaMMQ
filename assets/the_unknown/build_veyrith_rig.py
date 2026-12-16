"""
Veyrith rig + animation builder for Blender 4.x
Run from Blender's Scripting workspace with this file in the same folder
as the original OBJ/MTL. It imports the mesh, creates a humanoid armature,
binds the mesh with automatic weights, and creates four looping actions.
"""
import bpy, math
from mathutils import Vector

ROOT = bpy.path.abspath("//")
OBJ = ROOT + "the_unknown.obj"
ARMATURE_NAME = "Veyrith_Rig"

# Clear scene, then import the source mesh (Blender's OBJ importer converts it to Z-up).
bpy.ops.object.select_all(action="SELECT")
bpy.ops.object.delete(use_global=False)
try:
    bpy.ops.wm.obj_import(filepath=OBJ, forward_axis="NEGATIVE_Z", up_axis="Y")
except Exception:
    bpy.ops.import_scene.obj(filepath=OBJ, axis_forward="-Z", axis_up="Y")

meshes = [o for o in bpy.context.scene.objects if o.type == "MESH"]
if not meshes:
    raise RuntimeError("No mesh imported. Keep the OBJ beside this script.")

# Determine bounds and build a proportion-aware skeleton.
verts = [o.matrix_world @ Vector(corner) for o in meshes for corner in o.bound_box]
minv = Vector((min(v.x for v in verts), min(v.y for v in verts), min(v.z for v in verts)))
maxv = Vector((max(v.x for v in verts), max(v.y for v in verts), max(v.z for v in verts)))
cx, cy = (minv.x + maxv.x) * .5, (minv.y + maxv.y) * .5
h = maxv.z - minv.z
if h <= 0.01: raise RuntimeError("Model has no usable height.")
def P(x, z, y=cy): return (cx + x*h, y, minv.z + z*h)

arm_data = bpy.data.armatures.new(ARMATURE_NAME)
rig = bpy.data.objects.new(ARMATURE_NAME, arm_data)
bpy.context.collection.objects.link(rig)
bpy.context.view_layer.objects.active = rig
rig.select_set(True)
bpy.ops.object.mode_set(mode="EDIT")
bones = {}
def bone(name, head, tail, parent=None, connected=False):
    b = arm_data.edit_bones.new(name)
    b.head, b.tail = head, tail
    if parent: b.parent = bones[parent]
    b.use_connect = connected
    bones[name] = b

bone("Root", P(0,.04), P(0,.16))
bone("Pelvis", P(0,.43), P(0,.53), "Root")
bone("Spine", P(0,.53), P(0,.70), "Pelvis")
bone("Chest", P(0,.70), P(0,.82), "Spine")
bone("Neck", P(0,.82), P(0,.89), "Chest")
bone("Head", P(0,.89), P(0,.99), "Neck")
for side, s in (("L",-1),("R",1)):
    bone("Clavicle."+side, P(0,.79), P(s*.16,.79), "Chest")
    bone("UpperArm."+side, P(s*.16,.79), P(s*.29,.58), "Clavicle."+side)
    bone("Forearm."+side, P(s*.29,.58), P(s*.34,.38), "UpperArm."+side)
    bone("Hand."+side, P(s*.34,.38), P(s*.36,.31), "Forearm."+side)
    bone("Thigh."+side, P(s*.07,.45), P(s*.09,.26), "Pelvis")
    bone("Shin."+side, P(s*.09,.26), P(s*.10,.07), "Thigh."+side)
    bone("Foot."+side, P(s*.10,.07), P(s*.10,.025), "Shin."+side)
bpy.ops.object.mode_set(mode="OBJECT")

# Parent each mesh part to the rig using Blender's automatic skin weights.
for obj in meshes:
    bpy.ops.object.select_all(action="DESELECT")
    obj.select_set(True); rig.select_set(True)
    bpy.context.view_layer.objects.active = rig
    try:
        bpy.ops.object.parent_set(type="ARMATURE_AUTO")
    except Exception as exc:
        print("Auto weights warning for", obj.name, exc)
        obj.parent = rig
        mod = obj.modifiers.new("Veyrith Armature", "ARMATURE")
        mod.object = rig

# Keep the purple palette even if the OBJ's legacy MTL importer is unavailable.
palette = {
    "Veyrith_Violet": (0.20, 0.055, 0.48, 1),
    "Veyrith_Shadow": (0.055, 0.018, 0.16, 1),
    "Veyrith_Lilac": (0.72, 0.52, 1.0, 1),
    "Veyrith_Crystal": (0.38, 0.12, 0.85, 1),
}
for name, color in palette.items():
    mat = bpy.data.materials.get(name) or bpy.data.materials.new(name)
    mat.diffuse_color = color
    mat.use_nodes = True
    bs = mat.node_tree.nodes.get("Principled BSDF")
    if bs:
        bs.inputs["Base Color"].default_value = color
        bs.inputs["Metallic"].default_value = 0.12
        bs.inputs["Roughness"].default_value = 0.42
    # Assign the main purple material to any imported parts without a material.
    for obj in meshes:
        if not obj.data.materials: obj.data.materials.append(mat)

# Animation helper: key selected bones at frame numbers; rotations are radians.
def make_action(name, length, keys):
    action = bpy.data.actions.new(name)
    rig.animation_data_create()
    rig.animation_data.action = action
    bpy.context.scene.frame_start, bpy.context.scene.frame_end = 1, length
    for frame, pose in keys:
        bpy.context.scene.frame_set(frame)
        for bone_name, rot in pose.items():
            pb = rig.pose.bones.get(bone_name)
            if pb:
                pb.rotation_mode = "XYZ"
                pb.rotation_euler = rot
                pb.keyframe_insert(data_path="rotation_euler", frame=frame, group=bone_name)
    for fc in action.fcurves:
        for kp in fc.keyframe_points:
            kp.interpolation = "BEZIER"
        # Cyclic modifiers make each action loop smoothly.
        fc.modifiers.new("CYCLES")
    action.use_fake_user = True
    return action

make_action("Veyrith_Idle", 48, [
 (1, {"Chest":(0,0,0), "Head":(0,0,0), "UpperArm.L":(.04,0,-.04), "UpperArm.R":(.04,0,.04)}),
 (24, {"Chest":(-.025,0,0), "Head":(.025,0,0), "UpperArm.L":(0,0,-.02), "UpperArm.R":(0,0,.02)}),
 (48, {"Chest":(0,0,0), "Head":(0,0,0), "UpperArm.L":(.04,0,-.04), "UpperArm.R":(.04,0,.04)}),
])
make_action("Veyrith_Walk", 24, [
 (1, {"UpperArm.L":(-.35,0,0), "UpperArm.R":(.35,0,0), "Thigh.L":(.38,0,0), "Thigh.R":(-.38,0,0), "Shin.L":(-.15,0,0), "Shin.R":(.15,0,0)}),
 (7, {"UpperArm.L":(0,0,0), "UpperArm.R":(0,0,0), "Thigh.L":(0,0,0), "Thigh.R":(0,0,0)}),
 (13, {"UpperArm.L":(.35,0,0), "UpperArm.R":(-.35,0,0), "Thigh.L":(-.38,0,0), "Thigh.R":(.38,0,0), "Shin.L":(.15,0,0), "Shin.R":(-.15,0,0)}),
 (19, {"UpperArm.L":(0,0,0), "UpperArm.R":(0,0,0), "Thigh.L":(0,0,0), "Thigh.R":(0,0,0)}),
 (25, {"UpperArm.L":(-.35,0,0), "UpperArm.R":(.35,0,0), "Thigh.L":(.38,0,0), "Thigh.R":(-.38,0,0)}),
])
make_action("Veyrith_Run", 16, [
 (1, {"UpperArm.L":(-.75,0,0), "UpperArm.R":(.75,0,0), "Thigh.L":(.72,0,0), "Thigh.R":(-.72,0,0)}),
 (5, {"UpperArm.L":(.55,0,0), "UpperArm.R":(-.55,0,0), "Thigh.L":(-.68,0,0), "Thigh.R":(.68,0,0)}),
 (9, {"UpperArm.L":(.75,0,0), "UpperArm.R":(-.75,0,0), "Thigh.L":(-.72,0,0), "Thigh.R":(.72,0,0)}),
 (13, {"UpperArm.L":(-.55,0,0), "UpperArm.R":(.55,0,0), "Thigh.L":(.68,0,0), "Thigh.R":(-.68,0,0)}),
 (17, {"UpperArm.L":(-.75,0,0), "UpperArm.R":(.75,0,0), "Thigh.L":(.72,0,0), "Thigh.R":(-.72,0,0)}),
])
make_action("Veyrith_Arcane_Idle", 60, [
 (1, {"Head":(-.08,0,0), "UpperArm.L":(-.25,0,-.32), "UpperArm.R":(-.25,0,.32), "Forearm.L":(-.35,0,0), "Forearm.R":(-.35,0,0)}),
 (30, {"Head":(.08,0,0), "UpperArm.L":(-.42,0,-.48), "UpperArm.R":(-.42,0,.48), "Forearm.L":(-.55,0,0), "Forearm.R":(-.55,0,0)}),
 (60, {"Head":(-.08,0,0), "UpperArm.L":(-.25,0,-.32), "UpperArm.R":(-.25,0,.32), "Forearm.L":(-.35,0,0), "Forearm.R":(-.35,0,0)}),
])

# Save a native Blender project beside the source files.
bpy.ops.object.select_all(action="DESELECT")
rig.select_set(True)
bpy.context.view_layer.objects.active = rig
bpy.ops.wm.save_as_mainfile(filepath=ROOT + "Veyrith_Rigged.blend")
print("Veyrith rig built. Actions: Idle, Walk, Run, Arcane_Idle.")
