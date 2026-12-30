# /// script
# requires-python = ">=3.11"
# dependencies = ["pyproj", "shapely>=2.1"]
# ///
"""Draw the continents and their countries for the map puzzle. See guides/world-art.md.

uv run tools/world_regions.py <folder>

The folder keeps the download of the Natural Earth countries.
"""
import json
import sys
import urllib.request
from pathlib import Path

import shapely
from pyproj import Transformer
from shapely import Point, unary_union
from shapely.geometry import shape

ROOT = Path(__file__).resolve().parents[1]
SOURCE = "https://raw.githubusercontent.com/nvkelso/natural-earth-vector/ca96624a56bd078437bca8184e78163e5039ad19/geojson/"
# The countries as Israel draws them. The Golan is in Israel, and the Crimea is in Ukraine.
FILE = "ne_10m_admin_0_countries_isr.geojson"
WIDTH, HEIGHT, EDGE = 360, 490, 6
WORLD_QUESTION = "הרכיבו את מפת היבשות"
COUNTRIES_QUESTION = "באיזו יבשת נמצאת כל מדינה?"
# Loose pieces of the continent puzzles. The rest of a continent is land without a name.
# North America and Oceania have too few large countries for a puzzle of their own.
# A country on two continents, such as רוסיה or טורקיה, is on no card.
BOARDS = {
    "אסיה": dict(at=(85, 22), window=(28, -11, 146, 54), pieces=dict(
        CHN="סין", IND="הודו", MNG="מונגוליה", SAU="ערב הסעודית", IRN="איראן", PAK="פקיסטן", AFG="אפגניסטן", MMR="מיאנמר",
        THA="תאילנד", IRQ="עיראק", YEM="תימן", JPN="יפן", VNM="וייטנאם", OMN="עומאן", IDN="אינדונזיה", PHL="הפיליפינים", KAZ="קזחסטן")),
    "אירופה": dict(at=(13, 52), window=(-22, 35, 40, 70), pieces=dict(
        NOR="נורווגיה", SWE="שוודיה", FIN="פינלנד", FRA="צרפת", ESP="ספרד", DEU="גרמניה", POL="פולין", ITA="איטליה", GBR="בריטניה",
        UKR="אוקראינה", ROU="רומניה", ISL="איסלנד", GRC="יוון", PRT="פורטוגל", IRL="אירלנד", HUN="הונגריה", BGR="בולגריה", AUT="אוסטריה")),
    "אפריקה": dict(at=(18, 2), window=(-19, -36, 52, 38), pieces=dict(
        DZA="אלג׳יריה", EGY="מצרים", LBY="לוב", SDN="סודן", ETH="אתיופיה", KEN="קניה", NGA="ניגריה", ZAF="דרום אפריקה", MAR="מרוקו",
        MDG="מדגסקר", AGO="אנגולה", TZA="טנזניה", MLI="מאלי", NER="ניז׳ר", TCD="צ׳אד", NAM="נמיביה", MOZ="מוזמביק")),
    "אמריקה הדרומית": dict(at=(-60, -20), window=(-82, -56, -34, 13), pieces=dict(
        BRA="ברזיל", ARG="ארגנטינה", PER="פרו", CHL="צ׳ילה", COL="קולומביה", BOL="בוליביה", VEN="ונצואלה", PRY="פרגוואי",
        ECU="אקוודור", URY="אורוגוואי", GUY="גיאנה", SUR="סורינאם")),
}
# Cards that go on their continent. Those too small for a puzzle are here as well.
CARDS = {
    "אסיה": "ISR JOR CHN IND JPN THA NPL KOR IRN IRQ SAU MNG VNM PHL",
    "אירופה": "FRA ITA DEU ESP PRT POL GRC AUT NOR SWE GBR UKR ROU HUN",
    "אפריקה": "EGY MAR KEN ETH GHA SEN NGA TUN ZAF MDG TZA SDN",
    "אמריקה הצפונית": "CAN USA MEX CUB JAM GTM HND",
    "אמריקה הדרומית": "BRA ARG PER CHL COL URY BOL VEN PRY ECU",
    "אוקיאניה": "AUS NZL PNG FJI SLB",
}
MORE_NAMES = dict(ISR="ישראל", JOR="ירדן", NPL="נפאל", KOR="קוריאה הדרומית", GHA="גאנה", SEN="סנגל", TUN="תוניסיה", JAM="ג׳מייקה", CAN="קנדה", USA="ארצות הברית", MEX="מקסיקו", CUB="קובה",
                  GTM="גואטמלה", HND="הונדורס",
                  AUS="אוסטרליה", NZL="ניו זילנד", PNG="פפואה גינאה החדשה", FJI="פיג׳י", SLB="איי שלמה")
NAMES = {code: name for board in BOARDS.values() for code, name in board["pieces"].items()} | MORE_NAMES
CONTINENT = {"Asia": "אסיה", "Europe": "אירופה", "Africa": "אפריקה", "North America": "אמריקה הצפונית",
             "South America": "אמריקה הדרומית", "Oceania": "אוקיאניה"}
# The Urals divide Russia, from north to south, down to Kazakhstan.
URALS = shapely.Polygon([(26, 85), (68, 85), (66, 68), (60, 64), (59, 58), (60, 54), (61, 50), (50, 40), (26, 40)])


def polygons(geometry):
    return [g for g in getattr(geometry, "geoms", [geometry]) if g.geom_type == "Polygon"]


class World:
    def __init__(self, folder):
        file = folder / FILE
        if not file.exists():
            file.write_bytes(urllib.request.urlopen(SOURCE + FILE).read())
        self.land, self.continent = {}, {}
        for row in json.loads(file.read_text(encoding="utf-8"))["features"]:
            code, place = row["properties"]["ADM0_A3"], row["properties"]["CONTINENT"]
            area = shapely.make_valid(shape(row["geometry"]))
            code = {"PSX": "ISR", "CYN": "CYP"}.get(code, code)
            self.land[code] = unary_union([self.land[code], area.buffer(.01)]).buffer(-.01) if code in self.land else area
            self.continent.setdefault(code, CONTINENT.get(place))
        # The file leaves out disputed land on the border of Sudan. Without it a lake would seem to be there.
        around = unary_union([area.buffer(.005) for code, area in self.land.items() if self.continent[code] == "אפריקה"])
        gap = next(g for g in map(shapely.Polygon, (r for g in polygons(around) for r in g.interiors)) if g.contains(Point(28.4, 9.8)))
        self.land["-"], self.continent["-"] = gap.buffer(.01), "אפריקה"

    def parts(self):
        """Every piece of land with its continent. Overseas lands belong where they are and not where their state is."""
        for code, area in self.land.items():
            for g in polygons(area):
                x, y = g.centroid.coords[0]
                place = self.continent[code]
                if code == "RUS":
                    for half, name in ((g.intersection(URALS), "אירופה"), (g.difference(URALS), "אסיה")):
                        for h in polygons(half):
                            yield code, name, h
                    continue
                if code in ("FRA", "NLD", "GBR", "ESP", "PRT", "NOR", "USA", "CHL") and place:
                    if x < -30 and y > 8 and code in ("FRA", "NLD"):
                        place = "אמריקה הצפונית"
                    elif x < -30 and code == "FRA":
                        place = "אמריקה הדרומית"
                    elif code == "FRA" and x > 20 or code == "USA" and (x < -150 and y < 30 or x > 0) or code == "CHL" and x < -90:
                        place = None
                    elif code in ("ESP", "PRT") and y < 34:
                        place = "אפריקה"
                if place:
                    yield code, place, g

    def main(self, code):
        """A country without its far lands."""
        found = polygons(self.land[code])
        largest = max(found, key=lambda g: g.area)
        far = 3 if code in ("FRA", "ESP", "PRT", "NLD", "NOR", "ECU") else 60
        if code == "USA":
            found = [g for g in found if g.centroid.y > 24 or g.centroid.x > -130]
        if code == "CHL":
            found = [g for g in found if g.centroid.x > -78]
        return unary_union([g for g in found if g.distance(largest) < far])


def past(geometry):
    """The map ends in the Bering Strait. The land after it is drawn at the other end."""
    west = shapely.intersection(geometry, shapely.box(-180, -90, -169, 90))
    rest = shapely.intersection(geometry, shapely.box(-169, -90, 180, 90))
    return unary_union([shapely.transform(west, lambda p: p + [360, 0]).buffer(.01), rest])


def flat(projection):
    change = Transformer.from_crs(4326, projection, always_xy=True)
    return lambda g: shapely.transform(g, lambda p: list(zip(*change.transform(p[:, 0], p[:, 1]))))


class Frame:
    """Places a window of a projection on the board. A wide window gives a low board."""
    def __init__(self, bounds):
        left, bottom, right, top = bounds
        self.scale = min((WIDTH - 2 * EDGE) / (right - left), (HEIGHT - 2 * EDGE) / (top - bottom))
        self.width, self.height = WIDTH, round((top - bottom) * self.scale) + 2 * EDGE
        self.x = (WIDTH - (right - left) * self.scale) / 2 - left * self.scale
        self.y = EDGE + top * self.scale
        self.box = shapely.box(-4, -4, self.width + 4, self.height + 4)

    def __call__(self, geometry):
        moved = shapely.transform(geometry, lambda p: p * [self.scale, -self.scale] + [self.x, self.y])
        return shapely.make_valid(moved)


def rings(geometry, tolerance=.35, least=1.2):
    """The outlines of the parts that can be seen, with the largest first. A country within another one is a hole."""
    found = sorted((g for g in polygons(geometry.simplify(tolerance)) if g.area >= least), key=lambda g: -g.area)
    lines = [g.exterior for g in found] + [r for g in found for r in g.interiors if shapely.Polygon(r).area >= 4 * least]
    return [[round(v, 1) for x, y in line.coords[:-1] for v in (x, y)] for line in lines]


def name_at(geometry, name, limit=11):
    """The middle of a name, inside of the largest part as far as it goes."""
    area = max(polygons(geometry), key=lambda g: g.area)
    left, top, right, bottom = area.bounds
    # Every word has a line of its own.
    longest, lines = max(map(len, name.split())), len(name.split())
    size = min(limit, max(6.5, (right - left) * 1.5 / longest))
    wide, high = longest * size * .27, size * .5 * lines
    best = (-1, -1, 0, 0)
    for i in range(1, 30):
        for j in range(1, 30):
            x, y = left + (right - left) * i / 30, top + (bottom - top) * j / 30
            if area.contains(Point(x, y)):
                text = shapely.box(x - wide, y - high, x + wide, y + high)
                best = max(best, (round(text.intersection(area).area / text.area, 2), area.boundary.distance(Point(x, y)), x, y))
    return [round(best[2], 1), round(best[3], 1)]


def pin_at(country, continent):
    """A place for a pin inside a country. Where there is room, the pin and its name leave the name of the continent clear."""
    words = continent["name"].split()
    longest = max(map(len, words))
    outline = shapely.Polygon(list(zip(continent["outline"][::2], continent["outline"][1::2]))).bounds
    size = min(11, max(7.5, (outline[2] - outline[0]) * 1.5 / longest))
    x, y = continent["label"]
    taken = shapely.box(x - longest * size * .27, y - size * .5 * len(words), x + longest * size * .27, y + size * .5 * len(words))
    first = country.representative_point()
    left, top, right, bottom = country.bounds
    spots = [first] + [Point(left + (right - left) * i / 24, top + (bottom - top) * j / 24) for i in range(1, 24) for j in range(1, 24)]
    spots = [(p, country.boundary.distance(p)) for p in spots if country.contains(p)]
    deep = max(d for _, d in spots)

    def covered(p):
        return round(shapely.box(p.x - 9, p.y - 5, p.x + 9, p.y + 10).intersection(taken).area)
    # Of the clear places, take the one deepest inside the country.
    return min((s for s in spots if s[1] >= min(1.5, deep * .4)), key=lambda s: (covered(s[0]), -s[1]))[0]


def piece(name, geometry, stations=(), limit=11):
    outlines = rings(geometry)
    row = dict(name=name, label=name_at(geometry, name, limit), outline=outlines[0], stations=list(stations))
    if outlines[1:]:
        row["islands"] = outlines[1:]
    return row


def portrait(world, code):
    """The shape of a country for its card, in a square of 100."""
    x, y = world.main(code).centroid.coords[0]
    area = flat(f"+proj=laea +lat_0={y} +lon_0={x}")(world.main(code))
    left, bottom, right, top = area.bounds
    scale = 96 / max(right - left, top - bottom)
    moved = shapely.transform(area, lambda p: (p - [(left + right) / 2, (bottom + top) / 2]) * [scale, -scale] + 50)
    return rings(moved, .8, 1.5)


def world_board(world):
    project = flat("+proj=eqearth +lon_0=11")
    lands = {}
    for _, place, g in world.parts():
        lands.setdefault(place, []).append(g)
    lands = {place: project(unary_union([past(g).buffer(.02) for g in parts]).intersection(shapely.box(-168.9, -90, 190.9, 90)))
             for place, parts in lands.items()}
    # Polynesia and Hawaii are too small to be seen, and would leave a wide empty ocean.
    left = min(g.bounds[0] for land in lands.values() for g in polygons(land) if g.area > 1e11)
    frame = Frame((left, project(Point(0, -56)).y, project(Point(186, -18)).x, project(Point(0, 81)).y))
    pieces = []
    for place, area in lands.items():
        row = piece(place, frame(area))
        towns = row["stations"]
        for code in CARDS[place].split():
            largest = max(polygons(past(world.main(code))), key=lambda g: g.area)
            spot = pin_at(frame(project(largest)), row)
            towns.append(dict(name=NAMES[code], at=[round(spot.x, 1), round(spot.y, 1)], shape=portrait(world, code)))
        # A small island is seen when its country has a card.
        for code, town in zip(CARDS[place].split(), towns):
            if not sum(shapely.Polygon(list(zip(r[::2], r[1::2]))).contains(Point(town["at"])) for r in [row["outline"], *row.get("islands", [])]) % 2:
                islands = max(polygons(past(world.main(code))), key=lambda g: g.area)
                shown = frame(project(islands)).buffer(.3)
                row.setdefault("islands", []).extend(rings(shown, .1, .1))
        pieces.append(row)
    pieces.sort(key=lambda p: -shapely.Polygon(list(zip(p["outline"][::2], p["outline"][1::2]))).area)
    return dict(puzzle=WORLD_QUESTION, stations=COUNTRIES_QUESTION, size=[frame.width, frame.height], pieces=pieces)


def continent_board(world, place, at, window, pieces):
    project = flat(f"+proj=laea +lon_0={at[0]} +lat_0={at[1]}")
    edge = shapely.segmentize(shapely.box(*window), 1)
    frame = Frame(project(edge).bounds)
    view = shapely.segmentize(shapely.box(max(-180, window[0] - 50), max(-80, window[1] - 40), min(180, window[2] + 50), min(84, window[3] + 40)), 1)
    def drawn(g):
        return shapely.intersection(frame(project(shapely.intersection(shapely.make_valid(g), view))), frame.box)
    rest = drawn(unary_union([g.buffer(.02) for code, _, g in world.parts() if code not in pieces]))
    rows = [piece(name, drawn(world.main(code)), limit=16) for code, name in pieces.items()]
    rows.sort(key=lambda p: -shapely.Polygon(list(zip(p["outline"][::2], p["outline"][1::2]))).area)
    if place == "אסיה":
        # ארץ ישראל is too small for a loose piece, so it is on the map from the start, with its name on the sea.
        israel = piece(NAMES["ISR"], drawn(world.main("ISR")))
        west = min(israel["outline"][::2])
        rows.append(israel | dict(label=[round(west - 10, 1), israel["label"][1]], fixed=True))
    return dict(puzzle=f"הרכיבו את מפת {place}", stations="", size=[frame.width, frame.height], land=rings(rest), pieces=rows)


def main(folder):
    folder.mkdir(parents=True, exist_ok=True)
    world = World(folder)
    board = dict(country=world_board(world), districts=[continent_board(world, place, **row) for place, row in BOARDS.items()])
    lines = json.dumps(dict(CONTINENTS=board), ensure_ascii=False, separators=(",", ":")).replace('{"name":', '\n{"name":')
    (ROOT / "android/app/src/main/assets/world_regions.json").write_text(lines + "\n", encoding="utf-8")


if __name__ == "__main__":
    main(Path(sys.argv[1]))
