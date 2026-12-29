import { type Page, expect, test } from "./test";

const board = (page: Page) => page.getByTestId("lulav-board");
const step = (page: Page, value: number) =>
  expect(board(page)).toHaveAttribute("data-step", String(value));
const orders = {
  ashkenaz: ["east", "south", "west", "north", "up", "down"],
  sepharad: ["south", "north", "east", "up", "down", "west"],
};
const keys = ["up", "east", "south", "down", "west", "north"];
const order = async (page: Page) =>
  orders[
    (await board(page).getAttribute("data-custom")) as keyof typeof orders
  ];

/** Pulls the species out and back without lifting the finger. */
async function shake(page: Page, way: string, times: number) {
  const box = (await page.getByTestId("lulav-bundle").boundingBox())!;
  const to = (await page.getByTestId(`lulav-way-${way}`).boundingBox())!;
  const stage = (await page.getByTestId("lulav-stage").boundingBox())!;
  const x = box.x + box.width / 2;
  const y = box.y + box.height / 2;
  const hands = [stage.x + stage.width * 0.522, stage.y + stage.height * 0.53];
  const dx = to.x + to.width / 2 - hands[0];
  const dy = to.y + to.height / 3 - hands[1];
  const far = (stage.width * 0.14) / Math.hypot(dx, dy);
  await page.mouse.move(x, y);
  await page.mouse.down();
  for (let i = 0; i < times; i++) {
    await page.mouse.move(x + dx * far, y + dy * far, { steps: 5 });
    await page.mouse.move(x, y, { steps: 5 });
  }
  await page.mouse.up();
}

test("Little children pull the species three times to every way that glows, in both customs", async ({
  page,
}) => {
  await page.setViewportSize({ width: 390, height: 844 });
  await page.goto("/game/lulav/");
  await page.getByTestId("difficulty-button").click();
  await page.getByTestId("level-stop-1").click();
  const seen: string[] = [];
  for (let round = 0; round < 2; round++) {
    await expect(board(page)).toBeVisible();
    seen.push((await board(page).getAttribute("data-custom"))!);
    const ways = await order(page);
    for (const [i, way] of ways.entries()) {
      await expect(page.getByTestId(`lulav-way-${way}`)).toHaveAttribute(
        "data-lit",
        "true",
      );
      if (i === 1) {
        await shake(page, ways[2], 1);
        await expect(page.getByTestId("feedback-footer")).toContainText(
          "נסו שוב",
        );
        await step(page, 1);
      }
      await shake(page, way, 3);
      await step(page, i + 1);
    }
    await page.getByTestId("advance-button").click();
  }
  expect(seen.sort()).toEqual(["ashkenaz", "sepharad"]);
});

test("Teens wave in Hallel from memory, and nothing moves at the Name", async ({
  page,
}) => {
  await page.setViewportSize({ width: 1100, height: 720 });
  await page.goto("/game/lulav/");
  await page.getByTestId("difficulty-button").click();
  await page.getByTestId("level-stop-3").click();
  await expect(page.getByTestId("lulav-name")).toBeVisible();
  const ways = await order(page);
  await expect(board(page).locator('[data-shown="true"]')).toHaveCount(0);
  const press = (way: string) =>
    page.keyboard.press(String(keys.indexOf(way) + 1));
  for (let i = 0; i < 3; i++) await press(ways[0]);
  await expect(page.getByTestId("lulav-name")).toHaveAttribute(
    "data-state",
    "now",
  );
  await press(ways[1]);
  await expect(board(page)).toHaveAttribute("data-waved", "0");
  await expect(page.getByTestId("lulav-name")).toHaveAttribute(
    "data-state",
    "done",
  );
  // The way glows after two mistakes in a row.
  await press(ways[3]);
  await press(ways[3]);
  await expect(page.getByTestId(`lulav-way-${ways[1]}`)).toHaveAttribute(
    "data-lit",
    "true",
  );
  for (const way of ways.slice(1))
    for (let i = 0; i < 3; i++)
      await page.getByTestId(`lulav-way-${way}`).click();
  await expect(page.getByTestId("advance-button")).toBeVisible();
});
