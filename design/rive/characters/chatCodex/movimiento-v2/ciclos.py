from PIL import Image,ImageChops
import os
from pathlib import Path
os.chdir(Path(__file__).resolve().parent)
sheet=Image.new('RGB',(1200,780))
for i in range(121):
 p=Image.open('pruebas/cola/%03d.png'%i).convert('RGB')
 crop=p.crop((490,670,790,930))
 crop.resize((600,520),Image.Resampling.LANCZOS).save('pruebas/zoom/%03d.png'%i)
 if i in [0,8,15,23,30,38,45,49,53,56,59,60]:
  j=[0,8,15,23,30,38,45,49,53,56,59,60].index(i)
  sheet.paste(crop,(j%4*300,j//4*260))
 if i==0:start=crop
 if i in (60,120):print(i,ImageChops.difference(start,crop).getbbox())
sheet.save('pruebas/Cola.png')
