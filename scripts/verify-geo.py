from pathlib import Path
import json,hashlib
from PIL import Image
A=Path(__file__).resolve().parents[1]/'src/main/resources/assets/eternalfriends'
shapes=set(); textures=set(); anim=json.loads((A/'animations/royal.animation.json').read_text())['animations']
for i in range(12):
 name=f'royal_{i}'; g=json.loads((A/f'geo/{name}.geo.json').read_text())['minecraft:geometry'][0]; seen=set(); cubes=[]
 with Image.open(A/f'textures/geo/{name}.png') as im:
  assert im.size==(256,256) and im.mode=='RGBA';textures.add(hashlib.sha256(im.tobytes()).hexdigest())
  for b in g['bones']:
   assert b['name'] not in seen and ('parent' not in b or b['parent'] in seen);seen.add(b['name'])
   for c in b['cubes']:
    w,h,z=c['size'];u,v=c['uv'];assert min(w,h,z)>0 and u+2*(w+z)<=256 and v+h+z<=256;assert im.getpixel((u,v))[3]==255;cubes.append((c['origin'],c['size']))
  for a in anim.values():assert set(a['bones'])<=seen
 shapes.add(str(cubes))
 print(name,len(cubes),'cubes',len(seen),'bones')
assert len(textures)==12
print('PASS: 12 textures,',len(shapes),'distinct geometry layouts, animation bone references and UV bounds. No runtime validation.')
