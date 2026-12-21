import sys, json
S, p = sys.argv[1], sys.argv[2]; M = json.load(open(S + '/orig/rig5.json')); t = open(p).read()
a = f'name="Pose02Root" id="{M["pose02"][0]}"'; assert t.count(a) == 1; t = t.replace(a, f'opacity="0" {a}')
assert t.count('</Artboard>') == 1
t = t.replace('</Artboard>', open(S + '/orig/sm5.rml').read() + '</Artboard>\n' + open(S + '/orig/vm5.rml').read())
open(p, 'w').write(t)
