"use client";

import React from "react";

let knownVectorSet: ReadonlySet<string> | null = null;

export function registerVectorLogoStems(stems: readonly string[]): void {
  knownVectorSet = new Set(stems);
}

export function artSrc(
  stem: string,
  vectorStems?: ReadonlySet<string>,
): string {
  const set = vectorStems ?? knownVectorSet;
  if (set?.has(stem)) {
    return `/generated/art/${stem}.svg`;
  }
  return `/generated/art/${stem}.webp`;
}

export function ArtImage({
  stem,
  alt = "",
  className,
  style,
  vectorStems,
  eager = false,
}: {
  stem: string;
  alt?: string;
  className?: string;
  style?: React.CSSProperties;
  vectorStems?: ReadonlySet<string>;
  eager?: boolean;
}) {
  const [fallbackWebp, setFallbackWebp] = React.useState(false);
  const src = fallbackWebp
    ? `/generated/art/${stem}.webp`
    : artSrc(stem, vectorStems);

  return (
    <img
      src={src}
      alt={alt}
      aria-hidden={alt === "" ? true : undefined}
      className={className}
      style={style}
      loading={eager ? "eager" : "lazy"}
      decoding="async"
      draggable={false}
      onError={() => {
        if (!fallbackWebp && src.endsWith(".svg")) {
          setFallbackWebp(true);
        }
      }}
    />
  );
}
