"""Generate one shared original Kláber card sheet per suit from the game's own art."""
from pathlib import Path
from PIL import Image,ImageDraw,ImageFont,ImageEnhance
import math
ROOT=Path(__file__).resolve().parents[1]
OUT=ROOT/'hosting/assets/deck'
OUT.mkdir(parents=True,exist_ok=True)
W,H=192,292
RANKS=['7','8','9','10','U','O','K','A']
INK=['#764522','#226443','#92601d','#a32838']
PAPER='#fff1d2'
serif='/usr/share/fonts/truetype/dejavu/DejaVuSerif-Bold.ttf'
FONT=ImageFont.truetype(serif,34)
SMALL=ImageFont.truetype(serif,29)
def symbol(d,x,y,size,s):
    color=INK[s]
    def pt(a,b):return (x+a*size,y+b*size)
    def ellipse(a,b,c,e,fill):d.ellipse([pt(a,b),pt(c,e)],fill=fill)
    def poly(points,fill):d.polygon([pt(a,b) for a,b in points],fill=fill)
    if s==0:
        ellipse(-.61,-.48,.61,.92,color)
        d.rounded_rectangle([pt(-.76,-.72),pt(.76,-.13)],radius=size*.17,fill='#493522')
        poly([(-.09,-.65),(-.07,-1),(.2,-.92),(.12,-.64)],'#493522')
        for q in (-.38,0,.38):d.line([pt(q-.13,-.65),pt(q+.12,-.23)],fill='#ad8550',width=max(1,int(size*.08)))
    elif s==1:
        poly([(0,-1),(-.53,-.68),(-.88,-.25),(-.78,.26),(-.4,.61),(0,.72),(.4,.61),(.78,.26),(.88,-.25),(.53,-.68)],color)
        d.line([pt(0,-.7),pt(0,.96)],fill='#d4c695',width=max(1,int(size*.09)))
        for v in (-.35,.04,.3):
            for side in (-1,1):d.line([pt(0,v+.23),pt(side*.48,v)],fill='#d4c695',width=max(1,int(size*.055)))
    elif s==2:
        ellipse(-.78,-.75,.78,.81,color);ellipse(-.40,-.48,-.02,-.1,'#e1ba64')
        d.line([pt(-.67,.33),pt(.67,.33)],fill='#5b3e20',width=max(1,int(size*.12)))
        ellipse(-.14,.42,.14,.67,'#5b3e20');d.rounded_rectangle([pt(-.16,-1),pt(.16,-.65)],radius=size*.08,fill='#5b3e20')
    else:
        ellipse(-.87,-.76,.08,.28,color);ellipse(-.08,-.76,.87,.28,color)
        poly([(-.79,-.08),(0,.95),(.79,-.08),(0,-.28)],color)
def face(s,r):
    im=Image.new('RGB',(W,H),PAPER);d=ImageDraw.Draw(im)
    d.rounded_rectangle((1,1,W-2,H-2),radius=12,fill=PAPER,outline='#946e3a',width=2)
    d.rounded_rectangle((6,6,W-7,H-7),radius=8,outline='#d7bf8c',width=1)
    if 4<=r<=6:
        # The existing deck has three different rank figures. Use the head and
        # body without their preprinted rank/suit; clean indices are drawn once.
        src=Image.open(ROOT/'hosting/assets'/f'court_{[2,1,3][r-4]}.webp').convert('RGB')
        half=src.crop((104,3,354,300)).resize((132,140),Image.Resampling.LANCZOS)
        # Match the underlying paper without covering artwork with bulky labels.
        im.paste(half,(52,6));im.paste(half.rotate(180),(8,H-146))
        d=ImageDraw.Draw(im)
        d.line((43,H//2,W-43,H//2),fill='#b58c53',width=1)
    elif r==7:
        symbol(d,W//2,H//2,49,s)
        d.rounded_rectangle((41,89,W-42,H-90),radius=38,outline='#c6a674',width=2)
    else:
        count=r+7
        pairs=count//2
        for row in range(pairs):
            y=76+(H-152)*row/max(1,pairs-1)
            for x in (65,127):symbol(d,x,y,15 if pairs<5 else 13,s)
        if count%2:symbol(d,W//2,H//2,12,s)
    # Reserve a simple index column in the paper rather than overprinting an old card.
    d=ImageDraw.Draw(im)
    f=SMALL if r==3 else FONT
    d.text((12,8),RANKS[r],font=f,fill=INK[s],stroke_width=0)
    symbol(d,27,56,12,s)
    corner=im.crop((6,6,47,75)).rotate(180)
    im.paste(corner,(W-47,H-75))
    return im
for s in range(4):
    row=Image.new('RGB',(W*8,H),PAPER)
    for r in range(8):row.paste(face(s,r),(W*r,0))
    row.save(OUT/f'suit-{s}.webp',quality=84,method=6)
