import { readFileSync } from "node:fs";
import type { CrosswordData } from "../../src/games/engines/arrowCrossword";
import { type Page, expect, test } from "./test";

const bank: CrosswordData = JSON.parse(
  readFileSync("public/generated/data/arrow_crossword.json", "utf8"),
);
const answers = new Map(
  bank.boards.flatMap((b) => b.entries.map((e) => [e.clue, e.word] as const)),
);

async function open(page: Page, level: 2 | 3) {
  await page.emulateMedia({ reducedMotion: "reduce" });
  await page.goto("/game/arrow_crossword/");
  const game = page.getByTestId("arrow-crossword");
  await expect(game).toBeVisible();
  const sound = page.getByTestId("sound-toggle");
  if ((await sound.getAttribute("aria-pressed")) === "true")
    await sound.click();
  const clues = game.locator("[data-clue]");
  if ((await clues.count()) !== level * 2) {
    await page.getByTestId("difficulty-button").click();
    await page.getByTestId(`level-stop-${level}`).click();
  }
  await expect(clues).toHaveCount(level * 2);
  await expect(clues.locator("svg")).toHaveCount(level * 2);
  return game;
}

test("Solve a picture crossword from its displayed clues using native Hebrew input", async ({
  page,
}) => {
  const game = await open(page, 2);
  const clues = game.locator("[data-clue]");
  await expect
    .poll(() =>
      clues
        .locator("img")
        .evaluateAll(
          (nodes) =>
            nodes.filter((n) => (n as HTMLImageElement).naturalWidth > 0)
              .length,
        ),
    )
    .toBe(4);
  const active = game.getByTestId("active-clue").locator("strong");
  const input = game.getByTestId("crossword-input");
  await expect(input).toHaveAttribute("lang", "he");
  for (let i = 0; i < 4; i++) {
    const clue = clues.nth(i);
    if (await clue.getAttribute("data-done")) continue;
    await clue.click();
    const definition = await active.innerText();
    const word = answers.get(definition)!;
    await expect(game.locator("[data-word]")).toHaveCount(word.length);
    if (i === 0) {
      const start = Number(await clue.getAttribute("data-clue"));
      const stride = (await clue.getAttribute("data-down")) === "true" ? 6 : -1;
      const selected = game.locator("[data-selected]");
      await expect(selected).toHaveAttribute(
        "data-cell",
        String(start + stride),
      );
      await input.click();
      await page.keyboard.insertText(word[0]);
      await expect(selected).toHaveAttribute(
        "data-cell",
        String(start + 2 * stride),
      );
      await page.keyboard.press("Backspace");
      await expect(selected).toHaveAttribute(
        "data-cell",
        String(start + stride),
      );
      await expect(selected).toHaveText("");
    }
    await input.fill(word);
    await expect(clue).toHaveAttribute("data-done", "true");
  }
  await expect(game.locator('[data-correct="false"]')).toHaveCount(0);
  await expect(game.getByRole("status")).toContainText("4 מתוך 4");
  await page.getByTestId("advance-button").click();
  await expect(page.getByTestId("game-progress")).toContainText("2 מתוך 3");
});

test.describe("Touch", () => {
  test.use({ hasTouch: true, viewport: { width: 390, height: 844 } });
  test("TEEN keeps six written clues and their arrows inside the grid, and can edit the same square from both directions", async ({
    page,
  }) => {
    const game = await open(page, 3);
    const grid = game.getByTestId("crossword-grid");
    const clues = grid.locator("[data-clue]");
    await expect(clues.locator("img")).toHaveCount(0);
    await expect(clues.locator("span")).toHaveCount(6);
    const fits = await grid.evaluate((node) => {
      const r = node.getBoundingClientRect();
      const children = Array.from(
        node.querySelectorAll("[data-clue] span,[data-clue] svg"),
      );
      return (
        document.documentElement.scrollWidth <= innerWidth &&
        r.left >= 0 &&
        r.right <= innerWidth &&
        children.every((child) => {
          const rect = child.getBoundingClientRect();
          const bounds = child.parentElement!.getBoundingClientRect();
          return (
            rect.top >= bounds.top - 1 &&
            rect.bottom <= bounds.bottom + 1 &&
            rect.left >= bounds.left - 1 &&
            rect.right <= bounds.right + 1
          );
        })
      );
    });
    expect(fits).toBe(true);
    const crossing = game.locator("[data-crossing]").first();
    const heading = game.getByTestId("active-clue").locator("strong");
    await crossing.tap();
    const first = await heading.innerText();
    await crossing.tap();
    await expect(heading).not.toHaveText(first);
    await expect(crossing).toHaveAttribute("data-selected", "true");
    await page.getByTestId("hint-button").tap();
    await expect(crossing).toHaveAttribute("data-hint", "true");
    const letter = await crossing.innerText();
    await expect(crossing).toHaveText("", { timeout: 6500 });
    const key = (ch: string) => game.locator(`[data-key="${ch}"]`);
    await key(letter === "א" ? "ב" : "א").tap();
    await expect(crossing).toHaveAttribute("data-correct", "false");
    await game.getByRole("button", { name: "מחיקה" }).tap();
    await expect(crossing).toHaveText("");
    await key(letter).tap();
    await expect(crossing).toHaveAttribute("data-correct", "true");
    await crossing.tap();
    await crossing.tap();
    await expect(heading).toHaveText(first);
    await expect(crossing).toHaveText(letter);
  });
});
