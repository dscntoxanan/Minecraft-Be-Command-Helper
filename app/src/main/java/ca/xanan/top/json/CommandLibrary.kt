package ca.xanan.top.json

/**
 * 参数类型 —— 同时驱动"界面生成什么控件"和"生成命令时怎么输出"。
 */
enum class ParamType {
    /** 单行文本，生成时原样输出（如玩家名、物品 ID）。 */
    TEXT,

    /** 可能含空格或中文的文本，界面给更大一点的输入框。 */
    LONG_TEXT,

    /** 数字（整数）：坐标偏移、数量、等级。 */
    NUMBER,

    /** 布尔开关，生成 true / false。 */
    BOOLEAN,

    /** 多选一，界面用下拉框。 */
    CHOICE,

    /** JSON 文本块，界面给代码编辑器。 */
    JSON,

    /** 目标选择器，给常用值快捷按钮（@a/@p/@s/@e/@r）。 */
    SELECTOR
}

/**
 * 一个参数的声明。
 *
 * @param key              取值用的键，也是批量模板里占位符的名字
 * @param label            界面上显示的中文名
 * @param type             控件类型
 * @param required         是否必填（必填为空时不生成命令，并给出提示）
 * @param defaultValue     默认值
 * @param choices          当 type 为 CHOICE 时的候选值
 * @param hint             输入框的提示文字，通常填取值范围
 * @param suggestions      **自动补全**的候选值（点击即插入的是它们）
 * @param suggestionLabels 与 [suggestions] 一一对应的显示名（通常是中文名），
 *                         界面显示中文、插入英文 ID
 */
data class CommandParam(
    val key: String,
    val label: String,
    val type: ParamType = ParamType.TEXT,
    val required: Boolean = true,
    val defaultValue: String = "",
    val choices: List<String> = emptyList(),
    val hint: String = "",
    val suggestions: List<String> = emptyList(),
    val suggestionLabels: List<String> = emptyList()
)

/**
 * 一条命令的**一条语法模板**。
 *
 * 只有用 `variants` 声明的命令才有（execute / scoreboard / time / title …）。
 * [text] 是原始模板，形如 `execute if block {x} {y} {z} {block} run {command}`；
 * 补全引擎拿它做**逐词对齐**，算出"玩家现在打到第几个参数"。
 *
 * @param text    模板原文，`{key}` 是占位符，其余是字面量
 * @param require 这条模板的触发条件（取自参数值），如 `mode = "if_block"`
 */
data class CommandVariant(
    val text: String,
    val require: Map<String, String> = emptyMap()
)

/**
 * 一条命令的"元数据 + 生成规则"。
 *
 * [build] 是纯函数：给一组参数值，产出可以直接粘进游戏的一整条命令。
 * 返回 null 表示参数不合法（例如必填项没填），由界面统一提示。
 */
data class CommandSpec(
    /** 命令关键字，如 `give`、`titleraw`。 */
    val keyword: String,

    /** 中文说明，用于列表展示与搜索。 */
    val description: String,

    /** 分组名，界面上按组排列。 */
    val category: String,

    /**
     * 命令的**中文名 / 别名**（可多个）。
     *
     * 玩家会在输入框里打 `/粒子` 想找 `particle`，所以命令名也要能按中文匹配。
     * 注意：**插入的永远是 [keyword]**，中文名只用于搜索与展示 ——
     * 把中文名当命令发出去游戏是不认的。
     */
    val aliases: List<String> = emptyList(),

    /** 参数声明，顺序即界面顺序。 */
    val params: List<CommandParam>,

    /** 这条命令是否涉及 JSON 参数（界面上用来打标记）。 */
    val usesJson: Boolean = false,

    /**
     * 同一族命令里**其他**能做同一件事、但写法不同的关键字。
     *
     * 存在的理由：有些命令成对出现，名字只差几个字母、用途却不同 ——
     * 典型是 title（纯文本）/ titleraw（JSON，支持颜色）、
     * tell（纯文本私聊）/ tellraw（JSON 私聊）。
     * 玩家手打 /title 时如果直接进入 title 的参数阶段，等于**替他做了决定**：
     * 他多半想要的是能上色的 titleraw，却发现填完参数生成的命令没有颜色。
     *
     * 所以在补全里，只要输入**正好是这条命令的关键字**且本字段非空，
     * 就先让用户选一遍（见 CommandCompletion 的命令族分支）。
     *
     * 只需写在"基准"那条上（title / tell），不需要两边互指。
     */
    val alternatives: List<String> = emptyList(),

    /**
     * 命令族选项里的**一句话差异说明**，例如"纯文本""JSON（可上色）"。
     * 只在这一族被展示给用户选择时用到；为空时只显示关键字本身。
     */
    val variantNote: String = "",

    /**
     * 这条命令的**语法模板列表**（只有用 `variants` 声明的命令才有）。
     *
     * 存在的理由：有些命令的参数是"所有子命令的并集"（execute 有 8 个参数，
     * 但任何一条具体写法只用到其中几个），补全若按**位置**数下标必然错位：
     * `/execute positioned ` 的第 1 位被当成 target（给 `@s`/`@e`），
     * 实际该填的是 x 坐标；`/execute if block ` 更是整体偏了两个位置。
     *
     * 这里把模板原样带出来，补全引擎就能逐词对齐字面量、直接算出下一个参数。
     */
    val variants: List<CommandVariant> = emptyList(),

    /** 生成命令。返回 null 表示参数不合法。 */
    val build: (Map<String, String>) -> String?
) {

    /** 需要用户必须填写的参数键。 */
    val requiredKeys: List<CommandParam> get() = params.filter { it.required }

    /** 收集缺失的必填参数，供界面一次性提示。 */
    fun missingRequired(values: Map<String, String>): List<CommandParam> =
        requiredKeys.filter { values[it.key].isNullOrBlank() }

    /** 用默认值初始化一份参数表。 */
    fun defaultValues(): Map<String, String> =
        params.associate { it.key to it.defaultValue }

    /**
     * 生成这条命令的**语法模板**，形如：
     * ```
     * scoreboard players test <对象:实体> <记分项> <最小值:整数> [*]
     * ```
     *
     * 从参数声明自动生成，所以新增命令时帮助面板自动就有，不会出现
     * "加了命令忘了写帮助"。必填写成 `<标签:类型>`，可选写成 `<标签:类型?>`。
     */
    fun syntaxTemplate(): String {
        val sb = StringBuilder(keyword)
        params.forEach { param ->
            if (!param.required && param.defaultValue.isNotEmpty()) return@forEach
            val typeName = when (param.type) {
                ParamType.TEXT, ParamType.LONG_TEXT -> "文本"
                ParamType.NUMBER -> "整数"
                ParamType.BOOLEAN -> "true/false"
                // 有中文标签就显示中文，玩家不用去猜 add/remove 是什么
                ParamType.CHOICE ->
                    (param.suggestionLabels.ifEmpty { param.choices }).joinToString("/")
                ParamType.JSON -> "JSON"
                ParamType.SELECTOR -> "实体"
            }
            sb.append(' ').append('<').append(param.label).append(':').append(typeName)
                .append(if (param.required) "" else "?").append('>')
        }
        return sb.toString()
    }

    /** 参数说明列表（给帮助面板用）：标签 -> 说明。 */
    fun paramDoc(): List<Pair<String, String>> = params.map { param ->
        val typeName = when (param.type) {
            ParamType.TEXT, ParamType.LONG_TEXT -> "文本"
            ParamType.NUMBER -> "整数"
            ParamType.BOOLEAN -> "true / false"
            ParamType.CHOICE ->
                (param.suggestionLabels.ifEmpty { param.choices }).joinToString(" / ")
            ParamType.JSON -> "JSON 组件"
            ParamType.SELECTOR -> "目标选择器"
        }
        val required = if (param.required) "必填" else "可选"
        val hint = param.hint.takeIf { it.isNotBlank() }?.let { "\u3000$it" } ?: ""
        param.label to "$required · $typeName$hint"
    }
}

/**
 * 取值工具：去空白，空串按"未填"处理。
 *
 * 独立成顶层函数而不是 [CommandSpec] 的成员扩展，是因为 [CommandSpec] 的 build
 * lambda 是外部传入的，成员扩展在 lambda 里解析不到（Kotlin 的作用域规则）。
 */
internal fun Map<String, String>.v(key: String): String = this[key]?.trim().orEmpty()

/** 取值，空时用 [fallback]。 */
internal fun Map<String, String>.vOr(key: String, fallback: String): String =
    v(key).ifEmpty { fallback }

/**
 * 全部内置命令规格。
 *
 * ⚠️ **本文件由工具生成，不要手改**（改完下次生成会被覆盖）。
 *    数据与生成器：`tools/commands/`（`commands.data.mjs` + `gen-commands.mjs`）。
 *
 * 语法按基岩版**新版**整理：`titleraw` 的四个位置参数、`give` 的
 * `[数量][数据值][组件JSON]` 顺序、`execute` 的子命令式新语法（`as`/`at`/`if`/`run`）。
 */
object CommandLibrary {

    /** 全部分组名，按展示顺序排列。 */
    val categories: List<String> = listOf(
        "文本显示",
        "物品",
        "计分板",
        "世界与方块",
        "实体与效果",
        "特效与音效",
        "玩家与游戏规则"
    )

    /** 所有命令。 */
    val all: List<CommandSpec> = listOf(

        CommandSpec(
            keyword = "titleraw",
            description = "JSON 标题",
            category = "文本显示",
            aliases = listOf("标题", "大字", "屏幕文字"),
            usesJson = true,
            variantNote = "JSON（可上色）",
            params = listOf(
                CommandParam(
                    key = "target",
                    label = "目标",
                    type = ParamType.SELECTOR,
                    defaultValue = "@a"
                ),
                CommandParam(
                    key = "position",
                    label = "显示位置",
                    type = ParamType.CHOICE,
                    defaultValue = "title",
                    choices = listOf("title", "subtitle", "actionbar")
                ),
                CommandParam(
                    key = "action",
                    label = "操作",
                    type = ParamType.CHOICE,
                    defaultValue = "show",
                    choices = listOf("show", "times", "clear", "reset"),
                    hint = "show = 直接显示后面的 JSON；times/clear/reset 见各自写法"
                ),
                CommandParam(
                    key = "json",
                    label = "JSON 组件",
                    type = ParamType.JSON,
                    required = false,
                    hint = "显示模式下必填，如 {\"rawtext\":[{\"text\":\"你好\"}]}"
                ),
                CommandParam(
                    key = "fadeIn",
                    label = "淡入（tick）",
                    type = ParamType.NUMBER,
                    required = false,
                    defaultValue = "10"
                ),
                CommandParam(
                    key = "stay",
                    label = "停留（tick）",
                    type = ParamType.NUMBER,
                    required = false,
                    defaultValue = "70"
                ),
                CommandParam(
                    key = "fadeOut",
                    label = "淡出（tick）",
                    type = ParamType.NUMBER,
                    required = false,
                    defaultValue = "20"
                ),
            ),
            variants = listOf(
                CommandVariant("titleraw {target} clear", require = mapOf("action" to "clear")),
                CommandVariant("titleraw {target} reset", require = mapOf("action" to "reset")),
                CommandVariant("titleraw {target} times {fadeIn|10} {stay|70} {fadeOut|20}", require = mapOf("action" to "times")),
                CommandVariant("titleraw {target} {position} {json}", require = mapOf("0" to "json")),
                CommandVariant("")
            )
        ) { v ->
            if (v.vOr("action", "") == "clear") {
                if (!(v.v("target").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("titleraw")
                sb.append(" ").append(v.v("target") + " clear")
                return@CommandSpec sb.toString()
            }
            if (v.vOr("action", "") == "reset") {
                if (!(v.v("target").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("titleraw")
                sb.append(" ").append(v.v("target") + " reset")
                return@CommandSpec sb.toString()
            }
            if (v.vOr("action", "") == "times") {
                if (!(v.v("target").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("titleraw")
                sb.append(" ").append(v.v("target") + " times " + v.vOr("fadeIn", "10") + " " + v.vOr("stay", "70") + " " + v.vOr("fadeOut", "20"))
                return@CommandSpec sb.toString()
            }
            if (v.v("json").isNotEmpty()) {
                if (!(v.v("target").isNotEmpty() && v.v("position").isNotEmpty() && v.v("json").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("titleraw")
                sb.append(" ").append(v.v("target") + " " + v.v("position") + " " + v.v("json"))
                return@CommandSpec sb.toString()
            }
            return@CommandSpec null
        },

        CommandSpec(
            keyword = "tellraw",
            description = "JSON 消息",
            category = "文本显示",
            aliases = listOf("聊天消息", "发消息"),
            usesJson = true,
            variantNote = "JSON（可上色）",
            params = listOf(
                CommandParam(
                    key = "target",
                    label = "目标",
                    type = ParamType.SELECTOR,
                    defaultValue = "@a"
                ),
                CommandParam(
                    key = "json",
                    label = "JSON 组件",
                    type = ParamType.JSON
                ),
            )
        ) { v ->
            if (!(v.v("target").isNotEmpty() && v.v("json").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("tellraw")
            sb.append(" ").append(v.v("target") + " " + v.v("json"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "title",
            description = "标题",
            category = "文本显示",
            aliases = listOf("标题文字"),
            alternatives = listOf("titleraw"),
            variantNote = "纯文本",
            params = listOf(
                CommandParam(
                    key = "target",
                    label = "目标",
                    type = ParamType.SELECTOR,
                    defaultValue = "@a"
                ),
                CommandParam(
                    key = "position",
                    label = "显示位置",
                    type = ParamType.CHOICE,
                    defaultValue = "title",
                    choices = listOf("title", "subtitle", "actionbar")
                ),
                CommandParam(
                    key = "action",
                    label = "操作",
                    type = ParamType.CHOICE,
                    defaultValue = "show",
                    choices = listOf("show", "times", "clear", "reset"),
                    hint = "show = 直接显示后面的文本；times = 设置淡入停留淡出；clear / reset 不需要文本"
                ),
                CommandParam(
                    key = "text",
                    label = "文本",
                    type = ParamType.LONG_TEXT,
                    required = false,
                    hint = "show 模式下必填；times / clear / reset 不需要"
                ),
                CommandParam(
                    key = "fadeIn",
                    label = "淡入（tick）",
                    type = ParamType.NUMBER,
                    required = false,
                    defaultValue = "10"
                ),
                CommandParam(
                    key = "stay",
                    label = "停留（tick）",
                    type = ParamType.NUMBER,
                    required = false,
                    defaultValue = "70"
                ),
                CommandParam(
                    key = "fadeOut",
                    label = "淡出（tick）",
                    type = ParamType.NUMBER,
                    required = false,
                    defaultValue = "20"
                ),
            ),
            variants = listOf(
                CommandVariant("title {target} clear", require = mapOf("action" to "clear")),
                CommandVariant("title {target} reset", require = mapOf("action" to "reset")),
                CommandVariant("title {target} times {fadeIn|10} {stay|70} {fadeOut|20}", require = mapOf("action" to "times")),
                CommandVariant("title {target} {position} {text}", require = mapOf("0" to "text")),
                CommandVariant("")
            )
        ) { v ->
            if (v.vOr("action", "") == "clear") {
                if (!(v.v("target").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("title")
                sb.append(" ").append(v.v("target") + " clear")
                return@CommandSpec sb.toString()
            }
            if (v.vOr("action", "") == "reset") {
                if (!(v.v("target").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("title")
                sb.append(" ").append(v.v("target") + " reset")
                return@CommandSpec sb.toString()
            }
            if (v.vOr("action", "") == "times") {
                if (!(v.v("target").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("title")
                sb.append(" ").append(v.v("target") + " times " + v.vOr("fadeIn", "10") + " " + v.vOr("stay", "70") + " " + v.vOr("fadeOut", "20"))
                return@CommandSpec sb.toString()
            }
            if (v.v("text").isNotEmpty()) {
                if (!(v.v("target").isNotEmpty() && v.v("position").isNotEmpty() && v.v("text").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("title")
                sb.append(" ").append(v.v("target") + " " + v.v("position") + " " + v.v("text"))
                return@CommandSpec sb.toString()
            }
            return@CommandSpec null
        },

        CommandSpec(
            keyword = "say",
            description = "系统广播",
            category = "文本显示",
            aliases = listOf("广播", "喊话"),
            params = listOf(
                CommandParam(
                    key = "message",
                    label = "消息内容",
                    type = ParamType.LONG_TEXT
                ),
            )
        ) { v ->
            if (!(v.v("message").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("say")
            sb.append(" ").append(v.v("message"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "tell",
            description = "私聊",
            category = "文本显示",
            aliases = listOf("私聊", "悄悄话"),
            alternatives = listOf("tellraw"),
            variantNote = "纯文本",
            params = listOf(
                CommandParam(
                    key = "target",
                    label = "目标",
                    type = ParamType.SELECTOR,
                    defaultValue = "@a"
                ),
                CommandParam(
                    key = "message",
                    label = "消息内容",
                    type = ParamType.LONG_TEXT
                ),
            )
        ) { v ->
            if (!(v.v("target").isNotEmpty() && v.v("message").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("tell")
            sb.append(" ").append(v.v("target") + " " + v.v("message"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "me",
            description = "动作发言",
            category = "文本显示",
            aliases = listOf("动作发言"),
            params = listOf(
                CommandParam(
                    key = "action",
                    label = "动作描述",
                    type = ParamType.LONG_TEXT
                ),
            )
        ) { v ->
            if (!(v.v("action").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("me")
            sb.append(" ").append(v.v("action"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "give",
            description = "给予物品",
            category = "物品",
            aliases = listOf("给予", "给物品"),
            usesJson = true,
            params = listOf(
                CommandParam(
                    key = "target",
                    label = "目标",
                    type = ParamType.SELECTOR,
                    defaultValue = "@s"
                ),
                CommandParam(
                    key = "item",
                    label = "物品 ID",
                    hint = "如 diamond_sword，可带命名空间 minecraft:",
                    suggestions = Suggest.giveableItems.map { it.id },
                    suggestionLabels = Suggest.giveableItems.map { it.name }
                ),
                CommandParam(
                    key = "amount",
                    label = "数量",
                    type = ParamType.NUMBER,
                    required = false,
                    defaultValue = "1"
                ),
                CommandParam(
                    key = "data",
                    label = "数据值",
                    type = ParamType.NUMBER,
                    required = false,
                    defaultValue = "0"
                ),
                CommandParam(
                    key = "components",
                    label = "组件 JSON",
                    type = ParamType.JSON,
                    required = false,
                    hint = "如 {\"item_name\":\"宝剑\"}",
                    suggestions = listOf("{\"item_name\":\"名刀·村正\"}", "{\"item_name\":\"宝剑\",\"enchantments\":[{\"id\":\"sharpness\",\"lvl\":5}]}", "{\"minecraft:can_destroy\":{\"blocks\":[\"dirt\"]}}")
                ),
            ),
            variants = listOf(
                CommandVariant("give {target} {item} {amount|1} {data|0} {components}", require = mapOf("0" to "components")),
                CommandVariant("give {target} {item} {amount|1}", require = mapOf("0" to "item")),
                CommandVariant("")
            )
        ) { v ->
            if (v.v("components").isNotEmpty()) {
                if (!(v.v("target").isNotEmpty() && v.v("item").isNotEmpty() && v.v("components").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("give")
                sb.append(" ").append(v.v("target") + " " + v.v("item") + " " + v.vOr("amount", "1") + " " + v.vOr("data", "0") + " " + v.v("components"))
                return@CommandSpec sb.toString()
            }
            if (v.v("item").isNotEmpty()) {
                if (!(v.v("target").isNotEmpty() && v.v("item").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("give")
                sb.append(" ").append(v.v("target") + " " + v.v("item") + " " + v.vOr("amount", "1"))
                return@CommandSpec sb.toString()
            }
            return@CommandSpec null
        },

        CommandSpec(
            keyword = "replaceitem",
            description = "替换物品",
            category = "物品",
            aliases = listOf("替换物品"),
            usesJson = true,
            params = listOf(
                CommandParam(
                    key = "kind",
                    label = "类型",
                    type = ParamType.CHOICE,
                    defaultValue = "entity",
                    choices = listOf("entity", "block"),
                    hint = "entity = 换实体身上的；block = 换容器方块里的"
                ),
                CommandParam(
                    key = "target",
                    label = "目标实体",
                    type = ParamType.SELECTOR,
                    required = false,
                    defaultValue = "@s"
                ),
                CommandParam(
                    key = "x",
                    label = "X",
                    required = false,
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "y",
                    label = "Y",
                    required = false,
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "z",
                    label = "Z",
                    required = false,
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "slotType",
                    label = "槽位类型",
                    required = false,
                    defaultValue = "slot.weapon.mainhand",
                    hint = "如 slot.container、slot.armor.head、slot.hotbar"
                ),
                CommandParam(
                    key = "slotId",
                    label = "槽位序号",
                    type = ParamType.NUMBER,
                    required = false,
                    defaultValue = "0"
                ),
                CommandParam(
                    key = "item",
                    label = "物品 ID",
                    suggestions = Suggest.giveableItems.map { it.id },
                    suggestionLabels = Suggest.giveableItems.map { it.name }
                ),
                CommandParam(
                    key = "amount",
                    label = "数量",
                    type = ParamType.NUMBER,
                    required = false,
                    defaultValue = "1"
                ),
                CommandParam(
                    key = "data",
                    label = "数据值",
                    type = ParamType.NUMBER,
                    required = false,
                    defaultValue = "0"
                ),
                CommandParam(
                    key = "components",
                    label = "组件 JSON",
                    type = ParamType.JSON,
                    required = false
                ),
            ),
            variants = listOf(
                CommandVariant("replaceitem block {x} {y} {z} slot.container {slotId|0} {item} {{amount}} {{data}} {{components}}", require = mapOf("kind" to "block")),
                CommandVariant("replaceitem entity {target} {slotType} {slotId|0} {item} {{amount}} {{data}} {{components}}", require = mapOf("0" to "target", "1" to "slotType", "2" to "item")),
                CommandVariant("")
            )
        ) { v ->
            if (v.vOr("kind", "") == "block") {
                if (!(v.v("x").isNotEmpty() && v.v("y").isNotEmpty() && v.v("z").isNotEmpty() && v.v("item").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("replaceitem")
                sb.append(" ").append("block " + v.v("x") + " " + v.v("y") + " " + v.v("z") + " slot.container " + v.vOr("slotId", "0") + " " + v.v("item"))
                if (v.v("amount").isNotEmpty()) sb.append(" ").append(v.v("amount"))
                if (v.v("data").isNotEmpty()) sb.append(" ").append(v.v("data"))
                if (v.v("components").isNotEmpty()) sb.append(" ").append(v.v("components"))
                return@CommandSpec sb.toString()
            }
            if (v.v("target").isNotEmpty() && v.v("slotType").isNotEmpty() && v.v("item").isNotEmpty()) {
                if (!(v.v("target").isNotEmpty() && v.v("slotType").isNotEmpty() && v.v("item").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("replaceitem")
                sb.append(" ").append("entity " + v.v("target") + " " + v.v("slotType") + " " + v.vOr("slotId", "0") + " " + v.v("item"))
                if (v.v("amount").isNotEmpty()) sb.append(" ").append(v.v("amount"))
                if (v.v("data").isNotEmpty()) sb.append(" ").append(v.v("data"))
                if (v.v("components").isNotEmpty()) sb.append(" ").append(v.v("components"))
                return@CommandSpec sb.toString()
            }
            return@CommandSpec null
        },

        CommandSpec(
            keyword = "clear",
            description = "清除物品",
            category = "物品",
            aliases = listOf("清空物品", "清除物品"),
            params = listOf(
                CommandParam(
                    key = "target",
                    label = "目标",
                    type = ParamType.SELECTOR,
                    defaultValue = "@s"
                ),
                CommandParam(
                    key = "item",
                    label = "物品 ID",
                    required = false,
                    hint = "留空 = 清空全部物品",
                    suggestions = Suggest.giveableItems.map { it.id },
                    suggestionLabels = Suggest.giveableItems.map { it.name }
                ),
                CommandParam(
                    key = "data",
                    label = "数据值",
                    type = ParamType.NUMBER,
                    required = false,
                    defaultValue = "0"
                ),
                CommandParam(
                    key = "maxCount",
                    label = "最多清除数量",
                    type = ParamType.NUMBER,
                    required = false,
                    defaultValue = "-1",
                    hint = "填 -1 清除全部；填 0 只统计数量不清除"
                ),
            ),
            variants = listOf(
                CommandVariant("clear {target} {item} {data|0} {maxCount|-1}", require = mapOf("0" to "item")),
                CommandVariant("clear {target}")
            )
        ) { v ->
            if (v.v("item").isNotEmpty()) {
                if (!(v.v("target").isNotEmpty() && v.v("item").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("clear")
                sb.append(" ").append(v.v("target") + " " + v.v("item") + " " + v.vOr("data", "0") + " " + v.vOr("maxCount", "-1"))
                return@CommandSpec sb.toString()
            }
            if (!(v.v("target").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("clear")
            sb.append(" ").append(v.v("target"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "scoreboard",
            description = "计分板",
            category = "计分板",
            aliases = listOf("计分板", "记分板"),
            params = listOf(
                CommandParam(
                    key = "branch",
                    label = "对象",
                    type = ParamType.CHOICE,
                    defaultValue = "objectives",
                    choices = listOf("objectives", "players"),
                    suggestions = listOf("objectives", "players"),
                    suggestionLabels = listOf("目标", "玩家")
                ),
                CommandParam(
                    key = "action",
                    label = "操作",
                    type = ParamType.CHOICE,
                    defaultValue = "add",
                    choices = listOf("add", "remove", "list", "setdisplay", "set", "reset", "test", "operation", "random"),
                    suggestions = listOf("add", "remove", "list", "setdisplay", "set", "reset", "test", "operation", "random"),
                    suggestionLabels = listOf("新建", "删除", "列表", "显示位置", "设定", "重置", "检测", "运算", "随机")
                ),
                CommandParam(
                    key = "objective",
                    label = "目标",
                    defaultValue = "obj"
                ),
                CommandParam(
                    key = "criteria",
                    label = "准则",
                    type = ParamType.CHOICE,
                    required = false,
                    defaultValue = "dummy",
                    choices = listOf("dummy")
                ),
                CommandParam(
                    key = "player",
                    label = "对象",
                    required = false,
                    defaultValue = "@s"
                ),
                CommandParam(
                    key = "score",
                    label = "分数",
                    type = ParamType.NUMBER,
                    required = false,
                    defaultValue = "0"
                ),
                CommandParam(
                    key = "min",
                    label = "最小值",
                    type = ParamType.NUMBER,
                    required = false,
                    defaultValue = "1"
                ),
                CommandParam(
                    key = "max",
                    label = "最大值",
                    required = false,
                    defaultValue = "1",
                    hint = "填 * 表示不设上限"
                ),
                CommandParam(
                    key = "slot",
                    label = "显示位置",
                    type = ParamType.CHOICE,
                    required = false,
                    defaultValue = "sidebar",
                    choices = listOf("sidebar", "list", "belowname"),
                    suggestions = listOf("sidebar", "list", "belowname"),
                    suggestionLabels = listOf("侧边栏", "玩家列表", "头顶名字")
                ),
                CommandParam(
                    key = "order",
                    label = "排序",
                    type = ParamType.CHOICE,
                    required = false,
                    defaultValue = "ascending",
                    choices = listOf("ascending", "descending"),
                    suggestions = listOf("ascending", "descending"),
                    suggestionLabels = listOf("升序", "降序")
                ),
                CommandParam(
                    key = "operator",
                    label = "运算符",
                    type = ParamType.CHOICE,
                    required = false,
                    defaultValue = "=",
                    choices = listOf("=", "+=", "-=", "*=", "/=", "%=", "><", "<", ">")
                ),
                CommandParam(
                    key = "source",
                    label = "来源对象",
                    required = false,
                    defaultValue = "@s"
                ),
                CommandParam(
                    key = "sourceObjective",
                    label = "来源目标",
                    required = false
                ),
            ),
            variants = listOf(
                CommandVariant("scoreboard objectives list", require = mapOf("branch" to "objectives", "action" to "list")),
                CommandVariant("scoreboard objectives remove {objective}", require = mapOf("branch" to "objectives", "action" to "remove")),
                CommandVariant("scoreboard objectives setdisplay belowname {objective}", require = mapOf("branch" to "objectives", "action" to "setdisplay", "slot" to "belowname")),
                CommandVariant("scoreboard objectives setdisplay {slot} {objective} {order|ascending}", require = mapOf("branch" to "objectives", "action" to "setdisplay")),
                CommandVariant("scoreboard objectives add {objective} {criteria|dummy}", require = mapOf("branch" to "objectives")),
                CommandVariant("scoreboard players test {player} {objective} {min} {max}", require = mapOf("branch" to "players", "action" to "test")),
                CommandVariant("scoreboard players operation {player} {objective} {operator} {source} {sourceObjective}", require = mapOf("branch" to "players", "action" to "operation")),
                CommandVariant("scoreboard players random {player} {objective} {min} {max}", require = mapOf("branch" to "players", "action" to "random")),
                CommandVariant("scoreboard players reset {player} {{objective}}", require = mapOf("branch" to "players", "action" to "reset")),
                CommandVariant("scoreboard players list {{player}}", require = mapOf("branch" to "players", "action" to "list")),
                CommandVariant("scoreboard players {action} {player} {objective} {score}", require = mapOf("branch" to "players")),
                CommandVariant("scoreboard objectives list")
            )
        ) { v ->
            if (v.vOr("branch", "") == "objectives" && v.vOr("action", "") == "list") {
                val sb = StringBuilder("scoreboard")
                sb.append(" ").append("objectives list")
                return@CommandSpec sb.toString()
            }
            if (v.vOr("branch", "") == "objectives" && v.vOr("action", "") == "remove") {
                if (!(v.v("objective").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("scoreboard")
                sb.append(" ").append("objectives remove " + v.v("objective"))
                return@CommandSpec sb.toString()
            }
            if (v.vOr("branch", "") == "objectives" && v.vOr("action", "") == "setdisplay" && v.vOr("slot", "") == "belowname") {
                if (!(v.v("objective").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("scoreboard")
                sb.append(" ").append("objectives setdisplay belowname " + v.v("objective"))
                return@CommandSpec sb.toString()
            }
            if (v.vOr("branch", "") == "objectives" && v.vOr("action", "") == "setdisplay") {
                if (!(v.v("slot").isNotEmpty() && v.v("objective").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("scoreboard")
                sb.append(" ").append("objectives setdisplay " + v.v("slot") + " " + v.v("objective") + " " + v.vOr("order", "ascending"))
                return@CommandSpec sb.toString()
            }
            if (v.vOr("branch", "") == "objectives") {
                if (!(v.v("objective").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("scoreboard")
                sb.append(" ").append("objectives add " + v.v("objective") + " " + v.vOr("criteria", "dummy"))
                return@CommandSpec sb.toString()
            }
            if (v.vOr("branch", "") == "players" && v.vOr("action", "") == "test") {
                if (!(v.v("player").isNotEmpty() && v.v("objective").isNotEmpty() && v.v("min").isNotEmpty() && v.v("max").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("scoreboard")
                sb.append(" ").append("players test " + v.v("player") + " " + v.v("objective") + " " + v.v("min") + " " + v.v("max"))
                return@CommandSpec sb.toString()
            }
            if (v.vOr("branch", "") == "players" && v.vOr("action", "") == "operation") {
                if (!(v.v("player").isNotEmpty() && v.v("objective").isNotEmpty() && v.v("operator").isNotEmpty() && v.v("source").isNotEmpty() && v.v("sourceObjective").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("scoreboard")
                sb.append(" ").append("players operation " + v.v("player") + " " + v.v("objective") + " " + v.v("operator") + " " + v.v("source") + " " + v.v("sourceObjective"))
                return@CommandSpec sb.toString()
            }
            if (v.vOr("branch", "") == "players" && v.vOr("action", "") == "random") {
                if (!(v.v("player").isNotEmpty() && v.v("objective").isNotEmpty() && v.v("min").isNotEmpty() && v.v("max").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("scoreboard")
                sb.append(" ").append("players random " + v.v("player") + " " + v.v("objective") + " " + v.v("min") + " " + v.v("max"))
                return@CommandSpec sb.toString()
            }
            if (v.vOr("branch", "") == "players" && v.vOr("action", "") == "reset") {
                if (!(v.v("player").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("scoreboard")
                sb.append(" ").append("players reset " + v.v("player"))
                if (v.v("objective").isNotEmpty()) sb.append(" ").append(v.v("objective"))
                return@CommandSpec sb.toString()
            }
            if (v.vOr("branch", "") == "players" && v.vOr("action", "") == "list") {
                val sb = StringBuilder("scoreboard")
                sb.append(" ").append("players list")
                if (v.v("player").isNotEmpty()) sb.append(" ").append(v.v("player"))
                return@CommandSpec sb.toString()
            }
            if (v.vOr("branch", "") == "players") {
                if (!(v.v("action").isNotEmpty() && v.v("player").isNotEmpty() && v.v("objective").isNotEmpty() && v.v("score").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("scoreboard")
                sb.append(" ").append("players " + v.v("action") + " " + v.v("player") + " " + v.v("objective") + " " + v.v("score"))
                return@CommandSpec sb.toString()
            }
            val sb = StringBuilder("scoreboard")
            sb.append(" ").append("objectives list")
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "setblock",
            description = "放置方块",
            category = "世界与方块",
            aliases = listOf("放置方块", "设置方块"),
            params = listOf(
                CommandParam(
                    key = "x",
                    label = "X",
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "y",
                    label = "Y",
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "z",
                    label = "Z",
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "block",
                    label = "方块 ID",
                    suggestions = Suggest.blocks.map { it.id },
                    suggestionLabels = Suggest.blocks.map { it.name }
                ),
                CommandParam(
                    key = "states",
                    label = "方块状态",
                    required = false,
                    hint = "如 [\"facing_direction\"=1]",
                    suggestions = listOf("[\"facing_direction\"=1]", "[\"facing_direction\"=0]", "[\"powered_bit\"=true]", "[\"open_bit\"=true]")
                ),
                CommandParam(
                    key = "mode",
                    label = "处理方式",
                    type = ParamType.CHOICE,
                    required = false,
                    defaultValue = "replace",
                    choices = listOf("replace", "destroy", "keep")
                ),
            ),
            variants = listOf(
                CommandVariant("setblock {x} {y} {z} {block} {states} {{mode}}", require = mapOf("0" to "block", "1" to "states")),
                CommandVariant("setblock {x} {y} {z} {block} {{mode}}", require = mapOf("0" to "block")),
                CommandVariant("setblock {x} {y} {z}")
            )
        ) { v ->
            if (v.v("block").isNotEmpty() && v.v("states").isNotEmpty()) {
                if (!(v.v("x").isNotEmpty() && v.v("y").isNotEmpty() && v.v("z").isNotEmpty() && v.v("block").isNotEmpty() && v.v("states").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("setblock")
                sb.append(" ").append(v.v("x") + " " + v.v("y") + " " + v.v("z") + " " + v.v("block") + " " + v.v("states"))
                if (v.v("mode").isNotEmpty()) sb.append(" ").append(v.v("mode"))
                return@CommandSpec sb.toString()
            }
            if (v.v("block").isNotEmpty()) {
                if (!(v.v("x").isNotEmpty() && v.v("y").isNotEmpty() && v.v("z").isNotEmpty() && v.v("block").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("setblock")
                sb.append(" ").append(v.v("x") + " " + v.v("y") + " " + v.v("z") + " " + v.v("block"))
                if (v.v("mode").isNotEmpty()) sb.append(" ").append(v.v("mode"))
                return@CommandSpec sb.toString()
            }
            if (!(v.v("x").isNotEmpty() && v.v("y").isNotEmpty() && v.v("z").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("setblock")
            sb.append(" ").append(v.v("x") + " " + v.v("y") + " " + v.v("z"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "fill",
            description = "填充",
            category = "世界与方块",
            aliases = listOf("填充方块", "区域填充"),
            params = listOf(
                CommandParam(
                    key = "x1",
                    label = "起点 X",
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "y1",
                    label = "起点 Y",
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "z1",
                    label = "起点 Z",
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "x2",
                    label = "终点 X",
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "y2",
                    label = "终点 Y",
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "z2",
                    label = "终点 Z",
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "block",
                    label = "方块 ID",
                    suggestions = Suggest.blocks.map { it.id },
                    suggestionLabels = Suggest.blocks.map { it.name }
                ),
                CommandParam(
                    key = "states",
                    label = "方块状态",
                    required = false,
                    hint = "如 [\"facing_direction\"=1]",
                    suggestions = listOf("[\"facing_direction\"=1]", "[\"facing_direction\"=0]", "[\"powered_bit\"=true]", "[\"open_bit\"=true]")
                ),
                CommandParam(
                    key = "mode",
                    label = "填充方式",
                    type = ParamType.CHOICE,
                    required = false,
                    defaultValue = "replace",
                    choices = listOf("replace", "destroy", "hollow", "keep", "outline", "strict")
                ),
            ),
            variants = listOf(
                CommandVariant("fill {x1} {y1} {z1} {x2} {y2} {z2} {block} {states} {{mode}}", require = mapOf("0" to "block", "1" to "states")),
                CommandVariant("fill {x1} {y1} {z1} {x2} {y2} {z2} {block} {{mode}}", require = mapOf("0" to "block")),
                CommandVariant("fill {x1} {y1} {z1} {x2} {y2} {z2}")
            )
        ) { v ->
            if (v.v("block").isNotEmpty() && v.v("states").isNotEmpty()) {
                if (!(v.v("x1").isNotEmpty() && v.v("y1").isNotEmpty() && v.v("z1").isNotEmpty() && v.v("x2").isNotEmpty() && v.v("y2").isNotEmpty() && v.v("z2").isNotEmpty() && v.v("block").isNotEmpty() && v.v("states").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("fill")
                sb.append(" ").append(v.v("x1") + " " + v.v("y1") + " " + v.v("z1") + " " + v.v("x2") + " " + v.v("y2") + " " + v.v("z2") + " " + v.v("block") + " " + v.v("states"))
                if (v.v("mode").isNotEmpty()) sb.append(" ").append(v.v("mode"))
                return@CommandSpec sb.toString()
            }
            if (v.v("block").isNotEmpty()) {
                if (!(v.v("x1").isNotEmpty() && v.v("y1").isNotEmpty() && v.v("z1").isNotEmpty() && v.v("x2").isNotEmpty() && v.v("y2").isNotEmpty() && v.v("z2").isNotEmpty() && v.v("block").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("fill")
                sb.append(" ").append(v.v("x1") + " " + v.v("y1") + " " + v.v("z1") + " " + v.v("x2") + " " + v.v("y2") + " " + v.v("z2") + " " + v.v("block"))
                if (v.v("mode").isNotEmpty()) sb.append(" ").append(v.v("mode"))
                return@CommandSpec sb.toString()
            }
            if (!(v.v("x1").isNotEmpty() && v.v("y1").isNotEmpty() && v.v("z1").isNotEmpty() && v.v("x2").isNotEmpty() && v.v("y2").isNotEmpty() && v.v("z2").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("fill")
            sb.append(" ").append(v.v("x1") + " " + v.v("y1") + " " + v.v("z1") + " " + v.v("x2") + " " + v.v("y2") + " " + v.v("z2"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "clone",
            description = "复制区域",
            category = "世界与方块",
            aliases = listOf("复制区域", "克隆"),
            params = listOf(
                CommandParam(
                    key = "x1",
                    label = "起点 X",
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "y1",
                    label = "起点 Y",
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "z1",
                    label = "起点 Z",
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "x2",
                    label = "终点 X",
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "y2",
                    label = "终点 Y",
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "z2",
                    label = "终点 Z",
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "dx",
                    label = "目标 X",
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "dy",
                    label = "目标 Y",
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "dz",
                    label = "目标 Z",
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "maskMode",
                    label = "过滤模式",
                    type = ParamType.CHOICE,
                    required = false,
                    defaultValue = "replace",
                    choices = listOf("replace", "masked")
                ),
                CommandParam(
                    key = "cloneMode",
                    label = "复制方式",
                    type = ParamType.CHOICE,
                    required = false,
                    defaultValue = "normal",
                    choices = listOf("normal", "force", "move")
                ),
            )
        ) { v ->
            if (!(v.v("x1").isNotEmpty() && v.v("y1").isNotEmpty() && v.v("z1").isNotEmpty() && v.v("x2").isNotEmpty() && v.v("y2").isNotEmpty() && v.v("z2").isNotEmpty() && v.v("dx").isNotEmpty() && v.v("dy").isNotEmpty() && v.v("dz").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("clone")
            sb.append(" ").append(v.v("x1") + " " + v.v("y1") + " " + v.v("z1") + " " + v.v("x2") + " " + v.v("y2") + " " + v.v("z2") + " " + v.v("dx") + " " + v.v("dy") + " " + v.v("dz") + " " + v.vOr("maskMode", "replace") + " " + v.vOr("cloneMode", "normal"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "time",
            description = "时间",
            category = "世界与方块",
            aliases = listOf("时间"),
            params = listOf(
                CommandParam(
                    key = "action",
                    label = "操作",
                    type = ParamType.CHOICE,
                    defaultValue = "set",
                    choices = listOf("set", "add", "query"),
                    suggestions = listOf("set", "add", "query"),
                    suggestionLabels = listOf("设定", "推进", "查询")
                ),
                CommandParam(
                    key = "value",
                    label = "时刻",
                    type = ParamType.CHOICE,
                    required = false,
                    defaultValue = "day",
                    choices = listOf("day", "noon", "sunset", "night", "midnight", "sunrise"),
                    suggestions = listOf("day", "noon", "sunset", "night", "midnight", "sunrise"),
                    suggestionLabels = listOf("白天", "正午", "日落", "夜晚", "午夜", "日出")
                ),
                CommandParam(
                    key = "amount",
                    label = "刻数",
                    type = ParamType.NUMBER,
                    required = false,
                    defaultValue = "1000",
                    hint = "20 刻 = 1 秒"
                ),
                CommandParam(
                    key = "query",
                    label = "查询项",
                    type = ParamType.CHOICE,
                    required = false,
                    defaultValue = "daytime",
                    choices = listOf("daytime", "gametime", "day"),
                    suggestions = listOf("daytime", "gametime", "day"),
                    suggestionLabels = listOf("当天时刻", "游戏刻", "天数")
                ),
            ),
            variants = listOf(
                CommandVariant("time add {amount}", require = mapOf("action" to "add")),
                CommandVariant("time query {query}", require = mapOf("action" to "query")),
                CommandVariant("time set {value}", require = mapOf("0" to "value")),
                CommandVariant("time set day")
            )
        ) { v ->
            if (v.vOr("action", "") == "add") {
                if (!(v.v("amount").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("time")
                sb.append(" ").append("add " + v.v("amount"))
                return@CommandSpec sb.toString()
            }
            if (v.vOr("action", "") == "query") {
                if (!(v.v("query").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("time")
                sb.append(" ").append("query " + v.v("query"))
                return@CommandSpec sb.toString()
            }
            if (v.v("value").isNotEmpty()) {
                if (!(v.v("value").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("time")
                sb.append(" ").append("set " + v.v("value"))
                return@CommandSpec sb.toString()
            }
            val sb = StringBuilder("time")
            sb.append(" ").append("set day")
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "weather",
            description = "天气",
            category = "世界与方块",
            aliases = listOf("天气"),
            params = listOf(
                CommandParam(
                    key = "action",
                    label = "天气",
                    type = ParamType.CHOICE,
                    defaultValue = "clear",
                    choices = listOf("clear", "rain", "thunder", "query"),
                    suggestions = listOf("clear", "rain", "thunder", "query"),
                    suggestionLabels = listOf("晴", "雨", "雷暴", "查询")
                ),
                CommandParam(
                    key = "duration",
                    label = "刻数",
                    type = ParamType.NUMBER,
                    required = false,
                    hint = "20 刻 = 1 秒；不填由游戏决定"
                ),
            ),
            variants = listOf(
                CommandVariant("weather query", require = mapOf("action" to "query")),
                CommandVariant("weather {action} {duration}", require = mapOf("0" to "duration")),
                CommandVariant("weather {action}")
            )
        ) { v ->
            if (v.vOr("action", "") == "query") {
                val sb = StringBuilder("weather")
                sb.append(" ").append("query")
                return@CommandSpec sb.toString()
            }
            if (v.v("duration").isNotEmpty()) {
                if (!(v.v("action").isNotEmpty() && v.v("duration").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("weather")
                sb.append(" ").append(v.v("action") + " " + v.v("duration"))
                return@CommandSpec sb.toString()
            }
            if (!(v.v("action").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("weather")
            sb.append(" ").append(v.v("action"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "difficulty",
            description = "游戏难度",
            category = "世界与方块",
            aliases = listOf("难度"),
            params = listOf(
                CommandParam(
                    key = "value",
                    label = "难度",
                    type = ParamType.CHOICE,
                    defaultValue = "normal",
                    choices = listOf("peaceful", "easy", "normal", "hard")
                ),
            )
        ) { v ->
            if (!(v.v("value").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("difficulty")
            sb.append(" ").append(v.v("value"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "locate",
            description = "定位",
            category = "世界与方块",
            aliases = listOf("查找结构", "定位"),
            params = listOf(
                CommandParam(
                    key = "feature",
                    label = "类型",
                    type = ParamType.CHOICE,
                    defaultValue = "biome",
                    choices = listOf("biome", "structure")
                ),
                CommandParam(
                    key = "name",
                    label = "名称",
                    hint = "如 village、stronghold、cherry_grove"
                ),
            ),
            variants = listOf(
                CommandVariant("locate {feature} {name}", require = mapOf("0" to "name")),
                CommandVariant("locate {feature}")
            )
        ) { v ->
            if (v.v("name").isNotEmpty()) {
                if (!(v.v("feature").isNotEmpty() && v.v("name").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("locate")
                sb.append(" ").append(v.v("feature") + " " + v.v("name"))
                return@CommandSpec sb.toString()
            }
            if (!(v.v("feature").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("locate")
            sb.append(" ").append(v.v("feature"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "setworldspawn",
            description = "世界出生点",
            category = "世界与方块",
            aliases = listOf("设置出生点"),
            params = listOf(
                CommandParam(
                    key = "x",
                    label = "X",
                    required = false,
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "y",
                    label = "Y",
                    required = false,
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "z",
                    label = "Z",
                    required = false,
                    defaultValue = "~"
                ),
            ),
            variants = listOf(
                CommandVariant("setworldspawn {x} {y} {z}", require = mapOf("0" to "x", "1" to "y", "2" to "z")),
                CommandVariant("setworldspawn")
            )
        ) { v ->
            if (v.v("x").isNotEmpty() && v.v("y").isNotEmpty() && v.v("z").isNotEmpty()) {
                if (!(v.v("x").isNotEmpty() && v.v("y").isNotEmpty() && v.v("z").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("setworldspawn")
                sb.append(" ").append(v.v("x") + " " + v.v("y") + " " + v.v("z"))
                return@CommandSpec sb.toString()
            }
            val sb = StringBuilder("setworldspawn")
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "gamerule",
            description = "游戏规则",
            category = "世界与方块",
            aliases = listOf("游戏规则"),
            params = listOf(
                CommandParam(
                    key = "rule",
                    label = "规则名",
                    type = ParamType.CHOICE,
                    hint = "可先打字母筛选",
                    suggestions = Suggest.gamerules.map { it.id },
                    suggestionLabels = Suggest.gamerules.map { it.name }
                ),
                CommandParam(
                    key = "value",
                    label = "值",
                    type = ParamType.CHOICE,
                    required = false,
                    defaultValue = "true",
                    choices = listOf("true", "false")
                ),
            )
        ) { v ->
            if (!(v.v("rule").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("gamerule")
            sb.append(" ").append(v.v("rule"))
            if (v.v("value").isNotEmpty()) sb.append(" ").append(v.v("value"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "tickingarea",
            description = "常加载区域",
            category = "世界与方块",
            aliases = listOf("常加载区域"),
            params = listOf(
                CommandParam(
                    key = "mode",
                    label = "操作",
                    type = ParamType.CHOICE,
                    defaultValue = "add",
                    choices = listOf("add", "remove", "remove_all", "list", "preload")
                ),
                CommandParam(
                    key = "from",
                    label = "起始坐标",
                    required = false,
                    hint = "如 ~ ~ ~ 或 0 0 0"
                ),
                CommandParam(
                    key = "to",
                    label = "结束坐标",
                    required = false
                ),
                CommandParam(
                    key = "name",
                    label = "区域名",
                    required = false,
                    hint = "可选，方便以后按名字移除"
                ),
            ),
            variants = listOf(
                CommandVariant("tickingarea list", require = mapOf("mode" to "list")),
                CommandVariant("tickingarea remove_all", require = mapOf("mode" to "remove_all")),
                CommandVariant("tickingarea {mode} {from} {to} {{name}}", require = mapOf("0" to "from", "1" to "to")),
                CommandVariant("tickingarea {mode}")
            )
        ) { v ->
            if (v.vOr("mode", "") == "list") {
                val sb = StringBuilder("tickingarea")
                sb.append(" ").append("list")
                return@CommandSpec sb.toString()
            }
            if (v.vOr("mode", "") == "remove_all") {
                val sb = StringBuilder("tickingarea")
                sb.append(" ").append("remove_all")
                return@CommandSpec sb.toString()
            }
            if (v.v("from").isNotEmpty() && v.v("to").isNotEmpty()) {
                if (!(v.v("mode").isNotEmpty() && v.v("from").isNotEmpty() && v.v("to").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("tickingarea")
                sb.append(" ").append(v.v("mode") + " " + v.v("from") + " " + v.v("to"))
                if (v.v("name").isNotEmpty()) sb.append(" ").append(v.v("name"))
                return@CommandSpec sb.toString()
            }
            if (!(v.v("mode").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("tickingarea")
            sb.append(" ").append(v.v("mode"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "effect",
            description = "状态效果",
            category = "实体与效果",
            aliases = listOf("状态效果", "药水效果"),
            params = listOf(
                CommandParam(
                    key = "target",
                    label = "目标",
                    type = ParamType.SELECTOR,
                    defaultValue = "@s"
                ),
                CommandParam(
                    key = "mode",
                    label = "操作",
                    type = ParamType.CHOICE,
                    defaultValue = "give",
                    choices = listOf("give", "clear"),
                    hint = "give = 给予效果；clear = 清除效果"
                ),
                CommandParam(
                    key = "effect",
                    label = "效果 ID",
                    required = false,
                    hint = "give 必填；clear 时可留空表示清除全部效果",
                    suggestions = Suggest.effects.map { it.id },
                    suggestionLabels = Suggest.effects.map { it.name }
                ),
                CommandParam(
                    key = "duration",
                    label = "持续秒数",
                    type = ParamType.NUMBER,
                    required = false,
                    defaultValue = "30",
                    hint = "也可填 infinite 表示永久"
                ),
                CommandParam(
                    key = "amplifier",
                    label = "等级（0 起）",
                    type = ParamType.NUMBER,
                    required = false,
                    defaultValue = "0"
                ),
                CommandParam(
                    key = "hideParticles",
                    label = "隐藏粒子",
                    type = ParamType.BOOLEAN,
                    required = false,
                    defaultValue = "false"
                ),
            ),
            variants = listOf(
                CommandVariant("effect {target} clear", require = mapOf("mode" to "clear", "effect" to "")),
                CommandVariant("effect {target} clear {effect}", require = mapOf("mode" to "clear")),
                CommandVariant("effect {target} {effect} infinite {amplifier|0} {hideParticles|false}", require = mapOf("duration" to "infinite")),
                CommandVariant("effect {target} {effect} {duration|30} {amplifier|0} {hideParticles|false}", require = mapOf("0" to "effect")),
                CommandVariant("")
            )
        ) { v ->
            if (v.vOr("mode", "") == "clear" && v.vOr("effect", "") == "") {
                if (!(v.v("target").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("effect")
                sb.append(" ").append(v.v("target") + " clear")
                return@CommandSpec sb.toString()
            }
            if (v.vOr("mode", "") == "clear") {
                if (!(v.v("target").isNotEmpty() && v.v("effect").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("effect")
                sb.append(" ").append(v.v("target") + " clear " + v.v("effect"))
                return@CommandSpec sb.toString()
            }
            if (v.vOr("duration", "") == "infinite") {
                if (!(v.v("target").isNotEmpty() && v.v("effect").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("effect")
                sb.append(" ").append(v.v("target") + " " + v.v("effect") + " infinite " + v.vOr("amplifier", "0") + " " + v.vOr("hideParticles", "false"))
                return@CommandSpec sb.toString()
            }
            if (v.v("effect").isNotEmpty()) {
                if (!(v.v("target").isNotEmpty() && v.v("effect").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("effect")
                sb.append(" ").append(v.v("target") + " " + v.v("effect") + " " + v.vOr("duration", "30") + " " + v.vOr("amplifier", "0") + " " + v.vOr("hideParticles", "false"))
                return@CommandSpec sb.toString()
            }
            return@CommandSpec null
        },

        CommandSpec(
            keyword = "summon",
            description = "生成实体",
            category = "实体与效果",
            aliases = listOf("生成生物", "刷怪"),
            params = listOf(
                CommandParam(
                    key = "entity",
                    label = "实体 ID",
                    suggestions = Suggest.entities.map { it.id },
                    suggestionLabels = Suggest.entities.map { it.name }
                ),
                CommandParam(
                    key = "x",
                    label = "X",
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "y",
                    label = "Y",
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "z",
                    label = "Z",
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "yRot",
                    label = "水平朝向",
                    required = false,
                    hint = "如 90 或 ~"
                ),
                CommandParam(
                    key = "xRot",
                    label = "垂直朝向",
                    required = false
                ),
                CommandParam(
                    key = "spawnEvent",
                    label = "生成事件",
                    required = false,
                    hint = "如 minecraft:entity_born"
                ),
                CommandParam(
                    key = "nameTag",
                    label = "名称",
                    required = false,
                    hint = "直接写名字，支持 § 颜色代码；不要写 JSON"
                ),
            ),
            variants = listOf(
                CommandVariant("summon {entity} {x} {y} {z} {{yRot}} {{xRot}} {spawnEvent} {nameTag}", require = mapOf("0" to "entity", "1" to "spawnEvent", "2" to "nameTag")),
                CommandVariant("summon {entity} {x} {y} {z} {{yRot}} {{xRot}} {nameTag}", require = mapOf("0" to "entity", "1" to "nameTag")),
                CommandVariant("summon {entity} {x} {y} {z} {{yRot}} {{xRot}} {spawnEvent}", require = mapOf("0" to "entity", "1" to "spawnEvent")),
                CommandVariant("summon {entity} {x} {y} {z} {{yRot}} {{xRot}}", require = mapOf("0" to "entity")),
                CommandVariant("")
            )
        ) { v ->
            if (v.v("entity").isNotEmpty() && v.v("spawnEvent").isNotEmpty() && v.v("nameTag").isNotEmpty()) {
                if (!(v.v("entity").isNotEmpty() && v.v("x").isNotEmpty() && v.v("y").isNotEmpty() && v.v("z").isNotEmpty() && v.v("spawnEvent").isNotEmpty() && v.v("nameTag").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("summon")
                sb.append(" ").append(v.v("entity") + " " + v.v("x") + " " + v.v("y") + " " + v.v("z"))
                if (v.v("yRot").isNotEmpty()) sb.append(" ").append(v.v("yRot"))
                if (v.v("xRot").isNotEmpty()) sb.append(" ").append(v.v("xRot"))
                sb.append(" " + v.v("spawnEvent") + " " + v.v("nameTag"))
                return@CommandSpec sb.toString()
            }
            if (v.v("entity").isNotEmpty() && v.v("nameTag").isNotEmpty()) {
                if (!(v.v("entity").isNotEmpty() && v.v("x").isNotEmpty() && v.v("y").isNotEmpty() && v.v("z").isNotEmpty() && v.v("nameTag").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("summon")
                sb.append(" ").append(v.v("entity") + " " + v.v("x") + " " + v.v("y") + " " + v.v("z"))
                if (v.v("yRot").isNotEmpty()) sb.append(" ").append(v.v("yRot"))
                if (v.v("xRot").isNotEmpty()) sb.append(" ").append(v.v("xRot"))
                sb.append(" " + v.v("nameTag"))
                return@CommandSpec sb.toString()
            }
            if (v.v("entity").isNotEmpty() && v.v("spawnEvent").isNotEmpty()) {
                if (!(v.v("entity").isNotEmpty() && v.v("x").isNotEmpty() && v.v("y").isNotEmpty() && v.v("z").isNotEmpty() && v.v("spawnEvent").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("summon")
                sb.append(" ").append(v.v("entity") + " " + v.v("x") + " " + v.v("y") + " " + v.v("z"))
                if (v.v("yRot").isNotEmpty()) sb.append(" ").append(v.v("yRot"))
                if (v.v("xRot").isNotEmpty()) sb.append(" ").append(v.v("xRot"))
                sb.append(" " + v.v("spawnEvent"))
                return@CommandSpec sb.toString()
            }
            if (v.v("entity").isNotEmpty()) {
                if (!(v.v("entity").isNotEmpty() && v.v("x").isNotEmpty() && v.v("y").isNotEmpty() && v.v("z").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("summon")
                sb.append(" ").append(v.v("entity") + " " + v.v("x") + " " + v.v("y") + " " + v.v("z"))
                if (v.v("yRot").isNotEmpty()) sb.append(" ").append(v.v("yRot"))
                if (v.v("xRot").isNotEmpty()) sb.append(" ").append(v.v("xRot"))
                return@CommandSpec sb.toString()
            }
            return@CommandSpec null
        },

        CommandSpec(
            keyword = "kill",
            description = "清除实体",
            category = "实体与效果",
            aliases = listOf("清除实体", "杀死"),
            params = listOf(
                CommandParam(
                    key = "target",
                    label = "目标",
                    type = ParamType.SELECTOR,
                    defaultValue = "@s"
                ),
            )
        ) { v ->
            if (!(v.v("target").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("kill")
            sb.append(" ").append(v.v("target"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "damage",
            description = "造成伤害",
            category = "实体与效果",
            aliases = listOf("造成伤害"),
            params = listOf(
                CommandParam(
                    key = "target",
                    label = "目标",
                    type = ParamType.SELECTOR,
                    defaultValue = "@s"
                ),
                CommandParam(
                    key = "amount",
                    label = "伤害值",
                    type = ParamType.NUMBER,
                    defaultValue = "1"
                ),
                CommandParam(
                    key = "cause",
                    label = "伤害类型",
                    required = false,
                    defaultValue = "none",
                    hint = "如 none / fall / fire / drowning / magic",
                    suggestions = Suggest.damageCauses.map { it.id },
                    suggestionLabels = Suggest.damageCauses.map { it.name }
                ),
            )
        ) { v ->
            if (!(v.v("target").isNotEmpty() && v.v("amount").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("damage")
            sb.append(" ").append(v.v("target") + " " + v.v("amount"))
            if (v.v("cause").isNotEmpty()) sb.append(" ").append(v.v("cause"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "tag",
            description = "实体标签",
            category = "实体与效果",
            aliases = listOf("标签"),
            params = listOf(
                CommandParam(
                    key = "target",
                    label = "目标",
                    type = ParamType.SELECTOR,
                    defaultValue = "@s"
                ),
                CommandParam(
                    key = "action",
                    label = "操作",
                    type = ParamType.CHOICE,
                    defaultValue = "add",
                    choices = listOf("add", "remove", "list")
                ),
                CommandParam(
                    key = "name",
                    label = "标签名",
                    required = false,
                    hint = "list 时不用填"
                ),
            ),
            variants = listOf(
                CommandVariant("tag {target} list", require = mapOf("action" to "list")),
                CommandVariant("tag {target} {action} {name}", require = mapOf("0" to "target", "1" to "name")),
                CommandVariant("tag {target} {action}")
            )
        ) { v ->
            if (v.vOr("action", "") == "list") {
                if (!(v.v("target").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("tag")
                sb.append(" ").append(v.v("target") + " list")
                return@CommandSpec sb.toString()
            }
            if (v.v("target").isNotEmpty() && v.v("name").isNotEmpty()) {
                if (!(v.v("target").isNotEmpty() && v.v("action").isNotEmpty() && v.v("name").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("tag")
                sb.append(" ").append(v.v("target") + " " + v.v("action") + " " + v.v("name"))
                return@CommandSpec sb.toString()
            }
            if (!(v.v("target").isNotEmpty() && v.v("action").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("tag")
            sb.append(" ").append(v.v("target") + " " + v.v("action"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "testfor",
            description = "检测实体",
            category = "实体与效果",
            aliases = listOf("检测实体"),
            params = listOf(
                CommandParam(
                    key = "target",
                    label = "目标",
                    type = ParamType.SELECTOR,
                    defaultValue = "@a"
                ),
            )
        ) { v ->
            if (!(v.v("target").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("testfor")
            sb.append(" ").append(v.v("target"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "ride",
            description = "骑乘",
            category = "实体与效果",
            aliases = listOf("骑乘"),
            params = listOf(
                CommandParam(
                    key = "riders",
                    label = "骑乘者 / 被骑者",
                    type = ParamType.SELECTOR,
                    defaultValue = "@s",
                    hint = "start_riding / stop_riding / summon_ride 填骑乘者；evict_riders / summon_rider 填被骑的实体"
                ),
                CommandParam(
                    key = "mode",
                    label = "操作",
                    type = ParamType.CHOICE,
                    defaultValue = "start_riding",
                    choices = listOf("start_riding", "stop_riding", "evict_riders", "summon_rider", "summon_ride")
                ),
                CommandParam(
                    key = "ride",
                    label = "坐骑",
                    type = ParamType.SELECTOR,
                    required = false,
                    defaultValue = "@e[type=armor_stand]",
                    hint = "start_riding 时填"
                ),
                CommandParam(
                    key = "entityType",
                    label = "召唤的实体",
                    required = false,
                    hint = "summon_rider / summon_ride 时填",
                    suggestions = Suggest.entities.map { it.id },
                    suggestionLabels = Suggest.entities.map { it.name }
                ),
                CommandParam(
                    key = "teleportRules",
                    label = "传送规则",
                    type = ParamType.CHOICE,
                    required = false,
                    defaultValue = "teleport_rider",
                    choices = listOf("teleport_rider", "teleport_ride")
                ),
                CommandParam(
                    key = "howToFill",
                    label = "填充方式",
                    type = ParamType.CHOICE,
                    required = false,
                    defaultValue = "until_full",
                    choices = listOf("until_full", "if_group_fits")
                ),
                CommandParam(
                    key = "rideRules",
                    label = "召唤规则",
                    type = ParamType.CHOICE,
                    required = false,
                    defaultValue = "reassign_rides",
                    choices = listOf("reassign_rides", "no_ride_change", "skip_riders")
                ),
                CommandParam(
                    key = "spawnEvent",
                    label = "生成事件",
                    required = false
                ),
                CommandParam(
                    key = "nameTag",
                    label = "名称",
                    required = false
                ),
            ),
            variants = listOf(
                CommandVariant("ride {riders} stop_riding", require = mapOf("mode" to "stop_riding")),
                CommandVariant("ride {riders} evict_riders", require = mapOf("mode" to "evict_riders")),
                CommandVariant("ride {riders} summon_rider {entityType} {{spawnEvent}} {{nameTag}}", require = mapOf("mode" to "summon_rider")),
                CommandVariant("ride {riders} summon_ride {entityType} {{rideRules}} {{spawnEvent}} {{nameTag}}", require = mapOf("mode" to "summon_ride")),
                CommandVariant("ride {riders} start_riding {ride} {{teleportRules}} {{howToFill}}", require = mapOf("0" to "ride")),
                CommandVariant("")
            )
        ) { v ->
            if (v.vOr("mode", "") == "stop_riding") {
                if (!(v.v("riders").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("ride")
                sb.append(" ").append(v.v("riders") + " stop_riding")
                return@CommandSpec sb.toString()
            }
            if (v.vOr("mode", "") == "evict_riders") {
                if (!(v.v("riders").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("ride")
                sb.append(" ").append(v.v("riders") + " evict_riders")
                return@CommandSpec sb.toString()
            }
            if (v.vOr("mode", "") == "summon_rider") {
                if (!(v.v("riders").isNotEmpty() && v.v("entityType").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("ride")
                sb.append(" ").append(v.v("riders") + " summon_rider " + v.v("entityType"))
                if (v.v("spawnEvent").isNotEmpty()) sb.append(" ").append(v.v("spawnEvent"))
                if (v.v("nameTag").isNotEmpty()) sb.append(" ").append(v.v("nameTag"))
                return@CommandSpec sb.toString()
            }
            if (v.vOr("mode", "") == "summon_ride") {
                if (!(v.v("riders").isNotEmpty() && v.v("entityType").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("ride")
                sb.append(" ").append(v.v("riders") + " summon_ride " + v.v("entityType"))
                if (v.v("rideRules").isNotEmpty()) sb.append(" ").append(v.v("rideRules"))
                if (v.v("spawnEvent").isNotEmpty()) sb.append(" ").append(v.v("spawnEvent"))
                if (v.v("nameTag").isNotEmpty()) sb.append(" ").append(v.v("nameTag"))
                return@CommandSpec sb.toString()
            }
            if (v.v("ride").isNotEmpty()) {
                if (!(v.v("riders").isNotEmpty() && v.v("ride").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("ride")
                sb.append(" ").append(v.v("riders") + " start_riding " + v.v("ride"))
                if (v.v("teleportRules").isNotEmpty()) sb.append(" ").append(v.v("teleportRules"))
                if (v.v("howToFill").isNotEmpty()) sb.append(" ").append(v.v("howToFill"))
                return@CommandSpec sb.toString()
            }
            return@CommandSpec null
        },

        CommandSpec(
            keyword = "tp",
            description = "传送",
            category = "实体与效果",
            aliases = listOf("传送"),
            params = listOf(
                CommandParam(
                    key = "target",
                    label = "被传送者",
                    type = ParamType.SELECTOR,
                    defaultValue = "@s"
                ),
                CommandParam(
                    key = "x",
                    label = "X",
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "y",
                    label = "Y",
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "z",
                    label = "Z",
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "yRot",
                    label = "水平朝向",
                    required = false,
                    hint = "如 90 或 ~"
                ),
                CommandParam(
                    key = "xRot",
                    label = "垂直朝向",
                    required = false
                ),
            )
        ) { v ->
            if (!(v.v("target").isNotEmpty() && v.v("x").isNotEmpty() && v.v("y").isNotEmpty() && v.v("z").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("tp")
            sb.append(" ").append(v.v("target") + " " + v.v("x") + " " + v.v("y") + " " + v.v("z"))
            if (v.v("yRot").isNotEmpty()) sb.append(" ").append(v.v("yRot"))
            if (v.v("xRot").isNotEmpty()) sb.append(" ").append(v.v("xRot"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "particle",
            description = "粒子效果",
            category = "特效与音效",
            aliases = listOf("粒子", "特效粒子"),
            params = listOf(
                CommandParam(
                    key = "effect",
                    label = "粒子名称",
                    suggestions = Suggest.particles.map { it.id },
                    suggestionLabels = Suggest.particles.map { it.name }
                ),
                CommandParam(
                    key = "x",
                    label = "X",
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "y",
                    label = "Y",
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "z",
                    label = "Z",
                    defaultValue = "~"
                ),
            )
        ) { v ->
            if (!(v.v("effect").isNotEmpty() && v.v("x").isNotEmpty() && v.v("y").isNotEmpty() && v.v("z").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("particle")
            sb.append(" ").append(v.v("effect") + " " + v.v("x") + " " + v.v("y") + " " + v.v("z"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "playsound",
            description = "播放音效",
            category = "特效与音效",
            aliases = listOf("音效", "播放声音"),
            params = listOf(
                CommandParam(
                    key = "sound",
                    label = "音效 ID",
                    hint = "如 random.levelup、mob.zombie.say",
                    suggestions = Suggest.sounds.map { it.id },
                    suggestionLabels = Suggest.sounds.map { it.name }
                ),
                CommandParam(
                    key = "target",
                    label = "目标",
                    type = ParamType.SELECTOR,
                    defaultValue = "@a"
                ),
                CommandParam(
                    key = "x",
                    label = "X",
                    required = false,
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "y",
                    label = "Y",
                    required = false,
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "z",
                    label = "Z",
                    required = false,
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "volume",
                    label = "音量",
                    type = ParamType.NUMBER,
                    required = false,
                    defaultValue = "1"
                ),
                CommandParam(
                    key = "pitch",
                    label = "音调",
                    type = ParamType.NUMBER,
                    required = false,
                    defaultValue = "1"
                ),
                CommandParam(
                    key = "minimumVolume",
                    label = "最小音量",
                    type = ParamType.NUMBER,
                    required = false,
                    hint = "可选，越小传得越远"
                ),
            ),
            variants = listOf(
                CommandVariant("playsound {sound} {target} {x} {y} {z} {volume|1} {pitch|1} {minimumVolume}", require = mapOf("0" to "sound", "1" to "minimumVolume")),
                CommandVariant("playsound {sound} {target} {x} {y} {z} {volume|1} {pitch|1}", require = mapOf("0" to "sound")),
                CommandVariant("playsound")
            )
        ) { v ->
            if (v.v("sound").isNotEmpty() && v.v("minimumVolume").isNotEmpty()) {
                if (!(v.v("sound").isNotEmpty() && v.v("target").isNotEmpty() && v.v("x").isNotEmpty() && v.v("y").isNotEmpty() && v.v("z").isNotEmpty() && v.v("minimumVolume").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("playsound")
                sb.append(" ").append(v.v("sound") + " " + v.v("target") + " " + v.v("x") + " " + v.v("y") + " " + v.v("z") + " " + v.vOr("volume", "1") + " " + v.vOr("pitch", "1") + " " + v.v("minimumVolume"))
                return@CommandSpec sb.toString()
            }
            if (v.v("sound").isNotEmpty()) {
                if (!(v.v("sound").isNotEmpty() && v.v("target").isNotEmpty() && v.v("x").isNotEmpty() && v.v("y").isNotEmpty() && v.v("z").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("playsound")
                sb.append(" ").append(v.v("sound") + " " + v.v("target") + " " + v.v("x") + " " + v.v("y") + " " + v.v("z") + " " + v.vOr("volume", "1") + " " + v.vOr("pitch", "1"))
                return@CommandSpec sb.toString()
            }
            val sb = StringBuilder("playsound")
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "camera",
            description = "镜头控制",
            category = "特效与音效",
            aliases = listOf("镜头", "运镜"),
            params = listOf(
                CommandParam(
                    key = "player",
                    label = "玩家",
                    type = ParamType.SELECTOR,
                    defaultValue = "@a"
                ),
                CommandParam(
                    key = "mode",
                    label = "子命令",
                    type = ParamType.CHOICE,
                    defaultValue = "clear",
                    choices = listOf("clear", "attach_to_entity", "detach_from_entity", "fade", "fov_set", "fov_clear", "set", "play_spline", "remove_target"),
                    hint = "需要世界开启实验性开关「相机视角」"
                ),
                CommandParam(
                    key = "fadeMode",
                    label = "fade 方式",
                    type = ParamType.CHOICE,
                    required = false,
                    defaultValue = "time",
                    choices = listOf("time", "color"),
                    hint = "fade 专用"
                ),
                CommandParam(
                    key = "fadeIn",
                    label = "淡入秒数",
                    type = ParamType.NUMBER,
                    required = false,
                    defaultValue = "1"
                ),
                CommandParam(
                    key = "hold",
                    label = "保持秒数",
                    type = ParamType.NUMBER,
                    required = false,
                    defaultValue = "1"
                ),
                CommandParam(
                    key = "fadeOut",
                    label = "淡出秒数",
                    type = ParamType.NUMBER,
                    required = false,
                    defaultValue = "1"
                ),
                CommandParam(
                    key = "red",
                    label = "红 0-255",
                    type = ParamType.NUMBER,
                    required = false,
                    defaultValue = "0"
                ),
                CommandParam(
                    key = "green",
                    label = "绿 0-255",
                    type = ParamType.NUMBER,
                    required = false,
                    defaultValue = "0"
                ),
                CommandParam(
                    key = "blue",
                    label = "蓝 0-255",
                    type = ParamType.NUMBER,
                    required = false,
                    defaultValue = "0"
                ),
                CommandParam(
                    key = "preset",
                    label = "预设名",
                    required = false,
                    hint = "set 专用，如 minecraft:free"
                ),
                CommandParam(
                    key = "fov",
                    label = "视野值",
                    type = ParamType.NUMBER,
                    required = false,
                    defaultValue = "70"
                ),
                CommandParam(
                    key = "easeTime",
                    label = "过渡秒数",
                    type = ParamType.NUMBER,
                    required = false,
                    defaultValue = "1"
                ),
                CommandParam(
                    key = "easeType",
                    label = "过渡曲线",
                    required = false,
                    defaultValue = "linear",
                    hint = "Easing 枚举：linear / in_quad / out_circ / in_out_cubic…（共 31 个）"
                ),
                CommandParam(
                    key = "entity",
                    label = "绑定实体",
                    type = ParamType.SELECTOR,
                    required = false,
                    hint = "attach_to_entity 专用"
                ),
                CommandParam(
                    key = "spline",
                    label = "样条名",
                    required = false,
                    hint = "play_spline 专用"
                ),
            ),
            variants = listOf(
                CommandVariant("camera {player} attach_to_entity {entity}", require = mapOf("mode" to "attach_to_entity")),
                CommandVariant("camera {player} detach_from_entity", require = mapOf("mode" to "detach_from_entity")),
                CommandVariant("camera {player} remove_target", require = mapOf("mode" to "remove_target")),
                CommandVariant("camera {player} fov_clear {{easeTime}} {{easeType}}", require = mapOf("mode" to "fov_clear")),
                CommandVariant("camera {player} fov_set {fov|70} {{easeTime}} {{easeType}}", require = mapOf("mode" to "fov_set")),
                CommandVariant("camera {player} play_spline {spline}", require = mapOf("mode" to "play_spline")),
                CommandVariant("camera {player} set {preset}", require = mapOf("mode" to "set")),
                CommandVariant("camera {player} fade color {red|0} {green|0} {blue|0}", require = mapOf("mode" to "fade", "fadeMode" to "color")),
                CommandVariant("camera {player} fade time {fadeIn|1} {hold|1} {fadeOut|1}", require = mapOf("mode" to "fade")),
                CommandVariant("camera {player} clear", require = mapOf("mode" to "clear")),
                CommandVariant("")
            )
        ) { v ->
            if (v.vOr("mode", "") == "attach_to_entity") {
                if (!(v.v("player").isNotEmpty() && v.v("entity").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("camera")
                sb.append(" ").append(v.v("player") + " attach_to_entity " + v.v("entity"))
                return@CommandSpec sb.toString()
            }
            if (v.vOr("mode", "") == "detach_from_entity") {
                if (!(v.v("player").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("camera")
                sb.append(" ").append(v.v("player") + " detach_from_entity")
                return@CommandSpec sb.toString()
            }
            if (v.vOr("mode", "") == "remove_target") {
                if (!(v.v("player").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("camera")
                sb.append(" ").append(v.v("player") + " remove_target")
                return@CommandSpec sb.toString()
            }
            if (v.vOr("mode", "") == "fov_clear") {
                if (!(v.v("player").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("camera")
                sb.append(" ").append(v.v("player") + " fov_clear")
                if (v.v("easeTime").isNotEmpty()) sb.append(" ").append(v.v("easeTime"))
                if (v.v("easeType").isNotEmpty()) sb.append(" ").append(v.v("easeType"))
                return@CommandSpec sb.toString()
            }
            if (v.vOr("mode", "") == "fov_set") {
                if (!(v.v("player").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("camera")
                sb.append(" ").append(v.v("player") + " fov_set " + v.vOr("fov", "70"))
                if (v.v("easeTime").isNotEmpty()) sb.append(" ").append(v.v("easeTime"))
                if (v.v("easeType").isNotEmpty()) sb.append(" ").append(v.v("easeType"))
                return@CommandSpec sb.toString()
            }
            if (v.vOr("mode", "") == "play_spline") {
                if (!(v.v("player").isNotEmpty() && v.v("spline").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("camera")
                sb.append(" ").append(v.v("player") + " play_spline " + v.v("spline"))
                return@CommandSpec sb.toString()
            }
            if (v.vOr("mode", "") == "set") {
                if (!(v.v("player").isNotEmpty() && v.v("preset").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("camera")
                sb.append(" ").append(v.v("player") + " set " + v.v("preset"))
                return@CommandSpec sb.toString()
            }
            if (v.vOr("mode", "") == "fade" && v.vOr("fadeMode", "") == "color") {
                if (!(v.v("player").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("camera")
                sb.append(" ").append(v.v("player") + " fade color " + v.vOr("red", "0") + " " + v.vOr("green", "0") + " " + v.vOr("blue", "0"))
                return@CommandSpec sb.toString()
            }
            if (v.vOr("mode", "") == "fade") {
                if (!(v.v("player").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("camera")
                sb.append(" ").append(v.v("player") + " fade time " + v.vOr("fadeIn", "1") + " " + v.vOr("hold", "1") + " " + v.vOr("fadeOut", "1"))
                return@CommandSpec sb.toString()
            }
            if (v.vOr("mode", "") == "clear") {
                if (!(v.v("player").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("camera")
                sb.append(" ").append(v.v("player") + " clear")
                return@CommandSpec sb.toString()
            }
            return@CommandSpec null
        },

        CommandSpec(
            keyword = "fog",
            description = "迷雾",
            category = "特效与音效",
            aliases = listOf("迷雾"),
            params = listOf(
                CommandParam(
                    key = "target",
                    label = "目标",
                    type = ParamType.SELECTOR,
                    defaultValue = "@a"
                ),
                CommandParam(
                    key = "mode",
                    label = "操作",
                    type = ParamType.CHOICE,
                    defaultValue = "push",
                    choices = listOf("push", "delete"),
                    hint = "push = 套用迷雾；delete = 按标识移除"
                ),
                CommandParam(
                    key = "fogId",
                    label = "迷雾 ID",
                    required = false,
                    hint = "push 时必填",
                    suggestions = Suggest.fogs.map { it.id },
                    suggestionLabels = Suggest.fogs.map { it.name }
                ),
                CommandParam(
                    key = "userId",
                    label = "自定义标识",
                    hint = "自己起的名字，移除时按它来找；两端都要填"
                ),
            ),
            variants = listOf(
                CommandVariant("fog {target} delete {userId}", require = mapOf("mode" to "delete")),
                CommandVariant("fog {target} push {fogId} {userId}", require = mapOf("0" to "fogId")),
                CommandVariant("")
            )
        ) { v ->
            if (v.vOr("mode", "") == "delete") {
                if (!(v.v("target").isNotEmpty() && v.v("userId").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("fog")
                sb.append(" ").append(v.v("target") + " delete " + v.v("userId"))
                return@CommandSpec sb.toString()
            }
            if (v.v("fogId").isNotEmpty()) {
                if (!(v.v("target").isNotEmpty() && v.v("fogId").isNotEmpty() && v.v("userId").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("fog")
                sb.append(" ").append(v.v("target") + " push " + v.v("fogId") + " " + v.v("userId"))
                return@CommandSpec sb.toString()
            }
            return@CommandSpec null
        },

        CommandSpec(
            keyword = "screenshake",
            description = "镜头抖动",
            category = "特效与音效",
            aliases = listOf("镜头抖动", "晃动", "camerashake"),
            params = listOf(
                CommandParam(
                    key = "action",
                    label = "操作",
                    type = ParamType.CHOICE,
                    defaultValue = "add",
                    choices = listOf("add", "stop"),
                    suggestions = listOf("add", "stop"),
                    suggestionLabels = listOf("开始", "停止")
                ),
                CommandParam(
                    key = "player",
                    label = "玩家",
                    type = ParamType.SELECTOR,
                    defaultValue = "@a"
                ),
                CommandParam(
                    key = "intensity",
                    label = "强度",
                    type = ParamType.NUMBER,
                    required = false,
                    defaultValue = "0.1"
                ),
                CommandParam(
                    key = "seconds",
                    label = "秒数",
                    type = ParamType.NUMBER,
                    required = false,
                    defaultValue = "1"
                ),
                CommandParam(
                    key = "shakeType",
                    label = "类型",
                    type = ParamType.CHOICE,
                    required = false,
                    defaultValue = "positional",
                    choices = listOf("positional", "rotational"),
                    suggestions = listOf("positional", "rotational"),
                    suggestionLabels = listOf("位置", "视角")
                ),
            ),
            variants = listOf(
                CommandVariant("screenshake stop {player}", require = mapOf("action" to "stop")),
                CommandVariant("screenshake add {player} {intensity} {seconds} {shakeType|positional}")
            )
        ) { v ->
            if (v.vOr("action", "") == "stop") {
                if (!(v.v("player").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("screenshake")
                sb.append(" ").append("stop " + v.v("player"))
                return@CommandSpec sb.toString()
            }
            if (!(v.v("player").isNotEmpty() && v.v("intensity").isNotEmpty() && v.v("seconds").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("screenshake")
            sb.append(" ").append("add " + v.v("player") + " " + v.v("intensity") + " " + v.v("seconds") + " " + v.vOr("shakeType", "positional"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "stopsound",
            description = "停止音效",
            category = "特效与音效",
            aliases = listOf("停止音效"),
            params = listOf(
                CommandParam(
                    key = "player",
                    label = "玩家",
                    type = ParamType.SELECTOR,
                    defaultValue = "@a"
                ),
                CommandParam(
                    key = "sound",
                    label = "声音 ID",
                    required = false,
                    hint = "留空 = 停掉该玩家身上所有声音",
                    suggestions = Suggest.sounds.map { it.id },
                    suggestionLabels = Suggest.sounds.map { it.name }
                ),
            )
        ) { v ->
            if (!(v.v("player").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("stopsound")
            sb.append(" ").append(v.v("player"))
            if (v.v("sound").isNotEmpty()) sb.append(" ").append(v.v("sound"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "music",
            description = "音乐",
            category = "特效与音效",
            aliases = listOf("音乐"),
            params = listOf(
                CommandParam(
                    key = "action",
                    label = "操作",
                    type = ParamType.CHOICE,
                    defaultValue = "play",
                    choices = listOf("play", "stop", "volume", "queue"),
                    suggestions = listOf("play", "stop", "volume", "queue"),
                    suggestionLabels = listOf("播放", "停止", "音量", "排队")
                ),
                CommandParam(
                    key = "track",
                    label = "曲目",
                    required = false,
                    defaultValue = "music.game",
                    hint = "如 music.game、music.overworld",
                    suggestions = Suggest.musics.map { it.id },
                    suggestionLabels = Suggest.musics.map { it.name }
                ),
                CommandParam(
                    key = "volume",
                    label = "音量",
                    type = ParamType.NUMBER,
                    required = false,
                    defaultValue = "1"
                ),
                CommandParam(
                    key = "fadeSeconds",
                    label = "淡入淡出秒数",
                    type = ParamType.NUMBER,
                    required = false,
                    defaultValue = "1"
                ),
                CommandParam(
                    key = "repeatMode",
                    label = "循环",
                    type = ParamType.CHOICE,
                    required = false,
                    defaultValue = "play_once",
                    choices = listOf("play_once", "loop"),
                    suggestions = listOf("play_once", "loop"),
                    suggestionLabels = listOf("单次", "循环")
                ),
            ),
            variants = listOf(
                CommandVariant("music stop {{fadeSeconds}}", require = mapOf("action" to "stop")),
                CommandVariant("music volume {volume}", require = mapOf("action" to "volume")),
                CommandVariant("music queue {track} {{volume}} {{fadeSeconds}} {{repeatMode}}", require = mapOf("action" to "queue")),
                CommandVariant("music play {track} {{volume}} {{fadeSeconds}} {{repeatMode}}", require = mapOf("action" to "play")),
                CommandVariant("music stop")
            )
        ) { v ->
            if (v.vOr("action", "") == "stop") {
                val sb = StringBuilder("music")
                sb.append(" ").append("stop")
                if (v.v("fadeSeconds").isNotEmpty()) sb.append(" ").append(v.v("fadeSeconds"))
                return@CommandSpec sb.toString()
            }
            if (v.vOr("action", "") == "volume") {
                if (!(v.v("volume").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("music")
                sb.append(" ").append("volume " + v.v("volume"))
                return@CommandSpec sb.toString()
            }
            if (v.vOr("action", "") == "queue") {
                if (!(v.v("track").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("music")
                sb.append(" ").append("queue " + v.v("track"))
                if (v.v("volume").isNotEmpty()) sb.append(" ").append(v.v("volume"))
                if (v.v("fadeSeconds").isNotEmpty()) sb.append(" ").append(v.v("fadeSeconds"))
                if (v.v("repeatMode").isNotEmpty()) sb.append(" ").append(v.v("repeatMode"))
                return@CommandSpec sb.toString()
            }
            if (v.vOr("action", "") == "play") {
                if (!(v.v("track").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("music")
                sb.append(" ").append("play " + v.v("track"))
                if (v.v("volume").isNotEmpty()) sb.append(" ").append(v.v("volume"))
                if (v.v("fadeSeconds").isNotEmpty()) sb.append(" ").append(v.v("fadeSeconds"))
                if (v.v("repeatMode").isNotEmpty()) sb.append(" ").append(v.v("repeatMode"))
                return@CommandSpec sb.toString()
            }
            val sb = StringBuilder("music")
            sb.append(" ").append("stop")
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "gamemode",
            description = "游戏模式",
            category = "玩家与游戏规则",
            aliases = listOf("游戏模式"),
            params = listOf(
                CommandParam(
                    key = "mode",
                    label = "模式",
                    defaultValue = "creative",
                    hint = "survival / creative / adventure / spectator",
                    suggestions = Suggest.gameModes.map { it.id },
                    suggestionLabels = Suggest.gameModes.map { it.name }
                ),
                CommandParam(
                    key = "target",
                    label = "目标",
                    type = ParamType.SELECTOR,
                    required = false,
                    defaultValue = "@s"
                ),
            )
        ) { v ->
            if (!(v.v("mode").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("gamemode")
            sb.append(" ").append(v.v("mode"))
            if (v.v("target").isNotEmpty()) sb.append(" ").append(v.v("target"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "xp",
            description = "经验值",
            category = "玩家与游戏规则",
            aliases = listOf("经验"),
            params = listOf(
                CommandParam(
                    key = "amount",
                    label = "数量",
                    type = ParamType.NUMBER,
                    defaultValue = "10"
                ),
                CommandParam(
                    key = "target",
                    label = "目标",
                    type = ParamType.SELECTOR,
                    required = false,
                    defaultValue = "@s"
                ),
            )
        ) { v ->
            if (!(v.v("amount").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("xp")
            sb.append(" ").append(v.v("amount"))
            if (v.v("target").isNotEmpty()) sb.append(" ").append(v.v("target"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "execute",
            description = "条件执行",
            category = "玩家与游戏规则",
            aliases = listOf("执行", "条件执行"),
            params = listOf(
                CommandParam(
                    key = "mode",
                    label = "执行方式",
                    type = ParamType.CHOICE,
                    defaultValue = "as",
                    choices = listOf("as", "at", "as_at", "positioned", "if_block", "if_blocks", "if_entity", "if_score", "unless_entity", "unless_blocks", "align", "run", "custom"),
                    hint = "as=换个执行者；at=只换位置；as_at=两个都换；positioned=指定坐标；if_block=坐标处的方块符合才执行；if_blocks=两块区域逐格比对；if_entity=实体存在才执行；if_score=计分板分数满足条件；unless_* = 反过来的「不满足才执行」；align=坐标对齐到方块；run=直接执行；custom=自己拼子命令（会插一个示例前缀供你改）",
                    suggestions = listOf("as", "at", "as @s at @s", "positioned", "if block", "if blocks", "if entity", "if score", "unless entity", "unless blocks", "align", "run", "as @s at @s "),
                    suggestionLabels = listOf("换个执行者", "只换位置", "执行者+位置", "指定坐标", "方块条件", "两块区域比对", "实体存在", "计分板条件", "实体不存在", "两块区域不符", "坐标对齐", "直接执行", "自己拼子命令")
                ),
                CommandParam(
                    key = "target",
                    label = "目标",
                    type = ParamType.SELECTOR,
                    required = false,
                    defaultValue = "@s",
                    hint = "as / at / if entity 用"
                ),
                CommandParam(
                    key = "x",
                    label = "X",
                    required = false,
                    defaultValue = "~",
                    hint = "可点整组，也可手输数字；`~~~` 不写空格也认",
                    suggestions = listOf("~ ~ ~", "~ ~-1 ~", "^ ^ ^", "^ ^ ^1"),
                    suggestionLabels = listOf("当前位置", "脚下方块", "朝向起点", "朝向前一格")
                ),
                CommandParam(
                    key = "y",
                    label = "Y",
                    required = false,
                    defaultValue = "~",
                    suggestions = listOf("~", "~1", "~-1", "^", "^1"),
                    suggestionLabels = listOf("与 X 同", "上一格", "脚下一格", "朝向基准", "朝向前一格")
                ),
                CommandParam(
                    key = "z",
                    label = "Z",
                    required = false,
                    defaultValue = "~",
                    suggestions = listOf("~", "~1", "^", "^1"),
                    suggestionLabels = listOf("与 X 同", "前一格", "朝向基准", "朝向前一格")
                ),
                CommandParam(
                    key = "block",
                    label = "方块",
                    required = false,
                    defaultValue = "stone",
                    hint = "if block 用，如 stone / minecraft:diamond_ore",
                    suggestions = Suggest.blocks.map { it.id },
                    suggestionLabels = Suggest.blocks.map { it.name }
                ),
                CommandParam(
                    key = "x2",
                    label = "终点 X",
                    required = false,
                    defaultValue = "~",
                    hint = "if blocks 的第二个角；点一下整组填完 x2 y2 z2",
                    suggestions = listOf("~ ~ ~", "~ ~-1 ~", "~1 ~ ~1"),
                    suggestionLabels = listOf("整组：当前位置", "整组：脚下方块", "整组：朝 +X 一格")
                ),
                CommandParam(
                    key = "y2",
                    label = "终点 Y",
                    required = false,
                    defaultValue = "~",
                    hint = "与终点 X 同"
                ),
                CommandParam(
                    key = "z2",
                    label = "终点 Z",
                    required = false,
                    defaultValue = "~",
                    hint = "与终点 X 同"
                ),
                CommandParam(
                    key = "x3",
                    label = "目标 X",
                    required = false,
                    defaultValue = "~",
                    hint = "拿来和上面那块区域逐格比对的落点；点一下整组填完 x3 y3 z3",
                    suggestions = listOf("~ ~ ~"),
                    suggestionLabels = listOf("当前位置")
                ),
                CommandParam(
                    key = "y3",
                    label = "目标 Y",
                    required = false,
                    defaultValue = "~",
                    hint = "与目标 X 同"
                ),
                CommandParam(
                    key = "z3",
                    label = "目标 Z",
                    required = false,
                    defaultValue = "~",
                    hint = "与目标 X 同"
                ),
                CommandParam(
                    key = "scanMode",
                    label = "比对模式",
                    type = ParamType.CHOICE,
                    defaultValue = "all",
                    choices = listOf("all", "masked"),
                    hint = "masked = 目标区域里原本是空气的格子跳过",
                    suggestions = listOf("all", "masked"),
                    suggestionLabels = listOf("全部方块都比", "只比非空气方块")
                ),
                CommandParam(
                    key = "objective",
                    label = "记分项",
                    required = false,
                    defaultValue = "scoreboard",
                    hint = "已存在的计分板目标名，如 scoreboard / kills"
                ),
                CommandParam(
                    key = "range",
                    label = "分数范围",
                    required = false,
                    defaultValue = "1..",
                    hint = "matches 后面写范围：1.. / ..0 / 5",
                    suggestions = listOf("1..", "1", "..0", "0..10", "1..10"),
                    suggestionLabels = listOf("至少 1 分", "正好 1 分", "小于等于 0", "0 到 10", "1 到 10")
                ),
                CommandParam(
                    key = "prefix",
                    label = "自定义子命令",
                    required = false,
                    hint = "如 as @a at @s if block ~ ~-1 ~ stone（顺序必须是 align/anchored/as/at/facing/in/positioned/rotated）"
                ),
                CommandParam(
                    key = "command",
                    label = "要执行的命令",
                    hint = "如 say 你好；不用写开头的斜杠",
                    suggestions = listOf("titleraw", "tellraw", "title", "say", "tell", "me", "give", "replaceitem", "clear", "scoreboard", "setblock", "fill", "clone", "time", "weather", "difficulty", "locate", "setworldspawn", "gamerule", "tickingarea", "effect", "summon", "kill", "damage", "tag", "testfor", "ride", "tp", "particle", "playsound", "camera", "fog", "screenshake", "stopsound", "music", "gamemode", "xp", "execute", "spreadplayers", "inputpermission", "structure", "dialogue", "reload", "function", "schedule", "help", "ability", "allowlist", "aimassist", "daylock", "clearspawnpoint", "wsserver", "controlscheme", "op", "deop", "permissions", "enchant", "event", "gametips", "hud", "immutableworld", "kick", "list", "loot", "mobevent", "place", "playanimation", "recipes", "reloadconfig", "save", "scriptevent", "setmaxplayers", "spawnpoint", "stop", "testforblock", "testforblocks", "toggledownfall", "worldbuilder", "volumearea", "gettopsolidblock", "globalpause", "getspawnpoint", "position", "closechat", "getlocalplayername", "getchunks", "itemswithtag", "tagsfromitem", "bossbar", "trigger", "achievement", "world_age", "spawnParticleEmitter", "clearrealmevents"),
                    suggestionLabels = listOf("JSON 标题", "JSON 消息", "标题", "系统广播", "私聊", "动作发言", "给予物品", "替换物品", "清除物品", "计分板", "放置方块", "填充", "复制区域", "时间", "天气", "游戏难度", "定位", "世界出生点", "游戏规则", "常加载区域", "状态效果", "生成实体", "清除实体", "造成伤害", "实体标签", "检测实体", "骑乘", "传送", "粒子效果", "播放音效", "镜头控制", "迷雾", "镜头抖动", "停止音效", "音乐", "游戏模式", "经验值", "条件执行", "随机散布", "输入权限", "结构", "对话", "重载", "执行函数", "计划任务", "命令帮助", "玩家能力", "白名单", "瞄准辅助", "永昼锁定", "清除出生点", "WebSocket 服务器", "相机控制方案", "设为管理员", "撤销管理员", "服务器权限", "附魔", "实体事件", "游戏提示", "HUD 元素", "锁定世界", "踢出玩家", "在线玩家", "战利品", "生物事件", "放置地物", "播放动画", "配方", "重载配置", "存档备份", "脚本事件", "最大玩家数", "个人出生点", "停止服务器", "检测方块", "检测区域", "切换天气", "世界建造者", "功能域", "顶部实心方块", "全局暂停", "获取出生点", "坐标开关", "关闭聊天", "本地玩家名", "已加载区块", "带标签物品", "物品标签", "Boss 血条", "触发器", "成就", "世界年龄", "粒子发射器", "Realm 事件")
                ),
            ),
            variants = listOf(
                CommandVariant("execute as {target} run {command}", require = mapOf("mode" to "as")),
                CommandVariant("execute as {target} at @s run {command}", require = mapOf("mode" to "as_at")),
                CommandVariant("execute at {target} run {command}", require = mapOf("mode" to "at")),
                CommandVariant("execute positioned {x} {y} {z} run {command}", require = mapOf("mode" to "positioned")),
                CommandVariant("execute if block {x} {y} {z} {block} run {command}", require = mapOf("mode" to "if_block")),
                CommandVariant("execute if blocks {x} {y} {z} {x2} {y2} {z2} {x3} {y3} {z3} {scanMode} run {command}", require = mapOf("mode" to "if_blocks")),
                CommandVariant("execute unless blocks {x} {y} {z} {x2} {y2} {z2} {x3} {y3} {z3} {scanMode} run {command}", require = mapOf("mode" to "unless_blocks")),
                CommandVariant("execute if score {target} {objective} matches {range} run {command}", require = mapOf("mode" to "if_score")),
                CommandVariant("execute if entity {target} run {command}", require = mapOf("mode" to "if_entity")),
                CommandVariant("execute unless entity {target} run {command}", require = mapOf("mode" to "unless_entity")),
                CommandVariant("execute align xyz run {command}", require = mapOf("mode" to "align")),
                CommandVariant("execute {prefix} run {command}", require = mapOf("mode" to "custom")),
                CommandVariant("execute run {command}")
            )
        ) { v ->
            if (v.vOr("mode", "") == "as") {
                if (!(v.v("target").isNotEmpty() && v.v("command").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("execute")
                sb.append(" ").append("as " + v.v("target") + " run " + v.v("command"))
                return@CommandSpec sb.toString()
            }
            if (v.vOr("mode", "") == "as_at") {
                if (!(v.v("target").isNotEmpty() && v.v("command").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("execute")
                sb.append(" ").append("as " + v.v("target") + " at @s run " + v.v("command"))
                return@CommandSpec sb.toString()
            }
            if (v.vOr("mode", "") == "at") {
                if (!(v.v("target").isNotEmpty() && v.v("command").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("execute")
                sb.append(" ").append("at " + v.v("target") + " run " + v.v("command"))
                return@CommandSpec sb.toString()
            }
            if (v.vOr("mode", "") == "positioned") {
                if (!(v.v("x").isNotEmpty() && v.v("y").isNotEmpty() && v.v("z").isNotEmpty() && v.v("command").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("execute")
                sb.append(" ").append("positioned " + v.v("x") + " " + v.v("y") + " " + v.v("z") + " run " + v.v("command"))
                return@CommandSpec sb.toString()
            }
            if (v.vOr("mode", "") == "if_block") {
                if (!(v.v("x").isNotEmpty() && v.v("y").isNotEmpty() && v.v("z").isNotEmpty() && v.v("block").isNotEmpty() && v.v("command").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("execute")
                sb.append(" ").append("if block " + v.v("x") + " " + v.v("y") + " " + v.v("z") + " " + v.v("block") + " run " + v.v("command"))
                return@CommandSpec sb.toString()
            }
            if (v.vOr("mode", "") == "if_blocks") {
                if (!(v.v("x").isNotEmpty() && v.v("y").isNotEmpty() && v.v("z").isNotEmpty() && v.v("x2").isNotEmpty() && v.v("y2").isNotEmpty() && v.v("z2").isNotEmpty() && v.v("x3").isNotEmpty() && v.v("y3").isNotEmpty() && v.v("z3").isNotEmpty() && v.v("scanMode").isNotEmpty() && v.v("command").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("execute")
                sb.append(" ").append("if blocks " + v.v("x") + " " + v.v("y") + " " + v.v("z") + " " + v.v("x2") + " " + v.v("y2") + " " + v.v("z2") + " " + v.v("x3") + " " + v.v("y3") + " " + v.v("z3") + " " + v.v("scanMode") + " run " + v.v("command"))
                return@CommandSpec sb.toString()
            }
            if (v.vOr("mode", "") == "unless_blocks") {
                if (!(v.v("x").isNotEmpty() && v.v("y").isNotEmpty() && v.v("z").isNotEmpty() && v.v("x2").isNotEmpty() && v.v("y2").isNotEmpty() && v.v("z2").isNotEmpty() && v.v("x3").isNotEmpty() && v.v("y3").isNotEmpty() && v.v("z3").isNotEmpty() && v.v("scanMode").isNotEmpty() && v.v("command").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("execute")
                sb.append(" ").append("unless blocks " + v.v("x") + " " + v.v("y") + " " + v.v("z") + " " + v.v("x2") + " " + v.v("y2") + " " + v.v("z2") + " " + v.v("x3") + " " + v.v("y3") + " " + v.v("z3") + " " + v.v("scanMode") + " run " + v.v("command"))
                return@CommandSpec sb.toString()
            }
            if (v.vOr("mode", "") == "if_score") {
                if (!(v.v("target").isNotEmpty() && v.v("objective").isNotEmpty() && v.v("range").isNotEmpty() && v.v("command").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("execute")
                sb.append(" ").append("if score " + v.v("target") + " " + v.v("objective") + " matches " + v.v("range") + " run " + v.v("command"))
                return@CommandSpec sb.toString()
            }
            if (v.vOr("mode", "") == "if_entity") {
                if (!(v.v("target").isNotEmpty() && v.v("command").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("execute")
                sb.append(" ").append("if entity " + v.v("target") + " run " + v.v("command"))
                return@CommandSpec sb.toString()
            }
            if (v.vOr("mode", "") == "unless_entity") {
                if (!(v.v("target").isNotEmpty() && v.v("command").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("execute")
                sb.append(" ").append("unless entity " + v.v("target") + " run " + v.v("command"))
                return@CommandSpec sb.toString()
            }
            if (v.vOr("mode", "") == "align") {
                if (!(v.v("command").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("execute")
                sb.append(" ").append("align xyz run " + v.v("command"))
                return@CommandSpec sb.toString()
            }
            if (v.vOr("mode", "") == "custom") {
                if (!(v.v("prefix").isNotEmpty() && v.v("command").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("execute")
                sb.append(" ").append(v.v("prefix") + " run " + v.v("command"))
                return@CommandSpec sb.toString()
            }
            if (!(v.v("command").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("execute")
            sb.append(" ").append("run " + v.v("command"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "spreadplayers",
            description = "随机散布",
            category = "玩家与游戏规则",
            aliases = listOf("随机散布"),
            params = listOf(
                CommandParam(
                    key = "x",
                    label = "中心 X",
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "z",
                    label = "中心 Z",
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "spreadDistance",
                    label = "最小间距",
                    type = ParamType.NUMBER,
                    defaultValue = "10"
                ),
                CommandParam(
                    key = "maxRange",
                    label = "散布范围",
                    type = ParamType.NUMBER,
                    defaultValue = "50"
                ),
                CommandParam(
                    key = "target",
                    label = "目标",
                    type = ParamType.SELECTOR,
                    defaultValue = "@a"
                ),
            )
        ) { v ->
            if (!(v.v("x").isNotEmpty() && v.v("z").isNotEmpty() && v.v("spreadDistance").isNotEmpty() && v.v("maxRange").isNotEmpty() && v.v("target").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("spreadplayers")
            sb.append(" ").append(v.v("x") + " " + v.v("z") + " " + v.v("spreadDistance") + " " + v.v("maxRange") + " " + v.v("target"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "inputpermission",
            description = "输入权限",
            category = "玩家与游戏规则",
            aliases = listOf("输入权限"),
            params = listOf(
                CommandParam(
                    key = "target",
                    label = "目标",
                    type = ParamType.SELECTOR,
                    defaultValue = "@a"
                ),
                CommandParam(
                    key = "permission",
                    label = "权限项",
                    type = ParamType.CHOICE,
                    defaultValue = "movement",
                    choices = listOf("movement", "camera")
                ),
                CommandParam(
                    key = "action",
                    label = "操作",
                    type = ParamType.CHOICE,
                    defaultValue = "set",
                    choices = listOf("set", "query"),
                    hint = "query = 只查询当前状态"
                ),
                CommandParam(
                    key = "state",
                    label = "状态",
                    type = ParamType.CHOICE,
                    defaultValue = "disabled",
                    choices = listOf("enabled", "disabled")
                ),
            ),
            variants = listOf(
                CommandVariant("inputpermission query {target} {permission}", require = mapOf("action" to "query")),
                CommandVariant("inputpermission set {target} {permission} {state}", require = mapOf("0" to "target", "1" to "permission", "2" to "state")),
                CommandVariant("inputpermission query @a movement")
            )
        ) { v ->
            if (v.vOr("action", "") == "query") {
                if (!(v.v("target").isNotEmpty() && v.v("permission").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("inputpermission")
                sb.append(" ").append("query " + v.v("target") + " " + v.v("permission"))
                return@CommandSpec sb.toString()
            }
            if (v.v("target").isNotEmpty() && v.v("permission").isNotEmpty() && v.v("state").isNotEmpty()) {
                if (!(v.v("target").isNotEmpty() && v.v("permission").isNotEmpty() && v.v("state").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("inputpermission")
                sb.append(" ").append("set " + v.v("target") + " " + v.v("permission") + " " + v.v("state"))
                return@CommandSpec sb.toString()
            }
            val sb = StringBuilder("inputpermission")
            sb.append(" ").append("query @a movement")
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "structure",
            description = "结构",
            category = "世界与方块",
            aliases = listOf("结构"),
            params = listOf(
                CommandParam(
                    key = "action",
                    label = "操作",
                    type = ParamType.CHOICE,
                    defaultValue = "save",
                    choices = listOf("save", "load", "delete"),
                    suggestions = listOf("save", "load", "delete"),
                    suggestionLabels = listOf("保存", "加载", "删除")
                ),
                CommandParam(
                    key = "name",
                    label = "结构名"
                ),
                CommandParam(
                    key = "from",
                    label = "起始坐标",
                    required = false,
                    defaultValue = "~ ~ ~"
                ),
                CommandParam(
                    key = "to",
                    label = "结束坐标",
                    required = false,
                    defaultValue = "~ ~ ~"
                ),
                CommandParam(
                    key = "x",
                    label = "X",
                    required = false,
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "y",
                    label = "Y",
                    required = false,
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "z",
                    label = "Z",
                    required = false,
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "rotation",
                    label = "旋转",
                    type = ParamType.CHOICE,
                    required = false,
                    defaultValue = "0_degrees",
                    choices = listOf("0_degrees", "90_degrees", "180_degrees", "270_degrees"),
                    suggestions = listOf("0_degrees", "90_degrees", "180_degrees", "270_degrees"),
                    suggestionLabels = listOf("0°", "90°", "180°", "270°")
                ),
                CommandParam(
                    key = "mirror",
                    label = "镜像",
                    type = ParamType.CHOICE,
                    required = false,
                    defaultValue = "none",
                    choices = listOf("none", "x", "z", "xz"),
                    suggestions = listOf("none", "x", "z", "xz"),
                    suggestionLabels = listOf("无", "X 轴", "Z 轴", "XZ 轴")
                ),
                CommandParam(
                    key = "animationMode",
                    label = "生成动画",
                    type = ParamType.CHOICE,
                    required = false,
                    defaultValue = "block_by_block",
                    choices = listOf("block_by_block", "layer_by_layer"),
                    suggestions = listOf("block_by_block", "layer_by_layer"),
                    suggestionLabels = listOf("逐方块", "逐层")
                ),
                CommandParam(
                    key = "animationSeconds",
                    label = "动画秒数",
                    type = ParamType.NUMBER,
                    required = false,
                    defaultValue = "0"
                ),
                CommandParam(
                    key = "includeEntities",
                    label = "包含实体",
                    type = ParamType.BOOLEAN,
                    required = false,
                    defaultValue = "false"
                ),
                CommandParam(
                    key = "saveMode",
                    label = "保存到",
                    type = ParamType.CHOICE,
                    required = false,
                    defaultValue = "memory",
                    choices = listOf("memory", "disk"),
                    suggestions = listOf("memory", "disk"),
                    suggestionLabels = listOf("内存", "磁盘")
                ),
                CommandParam(
                    key = "includeBlocks",
                    label = "包含方块",
                    type = ParamType.BOOLEAN,
                    required = false,
                    defaultValue = "true"
                ),
            ),
            variants = listOf(
                CommandVariant("structure delete {name}", require = mapOf("action" to "delete")),
                CommandVariant("structure load {name} {x} {y} {z} {{rotation}} {{mirror}} {{animationMode}} {{animationSeconds}} {{includeEntities}} {{includeBlocks}}", require = mapOf("action" to "load")),
                CommandVariant("structure save {name} {from} {to} {{includeEntities}} {{saveMode}} {{includeBlocks}}", require = mapOf("action" to "save")),
                CommandVariant("structure save {name} {from} {to}")
            )
        ) { v ->
            if (v.vOr("action", "") == "delete") {
                if (!(v.v("name").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("structure")
                sb.append(" ").append("delete " + v.v("name"))
                return@CommandSpec sb.toString()
            }
            if (v.vOr("action", "") == "load") {
                if (!(v.v("name").isNotEmpty() && v.v("x").isNotEmpty() && v.v("y").isNotEmpty() && v.v("z").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("structure")
                sb.append(" ").append("load " + v.v("name") + " " + v.v("x") + " " + v.v("y") + " " + v.v("z"))
                if (v.v("rotation").isNotEmpty()) sb.append(" ").append(v.v("rotation"))
                if (v.v("mirror").isNotEmpty()) sb.append(" ").append(v.v("mirror"))
                if (v.v("animationMode").isNotEmpty()) sb.append(" ").append(v.v("animationMode"))
                if (v.v("animationSeconds").isNotEmpty()) sb.append(" ").append(v.v("animationSeconds"))
                if (v.v("includeEntities").isNotEmpty()) sb.append(" ").append(v.v("includeEntities"))
                if (v.v("includeBlocks").isNotEmpty()) sb.append(" ").append(v.v("includeBlocks"))
                return@CommandSpec sb.toString()
            }
            if (v.vOr("action", "") == "save") {
                if (!(v.v("name").isNotEmpty() && v.v("from").isNotEmpty() && v.v("to").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("structure")
                sb.append(" ").append("save " + v.v("name") + " " + v.v("from") + " " + v.v("to"))
                if (v.v("includeEntities").isNotEmpty()) sb.append(" ").append(v.v("includeEntities"))
                if (v.v("saveMode").isNotEmpty()) sb.append(" ").append(v.v("saveMode"))
                if (v.v("includeBlocks").isNotEmpty()) sb.append(" ").append(v.v("includeBlocks"))
                return@CommandSpec sb.toString()
            }
            if (!(v.v("name").isNotEmpty() && v.v("from").isNotEmpty() && v.v("to").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("structure")
            sb.append(" ").append("save " + v.v("name") + " " + v.v("from") + " " + v.v("to"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "dialogue",
            description = "对话",
            category = "玩家与游戏规则",
            aliases = listOf("对话"),
            params = listOf(
                CommandParam(
                    key = "action",
                    label = "操作",
                    type = ParamType.CHOICE,
                    defaultValue = "open",
                    choices = listOf("open", "change"),
                    suggestions = listOf("open", "change"),
                    suggestionLabels = listOf("打开", "切换")
                ),
                CommandParam(
                    key = "npc",
                    label = "NPC",
                    type = ParamType.SELECTOR,
                    defaultValue = "@e[type=npc]"
                ),
                CommandParam(
                    key = "player",
                    label = "玩家",
                    type = ParamType.SELECTOR,
                    required = false,
                    defaultValue = "@s"
                ),
                CommandParam(
                    key = "sceneTag",
                    label = "场景标签",
                    required = false,
                    hint = "留空 = 用 NPC 自带的对话"
                ),
            ),
            variants = listOf(
                CommandVariant("dialogue change {npc} {sceneTag} {{player}}", require = mapOf("action" to "change")),
                CommandVariant("dialogue open {npc} {player} {{sceneTag}}")
            )
        ) { v ->
            if (v.vOr("action", "") == "change") {
                if (!(v.v("npc").isNotEmpty() && v.v("sceneTag").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("dialogue")
                sb.append(" ").append("change " + v.v("npc") + " " + v.v("sceneTag"))
                if (v.v("player").isNotEmpty()) sb.append(" ").append(v.v("player"))
                return@CommandSpec sb.toString()
            }
            if (!(v.v("npc").isNotEmpty() && v.v("player").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("dialogue")
            sb.append(" ").append("open " + v.v("npc") + " " + v.v("player"))
            if (v.v("sceneTag").isNotEmpty()) sb.append(" ").append(v.v("sceneTag"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "reload",
            description = "重载",
            category = "玩家与游戏规则",
            aliases = listOf("重载"),
            params = emptyList()
        ) { v ->
            val sb = StringBuilder("reload")
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "function",
            description = "执行函数",
            category = "玩家与游戏规则",
            aliases = listOf("函数"),
            params = listOf(
                CommandParam(
                    key = "name",
                    label = "函数路径",
                    hint = "如 mypack:start"
                ),
            )
        ) { v ->
            if (!(v.v("name").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("function")
            sb.append(" ").append(v.v("name"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "schedule",
            description = "计划任务",
            category = "玩家与游戏规则",
            aliases = listOf("计划任务", "定时"),
            params = listOf(
                CommandParam(
                    key = "branch",
                    label = "类别",
                    type = ParamType.CHOICE,
                    defaultValue = "delay",
                    choices = listOf("delay", "on_area_loaded"),
                    suggestions = listOf("delay", "on_area_loaded"),
                    suggestionLabels = listOf("延迟", "区域加载")
                ),
                CommandParam(
                    key = "action",
                    label = "操作",
                    type = ParamType.CHOICE,
                    defaultValue = "add",
                    choices = listOf("add", "clear"),
                    suggestions = listOf("add", "clear"),
                    suggestionLabels = listOf("添加", "清除")
                ),
                CommandParam(
                    key = "name",
                    label = "函数路径",
                    defaultValue = "mypack:start"
                ),
                CommandParam(
                    key = "delay",
                    label = "延迟刻数",
                    type = ParamType.NUMBER,
                    required = false,
                    defaultValue = "20",
                    hint = "20 刻 = 1 秒"
                ),
                CommandParam(
                    key = "mode",
                    label = "重复时",
                    type = ParamType.CHOICE,
                    required = false,
                    defaultValue = "replace",
                    choices = listOf("replace", "append"),
                    suggestions = listOf("replace", "append"),
                    suggestionLabels = listOf("替换", "追加")
                ),
                CommandParam(
                    key = "circle",
                    label = "区域",
                    required = false,
                    defaultValue = "0 0 0 20",
                    hint = "圆心三坐标 + 半径"
                ),
                CommandParam(
                    key = "kind",
                    label = "清除对象",
                    type = ParamType.CHOICE,
                    required = false,
                    defaultValue = "function",
                    choices = listOf("function", "tickingarea"),
                    suggestions = listOf("function", "tickingarea"),
                    suggestionLabels = listOf("函数", "常加载区域")
                ),
                CommandParam(
                    key = "chunkX",
                    label = "区块 X",
                    required = false
                ),
                CommandParam(
                    key = "chunkZ",
                    label = "区块 Z",
                    required = false
                ),
            ),
            variants = listOf(
                CommandVariant("schedule delay clear {name}", require = mapOf("branch" to "delay", "action" to "clear")),
                CommandVariant("schedule delay add {name} {delay} {{mode}}", require = mapOf("branch" to "delay", "action" to "add")),
                CommandVariant("schedule on_area_loaded clear tickingarea {name} {{chunkX}} {{chunkZ}}", require = mapOf("branch" to "on_area_loaded", "action" to "clear", "kind" to "tickingarea")),
                CommandVariant("schedule on_area_loaded clear function {name}", require = mapOf("branch" to "on_area_loaded", "action" to "clear")),
                CommandVariant("schedule on_area_loaded add circle {circle} {name}", require = mapOf("branch" to "on_area_loaded", "action" to "add")),
                CommandVariant("schedule delay add mypack:start 20")
            )
        ) { v ->
            if (v.vOr("branch", "") == "delay" && v.vOr("action", "") == "clear") {
                if (!(v.v("name").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("schedule")
                sb.append(" ").append("delay clear " + v.v("name"))
                return@CommandSpec sb.toString()
            }
            if (v.vOr("branch", "") == "delay" && v.vOr("action", "") == "add") {
                if (!(v.v("name").isNotEmpty() && v.v("delay").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("schedule")
                sb.append(" ").append("delay add " + v.v("name") + " " + v.v("delay"))
                if (v.v("mode").isNotEmpty()) sb.append(" ").append(v.v("mode"))
                return@CommandSpec sb.toString()
            }
            if (v.vOr("branch", "") == "on_area_loaded" && v.vOr("action", "") == "clear" && v.vOr("kind", "") == "tickingarea") {
                if (!(v.v("name").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("schedule")
                sb.append(" ").append("on_area_loaded clear tickingarea " + v.v("name"))
                if (v.v("chunkX").isNotEmpty()) sb.append(" ").append(v.v("chunkX"))
                if (v.v("chunkZ").isNotEmpty()) sb.append(" ").append(v.v("chunkZ"))
                return@CommandSpec sb.toString()
            }
            if (v.vOr("branch", "") == "on_area_loaded" && v.vOr("action", "") == "clear") {
                if (!(v.v("name").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("schedule")
                sb.append(" ").append("on_area_loaded clear function " + v.v("name"))
                return@CommandSpec sb.toString()
            }
            if (v.vOr("branch", "") == "on_area_loaded" && v.vOr("action", "") == "add") {
                if (!(v.v("circle").isNotEmpty() && v.v("name").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("schedule")
                sb.append(" ").append("on_area_loaded add circle " + v.v("circle") + " " + v.v("name"))
                return@CommandSpec sb.toString()
            }
            val sb = StringBuilder("schedule")
            sb.append(" ").append("delay add mypack:start 20")
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "help",
            description = "命令帮助",
            category = "文本显示",
            aliases = listOf("帮助", "命令帮助"),
            params = listOf(
                CommandParam(
                    key = "command",
                    label = "命令名",
                    required = false,
                    hint = "填了就看这条命令的用法；不填则列出全部"
                ),
                CommandParam(
                    key = "page",
                    label = "页码",
                    type = ParamType.NUMBER,
                    required = false,
                    defaultValue = "1"
                ),
            ),
            variants = listOf(
                CommandVariant("help {command}", require = mapOf("0" to "command")),
                CommandVariant("help {page|1}")
            )
        ) { v ->
            if (v.v("command").isNotEmpty()) {
                if (!(v.v("command").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("help")
                sb.append(" ").append(v.v("command"))
                return@CommandSpec sb.toString()
            }
            val sb = StringBuilder("help")
            sb.append(" ").append(v.vOr("page", "1"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "ability",
            description = "玩家能力",
            category = "玩家与游戏规则",
            aliases = listOf("玩家能力", "飞行隐身"),
            params = listOf(
                CommandParam(
                    key = "player",
                    label = "玩家",
                    type = ParamType.SELECTOR,
                    defaultValue = "@s"
                ),
                CommandParam(
                    key = "ability",
                    label = "能力",
                    required = false,
                    hint = "如 mayfly、mute、worldbuilder、invulnerable"
                ),
                CommandParam(
                    key = "value",
                    label = "开关",
                    type = ParamType.BOOLEAN,
                    required = false,
                    defaultValue = "true"
                ),
            )
        ) { v ->
            if (!(v.v("player").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("ability")
            sb.append(" ").append(v.v("player"))
            if (v.v("ability").isNotEmpty()) sb.append(" ").append(v.v("ability"))
            if (v.v("value").isNotEmpty()) sb.append(" ").append(v.v("value"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "allowlist",
            description = "白名单",
            category = "玩家与游戏规则",
            aliases = listOf("服务器白名单", "允许名单"),
            params = listOf(
                CommandParam(
                    key = "mode",
                    label = "操作",
                    type = ParamType.CHOICE,
                    defaultValue = "list",
                    choices = listOf("add", "remove", "list", "reload")
                ),
                CommandParam(
                    key = "name",
                    label = "玩家名",
                    required = false,
                    hint = "add / remove 时填；不需要玩家在线"
                ),
            ),
            variants = listOf(
                CommandVariant("allowlist list", require = mapOf("mode" to "list")),
                CommandVariant("allowlist reload", require = mapOf("mode" to "reload")),
                CommandVariant("allowlist {mode} {name}", require = mapOf("0" to "name")),
                CommandVariant("")
            )
        ) { v ->
            if (v.vOr("mode", "") == "list") {
                val sb = StringBuilder("allowlist")
                sb.append(" ").append("list")
                return@CommandSpec sb.toString()
            }
            if (v.vOr("mode", "") == "reload") {
                val sb = StringBuilder("allowlist")
                sb.append(" ").append("reload")
                return@CommandSpec sb.toString()
            }
            if (v.v("name").isNotEmpty()) {
                if (!(v.v("mode").isNotEmpty() && v.v("name").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("allowlist")
                sb.append(" ").append(v.v("mode") + " " + v.v("name"))
                return@CommandSpec sb.toString()
            }
            return@CommandSpec null
        },

        CommandSpec(
            keyword = "aimassist",
            description = "瞄准辅助",
            category = "玩家与游戏规则",
            aliases = listOf("瞄准辅助"),
            params = listOf(
                CommandParam(
                    key = "players",
                    label = "玩家",
                    type = ParamType.SELECTOR,
                    defaultValue = "@s"
                ),
                CommandParam(
                    key = "mode",
                    label = "操作",
                    type = ParamType.CHOICE,
                    defaultValue = "clear",
                    choices = listOf("clear", "set")
                ),
                CommandParam(
                    key = "angleX",
                    label = "水平角度",
                    type = ParamType.NUMBER,
                    required = false,
                    hint = "set 时可选"
                ),
                CommandParam(
                    key = "angleY",
                    label = "垂直角度",
                    type = ParamType.NUMBER,
                    required = false
                ),
                CommandParam(
                    key = "distance",
                    label = "最大距离",
                    type = ParamType.NUMBER,
                    required = false
                ),
                CommandParam(
                    key = "targetMode",
                    label = "目标模式",
                    required = false,
                    hint = "AimAssistTargetMode 枚举"
                ),
                CommandParam(
                    key = "presetId",
                    label = "预设 ID",
                    required = false
                ),
            )
        ) { v ->
            if (!(v.v("players").isNotEmpty() && v.v("mode").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("aimassist")
            sb.append(" ").append(v.v("players") + " " + v.v("mode"))
            if (v.v("angleX").isNotEmpty()) sb.append(" ").append(v.v("angleX"))
            if (v.v("angleY").isNotEmpty()) sb.append(" ").append(v.v("angleY"))
            if (v.v("distance").isNotEmpty()) sb.append(" ").append(v.v("distance"))
            if (v.v("targetMode").isNotEmpty()) sb.append(" ").append(v.v("targetMode"))
            if (v.v("presetId").isNotEmpty()) sb.append(" ").append(v.v("presetId"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "daylock",
            description = "永昼锁定",
            category = "世界与方块",
            aliases = listOf("锁定昼夜", "永昼"),
            params = listOf(
                CommandParam(
                    key = "lock",
                    label = "锁定",
                    type = ParamType.BOOLEAN,
                    required = false,
                    defaultValue = "true"
                ),
            )
        ) { v ->
            val sb = StringBuilder("daylock")
            if (v.v("lock").isNotEmpty()) sb.append(" ").append(v.v("lock"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "clearspawnpoint",
            description = "清除出生点",
            category = "世界与方块",
            aliases = listOf("清除出生点"),
            params = listOf(
                CommandParam(
                    key = "player",
                    label = "玩家",
                    type = ParamType.SELECTOR,
                    required = false,
                    defaultValue = "@s"
                ),
            )
        ) { v ->
            val sb = StringBuilder("clearspawnpoint")
            if (v.v("player").isNotEmpty()) sb.append(" ").append(v.v("player"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "wsserver",
            description = "WebSocket 服务器",
            category = "玩家与游戏规则",
            aliases = listOf("连接 WebSocket"),
            params = listOf(
                CommandParam(
                    key = "uri",
                    label = "服务器地址",
                    defaultValue = "ws://localhost:19131",
                    hint = "如 ws://localhost:19131"
                ),
            )
        ) { v ->
            if (!(v.v("uri").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("wsserver")
            sb.append(" ").append(v.v("uri"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "controlscheme",
            description = "相机控制方案",
            category = "玩家与游戏规则",
            aliases = listOf("控制方案"),
            params = listOf(
                CommandParam(
                    key = "players",
                    label = "玩家",
                    type = ParamType.SELECTOR,
                    defaultValue = "@s"
                ),
                CommandParam(
                    key = "mode",
                    label = "操作",
                    type = ParamType.CHOICE,
                    defaultValue = "clear",
                    choices = listOf("clear", "set")
                ),
                CommandParam(
                    key = "scheme",
                    label = "控制方案",
                    required = false,
                    hint = "set 时必填，见 controlscheme 枚举"
                ),
            )
        ) { v ->
            if (!(v.v("players").isNotEmpty() && v.v("mode").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("controlscheme")
            sb.append(" ").append(v.v("players") + " " + v.v("mode"))
            if (v.v("scheme").isNotEmpty()) sb.append(" ").append(v.v("scheme"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "op",
            description = "设为管理员",
            category = "玩家与游戏规则",
            aliases = listOf("授予管理员", "给OP"),
            params = listOf(
                CommandParam(
                    key = "player",
                    label = "玩家",
                    type = ParamType.SELECTOR,
                    defaultValue = "@s"
                ),
            )
        ) { v ->
            if (!(v.v("player").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("op")
            sb.append(" ").append(v.v("player"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "deop",
            description = "撤销管理员",
            category = "玩家与游戏规则",
            aliases = listOf("撤销管理员", "取消OP"),
            params = listOf(
                CommandParam(
                    key = "player",
                    label = "玩家",
                    type = ParamType.SELECTOR,
                    defaultValue = "@s"
                ),
            )
        ) { v ->
            if (!(v.v("player").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("deop")
            sb.append(" ").append(v.v("player"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "permissions",
            description = "服务器权限",
            category = "玩家与游戏规则",
            aliases = listOf("权限", "服务器权限"),
            params = listOf(
                CommandParam(
                    key = "mode",
                    label = "操作",
                    type = ParamType.CHOICE,
                    defaultValue = "list",
                    choices = listOf("list", "reload", "set")
                ),
                CommandParam(
                    key = "player",
                    label = "玩家",
                    type = ParamType.SELECTOR,
                    required = false,
                    defaultValue = "@s"
                ),
                CommandParam(
                    key = "level",
                    label = "权限等级",
                    required = false,
                    hint = "如 member / operator / visitor"
                ),
            ),
            variants = listOf(
                CommandVariant("permissions list", require = mapOf("mode" to "list")),
                CommandVariant("permissions reload", require = mapOf("mode" to "reload")),
                CommandVariant("permissions set {player} {{level}}", require = mapOf("0" to "player")),
                CommandVariant("")
            )
        ) { v ->
            if (v.vOr("mode", "") == "list") {
                val sb = StringBuilder("permissions")
                sb.append(" ").append("list")
                return@CommandSpec sb.toString()
            }
            if (v.vOr("mode", "") == "reload") {
                val sb = StringBuilder("permissions")
                sb.append(" ").append("reload")
                return@CommandSpec sb.toString()
            }
            if (v.v("player").isNotEmpty()) {
                if (!(v.v("player").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("permissions")
                sb.append(" ").append("set " + v.v("player"))
                if (v.v("level").isNotEmpty()) sb.append(" ").append(v.v("level"))
                return@CommandSpec sb.toString()
            }
            return@CommandSpec null
        },

        CommandSpec(
            keyword = "enchant",
            description = "附魔",
            category = "物品",
            aliases = listOf("附魔", "给手持物品附魔"),
            params = listOf(
                CommandParam(
                    key = "player",
                    label = "玩家",
                    type = ParamType.SELECTOR,
                    defaultValue = "@s"
                ),
                CommandParam(
                    key = "enchantment",
                    label = "附魔",
                    defaultValue = "sharpness",
                    hint = "附魔名（如 sharpness）或数字 ID"
                ),
                CommandParam(
                    key = "level",
                    label = "等级",
                    type = ParamType.NUMBER,
                    required = false,
                    defaultValue = "1"
                ),
            )
        ) { v ->
            if (!(v.v("player").isNotEmpty() && v.v("enchantment").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("enchant")
            sb.append(" ").append(v.v("player") + " " + v.v("enchantment"))
            if (v.v("level").isNotEmpty()) sb.append(" ").append(v.v("level"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "event",
            description = "实体事件",
            category = "实体与效果",
            aliases = listOf("实体事件"),
            params = listOf(
                CommandParam(
                    key = "target",
                    label = "目标",
                    type = ParamType.SELECTOR,
                    defaultValue = "@e"
                ),
                CommandParam(
                    key = "eventName",
                    label = "事件名",
                    defaultValue = "minecraft:entity_born",
                    hint = "如 minecraft:entity_born"
                ),
            )
        ) { v ->
            if (!(v.v("target").isNotEmpty() && v.v("eventName").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("event")
            sb.append(" ").append("entity " + v.v("target") + " " + v.v("eventName"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "gametips",
            description = "游戏提示",
            category = "玩家与游戏规则",
            aliases = listOf("游戏提示"),
            params = listOf(
                CommandParam(
                    key = "status",
                    label = "状态",
                    type = ParamType.CHOICE,
                    defaultValue = "on",
                    choices = listOf("on", "off")
                ),
            )
        ) { v ->
            if (!(v.v("status").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("gametips")
            sb.append(" ").append(v.v("status"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "hud",
            description = "HUD 元素",
            category = "玩家与游戏规则",
            aliases = listOf("界面元素", "HUD"),
            params = listOf(
                CommandParam(
                    key = "target",
                    label = "目标",
                    type = ParamType.SELECTOR,
                    defaultValue = "@s"
                ),
                CommandParam(
                    key = "visible",
                    label = "可见性",
                    type = ParamType.CHOICE,
                    defaultValue = "hide",
                    choices = listOf("hide", "show")
                ),
                CommandParam(
                    key = "element",
                    label = "HUD 元素",
                    required = false,
                    hint = "如 paper_doll、armor、tooltips、crosshair"
                ),
            )
        ) { v ->
            if (!(v.v("target").isNotEmpty() && v.v("visible").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("hud")
            sb.append(" ").append(v.v("target") + " " + v.v("visible"))
            if (v.v("element").isNotEmpty()) sb.append(" ").append(v.v("element"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "immutableworld",
            description = "锁定世界",
            category = "世界与方块",
            aliases = listOf("世界不可变", "锁世界"),
            params = listOf(
                CommandParam(
                    key = "value",
                    label = "锁定",
                    type = ParamType.BOOLEAN,
                    required = false,
                    defaultValue = "true"
                ),
            )
        ) { v ->
            val sb = StringBuilder("immutableworld")
            if (v.v("value").isNotEmpty()) sb.append(" ").append(v.v("value"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "kick",
            description = "踢出玩家",
            category = "玩家与游戏规则",
            aliases = listOf("踢出玩家", "踢人"),
            params = listOf(
                CommandParam(
                    key = "target",
                    label = "玩家",
                    type = ParamType.SELECTOR,
                    defaultValue = "@s"
                ),
                CommandParam(
                    key = "reason",
                    label = "原因",
                    type = ParamType.LONG_TEXT,
                    required = false,
                    hint = "会显示给被踢的玩家"
                ),
            )
        ) { v ->
            if (!(v.v("target").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("kick")
            sb.append(" ").append(v.v("target"))
            if (v.v("reason").isNotEmpty()) sb.append(" ").append(v.v("reason"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "list",
            description = "在线玩家",
            category = "玩家与游戏规则",
            aliases = listOf("玩家列表", "在线玩家"),
            params = emptyList()
        ) { v ->
            val sb = StringBuilder("list")
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "loot",
            description = "战利品",
            category = "物品",
            aliases = listOf("战利品", "掉落物品"),
            params = listOf(
                CommandParam(
                    key = "targetMode",
                    label = "给到哪",
                    type = ParamType.CHOICE,
                    defaultValue = "give",
                    choices = listOf("give", "insert", "spawn")
                ),
                CommandParam(
                    key = "player",
                    label = "玩家",
                    type = ParamType.SELECTOR,
                    required = false,
                    defaultValue = "@s",
                    hint = "give 时用"
                ),
                CommandParam(
                    key = "x",
                    label = "X",
                    required = false,
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "y",
                    label = "Y",
                    required = false,
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "z",
                    label = "Z",
                    required = false,
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "sourceMode",
                    label = "来源",
                    type = ParamType.CHOICE,
                    defaultValue = "loot",
                    choices = listOf("loot", "kill", "mine")
                ),
                CommandParam(
                    key = "table",
                    label = "战利品表",
                    required = false,
                    defaultValue = "minecraft:chests/simple_dungeon",
                    suggestions = Suggest.lootTables.map { it.id },
                    suggestionLabels = Suggest.lootTables.map { it.name }
                ),
                CommandParam(
                    key = "tool",
                    label = "工具",
                    required = false,
                    hint = "仅 mine 用：挖方块时当作手持工具",
                    suggestions = Suggest.lootTools.map { it.id },
                    suggestionLabels = Suggest.lootTools.map { it.name }
                ),
                CommandParam(
                    key = "entity",
                    label = "实体",
                    type = ParamType.SELECTOR,
                    required = false,
                    defaultValue = "@e",
                    hint = "source 选 kill 时填"
                ),
            ),
            variants = listOf(
                CommandVariant("loot {targetMode} {player} kill {entity}", require = mapOf("sourceMode" to "kill")),
                CommandVariant("loot {targetMode} {player} mine {x} {y} {z} {{tool}}", require = mapOf("sourceMode" to "mine")),
                CommandVariant("loot give {player} loot {table}", require = mapOf("targetMode" to "give")),
                CommandVariant("loot {targetMode} {x} {y} {z} loot {table}", require = mapOf("0" to "x")),
                CommandVariant("")
            )
        ) { v ->
            if (v.vOr("sourceMode", "") == "kill") {
                if (!(v.v("targetMode").isNotEmpty() && v.v("player").isNotEmpty() && v.v("entity").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("loot")
                sb.append(" ").append(v.v("targetMode") + " " + v.v("player") + " kill " + v.v("entity"))
                return@CommandSpec sb.toString()
            }
            if (v.vOr("sourceMode", "") == "mine") {
                if (!(v.v("targetMode").isNotEmpty() && v.v("player").isNotEmpty() && v.v("x").isNotEmpty() && v.v("y").isNotEmpty() && v.v("z").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("loot")
                sb.append(" ").append(v.v("targetMode") + " " + v.v("player") + " mine " + v.v("x") + " " + v.v("y") + " " + v.v("z"))
                if (v.v("tool").isNotEmpty()) sb.append(" ").append(v.v("tool"))
                return@CommandSpec sb.toString()
            }
            if (v.vOr("targetMode", "") == "give") {
                if (!(v.v("player").isNotEmpty() && v.v("table").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("loot")
                sb.append(" ").append("give " + v.v("player") + " loot " + v.v("table"))
                return@CommandSpec sb.toString()
            }
            if (v.v("x").isNotEmpty()) {
                if (!(v.v("targetMode").isNotEmpty() && v.v("x").isNotEmpty() && v.v("y").isNotEmpty() && v.v("z").isNotEmpty() && v.v("table").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("loot")
                sb.append(" ").append(v.v("targetMode") + " " + v.v("x") + " " + v.v("y") + " " + v.v("z") + " loot " + v.v("table"))
                return@CommandSpec sb.toString()
            }
            return@CommandSpec null
        },

        CommandSpec(
            keyword = "mobevent",
            description = "生物事件",
            category = "实体与效果",
            aliases = listOf("生物事件"),
            params = listOf(
                CommandParam(
                    key = "event",
                    label = "生物事件",
                    defaultValue = "minecraft:pillager_patrols_event",
                    hint = "如 minecraft:pillager_patrols_event"
                ),
                CommandParam(
                    key = "value",
                    label = "开关",
                    type = ParamType.BOOLEAN,
                    required = false,
                    defaultValue = "true"
                ),
            )
        ) { v ->
            if (!(v.v("event").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("mobevent")
            sb.append(" ").append(v.v("event"))
            if (v.v("value").isNotEmpty()) sb.append(" ").append(v.v("value"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "place",
            description = "放置地物",
            category = "世界与方块",
            aliases = listOf("放置结构", "放地物"),
            params = listOf(
                CommandParam(
                    key = "kind",
                    label = "类型",
                    type = ParamType.CHOICE,
                    defaultValue = "feature",
                    choices = listOf("feature", "featurerule", "jigsaw", "structure")
                ),
                CommandParam(
                    key = "name",
                    label = "名称",
                    defaultValue = "minecraft:oak",
                    hint = "feature 填地物名（如 minecraft:oak）；structure 填结构名"
                ),
                CommandParam(
                    key = "x",
                    label = "X",
                    required = false,
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "y",
                    label = "Y",
                    required = false,
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "z",
                    label = "Z",
                    required = false,
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "pool",
                    label = "拼图池",
                    required = false,
                    hint = "jigsaw 专用，如 minecraft:village/plains/houses"
                ),
                CommandParam(
                    key = "jigsawTarget",
                    label = "起始拼图",
                    required = false,
                    hint = "jigsaw 专用"
                ),
                CommandParam(
                    key = "maxDepth",
                    label = "最大深度",
                    type = ParamType.NUMBER,
                    required = false,
                    defaultValue = "7",
                    hint = "jigsaw 专用"
                ),
            ),
            variants = listOf(
                CommandVariant("place jigsaw {pool} {jigsawTarget} {maxDepth|7} {{x}} {{y}} {{z}}", require = mapOf("kind" to "jigsaw")),
                CommandVariant("place {kind} {name} {{x}} {{y}} {{z}}", require = mapOf("0" to "name")),
                CommandVariant("")
            )
        ) { v ->
            if (v.vOr("kind", "") == "jigsaw") {
                if (!(v.v("pool").isNotEmpty() && v.v("jigsawTarget").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("place")
                sb.append(" ").append("jigsaw " + v.v("pool") + " " + v.v("jigsawTarget") + " " + v.vOr("maxDepth", "7"))
                if (v.v("x").isNotEmpty()) sb.append(" ").append(v.v("x"))
                if (v.v("y").isNotEmpty()) sb.append(" ").append(v.v("y"))
                if (v.v("z").isNotEmpty()) sb.append(" ").append(v.v("z"))
                return@CommandSpec sb.toString()
            }
            if (v.v("name").isNotEmpty()) {
                if (!(v.v("kind").isNotEmpty() && v.v("name").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("place")
                sb.append(" ").append(v.v("kind") + " " + v.v("name"))
                if (v.v("x").isNotEmpty()) sb.append(" ").append(v.v("x"))
                if (v.v("y").isNotEmpty()) sb.append(" ").append(v.v("y"))
                if (v.v("z").isNotEmpty()) sb.append(" ").append(v.v("z"))
                return@CommandSpec sb.toString()
            }
            return@CommandSpec null
        },

        CommandSpec(
            keyword = "playanimation",
            description = "播放动画",
            category = "实体与效果",
            aliases = listOf("播放动画"),
            params = listOf(
                CommandParam(
                    key = "entity",
                    label = "实体",
                    type = ParamType.SELECTOR,
                    defaultValue = "@e"
                ),
                CommandParam(
                    key = "animation",
                    label = "动画名",
                    defaultValue = "animation.armor_stand.attack_rot",
                    hint = "行为包里的动画名"
                ),
                CommandParam(
                    key = "nextState",
                    label = "下一状态",
                    required = false
                ),
                CommandParam(
                    key = "blendOutTime",
                    label = "淡出秒数",
                    type = ParamType.NUMBER,
                    required = false
                ),
                CommandParam(
                    key = "stopExpression",
                    label = "停止表达式",
                    required = false
                ),
                CommandParam(
                    key = "controller",
                    label = "控制器",
                    required = false
                ),
            )
        ) { v ->
            if (!(v.v("entity").isNotEmpty() && v.v("animation").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("playanimation")
            sb.append(" ").append(v.v("entity") + " " + v.v("animation"))
            if (v.v("nextState").isNotEmpty()) sb.append(" ").append(v.v("nextState"))
            if (v.v("blendOutTime").isNotEmpty()) sb.append(" ").append(v.v("blendOutTime"))
            if (v.v("stopExpression").isNotEmpty()) sb.append(" ").append(v.v("stopExpression"))
            if (v.v("controller").isNotEmpty()) sb.append(" ").append(v.v("controller"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "recipes",
            description = "配方",
            category = "物品",
            aliases = listOf("配方"),
            params = listOf(
                CommandParam(
                    key = "mode",
                    label = "操作",
                    type = ParamType.CHOICE,
                    defaultValue = "give",
                    choices = listOf("give", "take")
                ),
                CommandParam(
                    key = "player",
                    label = "玩家",
                    type = ParamType.SELECTOR,
                    defaultValue = "@s"
                ),
                CommandParam(
                    key = "recipe",
                    label = "配方",
                    required = false,
                    defaultValue = "\"*\"",
                    hint = "填 \"*\" 表示全部配方；也可填具体配方名"
                ),
            ),
            variants = listOf(
                CommandVariant("recipes {mode} {player} {recipe}", require = mapOf("0" to "recipe")),
                CommandVariant("recipes {mode} {player} \"*\"")
            )
        ) { v ->
            if (v.v("recipe").isNotEmpty()) {
                if (!(v.v("mode").isNotEmpty() && v.v("player").isNotEmpty() && v.v("recipe").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("recipes")
                sb.append(" ").append(v.v("mode") + " " + v.v("player") + " " + v.v("recipe"))
                return@CommandSpec sb.toString()
            }
            if (!(v.v("mode").isNotEmpty() && v.v("player").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("recipes")
            sb.append(" ").append(v.v("mode") + " " + v.v("player") + " \"*\"")
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "reloadconfig",
            description = "重载配置",
            category = "玩家与游戏规则",
            aliases = listOf("重载配置"),
            params = emptyList()
        ) { v ->
            val sb = StringBuilder("reloadconfig")
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "save",
            description = "存档备份",
            category = "世界与方块",
            aliases = listOf("存档备份"),
            params = listOf(
                CommandParam(
                    key = "mode",
                    label = "操作",
                    type = ParamType.CHOICE,
                    required = false,
                    hint = "留空 = 开始保存；hold = 挂起等待复制；query = 查询；resume = 恢复"
                ),
            ),
            variants = listOf(
                CommandVariant("save {mode}", require = mapOf("0" to "mode")),
                CommandVariant("save")
            )
        ) { v ->
            if (v.v("mode").isNotEmpty()) {
                if (!(v.v("mode").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("save")
                sb.append(" ").append(v.v("mode"))
                return@CommandSpec sb.toString()
            }
            val sb = StringBuilder("save")
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "scriptevent",
            description = "脚本事件",
            category = "玩家与游戏规则",
            aliases = listOf("脚本事件"),
            params = listOf(
                CommandParam(
                    key = "messageId",
                    label = "事件 ID",
                    defaultValue = "minecraft:example",
                    hint = "如 mypack:hello"
                ),
                CommandParam(
                    key = "message",
                    label = "消息内容",
                    type = ParamType.LONG_TEXT,
                    required = false
                ),
            )
        ) { v ->
            if (!(v.v("messageId").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("scriptevent")
            sb.append(" ").append(v.v("messageId"))
            if (v.v("message").isNotEmpty()) sb.append(" ").append(v.v("message"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "setmaxplayers",
            description = "最大玩家数",
            category = "玩家与游戏规则",
            aliases = listOf("最大玩家数"),
            params = listOf(
                CommandParam(
                    key = "maxPlayers",
                    label = "最大人数",
                    type = ParamType.NUMBER,
                    defaultValue = "10"
                ),
            )
        ) { v ->
            if (!(v.v("maxPlayers").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("setmaxplayers")
            sb.append(" ").append(v.v("maxPlayers"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "spawnpoint",
            description = "个人出生点",
            category = "世界与方块",
            aliases = listOf("个人出生点", "设置重生点"),
            params = listOf(
                CommandParam(
                    key = "player",
                    label = "玩家",
                    type = ParamType.SELECTOR,
                    required = false,
                    defaultValue = "@s"
                ),
                CommandParam(
                    key = "x",
                    label = "X",
                    required = false,
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "y",
                    label = "Y",
                    required = false,
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "z",
                    label = "Z",
                    required = false,
                    defaultValue = "~"
                ),
            ),
            variants = listOf(
                CommandVariant("spawnpoint {player} {x} {y} {z}", require = mapOf("0" to "player", "1" to "x", "2" to "y", "3" to "z")),
                CommandVariant("spawnpoint {player}", require = mapOf("0" to "player")),
                CommandVariant("spawnpoint {x} {y} {z}", require = mapOf("0" to "x", "1" to "y", "2" to "z")),
                CommandVariant("spawnpoint")
            )
        ) { v ->
            if (v.v("player").isNotEmpty() && v.v("x").isNotEmpty() && v.v("y").isNotEmpty() && v.v("z").isNotEmpty()) {
                if (!(v.v("player").isNotEmpty() && v.v("x").isNotEmpty() && v.v("y").isNotEmpty() && v.v("z").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("spawnpoint")
                sb.append(" ").append(v.v("player") + " " + v.v("x") + " " + v.v("y") + " " + v.v("z"))
                return@CommandSpec sb.toString()
            }
            if (v.v("player").isNotEmpty()) {
                if (!(v.v("player").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("spawnpoint")
                sb.append(" ").append(v.v("player"))
                return@CommandSpec sb.toString()
            }
            if (v.v("x").isNotEmpty() && v.v("y").isNotEmpty() && v.v("z").isNotEmpty()) {
                if (!(v.v("x").isNotEmpty() && v.v("y").isNotEmpty() && v.v("z").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("spawnpoint")
                sb.append(" ").append(v.v("x") + " " + v.v("y") + " " + v.v("z"))
                return@CommandSpec sb.toString()
            }
            val sb = StringBuilder("spawnpoint")
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "stop",
            description = "停止服务器",
            category = "玩家与游戏规则",
            aliases = listOf("停止服务器"),
            params = emptyList()
        ) { v ->
            val sb = StringBuilder("stop")
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "testforblock",
            description = "检测方块",
            category = "世界与方块",
            aliases = listOf("检测方块"),
            params = listOf(
                CommandParam(
                    key = "x",
                    label = "X",
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "y",
                    label = "Y",
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "z",
                    label = "Z",
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "block",
                    label = "方块 ID",
                    suggestions = Suggest.blocks.map { it.id },
                    suggestionLabels = Suggest.blocks.map { it.name }
                ),
                CommandParam(
                    key = "states",
                    label = "方块状态",
                    required = false,
                    suggestions = listOf("[\"facing_direction\"=1]", "[\"facing_direction\"=0]", "[\"powered_bit\"=true]", "[\"open_bit\"=true]")
                ),
            )
        ) { v ->
            if (!(v.v("x").isNotEmpty() && v.v("y").isNotEmpty() && v.v("z").isNotEmpty() && v.v("block").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("testforblock")
            sb.append(" ").append(v.v("x") + " " + v.v("y") + " " + v.v("z") + " " + v.v("block"))
            if (v.v("states").isNotEmpty()) sb.append(" ").append(v.v("states"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "testforblocks",
            description = "检测区域",
            category = "世界与方块",
            aliases = listOf("检测区域方块"),
            params = listOf(
                CommandParam(
                    key = "x1",
                    label = "起点 X",
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "y1",
                    label = "起点 Y",
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "z1",
                    label = "起点 Z",
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "x2",
                    label = "终点 X",
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "y2",
                    label = "终点 Y",
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "z2",
                    label = "终点 Z",
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "dx",
                    label = "目标 X",
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "dy",
                    label = "目标 Y",
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "dz",
                    label = "目标 Z",
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "maskMode",
                    label = "比较方式",
                    type = ParamType.CHOICE,
                    required = false,
                    defaultValue = "all",
                    choices = listOf("all", "masked")
                ),
            )
        ) { v ->
            if (!(v.v("x1").isNotEmpty() && v.v("y1").isNotEmpty() && v.v("z1").isNotEmpty() && v.v("x2").isNotEmpty() && v.v("y2").isNotEmpty() && v.v("z2").isNotEmpty() && v.v("dx").isNotEmpty() && v.v("dy").isNotEmpty() && v.v("dz").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("testforblocks")
            sb.append(" ").append(v.v("x1") + " " + v.v("y1") + " " + v.v("z1") + " " + v.v("x2") + " " + v.v("y2") + " " + v.v("z2") + " " + v.v("dx") + " " + v.v("dy") + " " + v.v("dz"))
            if (v.v("maskMode").isNotEmpty()) sb.append(" ").append(v.v("maskMode"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "toggledownfall",
            description = "切换天气",
            category = "世界与方块",
            aliases = listOf("切换天气"),
            params = emptyList()
        ) { v ->
            val sb = StringBuilder("toggledownfall")
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "worldbuilder",
            description = "世界建造者",
            category = "世界与方块",
            aliases = listOf("世界建造者", "编辑受限方块"),
            params = emptyList()
        ) { v ->
            val sb = StringBuilder("worldbuilder")
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "volumearea",
            description = "功能域",
            category = "世界与方块",
            aliases = listOf("功能域（实验性）：添加", "列出", "移除长方体功能域"),
            params = listOf(
                CommandParam(
                    key = "action",
                    label = "操作",
                    type = ParamType.CHOICE,
                    defaultValue = "add",
                    choices = listOf("add", "list", "remove", "remove_all"),
                    suggestions = listOf("add", "list", "remove", "remove_all"),
                    suggestionLabels = listOf("添加长方体功能域", "列出功能域", "移除功能域", "移除全部功能域")
                ),
                CommandParam(
                    key = "id",
                    label = "功能域 ID",
                    required = false,
                    defaultValue = "vol1",
                    hint = "添加时必填，自定义标识"
                ),
                CommandParam(
                    key = "x",
                    label = "起点 X",
                    required = false,
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "y",
                    label = "起点 Y",
                    required = false,
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "z",
                    label = "起点 Z",
                    required = false,
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "x2",
                    label = "终点 X",
                    required = false,
                    defaultValue = "~1"
                ),
                CommandParam(
                    key = "y2",
                    label = "终点 Y",
                    required = false,
                    defaultValue = "~1"
                ),
                CommandParam(
                    key = "z2",
                    label = "终点 Z",
                    required = false,
                    defaultValue = "~1"
                ),
                CommandParam(
                    key = "name",
                    label = "区域名",
                    required = false,
                    hint = "添加时是可选备注名；按名移除时填要移除的区域名"
                ),
                CommandParam(
                    key = "by",
                    label = "移除方式",
                    type = ParamType.CHOICE,
                    required = false,
                    defaultValue = "id",
                    choices = listOf("id", "pos"),
                    suggestions = listOf("id", "pos"),
                    suggestionLabels = listOf("按区域名", "按坐标位置")
                ),
                CommandParam(
                    key = "allDim",
                    label = "范围",
                    type = ParamType.CHOICE,
                    required = false,
                    defaultValue = "",
                    choices = listOf("", "all-dimensions"),
                    suggestions = listOf("", "all-dimensions"),
                    suggestionLabels = listOf("当前维度", "全部维度")
                ),
            ),
            variants = listOf(
                CommandVariant("volumearea add {id} {x} {y} {z} {x2} {y2} {z2} {{name}}", require = mapOf("action" to "add")),
                CommandVariant("volumearea list {{allDim}}", require = mapOf("action" to "list")),
                CommandVariant("volumearea remove {x} {y} {z}", require = mapOf("action" to "remove", "by" to "pos")),
                CommandVariant("volumearea remove {name}", require = mapOf("action" to "remove", "by" to "id")),
                CommandVariant("volumearea remove_all")
            )
        ) { v ->
            if (v.vOr("action", "") == "add") {
                if (!(v.v("id").isNotEmpty() && v.v("x").isNotEmpty() && v.v("y").isNotEmpty() && v.v("z").isNotEmpty() && v.v("x2").isNotEmpty() && v.v("y2").isNotEmpty() && v.v("z2").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("volumearea")
                sb.append(" ").append("add " + v.v("id") + " " + v.v("x") + " " + v.v("y") + " " + v.v("z") + " " + v.v("x2") + " " + v.v("y2") + " " + v.v("z2"))
                if (v.v("name").isNotEmpty()) sb.append(" ").append(v.v("name"))
                return@CommandSpec sb.toString()
            }
            if (v.vOr("action", "") == "list") {
                val sb = StringBuilder("volumearea")
                sb.append(" ").append("list")
                if (v.v("allDim").isNotEmpty()) sb.append(" ").append(v.v("allDim"))
                return@CommandSpec sb.toString()
            }
            if (v.vOr("action", "") == "remove" && v.vOr("by", "") == "pos") {
                if (!(v.v("x").isNotEmpty() && v.v("y").isNotEmpty() && v.v("z").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("volumearea")
                sb.append(" ").append("remove " + v.v("x") + " " + v.v("y") + " " + v.v("z"))
                return@CommandSpec sb.toString()
            }
            if (v.vOr("action", "") == "remove" && v.vOr("by", "") == "id") {
                if (!(v.v("name").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("volumearea")
                sb.append(" ").append("remove " + v.v("name"))
                return@CommandSpec sb.toString()
            }
            val sb = StringBuilder("volumearea")
            sb.append(" ").append("remove_all")
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "gettopsolidblock",
            description = "顶部实心方块",
            category = "世界与方块",
            aliases = listOf("查询顶部方块", "顶部方块"),
            params = listOf(
                CommandParam(
                    key = "x",
                    label = "X",
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "y",
                    label = "Y",
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "z",
                    label = "Z",
                    defaultValue = "~"
                ),
            )
        ) { v ->
            if (!(v.v("x").isNotEmpty() && v.v("y").isNotEmpty() && v.v("z").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("gettopsolidblock")
            sb.append(" ").append(v.v("x") + " " + v.v("y") + " " + v.v("z"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "globalpause",
            description = "全局暂停",
            category = "世界与方块",
            aliases = listOf("全局暂停"),
            params = listOf(
                CommandParam(
                    key = "mode",
                    label = "暂停",
                    type = ParamType.CHOICE,
                    defaultValue = "true",
                    choices = listOf("true", "false"),
                    hint = "true = 暂停，false = 继续"
                ),
            )
        ) { v ->
            if (!(v.v("mode").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("globalpause")
            sb.append(" ").append(v.v("mode"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "getspawnpoint",
            description = "获取出生点",
            category = "玩家与游戏规则",
            aliases = listOf("查询出生点"),
            params = listOf(
                CommandParam(
                    key = "target",
                    label = "玩家",
                    type = ParamType.SELECTOR,
                    defaultValue = "@s"
                ),
            )
        ) { v ->
            if (!(v.v("target").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("getspawnpoint")
            sb.append(" ").append(v.v("target"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "position",
            description = "坐标开关",
            category = "玩家与游戏规则",
            aliases = listOf("坐标显示", "开关坐标"),
            params = emptyList()
        ) { v ->
            val sb = StringBuilder("position")
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "closechat",
            description = "关闭聊天",
            category = "文本显示",
            aliases = listOf("关闭聊天窗口", "关闭聊天"),
            params = emptyList()
        ) { v ->
            val sb = StringBuilder("closechat")
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "getlocalplayername",
            description = "本地玩家名",
            category = "文本显示",
            aliases = listOf("本地玩家名"),
            params = emptyList()
        ) { v ->
            val sb = StringBuilder("getlocalplayername")
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "getchunks",
            description = "已加载区块",
            category = "世界与方块",
            aliases = listOf("区块列表", "已加载区块"),
            params = emptyList()
        ) { v ->
            val sb = StringBuilder("getchunks")
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "itemswithtag",
            description = "带标签物品",
            category = "物品",
            aliases = listOf("带标签的物品"),
            params = listOf(
                CommandParam(
                    key = "tag",
                    label = "标记",
                    hint = "如 custom:sword"
                ),
            )
        ) { v ->
            if (!(v.v("tag").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("itemswithtag")
            sb.append(" ").append(v.v("tag"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "tagsfromitem",
            description = "物品标签",
            category = "物品",
            aliases = listOf("物品上的标签"),
            params = listOf(
                CommandParam(
                    key = "item",
                    label = "物品 ID",
                    suggestions = Suggest.giveableItems.map { it.id },
                    suggestionLabels = Suggest.giveableItems.map { it.name }
                ),
            )
        ) { v ->
            if (!(v.v("item").isNotEmpty())) return@CommandSpec null
            val sb = StringBuilder("tagsfromitem")
            sb.append(" ").append(v.v("item"))
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "bossbar",
            description = "Boss 血条",
            category = "文本显示",
            aliases = listOf("Boss 血条", "血条"),
            params = listOf(
                CommandParam(
                    key = "action",
                    label = "操作",
                    type = ParamType.CHOICE,
                    defaultValue = "add",
                    choices = listOf("add", "set", "remove", "list"),
                    suggestions = listOf("add", "set", "remove", "list"),
                    suggestionLabels = listOf("创建", "修改", "删除", "列表")
                ),
                CommandParam(
                    key = "id",
                    label = "血条 ID",
                    required = false,
                    defaultValue = "mybar",
                    hint = "自定义标识，后面 set / remove 要用同一个"
                ),
                CommandParam(
                    key = "name",
                    label = "显示名",
                    type = ParamType.LONG_TEXT,
                    required = false,
                    defaultValue = "{\"text\":\"Boss\"}",
                    hint = "JSON 文本，如 {\"text\":\"末影龙\"}；带空格时自己加双引号"
                ),
                CommandParam(
                    key = "property",
                    label = "属性",
                    type = ParamType.CHOICE,
                    required = false,
                    defaultValue = "color",
                    choices = listOf("name", "color", "style", "value", "max", "visible", "players"),
                    suggestions = listOf("name", "color", "style", "value", "max", "visible", "players"),
                    suggestionLabels = listOf("显示名", "颜色", "样式", "当前值", "上限", "可见", "可见玩家")
                ),
                CommandParam(
                    key = "value",
                    label = "值",
                    required = false,
                    hint = "color: red/blue/green/yellow/purple/white/pink；style: solid/segmented_6/segmented_10/segmented_12/segmented_20；value / max: 数字；visible: true/false；players: 选择器"
                ),
            ),
            variants = listOf(
                CommandVariant("bossbar list", require = mapOf("action" to "list")),
                CommandVariant("bossbar remove {id}", require = mapOf("action" to "remove")),
                CommandVariant("bossbar set {id} {property} {value}", require = mapOf("action" to "set")),
                CommandVariant("bossbar add {id} {name}", require = mapOf("action" to "add")),
                CommandVariant("bossbar list")
            )
        ) { v ->
            if (v.vOr("action", "") == "list") {
                val sb = StringBuilder("bossbar")
                sb.append(" ").append("list")
                return@CommandSpec sb.toString()
            }
            if (v.vOr("action", "") == "remove") {
                if (!(v.v("id").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("bossbar")
                sb.append(" ").append("remove " + v.v("id"))
                return@CommandSpec sb.toString()
            }
            if (v.vOr("action", "") == "set") {
                if (!(v.v("id").isNotEmpty() && v.v("property").isNotEmpty() && v.v("value").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("bossbar")
                sb.append(" ").append("set " + v.v("id") + " " + v.v("property") + " " + v.v("value"))
                return@CommandSpec sb.toString()
            }
            if (v.vOr("action", "") == "add") {
                if (!(v.v("id").isNotEmpty() && v.v("name").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("bossbar")
                sb.append(" ").append("add " + v.v("id") + " " + v.v("name"))
                return@CommandSpec sb.toString()
            }
            val sb = StringBuilder("bossbar")
            sb.append(" ").append("list")
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "trigger",
            description = "触发器",
            category = "计分板",
            aliases = listOf("触发器", "玩家自触发"),
            params = listOf(
                CommandParam(
                    key = "objective",
                    label = "目标名",
                    defaultValue = "我的触发器",
                    hint = "必须是 trigger 类型的目标"
                ),
                CommandParam(
                    key = "mode",
                    label = "操作",
                    type = ParamType.CHOICE,
                    required = false,
                    choices = listOf("add", "set"),
                    hint = "留空 = 直接激活（清零）"
                ),
                CommandParam(
                    key = "value",
                    label = "数值",
                    type = ParamType.NUMBER,
                    required = false,
                    hint = "配合 add / set 使用"
                ),
            ),
            variants = listOf(
                CommandVariant("trigger {objective} {mode} {value}", require = mapOf("0" to "mode", "1" to "value")),
                CommandVariant("trigger {objective} {mode}", require = mapOf("0" to "mode")),
                CommandVariant("trigger {objective}", require = mapOf("0" to "objective")),
                CommandVariant("trigger 我的触发器")
            )
        ) { v ->
            if (v.v("mode").isNotEmpty() && v.v("value").isNotEmpty()) {
                if (!(v.v("objective").isNotEmpty() && v.v("mode").isNotEmpty() && v.v("value").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("trigger")
                sb.append(" ").append(v.v("objective") + " " + v.v("mode") + " " + v.v("value"))
                return@CommandSpec sb.toString()
            }
            if (v.v("mode").isNotEmpty()) {
                if (!(v.v("objective").isNotEmpty() && v.v("mode").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("trigger")
                sb.append(" ").append(v.v("objective") + " " + v.v("mode"))
                return@CommandSpec sb.toString()
            }
            if (v.v("objective").isNotEmpty()) {
                if (!(v.v("objective").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("trigger")
                sb.append(" ").append(v.v("objective"))
                return@CommandSpec sb.toString()
            }
            val sb = StringBuilder("trigger")
            sb.append(" ").append("我的触发器")
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "achievement",
            description = "成就",
            category = "玩家与游戏规则",
            aliases = listOf("成就", "成就授予"),
            params = listOf(
                CommandParam(
                    key = "action",
                    label = "操作",
                    type = ParamType.CHOICE,
                    defaultValue = "give",
                    choices = listOf("give", "take"),
                    suggestions = listOf("give", "take"),
                    suggestionLabels = listOf("授予", "删除")
                ),
                CommandParam(
                    key = "player",
                    label = "玩家",
                    type = ParamType.SELECTOR,
                    defaultValue = "@s"
                ),
                CommandParam(
                    key = "name",
                    label = "成就",
                    defaultValue = "*"
                ),
            ),
            variants = listOf(
                CommandVariant("achievement {action} {player} {name}", require = mapOf("0" to "action", "1" to "player", "2" to "name")),
                CommandVariant("achievement give @s *")
            )
        ) { v ->
            if (v.v("action").isNotEmpty() && v.v("player").isNotEmpty() && v.v("name").isNotEmpty()) {
                if (!(v.v("action").isNotEmpty() && v.v("player").isNotEmpty() && v.v("name").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("achievement")
                sb.append(" ").append(v.v("action") + " " + v.v("player") + " " + v.v("name"))
                return@CommandSpec sb.toString()
            }
            val sb = StringBuilder("achievement")
            sb.append(" ").append("give @s *")
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "world_age",
            description = "世界年龄",
            category = "世界与方块",
            aliases = listOf("世界年龄"),
            params = listOf(
                CommandParam(
                    key = "action",
                    label = "操作",
                    type = ParamType.CHOICE,
                    defaultValue = "query",
                    choices = listOf("set", "add", "query"),
                    suggestions = listOf("set", "add", "query"),
                    suggestionLabels = listOf("设置", "增加", "查询")
                ),
                CommandParam(
                    key = "value",
                    label = "数值",
                    type = ParamType.NUMBER,
                    required = false,
                    defaultValue = "0"
                ),
            ),
            variants = listOf(
                CommandVariant("world_age query", require = mapOf("action" to "query")),
                CommandVariant("world_age {action} {value}", require = mapOf("0" to "value")),
                CommandVariant("world_age query")
            )
        ) { v ->
            if (v.vOr("action", "") == "query") {
                val sb = StringBuilder("world_age")
                sb.append(" ").append("query")
                return@CommandSpec sb.toString()
            }
            if (v.v("value").isNotEmpty()) {
                if (!(v.v("action").isNotEmpty() && v.v("value").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("world_age")
                sb.append(" ").append(v.v("action") + " " + v.v("value"))
                return@CommandSpec sb.toString()
            }
            val sb = StringBuilder("world_age")
            sb.append(" ").append("query")
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "spawnParticleEmitter",
            description = "粒子发射器",
            category = "特效与音效",
            aliases = listOf("粒子发射器", "粒子源"),
            params = listOf(
                CommandParam(
                    key = "player",
                    label = "玩家",
                    type = ParamType.SELECTOR,
                    defaultValue = "@a"
                ),
                CommandParam(
                    key = "effect",
                    label = "效果",
                    suggestions = Suggest.particles.map { it.id },
                    suggestionLabels = Suggest.particles.map { it.name }
                ),
                CommandParam(
                    key = "x",
                    label = "X",
                    required = false,
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "y",
                    label = "Y",
                    required = false,
                    defaultValue = "~"
                ),
                CommandParam(
                    key = "z",
                    label = "Z",
                    required = false,
                    defaultValue = "~"
                ),
            ),
            variants = listOf(
                CommandVariant("spawnParticleEmitter {player} {effect} {x} {y} {z}", require = mapOf("0" to "player", "1" to "effect")),
                CommandVariant("spawnParticleEmitter @a minecraft:water_drip_particle")
            )
        ) { v ->
            if (v.v("player").isNotEmpty() && v.v("effect").isNotEmpty()) {
                if (!(v.v("player").isNotEmpty() && v.v("effect").isNotEmpty() && v.v("x").isNotEmpty() && v.v("y").isNotEmpty() && v.v("z").isNotEmpty())) return@CommandSpec null
                val sb = StringBuilder("spawnParticleEmitter")
                sb.append(" ").append(v.v("player") + " " + v.v("effect") + " " + v.v("x") + " " + v.v("y") + " " + v.v("z"))
                return@CommandSpec sb.toString()
            }
            val sb = StringBuilder("spawnParticleEmitter")
            sb.append(" ").append("@a minecraft:water_drip_particle")
            return@CommandSpec sb.toString()
        },

        CommandSpec(
            keyword = "clearrealmevents",
            description = "Realm 事件",
            category = "世界与方块",
            aliases = listOf("Realm 事件", "清除 Realm 事件"),
            params = emptyList()
        ) { v ->
            val sb = StringBuilder("clearrealmevents")
            return@CommandSpec sb.toString()
        },
    )

    /** 按关键字找一条命令规格。 */
    fun find(keyword: String): CommandSpec? = all.firstOrNull { it.keyword == keyword }

    /**
     * 把用户输入的文本匹配到一条命令规格（**宽松版，供展示用**）。
     *
     * 难点在于命令关键字**有长有短**：
     *
     *  * `scoreboard objectives add` 与 `scoreboard objectives setdisplay` 共享前两个词，
     *    只按"前缀相同"匹配会两个都命中，结果取决于谁在列表里靠前 —— 典型"有时对有时错"；
     *  * `scoreboard players` 这种"多词命令打了一半"的输入也必须匹配上，
     *    否则玩家刚打完第一个词就什么提示都没有（实测踩过）；
     *  * `give` 这种单词关键字后面直接跟参数。
     *
     * 规则是"**按词边界双向匹配，取最长**"。
     * ⚠️ 本函数只回答"像哪条命令"，**不区分"命令名打完没有"**；
     * 需要那个判断请用 [CommandCompletion]（它按 token 逐个比对，更严格）。
     */
    fun match(input: String): CommandSpec? = match(input, input)

    /**
     * 同上，但把"用来匹配命令名的文本"与"原始输入"分开。
     *
     * 补全时要传**只有命令名那一段**的文本：玩家打到 `@e[type=zombie` 时，
     * 原始输入里那个 token 是 `@e[type=zombie` 而不是 `@e`，
     * 直接拿去匹配英文关键字会一条都命中不了。
     */
    fun match(input: String, nameText: String): CommandSpec? {
        val text = nameText.trim().removePrefix("/").trim()
        if (text.isEmpty()) return null

        // 第一优先：输入**已经包含**一条完整命令名。
        // 要求"关键字后面是空格"，不能只是字符串前缀 —— 否则
        // `scoreboard objectives` 会被 `scoreboard objectives add` 抢走，
        // 把"还没打完的命令名"误判成"已经打完的命令 + 参数"。
        all.filter { spec ->
            text == spec.keyword || text.startsWith(spec.keyword + " ")
        }.maxByOrNull { it.keyword.length }?.let { return it }

        // 第一·五优先：**中文命令名**。
        // 玩家会打 `/粒子` 而不是 `/particle`，这条必须有（用户实测报过打中文没反应）。
        // 只按"别名本身"或"别名 + 空格"匹配，不做前缀 ——
        // 中文没有词边界，前缀匹配会让 `/队伍` 与 `/队伍 创建` 互相抢。
        // 同分别名（`tp` 与 `teleport` 都是"传送"）时取**更短的关键字**：
        // 玩家基本都用短名。按长度升序配 maxWith，取到的就是最短的那个。
        all.filter { spec -> spec.aliases.any { text == it || text.startsWith(it + " ") } }
            .maxWithOrNull(compareBy({ spec -> spec.aliases.maxOf { it.length } }, { spec -> spec.keyword.length }))
            ?.let { return it }

        // 第二优先：单个词的前缀，用于"还没打完就出提示"（`giv` → `give`）。
        if (!text.contains(' ')) {
            return all
                .filter { !it.keyword.contains(' ') && it.keyword.startsWith(text) }
                .maxByOrNull { it.keyword.length }
        }
        return null
    }

    /**
     * 按中文别名找命令（宽松版，用于"命令名还没打完"时的候选）。
     *
     * 中文没有词边界，所以这里用**包含**匹配：`/粒子` 能命中 `particle`，
     * `/计分板` 能命中所有计分板子命令。返回按别名长度升序 ——
     * 越短的别名越可能是玩家的意图（`/队伍` 应该先给"队伍 创建"这类短名）。
     */
    fun matchByAlias(query: String): List<CommandSpec> {
        val q = query.trim().removePrefix("/").trim()
        if (q.isEmpty()) return emptyList()
        return all.filter { spec -> spec.aliases.any { it.contains(q) } }
            .sortedBy { spec -> spec.aliases.minOf { it.length } }
    }

    /** 按分组取命令。 */
    fun byCategory(category: String): List<CommandSpec> = all.filter { it.category == category }

    /** 模糊搜索：关键字、中文别名或说明里包含关键词就命中。 */
    fun search(query: String): List<CommandSpec> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return all
        return all.filter {
            it.keyword.lowercase().contains(q) ||
                it.description.lowercase().contains(q) ||
                it.aliases.any { alias -> alias.lowercase().contains(q) }
        }
    }

    /** 所有需要 JSON 参数的命令，界面上用来做筛选标签。 */
    fun jsonCommands(): List<CommandSpec> = all.filter { it.usesJson }
}
