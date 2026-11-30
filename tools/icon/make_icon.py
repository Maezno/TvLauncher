"""
Genera el ícono de AeroLaunch: una "A" triangular (equilátera y gordita) con estela de cohete, de vidrio esmerilado
blanco semitransparente sobre un degradado celeste → rosa claro, con dispersión de luz
(subsurface scattering) y una estela gaseosa.

Uso:  python tools/icon/make_icon.py <carpeta_salida>
Salida: icon_1024.png (master), icon_512.png (Play), y capas para el ícono adaptativo.
"""
import os
import sys

import cv2
import numpy as np
from PIL import Image

S = 1024            # tamaño final
SS = 4              # supermuestreo para bordes suaves
CELESTE = np.array([126, 205, 245], np.float32) / 255   # #7ECDF5
ROSA = np.array([246, 170, 211], np.float32) / 255      # #F6AAD3


def bezier(p0, p1, p2, p3, n=48):
    t = np.linspace(0, 1, n)[:, None]
    return ((1 - t) ** 3) * p0 + 3 * ((1 - t) ** 2) * t * p1 + 3 * (1 - t) * t * t * p2 + t ** 3 * p3


def rocket_a_mask(size, scale=1.0, cx=512.0, cy=512.0):
    """Silueta de la A-cohete en coordenadas de 1024, escalada alrededor de (cx, cy)."""
    P = np.array
    # A como trazos de punta redonda: dos patas de un triángulo equilátero (lado 600) y un
    # travesaño. Las uniones y extremos redondeados le dan el aspecto suave y liviano.
    apex = P([512.0, 248.0])
    feet = [P([212.0, 768.0]), P([812.0, 768.0])]
    bar_y = 600.0
    bx = 300.0 * (bar_y - apex[1]) / 520.0
    bar = [P([512.0 - bx, bar_y]), P([512.0 + bx, bar_y])]
    stroke = 112.0

    def tf(pts):
        p = (np.asarray(pts, np.float64) - [cx, cy]) * scale + [cx, cy]
        return np.round(p * size / 1024 * SS).astype(np.int32)

    big = np.zeros((size * SS, size * SS), np.uint8)
    t = max(1, int(round(stroke * scale * size / 1024 * SS)))
    for a, b in ((apex, feet[0]), (apex, feet[1]), (bar[0], bar[1])):
        pa, pb = tf(a), tf(b)
        cv2.line(big, tuple(int(v) for v in pa), tuple(int(v) for v in pb), 255, t, cv2.LINE_AA)
        for q in (pa, pb):
            cv2.circle(big, tuple(int(v) for v in q), t // 2, 255, -1, cv2.LINE_AA)
    return cv2.resize(big, (size, size), interpolation=cv2.INTER_AREA).astype(np.float32) / 255


def background(size):
    y, x = np.mgrid[0:size, 0:size].astype(np.float32) / size
    t = np.clip(0.15 + 0.7 * (0.55 * x + 0.45 * y), 0, 1)[..., None]
    bg = CELESTE * (1 - t) + ROSA * t
    # Luz suave arriba a la izquierda y un poco más de profundidad abajo a la derecha.
    glow = np.exp(-(((x - 0.25) ** 2 + (y - 0.2) ** 2) / 0.12))[..., None]
    bg = bg + 0.10 * glow
    bg = bg * (1 - 0.10 * np.clip((x + y - 1.1), 0, 1)[..., None])
    return np.clip(bg, 0, 1)


def blur(a, r):
    k = int(r * 3) | 1
    return cv2.GaussianBlur(a, (k, k), r)


def compose(size, scale=1.0, with_bg=True):
    m = rocket_a_mask(size, scale)
    f = size / 1024
    bg = background(size) if with_bg else np.zeros((size, size, 3), np.float32)

    # Distancia al borde (adentro): base del brillo de borde y del "volumen".
    d = cv2.distanceTransform((m > 0.5).astype(np.uint8), cv2.DIST_L2, 5).astype(np.float32) / f
    rim = np.exp(-d / 10)            # borde fino y brillante
    body = np.exp(-d / 55)           # dispersión: más luz cerca del borde, núcleo más traslúcido

    # El vidrio toma el color del fondo (difuso) y lo aclara.
    tint = blur(background(size), 40 * f)
    glass = 1 - (1 - tint) * 0.12     # blanco puro con apenas el tono del fondo
    # Luz desde arriba a la izquierda dentro de la forma.
    y, x = np.mgrid[0:size, 0:size].astype(np.float32) / size
    glass = np.clip(glass + 0.10 * rim[..., None], 0, 1)

    # Grano esmerilado.
    rng = np.random.default_rng(7)
    grain = blur(rng.normal(0, 1, (size, size)).astype(np.float32), 0.8 * f + 0.3) * 0.035
    glass = np.clip(glass + grain[..., None], 0, 1)

    # Traslúcido: el fondo se ve a través; más opaco en el borde (luz dispersa en el canto).
    alpha = m * np.clip(0.30 + 0.22 * body + 0.35 * rim, 0, 0.9)

    # Halo exterior: luz que atraviesa y se dispersa alrededor (subsurface scattering).
    halo = blur(m, 26 * f) * (1 - m)
    halo_col = np.clip(tint * 0.3 + 0.7, 0, 1)
    out = bg + (halo_col - bg) * (0.75 * halo)[..., None]

    # Estela gaseosa entre las patas.
    ex = np.zeros((size, size), np.float32)
    cxp, top = 512 * f * scale + 512 * f * (1 - scale), (700 + (700 - 512) * (scale - 1)) * f
    yy, xx = np.mgrid[0:size, 0:size].astype(np.float32)
    w = (30 + (yy - top).clip(0) * 0.35) * f * scale
    ex = np.exp(-((xx - cxp) ** 2) / (2 * w ** 2 + 1e-3)) * np.clip(1 - (yy - top) / (300 * f * scale), 0, 1) * (yy > top)
    ex = blur(ex.astype(np.float32), 12 * f) * 0.75
    out = out + (1 - out) * ex[..., None]

    out = out * (1 - alpha[..., None]) + glass * alpha[..., None]
    return np.clip(out, 0, 1), m, glass, alpha, ex


def save(arr, path, alpha=None):
    rgb = (arr * 255 + 0.5).astype(np.uint8)
    if alpha is not None:
        a = (np.clip(alpha, 0, 1) * 255 + 0.5).astype(np.uint8)
        Image.fromarray(np.dstack([rgb, a]), 'RGBA').save(path)
    else:
        Image.fromarray(rgb, 'RGB').save(path)


def main(out_dir):
    os.makedirs(out_dir, exist_ok=True)
    full, *_ = compose(1024)
    save(full, os.path.join(out_dir, 'icon_1024.png'))
    small = cv2.resize(full, (512, 512), interpolation=cv2.INTER_AREA)
    save(small, os.path.join(out_dir, 'icon_512.png'))

    # Ícono adaptativo (432 px = 108 dp a xxxhdpi): fondo y frente por separado. El frente se
    # achica para entrar en la zona segura (66 dp de 108).
    bg = background(432)
    save(bg, os.path.join(out_dir, 'ic_launcher_background.png'))
    img, m, glass, alpha, ex = compose(432, scale=0.66, with_bg=True)
    # Frente = ícono completo menos el fondo, como capa con transparencia (premultiplicado inverso).
    fg_alpha = np.clip(alpha + ex * (1 - alpha) + 0.0, 0, 1)
    halo = blur(m, 26 * 432 / 1024) * (1 - m) * 0.75
    fg_alpha = np.clip(fg_alpha + halo * (1 - fg_alpha), 0, 1)
    with np.errstate(invalid='ignore', divide='ignore'):
        fg_rgb = np.where(fg_alpha[..., None] > 1e-4, (img - bg * (1 - fg_alpha[..., None])) / fg_alpha[..., None], 1.0)
    save(np.clip(fg_rgb, 0, 1), os.path.join(out_dir, 'ic_launcher_foreground.png'), fg_alpha)


if __name__ == '__main__':
    main(sys.argv[1] if len(sys.argv) > 1 else 'out')
