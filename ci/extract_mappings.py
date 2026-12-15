"""Extracts the client names table that ci/layout.py uses to generate KirNames for one Minecraft version.

    python3 ci/extract_mappings.py <MCP pack zip> versions/<version>/mappings.tsv.gz
    python3 ci/extract_mappings.py <workspace>/conf/minecraft_rev.saffx versions/<version>/mappings.tsv.gz
    python3 ci/extract_mappings.py <workspace>/conf/minecraft.rgs versions/<version>/mappings.tsv.gz [<reference>/conf/minecraft.rgs versions/<version>/names.txt]

Reads conf/client.srg (conf/joined.srg from MCP 9), conf/fields.csv and conf/methods.csv from the pack and writes
one line per member of every net.minecraft class, tab separated. MCP 4.x and 5.x packs (b1.7.3 to 1.1) have no
.srg: their classes.csv, fields.csv and methods.csv carry the obfuscated names themselves, and are read instead.
MCP 2.x packs (a1.2.6) have neither: their names come from RetroGuard scripts and spreadsheet CSVs that the renamer
merges while decompiling, into conf/minecraft_rev.saffx (final name -> obfuscated name, the reobfuscation table).
Give that file of a decompiled workspace instead of the pack; the searge names (for the second lines below) are read from
conf/minecraft.rgs beside it. RevEng packs (Alpha 1.1.2) have only conf/minecraft.rgs, which lists many fields under
two names: the names the decompile used come from pairing the original jar with RetroGuard's renamed copy of it
(jars/bin/minecraft.jar and temp/minecraft_rg.jar of the decompiled workspace, same member order), and the rgs gives
the searge names. Their classes are all in the default package (C lines have no full name).

MCP renumbered some classes' searge names after Alpha 1.1.2 (Minecraft's fields), so they can't be matched to later
versions by number. Given a reference RevEng or MCP 2.x workspace (Alpha 1.2.6's), each member is matched to the
reference's member of the same class with the same obfuscated name and type, or else the only one of its type on
both sides, and the reference's searge name is added as an alias:

    A  <class>  <alias>  F or <descriptor>  <obfuscated name>

(ci/layout.py's member renames use aliases; nothing else reads them.)

    F  <class>  <name>  -             <obfuscated name>
    M  <class>  <name>  <descriptor>  <obfuscated name>
    C  <class>  -       <full name>   <obfuscated class>

<class> is the MCP class name without its package (RenderGlobal), <full name> the class with its package
(net/minecraft/client/renderer/RenderGlobal), <name> the MCP name of the member. A member
whose MCP name differs from its searge name (field_72755_R) gets a second line under the searge name, so
either can be used in Kirmod's sources. <descriptor> uses MCP class names. Only needed again when a version's
MCP pack changes.
"""
import csv
import gzip
import io
import os
import re
import sys
import zipfile


def read_conf(zf, *names):
    """The first of the conf files names the pack has."""
    for name in names:
        for entry in zf.namelist():
            if entry.replace('\\', '/').endswith('conf/' + name):
                return zf.read(entry).decode('utf-8', 'replace')
    sys.exit('%s has no conf/%s' % (zf.filename, ' or conf/'.join(names)))


def csv_names(text):
    """searge -> MCP name, from fields.csv or methods.csv (side 0 is the client)."""
    out = {}
    for row in csv.DictReader(io.StringIO(text)):
        if row.get('side', '0') in ('0', '2'):
            out[row['searge']] = row['name']
    return out


def has_conf(zf, name):
    return any(e.replace('\\', '/').endswith('conf/' + name) for e in zf.namelist())


def csv_only_rows(zf):
    """
    The rows from an MCP 4.x/5.x pack, whose CSVs name the obfuscated class and member on each row:
    classes.csv (name, notch, package, side), fields.csv and methods.csv (searge, name, notch, sig, classname,
    package, side). Side 0 is the client.
    """
    packages = {}
    rows = []
    for row in csv.DictReader(io.StringIO(read_conf(zf, 'classes.csv'))):
        if row['side'] != '0':
            continue
        full = '%s/%s' % (row['package'], row['name'])
        packages[row['name']] = full
        rows.append(('C', row['name'], '-', '-', row['notch'] if row['package'] == 'net/minecraft/src'
                     else full))

    def full_desc(desc):
        return re.sub(r'L([^;/]+);', lambda m: 'L%s;' % packages.get(m.group(1), m.group(1)), desc)

    for kind, conf in (('F', 'fields.csv'), ('M', 'methods.csv')):
        for row in csv.DictReader(io.StringIO(read_conf(zf, conf))):
            if row['side'] != '0' or not row['package'].startswith('net/minecraft/'):
                continue
            desc = full_desc(row['sig']) if kind == 'M' else '-'
            for name in sorted({row['searge'], row['name']}):
                rows.append((kind, row['classname'], name, desc, row['notch']))
    return rows


def saffx_rows(path):
    """
    The rows of an MCP 2.x workspace. conf/minecraft.rgs maps every obfuscated class member to its searge name
    (".field_map <obf class>/<obf name> <searge>", ".method_map <obf class>/<obf name> <obf desc> <searge>"); the
    reobfuscation table conf/minecraft_rev.saffx gives the classes' names ([CLASSES] "<package>/<name> <obf>") and the
    name each searge member got ([FIELDS] "<package>/<class>/<name> <obf>", [METHODS] "... <obf desc> <obf>"), listing
    a method once for its whole hierarchy: so a member's name is looked up by its searge name. Unnamed members keep
    their searge name.
    """
    with open(path, encoding='utf-8', errors='replace') as fh:
        lines = [l.split() for l in fh]
    with open(os.path.join(os.path.dirname(path), 'minecraft.rgs'), encoding='utf-8', errors='replace') as fh:
        rgs = [l.split() for l in fh]
    section, classes, saffx = None, {}, []
    for parts in lines:
        if len(parts) == 1 and parts[0].startswith('['):
            section = parts[0]
        elif section == '[CLASSES]' and len(parts) == 2 and parts[0].startswith('net/minecraft/'):
            classes[parts[1]] = parts[0]
        elif section in ('[FIELDS]', '[METHODS]') and parts and parts[0].startswith('net/minecraft/'):
            saffx.append(parts)
    obf_class = {deobf: obf for obf, deobf in classes.items()}
    # Minecraft and MinecraftApplet keep their names (net/minecraft/client), so they are not in [CLASSES]
    for parts in saffx:
        owner = parts[0].rsplit('/', 1)[0]
        if owner not in obf_class:
            classes[owner] = owner
            obf_class[owner] = owner

    searge = {}
    for p in rgs:
        if len(p) == 3 and p[0] == '.field_map':
            searge[('F',) + tuple(p[1].rsplit('/', 1)) + ('-',)] = p[2]
        elif len(p) == 4 and p[0] == '.method_map':
            searge[('M',) + tuple(p[1].rsplit('/', 1)) + (p[2],)] = p[3]
    named = {}
    for parts in saffx:
        owner, name = parts[0].rsplit('/', 1)
        if len(parts) == 2:
            key = ('F', obf_class[owner], parts[1], '-')
        else:
            key = ('M', obf_class[owner], parts[2], parts[1])
        if key in searge:
            named[searge[key]] = name

    def deobf_desc(desc):
        return re.sub(r'L([^;]+);', lambda m: 'L%s;' % classes.get(m.group(1), m.group(1)), desc)

    rows = []
    for obf, deobf in sorted(classes.items()):
        rows.append(('C', deobf.rsplit('/', 1)[-1], '-', '-', obf if deobf.startswith('net/minecraft/src/') else deobf))
    for (kind, owner, obf, obf_desc), srg in searge.items():
        if owner not in classes:
            continue
        cls = classes[owner].rsplit('/', 1)[-1]
        desc = '-' if kind == 'F' else deobf_desc(obf_desc)
        for name in sorted({srg, named.get(srg, srg)}):
            rows.append((kind, cls, name, desc, obf))
    return rows


def class_members(data):
    """([(name, desc)] fields, [(name, desc)] methods) of a class file, in order."""
    import struct
    count = struct.unpack('>H', data[8:10])[0]
    cp, pos, i = [None] * count, 10, 1
    while i < count:
        tag = data[pos]
        if tag == 1:
            n = struct.unpack('>H', data[pos + 1:pos + 3])[0]
            cp[i] = data[pos + 3:pos + 3 + n].decode('utf-8', 'replace')
            pos += 3 + n
        else:
            pos += 1 + {3: 4, 4: 4, 5: 8, 6: 8, 7: 2, 8: 2, 9: 4, 10: 4, 11: 4, 12: 4, 15: 3, 16: 2, 18: 4}[tag]
            i += 1 if tag in (5, 6) else 0
        i += 1
    pos += 6
    pos += 2 + 2 * struct.unpack('>H', data[pos:pos + 2])[0]
    out = []
    for _ in range(2):
        n = struct.unpack('>H', data[pos:pos + 2])[0]
        pos += 2
        lst = []
        for _ in range(n):
            ni, di, na = struct.unpack('>HHH', data[pos + 2:pos + 8])
            pos += 8
            for _ in range(na):
                pos += 6 + struct.unpack('>I', data[pos + 2:pos + 6])[0]
            lst.append((cp[ni], cp[di]))
        out.append(lst)
    return out


def workspace_members(rgs_path):
    """
    {class: ([(obf, name, desc)] fields, [(obf, name, desc)] methods), ...} of a RevEng or MCP 2.x workspace, with
    descriptors in its class names, and {(kind, obf class/obf member[, obf desc]): searge} from its rgs.
    """
    ws = os.path.dirname(os.path.dirname(os.path.abspath(rgs_path)))
    searge = {}
    with open(rgs_path, encoding='utf-8', errors='replace') as fh:
        for line in fh:
            p = line.split()
            if len(p) >= 3 and p[0] in ('.field_map', '.method_map') and re.match(r'^(field|func)_\d+_', p[-1]):
                searge.setdefault((p[0][1], p[1]) + ((p[2],) if p[0] == '.method_map' else ()), p[-1])
    obf = zipfile.ZipFile(os.path.join(ws, 'jars', 'bin', 'minecraft.jar'))
    rg = zipfile.ZipFile(os.path.join(ws, 'temp', 'minecraft_rg.jar'))
    obf_order = [n[:-6] for n in obf.namelist() if n.endswith('.class')]
    rg_order = [n[:-6] for n in rg.namelist() if n.endswith('.class')]
    if len(obf_order) != len(rg_order):
        sys.exit('%s: the jars of the decompile hold different classes' % ws)
    pairs = [(o, d) for o, d in zip(obf_order, rg_order) if not o.startswith(('paulscode/', 'com/jcraft/'))]
    classes = {o: d.rsplit('/', 1)[-1] for o, d in pairs}

    def deobf_desc(desc):
        return re.sub(r'L([^;]+);', lambda m: 'L%s;' % classes.get(m.group(1), m.group(1)), desc)
    # MCP 2.x: RetroGuard gives searge names, and the renamer names the sources after (its reobfuscation table says how)
    final = {}
    saffx = os.path.join(ws, 'conf', 'minecraft_rev.saffx')
    if os.path.isfile(saffx):
        for kind, cls_name, name, desc, member in saffx_rows(saffx):
            if kind in ('F', 'M') and not re.match(r'^(field|func)_\d+_', name):
                final[(kind, cls_name, member, re.sub(r'Lnet/minecraft/(?:[\w$]+/)*([\w$]+);', r'L\1;', desc))] = name
    out = {}
    for o, d in pairs:
        of, om = class_members(obf.read(o + '.class'))
        df, dm = class_members(rg.read(d + '.class'))
        c = classes[o]
        out[c] = (o, [(on, final.get(('F', c, on, '-'), dn), deobf_desc(od)) for (on, od), (dn, _) in zip(of, df)],
                  [(on, final.get(('M', c, on, deobf_desc(od)), dn), deobf_desc(od), od)
                   for (on, od), (dn, _) in zip(om, dm) if not on.startswith('<')])
    return out, searge


def match_members(ours, theirs, their_searge=lambda m: None):
    """
    Pairs (our member, their member) of one class, (obfuscated name, name, descriptor, ...) each: the same name and
    type (a name both give it, or our searge name being theirs), else the same obfuscated name and type, else the only
    one of a type on both sides.
    """
    pairs, left_ours, left_theirs = [], list(ours), list(theirs)

    def take(rule):
        for m in list(left_ours):
            same = [x for x in left_theirs if x[2] == m[2] and rule(m, x)]
            if len(same) == 1 and m in left_ours:
                pairs.append((m, same[0]))
                left_ours.remove(m)
                left_theirs.remove(same[0])
    take(lambda m, x: m[1] == x[1])
    take(lambda m, x: m[1] == their_searge(x))
    take(lambda m, x: m[0] == x[0])
    for m in list(left_ours):
        mine = [x for x in left_ours if x[2] == m[2]]
        same = [x for x in left_theirs if x[2] == m[2]]
        if len(mine) == 1 and len(same) == 1:
            pairs.append((m, same[0]))
            left_ours.remove(m)
            left_theirs.remove(same[0])
    return pairs


def rgs_rows(path, reference=None, names_out=None):
    """
    The rows of a RevEng workspace (see the module doc). With a reference workspace, also writes names_out: the
    "names" file of omnimcp.json (MCPCommit renames the decompiled members with it), giving each unnamed member the
    name the reference's sources use for the member it matches, so the game decompiles under the reference's names.
    The rows then carry those names, with the pack's own searge names and the reference's as aliases.
    """
    rows = rgs_member_rows(path)
    if not reference:
        return rows
    ours, _ = workspace_members(path)
    theirs, their_searge = workspace_members(reference)
    targets, aliases = {}, []
    for cls, (o, fields, methods) in ours.items():
        if cls not in theirs:
            continue
        to = theirs[cls][0]
        for kind, mine_list, their_list in (('F', fields, theirs[cls][1]), ('M', methods, theirs[cls][2])):
            def key(x):
                return ('f', to + '/' + x[0]) if kind == 'F' else ('m', to + '/' + x[0], x[3])
            # a name this class already gives a member (with that type, for methods) can't be given to another
            taken = {(m[1], '' if kind == 'F' else m[2]) for m in mine_list}
            for mine, other in match_members(mine_list, their_list, lambda x: their_searge.get(key(x))):
                alias = their_searge.get(key(other))
                if alias:
                    aliases.append(('A', cls, alias, 'F' if kind == 'F' else mine[2], mine[0]))
                if re.match(r'^(field|func)_\d+_', mine[1]) and other[1] != mine[1]:
                    if (other[1], '' if kind == 'F' else mine[2]) in taken:
                        targets.setdefault(mine[1], set()).add(None)
                    else:
                        targets.setdefault(mine[1], set()).add(other[1])
    # Searge names are unique: one the reference has too (in a class matched or not, renamed or not) is that member
    their_final = {}
    for cls, (to, fields, methods) in theirs.items():
        for m in fields:
            s = their_searge.get(('f', to + '/' + m[0]))
            if s:
                their_final.setdefault(s, set()).add(m[1])
        for m in methods:
            s = their_searge.get(('m', to + '/' + m[0], m[3]))
            if s:
                their_final.setdefault(s, set()).add(m[1])
    for cls, (o, fields, methods) in ours.items():
        for kind, mine_list in (('F', fields), ('M', methods)):
            taken = {(m[1], '' if kind == 'F' else m[2]) for m in mine_list}
            for m in mine_list:
                final = their_final.get(m[1])
                if m[1] in targets or not final or len(final) != 1 or final == {m[1]}:
                    continue
                name = next(iter(final))
                targets.setdefault(m[1], set()).add(None if (name, '' if kind == 'F' else m[2]) in taken else name)
    names = {k: v.pop() for k, v in targets.items() if len(v) == 1 and None not in v}
    out = []
    for kind, cls, name, desc, obf in rows:
        if kind in ('F', 'M') and re.match(r'^(field|func)_\d+_', name):
            # the pack's searge name: an alias now, its member is named in the sources
            final = names.get(name, name)
            out.append((kind, cls, final, desc, obf))
            if final != name:
                out.append(('A', cls, name, 'F' if kind == 'F' else desc, obf))
        else:
            out.append((kind, cls, name, desc, obf))
    out += aliases
    if names_out:
        with open(names_out, 'w', encoding='utf-8', newline='\n') as fh:
            fh.write('# Generated by ci/extract_mappings.py: %s searge name -> the name %s uses for its match. Do not edit.\n'
                     % (os.path.basename(os.path.dirname(os.path.dirname(os.path.abspath(path)))) or 'this version',
                        'the reference version'))
            for k in sorted(names):
                fh.write('%s %s\n' % (k, names[k]))
    print('%d members matched to %s, %d named' % (len(aliases), reference, len(names)))
    return out


def rgs_member_rows(path):
    ws = os.path.dirname(os.path.dirname(os.path.abspath(path)))
    searge = {}
    with open(path, encoding='utf-8', errors='replace') as fh:
        for line in fh:
            p = line.split()
            if len(p) >= 3 and p[0] in ('.field_map', '.method_map') and re.match(r'^(field|func)_\d+_', p[-1]):
                searge[(p[0][1], p[1]) + ((p[2],) if p[0] == '.method_map' else ())] = p[-1]
    obf = zipfile.ZipFile(os.path.join(ws, 'jars', 'bin', 'minecraft.jar'))
    rg = zipfile.ZipFile(os.path.join(ws, 'temp', 'minecraft_rg.jar'))
    obf_order = [n[:-6] for n in obf.namelist() if n.endswith('.class')]
    rg_order = [n[:-6] for n in rg.namelist() if n.endswith('.class')]
    if len(obf_order) != len(rg_order):
        sys.exit('%s: the jars of the decompile hold different classes' % ws)
    pairs = [(o, d) for o, d in zip(obf_order, rg_order) if not o.startswith(('paulscode/', 'com/jcraft/'))]
    classes = {o: d.rsplit('/', 1)[-1] for o, d in pairs}

    def deobf_desc(desc):
        return re.sub(r'L([^;]+);', lambda m: 'L%s;' % classes.get(m.group(1), m.group(1)), desc)
    rows = []
    for o, d in pairs:
        cls = classes[o]
        rows.append(('C', cls, '-', '-', o))
        of, om = class_members(obf.read(o + '.class'))
        df, dm = class_members(rg.read(d + '.class'))
        for (on, _), (dn, _) in zip(of, df):
            for name in {dn, searge.get(('f', o + '/' + on), dn)}:
                rows.append(('F', cls, name, '-', on))
        for (on, odesc), (dn, _) in zip(om, dm):
            if on.startswith('<'):
                continue
            for name in {dn, searge.get(('m', o + '/' + on, odesc), dn)}:
                rows.append(('M', cls, name, deobf_desc(odesc), on))
    return rows


def main(pack, dest, reference=None, names_out=None):
    if pack.endswith('.rgs'):
        write(rgs_rows(pack, reference, names_out), dest)
        return
    if pack.endswith('.saffx'):
        write(saffx_rows(pack), dest)
        return
    with zipfile.ZipFile(pack) as zf:
        if not has_conf(zf, 'client.srg') and not has_conf(zf, 'joined.srg'):
            rows = csv_only_rows(zf)
            write(rows, dest)
            return
        # MCP 6's files have CRLF line endings
        srg = read_conf(zf, 'client.srg', 'joined.srg').replace('\r', '')
        fields = csv_names(read_conf(zf, 'fields.csv'))
        methods = csv_names(read_conf(zf, 'methods.csv'))

    classes = {}  # obf -> deobf (with package)
    rows = []
    lines = srg.splitlines()
    for line in lines:
        parts = line.split()
        if parts and parts[0] == 'CL:':
            classes[parts[1]] = parts[2]

    def simple(cls):
        return cls.rsplit('/', 1)[-1]

    def deobf_desc(desc):
        return re.sub(r'L([^;]+);', lambda m: 'L%s;' % classes.get(m.group(1), m.group(1)), desc)

    for obf, deobf in sorted(classes.items()):
        if deobf.startswith('net/minecraft/'):
            rows.append(('C', simple(deobf), '-', deobf, obf))

    for line in lines:
        parts = line.split()
        if not parts:
            continue
        if parts[0] == 'FD:':
            obf_owner, obf_name = parts[1].rsplit('/', 1)
            owner, searge = parts[2].rsplit('/', 1)
            names, desc = [searge, fields.get(searge, searge)], '-'
        elif parts[0] == 'MD:':
            obf_owner, obf_name = parts[1].rsplit('/', 1)
            owner, searge = parts[3].rsplit('/', 1)
            names, desc = [searge, methods.get(searge, searge)], parts[4]
        else:
            continue
        if not owner.startswith('net/minecraft/'):
            continue
        for name in sorted(set(names)):
            rows.append((parts[0][0], simple(owner), name, desc, obf_name))

    write(rows, dest)


def write(rows, dest):
    with gzip.GzipFile(dest, 'wb', mtime=0) as raw, io.TextIOWrapper(raw, encoding='utf-8', newline='\n') as out:
        for row in sorted(set(rows)):
            out.write('\t'.join(row) + '\n')
    print('%s: %d names' % (dest, len(rows)))


if __name__ == '__main__':
    if len(sys.argv) not in (3, 4, 5):
        sys.exit(__doc__)
    main(*sys.argv[1:])
