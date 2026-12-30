# /// script
# requires-python = ">=3.11"
# dependencies = ["pyarrow", "pyproj", "shapely>=2.1"]
# ///
"""Draw the regions of the emergency services for the map puzzles. See guides/services.md.

uv run tools/service_regions.py <folder>

The folder keeps the downloads: the Overture Maps outlines and places, which this script fetches,
and the Israel Police list of settlements by station from data.gov.il.
"""
import collections
import json
import os
import sys
import urllib.request
from pathlib import Path

import shapely
from pyproj import Transformer
from shapely import MultiPoint, Point, Polygon, STRtree, unary_union, wkb

ROOT = Path(__file__).resolve().parents[1]
RELEASE = "2026-12-16.0"
WIDTH, HEIGHT, EDGE = 360, 490, 8
GRID = Transformer.from_crs(4326, 2039, always_xy=True)  # The Israeli grid, in meters
# The stations that MDA lists under each region. Every other place joins the region of the nearest one.
MDA = {
    "ירדן": "טבריה,צפת,קריית שמונה,קצרין,חצור הגלילית,מטולה,בני יהודה,מרום גולן",
    "אשר": "עכו,נהריה,כרמיאל,מעלות תרשיחא,שלומי",
    "כרמל": "חיפה,נשר,קריית אתא,טירת כרמל,יקנעם עילית",
    "גלבוע": "עפולה,נצרת,בית שאן,מגדל העמק,נוף הגליל,כפר תבור,גן נר,ארגמן",
    "שרון": "נתניה,חדרה,זכרון יעקב,אור עקיבא,באקה אל-גרבייה,בת חפר,שקד,כפר יונה,קדימה,חריש",
    "דן": "תל אביב - יפו,רמת גן,בני ברק,גבעתיים",
    "ירקון": "פתח תקווה,הרצליה,כפר סבא,ראש העין,אריאל,קרני שומרון,קריית אונו,אור יהודה,רמת השרון,"
             "הוד השרון,אלעד,אלפי מנשה,בית אריה,יהוד מונוסון",
    "איילון": "ראשון לציון,חולון,בת ים,רחובות,לוד,רמלה,מודיעין-מכבים-רעות,יבנה,נס ציונה,גדרה,מודיעין עילית",
    "ירושלים": "ירושלים,בית שמש,מעלה אדומים,עפרה,אפרת,ביתר עילית,גבעת זאב,מבשרת ציון,קריית ארבע,מצפה שלם",
    "לכיש": "אשדוד,אשקלון,קריית גת,קריית מלאכי,שדרות,גן יבנה",
    "נגב": "באר שבע,אילת,דימונה,ערד,אופקים,נתיבות,רהט,מצפה רמון,ירוחם,יטבתה,ספיר",
}
# The stations on the cards. Their towns are known, and their names don't give away the region.
MDA_CARDS = {
    "ירדן": "טבריה,צפת,קריית שמונה,קצרין",
    "אשר": "עכו,נהריה,כרמיאל",
    "כרמל": "חיפה,נשר,יקנעם עילית",
    "גלבוע": "עפולה,נצרת,בית שאן,מגדל העמק",
    "שרון": "נתניה,חדרה,זכרון יעקב",
    "דן": "תל אביב,רמת גן,בני ברק",
    "ירקון": "פתח תקווה,הרצליה,כפר סבא,ראש העין,אריאל",
    "איילון": "ראשון לציון,חולון,בת ים,רחובות,לוד",
    "ירושלים": "בית שמש,מעלה אדומים,עפרה,אפרת",
    "לכיש": "אשדוד,אשקלון,קריית גת,שדרות",
    "נגב": "באר שבע,אילת,דימונה,ערד,מצפה רמון",
}

POLICE_LIST = "https://data.gov.il/api/3/action/datastore_search?resource_id=ea5c58c9-5031-4c5e-aed7-f521872f2852&limit=5000"
POLICE_NAMES = {'ש"י': "ש״י"}
# The police list splits these cities among stations. The points are the stations' own neighborhoods.
POLICE_CITIES = {
    "תל אביב -יפו (תחנת יפו)": (34.754, 32.050),
    "תל אביב -יפו (תחנת תל אביב דרום)": (34.772, 32.056),
    'תל אביב -יפו (תחנת שר"ת)': (34.790, 32.052),
    "תל אביב -יפו (תחנת לב תל אביב)": (34.777, 32.078),
    "תל אביב -יפו (תחנת תל אביב צפון)": (34.795, 32.108),
    "רמת גן (תחנת בני ברק)": (34.824, 32.082),
    "רמת גן (תחנת מסובים)": (34.822, 32.055),
    "חיפה (תחנת זבולון)": (35.055, 32.835),
    "חיפה (תחנת חיפה)": (34.990, 32.805),
    "חיפה (תחנת נשר)": (35.030, 32.775),
    "ירושלים (תחנת לב הבירה)": (35.215, 31.785),
    "ירושלים (תחנת מוריה)": (35.205, 31.755),
    "ירושלים (תחנת שפט)": (35.235, 31.825),
    "ירושלים (תחנת עוז)": (35.240, 31.745),
}
# Only stations that carry the name of their town. The district of Jerusalem divides the city itself,
# and the list has no lines inside it, so its divisions are not a puzzle.
POLICE_CARDS = {
    "צפון": {"גליל": "שפרעם,כרמיאל,טמרה", "כנרת": "צפת,מעלות תרשיחא,טבריה,קריית שמונה",
              "עמקים": "עפולה,מגדל העמק,בית שאן,נצרת,נוף הגליל"},
    "חוף": {"אשר": "קריית אתא,נהריה,עכו", "מנשה": "זכרון יעקב,אום אל-פחם,חדרה", "כרמל": "נשר,טירת כרמל,חיפה"},
    "מרכז": {"שרון": "נתניה,כפר סבא,פתח תקווה", "שפלה": "לוד,יבנה,רמלה,ראשון לציון,רחובות",
              "אייל": "טירה,ראש העין,טייבה"},
    "תל אביב": {"דן": "בני ברק,גבעתיים", "איילון": "חולון,בת ים,יפו", "ירקון": "גלילות"},
    "ירושלים": {"": "בית שמש"},
    "ש״י": {"יהודה": "חברון", "שומרון": "אריאל,מודיעין עילית", "גלעד": "מעלה אדומים"},
    "דרום": {"לכיש": "קריית מלאכי,קריית גת,אשדוד,אשקלון", "נגב מערבי": "אופקים,שדרות,נתיבות,באר שבע,רהט",
              "רותם": "דימונה,ערד", "אילת": ""},
}
# The Fire and Rescue pages list the regional stations of every district, and the stations of each one.
# A plus sign marks a town that is not on a card, because it is less known or has the name of the region.
FIRE = {
    "צפון": {"גליל גולן": "חצור הגלילית,צפת,קצרין,מסעדה,+בני יהודה", "גליל מרכזי": "+כרמיאל,מעלות תרשיחא,שפרעם,טמרה,+בית ג׳ן,+עראבה",
              "טבריה": "+טבריה,+צמח,+כדורי,+צלמון", "עפולה": "+עפולה,בית שאן,יקנעם עילית",
              "נוף הגליל": "+נוף הגליל,מגדל העמק,+ציפורי,נצרת"},
    "חוף": {"זבולון": "עכו,נהריה,+ג׳וליס", "חיפה": "+חיפה,+עוספיה,טירת כרמל,קריית ביאליק,קריית אתא,+טבעון,נשר",
             "חדרה": "+חדרה,אום אל-פחם,זכרון יעקב,אור עקיבא,+באקה אל-גרבייה"},
    "מרכז": {"איילון": "לוד,מודיעין,שוהם", "השרון": "כפר סבא,+צור יגאל", "נתניה": "+נתניה,קדימה,+יד חנה",
              "פתח תקווה": "+פתח תקווה,ראש העין,אלעד", "ראשון לציון": "+ראשון לציון", "רחובות": "+רחובות,יבנה,גדרה"},
    "דן": {"תל אביב": "+תל אביב,יפו", "רמת גן": "+רמת גן", "גבעתיים": "+גבעתיים", "בני ברק": "+בני ברק,אור יהודה,+סביון",
            "חולון": "+חולון,בת ים", "הרצליה": "+הרצליה,רמת השרון"},
    "ירושלים": {"": "+ירושלים,בית שמש,+מבשרת ציון,+נחשון"},
    "יהודה ושומרון": {"בנימין": "מעלה אדומים,גבעת זאב,עפרה,+מתתיהו", "שומרון": "אריאל,קרני שומרון,אלקנה,+שקד,+ארגמן",
                       "יהודה": "ביתר עילית,קריית ארבע,+כפר עציון"},
    "דרום": {"אילת": "+אילת,+יטבתה", "אשקלון": "+אשקלון,קריית גת,שדרות", "אשדוד": "+אשדוד,קריית מלאכי,גן יבנה",
              "באר שבע": "+באר שבע,דימונה,ערד,אופקים,נתיבות,מצפה רמון,ירוחם,רהט,+מגן,+נווה זוהר,+ספיר,+חורה"},
}
# Known places without a point of their own on the map.
SPOTS = {"יפו": (34.754, 32.050), "גלילות": (34.806, 32.146), "צמח": (35.583, 32.704), "כדורי": (35.405, 32.700),
         "צלמון": (35.38, 32.86), "ארגמן": (35.52, 32.17)}
SPELLED = {"מודיעין": "מודיעין-מכבים-רעות", "תל אביב": "תל אביב - יפו", "עוספיה": "עוספייא",
           "צור יגאל": "כוכב יאיר - צור יגאל", "טבעון": "קריית טבעון"}


def spelling(name):
    name = name.replace("קריית", "קרית").replace("'", "׳").replace("-", " ").replace("–", " ")
    return " ".join(name.split())


def project(geometry):
    return shapely.transform(geometry, lambda p: list(zip(*GRID.transform(p[:, 0], p[:, 1]))))


def overture(folder, kind):
    import pyarrow.compute as pc
    import pyarrow.dataset as ds
    import pyarrow.parquet as pq
    from pyarrow import fs
    file = folder / f"{kind}.parquet"
    if not file.exists():
        s3 = fs.S3FileSystem(anonymous=True, region="us-west-2", proxy_options=os.environ.get("HTTPS_PROXY"),
                             tls_ca_file_path=os.environ.get("SSL_CERT_FILE"))
        source = ds.dataset(f"overturemaps-us-west-2/release/{RELEASE}/theme=divisions/type={kind}/", filesystem=s3)
        west, south, east, north = 33.9, 29.3, 36.0, 33.5
        box = ((pc.field("bbox", "xmin") < east) & (pc.field("bbox", "xmax") > west)
               & (pc.field("bbox", "ymin") < north) & (pc.field("bbox", "ymax") > south))
        pq.write_table(source.to_table(filter=box), file)
    return pq.read_table(file).to_pylist()


class Land:
    def __init__(self, folder):
        # A tenth of a kilometer is much finer than the drawing, and keeps every later step fast.
        def areas(keep):
            whole = unary_union([project(wkb.loads(row["geometry"])) for row in rows if keep(row)])
            return shapely.set_precision(whole.buffer(300).buffer(-300).simplify(100), 1)
        rows = [row for row in overture(folder, "division_area") if row["class"] == "land"]
        whole = areas(lambda row: row["country"] in ("IL", "XW", "XH", "XZ") and row["subtype"] == "country")
        largest = max(getattr(whole, "geoms", [whole]), key=lambda g: g.area)
        self.outline = Polygon(largest.exterior)
        # Judea and Samaria without Jerusalem, which one station serves as a whole.
        city = areas(lambda row: row["subtype"] == "locality" and row["names"]["primary"].startswith("ירושלים"))
        hills = areas(lambda row: row["country"] == "XW" and row["subtype"] == "country")
        self.hills = shapely.intersection(shapely.difference(hills, city, grid_size=1), self.outline, grid_size=1)
        self.places = collections.defaultdict(list)
        near = self.outline.buffer(3000)
        for row in overture(folder, "division"):
            if row["subtype"] != "locality" or row["country"] not in ("IL", "XW", "XH", "XZ"):
                continue
            point = project(wkb.loads(row["geometry"]))
            rank = (row.get("population") or 0) + (row["class"] in ("city", "town"))
            if near.contains(point):
                for name in {row["names"]["primary"], *dict(row["names"]["common"] or []).values()}:
                    self.places[spelling(name)].append((rank, point))

    def place(self, name):
        if name in SPOTS:
            return project(Point(SPOTS[name]))
        found = self.places.get(spelling(name)) or self.places.get(spelling(SPELLED.get(name, name)))
        return max(found, key=lambda row: row[0])[1] if found else None


def connected(regions):
    """Every region becomes one piece. A detached part joins the neighbor with the longest shared border."""
    for _ in range(6):
        loose = False
        for key in list(regions):
            parts = sorted((g for g in getattr(regions[key], "geoms", [regions[key]]) if g.geom_type == "Polygon"),
                           key=lambda g: -g.area)
            regions[key] = parts[0]
            for part in parts[1:]:
                edge = part.buffer(5)
                near = max((k for k in regions if k != key), key=lambda k: regions[k].intersection(edge).area)
                regions[near] = unary_union([regions[near], part.buffer(.01)])
                loose = True
        if not loose:
            break
    return regions


def around(places, land):
    """Split the land between places [(point, region)] so that every spot belongs with its nearest place."""
    points = [point for point, _ in places]
    tree, cells = STRtree(points), collections.defaultdict(list)
    for cell in shapely.voronoi_polygons(MultiPoint(points), extend_to=land).geoms:
        for i in tree.query(cell, predicate="contains"):
            cells[places[i][1]].append(cell)
    return connected({key: shapely.intersection(unary_union(parts), land, grid_size=1) for key, parts in cells.items()})


def drawing(puzzle, stations, regions, cards, land, country=True):
    """One board: the pieces in its own units, and a lens where the pieces are too small for a finger."""
    whole = unary_union(list(regions.values()))
    left, bottom, right, top = whole.bounds
    scale = min((WIDTH - 2 * EDGE) / (right - left), (HEIGHT - 2 * EDGE) / (top - bottom))
    tolerance = max(.7 / scale, 60)
    keys = list(regions)
    simple = shapely.coverage_simplify([shapely.set_precision(regions[k], 1) for k in keys], tolerance)
    x0 = WIDTH - EDGE - (right - left) * scale if country else (WIDTH - (right - left) * scale) / 2
    y0 = (HEIGHT - (top - bottom) * scale) / 2

    def at(x, y):
        return round(x0 + (x - left) * scale, 1), round(y0 + (top - y) * scale, 1)

    pieces = []
    for key, region in zip(keys, simple):
        region = max(getattr(region, "geoms", [region]), key=lambda g: g.area)
        circle = shapely.maximum_inscribed_circle(region)
        if not country:
            # The name of a region keeps clear of its towns where it can.
            for gap in (30, 22, 15):
                free = region.difference(unary_union([land.place(name).buffer(gap / scale) for name in cards.get(key, [])]))
                spot = None if free.is_empty else shapely.maximum_inscribed_circle(free)
                if spot and spot.length > 12 / scale:
                    circle = spot
                    break
        center = circle.coords[0]
        towns = []
        for name in cards.get(key, []):
            point = land.place(name)
            if point is None or not region.buffer(tolerance).contains(point):
                raise ValueError(f"{name} is not inside {key} in {puzzle}")
            towns.append(dict(name=name, at=at(point.x, point.y)))
        outline = [v for x, y in region.exterior.coords[:-1] for v in at(x, y)]
        pieces.append(dict(name=key, label=at(*center), outline=outline, stations=towns))
    # Large pieces come first, so that a town inside another region is drawn above it.
    pieces.sort(key=lambda p: -Polygon(list(zip(p["outline"][::2], p["outline"][1::2]))).area)
    board = dict(puzzle=puzzle, stations=stations, pieces=pieces)
    if country:
        zoom, (x, y) = 3, at(171500, 691500)
        lens = dict(x=8, y=150, w=150, h=190)
        board["lens"] = dict(**lens, zoom=zoom, dx=round(lens["x"] - x * zoom, 1), dy=round(lens["y"] - y * zoom, 1))
    return board


def split(rows):
    return {key: [name for name in names.split(",") if name] for key, names in rows.items()}


def mda(land):
    places = [(land.place(name), region) for region, names in split(MDA).items() for name in names]
    missing = [name for region in split(MDA).values() for name in region if land.place(name) is None]
    if missing:
        raise ValueError(f"No such places: {missing}")
    return dict(country=drawing("הרכיבו את מפת המרחבים של מד״א", "לאיזה מרחב שייכת כל תחנה?", around(places, land.outline), split(MDA_CARDS), land), districts=[])


def police(land, folder):
    file = folder / "police.json"
    if not file.exists():
        file.write_bytes(urllib.request.urlopen(POLICE_LIST).read())
    places = []
    for row in json.loads(file.read_text(encoding="utf-8"))["result"]["records"]:
        name, division, district = row["שם יישוב"], row["שם מרחב"], row["שם מחוז"]
        point = project(Point(POLICE_CITIES[name])) if name in POLICE_CITIES else land.place(name)
        if point is not None and division:
            places.append((point, (POLICE_NAMES.get(district, district), division.removeprefix("מרחב "))))
    unique = {(round(p.x), round(p.y)): (p, key) for p, key in places}
    return divided("הרכיבו את מפת המחוזות של המשטרה", "לאיזה מרחב שייכת כל תחנה?", around(list(unique.values()), land.outline), POLICE_CARDS, land)


def fire(land):
    def part(keep, area):
        places = [(land.place(name.lstrip("+")), (district, region)) for district, regions in FIRE.items() if keep(district)
                  for region, names in regions.items() for name in names.split(",")]
        lost = [key for point, key in places if point is None]
        if lost:
            raise ValueError(f"Unknown places in {lost}")
        return around(places, area)
    cells = part(lambda d: d != "יהודה ושומרון", shapely.difference(land.outline, land.hills, grid_size=1))
    cells |= part(lambda d: d == "יהודה ושומרון", land.hills)
    cards = {d: {r: ",".join(n for n in names.split(",") if n[0] != "+") for r, names in regions.items()}
             for d, regions in FIRE.items()}
    return divided("הרכיבו את מפת המחוזות של כבאות והצלה", "לאיזו תחנה אזורית שייכת כל תחנה?", cells, cards, land)


def divided(puzzle, division, cells, cards, land):
    """The country by districts, and a board for every district that has divisions."""
    districts = connected({d: unary_union([g for (name, _), g in cells.items() if name == d]) for d in cards})
    for name, area in districts.items():
        print(f"  {name}: {area.area / 1e6:.0f} km²")
    towns = {d: [n for names in regions.values() for n in names.split(",") if n and n != d] for d, regions in cards.items()}
    country = drawing(puzzle, "לאיזה מחוז שייכת כל תחנה?", districts, towns, land)
    parts = []
    for d, regions in cards.items():
        if len(regions) > 1:
            own = {r: g for (name, r), g in cells.items() if name == d}
            assert set(own) == set(regions), (d, set(own), set(regions))
            part = drawing(f"הרכיבו את מחוז {d}", division, connected({r: g.intersection(districts[d]) for r, g in own.items()}), split(regions), land, False)
            parts.append(part)
    return dict(country=country, districts=parts)


def main(folder):
    folder.mkdir(parents=True, exist_ok=True)
    land = Land(folder)
    boards = dict(POLICE=police(land, folder), MDA=mda(land), FIRE_RESCUE=fire(land))
    lines = json.dumps(boards, ensure_ascii=False, separators=(",", ":")).replace('{"name":', '\n{"name":')
    (ROOT / "android/app/src/main/assets/service_regions.json").write_text(lines + "\n", encoding="utf-8")


if __name__ == "__main__":
    main(Path(sys.argv[1]))
