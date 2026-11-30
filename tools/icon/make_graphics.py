"""Genera el gráfico de funciones (1024x500) y el banner de TV (1280x720) a partir de icono_512.png.

Uso:  python tools/icon/make_graphics.py store-assets
"""
import os
import sys

from PIL import Image, ImageDraw, ImageFilter, ImageFont


def gradient(w, h):
    stops = [(0.0, (0x6E, 0xC1, 0xF8)), (0.5, (0xA6, 0xA6, 0xF6)), (1.0, (0xF7, 0x9A, 0xD0))]
    img = Image.new('RGB', (w, h))
    px = img.load()
    for y in range(h):
        for x in range(w):
            t = (x / w) * 0.6 + (y / h) * 0.4
            for (a, ca), (b, cb) in zip(stops, stops[1:]):
                if a <= t <= b:
                    k = (t - a) / (b - a)
                    px[x, y] = tuple(int(ca[i] + (cb[i] - ca[i]) * k) for i in range(3))
                    break
    return img


def font(size):
    for name in ('segoeuisb.ttf', 'seguisb.ttf', 'segoeui.ttf', 'arial.ttf'):
        try:
            return ImageFont.truetype(name, size)
        except OSError:
            continue
    return ImageFont.load_default()


def compose(w, h, icon_path, title, subtitle):
    bg = gradient(w, h)
    icon = Image.open(icon_path).convert('RGBA')
    s = int(h * 0.66)
    icon = icon.resize((s, s), Image.LANCZOS)
    # Esquinas redondeadas del ícono y sombra suave.
    mask = Image.new('L', (s, s), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, s, s), radius=int(s * 0.22), fill=255)
    x, y = int(w * 0.07), (h - s) // 2
    shadow = Image.new('RGBA', (w, h), (0, 0, 0, 0))
    ImageDraw.Draw(shadow).rounded_rectangle((x, y + 10, x + s, y + s + 10), radius=int(s * 0.22), fill=(60, 40, 120, 90))
    shadow = shadow.filter(ImageFilter.GaussianBlur(18))
    bg = Image.alpha_composite(bg.convert('RGBA'), shadow)
    bg.paste(icon, (x, y), mask)

    d = ImageDraw.Draw(bg)
    tx = x + s + int(w * 0.06)
    size = int(h * 0.19)
    while d.textlength(title, font=font(size)) > w - tx - int(w * 0.06):
        size -= 2
    ft = font(size)
    fs = font(int(h * 0.075))
    th = d.textbbox((0, 0), title, font=ft)[3]
    sh = d.textbbox((0, 0), subtitle, font=fs)[3]
    ty = (h - th - sh - int(h * 0.05)) // 2
    d.text((tx, ty), title, font=ft, fill=(255, 255, 255))
    d.text((tx + 4, ty + th + int(h * 0.05)), subtitle, font=fs, fill=(255, 255, 255, 230))
    return bg.convert('RGB')


def main(out):
    icon = os.path.join(out, 'icono_512.png')
    compose(1024, 500, icon, 'AeroLaunch', 'Tu TV, simple y liviana').save(os.path.join(out, 'grafico_funciones_1024x500.png'))
    compose(1280, 720, icon, 'AeroLaunch', 'Launcher para Android TV').save(os.path.join(out, 'banner_tv_1280x720.png'))
    print('ok')


if __name__ == '__main__':
    main(sys.argv[1] if len(sys.argv) > 1 else 'store-assets')
