"""Second mechanical pass of the 1.21.1 port: method signatures that changed between 1.20.1 and 1.21.1.
Works on whole method bodies (balanced braces). Idempotent. python3 tools/port_methods_1211.py [files...]"""
import os, re, sys

SRC = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'java')


def body_end(s, i):
    """index after the closing brace of the block that starts at the first '{' at or after i"""
    j = s.index('{', i)
    depth = 0
    for k in range(j, len(s)):
        if s[k] == '{':
            depth += 1
        elif s[k] == '}':
            depth -= 1
            if depth == 0:
                return k + 1
    raise ValueError


def each_method(s, pattern, fn):
    out = []
    pos = 0
    for m in re.finditer(pattern, s):
        if m.start() < pos:
            continue
        end = body_end(s, m.end())
        out.append(s[pos:m.start()])
        out.append(fn(s[m.start():end], m))
        pos = end
    out.append(s[pos:])
    return ''.join(out)


USE = re.compile(r'public (?:net\.minecraft\.world\.)?InteractionResult use\(\s*(?:final )?(?:[\w.]*\.)?BlockState (\w+),\s*(?:final )?(?:[\w.]*\.)?Level (\w+),\s*'
                 r'(?:final )?(?:[\w.]*\.)?BlockPos (\w+),\s*(?:final )?(?:[\w.]*\.)?Player (\w+),\s*(?:final )?(?:[\w.]*\.)?InteractionHand (\w+),\s*'
                 r'(?:final )?(?:[\w.]*\.)?BlockHitResult (\w+)\)')


def conv_use(text, m):
    st, lv, ps, pl, hd, hit = m.groups()
    head = (f'protected net.minecraft.world.ItemInteractionResult useItemOn(net.minecraft.world.item.ItemStack heldStack, '
            f'net.minecraft.world.level.block.state.BlockState {st}, net.minecraft.world.level.Level {lv}, net.minecraft.core.BlockPos {ps}, '
            f'net.minecraft.world.entity.player.Player {pl}, net.minecraft.world.InteractionHand {hd}, net.minecraft.world.phys.BlockHitResult {hit})')
    body = text[m.end() - m.start():]
    body = re.sub(r'(?:net\.minecraft\.world\.)?InteractionResult\.sidedSuccess\(', 'net.minecraft.world.ItemInteractionResult.sidedSuccess(', body)
    for a, b in (('SUCCESS', 'SUCCESS'), ('CONSUME', 'CONSUME'), ('PASS', 'PASS_TO_DEFAULT_BLOCK_INTERACTION'), ('FAIL', 'FAIL'),
                 ('SUCCESS_NO_ITEM_USED', 'SUCCESS'), ('CONSUME_PARTIAL', 'CONSUME_PARTIAL')):
        body = re.sub(r'(?<![\w.])(?:net\.minecraft\.world\.)?InteractionResult\.' + a + r'\b', 'net.minecraft.world.ItemInteractionResult.' + b, body)
    body = re.sub(r'super\.use\(', f'super.useItemOn(heldStack, ', body)
    return head + body


def conv_synched(text, m):
    t = text.replace(m.group(0), 'protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder)', 1)
    t = t.replace('super.defineSynchedData();', 'super.defineSynchedData(builder);')
    t = re.sub(r'(?:this\.)?entityData\.define\(', 'builder.define(', t)
    return t


def port(s):
    s = each_method(s, USE, conv_use)
    s = each_method(s, re.compile(r'protected void defineSynchedData\(\)'), conv_synched)
    # appendHoverText(ItemStack, Level, List, TooltipFlag) -> TooltipContext
    s = re.sub(r'appendHoverText\(((?:final )?(?:[\w.]*\.)?ItemStack \w+),\s*(?:@Nullable )?(?:final )?(?:[\w.]*\.)?Level (\w+),',
               r'appendHoverText(\1, net.minecraft.world.item.Item.TooltipContext \2,', s)
    s = re.sub(r'super\.appendHoverText\((\w+), (\w+), (\w+), (\w+)\)', r'super.appendHoverText(\1, \2, \3, \4)', s)
    # getUseDuration(ItemStack) -> (ItemStack, LivingEntity)
    s = re.sub(r'public int getUseDuration\(((?:[\w.]*\.)?ItemStack \w+)\)', r'public int getUseDuration(\1, net.minecraft.world.entity.LivingEntity user)', s)
    # finalizeSpawn: the CompoundTag parameter is gone
    s = re.sub(r'(finalizeSpawn\([^;{)]*?(?:@Nullable )?(?:[\w.]*\.)?SpawnGroupData \w+),\s*(?:@Nullable )?(?:[\w.]*\.)?CompoundTag \w+\)', r'\1)', s)
    s = re.sub(r'(super\.finalizeSpawn\(\w+, \w+, \w+, \w+), \w+\)', r'\1)', s)
    s = re.sub(r'(\.finalizeSpawn\([^;]*?), (?:null|\(CompoundTag\) null)\)', r'\1)', s)
    # block entities
    s = re.sub(r'protected void saveAdditional\(((?:[\w.]*\.)?CompoundTag \w+)\)',
               r'protected void saveAdditional(\1, net.minecraft.core.HolderLookup.Provider registries)', s)
    s = re.sub(r'super\.saveAdditional\((\w+)\);', r'super.saveAdditional(\1, registries);', s)
    s = re.sub(r'public void load\(((?:[\w.]*\.)?CompoundTag \w+)\)', r'protected void loadAdditional(\1, net.minecraft.core.HolderLookup.Provider registries)', s)
    s = re.sub(r'super\.load\((\w+)\);', r'super.loadAdditional(\1, registries);', s)
    s = re.sub(r'public (?:net\.minecraft\.nbt\.)?CompoundTag getUpdateTag\(\)', 'public net.minecraft.nbt.CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries)', s)
    s = re.sub(r'saveWithoutMetadata\(\)', 'saveWithoutMetadata(registries)', s)
    # saved data
    s = re.sub(r'public (?:net\.minecraft\.nbt\.)?CompoundTag save\(((?:[\w.]*\.)?CompoundTag \w+)\)',
               r'public net.minecraft.nbt.CompoundTag save(\1, net.minecraft.core.HolderLookup.Provider registries)', s)
    s = re.sub(r'\.computeIfAbsent\(([\w.]+)::load, ((?:\(\) ->|[\w.]+::new)[^,]*?), ("[^"]+"|[\w.]+)\)',
               r'.computeIfAbsent(new net.minecraft.world.level.saveddata.SavedData.Factory<>(\2, (tag, reg) -> \1.load(tag), null), \3)', s)
    return s


files = sys.argv[1:] or [os.path.join(d, f) for d, _, fs in os.walk(SRC) for f in fs if f.endswith('.java')]
n = 0
for p in files:
    s = open(p).read()
    t = port(s)
    if t != s:
        open(p, 'w').write(t); n += 1
print('ported', n, 'files')
