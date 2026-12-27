import { randomUUID } from "node:crypto";
import {
  existsSync,
  mkdirSync,
  readFileSync,
  readdirSync,
  rmSync,
  writeFileSync,
} from "node:fs";
import path from "node:path";
import { FlattenMap, eachMapping } from "@jridgewell/trace-mapping";

/** One script from Playwright's page.coverage.stopJSCoverage(). */
interface ScriptCoverage {
  url: string;
  source?: string;
  functions: {
    ranges: { startOffset: number; endOffset: number; count: number }[];
  }[];
}

/** Line numbers by module path from web/. */
type Lines = Map<string, Set<number>>;

// postbuild.mjs moves the source maps of a coverage build here.
const MAPS = path.join(".coverage", "maps");
const RAW = path.join(".coverage", "raw");
const REPORT = path.join(".coverage", "browser", "lcov.info");

const mappings = new Map<
  string,
  { file: string; line: number; row: number; column: number }[]
>();

/** Where each piece of a published script comes from in src/. */
function mapped(map: string) {
  let result = mappings.get(map);
  if (!result) {
    result = [];
    eachMapping(new FlattenMap(readFileSync(map, "utf8")), (piece) => {
      const file = /\[project\]\/(?:web\/)?(src\/.+\.tsx?)$/.exec(
        piece.source ?? "",
      )?.[1];
      if (file && piece.originalLine !== null) {
        result?.push({
          file,
          line: piece.originalLine,
          row: piece.generatedLine - 1,
          column: piece.generatedColumn,
        });
      }
    });
    mappings.set(map, result);
  }
  return result;
}

function add(lines: Lines, file: string, line: number) {
  const known = lines.get(file);
  if (known) known.add(line);
  else lines.set(file, new Set([line]));
}

/** Keep the lines that one test ran. A line counts if any part of it ran. */
export function addCoverage(entries: ScriptCoverage[]) {
  const hits: Lines = new Map();
  for (const { url, source, functions } of entries) {
    const map = path.join(MAPS, `${new URL(url).pathname}.map`);
    if (!source || !existsSync(map)) continue;
    // Inner ranges follow the ranges around them and refine them.
    const ran = new Uint8Array(source.length);
    for (const { ranges } of functions) {
      for (const { startOffset, endOffset, count } of ranges) {
        ran.fill(count ? 1 : 0, startOffset, endOffset);
      }
    }
    const rows = [0];
    for (let at = source.indexOf("\n"); at >= 0; ) {
      rows.push(at + 1);
      at = source.indexOf("\n", at + 1);
    }
    for (const { file, line, row, column } of mapped(map)) {
      if (ran[rows[row] + column]) add(hits, file, line);
    }
  }
  mkdirSync(RAW, { recursive: true });
  writeFileSync(
    path.join(RAW, `${randomUUID()}.json`),
    JSON.stringify([...hits].map(([file, lines]) => [file, [...lines]])),
  );
}

/** Combine the tests. Lines of modules that no test loaded count as missed. */
function writeReport() {
  const executable: Lines = new Map();
  for (const name of readdirSync(MAPS, { recursive: true, encoding: "utf8" })) {
    if (!name.endsWith(".js.map")) continue;
    for (const { file, line } of mapped(path.join(MAPS, name))) {
      add(executable, file, line);
    }
  }
  const hits: Lines = new Map();
  for (const name of readdirSync(RAW)) {
    const raw: [string, number[]][] = JSON.parse(
      readFileSync(path.join(RAW, name), "utf8"),
    );
    for (const [file, lines] of raw) {
      for (const line of lines) add(hits, file, line);
    }
  }
  const lcov: string[] = [];
  for (const [file, lines] of [...executable].sort()) {
    lcov.push(`SF:${file}`);
    for (const line of [...lines].sort((a, b) => a - b)) {
      lcov.push(`DA:${line},${hits.get(file)?.has(line) ? 1 : 0}`);
    }
    lcov.push("end_of_record");
  }
  mkdirSync(path.dirname(REPORT), { recursive: true });
  writeFileSync(REPORT, `${lcov.join("\n")}\n`);
}

/** Start from an empty record and write the line report after the last test. */
export default function setup() {
  if (process.env.COVERAGE !== "1") return;
  rmSync(RAW, { recursive: true, force: true });
  return writeReport;
}
