#!/usr/bin/env python3
"""Original deterministic pixel art and procedural audio. Requires Pillow, NumPy, ffmpeg, ffprobe."""
from pathlib import Path
from PIL import Image,ImageDraw
import numpy as np, json, subprocess, hashlib
ROOT=Path(__file__).resolve().parents[1]; A=ROOT/'src/main/resources/assets/eternalfriends'
for folder in ('textures/entity','textures/item','models/item','lang','sounds'):(A/folder).mkdir(parents=True,exist_ok=True)
def box(d,x,y,w,h,c):d.rectangle((x,y,x+w-1,y+h-1),fill=c)
palettes=[((31,52,87),(73,185,240),(235,194,98),(95,62,35)),((42,33,82),(178,150,255),(202,211,234),(38,32,55)),((100,28,44),(229,71,94),(248,191,92),(57,26,20)),((31,78,111),(142,228,250),(204,238,250),(222,231,238)),((22,78,61),(87,213,151),(238,192,87),(66,42,27)),((35,27,49),(175,89,237),(194,158,230),(29,23,40))]
def shade(c,k):return tuple(max(0,min(255,round(v*k))) for v in c)
def cube(d,x,y,w,h,depth,c):
    box(d,x+depth,y,w,depth,shade(c,1.13));box(d,x+depth+w,y,w,depth,shade(c,.75));
    for offset,width,factor in [(0,depth,.85),(depth,w,1),(depth+w,depth,.78),(2*depth+w,w,.68)]:box(d,x+offset,y+depth,width,h,shade(c,factor))
for i in range(12):
    coat,gem,gold,hair=palettes[i%6];female=i>=6;skin=[(223,181,143),(238,204,170),(192,139,103),(242,210,186),(208,160,125),(174,124,105)][i%6]
    im=Image.new('RGBA',(64,64));d=ImageDraw.Draw(im)
    cube(d,0,0,8,8,8,skin);cube(d,16,16,8,12,4,coat);cube(d,40,16,4,12,4,coat);cube(d,32,48,4,12,4,coat);cube(d,0,16,4,12,4,shade(coat,.68));cube(d,16,48,4,12,4,shade(coat,.68))
    box(d,8,0,8,8,hair);box(d,8,8,8,2,hair);box(d,0,8,8,4 if female else 3,hair);box(d,16,8,8,4 if female else 3,hair);box(d,24,8,8,8,hair)
    if female:box(d,8,10,1,5,hair);box(d,15,10,1,5,hair)
    else:box(d,8,10,2,1,hair);box(d,14,10,2,1,hair)
    box(d,9,11,2,1,(247,241,229));box(d,13,11,2,1,(247,241,229));box(d,10,11,1,1,gem);box(d,13,11,1,1,gem);box(d,11,14,2,1,shade(skin,.7))
    for x in (32,40,48,56):box(d,x,9,8,1,gold)
    for x in (40,43,47):box(d,x,7 if x==43 else 8,1,2 if x==43 else 1,gold)
    box(d,43,8,1,1,gem)
    # Coat front, embroidery, sash, clasp, back heraldry
    box(d,20,20,8,1,gold);box(d,20,21,1,11,gold);box(d,27,21,1,11,gold)
    for j in range(5):box(d,21+j,21+j,1,1,gold)
    box(d,23,24,2,2,gem);box(d,20,28,8,1,shade(gold,.8));box(d,23,28,2,1,gold)
    box(d,32,21,8,1,gold);box(d,35,23,2,5,gem);box(d,34,24,4,2,gold)
    for x,y in ((44,20),(36,52)):
        box(d,x,y,4,2,gold);box(d,x,y+8,4,1,gold);box(d,x,y+9,4,3,skin)
    for x,y in ((4,20),(20,52)):
        box(d,x,y+7,4,5,shade(coat,.42));box(d,x,y+7,4,1,gold)
    im.save(A/f'textures/entity/royal_{i}.png')
for name in ('golden_letter','covenant_seal'):
    im=Image.new('RGBA',(16,16));d=ImageDraw.Draw(im)
    if name=='golden_letter':
        box(d,1,4,14,9,(113,69,30));box(d,2,3,12,9,(238,187,71));box(d,3,4,10,7,(255,224,137));d.line([(2,4),(8,8),(13,4)],fill=(169,107,38),width=1);d.ellipse((6,7,10,11),fill=(132,34,52));box(d,8,8,1,2,(255,205,93))
        sheet=Image.new('RGBA',(16,16*6));
        for frame in range(6):
            f=im.copy();fd=ImageDraw.Draw(f);x=3+frame*2;fd.point((x,4),fill=(255,255,231));fd.point((x-1,5),fill=(255,245,185));sheet.paste(f,(0,16*frame))
        sheet.save(A/'textures/item/golden_letter.png');(A/'textures/item/golden_letter.png.mcmeta').write_text(json.dumps({'animation':{'frametime':4,'interpolate':True}},indent=2))
    else:
        d.ellipse((1,1,14,14),fill=(120,72,28));d.ellipse((2,2,13,13),fill=(242,188,71));d.ellipse((4,4,11,11),fill=(34,52,97));d.polygon([(8,3),(12,8),(8,12),(4,8)],fill=(92,202,244));box(d,7,6,2,4,(218,250,255));im.save(A/'textures/item/covenant_seal.png')
    (A/f'models/item/{name}.json').write_text(json.dumps({'parent':'minecraft:item/generated','textures':{'layer0':f'eternalfriends:item/{name}'}},indent=2))
# Real Vorbis files, deliberately only the events wired in this foundation.
SR=44100; manifest=[]; events={}
for event,duration,stereo,count in [('covenant.summon',2.4,False,1),('soul.pulse',.85,True,3),('soul.collapse',1.5,True,1),('soul.recover',1.6,True,1),('progression.level',1.5,False,3)]:
    names=[]
    for variant in range(count):
        rng=np.random.default_rng(500+sum(map(ord,event))+variant);t=np.arange(round(SR*duration))/SR;x=np.zeros_like(t)
        if 'pulse' in event or 'collapse' in event:
            for start,freq in [(0,65+variant*5),(.23,52+variant*3)]:
                local=t-start;env=np.where(local>=0,np.exp(-np.maximum(local,0)*15)*(1-np.exp(-np.maximum(local,0)*120)),0);x+=env*(np.sin(2*np.pi*freq*t)+.22*np.sin(2*np.pi*freq*2*t))
            if 'collapse' in event:x+=.26*rng.normal(size=t.size)*np.exp(-t*7)+.35*np.sin(2*np.pi*(320*t-70*t*t))*np.exp(-t*3)
        else:
            notes=([261.63,329.63,392,523.25] if 'summon' in event else [392,493.88,587.33,783.99]);
            for j,freq in enumerate(notes):
                local=t-j*.19;pos=np.maximum(local,0);env=np.where(local>=0,(1-np.exp(-pos*40))*np.exp(-pos*3.4),0);freq*=1+variant*.025;x+=env*(np.sin(2*np.pi*freq*pos)+.27*np.sin(2*np.pi*2*freq*pos)+.09*np.sin(2*np.pi*3*freq*pos))
        fade=np.minimum(1,t/.025)*np.minimum(1,(duration-t)/.09);x*=np.maximum(0,fade);x*=.55/max(np.max(np.abs(x)),1e-9)
        data=np.stack([x,np.roll(x,24)*.96],axis=-1) if stereo else x;data=np.asarray(data,dtype='<f4');rel=event.replace('.','/')+f'_{variant+1}';path=A/'sounds'/f'{rel}.ogg';path.parent.mkdir(parents=True,exist_ok=True)
        subprocess.run(['ffmpeg','-v','error','-y','-f','f32le','-ar',str(SR),'-ac',str(2 if stereo else 1),'-i','pipe:0','-c:a','libvorbis','-q:a','5',str(path)],input=data.tobytes(),check=True)
        probe=json.loads(subprocess.check_output(['ffprobe','-v','error','-show_streams','-of','json',str(path)]))['streams'][0];decoded=np.frombuffer(subprocess.check_output(['ffmpeg','-v','error','-i',str(path),'-f','f32le','-']),dtype='<f4');peak=float(np.max(np.abs(decoded)));assert probe['codec_name']=='vorbis' and probe['channels']==(2 if stereo else 1) and float(probe['duration'])>0 and decoded.size and np.isfinite(decoded).all() and 0<peak<1
        names.append('eternalfriends:'+rel);manifest.append({'event':event,'file':f'sounds/{rel}.ogg','codec':probe['codec_name'],'channels':probe['channels'],'duration_seconds':float(probe['duration']),'decoded_peak_dbfs':round(20*np.log10(peak),2),'sha256':hashlib.sha256(path.read_bytes()).hexdigest(),'method':'original deterministic oscillator/noise synthesis','file_decode':'PASS','minecraft_playback':'NOT TESTED'})
    events[event]={'sounds':names}
(A/'sounds.json').write_text(json.dumps(events,indent=2));(ROOT/'docs/audio-manifest.json').write_text(json.dumps(manifest,indent=2))
print(f'PASS generated and decoded {len(manifest)} Vorbis files; 12 original skins; 2 item textures.')
