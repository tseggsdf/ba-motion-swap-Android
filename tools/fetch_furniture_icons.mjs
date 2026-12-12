#!/usr/bin/env node
/**
 * 下载家具互动里每一件家具的图标（SchaleDB），存到 icons/furniture/<家具 id>.webp，
 * 同时复制到 Android 资源目录，供互动列表显示预览图。
 *
 * 用法: node tools/fetch_furniture_icons.mjs [--check] [--jobs N]
 *   --check  只报告缺哪些图标，不下载、不写盘
 *   --jobs   并发数，默认 12（schaledb.com 单请求可能要十几秒，串行会很慢）
 *
 * 数据来源与网页版 tools/make_furniture_icons.py 一致：家具 id 取自
 * android/app/src/main/assets/cafe_interactions.json（只取带 furnitureGlb 的互动），
 * 图标名取自 https://schaledb.com/data/en/furniture.min.json。
 * SchaleDB 没有图标的少数活动家具会被列出来，列表里退化成纯文字标题。
 */
"use strict";

import fs from "node:fs";
import path from "node:path";

const ROOT = path.resolve(import.meta.dirname, "..");
const CAFE = path.join(ROOT, "android/app/src/main/assets/cafe_interactions.json");
const OUTS = [path.join(ROOT, "icons/furniture"), path.join(ROOT, "android/app/src/main/assets/icons/furniture")];
const SCHALE = "https://schaledb.com";
const UA = { "User-Agent": "ba-viewer-manifest" };
const check = process.argv.includes("--check");
const jobsArg = process.argv.indexOf("--jobs");
const jobs = jobsArg > 0 ? Math.max(1, Number(process.argv[jobsArg + 1]) || 12) : 12;

async function get(url) {
  const r = await fetch(url, { headers: UA, signal: AbortSignal.timeout(90000) });
  if (!r.ok) throw new Error(`${r.status} ${url}`);
  return Buffer.from(await r.arrayBuffer());
}

const cafe = JSON.parse(fs.readFileSync(CAFE, "utf8"));
const ids = [...new Set(
  (cafe.interactions || [])
    .filter((it) => it.furnitureGlb && it.furnitureId)
    .map((it) => it.furnitureId),
)].sort();

const furniture = Object.values(await (await fetch(`${SCHALE}/data/en/furniture.min.json`, { headers: UA })).json());
const iconOf = new Map(furniture.filter((f) => f.Icon).map((f) => [String(f.Icon).toLowerCase(), f.Icon]));

const missing = [];
let fetched = 0;
let kept = 0;

const pending = ids.filter((id) => {
  const dest = path.join(OUTS[0], `${id}.webp`);
  if (fs.existsSync(dest) && fs.statSync(dest).size > 0) { kept++; return false; }
  if (!iconOf.get(id.toLowerCase())) { missing.push(id); return false; }
  return true;
});

if (check) {
  console.log(`家具 ${ids.length} 件：已有图标 ${kept}，缺图标 ${missing.length}，待下载 ${pending.length}`);
  if (pending.length) console.log("待下载:", pending.join(", "));
  if (missing.length) console.log("SchaleDB 没有图标:", missing.join(", "));
  process.exit(0);
}

let next = 0;
let done = 0;
async function worker() {
  while (next < pending.length) {
    const id = pending[next++];
    const icon = iconOf.get(id.toLowerCase());
    try {
      const data = await get(`${SCHALE}/images/furniture/icon/${encodeURIComponent(icon)}.webp`);
      if (!data.subarray(0, 4).equals(Buffer.from("RIFF"))) { missing.push(id); continue; }
      for (const dir of OUTS) {
        fs.mkdirSync(dir, { recursive: true });
        fs.writeFileSync(path.join(dir, `${id}.webp`), data);
      }
      fetched++;
    } catch {
      missing.push(id);
    } finally {
      done++;
      if (done % 10 === 0) console.log(`进度 ${done}/${pending.length}`);
    }
  }
}

await Promise.all(Array.from({ length: Math.min(jobs, pending.length || 1) }, worker));

console.log(`家具 ${ids.length} 件：已有 ${kept}，本次下载 ${fetched}，缺图标 ${missing.length}`);
if (missing.length) console.log("缺图标（列表里只显示文字）：", missing.join(", "));
