package ca.xanan.top.json

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 目标选择器 `[]` 语法的补全测试。
 *
 * 场景照玩家真实输入走：
 * ```
 * /give @e[             → 22 个基岩版参数（中文可搜）
 * /give @e[type=        → 实体词表（僵尸 / 苦力怕 …）
 * /give @e[m=           → 游戏模式
 * ```
 *
 * 参数名严格照 <https://minecraft.wiki/w/Target_selectors> 的**基岩版**那一列。
 */
class SelectorLibraryTest {

    private fun complete(input: String, cursor: Int = input.length) =
        CommandCompletion.complete(input, cursor)

    // ── 参数库本身 ──────────────────────────────────────────────────────────

    @Test
    fun `参数都有中文名与示例`() {
        assertTrue("参数太少：${SelectorLibrary.arguments.size}", SelectorLibrary.arguments.size >= 20)
        SelectorLibrary.arguments.forEach { a ->
            assertTrue("${a.name} 没有中文名", a.cn.isNotBlank() && a.cn != a.name)
            assertTrue("${a.name} 没有说明", a.detail.isNotBlank())
            assertTrue("${a.name} 没有示例", a.example.isNotBlank())
            // 示例必须是 `名字=值` 形式，且名字对得上
            assertTrue("${a.name} 的示例不对：${a.example}", a.example.startsWith("${a.name}="))
        }
    }

    @Test
    fun `参数名不重复`() {
        val seen = HashSet<String>()
        SelectorLibrary.arguments.forEach {
            assertTrue("参数名重复：${it.name}", seen.add(it.name))
        }
    }

    @Test
    fun `只收基岩版的参数名`() {
        // Wiki 明确标了 [BE only] 的缩写写法；Java 版的写法写进基岩版命令不会报错，
        // 但**一个实体也选不中**，所以必须用缩写。
        listOf("r", "rm", "rx", "rxm", "ry", "rym", "l", "lm", "m", "c").forEach { name ->
            assertNotNull("缺少基岩版参数 $name", SelectorLibrary.find(name))
        }
        // Java 专有的参数名不该出现
        listOf("distance", "x_rotation", "y_rotation", "level", "gamemode", "limit", "sort", "team", "nbt")
            .forEach { name ->
                assertNull("这是 Java 版参数，基岩版用不了：$name", SelectorLibrary.find(name))
            }
    }

    @Test
    fun `基岩版独有的参数都在`() {
        listOf("family", "hasitem", "haspermission", "has_property").forEach { name ->
            assertNotNull("缺少基岩版独有参数 $name", SelectorLibrary.find(name))
        }
    }

    @Test
    fun `按中文能搜到参数`() {
        assertTrue(SelectorLibrary.search("距离").any { it.name == "r" || it.name == "rm" })
        assertTrue(SelectorLibrary.search("标签").any { it.name == "tag" })
        assertTrue(SelectorLibrary.search("游戏模式").any { it.name == "m" })
        assertTrue(SelectorLibrary.search("分数").any { it.name == "scores" })
        assertTrue(SelectorLibrary.search("族").any { it.name == "family" })
    }

    // ── 上下文识别 ──────────────────────────────────────────────────────────

    @Test
    fun `能识别光标在选择器方括号里`() {
        val ctx = SelectorCompletion.analyze("/give @e[")
        assertNotNull("应识别为选择器上下文", ctx)
        assertEquals("@e", ctx!!.variable)
        assertTrue("刚打完 [ 应期待参数名", ctx.expectingArgument)

        val typed = SelectorCompletion.analyze("/give @e[r=10,")
        assertNotNull(typed)
        assertTrue(typed!!.expectingArgument)

        val inValue = SelectorCompletion.analyze("/give @e[type=zom")
        assertNotNull(inValue)
        assertEquals("type", inValue!!.argumentName)
        assertTrue(inValue.hasValue)
    }

    @Test
    fun `一条命令里有多个选择器时后面的也能识别`() {
        // 站长报的「目标选择器有 bug」：`/give @s[` 单独能补，
        // 但放进 execute 后面（前面已经有一个 @e）就补不出来。
        // 根因是 analyze() 用 find() 只取**第一个** `@xxx`，
        // 于是判定「[ 后面还跟着一大段文字」→ 当成不在选择器里。
        val two = SelectorCompletion.analyze("/execute as @e[type=zombie] at @s run give @s[")
        assertNotNull("第二个选择器也应被识别", two)
        assertEquals("@s", two!!.variable)
        assertTrue(two.expectingArgument)

        // 中间那个选择器本身也要识别
        val middle = SelectorCompletion.analyze("/execute as @e[")
        assertNotNull(middle)
        assertEquals("@e", middle!!.variable)

        // 三个选择器，最后那个
        val three = SelectorCompletion.analyze(
            "/execute as @a[tag=x] at @s run tellraw @p[",
        )
        assertNotNull(three)
        assertEquals("@p", three!!.variable)
    }

    @Test
    fun `不在选择器里时不误判`() {
        assertNull(SelectorCompletion.analyze("/give @s diamond_sword"))
        assertNull(SelectorCompletion.analyze("/titleraw @a title"))
        // JSON 数组里的方括号不该被当成选择器
        assertNull(SelectorCompletion.analyze("/titleraw @a title {\"rawtext\":["))
    }

    @Test
    fun `嵌套花括号不影响参数切分`() {
        // scores={...} 里的花括号不能让"最后一个逗号"判断出错
        val ctx = SelectorCompletion.analyze("/give @e[scores={\"a\"=1},r=1")
        assertNotNull(ctx)
        assertEquals("r", ctx!!.argumentName)
    }

    // ── 候选 ────────────────────────────────────────────────────────────────

    @Test
    fun `打方括号后给参数候选`() {
        val items = complete("/give @e[").items
        assertTrue("应给参数候选", items.size >= 20)
        val labels = items.map { it.value }
        listOf("type=", "name=", "tag=", "r=", "rm=", "m=", "family=", "hasitem=").forEach { expected ->
            assertTrue("缺少参数候选 $expected：$labels", labels.contains(expected))
        }
    }

    @Test
    fun `参数候选显示中文并能按中文搜`() {
        val items = complete("/give @e[").items
        val type = items.first { it.value == "type=" }
        assertTrue("应显示中文名：${type.label}", type.label.contains("类型"))

        // 按中文过滤
        val byCn = complete("/give @e[类型").items.map { it.value }
        assertTrue("搜「类型」应命中 type=：$byCn", byCn.contains("type="))
    }

    @Test
    fun `插入参数后光标落在等号后面`() {
        val items = complete("/give @e[").items
        val type = items.first { it.value == "type=" }
        assertEquals("type=".length, type.caretOffset)
    }

    @Test
    fun `type 的值给实体词表`() {
        val items = complete("/give @e[type=").items
        assertTrue("应给实体候选", items.size > 50)
        assertTrue("应有僵尸", items.any { it.value == "zombie" })
        assertTrue("应有苦力怕", items.any { it.value == "creeper" })
        // 显示中文名
        val zombie = items.first { it.value == "zombie" }
        assertTrue("应显示中文名：${zombie.label}", zombie.label.any { it.code > 0x2E80 })
        // 按中文过滤
        assertTrue(
            "搜「苦力怕」应命中 creeper",
            complete("/give @e[type=苦力怕").items.any { it.value == "creeper" },
        )
    }

    @Test
    fun `m 的值给游戏模式`() {
        val items = complete("/give @e[m=").items.map { it.value }
        listOf("survival", "creative", "adventure", "spectator").forEach {
            assertTrue("缺少游戏模式 $it：$items", items.contains(it))
        }
    }

    @Test
    fun `family 的值来自官方实体包且覆盖完整`() {
        // 数据源：Mojang 官方 behavior_pack/entities/*.json 的 minecraft:type_family。
        // Wiki 只举了几个例子，真正的清单有一百多个；只写那 10 个会让玩家
        // "知道要写 family 却找不到能用的值"。
        assertTrue("族太少：${SelectorLibrary.families.size}", SelectorLibrary.families.size >= 100)

        val ids = SelectorLibrary.families.map { it.first }
        // 常用大类
        listOf("mob", "monster", "undead", "inanimate", "animal", "arthropod", "illager")
            .forEach { assertTrue("缺少族 $it：$ids", ids.contains(it)) }
        // 具体生物族
        listOf("creeper", "zombie", "skeleton", "spider", "enderman", "slime", "wither", "dragon")
            .forEach { assertTrue("缺少族 $it", ids.contains(it)) }

        // 全部都要有中文名（生成器保证）
        val noCn = SelectorLibrary.families.filter { it.second.isBlank() || it.second == it.first }
        assertTrue("这些族没有中文名：${noCn.map { it.first }}", noCn.isEmpty())
    }

    @Test
    fun `family 的值能给候选并按中文搜`() {
        val items = complete("/give @e[family=").items.map { it.value }
        assertTrue("应有 monster：$items", items.contains("monster"))
        assertTrue("应有 undead：$items", items.contains("undead"))

        // 按中文搜
        assertTrue(
            "搜「亡灵」应命中 undead",
            complete("/give @e[family=亡灵").items.any { it.value == "undead" },
        )
    }

    @Test
    fun `叹号取反时候选也跟着带叹号`() {
        // Wiki：type=!creeper / family=!monster 都合法。
        // 没有这一步的话，选了 creeper 会把"排除"变成"只选"，语义正好相反。
        val typeNeg = complete("/give @e[type=!").items
            // `,` 与 `]` 是结构候选（appendAtCaret），本来就不带叹号 —— 先剔掉
            .filterNot { it.value == "," || it.value == "]" }
        assertTrue("应给取反候选", typeNeg.isNotEmpty())
        assertTrue("插入值应带叹号：${typeNeg.take(3).map { it.value }}", typeNeg.all { it.value.startsWith("!") })
        // ⚠️ 显示名也要带叹号：面板唯一显示英文的位置（detail）被"实体类型"占着，
        // 只把叹号放进 value 的话玩家在界面上根本看不到它（实测踩过）。
        assertTrue("显示名也要带叹号：${typeNeg.take(3).map { it.label }}", typeNeg.all { it.label.startsWith("!") })

        val familyNeg = complete("/give @e[family=!m").items
            .filterNot { it.value == "," || it.value == "]" }
        assertTrue("应给 !monster：${familyNeg.map { it.value }}", familyNeg.any { it.value == "!monster" })
        assertTrue("不该给不带叹号的 monster", familyNeg.none { it.value == "monster" })
        assertTrue(
            "显示名应带叹号：${familyNeg.map { it.label }}",
            familyNeg.all { it.label.startsWith("!") },
        )

        // 不加叹号时不该带
        val plain = complete("/give @e[type=").items
        assertTrue("不该带叹号", plain.none { it.value.startsWith("!") || it.label.startsWith("!") })
    }

    @Test
    fun `写完一个参数后继续给参数并自动补逗号`() {
        val values = complete("/give @e[r=10,").items.map { it.value }
        assertTrue("应继续给参数：$values", values.isNotEmpty())
        assertTrue("应给参数名形式：$values", values.all { it.endsWith("=") })
        // 已经用过的 r 不该再推荐
        assertTrue("不该重复推荐 r：$values", values.none { it == "r=" })
        // 但 rm 与 r 是不同参数，可以并存
        assertTrue("应能继续选 rm：$values", values.contains("rm="))
    }

    @Test
    fun `没有可给的值时不给候选而不是乱给`() {
        // x= 是自由坐标值，列一排候选反而误导
        val items = complete("/give @e[x=").items
        assertTrue("坐标不该给候选：${items.map { it.value }}", items.isEmpty())
    }

    @Test
    fun `type 的值覆盖官方客户端实体清单补进来的那几个`() {
        // 核对方法：把官方 `resource_pack/entity`（180 个文件，去掉版本后缀与渲染用定义
        // 后 126 个）与语言文件的 `entity.*.name`（138 个）比对 ——
        // 语言文件是更全的超集，只多出下面这几个。
        // 见 tools/suggest/audit-entity-types.mjs。
        val ids = Suggest.entities.map { it.id }
        listOf("trial_spawner", "ender_eye", "experience_bottle", "experience_orb")
            .forEach { assertTrue("缺少实体类型 $it", ids.contains(it)) }

        // 常见实体类型一个都不能少（type= 最常用的就是这些）
        listOf(
            "zombie", "zombie_villager", "creeper", "skeleton", "wither_skeleton",
            "player", "item", "xp_orb", "tnt", "armor_stand", "painting",
            "lightning_bolt", "arrow", "snowball", "boat", "minecart",
            "area_effect_cloud", "falling_block", "evocation_fang",
        ).forEach { assertTrue("缺少实体类型 $it", ids.contains(it)) }

        assertTrue("实体类型太少：${ids.size}", ids.size >= 140)

        // 这几个必须在候选里真的出得来
        val items = complete("/give @e[type=").items.map { it.value }
        assertTrue("试炼刷怪笼应可补全", items.contains("trial_spawner"))
    }

    @Test
    fun `给命令的玩法没被破坏`() {
        // 普通参数的补全要照旧（选择器分支不能抢走）。
        // ⚠️ 先收窄再断言：物品表 550+ 条，候选截断到 150 条后
        //    `diamond_sword` 不在第一屏里（按字母序排在更靠后）。
        val items = complete("/give @s diamond_sw").items
        assertTrue("物品候选应还在", items.any { it.value == "diamond_sword" })
    }

    // ── 替换区间：点候选不能吃掉前面已经打好的内容 ──────────────────────────

    /** 点候选后的完整结果（含 apply 补的空格）。 */
    private fun pick(input: String, value: String): String {
        val result = complete(input)
        val item = result.items.firstOrNull { it.value == value }
        assertNotNull("`$input` 的候选里没有 `$value`，实际有：${result.items.map { it.value }}", item)
        // 与真实 UI 一致：`CompletionPanel` 传的是 `appendSpace = !item.noSpace`。
        // 少了这一步，`, ` 这种显式 noSpace 的候选会被多补一个空格。
        return CommandCompletion.apply(input, result, item!!, appendSpace = !item.noSpace).first
    }

    @Test
    fun `在方括号里补值不会吃掉选择器本体`() {
        // 站长报的原样场景：`/give @s[type=` 点 player 曾变成 `/give player[type=`，
        // 因为替换区间被截到 `[` 之前（正好是 `@s`）。
        val merged = pick("/give @s[type=", "player")
        assertTrue("@s 被吃掉了：$merged", merged.startsWith("/give @s[type=player"))
    }

    @Test
    fun `方括号后直接补参数名不会吃掉选择器本体`() {
        // 站长报的「参数补全也有目标选择器的bug」：`/give @s[` 点 `type` 曾变成
        // `/give type[` —— 因为光标紧跟 `[` 时三种情况被混成了一样，替换区间被截到 `[` 之前。
        // 对照面（`@[]` 光标在 `]` 后点 `@e` 应换成 `@e[]`）由
        // `CommandCompletionTest.已经打了左方括号时点选择器不会吃掉它` 覆盖。
        val merged = pick("/give @s[", "type=")
        assertTrue("@s 被吃掉了：$merged", merged.startsWith("/give @s[type="))
        assertTrue("方括号丢了：$merged", merged.contains('['))
    }

    @Test
    fun `改成其他选择器时方括号紧贴不加空格`() {
        // 回归：`/give @[]` 点 `@s` 曾补成 `/give @s []`。
        // 中间那个空格会让 Minecraft 把 `[]` 当成下一个参数，整条命令作废。
        val merged = pick("/give @[]", "@s")
        assertTrue("不该有空格：$merged", merged.startsWith("/give @s[]"))
    }

    @Test
    fun `在方括号里补值只替换等号右边的半截`() {
        val merged = pick("/give @s[type=zom", "zombie")
        assertTrue("旧值没被替换干净：$merged", merged.startsWith("/give @s[type=zombie"))
        assertTrue("残留了 zom：$merged", !merged.startsWith("/give @s[type=zomzombie"))
    }

    @Test
    fun `已经有别的参数时补值只动最后一段`() {
        // `@s[type=zombie,family=` 光标在 family= 后面，替换区间必须是 `family=` 之后，
        // 不能碰前面的 `type=zombie`。
        val merged = pick("/give @s[type=zombie,family=", "monster")
        assertTrue("前面的 type=zombie 被吃掉了：$merged", merged.startsWith("/give @s[type=zombie,family=monster"))
    }

    @Test
    fun `补参数名时替换的是名字本身`() {
        // 还没打等号 → 补的是键，替换 `ty`，不能把 `@s[` 一起换掉。
        // 键候选自带等号（`type=`），点完正好接着填值。
        val merged = pick("/give @s[ty", "type=")
        assertTrue("键没补对：$merged", merged.startsWith("/give @s[type="))
        assertTrue("选择器本体被吃掉了：$merged", merged.contains("@s["))
    }

    // ── 结构候选：` , ` 与 ` ] ` ────────────────────────────────────────────

    @Test
    fun `一个参数写完就给逗号和方括号`() {
        val values = complete("/give @s[type=agent").items.map { it.value }
        assertTrue("没给逗号：$values", "," in values)
        assertTrue("没给方括号：$values", "]" in values)
        // 结构候选要排在最前面，否则实体词表一长就被截断了
        assertEquals("结构候选没排在最前：$values", ",", values.first())
    }

    @Test
    fun `值还没写时不给方括号`() {
        // `@s[type=` 是"还没填值"，这时给 `]` 会拼出 `@s[type=]` 这种非法选择器
        val values = complete("/give @s[type=").items.map { it.value }
        assertTrue("不该给方括号：$values", "]" !in values)
        assertTrue("不该给逗号：$values", "," !in values)
    }

    @Test
    fun `逗号补完能接着挑下一个参数`() {
        val merged = pick("/give @s[type=agent", ",")
        assertEquals("/give @s[type=agent,", merged)
        // 逗号之后就该给参数名了（且已用过的 type 不再出现）
        val next = complete(merged).items.map { it.value }
        assertTrue("逗号后没给参数名：$next", next.any { it.endsWith("=") })
        assertTrue("已用过的 type 又出现了：$next", "type=" !in next)
    }

    @Test
    fun `方括号补完能回到命令的下一个参数`() {
        val merged = pick("/give @s[type=agent", "]")
        // 补空格是为了让 `]` 和后面的参数分开
        assertEquals("/give @s[type=agent] ", merged)
        // 选择器已闭合，不该再按"选择器里"出候选
        val after = complete(merged)
        assertTrue(
            "方括号闭合后还在给选择器参数：${after.items.map { it.value }}",
            after.items.none { it.value == "name=" } || after.currentParamIndex != 0,
        )
    }

    @Test
    fun `选择器写完就给方括号和空格`() {
        val values = complete("/give @s").items.map { it.value }
        assertTrue("没给方括号：$values", "[" in values)
        assertTrue("没给空格：$values", " " in values)
        assertEquals("方括号没排最前：$values", "[", values.first())
    }

    @Test
    fun `还没打选择器变量时不给方括号和空格`() {
        // `@` 刚打一半，这时给 `[` 会拼出 `@[` 这种半截东西
        val values = complete("/give @").items.map { it.value }
        assertTrue("不该给方括号：$values", "[" !in values)
        assertTrue("不该给空格：$values", " " !in values)
    }

    @Test
    fun `点方括号能进入参数语法`() {
        val merged = pick("/give @s", "[")
        assertEquals("/give @s[", merged)
        val next = complete(merged).items.map { it.value }
        assertTrue("方括号后没给参数名：$next", next.any { it.endsWith("=") })
    }

    @Test
    fun `点空格能进入命令的下一个参数`() {
        val merged = pick("/give @s", " ")
        assertEquals("/give @s ", merged)
        // 已过选择器，下一个参数是物品 ID
        val next = complete(merged).items.map { it.value }
        assertTrue("空格后没给物品：${next.take(5)}", next.any { it.contains("acacia") || it.contains("stone") || it.contains("apple") })
    }

    @Test
    fun `方括号闭合后给空格不给方括号`() {
        val values = complete("/give @s[type=agent]").items.map { it.value }
        assertTrue("已经闭合了还给方括号：$values", "[" !in values)
        assertTrue("没给空格：$values", " " in values)
    }
}
