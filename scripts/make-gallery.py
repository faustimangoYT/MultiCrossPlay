"""Builds the store gallery (Modrinth, CurseForge, website) from REAL in-game screenshots.
No generative AI: every pixel comes from the game or from this script's text and shapes."""
from PIL import Image, ImageDraw, ImageFont, ImageFilter
import os

SHOTS = "/home/claude/testsrv/shots-en-26.3"
OUT = "/home/claude/listing/gallery"
os.makedirs(OUT, exist_ok=True)
HEAD = "/usr/share/fonts/truetype/google-fonts/ofl/archivoblack/ArchivoBlack-Regular.ttf"
BODY = "/usr/share/fonts/truetype/google-fonts/ofl/dmsans/DMSans[opsz,wght].ttf"
INK = (12, 12, 12)
GREY = (92, 92, 92)
RED = (226, 30, 36)
W, H = 1920, 1080


def font(path, size, weight=None):
    f = ImageFont.truetype(path, size)
    if weight is not None:
        try:
            f.set_variation_by_axes([14, weight])
        except Exception:
            pass
    return f


def shot(name, box=None):
    im = Image.open(os.path.join(SHOTS, name)).convert("RGB")
    if box:
        im = im.crop(box)
    return im


def framed(canvas, im, x, y, w):
    h = round(im.height * w / im.width)
    im = im.resize((w, h), Image.LANCZOS)
    # soft shadow, then the picture with a fine black frame
    sh = Image.new("RGBA", (w + 80, h + 80), (0, 0, 0, 0))
    ImageDraw.Draw(sh).rounded_rectangle((40, 52, w + 40, h + 52), 18, fill=(0, 0, 0, 70))
    sh = sh.filter(ImageFilter.GaussianBlur(22))
    canvas.paste(sh, (x - 40, y - 40), sh)
    mask = Image.new("L", (w, h), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, w - 1, h - 1), 16, fill=255)
    canvas.paste(im, (x, y), mask)
    ImageDraw.Draw(canvas).rounded_rectangle((x, y, x + w - 1, y + h - 1), 16, outline=INK, width=3)
    return h


def chip(d, x, y, text, f, fill=INK, fg=(255, 255, 255)):
    tw = d.textlength(text, font=f)
    d.rounded_rectangle((x, y, x + tw + 44, y + 58), 29, fill=fill)
    d.text((x + 22, y + 29), text, font=f, fill=fg, anchor="lm")
    return x + tw + 44


def wrap(d, text, f, maxw):
    out = []
    for para in text.split("\n"):
        line = ""
        for word in para.split(" "):
            t = (line + " " + word).strip()
            if d.textlength(t, font=f) <= maxw:
                line = t
            else:
                out.append(line); line = word
        out.append(line)
    return out


def slide(fname, kicker, title, sub, main, second=None, chips=()):
    c = Image.new("RGB", (W, H), (255, 255, 255))
    d = ImageDraw.Draw(c)
    d.rectangle((28, 28, W - 29, H - 29), outline=INK, width=2)
    d.text((96, 96), kicker.upper(), font=font(BODY, 30, 700), fill=RED)
    ft = font(HEAD, 70)
    y = 146
    for line in wrap(d, title, ft, 780):
        d.text((92, y), line, font=ft, fill=INK); y += 88
    fs = font(BODY, 34, 500)
    y += 14
    for line in wrap(d, sub, fs, 760):
        d.text((96, y), line, font=fs, fill=GREY); y += 48
    if chips:
        cx, cy = 96, y + 30
        fc = font(BODY, 27, 700)
        for t in chips:
            w = d.textlength(t, font=fc) + 44
            if cx + w > 900:
                cx, cy = 96, cy + 72
            cx = chip(d, cx, cy, t, fc) + 14
        y = cy + 58
    mh = round(main.height * 880 / main.width)
    framed(c, main, 960, (H - mh) // 2, 880)
    if second is not None:
        sw = 780
        shh = round(second.height * sw / second.width)
        framed(c, second, 96, max(y + 40, H - 90 - shh), sw)
    c.save(os.path.join(OUT, fname))
    print("wrote", fname)


# 1 - featured: the promise
slide("01-play-with-bedrock-friends.png", "Java + Bedrock crossplay · Fabric",
      "Your Bedrock friends join your Java world.",
      "Switch, Xbox, PlayStation, phones and Windows. They install nothing. You install one mod.",
      shot("05-after-bedrock.png"), None,
      ("Open to LAN = done", "Friends tab join", "Free & open source"))
slide("02-one-click-open-to-lan.png", "Step 1 of 1", "Esc → Open to LAN. That's it.",
      "Crossplay starts with your world and stops with it. No server, no port typing, no config files.",
      shot("02-pause-menu.png"), shot("04b-link.png", (0, 420, 1280, 600)))
slide("03-join-from-friends-tab.png", "Worldwide, not just your house", "They see you in their Friends tab.",
      "Link your Xbox account once with a code from Microsoft. Your password never touches the game or the mod.",
      shot("04-after-open-lan.png"), None, ("Link once", "Encrypted sign-in", "Never touches your friend list"))
slide("04-settings-and-world-options.png", "Everything automatic, still yours", "Sensible defaults. Every switch if you want it.",
      "Router ports (UPnP), Bedrock port, Xbox achievements and emote = swap hands. Also in World Options.",
      shot("08-settings.png"), shot("07-world-options-scrolled.png", (0, 300, 1280, 640)))

# 5 - versions
c = Image.new("RGB", (W, H), (255, 255, 255))
d = ImageDraw.Draw(c)
d.rectangle((28, 28, W - 29, H - 29), outline=INK, width=2)
d.text((96, 92), "ALWAYS THE LATEST BEDROCK", font=font(BODY, 30, 700), fill=RED)
d.text((92, 140), "One mod. Every recent Java.", font=font(HEAD, 74), fill=INK)
d.text((96, 250), "Bedrock can't go back a version, so every jar speaks the newest Bedrock.",
       font=font(BODY, 36, 500), fill=GREY)
rows = [("1.21.11", "MultiCrossPlay-1.0.0+mc1.21.11.jar"), ("26.1 – 26.1.2", "MultiCrossPlay-1.0.0+mc26.1.2.jar"),
        ("26.2", "MultiCrossPlay-1.0.0+mc26.2.jar"), ("26.3", "MultiCrossPlay-1.0.0+mc26.3.jar"),
        ("26.4 – 26.4.1", "MultiCrossPlay-1.0.0+mc26.4.jar")]
fv, fj = font(HEAD, 54), font(BODY, 34, 500)
y = 340
for v, j in rows:
    d.line((96, y, W - 96, y), fill=INK, width=2)
    d.text((110, y + 54), "Java " + v, font=fv, fill=INK, anchor="lm")
    d.text((W - 110, y + 54), j, font=fj, fill=GREY, anchor="rm")
    y += 108
d.line((96, y, W - 96, y), fill=INK, width=2)
cx = 96
for t in ("Fabric", "118 languages", "Dedicated servers too", "GPL-3.0"):
    cx = chip(d, cx, H - 120, t, font(BODY, 28, 700)) + 16
c.save(os.path.join(OUT, "05-every-version.png"))
print("wrote 05-every-version.png")
