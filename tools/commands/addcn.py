import io, re, sys
sys.stdout.reconfigure(encoding="utf-8")
p = r"D:\Agent\Deepseek\CommandAssistant\tools\commands\commands.data.mjs"
src = io.open(p, encoding="utf-8").read()

adds = """  scoreboard: '计分板 / 记分板',
  time: '时间',
  screenshake: '镜头抖动 / 晃动',
  music: '音乐',
  structure: '结构',
  dialogue: '对话',
  schedule: '计划任务 / 定时',
  bossbar: 'Boss 血条 / 血条',
  permissions: '权限 / 服务器权限',
  recipes: '配方',
  setmovementauthority: '移动校验',
  transferserver: '转服 / 转移服务器',
"""
anchor = "  scoreboard objectives add:"
if anchor in src:
    src = src.replace(anchor, adds + anchor, 1)
    print("inserted before scoreboard objectives add")
else:
    # 退回到在 COMMAND_CN 的 "};" 之前插入
    m = re.search(r"export const COMMAND_CN = \{(.*?)\n\};", src, re.S)
    assert m, "COMMAND_CN not found"
    src = src[:m.end()-3] + adds + src[m.end()-3:]
    print("inserted at end of COMMAND_CN")

io.open(p, "w", encoding="utf-8", newline="\n").write(src)
print("ok")
