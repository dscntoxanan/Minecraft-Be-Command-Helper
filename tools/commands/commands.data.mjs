// 基岩版命令的数据表 —— 由 gen-commands.mjs 编译成 CommandLibrary.kt
//
// 每条命令在这里是**一条数据**，只有生成逻辑特殊的才写 variants。
// 参数简写：{ k:键, n:标签, t:类型, r:必填, d:默认值, c:固定候选, h:提示, s:词表候选,
//            sv:内联候选值, sl:与 sv 一一对应的中文标签 }
// 类型 t: text | long | number | bool | choice | json | selector（默认 text）
// 词表候选 s: items | blocks | entities | effects | particles | sounds | gameModes
//            | gamerules | blockStates | giveComponents | @commands（全部命令关键字）
// 中文名 cn: 让玩家能打「/粒子」而不是「/particle」来找命令，见 COMMAND_CN。

export const CAT = {
  text: '文本显示',
  item: '物品',
  score: '计分板',
  world: '世界与方块',
  entity: '实体与效果',
  fx: '特效与音效',
  player: '玩家与游戏规则',
};

/**
 * 命令的**中文名 / 别名**表。
 *
 * 为什么要有这张表：玩家在输入框打 `/粒子` 想找 `particle`，但补全一直只按
 * 英文关键字匹配，于是「一条都没有」——用户实测报过这个问题。
 * 这里给每条命令加中文名（以及玩家更可能打的口语名），
 * **两者都能搜到**；插入的仍然永远是英文关键字。
 *
 * 多个别名用 `/` 分隔。命名尽量贴官方或玩家常用说法。
 */
export const COMMAND_CN = {
  titleraw: '标题 / 大字 / 屏幕文字',
  tellraw: '聊天消息 / 发消息',
  title: '标题文字',
  say: '广播 / 喊话',
  tell: '私聊 / 悄悄话',
  me: '动作发言',

  give: '给予 / 给物品',
  replaceitem: '替换物品',
  clear: '清空物品 / 清除物品',

  'scoreboard objectives add': '计分板目标 新建',
  'scoreboard objectives remove': '计分板目标 删除',
  'scoreboard objectives list': '计分板目标 列表',
  'scoreboard objectives setdisplay': '计分板目标 显示',
  'scoreboard players set': '计分板 设置分数',
  'scoreboard players add': '计分板 加分',
  'scoreboard players remove': '计分板 减分',
  'scoreboard players reset': '计分板 重置分数',
  'scoreboard players test': '计分板 检测分数',
  'scoreboard players operation': '计分板 运算',
  'scoreboard players random': '计分板 随机分数',
  'scoreboard players list': '计分板 列出分数',

  setblock: '放置方块 / 设置方块',
  fill: '填充方块 / 区域填充',
  clone: '复制区域 / 克隆',
  'time set': '设置时间',
  'time add': '推进时间',
  weather: '天气',
  difficulty: '难度',
  locate: '查找结构 / 定位',
  setworldspawn: '设置出生点',
  gamerule: '游戏规则',
  tickingarea: '常加载区域',
  'structure save': '结构 保存',
  'structure load': '结构 加载',
  'structure delete': '结构 删除',
  'time query': '查询时间',
  'weather query': '查询天气',

  effect: '状态效果 / 药水效果',
  summon: '生成生物 / 刷怪',
  kill: '清除实体 / 杀死',
  damage: '造成伤害',
  tag: '标签',
  testfor: '检测实体',
  ride: '骑乘',
  tp: '传送',
  // `teleport` 与 `tp` 是同一条命令的两个名字，别名不能完全一样 ——
  // 否则 `/传送` 该匹配谁就成了平局（实测比出来的是 teleport）。
  // 这里让简称独占"传送"，全名用更长的说法。
  teleport: '完整传送',

  particle: '粒子 / 特效粒子',
  playsound: '音效 / 播放声音',
  stopsound: '停止音效',
  camera: '镜头 / 运镜',
  fog: '迷雾',
  'music play': '播放音乐',
  'music stop': '停止音乐',
  'music volume': '音乐音量',
  'music queue': '音乐 排队',

  gamemode: '游戏模式',
  xp: '经验',
  execute: '执行 / 条件执行',
  spreadplayers: '随机散布',
  inputpermission: '输入权限',
  'dialogue open': '对话 打开',
  'dialogue change': '对话 切换',
  reload: '重载',
  function: '函数',
  'schedule on_area_loaded add': '计划任务 区域加载',
  'schedule on_area_loaded clear': '计划任务 取消区域加载',
  'schedule delay add': '计划任务 延迟',
  'schedule delay clear': '计划任务 取消延迟',
  'schedule clear': '计划任务 清除',
  'gametest run': '游戏测试',
  'gametest runthis': '游戏测试 最近',
  'gametest runthese': '游戏测试 范围内',
  'gametest runset': '游戏测试 测试类',
  'gametest runsetuntilfail': '游戏测试 失败即停',
  'gametest clearall': '游戏测试 清理',
  'gametest create': '游戏测试 创建',
  'gametest pos': '游戏测试 定位',
  'gametest stopall': '游戏测试 停止全部',

  // ── 第二轮按维基补的基岩版命令 ────────────────────────────────────────────
  // 这些在维基的 "Available in Bedrock Edition and Minecraft Education" 表里
  // BE 列都是 yes（含 BE & Edu 共有那一组）。别名给玩家更可能打的说法。
  help: '帮助 / 命令帮助',
  ability: '玩家能力 / 飞行隐身',
  allowlist: '服务器白名单 / 允许名单',
  aimassist: '瞄准辅助',
  alwaysday: '锁定昼夜 / 永昼',
  daylock: '锁定昼夜 / 永昼',
  changesetting: '服务器设置',
  clearspawnpoint: '清除出生点',
  connect: '连接服务器 / WebSocket',
  wsserver: '连接 WebSocket',
  controlscheme: '控制方案',
  dedicatedwsserver: '专用服务器连接',
  deop: '撤销管理员 / 取消OP',
  'editor-allowlist': '编辑器白名单',
  enchant: '附魔 / 给手持物品附魔',
  event: '实体事件',
  gametips: '游戏提示',
  hud: '界面元素 / HUD',
  immutableworld: '世界不可变 / 锁世界',
  kick: '踢出玩家 / 踢人',
  list: '玩家列表 / 在线玩家',
  loot: '战利品 / 掉落物品',
  mobevent: '生物事件',
  msg: '私聊 / 发消息',
  op: '授予管理员 / 给OP',
  permission: '权限重载',
  party: '队伍聊天',
  place: '放置结构 / 放地物',
  playanimation: '播放动画',
  project: '编辑器项目',
  recipe: '配方 / 解锁配方',
  reloadconfig: '重载配置',
  reloadpacketlimitconfig: '重载包限制配置',
  save: '存档备份',
  script: '脚本调试',
  scriptevent: '脚本事件',
  sendshowstoreoffer: '商店优惠',
  setmaxplayers: '最大玩家数',
  spawnpoint: '个人出生点 / 设置重生点',
  stop: '停止服务器',
  testforblock: '检测方块',
  testforblocks: '检测区域方块',
  toggledownfall: '切换天气',
  worldbuilder: '世界建造者 / 编辑受限方块',
  volumearea: '功能域（实验性）：添加 / 列出 / 移除长方体功能域',

  // 1.20 补齐（来源：命令助手 1.2.14 解密的 cmdlib）
  gettopsolidblock: '查询顶部方块 / 顶部方块',
  globalpause: '全局暂停',
  getspawnpoint: '查询出生点',
  position: '坐标显示 / 开关坐标',
  closechat: '关闭聊天窗口 / 关闭聊天',
  getlocalplayername: '本地玩家名',
  getchunks: '区块列表 / 已加载区块',
  itemswithtag: '带标签的物品',
  tagsfromitem: '物品上的标签',
  'bossbar add': 'Boss 血条 / 创建血条',
  'bossbar set': 'Boss 血条 / 修改属性',
  'bossbar remove': 'Boss 血条 / 删除血条',
  'bossbar list': 'Boss 血条 / 列出血条',
  bossbar: 'Boss 血条 / 血条',
  trigger: '触发器 / 玩家自触发',
  achievement: '成就 / 成就授予',
  world_age: '世界年龄',
  spawnParticleEmitter: '粒子发射器 / 粒子源',
  clearrealmevents: 'Realm 事件 / 清除 Realm 事件',
  scoreboard: '计分板 / 记分板',
  time: '时间',
  screenshake: '镜头抖动 / 晃动 / camerashake',
  music: '音乐',
  structure: '结构',
  dialogue: '对话',
  schedule: '计划任务 / 定时',
  permissions: '权限 / 服务器权限',
  recipes: '配方',

};

const commands = [];
const tpl = (keyword, description, category, params, template, opts = {}) =>
  commands.push({ keyword, description, category, params, template, ...opts });
const variant = (keyword, description, category, params, variants, opts = {}) =>
  commands.push({ keyword, description, category, params, variants, ...opts });

// ═════════════════════════════════════════════════════════════════════════════
// 文本显示
// ═════════════════════════════════════════════════════════════════════════════
// ⚠️ 基岩版的 titleraw **没有 set 这个关键字**：
//      titleraw <目标> <位置> <JSON>       ← 位置后面直接跟 JSON
//      titleraw <目标> times <淡入> <停留> <淡出>
//      titleraw <目标> <位置> clear|reset
//    早先照 Java 版的 `/title <目标> title <文本>` 写成了 `... set ...`，
//    生成的命令在游戏里是语法错误。不要再加回来。
// 命令族：`title` 与 `titleraw` 是同一件事的两种写法 ——
//   title    纯文本，不能上色
//   titleraw JSON，能上色、能加点击事件
// 名字只差三个字母，玩家手打 `/title` 时多半其实想要 titleraw。
// 所以在 title 上声明 alternatives，补全时先让用户选一次（见 CommandSpec.alternatives）。
variant('titleraw', 'JSON 标题', CAT.text, [
  { k: 'target', n: '目标', t: 'selector', d: '@a' },
  { k: 'position', n: '显示位置', t: 'choice', d: 'title', c: ['title', 'subtitle', 'actionbar'] },
  { k: 'action', n: '操作', t: 'choice', d: 'show', c: ['show', 'times', 'clear', 'reset'], h: 'show = 直接显示后面的 JSON；times/clear/reset 见各自写法' },
  { k: 'json', n: 'JSON 组件', t: 'json', r: false, h: '显示模式下必填，如 {"rawtext":[{"text":"你好"}]}' },
  { k: 'fadeIn', n: '淡入（tick）', t: 'number', r: false, d: '10' },
  { k: 'stay', n: '停留（tick）', t: 'number', r: false, d: '70' },
  { k: 'fadeOut', n: '淡出（tick）', t: 'number', r: false, d: '20' },
], [
  // ⚠️ clear / reset **不带位置参数**。维基 BE 语法是 `titleraw <目标> <clear|reset>`，
  //    写成 `titleraw @a title clear` 是语法错误（位置参数只用于 show）。
  { require: { action: 'clear' }, text: 'titleraw {target} clear' },
  { require: { action: 'reset' }, text: 'titleraw {target} reset' },
  // times 不接受位置参数，直接跟三个数字
  { require: { action: 'times' }, text: 'titleraw {target} times {fadeIn|10} {stay|70} {fadeOut|20}' },
  // 显示：位置后面直接跟 JSON
  { require: ['json'], text: 'titleraw {target} {position} {json}' },
  // 没有 JSON 就不生成命令 —— `titleraw @a title` 单独一条是无效命令
  { text: '' },
], { variantNote: 'JSON（可上色）' });

tpl('tellraw', 'JSON 消息', CAT.text, [
  { k: 'target', n: '目标', t: 'selector', d: '@a' },
  { k: 'json', n: 'JSON 组件', t: 'json' },
], 'tellraw {target} {json}', { variantNote: 'JSON（可上色）' });

variant('title', '标题', CAT.text, [
  { k: 'target', n: '目标', t: 'selector', d: '@a' },
  { k: 'position', n: '显示位置', t: 'choice', d: 'title', c: ['title', 'subtitle', 'actionbar'] },
  { k: 'action', n: '操作', t: 'choice', d: 'show', c: ['show', 'times', 'clear', 'reset'], h: 'show = 直接显示后面的文本；times = 设置淡入停留淡出；clear / reset 不需要文本' },
  { k: 'text', n: '文本', t: 'long', r: false, h: 'show 模式下必填；times / clear / reset 不需要' },
  { k: 'fadeIn', n: '淡入（tick）', t: 'number', r: false, d: '10' },
  { k: 'stay', n: '停留（tick）', t: 'number', r: false, d: '70' },
  { k: 'fadeOut', n: '淡出（tick）', t: 'number', r: false, d: '20' },
], [
  // 与 titleraw 同一套写法：clear / reset / times **都不带位置参数**，
  // 位置（title / subtitle / actionbar）只在 show 时出现。
  { require: { action: 'clear' }, text: 'title {target} clear' },
  { require: { action: 'reset' }, text: 'title {target} reset' },
  { require: { action: 'times' }, text: 'title {target} times {fadeIn|10} {stay|70} {fadeOut|20}' },
  { require: ['text'], text: 'title {target} {position} {text}' },
  // 没填文本就不生成 —— `title @a title` 单独一条是无效命令
  { text: '' },
], {
  alternatives: ['titleraw'],
  variantNote: '纯文本',
});

tpl('say', '系统广播', CAT.text, [
  { k: 'message', n: '消息内容', t: 'long' },
], 'say {message}');

// `tell` / `tellraw` 是同一族：前者纯文本、后者 JSON（能上色）。
// 与 title / titleraw 同一套机制，见上面 title 的说明。
tpl('tell', '私聊', CAT.text, [
  { k: 'target', n: '目标', t: 'selector', d: '@a' },
  { k: 'message', n: '消息内容', t: 'long' },
], 'tell {target} {message}', {
  alternatives: ['tellraw'],
  variantNote: '纯文本',
});

tpl('me', '动作发言', CAT.text, [
  { k: 'action', n: '动作描述', t: 'long' },
], 'me {action}');

// ═════════════════════════════════════════════════════════════════════════════
// 物品
// ═════════════════════════════════════════════════════════════════════════════
variant('give', '给予物品', CAT.item, [
  { k: 'target', n: '目标', t: 'selector', d: '@s' },
  { k: 'item', n: '物品 ID', h: '如 diamond_sword，可带命名空间 minecraft:', s: 'items' },
  { k: 'amount', n: '数量', t: 'number', r: false, d: '1' },
  { k: 'data', n: '数据值', t: 'number', r: false, d: '0' },
  { k: 'components', n: '组件 JSON', t: 'json', r: false, h: '如 {"item_name":"宝剑"}', s: 'giveComponents' },
], [
  // 组件 JSON 前面必须先有 [数量] [数据值] 占位，否则游戏会把组件当数据值解析。
  { require: ['components'], text: 'give {target} {item} {amount|1} {data|0} {components}' },
  { require: ['item'], text: 'give {target} {item} {amount|1}' },
  // 两样都没给时不生成命令：`give @s` 本身是无效命令，给了反而误导。
  { text: '' },
]);

variant('replaceitem', '替换物品', CAT.item, [
  { k: 'kind', n: '类型', t: 'choice', d: 'entity', c: ['entity', 'block'], h: 'entity = 换实体身上的；block = 换容器方块里的' },
  // entity 分支用 target（选择器），block 分支用坐标。两个都留着，按 kind 生成。
  { k: 'target', n: '目标实体', t: 'selector', r: false, d: '@s' },
  { k: 'x', n: 'X', r: false, d: '~' }, { k: 'y', n: 'Y', r: false, d: '~' }, { k: 'z', n: 'Z', r: false, d: '~' },
  { k: 'slotType', n: '槽位类型', r: false, d: 'slot.weapon.mainhand', h: '如 slot.container、slot.armor.head、slot.hotbar' },
  { k: 'slotId', n: '槽位序号', t: 'number', r: false, d: '0' },
  { k: 'item', n: '物品 ID', s: 'items' },
  { k: 'amount', n: '数量', t: 'number', r: false, d: '1' },
  { k: 'data', n: '数据值', t: 'number', r: false, d: '0' },
  { k: 'components', n: '组件 JSON', t: 'json', r: false },
], [
  // ⚠️ `entity` / `block` 这个判别词是**必需**的，老写法整个漏了它。
  //    维基 BE 两种形式：
  //      replaceitem block <position> slot.container <slotId> <itemName> [amount] [data] [components]
  //      replaceitem entity <target> <slotType> <slotId> <itemName> [amount] [data] [components]
  { require: { kind: 'block' }, text: 'replaceitem block {x} {y} {z} slot.container {slotId|0} {item} {{amount}} {{data}} {{components}}' },
  { require: ['target', 'slotType', 'item'], text: 'replaceitem entity {target} {slotType} {slotId|0} {item} {{amount}} {{data}} {{components}}' },
  { text: '' },
]);

variant('clear', '清除物品', CAT.item, [
  { k: 'target', n: '目标', t: 'selector', d: '@s' },
  { k: 'item', n: '物品 ID', r: false, s: 'items', h: '留空 = 清空全部物品' },
  { k: 'data', n: '数据值', t: 'number', r: false, d: '0' },
  // ⚠️ maxCount 的语义容易反：维基 BE 原文 —— `maxCount: int` 为 **0** 表示
  //    **只检测并返回数量、不清除**；要清除全部必须写 **-1**。
  //    老写法默认 0，会生成 `clear @s stone 0 0` 这种"只查询"的命令，
  //    玩家以为在清物品其实什么都没清。
  { k: 'maxCount', n: '最多清除数量', t: 'number', r: false, d: '-1', h: '填 -1 清除全部；填 0 只统计数量不清除' },
], [
  { require: ['item'], text: 'clear {target} {item} {data|0} {maxCount|-1}' },
  { text: 'clear {target}' },
]);

// ═════════════════════════════════════════════════════════════════════════════
// 计分板
// ═════════════════════════════════════════════════════════════════════════════
// ── 计分板（objectives / players 两族、十种操作，全部合成一条母指令）────
//
// 规则：子命令不再单列成一级词条。原来这里堆了 12 条
// `scoreboard objectives add`、`scoreboard players set` …
// 列表里同名母指令占满一屏，玩家找东西全靠记「第几个」。
// 现在改成「先选对象（目标/玩家），再选操作」，只有一条 `scoreboard`。
variant('scoreboard', '计分板', CAT.score, [
  {
    k: 'branch', n: '对象', t: 'choice', d: 'objectives',
    c: ['objectives', 'players'],
    l: ['目标', '玩家'],
  },
  {
    k: 'action', n: '操作', t: 'choice', d: 'add',
    c: [
      'add', 'remove', 'list', 'setdisplay',
      'set', 'reset', 'test', 'operation', 'random',
    ],
    l: [
      '新建', '删除', '列表', '显示位置',
      '设定', '重置', '检测', '运算', '随机',
    ],
  },
  { k: 'objective', n: '目标', d: 'obj' },
  // ⚠️ 基岩版只支持 dummy。维基原文：
  //    "In Bedrock Edition, 'dummy' is the only criterion currently supported"。
  //    曾经把 Java 的 trigger / deathCount / playerKillCount / totalKillCount
  //    也列进候选，玩家选了会在基岩版报错。
  { k: 'criteria', n: '准则', t: 'choice', r: false, d: 'dummy', c: ['dummy'] },
  { k: 'player', n: '对象', r: false, d: '@s' },
  { k: 'score', n: '分数', t: 'number', r: false, d: '0' },
  { k: 'min', n: '最小值', t: 'number', r: false, d: '1' },
  // 不设 t:'number'：test 允许填 `*` 表示不设上限，数字类型会拦掉它。
  { k: 'max', n: '最大值', r: false, d: '1', h: '填 * 表示不设上限' },
  {
    k: 'slot', n: '显示位置', t: 'choice', r: false, d: 'sidebar',
    c: ['sidebar', 'list', 'belowname'],
    l: ['侧边栏', '玩家列表', '头顶名字'],
  },
  {
    k: 'order', n: '排序', t: 'choice', r: false, d: 'ascending',
    c: ['ascending', 'descending'],
    l: ['升序', '降序'],
  },
  {
    k: 'operator', n: '运算符', t: 'choice', r: false, d: '=',
    c: ['=', '+=', '-=', '*=', '/=', '%=', '><', '<', '>'],
  },
  { k: 'source', n: '来源对象', r: false, d: '@s' },
  { k: 'sourceObjective', n: '来源目标', r: false },
], [
  // ── objectives ──────────────────────────────────────────────────────
  { require: { branch: 'objectives', action: 'list' }, text: 'scoreboard objectives list' },
  { require: { branch: 'objectives', action: 'remove' }, text: 'scoreboard objectives remove {objective}' },
  { require: { branch: 'objectives', action: 'setdisplay', slot: 'belowname' },
    text: 'scoreboard objectives setdisplay belowname {objective}' },
  { require: { branch: 'objectives', action: 'setdisplay' },
    text: 'scoreboard objectives setdisplay {slot} {objective} {order|ascending}' },
  { require: { branch: 'objectives' }, text: 'scoreboard objectives add {objective} {criteria|dummy}' },
  // ── players ─────────────────────────────────────────────────────────
  // 维基 BE：test 的 max 可以写 * 表示不设上限。
  { require: { branch: 'players', action: 'test' }, text: 'scoreboard players test {player} {objective} {min} {max}' },
  { require: { branch: 'players', action: 'operation' },
    text: 'scoreboard players operation {player} {objective} {operator} {source} {sourceObjective}' },
  { require: { branch: 'players', action: 'random' },
    text: 'scoreboard players random {player} {objective} {min} {max}' },
  { require: { branch: 'players', action: 'reset' }, text: 'scoreboard players reset {player} {{objective}}' },
  { require: { branch: 'players', action: 'list' }, text: 'scoreboard players list {{player}}' },
  { require: { branch: 'players' }, text: 'scoreboard players {action} {player} {objective} {score}' },
  { text: 'scoreboard objectives list' },
]);

// ═════════════════════════════════════════════════════════════════════════════
// 世界与方块
// ═════════════════════════════════════════════════════════════════════════════
variant('setblock', '放置方块', CAT.world, [
  { k: 'x', n: 'X', d: '~' }, { k: 'y', n: 'Y', d: '~' }, { k: 'z', n: 'Z', d: '~' },
  { k: 'block', n: '方块 ID', s: 'blocks' },
  { k: 'states', n: '方块状态', r: false, h: '如 ["facing_direction"=1]', s: 'blockStates' },
  { k: 'mode', n: '处理方式', t: 'choice', r: false, d: 'replace', c: ['replace', 'destroy', 'keep'] },
], [
  // ⚠️ `{block} {states}` 之间**必须有空格**。
  //    维基把 `<tileName: Block>` 与 `<blockStates: block states>` 列为两个独立参数，
  //    示例：`setblock ~ ~ ~ chest ["minecraft:cardinal_direction"="east"]`。
  //    老写法 `{block}{states}` 会拼成 `chest["minecraft:cardinal_direction"="east"]`，
  //    方块名与状态粘在一起，游戏解析不了。
  { require: ['block', 'states'], text: 'setblock {x} {y} {z} {block} {states} {{mode}}' },
  { require: ['block'], text: 'setblock {x} {y} {z} {block} {{mode}}' },
  { text: 'setblock {x} {y} {z}' },
]);

variant('fill', '填充', CAT.world, [
  { k: 'x1', n: '起点 X', d: '~' }, { k: 'y1', n: '起点 Y', d: '~' }, { k: 'z1', n: '起点 Z', d: '~' },
  { k: 'x2', n: '终点 X', d: '~' }, { k: 'y2', n: '终点 Y', d: '~' }, { k: 'z2', n: '终点 Z', d: '~' },
  { k: 'block', n: '方块 ID', s: 'blocks' },
  { k: 'states', n: '方块状态', r: false, h: '如 ["facing_direction"=1]', s: 'blockStates' },
  // ⚠️ `blockData`（数字数据值）在基岩版 1.19.70 已**移除**，别再输出。
  //    维基历史原文："1.19.70 Removed tileData: int and replaceDataValue: int arguments"。
  { k: 'mode', n: '填充方式', t: 'choice', r: false, d: 'replace', c: ['replace', 'destroy', 'hollow', 'keep', 'outline', 'strict'] },
], [
  { require: ['block', 'states'], text: 'fill {x1} {y1} {z1} {x2} {y2} {z2} {block} {states} {{mode}}' },
  { require: ['block'], text: 'fill {x1} {y1} {z1} {x2} {y2} {z2} {block} {{mode}}' },
  { text: 'fill {x1} {y1} {z1} {x2} {y2} {z2}' },
]);

tpl('clone', '复制区域', CAT.world, [
  { k: 'x1', n: '起点 X', d: '~' }, { k: 'y1', n: '起点 Y', d: '~' }, { k: 'z1', n: '起点 Z', d: '~' },
  { k: 'x2', n: '终点 X', d: '~' }, { k: 'y2', n: '终点 Y', d: '~' }, { k: 'z2', n: '终点 Z', d: '~' },
  { k: 'dx', n: '目标 X', d: '~' }, { k: 'dy', n: '目标 Y', d: '~' }, { k: 'dz', n: '目标 Z', d: '~' },
  { k: 'maskMode', n: '过滤模式', t: 'choice', r: false, d: 'replace', c: ['replace', 'masked'] },
  { k: 'cloneMode', n: '复制方式', t: 'choice', r: false, d: 'normal', c: ['normal', 'force', 'move'] },
], 'clone {x1} {y1} {z1} {x2} {y2} {z2} {dx} {dy} {dz} {maskMode|replace} {cloneMode|normal}');

// ── 时间（set / add / query 三个子命令合成一条母指令）───────────────
//
// 规则：子命令不再单列成一级词条，而是做成 `action` 参数的分支，
// 免得列表里出现 `time set` / `time add` / `time query` 三条同名母指令。
variant('time', '时间', CAT.world, [
  {
    k: 'action', n: '操作', t: 'choice', d: 'set',
    c: ['set', 'add', 'query'],
    l: ['设定', '推进', '查询'],
  },
  {
    k: 'value', n: '时刻', t: 'choice', r: false, d: 'day',
    c: ['day', 'noon', 'sunset', 'night', 'midnight', 'sunrise'],
    l: ['白天', '正午', '日落', '夜晚', '午夜', '日出'],
  },
  // ⚠️ 单位是 game tick：20 刻 = 1 秒，不是秒数。
  { k: 'amount', n: '刻数', t: 'number', r: false, d: '1000', h: '20 刻 = 1 秒' },
  {
    k: 'query', n: '查询项', t: 'choice', r: false, d: 'daytime',
    c: ['daytime', 'gametime', 'day'],
    l: ['当天时刻', '游戏刻', '天数'],
  },
], [
  { require: { action: 'add' }, text: 'time add {amount}' },
  { require: { action: 'query' }, text: 'time query {query}' },
  { require: ['value'], text: 'time set {value}' },
  { text: 'time set day' },
]);

// ── 天气（切换与查询合成一条）─────────────────────────────────────────
//
// ⚠️ duration 的单位同样是 game tick（BE 1.18.30 起），不是秒。
variant('weather', '天气', CAT.world, [
  {
    k: 'action', n: '天气', t: 'choice', d: 'clear',
    c: ['clear', 'rain', 'thunder', 'query'],
    l: ['晴', '雨', '雷暴', '查询'],
  },
  { k: 'duration', n: '刻数', t: 'number', r: false, h: '20 刻 = 1 秒；不填由游戏决定' },
], [
  { require: { action: 'query' }, text: 'weather query' },
  { require: ['duration'], text: 'weather {action} {duration}' },
  { text: 'weather {action}' },
]);

tpl('difficulty', '游戏难度', CAT.world, [
  { k: 'value', n: '难度', t: 'choice', d: 'normal', c: ['peaceful', 'easy', 'normal', 'hard'] },
], 'difficulty {value}');

variant('locate', '定位', CAT.world, [
  { k: 'feature', n: '类型', t: 'choice', d: 'biome', c: ['biome', 'structure'] },
  { k: 'name', n: '名称', h: '如 village、stronghold、cherry_grove' },
], [
  { require: ['name'], text: 'locate {feature} {name}' },
  { text: 'locate {feature}' },
]);

// ⚠️ 坐标是**三坐标一体**的：维基 BE `setworldspawn [spawnPoint: x y z]`，
//    要么三个都给，要么整个省略（省略 = 用命令执行位置）。
//    老写法把 y 单独设为可选且无默认值，会生成只有两个坐标的 `setworldspawn ~ ~`，
//    基岩版解析不了。
variant('setworldspawn', '世界出生点', CAT.world, [
  { k: 'x', n: 'X', r: false, d: '~' }, { k: 'y', n: 'Y', r: false, d: '~' }, { k: 'z', n: 'Z', r: false, d: '~' },
], [
  { require: ['x', 'y', 'z'], text: 'setworldspawn {x} {y} {z}' },
  { text: 'setworldspawn' },
]);

tpl('gamerule', '游戏规则', CAT.world, [
  { k: 'rule', n: '规则名', t: 'choice', choices: 'gamerules', h: '可先打字母筛选' },
  { k: 'value', n: '值', t: 'choice', r: false, d: 'true', c: ['true', 'false'] },
], 'gamerule {rule} {{value}}');

variant('tickingarea', '常加载区域', CAT.world, [
  { k: 'mode', n: '操作', t: 'choice', d: 'add', c: ['add', 'remove', 'remove_all', 'list', 'preload'] },
  { k: 'from', n: '起始坐标', r: false, h: '如 ~ ~ ~ 或 0 0 0' },
  { k: 'to', n: '结束坐标', r: false },
  { k: 'name', n: '区域名', r: false, h: '可选，方便以后按名字移除' },
], [
  // ⚠️ 参数顺序按维基：坐标在前、区域名在后。
  //    老写法 `{{name}} {{from}} {{to}}` 把名字放前面，游戏会当成坐标解析失败。
  // ⚠️ `remove_all` 是**带下划线**的（维基原文 `tickingarea remove_all`）。
  { require: { mode: 'list' }, text: 'tickingarea list' },
  { require: { mode: 'remove_all' }, text: 'tickingarea remove_all' },
  { require: ['from', 'to'], text: 'tickingarea {mode} {from} {to} {{name}}' },
  { text: 'tickingarea {mode}' },
]);

// ═════════════════════════════════════════════════════════════════════════════
// 实体与效果
// ═════════════════════════════════════════════════════════════════════════════
variant('effect', '状态效果', CAT.entity, [
  { k: 'target', n: '目标', t: 'selector', d: '@s' },
  // ⚠️ 这里用**两个键**：`mode` 决定是给效果还是清除，`effect` 才是效果 ID。
  //    早先把它们合成一个键（填 clear 就表示清除），结果生成 `effect @s clear clear`
  //    —— clear 被当成效果名又输出了一遍（单元测试抓到过）。
  { k: 'mode', n: '操作', t: 'choice', d: 'give', c: ['give', 'clear'], h: 'give = 给予效果；clear = 清除效果' },
  { k: 'effect', n: '效果 ID', r: false, s: 'effects', h: 'give 必填；clear 时可留空表示清除全部效果' },
  { k: 'duration', n: '持续秒数', t: 'number', r: false, d: '30', h: '也可填 infinite 表示永久' },
  { k: 'amplifier', n: '等级（0 起）', t: 'number', r: false, d: '0' },
  { k: 'hideParticles', n: '隐藏粒子', t: 'bool', r: false, d: 'false' },
], [
  // ⚠️ 用了两个变体而不是 `{{effect}}`：可选段在生成器里会先补一个空格，
  //    结果 clear 指定效果时输出 `effect @a clear  speed`（两个空格）。
  //    拆成"带效果 / 不带效果"两条就不会有多余空格。
  { require: { mode: 'clear', effect: '' }, text: 'effect {target} clear' },
  { require: { mode: 'clear' }, text: 'effect {target} clear {effect}' },
  // 永久效果：`effect <player> <effect> infinite [amplifier] [hideParticles]`
  { require: { duration: 'infinite' }, text: 'effect {target} {effect} infinite {amplifier|0} {hideParticles|false}' },
  { require: ['effect'], text: 'effect {target} {effect} {duration|30} {amplifier|0} {hideParticles|false}' },
  // 只选了 give 却没给效果 → 不生成（`effect @s` 在基岩版无法解析）
  { text: '' },
]);

variant('summon', '生成实体', CAT.entity, [
  // 用 Suggest.entities 而不是 cmdlib 的 summonable_entity：后者只有纯官方译名，
  // 而本项目的显示名约定是「官方译名（俗名）」（见 CommandCompletionTest
  // 「俗名也写在显示名里」），且 204 项会把 zombie 这类 z 开头的挤出补全面板。
  { k: 'entity', n: '实体 ID', s: 'entities' },
  { k: 'x', n: 'X', d: '~' }, { k: 'y', n: 'Y', d: '~' }, { k: 'z', n: 'Z', d: '~' },
  { k: 'yRot', n: '水平朝向', r: false, h: '如 90 或 ~' },
  { k: 'xRot', n: '垂直朝向', r: false },
  { k: 'spawnEvent', n: '生成事件', r: false, h: '如 minecraft:entity_born' },
  // ⚠️ nameTag 是**纯字符串**，不是 JSON。
  //    维基 BE：`summon <entityType> [spawnPos] [yRot] [xRot] [spawnEvent: string] [nameTag: string]`，
  //    nameTag 类型 basic_string，示例 `summon dolphin §6Dolphin ~ ~ ~`。
  //    老写法输出 `{"nameTag":"..."}`，名字会带上花括号字面量（实测会这样）。
  { k: 'nameTag', n: '名称', r: false, h: '直接写名字，支持 § 颜色代码；不要写 JSON' },
], [
  { require: ['entity', 'spawnEvent', 'nameTag'], text: 'summon {entity} {x} {y} {z} {{yRot}} {{xRot}} {spawnEvent} {nameTag}' },
  { require: ['entity', 'nameTag'], text: 'summon {entity} {x} {y} {z} {{yRot}} {{xRot}} {nameTag}' },
  { require: ['entity', 'spawnEvent'], text: 'summon {entity} {x} {y} {z} {{yRot}} {{xRot}} {spawnEvent}' },
  { require: ['entity'], text: 'summon {entity} {x} {y} {z} {{yRot}} {{xRot}}' },
  { text: '' },
]);

tpl('kill', '清除实体', CAT.entity, [
  { k: 'target', n: '目标', t: 'selector', d: '@s' },
], 'kill {target}');

tpl('damage', '造成伤害', CAT.entity, [
  { k: 'target', n: '目标', t: 'selector', d: '@s' },
  { k: 'amount', n: '伤害值', t: 'number', d: '1' },
  { k: 'cause', n: '伤害类型', r: false, d: 'none', s: 'damageCauses', h: '如 none / fall / fire / drowning / magic' },
], 'damage {target} {amount} {{cause}}');

variant('tag', '实体标签', CAT.entity, [
  { k: 'target', n: '目标', t: 'selector', d: '@s' },
  { k: 'action', n: '操作', t: 'choice', d: 'add', c: ['add', 'remove', 'list'] },
  { k: 'name', n: '标签名', r: false, h: 'list 时不用填' },
], [
  { require: { action: 'list' }, text: 'tag {target} list' },
  { require: ['target', 'name'], text: 'tag {target} {action} {name}' },
  { text: 'tag {target} {action}' },
]);

tpl('testfor', '检测实体', CAT.entity, [
  { k: 'target', n: '目标', t: 'selector', d: '@a' },
], 'testfor {target}');

// ⚠️ 基岩版 ride 的语法与 Java **完全不同**（Java 是 `ride <target> mount <vehicle>`）。
//    老写法 `ride {riders} {target}` 两版都不是合法命令。
//    维基 BE 原文：
//      ride <riders: target> start_riding <ride: target> [teleportRules] [howToFill]
//      ride <riders: target> stop_riding
//      ride <rides: target> evict_riders
//      ride <rides: target> summon_rider <entityType> [spawnEvent] [nameTag]
//      ride <riders: target> summon_ride <entityType> [rideRules] [spawnEvent] [nameTag]
variant('ride', '骑乘', CAT.entity, [
  { k: 'riders', n: '骑乘者 / 被骑者', t: 'selector', d: '@s', h: 'start_riding / stop_riding / summon_ride 填骑乘者；evict_riders / summon_rider 填被骑的实体' },
  { k: 'mode', n: '操作', t: 'choice', d: 'start_riding', c: ['start_riding', 'stop_riding', 'evict_riders', 'summon_rider', 'summon_ride'] },
  { k: 'ride', n: '坐骑', t: 'selector', r: false, d: '@e[type=armor_stand]', h: 'start_riding 时填' },
  { k: 'entityType', n: '召唤的实体', s: 'entities', r: false, h: 'summon_rider / summon_ride 时填' },
  { k: 'teleportRules', n: '传送规则', t: 'choice', r: false, d: 'teleport_rider', c: ['teleport_rider', 'teleport_ride'] },
  { k: 'howToFill', n: '填充方式', t: 'choice', r: false, d: 'until_full', c: ['until_full', 'if_group_fits'] },
  { k: 'rideRules', n: '召唤规则', t: 'choice', r: false, d: 'reassign_rides', c: ['reassign_rides', 'no_ride_change', 'skip_riders'] },
  { k: 'spawnEvent', n: '生成事件', r: false },
  { k: 'nameTag', n: '名称', r: false },
], [
  { require: { mode: 'stop_riding' }, text: 'ride {riders} stop_riding' },
  { require: { mode: 'evict_riders' }, text: 'ride {riders} evict_riders' },
  { require: { mode: 'summon_rider' }, text: 'ride {riders} summon_rider {entityType} {{spawnEvent}} {{nameTag}}' },
  { require: { mode: 'summon_ride' }, text: 'ride {riders} summon_ride {entityType} {{rideRules}} {{spawnEvent}} {{nameTag}}' },
  { require: ['ride'], text: 'ride {riders} start_riding {ride} {{teleportRules}} {{howToFill}}' },
  { text: '' },
]);

// 注意：可选段之间**不要**再手写空格 —— {{...}} 已经会自己补一个。
// 写成 `{z} {{yRot}} {{xRot}}`，不要写成 `{z} {{yRot}}  {{xRot}}`。
tpl('tp', '传送', CAT.entity, [
  { k: 'target', n: '被传送者', t: 'selector', d: '@s' },
  { k: 'x', n: 'X', d: '~' }, { k: 'y', n: 'Y', d: '~' }, { k: 'z', n: 'Z', d: '~' },
  { k: 'yRot', n: '水平朝向', r: false, h: '如 90 或 ~' },
  { k: 'xRot', n: '垂直朝向', r: false },
], 'tp {target} {x} {y} {z}{{yRot}}{{xRot}}');

// ═════════════════════════════════════════════════════════════════════════════
// 特效与音效
// ═════════════════════════════════════════════════════════════════════════════
tpl('particle', '粒子效果', CAT.fx, [
  { k: 'effect', n: '粒子名称', s: 'particles' },
  { k: 'x', n: 'X', d: '~' }, { k: 'y', n: 'Y', d: '~' }, { k: 'z', n: 'Z', d: '~' },
], 'particle {effect} {x} {y} {z}');

variant('playsound', '播放音效', CAT.fx, [
  // 音效 ID 与粒子都接词表：1671 个音效全部带中文（来自官方字幕译文），
  // 玩家搜「升级」「爆炸」就能找到，不用去背 random.levelup 这种名字。
  { k: 'sound', n: '音效 ID', s: 'sounds', h: '如 random.levelup、mob.zombie.say' },
  // ⚠️ **不要**在这里放 `source`（播放频道 master/player/block…）。
  //    维基 playsound 页把 `<source>` 明确标为 `{{el|je|short=1}}`（**仅 Java**）；
  //    基岩版第二个参数直接就是 `player: target`。
  //    老写法会生成 `playsound random.orb master @a` —— 在基岩版是语法错误，
  //    玩家点了补全直接报错（这是本报告里最严重的一项）。
  { k: 'target', n: '目标', t: 'selector', d: '@a' },
  { k: 'x', n: 'X', r: false, d: '~' }, { k: 'y', n: 'Y', r: false, d: '~' }, { k: 'z', n: 'Z', r: false, d: '~' },
  { k: 'volume', n: '音量', t: 'number', r: false, d: '1' },
  { k: 'pitch', n: '音调', t: 'number', r: false, d: '1' },
  // 基岩版支持 minimumVolume（越小传播越远），Java 没有 —— 这条是 BE 独有的。
  { k: 'minimumVolume', n: '最小音量', t: 'number', r: false, h: '可选，越小传得越远' },
], [
  { require: ['sound', 'minimumVolume'], text: 'playsound {sound} {target} {x} {y} {z} {volume|1} {pitch|1} {minimumVolume}' },
  { require: ['sound'], text: 'playsound {sound} {target} {x} {y} {z} {volume|1} {pitch|1}' },
  { text: 'playsound' },
]);

// ★ 2026-12-11 复核：`camera` **确认存在，不要删**。
//     证据：原版 `minecraftpe-1.20.1.02.apk` 的语言包里有 `commands.camera.description`
//     （第三方命令助手 1.2.14 的 cmdlib 里还有它 **21 种完整写法**，origin=1.20.20.22），
//     网易版 `com.netease.x19` 的 zh_CN.lang 里也有同一条 →
//     之前"网易列表没有 camera"的结论来自**网易官网那份 1.16.100 时代的旧命令页**，不可信。
//     真机上 `/camera` 在**没开实验性开关**的世界里会提示未知命令，但命令本身是有的，
//     所以保留并把提示写进 h。
// ⚠️ 维基 BE camera 共 11 个子命令，老写法错了好几个地方：
//      (a) mode 候选里有 `add` —— BE **没有**这个子命令；
//      (b) `camera <player> fade <easeTime> <easeType>` 形式不存在；
//          BE 的 fade 只接受 `color r g b` 或 `time <in> <hold> <out> [color r g b]`；
//      (c) `set` 必须跟 `<preset: string>`，老写法漏了；
//      (d) easeType 用的是 Easing 枚举（linear / in_quad / out_circ / in_out_cubic… 共 31 个），
//          不是 linear/in/out/inout 四个。
variant('camera', '镜头控制', CAT.fx, [
  { k: 'player', n: '玩家', t: 'selector', d: '@a' },
  { k: 'mode', n: '子命令', t: 'choice', d: 'clear', c: ['clear', 'attach_to_entity', 'detach_from_entity', 'fade', 'fov_set', 'fov_clear', 'set', 'play_spline', 'remove_target'], h: '需要世界开启实验性开关「相机视角」' },
  { k: 'fadeMode', n: 'fade 方式', t: 'choice', r: false, d: 'time', c: ['time', 'color'], h: 'fade 专用' },
  { k: 'fadeIn', n: '淡入秒数', t: 'number', r: false, d: '1' },
  { k: 'hold', n: '保持秒数', t: 'number', r: false, d: '1' },
  { k: 'fadeOut', n: '淡出秒数', t: 'number', r: false, d: '1' },
  { k: 'red', n: '红 0-255', t: 'number', r: false, d: '0' },
  { k: 'green', n: '绿 0-255', t: 'number', r: false, d: '0' },
  { k: 'blue', n: '蓝 0-255', t: 'number', r: false, d: '0' },
  { k: 'preset', n: '预设名', r: false, h: 'set 专用，如 minecraft:free' },
  { k: 'fov', n: '视野值', t: 'number', r: false, d: '70' },
  { k: 'easeTime', n: '过渡秒数', t: 'number', r: false, d: '1' },
  { k: 'easeType', n: '过渡曲线', r: false, d: 'linear', h: 'Easing 枚举：linear / in_quad / out_circ / in_out_cubic…（共 31 个）' },
  { k: 'entity', n: '绑定实体', t: 'selector', r: false, h: 'attach_to_entity 专用' },
  { k: 'spline', n: '样条名', r: false, h: 'play_spline 专用' },
], [
  { require: { mode: 'attach_to_entity' }, text: 'camera {player} attach_to_entity {entity}' },
  { require: { mode: 'detach_from_entity' }, text: 'camera {player} detach_from_entity' },
  { require: { mode: 'remove_target' }, text: 'camera {player} remove_target' },
  { require: { mode: 'fov_clear' }, text: 'camera {player} fov_clear {{easeTime}} {{easeType}}' },
  { require: { mode: 'fov_set' }, text: 'camera {player} fov_set {fov|70} {{easeTime}} {{easeType}}' },
  { require: { mode: 'play_spline' }, text: 'camera {player} play_spline {spline}' },
  { require: { mode: 'set' }, text: 'camera {player} set {preset}' },
  { require: { mode: 'fade', fadeMode: 'color' }, text: 'camera {player} fade color {red|0} {green|0} {blue|0}' },
  { require: { mode: 'fade' }, text: 'camera {player} fade time {fadeIn|1} {hold|1} {fadeOut|1}' },
  { require: { mode: 'clear' }, text: 'camera {player} clear' },
  { text: '' },
]);

// ⚠️ 维基 BE fog 只有两种形式，**都需要两个 id**：
//      fog <victim: target> push <fogID: string> <userProvidedId: string>
//      fog <victim: target> <mode: delete> <userProvidedId: string>
//    老写法只建模了一个 id，`fog @a remove` 缺少 userProvidedId，是语法错误。
//    另外 BE 的"操作"字面量是 `delete`（一个词涵盖 pop / remove 两种说法）；
//    `push` 是把雾压入栈、`delete` 是按 userProvidedId 弹出。
variant('fog', '迷雾', CAT.fx, [
  { k: 'target', n: '目标', t: 'selector', d: '@a' },
  { k: 'mode', n: '操作', t: 'choice', d: 'push', c: ['push', 'delete'], h: 'push = 套用迷雾；delete = 按标识移除' },
  { k: 'fogId', n: '迷雾 ID', r: false, s: 'fogs', h: 'push 时必填' },
  { k: 'userId', n: '自定义标识', h: '自己起的名字，移除时按它来找；两端都要填' },
], [
  { require: { mode: 'delete' }, text: 'fog {target} delete {userId}' },
  { require: ['fogId'], text: 'fog {target} push {fogId} {userId}' },
  { text: '' },
]);

// ── 镜头抖动（add / stop 合成一条）─────────────────────────────────
//
// ★ 关键字是 `screenshake`（**2026-12-11 校正回来**）。
//   证据（两份实测语言包，比官网旧页可靠）：
//     · 原版 `minecraftpe-1.20.1.02.apk` → `commands.screenshake.description`
//       =「以指定的强度和持续时间对玩家摄像机应用摇晃效果」
//     · 网易版 `com.netease.x19` 的 zh_CN.lang → 同一条 `commands.screenshake.description`
//   两版都是 **screenshake**；`camerashake` 在 cmdlib 的 110 条里**一次都没出现**，
//   wiki 上 `camerashake` 是另一批资料的说法（Java 侧无此命令，属流传混淆）。
//   → 用 screenshake，把 camerashake 留作别名兜住已经记住旧叫法的玩家。
variant('screenshake', '镜头抖动', CAT.fx, [
  {
    k: 'action', n: '操作', t: 'choice', d: 'add',
    c: ['add', 'stop'],
    l: ['开始', '停止'],
  },
  { k: 'player', n: '玩家', t: 'selector', d: '@a' },
  { k: 'intensity', n: '强度', t: 'number', r: false, d: '0.1' },
  { k: 'seconds', n: '秒数', t: 'number', r: false, d: '1' },
  {
    k: 'shakeType', n: '类型', t: 'choice', r: false, d: 'positional',
    c: ['positional', 'rotational'],
    l: ['位置', '视角'],
  },
], [
  { require: { action: 'stop' }, text: 'screenshake stop {player}' },
  { text: 'screenshake add {player} {intensity} {seconds} {shakeType|positional}' },
]);

tpl('stopsound', '停止音效', CAT.fx, [
  { k: 'player', n: '玩家', t: 'selector', d: '@a' },
  { k: 'sound', n: '声音 ID', s: 'sounds', r: false, h: '留空 = 停掉该玩家身上所有声音' },
], 'stopsound {player}{{sound}}');

// ── 音乐（play / stop / volume / queue 合成一条）──────────────────────
variant('music', '音乐', CAT.fx, [
  {
    k: 'action', n: '操作', t: 'choice', d: 'play',
    c: ['play', 'stop', 'volume', 'queue'],
    l: ['播放', '停止', '音量', '排队'],
  },
  { k: 'track', n: '曲目', s: 'musics', r: false, d: 'music.game', h: '如 music.game、music.overworld' },
  { k: 'volume', n: '音量', t: 'number', r: false, d: '1' },
  { k: 'fadeSeconds', n: '淡入淡出秒数', t: 'number', r: false, d: '1' },
  {
    k: 'repeatMode', n: '循环', t: 'choice', r: false, d: 'play_once',
    c: ['play_once', 'loop'],
    l: ['单次', '循环'],
  },
], [
  { require: { action: 'stop' }, text: 'music stop {{fadeSeconds}}' },
  { require: { action: 'volume' }, text: 'music volume {volume}' },
  { require: { action: 'queue' }, text: 'music queue {track} {{volume}} {{fadeSeconds}} {{repeatMode}}' },
  { require: { action: 'play' }, text: 'music play {track} {{volume}} {{fadeSeconds}} {{repeatMode}}' },
  { text: 'music stop' },
]);

// ═════════════════════════════════════════════════════════════════════════════
// 玩家与游戏规则
// ═════════════════════════════════════════════════════════════════════════════
tpl('gamemode', '游戏模式', CAT.player, [
  { k: 'mode', n: '模式', d: 'creative', h: 'survival / creative / adventure / spectator', s: 'gameModes' },
  { k: 'target', n: '目标', t: 'selector', r: false, d: '@s' },
], 'gamemode {mode} {{target}}');

tpl('xp', '经验值', CAT.player, [
  { k: 'amount', n: '数量', t: 'number', d: '10' },
  { k: 'target', n: '目标', t: 'selector', r: false, d: '@s' },
], 'xp {amount} {{target}}');

// ⚠️ 基岩版 execute 的条件只有四种，且**没有 `store` 子命令**（那些都是 Java 的）：
//      if|unless block <坐标> <方块> [方块状态]
//      if|unless blocks <起点> <终点> <目标位置> <检测方式>
//      if|unless entity <选择器>
//      if|unless score <对象> <记分项> <运算符> <来源对象> <来源记分项>
//    Java 才有的 data / biome / dimension / predicate / loaded / function 条件，
//    以及 `execute store ...`，填进去基岩版会解析失败。
//    condition 是自由文本（允许玩家拼 `if block ~ ~-1 ~ stone` 这类组合），
//    所以这里只能靠提示与说明约束，不做语法校验。
// 子命令按固定顺序拼：align → anchored → as → at → facing → in → positioned → rotated → run。
// 这里把最常用的几种组合做成独立档，好处是**目标/方块/坐标都能补全** ——
// 早先是一个自由文本的 condition，看着像语法残废，也补不出任何东西。
variant('execute', '条件执行', CAT.player, [
  {
    k: 'mode', n: '执行方式', t: 'choice', d: 'as',
    // 顺序 = 面板上候选的顺序。`as`/`at` 是最高频的两个（换执行者、换位置），
    // 排最前；`run`（= 什么都不改，`execute run X` 等价于 `X`）排到倒数第二个，
    // 免得玩家第一眼看到的是一个"啥也不做"的选项。
    c: ['as', 'at', 'as_at', 'positioned', 'if_block', 'if_blocks', 'if_entity', 'if_score',
      'unless_entity', 'unless_blocks', 'align', 'run', 'custom'],
    l: ['换个执行者', '只换位置', '执行者+位置', '指定坐标', '方块条件', '两块区域比对',
      '实体存在', '计分板条件', '实体不存在', '两块区域不符', '坐标对齐', '直接执行', '自己拼子命令'],
    // `v` = 点候选后**插进输入框的文本**（必须与 c 等长）。
    // c 里的键是 build 用来挑模板的内部键，不能直接打进命令：
    //   `if_block` 打出去游戏不认（正确写法是 `if block`，中间有空格）；
    //   `as_at` 更不是一个词，它代表 `as <目标> at @s` 这个完整前缀。
    // 所以这里逐条给出真正的游戏语法。
    v: ['as', 'at', 'as @s at @s', 'positioned', 'if block', 'if blocks', 'if entity', 'if score',
      'unless entity', 'unless blocks', 'align', 'run', 'as @s at @s '],
    h: 'as=换个执行者；at=只换位置；as_at=两个都换；positioned=指定坐标；' +
      'if_block=坐标处的方块符合才执行；if_blocks=两块区域逐格比对；if_entity=实体存在才执行；' +
      'if_score=计分板分数满足条件；unless_* = 反过来的「不满足才执行」；' +
      'align=坐标对齐到方块；run=直接执行；custom=自己拼子命令（会插一个示例前缀供你改）',
  },
  // ★ 这里**不能**写 `s: 'entities'`。
  //   写了生成器会把 suggestions 填成 142 个实体 ID，于是 suggestionsFor 的第一步
  //   （"参数显式声明的候选"优先）就直接返回实体表，永远走不到 ParamType.SELECTOR 分支
  //   —— 结果就是 `/execute at ` 后面给的是 `agent`/`zombie` 这类实体名，
  //   而不是 `@s`/`@e`/`@a` 选择器。站长报的「at 后面的选择器不能补全」就是这条。
  //   选择器参数一律**不配 s**，交给 ParamType.SELECTOR 给 Suggest.selectors。
  { k: 'target', n: '目标', t: 'selector', r: false, d: '@s', h: 'as / at / if entity 用' },
  // ★ 坐标三个占位符共用一组候选：点 X 的那一条会**一次填完 x y z**
  //   （插入文本自带空格，分词后正好占三个词）。
  //   `~ ~ ~` = 原位置、`~ ~-1 ~` = 脚下方块、`^ ^ ^` / `^ ^ ^1` = 按朝向的本地坐标。
  //   也允许只填单个数：数字照常能打。`~~~` 这种不带空格的写法分词后只占 X，
  //   不会报错（只是要再补 Y/Z），所以候选里统一给带空格的整组。
  { k: 'x', n: 'X', r: false, d: '~',
    sv: ['~ ~ ~', '~ ~-1 ~', '^ ^ ^', '^ ^ ^1'],
    sl: ['当前位置', '脚下方块', '朝向起点', '朝向前一格'],
    h: '可点整组，也可手输数字；`~~~` 不写空格也认' },
  { k: 'y', n: 'Y', r: false, d: '~',
    sv: ['~', '~1', '~-1', '^', '^1'],
    sl: ['与 X 同', '上一格', '脚下一格', '朝向基准', '朝向前一格'] },
  { k: 'z', n: 'Z', r: false, d: '~',
    sv: ['~', '~1', '^', '^1'],
    sl: ['与 X 同', '前一格', '朝向基准', '朝向前一格'] },
  { k: 'block', n: '方块', r: false, d: 'stone', s: 'blocks', h: 'if block 用，如 stone / minecraft:diamond_ore' },
  // ── if blocks 用：区域是「两个角 + 一个目标点」共三组坐标 ────────────────
  //   基岩版：execute if blocks <起点 x y z> <终点 x y z> <比对目标 x y z> [all|masked] run …
  //   起点复用上面的 x/y/z，这里补另外两组。
  { k: 'x2', n: '终点 X', r: false, d: '~',
    sv: ['~ ~ ~', '~ ~-1 ~', '~1 ~ ~1'],
    sl: ['整组：当前位置', '整组：脚下方块', '整组：朝 +X 一格'],
    h: 'if blocks 的第二个角；点一下整组填完 x2 y2 z2' },
  { k: 'y2', n: '终点 Y', r: false, d: '~', h: '与终点 X 同' },
  { k: 'z2', n: '终点 Z', r: false, d: '~', h: '与终点 X 同' },
  { k: 'x3', n: '目标 X', r: false, d: '~',
    sv: ['~ ~ ~'], sl: ['当前位置'],
    h: '拿来和上面那块区域逐格比对的落点；点一下整组填完 x3 y3 z3' },
  { k: 'y3', n: '目标 Y', r: false, d: '~', h: '与目标 X 同' },
  { k: 'z3', n: '目标 Z', r: false, d: '~', h: '与目标 X 同' },
  { k: 'scanMode', n: '比对模式', t: 'choice', d: 'all', c: ['all', 'masked'],
    l: ['全部方块都比', '只比非空气方块'], h: 'masked = 目标区域里原本是空气的格子跳过' },
  // ── if score 用 ────────────────────────────────────────────────────────
  //   基岩版：execute if score <目标> <记分项> matches <范围> run …
  //   （也支持 <目标> <记分项> < <目标2> <记分项2>，那种写法用「自定义子命令」档）
  { k: 'objective', n: '记分项', r: false, d: 'scoreboard',
    h: '已存在的计分板目标名，如 scoreboard / kills' },
  { k: 'range', n: '分数范围', r: false, d: '1..',
    sv: ['1..', '1', '..0', '0..10', '1..10'],
    sl: ['至少 1 分', '正好 1 分', '小于等于 0', '0 到 10', '1 到 10'],
    h: 'matches 后面写范围：1.. / ..0 / 5' },
  {
    k: 'prefix', n: '自定义子命令', r: false,
    h: '如 as @a at @s if block ~ ~-1 ~ stone（顺序必须是 align/anchored/as/at/facing/in/positioned/rotated）',
  },
  // ★ run 后面要跟**完整的一条命令**：这里给全库命令关键字 + 中文名，
  //   点一个就进到那条命令自己的参数补全里（引擎对 `execute … run` 之后是递归解析的）。
  { k: 'command', n: '要执行的命令', s: '@commands', h: '如 say 你好；不用写开头的斜杠' },
], [
  { require: { mode: 'as' }, text: 'execute as {target} run {command}' },
  { require: { mode: 'as_at' }, text: 'execute as {target} at @s run {command}' },
  { require: { mode: 'at' }, text: 'execute at {target} run {command}' },
  { require: { mode: 'positioned' }, text: 'execute positioned {x} {y} {z} run {command}' },
  { require: { mode: 'if_block' }, text: 'execute if block {x} {y} {z} {block} run {command}' },
  // if/unless blocks：两块区域逐格比对。三组坐标各占三个词，插入时由 sv 一次填满。
  { require: { mode: 'if_blocks' },
    text: 'execute if blocks {x} {y} {z} {x2} {y2} {z2} {x3} {y3} {z3} {scanMode} run {command}' },
  { require: { mode: 'unless_blocks' },
    text: 'execute unless blocks {x} {y} {z} {x2} {y2} {z2} {x3} {y3} {z3} {scanMode} run {command}' },
  // if score：基岩版用 matches <范围> 形式（另一种 a op b 的写法用「自定义子命令」档）。
  { require: { mode: 'if_score' }, text: 'execute if score {target} {objective} matches {range} run {command}' },
  { require: { mode: 'if_entity' }, text: 'execute if entity {target} run {command}' },
  { require: { mode: 'unless_entity' }, text: 'execute unless entity {target} run {command}' },
  { require: { mode: 'align' }, text: 'execute align xyz run {command}' },
  { require: { mode: 'custom' }, text: 'execute {prefix} run {command}' },
  { text: 'execute run {command}' },
]);

tpl('spreadplayers', '随机散布', CAT.player, [
  { k: 'x', n: '中心 X', d: '~' }, { k: 'z', n: '中心 Z', d: '~' },
  { k: 'spreadDistance', n: '最小间距', t: 'number', d: '10' },
  { k: 'maxRange', n: '散布范围', t: 'number', d: '50' },
  { k: 'target', n: '目标', t: 'selector', d: '@a' },
], 'spreadplayers {x} {z} {spreadDistance} {maxRange} {target}');

variant('inputpermission', '输入权限', CAT.player, [
  { k: 'target', n: '目标', t: 'selector', d: '@a' },
  { k: 'permission', n: '权限项', t: 'choice', d: 'movement', c: ['movement', 'camera'] },
  { k: 'action', n: '操作', t: 'choice', d: 'set', c: ['set', 'query'], h: 'query = 只查询当前状态' },
  { k: 'state', n: '状态', t: 'choice', d: 'disabled', c: ['enabled', 'disabled'] },
], [
  // query 时不写状态（状态只对 set 有意义）
  { require: { action: 'query' }, text: 'inputpermission query {target} {permission}' },
  { require: ['target', 'permission', 'state'], text: 'inputpermission set {target} {permission} {state}' },
  { text: 'inputpermission query @a movement' },
]);

// ⚠️ `team` 是 **Java 版专有**（维基 Commands/team 页首标 {{exclusive|java}}），
//     基岩版没有这条命令。曾经照 Java 写过 team add/join/remove/list/empty/modify 六条，
//     生成的命令在基岩版里全是"未知命令"，已整组删除。
//     同理 `forceload` 也是 Java 专有，基岩版的对应物是 `tickingarea`（见上）。

// ⚠️ 可选参数顺序与默认值按维基 BE 校正：
//      structure save <name> <from> <to> [includeEntities: Boolean] [saveMode] [includeBlocks: Boolean]
//    老写法把 saveMode 放在 includeEntities **前面**（顺序错），
//    且 saveMode 默认写 disk（维基：未指定时默认 memory）。
// ── 结构（save / load / delete 合成一条）──────────────────────────────
//
// ⚠️ save 的参数顺序：name、from、to、includeEntities、saveMode、includeBlocks。
//    老写法把 saveMode 放在 includeEntities **前面**（顺序错），
//    且 saveMode 默认写 disk（维基：未指定时默认 memory）。
variant('structure', '结构', CAT.world, [
  {
    k: 'action', n: '操作', t: 'choice', d: 'save',
    c: ['save', 'load', 'delete'],
    l: ['保存', '加载', '删除'],
  },
  { k: 'name', n: '结构名' },
  { k: 'from', n: '起始坐标', r: false, d: '~ ~ ~' },
  { k: 'to', n: '结束坐标', r: false, d: '~ ~ ~' },
  { k: 'x', n: 'X', r: false, d: '~' },
  { k: 'y', n: 'Y', r: false, d: '~' },
  { k: 'z', n: 'Z', r: false, d: '~' },
  {
    k: 'rotation', n: '旋转', t: 'choice', r: false, d: '0_degrees',
    c: ['0_degrees', '90_degrees', '180_degrees', '270_degrees'],
    l: ['0°', '90°', '180°', '270°'],
  },
  {
    k: 'mirror', n: '镜像', t: 'choice', r: false, d: 'none',
    c: ['none', 'x', 'z', 'xz'],
    l: ['无', 'X 轴', 'Z 轴', 'XZ 轴'],
  },
  {
    k: 'animationMode', n: '生成动画', t: 'choice', r: false, d: 'block_by_block',
    c: ['block_by_block', 'layer_by_layer'],
    l: ['逐方块', '逐层'],
  },
  { k: 'animationSeconds', n: '动画秒数', t: 'number', r: false, d: '0' },
  { k: 'includeEntities', n: '包含实体', t: 'bool', r: false, d: 'false' },
  {
    k: 'saveMode', n: '保存到', t: 'choice', r: false, d: 'memory',
    c: ['memory', 'disk'],
    l: ['内存', '磁盘'],
  },
  { k: 'includeBlocks', n: '包含方块', t: 'bool', r: false, d: 'true' },
], [
  { require: { action: 'delete' }, text: 'structure delete {name}' },
  {
    require: { action: 'load' },
    text: 'structure load {name} {x} {y} {z} {{rotation}} {{mirror}} {{animationMode}} {{animationSeconds}} {{includeEntities}} {{includeBlocks}}',
  },
  {
    require: { action: 'save' },
    text: 'structure save {name} {from} {to} {{includeEntities}} {{saveMode}} {{includeBlocks}}',
  },
  { text: 'structure save {name} {from} {to}' },
]);

// ── 对话（open / change 合成一条）────────────────────────────────────
variant('dialogue', '对话', CAT.player, [
  {
    k: 'action', n: '操作', t: 'choice', d: 'open',
    c: ['open', 'change'],
    l: ['打开', '切换'],
  },
  { k: 'npc', n: 'NPC', t: 'selector', d: '@e[type=npc]' },
  { k: 'player', n: '玩家', t: 'selector', r: false, d: '@s' },
  { k: 'sceneTag', n: '场景标签', r: false, h: '留空 = 用 NPC 自带的对话' },
], [
  { require: { action: 'change' }, text: 'dialogue change {npc} {sceneTag} {{player}}' },
  { text: 'dialogue open {npc} {player} {{sceneTag}}' },
]);

tpl('reload', '重载', CAT.player, [], 'reload');

tpl('function', '执行函数', CAT.player, [
  { k: 'name', n: '函数路径', h: '如 mypack:start' },
], 'function {name}');

// ── 计划任务（delay / on_area_loaded 两个分支、各自 add / clear，合成一条）──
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
]);

// ═════════════════════════════════════════════════════════════════════════════
// 第二轮按维基补的基岩版命令
//
// 这 45 条来自维基 Commands 页的
// "Available in Bedrock Edition and Minecraft Education" 表（BE 列 = yes），
// 每条语法都取自各自的 Commands/<name> 页面原文，没有凭记忆写。
// 详见 Chat_Room/命令助手-命令库维基核对报告.md。
//
// 其中服务器/编辑器专用的（allowlist、stop、project、sendshowstoreoffer…）
// 也一并收录 —— 站长要求"补全原版所有命令"，而且这些在单人开作弊的世界、
// 以及自建 BDS 服务器里都能用。
// ═════════════════════════════════════════════════════════════════════════════

// ── 帮助 ──────────────────────────────────────────────────────────────────
// 维基 BE：`help <command>` 看某条命令的用法；`help [page]` 列出全部命令。
variant('help', '命令帮助', CAT.text, [
  { k: 'command', n: '命令名', r: false, h: '填了就看这条命令的用法；不填则列出全部' },
  { k: 'page', n: '页码', t: 'number', r: false, d: '1' },
], [
  { require: ['command'], text: 'help {command}' },
  { text: 'help {page|1}' },
]);

// ── 玩家能力 ──────────────────────────────────────────────────────────────
// 维基 BE：`ability <player> <ability> [value]` / `ability <player> [ability]`
tpl('ability', '玩家能力', CAT.player, [
  { k: 'player', n: '玩家', t: 'selector', d: '@s' },
  { k: 'ability', n: '能力', r: false, h: '如 mayfly、mute、worldbuilder、invulnerable' },
  { k: 'value', n: '开关', t: 'bool', r: false, d: 'true' },
], 'ability {player} {{ability}} {{value}}');

// ── 服务器白名单 ──────────────────────────────────────────────────────────
// 维基 whitelist 页：BE 用 `allowlist`（whitelist 是它的别名），
// 且 BE **没有** on / off（未实现），只有 add / remove / list / reload。
variant('allowlist', '白名单', CAT.player, [
  { k: 'mode', n: '操作', t: 'choice', d: 'list', c: ['add', 'remove', 'list', 'reload'] },
  { k: 'name', n: '玩家名', r: false, h: 'add / remove 时填；不需要玩家在线' },
], [
  { require: { mode: 'list' }, text: 'allowlist list' },
  { require: { mode: 'reload' }, text: 'allowlist reload' },
  { require: ['name'], text: 'allowlist {mode} {name}' },
  { text: '' },
]);

// ── 瞄准辅助 ──────────────────────────────────────────────────────────────
// 维基 BE：`aimassist <players> clear` / `aimassist <players> set [参数…]`
tpl('aimassist', '瞄准辅助', CAT.player, [
  { k: 'players', n: '玩家', t: 'selector', d: '@s' },
  { k: 'mode', n: '操作', t: 'choice', d: 'clear', c: ['clear', 'set'] },
  { k: 'angleX', n: '水平角度', t: 'number', r: false, h: 'set 时可选' },
  { k: 'angleY', n: '垂直角度', t: 'number', r: false },
  { k: 'distance', n: '最大距离', t: 'number', r: false },
  { k: 'targetMode', n: '目标模式', r: false, h: 'AimAssistTargetMode 枚举' },
  { k: 'presetId', n: '预设 ID', r: false },
], 'aimassist {players} {mode} {{angleX}} {{angleY}} {{distance}} {{targetMode}} {{presetId}}');

// ── 锁定昼夜 ──────────────────────────────────────────────────────────────
// 维基 daylock 页：`daylock [lock]`，alwaysday 是别名。只接受 true / false。
tpl('daylock', '永昼锁定', CAT.world, [
  { k: 'lock', n: '锁定', t: 'bool', r: false, d: 'true' },
], 'daylock {{lock}}');

// ── 清除出生点 ────────────────────────────────────────────────────────────
// 维基 BE：`clearspawnpoint [player]`
tpl('clearspawnpoint', '清除出生点', CAT.world, [
  { k: 'player', n: '玩家', t: 'selector', r: false, d: '@s' },
], 'clearspawnpoint {{player}}');

// ── 连接 WebSocket ────────────────────────────────────────────────────────
// 维基 wsserver 页：`wsserver <serverUri>`，connect 是别名。
tpl('wsserver', 'WebSocket 服务器', CAT.player, [
  { k: 'uri', n: '服务器地址', d: 'ws://localhost:19131', h: '如 ws://localhost:19131' },
], 'wsserver {uri}');

// ── 控制方案 ──────────────────────────────────────────────────────────────
tpl('controlscheme', '相机控制方案', CAT.player, [
  { k: 'players', n: '玩家', t: 'selector', d: '@s' },
  { k: 'mode', n: '操作', t: 'choice', d: 'clear', c: ['clear', 'set'] },
  { k: 'scheme', n: '控制方案', r: false, h: 'set 时必填，见 controlscheme 枚举' },
], 'controlscheme {players} {mode} {{scheme}}');

// ── 管理员 ────────────────────────────────────────────────────────────────
tpl('op', '设为管理员', CAT.player, [
  { k: 'player', n: '玩家', t: 'selector', d: '@s' },
], 'op {player}');

tpl('deop', '撤销管理员', CAT.player, [
  { k: 'player', n: '玩家', t: 'selector', d: '@s' },
], 'deop {player}');

// ── 权限重载 ──────────────────────────────────────────────────────────────
// 维基 permission 页：list / reload / set <player> [等级]；ops 是别名。
variant('permissions', '服务器权限', CAT.player, [
  { k: 'mode', n: '操作', t: 'choice', d: 'list', c: ['list', 'reload', 'set'] },
  { k: 'player', n: '玩家', t: 'selector', r: false, d: '@s' },
  { k: 'level', n: '权限等级', r: false, h: '如 member / operator / visitor' },
], [
  { require: { mode: 'list' }, text: 'permissions list' },
  { require: { mode: 'reload' }, text: 'permissions reload' },
  { require: ['player'], text: 'permissions set {player} {{level}}' },
  { text: '' },
]);

// ── 附魔 ──────────────────────────────────────────────────────────────────
// 维基 BE 两条形式：`enchant <player> <enchantmentId: int> [level]`
//              与 `enchant <player> <enchantmentName: Enchant> [level]`
tpl('enchant', '附魔', CAT.item, [
  { k: 'player', n: '玩家', t: 'selector', d: '@s' },
  { k: 'enchantment', n: '附魔', d: 'sharpness', h: '附魔名（如 sharpness）或数字 ID' },
  { k: 'level', n: '等级', t: 'number', r: false, d: '1' },
], 'enchant {player} {enchantment} {{level}}');

// ── 实体事件 ──────────────────────────────────────────────────────────────
tpl('event', '实体事件', CAT.entity, [
  { k: 'target', n: '目标', t: 'selector', d: '@e' },
  { k: 'eventName', n: '事件名', d: 'minecraft:entity_born', h: '如 minecraft:entity_born' },
], 'event entity {target} {eventName}');

// ── 游戏提示 ──────────────────────────────────────────────────────────────
tpl('gametips', '游戏提示', CAT.player, [
  { k: 'status', n: '状态', t: 'choice', d: 'on', c: ['on', 'off'] },
], 'gametips {status}');

// ── HUD 元素 ──────────────────────────────────────────────────────────────
tpl('hud', 'HUD 元素', CAT.player, [
  { k: 'target', n: '目标', t: 'selector', d: '@s' },
  { k: 'visible', n: '可见性', t: 'choice', d: 'hide', c: ['hide', 'show'] },
  { k: 'element', n: 'HUD 元素', r: false, h: '如 paper_doll、armor、tooltips、crosshair' },
], 'hud {target} {visible} {{element}}');

// ── 世界不可变 ────────────────────────────────────────────────────────────
tpl('immutableworld', '锁定世界', CAT.world, [
  { k: 'value', n: '锁定', t: 'bool', r: false, d: 'true' },
], 'immutableworld {{value}}');

// ── 踢人 ──────────────────────────────────────────────────────────────────
tpl('kick', '踢出玩家', CAT.player, [
  { k: 'target', n: '玩家', t: 'selector', d: '@s' },
  { k: 'reason', n: '原因', t: 'long', r: false, h: '会显示给被踢的玩家' },
], 'kick {target} {{reason}}');

// ── 在线列表 ──────────────────────────────────────────────────────────────
tpl('list', '在线玩家', CAT.player, [], 'list');

// ── 战利品 ────────────────────────────────────────────────────────────────
// 维基 BE 的 TARGET 有 give / insert / spawn / replace block|entity；
// SOURCE 有 kill / loot / mine。这里给最常用的几种组合，不堆满笛卡尔积。
variant('loot', '战利品', CAT.item, [
  { k: 'targetMode', n: '给到哪', t: 'choice', d: 'give', c: ['give', 'insert', 'spawn'] },
  { k: 'player', n: '玩家', t: 'selector', r: false, d: '@s', h: 'give 时用' },
  { k: 'x', n: 'X', r: false, d: '~' }, { k: 'y', n: 'Y', r: false, d: '~' }, { k: 'z', n: 'Z', r: false, d: '~' },
  { k: 'sourceMode', n: '来源', t: 'choice', d: 'loot', c: ['loot', 'kill', 'mine'] },
  { k: 'table', n: '战利品表', r: false, d: 'minecraft:chests/simple_dungeon', s: 'lootTables' },
  { k: 'tool', n: '工具', r: false, s: 'lootTools', h: '仅 mine 用：挖方块时当作手持工具' },
  { k: 'entity', n: '实体', t: 'selector', r: false, d: '@e', h: 'source 选 kill 时填' },
], [
  { require: { sourceMode: 'kill' }, text: 'loot {targetMode} {player} kill {entity}' },
  { require: { sourceMode: 'mine' }, text: 'loot {targetMode} {player} mine {x} {y} {z} {{tool}}' },
  { require: { targetMode: 'give' }, text: 'loot give {player} loot {table}' },
  { require: ['x'], text: 'loot {targetMode} {x} {y} {z} loot {table}' },
  { text: '' },
]);

// ── 生物事件 ──────────────────────────────────────────────────────────────
tpl('mobevent', '生物事件', CAT.entity, [
  { k: 'event', n: '生物事件', d: 'minecraft:pillager_patrols_event', h: '如 minecraft:pillager_patrols_event' },
  { k: 'value', n: '开关', t: 'bool', r: false, d: 'true' },
], 'mobevent {event} {{value}}');

// ── 放置结构 / 地物 ────────────────────────────────────────────────────────
// 维基 BE：place feature / featurerule / jigsaw / structure。
variant('place', '放置地物', CAT.world, [
  { k: 'kind', n: '类型', t: 'choice', d: 'feature', c: ['feature', 'featurerule', 'jigsaw', 'structure'] },
  { k: 'name', n: '名称', d: 'minecraft:oak', h: 'feature 填地物名（如 minecraft:oak）；structure 填结构名' },
  { k: 'x', n: 'X', r: false, d: '~' }, { k: 'y', n: 'Y', r: false, d: '~' }, { k: 'z', n: 'Z', r: false, d: '~' },
  { k: 'pool', n: '拼图池', r: false, h: 'jigsaw 专用，如 minecraft:village/plains/houses' },
  { k: 'jigsawTarget', n: '起始拼图', r: false, h: 'jigsaw 专用' },
  { k: 'maxDepth', n: '最大深度', t: 'number', r: false, d: '7', h: 'jigsaw 专用' },
], [
  { require: { kind: 'jigsaw' }, text: 'place jigsaw {pool} {jigsawTarget} {maxDepth|7} {{x}} {{y}} {{z}}' },
  { require: ['name'], text: 'place {kind} {name} {{x}} {{y}} {{z}}' },
  { text: '' },
]);

// ── 播放动画 ──────────────────────────────────────────────────────────────
tpl('playanimation', '播放动画', CAT.entity, [
  { k: 'entity', n: '实体', t: 'selector', d: '@e' },
  { k: 'animation', n: '动画名', d: 'animation.armor_stand.attack_rot', h: '行为包里的动画名' },
  { k: 'nextState', n: '下一状态', r: false },
  { k: 'blendOutTime', n: '淡出秒数', t: 'number', r: false },
  { k: 'stopExpression', n: '停止表达式', r: false },
  { k: 'controller', n: '控制器', r: false },
], 'playanimation {entity} {animation} {{nextState}} {{blendOutTime}} {{stopExpression}} {{controller}}');

// ── 配方 ──────────────────────────────────────────────────────────────────
// 维基 BE：`recipe give <player> <recipe|*>` / `recipe take ...`。
// `*` 要加引号才不会在部分版本被当通配符吃掉。
variant('recipes', '配方', CAT.item, [
  { k: 'mode', n: '操作', t: 'choice', d: 'give', c: ['give', 'take'] },
  { k: 'player', n: '玩家', t: 'selector', d: '@s' },
  { k: 'recipe', n: '配方', r: false, d: '"*"', h: '填 "*" 表示全部配方；也可填具体配方名' },
], [
  { require: ['recipe'], text: 'recipes {mode} {player} {recipe}' },
  { text: 'recipes {mode} {player} "*"' },
]);

// ── 重载配置 ──────────────────────────────────────────────────────────────
tpl('reloadconfig', '重载配置', CAT.player, [], 'reloadconfig');

// ── 存档备份 ──────────────────────────────────────────────────────────────
// 维基 BE 只有 `save` 一条（1.6.1 加入），子命令用于备份流程。
// ⚠️ 维基没有列出子命令细节，这里按 BDS 的公开用法给 hold / query / resume；
//    如果以后维基补全了，以维基为准。
variant('save', '存档备份', CAT.world, [
  { k: 'mode', n: '操作', t: 'choice', r: false, h: '留空 = 开始保存；hold = 挂起等待复制；query = 查询；resume = 恢复' },
], [
  { require: ['mode'], text: 'save {mode}' },
  { text: 'save' },
]);

// ── 脚本事件 ──────────────────────────────────────────────────────────────
tpl('scriptevent', '脚本事件', CAT.player, [
  { k: 'messageId', n: '事件 ID', d: 'minecraft:example', h: '如 mypack:hello' },
  { k: 'message', n: '消息内容', t: 'long', r: false },
], 'scriptevent {messageId} {{message}}');

// ⚠️ setmovementauthority 已删除（2026-12-11）：
//    官方命令名是 `set_movement_authority`；而网易版核心库 libminecraftpe.so（323 MB）
//    里 `setmovementauthority` 与 `set_movement_authority` **都是 0 次命中**，
//    语言包里也只有文案没有命令。属于"照抄第三方 cmdlib 抄错了"的典型。

// ── 最大玩家数 ────────────────────────────────────────────────────────────
tpl('setmaxplayers', '最大玩家数', CAT.player, [
  { k: 'maxPlayers', n: '最大人数', t: 'number', d: '10' },
], 'setmaxplayers {maxPlayers}');

// ── 个人出生点 ────────────────────────────────────────────────────────────
// 维基 BE：`spawnpoint [player] [spawnPos: x y z]`
variant('spawnpoint', '个人出生点', CAT.world, [
  { k: 'player', n: '玩家', t: 'selector', r: false, d: '@s' },
  { k: 'x', n: 'X', r: false, d: '~' }, { k: 'y', n: 'Y', r: false, d: '~' }, { k: 'z', n: 'Z', r: false, d: '~' },
], [
  { require: ['player', 'x', 'y', 'z'], text: 'spawnpoint {player} {x} {y} {z}' },
  { require: ['player'], text: 'spawnpoint {player}' },
  { require: ['x', 'y', 'z'], text: 'spawnpoint {x} {y} {z}' },
  { text: 'spawnpoint' },
]);

// ── 停止服务器 ────────────────────────────────────────────────────────────
tpl('stop', '停止服务器', CAT.player, [], 'stop');

// ── 检测方块 ──────────────────────────────────────────────────────────────
// ⚠️ 这条在**新版基岩版仍可用**（维基 BE 命令表列着），
//    但官方推荐用 `execute if block` 代替。这里收录是为了"命令库完整"，
//    描述里会说明它属于旧式检测命令。
tpl('testforblock', '检测方块', CAT.world, [
  { k: 'x', n: 'X', d: '~' }, { k: 'y', n: 'Y', d: '~' }, { k: 'z', n: 'Z', d: '~' },
  { k: 'block', n: '方块 ID', s: 'blocks' },
  { k: 'states', n: '方块状态', r: false, s: 'blockStates' },
], 'testforblock {x} {y} {z} {block} {{states}}');

tpl('testforblocks', '检测区域', CAT.world, [
  { k: 'x1', n: '起点 X', d: '~' }, { k: 'y1', n: '起点 Y', d: '~' }, { k: 'z1', n: '起点 Z', d: '~' },
  { k: 'x2', n: '终点 X', d: '~' }, { k: 'y2', n: '终点 Y', d: '~' }, { k: 'z2', n: '终点 Z', d: '~' },
  { k: 'dx', n: '目标 X', d: '~' }, { k: 'dy', n: '目标 Y', d: '~' }, { k: 'dz', n: '目标 Z', d: '~' },
  { k: 'maskMode', n: '比较方式', t: 'choice', r: false, d: 'all', c: ['all', 'masked'] },
], 'testforblocks {x1} {y1} {z1} {x2} {y2} {z2} {dx} {dy} {dz} {{maskMode}}');

// ── 切换天气 ──────────────────────────────────────────────────────────────
tpl('toggledownfall', '切换天气', CAT.world, [], 'toggledownfall');

// ⚠️ transferserver 已删除（2026-12-11）：
//    中国版官方文档明写「未加入 /transfer」，网易核心库 libminecraftpe.so 里
//    `transferserver` **0 次命中**。原来那条的模板还写成了 `transfer {player} …`，
//    实际会拼出 `transferserver transfer @s …` 这种双关键字（本来就不可能跑通）。

// ── 世界建造者 ────────────────────────────────────────────────────────────
tpl('worldbuilder', '世界建造者', CAT.world, [], 'worldbuilder');

// ── 功能域（volumearea，实验性玩法）───────────────────────────────────────
// 来源：第三方 cmdlib 的 `1.18.20.21_volumearea`（属于「实验性玩法命令库」分区），
// 原始带 5 个 pattern：add_rect / list / remove_id / remove_pos / remove_all。
// ⚠️ 实验性命令：需要在世界设置的「实验性玩法」里开启才可用；
//    网易版核心库 libminecraftpe.so 里 `volumearea` 0 次命中（可能被实验开关包住），
//    语言包里有 description，故按"保留待验"处理。
variant('volumearea', '功能域', CAT.world, [
  { k: 'action', n: '操作', t: 'choice', d: 'add', c: ['add', 'list', 'remove', 'remove_all'],
    l: ['添加长方体功能域', '列出功能域', '移除功能域', '移除全部功能域'] },
  { k: 'id', n: '功能域 ID', r: false, d: 'vol1', h: '添加时必填，自定义标识' },
  { k: 'x', n: '起点 X', r: false, d: '~' }, { k: 'y', n: '起点 Y', r: false, d: '~' }, { k: 'z', n: '起点 Z', r: false, d: '~' },
  { k: 'x2', n: '终点 X', r: false, d: '~1' }, { k: 'y2', n: '终点 Y', r: false, d: '~1' }, { k: 'z2', n: '终点 Z', r: false, d: '~1' },
  { k: 'name', n: '区域名', r: false, h: '添加时是可选备注名；按名移除时填要移除的区域名' },
  { k: 'by', n: '移除方式', t: 'choice', r: false, d: 'id', c: ['id', 'pos'],
    l: ['按区域名', '按坐标位置'] },
  { k: 'allDim', n: '范围', t: 'choice', r: false, d: '', c: ['', 'all-dimensions'],
    l: ['当前维度', '全部维度'] },
], [
  { require: { action: 'add' }, text: 'volumearea add {id} {x} {y} {z} {x2} {y2} {z2} {{name}}' },
  { require: { action: 'list' }, text: 'volumearea list {{allDim}}' },
  { require: { action: 'remove', by: 'pos' }, text: 'volumearea remove {x} {y} {z}' },
  { require: { action: 'remove', by: 'id' }, text: 'volumearea remove {name}' },
  { text: 'volumearea remove_all' },
]);

// ══════════════════════════════════════════════════════════════════════════
// 1.20 补齐（来源：命令助手 1.2.14 解密的 cmdlib，那批命令只有中文描述、
//   没有参数结构，参数按基岩版官方语法手写。教育版 / 服务端专有的已剔除。）
// ══════════════════════════════════════════════════════════════════════════

// ── 方块数据标签 / 实体数据标签：两条都已删除（2026-12-11）───────────────
//    `blockdata`、`entitydata` 是 **Java 版专有**（NBT 编辑），基岩版从来没有对应命令：
//    网易版核心库 libminecraftpe.so 里两者都 **0 次命中**，语言包也只有描述没有命令。
//    基岩版要改方块用 `/setblock`、改实体用 `/summon` 或 `/replaceitem`。

// ── 顶部实体方块 ──────────────────────────────────────────────────────────
tpl('gettopsolidblock', '顶部实心方块', CAT.world, [
  { k: 'x', n: 'X', d: '~' }, { k: 'y', n: 'Y', d: '~' }, { k: 'z', n: 'Z', d: '~' },
], 'gettopsolidblock {x} {y} {z}');

// ⚠️ defaultgamemode 已删除（2026-12-11）：**Java 版专有**（改服务器默认游戏模式），
//    基岩版没有对应命令（基岩用 server.properties 的 gamemode）。
//    网易版核心库 libminecraftpe.so 里 `defaultgamemode` **0 次命中**。

// ── 全游戏暂停 ────────────────────────────────────────────────────────────
tpl('globalpause', '全局暂停', CAT.world, [
  { k: 'mode', n: '暂停', t: 'choice', d: 'true', c: ['true', 'false'], h: 'true = 暂停，false = 继续' },
], 'globalpause {mode}');

// ── 出生点查询 ────────────────────────────────────────────────────────────
tpl('getspawnpoint', '获取出生点', CAT.player, [
  { k: 'target', n: '玩家', t: 'selector', d: '@s' },
], 'getspawnpoint {target}');

// ── 无参的几条 ────────────────────────────────────────────────────────────
tpl('position', '坐标开关', CAT.player, [], 'position');

tpl('closechat', '关闭聊天', CAT.text, [], 'closechat');

tpl('getlocalplayername', '本地玩家名', CAT.text, [], 'getlocalplayername');

tpl('getchunks', '已加载区块', CAT.world, [], 'getchunks');

// ── 标签与物品 ────────────────────────────────────────────────────────────
tpl('itemswithtag', '带标签物品', CAT.item, [
  { k: 'tag', n: '标记', h: '如 custom:sword' },
], 'itemswithtag {tag}');

tpl('tagsfromitem', '物品标签', CAT.item, [
  { k: 'item', n: '物品 ID', s: 'items' },
], 'tagsfromitem {item}');

// ── Boss 血条（add / set / remove / list 合成一条）────────────────────
// ★ 2026-12-11 复核：**恢复**。之前按「Wiki 标 {{exclusive|java}}」删过，但两份实测数据都推翻它：
//     原版 `minecraftpe-1.20.1.02.apk` 的语言包里有 `commands.bossbar.description`
//     =「创建和修改 Boss 条」，网易版 `com.netease.x19` 的 zh_CN.lang 里也有同一条，
//     且第三方命令助手 1.2.14 把它当成"只有语言包描述、没有参数语法"的一类收录。
//     → 说明这条命令在基岩版里**是有描述的**，Wiki 的 java 标记只说明**参数语法**没公开。
//     真机若提示未知命令，把本段注释保留、把 variant 注释掉即可（别整段删证据）。
variant('bossbar', 'Boss 血条', CAT.text, [
  {
    k: 'action', n: '操作', t: 'choice', d: 'add',
    c: ['add', 'set', 'remove', 'list'],
    l: ['创建', '修改', '删除', '列表'],
  },
  { k: 'id', n: '血条 ID', r: false, d: 'mybar', h: '自定义标识，后面 set / remove 要用同一个' },
  // ⚠️ 显示名是 JSON 文本组件，不能用 t:'json'（会被再套一层引号）。
  { k: 'name', n: '显示名', t: 'long', r: false, d: '{"text":"Boss"}', h: 'JSON 文本，如 {"text":"末影龙"}；带空格时自己加双引号' },
  {
    k: 'property', n: '属性', t: 'choice', r: false, d: 'color',
    c: ['name', 'color', 'style', 'value', 'max', 'visible', 'players'],
    l: ['显示名', '颜色', '样式', '当前值', '上限', '可见', '可见玩家'],
  },
  { k: 'value', n: '值', r: false, h: 'color: red/blue/green/yellow/purple/white/pink；style: solid/segmented_6/segmented_10/segmented_12/segmented_20；value / max: 数字；visible: true/false；players: 选择器' },
], [
  { require: { action: 'list' }, text: 'bossbar list' },
  { require: { action: 'remove' }, text: 'bossbar remove {id}' },
  { require: { action: 'set' }, text: 'bossbar set {id} {property} {value}' },
  { require: { action: 'add' }, text: 'bossbar add {id} {name}' },
  { text: 'bossbar list' },
]);

// ⚠️ 保持删除（这两组在两份实测语言包里都**查不到**，不是"网易旧列表没有"）：
//     `team` / `teammsg` / `tm` —— 用 tag + scoreboard 替代；
//     `worldborder` —— 基岩版无对应命令；
//     `forceload` —— 用 tickingarea 替代。

// ── 触发器（计分板驱动的玩家自触发命令）──────────────────────────────────────
variant('trigger', '触发器', CAT.score, [
  { k: 'objective', n: '目标名', d: '我的触发器', h: '必须是 trigger 类型的目标' },
  { k: 'mode', n: '操作', t: 'choice', r: false, c: ['add', 'set'], h: '留空 = 直接激活（清零）' },
  { k: 'value', n: '数值', t: 'number', r: false, h: '配合 add / set 使用' },
], [
  { require: ['mode', 'value'], text: 'trigger {objective} {mode} {value}' },
  { require: ['mode'], text: 'trigger {objective} {mode}' },
  { require: ['objective'], text: 'trigger {objective}' },
  { text: 'trigger 我的触发器' },
]);

// ── 成就 ─────────────────────────────────────────────────────────────────
variant('achievement', '成就', CAT.player, [
  { k: 'action', n: '操作', t: 'choice', d: 'give', c: ['give', 'take'], l: ['授予', '删除'] },
  { k: 'player', n: '玩家', t: 'selector', d: '@s' },
  { k: 'name', n: '成就', d: '*' },
], [
  { require: ['action', 'player', 'name'], text: 'achievement {action} {player} {name}' },
  { text: 'achievement give @s *' },
]);

// ── 世界年龄 ─────────────────────────────────────────────────────────────
variant('world_age', '世界年龄', CAT.world, [
  { k: 'action', n: '操作', t: 'choice', d: 'query', c: ['set', 'add', 'query'], l: ['设置', '增加', '查询'] },
  { k: 'value', n: '数值', t: 'number', r: false, d: '0' },
], [
  { require: { action: 'query' }, text: 'world_age query' },
  { require: ['value'], text: 'world_age {action} {value}' },
  { text: 'world_age query' },
]);

// ── 粒子发射器 ───────────────────────────────────────────────────────────
variant('spawnParticleEmitter', '粒子发射器', CAT.fx, [
  { k: 'player', n: '玩家', t: 'selector', d: '@a' },
  { k: 'effect', n: '效果', s: 'particles' },
  { k: 'x', n: 'X', r: false, d: '~' },
  { k: 'y', n: 'Y', r: false, d: '~' },
  { k: 'z', n: 'Z', r: false, d: '~' },
], [
  { require: ['player', 'effect'], text: 'spawnParticleEmitter {player} {effect} {x} {y} {z}' },
  { text: 'spawnParticleEmitter @a minecraft:water_drip_particle' },
]);

// ── 清除 Realm 事件 ──────────────────────────────────────────────────────
tpl('clearrealmevents', 'Realm 事件', CAT.world, [], 'clearrealmevents');

// 把中文名挂到每条命令上。
// 放在最后统一做，而不是在 72 处定义里各写一遍 —— 那样漏一条都不会被发现，
// 而这里可以对"表里有命令名却没配中文名"直接报错。
for (const c of commands) {
  const cn = COMMAND_CN[c.keyword];
  if (cn) c.aliases = cn.split('/').map((s) => s.trim()).filter(Boolean);
}

// 自检：任何一条命令缺中文名就直接失败，避免以后新增命令忘了配。
{
  const missing = commands.filter((c) => !c.aliases || c.aliases.length === 0).map((c) => c.keyword);
  if (missing.length) {
    throw new Error(`这些命令没有配中文名（请在 COMMAND_CN 里补）：${missing.join(', ')}`);
  }
}

export { commands };
