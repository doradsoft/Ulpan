import { expect, test } from "bun:test";
import { readFileSync } from "node:fs";
import manifest from "../../public/generated/asset-manifest.json";
import materials from "../../public/generated/data/materials.json";
import matter from "../../public/generated/data/matter.json";
import samples from "../../public/generated/data/samples.json";

test("every displayed symbol and formula has a described sample in the offline asset pack", () => {
  const symbols = new Set(
    [
      ...matter.blocks.flatMap((block) => block.elements),
      ...matter.materials,
      ...materials.MAGNETS.groups.flatMap((g) => g.items),
      ...materials.STATES.groups.flatMap((g) => g.items),
    ].map((item) => item.symbol),
  );
  expect(symbols.has("H₂O")).toBe(true);
  const index: Record<string, { image: string; description: string }> = samples;
  expect(Object.hasOwn(manifest, "data/samples.json")).toBe(true);
  for (const symbol of symbols) {
    expect(Object.hasOwn(index, symbol)).toBe(true);
    const { image, description } = index[symbol];
    expect(/[א-ת]/.test(description)).toBe(true);
    expect(/^samples\/[a-z0-9_-]+\.png$/.test(image)).toBe(true);
    expect(Object.hasOwn(manifest, image)).toBe(true);
    const png = readFileSync(`public/generated/${image}`);
    expect(png.subarray(1, 4).toString()).toBe("PNG");
    expect(png.readUInt32BE(16)).toEqual(png.readUInt32BE(20));
    expect(png.readUInt32BE(16)).toBeGreaterThanOrEqual(96);
    expect([4, 6].includes(png[25]) || png.includes("tRNS")).toBe(true);
  }
});
