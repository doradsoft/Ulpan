import { monitorSpeech } from "./speechMonitor";
import { type Page, expect, test } from "./test";

async function open(page: Page, id: string) {
  await page.goto(`/game/${id}/`);
  const board = page.getByTestId("words-board");
  await expect(board).toBeVisible();
  const sound = page.getByTestId("sound-toggle");
  if ((await sound.getAttribute("aria-pressed")) === "true")
    await sound.click();
  return board;
}

test("Creation accepts only today's items and the correct number of stamps", async ({
  page,
}) => {
  const board = await open(page, "creation");
  const action = (name: string) =>
    board.getByRole("button", { name, exact: true });
  const question = page.getByTestId("game-question");
  await action("שמש").click();
  await expect(page.getByTestId("feedback-footer")).toContainText("נסו שוב");
  await action("אור").click();
  await expect(question).toContainText("כי טוב");
  await action("סיימנו").click();
  await expect(action("כי טוב")).toBeEnabled();
  await action("כי טוב").click();
  await action("סיימנו").click();
  await page.getByTestId("advance-button").click();
  await action("רקיע").click();
  await action("סיימנו").click();
  await expect(page.getByTestId("feedback-footer")).toContainText(
    "בראשית א׳, ו׳",
  );
});

test("BIG explores the ten twilight lights before choosing to welcome Shabbat", async ({
  page,
}) => {
  const { trace, played } = await monitorSpeech(page);
  await page.setViewportSize({ width: 360, height: 780 });
  const board = await open(page, "creation");
  const hint = page.getByTestId("hint-button");
  const advance = page.getByTestId("advance-button");
  const sound = page.getByTestId("sound-toggle");
  const question = page.getByTestId("game-question");
  const footer = page.getByTestId("feedback-footer");
  const action = (name: string) =>
    board.getByRole("button", { name, exact: true });
  for (const [day, seals] of [1, 0, 2, 1, 1, 1].entries()) {
    // Follow the in-game hint through the randomly drawn tray.
    for (let i = 0; i < (day < 2 ? 1 : 3); i++) {
      await hint.click();
      await board.locator('[data-layout="creation"] button[data-hint]').click();
    }
    for (let i = 0; i < seals; i++) await action("כי טוב").click();
    await action("סיימנו").click();
    if (day < 5) await advance.click();
  }
  await expect(question).toHaveText("מה נברא בין השמשות?");
  await expect(footer).toContainText("אבות ה׳, ו׳");
  await expect(board.getByText("טוב מאד")).toBeVisible();
  const sky = board.getByRole("group", { name: "אורות בין השמשות" });
  const lights = sky.getByRole("button");
  const count = board.getByRole("status");
  const opinions = board.getByRole("button", { name: /^ויש אומרים/ });
  const welcome = action("לקראת שבת");
  await expect(lights).toHaveCount(10);
  const before = (await trace()).playback.length;
  await sound.click();
  await played(before + 1);
  await lights.first().press("Enter");
  await played(before + 3);
  const name = await lights.first().getAttribute("aria-label");
  const detail = await board.locator("button > strong + span").textContent();
  expect((await trace()).requests.slice(-2)).toEqual([
    { speaker: "noa", text: name },
    { speaker: "noa", text: detail },
  ]);
  await lights.first().click();
  await played(before + 5);
  await sound.click();
  await expect(count).toHaveText("גיליתם 1 מתוך 10");
  await hint.click();
  await expect(lights.nth(1)).toHaveAttribute("data-hint", "true");
  for (let i = 1; i < 9; i++) await lights.nth(i).click();
  await expect(count).toHaveText("גיליתם 9 מתוך 10");
  await expect(opinions).toHaveCount(0);
  await expect(welcome).toHaveCount(0);
  await expect(advance).toHaveCount(0);
  await page.setViewportSize({ width: 640, height: 360 });
  await lights.last().click();
  await expect(count).toHaveText("גיליתם 10 מתוך 10");
  await expect(lights.last()).toHaveAttribute("aria-pressed", "true");
  await expect(opinions).toHaveCount(2);
  await expect(hint).toHaveCount(0);
  await opinions.first().click();
  await opinions.last().click();
  await expect(advance).toHaveCount(0);
  await welcome.click();
  await expect(footer).toContainText("והנה טוב מאד");
  await advance.click();
  await expect(question).toHaveText("ביום השביעי נחים");
  await expect(sky).toHaveCount(0);
  await expect(footer).toContainText("וישבת", { timeout: 9000 });
});

test("An illustrated Shabbat table accepts a drag, preserves it after a mistake and checks the sequence", async ({
  page,
}) => {
  const board = await open(page, "shabbat_havdalah");
  await page.getByTestId("difficulty-button").click();
  await page.getByTestId("level-stop-1").click();
  const item = (name: string) =>
    board.locator("button:not([data-slot])").filter({ hasText: name });
  const spot = (name: string) =>
    board.locator(`[data-slot][aria-label="${name}"]`);
  await item("גביע").dragTo(spot("גביע"));
  await expect(item("גביע")).toHaveCount(0);
  await item("כיסוי חלות").click();
  await spot("שתי חלות").click();
  await expect(page.getByTestId("feedback-footer")).toContainText("נסו שוב");
  await expect(item("גביע")).toHaveCount(0);
  for (const name of ["שתי חלות", "כיסוי חלות", "נרות שבת"]) {
    await item(name).click();
    await spot(name).click();
  }
  await page.getByTestId("advance-button").click();
  await item("קידוש").click();
  await expect(page.getByTestId("feedback-footer")).toContainText("נסו שוב");
  for (const name of ["הדלקת נרות", "קידוש", "נטילת ידיים", "המוציא"])
    await item(name).click();
  await expect(page.getByTestId("advance-button")).toBeVisible();
});

test("A synonym bridge survives resizing and keyboard placement of each plank", async ({
  page,
}) => {
  await page.setViewportSize({ width: 360, height: 780 });
  const board = await open(page, "synonyms");
  for (let i = 0; i < 4; i++) {
    await page.getByTestId("hint-button").click();
    const choice = board.locator("button[data-hint]:not([data-slot])");
    await choice.press("Enter");
    if (i === 1) await page.setViewportSize({ width: 1024, height: 768 });
    await board.locator("button[data-hint][data-slot]").press("Enter");
  }
  await expect(page.getByTestId("advance-button")).toBeVisible();
});
