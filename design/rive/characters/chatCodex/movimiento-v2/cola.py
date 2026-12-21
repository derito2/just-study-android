from math import *
base=1020+1550j
lengths=[154,142,132,123]
# Absolute tangents, clockwise from the horizontal. The root leads the tip on reversal.
poses=[(0,[9,-32,-78,-118]),(8,[14,-26,-76,-116]),(15,[16,-18,-66,-104]),(23,[12,-10,-55,-92]),(30,[6,-9,-42,-82]),(38,[-4,-13,-30,-65]),(45,[-10,-20,-26,-45]),(51,[-4,-33,-43,-53]),(56,[4,-35,-68,-98]),(60,[9,-32,-78,-118])]
def chain(angles):
 out=[base]
 for a,L in zip(angles,lengths):out.append(out[-1]+L*complex(cos(radians(a)),sin(radians(a))))
 return out
rest=chain(poses[0][1])
def center(C,t):
 i=min(int(t),3);u=t-i
 a,b=C[i:i+2]
 m=(b-C[i-1])/2 if i else b-a
 n=(C[i+2]-a)/2 if i<3 else b-a
 return a+(b-a)*(3-2*u)*u*u+u*(1-u)*((1-u)*m-u*n)
def normal(C,t):
 v=center(C,min(4,t+.001))-center(C,max(0,t-.001))
 return v*1j/abs(v)
def line(C,t,k):
 return center(C,t)+normal(C,t)*k*(81+6*t/4)
def shapes(C):
 def xy(p):return '%.3f %.3f'%(p.real,p.imag)
 def rim(a,b,k):
  count=ceil(abs(b-a)*5)
  return [line(C,a+(b-a)*i/count,k) for i in range(count+1)]
 def path(points):
  s='M'+xy(points[0])
  for i,(a,b) in enumerate(zip(points,points[1:])):
   m=(b-points[i-1])/6 if i else (b-a)/3
   n=(points[i+2]-a)/6 if i+2<len(points) else (b-a)/3
   s+=' C'+' '.join(map(xy,[a+m,b-n,b]))
  return s
 tip=[C[-1]+normal(C,4)*87*complex(cos(pi*i/12),-sin(pi*i/12)) for i in range(1,12)]
 root=C[0]
 shell=path(rim(0,4,1)+tip+rim(4,0,-1))+' Q'+xy(root-168)+' '+xy(line(C,0,1))+'Z'
 yield shell,'#eff3fe',0
 yield path(rim(0,3.7,1))+' L'+path(rim(3.7,0,.6))[1:]+'Z','#c8d4f6',0
 for a,b in [(.42,.79),(1.68,2.37),(3.22,4)]:
  s=path(rim(a,b,1))
  if b==4:s=path(rim(a,b,1)+tip+rim(b,a,-1))
  else:s+=' Q'+xy(center(C,b+.32))+' '+xy(line(C,b,-1))+' '+path(rim(b,a,-1)).split(' ',2)[2]
  yield s+' Q'+xy(center(C,a+.26))+' '+xy(line(C,a,1))+'Z','#253f88',0
 yield path(rim(3.36,3.91,.82))+' Q'+xy(line(C,3.61,.51))+' '+xy(line(C,3.36,.82))+'Z','#3e60b4',0
 yield shell,'none',15
samples=[center(rest,i/400) for i in range(1601)]
def weight(x,y):
 p=complex(x,y)
 k=min(range(0,1601,20),key=lambda j:abs(samples[j]-p))
 u=min(range(max(0,k-20),min(1601,k+21)),key=lambda j:abs(samples[j]-p))/400
 return u-.5
if __name__=='__main__':
 import subprocess
 s='<svg xmlns="http://www.w3.org/2000/svg" width="1500" height="320"><rect width="100%" height="100%" fill="#101a38"/>'
 for j,(t,A) in enumerate(poses[::2]+[poses[-1]]):
  if j>4:break
  if j==4:t,A=poses[-1]
  s+=f'<g transform="translate({300*j-350} -375) scale(.38)">'
  for d,c,w in shapes(chain(A)):s+=f'<path d="{d}" fill="{c}" stroke="#0e1f52" stroke-width="{w}"/>'
  s+=f'</g><text x="{j*300+36}" y="300" fill="white" font-size="18">{t/60:.2f} s</text>'
 open('pruebas/Siluetas.svg','w').write(s+'</svg>')
 subprocess.run(['rsvg-convert','pruebas/Siluetas.svg','-o','pruebas/Siluetas.png'],check=True)
