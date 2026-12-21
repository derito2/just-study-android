# Renders each part layer of a VectorCraft SVG on its own (transparent), cropped, with _bb.txt: the vector parts
# the sheets pose. usage: vlayers.py <in.svg> <out_dir>
import sys, os, subprocess, tempfile, re
import xml.etree.ElementTree as ET
from PIL import Image
src, out = sys.argv[1:3]; os.makedirs(out, exist_ok=True)
ET.register_namespace('', 'http://www.w3.org/2000/svg'); ET.register_namespace('xlink', 'http://www.w3.org/1999/xlink')
root = ET.parse(src).getroot(); W, H = int(float(root.get('width'))), int(float(root.get('height')))
groups = [g for g in root if g.tag.endswith('}g') and len(g) and g.get('id') != 'Layer_1']
bbs = {}
with tempfile.TemporaryDirectory() as t:
    for g in groups:
        n = g.get('id'); r = ET.Element(root.tag, root.attrib); r.append(g)
        sv, pn = f'{t}/{n}.svg', f'{t}/{n}.png'; ET.ElementTree(r).write(sv, xml_declaration=True, encoding='UTF-8')
        subprocess.run(['vectorcraft-cli', 'convert', sv, pn, '--width', str(W)], check=True, capture_output=True)
        im = Image.open(pn).convert('RGBA'); assert im.size == (W, H), im.size
        bb = im.getchannel('A').getbbox(); assert bb, f'{n}: empty render'
        im.crop(bb).save(f'{out}/{n}.png'); bbs[n] = bb
with open(f'{out}/_bb.txt', 'w') as f:
    for n, b in bbs.items(): f.write(f'{n} {b}\n')
Image.new('L', (W, H), 255).save(f'{out}/_sil.png')
print(len(bbs), 'layers')
