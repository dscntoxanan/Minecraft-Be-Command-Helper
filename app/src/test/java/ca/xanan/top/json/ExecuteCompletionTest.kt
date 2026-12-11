package ca.xanan.top.json

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * `execute` 的补全链。
 *
 * 站长报的原始现象：「execute 的子命令 at 后面的选择器不能补全」。
 *
 * 它其实是**两个独立缺陷叠加**：
 *
 * ① 数据层：`execute` 的 `target` 参数挂着 `s: 'entities'`，
 *    生成器把它展开成 142 个实体 ID 塞进 `suggestions`。
 *    而 `suggestionsFor()` 的第一步就是"参数自带候选优先"，
 *    于是永远走不到 `ParamType.SELECTOR` 分支 —— 给的是 `agent`/`zombie`，
 *    `@s`/`@e` 一个都出不来。
 *
 * ② 引擎层：参数下标是**按位置数**的。`execute` 的 params 是"所有子命令
 *    用到的参数并集"（mode/target/x/y/z/block/prefix/command），任何一条具体
 *    写法只用到其中几个，按位置数必然错位：
 *      `/execute positioned ` 的第 1 位被当成 target（给了 @s/@e），实际该填 x；
 *      `/execute if block ` 整体偏两位；
 *      `/execute run ` 也把第 1 位当成 target。
 *    修法是让补全引擎拿 `CommandSpec.variants` 的模板做逐词对齐，
 *    直接算出"下一个该填谁"。
 *
 * 本文件把整条链锁住 —— 任何一条回退都会在这里红。
 */
class ExecuteCompletionTest {

    private fun items(input: String) = CommandCompletion.complete(input).items

    private fun values(input: String) = items(input).map { it.value }

    private fun idx(input: String) = CommandCompletion.complete(input).currentParamIndex

    // ── ① 目标参数必须是选择器 ────────────────────────────────────────────

    @Test
    fun `at 后面给的是选择器而不是实体 ID`() {
        val v = values("/execute at ")
        assertTrue("应给出 @s，实际：$v", v.contains("@s"))
        assertTrue("应给出 @e，实际：$v", v.contains("@e"))
        assertTrue("应给出 @a，实际：$v", v.contains("@a"))
        // 实体 ID 不该出现在选择器参数里
        assertTrue("不该出现实体 ID agent，实际：$v", !v.contains("agent"))
    }

    @Test
    fun `as 与 if entity 后面同样是选择器`() {
        listOf("/execute as ", "/execute if entity ", "/execute unless entity ").forEach { input ->
            val v = values(input)
            assertTrue("$input 应给出 @s，实际：$v", v.contains("@s"))
        }
    }

    // ── ② 参数下标必须按模板走 ────────────────────────────────────────────

    @Test
    fun `positioned 后面给坐标候选`() {
        assertEquals("positioned 之后该填 x", 2, idx("/execute positioned "))
        val v = values("/execute positioned ")
        assertTrue("坐标参数不该给选择器，实际：$v", !v.contains("@s"))
        // 整组写法点一下就把 x y z 填完（插入文本自带空格）
        assertTrue("应给出 `~ ~ ~`，实际：$v", v.contains("~ ~ ~"))
        assertTrue("应给出脚下一格，实际：$v", v.contains("~ ~-1 ~"))
        assertTrue("应给出朝向坐标，实际：$v", v.contains("^ ^ ^"))
        assertTrue("应给出朝向前一格，实际：$v", v.contains("^ ^ ^1"))
    }

    @Test
    fun `if block 后面也是坐标候选`() {
        assertEquals(2, idx("/execute if block "))
        val v = values("/execute if block ")
        assertTrue("应给出 `~ ~ ~`，实际：$v", v.contains("~ ~ ~"))
    }

    @Test
    fun `坐标不写空格也不崩（~~~）`() {
        // `~~~` 分词后是一个词，只占 X —— 不报错是硬要求，能继续补 Y 就算通过。
        val r = CommandCompletion.complete("/execute positioned ~~~ ")
        assertEquals(CommandCompletion.Stage.ARGUMENT, r.stage)
        assertTrue("~~~ 之后应继续给 Y 的候选，实际：${r.items.map { it.value }}",
            r.items.any { it.value.contains("~") })
    }

    @Test
    fun `run 后面给的是全库命令候选`() {
        // 1.19.70 起 run 后面跟的是**另一条完整命令**，所以这里不再是「execute 的第 8 个参数」，
        // 而是回到命令名阶段 —— 且候选要是全库关键字（点一个就进那条命令的参数）。
        val r = CommandCompletion.complete("/execute run ")
        assertEquals(CommandCompletion.Stage.COMMAND_NAME, r.stage)
        val v = r.items.map { it.value }
        assertTrue("应给出 give，实际：${v.take(8)}", v.contains("give"))
        assertTrue("应给出 say，实际：${v.take(8)}", v.contains("say"))
        assertTrue("命令候选不该只有几条，实际 ${v.size} 条", v.size >= 90)
    }

    @Test
    fun `run 之后的命令参数按那条命令补全`() {
        // `execute run give ` → 该给 give 的 target（选择器），
        // 而不是 execute 自己的 x / block / prefix。
        val v = values("/execute run give ")
        assertTrue("应给出 @s（give 的目标），实际：$v", v.contains("@s"))
        assertTrue("不该出现坐标 ~，实际：$v", !v.contains("~"))
    }

    @Test
    fun `run 之后打了一半也能接着补全`() {
        // 字母过滤走的是命令名阶段的既有逻辑：`gi` → give
        val v = values("/execute run gi")
        assertTrue("应只剩 give，实际：$v", v.contains("give"))
    }

    @Test
    fun `坐标填完给 run`() {
        // words = [positioned, ~, ~, ~] 正好消耗完 `positioned {x} {y} {z}`，
        // 下一个段是字面量 `run` → 走 Step.Literal，给的是候选而不是参数下标。
        assertEquals(listOf("run"), values("/execute positioned ~ ~ ~ "))
    }

    @Test
    fun `as_at 这种两段式也能对齐`() {
        // `execute as {target} at @s run {command}` —— 打完 as + 目标后，
        // 下一步既可能是 `at`（走 as_at）也可能是 `run`（走 as）。
        val v = values("/execute as @e ")
        assertTrue("应给出 run，实际：$v", v.contains("run"))
        assertTrue("应给出 at，实际：$v", v.contains("at"))
    }

    @Test
    fun `at 加目标之后直接给 run`() {
        val v = values("/execute at @e ")
        assertEquals("应只有 run 一个候选，实际：$v", listOf("run"), v)
    }

    // ── ③ mode 的插入文本必须是合法游戏语法 ──────────────────────────────

    @Test
    fun `mode 候选插入的是游戏语法不是内部键`() {
        val v = values("/execute ")
        // ★ 顺序按 2026-12-11 验收结论调整：`as`/`at` 是最高频的两个，排最前；
        //   `run`（`execute run X` 等价于 `X`，等于"什么都不改"）挪到倒数第二。
        assertTrue("第一项应是 as，实际：$v", v.firstOrNull() == "as")
        assertTrue("run 不该排在第一项，实际：$v", v.firstOrNull() != "run")
        // 「直接执行」这一档必须仍然存在，否则玩家只能手敲 /execute run
        assertTrue("应仍给出 run，实际：$v", v.contains("run"))
        assertTrue("应有 at，实际：$v", v.contains("at"))
        assertTrue("应有 positioned，实际：$v", v.contains("positioned"))
        // 内部键 if_block 打进命令是无效的，必须展开成 `if block`
        assertTrue("应给出 if block，实际：$v", v.contains("if block"))
        assertTrue("不该给出 if_block，实际：$v", !v.contains("if_block"))
        assertTrue("应给出 if entity，实际：$v", v.contains("if entity"))
        assertTrue("不该给出 if_entity，实际：$v", !v.contains("if_entity"))
        // as_at 不是一个词，它代表 `as <目标> at @s` 整个前缀
        assertTrue("应给出 as @s at @s，实际：$v", v.contains("as @s at @s"))
        assertTrue("不该给出裸 as_at，实际：$v", !v.contains("as_at"))
    }

    @Test
    fun `命令库里的 choices 仍保留内部键供生成用`() {
        // suggestions（插入文本）改了，但 choices（build 挑模板用）不能动，
        // 否则 build("execute", "mode" to "if_block") 会失效。
        val mode = CommandLibrary.all.first { it.keyword == "execute" }
            .params.first { it.key == "mode" }
        assertNotNull(mode.choices)
        assertTrue("choices 应保留 if_block", mode.choices.contains("if_block"))
        assertTrue("suggestions 应是 if block", mode.suggestions.contains("if block"))
    }

    // ── ④ 生成结果仍然正确（插入文本改动不能影响 build）──────────────────

    @Test
    fun `选完 mode 点出来能拼成合法命令`() {
        val spec = CommandLibrary.all.first { it.keyword == "execute" }
        assertEquals(
            "execute at @e run say hi",
            spec.build(
                mapOf(
                    "mode" to "at", "target" to "@e", "x" to "", "y" to "", "z" to "",
                    "block" to "", "prefix" to "", "command" to "say hi",
                )
            )?.trim()
        )
        assertEquals(
            "execute if block ~ ~ ~ stone run say hi",
            spec.build(
                mapOf(
                    "mode" to "if_block", "target" to "", "x" to "~", "y" to "~", "z" to "~",
                    "block" to "stone", "prefix" to "", "command" to "say hi",
                )
            )?.trim()
        )
    }

    // ── ⑤ if blocks / if score：网易版 3.10 核心库里有这两条 ─────────────
    //    证据：libminecraftpe.so 里存在 execute.ifUnlessBLocks.tooManyBlocks 与
    //    execute.ifUnlessScore.objectiveNotFound 两条消息键。

    @Test
    fun `if blocks 与 if score 都能点到也能生成`() {
        val v = values("/execute ")
        assertTrue("应给出 if blocks，实际：$v", v.contains("if blocks"))
        assertTrue("应给出 if score，实际：$v", v.contains("if score"))

        // 按界面真实用法：先铺一遍参数默认值（defaultValues），再覆盖 mode/command。
        val spec = CommandLibrary.all.first { it.keyword == "execute" }
        val blocks = spec.build(spec.defaultValues() + mapOf("mode" to "if_blocks", "command" to "say ok"))?.trim()
        assertNotNull(blocks)
        assertTrue("没展开成 if blocks：$blocks", blocks!!.contains("if blocks"))
        assertTrue("缺比对模式：$blocks", blocks.contains("all"))
        assertTrue("缺 run：$blocks", blocks.contains("run say ok"))

        val score = spec.build(spec.defaultValues() + mapOf("mode" to "if_score", "command" to "say ok"))?.trim()
        assertNotNull(score)
        assertTrue("没展开成 if score：$score", score!!.contains("if score"))
        assertTrue("缺 matches：$score", score.contains("matches"))
    }

    // ── ⑥ 引擎健壮性（验收提的两条）────────────────────────────────────

    @Test
    fun `目标名叫 run 时不把第一个 run 当分隔符`() {
        // `execute as run run say hi` 里的第一个 run 是 as 的目标，第二个才是分隔符。
        val afterRun = CommandCompletion.complete("/execute as run run ").items.map { it.value }
        assertTrue("应进入 run 之后的命令名补全，实际：$afterRun", afterRun.contains("say"))
    }

    @Test
    fun `连环 execute run 到深度上限就降级不再递归`() {
        // 20 层 `run execute` 远超 MAX_RUN_DEPTH(8)：必须直接降级成命令名补全，
        // 而不是继续往下递归（旧实现会 StackOverflowError）。
        val deep = "/execute " + "run execute ".repeat(20) + "say hi"
        val r = CommandCompletion.complete(deep)
        assertEquals("触发深度闸后应回到命令名补全", CommandCompletion.Stage.COMMAND_NAME, r.stage)

        // 浅层（3 层）仍然要能正常递归进去，补出内层命令名
        val shallow = "/execute run execute run execute run "
        val s = CommandCompletion.complete(shallow)
        assertEquals(CommandCompletion.Stage.COMMAND_NAME, s.stage)
        assertTrue("浅层应给出命令名候选：${s.items.map { it.value }}", s.items.isNotEmpty())
    }
}
