"""Lays out one Kirmod build for MCPCommit: a Minecraft version, regular or Lite.

    python3 ci/layout.py 1.4.7            -> build/1.4.7/omnimcp.json
    python3 ci/layout.py 1.4.7 --lite     -> build/1.4.7-lite/omnimcp.json
    python3 ci/layout.py --list           -> the versions, one per line (CI's build matrix)

Kirmod's sources are shared by every version. The build folder gets:

- src/: src/, then each folder listed in versions/<version>/layers.txt (code several versions share, such
  as layers/atlas-textures/ for the versions before 1.5), then versions/<version>/: the src/ of each laid
  over the last. A file replaces the one of the same path before it, or adds one (a stand-in, or what only
  one version has). Paths in versions/<version>/remove.txt are left out. Each source then keeps the lines
  meant for the version: what differs between versions (KirCompat, the Kir*Base classes...) is written once,
  with each version's lines between //#if MC >= 1.5 / //#elif / //#else / //#endif (see preprocess), and a
  source with no code left for the version is left out too. The vanilla classes named in
  versions/<version>/renames.txt are renamed in every source ("Vec3 Vec3D": before 1.3 the class is Vec3D).
- src/net/minecraft/src/KirNames.java, generated: the Minecraft version, and the obfuscated name of every
  vanilla field and method Kirmod looks up by reflection (KirUtil.findField(RenderGlobal.class,
  "worldRenderers") and the like), from versions/<version>/mappings.tsv.gz. A name that the version
  doesn't have fails the layout, and so the CI build, instead of quietly turning a feature off in game.
- resources/: resources/ with the layers' and the version's resources/ laid over it the same way, minus
  remove.txt's paths, plus versions/<version>/textures.txt's images under new names (1.5's block textures),
  the items of versions/<version>/invtweaks-tree.txt added to Inventory Tweaks' default tree.
- OptiFine is never put in the build: it is an optional dependency the player installs (versions/<version>/optifine.json
  pins the build DOWNLOADS.md links, see ci/optifine.py).
- omnimcp.json: versions/<version>/omnimcp.json, with its paths pointed at the above.

With --lite, KirEdition.LITE is true, and the Texture Packs, Skin Packs and Capes screens and their
bundled packs are left out (see KirEdition).
"""
import argparse
import gzip
import json
import os
import re
import shutil
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import optifine  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
VERSIONS = os.path.join(ROOT, 'versions')
JAVA_DIR = os.path.join('net', 'minecraft', 'src')

LITE_EXCLUDE = ['net/minecraft/src/GuiKirmodTexturePacks', 'net/minecraft/src/GuiKirmodSkins',
                'net/minecraft/src/GuiKirmodCapes']
LITE_REMOVE = ['resources/kirmod/texturepacks', 'resources/kirmod/skins', 'resources/kirmod/capes']

# Calls whose string argument is the MCP name of a vanilla member: (regex, kind). Group 1 is the class,
# group 2 the name.
CALLS = [
    (r'\b(?:findField|fieldNames|findOptionalField)\(\s*(\w+)\.class\s*,\s*"(\w+)"', 'F'),
    (r'\bsetStaticField\(\s*(\w+)\.class\s*,[^;]*?,\s*"(\w+)"\s*\)', 'F'),
    (r'\b(?:findMethod|methodNames)\(\s*(\w+)\.class\s*,\s*"(\w+)"', 'M'),
    (r'\bfindSuper\(\s*(\w+)\.class\s*,\s*new Class\[\]\s*\{[^}]*\}\s*,\s*"(\w+)"', 'M'),
]
# The same calls with anything but a class literal and a string literal: the name can't be checked. A helper
# that hands on its own (owner, name) is fine: its callers are checked.
UNCHECKABLE = re.compile(r'\b(findField|fieldNames|findOptionalField|findMethod|methodNames|findSuper|setStaticField)'
                         r'\((?!\s*(?:Class|String)\b)(?!\s*owner\s*,\s*name\b)(?!\s*\w+\.class\s*,[^;]*?"\w+")')


def fail(msg):
    sys.exit('layout: ' + msg)


def versions():
    """The versions, oldest first (a1.2.6 before b1.7.3 before 1.0; see optifine.version_key)."""
    return sorted((v for v in os.listdir(VERSIONS) if os.path.isfile(os.path.join(VERSIONS, v, 'omnimcp.json'))),
                  key=optifine.version_key)


def overlay(src, dest):
    """Copies src's files into dest, replacing what is there."""
    if not os.path.isdir(src):
        return []
    added = []
    for base, _, files in os.walk(src):
        for name in files:
            rel = os.path.relpath(os.path.join(base, name), src)
            os.makedirs(os.path.join(dest, os.path.dirname(rel)), exist_ok=True)
            shutil.copy2(os.path.join(base, name), os.path.join(dest, rel))
            added.append(rel)
    return added


def remove(out, paths):
    for rel in paths:
        path = os.path.join(out, rel)
        if os.path.isdir(path):
            shutil.rmtree(path)
        elif os.path.isfile(path):
            os.remove(path)
        else:
            fail('remove: %s is not in the build' % rel)


def read_list(path):
    if not os.path.isfile(path):
        return []
    with open(path, encoding='utf-8') as fh:
        return [l.strip() for l in fh if l.strip() and not l.lstrip().startswith('#')]


DIRECTIVE = re.compile(r'^\s*//#(if|elif|else|endif)\b(.*)$')
CONDITION_TERM = re.compile(r'^MC\s*(==|!=|>=|<=|>|<)\s*([ab]?\d+(?:\.\d+)*)$')


def condition_true(version, cond, where):
    """
    Evaluates a //#if condition for a version: terms "MC <op> <version>" (op one of == != >= <= > <), joined by &&
    (binding tighter) and ||. Versions compare as Minecraft versions (optifine.version_key: a1.2.6 before b1.7.3 before 1.0, and
    1.5 before 1.5.2, so "MC >= 1.5" is true for 1.5.2 and "MC < 1.5" is false for it).
    """
    key = optifine.version_key(version)
    alternatives = []
    for alternative in cond.split('||'):
        terms = []
        for term in alternative.split('&&'):
            m = CONDITION_TERM.match(term.strip())
            if not m:
                fail('%s: "%s" is not a condition like "MC >= 1.5" (terms joined by && and ||)' % (where, cond.strip()))
            op, other = m.group(1), optifine.version_key(m.group(2))
            terms.append({'==': key == other, '!=': key != other, '>=': key >= other, '<=': key <= other,
                          '>': key > other, '<': key < other}[op])
        alternatives.append(all(terms))
    return any(alternatives)


def preprocess(version, src):
    """
    Keeps the lines of each source meant for this version. Code that differs between versions is written once, with
    the differing lines between

        //#if MC >= 1.5
        ...
        //#elif MC >= 1.3
        ...
        //#else
        ...
        //#endif

    (nestable; see condition_true). Lines of the branches not taken, and the directives, become empty lines, so line
    numbers in compile errors still match the source. A source left with no code at all (the whole file inside an
    //#if, such as one with "//#if MC >= 1.3 && MC < 1.7" first and "//#endif" last) is not part of this version's
    build. Returns the number of sources left out.
    """
    dropped = 0
    for base, _, files in os.walk(src):
        for name in files:
            if not name.endswith('.java'):
                continue
            path = os.path.join(base, name)
            with open(path, encoding='utf-8') as fh:
                lines = fh.read().split('\n')
            if not any(DIRECTIVE.match(l) for l in lines):
                continue
            rel = os.path.relpath(path, src)
            # each open //#if: [this branch active, a branch of the chain already taken, an //#else seen]
            stack = []
            out = []
            for n, line in enumerate(lines, 1):
                where = '%s:%d' % (rel, n)
                m = DIRECTIVE.match(line)
                outer = all(frame[0] for frame in stack)
                if not m:
                    out.append(line if outer else '')
                    continue
                kind, rest = m.group(1), m.group(2).strip()
                if kind == 'if':
                    take = condition_true(version, rest, where)
                    stack.append([take, take, False])
                elif not stack:
                    fail('%s: //#%s without //#if' % (where, kind))
                elif kind == 'elif':
                    frame = stack[-1]
                    if frame[2]:
                        fail('%s: //#elif after //#else' % where)
                    take = not frame[1] and condition_true(version, rest, where)
                    frame[0], frame[1] = take, frame[1] or take
                elif kind == 'else':
                    frame = stack[-1]
                    if frame[2] or rest:
                        fail('%s: //#else must be alone, once per //#if' % where)
                    frame[0], frame[1], frame[2] = not frame[1], True, True
                else:
                    if rest:
                        fail('%s: //#endif takes no condition' % where)
                    stack.pop()
                out.append('')
            if stack:
                fail('%s: //#if without //#endif' % rel)
            if not any(l.strip() for l in out):
                os.remove(path)
                dropped += 1
                continue
            with open(path, 'w', encoding='utf-8', newline='\n') as fh:
                fh.write('\n'.join(out))
    return dropped


def load_mappings(version, packages=None):
    """
    classes: MCP name -> obfuscated; fields and methods: (class, name) -> names to try at runtime besides the
    one asked for: the obfuscated name(s), then the member's other names in this version (a searge name's MCP
    name and the other way round), so a lookup also works in a deobfuscated MCP run. packages, if given, is
    filled with MCP name -> full name (net/minecraft/client/Minecraft) for the mappings that have it.
    """
    classes, members, aliases = {}, {}, {}
    with gzip.open(os.path.join(VERSIONS, version, 'mappings.tsv.gz'), 'rt', encoding='utf-8') as fh:
        for line in fh:
            kind, cls, name, desc, obf = line.rstrip('\n').split('\t')
            if kind == 'A':
                continue  # aliases, for member_renames only
            if kind == 'C':
                classes[cls] = obf
                if packages is not None and desc != '-':
                    packages[cls] = desc
                continue
            names = members.setdefault((kind, cls, name), [])
            if obf not in names:
                names.append(obf)
            aliases.setdefault((kind, cls, obf), set()).add(name)
    fields, methods = {}, {}
    for (kind, cls, name), obfs in members.items():
        others = sorted(set().union(*[aliases[(kind, cls, o)] for o in obfs]) - {name})
        (fields if kind == 'F' else methods)[(cls, name)] = obfs + others
    return classes, fields, methods


TREE = os.path.join('resources', 'kirmod', 'invtweaks', 'DefaultTree.dat')


def add_tree_items(version, out):
    """Adds the items of versions/<version>/invtweaks-tree.txt to Inventory Tweaks' default tree."""
    additions = read_list(os.path.join(VERSIONS, version, 'invtweaks-tree.txt'))
    if not additions:
        return 0
    path = os.path.join(out, TREE)
    with open(path, encoding='utf-8') as fh:
        text = fh.read()
    for line in additions:
        category, element = line.split(None, 1)
        end = text.find('</%s>' % category)
        if end < 0:
            fail('%s: the tree has no category <%s>' % (os.path.join('versions', version, 'invtweaks-tree.txt'), category))
        start = text.rfind('\n', 0, end) + 1
        indent = text[start:end]
        text = text[:start] + indent + '  ' + element + '\n' + text[start:]
    with open(path, 'w', encoding='utf-8') as fh:
        fh.write(text)
    return len(additions)


def export_textures(version, out):
    """
    Copies images to where 1.5's texture maps load icons from: each line of versions/<version>/textures.txt
    is "blocks" or "items" and an image or folder of images under resources/; kirmod/festive/chest_top.png
    becomes textures/blocks/kirmod_festive_chest_top.png, the file of the icon "kirmod_festive_chest_top".
    A line "root <folder>" puts them under that folder instead of textures/ (from 1.6 the game reads its
    resources from assets/minecraft/textures/).
    """
    count = 0
    root = 'textures'
    for line in read_list(os.path.join(VERSIONS, version, 'textures.txt')):
        kind, rel = line.split(None, 1)
        if kind == 'root':
            root = rel.strip().strip('/')
            continue
        if kind not in ('blocks', 'items'):
            fail('textures.txt: "%s" is not blocks or items' % kind)
        src = os.path.join(out, 'resources', rel)
        if os.path.isdir(src):
            files = [os.path.join(rel, f) for f in sorted(os.listdir(src)) if f.endswith('.png')]
        elif os.path.isfile(src):
            files = [rel]
        else:
            fail('textures.txt: resources/%s is not in the build' % rel)
        for f in files:
            name = os.path.splitext(f)[0].replace('\\', '/').replace('/', '_')
            dest = os.path.join(out, 'resources', root, kind, name + '.png')
            os.makedirs(os.path.dirname(dest), exist_ok=True)
            shutil.copy2(os.path.join(out, 'resources', f), dest)
            count += 1
    return count


IMPORT = re.compile(r'^import\s+(net\.minecraft\.[\w.]+)\.(\w+)\s*;[ \t]*\n', re.M)
PACKAGE_LINE = re.compile(r'^package\s+[\w.]+\s*;[ \t]*\n', re.M)
CODE_NOISE = re.compile(r'//[^\n]*|/\*.*?\*/|"(?:\\.|[^"\\\n])*"|\'(?:\\.|[^\'\\\n])*\'', re.S)


# What member renames leave alone besides comments and text: import lines, and qualified names of the JDK and the
# libraries (java.awt.image.BufferedImage: "image" is a field name in some Minecraft versions).
MEMBER_NOISE = re.compile(CODE_NOISE.pattern + r'|^\s*import\s+[\w.*]+\s*;|\b(?:java|javax|org|sun|paulscode|com)(?:\.\w+)+',
                          re.S | re.M)


def member_renames(version, other):
    """
    The member names to rename for "members <other>" in versions/<version>/renames.txt: Kirmod's sources name a vanilla
    field or method as Minecraft <other>'s MCP does (b1.7.3's entityRenderer), and this version's MCP calls the same
    member otherwise (a1.2.6's field_9243_r, unnamed there). Members are matched by their searge name (field_9243_r is
    that field in most MCP versions), which both versions' mappings.tsv.gz carry, or by an alias (an "A" line: the
    searge name a later MCP gave a member it renumbered, see ci/extract_mappings.py). A name is left out (and listed in
    the second value) when it would be ambiguous as a whole word: it stands for members that get different names here,
    or for members of which some have no match in a class this version has, or it is already the name of another
    member of this version.
    """
    def groups(v):
        out, classes = {}, set()
        with gzip.open(os.path.join(VERSIONS, v, 'mappings.tsv.gz'), 'rt', encoding='utf-8') as fh:
            for line in fh:
                kind, cls, name, desc, obf = line.rstrip('\n').split('\t')
                if kind == 'C':
                    classes.add(cls)
                elif kind == 'A':
                    key = ('F', cls, '-', obf) if desc == 'F' else ('M', cls, desc, obf)
                    out.setdefault(key, [set(), set()])[1].add(name)
                else:
                    out.setdefault((kind, cls, desc, obf), [set(), set()])[0].add(name)
        return out, classes

    def searge_of(names):
        return {n for n in names if re.match(r'^(field|func)_\d+_', n)}

    theirs, _ = groups(other)
    ours, our_classes = groups(version)
    our_names, by_searge = set(), {}
    for (kind, cls, desc, obf), (names, aliases) in ours.items():
        our_names.update(names)
        named = sorted(names - searge_of(names))
        source = named[0] if named else sorted(searge_of(names))[0]
        for s in searge_of(names) | aliases:
            by_searge.setdefault(s, set()).add(source)
    wanted, unmatched = {}, set()
    for (kind, cls, desc, obf), (names, _) in theirs.items():
        found = set()
        for s in searge_of(names):
            found |= by_searge.get(s, set())
        for name in names - searge_of(names):
            if found:
                wanted.setdefault(name, set()).update(found)
            elif cls in our_classes:
                unmatched.add(name)
    pairs, skipped = {}, []
    for name, new in sorted(wanted.items()):
        if new == {name}:
            continue
        if len(new) != 1 or name in our_names or name in unmatched:
            skipped.append(name)
            continue
        pairs[name] = new.pop()
    return pairs, skipped


def rename_types(version, src):
    """
    Renames vanilla classes in every source as versions/<version>/renames.txt says, one "<name> <new name>" a line:
    shared code names a class as most versions call it (Vec3), and a version that calls it otherwise (Vec3D before
    1.3) lists it here. Whole words only, so Vec3Pool or vec3() are left alone. The new name may be one of Kirmod's own
    classes standing in for the old one (1.8: "Tessellator KirTess", "GL11 KirGL", which keep 1.7's API on top of
    1.8's): that class's own source is left out of the rename (it calls the real one), and an import of the old class
    elsewhere, now naming Kirmod's (import org.lwjgl.opengl.KirGL), is dropped.

    A line "members <version>" renames vanilla fields and methods too (see member_renames): Kirmod's sources are written
    with that version's MCP names, and this version's MCP names many of the same members otherwise or not at all. These
    renames apply to code only, not to comments or text, except a string literal that is just the name (what
    KirUtil.findField and the like are given). A line "keep <name>" leaves a name out of them: one Kirmod also calls on
    a class that isn't Minecraft's (Class.getResourceAsStream, the sound library's getPitch). "package -": see
    default_package. A line "member <name> <new name>" renames one member the same way, for a version whose MCP renamed
    a member Kirmod's sources use everywhere (1.8: Minecraft.fontRenderer is fontRendererObj); only for a name that
    means that member wherever the sources use it.
    """
    pairs = []
    members = {}
    single = {}
    keep = set()
    for line in read_list(os.path.join(VERSIONS, version, 'renames.txt')):
        pair = line.split()
        if len(pair) == 2 and pair[0] == 'members':
            members, _ = member_renames(version, pair[1])
            continue
        if len(pair) == 2 and pair[0] == 'keep':
            keep.add(pair[1])
            continue
        if len(pair) == 2 and pair[0] == 'package':
            continue  # see default_package
        if len(pair) == 3 and pair[0] == 'member':
            single[pair[1]] = pair[2]
            continue
        if len(pair) != 2:
            fail('versions/%s/renames.txt: "%s" is not "<name> <new name>"' % (version, ' '.join(pair)))
        pairs.append(pair)
    for name in keep:
        members.pop(name, None)
    members.update(single)
    if not pairs and not members:
        return 0
    table = dict(pairs)
    pattern = re.compile(r'\b(%s)\b' % '|'.join(re.escape(a) for a, _ in pairs)) if pairs else None
    word = re.compile(r'\b[A-Za-z_]\w*\b')

    def code_rename(text):
        return word.sub(lambda m: members.get(m.group(0), m.group(0)), text)

    def member_rename(text):
        out, at = [], 0
        for m in MEMBER_NOISE.finditer(text):
            out.append(code_rename(text[at:m.start()]))
            noise = m.group(0)
            if noise.startswith('"') and noise[1:-1] in members:
                noise = '"%s"' % members[noise[1:-1]]
            out.append(noise)
            at = m.end()
        out.append(code_rename(text[at:]))
        return ''.join(out)

    own = {b for _, b in pairs if os.path.isfile(os.path.join(src, JAVA_DIR, b + '.java'))}
    stale_import = re.compile(r'^import\s+(?!net\.minecraft\.src\.)[\w.]+\.(%s)\s*;[ \t]*\n' % '|'.join(map(re.escape, own)),
                              re.M) if own else None
    changed = 0
    for base, _, files in os.walk(src):
        for name in files:
            if not name.endswith('.java'):
                continue
            path = os.path.join(base, name)
            with open(path, encoding='utf-8') as fh:
                text = fh.read()
            new = text
            if pattern:
                skip = name[:-5] if name[:-5] in own else None
                new = pattern.sub(lambda m: m.group(1) if table[m.group(1)] == skip else table[m.group(1)], new)
            if stale_import:
                new = stale_import.sub('', new)
            if members:
                new = member_rename(new)
            if new != text:
                with open(path, 'w', encoding='utf-8', newline='\n') as fh:
                    fh.write(new)
                changed += 1
    return changed


def fix_imports(version, src):
    """
    Points Kirmod's sources at the version's vanilla packages. They are written as if every vanilla class were in
    net.minecraft.src (as in MCP up to 1.6, where Kirmod's own classes are too), apart from Minecraft and
    MinecraftServer, imported from net.minecraft.client and .server as up to 1.5. Where the version's MCP puts a
    class elsewhere (1.6.4: Minecraft in net.minecraft.src; 1.7: everything in packages), an import of it is
    corrected, or dropped for net.minecraft.src, and every vanilla class a file names gets an import. Only for
    mappings that know the packages (versions/<version>/mappings.tsv.gz from ci/extract_mappings.py).
    """
    packages = {}
    load_mappings(version, packages)
    if not packages:
        return 0
    own = set()
    for base, _, files in os.walk(os.path.join(src, JAVA_DIR)):
        own.update(os.path.splitext(f)[0] for f in files if f.endswith('.java'))
    changed = 0
    for base, _, files in os.walk(src):
        for name in files:
            if not name.endswith('.java'):
                continue
            path = os.path.join(base, name)
            with open(path, encoding='utf-8') as fh:
                text = fh.read()
            pkg = os.path.relpath(base, src).replace(os.sep, '.')

            def fix(m):
                cls = m.group(2)
                full = packages.get(cls)
                if not full or cls in own:
                    return m.group(0)
                want = full.rsplit('/', 1)[0].replace('/', '.')
                return '' if want == pkg else 'import %s.%s;\n' % (want, cls)
            new = IMPORT.sub(fix, text)
            imported = set(re.findall(r'^import\s+[\w.]+\.(\w+)\s*;', new, re.M))
            used = set(re.findall(r'\b([A-Z]\w*)\b', CODE_NOISE.sub(' ', new)))
            extra = []
            for cls in sorted(used - imported - own):
                full = packages.get(cls)
                if full and '$' not in full and full.rsplit('/', 1)[0].replace('/', '.') != pkg:
                    extra.append('import %s;\n' % full.replace('/', '.'))
            if extra:
                m = PACKAGE_LINE.search(new)
                at = m.end() if m else 0
                new = new[:at] + '\n' + ''.join(extra) + new[at:]
            if new != text:
                with open(path, 'w', encoding='utf-8', newline='\n') as fh:
                    fh.write(new)
                changed += 1
    return changed


def default_package(version, src):
    """
    For a version whose MCP leaves every class in the default package (RevEng, Alpha 1.1.2: "package -" in its
    renames.txt), where Java can't name them from net.minecraft.src: moves the sources there, without their package
    line and their imports of Minecraft's classes. They are reobfuscated into the default package all the same, as on
    every version before 1.3.
    """
    if ['package', '-'] not in [line.split() for line in read_list(os.path.join(VERSIONS, version, 'renames.txt'))]:
        return 0
    moved = 0
    for base, _, files in list(os.walk(src)):
        for name in files:
            path = os.path.join(base, name)
            if not name.endswith('.java') or base == src:
                continue
            with open(path, encoding='utf-8') as fh:
                text = fh.read()
            text = PACKAGE_LINE.sub('', text, count=1)
            text = re.sub(r'^import\s+net\.minecraft\.(?:src|client)\.\w+\s*;[ \t]*\n', '', text, flags=re.M)
            target = os.path.join(src, name)
            if os.path.exists(target):
                fail('%s: two sources would be %s' % (version, name))
            with open(target, 'w', encoding='utf-8', newline='\n') as fh:
                fh.write(text)
            os.remove(path)
            moved += 1
    for base, dirs, files in sorted(os.walk(src), key=lambda x: -len(x[0])):
        if base != src and not os.listdir(base):
            os.rmdir(base)
    return moved


def ascii_sources(src):
    """
    Writes every character past ASCII in the sources as a Java unicode escape (\\u00a7 for the section sign): javac
    reads the escape the same in any source encoding, and MCP 2.x compiles with ISO-8859-1, which would misread
    Kirmod's UTF-8. The compiled classes are the same either way.
    """
    changed = 0
    for base, _, files in os.walk(src):
        for name in files:
            if not name.endswith('.java'):
                continue
            path = os.path.join(base, name)
            with open(path, encoding='utf-8') as fh:
                text = fh.read()
            if text.isascii():
                continue
            new = ''.join(c if ord(c) < 128 else ''.join('\\u%04x' % u for u in (
                [ord(c)] if ord(c) < 0x10000 else [0xd800 + ((ord(c) - 0x10000) >> 10), 0xdc00 + ((ord(c) - 0x10000) & 0x3ff)]))
                for c in text)
            with open(path, 'w', encoding='ascii', newline='\n') as fh:
                fh.write(new)
            changed += 1
    return changed


def java_string(s):
    return '"%s"' % s.replace('\\', '\\\\').replace('"', '\\"')


def java_array(items, per_line=6):
    lines = []
    for i in range(0, len(items), per_line):
        lines.append('        ' + ', '.join(java_string(x) for x in items[i:i + per_line]) + ',')
    return '\n'.join(lines)


def make_names(version, src, lenient=False):
    """Writes KirNames.java into src for the reflected names found in it; fails on unknown names (lenient: warns)."""
    classes, fields, methods = load_mappings(version)
    used_f, used_m, errors = {}, {}, []
    for base, _, files in os.walk(src):
        for name in sorted(files):
            if not name.endswith('.java'):
                continue
            path = os.path.join(base, name)
            with open(path, encoding='utf-8', errors='replace') as fh:
                text = fh.read()
            where = lambda pos: '%s:%d' % (os.path.relpath(path, src), text.count('\n', 0, pos) + 1)
            for pattern, kind in CALLS:
                for m in re.finditer(pattern, text):
                    cls, member = m.group(1), m.group(2)
                    if cls not in classes:
                        continue  # not obfuscated: Kirmod's, ModLoader's, a library's
                    table, used = (fields, used_f) if kind == 'F' else (methods, used_m)
                    if (cls, member) not in table:
                        errors.append('%s: Minecraft %s has no %s %s.%s'
                                      % (where(m.start()), version, 'field' if kind == 'F' else 'method', cls, member))
                    else:
                        used[(cls, member)] = table[(cls, member)]
            if name != 'KirUtil.java':
                for m in UNCHECKABLE.finditer(text):
                    errors.append('%s: %s( needs a class literal and the member\'s MCP name as a string literal'
                                  % (where(m.start()), m.group(1)))
    if errors and lenient:
        print('layout: WARNING: reflected names that do not resolve:\n  ' + '\n  '.join(errors), file=sys.stderr)
    elif errors:
        fail('reflected names that do not resolve:\n  ' + '\n  '.join(errors))

    owners = sorted({cls for cls, _ in list(used_f) + list(used_m)})
    class_pairs, field_pairs, method_pairs = [], [], []
    for cls in owners:
        class_pairs += [classes[cls], cls]
    for (cls, member), names in sorted(used_f.items()):
        field_pairs += ['%s.%s' % (cls, member), ' '.join(names)]
    for (cls, member), obfs in sorted(used_m.items()):
        method_pairs += ['%s.%s' % (cls, member), ' '.join(obfs)]

    out = os.path.join(src, JAVA_DIR, 'KirNames.java')
    with open(out, 'w', encoding='utf-8', newline='\n') as fh:
        fh.write('''package net.minecraft.src;

/**
 * Generated by ci/layout.py from versions/%(v)s/mappings.tsv.gz: do not edit. The Minecraft version of this
 * build, and the obfuscated names of the vanilla classes, fields and methods Kirmod looks up by reflection
 * (pairs: the name Kirmod's code uses, then the names to try besides it, separated by spaces: the obfuscated
 * name, or a method's overloads, then the member's other MCP name in this version). See KirUtil.findField.
 */
final class KirNames
{
    static final String MC_VERSION = %(vq)s;

    static final String[] CLASSES = new String[] {
%(c)s
    };

    static final String[] FIELDS = new String[] {
%(f)s
    };

    static final String[] METHODS = new String[] {
%(m)s
    };

    private KirNames()
    {
    }
}
''' % {'v': version, 'vq': java_string(version), 'c': java_array(class_pairs), 'f': java_array(field_pairs, 4),
       'm': java_array(method_pairs, 4)})
    return len(used_f), len(used_m)


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument('version', nargs='?')
    ap.add_argument('--lite', action='store_true', help='lay out Kirmod Lite')
    ap.add_argument('--out', help='build folder (default build/<version>[-lite])')
    ap.add_argument('--list', action='store_true', help='print the versions and exit')
    ap.add_argument('--lenient-names', action='store_true',
                    help='only warn about reflected names the version lacks (while porting to a new version)')
    args = ap.parse_args()
    if args.list:
        print('\n'.join(versions()))
        return
    if args.version not in versions():
        fail('no versions/%s/omnimcp.json; versions: %s' % (args.version, ', '.join(versions())))

    vdir = os.path.join(VERSIONS, args.version)
    out = os.path.abspath(args.out or os.path.join(ROOT, 'build', args.version + ('-lite' if args.lite else '')))
    if os.path.isdir(out):
        shutil.rmtree(out)
    os.makedirs(out)

    shutil.copytree(os.path.join(ROOT, 'src'), os.path.join(out, 'src'))
    shutil.copytree(os.path.join(ROOT, 'resources'), os.path.join(out, 'resources'))
    for layer in read_list(os.path.join(vdir, 'layers.txt')) + [os.path.relpath(vdir, ROOT)]:
        if not os.path.isdir(os.path.join(ROOT, layer)):
            fail('versions/%s/layers.txt: no folder %s' % (args.version, layer))
        overlay(os.path.join(ROOT, layer, 'src'), os.path.join(out, 'src'))
        overlay(os.path.join(ROOT, layer, 'resources'), os.path.join(out, 'resources'))
    remove(out, read_list(os.path.join(vdir, 'remove.txt')))
    preprocess(args.version, os.path.join(out, 'src'))

    cfg_path = os.path.join(vdir, 'omnimcp.json')
    with open(cfg_path, encoding='utf-8') as fh:
        cfg = json.load(fh)

    if args.lite:
        edition = os.path.join(out, 'src', JAVA_DIR, 'KirEdition.java')
        with open(edition, encoding='utf-8') as fh:
            text = fh.read()
        lite = text.replace('public static final boolean LITE = false;', 'public static final boolean LITE = true;')
        if lite == text:
            fail('could not set KirEdition.LITE')
        with open(edition, 'w', encoding='utf-8') as fh:
            fh.write(lite)
        remove(out, [p for p in LITE_REMOVE if os.path.exists(os.path.join(out, p))])
        cfg['exclude'] = list(cfg.get('exclude') or []) + LITE_EXCLUDE
        cfg['filename'] = cfg.get('filename', '{name}-{version}.zip').replace('{name}', '{name}-Lite')

    rename_types(args.version, os.path.join(out, 'src'))
    fix_imports(args.version, os.path.join(out, 'src'))
    nf, nm = make_names(args.version, os.path.join(out, 'src'), args.lenient_names)
    ascii_sources(os.path.join(out, 'src'))
    if default_package(args.version, os.path.join(out, 'src')):
        cfg['exclude'] = [e[len('net/minecraft/src/'):] if e.startswith('net/minecraft/src/') else e
                          for e in cfg.get('exclude') or []]
    add_tree_items(args.version, out)
    export_textures(args.version, out)
    def rel(path):
        """A path of versions/<version>/omnimcp.json, relative to the build's config."""
        return os.path.relpath(os.path.join(vdir, path), out)

    for key in ('libraries', 'patches', 'names'):
        if key in cfg:
            cfg[key] = {side: [rel(p) for p in v] if isinstance(v, list) else rel(v) for side, v in cfg[key].items()}
    if 'jar_mods' in cfg:
        cfg['jar_mods'] = {side: [rel(i) if isinstance(i, str) else i for i in items]
                           for side, items in cfg['jar_mods'].items()}
    cfg['sources'] = {'client': 'src'}
    cfg['resources'] = {'client': 'resources'}
    with open(os.path.join(out, 'omnimcp.json'), 'w', encoding='utf-8') as fh:
        json.dump(cfg, fh, indent=2)
        fh.write('\n')
    print('Kirmod%s for %s laid out in %s (%d reflected fields, %d methods)'
          % (' Lite' if args.lite else '', args.version, os.path.relpath(out, ROOT), nf, nm))


if __name__ == '__main__':
    main()
