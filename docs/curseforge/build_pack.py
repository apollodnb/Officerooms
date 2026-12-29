"""Description of the official modpack; same building blocks as build.py."""
import os
H = os.path.dirname(os.path.abspath(__file__)); src = open(f'{H}/build.py').read()
g = {'__file__': f'{H}/build.py'}; exec(src[:src.index("page = [")], g); globals().update({k: v for k, v in g.items() if not k.startswith('__')})
HRG = ['<hr />', '&nbsp;<br />&nbsp;<br />']
page = [
 img('Banner_new', 'Office Rooms: Official Experience'), GAP,
 h('The Official Experience'),
 lead('Office Rooms the way it is meant to be played.<br />Lights low. Sound on. Nobody at their desk.', '#e5e5e5'),
 lead('You will feel completely alone.', '#a8a8a8'), h('Unfortunately, you&#39;re not.', RED), '&nbsp;<br />',
 lead('How to start'),
 f'Create a new world and open the {c("quest book")} from your inventory. Its first chapter, <em>The Threshold</em>, shows you the way in: find a sculk sensor in an Abandoned Office Shrine or a Deep Dark, place it, and drop {B("sand")} onto it. A Liminal Rift opens and pulls you into the Office Rooms.', GAP,
 f'From there, {c("170 quests")} lead you step by step, from your first day at the office down to the Underside.', END, *HRG,

 img('The Office rooms new', 'The Office Rooms'), GAP,
 lead('One mod in the centre. Everything else sets the mood.'),
 'This is the official modpack for <strong>Office Rooms</strong>, made by the people behind the mod. It is small on purpose: no kitchen sink, no two hundred mods, just an endless office, the light, the sound, and whatever is standing at the end of the corridor.', GAP,
 table([(c('The mod'), 'Office Rooms: 90+ floors of offices, ten megastructures, two more levels behind them and a way down'),
        (c('The quest book'), '14 chapters and 170 quests, already installed. It takes you from your first day at the office to the Underside.'),
        (c('The furniture'), 'MrCrayfish&#39;s Refurbished Furniture fills the offices and structures'),
        (c('The light'), '[SHADER NAME], set up for dark corridors and humming lamps. Switch it off with one key if your PC needs the air.'),
        (c('The sound'), 'Echoes that fit the room you are standing in'),
        (c('The speed'), 'Performance mods, so the horror comes from the hallway and not from the frame rate')]), END,

 img('megastructures_new', 'Megastructures'), GAP,
 lead('Ten huge places are hidden between the floors.'),
 f'Swim through {c("the Poolrooms", TEAL)}. Check in at {c("the Grand Hotel", RED)}. Catch a late show at {c("the Cinema")}. Go shopping in {c("the Dead Mall", ROSE)}, and don&#39;t turn your back on the dummies. When the loudspeakers in {c("Lights Out", RED)} say STOP, stop.', GAP,
 f'Then follow the road signs to {c("the Endless City", BLUE)}, or swim down to {c("the Deep End", TEAL)}.', END, *HRG,

 img('Creatures_new', 'Creatures'), GAP,
 lead('Some of them hunt. Some of them wave.', RED),
 'Hounds, Smilers, the Gaunt, Partygoers, the Skinstealer and more live in there. They all stay in their own dimensions. Your Overworld is safe. The office is not.', END, *HRG,

 img('Yourgoal_new', 'Your goal'), GAP,
 lead('Get in. Get ten artifacts. Get out.'),
 table([(c('1. Get in.'), f'Drop {B("sand onto a sculk sensor")}, or find a research outpost and press the red button.'),
        (c('2. Survive.'), 'Search desks and cabinets for food, water and gear. The Wayfinder shows you the way to the big places.'),
        (c('3. Find ten artifacts.'), 'There are twelve, and any ten will do.'),
        (c('4. Build the key.'), 'Ten artifacts make the Underside Key.'),
        (c('5. Go down.', RED), 'Use it on the bedrock under the lowest floor. Something is waiting there.')]), END, *HRG,

 img('Installation_new', 'Installation'), GAP,
 lead('Install, press Play, clock in.'),
 table([(c('1. Install'), 'Click Install, or find the pack in the CurseForge app. Every mod comes with it.'),
        (c('2. Memory'), 'Give Minecraft at least 6 GB of RAM in the app settings, 8 GB with shaders.'),
        (c('3. New world'), 'Create a new world. The offices only have all their rooms in new worlds.'),
        (c('4. Headphones', GREEN), 'Recommended. So is a light left on in your own room.')]), END,
 h('Good to know'), '&nbsp;<br />',
 table([(c('Version'), 'Minecraft 1.20.1, Forge'),
        (c('Low frame rate?'), 'Turn the shader off first, then lower the render distance.'),
        (c('Your own pack?'), 'Office Rooms may be used in any modpack. You don&#39;t need this one.')]), END, *HRG,

 img('Credits_new', 'Credits'), GAP,
 lead('Office Rooms is made by Apollo and Claude Code'),
 'All other mods belong to their authors. They are downloaded from their own CurseForge pages, so every one of them gets the credit. Thank you for making them!', GAP,
 lead('Thank you for wandering the halls.', '#a8a8a8')]
out = '\n'.join(page).replace(' />', '>').replace('\n', '')
open(f'{H}/page_modpack.html', 'w').write(out + '\n')
open('/mnt/user-data/outputs/CurseForge_Modpack_Seite.html', 'w').write(open(f'{H}/helper.html').read().replace('%%PAGE%%', out).replace('Office Rooms: CurseForge-Seite', 'Office Rooms: Modpack-Seite')); print(len(out))
