"""The OptiFine build that goes with each Minecraft version's Kirmod, from Korwith/OptiArchive.

    python3 ci/optifine.py --list             -> each version's pinned build
    python3 ci/optifine.py --check            -> also says where OptiArchive has a newer standard build
    python3 ci/optifine.py --update [VERSION] -> pins the newest standard build (all versions by default)
    python3 ci/optifine.py --fetch VERSION    -> downloads and checks it into build/cache/optifine/

versions/<minecraft>/optifine.json pins one build: the archive's file, the OptiArchive commit it is read from, and
its sha256, so the link always gives the same bytes. Kirmod's zip does NOT carry OptiFine (Modrinth rejects
mods that bundle it): OptiFine is an optional dependency the player installs, and ci/downloads.py links each
version's pinned build next to Kirmod's downloads in DOWNLOADS.md. Without it, Kirmod's OptiFine tab is grayed out.

The build picked is the newest *standard* one: OptiFine_<mc>_HD_<letter><number>. Ultra (HD_U) is left out
because its multi-core chunk loading fights Kirmod's Multi-Core Chunks, Light (L) because it lacks most of the
video settings. The multi-threaded (HD_MT), Smooth (HD_S) and anti-aliasing (HD_AA) builds of the
years before 1.3 are left out too. 1.4.7 takes 1.4.6's builds: Mojang kept 1.4.6's obfuscation in 1.4.7, so they are the same
classes (OptiArchive has no 1.4.7 folder).

1.8.8 and 1.8.9 are the exception (ULTRA_ONLY): OptiFine for them only came as Ultra, and Kirmod's Multi-Core Chunks
is unavailable there (1.8 builds chunks on worker threads itself), so Ultra's own multi-core chunk loading has nothing
of Kirmod's to fight. Their newest Ultra build is pinned; previews are never.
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

# Versions that only have Ultra builds (OptiFine_1.8.9_HD_U_M5.jar), where Kirmod has no Multi-Core Chunks to clash with.
ULTRA_ONLY = ('1.8.8', '1.8.9')
ULTRA = re.compile(r'^(?P<beta>)OptiFine_(?P<mc>[\d.]+)_HD_U_(?P<letter>[A-Z])(?P<num>\d*)\.(?:zip|jar)$')


def version_key(version):
    """Sorts Minecraft versions: alpha (a1.2.6) before beta (b1.7.3) before 1.0, then by number."""
    stage = {'a': 0, 'b': 1}.get(version[:1], 2)
    return (stage, [int(x) for x in re.findall(r'\d+', version)])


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
    """The newest standard HD build among OptiArchive file paths (Ultra for ULTRA_ONLY versions), or None."""
    want = ARCHIVE_FOLDER.get(version, version)
    pattern = ULTRA if version in ULTRA_ONLY else STANDARD
    best = None
    for path in files:
        m = pattern.match(os.path.basename(path))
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
        if commit and cfg:
            # A version with no pin has no OptiFine at all (Alpha: OptiFine starts with Beta 1.3).
            newest = newest_standard(archive_files(commit, version), version)
            if cfg and newest and newest != cfg['file']:
                line += '  -> newer in OptiArchive: %s (python3 ci/optifine.py --update %s)' % (newest, version)
                stale += 1
        print(line)
    if stale and os.environ.get('GITHUB_ACTIONS'):
        print('::warning::%d version(s) could bundle a newer OptiFine; see the step log' % stale)


if __name__ == '__main__':
    main()
