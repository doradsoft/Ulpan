"""Interior cutaway, furnishings and curtains. See guides/har-habayit.md."""

from math import pi, sin

from architecture import material


def build(m):
    m.section = "interior"
    m.paving(-128.5, 0, 22, 61, 20, 2.6)
    m.box(-161, 0, 21, 4, 26, 42, m.gold)
    for side in (-1, 1):
        m.box(-128.5, side * 11, 21, 61, 2, 42, m.gold)
        for i in range(15):
            x = -100 - 4 * i
            m.box(x, side * 10, 22, 3.75, 0.16, 11, m.gold)
            m.box(x, side * 9.95, 22.4, 3.35, 0.24, 10.2, m.gold)
            m.box(x, side * 9.84, 22.55, 3.14, 0.17, 9.92, m.gold)
        for h in (0.1, 0.34, 11, 11.25):
            m.box(-128.5, side * 9.9, 22 + h, 61, 0.53, 0.13, m.gold, 0.018)
    for i in range(5):
        y = (i - 2) * 4
        m.box(-159, y, 22, 0.2, 3.88, 12, m.gold)
        m.box(-158.89, y, 22.44, 0.2, 3.3, 11.2, m.gold)
        m.box(-158.78, y, 22.63, 0.2, 2.98, 10.8, m.gold)
    # Two curtains one amah apart. Fabric hues and trim are illustrative.
    purple = material("Purple", (0.105, 0.015, 0.084))
    for plane in (-138, -139):
        for base, top, colour in [
            (0, 0.21, m.red),
            (0.21, 0.31, m.gold),
            (0.31, 0.77, m.blue),
            (0.77, 0.91, m.gold),
            (0.91, 1.12, m.red),
            (1.12, 9, purple),
            (9, 11, m.blue),
            (11, 40, purple),
        ]:

            def fold(i):
                return plane + 0.13 * sin(i * pi / 6)

            m.mesh(
                [(fold(i), i / 18 - 10, 22 + h) for i in range(361) for h in (base, top)],
                [(i, i + 2, i + 3, i + 1) for i in range(0, 720, 2)],
                colour,
                0,
            )
    # The exposed surface is three fingerbreadths high. No ark in this period.
    rock = material("Rock", (0.22, 0.145, 0.095), relief=0.33)
    edges = [
        (-1.7, -1.4),
        (-0.33, -2),
        (1.29, -1.68),
        (1.48, -0.37),
        (1.2, 1.1),
        (0.55, 1.94),
        (-1.1, 1.86),
        (-1.54, 0.49),
    ]
    m.mesh(
        [(-154 + x * k, y * k, z) for z, k in [(21.99, 1), (22.125, 0.87)] for x, y in edges],
        [(i, (i + 1) % 8, (i + 1) % 8 + 8, i + 8) for i in range(8)] + [tuple(range(8, 16))],
        rock,
        0.022,
    )
    # Incense altar, east of the other vessels.
    m.box(-123, 0, 22, 1, 1, 1.86, m.gold)
    for z in (0.02, 0.16, 1.64, 1.76):
        m.box(-123, 0, 22 + z, 1.11, 1.11, 0.067, m.gold, 0.015)
    for s in (-1, 1):
        for t in (-1, 1):
            m.box(-123 + s * 0.43, t * 0.43, 23.86, 0.14, 0.14, 0.14, m.gold, 0.01)
    menorah(m, -126, -6, 22)
    table(m, -126, 6, 22)


def menorah(m, x, y, z):
    # Rambam's transverse orientation and straight branches.
    m.lathe(
        x,
        y,
        z,
        [(0, 0.42), (0.12, 0.38), (0.16, 0.29), (0.3, 0.24), (0.4, 0.13), (0.5, 0.055), (2.91, 0.055)],
        m.gold,
    )
    for rank in (1, 2, 3):
        base = z + (14 - 2 * rank) / 6
        m.lathe(x, y, base, [(0, 0.055), (0.087, 0.107), (0.16, 0.055)], m.gold)
        for sign in (1, -1):
            m.rod((x, y, base + 0.08), (x, y + sign * rank * 0.38, z + 2.83), 0.043, m.gold)
    for i in range(-3, 4):
        v = y + i * 0.38
        m.lathe(
            x, v, z + 2.77, [(0, 0.056), (0.06, 0.09), (0.11, 0.065), (0.14, 0.14), (0.23, 0.154)], m.gold
        )
    for j in range(3):
        m.box(x + 1.5 - j * 0.35, y, z, 0.35, 1.44, 0.22 * (j + 1), m.ivory, 0.014)


def table(m, x, y, z):
    bread = material("Bread", (0.8, 0.48, 0.16))
    for s in (-1, 1):
        for t in (-1, 1):
            m.box(x + s * 0.89, y + t * 0.42, z, 0.13, 0.13, 1.42, m.gold, 0.015)
            m.box(x + s * 0.49, y + t * 0.52, z + 1.49, 0.06, 0.06, 1.08, m.gold, 0.008)
        for i in range(6):
            m.box(x + s * 0.49, y, z + 1.5 + i * 0.18, 0.89, 0.98, 0.11, bread, 0.026)
    m.box(x, y, z + 1.35, 2, 1, 0.15, m.gold, 0.018)
