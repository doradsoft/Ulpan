"""Selected landmarks of Middot 2–5 and Beit HaBechirah 4–6. East is +x, north is +y."""

from math import cos, pi, sin


def platform(m):
    # Five hundred square, most open space to the south. Only the eastern approach is detailed.
    m.box(25, -77, -47, 500, 500, 46.62)
    m.paving(25, -77, 0, 500, 500, 9)
    for s in (-1, 1):
        m.wall(25, -77 + s * 247, -1, 500, 6, 22, True, 11)
        m.wall(25 + 247 * s, -77, -1, 500, 6, 18 if s == 1 else 22, block=11)
        for x in (25 + s * 229, 25 + s * 213):
            for y in range(-308, 161, 12):
                m.column(x, y, 0, 20, 1.38)
            m.box(x, -77, 20, 3.4, 470, 1.3, m.ivory)
        m.box(25 + s * 224, -77, 21.3, 41, 470, 2, m.stone[2])
        for x in range(-178, 229, 12):
            m.column(x, -77 + s * 227, 0, 20, 1.38)
        m.box(25, -77 + s * 234, 20, 423, 22, 2, m.ivory)
    # Ten handbreadths. A break at the stairs preserves the sightline.
    for s in (-1, 1):
        for y in range(9, 81, 3):
            m.box(155, s * y, 0, 0.36, 0.36, 1.67, m.ivory)
            for h in (0.2, 1.45):
                m.box(155, s * (y + 1.5), h, 0.24, 3, 0.18, m.ivory)
                m.rod((155, s * y, h), (155, s * (y + 3), 1.65 - h), 0.08, m.ivory)
        for x in range(-202, 155, 3):
            m.box(x, s * 81, 0, 0.36, 0.36, 1.67, m.ivory)
            m.box(x + 1.5, s * 81, 1.45, 3, 0.26, 0.18, m.ivory)
    for i in range(12):
        m.box(150.75 - 0.5 * i, 0, 0, 0.5, 22, (i + 1) / 2, m.ivory)
    m.portal(142.5, 6, 143)


def women(m):
    # Four open corner chambers, with a gallery facing the central court.
    m.paving(72.5, 0, 6, 135, 135)
    for s in (-1, 1):
        m.wall(72.5, s * 69.5, 0, 135, 4, 24, True)
        for x in (25, 120):
            m.wall(x, s * 28, 6, 40, 1, 10, True)
            m.wall(x + (19.5 if x == 25 else -19.5), s * 48, 6, 40, 1, 10)
        for x in range(10, 140, 8):
            m.column(x, 24 * s, 6, 9, 0.69)
        m.box(72.5, 25 * s, 15, 135, 6, 1.1, m.ivory)
        for x in range(6, 141, 2):
            m.lathe(x, 22.3 * s, 16.1, [(0, 0.32), (0.5, 0.16), (1.5, 0.32), (2, 0.19)], m.ivory, 10)
        m.box(72.5, 22.3 * s, 18.1, 135, 0.83, 0.35, m.ivory)
        m.box(5.1, s * 18, 6, 0.4, 4, 6, m.cedar)
        m.box(5.1, s * 18, 12, 0.8, 5, 0.8, m.ivory)
    m.portal(2.5, 13.5, 143, 6, True)
    for j in range(15):
        r = 15 - 0.5 * j
        m.lathe(5, 0, 6 + j / 2, [(0, r), (0.45, r), (0.5, r - 0.045)], m.ivory, 100, pi)


def azara(m):
    m.paving(-5.5, 0, 13.5, 11, 135)
    for i in range(4):
        m.box(-11.25 - i * 0.5, 0, 13.5, 0.5, 135, 1 + i * 0.5, m.ivory)
    m.paving(-100, 0, 16, 174, 135, 3)
    for s in (-1, 1):
        m.wall(-93.5, s * 69.5, 0, 187, 4, 42, True, 7)
        for x in (-100, -66, -25):
            m.box(x, s * 67.25, 16, 10, 0.6, 20, m.gold)
    m.wall(-189, 0, 0, 143, 4, 42, block=7)
    # The altar has a projecting base only on the north and west and short returns.
    x, y, z = -38, -3.5, 16
    m.box(x, y + 15.5, z, 32, 1, 1, m.ivory)
    m.box(x - 15.5, y, z, 1, 32, 1, m.ivory)
    m.box(x, y, z, 30, 30, 6, m.ivory)
    m.box(x, y, z + 5, 30.1, 30.1, 0.07, m.red, 0.01)
    m.box(x, y, z + 6, 28, 28, 3, m.ivory)
    for i in (-1, 1):
        for j in (-1, 1):
            m.box(x + 13.5 * i, y + 13.5 * j, z + 9, 1, 1, 1, m.ivory)
    m.mesh(
        [(x + i, y + j, z + k) for i in (-8, 8) for j, k in ((-46, 0), (-14, 0), (-14, 9))],
        [(2, 1, 0), (3, 4, 5), (0, 1, 4, 3), (1, 2, 5, 4), (2, 0, 3, 5)],
        m.ivory,
    )
    for i in range(8):
        m.column(-21 - i * 4, 54, 16, 4, 0.58)
        m.box(-21 - i * 4, 54, 20, 2, 2, 0.48, m.cedar)
        m.box(-21 - i * 4, 49, 16, 3, 2, 2, m.ivory)
    # Twelve steps with landings. The laver is south of the approach.
    edge = -55
    for i, depth in enumerate([1, 1, 3, 1, 1, 3, 1, 1, 3, 1, 1, 4]):
        m.box(edge - depth / 2, 0, 16, depth, 29, (i + 1) / 2, m.ivory)
        edge -= depth
    m.lathe(
        -60,
        -18,
        16,
        [
            (0, 2.1),
            (0.28, 2.1),
            (0.44, 1.75),
            (0.6, 1.86),
            (1.4, 1.32),
            (1.6, 1.64),
            (2.1, 2.25),
            (2.55, 2.47),
            (3.9, 2.55),
            (4, 2.72),
            (4.17, 2.72),
            (4.17, 2.46),
            (3.5, 2.33),
        ],
        m.brass,
        64,
    )
    for i in range(12):
        a = i * pi / 6
        p = (-60 + 3 * cos(a), -18 + 3 * sin(a), 2.9 + 16)
        m.rod((-60 + 2.24 * cos(a), -18 + 2.24 * sin(a), 19.32), p, 0.135, m.brass)
        m.lathe(p[0], p[1], p[2] - 0.31, [(0, 0.22), (0.2, 0.22), (0.46, 0.15)], m.brass)


def facade(m):
    m.section = "shell"
    m.box(-126, 0, 16, 100, 70, 6, m.ivory)
    m.box(-84.5, 0, 16, 17, 100, 6, m.ivory)
    for s in (-1, 1):
        m.wall(-78.5, s * 30, 22, 40, 5, 91, block=8)
        for y in (14, 26, 38, 46):
            m.column(-74.2, y * s, 22, 53, 1.74)
            m.box(-75, y * s, 16, 6.3, 5.6, 6, m.ivory)
        for i in range(13):
            m.box(-75.8, 30 * s, 22 + 4 * i, 1, 40, 0.86, m.ivory)
        m.box(-78.5, s * 10.7, 22, 5.4, 1.35, 40, m.gold)
        m.box(-78.5, s * 11.9, 22, 5.3, 0.6, 40, m.gold)
        m.wall(-127, s * 24, 22, 98, 22, 92, True, 13)
        m.box(-89, s * 39, 22, 17, 20, 90, m.ivory)
        m.wall(-95, s * 9, 22, 8, 6, 41)
        m.box(-91.8, s * 5.4, 22, 0.6, 0.86, 20, m.gold)
    m.wall(-78.5, 0, 62, 20, 5, 51, block=7)
    for i in range(5):
        m.box(-75.5, 0, 62 + i * 2.35, 1.5, 22 + i * 2, 1.32, m.cedar)
    for h, w, d, mat in [
        (75, 101, 8, m.ivory),
        (76, 101, 8, m.gold),
        (77, 102, 9, m.ivory),
        (107, 102, 9, m.ivory),
        (110, 103, 10, m.gold),
        (111, 104, 11, m.ivory),
    ]:
        m.box(-78, 0, h, d, w, 1, mat)
    for y in range(-49, 50, 2):
        m.lathe(-78, y, 113, [(0, 0.52), (2.8, 0.06)], m.gold, 8)
        m.box(-74.9, y, 108, 1.8, 1, 2, m.ivory)
    for i in range(-4, 5):
        m.box(-75.3, i * 10, 78, 1, 8, 26, m.ivory)
        m.box(-74.72, i * 10, 79, 0.27, 7.5, 24, m.gold)
        for j in range(9):
            m.box(-74.45, i * 10 - 3.4 + j * 0.85, 79, 0.3, 0.11, 24, m.gold)
    m.box(-128, 0, 63, 94, 32, 51, m.ivory)
    m.box(-95, 0, 42, 6, 10, 21, m.ivory)
    m.box(-92, 0, 42, 0.55, 12, 0.9, m.gold)
