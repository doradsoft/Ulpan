import { test as base } from "@playwright/test";
import { addCoverage } from "./coverage";

export { expect, type Page } from "@playwright/test";

/** Playwright's test. With COVERAGE=1 it also records the site code that ran. */
export const test = base.extend<{ siteCoverage: undefined }>({
  siteCoverage: [
    async ({ page }, use) => {
      if (process.env.COVERAGE !== "1") {
        await use(undefined);
        return;
      }
      const start = () =>
        page.coverage.startJSCoverage({ resetOnNavigation: false });
      const save = async () =>
        addCoverage(await page.coverage.stopJSCoverage());
      // The browser forgets what a page ran once it opens another address.
      const { goto, reload } = page;
      page.goto = async (...args) => {
        await save();
        await start();
        return goto.apply(page, args);
      };
      page.reload = async (...args) => {
        await save();
        await start();
        return reload.apply(page, args);
      };
      await start();
      await use(undefined);
      await save();
    },
    { auto: true },
  ],
});
