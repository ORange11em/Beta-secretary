"""Run at repository root with ImageMagick installed."""
import json, subprocess, hashlib
from pathlib import Path
res=Path('app/src/main/res/drawable-nodpi')
rows=json.loads(Path('app/src/main/assets/beta_manifest.json').read_text())
expected=set('today plan care finance chat profile backup workout food water checkin sleep health progress closet'.split())
slots='morning work evening relax night'.split()
assert {(r['screenId'],r['timeSlot']) for r in rows}=={(s,t) for s in expected for t in slots}
assert len(rows)==5*len(expected)==len({r['outfitId'] for r in rows})
seen=set()
files=[]
for r in rows:
    path=res/r['asset']
    assert path.name==f"beta_{r['screenId']}_{slots.index(r['timeSlot'])}.webp"
    pixels=subprocess.check_output(['convert',str(path),'-resize','64x64','-depth','8','rgba:-'])
    assert min(pixels[3::4])<8 and max(pixels[3::4])>230
    seen.add(hashlib.sha256(pixels).digest())
    files.append(str(path))
assert len(seen)==len(rows)
subprocess.run(['montage',*files,'-background','#FFF9F4','-tile','5x','-geometry','112x124+4+4','docs/looks.jpg'],check=True)
print(len(rows),'unique images')
mini=[]
for r in rows:
    path=res/r["chibiAsset"]
    assert path.name==r['asset'].replace("beta_", "chibi_")
    pixels=subprocess.check_output(['convert',str(path),'-resize','64x64','-depth','8','rgba:-'])
    assert min(pixels[3::4])<8 and max(pixels[3::4])>230
    seen.add(hashlib.sha256(pixels).digest())
    mini.append(str(path))
assert len(seen)==2*len(rows)
subprocess.run(['montage',*mini,'-background','#FFF9F4','-tile','5x','-geometry','112x124+4+4','docs/chibi.jpg'],check=True)
print(len(mini),'unique stickers')
