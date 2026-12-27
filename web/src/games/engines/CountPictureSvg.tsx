"use client";

import type React from "react";

const GOLD = "#F09C26";
const EDGE = "#A35912";
const LIGHT = "#FFDB75";
const BLUE = "#476EA8";
const TEAL = "#126558";
const INK = "#133F39";

const GEMS = [
  "#E53935",
  TEAL,
  "#1E88E5",
  "#8E24AA",
  "#FFFFFF",
  "#FB8C00",
  "#3949AB",
  "#FDD835",
  "#EC407A",
  INK,
  "#4DB6AC",
  "#6D4C41",
];

function Lamps({ id }: { id: string }) {
  const festival = id === "SHAMASH" || id === "HANUKKAH";
  const pairs = festival ? 4 : 3;
  const indices: number[] = [];
  for (let i = -pairs; i <= pairs; i += 1) indices.push(i);

  return (
    <>
      <line
        x1={78}
        y1={24}
        x2={78}
        y2={87}
        stroke={TEAL}
        strokeWidth={7}
        strokeLinecap="round"
      />
      <rect x={52} y={84} width={52} height={8} rx={3} fill={INK} />
      {indices.map((i) => {
        const x = 78 + i * (festival ? 17 : 21);
        const y = festival && i !== 0 ? 37 : 22;
        const base = y + 9 + 8 * Math.abs(i);
        const lit =
          id === "LAMPS" ||
          (id === "SHAMASH" && i === 0) ||
          (id === "HANUKKAH" && i !== 0);
        return (
          <g key={i}>
            {i !== 0 && (
              <path
                d={`M ${x} ${y} Q ${x} ${base} 78 ${base}`}
                fill="none"
                stroke={id === "SIDE_BRANCHES" ? GOLD : TEAL}
                strokeWidth={5.5}
              />
            )}
            <rect
              x={x - 7}
              y={y - 1}
              width={14}
              height={7}
              rx={2}
              fill={lit ? GOLD : INK}
            />
            {lit && (
              <>
                <rect
                  x={x - 5}
                  y={y - 18}
                  width={10}
                  height={15}
                  rx={5}
                  fill={GOLD}
                />
                <circle cx={x} cy={y - 8} r={3} fill={LIGHT} />
              </>
            )}
          </g>
        );
      })}
    </>
  );
}

function RepeatedPart({
  name,
  index,
  total,
}: {
  name: string;
  index: number;
  total: number;
}) {
  const centered = index - (total - 1) / 2;
  switch (name) {
    case "TABLETS": {
      const x = 25 + 55 * index;
      return (
        <g>
          <rect x={x} y={6} width={51} height={84} rx={8} fill={EDGE} />
          <rect x={x + 3} y={9} width={45} height={78} rx={6} fill={LIGHT} />
          {[0, 1, 2, 3, 4].map((j) => (
            <rect
              key={j}
              x={x + 10}
              y={22 + 12 * j}
              width={31}
              height={4}
              rx={2}
              fill={EDGE}
            />
          ))}
        </g>
      );
    }
    case "BOOKS": {
      const x = 14 + index * 26;
      return (
        <g>
          <rect
            x={x}
            y={12}
            width={22}
            height={72}
            rx={3}
            fill={index % 2 === 0 ? TEAL : BLUE}
          />
          {[19, 24, 70].map((y) => (
            <rect
              key={y}
              x={x + 2}
              y={y}
              width={18}
              height={3}
              rx={1}
              fill={LIGHT}
            />
          ))}
          <circle cx={x + 11} cy={43} r={5} fill={GOLD} />
        </g>
      );
    }
    case "CUPS": {
      const x = 21 + 38 * index;
      return (
        <g>
          <line
            x1={x}
            y1={45}
            x2={x}
            y2={78}
            stroke={EDGE}
            strokeWidth={4}
            strokeLinecap="round"
          />
          <rect x={x - 13} y={76} width={26} height={6} rx={3} fill={GOLD} />
          <rect x={x - 16} y={14} width={32} height={43} rx={12} fill={GOLD} />
          <rect x={x - 13} y={14} width={26} height={6} rx={3} fill="#C62828" />
        </g>
      );
    }
    case "HADAS":
    case "WILLOWS": {
      const x = 78 + centered * 44;
      return (
        <g>
          <line
            x1={x}
            y1={12}
            x2={x}
            y2={89}
            stroke={EDGE}
            strokeWidth={3}
            strokeLinecap="round"
          />
          {[0, 1, 2, 3, 4].map((leaf) => {
            const y = 67 - leaf * 13;
            const sides =
              name === "HADAS" ? [-1, 1, 0] : [leaf % 2 === 0 ? 1 : -1];
            return sides.map((side, sIdx) => (
              <line
                key={`${leaf}-${sIdx}`}
                x1={x}
                y1={y}
                x2={x + side * 18}
                y2={y - 15}
                stroke={name === "HADAS" ? TEAL : "#2E7D32"}
                strokeWidth={7}
                strokeLinecap="round"
              />
            ));
          })}
        </g>
      );
    }
    case "TRUMPETS": {
      const y = 25 + index * 46;
      return (
        <g>
          <rect
            x={12}
            y={y - 6}
            width={106}
            height={12}
            rx={3}
            fill="#78909C"
          />
          <rect x={14} y={y - 3} width={100} height={6} rx={2} fill="#FFFFFF" />
          <polygon
            points={`95,${y - 5} 136,${y - 19} 136,${y + 19} 95,${y + 5}`}
            fill="#78909C"
          />
          <rect x={8} y={y - 10} width={8} height={20} rx={3} fill={BLUE} />
          <rect x={129} y={y - 19} width={14} height={38} rx={7} fill={BLUE} />
        </g>
      );
    }
    case "SHAVUOT": {
      const x = 9 + index * 73;
      return (
        <g>
          <rect x={x} y={24} width={63} height={48} rx={9} fill={EDGE} />
          <rect x={x + 2} y={18} width={59} height={44} rx={9} fill={GOLD} />
          {[0, 1, 2].map((j) => (
            <line
              key={j}
              x1={x + 18 + j * 13}
              y1={28}
              x2={x + 12 + j * 13}
              y2={39}
              stroke={LIGHT}
              strokeWidth={4}
              strokeLinecap="round"
            />
          ))}
        </g>
      );
    }
    case "EPHOD": {
      const x = 16 + index * 72;
      return (
        <g>
          <rect x={x} y={12} width={52} height={72} rx={26} fill={GOLD} />
          <rect x={x + 5} y={17} width={42} height={62} rx={21} fill={INK} />
          {[0, 1, 2, 3, 4, 5].map((j) => (
            <line
              key={j}
              x1={x + 16}
              y1={30 + j * 7}
              x2={x + 36}
              y2={30 + j * 7}
              stroke={LIGHT}
              strokeWidth={2.5}
              strokeLinecap="round"
            />
          ))}
        </g>
      );
    }
    case "MATZOT": {
      const x = 28 + 50 * index;
      return (
        <g>
          <circle cx={x} cy={48} r={23} fill={EDGE} />
          <circle cx={x} cy={48} r={21} fill={LIGHT} />
          {[-1, 0, 1].map((u) =>
            [-1, 0, 1].map((v) => (
              <circle
                key={`${u}-${v}`}
                cx={x + u * 10}
                cy={48 + v * 10}
                r={1.8}
                fill={EDGE}
              />
            )),
          )}
        </g>
      );
    }
    case "RINGS": {
      const cx = 49 + (index % 2) * 58;
      const cy = 24 + Math.floor(index / 2) * 48;
      return (
        <g>
          <circle cx={cx} cy={cy} r={21} fill={EDGE} />
          <circle cx={cx} cy={cy} r={19} fill={GOLD} />
          <circle cx={cx} cy={cy} r={12} fill="#FFFFFF" />
        </g>
      );
    }
    case "PILLARS":
    case "BOARDS": {
      const pillar = name === "PILLARS";
      const x = 78 + centered * (pillar ? 29 : 19);
      return (
        <g>
          <rect x={x - 7} y={6} width={14} height={77} rx={2} fill={GOLD} />
          <rect x={x - 6} y={8} width={4} height={72} rx={1} fill={LIGHT} />
          {pillar ? (
            <>
              <rect
                x={x - 10}
                y={80}
                width={20}
                height={12}
                rx={2}
                fill={EDGE}
              />
              <rect x={x - 9} y={5} width={18} height={9} rx={2} fill={EDGE} />
            </>
          ) : (
            <>
              <rect
                x={x - 8}
                y={80}
                width={7}
                height={12}
                rx={2}
                fill="#90A4AE"
              />
              <rect
                x={x + 1}
                y={80}
                width={7}
                height={12}
                rx={2}
                fill="#90A4AE"
              />
            </>
          )}
        </g>
      );
    }
    case "WAGONS": {
      const x = 27 + (index % 3) * 51;
      const y = 24 + Math.floor(index / 3) * 48;
      return (
        <g>
          <rect
            x={x - 19}
            y={y - 20}
            width={38}
            height={27}
            rx={11}
            fill={BLUE}
          />
          <rect
            x={x - 22}
            y={y - 2}
            width={44}
            height={14}
            rx={3}
            fill={GOLD}
          />
          {[-12, 12].map((d) => (
            <g key={d}>
              <circle cx={x + d} cy={y + 13} r={8} fill={EDGE} />
              <circle cx={x + d} cy={y + 13} r={3} fill={LIGHT} />
            </g>
          ))}
        </g>
      );
    }
    case "STACK":
    case "SHOWBREAD_LOAVES": {
      const x = name === "STACK" ? 49 : 11 + Math.floor(index / 6) * 76;
      const y = 4 + (index % 6) * 15;
      return (
        <g>
          <rect x={x} y={y} width={58} height={12} rx={4} fill={EDGE} />
          <rect x={x + 1} y={y} width={56} height={8} rx={4} fill={LIGHT} />
        </g>
      );
    }
    case "OMER": {
      const y = 4 + index * 13;
      return (
        <g>
          <rect
            x={9}
            y={y}
            width={138}
            height={10}
            rx={3}
            fill={index % 2 === 0 ? TEAL : BLUE}
          />
          {[0, 1, 2, 3, 4, 5, 6].map((day) => (
            <circle
              key={day}
              cx={21 + day * 19}
              cy={y + 5}
              r={3}
              fill={LIGHT}
            />
          ))}
        </g>
      );
    }
    case "SHOFARS": {
      const x = (index < 4 ? 5 : 24) + (index % 4) * 38;
      const y = index < 4 ? 4 : 51;
      return (
        <g>
          <path
            d={`M ${x} ${y + 26} Q ${x + 20} ${y + 30} ${x + 14} ${y + 5} L ${x + 31} ${y + 5} Q ${x + 35} ${y + 50} ${x} ${y + 31} Z`}
            fill={LIGHT}
            stroke={EDGE}
            strokeWidth={2.5}
          />
          <rect x={x + 13} y={y + 1} width={19} height={8} rx={3} fill={EDGE} />
        </g>
      );
    }
    case "CURTAINS":
    case "GOAT_CURTAINS": {
      const x = 78 + centered * 13 + (index < 5 ? -3 : 3);
      const fill =
        name === "GOAT_CURTAINS"
          ? "#6D4C41"
          : [BLUE, "#8E24AA", TEAL][index % 3];
      return (
        <g>
          <rect x={x - 5} y={10} width={10} height={76} rx={3} fill={fill} />
          <rect
            x={x - 4}
            y={12}
            width={3}
            height={72}
            rx={1}
            fill="rgba(255,255,255,0.3)"
          />
        </g>
      );
    }
    case "GILGAL": {
      const x = 6 + (index % 4) * 37;
      const y = 6 + Math.floor(index / 4) * 30;
      return (
        <g>
          <rect x={x} y={y} width={33} height={24} rx={9} fill="#6D4C41" />
          <rect
            x={x + 1}
            y={y}
            width={30}
            height={18}
            rx={8}
            fill="rgba(251,140,0,0.6)"
          />
        </g>
      );
    }
    default:
      return null;
  }
}

export function CountPictureSvg({
  id,
  amount,
  label,
}: {
  id: string;
  amount: number;
  label: string;
}) {
  let content: React.ReactNode = null;
  switch (id) {
    case "CORNERS":
      content = (
        <>
          <rect x={24} y={12} width={108} height={70} rx={3} fill={BLUE} />
          <rect x={27} y={15} width={102} height={64} rx={3} fill="#FFFFFF" />
          {[35, 43, 113, 121].map((x) => (
            <line
              key={x}
              x1={x}
              y1={16}
              x2={x}
              y2={78}
              stroke={BLUE}
              strokeWidth={3}
            />
          ))}
          {[24, 132].map((x) =>
            [12, 82].map((y) => (
              <g key={`${x}-${y}`}>
                <circle cx={x} cy={y} r={9} fill={EDGE} />
                <circle cx={x} cy={y} r={6} fill={LIGHT} />
              </g>
            )),
          )}
        </>
      );
      break;
    case "THREADS":
      content = (
        <>
          <rect x={46} y={2} width={64} height={21} rx={3} fill={BLUE} />
          {[0, 1, 2].map((i) => (
            <rect
              key={i}
              x={64}
              y={23 + i * 6}
              width={28}
              height={5}
              rx={2}
              fill={TEAL}
            />
          ))}
          {Array.from({ length: amount }, (_, i) => {
            const x = 15 + 18 * i;
            return (
              <g key={i}>
                <line
                  x1={67.5 + i * 3}
                  y1={42}
                  x2={x}
                  y2={82}
                  stroke={EDGE}
                  strokeWidth={5}
                  strokeLinecap="round"
                />
                <line
                  x1={67.5 + i * 3}
                  y1={42}
                  x2={x}
                  y2={82}
                  stroke={GOLD}
                  strokeWidth={3}
                  strokeLinecap="round"
                />
                <circle cx={x} cy={86} r={5} fill={GOLD} />
              </g>
            );
          })}
        </>
      );
      break;
    case "SIDE_BRANCHES":
    case "LAMPS":
    case "HANUKKAH":
    case "SHAMASH":
      content = <Lamps id={id} />;
      break;
    case "STONES":
    case "ROWS":
    case "ROW_STONES": {
      const rowOnly = id === "ROW_STONES";
      content = (
        <>
          <rect
            x={34}
            y={rowOnly ? 34 : 2}
            width={88}
            height={rowOnly ? 28 : 92}
            rx={7}
            fill={GOLD}
          />
          {Array.from({ length: rowOnly ? 3 : 12 }, (_, i) => {
            const x = 39 + (i % 3) * 27;
            const y = rowOnly ? 39 : 7 + Math.floor(i / 3) * 21;
            return (
              <g key={i}>
                <rect
                  x={x}
                  y={y}
                  width={24}
                  height={18}
                  rx={5}
                  fill={GEMS[i]}
                />
                <line
                  x1={x + 4}
                  y1={y + 5}
                  x2={x + 10}
                  y2={y + 5}
                  stroke="rgba(255,255,255,0.75)"
                  strokeWidth={2}
                />
                {id === "ROWS" && i % 3 === 0 && (
                  <>
                    <line
                      x1={22}
                      y1={y + 9}
                      x2={32}
                      y2={y + 9}
                      stroke={EDGE}
                      strokeWidth={3}
                    />
                    <circle cx={18} cy={y + 9} r={6} fill={TEAL} />
                  </>
                )}
              </g>
            );
          })}
        </>
      );
      break;
    }
    case "ETROG":
      content = (
        <>
          <line
            x1={78}
            y1={5}
            x2={78}
            y2={91}
            stroke={EDGE}
            strokeWidth={6}
            strokeLinecap="round"
          />
          <rect x={61} y={10} width={34} height={52} rx={15} fill="#FDD835" />
          <rect x={45} y={32} width={66} height={54} rx={25} fill="#FDD835" />
          {[0, 1, 2, 3, 4].map((i) => (
            <circle
              key={i}
              cx={57 + i * 9}
              cy={58 + (i % 2) * 9}
              r={2}
              fill={GOLD}
            />
          ))}
        </>
      );
      break;
    case "LULAV":
      content = (
        <>
          <path d="M 78 3 Q 52 78 78 83 Q 104 78 78 3 Z" fill={TEAL} />
          <line
            x1={78}
            y1={14}
            x2={78}
            y2={90}
            stroke="#2E7D32"
            strokeWidth={4}
          />
          {[0, 1, 2].map((i) => (
            <rect
              key={i}
              x={66}
              y={44 + i * 14}
              width={24}
              height={4}
              rx={2}
              fill={LIGHT}
            />
          ))}
        </>
      );
      break;
    case "HORNS":
      content = (
        <>
          <rect x={36} y={6} width={84} height={84} rx={3} fill={EDGE} />
          <rect x={45} y={15} width={66} height={66} rx={3} fill="#6D4C41" />
          {[32, 101].map((x) =>
            [2, 71].map((y) => (
              <g key={`${x}-${y}`}>
                <rect x={x} y={y} width={23} height={23} rx={3} fill={GOLD} />
                <rect
                  x={x + 2}
                  y={y + 2}
                  width={19}
                  height={15}
                  rx={3}
                  fill={LIGHT}
                />
              </g>
            )),
          )}
        </>
      );
      break;
    case "BARS":
      content = (
        <>
          {[9, 69].map((y) =>
            [6, 82].map((x) => (
              <rect
                key={`${x}-${y}`}
                x={x}
                y={y}
                width={68}
                height={17}
                rx={3}
                fill={GOLD}
              />
            )),
          )}
          <rect x={6} y={39} width={144} height={17} rx={3} fill={GOLD} />
        </>
      );
      break;
    default:
      content = Array.from({ length: amount }, (_, idx) => (
        <RepeatedPart key={idx} name={id} index={idx} total={amount} />
      ));
  }

  return (
    <svg
      viewBox="0 0 156 96"
      role="img"
      aria-label={label}
      style={{ width: "100%", maxWidth: 150, height: "auto", display: "block" }}
    >
      {content}
    </svg>
  );
}
