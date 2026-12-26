import { type Page, expect, test } from "@playwright/test";

async function open(page: Page, id: string, level = 2) {
  await page.setViewportSize({ width: 390, height: 844 });
  await page.goto(`/game/${id}/`);
  const board = page.getByTestId("mitzvot-board");
  await expect(board).toBeVisible();
  const sound = page.getByTestId("sound-toggle");
  if ((await sound.getAttribute("aria-pressed")) === "true")
    await sound.click();
  if (level !== 2) {
    await page.getByTestId("difficulty-button").click();
    await page.getByTestId(`level-stop-${level}`).click();
  }
  await expect(page.getByTestId("hint-button")).toBeVisible();
  return board;
}
const completed = (page: Page) =>
  expect(page.getByTestId("advance-button")).toBeVisible();
const retry = (page: Page) =>
  expect(page.getByTestId("feedback-footer")).toContainText("נסו שוב");

test("Mezuzah uses the entering child's right, which flips for the indoor view", async ({
  page,
}) => {
  const b = await open(page, "mezuzah");
  const right = b.getByLabel("ימין השליש העליון");
  const left = b.getByLabel("שמאל השליש העליון");
  await right.click();
  await retry(page);
  await b.getByRole("button", { name: "מזוזה", exact: true }).dragTo(left);
  await completed(page);
  await page.getByTestId("difficulty-button").click();
  await page.getByTestId("level-stop-1").click();
  await left.click();
  await retry(page);
  await right.click();
  await completed(page);
});

test("Tzitzit needs four corners and the tassels survive resizing", async ({
  page,
}) => {
  const b = await open(page, "tzitzit", 1);
  await b.getByLabel("טלית קטן · פינה 1").click();
  await page.setViewportSize({ width: 850, height: 700 });
  for (const i of [2, 3, 4]) await b.getByLabel(`טלית קטן · פינה ${i}`).click();
  await completed(page);
});

test("Tefillin uses the weak upper arm, seven forearm turns, the hairline and three hand turns", async ({
  page,
}) => {
  const b = await open(page, "tefillin");
  await b.getByText("של יד", { exact: true }).click();
  await b.getByLabel("הזרוע שכותבת").click();
  await retry(page);
  await b.getByLabel("הזרוע השנייה").click();
  for (let i = 0; i < 7; i++)
    await b.getByRole("button", { name: /שבע כריכות/ }).click();
  await b.getByText("מה נשמע?").click();
  await retry(page);
  await b.getByText("של ראש").click();
  await b.getByLabel("שיער").click();
  for (let i = 0; i < 3; i++)
    await b.getByRole("button", { name: /כורכים על כף היד/ }).click();
  await completed(page);
});

test("After blessing accepts either order in a shared booklet and keeps a correct entry after a miss", async ({
  page,
}) => {
  const b = await open(page, "after_blessing");
  await b.getByRole("button", { name: "על הגפן" }).click();
  await b.getByRole("button", { name: "ברכת המזון" }).click();
  await retry(page);
  await expect(b.getByRole("button", { name: "על הגפן" })).toBeDisabled();
  await b.getByRole("button", { name: "על המחיה" }).click();
  await completed(page);
});

test("Kitchen accepts equivalent packages in either order, by drag or tap", async ({
  page,
}) => {
  const b = await open(page, "kosher_kitchen");
  const bin = (i: number) => b.locator(`[data-drop="${i}"]`);
  await b.getByText("כשר חלבי", { exact: true }).dragTo(bin(1));
  await b.getByText("בחזקת חלבי").click();
  await bin(1).click();
  await b.getByText("כשר בשרי").click();
  await bin(0).click();
  for (let i = 0; i < 2; i++) {
    await b
      .getByRole("button", { name: "כשר פרווה", disabled: false })
      .first()
      .click();
    await bin(2).click();
  }
  await completed(page);
});

test("Kosher signs require an observed missing sign before ruling on a one-sign animal", async ({
  page,
}) => {
  const b = await open(page, "kosher_signs");
  const stamp = b.getByRole("button", { name: "לא כשר" });
  await stamp.click();
  await retry(page);
  await b.getByLabel("פרסה שסועה", { exact: true }).click();
  await b.getByLabel("מעלה גרה", { exact: true }).click();
  await stamp.click();
  await completed(page);
});

test("The shemittah wheel distinguishes the years of the second and poor tithes", async ({
  page,
}) => {
  const b = await open(page, "terumot");
  for (const [label, years] of [
    ["מעשר שני", [0, 1, 3, 4]],
    ["מעשר עני", [2, 5]],
    ["שמיטה · הפקר", [6]],
  ] as const) {
    await b.getByText(label, { exact: true }).click();
    for (const y of years) await b.locator(`[data-drop="${y}"]`).click();
  }
  await completed(page);
});

test("Hanukkiah counts candles before taking the shamash and accepts lighting towards the left", async ({
  page,
}) => {
  const b = await open(page, "hanukkiah", 1);
  const night =
    ["לילה שני", "לילה שלישי", "לילה רביעי"].indexOf(
      await b.locator("strong").first().innerText(),
    ) + 2;
  expect(night).toBeGreaterThanOrEqual(2);
  const cup = (i: number) => b.locator(`[data-cup="${i}"] button`);
  const shamash = b.getByText("שמש", { exact: true });
  await shamash.click();
  await retry(page);
  for (let i = 7; i >= 8 - night; i--) await cup(i).click();
  await shamash.click();
  await cup(7).click();
  await expect(b.getByRole("status")).toHaveText("מתחילים מהנר החדש");
  for (let i = 8 - night; i < 8; i++) await cup(i).click();
  await completed(page);
});
