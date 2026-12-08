import sys
from PIL import Image, ImageDraw, ImageFont
S, OUT, FONT = sys.argv[1], sys.argv[2], sys.argv[3]
W, H = 1080, 1920
PAPER, INK, MUTED, AMBER = (236,236,230), (26,28,29), (96,99,100), (244,194,74)
shots = [
  ("p7",  "Type it. Get the answer.", "Search calculates as you type"),
  ("p4",  "EMI in seconds", "Home, car and personal loans"),
  ("p5",  "See where your money goes", "Interest split, balance and amortisation"),
  ("p8",  "GST, done right", "New 5%, 18% and 40% slabs, CGST and SGST"),
  ("p11", "Watch savings grow", "Compound interest, FD and RD"),
  ("p1",  "16 tools, one tap away", "Finance, health and everyday maths"),
]
head = ImageFont.truetype(f"{FONT}/instrument_sans_700.ttf", 76)
sub  = ImageFont.truetype(f"{FONT}/instrument_sans_500.ttf", 40)
for i,(name,title,line) in enumerate(shots,1):
    c = Image.new("RGB",(W,H),PAPER); d = ImageDraw.Draw(c)
    d.rounded_rectangle((90,118,170,128),5,fill=AMBER)
    d.text((90,160),title,font=head,fill=INK)
    d.text((90,262),line,font=sub,fill=MUTED)
    s = Image.open(f"{S}/{name}.png").convert("RGB")
    s = s.crop((0,96,s.width,s.height-60))           # drop status bar and gesture bar
    sh = H-380; sw = round(s.width*sh/s.height)
    s = s.resize((sw,sh),Image.LANCZOS)
    x = (W-sw)//2; y = 370
    m = Image.new("L",(sw,sh),0); ImageDraw.Draw(m).rounded_rectangle((0,0,sw,sh),44,fill=255)
    d.rounded_rectangle((x-10,y-10,x+sw+10,y+sh+60),54,fill=INK)
    c.paste(s,(x,y),m)
    c.save(f"{OUT}/{i:02d}-{name}.png")
print("done")
