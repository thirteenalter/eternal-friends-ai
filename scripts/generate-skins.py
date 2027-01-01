#!/usr/bin/env python3
from pathlib import Path
from PIL import Image, ImageDraw
import random
ROOT=Path(__file__).resolve().parents[1]
A=ROOT/'src/main/resources/assets/eternalfriends/textures/entity'
# Stable existing IDs; individual garment cuts, hair silhouettes and ornament motifs.
profiles=[('Aurel','243b60','d8ae60','70482e','e0b28b','57bde5'),('Caelum','ded9e5','7973a8','b7b1c5','f0c8a8','797ac8'),('Riven','722c35','d5a04d','342526','b77e58','e99a47'),('Eiran','8ab7cb','e4e9ef','e6d5b0','edc9ad','4689b7'),('Sylvan','395c40','b5a46a','493421','c99570','79ae60'),('Noctis','30283e','a89ab8','201c2b','a87563','bb77e0'),('Aurielle','e3d4b2','b88b48','b37c38','f1c5a2','4a9ec1'),('Selene','51456e','d2d8ed','24223b','d4a48e','a6a3e8'),('Ruby','9c3e47','e4b46d','8a3930','e3ad87','69a57b'),('Eira','c1e1e7','7399b8','dce9ec','f0d3bf','568cce'),('Sylva','527e60','d5b578','70472e','b98259','91bf63'),('Nyx','3b304f','b77fba','34213e','986b57','dc92cf')]
def rgb(s):return tuple(bytes.fromhex(s))
def shade(c,k):return tuple(max(0,min(255,round(v*k))) for v in c)
def rect(d,x,y,w,h,c):d.rectangle((x,y,x+w-1,y+h-1),fill=c)
def faces(x,y,w,h,z):return [(x+z,y,w,z),(x+z+w,y,w,z),(x,y+z,z,h),(x+z,y+z,w,h),(x+z+w,y+z,z,h),(x+2*z+w,y+z,w,h)]
for i,(name,*colors) in enumerate(profiles):
    cloth,metal,hair,skin,eye=map(rgb,colors);rng=random.Random(4120+i);im=Image.new('RGBA',(64,64));d=ImageDraw.Draw(im)
    parts=[(0,0,8,8,8,skin),(16,16,8,12,4,cloth),(40,16,4,12,4,cloth),(32,48,4,12,4,cloth),(0,16,4,12,4,shade(cloth,.64)),(16,48,4,12,4,shade(cloth,.64))]
    for x,y,w,h,z,c in parts:
        for j,(a,b,ww,hh) in enumerate(faces(x,y,w,h,z)):
            for yy in range(hh):
                for xx in range(ww):d.point((a+xx,b+yy),fill=shade(c,[1.08,.72,.84,1,.88,.76][j]*(1.04-.10*yy/max(hh,1)+rng.choice([-.035,0,.035]))))
    # Hair on all head faces, with distinct fringe and side lengths.
    for x,y,w,h in [(8,0,8,8),(0,8,8,8),(16,8,8,8),(24,8,8,8)]:
        for yy in range(h if x==24 or y==0 else (3+i%3 if i<6 else 6)):
            for xx in range(w):d.point((x+xx,y+yy),fill=shade(hair,.8+.08*((xx+yy+i)%4)))
    fringe=[[3,2,2,1,1,2,2,3],[2,2,1,1,2,3,4,3],[4,3,2,1,1,1,2,2],[1,1,2,3,3,2,1,1],[3,3,2,2,1,1,2,3],[2,1,1,2,3,4,3,2],[5,3,2,1,1,2,3,5],[6,3,1,1,2,3,4,6],[4,4,3,2,1,1,2,4],[5,2,1,2,3,2,1,5],[6,4,2,1,1,2,4,6],[5,3,2,2,1,2,3,6]][i]
    for x,h in enumerate(fringe):
        for y in range(h):d.point((8+x,8+y),fill=shade(hair,.85+.1*((x+y)%3)))
    for x in (9,13):rect(d,x,12,2,1,(240,230,218));d.point((x+(x==9),12),fill=eye)
    d.point((11,13),fill=shade(skin,.85));rect(d,11,14,2,1,shade(skin,.70))
    # Unique headwear on outer layer, not a single recolored crown.
    motifs=[[(0,2),(1,2),(2,2),(3,0),(4,1),(5,2),(6,2),(7,2)],[(0,2),(1,1),(2,2),(3,3),(4,3),(5,2),(6,1),(7,2)],[(0,1),(1,2),(2,3),(3,2),(4,2),(5,3),(6,2),(7,1)],[(1,2),(2,2),(3,1),(4,0),(5,1),(6,2)],[(0,3),(1,2),(2,1),(3,2),(4,3),(5,2),(6,1),(7,2)],[(0,1),(1,2),(2,3),(5,3),(6,2),(7,1)]]
    for x,y in motifs[i%6]:d.point((40+x,8+y),fill=metal);d.point((40+x,9+y),fill=shade(metal,.78))
    d.point((43+i%2,10),fill=eye)
    # Garment motifs: doublet, diagonal sash, armor, robe, ranger, asymmetrical cloak.
    for y in range(12):
        for x in range(8):
            style=i%6; mark=(style==0 and (x in (1,6) or y==8)) or (style==1 and abs(x-(y*7//11))<=0) or (style==2 and (y in (2,5,8) and 1<=x<=6)) or (style==3 and (x in (3,4) or y==10)) or (style==4 and (x==1 or x==6-y//4)) or (style==5 and (x==0 or (y<5 and x==y)))
            if mark:d.point((20+x,20+y),fill=shade(metal,1 if (x+y)%2 else .84))
    if i>=6:
        for y in range(5):
            for x in (y,7-y):d.point((20+x,20+y),fill=shade(metal,1.1))
    rect(d,23,24,2,2,eye)
    for x,y in [(44,20),(36,52)]:
        rect(d,x,y,4,2,shade(metal,.8));rect(d,x,y+8,4,1,metal);rect(d,x,y+9,4,3,skin)
    for x,y in [(4,20),(20,52)]:
        rect(d,x,y+7,4,5,shade(cloth,.42));rect(d,x,y+7,4,1,metal)
    # Outer jacket shoulders and back embroidery, UV-correct.
    for x,y in [(44,36),(52,52)]:rect(d,x,y,4,2,metal)
    for y in range(7):d.point((35+(y%3),37+y),fill=metal)
    im.save(A/f'royal_{i}.png')
print('Generated 12 original deterministic skins; stable IDs.')
