import { expect, test } from "./test";

test("Toddler math selects only available topics and Enter plays the remaining game", async ({
  page,
}) => {
  await page.setViewportSize({ width: 390, height: 844 });
  await page.goto("/");
  await page.getByTestId("age-0").click();
  await page.getByTestId("filter-categories").click();
  const dialog = page.getByRole("dialog", { name: "בחירת קטגוריות" });
  const math = dialog.getByRole("checkbox", { name: /^חשבון/ });
  const arithmetic = dialog.getByRole("checkbox", { name: /פעולות חשבון/ });
  const geometry = dialog.getByRole("checkbox", { name: /הנדסה/ });
  await expect(math).toHaveAccessibleName(/חשבון.*\(3\)/);
  await expect(dialog.getByRole("checkbox", { name: /שברים/ })).toBeDisabled();
  await expect(dialog.getByRole("checkbox", { name: /אלגברה/ })).toBeDisabled();
  await math.check();
  await expect(arithmetic).toBeChecked();
  await expect(geometry).toBeChecked();
  await arithmetic.uncheck();
  await expect(math).toBeChecked({ indeterminate: true });
  // Math is the first category. Folding it must preserve the partial selection.
  await dialog.getByRole("button", { name: "הסתרה" }).first().click();
  await expect(geometry).toBeHidden();
  await dialog.getByRole("button", { name: "פתיחה" }).click();
  await expect(geometry).toBeChecked();
  await page.getByTestId("filter-apply").click();

  const edit = page.getByRole("button", { name: /הנדסה.*לשינוי/ });
  await edit.click();
  await expect(math).toBeChecked({ indeterminate: true });
  await math.check();
  await expect(arithmetic).toBeChecked();
  await page.keyboard.press("Escape");
  await expect(dialog).toBeHidden();
  await expect(edit).toBeVisible();
  await expect(page.getByTestId(/^game-card-/)).toHaveCount(1);
  await expect(page.getByTestId("game-card-SHELF_SHAPES")).toBeVisible();
  await page.keyboard.press("Enter");
  await expect(page).toHaveURL(/\/game\/shelf_shapes\/$/);
  await page.getByTestId("difficulty-button").click();
  await expect(page.getByTestId("level-stop-0")).toBeChecked();
});

test("Topics keep catalog order and an incompatible age can be reset from the empty library", async ({
  page,
}) => {
  await page.goto("/");
  await page.getByTestId("filter-categories").click();
  const dialog = page.getByRole("dialog");
  const math = dialog.getByRole("checkbox", { name: /^חשבון/ });
  await math.check();
  await math.uncheck();
  await dialog.getByRole("checkbox", { name: /אלגברה/ }).check();
  await dialog.getByRole("checkbox", { name: /שברים/ }).check();
  await page.getByTestId("filter-apply").click();
  await expect(page.getByRole("heading", { level: 3 })).toHaveText([
    "שברים",
    "אלגברה",
  ]);

  await page.getByRole("button", { name: /לשינוי/ }).click();
  await dialog.getByRole("button", { name: "ניקוי הכל" }).click();
  await expect(dialog.getByRole("checkbox", { checked: true })).toHaveCount(0);
  await dialog.getByRole("button", { name: "ביטול" }).click();
  await page.getByTestId("age-0").click();
  await expect(page.getByTestId("empty-filters")).toBeVisible();
  await expect(page.getByTestId("play-random")).toBeDisabled();
  await page.getByRole("button", { name: "להצגת כל המשחקים" }).click();
  await expect(page.getByTestId("age-all")).toBeChecked();
  await expect(page.getByTestId("filter-categories")).not.toBeChecked();
  await expect(page.getByTestId("play-random")).toBeEnabled();
  await expect(page.getByTestId("game-card-ADDITION")).toBeVisible();
  await expect(page.getByTestId("series-card-FRACTIONS_JOURNEY")).toBeVisible();
});

test("Emergency stays in the safety series and opens directly from the service topics", async ({
  page,
}) => {
  await page.setViewportSize({ width: 390, height: 844 });
  await page.goto("/");
  await page
    .getByTestId("carousel-SAFETY")
    .getByTestId("series-card-DAILY_SAFETY")
    .click();
  await expect(page.getByTestId("series-item-EMERGENCY")).toHaveAttribute(
    "href",
    "/game/emergency/",
  );
  await page.getByTestId("series-back").click();

  const services = {
    IDF: "צה״ל",
    POLICE: "משטרה",
    MDA: "מד״א",
    FIRE_RESCUE: "כיבוי אש",
  };
  await page.getByTestId("filter-categories").click();
  const dialog = page.getByRole("dialog", { name: "בחירת קטגוריות" });
  for (const name of Object.values(services))
    await dialog.getByRole("checkbox", { name }).check();
  await expect(dialog.getByRole("checkbox", { name: /^יום-יום/ })).toBeChecked({
    indeterminate: true,
  });
  await page.getByTestId("filter-apply").click();
  await expect(page.getByRole("heading", { level: 3 })).toHaveText(
    Object.values(services),
  );
  for (const id of Object.keys(services)) {
    const row = page.getByTestId(`carousel-${id}`);
    await expect(row.getByTestId(/^game-card-/)).toHaveCount(
      id === "POLICE" ? 5 : 4,
    );
    const lessons = ["RANKS", "DEPOT"];
    if (id === "IDF" || id === "POLICE") lessons.push("UNITS");
    if (id !== "IDF") lessons.push("MAP");
    for (const lesson of lessons)
      await expect(row.getByTestId(`game-card-${id}_${lesson}`)).toHaveCount(1);
    await expect(row.getByTestId("game-card-EMERGENCY")).toHaveAttribute(
      "href",
      "/game/emergency/",
    );
  }
  await page.getByRole("button", { name: "חיפוש משחק" }).click();
  const search = page.getByRole("dialog", { name: "חיפוש משחק" });
  await search.getByRole("searchbox").fill("חירום");
  await expect(search.getByRole("link")).toHaveText(["חירום והצלה"]);
  await page.keyboard.press("Escape");
  await expect(search).toBeHidden();
  await page.getByTestId("age-1").click();
  await expect(page.getByTestId(/^game-card-/)).toHaveCount(11);
  await page.getByTestId("play-random").click();
  await expect(page).toHaveURL(
    /\/game\/(emergency|(idf|police|mda|fire_rescue)_depot|(police|mda|fire_rescue)_map)\/$/,
  );
  await expect(page.getByTestId("game-question")).toBeVisible();
});

test("Language choices stay distinct, and a parent can restore games from an empty age group", async ({
  page,
}) => {
  await page.goto("/");
  await page.getByTestId("filter-categories").click();
  const dialog = page.getByRole("dialog");
  await dialog.getByRole("checkbox", { name: /לימוד שפות/ }).check();
  const primary = dialog.getByRole("combobox", { name: /שפה ראשונה/ });
  const secondary = dialog.getByRole("combobox", { name: /שפה נוספת/ });
  await primary.selectOption("ערבית");
  await dialog.getByRole("button", { name: "הוספת אנגלית" }).click();
  await expect(secondary).toHaveValue("אנגלית");
  await primary.selectOption("אנגלית");
  await expect(secondary).toHaveValue("");
  await expect(secondary.locator('option[value="אנגלית"]')).toHaveCount(0);
  await secondary.selectOption("צרפתית");
  await page.getByTestId("filter-apply").click();
  await expect(page.getByRole("combobox", { name: /שפה נוספת/ })).toHaveValue(
    "צרפתית",
  );
  await page.getByTestId("age-0").click();
  await expect(page.getByTestId("play-random")).toBeDisabled();
  await expect(page.getByTestId("language-picker")).toBeVisible();
  await page.getByRole("button", { name: "להצגת כל המשחקים" }).click();
  await expect(page.getByRole("combobox", { name: /שפה נוספת/ })).toHaveValue(
    "",
  );
  await expect(page.getByTestId("game-card-LANG_DAILY").first()).toBeVisible();
  await expect(page.getByTestId("game-card-ADDITION")).toBeVisible();
});
