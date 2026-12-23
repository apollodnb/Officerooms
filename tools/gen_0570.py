"""0.57.0: more detail in the offices: things on the desks, bins, boxes, built-in cupboards, columns, rolling shelves, a
copier, room signs, sector signs, blinds, walls with a colour of their own on each side. Own designs throughout.
Run: python3 tools/gen_0570.py (uses the helpers of gen_0550.py)"""
import os
HERE = os.path.dirname(os.path.abspath(__file__))
exec(open(os.path.join(HERE, 'gen_0550.py')).read().split('GOLD = (')[0].replace('__file__', repr(os.path.join(HERE, 'gen_0550.py'))))
rnd = random.Random(1570)
C = 'office_'
NAMES.clear(); STONE.clear()
SANS = '/usr/share/fonts/truetype/dejavu/DejaVuSansCondensed-Bold.ttf'
O_ = 'office_'

flat('office_beige_plastic', (206, 200, 184), 3)
flat('office_wire', (74, 78, 84), 4)
flat('office_white_lacquer', (226, 226, 220), 2)
flat('office_column_plaster', (222, 219, 210), 3)
flat('office_brown_card', (182, 140, 96), 5)
tex('office_card_tape', lambda x, y: (212, 188, 140) if 6 <= x <= 9 else (182 + n(5), 140 + n(5), 96 + n(5)))
tex('office_binder_backs', lambda x, y: (30, 32, 36) if x % 4 == 3 else ((236, 234, 226) if 3 <= y <= 7 and x % 4 in (0, 1, 2) else ((120, 124, 128) if y == 12 and x % 4 == 1 else [(62, 84, 122), (58, 60, 66), (132, 54, 52), (70, 104, 84)][(x // 4) % 4])))
tex('office_note', lambda x, y: (240, 218, 104) if (x // 8 + y // 8) % 2 else (238, 156, 170))
tex('office_calc', lambda x, y: (150, 176, 150) if 2 <= y <= 4 and 2 <= x <= 13 else ((210, 210, 206) if y > 6 and x % 4 in (1, 2) and y % 3 else (52, 54, 60)))
# the same empty room in every frame
im = Image.new('RGBA', (32, 32), (214, 208, 190, 255)); d = ImageDraw.Draw(im)
d.polygon([(0, 31), (10, 20), (21, 20), (31, 31)], fill=(98, 100, 104, 255)); d.polygon([(0, 0), (10, 9), (21, 9), (31, 0)], fill=(232, 230, 222, 255)); d.rectangle([10, 9, 21, 20], fill=(196, 190, 170, 255)); d.rectangle([14, 13, 17, 20], fill=(24, 24, 26, 255)); d.rectangle([13, 3, 18, 5], fill=(255, 255, 250, 255)); d.rectangle([0, 0, 31, 31], outline=(60, 42, 30, 255)); im.save(f'{T}/office_photo.png')
# a month in which every day is the 14th
im = Image.new('RGBA', (32, 32), (244, 242, 234, 255)); d = ImageDraw.Draw(im); d.fontmode = '1'; d.rectangle([0, 0, 31, 8], fill=(150, 44, 40, 255)); d.text((16, 4), 'TODAY', font=ImageFont.truetype(SANS, 8), fill=(255, 255, 255, 255), anchor='mm')
for r_ in range(4):
    for c_ in range(5):
        x, y = 2 + c_ * 6, 11 + r_ * 5
        d.line([x, y, x, y + 2], fill=(50, 50, 54, 255)); d.line([x + 2, y, x + 2, y + 1], fill=(50, 50, 54, 255)); d.line([x + 4, y, x + 4, y + 2], fill=(50, 50, 54, 255)); d.point([x + 3, y + 1], fill=(50, 50, 54, 255))
im.save(f'{T}/office_calendar_14.png')

P_, W_, K_ = {"p": 'office_beige_plastic', "k": 'office_plastic_dark', "g": 'office_metal', "a": 'office_paper'}, {"w": 'office_wire', "a": 'office_paper', "n": 'office_note'}, {}
piece('letter_tray', 'Letter Trays', {**P_, "a": 'office_papers' if os.path.exists(f'{T}/office_papers.png') else 'office_paper'}, [e for k in range(3) for e in (el([3, k * 2.6, 4], [13, k * 2.6 + .5, 13], "#k"), el([3, k * 2.6 + .5, 12.4], [13, k * 2.6 + 2.2, 13], "#k"), el([3, k * 2.6 + .5, 4], [3.5, k * 2.6 + 2.6, 13], "#k"), el([12.5, k * 2.6 + .5, 4], [13, k * 2.6 + 2.6, 13], "#k"), el([4, k * 2.6 + .5, 4.6], [12, k * 2.6 + 1 + .4 * (2 - k), 12], "#a"))])
piece('binder_row', 'Row of Binders', {"f": 'office_binder_backs', "k": 'office_plastic_dark', "a": 'office_paper'}, [el([2, 0, 5], [14, 9, 13], "#k", per={"north": "#f", "up": "#a"}, uv={"north": [2, 0, 14, 12]}), el([14, 0, 5], [15, 7, 13], "#k")])
piece('desk_supplies', 'Stapler and Calculator', {**P_, "c": 'office_calc', "n": 'office_note'}, [el([3, 0, 6], [7, .8, 11], "#k", per={"up": "#c"}, uv={"up": FULL}), el([9, 0, 5], [10.6, .6, 10], "#k"), el([9, 1, 5.4], [10.6, 2, 10], "#g"), el([12, 0, 9], [14, 3.4, 11], "#k"), el([12.4, 3.4, 9.4], [12.8, 5.4, 9.8], "#n"), el([13.2, 3.4, 10], [13.6, 5, 10.4], "#g"), el([11, 0, 4.6], [13.4, .5, 7], "#n")])
piece('photo_frame', 'Framed Photograph', {"f": 'office_photo', "o": 'office_desk_top'}, [el([4.5, 0, 8], [11.5, 7, 8.8], "#o", per={"north": "#f"}, uv={"north": FULL}), el([7.4, 0, 8.8], [8.6, 4, 11], "#o")])
piece('desk_calendar', 'Desk Calendar', {"f": 'office_calendar_14', "k": 'office_plastic_dark', "a": 'office_paper'}, [el([4, 0, 7], [12, .6, 11], "#k"), el([4.4, .6, 8], [11.6, 7, 8.6], "#a", per={"north": "#f"}, uv={"north": FULL})])
bin_ = [el([5, 0, 5], [11, .5, 11], "#w"), el([5, .5, 5], [5.5, 9, 11], "#w"), el([10.5, .5, 5], [11, 9, 11], "#w"), el([5.5, .5, 5], [10.5, 9, 5.5], "#w"), el([5.5, .5, 10.5], [10.5, 9, 11], "#w")]
piece('waste_bin', 'Waste Paper Bin', W_, bin_ + [el([6, .5, 6], [10, 6, 10], "#a"), el([6.4, 6, 6.2], [8.6, 8, 8.4], "#a"), el([8, 6, 8], [9.8, 7.4, 9.8], "#n")])
piece('waste_bin_tipped', 'Tipped Waste Paper Bin', W_, [el([5, 0, 8], [11, 6, 8.5], "#w"), el([5, 0, 8.5], [11, .5, 15], "#w"), el([5, 5.5, 8.5], [11, 6, 15], "#w"), el([5, .5, 8.5], [5.5, 5.5, 15], "#w"), el([10.5, .5, 8.5], [11, 5.5, 15], "#w"), el([6, .5, 5], [8.4, 2.6, 7.4], "#a"), el([2, 0, 2], [4, 1.8, 4], "#a"), el([9.6, 0, 1.6], [11.6, 1.8, 3.6], "#a"), el([12, 0, 5], [13.6, 1.4, 6.6], "#n"), el([7, .5, 9], [10, 3, 13], "#a")])
box_ = {"c": 'office_brown_card', "t": 'office_card_tape', "f": 'office_photo', "b": 'office_binder_backs', "a": 'office_paper', "g": 'office_mug'}
piece('moving_box', 'Half-Packed Box', box_, [el([2, 0, 3], [14, .5, 13], "#c"), el([2, .5, 3], [14, 9, 3.5], "#c"), el([2, .5, 12.5], [14, 9, 13], "#c"), el([2, .5, 3.5], [2.5, 9, 12.5], "#c"), el([13.5, .5, 3.5], [14, 9, 12.5], "#c"), el([2, 8.6, .6], [14, 9, 3], "#c"), el([2, 8.6, 13], [14, 9, 15.4], "#c"), el([3, .5, 5], [7, 11, 12], "#b"), el([8, .5, 9], [13, 10.4, 9.6], "#c", per={"north": "#f"}, uv={"north": FULL}), el([9, .5, 4.4], [11.6, 9.6, 7], "#g"), el([7.4, .5, 4], [8.4, 7, 12], "#a")])
piece('moving_box_closed', 'Moving Box', box_, [el([2, 0, 3], [14, 9, 13], "#c", per={"up": "#t"}, uv={"up": FULL})])
piece('floor_papers', 'Scattered Papers', {"a": 'office_paper', "n": 'office_note'}, [el([1, 0, 2], [6, .1, 8], "#a"), el([7, .02, 1], [12, .15, 7], "#a"), el([4, .04, 7], [9, .2, 13], "#a"), el([10, .02, 9], [15, .14, 15], "#a"), el([12.4, .1, 6.4], [14.4, .3, 8.4], "#n"), el([2, 0, 12], [4, 1.6, 14], "#a")])
FAB = {"f": 'office_fabric_black', "m": 'office_chrome', "k": 'office_plastic_dark'}
piece('chair_fallen', 'Fallen Office Chair', FAB, [el([2, 2, 5], [14, 14, 7.5], "#f"), el([2.5, 0, -2], [13.5, 2.4, 5], "#f"), el([7, 7, 7.5], [9, 9, 13], "#m"), el([2, 7.2, 13], [14, 8.8, 14], "#k"), el([7.2, 2, 13], [8.8, 14, 14], "#k"), el([1.4, 7, 14], [3, 9, 15.6], "#k"), el([13, 7, 14], [14.6, 9, 15.6], "#k"), el([7, 13, 14], [9, 14.6, 15.6], "#k"), el([7, 1.4, 14], [9, 3, 15.6], "#k")])
# a clock whose second hand runs the wrong way (and whose numbers are mirrored)
im = Image.new('RGBA', (16, 16 * 30), (0, 0, 0, 0))
for k in range(30):
    f = Image.new('RGBA', (16, 16), (240, 238, 228, 255)); d = ImageDraw.Draw(f); d.rectangle([0, 0, 15, 15], outline=(40, 40, 44, 255))
    for q in range(12):
        a = q * math.pi / 6; d.point([round(7.5 + 6 * math.sin(a)), round(7.5 - 6 * math.cos(a))], fill=(60, 60, 64, 255))
    d.line([7, 7, 4, 5], fill=(24, 24, 28, 255)); d.line([7, 7, 9, 3], fill=(24, 24, 28, 255)); a = -k * math.pi / 15; d.line([7.5, 7.5, 7.5 + 5.5 * math.sin(a), 7.5 - 5.5 * math.cos(a)], fill=(200, 40, 36, 255)); im.paste(f, (0, 16 * k))
im.save(f'{T}/office_clock_back.png'); w(f'{T}/office_clock_back.png.mcmeta', {"animation": {"frametime": 20}})
piece('clock_backwards', 'Backwards Clock', {"f": 'office_clock_back', "k": 'office_plastic_dark'}, [el([3, 3, 15], [13, 13, 16], "#k", per={"north": "#f"}, uv={"north": FULL})])
# built-in cupboards: three blocks high, flush with each other
def doorleaf(x, y):
    return (150, 148, 140) if x in (0, 15) or x in (7, 8) and True else (226 + n(2), 226 + n(2), 220 + n(2))
tex('office_cupboard_low', lambda x, y: (62, 62, 66) if y == 15 else ((90, 92, 96) if x in (6, 9) and 2 <= y <= 5 else doorleaf(x, y)))
tex('office_cupboard_mid', lambda x, y: (90, 92, 96) if x in (6, 9) and 10 <= y <= 13 else doorleaf(x, y))
tex('office_cupboard_top', lambda x, y: (150, 148, 140) if y in (0, 15) else ((90, 92, 96) if x in (6, 9) and 11 <= y <= 13 else doorleaf(x, y)))
CU = {"s": 'office_white_lacquer', "a": 'office_cupboard_low', "b": 'office_cupboard_mid', "c": 'office_cupboard_top', "o": 'office_desk_top', "f": 'office_binder_backs', "d": 'office_brown_card'}
for q, lb, k in (('low', 'Built-in Cupboard (Base)', 'a'), ('mid', 'Built-in Cupboard (Middle)', 'b'), ('top', 'Built-in Cupboard (Top)', 'c')):
    piece('cupboard_' + q, lb, CU, [el([0, 0, 2], [16, 16, 16], "#s", per={"north": "#" + k}, uv={"north": FULL})])
piece('niche_mid', 'Built-in Shelf Niche', CU, [el([0, 0, 2], [.8, 16, 16], "#s"), el([15.2, 0, 2], [16, 16, 16], "#s"), el([.8, 0, 14.4], [15.2, 16, 16], "#o"), el([.8, 0, 2.4], [15.2, .8, 14.4], "#s"), el([.8, 8, 3], [15.2, 8.7, 14.4], "#s"), el([1.4, .8, 6], [8, 7.4, 13.6], "#s", per={"north": "#f", "up": "#d"}, uv={"north": [0, 0, 12, 12]}), el([9.6, .8, 7], [14, 4.6, 13], "#d"), el([5, 8.7, 6], [14.4, 15, 13.6], "#s", per={"north": "#f", "up": "#d"}, uv={"north": FULL}), el([1.4, 8.7, 8], [4, 11, 12], "#d")])
# columns
CO = {"c": 'office_column_plaster', "s": 'office_white_lacquer', "k": 'office_plastic_dark'}
piece('column', 'Office Column', CO, [el([1, 0, 1], [15, 16, 15], "#c"), el([.6, 0, .6], [2.6, 16, 2.6], "#s"), el([13.4, 0, .6], [15.4, 16, 2.6], "#s"), el([.6, 0, 13.4], [2.6, 16, 15.4], "#s"), el([13.4, 0, 13.4], [15.4, 16, 15.4], "#s")], stone=True)
piece('column_base', 'Office Column (Base)', CO, [el([1, 3, 1], [15, 16, 15], "#c"), el([0, 0, 0], [16, 3, 16], "#k"), el([.6, 3, .6], [2.6, 16, 2.6], "#s"), el([13.4, 3, .6], [15.4, 16, 2.6], "#s"), el([.6, 3, 13.4], [2.6, 16, 15.4], "#s"), el([13.4, 3, 13.4], [15.4, 16, 15.4], "#s")], stone=True)
piece('column_top', 'Office Column (Top)', CO, [el([1, 0, 1], [15, 12, 15], "#c"), el([.4, 12, .4], [15.6, 14, 15.6], "#s"), el([0, 14, 0], [16, 16, 16], "#s")], stone=True)
# copier: two blocks high with the lid and the sorter
im = Image.new('RGBA', (32, 32), (206, 202, 190, 255)); d = ImageDraw.Draw(im)
for k in range(3):
    d.rectangle([2, 3 + k * 9, 29, 10 + k * 9], fill=(190, 186, 174, 255), outline=(120, 118, 110, 255)); d.rectangle([12, 5 + k * 9, 19, 6 + k * 9], fill=(70, 72, 76, 255))
d.rectangle([0, 30, 31, 31], fill=(50, 52, 56, 255)); im.save(f'{T}/office_copier_front.png')
im = Image.new('RGBA', (32, 32), (212, 208, 196, 255)); d = ImageDraw.Draw(im); d.rectangle([3, 9, 28, 29], fill=(150, 176, 178, 255), outline=(70, 72, 76, 255)); d.rectangle([3, 1, 17, 6], fill=(40, 52, 48, 255)); d.rectangle([5, 3, 12, 4], fill=(120, 220, 150, 255)); [d.rectangle([20 + q * 3, 2, 21 + q * 3, 3], fill=c) for q, c in enumerate(((60, 170, 80, 255), (90, 92, 96, 255), (200, 60, 50, 255)))]; im.save(f'{T}/office_copier_top.png')
piece('copier', 'Office Copier', {"f": 'office_copier_front', "t": 'office_copier_top', "p": 'office_beige_plastic', "k": 'office_plastic_dark', "a": 'office_paper'}, [el([1, 0, 2], [15, 14, 15], "#p", per={"north": "#f", "up": "#t"}, uv={"north": FULL, "up": FULL}), el([1, 14, 13.6], [15, 15.4, 15], "#k"), el([-1.4, 8, 4], [1, 8.6, 12], "#k"), el([-1, 8.6, 5], [1, 9.4, 11], "#a")], stone=True)
# rolling shelves: end panel with a wheel, binders inside
SH = {"m": 'office_metal', "f": 'office_binder_backs', "d": 'office_brown_card', "a": 'office_paper', "k": 'office_plastic_dark'}
for q, lb in (('low', 'Rolling Shelf (Base)'), ('high', 'Rolling Shelf (Top)')):
    z0 = 1.6 if q == 'low' else 0
    piece('rolling_shelf_' + q, lb, SH, [el([0, 0, 1], [16, max(z0, .8), 15], "#k" if q == 'low' else "#m"), el([0, 8, 1], [16, 8.8, 15], "#m"), el([0, 0, 7.6], [16, 16, 8.4], "#m"), *([el([0, 15.2, 1], [16, 16, 15], "#m")] if q == 'high' else []),
        *[e for zz in ((1.4, 7.6), (8.4, 14.6)) for e in (el([.4, max(z0, .8), zz[0]], [11.6, 7.4, zz[1]], "#k", per={"north": "#f", "south": "#f", "up": "#a"}, uv={"north": FULL, "south": FULL}), el([12, max(z0, .8), zz[0] + .6], [15.6, 6, zz[1] - .6], "#d"), el([4.4, 8.8, zz[0]], [15.6, 14.8, zz[1]], "#k", per={"north": "#f", "south": "#f", "up": "#a"}, uv={"north": FULL, "south": FULL}), el([.4, 8.8, zz[0] + .4], [4, 13, zz[1] - .4], "#d"))]], stone=True)
im = Image.new('RGBA', (32, 32), (176, 180, 180, 255)); d = ImageDraw.Draw(im); d.rectangle([0, 0, 31, 31], outline=(120, 124, 126, 255)); d.ellipse([7, 7, 24, 24], outline=(40, 42, 46, 255), width=2); d.line([16, 8, 16, 23], fill=(40, 42, 46, 255)); d.line([8, 16, 23, 16], fill=(40, 42, 46, 255)); d.rectangle([14, 14, 17, 17], fill=(190, 50, 44, 255)); im.save(f'{T}/office_shelf_wheel.png')
piece('rolling_shelf_end', 'Rolling Shelf (Handwheel)', {"m": 'office_metal', "w": 'office_shelf_wheel'}, [el([0, 0, 14.6], [16, 16, 16], "#m", per={"north": "#w"}, uv={"north": FULL})], stone=True)
# wall cabinets over the kitchen counters
piece('wall_cabinet', 'Kitchen Wall Cabinet', {"s": 'office_white_lacquer', "f": 'office_cupboard_top'}, [el([0, 2, 8], [16, 16, 16], "#s", per={"north": "#f"}, uv={"north": FULL})])
# hanging projector: plate, thick pole, body
piece('_projector_tmp', '', {"c": 'office_metal'}, [el([0, 0, 0], [1, 1, 1], "#c")]); NAMES.pop('_projector_tmp')
for f_ in (f'{M}/office__projector_tmp.json', f'{A}/blockstates/office__projector_tmp.json', f'{A}/models/item/office__projector_tmp.json'):
    os.path.exists(f_) and os.remove(f_)
model('ceiling_projector', {"c": 'office_metal', "k": 'dark_plastic', "o": 'projector_lens', "s": 'office_beige_plastic'}, [el([4, 15.2, 4], [12, 16, 12], "#c"), el([7, 11, 7], [9, 15.2, 9], "#c"), el([4.4, 10.4, 4.4], [5.2, 15.2, 5.2], "#c"), el([10.8, 10.4, 4.4], [11.6, 15.2, 5.2], "#c"), el([4.4, 10.4, 10.8], [5.2, 15.2, 11.6], "#c"), el([10.8, 10.4, 10.8], [11.6, 15.2, 11.6], "#c"), el([3.6, 7.4, 3.4], [12.4, 10.6, 12.6], "#s"), el([3.4, 7.2, 5], [12.6, 7.6, 11], "#k"), el([8.6, 7.8, 2.4], [11, 10.2, 3.4], "#o")])

# =====================================================================================================================
# signs: rooms (12 kinds x 4 sectors) and sectors
# =====================================================================================================================
SECT = [('A', (120, 124, 128)), ('B', (70, 104, 146)), ('C', (72, 132, 104)), ('D', (150, 108, 62))]
KINDS = [('VACANT', ''), ('OFFICE', ''), ('OPEN', 'PLAN'), ('MEETING', 'ROOM'), ('BREAK', 'ROOM'), ('SERVERS', ''), ('ARCHIVE', ''), ('TRAINING', ''), ('DIRECTOR', ''), ('RECEP-', 'TION'), ('WC', ''), ('NO', 'ENTRY')]
vs = []
f1, f2 = ImageFont.truetype(SANS, 9), ImageFont.truetype(SANS, 8)
for z_, (let, col) in enumerate(SECT):
    for k, (a_, b_) in enumerate(KINDS):
        im = Image.new('RGBA', (48, 32), (238, 236, 228, 255)); d = ImageDraw.Draw(im); d.fontmode = '1'
        d.rectangle([0, 0, 12, 31], fill=(*col, 255)); d.text((6, 10), let, font=ImageFont.truetype(SANS, 13), fill=(255, 255, 255, 255), anchor='mm'); d.text((6, 24), str(k * 7 % 9 + 1), font=f2, fill=(255, 255, 255, 255), anchor='mm')
        if b_:
            d.text((31, 11), a_, font=f2, fill=(40, 42, 46, 255), anchor='mm'); d.text((31, 21), b_, font=f2, fill=(40, 42, 46, 255), anchor='mm')
        else:
            d.text((31, 16), a_, font=f2 if len(a_) > 6 else f1, fill=(40, 42, 46, 255), anchor='mm')
        im.save(f'{T}/office_sign_{z_}_{k}.png')
        model(f'office_room_sign_{z_}_{k}', {"f": f'office_sign_{z_}_{k}', "k": 'office_metal'}, [el([1, 4, 15.4], [15, 13.4, 16], "#k", per={"north": "#f"}, uv={"north": FULL})])
        vs.append((f'kind={k},sector={z_}', f'office_room_sign_{z_}_{k}'))
states('office_room_sign', vs); item('office_room_sign', 'office_room_sign_0_1'); NAMES['room_sign'] = 'Room Sign'
ARR = {}
vs = []
for z_, (let, col) in enumerate(SECT):
    im = Image.new('RGBA', (32, 32), (*col, 255)); d = ImageDraw.Draw(im); d.fontmode = '1'; d.rectangle([1, 1, 30, 30], outline=(240, 240, 236, 255)); d.text((16, 8), 'SECTOR', font=ImageFont.truetype(SANS, 8), fill=(240, 240, 236, 255), anchor='mm'); d.text((16, 21), let, font=ImageFont.truetype(SANS, 18), fill=(255, 255, 255, 255), anchor='mm'); im.save(f'{T}/office_sector_{z_}.png')
    model(f'office_sector_sign_{z_}', {"f": f'office_sector_{z_}', "k": 'office_metal'}, [el([0, 0, 15.4], [16, 16, 16], "#k", per={"north": "#f"}, uv={"north": FULL})]); vs.append((f'sector={z_}', f'office_sector_sign_{z_}'))
states('office_sector_sign', vs); item('office_sector_sign', 'office_sector_sign_1'); NAMES['sector_sign'] = 'Sector Sign'

# =====================================================================================================================
# blinds behind glass, and walls with a colour of their own on each side
# =====================================================================================================================
tex('office_blinds_open', lambda x, y: (214, 212, 202, 255) if y % 4 == 0 else ((160, 158, 150, 255) if y % 4 == 1 else ((190, 188, 180, 255) if x in (3, 12) else (206, 220, 222, 34))))
tex('office_blinds_closed', lambda x, y: (190, 188, 178, 255) if x in (3, 12) and y % 4 else ((222, 220, 210, 255) if y % 4 < 2 else ((206, 204, 194, 255) if y % 4 == 2 else (166, 164, 156, 255))))
for q in ('open', 'closed'):
    model('office_glass_blinds_' + q, {"g": 'office_blinds_' + q}, [el([0, 0, 0], [16, 16, 16], "#g", cull=True) if 'cull' in el.__code__.co_varnames else el([0, 0, 0], [16, 16, 16], "#g")], 'translucent')
w(f'{A}/blockstates/office_glass_blinds.json', {"variants": {"open=true": {"model": b('office_glass_blinds_open')}, "open=false": {"model": b('office_glass_blinds_closed')}}}); item('office_glass_blinds', 'office_glass_blinds_open'); NAMES['glass_blinds'] = 'Office Window with Blinds'
WALLS = ['minecraft:block/quartz_block_side', O + 'block/wallpaper_greyblue', O + 'block/wallpaper_mint', O + 'block/wallpaper_pinstripe', O + 'block/office_wainscot', O + 'block/restroom_wall_tile']
va = {}
for a_ in range(6):
    for b_2 in range(6):
        nm = f'office_wall_split_{a_}{b_2}'
        w(f'{M}/{nm}.json', {"parent": "minecraft:block/cube", "textures": {"north": WALLS[a_], "south": WALLS[b_2], "east": WALLS[a_], "west": WALLS[a_], "up": WALLS[0], "down": WALLS[0], "particle": WALLS[a_]}})
        va[f'a={a_},axis=z,b={b_2}'] = {"model": O + 'block/' + nm}                                # a to the north, b to the south
        va[f'a={a_},axis=x,b={b_2}'] = {"model": O + 'block/' + nm, "y": 270}                      # a to the west, b to the east
w(f'{A}/blockstates/office_wall_split.json', {"variants": va}); w(f'{A}/models/item/office_wall_split.json', {"parent": O + 'block/office_wall_split_13'}); NAMES['wall_split'] = 'Two-Coloured Wall'; STONE.add('wall_split'); STONE.add('glass_blinds')

L = f'{A}/lang/en_us.json'; lang = json.load(open(L)); lang.update({'block.office_rooms.' + C + k: v for k, v in NAMES.items()})
json.dump(lang, open(L, 'w'), indent=1, ensure_ascii=False)
for q in NAMES:
    w(f'{D}/loot_tables/blocks/{C}{q}.json', {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": O + C + q}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
for tool, names in (('pickaxe', [q for q in NAMES if q in STONE]), ('axe', [q for q in NAMES if q not in STONE])):
    p = f'{R}/data/minecraft/tags/blocks/mineable/{tool}.json'; t = json.load(open(p)); t["values"] += [O + C + q for q in names if O + C + q not in t["values"]]; w(p, t)
print('0.57.0 assets ok:', len(NAMES), 'blocks')
