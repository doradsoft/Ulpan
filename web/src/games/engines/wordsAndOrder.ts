import { shuffleArray as mix } from "@/core/hebrewCalendar";
import type { Level } from "@/core/types";

export interface Scene {
  a: string;
  b: string;
  colors: string[];
  layers: { pic: string; start: number[]; end: number[] }[];
}
export type Actor = [string, number, number, number];
export interface Comic {
  simple: boolean;
  question: string;
  source: string;
  miss: string;
  backdrop: string;
  thought: string;
  labels: string[];
  before: Actor[];
  still: Actor[];
  targets: Actor[];
  movers: Actor[];
  after: Actor[];
  end: Actor[];
}
interface Story {
  deep: boolean;
  bits: [string, string, string][];
}
interface Root {
  letters: string;
  deep: boolean;
  openings: [string, string][];
  family: string[];
  strays: string[];
}
type Pair = [string, string];
type Thing = [string, string?, string?];
interface Spell {
  pic: string;
  two: boolean;
  parts: [string, string, "im" | "ot" | "ayim"][];
}
interface Order {
  amount: number;
  male: boolean;
  pic: string;
  before: boolean;
  word: string;
  group: string;
}
export interface WordBank {
  scenes: Scene[];
  opposites: Story[];
  synonyms: Story[];
  traits: Pair[];
  ideas: Pair[];
  high: Pair[];
  rich: Pair[];
  daily: Pair[];
  roots: Root[];
  buildings: [string, string[]][];
  things: [string, string, string][];
  magic: Record<string, Spell[]>;
  male: Record<number, string>;
  female: Record<number, string>;
  orders: Order[];
  simple: Thing[][];
  tricky: Thing[][];
  comics: Comic[];
  names: Record<string, string>;
  harm: string[][];
  allFamilies: string[][];
  kind: string[];
  steps: string[];
  signed: Thing[];
  unsigned: Thing[];
  wasted: Thing[];
  used: Thing[];
  movable: Thing[];
  still: Thing[];
  workNames: [string, string, string][];
  creation: {
    questions: string[];
    verses: string[];
    names: Record<string, string>;
    homes: Record<string, [number, number, number]>;
  };
  twilight: {
    question: string;
    gifts: { art: string; name: string; detail: string }[];
    additions: string[];
  };
}

export interface Tile {
  text: string;
  pic?: string;
  said?: string;
  prefix?: string;
}
export interface Move extends Tile {
  to: number[];
}
interface Prompt {
  question: string;
  source: string;
  done?: string;
}
export interface Place extends Prompt {
  kind: "place";
  layout:
    | "shelves"
    | "stairs"
    | "bridge"
    | "story"
    | "street"
    | "book"
    | "order"
    | "ladder"
    | "table"
    | "loaves"
    | "kiddush"
    | "amidah"
    | "comic";
  slots: Tile[];
  cards: Move[];
  caption?: string;
  comic?: Comic;
}
export interface Pick extends Prompt {
  kind: "pick";
  layout: "creation" | "eve" | "pack" | "acts" | "talk" | "bubbles" | "borer";
  cards: Tile[];
  required: number[];
  ordered?: boolean;
  caption?: string;
  world?: string[];
  stampCount?: number;
  twilight?: WordBank["twilight"];
}
export interface Tree extends Prompt {
  kind: "tree";
  root: Root;
  words: string[];
}
export interface Mirror extends Prompt {
  kind: "mirror";
  cards: { text: string; scene?: Scene; pair: number }[];
}
export interface Turn extends Prompt {
  kind: "turn";
  scene: Scene;
  back: boolean;
}
export interface Magic extends Prompt {
  kind: "magic";
  spells: Spell[];
  endings: ("im" | "ot" | "ayim")[];
}
export interface Reel extends Prompt {
  kind: "reel";
  orders: (Order & { answer: string; words: string[]; forms: string[] })[];
}
export interface Sky extends Prompt {
  kind: "sky";
  times: number[];
  deeds: (Tile & { at: number })[];
}
export type Round = Place | Pick | Tree | Mirror | Turn | Magic | Reel | Sky;

const one = <T>(a: T[]) => mix(a)[0];
const few = <T>(a: T[], n: number) => mix(a).slice(0, n);
const tile = (text: string, pic?: string, said?: string): Tile => ({
  text,
  pic,
  said,
});
const tiles = (labels: string[]) => labels.map((t) => tile(t));
const move = (v: Tile, ...to: number[]): Move => ({ ...v, to });
const place = (
  layout: Place["layout"],
  question: string,
  source: string,
  slots: Tile[],
  cards: Move[],
  caption?: string,
): Place => ({
  kind: "place",
  layout,
  question,
  source,
  slots,
  cards: mix(cards),
  caption,
});
const sort = (
  question: string,
  source: string,
  slots: Thing[],
  groups: Thing[][],
): Place =>
  place(
    "shelves",
    question,
    source,
    slots.map((p) => tile(...p)),
    groups.flatMap((row, i) => row.map((p) => move(tile(...p), i))),
  );
const plain = (labels: string[]): Thing[] => labels.map((t) => [t]);
function pick(
  layout: Pick["layout"],
  question: string,
  source: string,
  answers: Tile[],
  other: Tile[] = [],
  ordered = false,
  caption?: string,
): Pick {
  const cards = mix([...answers, ...other]);
  return {
    kind: "pick",
    layout,
    question,
    source,
    cards,
    ordered,
    required: answers.map((t) => cards.indexOf(t)),
    caption,
  };
}

// Only empty places that can still accept this specific card count for hints and scoring.
export function destinations(
  round: Place,
  placed: ReadonlyMap<number, number>,
  index: number,
): number[] {
  const card = round.cards[index];
  if (!card || placed.has(index)) return [];
  const at = (slot: number) =>
    [...placed].filter(([, v]) => v === slot).map(([i]) => round.cards[i]);
  if (
    round.layout === "table" &&
    card.pic === "challah_cover" &&
    !at(card.to[0]).length
  )
    return [];
  return card.to.filter((slot) => {
    const there = at(slot);
    if (round.layout === "loaves") return there.length < 2;
    if (round.layout === "kiddush") return !there.length;
    return true;
  });
}
export function canPick(round: Pick, used: number[], i: number) {
  return (
    !used.includes(i) &&
    (round.ordered
      ? round.required[used.length] === i
      : round.required.includes(i))
  );
}

function tale(stories: Story[], story: Story, opposite: boolean): Place {
  const slots = story.bits.map(([prefix, text]) => ({ prefix, text }));
  const cards = story.bits.map(([, , word], i) => move(tile(word), i));
  const spare = stories
    .filter((s) => s !== story)
    .flatMap((s) => s.bits.map((b) => b[2]))
    .filter((w) => !story.bits.some((b) => b.includes(w)));
  return place(
    "story",
    opposite ? "הופכים את הסיפור" : "אותו סיפור, מילים חדשות",
    opposite
      ? "שמים על כל מילה מודגשת את ההפך שלה"
      : "שמים על כל מילה מודגשת מילה נרדפת לה",
    slots,
    [
      ...cards,
      ...few([...new Set(spare)], story.deep ? 2 : 1).map((w) => move(tile(w))),
    ],
  );
}

function opposites(b: WordBank, l: Level): Round[] {
  const turn = (scene: Scene): Turn => ({
    kind: "turn",
    scene,
    back: Math.random() < 0.5,
    question: "הופכים את התמונה",
    source: "גוררים או נוגעים בתמונה",
  });
  const mirror = (pairs: (Pair | Scene)[]): Mirror => ({
    kind: "mirror",
    question: "איפה ההפך?",
    source: "שמים כל מילה על ההפך שלה",
    done: "הפוך על הפוך!",
    cards: mix(
      pairs.flatMap((p, pair) =>
        (Array.isArray(p) ? p : [p.a, p.b]).map((text) => ({
          text,
          pair,
          scene: Array.isArray(p) ? undefined : p,
        })),
      ),
    ),
  });
  if (l === 0) {
    const v = mix(b.scenes.slice(0, 7));
    return [...v.slice(0, 4).map(turn), mirror(v.slice(4, 6))];
  }
  if (l === 1) {
    const v = mix(b.scenes.slice(7));
    return [
      turn(v[0]),
      mirror(v.slice(2, 5)),
      turn(v[1]),
      mirror([v[0], v[1], v[5]]),
    ];
  }
  const words = mix(l === 2 ? b.traits : b.ideas);
  const stories = mix(b.opposites.filter((s) => s.deep === (l === 3)));
  return [
    mirror(words.slice(0, 4)),
    tale(stories, stories[0], true),
    mirror(words.slice(4)),
    tale(stories, stories[1], true),
  ];
}

function synonyms(b: WordBank, l: Level): Round[] {
  const twins = mix(l === 1 ? b.daily : l === 2 ? b.rich : b.high);
  const stories = mix(b.synonyms.filter((s) => s.deep === (l === 3)));
  const bridge = (start: number, count: number, extra: number) => {
    const pairs = twins.slice(start, start + count);
    return place(
      "bridge",
      "בונים גשר מילים",
      "על כל מילה מניחים מילה נרדפת לה",
      pairs.map(([w]) => tile(w)),
      [
        ...pairs.map(([, w], i) => move(tile(w), i)),
        move(tile(twins[extra][1])),
      ],
    );
  };
  const [q, ...words] = one(
    [
      ["מהקטן לגדול", "זעיר", "קטן", "גדול", "ענק"],
      ["מהקר לחם", "קפוא", "קר", "חם", "רותח"],
      ["מהשקט לרועש", "לוחש", "מדבר", "צועק", "שואג"],
      ["מהאיטי למהיר", "זוחל", "הולך", "רץ", "דוהר"],
    ].slice(0, l === 1 ? 2 : 4),
  );
  const stairs = place(
    "stairs",
    q,
    "ארבע מילים מאותו סוג, בעוצמה עולה",
    tiles(["1", "2", "3", "4"]),
    words.map((w, i) => move(tile(w), i)),
  );
  if (l === 1)
    return [bridge(0, 3, 8), stairs, bridge(3, 3, 8), bridge(6, 3, 0)];
  const story = tale(stories, stories[0], false);
  return l === 2
    ? [bridge(0, 4, 4), stairs, story, bridge(4, 4, 0)]
    : [
        bridge(0, 4, 4),
        story,
        stairs,
        bridge(4, 4, 0),
        tale(stories, stories[1], false),
      ];
}

function roots(b: WordBank, l: Level): Round[] {
  const families = mix(b.roots.filter((r) => r.deep === (l === 3)));
  const tree = (root: Root): Tree => ({
    kind: "tree",
    root,
    question: "מה השורש?",
    source: "נוגעים באותיות השורש שבמילה",
    words: mix([...root.family, ...root.strays]),
    done: "העץ פורח!",
  });
  if (l === 2) return families.slice(0, 4).map(tree);
  const street = () =>
    place(
      "street",
      "באיזה בניין?",
      "גוררים כל פועל לבניין שלו",
      b.buildings.map(([label]) => tile(label)),
      b.buildings.map(([, verbs], i) => move(tile(one(verbs)), i)),
    );
  const short = families.filter((f) => f.letters.length === 3);
  const long = families.filter((f) => f.letters.length === 4);
  return [tree(short[0]), street(), tree(long[0]), tree(short[1]), street()];
}

function plurals(b: WordBank, l: Level): Round[] {
  if (l === 0) {
    const things = mix(b.things);
    return [things.slice(0, 2), things.slice(2, 4), things.slice(4, 7)].map(
      (group) =>
        pick(
          "bubbles",
          "",
          "מפוצצים את הבועה המתאימה",
          mix(
            group.flatMap(([pic, a, z]) => [
              tile(a, pic),
              { text: z, pic, said: "הרבה" },
            ]),
          ),
          [],
          true,
        ),
    );
  }
  const m = b.magic;
  const magic = (spells: Spell[]): Magic => ({
    kind: "magic",
    spells: mix(spells),
    endings: mix(["im", "ot", "ayim"] as const),
    question: "מה הסיומת?",
    source: "גוררים את הסיומת למילה",
    done: "איזה קסם!",
  });
  if (l === 1) {
    const im = mix(m.regularIm);
    const ot = mix(m.regularOt);
    const body = mix(m.body);
    return [0, 1, 2].map((i) =>
      magic([im[i], ot[i], ...body.filter((_, j) => j % 3 === i)]),
    );
  }
  const ot = mix(m.masculineOt);
  const im = mix(m.feminineIm);
  const indices = few(
    m.timeTwo.map((_, i) => i),
    4,
  );
  return [
    magic([...ot.slice(0, 2), ...im.slice(0, 2)]),
    magic(indices.map((i, j) => (j < 2 ? m.timeTwo[i] : m.timeMany[i]))),
    magic(few(m.special, 4)),
    magic([...ot.slice(2, 4), ...im.slice(2, 4)]),
    magic([
      ...few(
        m.agreeing.filter((s) => s.parts[0][2] === "ot"),
        2,
      ),
      one(m.agreeing.filter((s) => s.parts[0][2] === "im")),
    ]),
  ];
}

function gender(b: WordBank, l: Level): Round[] {
  const group = l === 1 ? "few" : "ten";
  const reel = (type: string, n: number): Reel => {
    const orders = b.orders.filter((r) => r.group === type);
    const choose = (male: boolean, count: number) =>
      few(
        orders.filter((o) => o.male === male),
        count,
      );
    return {
      kind: "reel",
      question: "מה המספר?",
      source: "מסובבים את הגלגל ומדפיסים",
      orders: mix([
        ...choose(true, Math.floor(n / 2)),
        ...choose(false, Math.ceil(n / 2)),
      ]).map((o) => {
        const other = one(
          [o.amount - 1, o.amount + 1].filter(
            (k) => b.male[k] && k > 10 === o.amount > 10,
          ),
        );
        const forms = [b.male[o.amount], b.female[o.amount]];
        const answer = forms[o.male ? 0 : 1];
        const words = mix([...forms, b.male[other], b.female[other]]);
        return {
          ...o,
          forms,
          answer,
          words: words[0] === answer ? words.reverse() : words,
        };
      }),
    };
  };
  const slots: Thing[] = [
    ["זכר", "kid_boy"],
    ["נקבה", "kid_girl"],
    ["גם וגם", "kids"],
  ];
  const groups = (l === 1 ? b.simple : b.tricky)
    .slice(0, l === 3 ? 3 : 2)
    .map((g) => mix(g));
  const sorting = (start: number, n: number) =>
    sort(
      "זכר או נקבה?",
      "התואר שמתאים למילה מגלה את המין שלה",
      slots.slice(0, groups.length),
      groups.map((g) => g.slice(start, start + n)),
    );
  return l === 3
    ? [
        reel("teens", 4),
        sorting(0, 2),
        reel("plain", 4),
        reel("teens", 3),
        reel("plain", 4),
      ]
    : [sorting(0, 3), reel(group, 3), sorting(3, 3), reel(group, 4)];
}

export const DAYS = [
  ["light"],
  ["sky"],
  ["land", "tree", "wheat", "flowers"],
  ["sun", "moon", "stars"],
  ["dolphin", "shark", "whale", "dove", "owl", "parrot"],
  ["adam", "lion", "horse", "monkey"],
];
export const creationArt: Record<string, string> = {
  light: "sparkles",
  sky: "cloud",
  land: "earth",
  tree: "organism_palm",
  flowers: "organism_tulip",
  sun: "sun",
  moon: "moon",
  stars: "stars",
  adam: "boy_back_0",
};
function creation(b: WordBank, l: Level): Pick[] {
  const near = [
    ["sun"],
    ["land"],
    ["sun"],
    ["dove"],
    ["lion", "horse"],
    ["dove", "owl", "parrot", "dolphin"],
  ];
  const world: string[] = [];
  const things = (keys: string[]) =>
    keys.map((k) => tile(b.creation.names[k], k));
  const rounds = DAYS.map((day, i) => {
    const anchor: string[] = day.filter((k) => k === "land" || k === "adam");
    const own = [
      ...anchor,
      ...mix(day.filter((k) => !anchor.includes(k))),
    ].slice(0, l + 1);
    const other = mix(
      DAYS.flat().filter((k) => !day.includes(k) && !world.includes(k)),
    );
    const like = other.filter((k) => near[i].includes(k));
    const far = other.filter((k) => !near[i].includes(k));
    const decoys = (
      l === 2 ? [...like.slice(0, 1), ...far, ...like.slice(1)] : far
    ).slice(0, 2 * (l + 1) - own.length);
    const r = pick(
      "creation",
      b.creation.questions[i],
      "בראשית א׳",
      things(own),
      things(decoys),
    );
    r.done = b.creation.verses[i];
    r.world = [...world];
    if (l === 2) r.stampCount = [1, 0, 2, 1, 1, 1][i];
    if (l === 2 && i === 5)
      r.twilight = { ...b.twilight, gifts: mix(b.twilight.gifts) };
    world.push(...own);
    return r;
  });
  return [
    ...rounds,
    {
      ...pick("creation", b.creation.questions[6], "בראשית ב׳", []),
      world,
      done: b.creation.verses[6],
    },
  ];
}

const blessings = [
  "אבות",
  "גבורות",
  "קדושת השם",
  "דעת",
  "תשובה",
  "סליחה",
  "גאולה",
  "רפואה",
  "ברכת השנים",
  "קיבוץ גלויות",
  "דין",
  "ברכת המינים",
  "צדיקים",
  "בניין ירושלים",
  "צמח דוד",
  "שומע תפילה",
  "עבודה: רצה",
  "הודאה: מודים",
  "שלום",
];
function prayer(l: Level): Round[] {
  const deeds = [
    ["מודה אני", "wake_up"],
    ["נטילת ידיים", "hand_washing"],
    ["ברכות השחר", "siddur"],
    ["שחרית", "synagogue"],
    ["מנחה", "synagogue"],
    ["ערבית", "synagogue"],
    ["קריאת שמע על המיטה", "bed_prayer"],
  ].map(([name, pic], i) => ({
    ...tile(name, pic),
    at: i < 4 ? 0 : i === 4 ? 1 : 2,
  }));
  const sky = (indices: number[]): Sky => ({
    kind: "sky",
    question: "הזיזו את השמש",
    source: "מתי עושים זאת?",
    done: "עברנו יום שלם!",
    times: l === 0 ? [0, 2] : [0, 1, 2],
    deeds: mix(indices.map((i) => deeds[i])),
  });
  if (l === 0) {
    const nights = mix([5, 6]);
    return mix([0, 1, 2, 3]).map((m, i) => sky([m, nights[i % 2]]));
  }
  const order = (cards: Tile[], caption: string) =>
    place(
      "order",
      "סדרו לפי הסדר",
      caption,
      cards.map((_, i) => tile(String(i + 1))),
      cards.map((c, i) => move(c, i)),
    );
  if (l === 1)
    return [
      sky([3, 4, 5]),
      order(deeds.slice(0, 4), "סדר הבוקר"),
      sky([6, 4, 1]),
      order(
        [0, 3, 4, 5, 6].map((i) => deeds[i]),
        "סדר היום",
      ),
    ];
  if (l === 2) {
    const extras = tiles([
      "הלל",
      "מוסף",
      "קריאת התורה",
      "הבדלה",
      "מגילת אסתר",
      "נעילה",
    ]);
    const pack = (caption: string, pic: string, ...ids: number[]) =>
      pick(
        "pack",
        "הכינו את הסידור",
        "מוסיפים לסידור את חלקי התפילה המיוחדים ליום הזה",
        ids.map((i) => extras[i]),
        extras.filter((_, i) => !ids.includes(i)),
        false,
        `${caption}:${pic}`,
      );
    const morning = [
      tile("ברכות השחר", undefined, "הנותן לשכוי בינה"),
      tile("פסוקי דזמרה", undefined, "אשרי יושבי ביתך"),
      tile("קריאת שמע וברכותיה", undefined, "שמע ישראל"),
      tile("תפילת העמידה", undefined, "מגן אברהם"),
      tile("עלינו לשבח"),
    ];
    return [
      order(morning, "סדר תפילת שחרית"),
      ...mix([
        one([
          pack("ראש חודש", "moon", 0, 2, 1),
          pack("יום ראשון של פסח", "wine", 0, 2, 1),
        ]),
        one([
          pack("שבת בבוקר", "synagogue", 2, 1),
          pack("מוצאי שבת", "candle", 3),
        ]),
        one([
          pack("פורים בבוקר", "crown", 2, 4),
          pack("חנוכה בבוקר", "candle", 0, 2),
          pack("יום הכיפורים", "book", 2, 1, 5),
          pack("יום שני בבוקר", "sun", 2),
        ]),
      ]),
    ];
  }
  // The cantor inserts a separate blessing. Either neighboring blessing is a valid drop.
  const slips = [
    move(tile("משיב הרוח ומוריד הגשם"), 1),
    move(tile("ותן טל ומטר"), 8),
    move(tile("אתה חוננתנו"), 3),
    move(tile("יעלה ויבוא"), 16),
    move(tile("על הניסים"), 17),
    move(tile("עננו: יחיד במנחה"), 15),
    move(tile("עננו: שליח ציבור"), 6, 7),
  ];
  const fast = mix(slips.slice(5));
  const other = mix(slips.slice(0, 5));
  const basic = (i: number) =>
    place(
      "amidah",
      "באיזו ברכה?",
      fast[i].to.length > 1
        ? "שליח הציבור אומר עננו כברכה לעצמה בין גאולה לרפואה"
        : "הניחו כל תוספת על הברכה שלה",
      tiles(blessings),
      [fast[i], ...other.slice(i * 2, i * 2 + 2)],
    );
  const day = (caption: string, ...needed: number[]) =>
    place(
      "amidah",
      "מה מוסיפים?",
      "תפילה של יום חול בארץ ישראל",
      tiles(blessings),
      slips.slice(0, 6).map((s, i) => (needed.includes(i) ? s : move(s))),
      caption,
    );
  return [
    basic(0),
    one([
      day("חנוכה וראש חודש טבת", 0, 1, 3, 4),
      day("מוצאי שבת בשבט", 0, 1, 2),
      day("פורים", 0, 1, 4),
    ]),
    basic(1),
    one([day("חול המועד סוכות", 3), day("ראש חודש אלול", 3)]),
    day("עשרה בטבת, מנחה", 0, 1, 5),
  ];
}

function sabbath(l: Level): Round[] {
  const candles = tile("נרות שבת", "candles");
  const cup = tile("גביע", "kiddush_cup");
  const bread = tile("שתי חלות", "challah");
  const cover = tile("כיסוי חלות", "challah_cover");
  const spices = tile("בשמים", "spice_box");
  const braid = tile("נר הבדלה", "havdalah_candle");
  const table = (...things: Tile[]) => {
    const spots = things.filter((t) => t !== cover);
    return place(
      "table",
      "ערכו את השולחן",
      "מניחים כל דבר במקום שלו",
      spots,
      things.map((t) => move(t, spots.indexOf(t === cover ? bread : t))),
      things.includes(braid) ? "מוצאי שבת" : "ליל שבת",
    );
  };
  const friday = table(candles, cup, bread, cover);
  const havdalah = table(cup, spices, braid);
  if (l === 0)
    return [table(candles, cup), table(bread, cover, cup), havdalah, friday];
  function acts(
    caption: string,
    source: string,
    items: Tile[],
    extra: Tile[] = [],
    words = false,
  ) {
    return pick(
      "acts",
      words ? "איזו ברכה עכשיו?" : "מה עושים עכשיו?",
      source,
      items,
      extra,
      true,
      caption,
    );
  }
  const lighting = tile("הדלקת נרות", "match");
  const kiddush = tile("קידוש", "kiddush_cup");
  const washing = tile("נטילת ידיים", "natla");
  const motzi = tile("המוציא", "challah");
  const end = tile("הבדלה", "siddur");
  if (l === 1)
    return [
      friday,
      acts("ליל שבת", "מהדלקת הנרות ועד הסעודה", [
        lighting,
        kiddush,
        washing,
        motzi,
      ]),
      havdalah,
      acts("מוצאי שבת", "מחכים לשלושה כוכבים", [
        tile("צאת הכוכבים", "sparkles"),
        tile("יין", "kiddush_cup"),
        spices,
        tile("נר", "match"),
        end,
      ]),
    ];
  if (l === 2)
    return [
      acts("ליל שבת", "אורח חיים רע״א ט׳. מכסים את החלות לפני הקידוש", [
        lighting,
        tile("כיסוי החלות", "challah_cover"),
        kiddush,
        washing,
        motzi,
      ]),
      place(
        "loaves",
        "לחם משנה לכל סעודה",
        "אורח חיים רע״ד א׳",
        [
          tile("ליל שבת", "moon"),
          tile("שבת בבוקר", "sun"),
          tile("סעודה שלישית", "house"),
        ],
        Array.from({ length: 8 }, (_, i) =>
          i < 6
            ? move(tile("חלה שלמה", "challah"), 0, 1, 2)
            : move(tile("חלה פרוסה", "challah_cut")),
        ),
      ),
      acts(
        "סימן יבנ״ה",
        "אורח חיים רצ״ו א׳",
        tiles([
          "בורא פרי הגפן",
          "בורא מיני בשמים",
          "בורא מאורי האש",
          "המבדיל בין קודש לחול",
        ]),
        [],
        true,
      ),
    ];
  const light = tile("הדלקה", "match");
  const bless = tile("ברכה", "siddur");
  const eyes = tile("כיסוי עיניים", "cover_eyes");
  const custom = (a: boolean) =>
    a
      ? acts(
          "הדלקת נרות, מנהג אשכנז",
          "מכסים את העיניים כדי לא ליהנות מהאור לפני הברכה",
          [light, eyes, bless],
        )
      : acts(
          "הדלקת נרות, מנהג ספרד",
          "לדעה שמברכים לפני עשיית המצווה. לא כל הקלפים נחוצים",
          [bless, light],
          [eyes],
        );
  const smells = (a: boolean) =>
    place(
      "shelves",
      "מה מברכים?",
      a ? "רבים מבני אשכנז מברכים בהבדלה מיני בשמים על הכול" : "אורח חיים רט״ז",
      tiles(["עצי בשמים", "עשבי בשמים", "מיני בשמים"]),
      [
        tile("הדס", "myrtle"),
        tile("נענע", "mint"),
        tile("תערובת", "spice_mix"),
      ].map((t, i) => move(t, a ? 2 : i)),
      a ? "הבדלה · מנהג אשכנז" : "הבדלה · מנהג ספרד",
    );
  const tables = mix([
    tile("חלות", "challah"),
    tile("עוגה", "cake"),
    tile("פרי", "apple"),
    tile("שולחן ריק", "table"),
  ]);
  const meals = tables.flatMap((t, i) =>
    t.pic === "challah" || t.pic === "cake" ? [i] : [],
  );
  const first = Math.random() < 0.5;
  return [
    custom(first),
    smells(!first),
    place(
      "kiddush",
      "איפה מקדשים?",
      "אורח חיים רע״ג ה׳. יש שמקפידים על סעודה עם לחם",
      tables,
      [move(cup, ...meals), move(cup, ...meals)],
    ),
    acts(
      "ליל יום טוב במוצאי שבת",
      "סימן יקנה״ז. חמישה סימנים, וקלף אחד מיותר",
      [
        tile("יין", "wine"),
        kiddush,
        tile("נר", "candles_lit"),
        end,
        tile("זמן", "clock"),
      ],
      [spices],
    ),
    custom(!first),
    smells(first),
  ];
}

function melachot(b: WordBank, l: Level): Round[] {
  if (l === 1) {
    const early = mix([
      tile("מבשלים מרק", "pot_fire"),
      tile("גוזרים נייר", "scissors"),
      tile("כותבים", "pencil"),
      tile("קוטפים פרח", "flower"),
      tile("מדליקים אור", "bulb"),
      tile("נוסעים ברכב", "car"),
      tile("זורעים זרעים", "sprout"),
    ]);
    const late = mix([
      tile("קוראים ספר", "book"),
      tile("עושים קידוש", "kiddush_cup"),
      tile("אוכלים חלה", "challah"),
      tile("מטיילים בגינה", "tree_green"),
      tile("משחקים בדובי", "teddy"),
      tile("מתפללים", "siddur"),
      tile("נחים", "bed"),
    ]);
    return [0, 2, 4].map((i) =>
      pick(
        "eve",
        "מה עושים לפני שבת?",
        "מסיימים את המלאכות לפני כניסת השבת",
        early.slice(i, i === 4 ? 7 : i + 2),
        late.slice(i, i === 0 ? 2 : i + 3),
      ),
    );
  }
  if (l === 2) {
    const names = (i: number) => {
      const chunk = b.workNames.slice(i, i + 4);
      return sort(
        "איזו מלאכה זו?",
        "משנה שבת ז׳ ב׳",
        chunk.map(([name, pic]) => [name, pic]),
        chunk.map(([, , name]) => [[name]]),
      );
    };
    const start = one([0, 4]);
    return [
      names(start),
      pick(
        "borer",
        "מתי בוררים?",
        "אורח חיים שי״ט",
        Array.from({ length: 4 }, () => tile("תות", "strawberry")),
        Array.from({ length: 4 }, () => tile("עלה", "leaves")),
      ),
      sort(
        "מה מותר להזיז?",
        "בשבת לא מזיזים מוקצה",
        [
          ["מותר", "clean_boy"],
          ["מוקצה", "sign_no_entry"],
        ],
        [few(b.movable, 3), few(b.still, 3)],
      ),
      names(4 - start),
    ];
  }
  const groups = b.allFamilies.map((a) => mix(a));
  const families = (i: number) =>
    sort(
      "מה הולך לאן?",
      "משנה שבת ז׳ ב׳ · 11, 13, 9 ו־6 מלאכות. יחד ל״ט",
      [
        ["לחם", "bread"],
        ["בגד", "garment_shirt"],
        ["עור וכתיבה", "scroll_rolled"],
        ["בניין, אש והוצאה", "house"],
      ],
      groups.map((row) => plain(row.slice(i, i + 2))),
    );
  const kinds: Thing[][] = [
    [
      ["פטיש", "hammer"],
      ["מספריים", "scissors"],
      ["עיפרון", "pencil"],
    ],
    b.still.slice(0, 3),
    [
      ["סכין שחיטה", "kitchen_knife"],
      ["סחורה יקרה", "package"],
      ["מצלמה יקרה", "camera"],
    ],
  ];
  return [
    families(0),
    sort(
      "איזה מוקצה?",
      "שולחן ערוך אורח חיים ש״ח",
      [
        ["מלאכתו לאיסור", "sign_yield"],
        ["מחמת גופו", "tree_bare"],
        ["חסרון כיס", "ring"],
      ],
      kinds.map((g) => few(g, 2)),
    ),
    sort(
      "מה הולך לאן?",
      "משנה שבת ג׳ ה׳. תבלינים רק לקערה",
      [
        ["על האש", "pot_fire"],
        ["ירד מהאש", "pot_off"],
        ["קערה", "bowl_soup"],
      ],
      [
        [["כלי ראשון"]],
        [["כלי ראשון"]],
        [["כלי שני"], ["תבלינים", "spice_mix"]],
      ],
    ),
    families(2),
  ];
}

function friends(b: WordBank, l: Level): Round[] {
  if (l < 2) {
    const simple = b.comics.filter((c) => c.simple);
    const hard = b.comics.filter((c) => !c.simple);
    return (
      l === 0 ? few(simple, 4) : mix([...few(simple, 2), ...few(hard, 3)])
    ).map((comic) => {
      const slots = comic.targets.map(([pic]) => tile(b.names[pic], pic));
      const cards = comic.movers.map(([pic], i) =>
        move(tile(comic.labels[i], pic), ...(i === 0 ? [0] : [])),
      );
      return {
        ...place("comic", comic.question, comic.source, slots, cards),
        comic,
        done: "תודה רבה!",
      };
    });
  }
  const words = (s: string[], n = 3) => plain(few(s, n));
  if (l === 2) {
    const good = mix(b.kind);
    const bad = mix(b.harm.flat());
    const talk = (i: number) =>
      pick(
        "talk",
        "מה לא אומרים?",
        "מפוצצים את המילים שפוגעות",
        tiles(bad.slice(i, i + 3)),
        tiles(good.slice(i, i + 3)),
      );
    return [
      sort(
        "מצאנו! מה עושים?",
        "מה שיש בו סימן מכריזים עליו, בבא מציעא כ״א",
        [
          ["מכריזים", "megaphone"],
          ["מותר לקחת", "hand"],
        ],
        [few(b.signed, 3), few(b.unsigned, 2)],
      ),
      talk(0),
      sort(
        "כיבוד או מורא?",
        "קידושין ל״א, יורה דעה ר״מ",
        [
          ["כיבוד", "mom"],
          ["מורא", "chair_dad"],
        ],
        [
          words([
            "מגישים שתייה",
            "מגישים אוכל",
            "עוזרים ללבוש מעיל",
            "מלווים אותם",
          ]),
          words([
            "לא קוראים להם בשמם",
            "לא יושבים במקומם",
            "לא סותרים אותם",
            "לא עומדים במקומם",
          ]),
        ],
      ),
      talk(3),
    ];
  }
  const missing = few(
    b.steps.map((_, i) => i),
    4,
  );
  const ladder = place(
    "ladder",
    "בנו סולם צדקה",
    "רמב״ם מתנות עניים י׳ ז׳–י״ד",
    b.steps.map((t, i) => tile(missing.includes(i) ? String(i + 1) : t)),
    missing.map((i) => move(tile(b.steps[i]), i)),
  );
  const sorts = [
    sort(
      "איזה דיבור זה?",
      "רמב״ם דעות ז׳, בבא מציעא נ״ח",
      plain(["לשון הרע", "רכילות", "אונאת דברים"]),
      b.harm.map((g) => words(g, 2)),
    ),
    sort(
      "בל תשחית: מה אסור?",
      "רמב״ם מלכים ו׳ ח׳–י׳. אסור להשחית לחינם",
      [
        ["אסור", "sign_bad"],
        ["מותר", "sign_ok"],
      ],
      [few(b.wasted, 3), few(b.used, 2)],
    ),
    sort(
      "מי חייב להחזיר?",
      "בבא מציעא כ״א ול׳, חושן משפט רס״א–רס״ג",
      [
        ["חייבים", "megaphone"],
        ["פטורים", "hand"],
      ],
      [
        few(b.signed, 2),
        [
          one(b.unsigned),
          ["נזרק בכוונה", "bin_green"],
          ["זקן, לא לפי כבודו", "grandpa"],
        ],
      ],
    ),
    sort(
      "לספר למורה?",
      "חפץ חיים כלל י׳. רק כדי למנוע נזק",
      [
        ["מספרים", "megaphone"],
        ["לא מספרים", "hush"],
      ],
      [
        words(["מציקים לילד", "ילד בסכנה", "מישהו רוצה להזיק", "מחרימים ילדה"]),
        words([
          "הוא קיבל ציון נמוך",
          "היא בכתה אתמול",
          "החדר שלו מבולגן",
          "הוא שכח כריך",
        ]),
      ],
    ),
    sort(
      "מי משלם?",
      "ארבעה שומרים, בבא מציעא ז׳ ח׳. הפטור נשבע",
      [
        ["משלם", "coin"],
        ["פטור", "hand"],
      ],
      [
        words(["שואל, נגנב", "שואל, אונס", "שומר שכר, אבד", "שוכר, נגנב"]),
        words(["שומר חינם, נגנב", "שומר שכר, אונס", "שומר חינם, אבד"], 2),
      ],
    ),
  ];
  return [ladder, ...few(sorts, 4)];
}

export function dealWords(id: string, level: Level, bank: WordBank): Round[] {
  switch (id) {
    case "OPPOSITES":
      return opposites(bank, level);
    case "SYNONYMS":
      return synonyms(bank, level);
    case "PLURALS":
      return plurals(bank, level);
    case "GENDER_NUMBERS":
      return gender(bank, level);
    case "WORD_ROOTS":
      return roots(bank, level);
    case "CREATION":
      return creation(bank, level);
    case "PRAYER_ORDER":
      return prayer(level);
    case "SHABBAT_HAVDALAH":
      return sabbath(level);
    case "SHABBAT_MELACHOT":
      return melachot(bank, level);
    case "BEIN_ADAM":
      return friends(bank, level);
    default:
      throw new Error(`Unexpected word lesson ${id}`);
  }
}
