import sys; sys.path.insert(0, '/home/claude/travail/lot23')
from compteur import *
from bustes2 import buste2
import bustes as B1
from fontaine import fontaine
from PIL import Image, ImageDraw, ImageFont
F = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf', 17); f2 = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf', 14)
W = Image.new('RGBA', (1300, 1300), (139, 139, 139, 255)); d = ImageDraw.Draw(W)
def titre(t, x, y): d.text((x, y), t, font=F, fill=(255, 255, 255))
def note(t, x, y): d.text((x, y), t, font=f2, fill=(240, 240, 240))
titre('1 · Cadence meter (1 block): items or fluid go in at the back, out at the front', 10, 8)
W.alpha_composite(vue(compteur(), .85, (25, 215), 320), (10, 30)); W.alpha_composite(vue(compteur(), .85, (25, 135), 320), (330, 30))
note('right side: total on number rolls', 60, 345); note('left side: rate dial (per minute)', 390, 345)
for i, t in enumerate(['Belt, chute, funnel, arm or pipe → meter → chest, tank, machine',
                       'Passes everything through (blocked if the output is full)', 'Display link source: per minute, per hour, total',
                       'Top button: reset the total', 'Comparator: rate scaled 0-15 (optional)']):
    note('• ' + t, 680, 70 + i * 26)
titre('3 · Busts of the Empire (1 block): Emperor, High Priestess, Centurion, Engineer', 10, 380)
for i, f in enumerate(('emperor', 'priestess', 'centurion', 'engineer')):
    W.alpha_composite(vue(buste2(f), 1.0, (10, 205), 280, dy=-1), (10 + i * 250, 405))
col = [dict(e) for e in B1.piedestal()]
haut = buste2('emperor')
for e in haut: e['from'] = [e['from'][0], e['from'][1] + 12.4, e['from'][2]]; e['to'] = [e['to'][0], e['to'][1] + 12.4, e['to'][2]]
for e in haut:
    if 'rotation' in e: e['rotation']['origin'][1] += 12.4
W.alpha_composite(vue(col + haut, .55, (10, 205), 380, dy=-8), (1000, 385))
note('on its pedestal column', 1060, 755)
titre('4 · Airain fountain (3 × 3): marble basin, fluted column, airain bowl, water curtains', 10, 790)
W.alpha_composite(vue(fontaine(), .3, (28, 205), 500, dx=-16, dz=-16, dy=-10), (60, 800))
for i, t in enumerate(['Placed whole, like the great stained glass', 'Water animated in game (vanilla water texture)',
                       'Flows only with a water source inside, or always (setting)', 'Soft splashing sound, particles at the jets']):
    note('• ' + t, 680, 900 + i * 26)
W.save('/home/claude/travail/lot23/meter_busts_fountain.png'); print('ok')
