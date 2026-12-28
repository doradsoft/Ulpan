import { expect, test } from "./test";

test("Type a title without leaving Home and clear, cancel or go back without losing filters", async ({
  page,
}) => {
  await page.setViewportSize({ width: 280, height: 680 });
  await page.goto("/");
  await page.getByTestId("age-0").click();
  const open = page.getByRole("button", { name: "חיפוש משחק" });
  const panel = page.getByRole("dialog", { name: "חיפוש משחק" });
  const input = panel.getByRole("searchbox");
  const requests: string[] = [];
  page.on("request", (request) =>
    requests.push(request.url(), request.postData() ?? ""),
  );
  await open.click();
  await expect(input).toBeFocused();
  await input.fill("חִיבּוּר");
  await expect(
    panel.getByRole("link", { name: "חיבור", exact: true }),
  ).toBeVisible();
  await input.fill("מאזני שברים");
  await expect(panel.getByRole("status")).toHaveText("לא נמצאו משחקים");
  await input.fill("private-query-127");
  await input.press("Enter");
  await expect(input).toBeFocused();
  await expect(page).toHaveURL(/\/$/);
  expect(requests.join(" ")).not.toContain("private-query-127");
  await panel.getByRole("button", { name: "סגירת החיפוש" }).click();
  await expect(panel).toBeHidden();
  await open.click();
  await input.fill("ח");
  await input.press("Backspace");
  await expect(panel).toBeHidden();
  await open.click();
  await expect(input).toHaveValue("");
  await input.press("Escape");
  await expect(panel).toBeHidden();
  await open.click();
  await page.goBack();
  await expect(panel).toBeHidden();
  await expect(page.getByTestId("age-0")).toBeChecked();
});

test("A search result opens the individual game and returns to the original scroll and carousel", async ({
  page,
}) => {
  await page.setViewportSize({ width: 390, height: 844 });
  await page.emulateMedia({ reducedMotion: "reduce" });
  await page.goto("/");
  await page.getByTestId("age-2").click();
  const row = page.getByTestId("carousel-ARITHMETIC");
  const last = row.locator(".page-dot-btn").last();
  await last.click();
  await expect(last).toHaveAttribute("aria-current", "true");
  const open = page.getByRole("button", { name: "חיפוש משחק" });
  await open.focus();
  await page.evaluate(() => window.scrollTo(0, 180));
  const scroll = () => page.evaluate(() => window.scrollY);
  expect(await scroll()).toBe(180);
  await page.keyboard.press("Enter");
  const panel = page.getByRole("dialog", { name: "חיפוש משחק" });
  const input = panel.getByRole("searchbox");
  await input.fill("שברים");
  await expect(panel.getByRole("link")).toHaveCount(2);
  await input.fill("");
  await expect(panel).toBeHidden();
  await expect.poll(scroll).toBe(180);
  await expect(last).toHaveAttribute("aria-current", "true");
  await expect(open).toBeFocused();
  await page.keyboard.press("Enter");
  await input.fill("  מֹאזְנֵי    שְׁבָרִים  ");
  const result = panel.getByRole("link", { name: "מאזני שברים" });
  await expect(result.locator("img")).toHaveAttribute("src", /logo_scales/);
  await result.click();
  await expect(page).toHaveURL(/\/game\/scales\/$/);
  await page.getByTestId("game-home").click();
  await expect(panel).toBeHidden();
  await expect(page.getByTestId("age-2")).toBeChecked();
  await expect(last).toHaveAttribute("aria-current", "true");
  await expect.poll(scroll).toBe(180);
});
