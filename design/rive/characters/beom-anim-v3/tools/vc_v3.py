import json, subprocess, sys
D = '/Users/dero/Documents/JustStudyApp/design/rive/characters/beom-anim-v3/vectorcraft'
spec = open('/private/tmp/claude-501/s/859131302215/scratchpad/tools/assemble4.py').read()
PIV = eval(spec[spec.index('PIV = {') + 6: spec.index('}', spec.index('PIV = {')) + 1])
def run(steps):
    p = subprocess.run(['vectorcraft-cli','run','--in',f'{D}/beom_piezas.svg','--commands','-'], input='\n'.join(json.dumps(s) for s in steps), capture_output=True, text=True)
    if p.returncode: sys.exit(p.stderr + p.stdout[-1500:])
    return [json.loads(l) for l in p.stdout.splitlines() if l.startswith('{')]
found = run([{'command':'document.find','params':{'name':n}} for n in PIV])[1:]
ids = {}
for n, r in zip(PIV, found):
    m = [x for x in r['result']['matches'] if x['name'] == n]; assert len(m) == 1, (n, r); ids[n] = m[0]['id']
steps = [{'command':'object.setProps','params':{'id':ids[n],'data':{'pivot':f'{v[0]},{v[1]}'}}} for n, v in PIV.items()]
steps += [{'command':'artboard.setProps','params':{'index':0,'name':'Beom · poses 03 y 02 en piezas'}},
          {'command':'document.save','params':{'path':f'{D}/beom_piezas.vectorcraft'}},
          {'command':'document.export','params':{'path':f'{D}/beom_capas.svg','format':'svg','range':'1'}}]
run(steps); print('vectorcraft ok')
