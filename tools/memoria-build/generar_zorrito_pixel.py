#!/usr/bin/env python3
"""Original pixel-native sprites; no resampling or antialiasing in production."""
from pathlib import Path
import hashlib, json
from PIL import Image, ImageDraw
ROOT=Path(__file__).resolve().parents[2]
ART=ROOT/'content/memoria/fox/pixel'
RES=ROOT/'feature/historia/src/main/res/drawable-nodpi'
N=48
PIVOT=(26,43)
PALETTE={'outline':'#343239','grey':'#98918D','back':'#777479','shadow':'#625E63','light':'#B6ADA6','cream':'#F5EFE5','creamShadow':'#D9CDC0','dark':'#454149','ear':'#A68E82','green':'#1F644C','greenLight':'#49815D','greenDark':'#174B3B','ink':'#302D34','amber':'#D6AC72','glass':'#A9C8C0','shine':'#FFFFFF'}
# Head offset, tail variation, eye (open/blink/look), forepaw gesture, accessory.
CLIPS={
 'idle': (True,0,[200,200,180,200],[(0,0,'open',0,''),(-1,1,'open',0,''),(-1,2,'blink',0,''),(0,1,'open',0,'')]),
 'search': (True,0,[180,180,200,180,180,240],[(0,0,'look',1,'lens'),(0,1,'look',2,'lens'),(1,2,'look',3,'lens'),(1,1,'blink',3,'lens'),(0,0,'look',2,'lens'),(-1,1,'open',1,'lens')]),
 'found': (False,5,[120,120,140,160,180,250],[(0,0,'open',0,''),(-1,1,'open',1,''),(-2,2,'happy',2,''),(-2,1,'happy',3,''),(-1,0,'happy',2,''),(0,0,'happy',1,'')]),
 'reflect': (True,0,[300,350,180,350],[(0,0,'look',1,''),(1,1,'look',2,''),(1,2,'blink',2,''),(0,2,'open',1,'')]),
}
def sprite(spec):
    dy,tail,eye,gesture,prop=spec
    im=Image.new('RGBA',(N,N)); d=ImageDraw.Draw(im)
    def poly(points,c): d.polygon(points,fill=PALETTE[c])
    def line(points,c): d.line(points,fill=PALETTE[c],width=1)
    def rect(coords,c): d.rectangle(coords,fill=PALETTE[c])
    def hp(points,c): poly([(x,y+dy) for x,y in points],c)
    def hr(coords,c): x,y,X,Y=coords; rect((x,y+dy,X,Y+dy),c)
    # Tail: rooted at same hip; only tip changes position.
    t=tail
    poly([(21,30),(15,29),(11,25-t),(6,24-t),(3,27-t),(3,33-t),(6,38),(12,41),(21,40),(25,35)],'outline')
    poly([(20,31),(15,30),(10,26-t),(6,25-t),(4,28-t),(4,33-t),(7,37),(12,40),(20,39),(23,35)],'back')
    poly([(6,25-t),(4,28-t),(4,33-t),(7,37),(9,36),(9,32-t),(12,30-t),(10,27-t)],'cream')
    poly([(9,36),(14,38),(20,37),(22,35),(20,39),(12,40),(7,37)],'shadow')
    line([(12,30-t),(14,32),(17,33)],'light')
    # Torso and stable grounded hind paw.
    poly([(22,23),(32,24),(36,29),(36,36),(33,40),(33,42),(31,43),(19,43),(16,41),(16,34),(18,28)],'outline')
    poly([(22,25),(31,25),(34,29),(35,35),(32,39),(30,41),(19,42),(17,40),(17,34),(19,29)],'grey')
    poly([(19,30),(23,29),(25,32),(23,36),(20,37),(20,41),(18,40),(17,35)],'back')
    poly([(28,27),(32,26),(34,31),(34,35),(31,39),(27,39),(25,36)],'cream')
    poly([(25,35),(27,38),(31,38),(31,40),(26,41),(24,39)],'creamShadow')
    poly([(19,39),(23,38),(26,39),(27,42),(25,43),(19,43),(17,41)],'outline')
    poly([(19,40),(23,39),(25,40),(25,42),(19,42),(18,41)],'dark')
    # Far paw always anchors the baseline at (26,43).
    poly([(30,36),(34,36),(35,41),(34,43),(28,43),(27,41)],'outline')
    poly([(31,37),(33,37),(34,41),(33,42),(29,42),(29,40)],'dark')
    # Head: tall triangular ears, elongated muzzle; identical shape across frames.
    hp([(17,6),(19,5),(25,11),(30,10),(34,4),(36,4),(39,14),(38,18),(40,22),(44,23),(45,26),(43,29),(36,30),(31,28),(23,29),(17,25),(15,20),(16,15)],'outline')
    hp([(18,7),(19,7),(25,13),(31,12),(35,6),(38,14),(36,18),(39,23),(43,24),(43,27),(41,28),(36,29),(31,27),(24,28),(18,24),(16,20),(17,15)],'grey')
    hp([(19,9),(23,14),(19,16)],'ear'); hp([(35,8),(37,14),(33,14)],'ear')
    hp([(18,16),(22,14),(27,14),(29,17),(25,20),(21,21),(18,20)],'back')
    hp([(25,14),(29,13),(32,15),(29,17),(26,17)],'light')
    hp([(18,22),(23,23),(27,21),(32,20),(36,21),(39,24),(43,24),(43,27),(40,28),(35,28),(31,26),(25,27),(21,25)],'cream')
    hp([(22,26),(26,26),(30,24),(34,26),(38,27),(41,26),(43,27),(40,28),(35,28),(31,27),(25,28)],'creamShadow')
    hr((42,24,44,25),'ink'); hr((43,26,43,26),'ink')
    if eye=='blink': hp([(32,19),(35,19),(36,18),(35,20),(32,20)],'ink')
    elif eye=='happy': hp([(31,20),(32,18),(34,17),(36,19),(35,19),(34,18),(33,19),(33,20)],'ink')
    else:
        hr((32 if eye=='look' else 31,17,35,20),'ink'); hr((34,17,34,17),'shine')
    hr((36,25,39,25),'ink')
    # Scarf knot and folds, locked to neck.
    hp([(22,27),(27,28),(32,27),(35,28),(34,31),(29,33),(25,32),(21,35),(21,30)],'outline')
    hp([(23,28),(27,29),(32,28),(34,29),(33,30),(29,32),(25,31),(22,33),(22,30)],'green')
    hp([(24,29),(28,30),(32,29),(29,31),(26,30)],'greenLight')
    hp([(22,31),(24,31),(23,33),(22,33)],'greenDark')
    # Gesture changes the near foreleg, never the logical foot pivot.
    if gesture==0:
        poly([(25,33),(28,33),(29,39),(28,42),(24,42),(23,40)],'outline')
        poly([(25,34),(27,34),(28,39),(27,41),(24,41),(24,39)],'dark')
    else:
        x=33+gesture; y=34-gesture*2
        poly([(25,33),(28,32),(30,y+2),(x-1,y-1),(x+1,y),(x+1,y+3),(31,y+5),(28,37),(25,37)],'outline')
        poly([(26,33),(28,33),(31,y+3),(x,y),(x,y+2),(30,y+5),(27,36),(26,36)],'dark')
        if prop=='lens':
            # Small magnifier held in paw, within this character's silhouette extent.
            cx=39+min(gesture,2); cy=35-gesture
            line([(x,y+1),(cx,cy+3)],'amber')
            poly([(cx-2,cy-4),(cx+2,cy-4),(cx+4,cy-2),(cx+4,cy+2),(cx+2,cy+4),(cx-2,cy+4),(cx-4,cy+2),(cx-4,cy-2)],'outline')
            poly([(cx-2,cy-3),(cx+2,cy-3),(cx+3,cy-2),(cx+3,cy+2),(cx+2,cy+3),(cx-2,cy+3),(cx-3,cy+2),(cx-3,cy-2)],'amber')
            rect((cx-2,cy-2,cx+2,cy+2),'glass'); rect((cx-2,cy-2,cx-1,cy-2),'shine')
    return im

def generate():
    (ART/'frames').mkdir(parents=True,exist_ok=True); RES.mkdir(parents=True,exist_ok=True)
    manifest={'version':1,'license':'GPL-3.0-or-later','cell':[N,N],'pivot':list(PIVOT),'logicalBounds':[0,0,N,N],'palette':PALETTE,'clips':{}}
    def entry(path): return {'path':str(path.relative_to(ROOT)),'sha256':hashlib.sha256(path.read_bytes()).hexdigest()}
    for name,(loop,stable,durations,specs) in CLIPS.items():
        sheet=Image.new('RGBA',(N*len(specs),N)); frames=[]
        for i,s in enumerate(specs):
            im=sprite(s); path=ART/'frames'/f'{name}_{i:02d}.png'; im.save(path,optimize=True)
            sheet.paste(im,(i*N,0)); frames.append(entry(path))
        path=RES/f'memoria_fox_pixel_{name}.png'; sheet.save(path,optimize=True)
        manifest['clips'][name]={'loop':loop,'stableFrame':stable,'durationsMs':durations,'frames':frames,'sheet':entry(path)}
    (ART/'manifest.json').write_text(json.dumps(manifest,indent=2)+'\n')
    # Review sheet only; nearest-neighbor enlargement, no APK copy.
    preview=Image.new('RGB',(6*192+105,4*202),'#F7F6F2'); labels=ImageDraw.Draw(preview)
    for row,name in enumerate(CLIPS):
        with Image.open(RES/f'memoria_fox_pixel_{name}.png') as source:
            enlarged=source.resize((source.width*4,source.height*4),Image.Resampling.NEAREST)
        preview.paste(enlarged,(100,row*202),enlarged)
        labels.text((8,row*202+90),name,fill='#343239')
    preview.save(ART/'preview.png',optimize=True)

if __name__=='__main__': generate()
