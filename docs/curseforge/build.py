"""CurseForge page: writes page.html and the copy page from links.json. CurseForge drops <p> and font sizes: spacing comes from line breaks, centred text from headings, columns from tables."""
import json, sys, os, base64, re
H = os.path.dirname(os.path.abspath(__file__)); L = json.load(open(f'{H}/links.json'))
FILES = dict(zip(L, ['00_header', '01_office_update', '02_office_rooms', '03_megastructures', '04_poolrooms', '05_hotel', '06_cinema', '07_mall', '08_endless_city', '09_deep_end', '10_meg_base', '11_creatures', '12_your_goal', '13_artifacts', '14_quest_book', '15_level0_underside', '16_installation', '17_credits']))
prev = sys.argv[2] if len(sys.argv) > 2 else None
GOLD, RED, TEAL, GREEN, VIOLET, BLUE, ROSE, GREY = '#d9a93a', '#d9534f', '#3fa7a0', '#4f9d69', '#9a7fd1', '#5b8fd6', '#d9709a', '#8f8f8f'
used = []
def img(n, alt): used.append(n); return f'<img src="{L[n]}" alt="{alt}" width="1600" />'
def c(t, col=GOLD): return f'<span style="color: {col};"><strong>{t}</strong></span>'
def h(t, col=GOLD, n=2): return f'<h{n} style="text-align: center;"><span style="color: {col};">{t}</span></h{n}>'
def lead(t, col=GOLD): return h(t, col, 3)
def table(rows, head=None, w=30):
    o = '<table style="width: 100%;">\n'
    if head: o += '<thead><tr>' + ''.join(f'<th style="text-align: left;">{c(x)}</th>' for x in head) + '</tr></thead>\n'
    return o + '<tbody>\n' + '\n'.join(f'<tr><td style="width: {w}%;">{a}</td><td>{t}</td></tr>' for a, t in rows) + '\n</tbody>\n</table>'
GAP = '<br />&nbsp;<br />'                    # one empty line
END = '<br />&nbsp;<br />&nbsp;<br />'        # end of a section
B = lambda t: f'<strong>{t}</strong>'
def place(n, alt, tag, col, text): return [img(n, alt), GAP, lead(tag, col), text, END]
ART = [('Chlorine Pearl', 'The Poolrooms', TEAL, 'the vault at the end of the underwater maze'), ('Faded Photograph', 'The Neighbourhood', BLUE, 'the first house on the street where nobody lives'), ('Thread of the Maze', 'The Maze', GOLD, 'the vault on one of its three floors'),
 ('Room Key 000', 'The Abandoned Hotel', RED, 'the vault in the cellar'), ('Humming Fuse', 'The Industrial Complex', GREY, 'the generator halls'), ('Party Smile Badge', 'Level Fun', VIOLET, 'one of the dark rooms marked =)'),
 ('Ticket Stub', 'The Abandoned Cinema', GOLD, 'the box office and the lost and found boxes'), ('You Are Here', 'The Dead Mall', ROSE, 'a chest on the top floor of one of the department stores'), ('Captain&#39;s Compass', 'The SS Fun =)', TEAL, 'the captain&#39;s chest on deck 10. You board the ship through a departure gate in the offices'),
 ('Main Breaker Handle', 'Lights Out', RED, 'the Wages Office in the middle of the yard'), ('Rusted Drain Plug', 'The Deep End', TEAL, 'under the Poolrooms, the filtration room behind a level 3 door'), ('Stopped Wristwatch', 'The Endless City', BLUE, 'by road from the Neighbourhood, the management safe on floor 40 of the tallest tower')]

page = [
 img('Banner_new', 'Office Rooms'), GAP,
 lead('You fell through the floor of the world,<br />and landed somewhere that looks like an office.', '#e5e5e5'),
 lead('It goes on forever. The lights hum. Nobody is at their desk.<br />You feel completely alone.', '#a8a8a8'),
 h('Unfortunately, you&#39;re not.', RED), '&nbsp;<br />',
 lead('Feel free to use in modpacks :)', GREEN), '<hr />', '&nbsp;<br />&nbsp;<br />',

 img('Office Update new', 'New in 0.57.0: The Office Update'), GAP,
 lead('New rooms and structures only appear in new worlds.', RED),
 table([(c('Four sectors'), 'Each with a wall colour of its own, and more offices of every size'),
        (c('Glass and blinds'), 'Glazed office fronts with blinds you can open and close, and more windows'),
        (c('Small things'), 'Room signs, built-in cupboards, and photographs on the desks. <em>Take a closer look at them.</em>'),
        (c('Deeper atriums'), 'A few very deep, very empty ones'),
        (c('The Wayfinder'), 'A little device that points to the nearest megastructure'),
        (c('More ways'), 'Many more ways between the storeys')]), END,

 h('Rebuilt from the ground up'), '&nbsp;<br />',
 *place('Hotel_new', 'The Grand Hotel', 'Nine storeys. No checkout.', RED, 'The Hotel is now a nine-storey grand hotel. The night staff keeps smiling.'),
 *place('Cinema New', 'The Picture Palace', 'About twenty halls, no two alike.', GOLD, 'The Cinema has become a picture palace. Please do not feed the audience.'),
 *place('Deadmall_new', 'The Dead Mall', 'Everything must go.', ROSE, 'Four department stores, working security cameras, a carousel that only turns when nobody is near, and shop window dummies that don&#39;t like being watched. <em>Or do they?</em>'),

 h('New places'), '&nbsp;<br />',
 *place('poolrooms new', 'The Poolrooms', 'Warm water. White tiles.', TEAL, 'Domed halls, round pillars, light shafts, turquoise water and a dark sea.'),
 *place('deepend_new', 'The Deep End', 'Level 37.1: Swim down.', TEAL, 'A rotten copy of the Poolrooms, far beneath them.'),
 *place('Endlesscity_new', 'The Endless City', 'Level 11: Follow the road signs.', BLUE, 'They lead out of the Neighbourhood into a city without an end, at eternal noon under a white sky.<br />&nbsp;<br />Open houses, faceless passers-by, a subway, canals, a school, a hospital, and a tower whose upper floors belong somewhere else.'),
 *place('megbase_new', 'The M.E.G. Base', 'Finally, somewhere safe.', GREEN, 'An executive floor at the very top, with a lounge, a kitchen, a dog, a trader and an office of your own.'),
 '<hr />', '&nbsp;<br />&nbsp;<br />',

 img('The Office rooms new', 'The Office Rooms'), GAP,
 lead('A liminal &quot;Backrooms&quot; office dimension for Minecraft'),
 'More than ninety floors of procedurally generated offices, huge structures hidden between them, creatures that hunt in the halls, a research system, a full quest book and more dimensions beyond.', GAP,
 table([(c('90+ storeys'), 'Offices, corridors, atriums, stairwells and elevators that never take you where you want to go'),
        (c('Furnished rooms'), 'Meeting rooms, lecture halls, break rooms, server rooms, labs, archives, restrooms, executive offices'),
        (c('Rare curiosities'), 'Cold storage, the last meeting, a mail room, a room where it rains, a canteen with vending machines, an arcade'),
        (c('Power cuts'), 'Hazard zones and the hum of fluorescent lights. It gets darker the deeper you go.')]), END,

 img('megastructures_new', 'Megastructures'), GAP,
 lead('Ten huge places hide in the offices, most of them several storeys high.'),
 table([(c('The Poolrooms', TEAL), 'Huge tiled halls, deep pools, water slides and an underwater maze'),
        (c('The Abandoned Hotel', RED), 'A grand hotel with a lobby over three levels, winding corridors and a vault in the cellar'),
        (c('The Maze'), 'Yellow walls on three levels with a vault somewhere inside'),
        (c('The Abandoned Cinema'), 'A picture palace with about twenty halls, no two alike'),
        (c('The Dead Mall', ROSE), 'Three floors of shops, department stores and something in the ceiling'),
        (c('The Industrial Complex', GREY), 'Pipes, tanks and generator halls'),
        (c('The Neighbourhood', BLUE), 'Identical houses in the dark, and a road that leads somewhere else'),
        (c('Level Fun =)', VIOLET), 'Balloons, cake and Partygoers'),
        (c('Lights Out', RED), f'A dark cavern where you must freeze when the loudspeakers say {c("STOP", RED)}'),
        (c('The SS Fun =)', TEAL), 'Gate 26 is boarding. It leads to a foggy sea of endless cruise ships.')]), GAP,
 f'Two more levels lie behind them: {c("the Deep End", TEAL)} under the Poolrooms and {c("the Endless City", BLUE)} beyond the Neighbourhood. <em>Each one hides an artifact.</em>', END, '<hr />', '&nbsp;<br />&nbsp;<br />',

 img('Creatures_new', 'Creatures'), GAP,
 lead('It has been waiting for you.', RED),
 'Hounds, Smilers, the Gaunt, Wolfspiders, the Flayed, Partygoers, the Colony, Deathmoths, the Mascot, Facelings, Aranea Membri in the ceilings, and the Skinstealer, which waves at you like a friendly player until it gets close.', GAP,
 f'They all stay in their own dimensions. {c("The Overworld is safe.", GREEN)}', END,
 h('Research outposts'), '&nbsp;<br />',
 'Abandoned research outposts hold gateways into the Office Rooms. You find them under ancient cities, beside jungle temples, deep in caves, in the Nether, and very rarely as a fenced field station or a drilling rig far out on the ocean.', GAP,
 lead('Pull the lever. Wait out the warnings. Press the red button.', RED), '<hr />', '&nbsp;<br />&nbsp;<br />',

 img('Yourgoal_new', 'Your goal'), GAP,
 lead('Your goal in one minute'),
 table([(c('1. Get in.'), f'Drop {B("sand onto a sculk sensor")}. A Liminal Rift opens and pulls you into the Office Rooms. Or find a research outpost.'),
        (c('2. Survive the offices.'), 'Grey carpet, humming lights, corridors that go on forever, and creatures that hunt you. Food, water and gear lie in desks, cabinets and hidden rooms. Caution tape on a wall means you can walk through it.'),
        (c('3. Find ten artifacts.'), 'There are twelve, and any ten will do. Each one lies in one of the big places, usually in a vault behind a security door. You open those doors with Level Access Cards.'),
        (c('4. Build the key.'), f'Any five different artifacts make a {B("Key Blank")}. The blank and five more make the {B("Underside Key")}.'),
        (c('5. Go down.', RED), f'Use the key on the {B("bedrock under the lowest floor")} and fall into the void. Below it is {c("the Underside", RED)}, and the thing that lives there. Defeat it to get out.')]), END,

 img('Artefacts_New', 'The twelve artifacts'), GAP,
 table([(B(a), f'{c(w + ":", k)} {t}') for a, w, k, t in ART], ('Artifact', 'Where')), GAP,
 f'{c("Tip:", GREEN)} <code>/locate structure office_rooms:&lt;name&gt;</code> works for every megastructure (inside the Office Rooms), and so does Explorer&#39;s Compass. In survival, the Wayfinder shows you the way.', END, '<hr />', '&nbsp;<br />&nbsp;<br />',

 img('questbook_new', 'The Quest Book'), GAP,
 lead('14 chapters. 170 quests.'),
 'With FTB Quests installed, the quest book guides you from your first day at the office down to the Underside.', GAP,
 'Survivor notes scattered through the offices tell you how each place works, and research files unlock extra hearts and reforged gear along the way.', END,
 h('Gear'), '&nbsp;<br />',
 'The Wayfinder, Glitched Ingots for gear above Netherite, keycards, Almond Water, bandages, the Totem of Mercy, the Temporal Watch and the Noclip Sword.', END,

 img('Level0_underside_new', 'Level 0 and the Underside'), GAP,
 table([(c('Above the top floor'), f'{B("Level 0:")} damp carpet, yellow wallpaper and something that never stops following you'),
        (c('Beneath the bedrock', RED), f'{B("The Underside:")} where grass grows on the ceiling. Collect ten artifacts and forge the key.')]), END, '<hr />', '&nbsp;<br />&nbsp;<br />',

 img('Installation_new', 'Installation'), GAP,
 table([(c('1. Loader'), f'Install {B("Forge for Minecraft 1.20.1")} or {B("NeoForge for Minecraft 1.21.1")} (Java 21).'),
        (c('2. Mods'), f'Put Office Rooms and {B("GeckoLib")} into your mods folder. Make sure both match your Minecraft version.'),
        (c('3. Quest book'), f'Optional: install {B("FTB Quests")}. The Office Rooms quest book adds itself on the first start, also next to a modpack&#39;s own quests.'),
        (c('4. Go in'), 'Create a new world and find a way in: a research outpost, or sand on a sculk sensor.')]), END,
 table([(c('Required', RED), 'GeckoLib'),
        (c('Recommended', GREEN), 'MrCrayfish&#39;s Refurbished Furniture (more furniture in the offices and structures; Office Rooms uses its own without it) and FTB Quests (quest book)')]), END,
 h('Good to know'), '&nbsp;<br />',
 table([(c('Your world stays'), 'It is a dimension, not a total conversion. Your Overworld stays as it is. You go in when you want to, and you have to find your own way out.'),
        (c('No Peaceful'), 'While you are inside the Office Rooms, the difficulty is raised to Easy (you can change this in the config).'),
        (c('Old worlds'), 'Updating an old world works, but new rooms and structures only appear in new worlds.'),
        (c('Other mods'), 'Office Rooms does not include or redistribute any other mod. Please download them from their own pages.')]), END, '<hr />', '&nbsp;<br />&nbsp;<br />',

 img('Credits_new', 'Credits'), GAP,
 lead(f'Created by Apollo and Claude Code<br />One human, one AI, one endless office with loads of secrets.'),
 table([(c('Apollo'), 'Concept, design, music and sounds'), (c('Claude (Anthropic)'), 'Development'), (c('GeckoLib'), 'Creature models'), (c('Banner fonts'), 'Bebas Neue and IBM Plex Mono (SIL Open Font License)')]), GAP,
 lead('Thank you for wandering the halls.', '#a8a8a8')]
out = '\n'.join(page).replace(' />', '>').replace('\n', ''); assert sorted(used) == sorted(L), set(L) - set(used)
open(f'{H}/page.html', 'w').write(out + '\n')
open('/mnt/user-data/outputs/CurseForge_Seite.html', 'w').write(open(f'{H}/helper.html').read().replace('%%PAGE%%', out)); print(len(out), 'chars')
