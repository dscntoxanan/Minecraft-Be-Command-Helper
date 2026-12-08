import io, sys
sys.stdout.reconfigure(encoding="utf-8")
p = r"D:\Agent\Deepseek\CommandAssistant\tools\commands\commands.data.mjs"
src = io.open(p, encoding="utf-8").read()
bad = "  trigger: '触发器 / 玩家自触发',  scoreboard: '计分板 / 记分板',"
good = "  trigger: '触发器 / 玩家自触发',\n  scoreboard: '计分板 / 记分板',"
assert bad in src, "pattern not found"
src = src.replace(bad, good, 1)
io.open(p, "w", encoding="utf-8", newline="\n").write(src)
print("fixed")
