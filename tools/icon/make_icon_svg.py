"""
Ícono de AeroLaunch en vectores (SVG): "A" triangular redondeada de vidrio esmerilado blanco
traslúcido, con base curva, sobre degradado celeste → lavanda → rosa, y una luz (estrella)
debajo. Genera aerolaunch_icon.svg; las versiones PNG se exportan desde ese SVG.

Uso:  python tools/icon/make_icon_svg.py <carpeta_salida>
"""
import math
import os
import sys


def rounded_poly(points, radii, curve_bottom=0.0):
    """Polígono con esquinas redondeadas (cuadráticas). Si curve_bottom != 0, el lado entre el
    último y el primer punto (la base) se dibuja como curva que sube esa cantidad en el centro."""
    n = len(points)
    path = []

    def toward(a, b, d):
        dx, dy = b[0] - a[0], b[1] - a[1]
        L = math.hypot(dx, dy)
        return (a[0] + dx * d / L, a[1] + dy * d / L)

    starts, ends = [], []
    for i in range(n):
        p, prev, nxt = points[i], points[i - 1], points[(i + 1) % n]
        r = radii[i]
        ends.append(toward(p, prev, r))     # punto donde termina el lado anterior
        starts.append(toward(p, nxt, r))    # punto donde empieza el lado siguiente
    path.append(f"M {starts[0][0]:.1f} {starts[0][1]:.1f}")
    for i in range(1, n + 1):
        j = i % n
        a, b = starts[i - 1], ends[j]
        is_base = curve_bottom and (i - 1) == n - 1 or (curve_bottom and j == 0 and False)
        # La base es el lado que va del punto n-2 al n-1 (abajo derecha → abajo izquierda).
        if curve_bottom and (i - 1) == 1:
            # Dos tramos con tangente horizontal en los extremos y en el centro: la curva sale de
            # las esquinas sin quiebre y sube suave hacia el medio.
            mx, my = (a[0] + b[0]) / 2, (a[1] + b[1]) / 2 - curve_bottom
            L = abs(a[0] - b[0])
            path.append(f"C {a[0] - L * 0.22:.1f} {a[1]:.1f} {mx + L * 0.18:.1f} {my:.1f} {mx:.1f} {my:.1f}")
            path.append(f"C {mx - L * 0.18:.1f} {my:.1f} {b[0] + L * 0.22:.1f} {b[1]:.1f} {b[0]:.1f} {b[1]:.1f}")
        else:
            path.append(f"L {b[0]:.1f} {b[1]:.1f}")
        p = points[j]
        c = starts[j]
        path.append(f"Q {p[0]:.1f} {p[1]:.1f} {c[0]:.1f} {c[1]:.1f}")
    path.append("Z")
    return " ".join(path)


def build_svg():
    # Triángulo exterior (equilátero), puntos: ápice, abajo derecha, abajo izquierda.
    apex, br, bl = (512, 228), (800, 760), (224, 760)
    outer = rounded_poly([apex, br, bl], [120, 118, 118], curve_bottom=30)
    # Hueco: triángulo chico con base levemente arqueada hacia arriba.
    h_apex, h_br, h_bl = (512, 452), (604, 650), (420, 650)
    hole = rounded_poly([h_apex, h_br, h_bl], [30, 34, 34], curve_bottom=24)
    shape = f"{outer} {hole}"

    return f'''<svg xmlns="http://www.w3.org/2000/svg" width="1024" height="1024" viewBox="0 0 1024 1024">
  <!-- AeroLaunch · ícono vectorial. Vidrio esmerilado blanco traslúcido sobre celeste→rosa. -->
  <defs>
    <linearGradient id="bg" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0" stop-color="#6EC1F8"/>
      <stop offset="0.5" stop-color="#A6A6F6"/>
      <stop offset="1" stop-color="#F79AD0"/>
    </linearGradient>
    <radialGradient id="bgLight" cx="0.22" cy="0.18" r="0.6">
      <stop offset="0" stop-color="#FFFFFF" stop-opacity="0.35"/>
      <stop offset="1" stop-color="#FFFFFF" stop-opacity="0"/>
    </radialGradient>
    <!-- Cuerpo de vidrio: más blanco arriba a la izquierda, toma el rosa abajo a la derecha. -->
    <linearGradient id="glass" x1="0.2" y1="0.1" x2="0.85" y2="0.95">
      <stop offset="0" stop-color="#FFFFFF" stop-opacity="0.50"/>
      <stop offset="0.55" stop-color="#F6F2FF" stop-opacity="0.26"/>
      <stop offset="1" stop-color="#FFE3F5" stop-opacity="0.40"/>
    </linearGradient>
    <!-- Canto: celeste a la izquierda, blanco arriba, rosa a la derecha. -->
    <linearGradient id="rim" x1="0" y1="0" x2="1" y2="0">
      <stop offset="0" stop-color="#C9FBFF"/>
      <stop offset="0.5" stop-color="#FFFFFF"/>
      <stop offset="1" stop-color="#FFC6EC"/>
    </linearGradient>
    <!-- Luz (estrella) debajo del triángulo. -->
    <radialGradient id="starGlow" cx="0.5" cy="0.5" r="0.5">
      <stop offset="0" stop-color="#FFFFFF" stop-opacity="0.95"/>
      <stop offset="0.25" stop-color="#FBEFFF" stop-opacity="0.55"/>
      <stop offset="1" stop-color="#F3E6FF" stop-opacity="0"/>
    </radialGradient>
    <filter id="soft" x="-30%" y="-30%" width="160%" height="160%">
      <feGaussianBlur stdDeviation="22"/>
    </filter>
    <filter id="halo" x="-30%" y="-30%" width="160%" height="160%">
      <feGaussianBlur stdDeviation="14"/>
    </filter>
    <filter id="frost" x="0" y="0" width="100%" height="100%">
      <feTurbulence type="fractalNoise" baseFrequency="1.4" numOctaves="2" seed="7" result="n"/>
      <feColorMatrix in="n" type="matrix" values="0 0 0 0 1  0 0 0 0 1  0 0 0 0 1  0 0 0 0.07 0"/>
      <feComposite in2="SourceGraphic" operator="in"/>
    </filter>
    <clipPath id="shapeClip"><path d="{shape}" fill-rule="evenodd"/></clipPath>
  </defs>

  <rect width="1024" height="1024" fill="url(#bg)"/>
  <rect width="1024" height="1024" fill="url(#bgLight)"/>

  <!-- Luz debajo: resplandor amplio + estrella de cuatro puntas. -->
  <ellipse cx="512" cy="868" rx="250" ry="70" fill="url(#starGlow)" filter="url(#soft)"/>
  <g transform="translate(512 862)" opacity="0.9">
    <path d="M 0 -46 C 6 -10 10 -6 46 0 C 10 6 6 10 0 46 C -6 10 -10 6 -46 0 C -10 -6 -6 -10 0 -46 Z" fill="#FFFFFF" filter="url(#halo)" opacity="0.8"/>
    <path d="M 0 -30 C 3 -6 6 -3 30 0 C 6 3 3 6 0 30 C -3 6 -6 3 -30 0 C -6 -3 -3 -6 0 -30 Z" fill="#FFFFFF"/>
  </g>

  <!-- Halo exterior de la A (luz que atraviesa el vidrio y se dispersa). -->
  <path d="{shape}" fill-rule="evenodd" fill="#FFFFFF" opacity="0.35" filter="url(#halo)"/>

  <!-- Cuerpo de vidrio. -->
  <path d="{shape}" fill-rule="evenodd" fill="url(#glass)"/>
  <!-- Brillo interno suave (dispersión): luz difusa dentro del cuerpo, recortada a la forma. -->
  <g clip-path="url(#shapeClip)">
    <ellipse cx="420" cy="430" rx="230" ry="170" fill="#FFFFFF" opacity="0.22" filter="url(#soft)"/>
    <ellipse cx="700" cy="700" rx="160" ry="110" fill="#FFD3EF" opacity="0.35" filter="url(#soft)"/>
    <rect width="1024" height="1024" fill="#FFFFFF" filter="url(#frost)"/>
  </g>
  <!-- Canto brillante. -->
  <path d="{shape}" fill-rule="evenodd" fill="none" stroke="url(#rim)" stroke-width="6" stroke-opacity="1"/>
  <path d="{shape}" fill-rule="evenodd" fill="none" stroke="#FFFFFF" stroke-width="22" stroke-opacity="0.45" filter="url(#halo)"/>
</svg>
'''


def main(out_dir):
    os.makedirs(out_dir, exist_ok=True)
    path = os.path.join(out_dir, 'aerolaunch_icon.svg')
    with open(path, 'w', encoding='utf-8') as f:
        f.write(build_svg())
    print(path)


if __name__ == '__main__':
    main(sys.argv[1] if len(sys.argv) > 1 else 'out')
