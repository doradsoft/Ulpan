"use client";

import {
  LEARNING_LANGUAGES,
  type PictureCalendarUnion,
  cardMatchesFilter,
} from "@/core/catalog";
import type { HebrewDay } from "@/core/hebrewCalendar";
import { availableLanguages, hasLanguageLessons } from "@/core/languages";
import type {
  CatalogData,
  GameFilterState,
  LanguageSelection,
  TopicMeta,
} from "@/core/types";
import { useEffect, useMemo, useState } from "react";

export function LanguagePicker({
  value,
  onChange,
}: {
  value: LanguageSelection;
  onChange: (next: LanguageSelection) => void;
}) {
  return (
    <div
      style={{
        background: "#FFFFFF",
        border: "1.5px solid var(--border-warm)",
        borderRadius: 16,
        padding: 12,
        display: "flex",
        flexWrap: "wrap",
        gap: 12,
        alignItems: "center",
        justifyContent: "center",
      }}
      data-testid="language-picker"
    >
      <div>
        <strong>שפת אם:</strong> עברית
      </div>
      <label
        style={{
          display: "inline-flex",
          alignItems: "center",
          gap: 6,
          fontWeight: 700,
        }}
      >
        <span>שפה ראשונה:</span>
        <select
          value={value.primary}
          onChange={(e) => {
            const primary = e.target.value;
            const secondary =
              value.secondary === primary ? null : value.secondary;
            onChange({ primary, secondary });
          }}
          style={{
            padding: "6px 10px",
            borderRadius: 10,
            border: "1.5px solid var(--border-warm)",
          }}
        >
          {LEARNING_LANGUAGES.map((lang) => (
            <option key={lang} value={lang}>
              {lang}
            </option>
          ))}
        </select>
      </label>
      <label
        style={{
          display: "inline-flex",
          alignItems: "center",
          gap: 6,
          fontWeight: 700,
        }}
      >
        <span>שפה נוספת (רשות):</span>
        <select
          value={value.secondary ?? ""}
          onChange={(e) =>
            onChange({
              primary: value.primary,
              secondary: e.target.value === "" ? null : e.target.value,
            })
          }
          style={{
            padding: "6px 10px",
            borderRadius: 10,
            border: "1.5px solid var(--border-warm)",
          }}
        >
          <option value="">ללא</option>
          {LEARNING_LANGUAGES.filter((l) => l !== value.primary).map((lang) => (
            <option key={lang} value={lang}>
              {lang}
            </option>
          ))}
        </select>
      </label>
      {!hasLanguageLessons(value) && (
        <div className="language-availability">
          <span>
            כרגע אפשר ללמוד {availableLanguages.join(" או ")}. שפות נוספות
            יתווספו בהמשך.
          </span>
          <button
            type="button"
            className="chip-btn chip-btn--active"
            onClick={() => onChange({ ...value, secondary: "אנגלית" })}
          >
            הוספת אנגלית
          </button>
        </div>
      )}
    </div>
  );
}

export function FilterDialog({
  catalog,
  filter,
  today,
  picturesUnion,
  implementedIds,
  onApply,
  onClose,
}: {
  catalog: CatalogData;
  filter: GameFilterState;
  today: HebrewDay;
  picturesUnion: PictureCalendarUnion;
  implementedIds: ReadonlySet<string>;
  onApply: (next: GameFilterState) => void;
  onClose: () => void;
}) {
  const [selected, setSelected] = useState<Set<string>>(
    () => new Set(filter.selectedTopics),
  );
  const [languages, setLanguages] = useState<LanguageSelection>(
    filter.languages,
  );
  const [expanded, setExpanded] = useState<Record<string, boolean>>({});

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === "Escape") {
        e.preventDefault();
        onClose();
      }
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [onClose]);

  // Count eligible games per topic respecting active age & calendar filters (ignoring topic selection)
  const topicCounts = useMemo(() => {
    const baseFilter: GameFilterState = {
      ...filter,
      languages,
      selectedTopics: [],
    };
    const counts = new Map<string, number>();
    const totals = new Map<string, number>();
    const categoryOf = new Map(catalog.topics.map((t) => [t.id, t.category]));
    for (const t of catalog.topics) counts.set(t.id, 0);
    for (const card of catalog.cards) {
      if (
        !cardMatchesFilter(
          card,
          baseFilter,
          today,
          picturesUnion,
          implementedIds,
        )
      )
        continue;
      for (const tid of card.topics) {
        counts.set(tid, (counts.get(tid) ?? 0) + 1);
      }
      for (const category of new Set(
        card.topics.map((id) => categoryOf.get(id)),
      )) {
        if (category) totals.set(category, (totals.get(category) ?? 0) + 1);
      }
    }
    return { counts, totals };
  }, [
    catalog.cards,
    catalog.topics,
    filter,
    implementedIds,
    languages,
    picturesUnion,
    today,
  ]);

  const groups = useMemo(() => {
    const map = new Map<string, TopicMeta[]>();
    const order: string[] = [];
    for (const t of catalog.topics) {
      if (!map.has(t.category)) {
        map.set(t.category, []);
        order.push(t.category);
      }
      map.get(t.category)!.push(t);
    }
    return order.map((category) => ({ category, topics: map.get(category)! }));
  }, [catalog.topics]);

  const toggleTopic = (id: string) => {
    setSelected((prev) => {
      const next = new Set(prev);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });
  };

  const toggleCategory = (topics: TopicMeta[], selectableIds: string[]) => {
    if (selectableIds.length === 0) return;
    setSelected((prev) => {
      const next = new Set(prev);
      const allChecked = selectableIds.every((id) => next.has(id));
      for (const t of topics) {
        if (allChecked) next.delete(t.id);
        else if (selectableIds.includes(t.id)) next.add(t.id);
      }
      return next;
    });
  };

  return (
    <div
      className="modal-backdrop"
      role="dialog"
      aria-modal="true"
      aria-label="בחירת קטגוריות"
      data-testid="filter-dialog"
      onClick={(e) => {
        if (e.target === e.currentTarget) onClose();
      }}
    >
      <div className="modal-card" style={{ maxWidth: 720 }}>
        <div className="modal-header">
          <h2 style={{ margin: 0, fontSize: "1.4rem" }}>קטגוריות נבחרות</h2>
          <div style={{ display: "flex", gap: 8 }}>
            <button
              type="button"
              className="chip-btn"
              onClick={() => setSelected(new Set())}
            >
              ניקוי הכל
            </button>
            <button type="button" className="chip-btn" onClick={onClose}>
              ביטול
            </button>
            <button
              type="button"
              className="chip-btn chip-btn--active"
              data-testid="filter-apply"
              onClick={() =>
                onApply({
                  ...filter,
                  selectedTopics: Array.from(selected),
                  languages,
                })
              }
            >
              אישור
            </button>
          </div>
        </div>
        <div
          className="modal-body"
          style={{ display: "flex", flexDirection: "column", gap: 10 }}
        >
          {groups.map(({ category, topics }) => {
            const isLang = category === "לימוד שפות";
            const selectableIds = topics
              .filter((t) => isLang || (topicCounts.counts.get(t.id) ?? 0) > 0)
              .map((t) => t.id);
            const checkedCount = selectableIds.filter((id) =>
              selected.has(id),
            ).length;
            const allChecked =
              selectableIds.length > 0 && checkedCount === selectableIds.length;
            const someChecked = checkedCount > 0 && !allChecked;
            const catTotal = topicCounts.totals.get(category) ?? 0;
            const isOpen = expanded[category] ?? true;

            return (
              <div
                key={category}
                style={{
                  background: "#FFFFFF",
                  border: "1.5px solid var(--border-warm)",
                  borderRadius: 16,
                  padding: "10px 14px",
                }}
              >
                <div
                  style={{
                    display: "flex",
                    alignItems: "center",
                    justifyContent: "space-between",
                    gap: 8,
                  }}
                >
                  <label
                    style={{
                      display: "inline-flex",
                      alignItems: "center",
                      gap: 8,
                      fontWeight: 800,
                      fontSize: "1.08rem",
                      opacity: selectableIds.length === 0 ? 0.45 : 1,
                    }}
                  >
                    <input
                      type="checkbox"
                      checked={allChecked}
                      disabled={selectableIds.length === 0}
                      ref={(el) => {
                        if (el) el.indeterminate = someChecked;
                      }}
                      onChange={() => toggleCategory(topics, selectableIds)}
                      style={{ width: 20, height: 20 }}
                    />
                    <span>{category}</span>
                    <span style={{ fontSize: "0.88rem", color: "var(--teal)" }}>
                      ({catTotal})
                    </span>
                  </label>
                  <button
                    type="button"
                    className="chip-btn"
                    style={{ minHeight: 34, padding: "2px 10px" }}
                    aria-expanded={isOpen}
                    onClick={() =>
                      setExpanded((p) => ({ ...p, [category]: !isOpen }))
                    }
                  >
                    {isOpen ? "הסתרה" : "פתיחה"}
                  </button>
                </div>

                {isOpen && (
                  <div
                    style={{
                      marginTop: 10,
                      paddingInlineStart: 18,
                      display: "flex",
                      flexDirection: "column",
                      gap: 8,
                    }}
                  >
                    {isLang && (
                      <LanguagePicker
                        value={languages}
                        onChange={setLanguages}
                      />
                    )}
                    <div style={{ display: "flex", flexWrap: "wrap", gap: 8 }}>
                      {topics.map((t) => {
                        const cnt = topicCounts.counts.get(t.id) ?? 0;
                        const disabled = !isLang && cnt === 0;
                        return (
                          <label
                            key={t.id}
                            style={{
                              display: "inline-flex",
                              alignItems: "center",
                              gap: 6,
                              padding: "6px 10px",
                              borderRadius: 12,
                              background: selected.has(t.id)
                                ? "var(--teal-soft)"
                                : "var(--paper)",
                              border: "1px solid var(--border-warm)",
                              opacity: disabled ? 0.42 : 1,
                              cursor: disabled ? "not-allowed" : "pointer",
                            }}
                          >
                            <input
                              type="checkbox"
                              checked={selected.has(t.id)}
                              disabled={disabled}
                              onChange={() => toggleTopic(t.id)}
                            />
                            <span>{t.name}</span>
                            <span
                              style={{
                                fontSize: "0.82rem",
                                color: "var(--teal)",
                              }}
                            >
                              ({cnt})
                            </span>
                          </label>
                        );
                      })}
                    </div>
                  </div>
                )}
              </div>
            );
          })}
        </div>
      </div>
    </div>
  );
}
