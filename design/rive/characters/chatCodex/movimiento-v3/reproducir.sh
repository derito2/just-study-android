#!/bin/zsh
set -eu
cd "${0:A:h}"
mkdir -p control poses pruebas/{negro,blanco}
export TMPDIR="$PWD/control"
python3 -B aislar.py
for t in negro blanco; do
  rive control/$t --verify
  rive control/$t --scale=.6 --commands=control/$t/frames.txt >control/$t.log 2>&1
done
python3 -B preparar.py
python3 -B editables.py >control/vector.log
python3 -B comparar.py
python3 -B transicion.py
clang -w -fobjc-arc -framework Foundation -framework AVFoundation -framework CoreMedia -framework ImageIO -framework CoreGraphics control/muestras.m -o control/muestras
control/muestras ../movimiento-v2/Cola.mp4 ../movimiento-v2/Cola_detalle.mp4
python3 -B laminas.py
clang -fobjc-arc -framework AVFoundation -framework Foundation -framework CoreMedia -framework CoreVideo -framework CoreGraphics -framework ImageIO video.m -o control/video
control/video 60 180 pruebas/prueba.mp4 video 1404 720
mv pruebas/prueba.mp4 Transicion.mp4
