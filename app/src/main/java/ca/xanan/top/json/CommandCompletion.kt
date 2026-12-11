package ca.xanan.top.json

/**
 * 自动补全引擎。
 *
 * ── 它解决什么 ──────────────────────────────────────────────────────────────
 * 玩家在面板输入框里打字时，按**当前光标位置**推断"下一步该填什么"，给出候选：
 *
 * ```
 * 输入 "/"              → 列出全部命令
 * 输入 "/g"             → 列出 give / gamemode / gamerule
 * 输入 "/give "         → 该填目标选择器了 → 列出 @s @a @p @r @e …
 * 输入 "/give @s "      → 该填物品 ID 了   → 列出 diamond_sword、stone …
 * 输入 "/titleraw @a title set " → 该填 JSON 组件 → 列出可直接用的 JSON 骨架
 * ```
 *
 * ── 设计取舍 ────────────────────────────────────────────────────────────────
 *  * **纯函数、无 Android 依赖**：全部逻辑放在这里，配 [CommandCompletionTest] 单测。
 *    补全这种东西"看着对、边界全错"，靠手点是测不完的（试过）。
 *  * **不追求完整命令解析器**：只做到"识别命令 + 数到第几个参数"。
 *    基岩版命令语法（尤其是 JSON 参数与 `execute` 子命令）真要做完整解析器，
 *    工作量远超收益，而且解析错了反而让补全更迷惑。
 *  * 分词**尊重 JSON**：`{...}` 与引号内部的空格不算分隔符 ——
 *    否则 JSON 组件会被切成十几个 token，参数序号全乱。
 */
object CommandCompletion {

    /** 补全阶段。 */
    enum class Stage {
        /** 还在打命令名（或还没开始打）。 */
        COMMAND_NAME,

        /** 命令名已确定，正在填第 N 个参数。 */
        ARGUMENT,

        /** 命令名不认识，也没有能继续补全的候选。 */
        UNKNOWN
    }

    /** 一条补全候选。 */
    data class Item(
        /** 点击后真正插入的文本。 */
        val value: String,
        /** 界面上显示的短标签（默认与 value 相同）。 */
        val label: String = value,
        /** 一句话说明，帮玩家理解这个值是干什么的（可为空）。 */
        val detail: String = "",
        /**
         * 插入后光标要落在 [value] 里的第几个字符处；-1（默认）表示落在末尾。
         *
         * JSON 补全靠它实现"光标停在 `[]` 内""落在值的引号里"这类行为。
         */
        val caretOffset: Int = -1,
        /**
         * 插入后**不要**自动补空格。
         *
         * 默认行为是补一个空格（命令行参数之间需要），但 JSON 骨架里
         * 补空格会把 JSON 拼坏（`{"text":"a"} {"text":"b"}` 不是合法 JSON）。
         * 用户明确报过"选一个子键后自动打了个空格，这不对"。
         */
        val noSpace: Boolean = false,
        /**
         * **追加**在光标处，而不是替换光标所在的这一段。
         *
         * 只给"结构符号"用：选择器里的 `,` 和 `]`。
         *
         * 那些候选是在"值已经写完"（`@s[type=agent`）时给的，此时引擎算出的
         * 替换区间正好盖住 `agent` —— 照常替换的话，玩家点个逗号会把刚打的
         * `agent` 整段吃掉（实测踩过）。结构符号永远只是"在后面接一个"，
         * 所以这里强制把区间收成光标处的零宽插入，同时不加前置空格。
         */
        val appendAtCaret: Boolean = false,
    )

    /**
     * 一次补全请求的结果。
     *
     * @param stage            当前阶段
     * @param items            候选列表（可能为空）
     * @param replaceStart     点击候补时，要替换掉的原文本起始下标（绝对下标）
     * @param replaceEnd       要替换掉的原文本结束下标（不含）
     * @param matchedCommand   已识别的命令（未识别为 null）
     * @param currentParamIndex 正在填第几个参数（从 0 开始；命令名阶段为 -1）
     * @param prompt           给玩家看的一句提示，例如"选择目标"
     * @param placeholder      没有候选、需要玩家**自己输入**时的引导文案，
     *                         例如整数参数给"请输入整数"。
     *                         这类参数不适合给候选：数量填多少完全看玩家要做什么，
     *                         列一排 1/2/5/10 反而像"只有这几个能选"。
     */
    data class Result(
        val stage: Stage,
        val items: List<Item> = emptyList(),
        val replaceStart: Int = 0,
        val replaceEnd: Int = 0,
        val matchedCommand: CommandSpec? = null,
        val currentParamIndex: Int = -1,
        val prompt: String = "",
        val placeholder: String = "",
        /**
         * 列表被截断时的说明，例如"还有 1471 条，继续输入可缩小范围"。
         *
         * 为什么要截断：音效有 1671 条，一条一个 View，**全渲染会把面板卡死**。
         * 截断后必须明确告诉玩家"不是只有这些"，否则他会以为词表就这么点。
         */
        val truncatedNote: String = "",
        /**
         * 插入候选时要补在**值前面**的文本（目前只有空格）。
         *
         * 为什么需要这个字段：站长报过「手打 `/give` 后直接点 `@s` 不会自动加空格」。
         * `/give` 后面没打空格时只有一个 token，替换区间正好盖住命令名，
         * 插进去就成了 `@s` 紧贴 `give` → `/give@s`，游戏里是无效命令。
         *
         * 补在**后面**的那个空格由 [apply] 的 `suffix` 负责；
         * 这个补在**前面**，两者互不干扰。
         */
        val prefix: String = ""
    ) {
        val isEmpty: Boolean get() = items.isEmpty()
    }

    /** 一个词在原始输入里的位置。 */
    private data class Token(val text: String, val start: Int, val end: Int)

    /**
     * 主入口。
     *
     * @param input  输入框里的完整文本
     * @param cursor 光标位置（多数调用方传 input.length）
     */
    fun complete(input: String, cursor: Int = input.length): Result = completeInternal(input, cursor, 0)

    /**
     * `execute … run` 后面还能再套几层 —— `execute run execute run …` 连写会把栈打穿，
     * 所以递归到第 [MAX_RUN_DEPTH] 层就不再往下切，退回普通补全（不会崩、也不报错）。
     */
    private val MAX_RUN_DEPTH = 8

    private fun completeInternal(input: String, cursor: Int, depth: Int): Result {
        if (input.isBlank()) return Result(Stage.COMMAND_NAME)

        // 名字用 caret 而不是 cursor：避免与参数同名造成"自己初始化自己"的歧义。
        val rawCaret = cursor.coerceIn(0, input.length)

        // ★ 光标之后到行尾只剩空格时，视同"光标已在末尾"。
        //
        // 站长报的「点了 `]` 还得再点一下才有物品 ID」就是这个：
        // `]` 补全会在后面补一个空格，但光标留在 `]` 与那个空格**之间**，
        // 于是 `head` 里没有尾随空格 → `trailingSpace = false` →
        // 解析器认为"还在写选择器参数"，只肯给一个「结束选择器 ␣」让玩家再点一次。
        //
        // 玩家既然在 `]` 后面、后面又没有实质内容，意图就是"选择器写完了"，
        // 直接按末尾处理即可。（也顺带覆盖"手打 `] ` 之后按 ← 退一格"的情形。）
        val caret = if (input.substring(rawCaret).isBlank()) input.length else rawCaret
        // 只对光标之前的内容做补全 —— 玩家把光标移到中间改参数时，
        // 应该补的是"光标左侧那条命令"的下一个参数，而不是整行的最后一个参数。
        val head = input.substring(0, caret)
        val tokens = tokenize(head)
        if (tokens.isEmpty()) return Result(Stage.COMMAND_NAME)

        val last = tokens.last()
        val trailingSpace = last.text.isEmpty() && tokens.size > 1
        val atCommandName = tokens.size == 1 && !trailingSpace

        // ── ★ execute … run 之后是**另一条完整命令** ──────────────────────
        //
        // 基岩版 1.19.70 起 /execute 只认新语法（子命令 + run），而 run 后面跟的是
        // 一条普通命令：`execute as @s run give @a diamond 1`。
        // 旧引擎把 run 后面整段当成 execute 的一个自由文本参数（command），
        // 于是「点完 run 之后面板就空了」—— 站长报的第二条问题就是它。
        //
        // 这里把 run 之后切出去，按一条**新命令**递归补全；替换区间整体平移，
        // 保证点击候选仍落在正确位置。
        val runEnd = splitAfterExecuteRun(head, tokens)
        if (runEnd != null) {
            if (depth >= MAX_RUN_DEPTH) return Result(Stage.COMMAND_NAME)
            return completeAfterRun(head, caret, runEnd, depth + 1)
        }

        return if (atCommandName) {
            completeCommandName(input, tokens)
        } else {
            completeArgument(input, caret, tokens, trailingSpace)
        }
    }

    /**
     * 找出 `execute … run` 里那个 run 的**结束下标**；不是 execute、或 run 还没写完时返回 null。
     *
     * 只有「run 后面已经有内容（至少一个空格）」才切出去 ——
     * `… run` 正打在行尾时该给的是 run 这个候选本身（由 Step.Literal 负责），
     * 先把玩家送进 run 再说。
     */
    private fun splitAfterExecuteRun(head: String, tokens: List<Token>): Int? {
        if (tokens.size < 2) return null
        val first = tokens.first().text.removePrefix("/")
        if (!first.equals("execute", ignoreCase = true)) return null

        // ★ 不能"见到第一个 run 就当分隔符"：玩家真有一个叫 run 的目标时，
        //   `execute as run run say hi` 里**第一个** run 只是 `as` 的参数。
        //   这里按各子命令吃掉的参数个数往前走，被参数吃掉的 token 不再参与判断。
        var pending = 0
        for (i in 1 until tokens.size) {
            val raw = tokens[i].text
            if (pending > 0) {
                pending--
                continue
            }
            when (raw.lowercase()) {
                // run 必须是独立的一个词：`@e[name=run]` 会被分词成一个整体 token，不会误判。
                "run" -> return if (tokens[i].end >= head.length) null else tokens[i].end
                // 各吃一个参数：目标 / 维度 / 锚点 / 轴向
                "as", "at", "on", "in", "summon", "anchored", "align" -> pending = 1
                // positioned <x y z> 或 positioned as/over <…>
                "positioned" -> {
                    val a = tokens.getOrNull(i + 1)?.text?.lowercase()
                    pending = if (a == "as" || a == "over") 2 else 3
                }
                // facing <目标> 或 facing <x> <y>
                "facing" -> {
                    val a = tokens.getOrNull(i + 1)?.text ?: ""
                    pending = if (a.startsWith("@")) 1 else 3
                }
                // rotated <yaw> <pitch> 或 rotated <x> <yValue> <z> <yaw>
                "rotated" -> {
                    val a = tokens.getOrNull(i + 1)?.text ?: ""
                    val b = tokens.getOrNull(i + 2)?.text ?: ""
                    pending = if (isCoordinateLike(a) && isCoordinateLike(b)) 2 else 4
                }
                // if / unless 不设消耗：条件里的参数不会是裸 run，
                // 让循环照常把后面的 run 认出来即可（if block ~ ~ ~ stone run …）。
                else -> Unit
            }
        }
        return null
    }

    /** 粗判一个 token 像不像坐标（数字 / ~ / ^）。`rotated` 的两种写法靠它区分。 */
    private fun isCoordinateLike(token: String): Boolean {
        val c = token.firstOrNull() ?: return false
        return c.isDigit() || c == '~' || c == '^' || c == '-' || c == '+'
    }

    /**
     * 补全 `execute … run` 之后的命令。
     *
     * * run 后面还空着 → 直接给「全部命令关键字 + 中文名」，点一个就进它的参数；
     * * 已经打了一半   → 当成一条独立命令递归补全，再把替换区间平移回整行坐标。
     */
    private fun completeAfterRun(head: String, caret: Int, runEnd: Int, depth: Int): Result {
        val sub = head.substring(runEnd, caret)
        if (sub.isBlank()) {
            return Result(
                stage = Stage.COMMAND_NAME,
                items = CommandLibrary.all.map { spec ->
                    Item(
                        value = spec.keyword,
                        label = if (spec.description.isEmpty()) spec.keyword
                        else "${spec.keyword}　${spec.description}",
                        detail = "run 后面执行它",
                    )
                },
                replaceStart = caret,
                replaceEnd = caret,
                prompt = "run 后面要执行哪条命令？",
            )
        }
        val inner = completeInternal(sub, sub.length, depth)
        return inner.copy(
            replaceStart = inner.replaceStart + runEnd,
            replaceEnd = inner.replaceEnd + runEnd,
        )
    }

    /**
     * 把连续空格压成一个。
     *
     * 现在分词本身已经能处理连续空格（见 [tokenize]），这个函数保留是给
     * 将来需要"按规范化后的文本算下标"的场景用的；目前 complete() 已不再调用它。
     */
    private fun normalizeSpaces(text: String): String {
        val sb = StringBuilder(text.length)
        var lastWasSpace = false
        text.forEach { ch ->
            if (ch == ' ') {
                if (!lastWasSpace) sb.append(ch)
                lastWasSpace = true
            } else {
                sb.append(ch)
                lastWasSpace = false
            }
        }
        return sb.toString()
    }

    // =======================================================================
    // 命令名阶段
    // =======================================================================

    private fun completeCommandName(input: String, tokens: List<Token>): Result {
        // 已输入的整段命令名（可能跨多个词，如 `scoreboard players`）。
        // 用 join 而不是取第一个 token —— 多词命令的续写必须看整段。
        val typed = tokens.joinToString(" ") { it.text }.removePrefix("/").trim()
        // 替换范围：从第一个 token 的"命令名起点"（跳过 `/`）到最后一个 token 的结尾。
        // 点击候选时替换掉整段，这样 `scoreboard players` → `scoreboard players set`
        // 不会拼成 `scoreboard scoreboard players set`。
        val rawFirst = tokens.first().text
        val slashOffset = if (rawFirst.startsWith("/")) 1 else 0
        val replaceStart = tokens.first().start + slashOffset
        val replaceEnd = tokens.last().end

        // 已经打完一整条命令名（含多词命令），只是后面还没加空格。
        // 例：输入 "scoreboard players set" → 直接按这条命令进入参数阶段，
        // 而不是把 "set" 当成某个更长的命令名的中间态。
        val exact = if (typed.isNotEmpty()) {
            CommandLibrary.all
                .filter { it.keyword == typed || it.aliases.any { alias -> alias == typed } }
                .maxByOrNull { it.keyword.length }
        } else {
            null
        }
        if (exact != null) {
            // ── 命令族：普通版 / raw 版先让用户选一次 ───────────────────────────
            //
            // 站长报的：手打 `/title` 会**直接进入 title 的参数阶段**，没有机会选
            // titleraw。这两条名字只差三个字母、用途却不同（一个纯文本、一个支持
            // JSON 上色），直接进去等于替他做了决定 —— 他多半想要的是能上色的那个，
            // 却要填完参数才发现生成出来的标题没有颜色。
            //
            // 判定用 **keyword 精确相等**而不是别名：玩家打「标题」时意图已经明确，
            // 再问一遍是噪音。只在"打的就是基准关键字"时介入。
            //
            // 选完（无论选哪个）都会带一个尾随空格，所以下一次 complete 走的是
            // completeArgument 的 trailingSpace 分支，**不会再次弹这个选择**。
            val family = if (typed == exact.keyword) familyChoices(exact) else emptyList()
            if (family.size > 1) {
                return Result(
                    stage = Stage.COMMAND_NAME,
                    items = family.map {
                        Item(
                            value = it.keyword,
                            label = if (it.variantNote.isNotEmpty()) {
                                "${it.keyword}　${it.variantNote}"
                            } else {
                                it.keyword
                            },
                            detail = "",
                        )
                    },
                    replaceStart = replaceStart,
                    replaceEnd = replaceEnd,
                    // ⚠️ 这里**必须**是空串：typed 本身就是完整关键字，
                    // COMMAND_NAME 分支默认会补一个前导空格，那会拼成 `/ title`
                    // （斜杠和命令名之间多一个空格），命令直接报废。
                    prefix = "",
                    prompt = "「${exact.keyword}」有两种写法，选一个",
                )
            }

            // ── 分支点：这条关键字**既是完整命令、又是更长命令的开头** ──────────
            //
            // 词库里只有 `weather` 属于这种情况：它本身是命令（`/weather clear`），
            // 同时又是 `weather query` 的第一个词。
            //
            // 旧行为是直接进参数阶段，于是**从候选里永远点不到 `weather query`** ——
            // 玩家只能靠手打 `/weather q` 猜出来（全量审计测试抓到的）。
            //
            // 这里把两条路都摆出来：点 `weather`（detail 写"继续填参数"）等于输入
            // `weather ` + 空格，下一次补全就进参数阶段；点 `weather query` 就是那一层。
            if (typed == exact.keyword) {
                val deeper = progressiveSteps(typed)
                if (deeper.isNotEmpty()) {
                    return Result(
                        stage = Stage.COMMAND_NAME,
                        items = listOf(
                            Item(value = exact.keyword, label = exact.keyword, detail = "继续填参数"),
                        ) + deeper,
                        replaceStart = replaceStart,
                        replaceEnd = replaceEnd,
                        // 与命令族那条同理：typed 已是完整关键字，不能再补前导空格
                        prefix = "",
                        prompt = "「${exact.keyword}」后面还能接子命令",
                    )
                }
            }

            val firstParam = exact.params.firstOrNull()
            val all = firstParam?.let { suggestionsFor(exact, 0, "") } ?: emptyList()
            // ── 命令名与参数之间必须留一个空格 ────────────────────────────────
            //
            // 站长报的：「手打 `/give` 后直接点 `@s` 不会自动加空格」。
            // 实测拼出来的是 `/give@s ` —— 空格补在了 `@s` **后面**，
            // 命令名与参数之间却是粘的；`/give@s` 在游戏里是无效命令。
            //
            // ⚠️ 关键：`/give`（没打尾随空格）走的就是**这个 `exact` 分支**
            //    —— 命令名已完整，直接进参数阶段，替换区间收缩到光标处（= 关键字末尾）。
            //    所以"前导空格"必须在这里补；只在 completeArgument 与
            //    COMMAND_NAME 分支加都不够（前面查过，`/give` 根本不走那两条）。
            //
            // 判定：光标左边紧邻的不是空格 → 说明命令名与参数会粘在一起。
            // 用 replaceEnd 而不是整串长度，因为 `replaceStart == replaceEnd == 光标处`。
            val cursorAt = replaceEnd
            val needsSpace = cursorAt > 0 && input.getOrNull(cursorAt - 1) != ' '
            return Result(
                stage = Stage.ARGUMENT,
                items = all.take(MAX_ITEMS),
                // 命令名已经打完，替换范围收缩到光标处（后面没有内容要替换）
                replaceStart = replaceEnd,
                replaceEnd = replaceEnd,
                matchedCommand = exact,
                currentParamIndex = 0,
                prefix = if (needsSpace) " " else "",
                prompt = firstParam?.let { promptFor(it) } ?: "",
                truncatedNote = truncationNote(all, all, all.take(MAX_ITEMS), ""),
            )
        }

        return Result(
            stage = Stage.COMMAND_NAME,
            items = commandNameItems(typed),
            replaceStart = replaceStart,
            replaceEnd = replaceEnd,
            // ── 命令名与参数之间必须留一个空格 ────────────────────────────────
            //
            // 站长报的：「手打 `/give` 后直接点 `@s` 不会自动加空格」。
            // `/give` 后面没打空格时只有一个 token，替换区间正好盖住命令名，
            // 插进去就成了 `@s` 紧贴 `give` → `/give@s`（游戏里是无效命令）。
            //
            // `/give` 这种"命令名已打完、只是没打空格"的输入，恰恰是走到
            // **这里**（completeArgument 判定"还在打命令名"就转交给本函数），
            // 所以 prefix 必须在这里补 —— 只在 completeArgument 里加是不够的。
            //
            // 判定：输入正好就是一条完整命令的关键字（trim 后相等）。
            prefix = if (typed.isNotEmpty() && CommandLibrary.all.any { it.keyword == typed }) " " else "",
            prompt = if (typed.isEmpty()) "输入命令名，或从下面选一条" else "匹配的命令"
        )
    }

    /**
     * 展开一条命令的「命令族」：它自己 + [CommandSpec.alternatives] 里声明的兄弟命令。
     *
     * 返回的列表**第一个永远是它自己**，所以调用方用 `size > 1` 判断"要不要让用户选"。
     * 声明的兄弟关键字如果拼错、或者指向不存在的命令，会被静默跳过 ——
     * 这里宁可少给一个选项，也不能因为数据写错让补全直接崩掉。
     */
    private fun familyChoices(spec: CommandSpec): List<CommandSpec> {
        if (spec.alternatives.isEmpty()) return listOf(spec)
        val siblings = spec.alternatives.mapNotNull { keyword ->
            CommandLibrary.all.firstOrNull { it.keyword == keyword }
        }
        return listOf(spec) + siblings
    }

    /**
     * 命令名阶段的候选：**多词命令按词逐层推进** + 单词命令的前缀匹配 + 中文名匹配。
     *
     * ── 为什么必须是"逐层"，而不能 `keyword.startsWith(typed)` ────────────────
     *
     * 站长报的：手打 `/score` 时，候选里**一次性列出了 12 条**
     * `scoreboard objectives add` / `scoreboard players set` … —— 因为这些关键字的
     * 整条字符串确实都以 `score` 开头。可玩家此时只想打到 `scoreboard`，
     * 后面该接 `objectives` 还是 `players` 得**下一步再选**。
     *
     * 这和游戏自带的 Tab 补全一致：`/scoreboard ` 只提示 `objectives` / `players`，
     * 再下一层才提示 `add` / `list` / `remove` / `setdisplay`。
     *
     * 所以规则改成：
     *  * 输入 `score`       → 只给 `scoreboard`
     *  * 输入 `scoreboard`  → 只给 `scoreboard objectives` / `scoreboard players`
     *  * 输入 `scoreboard p`（词打到一半）→ 只给 `scoreboard players`
     *  * 输入 `scoreboard players` → 给 `… set` / `… add` / `… test` …（这一层就是完整命令）
     *
     * 中文名（`粒`、`计分板`）**不参与逐层推进**，仍然一次列出所有匹配项 ——
     * 中文是"按意思找命令"，别名本身就是整条路径（`计分板目标 新建`），
     * 玩家要的往往就是最深那一层，逼他点三次反而更烦。
     */
    private fun commandNameItems(typed: String): List<Item> {
        if (typed.isEmpty()) {
            // 空输入是"浏览全部命令"，不受逐层规则约束。
            return CommandLibrary.all
                .sortedBy { it.keyword }
                .map { Item(value = it.keyword, label = it.keyword, detail = it.description) }
        }

        val steps = progressiveSteps(typed)

        // 中文名匹配：混在同一个列表里，点进去都是英文关键字。
        val seen = steps.mapTo(HashSet()) { it.value }
        val byAlias = CommandLibrary.matchByAlias(typed)
            .mapNotNull { spec -> spec.takeIf { it.keyword !in seen } }
            .map { spec ->
                Item(
                    value = spec.keyword,
                    label = spec.aliases.joinToString(" / "),
                    detail = spec.keyword,
                )
            }

        return (steps + byAlias).distinctBy { it.value }
    }

    /**
     * 算出"能接在当前输入后面的**下一层词**"。
     *
     * 逐条关键字的判断只看**词边界**：前 n-1 个词要求完全相等，最后一个词按前缀匹配
     * （玩家可能正打到一半，`scoreboard p`）。
     *
     *  * 最后一个词还没打完 → 把**这一个词**补完（`scoreboard` → 给 `scoreboard players`）
     *  * 最后一个词已经打完 → 再往前推一个词（`scoreboard players` → 给 `… set`）
     *
     * 已经输入完整关键字的（`scoreboard players set`）不在这里处理，
     * 它在上游的 `exact` 分支就进参数阶段了。
     */
    private fun progressiveSteps(typed: String): List<Item> {
        val typedWords = typed.split(' ')
        // value → 该候选如果是完整命令，附上它的中文说明
        val steps = LinkedHashMap<String, String>()

        CommandLibrary.all.forEach { spec ->
            val keywordWords = spec.keyword.split(' ')
            // 输入比关键字还长，不可能是它的前缀
            if (typedWords.size > keywordWords.size) return@forEach

            for (i in typedWords.indices) {
                val typedWord = typedWords[i]
                val keywordWord = keywordWords[i]
                // 只有最后一个词允许半截；前面的词必须完整相等
                val ok = if (i == typedWords.size - 1) {
                    keywordWord.startsWith(typedWord)
                } else {
                    keywordWord == typedWord
                }
                if (!ok) return@forEach
            }

            val lastTyped = typedWords.last()
            val lastKeywordWord = keywordWords[typedWords.size - 1]
            // 最后一个词只打了一半 → 先把这个词补完；已经打完 → 再进一个词
            val partial = lastKeywordWord != lastTyped
            val depth = if (partial) typedWords.size else typedWords.size + 1
            if (depth > keywordWords.size) return@forEach

            val step = keywordWords.take(depth).joinToString(" ")
            // 这一层正好就是完整命令名 → 把说明带上，玩家能看出它是干什么的
            steps[step] = if (depth == keywordWords.size) spec.description else ""
        }

        return steps.entries
            .sortedBy { it.key }
            .map { (step, desc) ->
                // 中间层（还没推进到完整命令）原本没有说明，候选里就是两个纯英文
                // （`scoreboard objectives` / `scoreboard players`），玩家看不出各自下面有什么。
                // 用"以它开头的完整命令的中文名末段"补上，例如
                // `scoreboard players` → `设置分数 / 加分 / 减分 / …`。
                Item(value = step, label = step, detail = desc.ifEmpty { childAliases(step) })
            }
    }

    /**
     * 中间层的中文提示：把所有以 [step] 开头的**完整命令**的中文名末段列出来。
     *
     * 取末段而不是整名，是因为中文名本身就带着这一层的意思 ——
     * `计分板目标 新建` 在 `scoreboard objectives` 这一层只需要显示"新建"。
     * 最多列 8 个，避免 `scoreboard players` 那种一次八个把候选行撑爆。
     */
    private fun childAliases(step: String): String =
        CommandLibrary.all
            .asSequence()
            .filter { it.keyword.startsWith("$step ") }
            .mapNotNull { spec -> spec.aliases.firstOrNull() }
            .map { it.substringAfterLast(' ').trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(8)
            .joinToString(" / ")

    // =======================================================================
    // 参数阶段
    // =======================================================================

    // =======================================================================
    // 语法模板对齐（有 variants 的命令）
    // =======================================================================

    /** 模板对齐的结论：下一步该填一个参数，还是该打一个固定的字面量子命令。 */
    private sealed interface Step {
        data class Param(val param: CommandParam) : Step

        /** 字面量子命令可能有多个（`execute as @e ` 之后既可以是 `run` 也可以是 `at`）。 */
        data class Literal(val texts: List<String>) : Step
    }

    /** 模板里的一段：字面量，或 `{key}` 占位符。 */
    private sealed interface Seg {
        data class Lit(val text: String) : Seg
        data class Ph(val key: String) : Seg
    }

    /**
     * 把模板文本拆成段序列。
     *
     * 支持模板语法里的 `{{...}}`（可选段，这里只去掉括号，内容照常参与对齐 ——
     * 可选段是"填了才有"，对"下一个该填谁"没有影响）。
     * `{key|默认}` 的默认值部分在这里被丢掉，只留 key。
     */
    private fun parseTemplate(text: String): List<Seg> {
        val cleaned = text.replace("{{", " ").replace("}}", " ")
        return cleaned.split(' ')
            .filter { it.isNotEmpty() }
            .map { word ->
                if (word.startsWith("{") && word.endsWith("}")) {
                    Seg.Ph(word.substring(1, word.length - 1).substringBefore('|'))
                } else {
                    Seg.Lit(word)
                }
            }
    }

    /**
     * 逐段对齐：返回"已输入的词全部消耗完之后，模板停在第几段"。
     *
     * 字面量必须逐字相等（忽略大小写），占位符无条件吃掉一个词。
     * 任何一段对不上就返回 null（说明这条模板不适用）。
     */
    private fun alignTemplate(segs: List<Seg>, words: List<String>): Int? {
        var wi = 0
        var si = 0
        while (wi < words.size) {
            if (si >= segs.size) return null
            when (val s = segs[si]) {
                is Seg.Lit -> {
                    if (!s.text.equals(words[wi], ignoreCase = true)) return null
                    wi++
                    si++
                }
                is Seg.Ph -> {
                    wi++
                    si++
                }
            }
        }
        return si
    }

    /**
     * 按语法模板算出"玩家现在该填什么"。
     *
     * @param template        目标命令（必须有 [CommandSpec.variants]）
     * @param wordsAfterKeyword 命令名之后已经打出来的词
     * @param trailingSpace   是否已经打了尾随空格（决定最后一个词算"已填"还是"正在输入"）
     */
    private fun resolveNextStep(
        template: CommandSpec,
        wordsAfterKeyword: List<String>,
        trailingSpace: Boolean
    ): Step? {
        // 已经填完的词：没打尾随空格时，最后一个词是"正在输入"，不算已填。
        val words = if (trailingSpace) wordsAfterKeyword else wordsAfterKeyword.dropLast(1)
        // 一个词都没有时交给调用方的旧逻辑 —— 那时该给的是 mode 的候选（带中文标签），
        // 用裸字面量 `if`/`as` 反而更差。
        if (words.isEmpty()) return null

        // 多模板可能同时对齐（`as` 与 `as_at` 都以 `as` 开头），
        // 这时把它们的"下一步字面量"合起来给，让玩家自己选。
        val literalHits = linkedSetOf<String>()
        var paramHit: CommandParam? = null
        var matchedAny = false

        for (variant in template.variants) {
            val segs = parseTemplate(variant.text)
            // 模板第一段就是命令关键字本身，跳过。
            val body = if (segs.firstOrNull() is Seg.Lit) segs.drop(1) else segs
            val stop = alignTemplate(body, words) ?: continue
            matchedAny = true
            when (val next = body.getOrNull(stop)) {
                null -> Unit
                is Seg.Ph -> if (paramHit == null) {
                    paramHit = template.params.firstOrNull { it.key == next.key }
                }
                is Seg.Lit -> literalHits += next.text
            }
        }

        if (!matchedAny) return null
        // 参数优先：能填参数就别先问字面量（`execute if block ` 之后是 x，不是 `run`）。
        paramHit?.let { return Step.Param(it) }
        if (literalHits.isNotEmpty()) return Step.Literal(literalHits.toList())
        return null
    }

    private fun completeArgument(
        input: String,
        cursor: Int,
        tokens: List<Token>,
        trailingSpace: Boolean
    ): Result {
        // 关键：用来匹配命令名的 token 里**必须剔掉末尾那个空 token**。
        // 末尾空 token 是 tokenize 留下的"已经打了空格"标记（见 tokenize 的说明），
        // 它不是参数；如果不剔掉，`/give ` 会变成 ["/give", ""]，
        // matchKeyword 看到 tokens[1]="" 就一条命令都匹配不上（实测踩过）。
        val nameTokens = if (trailingSpace) tokens.dropLast(1) else tokens

        // 用来匹配命令名的文本：**把选择器方括号那一段剥掉**。
        //
        // 玩家打到 `@e[type=zombie` 时，token 是整个 `@e[type=zombie`，
        // 按词比对时它与 `@e` 不相等，一条命令都命中不了 ——
        // 结果就是"在方括号里打字，整个补全面板空了"（选择器补全也就永远触发不到）。
        //
        // ⚠️ 已知限制：`@e[name="a b"]` 这种**方括号里带空格**的选择器，
        // 分词器仍会按空格切成两段（分词器不认识方括号）。这是既有行为，
        // 本次不引入改动，以免影响现有大量测试；真要修得让分词器认括号。
        val nameText = nameTokens.joinToString(" ") { it.text }
            .substringBefore('[')
            .removePrefix("/")
            .trim()

        // ── 先判断"是不是还在打命令名"
        //
        // 这一步是必须的，否则多词命令打到一半会被误判：
        // 输入 `scoreboard players` 时，matchKeyword 会把开头两个词匹配到
        // `scoreboard players set`，如果直接往下走，引擎就以为"命令名已经打完、
        // 下一个词是参数"，给出"玩家名"的候选 —— 而玩家其实还想接着打 `set`。
        //
        // 判定规则：**匹配掉的词数 < 这条命令关键字的总词数** → 命令名还没打完。
        //  * `give` 对 `give ` → 命中 1 词，关键字 1 词 → 完整 ✓
        //  * `scoreboard players` 对 `scoreboard players set` → 命中 2 词，关键字 3 词 → 没打完 ✓
        val match = matchKeyword(nameTokens)
        val keywordWordCount = match?.first?.keyword?.split(' ')?.size ?: 0
        if (match != null && match.second < keywordWordCount) {
            return completeCommandName(input, nameTokens)
        }

        // 没匹配上时，再用"剥掉方括号的文本"兜一次（见 nameText 的说明）
        val matchedSpec = match?.first ?: CommandLibrary.match(input, nameText)
        if (matchedSpec == null) {
            // ── 命令名可能停在**多词命令的中间态** ──────────────────────────────
            //
            // 逐层补全之后，玩家点到 `scoreboard` 会得到 `/scoreboard `（带尾随空格），
            // 此时 tokens 是 ["/scoreboard", ""]，`matchKeyword` 要求**逐词完全相等**，
            // 一条 3 词关键字都匹配不上，`CommandLibrary.match` 也找不到叫 `scoreboard`
            // 的单命令 —— 旧代码在这里直接返回 UNKNOWN，面板**一片空白**。
            // 玩家刚点完一个候选就看到空列表，会以为补全坏了。
            //
            // `nameText` 仍是 `scoreboard`，按逐层规则还能给出下一层，所以转回命令名阶段。
            // 同一处也修好了 `/score `（打到一半就打了空格）和 `/time q`（词打一半）：
            // 这两类输入以前都是空白面板。
            if (commandNameItems(nameText).isNotEmpty()) {
                return completeCommandName(input, nameTokens)
            }
            return Result(Stage.UNKNOWN)
        }
        val spec = matchedSpec
        val keywordTokenCount = match?.second ?: spec.keyword.split(' ').size

        // ── 当前 token 可能是**更长命令名**的一部分 ─────────────────────────
        //
        // `/weather q`：`weather` 本身是完整命令（所以上面没被判成"命令名没打完"），
        // 但 `q` 不是它的参数，而是 `weather query` 的第二个词的开头。
        // 旧代码会走进 weather 的参数阶段，然后按 `q` 过滤出 0 条 —— 面板空白。
        //
        // 只在"按命令名推进还有下一层"时转入命令名阶段；
        // `/give @s dia` 这类参数输入不会命中（关键字 `give` 只有 1 个词，`dia` 推不出下一层）。
        if (match != null && !trailingSpace && nameText != spec.keyword &&
            progressiveSteps(nameText).isNotEmpty()
        ) {
            return completeCommandName(input, nameTokens)
        }

        // ── 当前正在输入的那个参数下标：
        //  * 已经打了空格 → 前面的 token 都算"已填完的参数"
        //  * 没打空格 → 最后一个 token 是正在输入的参数，不额外计数
        val filled = nameTokens.size - keywordTokenCount - if (trailingSpace) 0 else 1
        var paramIndex = filled.coerceAtLeast(0)

        // ── 用语法模板校正参数下标（有 variants 的命令才走这里）
        //
        // ★★ 站长报的「execute 的子命令 at 后面的选择器不能补全」有两层原因：
        //    第一层是这个 target 参数带着 `s: 'entities'`，把 `@s`/`@e` 换成了
        //    142 个实体 ID（已改数据）；第二层更根本 —— **参数下标是"按位置数的"**。
        //
        // execute 的 params 为了兼顾批量模板，是"所有子命令用到的参数并集"：
        //   [mode, target, x, y, z, block, prefix, command]
        // 但任何一条具体写法只用到其中几个，于是按位置数必然错位：
        //   `/execute positioned ` 的第 1 位被当成 target（给了 @s/@e），实际该填 x；
        //   `/execute if block ` 更惨，整体偏两个位置，给了 x 之外的玩意儿；
        //   `/execute run ` 的第 1 位也被当成 target，其实 run 后面直接是命令。
        //
        // 有了模板（如 `execute positioned {x} {y} {z} run {command}`）就能
        // 逐词对齐字面量，直接算出"下一个该填哪个参数"，与位置无关。
        // 对齐不出来（玩家跳着打、或自由文本）时回退到按位置数的旧行为。
        //
        // ⚠️ 只在**第一个参数是 CHOICE 型"模式开关"且已经选过**时启用。
        //    原因：这类 mode 参数在模板里根本不出现（它只决定"用哪条模板"），
        //    于是模板对齐会跳过它直接给出第二个占位符 —— 实测 `/effect @s `
        //    本该给 `give`/`clear`（mode），却被对齐成了效果 ID，五条既有测试全红。
        //    execute 能成立是因为它的 mode 值本身就是模板里的字面量（`at`/`if block`）。
        val firstParamIsMode = spec.params.firstOrNull()?.type == ParamType.CHOICE
        val step = if (spec.variants.isNotEmpty() && firstParamIsMode && filled >= 1) {
            resolveNextStep(
                template = spec,
                wordsAfterKeyword = nameTokens.drop(keywordTokenCount).map { it.text },
                trailingSpace = trailingSpace
            )
        } else {
            null
        }
        if (step is Step.Literal) {
            // 下一个该打的是**字面量子命令**（`execute at @e ` 之后的 `run`）。
            // 直接把它做成候选，玩家点一下就能接着填，不用背子命令顺序。
            val literalTok: Token? = if (trailingSpace) null else tokens.lastOrNull()
            val litStart = (literalTok?.start ?: input.length).coerceIn(0, cursor)
            val litEnd = (literalTok?.end ?: input.length).coerceIn(litStart, cursor)
            return Result(
                stage = Stage.ARGUMENT,
                items = step.texts.map { Item(it, it, "接着填后面的参数") },
                replaceStart = litStart,
                replaceEnd = litEnd,
                matchedCommand = spec,
                currentParamIndex = paramIndex,
            )
        }
        if (step is Step.Param) {
            val byTemplate = spec.params.indexOf(step.param)
            if (byTemplate >= 0) paramIndex = byTemplate
        }

        // 光标所在的 token 文本（用来做前缀过滤与"替换这一段"）
        val currentToken: Token? = if (trailingSpace) null else tokens.lastOrNull()
        val currentText = currentToken?.text.orEmpty()

        // 普通候选替换**整个 token**（token 属于光标左侧，所以不会碰到右边的文本）。
        var tokenStart = (currentToken?.start ?: input.length).coerceIn(0, cursor)
        var tokenEnd = (currentToken?.end ?: input.length).coerceIn(tokenStart, cursor)

        // ⚠️ 选择器参数特殊处理：**已经打出的 `[` 不能被吃掉**。
        //
        // 玩家打到 `/give @[]` 想换成 `@e` 时，token 是 `@[]`，如果照常替换整段，
        // 方括号会被一起删掉，补出来变成 `@e`（还得再打一次 `[`）。
        // 更糟的是成对插入时会出现 `@e[[]` 这种叠括号。
        //
        // ★★ 但**光标已经进到方括号里**时，规则完全不同 —— 这里踩过一次：
        //    `/give @s[type=` 点 `player` 会变成 `/give player[type=`，
        //    因为替换区间被截到 `[` 之前（正好是 `@s`），把选择器本体换掉了。
        //    正确做法是只替换「当前这一段」：
        //      * 光标在 `[` 里且里面还空着（`@[`）→ 仍然替换 `@` 本体（想换类型）；
        //      * 光标在某一段里（`@s[type=zo` 或 `@s[a=1,tag=`）→ 只替换这一段，
        //        并且**跳过 `=`**：补的是值就替换等号右侧，补的是键就替换键本身。
        if (spec.params.getOrNull(paramIndex)?.type == ParamType.SELECTOR) {
            val bracket = currentText.indexOfFirst { it == '[' || it == ']' }
            if (bracket >= 0) {
                val caretInToken = (cursor - tokenStart).coerceIn(0, currentText.length)
                // ⚠️ 末尾已经打上的 `]` 不算"里面写了东西"：`@[]` 是"括号打完了、
                //    还没填"，这时点候选要换的是选择器类型（`@e[]`），不是填参数。
                val inner = currentText.substring(bracket + 1, caretInToken).trimEnd(']')
                if (inner.isEmpty()) {
                    // `[` 后面什么都没写，但有两种完全不同的意图，靠**光标左边紧邻的字符**区分：
                    //   `@[]` 光标紧跟在 `]` 后面 → 括号已闭合，想换选择器类型（替换 `@` 本体）；
                    //   `@s[` 光标紧跟在 `[` 后面 → 想填第一个参数名（**插入**）。
                    //
                    // ★★ 站长报的「参数补全也有目标选择器的bug」就是后一种：
                    //    原来两种都走"替换 `@` 本体"，于是 `/give @s[` 点 `type`
                    //    变成 `/give type[` —— 选择器被整个换掉了。
                    val charBeforeCaret = currentText.getOrNull(caretInToken - 1)
                    if (charBeforeCaret == ']') {
                        // 括号已闭合：这是"想换选择器类型"。
                        tokenEnd = (tokenStart + bracket).coerceIn(tokenStart, tokenEnd)
                    } else {
                        // 括号还没闭合：在光标处**纯插入**，不碰选择器本体。
                        tokenStart = (tokenStart + caretInToken).coerceIn(0, cursor)
                        tokenEnd = tokenStart
                    }
                } else {
                    // 已经开始写键值对了：只替换光标所在的这一段。
                    val comma = currentText.lastIndexOf(',', caretInToken - 1)
                    val segStart = if (comma >= 0) comma + 1 else bracket + 1
                    val eq = currentText.lastIndexOf('=', caretInToken - 1)
                    val segValueStart = if (eq >= segStart) eq + 1 else segStart
                    // 补的是值（等号右侧有内容，或 `x=` 这种空值位置）就替换等号右侧；
                    // 补的是键（还没打等号）就替换键本身。
                    val replaceStart =
                        if (eq >= segStart) segValueStart else segStart
                    tokenStart = (tokenStart + replaceStart).coerceIn(tokenStart, cursor)
                    tokenEnd = (tokenStart + (caretInToken - replaceStart))
                        .coerceIn(tokenStart, cursor)
                }
            }
        }

        // ── 命令名与参数之间**必须留一个空格**。
        //
        // 站长报的：「手打 `/give` 后直接点 `@s` 不会自动加空格」。
        // 实测那一步拼出来的是 `/give@s ` —— 空格补在了 `@s` **后面**，
        // 而命令名与参数之间是粘的；`/give@s` 在游戏里是无效命令。
        //
        // 原因：`/give` 后面没打空格时只有一个 token，替换区间正好盖住 `give`，
        // 插进去就成了 `@s` 紧贴 `give`。
        //
        // 修法：让结果带上 `prefix = " "`，由 [apply] 补在插入值**前面**。
        // （尾部那个空格仍由 apply 的 suffix 负责，两者互不干扰。）
        //
        // 只在「没打尾随空格」+「这个 token 就是完整命令关键字」时才动手：
        // 参数写到一半（`/give @s dia`）时 token 不是关键字，走不到这里。
        val needsLeadingSpace = !trailingSpace && nameText == spec.keyword &&
            currentText.isNotEmpty() && !currentText.startsWith("[")

        val param = spec.params.getOrNull(paramIndex)

        // ── 选择器的 `[]` 语法：光标在 `@e[...]` 里时给参数候选。
        //
        // 这一步必须放在"参数为 null"之前：`@e[type=zombie` 这种 token 会让
        // 参数下标算偏（它不是一个完整的参数），但玩家真正想补的是方括号里的东西。
        // 触发条件只看"光标是不是在某个未配平的选择器 `[` 里"，与参数下标无关。
        run {
            val before = input.substring(0, cursor)
            // 取方括号里"当前这一段"（最后一个逗号之后）来算查询词。
            // ⚠️ 不能用 substringAfterLast('[')：`@e[r=10,ty` 那样会把 `r=10,ty` 整段
            // 当成参数名，过滤结果全错（踩过）。
            val inner = currentText.substringAfterLast('[')
            val segment = if (currentText.contains('[')) inner.substringAfterLast(',') else ""
            val argQuery = segment.substringBefore('=').trim()
            val valueQuery = if (segment.contains('=')) {
                segment.substringAfter('=').trim().trim('"')
            } else {
                ""
            }

            val selectorItems = SelectorCompletion.suggest(before, argQuery, valueQuery)
            // ⚠️ null = 不在选择器里（继续走原来的参数补全）；
            //    空列表 = **在选择器里但没有候选**（例如 `x=` 是自由坐标值）。
            //    两者必须分开：后者绝不能穿透到 JSON 分支去给文本组件候选（踩过）。
            if (selectorItems != null) {
                return Result(
                    stage = Stage.ARGUMENT,
                    items = selectorItems.take(MAX_ITEMS),
                    replaceStart = tokenStart,
                    replaceEnd = tokenEnd,
                    matchedCommand = spec,
                    currentParamIndex = paramIndex,
                    prefix = if (needsLeadingSpace) " " else "",
                    prompt = if (selectorItems.isEmpty()) "该选择器参数请自己输入" else "选择器参数",
                    placeholder = if (selectorItems.isEmpty()) "这里填具体的值，没有可选列表" else "",
                    truncatedNote = truncationNote(
                        selectorItems, selectorItems, selectorItems.take(MAX_ITEMS), "",
                    ),
                )
            }
        }

        // ── 光标已经在 JSON 里时，优先按"物品组件"这一层来补。
        //
        // ⚠️ 为什么要在 `param == null` 之前做：
        //    玩家写 `… data {` 时光标前的 token 是裸 `{`，它会被当成"下一个参数"，
        //    于是 paramIndex 指到了**下一个参数**（`replaceitem` 里就是 item），
        //    甚至直接越界成 null。两种情况下 isInsideJson 都拿不到 components 这个键，
        //    结果补出来的是 `{"rawtext":[]}` 这种文本组件模板（单元测试抓到过）。
        //
        //    这里显式回退到"命令里那个叫 components 的参数"，把 paramKey 传对，
        //    JsonCompletion 才知道该给物品组件层。
        val insideJson = isInsideJson(input, cursor, param)
        val effectiveParam: CommandParam? = if (!insideJson) {
            param
        } else if (param?.key == COMPONENTS_KEY) {
            param
        } else if (param == null || param.type != ParamType.JSON) {
            // 回退到命令里那个叫 components 的参数；这条命令没有就维持原样。
            spec.params.firstOrNull { it.key == COMPONENTS_KEY } ?: param
        } else {
            param
        }

        if (param == null && effectiveParam == null) {
            // 参数已经填满：不再给候选，避免误导玩家"还能再填"。
            return Result(
                stage = Stage.ARGUMENT,
                items = emptyList(),
                replaceStart = tokenStart,
                replaceEnd = tokenEnd,
                matchedCommand = spec,
                currentParamIndex = paramIndex,
                prompt = "参数已填完",
                placeholder = "参数已填完，可以直接发送"
            )
        }

        // ── JSON 参数走"逐层补全"。
        //
        // 光标在未闭合的 JSON 里时（写了 `{`、`{"rawtext":[` 等），
        // 候选项是**下一层的 JSON 骨架**，插入点是**光标处**：
        // 既不吃掉光标左边的 `{`（玩家自己打的），也不吃掉右边的收尾括号。
        // ⚠️ 这里必须显式用 `cursor..cursor`，不能沿用 token 的起止：
        // token 是按整行切的，光标停在 JSON 中间时它的范围会跨过光标，
        // 拿它当替换区间会把右边刚写好的内容删掉（实测踩过）。
        if (insideJson) {
            val before = input.substring(0, cursor)
            val suggestions = JsonCompletion.suggest(
                before = before,
                alreadyOpenBrace = JsonCompletion.endsWithOpenBrace(before),
                // 把"正在填哪个参数"传进去：give/replaceitem 的组件 JSON 里
                // 玩家打 `{` 时**键名还没写**（`@s x 1 0 {` 这种裸 JSON），
                // 光看括号栈判断不出这是物品组件层还是文本组件层（踩过）。
                paramKey = effectiveParam?.key.orEmpty(),
            )
            if (suggestions.isNotEmpty()) {
                return Result(
                    stage = Stage.ARGUMENT,
                    items = suggestions.map { s ->
                        Item(
                            value = s.insert,
                            label = s.label,
                            detail = s.detail,
                            caretOffset = s.caretIn,
                            // JSON 里不能补空格，否则拼出来的不是合法 JSON
                            noSpace = true,
                        )
                    },
                    replaceStart = cursor,
                    replaceEnd = cursor,
                    matchedCommand = spec,
                    currentParamIndex = paramIndex,
                    prefix = if (needsLeadingSpace) " " else "",
                    prompt = "JSON：继续往下写",
                    placeholder = "",
                )
            }
        }

        val all = suggestionsFor(spec, paramIndex, currentText)
        val filtered = filterSuggestions(all, currentText)
        val shown = filtered.take(MAX_ITEMS)
        // 走到这里 effectiveParam 必定非空（上面已经对 null 提前返回）。
        val active = effectiveParam ?: param!!

        return Result(
            stage = Stage.ARGUMENT,
            items = shown,
            replaceStart = tokenStart,
            replaceEnd = tokenEnd,
            matchedCommand = spec,
            currentParamIndex = paramIndex,
            prefix = if (needsLeadingSpace) " " else "",
            prompt = promptFor(active),
            // 没有候选可给时，给一句"该填什么"的引导，而不是让面板空着。
            placeholder = if (filtered.isEmpty()) placeholderFor(active) else "",
            // 一条都没匹配上：明确说"没找到"，不要把整张表当成搜索结果摆出来 ——
            // 那样玩家会以为搜索生效了（实测被用户报成"搜不到中文"）。
            truncatedNote = truncationNote(all, filtered, shown, currentText),
        )
    }

    /**
     * 生成列表下方的说明文字。
     *
     * 三种情况：
     *  1. 有输入但**一条都没匹配** → 直说没找到，并提示会显示全部（避免误以为搜索生效）；
     *  2. 匹配太多被截断 → 告诉玩家还有多少条、继续输入可缩小范围；
     *  3. 其余 → 空串，不加噪音。
     */
    private fun truncationNote(
        all: List<Item>,
        filtered: List<Item>,
        shown: List<Item>,
        typed: String
    ): String {
        if (typed.isNotBlank() && filtered.size == all.size && all.size > MAX_ITEMS) {
            return "没有匹配「$typed」的项，下面显示的是全部 ${all.size} 条"
        }
        val rest = filtered.size - shown.size
        if (rest > 0) return "还有 $rest 条，继续输入可缩小范围"
        return ""
    }

    /**
     * 把开头若干 token 匹配到一条命令；第二个返回值是**匹配掉的词数**。
     *
     * 支持"多词命令打了一半"：输入 `scoreboard players` 时，
     * 它与 `scoreboard players set` 的前两个词相同，因此匹配成功、返回 2 个词。
     * 调用方据此判断"命令名还没打完"（返回值 < 关键字总词数）。
     *
     * 两个容易踩的点：
     *  * **第一个 token 要剥掉前导 `/`** —— 玩家打的是 `/give`，命令名是 `give`。
     *    不剥的话一条命令都匹配不上（`/give ` 这种最常见输入直接失效）。
     *  * 采用"最长匹配优先"：`scoreboard objectives add` 与
     *    `scoreboard objectives setdisplay` 共享前两个词，必须取匹配词数最多的那个。
     */
    private fun matchKeyword(tokens: List<Token>): Pair<CommandSpec, Int>? {
        var best: Pair<CommandSpec, Int>? = null
        CommandLibrary.all.forEach { spec ->
            val words = spec.keyword.split(' ')
            val limit = minOf(words.size, tokens.size)
            if (limit == 0) return@forEach
            val matched = (0 until limit).all { i ->
                val tokenText = if (i == 0) tokens[i].text.removePrefix("/") else tokens[i].text
                tokenText.equals(words[i], ignoreCase = true)
            }
            if (matched) {
                val current = best
                if (current == null || limit > current.second) {
                    best = spec to limit
                }
            }
        }
        if (best != null) return best

        // ── 中文命令名。
        //
        // 玩家会打 \`/粒子 \` 而不是 \`/particle \`。中文没有词边界，别名词里可能自带空格
        // （"队伍 创建" 是一个别名），所以这里按"**整个已输入前缀**"去比，
        // 而不是逐 token 比 —— 逐 token 在中文明明是对不上的（用户实测报过这个）。
        //
        // [CommandSpec.aliases] 里每个元素**已经是一个独立变体**（"粒子"、"特效粒子"），
        // 生成器在数据层就把 \`/\` 拆好了，这里直接用，别再拆一次。
        //
        // 匹配成功时把消耗掉的 token 数返回 0：中文名不参与英文关键字的词数计算，
        // 否则参数下标会偏。
        val typed = tokens.joinToString(" ") { it.text }.removePrefix("/").trim()
        if (typed.isNotEmpty()) {
            // 同分别名（`tp` 与 `teleport` 都是"传送"）时**取最短的关键字** ——
            // 玩家基本都用短名，取长名会让 `/传送` 匹配到不常用的那个。
            val hit = CommandLibrary.all
                .filter { spec ->
                    spec.aliases.any { it.isNotEmpty() && (typed == it || typed.startsWith(it + " ")) }
                }
                // 比较器是"最大者胜"：第一项越大越优先（别名越长越具体），
                // 第二项按关键字长度**升序** —— maxWith 会取到"长度最小"的那个，
                // 也就是 `tp` 优先于 `teleport`。
                // ⚠️ 别写成 `-spec.keyword.length`，那会把最长的选出来（刚踩过）。
                .maxWithOrNull(
                    compareBy({ spec -> spec.aliases.maxOf { it.length } }, { spec -> spec.keyword.length })
                )
            if (hit != null) return hit to 0
        }
        return null
    }

    /**
     * 某个参数位置的候选值。
     *
     * 顺序：参数显式声明的候选 → 按参数类型推导 → 按参数键 / 命令回退到词表。
     *
     * 所有候选项都带**中文名**（[Item.label]），英文 ID 放在 [Item.value]。
     * 界面按中文名展示、按英文 ID 插入 —— 玩家记得住"钻石剑"，但记不住
     * `diamond_sword`，只列英文等于把"查 wiki"换成"在长列表里找"。
     */
    fun suggestionsFor(spec: CommandSpec, paramIndex: Int, typed: String): List<Item> {
        val param = spec.params.getOrNull(paramIndex) ?: return emptyList()

        // 1) 参数显式声明的候选。
        //    显示名取 suggestionLabels（中文），插入值取 suggestions（英文 ID）。
        if (param.suggestions.isNotEmpty()) {
            return param.suggestions.mapIndexed { index, value ->
                val name = param.suggestionLabels.getOrNull(index) ?: value
                Item(value = value, label = name, detail = value)
            }
        }

        // 2) 按类型推导
        return when (param.type) {
            // 目标选择器：插入**只带左方括号**，方便接着写参数。
            //
            // ⚠️ 不要插 `@a[]` 这种成对的完整形式。玩家点 `@e` 的下一步一定是填参数
            // （`type=`、`r=`…），光标落在里面的确方便，但**方括号里的内容是他自己写的**，
            // 一下补全把 `[]` 和光标一起塞进来，看着像 App 替他做了决定；
            // 而且玩家已经手打了 `[` 时，成对插入会变成 `@e[[]`。
            // 所以只给 `@e` —— 玩家想加参数自己打一个 `[`，那时选择器参数补全会接手。
            //
            // ★ 但"自己打一个 `[`"在手机上很别扭（要切符号页），所以**已经是一个
            //   完整选择器时**，在最前面补两个结构性候选：
            //     `[` → 进入参数语法（`@s[` 之后立刻给参数名）
            //     ` ` → 结束选择器，进入命令的下一个参数
            //   这正是站长要的"选择器补全后也允许 `[` 和空格"。
            ParamType.SELECTOR -> {
                val items = Suggest.selectors.map { Item(it.first, it.first, it.second) }
                if (isCompleteSelector(typed)) {
                    val structural = mutableListOf<Item>()
                    if ('[' !in typed) {
                        structural += Item(
                            value = "[",
                            label = "写选择器参数　[",
                            detail = "进入参数语法（type= / name= / r= …）",
                            noSpace = true,
                            appendAtCaret = true,
                        )
                    }
                    structural += Item(
                        value = " ",
                        label = "结束选择器　␣",
                        detail = "进入命令的下一个参数",
                        noSpace = true,
                        appendAtCaret = true,
                    )
                    structural + items
                } else {
                    items
                }
            }

            ParamType.CHOICE -> param.choices.map { choice ->
                Item(choice, choice, describeChoice(choice))
            }

            ParamType.BOOLEAN -> listOf(
                Item("true", "true", "开启"),
                Item("false", "false", "关闭")
            )

            // ⚠️ `components` 这个键是**物品组件**，不能给 `{"rawtext":[]}` 这类文本模板。
            //    早先只有 `give` 的组件参数碰巧走到了组件库（因为参数名匹配），
            //    `replaceitem` 的组件参数却掉进了 jsonTemplates 分支，补出来的是
            //    `{"rawtext":[]}`（实测被单元测试抓到）。这里按**参数键名**统一判定，
            //    以后再给别的命令加组件参数也不会漏。
            ParamType.JSON -> if (param.key == COMPONENTS_KEY) {
                ComponentLibrary.search("").map {
                    Item(it.template, it.name, it.detail)
                }
            } else {
                Suggest.jsonTemplates.map { Item(it.first, shortJson(it.first), it.second) }
            }

            ParamType.NUMBER -> emptyList()

            ParamType.TEXT, ParamType.LONG_TEXT -> textSuggestions(spec, param)
        }
    }

    /**
     * 没有候选时，给一句"该填什么"的引导。
     *
     * 目前只有数字类参数会走到这里：数量填多少完全看玩家要做什么，
     * 列一排 `1 2 5 10` 反而像"只有这几个能选"。给一句"请输入整数"更诚实，
     * 也符合用户的明确要求。
     */
    private fun placeholderFor(param: CommandParam): String = when (param.type) {
        ParamType.NUMBER -> "请输入整数"
        ParamType.TEXT, ParamType.LONG_TEXT -> "请输入内容"
        else -> ""
    }

    /**
     * 下拉候选的中文说明。
     *
     * 只给"看不出来是什么"的值加说明：`survival` 要写"生存"，
     * 而 `title` / `set` 这种玩家在命令语法里已经见过的就不必重复解释。
     */
    private fun describeChoice(choice: String): String = when (choice) {
        "survival" -> "生存"
        "creative" -> "创造"
        "adventure" -> "冒险"
        "spectator" -> "旁观"
        "sidebar" -> "屏幕右侧常驻显示"
        "list" -> "玩家列表（Tab）里显示"
        "belowname" -> "显示在玩家名字下方"
        "ascending" -> "从小到大"
        "descending" -> "从大到小"
        "dummy" -> "只能被命令修改"
        "trigger" -> "可被玩家用 /trigger 触发"
        "deathCount" -> "统计死亡次数"
        "playerKillCount" -> "统计击杀玩家数"
        "totalKillCount" -> "统计击杀总数"
        "health" -> "统计生命值"
        "replace" -> "直接替换"
        "destroy" -> "破坏（掉落原方块）"
        "keep" -> "只替换空气"
        "hollow" -> "只填外壳"
        "outline" -> "只填外框"
        "masked" -> "只复制非空气方块"
        "filtered" -> "按方块过滤"
        "normal" -> "普通复制"
        "force" -> "强制复制（允许重叠）"
        "move" -> "剪贴（复制后清空原处）"
        "times" -> "设置淡入/停留/淡出时间"
        "clear" -> "清除"
        "reset" -> "恢复默认"
        "set" -> "设置"
        "strict" -> "只填充指定方块（不留随机旋转等）"
        "give" -> "给予效果"
        "on" -> "开启"
        "off" -> "关闭"
        "hide" -> "隐藏"
        "show" -> "显示"
        "server" -> "由服务器校验"
        "client" -> "由客户端校验"
        else -> ""
    }

    /**
     * 数字参数**不再给候选**。
     *
     * 用户明确要求："数量就不用做自动补全了，写个「请输入整数」即可"。
     * 这个取舍是对的：数量、时长、等级、坐标偏移填多少完全看玩家要做什么，
     * 列一排 `1 2 5 10` 反而像"只有这几个能选"，
     * 而"请输入整数"这种引导既诚实又不会误导。
     *
     * （保留这个说明是因为历史上这里真的有一份 `numberSuggestions`，
     *   后来按要求整体删掉了 —— 别再把它加回来。）
     *
     * ---------------------------------------------------------------------
     *
     * 文本参数：三级回退找词表。
     *
     *  1. 参数自己声明的候选（已经在 [suggestionsFor] 里处理，这里不重复）；
     *  2. 按**参数键**匹配（`item` → 可给予表、`block` → 方块表 …）；
     *  3. 按**命令关键字**匹配（`give` → 可给予表、`summon` → 实体表 …），
     *     用于参数键不在第 2 条里的情况（例如 `replaceitem` 的物品参数）。
     *
     * ⚠️ 物品参数用 [Suggest.giveableItems]（物品 ∪ 方块）而不是 [Suggest.items]：
     *    基岩版里**方块也能 /give**，只用 items 会让 `/give @s oak_log`、
     *    `/give @s white_wool` 这类查询"没有匹配的项"（真机上复现过）。
     *    方块的归类在 `blocks` 表里，所以这里必须取并集。
     */
    private fun textSuggestions(spec: CommandSpec, param: CommandParam): List<Item> {
        val byKey = when (param.key) {
            "item" -> Suggest.giveableItems
            "block" -> Suggest.blocks
            "entity" -> Suggest.entities
            "effect" -> Suggest.effects
            "rule" -> Suggest.gamerules
            "objective" -> emptyList()
            else -> emptyList()
        }
        if (byKey.isNotEmpty()) return byKey.map { Item(it.id, it.name, it.id) }

        // ⚠️ 这里**不要**按命令关键字兜底给词表。
        //
        // 早先有一层 `when (spec.keyword) { "setblock", "fill" -> Suggest.blocks; ... }`，
        // 本意是给"没配 s 的旧参数"兜个底，实际效果是：`/fill` 刚打完命令名、光标在
        // **第一个坐标参数**上时，面板直接列出全部方块（实测截图）。坐标参数没有候选，
        // 该给出的是空列表而不是别人的词表。
        //
        // 现在所有真正需要词表的参数都已经显式声明了 `s:`（give.item、setblock.block、
        // fill.block、summon.entity、effect.effect、gamemode.mode …），byKey 一层足够，
        // 按关键字兜底只会让位置错开。要加新词表请给参数加 `s:`，别在这里加分支。
        return emptyList()
    }

    /**
     * 枚举某条命令全部参数位置的候选（供测试与"命令一览"之类的界面使用）。
     *
     * [complete] 返回的是"光标当前位置"的候选，而这里给出的是整条命令**所有**位置的
     * 候选合集 —— 测试要断言"词表里确实有某个 ID"时用它，不然只能看到第一屏。
     */
    fun allSuggestionsFor(spec: CommandSpec): List<Item> =
        spec.params.indices.flatMap { suggestionsFor(spec, it, "") }.distinctBy { it.value }

    /**
     * 判断光标此刻是不是"正在写 JSON"。
     *
     * 两种情况都算：
     *  1. 当前正在填的参数本身就是 JSON 类型（例如 titleraw 的 JSON 组件）；
     *  2. 光标左侧已经出现了一个**没闭合的 `{` 或 `[`** —— 玩家可能是在别的参数里
     *     手写了 JSON（`give` 的组件参数就是这种），也要能补。
     */
    private fun isInsideJson(input: String, cursor: Int, param: CommandParam?): Boolean {
        if (param?.type == ParamType.JSON) return true
        val before = input.substring(0, cursor.coerceIn(0, input.length))
        val ctx = JsonCompletion.analyze(before)
        return ctx.openObjects > 0 || ctx.openArrays > 0
    }

    /**
     * 候选列表最多显示多少条。
     *
     * 音效有 1671 条、粒子 192 条，每条都是一个 View。不设上限时点开 `/playsound `
     * 要一次性创建 1671 个 View，悬浮面板会明显卡顿甚至卡死。
     * 截断后由 [Result.truncatedNote] 明确告知还有多少条。
     */
    const val MAX_ITEMS = 150

    /**
     * 物品组件参数的键名。
     *
     * `give` 与 `replaceitem` 的组件参数都叫这个键。补全时按它判断
     * "这是物品组件"而不是"一段 JSON 文本" —— 后者会给出 `{"rawtext":[]}`
     * 这类文本组件模板，填进物品组件里是错的（单元测试抓到过）。
     */
    private const val COMPONENTS_KEY = "components"

    /**
     * 过滤候选。
     *
     * 中文名与英文 ID 都参与匹配，并且用**包含**而不是前缀：
     *  * 中文玩家会打「钻石」而不是官方名「钻石剑」，前缀匹配会漏；
     *  * 打英文时通常是前缀（`dia` → `diamond_sword`），包含同样覆盖；
     *  * 候选可能带俗名（"爬行者 / 苦力怕"），包含匹配让两种叫法都能命中。
     *
     * 一条都不命中时退回完整列表：玩家可能正在打一个没被收录的值，
     * 这时把整份词表摆出来比给一个空列表有用。
     */
    fun filterSuggestions(items: List<Item>, typed: String): List<Item> {
        if (typed.isBlank()) return items
        val hit = items.filter {
            // 结构候选（`[` / 空格 / `,` / `]`）不参与前缀过滤 ——
            // 它们不是"某个候选的名字"，而是语法上的下一步，任何时候都该点得到。
            it.appendAtCaret ||
                it.label.contains(typed, ignoreCase = true) ||
                it.value.contains(typed, ignoreCase = true)
        }
        return hit.ifEmpty { items }
    }

    /** 给玩家的一句提示。 */
    private fun promptFor(param: CommandParam): String {
        val required = if (param.required) "必填" else "可选"
        val hint = param.hint.takeIf { it.isNotBlank() }?.let { "　$it" } ?: ""
        return "${param.label}（$required）$hint"
    }

    /** JSON 骨架太长，列表里只显示开头一小段。 */
    private fun shortJson(json: String): String =
        if (json.length <= 34) json else json.take(34) + "…"

    // =======================================================================
    // 分词
    // =======================================================================

    /**
     * 按空格切分，但**不切** JSON 对象/数组内部与引号内部。
     *
     * 末尾的空格会产生一个"空的最后一个 token"，它标记了
     * "上一个词已经打完、正在等新词"这个状态（见 [complete] 的 trailingSpace）。
     */
    private fun tokenize(text: String): List<Token> {
        val tokens = ArrayList<Token>()
        val current = StringBuilder()
        var tokenStart = 0
        var depth = 0
        var inQuote = false
        var escaped = false

        text.forEachIndexed { index, ch ->
            if (escaped) {
                current.append(ch)
                escaped = false
                return@forEachIndexed
            }
            when {
                ch == '\\' && inQuote -> {
                    current.append(ch)
                    escaped = true
                }

                ch == '"' -> {
                    if (current.isEmpty()) tokenStart = index
                    inQuote = !inQuote
                    current.append(ch)
                }

                inQuote -> {
                    if (current.isEmpty()) tokenStart = index
                    current.append(ch)
                }

                ch == '{' || ch == '[' -> {
                    if (current.isEmpty()) tokenStart = index
                    depth++
                    current.append(ch)
                }

                ch == '}' || ch == ']' -> {
                    depth--
                    current.append(ch)
                }

                ch == ' ' && depth == 0 -> {
                    // 连续多个空格只当一个分隔符：
                    // 每个空格都产出 token 的话，参数序号会整体后移 ——
                    // 实测 `/give  @s `（give 后两个空格）会被算成"第 3 个参数"，
                    // 补全因此给出"数量"的候选而不是"物品 ID"。
                    // 基岩版本身也把连续空格当单个分隔符，压掉不改变语义。
                    if (current.isNotEmpty()) {
                        tokens.add(Token(current.toString(), tokenStart, index))
                        current.clear()
                    }
                    tokenStart = index + 1
                }

                else -> {
                    if (current.isEmpty()) tokenStart = index
                    current.append(ch)
                }
            }
        }
        // 末尾 token 的起点必须用 tokenStart，**不能用 text.length** ——
        // 打了空格之后 tokenStart 已经被推进到下一个词的起点，
        // 而 text.length 是整行的长度，会得到一个 start > end 的非法区间，
        // 替换时 substring(start, end) 直接抛异常。
        // 这个 bug 只在"多词输入"时显形（`scoreboard players`），
        // 单词输入恰好 start == length 才没暴露（实测踩过）。
        tokens.add(Token(current.toString(), tokenStart, text.length))
        return tokens
    }

    // =======================================================================
    // 插入
    // =======================================================================

    /**
     * 记录"点击候选后期望的光标位置"。
     *
     * ── 为什么需要它（真实踩过的坑）──────────────────────────────────────────
     * `EditText.setText()` 会把 selection 重置为 0，并**立刻**触发 TextWatcher；
     * 而 `setSelection()` 要下一帧才生效。于是 TextWatcher 里读到的光标必然是 0，
     * 补全按"光标在行首"重算 —— JSON 场景下的表现就是"候选换了一层"
     * （想要数组里的组件候选，却给了对象键候选），用户看到的现象与预期不符。
     *
     * 解决：点击候选时把期望落点记下来，紧接着的那一次渲染优先用它。
     * 这段状态刻意放在**引擎**里而不是 UI 层 —— 放 UI 里就没法用单元测试覆盖，
     * 而它恰恰是最容易出错的一段。
     */
    private var pendingCaret: Pair<String, Int>? = null

    /** 供测试与调用方观察是否有待落位的光标。 */
    fun hasPendingCaret(): Boolean = pendingCaret != null

    /** 清掉待落位光标（面板销毁时调用）。 */
    fun clearPendingCaret() {
        pendingCaret = null
    }

    /**
     * 取本次渲染应该用的光标位置。
     *
     * 规则：
     *  1. 有待落位光标且文本与之匹配 → 用待落位的（这是"刚点了候选"那一刻）；
     *  2. 文本非空但光标取到 ≤0 → 按末尾处理（`setText` 之后那个瞬间的正常状态）；
     *  3. 其余情况用真实光标，并夹在文本范围内。
     */
    fun resolveCaret(text: String, selection: Int): Int {
        val pending = pendingCaret
        if (pending != null && pending.first == text) {
            pendingCaret = null
            return pending.second.coerceIn(0, text.length)
        }
        return if (selection <= 0 && text.isNotEmpty()) text.length
        else selection.coerceIn(0, text.length)
    }

    /**
     * 把候选插入到文本里，替换掉 [Result.replaceStart]..[Result.replaceEnd] 这一段。
     *
     * 空格处理是这里最容易出问题的地方，规则定死如下：
     *  * 插入后**保证恰好一个空格**结尾（光标右侧本来就有空格时不重复补，
     *    避免出现两个空格把参数序号推偏）；
     *  * 插入的是"最后一个参数"（后面没有内容）时也补空格 —— 玩家接着打字就能
     *    直接接上，不用自己去点空格键。用户反馈过"点补全没自动加空格"，
     *    这条就是对着那个反馈写死的。
     *
     * @param appendSpace 是否在末尾补空格（默认 true；插入 JSON 这类整段值时也无害）
     * @return 新文本与新的光标位置
     */
    fun apply(
        input: String,
        result: Result,
        item: Item,
        appendSpace: Boolean = true
    ): Pair<String, Int> {
        val spanEnd = result.replaceEnd.coerceIn(0, input.length)
        // `appendAtCaret` 的候选（选择器里的 `,` / `]`）永远追加在区间**末尾**，
        // 绝不覆盖已写好的值（详见 Item.appendAtCaret 的说明）。
        val start = if (item.appendAtCaret) spanEnd
        else result.replaceStart.coerceIn(0, spanEnd)
        val end = spanEnd
        // 同理：追加型候选前面不该再塞一个空格（`@s[type=agent ,` 是错的）。
        val prefix = if (item.appendAtCaret) "" else result.prefix
        val tail = input.substring(end)
        // 后面紧跟着空格的，就不再多补一个。
        //
        // ★ 紧跟 `[` / `]` 时也不能补 —— 那是**同一个选择器 token 的延续**。
        //   实测：`/give @[]` 点 `@s` 曾补成 `/give @s []`，
        //   而正确形态是 `/give @s[]`（中间多一个空格，Minecraft 会当成
        //   "选择器 `@s` + 下一个参数 `[]`"，整条命令作废）。
        val tailIsSelectorBracket = tail.startsWith("[") || tail.startsWith("]")
        var suffix = if (appendSpace && !tail.startsWith(" ") && !tailIsSelectorBracket) " " else ""

        // ⚠️ 「点了一个**什么都没替换掉**的候选」也要补空格。
        //
        // 场景：`/give` 已经是一条完整命令，引擎把 token 交给 completeCommandName，
        // 候选列表里仍然包含 `give` 自己（按 keyword.startsWith(typed) 筛出来的）。
        // 点它时 replaceStart == replaceEnd（没有要替换的文本），
        // 下面那条路判不出"该补空格"，结果停在 `/give` ——
        // 玩家接着打字会拼成 `/give@s`，命令直接废掉。
        //
        // 判定条件：**没替换任何文本**、光标就在输入末尾、而且输入正好以这个值为结尾。
        if (suffix.isEmpty() && appendSpace && start == end && end == input.length &&
            input.endsWith(item.value)
        ) {
            suffix = " "
        }

        val merged = input.substring(0, start) + prefix + item.value + suffix + tail
        // JSON 之类的候选会指定光标落点（例如停在 `[]` 中间），
        // 这时不能把光标直接放到末尾，否则玩家还得手动挪回去。
        val lead = prefix.length
        val cursor = if (item.caretOffset >= 0) {
            (start + lead + item.caretOffset).coerceIn(start, start + lead + item.value.length)
        } else {
            start + lead + item.value.length + suffix.length
        }
        // 记下期望落点：TextWatcher 里读不到真光标，只能靠它。
        pendingCaret = merged to cursor
        return merged to cursor
    }

    /**
     * 判断这段文本是不是一个**已经写完**的选择器：`@s`、`@e[type=zombie]`、`@e[]`。
     *
     * 只有这种状态才该给 `[` / `空格` 这两个结构候选 ——
     * `@`（刚打一半）时给它们会拼出 `@[` 这种半截东西。
     */
    private fun isCompleteSelector(text: String): Boolean {
        if (!text.startsWith("@")) return false
        val m = SELECTOR_PATTERN.matchEntire(text) ?: return false
        val inner = m.groupValues.getOrNull(2).orEmpty()
        // 带方括号时必须已经闭合，否则还在写参数，让 SelectorCompletion 接手
        return inner.isEmpty() || text.endsWith("]")
    }

    private val SELECTOR_PATTERN = Regex("(@[a-zA-Z_]+)(?:\\[([^]]*)\\])?")
}
