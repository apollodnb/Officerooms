"""CurseForge page: writes page.html (source for the editor) from links.json; `preview <banner dir>` writes a local preview."""
import json, sys, os, base64, re
H = os.path.dirname(os.path.abspath(__file__)); L = json.load(open(f'{H}/links.json'))
FILES = dict(zip(L, ['00_header', '01_office_update', '02_office_rooms', '03_megastructures', '04_poolrooms', '05_hotel', '06_cinema', '07_mall', '08_endless_city', '09_deep_end', '10_meg_base', '11_creatures', '12_your_goal', '13_artifacts', '14_quest_book', '15_level0_underside', '16_installation', '17_credits']))
prev = sys.argv[2] if len(sys.argv) > 2 else None
GOLD, RED, TEAL, GREEN, VIOLET, BLUE, ROSE, GREY = '#d9a93a', '#d9534f', '#3fa7a0', '#4f9d69', '#9a7fd1', '#5b8fd6', '#d9709a', '#8f8f8f'
used = []
def img(n, alt):
    used.append(n)
    src = L[n] or f'LINK: {n}'
    if prev: src = 'data:image/jpeg;base64,' + base64.b64encode(open(f'{prev}/{FILES[n]}.jpg', 'rb').read()).decode()
    return f'<p style="text-align: center;"><img src="{src}" alt="{alt}" width="1600" /></p>'
def c(t, col=GOLD): return f'<span style="color: {col};"><strong>{t}</strong></span>'
def p(t, center=False, size=None):
    st = ('text-align: center;' if center else '')
    if size: t = f'<span style="font-size: {size}px;">{t}</span>'
    return f'<p style="{st}">{t}</p>' if st else f'<p>{t}</p>'
def ul(rows, tag='ul'): return f'<{tag}>\n' + '\n'.join(f'<li>{r}</li>' for r in rows) + f'\n</{tag}>'
def h(t, col=GOLD): return f'<h2 style="text-align: center;"><span style="color: {col};">{t}</span></h2>'
HR = '<hr />'
B = lambda t: f'<strong>{t}</strong>'
page = [
 img('Banner_new', 'Office Rooms'),
 p('You fell through the floor of the world, and landed somewhere that looks like an office.<br />It goes on forever. The lights hum. Nobody is at their desk.', True, 18),
 p(f'You feel completely alone. {c("Unfortunately, you&#39;re not.", RED)}', True, 20),
 p(f'<em>Created by {c("Apollo")} and {c("Claude Code")} &ndash; one human, one AI, one endless office with loads of secrets.</em>', True),
 p(c('Feel free to use in modpacks :)', GREEN), True), HR,

 img('Office Update new', 'New in 0.57.0: The Office Update'),
 p(f'{c("The offices in more detail.")} Four sectors with a wall colour each, more offices of every size, glazed fronts with blinds you can open and close, room signs, built-in cupboards, more windows and a few very deep, very empty atriums. <em>Take a closer look at the photographs on the desks.</em>'),
 p(f'{c("The Wayfinder.")} A little device that points to the nearest megastructure. There are also many more ways between the storeys.'),
 h('Three megastructures, rebuilt from the ground up'),
 img('Hotel_new', 'The Grand Hotel'),
 p(f'{c("The Hotel", RED)} is now a nine-storey grand hotel. The night staff keeps smiling.'),
 img('Cinema New', 'The Picture Palace'),
 p(f'{c("The Cinema", GOLD)} is a picture palace with about twenty halls, no two alike.'),
 img('Deadmall_new', 'The Dead Mall'),
 p(f'{c("The Dead Mall", ROSE)} has four department stores, working security cameras, a carousel that only turns when nobody is near, and shop window dummies that don&#39;t like being watched. <em>Or do they?</em>'),
 h('New places'),
 img('poolrooms new', 'The Poolrooms'),
 p(f'{c("New Poolrooms:", TEAL)} domed halls, round pillars, light shafts, turquoise water and a dark sea.'),
 img('deepend_new', 'The Deep End'),
 p(f'{c("Level 37.1, the Deep End:", TEAL)} a rotten copy of the Poolrooms, far beneath them. Swim down.'),
 img('Endlesscity_new', 'The Endless City'),
 p(f'{c("Level 11, the Endless City:", BLUE)} follow the road signs out of the Neighbourhood into a city without an end, at eternal noon under a white sky. Open houses, faceless passers-by, a subway, canals, a school, a hospital, and a tower whose upper floors belong somewhere else.'),
 img('megbase_new', 'The M.E.G. Base'),
 p(f'{c("The M.E.G. base:", GREEN)} a safe executive floor at the very top, with a lounge, a kitchen, a dog, a trader and an office of your own.'),
 p(f'{c("New rooms and structures only appear in new worlds.", RED)}', True), HR,

 img('The Office rooms new', 'The Office Rooms'),
 p(f'{B("Office Rooms")} adds a liminal &quot;Backrooms&quot; office dimension to Minecraft (Forge 1.20.1 and NeoForge 1.21.1): more than ninety floors of procedurally generated offices, huge structures hidden between them, creatures that hunt in the halls, a research system, a full quest book and more dimensions beyond.'),
 ul([f'{c("More than 90 storeys")} of offices, corridors, atriums, stairwells and elevators that never take you where you want to go',
     f'{c("Furnished rooms of many kinds:")} meeting rooms, lecture halls, break rooms, server rooms, labs, archives, restrooms, executive offices',
     f'{c("Rare curiosities:")} cold storage, the last meeting, a mail room, a room where it rains, a canteen with vending machines, an arcade',
     f'{c("Power cuts, hazard zones")} and the hum of fluorescent lights. It gets darker the deeper you go.']), HR,

 img('megastructures_new', 'Megastructures'),
 p(f'{c("Ten huge places")} hide in the offices, most of them several storeys high:', True, 18),
 ul([f'{c("The Poolrooms:", TEAL)} huge tiled halls, deep pools, water slides and an underwater maze',
     f'{c("The Abandoned Hotel:", RED)} a grand hotel with a lobby over three levels, winding corridors and a vault in the cellar',
     f'{c("The Maze:", GOLD)} yellow walls on three levels with a vault somewhere inside',
     f'{c("The Abandoned Cinema:", GOLD)} a picture palace with about twenty halls, no two alike',
     f'{c("The Dead Mall:", ROSE)} three floors of shops, department stores and something in the ceiling',
     f'{c("The Industrial Complex:", GREY)} pipes, tanks and generator halls',
     f'{c("The Neighbourhood:", BLUE)} identical houses in the dark, and a road that leads somewhere else',
     f'{c("Level Fun =):", VIOLET)} balloons, cake and Partygoers',
     f'{c("Lights Out:", RED)} a dark cavern where you must freeze when the loudspeakers say {c("STOP", RED)}',
     f'{c("The SS Fun =):", TEAL)} Gate 26 is boarding. It leads to a foggy sea of endless cruise ships.']),
 p(f'Two more levels lie behind them: {c("the Deep End", TEAL)} under the Poolrooms and {c("the Endless City", BLUE)} beyond the Neighbourhood. <em>Each one hides an artifact.</em>'), HR,

 img('Creatures_new', 'Creatures'),
 p('Hounds, Smilers, the Gaunt, Wolfspiders, the Flayed, Partygoers, the Colony, Deathmoths, the Mascot, Facelings, Aranea Membri in the ceilings, and the Skinstealer, which waves at you like a friendly player until it gets close.'),
 p(f'They all stay in their own dimensions. {c("The Overworld is safe.", GREEN)}'),
 h('Research outposts'),
 p('Abandoned research outposts hold gateways into the Office Rooms. You find them under ancient cities, beside jungle temples, deep in caves, in the Nether, and very rarely as a fenced field station or a drilling rig far out on the ocean.'),
 p(f'Pull the lever. Wait out the warnings. {c("Press the red button.", RED)}', True, 18), HR,

 img('Yourgoal_new', 'Your goal'),
 p(c('Your goal in one minute'), True, 20),
 ul([f'{c("Get in.")} Drop {B("sand onto a sculk sensor")}. A Liminal Rift opens and pulls you into the Office Rooms. Or find a research outpost.',
     f'{c("Survive the offices.")} Grey carpet, humming lights, corridors that go on forever, and creatures that hunt you. Food, water and gear lie in desks, cabinets and hidden rooms. Caution tape on a wall means you can walk through it.',
     f'{c("Find ten artifacts.")} There are twelve, and any ten will do. Each one lies in one of the big places, usually in a vault behind a security door. You open those doors with Level Access Cards.',
     f'{c("Build the Underside Key.")} Any five different artifacts make a {B("Key Blank")}. The blank and five more make the {B("Underside Key")}.',
     f'{c("Go down.", RED)} Use the key on the {B("bedrock under the lowest floor")} and fall into the void. Below it is {c("the Underside", RED)}, and the thing that lives there. Defeat it to get out.'], 'ol'), HR,

 img('Artefacts_New', 'The twelve artifacts')]
ART = [('Chlorine Pearl', 'The Poolrooms', TEAL, 'the vault at the end of the underwater maze'), ('Faded Photograph', 'The Neighbourhood', BLUE, 'the first house on the street where nobody lives'), ('Thread of the Maze', 'The Maze', GOLD, 'the vault on one of its three floors'),
 ('Room Key 000', 'The Abandoned Hotel', RED, 'the vault in the cellar'), ('Humming Fuse', 'The Industrial Complex', GREY, 'the generator halls'), ('Party Smile Badge', 'Level Fun', VIOLET, 'one of the dark rooms marked =)'),
 ('Ticket Stub', 'The Abandoned Cinema', GOLD, 'the box office and the lost and found boxes'), ('You Are Here', 'The Dead Mall', ROSE, 'a chest on the top floor of one of the department stores'), ('Captain&#39;s Compass', 'The SS Fun =)', TEAL, 'the captain&#39;s chest on deck 10. You board the ship through a departure gate in the offices'),
 ('Main Breaker Handle', 'Lights Out', RED, 'the Wages Office in the middle of the yard'), ('Rusted Drain Plug', 'The Deep End', TEAL, 'under the Poolrooms, the filtration room behind a level 3 door'), ('Stopped Wristwatch', 'The Endless City', BLUE, 'by road from the Neighbourhood, the management safe on floor 40 of the tallest tower')]
page += ['<table style="width: 100%;">\n<thead><tr><th style="text-align: left;">' + c('Artifact') + '</th><th style="text-align: left;">' + c('Where') + '</th></tr></thead>\n<tbody>\n' + '\n'.join(f'<tr><td><strong>{a}</strong></td><td>{c(w + ":", k)} {t}</td></tr>' for a, w, k, t in ART) + '\n</tbody>\n</table>',
 p(f'{c("Tip:", GREEN)} <code>/locate structure office_rooms:&lt;name&gt;</code> works for every megastructure (inside the Office Rooms), and so does Explorer&#39;s Compass. In survival, the Wayfinder shows you the way.'), HR,

 img('questbook_new', 'The Quest Book'),
 p(f'With FTB Quests installed, a quest book with {c("14 chapters and 170 quests")} guides you from your first day at the office down to the Underside. Survivor notes scattered through the offices tell you how each place works, and research files unlock extra hearts and reforged gear along the way.'),
 h('Gear'),
 p('The Wayfinder, Glitched Ingots for gear above Netherite, keycards, Almond Water, bandages, the Totem of Mercy, the Temporal Watch and the Noclip Sword.', True), HR,

 img('Level0_underside_new', 'Level 0 and the Underside'),
 p(f'Above the top floor lies {c("Level 0")}: damp carpet, yellow wallpaper and something that never stops following you.'),
 p(f'Beneath the bedrock lies {c("the Underside", RED)}, where grass grows on the ceiling. Collect ten artifacts and forge the key.'), HR,

 img('Installation_new', 'Installation'),
 ul([f'Install {B("Forge for Minecraft 1.20.1")} or {B("NeoForge for Minecraft 1.21.1")} (Java 21).',
     f'Put Office Rooms and {B("GeckoLib")} into your mods folder. Make sure both match your Minecraft version.',
     f'Optional: install {B("FTB Quests")}. The Office Rooms quest book adds itself on the first start, also next to a modpack&#39;s own quests.',
     'Create a new world and find a way in: a research outpost, or sand on a sculk sensor.'], 'ol'),
 p(f'{c("Required:", RED)} GeckoLib'),
 p(f'{c("Optional, but recommended:", GREEN)} MrCrayfish&#39;s Refurbished Furniture (more furniture in the offices and structures; Office Rooms uses its own without it) and FTB Quests (quest book)'),
 h('Good to know'),
 ul([f'{c("It is a dimension, not a total conversion.")} Your Overworld stays as it is. You go in when you want to, and you have to find your own way out.',
     f'{c("There is no Peaceful in the Office Rooms.")} While you are inside, the difficulty is raised to Easy (you can change this in the config).',
     f'{c("Updating an old world works,")} but new rooms and structures only appear in new worlds.',
     'Office Rooms does not include or redistribute any other mod. Please download them from their own pages.']), HR,

 img('Credits_new', 'Credits'),
 p(f'Concept, design, music and sounds: {c("Apollo")}<br />Developed with {c("Claude")} (Anthropic)<br />Creature models made with GeckoLib<br />Banner fonts: Bebas Neue and IBM Plex Mono (SIL Open Font License)', True),
 p('<em>Thank you for wandering the halls.</em>', True)]
out = '\n'.join(page); assert sorted(used) == sorted(L), set(L) - set(used)
if prev:
    # helper page: a field for the address under every banner, two copy buttons
    n = iter(used)
    show = re.sub(r'(<p style="text-align: center;"><img [^>]*/></p>)', lambda m: (lambda k: f'<figure data-n="{k}">{m.group(1)}<label>{k}<input value="{L[k]}" placeholder="Bildadresse hier einfügen: https://media.forgecdn.net/…"><b></b></label></figure>')(next(n)), out)
    html = open(f'{H}/helper.html').read().replace('%%PAGE%%', show)
    open('/mnt/user-data/outputs/CurseForge_Seite.html', 'w').write(html)
else: open(f'{H}/page.html', 'w').write(out + '\n')
miss = [n for n in L if not L[n]]; print(len(out), 'chars, links missing:', len(miss))
