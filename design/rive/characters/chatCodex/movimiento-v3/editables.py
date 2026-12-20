import os,subprocess
from pathlib import Path
os.chdir(Path(__file__).resolve().parent)
for name in ['03','Intermedia','02']:
 for src,dst in [('poses/'+name+'.svg','poses/'+name+'.vectorcraft'),('poses/'+name+'.vectorcraft','control/'+name+'_reabierto.png')]:
  subprocess.run(['/Users/dero/.local/bin/vectorcraft-cli','--safe-mode','run','--in',src,'--export',dst,'--width','600'],check=True,env=dict(os.environ,VECTORCRAFT_NO_PREFS='1'))
