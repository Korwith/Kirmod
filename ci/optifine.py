"""The OptiFine build bundled in each Minecraft version's Kirmod zip, from Korwith/OptiArchive.

    python3 ci/optifine.py --list             -> each version's pinned build
    python3 ci/optifine.py --check            -> also says where OptiArchive has a newer standard build
    python3 ci/optifine.py --update [VERSION] -> pins the newest standard build (all versions by default)
    python3 ci/optifine.py --fetch VERSION    -> downloads and checks it into build/cache/optifine/

versions/<minecraft>/optifine.json pins one build: the archive's file, the OptiArchive commit it is read from, and
its sha256, so every build of a commit bundles the same bytes. ci/layout.py fetches it (cached in build/cache/)
and unpacks it into the build's resources, which MCPCommit puts into the zip after Kirmod's own classes: every
build, on every push, carries the version's OptiFine.

The build picked is the newest *standard* one: OptiFine_<mc>_HD_<letter><number>. Ultra (HD_U) is left out
because its multi-core chunk loading fights Kirmod's Multi-Core Chunks, Light (L) because it lacks most of the
video settings. The multi-threaded (HD_MT), Smooth (HD_S) and anti-aliasing (HD_AA) builds of the
years before 1.3 are left out too. 1.4.7 takes 1.4.6's builds: Mojang kept 1.4.6's obfuscation in 1.4.7, so they are the same
classes (OptiArchive has no 1.4.7 folder).
"""
import argparse
import hashlib
import json
import os
import re
import sys
import time
import urllib.parse
import urllib.request
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
VERSIONS = os.path.join(ROOT, 'versions')
CACHE = os.path.join(ROOT, 'build', 'cache', 'optifine')
REPO = 'Korwith/OptiArchive'

# Minecraft versions whose OptiFine is filed under another version in OptiArchive.
ARCHIVE_FOLDER = {'1.4.7': '1.4.6', '1.0': '1.0.0'}

# A standard HD build: no _U_ (Ultra), _L (Light), _MT_ (the multi-threaded builds before 1.3, which clash with
# Multi-Core Chunks as Ultra does), _S_ (Smooth) or _AA_ (anti-aliasing). Beta builds are named
# beta_OptiFine_1.7.3_HD_G.zip (Minecraft b1.7.3), and older builds may have a letter without a number (HD_G).
STANDARD = re.compile(r'^(?P<beta>beta_)?OptiFine_(?P<mc>[\d.]+)_HD_(?P<letter>[A-Z])(?P<num>\d*)\.(?:zip|jar)$')


def version_key(version):
    """Sorts Minecraft versions: b1.7.3 before 1.0, then releases by number."""
    beta = version.startswith('b')
    return (0 if beta else 1, [int(x) for x in re.findall(r'\d+', version)])

# Entries of the OptiFine archive that never go into Kirmod's zip: the jar's manifest, and (1.6 on) its
# installer and launchwrapper tweaker, which only matter to a standalone OptiFine jar.
SKIP = ('META-INF/', 'optifine/')


def fail(msg):
    sys.exit('optifine: ' + msg)


def config_path(version):
    return os.path.join(VERSIONS, version, 'optifine.json')


def load(version):
    """versions/<version>/optifine.json, or None if the version bundles no OptiFine."""
    path = config_path(version)
    if not os.path.isfile(path):
        return None
    with open(path, encoding='utf-8') as fh:
        cfg = json.load(fh)
    for key in ('file', 'commit', 'sha256'):
        if not cfg.get(key):
            fail('%s: no "%s"' % (os.path.relpath(path, ROOT), key))
    return cfg


def url_of(cfg):
    return 'https://raw.githubusercontent.com/%s/%s/%s' % (REPO, cfg['commit'], urllib.parse.quote(cfg['file']))


def sha256_file(path):
    h = hashlib.sha256()
    with open(path, 'rb') as fh:
        for block in iter(lambda: fh.read(1 << 16), b''):
            h.update(block)
    return h.hexdigest()


def _request(url):
    headers = {'User-Agent': 'kirmod-ci', 'Accept': 'application/vnd.github+json'}
    token = os.environ.get('GITHUB_TOKEN') or os.environ.get('GH_TOKEN')
    if token and url.startswith('https://api.github.com/'):
        headers['Authorization'] = 'Bearer ' + token
    return urllib.request.urlopen(urllib.request.Request(url, headers=headers), timeout=60)


def download(url, dest, tries=4):
    """Downloads url to dest (through dest.part), retrying a dropped connection."""
    os.makedirs(os.path.dirname(dest), exist_ok=True)
    for attempt in range(1, tries + 1):
        try:
            with _request(url) as r, open(dest + '.part', 'wb') as out:
                while True:
                    block = r.read(1 << 16)
                    if not block:
                        break
                    out.write(block)
            os.replace(dest + '.part', dest)
            return
        except Exception as e:
            if attempt == tries:
                fail('could not download %s: %s' % (url, e))
            time.sleep(2 * attempt)


def fetch(version):
    """The version's pinned OptiFine archive, downloaded into build/cache/optifine/ and checked; None if none."""
    cfg = load(version)
    if cfg is None:
        return None, None
    dest = os.path.join(CACHE, cfg['sha256'][:16], os.path.basename(cfg['file']))
    if os.path.isfile(dest) and sha256_file(dest) == cfg['sha256']:
        return cfg, dest
    url = url_of(cfg)
    download(url, dest)
    got = sha256_file(dest)
    if got != cfg['sha256']:
        os.remove(dest)
        fail('%s has sha256 %s, expected %s (versions/%s/optifine.json)' % (url, got, cfg['sha256'], version))
    return cfg, dest


def entries(archive):
    """The names in an OptiFine archive that go into Kirmod's zip: its classes and resources."""
    with zipfile.ZipFile(archive) as zf:
        return [i.filename for i in zf.infolist()
                if not i.filename.endswith('/') and not i.filename.upper().startswith(SKIP[0])
                and not i.filename.startswith(SKIP[1])]


def unpack(version, out_dir, own_classes):
    """
    Unpacks the version's OptiFine into out_dir (the build's resources). own_classes are the simple names of
    Kirmod's classes: OptiFine must not have one (MCPCommit would silently keep Kirmod's), nor any file already
    in out_dir. Returns (config, number of files), or (None, 0) for a version without OptiFine.
    """
    cfg, archive = fetch(version)
    if cfg is None:
        return None, 0
    names = entries(archive)
    clash = sorted(n for n in names if n.endswith('.class') and os.path.splitext(os.path.basename(n))[0] in own_classes)
    if clash:
        fail('%s has classes of the same name as Kirmod\'s: %s' % (cfg['file'], ', '.join(clash)))
    with zipfile.ZipFile(archive) as zf:
        for name in names:
            parts = name.split('/')
            if any(p in ('', '.', '..') for p in parts) or name.startswith('/'):
                fail('%s: unsafe path %r' % (cfg['file'], name))
            dest = os.path.join(out_dir, *parts)
            if os.path.exists(dest):
                fail('%s: %s is already in the build\'s resources' % (cfg['file'], name))
            os.makedirs(os.path.dirname(dest), exist_ok=True)
            with open(dest, 'wb') as fh:
                fh.write(zf.read(name))
    return cfg, len(names)


# ---------------------------------------------------------------------------------------------- the archive


def archive_head():
    with _request('https://api.github.com/repos/%s/commits/HEAD' % REPO) as r:
        return json.load(r)['sha']


def archive_files(commit, version):
    """The file names in OptiArchive's folder for a Minecraft version at a commit."""
    folder = ARCHIVE_FOLDER.get(version, version)
    with _request('https://api.github.com/repos/%s/contents/%s?ref=%s' % (REPO, urllib.parse.quote(folder), commit)) as r:
        return [folder + '/' + e['name'] for e in json.load(r) if e.get('type') == 'file']


def newest_standard(files, version):
    """The newest standard HD build among OptiArchive file paths, or None."""
    want = ARCHIVE_FOLDER.get(version, version)
    best = None
    for path in files:
        m = STANDARD.match(os.path.basename(path))
        if m and ('b' if m.group('beta') else '') + m.group('mc') == want:
            # D < D2 < D3: a letter alone is the first build of that letter
            key = (m.group('letter'), int(m.group('num') or 1))
            if best is None or key > best[0]:
                best = (key, path)
    return best and best[1]


def versions():
    return sorted((v for v in os.listdir(VERSIONS) if os.path.isfile(os.path.join(VERSIONS, v, 'omnimcp.json'))),
                  key=version_key)


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument('--list', action='store_true')
    ap.add_argument('--check', action='store_true', help='say where OptiArchive has a newer standard build')
    ap.add_argument('--update', nargs='*', metavar='VERSION', help='pin the newest standard builds')
    ap.add_argument('--fetch', metavar='VERSION')
    args = ap.parse_args()

    if args.fetch:
        cfg, path = fetch(args.fetch)
        print(path if cfg else 'no OptiFine for %s' % args.fetch)
        return

    if args.update is not None:
        commit = archive_head()
        for version in args.update or versions():
            path = newest_standard(archive_files(commit, version), version)
            if not path:
                fail('OptiArchive has no standard HD build for %s' % version)
            cfg = {'file': path, 'commit': commit, 'sha256': None}
            tmp = os.path.join(CACHE, 'update', os.path.basename(path))
            download(url_of(cfg), tmp)
            cfg['sha256'] = sha256_file(tmp)
            with zipfile.ZipFile(tmp) as zf:
                if zf.testzip() is not None:
                    fail('%s is a broken archive' % path)
            with open(config_path(version), 'w', encoding='utf-8') as fh:
                json.dump(cfg, fh, indent=2)
                fh.write('\n')
            print('%s: %s' % (version, path))
        return

    commit = archive_head() if args.check else None
    stale = 0
    for version in versions():
        cfg = load(version)
        line = '%-7s %s' % (version, cfg['file'] if cfg else '(none)')
        if commit:
            newest = newest_standard(archive_files(commit, version), version)
            if cfg and newest and newest != cfg['file']:
                line += '  -> newer in OptiArchive: %s (python3 ci/optifine.py --update %s)' % (newest, version)
                stale += 1
        print(line)
    if stale and os.environ.get('GITHUB_ACTIONS'):
        print('::warning::%d version(s) could bundle a newer OptiFine; see the step log' % stale)


if __name__ == '__main__':
    main()
