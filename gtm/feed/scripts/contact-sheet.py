# QA 스틸을 릴스별 접촉 시트로 묶는다(qa/sheet-<prefix>.png). 사용: python scripts/contact-sheet.py
import glob, os
from PIL import Image, ImageDraw
os.chdir(os.path.join(os.path.dirname(__file__), "..", "qa"))
for r in ["r1", "r2", "r3", "r4", "r5", "r6", "r7", "r8", "r9"]:
    fs = sorted(f for f in glob.glob(r + "-*-f*.png") if "teaser" not in f)
    if not fs:
        continue
    ims = [Image.open(f).convert("RGB") for f in fs]
    w, h = ims[0].size
    cols = 5
    rows = (len(ims) + cols - 1) // cols
    sheet = Image.new("RGB", (w * cols, h * rows), "white")
    d = ImageDraw.Draw(sheet)
    for i, (f, im) in enumerate(zip(fs, ims)):
        x, y = (i % cols) * w, (i // cols) * h
        sheet.paste(im, (x, y))
        d.rectangle([x, y, x + 90, y + 28], fill="black")
        d.text((x + 6, y + 6), f.split("-f")[-1][:-4], fill="white")
    sheet.save("sheet-" + r + ".png")
    print(r, len(ims))
