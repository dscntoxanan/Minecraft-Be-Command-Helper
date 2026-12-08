import io, sys
sys.stdout.reconfigure(encoding="utf-8")
p = r"D:\Agent\Deepseek\CommandAssistant\tools\commands\commands.data.mjs"
lines = io.open(p, encoding="utf-8").read().split("\n")
# 1-based 976..1045 -> 0-based 975..1045
assert lines[975].startswith("tpl('schedule on_area_loaded add'"), lines[975][:80]
assert lines[1044].strip() == "]);", lines[1044]
assert lines[1043].strip() == "{ text: '' },", lines[1043]

new = """// ── 计划任务（delay / on_area_loaded 两个分支、各自 add / clear，合成一条）──
//
// 老的写法把 5 条同名母指令平铺在一级词条里
// （`schedule delay add`、`schedule delay clear`、`schedule clear`、
//   `schedule on_area_loaded add`、`schedule on_area_loaded clear`），
// 列表里全是同名前缀，玩家要一条条试。
//
// ⚠️ 原来那条 `schedule clear <function>` **已删除**：
//    基岩版没有这个重载（只有 delay / on_area_loaded 两族），
//    它属于 Java 语法，留着会生成游戏不认的命令。
variant('schedule', '计划任务', CAT.player, [
  {
    k: 'branch', n: '类别', t: 'choice', d: 'delay',
    c: ['delay', 'on_area_loaded'],
    l: ['延迟', '区域加载'],
  },
  {
    k: 'action', n: '操作', t: 'choice', d: 'add',
    c: ['add', 'clear'],
    l: ['添加', '清除'],
  },
  { k: 'name', n: '函数路径', d: 'mypack:start' },
  // ⚠️ delay 的单位是 game tick：20 刻 = 1 秒。
  { k: 'delay', n: '延迟刻数', t: 'number', r: false, d: '20', h: '20 刻 = 1 秒' },
  {
    k: 'mode', n: '重复时', t: 'choice', r: false, d: 'replace',
    c: ['replace', 'append'],
    l: ['替换', '追加'],
  },
  { k: 'circle', n: '区域', r: false, d: '0 0 0 20', h: '圆心三坐标 + 半径' },
  {
    k: 'kind', n: '清除对象', t: 'choice', r: false, d: 'function',
    c: ['function', 'tickingarea'],
    l: ['函数', '常加载区域'],
  },
  { k: 'chunkX', n: '区块 X', r: false },
  { k: 'chunkZ', n: '区块 Z', r: false },
], [
  { require: { branch: 'delay', action: 'clear' }, text: 'schedule delay clear {name}' },
  { require: { branch: 'delay', action: 'add' }, text: 'schedule delay add {name} {delay} {{mode}}' },
  {
    require: { branch: 'on_area_loaded', action: 'clear', kind: 'tickingarea' },
    text: 'schedule on_area_loaded clear tickingarea {name} {{chunkX}} {{chunkZ}}',
  },
  {
    require: { branch: 'on_area_loaded', action: 'clear' },
    text: 'schedule on_area_loaded clear function {name}',
  },
  {
    require: { branch: 'on_area_loaded', action: 'add' },
    text: 'schedule on_area_loaded add circle {circle} {name}',
  },
  { text: 'schedule delay add mypack:start 20' },
]);"""

out = lines[:975] + new.split("\n") + lines[1045:]
io.open(p, "w", encoding="utf-8", newline="\n").write("\n".join(out))
print("replaced; total lines", len(out))
