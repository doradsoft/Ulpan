import { type Page, expect, test } from "./test";

const open = async (page: Page) => {
  await page.goto("/game/hand_washing/");
  await expect(page.getByTestId("washing-board")).toBeVisible();
  await page.getByTestId("sound-toggle").click();
};
const counts = async (page: Page, right: number, left: number) => {
  await expect(page.getByTestId("hand-right")).toHaveAttribute(
    "data-count",
    String(right),
  );
  await expect(page.getByTestId("hand-left")).toHaveAttribute(
    "data-count",
    String(left),
  );
};
const ready = (page: Page, hand: string) =>
  expect(page.getByTestId(`hand-${hand}`)).toHaveAttribute("data-next", "true");

test("Wash by tapping, start again after the same hand twice, and finish with the keyboard", async ({
  page,
}) => {
  await page.setViewportSize({ width: 360, height: 740 });
  await open(page);
  const right = page.getByTestId("hand-right");
  const left = page.getByTestId("hand-left");
  const [r, l] = [await right.boundingBox(), await left.boundingBox()];
  expect(r!.x).toBeGreaterThan(l!.x);
  await ready(page, "right");
  await right.click();
  await counts(page, 1, 0);
  // A second tap while the water runs is not a mistake.
  await right.click();
  await counts(page, 1, 0);
  await ready(page, "left");
  await left.click();
  await counts(page, 1, 1);
  await ready(page, "right");
  await left.click();
  await counts(page, 0, 0);
  await expect(page.getByTestId("feedback-footer")).toContainText("נסו שוב");
  await ready(page, "right");
  for (const key of ["1", "2", "1", "2", "1", "2"]) {
    await ready(page, key === "1" ? "right" : "left");
    await page.keyboard.press(key);
  }
  await expect(page.getByTestId("advance-button")).toBeVisible();
  await page.getByTestId("advance-button").click();
  await expect(page.getByTestId("game-progress")).toContainText("2 מתוך 3");
  await counts(page, 0, 0);
});

test("One drag from hand to hand washes both, and the same hand again starts over", async ({
  page,
}) => {
  await page.setViewportSize({ width: 1280, height: 800 });
  await open(page);
  const board = (await page
    .getByTestId("washing-board")
    .locator("svg")
    .boundingBox())!;
  const to = (x: number, y = 110) =>
    page.mouse.move(
      board.x + (x / 400) * board.width,
      board.y + (y / 440) * board.height,
      { steps: 6 },
    );
  await to(200, 74);
  await page.mouse.down();
  await to(290);
  await counts(page, 1, 0);
  // The cup reaches the other hand while the water still runs, and waits there.
  await to(110);
  await counts(page, 1, 1);
  await to(290);
  await counts(page, 2, 1);
  await ready(page, "left");
  await to(235);
  await to(290);
  await counts(page, 2, 1);
  await to(200);
  await to(290);
  await counts(page, 0, 0);
  await page.mouse.up();
  for (const [i, x] of [290, 110, 290, 110, 290, 110].entries()) {
    await ready(page, i % 2 ? "left" : "right");
    await to(200, 74);
    await page.mouse.down();
    await to(x);
    await page.mouse.up();
  }
  await expect(page.getByTestId("advance-button")).toBeVisible();
});
