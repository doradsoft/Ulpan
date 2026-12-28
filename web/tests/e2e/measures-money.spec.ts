import type { Locator } from "@playwright/test";
import { type Page, expect, test } from "./test";

const advance = (page: Page) => page.getByTestId("advance-button");
const question = (page: Page) => page.getByTestId("game-question");
const priceTag = (page: Page) =>
  page.locator("span").filter({ hasText: /^₪\d+$/ });
const button = (page: Page, name: string | RegExp) =>
  page.getByRole("button", { name, exact: true });

async function open(page: Page, game: string, level: number) {
  await page.emulateMedia({ reducedMotion: "reduce" });
  await page.goto(`/game/${game}/`);
  await expect(question(page)).toBeVisible();
  await page.getByTestId("sound-toggle").click();
  if (level !== 2) {
    await page.getByTestId("difficulty-button").click();
    await page.getByTestId(`level-stop-${level}`).click();
  }
}

async function retry(page: Page) {
  await expect(page.getByTestId("feedback-footer")).toContainText("נסו שוב");
  await expect(advance(page)).toHaveCount(0);
}

async function pressTimes(control: Locator, times: number) {
  for (let i = 0; i < times; i++) await control.click();
}

test("LITTLE can pour back an extra quarter cup and return an extra spoon before mixing", async ({
  page,
}) => {
  await open(page, "kitchen_measure", 1);
  await expect(page.getByText(/: חצי כוס/)).toBeVisible();
  await pressTimes(button(page, /מזיגה/), 3);
  await button(page, "בדיקת הכמות").click();
  await retry(page);
  await button(page, /ריקון/).click();
  await button(page, "בדיקת הכמות").click();
  await advance(page).click();

  const amounts = ["שתי", "שלוש", "ארבע", "חמש", "שש"];
  const recipe = await page.getByText(/: .* כפות/).innerText();
  const count = amounts.findIndex((amount) => recipe.includes(amount)) + 2;
  expect(count).toBeGreaterThanOrEqual(2);
  await pressTimes(button(page, /הוספת כף/), count + 1);
  await retry(page);
  await button(page, /החזרת כף/).click();
  await expect(
    page.getByText(`${amounts[count - 2]} כפות`, { exact: true }),
  ).toBeVisible();
  await button(page, "ערבוב ואישור").click();
  await expect(advance(page)).toBeVisible();
});

test("TEEN converts liters to milliliters and weighs just the ingredient after zeroing the bowl", async ({
  page,
}) => {
  await open(page, "kitchen_measure", 3);
  const recipe = await page
    .locator(".game-board-area")
    .getByText(/: .* ליטר/)
    .innerText();
  const ml = recipe.includes("שלושת רבעי")
    ? 750
    : recipe.includes("חצי")
      ? 500
      : 250;
  await pressTimes(button(page, /מזיגה/), ml / 50);
  await button(page, "בדיקת הכמות").click();
  await advance(page).click();

  const scale = page.getByText(/^תצוגת המשקל:/);
  const powder = await page.getByText(/^(קמח|סוכר|אורז): \d+\sגרם/).innerText();
  const grams = Number(powder.match(/\d+/)![0]);
  await expect(scale).toHaveText(/: [1-9]\d+ גרם/);
  await page.getByTestId("hint-button").click();
  await expect(scale).toContainText("הקערה שוקלת");
  await button(page, /איפוס משקל/).click();
  await expect(scale).toHaveText("תצוגת המשקל: 0 גרם");
  await pressTimes(button(page, "+ 50 גרם"), grams / 50 - 1);
  await button(page, "+ 100 גרם").click();
  await retry(page);
  await expect(scale).toHaveText(`תצוגת המשקל: ${grams + 50} גרם`);
  await button(page, "− 50 גרם").click();
  await expect(scale).toHaveText(`תצוגת המשקל: ${grams} גרם`);
  await expect(advance(page)).toBeVisible();
});

test("TEEN needs the exact ordered cut and sees equivalent units after a correct size match", async ({
  page,
}) => {
  await open(page, "length_measure", 3);
  const order = await page.getByText(/^הזמנת סרט באורך:/).innerText();
  const mm = Number(order.match(/(\d+)\s*מ״מ/)![1]);
  const cutter = page.getByRole("slider");
  await cutter.fill(String(mm - 1));
  await button(page, /גזירת הסרט/).click();
  await expect(advance(page)).toHaveCount(0);
  await cutter.press("ArrowRight");
  await expect(page.getByText(/^אורך הסרט:/)).toHaveText(
    `אורך הסרט: ${mm} מ״מ`,
  );
  await button(page, /גזירת הסרט/).click();
  await advance(page).click();

  await button(page, "12 מטרים").click();
  await button(page, "נמלה").click();
  await retry(page);
  await expect(button(page, "12 מטרים")).toBeEnabled();
  const pencil = await button(page, "עיפרון").isVisible();
  const door = await button(page, "דלת").isVisible();
  const sizes = [
    ["נמלה", "5 מ״מ", "0.5 ס״מ"],
    ["אוטובוס", "12 מטרים", "1,200 ס״מ"],
    pencil ? ["עיפרון", "180 מ״מ", "18 ס״מ"] : ["נעל", "270 מ״מ", "27 ס״מ"],
    door ? ["דלת", "200 ס״מ", "2 מטרים"] : ["פיל", "300 ס״מ", "3 מטרים"],
  ];
  for (const [object, tag, converted] of sizes) {
    await button(page, tag).click();
    const card = page.getByRole("button").filter({ hasText: object });
    await card.click();
    await expect(card).toBeDisabled();
    await expect(card).toContainText(`${tag} (${converted})`);
  }
  await expect(advance(page)).toBeVisible();
});

test("BABY earns a toy only with the exact coin and meets all four denominations", async ({
  page,
}) => {
  await open(page, "shekels", 0);
  await expect(question(page)).toHaveText("איזה מטבע מתאים למספר?");
  const prices = [];
  for (let i = 0; i < 4; i++) {
    const price = await priceTag(page).innerText();
    prices.push(price);
    const coins = button(page, /^₪\d+$/);
    await expect(coins).toHaveCount(Math.min(2 + i, 4));
    if (i === 0) {
      await coins.filter({ hasNotText: new RegExp(`^${price}$`) }).click();
      await retry(page);
    }
    await button(page, price).click();
    if (i < 3) await advance(page).click();
  }
  expect(prices.sort()).toEqual(["₪1", "₪10", "₪2", "₪5"]);
  await expect(advance(page)).toHaveText("משחק נוסף");
});

test("LITTLE can correct an overpayment and break a larger coin into shekels", async ({
  page,
}) => {
  await open(page, "shekels", 1);
  await expect(question(page)).toHaveText("שלמו בדיוק את המחיר");
  const price = Number((await priceTag(page).innerText()).slice(1));
  const ones = button(page, "₪1").last();
  const tray = page.getByTitle("החזרה לקופה");
  await pressTimes(ones, price - 1);
  await button(page, "₪2").click();
  await expect(tray.first().locator("../..")).toContainText(`₪${price + 1}`);
  await expect(advance(page)).toHaveCount(0);
  await tray.first().click();
  await expect(tray).toHaveCount(price - 1);
  await expect(tray.first()).toBeDisabled();
  await advance(page).click();
  await expect(question(page)).toHaveText("פרטו לכסף קטן");
  await expect(tray).toHaveCount(0);
  const amount = (
    await page.getByText("לפרוט:").locator("..").innerText()
  ).match(/₪(\d+)/)![1];
  await expect(button(page, `₪${amount}`)).toHaveCount(0);
  await pressTimes(ones, Number(amount));
  await expect(tray).toHaveCount(Number(amount));
  await expect(advance(page)).toBeVisible();
});

// The drawer follows the tray. Always take a new piece, even when the
// player already has one of that denomination in the tray.
async function pay(page: Page, amount: number) {
  let remaining = amount;
  for (const piece of [200, 100, 50, 20, 10, 5, 2, 1]) {
    await pressTimes(
      button(page, `₪${piece}`).last(),
      Math.floor(remaining / piece),
    );
    remaining %= piece;
  }
}

test("TEEN gives exact change in agorot and can correct an exact but wasteful payment", async ({
  page,
}) => {
  await open(page, "shekels", 3);
  await expect(question(page)).toHaveText("החזירו ללקוח עודף");
  await expect(page.getByText("הלקוח שילם:").locator("..")).toContainText(
    "₪10",
  );
  const price = await page.getByText(/^₪\d\.\d\d$/).innerText();
  const change = 1000 - Math.round(Number(price.slice(1)) * 100);
  await pay(page, Math.floor(change / 100));
  await pressTimes(
    button(page, "50 אג׳").last(),
    Math.floor((change % 100) / 50),
  );
  await expect(advance(page)).toHaveCount(0);
  await pressTimes(button(page, "10 אג׳").last(), (change % 50) / 10);
  await advance(page).click();

  await expect(question(page)).toHaveText("שלמו בכמה שפחות מטבעות ושטרות");
  const tag = await priceTag(page).innerText();
  const total = Number(tag.slice(1));
  const largest = total >= 100 ? 100 : 50;
  // Split the largest note into two fifties or two twenties and a ten.
  await pay(page, total - largest);
  const split = largest === 100 ? [50, 50] : [20, 20, 10];
  for (const note of split) await pay(page, note);
  await retry(page);
  for (const _ of split) await page.getByTitle("החזרה לקופה").last().click();
  await pay(page, largest);
  await expect(advance(page)).toBeVisible();
});

async function convert(page: Page, price: string) {
  const symbol = price[0];
  const units = symbol === "¥" ? 100 : 1;
  const row = page
    .getByText(`${symbol}${units}`, { exact: true })
    .locator("..");
  const rate = await row.getByText(/^₪/).innerText();
  return Math.round((Number(price.slice(1)) / units) * Number(rate.slice(1)));
}

async function counter(page: Page, story: RegExp) {
  const request = await page.getByText(story).innerText();
  const [, symbol, units] = request.match(/([$€])(\d+)/)!;
  const row = page.getByText(`${symbol}1`, { exact: true }).locator("..");
  const rates = await row.getByText(/^₪/).allInnerTexts();
  const [buy, sell] = rates.map((rate) =>
    Math.round(Number(rate.slice(1)) * Number(units)),
  );
  expect(sell).toBeGreaterThan(buy);
  return { buy, sell };
}

test("TEEN matches currency codes, compares converted prices and uses both sides of the exchange counter", async ({
  page,
}) => {
  await open(page, "currency", 3);
  await button(page, "USD").click();
  await button(page, "יפן").click();
  await retry(page);
  const countries = {
    USD: "ארצות הברית",
    EUR: "צרפת",
    GBP: "בריטניה",
    CHF: "שווייץ",
    JPY: "יפן",
    ILS: "ישראל",
  };
  for (const [code, country] of Object.entries(countries)) {
    await button(page, code).click();
    const card = page.getByRole("button", { name: country });
    await card.click();
    await expect(card).toBeDisabled();
    await expect(button(page, code)).toHaveCount(0);
  }
  await advance(page).click();
  const camera = await page.getByText(/^המחיר:/).innerText();
  await pay(page, await convert(page, camera.split(" ")[1]));
  await advance(page).click();

  const purchase = await counter(page, /^הלקוח קונה/);
  await pay(page, purchase.buy);
  await expect(page.getByText(/הדלפק מוכר לו/)).toBeVisible();
  await expect(advance(page)).toHaveCount(0);
  await pay(page, purchase.sell - purchase.buy);
  await advance(page).click();

  const shops = button(page, /חנות ב/);
  await expect(shops).toHaveCount(3);
  const offers = await Promise.all(
    (await shops.all()).map(async (shop) => {
      const tag = await shop.getByText(/^[$€¥]\d+$/).innerText();
      return { shop, cost: await convert(page, tag) };
    }),
  );
  offers.sort((a, b) => a.cost - b.cost);
  await offers[2].shop.click();
  await retry(page);
  for (const [index, { shop, cost }] of offers.entries()) {
    await shop.click();
    await expect(shop).toContainText(`(= ₪${cost})`);
    await expect(shop).toContainText(`#${index + 1}`);
  }
  await advance(page).click();

  const sale = await counter(page, /^הלקוח מוכר/);
  await pay(page, sale.buy);
  await advance(page).click();
  await expect(question(page)).toContainText("$100");
  const target = (await question(page).innerText()).match(/₪(\d+)/)![1];
  await button(page, "אישור השער").click();
  await retry(page);
  await page.getByTestId("hint-button").click();
  const hint = await page.getByText(/רמז: מכוונים/).innerText();
  expect(Number(hint.match(/₪([\d.]+)/)![1])).toBe(Number(target) / 100);
  await page.getByRole("slider").fill(target);
  await expect(page.getByText(`₪${target}`, { exact: true })).toBeVisible();
  await button(page, "אישור השער").click();
  await expect(advance(page)).toHaveText("משחק נוסף");
});

test("BIG shops within budget, saves short-lived food and spots the incorrect receipt line", async ({
  page,
}) => {
  await open(page, "smart_shopping", 2);
  const list = page.getByText(/^• /).first();
  const order = await list.innerText();
  if (order.includes("פסטה")) {
    await buyByWeight(page, order);
  } else {
    const cups = Number(order.match(/(\d+) יחידות/)![1]);
    await button(page, /יוגורט .*₪14/).click();
    await pressTimes(button(page, /יוגורט ₪4/), cups - 4);
  }
  await advance(page).click();

  const liters = Number((await list.innerText()).match(/(\d+) ליטר/)![1]);
  await pressTimes(button(page, /מיץ .*₪15/), liters / 2);
  await retry(page);
  await expect(page.getByText(/^בעגלה:/)).toHaveText(
    `בעגלה: ₪${(15 * liters) / 2}`,
  );
  await pressTimes(button(page, /מיץ .*✕/).first(), liters / 2);
  await pressTimes(button(page, /מיץ .*₪7/), liters);
  await expect(page.getByText(/^בעגלה:/)).toHaveText(`בעגלה: ₪${7 * liters}`);
  await advance(page).click();

  const days = ["ראשון", "שני", "שלישי", "רביעי"];
  const foods = button(page, /טוב עד/);
  await expect(foods).toHaveCount(days.length);
  const byExpiry = (await foods.allInnerTexts())
    .map((food) => {
      const [name, last] = food.split(/\s+טוב עד /);
      return { name, day: days.indexOf(last) };
    })
    .sort((a, b) => a.day - b.day);
  await button(page, new RegExp(byExpiry[0].name)).click();
  await button(page, "רביעי פנוי").click();
  await retry(page);
  await expect(foods).toHaveCount(days.length);
  for (const [index, food] of byExpiry.entries()) {
    expect(food.day).toBeGreaterThanOrEqual(index);
    await button(page, new RegExp(food.name)).click();
    await button(page, `${days[index]} פנוי`).click();
    await expect(button(page, `${days[index]} ${food.name}`)).toBeDisabled();
  }
  await advance(page).click();
  await buyByWeight(page, await page.getByText(/^• אורז/).innerText());
  await expect(advance(page)).toHaveCount(0);
  await pressTimes(button(page, /סבון ₪6/), 2);
  await advance(page).click();

  // Compare the receipt against the actual shelf tags. Either copy of
  // a duplicate charge should identify the double billing.
  const goods = await page
    .getByText("מה שבאמת קנינו:")
    .locator("..")
    .innerText();
  const tags = new Map(
    Array.from(goods.matchAll(/(\S+)\s+₪(\d+)/g), (m) => [m[1], m[2]] as const),
  );
  expect(tags.size).toBe(4);
  const lines = button(page, /₪/);
  const receipt = (await lines.allInnerTexts()).map((line) =>
    line.split(/\s+₪/),
  );
  const mistakes = receipt.map(([item, amount]) => {
    if (!tags.has(item)) return "את זה לא קנינו";
    if (tags.get(item) !== amount) return "המחיר לא נכון";
    return receipt.filter(([name]) => name === item).length > 1
      ? "חייבו פעמיים"
      : null;
  });
  await lines.nth(mistakes.indexOf(null)).click();
  await retry(page);
  const wrong = mistakes.findIndex(Boolean);
  expect(wrong).toBeGreaterThanOrEqual(0);
  await lines.nth(wrong).click();
  await expect(page.getByText(new RegExp(mistakes[wrong]!))).toBeVisible();
  await expect(advance(page)).toHaveText("משחק נוסף");
});

async function buyByWeight(page: Page, order: string) {
  const kg = Number(order.match(/([\d.]+) ק״ג/)![1]);
  await pressTimes(button(page, /\(1 ק״ג\).*₪/), Math.floor(kg));
  if (kg % 1) await button(page, /\(500 גרם\).*₪/).click();
}
