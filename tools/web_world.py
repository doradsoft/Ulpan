"""Read the native visual lesson banks. Keep game rules in the clients, data here shared."""

from __future__ import annotations

import re
from pathlib import Path

VISUAL = Path(__file__).resolve().parents[1] / "ios/Ulpan/Visual"


def game(name):
    return (VISUAL / f"{name}Game.swift").read_text(encoding="utf-8")


def cases(text, prefix, key):
    section = (
        text.split(prefix, 1)[1].split("var " + key + ":", 1)[1].split("\n    }", 1)[0]
    )
    result = {}
    for ids, value in re.findall(r"case ([., \w]+): (.+)", section):
        for item in re.findall(r"\.(\w+)", ids):
            result[item] = (
                re.findall(r"\.(\w+)", value)
                if value.startswith("[")
                else value.strip('".')
            )
    return result


def arrays(text, name):
    section = text.split(f"enum {name}:", 1)[1].split("\n}", 1)[0]
    ids = re.search(r"case (.+)", section)[1].split(", ")
    cols = re.findall(r"var (\w+): String \{\s*\[(.*?)\]\[rawValue\]", section, re.S)
    rows = {i: {} for i in ids}
    for key, values in cols:
        for item, value in zip(ids, re.findall(r'"(.*?)"', values), strict=True):
            rows[item][key] = value
    return rows


def data():
    homes, feeding, recycle, emotion, emergency, road, weather = map(
        game,
        ["Homes", "Feeding", "Recycling", "Emotion", "Emergency", "Road", "Weather"],
    )
    dwellings = {
        key: dict(name=name, picture=picture, x=float(x), y=float(y), size=float(size))
        for key, name, picture, x, y, size in re.findall(
            r'case \.(\w+): \("(.+?)", "(\w+)", ([.\d]+), ([.\d]+), ([.\d]+),', homes
        )
    }
    guests = {
        key: dict(name=name, picture=pic, place=place, inside=inside or pic)
        for key, name, pic, place, inside in re.findall(
            r'let (\w+) = HomeAnimal\("(.+?)", "(\w+)", \.(\w+)(?:, inside: "(\w+)")?\)',
            homes,
        )
    }
    habitats = []
    for line in homes.splitlines():
        if line.strip().startswith("(MelachotThing("):
            home, *animals = re.findall(r'MelachotThing\("(.+?)", "(\w+)"\)', line)
            habitats.append(dict(name=home[0], picture=home[1], animals=animals))
    diets = [
        dict(
            name=name,
            picture=picture or f"object_{key}",
            place=place,
            foods=re.findall(r'"(\w+)"', foods),
            teeth="teeth: true" in tail,
        )
        for key, name, place, foods, tail, picture in re.findall(
            r'Guest\("(\w+)", "(.+?)", \.(\w+), \[(.+?)\]((?:, picture: "(\w+)")?.*?)\)',
            feeding,
        )
    ]
    bins = {
        key: dict(
            name=name,
            rule=cases(recycle, "enum WastePlace", "rule")[key],
            picture=cases(recycle, "enum WastePlace", "picture")[key],
        )
        for key, name in cases(recycle, "enum WastePlace", "name").items()
    }
    trash = {
        key: dict(name=name, place=place or "helper", picture=key)
        for key, name, place in re.findall(
            r'Waste\("(\w+)", "(.+?)", (?:\.(\w+)|nil)', recycle
        )
    }
    trash["cereal_bag"]["picture"] = "cereal"
    moods = {}
    for key, label, request, brows, eyes, mouth, story, pic in re.findall(
        r'Emotion\(id: "(\w+)", label: "(.+?)", request: "(.+?)",\s*brows: \[(.*?)\],\s*eyes: \[(.*?)\],\s*mouth: \[(.*?)\], story: "(.+?)", picture: "(\w+)"',
        emotion,
    ):
        choices = [re.findall(r"\.(\w+)", part) for part in (brows, eyes, mouth)]
        moods[key] = dict(
            label=label, question=request, choices=choices, story=story, picture=pic
        )
    troubles = [
        dict(mood=mood, story=story, help=helping, also=also)
        for mood, story, helping, also in re.findall(
            r'Trouble\(id: "\w+", emotion: \.(\w+), story: "(.+?)", help: "(\w+)"(?:, alsoHelps: "(\w+)")?',
            emotion,
        )
    ]
    help_names = dict(
        re.findall(
            r'"(\w+)": "(.+?)"', emotion.split("static let names = ")[1].split("]")[0]
        )
    )
    numbers = dict(
        re.findall(
            r'(\w+) = "(\d+)"',
            emergency.split("enum HelpLine:")[1].split("var name")[0],
        )
    )
    lines = {
        number: dict(
            name=cases(emergency, "enum HelpLine", "name")[key],
            vehicle=cases(emergency, "enum HelpLine", "vehicle")[key],
        )
        for key, number in numbers.items()
    }
    calls = {
        key: dict(
            story=story,
            picture=cases(emergency, "enum Mishap", "picture")[key],
            numbers=[numbers[n] for n in cases(emergency, "enum Mishap", "lines")[key]],
        )
        for key, story in cases(emergency, "enum Mishap", "story").items()
    }
    shelters = {
        key: dict(
            story=story, rooms=cases(emergency, "enum ShelterScene", "rooms")[key]
        )
        for key, story in cases(emergency, "enum ShelterScene", "story").items()
    }
    orders = arrays(road, "SignOrder")
    for key, order in orders.items():
        order.update(
            shape=cases(road, "enum SignOrder", "shape")[key],
            symbol=cases(road, "enum SignOrder", "symbol")[key],
        )
    rules = dict(re.findall(r'static let (\w+Rule) = "(.+?)"', road))
    junctions = []
    for section in (
        road.split("static let every: [Junction] = [")[1]
        .split("\n    ]")[0]
        .split("Junction(")[1:]
    ):
        users = [
            dict(user=user, arm=int(arm), way=way or "straight")
            for user, arm, way in re.findall(
                r"Road\(user: \.(\w+), arm: (\d)(?:, way: \.(\w+))?\)", section
            )
        ]
        before = [
            [a, b, rules[rule]]
            for a, b, rule in re.findall(
                r"Before\(first: \.(\w+), second: \.(\w+), rule: (\w+)\)", section
            )
        ]
        signs = dict(re.findall(r'(\d): "(sign_\w+)"', section))
        junctions.append(
            dict(
                users=users,
                before=before,
                signs=signs,
                circle="circle: true" in section,
            )
        )
    skies = arrays(weather, "WeatherSky")
    for key, sky in skies.items():
        sky["fits"] = cases(weather, "enum WeatherSky", "fits")[key]
    return dict(
        homes=dwellings,
        guests=guests,
        habitats=habitats,
        diets=diets,
        bins=bins,
        trash=trash,
        moods=moods,
        troubles=troubles,
        helpNames=help_names,
        lines=lines,
        calls=calls,
        rooms=cases(emergency, "enum ShelterRoom", "name"),
        shelters=shelters,
        signs=arrays(road, "RoadSign"),
        shapes=arrays(road, "SignShape"),
        symbols=arrays(road, "SignSymbol"),
        orders=orders,
        junctions=junctions,
        drivers=arrays(road, "RoadUser"),
        wear=arrays(weather, "Wear"),
        skies=skies,
        plans=arrays(weather, "Outing"),
    )
