import {
  Art,
  type Sorting,
  type Tile,
  type World,
  pick,
  shuffle,
} from "./shared";

function Teeth({ diet }: { diet: string }) {
  const herb = diet === "plants";
  const meat = diet === "meat";
  const fang = meat ? 27 : 12;
  return (
    <svg
      width="86"
      viewBox="0 0 96 68"
      role="img"
      aria-label={
        herb
          ? "שיניים שטוחות עם מרווח"
          : meat
            ? "ניבים ארוכים ושיניים חדות"
            : "ניבים קצרים ושיניים שטוחות"
      }
    >
      <rect width="96" height="68" rx="18" fill="#8c3e44" />
      {[false, true].map((top) => (
        <g
          key={String(top)}
          fill="ivory"
          stroke="#d7b49e"
          transform={top ? "translate(96 68) rotate(180)" : ""}
        >
          <path d="M9 6h17v9q-9 7-17 0Z" />
          {!herb && <path d={`M26 6h13q-2 ${fang} -14 ${fang}Z`} />}
          {[46, 60, 74].map((x) => (
            <path key={x} d={`M${x} 6h14v12l-7 ${meat ? 10 : 1}l-7 -2Z`} />
          ))}
        </g>
      ))}
    </svg>
  );
}
export function feeding(d: World, level: number): Sorting[] {
  const tables = [
    ["plants", "אוכלי צמחים", "object_herb", "object_carrot", "organism_wheat"],
    ["meat", "אוכלי בשר", "object_fish", "object_meat", "object_mouse"],
    ["all", "אוכלי כול", "object_grapes", "object_worm", "object_egg"],
  ];
  const used = new Set<string>();
  return [0, 1, 2, 3].map((index) => {
    const masked = level === 2 && index >= 2;
    if (index === 2 && masked) used.clear();
    const pool = shuffle(
      d.diets.filter((g) => !used.has(g.name) && (!masked || g.teeth)),
    );
    // Keep every table represented even if an earlier sitting exhausted a group.
    const first = tables.map(
      ([id]) =>
        pool.find((g) => g.place === id) ??
        pick(d.diets.filter((g) => g.place === id && (!masked || g.teeth))),
    );
    const size = masked ? 4 : level === 2 ? 6 : index < 2 ? 4 : 5;
    const guests = shuffle([
      ...first,
      ...pool.filter((g) => !first.includes(g)).slice(0, size - 3),
    ]);
    for (const g of guests) used.add(g.name);
    return {
      question: masked
        ? "מה אוכלת החיה? הסתכלו בשיניים"
        : "הושיבו כל חיה ליד השולחן שלה",
      source: masked
        ? "שיניים שטוחות טוחנות צמחים, וניבים חדים אוכלים בשר"
        : "מה כל חיה אוכלת בטבע?",
      tiles: guests.map((g, i) => ({
        id: String(i),
        name: masked ? "" : g.name,
        to: g.place,
        pic: g.picture,
        display: masked ? <Teeth diet={g.place} /> : undefined,
      })),
      places: tables.map(([id, name, ...menu]) => ({
        id,
        name,
        view: (here) => {
          const foods = guests[Number(here.at(-1)?.id)]?.foods ?? menu;
          return (
            <>
              <div className="world-guests">
                {here.map((t) => (
                  <span key={t.id}>
                    <Art pic={t.pic!} size={43} />
                    {masked && guests[+t.id].name}
                  </span>
                ))}
              </div>
              <div className="world-table">
                {foods.map((f) => (
                  <Art key={f} pic={f} size={27} />
                ))}
              </div>
            </>
          );
        },
      })),
    };
  });
}
export function homes(d: World, level: number): Sorting[] {
  const young = shuffle([
    "bird",
    "bee",
    "dog",
    "turtle",
    "fish",
    "spider",
    "cow",
  ]);
  const farm = ["cow", "sheep", "goat", "horse", "hen", "pigeon"];
  const wild = [
    "rabbit",
    "mouse",
    "lion",
    "fox",
    "bear",
    "snail",
    "ant",
    "turtle",
    "bee",
  ];
  const builders = ["beaver", "termite", "bat", "eagle", "crab"];
  const some = (ids: string[], n: number) =>
    Array.from(
      new Map(shuffle(ids).map((i) => [d.guests[i].place, i])).values(),
    ).slice(0, n);
  const common = { miss: "זה לא הבית שלי", done: "כולם בבית!" };
  const land = (animals: string[]): Sorting => {
    const tiles = shuffle(
      animals.map((id) => ({
        id,
        name: d.guests[id].name,
        pic: d.guests[id].picture,
        to: d.guests[id].place,
      })),
    );
    return {
      ...common,
      question: "איפה הבית?",
      tiles,
      places: shuffle(Array.from(new Set(tiles.map((t) => t.to)))).map((id) => {
        const h = d.homes[id];
        return {
          id,
          name: h.name,
          view: (here) => (
            <div className="world-home">
              {here.map((t, i) => (
                <span
                  key={t.id}
                  style={{
                    position: "absolute",
                    top: `${h.y * 100}%`,
                    left: `${(h.x + (i - (here.length - 1) / 2) * 0.22) * 100}%`,
                    width: `${h.size * 100}%`,
                    translate: "-50% -50%",
                  }}
                >
                  <Art pic={d.guests[t.id].inside} size="100%" />
                </span>
              ))}
              <span style={{ position: "relative" }}>
                <Art pic={h.picture} size="100%" />
              </span>
            </div>
          ),
        };
      }),
    };
  };
  if (level === 0)
    return [
      land(young.slice(0, 3)),
      land(young.slice(3, 6)),
      land([young[6], young[0], young[3], young[1]]),
    ];
  if (level === 1)
    return [
      land(some(farm, 4)),
      land(some(wild, 4)),
      land([...some(farm, 2), ...some(wild, 3)]),
    ];
  const habitats: Sorting = {
    ...common,
    question: "מי גר כאן?",
    source: "בעלי חיים ובתי הגידול שלהם בארץ ישראל",
    tiles: shuffle(
      d.habitats.flatMap((h) =>
        h.animals.map(([name, id]) => ({ id, name, to: h.name })),
      ),
    ),
    places: d.habitats.map((h) => ({
      id: h.name,
      name: h.name,
      view: (here) => (
        <>
          <Art pic={h.picture} size={92} />
          <div>
            {here.map((t) => (
              <Art key={t.id} pic={t.id} size={37} />
            ))}
          </div>
        </>
      ),
    })),
  };
  return [
    land(farm),
    land(builders),
    habitats,
    land([...some(farm, 2), ...some(builders, 3)]),
  ];
}

const pieces: Record<string, string[]> = {
  jar: ["jar_open", "jar_lid"],
  pizza_box: ["pizza_base", "pizza_lid"],
  cereal_bag: ["cereal", "inner_bag"],
  package: ["flat_carton", "foam"],
};
const baby =
  "peel bone diaper newspaper notebook cereal yogurt snack tin branches leaves".split(
    " ",
  );
const main = ["orange", "blue", "green", "purple"];
export function recycling(d: World, level: number): Sorting[] {
  const used = new Set<string>();
  const tile = (id: string): Tile => ({
    id,
    name: d.trash[id].name,
    to: d.trash[id].place,
    pic: d.trash[id].picture,
    parts: pieces[id]?.map(tile),
  });
  function yard(ids: string[], count: number, whole: string[] = []): Sorting {
    const covered = whole.flatMap((w) => pieces[w]);
    const pool = shuffle(
      Object.keys(d.trash).filter(
        (id) =>
          ids.includes(d.trash[id].place) &&
          !covered.includes(id) &&
          ![
            "jar_lid",
            "pizza_base",
            "pizza_lid",
            "inner_bag",
            "flat_carton",
            "foam",
          ].includes(id) &&
          (level !== 0 || baby.includes(id)) &&
          (level === 3 || !["shards", "mirror"].includes(id)),
      ),
    ).sort((a, b) => Number(used.has(a)) - Number(used.has(b)));
    const open = ids
      .filter((dest) => !covered.some((id) => d.trash[id].place === dest))
      .sort((a, b) => Number(main.includes(a)) - Number(main.includes(b)));
    const first = open
      .slice(0, level === 0 ? 2 : 3)
      .map((dest) => pool.find((id) => d.trash[id].place === dest))
      .filter((id): id is string => !!id);
    const selected = [
      ...whole,
      ...first,
      ...pool.filter((id) => !first.includes(id)),
    ].slice(0, count);
    for (const id of selected) used.add(id);
    return {
      question: "מיינו כל דבר למקום שלו",
      done: "הכול במקום",
      tiles: shuffle(selected.map(tile)),
      places: [...ids, ...(whole.length ? ["helper"] : [])].map((id) => {
        const bin = d.bins[id];
        return {
          id,
          name: bin.name,
          rule: bin.rule,
          aside: ["geniza", "helper"].includes(id),
          view: () => (
            <div className="world-bin">
              <Art pic={id === "helper" ? "scissors" : bin.picture} size={68} />
              {main.includes(id) && (
                <span>
                  <Art pic={`cover_${id}`} size={68} />
                </span>
              )}
            </div>
          ),
        };
      }),
    };
  }
  if (level === 0)
    return [
      ["blue", "green"],
      ["orange", "green"],
      ["orange", "blue"],
      ["orange", "prune"],
    ].map((ids) => yard(ids, 3));
  if (level === 1)
    return [4, 4, 5, 5].map((count) => yard([...main, "prune"], count));
  const garden = [...main, "deposit", "prune", "geniza"];
  const street = [...main, "prune", "carton", "electric"];
  if (level === 2) {
    const whole = shuffle(["jar", "pizza_box", "cereal_bag"]);
    return whole
      .concat(whole[0])
      .map((id, i) => yard(i ? garden : garden.slice(0, -1), 5, [id]));
  }
  const paper = shuffle(["pizza_box", "cereal_bag"]);
  return [
    yard(street, 6, ["package", "jar"]),
    yard(garden, 6, [paper[0]]),
    yard(street, 6, ["package", paper[1]]),
    yard(garden, 6, ["jar"]),
  ];
}
