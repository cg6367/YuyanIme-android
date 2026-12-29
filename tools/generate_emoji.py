"""Regenerate the offline keyboard from Unicode 18.0 emoji-test.txt.

Usage: python3 tools/generate_emoji.py /path/to/emoji-test.txt
Data: https://www.unicode.org/Public/18.0.0/emoji/emoji-test.txt
License: imesdk/src/main/assets/licenses/Unicode.txt
"""
from pathlib import Path
import re
import sys

# Mixed skin tones can use a pair of characters in place of a single base.
PAIRS = {
    '🫱‍🫲': '🤝',
    '👩‍🤝‍👩': '👭', '👩‍🤝‍👨': '👫', '👨‍🤝‍👨': '👬',
    '🧑‍❤‍💋‍🧑': '💏', '🧑‍❤‍🧑': '💑',
}
for person, gender in [('🧑', ''), ('👨', '‍♂'), ('👩', '‍♀')]:
    for joiner, base in [('🐰', '👯'), ('🫯', '🤼')]:
        PAIRS[f'{person}‍{joiner}‍{person}'] = base + gender

def build(source):
    groups = {}
    for line in source.splitlines():
        if line.startswith('# group: '):
            group = line.split(': ', 1)[1]
        elif '; fully-qualified' in line:
            symbol = line.split('# ')[1].split()[0]
            key = re.sub('[🏻-🏿️]', '', symbol)
            groups.setdefault(group, {}).setdefault(PAIRS.get(key, key), []).append(symbol)
    for group, records in groups.items():
        for variants in records.values():
            assert not re.search('[🏻-🏿]', variants[0]), variants
            yield '\t'.join([group, *variants])

if __name__ == '__main__':
    rows = list(build(Path(sys.argv[1]).read_text(encoding='utf-8')))
    items = [item for row in rows for item in row.split('\t')[1:]]
    assert len(items) == len(set(items)) == 3963 and '🫪' in items and '🫫' in items
    dst = Path(__file__).resolve().parents[1] / 'imesdk/src/main/assets/emoji/catalog.tsv'
    dst.write_text('\n'.join(rows) + '\n', encoding='utf-8')
