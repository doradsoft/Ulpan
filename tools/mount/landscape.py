"""Illustrative surroundings. The town and Jerusalem are independent scenes."""

from math import cos, exp, pi, sin

from architecture import material


def build(m):
    rng = m.random
    m.section = "landscape"
    earth = material("Earth", (0.48, 0.33, 0.15))
    olive = material("Olive", (0.15, 0.19, 0.043))
    sage = material("Hillside", (0.27, 0.31, 0.12))
    clay = material("Earthenware", (0.55, 0.21, 0.089))
    m.box(0, 0, -51, 6200, 5800, 9, earth)
    # Layered ridges outside the city.
    for origin in (0, 1900):
        for i in range(3):
            verts = []
            for j in range(300):
                x = 8 * j - 1200
                height = (
                    48 + 19 * i + 24 * sin(0.012 * x + 2 * i) + 9 * sin(0.027 * x - i) + 5 * sin(0.085 * x)
                )
                for k in range(30):
                    t = (k - 15) / 15
                    z = -48 + height * exp(-3 * t * t) + rng.random() * 2
                    verts.append((origin + x, 600 + i * 175 + t * 270, z))
            faces = [(j, j + 30, j + 31, j + 1) for j in range(len(verts) - 30) if j % 30 != 29]
            m.mesh(verts, faces, [sage, earth, olive][i], 0)

    def house(x, y, w, d, z):
        h = rng.uniform(8, 16)
        m.box(x, y, z, w, d, h)
        m.box(x, y, z + h, w + 0.65, d + 0.65, 0.52, m.stone[4])
        for s in (-1, 1):
            m.box(x + s * (w - 0.45) / 2, y, z + h + 0.52, 0.45, d, 0.92)
            m.box(x, y + s * (d - 0.45) / 2, z + h + 0.52, w, 0.45, 0.92)
            m.box(x + s * w * 0.31, y - d / 2, z + h - 3.6, 1.1, 0.2, 1.92, m.dark)
            m.box(x + s * w * 0.31, y - d / 2, z + h - 3.93, 1.68, 0.68, 0.33)
        m.box(x, y - d / 2, z, 2.8, 0.26, 5, m.cedar)
        if h > 12:
            m.box(x - 1, y + 1, z + h + 0.52, w * 0.47, d * 0.5, 3.8)
            m.box(x - 1, y + 1, z + h + 4.32, w * 0.47 + 0.5, d * 0.5 + 0.5, 0.54)
        else:
            for j in range(3):
                m.lathe(
                    x + j * 1.6 - 2,
                    y + 2,
                    z + h + 0.52,
                    [(0, 0.27), (1, 0.6), (1.4, 0.34), (1.55, 0.4)],
                    clay,
                    12,
                )
            m.box(x, y - d / 2 - 2, z + 5.24, 6, 4, 0.22, rng.choice((m.blue, m.red, clay)))

    def town_wall(x, y, w, d):
        if x > 0:
            m.wall(x, y + d / 2, -42, w, 5, 21, True)
        for s in (-1, 1):
            m.wall(x + s * w / 2, y, -42, d, 5, 21)
            m.wall(x + s * (w + 10) / 4, y - d / 2, -42, (w - 10) / 2, 5, 21, True)
        m.wall(x, y - d / 2, -28, 10, 5, 7, True)
        for dx in (-w / 2, -15, 15, w / 2):
            m.wall(x + dx, y - d / 2, -42, 14, 16, 28)
            m.box(x + dx, y - d / 2, -14, 17, 15, 1)
            for k in range(-6, 7, 4):
                m.box(x + dx + k, y - d / 2 - 6, -13, 2.4, 2, 2)
        for i in range(int(w / 5)):
            m.box(x - w / 2 + 2 + i * 5, y - d / 2, -21, 2.5, 3, 2)

    for x in range(-1250, -500, 70):
        m.lathe(x, rng.randrange(-150, 100), -44, [(0, 220), (50, 110), (62, 35)], sage, 40)
    # City roofs to the south of the Mount. No orchards inside Jerusalem.
    m.section = "city"
    town_wall(-22, -482, 400, 300)
    for x in range(-198, 170, 23):
        if abs(x + 22) > 14:
            for y in range(-605, -350, 24):
                house(
                    x + rng.uniform(-1.5, 1.5),
                    y + rng.uniform(-1.5, 1.5),
                    rng.uniform(12, 19),
                    rng.uniform(11, 19),
                    -42,
                )
    for x in (-170, 120):
        m.box(x, -328, -42, 11, 3, 20, m.dark)
        m.box(x, -330, -42, 10, 1, 19, m.cedar)
        for s in (-1, 1):
            m.wall(x + 7 * s, -329, -42, 3, 5, 21)
        m.box(x, -329, -22, 19, 6, 2, m.ivory)
    m.section = "town"
    town_wall(1900, 0, 160, 120)
    for x in range(1830, 1971, 20):
        for y in range(-39, 48, 22):
            house(x + rng.uniform(-0.9, 0.9), y, rng.uniform(10, 16), rng.uniform(12, 17), -42)
    for i in range(118):
        x, y = (
            [(1870, -108), (1932, -99), (1935, -93)][i]
            if i < 3
            else (1900 + rng.uniform(-190, 190), rng.uniform(-160, 140))
        )
        if (abs(x - 1900) < 88 and abs(y) < 70) or abs(x - 1900) < 24:
            continue
        h = rng.uniform(6, 13)
        m.rod((x, y, -42), (x, y, -42 + h * 0.5), 0.4, m.cedar)
        for j in range(38):
            a = rng.random() * pi * 2
            t = rng.uniform(0.5, 3)
            m.lathe(
                x + t * cos(a),
                y + t * sin(a),
                -42 + h * 0.32 + rng.random() * 2.6,
                [(0, 0.4), (h * 0.14, 1.46), (h * 0.27, 0.88), (h * 0.33, 0.26)],
                rng.choice((olive, sage)),
                8,
            )
        for j in range(6):
            a = j * pi / 3
            m.lathe(
                x + 2 * cos(a),
                y + 2 * sin(a),
                -42 + h * 0.31 + rng.random(),
                [(0, 0.8), (h * 0.19, 1.6), (h * 0.38, 1.1), (h * 0.43, 0.5)],
                rng.choice((olive, sage)),
                9,
            )
