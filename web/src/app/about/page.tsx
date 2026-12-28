import { JsonLd } from "@/components/JsonLd";
import {
  APP_STORE_URL,
  PLAY_URL,
  gameCategory,
  gamePath,
  pageMetadata,
  siteJsonLd,
} from "@/core/seo";
import { getServerCatalog, getSiteDescription } from "@/core/serverData";
import { IMPLEMENTED_GAME_IDS } from "@/games/registry";
import Link from "next/link";

export const metadata = pageMetadata({
  title: "על אולפן: משחקי למידה בעברית, לפי נושא וגיל",
  description:
    "מה זה אולפן, לאילו גילים הוא מתאים, מה לומדים בו ואיפה משחקים. כל המשחקים לפי נושא: עברית, חשבון, תורה, אנגלית, מדעים ועוד.",
  path: "/about/",
});

export default function AboutPage() {
  const catalog = getServerCatalog();
  const cards = catalog.cards.filter((c) => IMPLEMENTED_GAME_IDS.has(c.id));
  const categories = [...new Set(catalog.topics.map((t) => t.category))];
  return (
    <main className="home-container about-page selectable-prose">
      <JsonLd data={siteJsonLd(getSiteDescription())} />
      <header>
        <img src="/generated/art/ulpan.webp" alt="" width={56} height={56} />
        <h1>על אולפן</h1>
        <Link href="/" className="chip-btn">
          למשחקים
        </Link>
      </header>
      <p>{getSiteDescription()}</p>

      <h2>לאילו גילים אולפן מתאים?</h2>
      <p>
        לכל משחק יש רמת קושי אחת או יותר. הגילים הם המלצה בלבד, ואפשר להחליף רמה
        גם באמצע המשחק.
      </p>
      <ul>
        {catalog.ages.map((age) => (
          <li key={age.label}>
            <strong>{age.label}</strong>: {age.description}
          </li>
        ))}
      </ul>

      <h2>איך לומדים?</h2>
      <p>
        השאלות מוקראות בקול, ואפשר לשמוע אותן שוב בלחיצה. הילדים גוררים, מחברים,
        כותבים ומסדרים, ובחלק מהמשחקים אפשר לבקש רמז. בכל משחק יש כפתור ״לימוד״
        עם הסבר קצר ותמונות, ובמשחקי התורה גם ציטוט המקורות. ב״מעגל השנה״ מוצאים
        משחקים שמתאימים לתאריך העברי ולפרשת השבוע בארץ ישראל.
      </p>

      <h2>כמה זה עולה?</h2>
      <p>אולפן פועל ללא תשלום, בלי הרשמה, בלי פרסומות ובלי רכישות.</p>

      <h2>איפה משחקים?</h2>
      <ul>
        <li>
          <Link href="/">בדפדפן</Link>, במחשב, בטאבלט ובטלפון
        </li>
        <li>
          <a href={PLAY_URL}>Google Play</a>, לאנדרואיד 8 ומעלה ולמחשב
        </li>
        <li>
          <a href={APP_STORE_URL}>App Store</a>, לאייפון ולאייפד עם iOS 17 ומעלה
        </li>
      </ul>
      <p>
        האפליקציות זמינות בישראל ופועלות גם בלי חיבור לאינטרנט. באתר אפשר לשמור
        את המשחקים מראש ולשחק בהם אחר כך בלי חיבור.
      </p>

      <h2>מה עם פרטיות?</h2>
      <p>
        אין חשבון משתמש, ואולפן אינו אוסף שם, כתובת או מיקום מדויק. נשלחים רק
        נתוני שימוש אנונימיים. הפירוט נמצא ב
        <Link href="/privacy/">מדיניות הפרטיות ותנאי השימוש</Link>.
      </p>

      <h2>מי מפתח את אולפן?</h2>
      <p>
        <a href="https://dorad.fyi/">DoradSoft</a>. הקוד פתוח לעיון ב־
        <a href="https://github.com/doradsoft/Ulpan">GitHub</a>, ומקורות האיורים
        והקריינות מפורטים בעמוד <Link href="/credits/">מקורות וקריינות</Link>.
      </p>

      <h2>איך פונים אלינו?</h2>
      <p>
        לשאלות ולתמיכה אפשר לכתוב אל{" "}
        <a href="mailto:doradsoft@gmail.com" dir="ltr">
          doradsoft@gmail.com
        </a>
        .
      </p>

      <h2>כל {cards.length} המשחקים</h2>
      {categories.map((category) => {
        const games = cards.filter(
          (c) => gameCategory(c, catalog) === category,
        );
        return games.length === 0 ? null : (
          <section key={category}>
            <h3>{category}</h3>
            <ul>
              {games.map((c) => (
                <li key={c.id}>
                  <Link href={gamePath(c)} prefetch={false}>
                    {c.title}
                  </Link>
                  : {c.subtitle}
                </li>
              ))}
            </ul>
          </section>
        );
      })}

      <section lang="en" dir="ltr">
        <h2>Ulpan in English</h2>
        <p>
          Ulpan (אולפן) is a collection of {cards.length} learning games with
          Hebrew instructions and narration, for toddlers through teens.
          Subjects include Hebrew reading and vowel points, arithmetic, Torah
          and the weekly portion, English, science and geography. It is free,
          with no account, ads or purchases. Play in the browser at ulpan.games.
          The Android, iPhone and iPad apps are available in Israel.
        </p>
      </section>
    </main>
  );
}
