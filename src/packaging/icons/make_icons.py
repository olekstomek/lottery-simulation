"""Draws the app icon and writes it as lotto.png (Linux), lotto.ico (Windows), lotto.icns (macOS)
and the window icon src/main/resources/lotto/ui/icon.png.

Run from this folder: python3 make_icons.py  (needs Pillow and the DejaVu Sans Bold font).
"""
from PIL import Image, ImageDraw, ImageFont

FONT = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"
S = 4096  # drawn 4x larger, then scaled down for smooth edges


def draw():
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    # rounded square background, blue gradient from top to bottom
    grad = Image.new("RGBA", (S, S))
    gd = ImageDraw.Draw(grad)
    for y in range(S):
        t = y / S
        gd.line([(0, y), (S, y)], fill=(int(40 + 10 * t), int(96 - 40 * t), int(186 - 60 * t), 255))
    mask = Image.new("L", (S, S), 0)
    m = int(S * 0.06)
    ImageDraw.Draw(mask).rounded_rectangle([m, m, S - m, S - m], radius=int(S * 0.2), fill=255)
    img.paste(grad, (0, 0), mask)
    # the ball: yellow, with a lighter spot for a 3D look
    c, r = S // 2, int(S * 0.34)
    d.ellipse([c - r, c - r, c + r, c + r], fill=(245, 190, 30, 255))
    hr = int(r * 0.55)
    hx, hy = c - int(r * 0.3), c - int(r * 0.3)
    spot = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    ImageDraw.Draw(spot).ellipse([hx - hr, hy - hr, hx + hr, hy + hr], fill=(255, 235, 140, 110))
    img.alpha_composite(spot)
    # white label with the number
    lr = int(r * 0.62)
    d = ImageDraw.Draw(img)
    d.ellipse([c - lr, c - lr, c + lr, c + lr], fill=(255, 255, 255, 255))
    font = ImageFont.truetype(FONT, int(lr * 1.05))
    d.text((c, c), "49", font=font, fill=(200, 30, 40, 255), anchor="mm")
    return img.resize((1024, 1024), Image.LANCZOS)


if __name__ == "__main__":
    icon = draw()
    icon.resize((512, 512), Image.LANCZOS).save("lotto.png")
    icon.save("lotto.ico", sizes=[(16, 16), (24, 24), (32, 32), (48, 48), (64, 64), (128, 128), (256, 256)])
    icon.save("lotto.icns")
    icon.resize((256, 256), Image.LANCZOS).save("../../main/resources/lotto/ui/icon.png")
