"""Sinh app/src/main/assets/emoji.txt từ emoji-test.txt của Unicode (https://unicode.org/Public/emoji/).

Chỉ lấy emoji "fully-qualified", bỏ biến thể màu da (giữ bản gốc), bỏ nhóm Component.
Dữ liệu emoji của Unicode dùng theo https://www.unicode.org/terms_of_use.html.
Chạy: python tools/emoji_data.py đường-dẫn/emoji-test.txt
"""
import sys

VI = {
    "Smileys & Emotion": "Mặt cười",
    "People & Body": "Người & cử chỉ",
    "Animals & Nature": "Động vật & cây",
    "Food & Drink": "Đồ ăn",
    "Travel & Places": "Đi lại & nơi chốn",
    "Activities": "Hoạt động",
    "Objects": "Đồ vật",
    "Symbols": "Ký hiệu",
    "Flags": "Cờ",
}
SKIN = {chr(c) for c in range(0x1F3FB, 0x1F400)}

src = sys.argv[1]
groups, cur = [], None
toned = []          # emoji có đúng 1 dấu màu da (dùng cho nhấn giữ chọn màu da)
for line in open(src, encoding="utf-8"):
    if line.startswith("# group:"):
        name = line.split(":", 1)[1].strip()
        cur = [] if name in VI else None
        if cur is not None:
            groups.append((VI[name], cur))
        continue
    if cur is None or line.startswith("#") or "; fully-qualified" not in line:
        continue
    e = line.split("#", 1)[1].split()[0]
    if any(ch in SKIN for ch in e):
        if sum(ch in SKIN for ch in e) == 1:
            toned.append(e)
        continue
    cur.append(e)

# gom biến thể màu da theo emoji gốc (gốc có thể có hoặc không có FE0F)
base_set = {e for _, items in groups for e in items}
tones = {}
for v in toned:
    stripped = "".join(ch for ch in v if ch not in SKIN)
    for cand in (stripped, stripped[0] + "\ufe0f" + stripped[1:]):
        if cand in base_set:
            tones.setdefault(cand, []).append(v)
            break
tones = {b: v for b, v in tones.items() if len(v) == 5}

with open("app/src/main/assets/emoji.txt", "w", encoding="utf-8", newline="\n") as f:
    f.write("# Emoji theo nhóm, sinh bởi tools/emoji_data.py từ Unicode emoji-test.txt 15.1\n")
    for name, items in groups:
        f.write(f"@{name}\n{' '.join(items)}\n")
    f.write("# màu da: emoji gốc rồi 5 biến thể (sáng → tối)\n")
    for b, v in tones.items():
        f.write(f"~{b} {' '.join(v)}\n")
print("màu da:", len(tones))
print(", ".join(f"{n}: {len(i)}" for n, i in groups), "| tổng", sum(len(i) for _, i in groups))
