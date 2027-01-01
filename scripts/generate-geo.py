from pathlib import Path
from PIL import Image, ImageDraw
import json, random
A=Path(__file__).resolve().parents[1]/'src/main/resources/assets/eternalfriends'
for p in ['geo','animations','textures/geo']: (A/p).mkdir(parents=True,exist_ok=True)
for i in range(12):
 female=i>=6; theme=i%6; rng=random.Random(900+i)
 palette=[('#e4e8ed','#d9ad55'),('#393650','#b9c6e2'),('#812d39','#e7a14d'),('#447b9e','#b9efff'),('#315e49','#a6d26a'),('#30263f','#b782e9')][theme]
 im=Image.new('RGBA',(256,256)); d=ImageDraw.Draw(im); bones=[]; n=0
 def bone(name,pivot,parent=None):
  b={'name':name,'pivot':pivot,'cubes':[]}; bones.append(b)
  if parent:b['parent']=parent
  return b
 def cube(b,o,s,col,rotation=None):
  global n
  u=(n%8)*32;v=(n//8)*32;n+=1
  w,h,z=map(int,s); assert w*2+z*2<=32 and h+z<=32 and v<256
  c={'origin':o,'size':s,'uv':[u,v]};b['cubes'].append(c)
  if rotation:c.update(rotation=rotation,pivot=[o[j]+s[j]/2 for j in range(3)])
  from PIL import ImageColor
  rgb=ImageColor.getrgb(col);d.rectangle((u,v,u+2*(w+z)-1,v+h+z-1),fill=rgb+(255,))
  for yy in range(v,v+h+z):
   for xx in range(u,u+2*(w+z)):
    delta=rng.choice([-7,-3,0,3,7]);im.putpixel((xx,yy),tuple(max(0,min(255,x+delta)) for x in rgb)+(255,))
  return u,v
 main,trim=palette; skin=['#e7ba96','#c99475','#dca888'][i%3];hair=['#d5b16b','#b9bfd1','#572d2a','#e1e6ec','#62432e','#272337'][theme]
 root=bone('root',[0,0,0]); body=bone('body',[0,12,0],'root');cube(body,[-4,12,-2],[8,12,4],main);cube(body,[-4,12,-3],[8,2,6],trim);cube(body,[-2,18,-3],[4,4,1],trim);cube(body,[-1,19,-4],[2,2,1],'#7de4ff')
 head=bone('head',[0,24,0],'body');u,v=cube(head,[-4,24,-4],[8,8,8],skin);d.rectangle((u+9,v+11,u+10,v+12),fill='#ffffff');d.rectangle((u+13,v+11,u+14,v+12),fill='#ffffff');d.point((u+10,v+12),fill='#28465c');d.point((u+13,v+12),fill='#28465c')
 cube(head,[-4,31,-4],[8,2,8],hair);cube(head,[-4,27,3],[8,5,2],hair);cube(head,[-4,29,-5],[3,3,1],hair);cube(head,[1,30,-5],[3,2,1],hair)
 if female:
  cube(head,[-5,23,1],[2,8,4],hair);cube(head,[3,23,1],[2,8,4],hair);cube(head,[-3,32,-4],[6,1,2],trim);cube(head,[-1,33,-4],[2,2,1],trim)
 else:
  cube(head,[-4,33,-4],[8,1,8],trim)
  for x in [-4,0,3]:cube(head,[x,34,-4],[1,2+(theme%2),2],trim)
 for side,x in [('right',-8),('left',4)]:
  arm=bone(side+'_arm',[x+2,22,0],'body');cube(arm,[x,12,-2],[4,12,4],main);cube(arm,[x,12,-2],[4,3,4],skin);cube(arm,[x-0.5,21,-3],[5,3,6],trim)
  leg=bone(side+'_leg',[(-2 if x<0 else 2),12,0],'root');lx=-4 if x<0 else 0;cube(leg,[lx,0,-2],[4,12,4],main);cube(leg,[lx,0,-3],[4,3,5],trim)
 cape=bone('cape',[0,23,3],'body');cube(cape,[-4,7,3],[8,16,1],main);cube(cape,[-4,7,4],[8,2,1],trim)
 if female:
  for x in [-5,3]:cube(body,[x,8,-3],[2,5,6],main)
 if theme in [2,3,5]:
  for x in [-7,5]:cube(body,[x,24,-1],[2,3,2],trim)
 name=f'royal_{i}'; im.save(A/f'textures/geo/{name}.png')
 geo={'format_version':'1.12.0','minecraft:geometry':[{'description':{'identifier':'geometry.'+name,'texture_width':256,'texture_height':256,'visible_bounds_width':3,'visible_bounds_height':3,'visible_bounds_offset':[0,1,0]},'bones':bones}]};(A/f'geo/{name}.geo.json').write_text(json.dumps(geo,indent=2))
anim={'format_version':'1.8.0','animations':{}}
def add(name,length,bones):anim['animations']['animation.royal.'+name]={'loop':True,'animation_length':length,'bones':bones}
add('idle',2,{'cape':{'rotation':{'0':[3,0,0],'1':[7,0,0],'2':[3,0,0]}},'body':{'rotation':{'0':[0,0,0],'1':[1,0,0],'2':[0,0,0]}}})
add('walk',1,{b:{'rotation':{'0':[a,0,0],'0.5':[-a,0,0],'1':[a,0,0]}} for b,a in [('left_leg',30),('right_leg',-30),('left_arm',-25),('right_arm',25),('cape',10)]})
add('downed',1,{'root':{'rotation':[90,0,0]}})
(A/'animations/royal.animation.json').write_text(json.dumps(anim,indent=2))
