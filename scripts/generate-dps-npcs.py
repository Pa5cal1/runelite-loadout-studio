#!/usr/bin/env python3
"""Regenerate src/main/resources/com/loadoutstudio/dps-npcs.tsv from the OSRS Wiki.

Reads the public infobox_monster bucket (one or two requests) and writes the combat statistics the
DPS calculator needs for every attackable NPC version. Run it from the repository root:

    python3 scripts/generate-dps-npcs.py

Game statistics on the OSRS Wiki are available under CC BY-NC-SA 3.0; see dps-npcs-SOURCE.txt.
"""
import datetime
import json
import os
import time
import urllib.parse
import urllib.request

FIELDS = ['page_name', 'page_name_sub', 'id', 'name', 'version_anchor', 'combat_level', 'size', 'hitpoints', 'defence_level',
          'magic_level', 'stab_defence_bonus', 'slash_defence_bonus', 'crush_defence_bonus', 'magic_defence_bonus',
          'light_range_defence_bonus', 'standard_range_defence_bonus', 'heavy_range_defence_bonus', 'attribute']
OUT = os.path.join('src', 'main', 'resources', 'com', 'loadoutstudio', 'dps-npcs.tsv')
AGENT = 'LoadoutStudio data build (RuneLite plugin; https://github.com/Pa5cal1/runelite-loadout-studio)'


def fetch():
    rows, offset = [], 0
    while True:
        query = "bucket('infobox_monster').select(%s).limit(5000).offset(%d).run()" % (
            ','.join("'%s'" % f for f in FIELDS), offset)
        url = 'https://oldschool.runescape.wiki/api.php?' + urllib.parse.urlencode(
            {'action': 'bucket', 'format': 'json', 'query': query})
        with urllib.request.urlopen(urllib.request.Request(url, headers={'User-Agent': AGENT}), timeout=60) as r:
            data = json.load(r)
        if 'error' in data:
            raise SystemExit(data['error'])
        page = data.get('bucket', [])
        rows += page
        if len(page) < 5000:
            return rows
        offset += 5000
        time.sleep(3)


def clean(text):
    return ' '.join(str(text).replace('\t', ' ').split())


def number(row, key, default):
    value = row.get(key)
    return default if value is None or value == '' else int(value)


# The Wiki bucket leaves defence_level empty when it scales during the fight; use the full-HP value.
OVERRIDES = {
    ('Vardorvis', 'Post-quest'): {'defence_level': 215},
    ('Vardorvis', 'Awakened'): {'defence_level': 268},
    ('Vardorvis', 'Quest'): {'defence_level': 180},
}
# When one NPC ID belongs to several versions, the version without these words is the default for that ID.
SPECIAL_VERSIONS = ('challenge mode', 'awakened', 'deadman', 'entry', 'enraged', 'hard mode', '(hard', 'hard)',
                    'phosani', 'annihilation', 'pvm arena', 'unused', 'nightmare zone', 'echo', '(quest')


def penalty(name):
    lower = name.lower()
    return sum(1 for word in SPECIAL_VERSIONS if word in lower)


def main():
    rows = []
    dropped = []
    for r in fetch():
        sub = r.get('page_name_sub') or ''
        version = clean(sub.split('#', 1)[1]) if '#' in sub else clean(r.get('version_anchor') or '')
        r.update(OVERRIDES.get((r.get('page_name'), version), {}))
        ids = sorted({int(i) for i in (r.get('id') or []) if str(i).strip().isdigit()})
        if not ids:
            continue
        if r.get('defence_level') is None:
            if number(r, 'hitpoints', 0) >= 100:
                dropped.append(clean(r['page_name']) + ' ' + version)
            continue
        base = clean(r['page_name']) + (' (' + version + ')' if version else '')
        rows.append((base, ids, r))
    rows.sort(key=lambda row: (row[0].lower(), number(row[2], 'combat_level', 0), row[1]))
    counts = {}
    for base, _, _ in rows:
        counts[base] = counts.get(base, 0) + 1
    out, used = [], set()
    for base, ids, r in rows:
        name = base
        if counts[base] > 1:
            level = number(r, 'combat_level', 0)
            name = base[:-1] + ', lvl %d)' % level if base.endswith(')') else base + ' (lvl %d)' % level
        suffix = 2
        unique = name
        while unique in used:
            unique = '%s #%d' % (name, suffix)
            suffix += 1
        used.add(unique)
        out.append([unique, ','.join(map(str, ids)), number(r, 'combat_level', 0), max(1, number(r, 'size', 1)),
                    number(r, 'hitpoints', 0), number(r, 'defence_level', 1), number(r, 'magic_level', 1),
                    number(r, 'stab_defence_bonus', 0), number(r, 'slash_defence_bonus', 0),
                    number(r, 'crush_defence_bonus', 0), number(r, 'magic_defence_bonus', 0),
                    number(r, 'light_range_defence_bonus', 0), number(r, 'standard_range_defence_bonus', 0),
                    number(r, 'heavy_range_defence_bonus', 0), ','.join(sorted(r.get('attribute') or []))])
    best = {}
    for row in out:
        for i in map(int, row[1].split(',')):
            rank = (penalty(row[0]), row[0].lower())
            if i not in best or rank < best[i][0]:
                best[i] = (rank, row[0])
    for row in out:
        row.append(','.join(str(i) for i in map(int, row[1].split(',')) if best[i][1] == row[0]))
    header = ['# OSRS Wiki infobox_monster, retrieved ' + datetime.date.today().isoformat()
              + '. CC BY-NC-SA 3.0, see dps-npcs-SOURCE.txt. Regenerate with scripts/generate-dps-npcs.py.',
              '\t'.join(['name', 'ids', 'level', 'size', 'hitpoints', 'defence', 'magic', 'stab', 'slash', 'crush',
                         'magic_bonus', 'light', 'standard', 'heavy', 'attributes', 'default_for'])]
    with open(OUT, 'w', encoding='utf-8', newline='\n') as f:
        f.write('\n'.join(header + ['\t'.join(map(str, row)) for row in out]) + '\n')
    print('%d NPC versions written to %s' % (len(out), OUT))
    if dropped:
        print('Skipped without a defence level (add an override if one is attackable): ' + '; '.join(sorted(dropped)))


if __name__ == '__main__':
    main()
