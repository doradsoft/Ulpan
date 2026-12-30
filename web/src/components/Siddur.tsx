"use client";

import { loadGeneratedText } from "@/games/clientData";
import { useEffect, useLayoutEffect, useRef, useState } from "react";
import { FlipBook } from "./FlipBook";
import styles from "./Siddur.module.css";
import { type Rite, openingPage, parseSiddur, prayerRuns } from "./siddurBook";

const riteKey = "ulpan.siddur.rite";

function preferredRite(rites: Rite[]) {
  try {
    const id = localStorage.getItem(riteKey);
    return rites.find((item) => item.id === id) ?? rites[0];
  } catch {
    return rites[0];
  }
}

export default function Siddur({
  amidah,
  onClose,
}: {
  amidah: boolean;
  onClose: () => void;
}) {
  const dialog = useRef<HTMLDialogElement>(null);
  const [rites, setRites] = useState<Rite[]>([]);
  const [failed, setFailed] = useState(false);

  useLayoutEffect(() => {
    const panel = dialog.current!;
    document.documentElement.classList.add(styles.locked);
    panel.showModal();
    return () => {
      panel.close();
      document.documentElement.classList.remove(styles.locked);
    };
  }, []);

  useEffect(() => {
    if (failed) return;
    let active = true;
    loadGeneratedText("siddur.tsv")
      .then(parseSiddur)
      .then((data) => {
        if (active) setRites(data);
      })
      .catch(() => {
        if (active) setFailed(true);
      });
    return () => {
      active = false;
    };
  }, [failed]);

  return (
    <dialog
      ref={dialog}
      className={styles.dialog}
      data-testid="siddur-reader"
      aria-label="סידור לימות החול"
      onCancel={(event) => {
        event.preventDefault();
        onClose();
      }}
    >
      <div className={styles.frame}>
        <h2>
          סידור <span>לימות החול</span>
        </h2>
        <button
          type="button"
          className={styles.close}
          data-testid="siddur-close"
          onClick={onClose}
        >
          חזרה למשחק
        </button>
        {failed ? (
          <div className={styles.notice} role="alert">
            <p>לא הצלחנו לפתוח את הסידור.</p>
            <button type="button" onClick={() => setFailed(false)}>
              נסו שוב
            </button>
          </div>
        ) : rites.length ? (
          <Reader rites={rites} amidah={amidah} />
        ) : (
          <p className={styles.notice} role="status">
            פותחים את הסידור…
          </p>
        )}
      </div>
    </dialog>
  );
}

function Reader({ rites, amidah }: { rites: Rite[]; amidah: boolean }) {
  const [rite, setRite] = useState(() => preferredRite(rites));
  const [index, setIndex] = useState(() => openingPage(rite, amidah));
  const page = rite.pages[index];
  const active = useRef<HTMLElement>(null);
  const turning = useRef(false);

  // The paper engine needs only the two adjacent leaves, even in a large
  // siddur. Recenter after a completed turn and reset scrolling on the new page.
  const first = Math.max(0, index - 1);
  const last = Math.min(index + 1, rite.pages.length - 1);
  useLayoutEffect(() => {
    if (turning.current) active.current?.focus({ preventScroll: true });
    turning.current = false;
  }, [index]);

  function chooseRite(next: Rite) {
    setIndex(openingPage(next, amidah, page));
    setRite(next);
    try {
      localStorage.setItem(riteKey, next.id);
    } catch {
      // Private browsing may disable storage. The selection still works.
    }
  }

  return (
    <>
      <select
        data-testid="siddur-rite"
        className={styles.rite}
        aria-label="נוסח"
        value={rite.id}
        onChange={(event) => chooseRite(rites[event.target.selectedIndex])}
      >
        {rites.map((item) => (
          <option key={item.id} value={item.id}>
            נוסח {item.name}
          </option>
        ))}
      </select>
      <div className={styles.menus}>
        <select
          data-testid="siddur-service"
          aria-label="תפילה"
          value={page.service.id}
          onChange={(event) =>
            setIndex(rite.services[event.target.selectedIndex].first)
          }
        >
          {rite.services.map((item) => (
            <option key={item.id} value={item.id}>
              {item.name}
            </option>
          ))}
        </select>
        <select
          data-testid="siddur-section"
          aria-label="חלק בתפילה"
          value={page.section.first}
          onChange={(event) => setIndex(Number(event.target.value))}
        >
          {page.service.sections.map((section) => (
            <option key={section.first} value={section.first}>
              {section.title}
            </option>
          ))}
        </select>
      </div>
      <div className={styles.binding}>
        <FlipBook
          key={rite.id + index}
          page={index - first}
          pageCount={last - first + 1}
          onTurn={(target) => {
            turning.current = true;
            setIndex(first + target);
          }}
          title={
            <bdi dir="ltr" data-testid="siddur-number">
              {index + 1} / {rite.pages.length}
            </bdi>
          }
          previous="הקודם"
          next="הבא"
          disabled={false}
        >
          {(i) => {
            const sheet = rite.pages[first + i];
            return (
              <article
                className={styles.page}
                ref={sheet === page ? active : undefined}
                data-testid="siddur-page"
                // biome-ignore lint/a11y/noNoninteractiveTabindex: Focus lets keyboard readers scroll and turn the page.
                tabIndex={0}
                aria-label={sheet.section.title}
              >
                <h3 data-testid="siddur-title">{sheet.section.title}</h3>
                <p data-testid="siddur-text">
                  {prayerRuns(sheet.text).map((run, offset) =>
                    run.note ? (
                      <small key={offset}>{run.text}</small>
                    ) : (
                      run.text
                    ),
                  )}
                </p>
              </article>
            );
          }}
        </FlipBook>
      </div>
    </>
  );
}
