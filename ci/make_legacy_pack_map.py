"""Writes versions/<minecraft>/resources/kirmod/texturepacks/legacy.txt for 1.5.2, 1.6.4, 1.7.10, 1.8.8 and 1.8.9.

    python3 ci/make_legacy_pack_map.py <folder of extracted client jars>

The folder holds each version's client jar unzipped into <folder>/<minecraft>/ (1.4.7, 1.5.2, 1.6.4, 1.7.10, 1.8.8,
1.8.9; only the .png files are needed). Needs Pillow; CI doesn't run this, the tables it writes are committed.

Kirmod's bundled texture packs are made for 1.3/1.4: every block is a tile of terrain.png and every item a tile of
gui/items.png. From 1.5 the game reads one image per block and item (textures/blocks/stone.png), and from 1.6 every
image moved into a resource pack's assets/minecraft/textures/ under a new name. KirLegacyPack serves a bundled pack in
the new layout from such a table, a line per image of the new version:

    <new path> terrain <tile>     the tile of the pack's terrain.png (16 x 16 tiles at any resolution)
    <new path> items <tile>       the tile of the pack's gui/items.png
    <new path> file <old path>    the pack's image at its old path, as it is
    <new path> merge <old path>   the pack's image over the game's own at the new path: a GUI sheet the new version
                                  added to, where the pack is transparent

The new paths are the ones the version asks its texture pack for ("/textures/blocks/stone.png" in 1.5; in 1.6 and
later the resource path, "textures/blocks/stone.png"). An image is matched to its old place by its pixels: vanilla
1.4.7's tiles and files against each new version's images. Images that changed since are filled in from the table of
the version before (by the new path), and a few by hand (MANUAL). Animated textures (water, lava, fire, portal,
compass, clock) are left out: the pack's single tile can't stand in for a strip of frames, so the game's are used.
On 1.5 every image outside textures/ kept its path, and KirLegacyPack serves those as they are.
"""
import hashlib
import os
import sys

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))

# Images whose art changed since 1.4.7 but whose old tile or file is still the same thing: (version, new path, source).
MANUAL = [
    ('1.6.4', 'textures/blocks/lapis_block.png', 'terrain 144'),
    # 1.6 gave charcoal an image of its own: before, it was drawn as coal.
    ('1.6.4', 'textures/items/charcoal.png', 'items 7'),
    # GUI sheets 1.6 added to (horses, the language button...) where 1.4's are transparent.
    ('1.6.4', 'textures/gui/widgets.png', 'merge /gui/gui.png'),
    ('1.6.4', 'textures/gui/icons.png', 'merge /gui/icons.png'),
    ('1.6.4', 'textures/gui/container/inventory.png', 'merge /gui/inventory.png'),
]

# Atlas images of the new versions that are strips of animation frames, never matched to a single tile.
ANIMATED = ('water', 'lava', 'fire', 'portal', 'compass', 'clock')


def key(im):
    im = im.convert('RGBA')
    data = bytearray()
    for px in im.getdata():
        data += bytes((0, 0, 0, 0) if px[3] == 0 else px)
    return im.size, hashlib.md5(bytes(data)).hexdigest()


def tiles(path):
    im = Image.open(path).convert('RGBA')
    ts = im.size[0] // 16
    out = {}
    for i in range(256):
        t = im.crop((i % 16 * ts, i // 16 * ts, i % 16 * ts + ts, i // 16 * ts + ts))
        if t.getextrema()[3][1] > 0:
            out.setdefault(key(t), i)
    return out


def pngs(root):
    res = {}
    for base, _, files in os.walk(root):
        for f in files:
            if f.endswith('.png'):
                p = os.path.join(base, f)
                res[os.path.relpath(p, root).replace(os.sep, '/')] = p
    return res


def main():
    jars = sys.argv[1]
    old = os.path.join(jars, '1.4.7')
    terrain = tiles(os.path.join(old, 'terrain.png'))
    items = tiles(os.path.join(old, 'gui', 'items.png'))
    oldfiles = {}
    for rel, p in sorted(pngs(old).items()):
        if rel not in ('terrain.png', 'gui/items.png', 'pack.png'):
            oldfiles.setdefault(key(Image.open(p)), '/' + rel)

    previous = {}
    for version, prefix, request in (('1.5.2', '', '/'), ('1.6.4', 'assets/minecraft/', ''), ('1.7.10', 'assets/minecraft/', ''),
                                     ('1.8.8', 'assets/minecraft/', ''), ('1.8.9', 'assets/minecraft/', '')):
        table = {}
        for rel, p in sorted(pngs(os.path.join(jars, version)).items()):
            if not rel.startswith(prefix):
                continue
            path = request + rel[len(prefix):]
            name = os.path.basename(rel)
            if any(name.startswith(a) for a in ANIMATED) and ('/blocks/' in rel or '/items/' in rel):
                continue
            k = key(Image.open(p))
            atlases = [('terrain', terrain), ('items', items)]
            if '/items/' in rel:
                atlases.reverse()
            src = None
            for atlas, t in atlases:
                if k in t:
                    src = '%s %d' % (atlas, t[k])
                    break
            if src is None and k in oldfiles:
                src = 'file ' + oldfiles[k]
            if src is None:
                src = previous.get(path)
            if src is None:
                continue
            if version == '1.5.2' and src.startswith('file ') and src[5:] == path:
                continue  # 1.5 asks for it at its old path: served as it is
            if src.startswith('file ') and '/gui/' in '/' + path.lstrip('/'):
                src = 'merge ' + src[5:]
            table[path] = src
        for v, path, src in MANUAL:
            if v == version or (v == '1.6.4' and version != '1.5.2' and path not in table):
                table[path] = src
        if version == '1.5.2':
            # 1.5 added to gui.png where 1.4's is transparent.
            table['/gui/gui.png'] = 'merge /gui/gui.png'
        previous = table

        out = os.path.join(ROOT, 'versions', version, 'resources', 'kirmod', 'texturepacks', 'legacy.txt')
        os.makedirs(os.path.dirname(out), exist_ok=True)
        with open(out, 'w', encoding='utf-8', newline='\n') as fh:
            fh.write('# Where Minecraft %s finds a 1.4 texture pack\'s images (KirLegacyPack): made by ci/make_legacy_pack_map.py.\n'
                     % version)
            for path in sorted(table):
                fh.write('%s %s\n' % (path, table[path]))
        print('%s: %d images' % (version, len(table)))


if __name__ == '__main__':
    main()
