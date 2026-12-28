#!/usr/bin/env node
/**
 * 《一群小笨蛋》通用版零依赖构建脚本
 *
 * 用法：
 *   node source/game/build.mjs
 *   node source/game/build.mjs --out dist/index.html
 *
 * 将通用版信纸 SVG、日常配乐和读信用配乐内嵌到单个 HTML。
 */
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const here = path.dirname(fileURLToPath(import.meta.url));
const repo = path.resolve(here, '..', '..');
const args = process.argv.slice(2);
let output = path.join(repo, 'index.html');

for (let i = 0; i < args.length; i += 1) {
  if (args[i] === '--out') {
    if (!args[i + 1]) throw new Error('--out 需要指定输出路径');
    output = path.resolve(process.cwd(), args[++i]);
  } else if (args[i] === '--help' || args[i] === '-h') {
    console.log('用法：node source/game/build.mjs [--out 路径]');
    process.exit(0);
  } else {
    throw new Error(`未知参数：${args[i]}`);
  }
}

const template = fs.readFileSync(path.join(here, 'index.template.html'), 'utf8');
const letter = fs.readFileSync(path.join(here, 'assets', 'letter-generic.svg'), 'utf8');
const daily = fs.readFileSync(path.join(here, 'assets', 'square.mp3')).toString('base64');
const reading = fs.readFileSync(path.join(here, 'assets', 'bells.mp3')).toString('base64');

const replacements = new Map([
  ['__GENERIC_LETTER_SVG__', letter],
  ['__SQUARE_MP3__', daily],
  ['__MAIL_MP3__', reading],
]);

let built = template;
for (const [token, value] of replacements) {
  if (built.split(token).length !== 2) throw new Error(`模板占位符数量异常：${token}`);
  built = built.replace(token, value);
}

for (const token of replacements.keys()) {
  if (built.includes(token)) throw new Error(`仍有未替换的占位符：${token}`);
}
if (built.includes('阿豆')) throw new Error('通用版中不应包含专属称呼');

fs.mkdirSync(path.dirname(output), { recursive: true });
fs.writeFileSync(output, built, 'utf8');
console.log(`已构建 ${path.relative(process.cwd(), output) || output}（${Buffer.byteLength(built)} 字节）`);
