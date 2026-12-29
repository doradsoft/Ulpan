"""Small batch mesh builder for the Mount model. One Blender unit is an amah."""

from collections import defaultdict
from math import cos, pi, sin
import random

import bpy
from mathutils import Vector


def material(name, rgb, metal=0, rough=0.65, relief=0.04):
    """Weathered stone and hammered metal. Textures stay fixed in model space."""
    mat = bpy.data.materials.new(name)
    mat.use_nodes = True
    tree = mat.node_tree
    surface = tree.nodes.get("Principled BSDF")
    surface.inputs["Metallic"].default_value = metal
    surface.inputs["Roughness"].default_value = rough

    def noise(scale):
        node = tree.nodes.new("ShaderNodeTexNoise")
        node.inputs["Scale"].default_value = scale
        node.inputs["Detail"].default_value = 5
        tree.links.new(coords.outputs["Object"], node.inputs[0])
        return node.outputs[0]

    coords = tree.nodes.new("ShaderNodeTexCoord")
    palette = tree.nodes.new("ShaderNodeValToRGB")
    for entry, pos, factor in zip(palette.color_ramp.elements, [0.21, 0.78], [0.58, 1.22]):
        entry.position = pos
        entry.color = (*[v * factor for v in rgb], 1)
    tree.links.new(noise(0.65), palette.inputs[0])
    tree.links.new(palette.outputs[0], surface.inputs["Base Color"])
    bump = tree.nodes.new("ShaderNodeBump")
    bump.inputs["Strength"].default_value = 0.45
    bump.inputs["Distance"].default_value = relief
    tree.links.new(noise(9), bump.inputs["Height"])
    tree.links.new(bump.outputs[0], surface.inputs["Normal"])
    return mat


class Mason:
    def __init__(self):
        self.groups = defaultdict(lambda: ([], [], []))
        self.sections = defaultdict(list)
        self.section = "platform"
        self.random = random.Random(613)
        self.stone = [material("Limestone", (v, v * 0.83, v * 0.62)) for v in [0.62, 0.73, 0.66, 0.7, 0.77]]
        self.ivory = material("Marble", (0.91, 0.87, 0.77), rough=0.32, relief=0.008)
        self.gold = material("Gold", (1, 0.57, 0.095), 0.83, 0.26, 0.006)
        self.brass = material("Bronze", (0.68, 0.265, 0.085), 0.78, 0.31, 0.012)
        self.cedar = material("Cedar", (0.24, 0.084, 0.029))
        self.dark = material("Recess", (0.039, 0.021, 0.015))
        self.blue = material("Blue", (0.013, 0.062, 0.145))
        self.red = material("Crimson", (0.28, 0.016, 0.032))

    def mesh(self, vertices, faces, mat=None, bevel=0.045):
        points, polygons, materials = self.groups[self.section, bevel]
        offset = len(points)
        points.extend(vertices)
        polygons.extend(tuple(i + offset for i in face) for face in faces)
        materials.extend([mat or self.random.choice(self.stone)] * len(faces))

    def build(self):
        for (section, size), (verts, faces, materials) in self.groups.items():
            mesh = bpy.data.meshes.new(section)
            mesh.from_pydata(verts, [], faces)
            slots = list(dict.fromkeys(materials))
            for mat in slots:
                mesh.materials.append(mat)
            mesh.polygons.foreach_set("material_index", [slots.index(m) for m in materials])
            obj = bpy.data.objects.new(section, mesh)
            bpy.context.collection.objects.link(obj)
            self.sections[section].append(obj)
            if size:
                bevel = obj.modifiers.new("Hand dressed edges", "BEVEL")
                bevel.width = size
                bevel.segments = 2
                bevel.use_clamp_overlap = False
        self.groups.clear()

    def box(self, x, y, z, w, d, h, mat=None, bevel=0.045):
        """Centered horizontally, resting on z."""
        self.mesh(
            [
                (x + i * w / 2, y + j * d / 2, k)
                for k in (z, z + h)
                for i, j in ((-1, -1), (1, -1), (1, 1), (-1, 1))
            ],
            [(3, 2, 1, 0), (4, 5, 6, 7), (0, 1, 5, 4), (1, 2, 6, 5), (2, 3, 7, 6), (3, 0, 4, 7)],
            mat,
            bevel,
        )

    def lathe(self, x, y, z, profile, mat, sides=32, arc=2 * pi):
        """Turn a sequence of (height, radius) pairs around a vertical axis."""
        whole = arc == 2 * pi
        n = sides if whole else sides + 1
        verts = [
            (x + r * cos(arc * (j / sides - 0.5)), y + r * sin(arc * (j / sides - 0.5)), z + h)
            for h, r in profile
            for j in range(n)
        ]
        faces = [tuple(reversed(range(n))), tuple(range(len(verts) - n, len(verts)))]
        for i in range(0, len(verts) - n, n):
            faces.extend((i + j, i + (j + 1) % n, i + n + (j + 1) % n, i + n + j) for j in range(sides))
            if not whole:
                faces.append((i + n - 1, i, i + n, i + 2 * n - 1))
        self.mesh(verts, faces, mat, 0)

    def rod(self, a, b, radius, mat, sides=10):
        axis = Vector(b) - Vector(a)
        u = axis.orthogonal().normalized() * radius
        v = axis.normalized().cross(u)
        circle = [u * cos(i * 2 * pi / sides) + v * sin(i * 2 * pi / sides) for i in range(sides)]
        faces = [(i, (i + 1) % sides, (i + 1) % sides + sides, i + sides) for i in range(sides)]
        self.mesh([Vector(p) + d for p in (a, b) for d in circle], faces, mat, 0)

    def wall(self, x, y, z, length, depth, height, along_x=False, block=5):
        rows = max(1, round(height / (block * 0.43)))
        count = max(1, round(length / block))
        for i in range(rows):
            cuts = [-0.5] + [(j - 0.5 * (i % 2)) / count - 0.5 for j in range(1, count + i % 2)] + [0.5]
            for a, b in zip(cuts, cuts[1:]):
                center = length * (a + b) / 2
                width = length * (b - a)
                self.box(
                    x + (center if along_x else 0),
                    y + (0 if along_x else center),
                    z + i * height / rows,
                    width if along_x else depth,
                    depth if along_x else width,
                    height / rows,
                )

    def paving(self, x, y, z, width, depth, block=4):
        cols, rows = max(1, round(width / block)), max(1, round(depth / (block * 0.75)))
        for i in range(cols):
            for j in range(rows):
                self.box(
                    x + width * ((i + 0.5) / cols - 0.5),
                    y + depth * ((j + 0.5) / rows - 0.5),
                    z - 0.35,
                    width / cols,
                    depth / rows,
                    0.35,
                    bevel=0.018,
                )

    def column(self, x, y, z, height, r=1):
        for bottom, top, low, high in [
            (0, 0.055, 1.4, 1.4),
            (0.055, 0.08, 1.31, 1.1),
            (0.08, 0.09, 1.12, 1.12),
            (0.09, 0.86, 1, 0.84),
            (0.86, 0.88, 1, 1),
            (0.88, 0.96, 0.9, 1.55),
        ]:
            self.lathe(x, y, z, [(bottom * height, low * r), (top * height, high * r)], self.ivory, 24)
        self.box(x, y, z + 0.96 * height, 3.1 * r, 3.1 * r, 0.04 * height, self.ivory)

    def portal(self, x, z, width=135, floor=0, bronze=False):
        """Looking west through a 10 x 20 opening. The leaves are open."""
        for s in (-1, 1):
            self.wall(x, s * (width + 10) / 4, floor, (width - 10) / 2, 5, z + 24 - floor)
            for offset in range(17, int(width / 2), 10):
                self.box(x + 2.5, s * offset, floor, 1, 2, z + 23 - floor, self.ivory)
                for dz, d, h in [(0, 3.1, 0.7), (1, 2.6, 1), (21, 2.5, 0.6), (21.6, 3.1, 1.4)]:
                    self.box(x + 2.65, s * offset, z + dz, 1.46, d, h, self.ivory)
            for dz, depth, h, mat in [
                (0, 1, 0.42, self.ivory),
                (20, 0.38, 0.35, self.ivory),
                (23, 0.5, 0.86, self.blue),
                (23.86, 0.8, 0.25, self.gold),
            ]:
                self.box(x + 2.5, s * (width + 20) / 4, z + dz, depth, (width - 20) / 2, h, mat)
            self.box(x + 2.6, s * 5.6, z - 0.45, 1, 1.2, 20.45, self.ivory)
            self.box(x + 3.5, s * 8, floor, 3.6, 3.6, z - floor, self.ivory)
            self.column(x + 3.5, s * 8, z, 21, 1.07)
            self.box(x, s * 4.92, z, 5, 0.24, 20, self.brass if bronze else self.gold)
            for j in range(5):
                self.box(x, s * 4.75, z + 0.6 + 3.9 * j, 4, 0.14, 3.15, self.brass if bronze else self.gold)
            for j in range(12):
                self.box(x + 3.24, s * 5.62, z + 0.32 + 1.69 * j, 0.38, 0.38, 0.38, self.gold)
        self.wall(x, 0, z + 20, 10, 5, 4)
        self.box(x, 0, z + 24, 6, width + 1, 1, self.ivory)
        for dz, w, mat in [
            (20, 13, self.gold),
            (21, 21, self.ivory),
            (22, 20, self.blue),
            (23, 22, self.gold),
            (24, 23, self.ivory),
            (25, 21, self.cedar),
            (26, 23, self.ivory),
        ]:
            self.box(x + 2, 0, z + dz, 5, w, 1, mat)
        for j in range(-9, 10):
            self.lathe(
                x + 4.22,
                j,
                z + 22,
                [(0, 0.48), (0.24, 0.36), (0.48, 0.46), (0.78, 0.21), (1, 0.43)],
                self.gold,
                12,
            )
