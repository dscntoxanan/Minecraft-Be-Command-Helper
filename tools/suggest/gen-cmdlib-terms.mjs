// 从「命令助手 1.2.14」逆向出的枚举表生成 SuggestCmdLib.kt
//
// 数据来源：cmdlib-enums.json（同目录），由 WSX/命令库逆向/cmdlib.json 的 enums
// 提取而来 —— 原表来自 com.xero.ca 的 assets/script.js（XOR(签名证书DER)+GZIP 加密），
// 解密后是 CA.Library.inner["default"].versionPack 的逐版本增补链。
//
// 只保留**带中文名**的类别：recipe / animation / entity_event / animation_controller
// 在原表里 name 全是空串（那些是 UI 内部 ID），对补全没有价值，未收录。
//
// ⚠️ 生成的文件不要手改，改这个脚本或 cmdlib-enums.json。

import { readFileSync, writeFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { dirname, join } from 'node:path';

const here = dirname(fileURLToPath(import.meta.url));
const OUT = join(here, '..', '..', 'app', 'src', 'main', 'java', 'com', 'xanan', 'cmdhelper', 'json', 'SuggestCmdLib.kt');

/** enums 的键 → Kotlin 属性名 + 注释。顺序即生成顺序。 */
const SPEC = [
  ['loot_tool', 'lootTools', '战利品表工具项（/loot 的 tool 参数），带 minecraft: 前缀'],
  ['summonable_entity', 'summonableEntities', '可召唤实体（/summon）'],
  ['loot_table', 'lootTables', '战利品表（/loot ... loot <表>）'],
  ['entity_family', 'entityFamilies', '实体族（/testfor ... family=）'],
  ['biome', 'biomes', '生物群系（/locate biome）'],
  ['fog', 'fogs', '迷雾 ID（/fog ... push|pop|remove），带 minecraft: 前缀'],
  ['music', 'musics', '音乐曲目（/music play）'],
  ['damage_cause', 'damageCauses', '伤害类型（/damage ... <cause>）'],
];

/** 每块多少条。JVM 单个方法 64KB 字节码上限，块太大编译就炸（见 SuggestBlocks 注释）。 */
const CHUNK = 400;

/** Kotlin 字符串字面量转义。 */
const kstr = (s) => `"${String(s).replace(/\\/g, '\\\\').replace(/\$/g, '\\$').replace(/"/g, '\\"')}"`;

const data = JSON.parse(readFileSync(join(here, 'cmdlib-enums.json'), 'utf8'));

const body = [];
const getters = [];

for (const [key, prop, doc] of SPEC) {
  const table = data[key];
  if (!table) {
    console.warn(`[skip] ${key} 不在 cmdlib-enums.json 里`);
    continue;
  }
  const entries = Object.entries(table).sort((a, b) => (a[0] < b[0] ? -1 : a[0] > b[0] ? 1 : 0));
  const parts = [];
  for (let i = 0; i < entries.length; i += CHUNK) parts.push(entries.slice(i, i + CHUNK));

  for (let p = 0; p < parts.length; p++) {
    body.push(`    /** ${doc}。（第 ${p + 1}/${parts.length} 块）*/`);
    body.push(`    private val ${prop}Part${p}: List<Suggest.Term> = listOf(`);
    for (const [id, name] of parts[p]) body.push(`        Suggest.Term(${kstr(id)}, ${kstr(name)}),`);
    body.push('    )');
    body.push('');
  }
  getters.push({
    doc,
    line:
      parts.length === 1
        ? `    val ${prop}: List<Suggest.Term> = ${prop}Part0`
        : `    val ${prop}: List<Suggest.Term> =\n        ${parts.map((_, i) => `${prop}Part${i}`).join(' +\n        ')}`,
  });
  console.log(`${prop.padEnd(22)} ${entries.length} 项 / ${parts.length} 块`);
}

const head = `package com.xanan.cmdhelper.json

/**
 * 由「命令助手 1.2.14」逆向得到的补充词表。
 *
 * ⚠️ **由 tools/suggest/gen-cmdlib-terms.mjs 生成，不要手改。**
 *
 * 数据来自 com.xero.ca 的 assets/script.js —— 那是 XOR(APK签名证书DER) + GZIP
 * 加密的明文 JS，解开后 versionPack 里每个版本的 enums 就是官方 ID→中文对照。
 * 这里只收现有词表（Suggest / SuggestBlocks / SuggestItems / SuggestSounds /
 * SuggestParticles）**完全没有**的类别，已有类别不重复。
 *
 * 单独一个文件的理由同 [SuggestItems]：JVM 对单个 <clinit> 有 64KB 字节码上限。
 *
 * 通过 \`Suggest.xxx\` 访问，调用方不用关心这里。
 */
internal object SuggestCmdLib {

${body.join('\n')}
    // ── 汇总 ────────────────────────────────────────────────────────────────
${getters.map((g) => `    /** ${g.doc} */\n${g.line}`).join('\n\n')}
}
`;

writeFileSync(OUT, head, 'utf8');
console.log(`\nwrote ${OUT}  (${head.length} chars)`);
