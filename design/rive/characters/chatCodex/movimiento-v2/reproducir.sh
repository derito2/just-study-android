#!/bin/zsh
set -eu
cd "${0:A:h}"
mkdir -p pruebas/cola pruebas/zoom pruebas/tomas rig/art
export TMPDIR="$PWD/pruebas"
python3 -B cola.py
python3 -B preparar.py
python3 -B animar.py
rive rig --verify
python3 -B capturar.py
python3 -B medir.py
rive pruebas/visor --scale=.4 --commands=pruebas/cola.txt > pruebas/cola.log 2>&1
python3 -B ciclos.py
rive pruebas/visor --scale=.4 --commands=pruebas/cinco.txt > pruebas/cinco.log 2>&1
python3 -B revision.py
rive pruebas/visor --scale=.4 --commands=pruebas/video.txt > pruebas/capturas.log 2>&1
rive rig --scale=.2 --commands=pruebas/repetir.txt > pruebas/repetir.log 2>&1
rive pruebas/marcas --scale=.2 --commands=pruebas/marcas/medir.txt > pruebas/marcas/medir.log 2>&1
rive pruebas/detalle --scale=.2 --commands=pruebas/detalle/medir.txt
python3 -B medir.py leer
python3 -B laminas.py
python3 -B revision.py
clang -fobjc-arc -framework AVFoundation -framework Foundation -framework CoreMedia -framework CoreVideo -framework CoreGraphics -framework ImageIO video.m -o pruebas/video
pruebas/video 60 120 pruebas/base.mp4 cola
pruebas/video 60 120 pruebas/zoom.mp4 zoom 600 520
mv pruebas/base.mp4 Cola.mp4
mv pruebas/zoom.mp4 Cola_detalle.mp4
pruebas/video 60 310 pruebas/normal.mp4
pruebas/video 15 310 pruebas/lento.mp4
mv pruebas/normal.mp4 Beom.mp4
mv pruebas/lento.mp4 Beom_025x.mp4
