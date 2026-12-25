import math
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter

BASE = Path(__file__).resolve().parents[1] / 'app/src/main/res'
SIZE = 1024


def gradient(inner, outer):
    image = Image.new('RGBA', (SIZE, SIZE))
    pixels = image.load()
    for y in range(SIZE):
        for x in range(SIZE):
            t = min(1, math.hypot(x - 270, y - 190) / 1050)
            pixels[x, y] = tuple(round(a + (b-a)*t) for a,b in zip(inner,outer)) + (255,)
    return image


def foreground():
    image = Image.new('RGBA', (SIZE,SIZE))
    d = ImageDraw.Draw(image)
    d.arc((610,365,855,630), 250, 115, fill='#D99546', width=42)
    d.arc((624,376,848,616), 250, 110, fill='#FFE0A5', width=12)
    d.rounded_rectangle((238,321,752,679), radius=120, fill='#B96D2B')
    mask = Image.new('L',(SIZE,SIZE))
    ImageDraw.Draw(mask).rounded_rectangle((231,302,744,650),radius=118,fill=255)
    fill = Image.new('RGBA',(SIZE,SIZE))
    fd = ImageDraw.Draw(fill)
    for y in range(SIZE):
        t = max(0,min(1,(y-302)/348))
        fd.line((0,y,SIZE,y),fill=(255,round(215-70*t),round(153-61*t),255))
    fill.putalpha(mask)
    image.alpha_composite(fill)
    d = ImageDraw.Draw(image)
    d.polygon([(315,612),(291,743),(434,645)],fill='#E8A552')
    d.line([(307,704),(328,633),(401,635)],fill='#FFDFA3',width=7)
    d.arc((251,317,724,550),180,305,fill='#FFF0CD',width=8)
    for i,h in enumerate([60,106,160,106,60]):
        x = 377 + i*51
        d.rounded_rectangle((x,475-h/2,x+22,475+h/2),radius=11,fill='#57372E')
        d.rounded_rectangle((x+2,475-h/2+2,x+18,475+h/2-5),radius=8,fill='#714934')
    for i,x in enumerate([419,489,559]):
        pts = [(x+math.sin(t/16+i)*13, 249-t) for t in range(65)]
        d.line(pts,fill='#84E0C5',width=12)
    d.ellipse((677,214,728,265),fill='#CFF6E6')
    d.ellipse((688,225,717,254),fill='#4DBF9D')
    return image


def master(light=False):
    background = gradient((255,250,231),(226,214,196)) if light else gradient((62,47,52),(14,12,22))
    glow = Image.new('RGBA',(SIZE,SIZE))
    ImageDraw.Draw(glow).ellipse((140,175,863,844),fill=(214,153,74,38 if light else 40))
    background.alpha_composite(glow.filter(ImageFilter.GaussianBlur(100)))
    ring = ImageDraw.Draw(background)
    ring.rounded_rectangle((66,66,958,958),radius=225,outline=(177,123,66,45) if light else (255,225,177,38),width=3)
    ring.arc((137,126,887,876),210,287,fill=(255,220,160,80),width=3)
    fg = foreground()
    shadow = Image.new('RGBA',(SIZE,SIZE))
    shadow.putalpha(fg.getchannel('A').filter(ImageFilter.GaussianBlur(26)).point(lambda a: int(a*.3)))
    background.alpha_composite(shadow,(0,26))
    background.alpha_composite(fg)
    return background


def main():
    dark, light = master(), master(True)
    dark.save(BASE/'drawable-nodpi/brand_mark.png',optimize=True)
    light.save(BASE/'drawable-nodpi/brand_mark_light.png',optimize=True)
    for dpi,px in [('mdpi',48),('hdpi',72),('xhdpi',96),('xxhdpi',144),('xxxhdpi',192)]:
        art = dark.resize((px,px),Image.Resampling.LANCZOS)
        art.convert('RGB').save(BASE/f'mipmap-{dpi}/ic_launcher.png')
        mask = Image.new('L',(px,px))
        ImageDraw.Draw(mask).ellipse((0,0,px-1,px-1),fill=255)
        art.putalpha(mask)
        art.save(BASE/f'mipmap-{dpi}/ic_launcher_round.png')
    canvas = Image.new('RGBA',(432,432))
    fg = foreground().resize((330,330),Image.Resampling.LANCZOS)
    canvas.alpha_composite(fg,(51,51))
    canvas.save(BASE/'drawable-nodpi/ic_launcher_fg.png')
    print('New coffee / speech / waveform identity written in dark and light variants.')

if __name__ == '__main__':
    main()
