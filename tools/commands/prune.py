import io, re, sys
sys.stdout.reconfigure(encoding="utf-8")
p = r"D:\Agent\Deepseek\CommandAssistant\tools\commands\commands.data.mjs"
src = io.open(p, encoding="utf-8").read()
lines = src.split("\n")

def find_block(kw):
    """返回 (start, end) 0-based，包含上方紧邻的注释行。"""
    pat = re.compile(r"^(tpl|variant)\('" + re.escape(kw) + r"'\s*,")
    for i, ln in enumerate(lines):
        if pat.match(ln):
            s = i
            while s > 0 and lines[s-1].startswith("//"):
                s -= 1
            e = i
            depth = 0
            while e < len(lines):
                depth += lines[e].count("(") - lines[e].count(")")
                if depth <= 0 and lines[e].rstrip().endswith(");"):
                    break
                e += 1
            # 吃掉后面的空行
            while e + 1 < len(lines) and lines[e+1].strip() == "":
                e += 1
            return s, e
    return None

def delete_kw(kw):
    global lines
    r = find_block(kw)
    if not r:
        print("  !! not found", kw); return False
    s, e = r
    print(f"  del {kw}: lines {s+1}..{e+1}")
    lines = lines[:s] + lines[e+1:]
    return True

to_delete = ["changesetting", "dedicatedwsserver", "editor-allowlist", "party",
             "project", "reloadpacketlimitconfig", "script", "sendshowstoreoffer",
             "msg", "teleport"]
print("=== 删除 ===")
for kw in to_delete:
    delete_kw(kw)

src = "\n".join(lines)
# 改名
renames = {"permission": "permissions", "recipe": "recipes",
           "set_movement_authority": "setmovementauthority", "transfer": "transferserver"}
print("=== 改名 ===")
for a, b in renames.items():
    n = src.count("'" + a + "'")
    src = src.replace("'" + a + "'", "'" + b + "'")
    print(f"  {a} -> {b}  ({n} 处)")
io.open(p, "w", encoding="utf-8", newline="\n").write(src)
print("done")
