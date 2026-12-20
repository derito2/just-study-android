"""Beom 03 to 02. One drawing unit = one pixel of the original 1536 x 1024 sheet.
Every pair of paths is registered by anatomical landmark, in 03 then 02 order."""
from pathlib import Path
import re,os,subprocess,xml.etree.ElementTree as E,math
os.chdir(Path(__file__).resolve().parent)
ns='http://www.w3.org/2000/svg'
E.register_namespace('',ns)
ink='#101c49';blue='#253e81';light='#7596de';dark='#182e69'
pink='#e493bb';rose='#efbbd8';deep='#77345d'
def smooth(t):
 t=min(1,max(0,t));return t*t*(3-2*t)
def mix(a,b,t):return a+(b-a)*t
def F(x):return f'{x:.4f}'.rstrip('0').rstrip('.')
def tween(a,b,t):
 if b is None:return a
 assert re.sub('[0-9. ]','',a)==re.sub('[0-9. ]','',b),(a,b)
 nums=iter(re.findall(r'[0-9.]+',b))
 d=re.sub(r'[0-9.]+',lambda m:F(mix(float(m[0]),float(next(nums)),t)),a)
 assert next(nums,None)==None
 return d
def palette(a,b,t):
 return '#'+''.join('%02x'%round(mix(int(a[i:i+2],16),int(b[i:i+2],16),t)) for i in (1,3,5))
master=E.parse('poses/03_aprobada.svg').getroot()
def draw(t,fx=False):
 global group
 fur=palette('#eff3fe','#eef1fc',t);shade=palette('#c8d4f6','#cdd9f5',t)
 white=palette('#eff3fe','#faf7fd',t)
 root=E.Element('{'+ns+'}svg',width='300',height='400',viewBox='0 0 300 400')
 defs=E.SubElement(root,'defs')
 def layer(name):
  global group
  group=E.SubElement(root,'g',id=name)
 def path(a,b=None,c=fur,w=0,s=ink,u=None,ident=None):
  d=tween(a,b,t if u==None else u)
  p=E.SubElement(group,'path',d=d,fill=c)
  if w:p.attrib.update({'stroke':s,'stroke-width':F(w),'stroke-linejoin':'round','stroke-linecap':'round'})
  if ident:p.set('id',ident)
  return p
 def clip(n,p):
  g=E.SubElement(defs,'clipPath',id=n)
  E.SubElement(g,'path',d=p.get('d'))
  return {'clip-path':'url(#'+n+')'}
 def oval(x,y,rx,ry,c,angle=0):
  return E.SubElement(group,'ellipse',cx=F(x),cy=F(y),rx=F(rx),ry=F(ry),fill=c,transform=f'rotate({F(angle)} {F(x)} {F(y)})')
 if fx:
  layer('Sombra');oval(119,375,71,10,'#09132e')
  layer('Signos')
  path('M224 50 L233 17 Q234 13 237 14 L249 19 Q252 20 249 24 L232 53Z M240 60 L266 36 Q268 34 270 38 L276 48 Q278 50 274 52 L245 67Z',c='#89b4fa')
 layer('Pierna_extendida')
 leg=path('M194 267 C226 257 252 285 245 315 Q243 324 237 328 Q243 349 221 347 Q208 350 198 345 Q189 341 191 326 Q184 299 194 267Z',
 'M151 255 C179 238 206 244 204 281 Q202 315 173 325 Q170 346 155 349 Q144 354 136 346 Q126 345 130 320 Q132 298 151 255Z',shade,3)
 mask=clip('pierna',leg)
 path('M218 267 Q245 277 244 299 Q234 287 215 291Z M232 306 Q244 318 241 323 Q236 323 230 321Z','M202 254 Q211 293 172 294 Q189 286 197 266Z M204 296 Q197 314 189 318 Q176 318 172 310Z',blue).attrib.update(mask)
 path('M197 325 C209 301 241 308 237 339 Q219 351 198 344Z','M136 299 C146 321 180 320 171 338 Q153 360 132 341Z',fur).attrib.update(mask)
 path('M200 312 Q232 310 237 329 M218 331 Q219 343 215 346 M231 332 Q234 341 231 345','M139 297 Q139 305 147 312 M144 337 Q141 345 136 345 M160 341 Q159 348 154 350','none',2.2)
 layer('Pecho')
 torso=path('M99 177 Q142 155 180 181 C199 209 210 243 206 274 C202 317 184 341 147 344 Q105 345 84 304 Q56 237 99 177Z',
 'M139 153 Q173 134 194 147 C191 175 215 223 199 263 C187 294 150 308 114 291 Q83 284 91 231 Q106 191 139 153Z',shade)
 mask=clip('pecho',torso)
 path('M69 199 Q119 241 164 213 C211 200 219 256 191 284 C169 312 151 327 119 314 Q75 311 69 199Z',
 'M95 186 Q115 224 151 195 C190 165 210 213 197 244 C190 277 163 305 126 293 Q85 282 95 186Z',fur).attrib.update(mask)
 path('M104 224 Q129 205 155 218 C175 210 196 240 170 279 C147 311 117 284 104 224Z',
 'M129 209 Q152 182 176 192 C195 201 196 234 184 255 C161 295 114 259 129 209Z',white).attrib.update(mask)
 path('M99 177 Q142 155 180 181 M206 274 C202 317 184 341 147 344 Q105 345 84 304 Q56 237 99 177',
 'M139 153 Q173 134 194 147 M199 263 C187 294 150 308 114 291 Q83 284 91 231 Q106 191 139 153','none',3.1)
 path('M180 181 C199 209 210 243 206 274','M194 147 C191 175 215 223 199 263','none',3.1)
 layer('Rodilla_recogida')
 knee=path('M48 322 C20 299 44 260 73 266 C103 268 112 300 92 325 Q96 348 71 347 Q55 350 50 344 Q42 340 48 322Z',
 'M77 278 C55 252 70 213 100 217 C136 215 144 261 120 285 Q119 308 96 308 Q83 308 80 302 Q72 296 77 278Z',shade,3.3)
 mask=clip('muslo',knee)
 path('M37 297 Q51 263 76 267 C78 298 63 300 36 305 Q36 303 37 297Z','M70 249 Q73 220 103 218 C128 217 133 257 111 276 Q81 265 70 249Z',fur).attrib.update(mask)
 path('M37 284 Q48 269 56 270 Q67 274 70 299 Q51 287 37 284Z','M85 237 Q78 217 99 220 Q108 221 115 241 Q91 214 85 237Z',blue).attrib.update(mask)
 path('M46 320 Q65 303 87 316 Q94 359 43 343Z','M76 277 Q96 269 119 279 Q112 321 75 302Z',fur).attrib.update(mask)
 path('M46 329 Q50 314 68 313 M58 332 Q58 344 63 346 M73 335 Q71 345 76 347','M76 290 Q75 280 84 275 M88 296 Q87 303 83 304 M103 298 Q103 305 100 307','none',2.2)
 path('M86 319 Q93 332 85 343','M119 268 Q118 281 109 295','none',2,light)
 layer('Brazo_elevado')
 # Wrist swings outwards on a curved trajectory. The same outside edge runs
 # from shoulder to fingertips while the palm rolls into view.
 def quad(a,m,b):
  return mix(a,b,t)+4*t*(1-t)*(m-(a+b)/2)
 def arm(a,m,b,c=fur,w=0):
  it=iter(re.findall('[0-9.]+',m));end=iter(re.findall('[0-9.]+',b))
  d=re.sub(r'[0-9.]+',lambda v:F(quad(float(v[0]),float(next(it)),float(next(end)))),a)
  assert next(it,None)==None and next(end,None)==None
  return path(d,c=c,w=w)
 a='M192 182 C216 238 215 283 198 319 Q211 336 200 348 C192 356 153 356 147 346 Q142 339 147 322 Q154 289 166 265'
 mid='M189 175 C216 187 227 207 245 207 Q270 208 272 231 C277 257 254 268 235 264 Q214 262 202 250 Q183 233 171 222'
 b='M183 142 C206 130 211 125 217 124 Q227 108 250 111 C272 111 285 148 255 168 Q241 190 227 198 Q216 207 202 214'
 ar=arm(a+' L173 217Z',mid+' L170 187Z',b+' L176 192Z')
 mask=clip('brazo',ar)
 arm('M144 343 Q173 348 206 334 Q207 354 166 356Z','M221 246 Q247 260 273 245 Q260 273 233 267Z','M221 166 Q249 180 271 148 Q268 173 230 190Z',shade).attrib.update(mask)
 arm('M202 220 Q191 226 181 251 L212 238Z M213 255 L184 271 Q199 274 213 271Z M213 279 L182 292 Q197 296 210 293Z M207 303 L182 305 Q193 311 199 319Z',
 'M199 181 Q203 201 194 216 L216 192Z M225 197 L212 221 Q220 217 233 201Z M214 259 L211 230 Q202 240 202 247Z M230 267 L225 246 Q219 254 216 262Z',
 'M206 138 Q196 159 204 175 L208 145Z M217 126 L212 138 Q215 135 217 132Z M230 196 L222 179 Q228 191 234 198Z M242 188 L222 179 Q229 189 235 194Z',blue).attrib.update(mask)
 arm(a,mid,b,'none',3.1)
 layer('Brazo_cercano')
 # Stagger the outer and inner elbow on the bend. One path controls fill and stroke.
 e0='M93 192 C73 213 65 273 88 320 C80 329 79 344 89 349 C102 356 139 356 143 345 Q148 333 138 308 L122 266'
 e1='M122 191 C101 209 86 222 69 222 C52 200 28 208 30 245 C33 268 66 275 74 254 Q79 239 71 228 L102 216'
 em='M107 190 C82 211 65 231 64 264 C56 268 51 287 61 295 C69 308 101 310 108 290 Q115 274 102 263 L128 235'
 near=arm(e0+' L119 220Z',em+' L134 213Z',e1+' L131 194Z')
 mask=clip('cercano',near)
 arm(e0,em,e1,'none',3.1)
 path('M76 238 Q80 222 86 221 Q94 223 104 251Z M75 255 Q90 265 101 271 L75 272Z M77 281 L104 290 Q93 296 80 293Z M84 303 L108 305 Q95 310 90 317Z',
 'M80 218 Q95 202 101 205 Q111 206 113 216Z M69 222 Q74 222 80 220 L73 228Z M42 217 L52 217 Q54 220 50 222Z M31 224 L46 216 Q53 216 59 223Z',blue).attrib.update(mask)
 arm('M88 323 Q93 310 109 306 M101 337 Q99 347 105 352 M128 340 Q127 348 130 352','M60 267 Q76 254 86 265 M65 284 Q65 294 71 301 M87 294 Q87 301 92 303',
 'M30 238 Q39 217 57 224 M55 223 Q57 226 64 228 M49 265 Q60 268 66 264','none',2.3).attrib.update(mask)
 arm('M89 341 Q107 352 136 344 Q122 357 96 349Z','M57 283 Q77 306 109 284 Q94 307 68 301Z','M38 249 Q53 259 74 243 Q70 270 48 266Z',shade).attrib.update(mask)
 if t>.36:
  f=smooth((t-.36)/.55)
  for x,y,r in [(54,254,5),(60,247,2.4),(62,258,2),(47,253,2)]:
   oval(quad(109,78+x-54,x),quad(338,284+y-254,y),r*f,r*.91*f,rose).attrib.update(mask)
 # Bases descend into the skull. The tip leads the rim by a small phase offset.
 lead=t+.16*t*(1-t)
 layer('Oreja_izquierda')
 path('M63 100 C30 76 41 17 67 17 Q93 17 109 58 L101 98Z',
 'M48 138 C5 122 12 65 40 64 Q59 63 80 84 L78 128Z',blue,3,u=lead)
 path('M59 93 C34 68 51 25 70 29 Q93 31 106 62 L77 92Z','M43 132 C5 114 21 63 45 72 Q61 74 81 90 L63 125Z',white,u=lead)
 path('M61 77 C45 56 67 18 83 55 Q67 62 61 77Z','M45 117 C20 103 29 63 58 89 Q50 99 45 117Z',rose,u=lead)
 path('M69 37 Q78 39 82 55 L73 58 Q76 48 69 37Z','M38 83 Q48 81 57 91 L49 100 Q51 88 38 83Z',pink,u=lead)
 path('M47 43 Q54 18 77 21 Q59 21 47 43Z','M21 86 Q27 63 47 66 Q30 66 21 86Z',light,u=lead)
 layer('Oreja_derecha')
 path('M178 57 Q195 11 222 17 C252 24 250 69 227 97 L181 88Z','M133 62 Q134 8 168 15 C193 19 206 55 194 80 L151 85Z',blue,3,u=lead)
 path('M187 55 Q208 16 228 33 C246 49 236 78 220 89 L189 81Z','M140 56 Q145 14 173 24 C195 30 198 55 192 71 L147 67Z',white,u=lead)
 path('M196 52 C207 20 237 42 222 75 Q210 61 196 52Z','M154 50 C157 12 191 32 182 60 Q169 53 154 50Z',rose,u=lead)
 path('M196 53 Q198 41 212 38 Q203 46 205 56Z','M154 50 Q152 39 162 32 Q158 41 161 50Z',pink,u=lead)
 path('M190 37 Q204 14 225 22 Q206 18 190 37Z','M139 34 Q147 7 179 22 Q154 12 139 34Z',light,u=lead)
 layer('Craneo')
 outline0='M53 104 Q61 62 105 44 Q119 39 138 39 L148 29 L149 39 Q187 39 212 67 Q225 82 235 103 Q249 119 259 121 Q254 133 242 136 Q249 141 253 150 Q243 158 228 158 Q234 165 233 176 Q215 172 205 180 Q148 215 90 181 Q69 173 56 177 Q54 169 59 160 Q39 160 31 151 Q34 143 43 136 Q31 133 27 121 Q41 119 53 104Z'
 outline1='M41 136 Q48 82 89 62 Q94 59 97 58 L96 49 L103 54 Q155 36 193 65 Q202 71 209 74 Q215 77 219 75 Q218 85 210 91 Q221 91 229 95 Q226 109 216 119 Q226 118 231 122 Q216 138 199 150 Q150 195 91 197 Q75 197 67 202 Q62 195 65 185 Q49 187 38 179 Q41 171 46 164 Q38 164 30 159 Q40 151 41 136Z'
 skull=path(outline0,outline1,fur,3)
 m=clip('craneo',skull)
 def mark(a,b,c):
  path(a,b,c).attrib.update(m)
 mark('M29 143 Q57 167 85 167 Q147 199 211 165 Q229 163 254 141 L245 203 L36 214Z',
 'M32 178 Q66 184 93 168 Q159 202 201 135 Q214 122 231 98 L240 203 L44 223Z',shade)
 mark('M60 159 Q116 186 153 181 Q209 175 238 144 Q212 173 182 181 Q114 200 60 159Z',
 'M51 172 Q87 146 135 160 Q177 159 212 115 Q185 160 154 174 Q94 192 51 172Z',white)
 mark('M56 161 Q65 154 84 159 L66 172Z M208 163 Q223 152 244 151 L240 169Z',
 'M38 179 Q54 169 70 172 L65 185Z M191 149 Q203 123 224 119 L220 132Z',shade)
 mark('M51 106 Q54 96 59 94 Q67 96 69 104Z M218 101 Q225 94 234 104 L241 113Z',
 'M41 143 Q43 127 51 127 Q56 127 56 130Z M186 74 Q189 63 195 69 L200 73Z',blue)
 mark('M33 128 Q56 127 66 143 Q54 138 41 140Z M55 155 Q67 149 77 157 Q64 164 55 155Z',
 'M36 165 Q47 143 71 152 Q56 157 48 166Z M57 171 Q67 161 79 161 Q70 173 57 171Z',blue)
 mark('M221 143 Q230 127 252 128 L243 141 Q230 138 221 143Z M210 157 Q222 148 233 155 Q225 164 210 157Z',
 'M192 99 Q196 80 218 84 L211 92 Q203 92 192 99Z M194 112 Q199 103 212 101 Q207 111 194 112Z',blue)
 mark('M106 48 Q107 70 124 82 Q123 57 116 44Z M131 40 Q131 62 145 87 Q155 64 148 31Z M154 41 Q158 60 156 78 Q173 66 167 46Z',
 'M78 77 Q80 88 98 90 Q88 78 87 64Z M83 63 Q101 72 117 86 Q120 63 95 50Z M119 52 Q127 61 132 77 Q140 63 131 51Z',blue)
 mark('M137 43 Q142 41 145 37 L143 56Z M108 53 Q113 46 118 49 L112 55Z M155 44 L166 48 L163 54Z',
 'M95 49 Q101 52 108 55 L110 64Z M80 74 Q81 68 88 66 L85 77Z M118 52 L131 51 L128 56Z',light)
 mark('M103 86 Q112 74 119 87 Q109 84 103 86Z M169 86 Q174 75 185 83 Q174 83 169 86Z',
 'M77 99 Q82 85 91 95 Q83 95 77 99Z M139 74 Q139 62 151 66 Q143 68 139 74Z',light)
 # Jaw contour follows the same curve as the fill. No second seam at the neck.
 path(outline0,outline1,'none',2.4)
 layer('Parpados')
 # Draw the dark iris at full size under a moving, curved lower lid.
 close=smooth((t-.025)/.42)
 for side in 'LR':
  right=side=='R';cx=191 if right else 102
  if close<1:
   window=E.SubElement(defs,'clipPath',id='lid'+side)
   bottom=162-64*close
   half=27-14*close
   E.SubElement(window,'path',d=f'M{cx-half} 80h{2*half}V{bottom}q{-half} -20 {-2*half} 0Z')
   eyes=E.SubElement(group,'g',transform=f'translate({F(t*(-26 if right else -10))} {F(t*(0 if right else 9))})')
   iris=E.SubElement(eyes,'g',transform='scale(.2)',**{'clip-path':'none'})
   iris.append(master.find("*[@id='eye"+side+"']"))
   eyes.set('clip-path','url(#lid'+side+')')
  if right:
   start='M175 124 C175 103 199 93 207 120 Q210 124 206 123 C196 101 180 108 178 124 Q176 127 175 124Z'
   end='M147 104 C146 83 166 72 181 86 Q186 94 178 92 C163 85 155 95 152 104 Q148 109 147 104Z'
  else:
   start='M86 122 C87 102 106 92 117 116 Q119 120 116 119 C106 102 93 104 89 123 Q86 126 86 122Z'
   end='M70 137 C70 115 89 105 108 118 Q112 126 106 125 C90 117 79 127 77 137 Q72 142 70 137Z'
  if t>.01:
   path(start,end,ink)
 layer('Hocico')
 q=smooth((t-.09)/.62)
 # Upper lip and chin are defined independently. Both mouth corners stay attached.
 def mouth(a,b,c=ink,w=0):
  return path(a,b,c,w)
 # Vertical opening grows around the top centre of the lip.
 mx=mix(144,136,t);my=mix(162,130,t)
 def lip(a,b):
  return tween(a,b,q)
 # Top and bottom meet on the same rest curve, then open around the muzzle.
 group.set('transform',f'translate({mx} {my})')
 def rel(d):
  it=iter([136,130]*20)
  return re.sub('[0-9.]+',lambda m:F(float(m[0])-next(it)),d)
 base='M113 133 Q125 142 136 130 Q147 142 159 133'
 top='M118 141 Q128 147 136 130 Q155 135 159 123'
 if q>.001:
  md=rel(lip(base+' Q147 142 136 130 Q125 142 113 133Z',top+' Q163 157 146 161 Q132 162 118 141Z'))
  p=path(md,c='#462950')
  cut=clip('sonrisa',p)
  path(rel(lip('M129 157 Q138 152 158 155 Q164 158 154 164 L131 164Z','M129 154 Q138 133 158 145 Q164 152 154 164 L131 164Z')),c=pink).attrib.update(cut)
  path(md,c='none',w=2.45)
 path(rel(lip('M113 133 Q125 142 136 130 Q147 142 159 133','M118 141 Q128 147 136 130 Q155 135 159 123')),c='none',w=3)
 path(rel(tween('M136 130 L136 120','M136 130 L134 124',t)),c='none',w=3)
 layer('Nariz')
 path('M134 140 C134 135 154 135 154 140 Q154 146 144 152 Q134 148 134 140Z','M120 121 C119 117 138 106 142 112 Q143 116 135 125 Q123 126 120 121Z',pink,2.6)
 path('M135 140 Q138 136 150 139 Q143 139 140 141Z','M121 120 Q124 114 138 111 Q133 113 129 117Z',rose)
 # The near palm rolls towards the viewer as the wrist comes out from the belly.
 layer('Palma')
 if t>.18:
  k=smooth((t-.18)/.55)
  cx=quad(176,245,243);cy=quad(333,236,141)
  group.set('transform',f'translate({cx} {cy}) rotate({(1-t)*94}) scale({.25+.75*k} {.3+.7*k}) translate(-243 -141)')
  # The thumb overlaps the cheek at the end. Leave the underside open into the forearm.
  if t>.64:
   path('M220 151 C212 130 222 111 234 122 C240 127 239 133 233 136 L236 150Z',c=fur)
   path('M217 147 C213 131 222 111 234 122 C240 127 239 133 233 136',c='none',w=2.9*smooth((t-.64)/.25))
  for x,y,rx,ry in [(243,146,12.7,12.6),(232,132,4,4),(251,125,5.5,5.5),(261,134,4.8,4),(263,146,4.5,5)]:
   oval(x,y,rx*k,ry*k,rose if y!=146 else '#e8a9ce',-19)
  if t>.91:path('M253 113 Q254 115 251 118 M269 130 L267 130',c='none',w=2.5*smooth((t-.91)/.09))
 layer('Dedos')
 for x in [160,190]:
  if t<.32:
   group.set('transform',f'translate({quad(176,245,243)-176} {quad(333,236,141)-333})')
   path(f'M{x} 340 q2 8 -2 12',c='none',w=2.4*(1-smooth(t/.32)))
 return E.tostring(root,encoding='unicode')
if __name__=='__main__':
 for f,t in [('02',1),('03',0),('Intermedia',.5),('02_signos',1)]:
  s=draw(t,f=='02_signos')
  Path(f'poses/{f}.svg').write_text(s)
  subprocess.run(['rsvg-convert','-w','600','-o',f'pruebas/{f}.png'],input=s.encode(),check=True)
