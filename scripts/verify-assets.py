#!/usr/bin/env python3
from pathlib import Path
from PIL import Image
import json, re, hashlib, subprocess
import numpy as np
P=Path(__file__).resolve().parents[1];A=P/'src/main/resources/assets/eternalfriends';J=P/'src/main/java/com/thirteenalter/eternalfriends'
jsons=list(A.rglob('*.json'))+list(A.rglob('*.mcmeta'))
for f in jsons:json.loads(f.read_text())
skins=sorted((A/'textures/entity').glob('*.png'));assert len(skins)==12
assert len({hashlib.sha256(f.read_bytes()).hexdigest() for f in skins})==12
for f in skins:
    with Image.open(f) as im:im.load();assert im.size==(64,64) and im.mode=='RGBA' and im.getbbox()
for name,size in [('golden_letter',(16,96)),('covenant_seal',(16,16))]:
    with Image.open(A/f'textures/item/{name}.png') as im:im.load();assert im.size==size
    assert json.loads((A/f'models/item/{name}.json').read_text())['textures']['layer0']=='eternalfriends:item/'+name
lang=[json.loads((A/f'lang/{l}.json').read_text()) for l in ('en_us','id_id')];assert lang[0].keys()==lang[1].keys()
for k in lang[0]:assert lang[0][k].count('%s')==lang[1][k].count('%s')
source='\n'.join(f.read_text() for f in J.rglob('*.java'));keys=set(re.findall(r'"(message\.eternalfriends\.[a-z_]+)"',source));assert keys<=lang[0].keys(),keys-lang[0].keys()
for n in range(1,4):assert f'message.eternalfriends.distress.{n}' in lang[0]
events=json.loads((A/'sounds.json').read_text());assert set(events)==set(re.findall(r'=sound\("([a-z.]+)"\)',(J/'EternalFriends.java').read_text()))
manifest=json.loads((P/'docs/audio-manifest.json').read_text());paths={m['file']:m for m in manifest};count=0
for event,desc in events.items():
    for name in desc['sounds']:
        assert name.startswith('eternalfriends:');rel='sounds/'+name.split(':')[1]+'.ogg';f=A/rel;m=paths[rel];assert f.is_file() and m['event']==event and hashlib.sha256(f.read_bytes()).hexdigest()==m['sha256']
        probe=json.loads(subprocess.check_output(['ffprobe','-v','error','-show_streams','-of','json',str(f)]))['streams'][0];assert probe['codec_name']=='vorbis' and int(probe['channels'])==m['channels'] and float(probe['duration'])>0
        x=np.frombuffer(subprocess.check_output(['ffmpeg','-v','error','-i',str(f),'-f','f32le','-']),dtype='<f4');assert x.size and np.isfinite(x).all() and 0<np.max(np.abs(x))<1;count+=1
assert count==len(manifest)==len(list((A/'sounds').rglob('*.ogg')))
for event in ('soul.pulse','progression.level'):assert len(events[event]['sounds'])==3
print(f'PASS A01: {len(jsons)} resource JSON files parsed; 12 distinct 64x64 skins; item textures and models; {len(lang[0])} matching translation keys.')
print(f'PASS A02: {count} real Vorbis files decoded, hashes and event references validated; non-silent, finite, no clipping. Runtime NOT TESTED.')

import runpy
runpy.run_path(str(P/"scripts/verify-geo.py"), run_name="__main__")
