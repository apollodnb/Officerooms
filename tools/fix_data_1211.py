"""1.21.1 data fixes: loot_table entries use "value", written book pages are JSON strings."""
import json, os, sys
root = sys.argv[1] if len(sys.argv) > 1 else 'src/main/resources/data'
def walk(o):
    ch = False
    if isinstance(o, dict):
        if o.get('type') == 'minecraft:loot_table' and 'name' in o and 'value' not in o:
            o['value'] = o.pop('name'); ch = True
        wb = o.get('minecraft:written_book_content')
        if isinstance(wb, dict) and isinstance(wb.get('pages'), list):
            np = [p if isinstance(p, str) else json.dumps(p, ensure_ascii=False) for p in wb['pages']]
            if np != wb['pages']:
                wb['pages'] = np; ch = True
        for v in o.values():
            ch |= walk(v)
    elif isinstance(o, list):
        for v in o:
            ch |= walk(v)
    return ch
n = 0
for d, _, fs in os.walk(root):
    for f in fs:
        if f.endswith('.json'):
            p = os.path.join(d, f)
            j = json.load(open(p, encoding='utf-8'))
            if walk(j):
                json.dump(j, open(p, 'w', encoding='utf-8'), indent=2, ensure_ascii=False); n += 1
print('changed', n)
# assets: element light data is called neoforge_data in NeoForge 1.21
for d, _, fs in os.walk('src/main/resources/assets'):
    for f in fs:
        if f.endswith('.json'):
            p = os.path.join(d, f); s = open(p, encoding='utf-8').read()
            if '"forge_data"' in s:
                open(p, 'w', encoding='utf-8').write(s.replace('"forge_data"', '"neoforge_data"'))
