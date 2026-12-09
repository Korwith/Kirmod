"""Extracts the client names table that ci/layout.py uses to generate KirNames for one Minecraft version.

    python3 ci/extract_mappings.py <MCP pack zip> versions/<version>/mappings.tsv.gz

Reads conf/client.srg (conf/joined.srg from MCP 9), conf/fields.csv and conf/methods.csv from the pack and writes
one line per member of every net.minecraft class, tab separated:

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


def main(pack, dest):
    with zipfile.ZipFile(pack) as zf:
        srg = read_conf(zf, 'client.srg', 'joined.srg')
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

    with gzip.GzipFile(dest, 'wb', mtime=0) as raw, io.TextIOWrapper(raw, encoding='utf-8', newline='\n') as out:
        for row in sorted(set(rows)):
            out.write('\t'.join(row) + '\n')
    print('%s: %d names' % (dest, len(rows)))


if __name__ == '__main__':
    if len(sys.argv) != 3:
        sys.exit(__doc__)
    main(sys.argv[1], sys.argv[2])
