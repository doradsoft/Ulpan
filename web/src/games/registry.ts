import { languageCards } from "@/core/languages";

export type EngineFamily =
  | "language"
  | "adventure"
  | "quiz"
  | "lineMatching"
  | "sequences"
  | "dropClassification"
  | "continents"
  | "patterns"
  | "numberLogic"
  | "storyProblems"
  | "additionFractions"
  | "articulation"
  | "paintSizeTemp"
  | "sacredTimelines"
  | "placementElements"
  | "memory"
  | "typing"
  | "logicGates"
  | "shelvesCircuitSanctity"
  | "visualToursAnatomyPaintings"
  | "hebrewSuite"
  | "clocksMeasuresMoney"
  | "puzzlesMazesBoards"
  | "mitzvot"
  | "world"
  | "shofar"
  | "lightSequence"
  | "lulav"
  | "osehShalom"
  | "handWashing"
  | "blockModels"
  | "tangram"
  | "slidingPicture"
  | "parking"
  | "warehouse"
  | "services"
  | "serviceMap"
  | "colorPaths"
  | "wordSearch"
  | "arrowCrossword"
  | "sumPyramid"
  | "magicTriangle"
  | "wordsAndOrder"
  | "listening";

export const GAME_ENGINE_REGISTRY: Record<string, EngineFamily> = {
  ...Object.fromEntries(
    Array.from(
      languageCards,
      ([id, pack]) =>
        [
          id,
          pack.adventures && Object.values(pack.adventures).includes(id)
            ? "adventure"
            : "language",
        ] as const,
    ),
  ),

  // 1. Quiz Engine (6)
  WORD_RELATIONS: "quiz",
  COMPLETE_SENTENCE: "quiz",
  NEXT_SENTENCE: "quiz",
  PASSAGES: "quiz",
  DOT_PUZZLES: "quiz",
  CAPITALS: "quiz",

  // 2. Line Matching Engine (9)
  GATES: "lineMatching",
  BLESSINGS: "lineMatching",
  FRAGRANCE: "lineMatching",
  FRACTIONS: "lineMatching",
  NUMBERS: "lineMatching",
  COLORS: "lineMatching",
  TRIANGLES: "lineMatching",
  ANGLES: "lineMatching",
  NIQQUD_NAMES: "lineMatching",

  // 3. Sequences Engine (2)
  SYMBOL_SERIES: "sequences",
  ARITHMETIC_SERIES: "sequences",

  // 4. Drop & Classification Engine (10)
  PLATES: "dropClassification",
  ARK: "dropClassification",
  ROLES: "dropClassification",
  HORMONES: "dropClassification",
  STATES: "dropClassification",
  MAGNETS: "dropClassification",
  DOMAINS: "dropClassification",
  KINGDOMS: "dropClassification",
  PHYLA: "dropClassification",
  CLASSES: "dropClassification",

  // 5. Continents (1)
  CONTINENTS: "continents",

  // 6. Visual Reasoning Patterns (6)
  ODD_ONE: "patterns",
  MOTION_PATTERNS: "patterns",
  VISUAL_MATRIX: "patterns",
  SHAPE_ANALOGY: "patterns",
  PATTERN_PATCH: "patterns",
  PAPER_FOLDING: "patterns",

  // 7. Number Logic (4)
  NUMBER_FIGURES: "numberLogic",
  PICTURE_EQUATIONS: "numberLogic",
  HIDDEN_DIGIT: "numberLogic",
  INEQUALITIES: "numberLogic",

  // 8. Story Problems (3)
  WORD_PROBLEMS: "storyProblems",
  TRAVEL: "storyProblems",
  ELECTRIC_POWER: "storyProblems",

  // 9. Addition & Fractions Bespoke (4)
  ADDITION: "additionFractions",
  SLICES: "additionFractions",
  BASKET: "additionFractions",
  SCALES: "additionFractions",

  // 10. Articulation (1)
  ARTICULATION: "articulation",

  // 11. Paint Mixing, Animal Size Compare & Thermal States (3)
  MIX_COLORS: "paintSizeTemp",
  SIZE_COMPARE: "paintSizeTemp",
  TEMPERATURE: "paintSizeTemp",

  // 12. Sacred Regions, Tribal Banners & Rabbinic Timelines (4)
  CAMPS: "sacredTimelines",
  TRIBES: "sacredTimelines",
  FIRST_ZION: "sacredTimelines",
  CHIEF_RABBIS: "sacredTimelines",

  // 13. Periodic Table Elements, Refuge Cities & Compass (3)
  ELEMENTS: "placementElements",
  REFUGE: "placementElements",
  COMPASS: "placementElements",

  // 14. Memory (1–4 local multiplayer) (1)
  MEMORY: "memory",

  // 15. Hebrew Typing with Prefix Lock (1)
  TYPING: "typing",

  // 16. Digital Logic Gates Simulation (1)
  LOGIC_GATES: "logicGates",

  // 17. Moving Shelves, Mark Angles, Circuit & Sanctity (10)
  SHELF_NUMBERS: "shelvesCircuitSanctity",
  SHELF_COLORS: "shelvesCircuitSanctity",
  SHELF_SHAPES: "shelvesCircuitSanctity",
  SHELF_ADD: "shelvesCircuitSanctity",
  SHELF_SUBTRACT: "shelvesCircuitSanctity",
  SHELF_MULTIPLY: "shelvesCircuitSanctity",
  SHELF_POWER: "shelvesCircuitSanctity",
  MARK_ANGLES: "shelvesCircuitSanctity",
  CIRCUIT: "shelvesCircuitSanctity",
  SANCTITY: "shelvesCircuitSanctity",
  JUDEA_SAMARIA_MAP: "serviceMap",

  // 18. Tours, Paintings, Jigsaw, Silhouettes & Anatomy Cutouts (11)
  TOUR: "visualToursAnatomyPaintings",
  TEMPLE: "visualToursAnatomyPaintings",
  DIFFERENCE: "visualToursAnatomyPaintings",
  HIDDEN: "visualToursAnatomyPaintings",
  JIGSAW: "visualToursAnatomyPaintings",
  ANIMAL_SILHOUETTES: "visualToursAnatomyPaintings",
  CIRCULATION: "visualToursAnatomyPaintings",
  DIGESTION: "visualToursAnatomyPaintings",
  NERVES: "visualToursAnatomyPaintings",
  RESPIRATION: "visualToursAnatomyPaintings",
  SKELETON: "visualToursAnatomyPaintings",

  // 19. Hebrew Writing, Niqqud, Cursive, Phonemes, Rhymes & Cipher (7)
  TRACE: "hebrewSuite",
  NIQQUD_DRAW: "hebrewSuite",
  NIQQUD_WORDS: "hebrewSuite",
  CURSIVE_MATCH: "hebrewSuite",
  PHONEMES: "hebrewSuite",
  RHYMES: "hebrewSuite",
  CIPHER: "hebrewSuite",

  // 20. Clocks, Durations, Measures, Money, Shopping, Currency & Hebrew Calendar (10)
  CLOCK: "clocksMeasuresMoney",
  DIGITAL_CLOCK: "clocksMeasuresMoney",
  DIGITAL_DURATION: "clocksMeasuresMoney",
  ANALOG_DURATION: "clocksMeasuresMoney",
  LENGTH_MEASURE: "clocksMeasuresMoney",
  KITCHEN_MEASURE: "clocksMeasuresMoney",
  SHEKELS: "clocksMeasuresMoney",
  SMART_SHOPPING: "clocksMeasuresMoney",
  CURRENCY: "clocksMeasuresMoney",
  LIGHT_SEQUENCE: "lightSequence",
  BLOCK_MODELS: "blockModels",
  TANGRAM: "tangram",
  SLIDING_PICTURE: "slidingPicture",
  PARKING: "parking",
  WAREHOUSE: "warehouse",
  COLOR_PATHS: "colorPaths",
  WORD_SEARCH: "wordSearch",
  ARROW_CROSSWORD: "arrowCrossword",
  SUM_PYRAMID: "sumPyramid",
  MAGIC_TRIANGLE: "magicTriangle",
  HEBREW_CALENDAR: "clocksMeasuresMoney",

  // 21. Puzzles, Mazes, Chess, Checkers, Peg Solitaire & Sudoku (12)
  DIRECTION_ODD: "puzzlesMazesBoards",
  RIVER_CROSSING: "puzzlesMazesBoards",
  TOWER_OF_HANOI: "puzzlesMazesBoards",
  MAGIC_SQUARES: "puzzlesMazesBoards",
  MATCHSTICKS: "puzzlesMazesBoards",
  SYMMETRY: "puzzlesMazesBoards",
  MAZE: "puzzlesMazesBoards",
  GYRO_MAZE: "puzzlesMazesBoards",
  CHESS: "puzzlesMazesBoards",
  CHECKERS: "puzzlesMazesBoards",
  PEG_SOLITAIRE: "puzzlesMazesBoards",
  SUDOKU: "puzzlesMazesBoards",

  ANIMAL_DIET: "world",
  ANIMAL_HOMES: "world",
  RECYCLING: "world",
  ROAD_SAFETY: "world",
  EMERGENCY: "world",
  IDF_RANKS: "services",
  IDF_UNITS: "services",
  IDF_DEPOT: "services",
  POLICE_RANKS: "services",
  POLICE_UNITS: "services",
  POLICE_MAP: "serviceMap",
  POLICE_DEPOT: "services",
  MDA_RANKS: "services",
  MDA_MAP: "serviceMap",
  MDA_DEPOT: "services",
  FIRE_RESCUE_RANKS: "services",
  FIRE_RESCUE_UNITS: "services",
  FIRE_RESCUE_MAP: "serviceMap",
  FIRE_RESCUE_DEPOT: "services",
  WEATHER: "world",
  MOON_PHASES: "world",
  EMOTIONS: "world",
  FACE_PARTS: "world",
  WEEKDAYS: "world",

  MEZUZAH: "mitzvot",
  TZITZIT: "mitzvot",
  TEFILLIN: "mitzvot",
  AFTER_BLESSING: "mitzvot",
  KOSHER_KITCHEN: "mitzvot",
  KOSHER_SIGNS: "mitzvot",
  TERUMOT: "mitzvot",
  HANUKKIAH: "mitzvot",
  SHOFAR: "shofar",

  OPPOSITES: "wordsAndOrder",
  SYNONYMS: "wordsAndOrder",
  PLURALS: "wordsAndOrder",
  GENDER_NUMBERS: "wordsAndOrder",
  WORD_ROOTS: "wordsAndOrder",
  CREATION: "wordsAndOrder",
  LULAV: "lulav",
  PRAYER_ORDER: "wordsAndOrder",
  OSEH_SHALOM: "osehShalom",
  SHABBAT_HAVDALAH: "wordsAndOrder",
  SHABBAT_MELACHOT: "wordsAndOrder",
  BEIN_ADAM: "wordsAndOrder",
  HAND_WASHING: "handWashing",

  HAMAN: "listening",
  SEA_LAND: "listening",
};

export const IMPLEMENTED_GAME_IDS = new Set<string>(
  Object.keys(GAME_ENGINE_REGISTRY),
);
