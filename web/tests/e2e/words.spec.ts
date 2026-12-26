import { type Page, expect, test } from "@playwright/test";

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
