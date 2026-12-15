"""Writes a downloads page (README.md of the `downloads` branch): each version's newest main-branch artifact.

    python3 ci/downloads.py kirmod|extras [--repo OWNER/NAME] [--versions DIR] [--out FILE]
"""
import argparse
import datetime
import json
import os
import re
import sys
import urllib.parse
import urllib.request

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import optifine  # noqa: E402

ROOT = optifine.ROOT
KIRMOD_REPO = 'Korwith/Kirmod'
EXTRAS_REPO = 'Korwith/Kirmod-Extras'
BRANCH = 'main'
MAX_PAGES = 15

KIRMOD_NAME = re.compile(r'^mod_Kirmod(?P<lite>-Lite)?-(?P<ver>[^-]+)-mc(?P<mc>.+)\.zip$')
EXTRAS_NAME = re.compile(r'^mod_KirmodExtras-(?P<ver>[^-]+)-mc(?P<mc>.+)\.zip$')

GREEN, BLUE, PURPLE, ORANGE, GREY = '2ea44f', '1f6feb', '8250df', 'd9822b', '6e7781'


def api(url):
    with optifine._request(url) as r:
        return json.load(r)


def newest_artifacts(repo, pattern, wanted):
    """{key: artifact} for the newest unexpired artifact of main per key; key is pattern's (edition, mc)."""
    found = {}
    for page in range(1, MAX_PAGES + 1):
        data = api('https://api.github.com/repos/%s/actions/artifacts?per_page=100&page=%d' % (repo, page))
        arts = data.get('artifacts') or []
        for a in arts:
            m = pattern.match(a['name'])
            run = a.get('workflow_run') or {}
            if not m or a.get('expired') or run.get('head_branch') != BRANCH:
                continue
            key = ('lite' if m.groupdict().get('lite') else 'full', m.group('mc'))
            if key not in found or a['created_at'] > found[key]['created_at']:
                found[key] = dict(a, version=m.group('ver'))
        if len(arts) < 100 or wanted <= set(found):
            break
    return found


def link(repo, art):
    return 'https://github.com/%s/actions/runs/%d/artifacts/%d' % (repo, art['workflow_run']['id'], art['id'])


def size(n):
    return '%.1f MB' % (n / 1e6) if n >= 1e6 else '%d KB' % round(n / 1e3)


def badge(label, message, color, logo=None):
    esc = lambda s: urllib.parse.quote(s.replace('-', '--').replace('_', '__'))
    url = 'https://img.shields.io/badge/%s-%s-%s?style=for-the-badge' % (esc(label), esc(message), color)
    if logo:
        url += '&logo=' + logo + '&logoColor=white'
    return url


def button(repo, art, label, color):
    """A download badge for an artifact, or a grey one when there is none."""
    if not art:
        return '[![not built](%s)](https://github.com/%s/actions)' % (badge(label, 'not built', GREY), repo)
    return '[![%s %s](%s)](%s)' % (label, art['version'], badge(label, art['version'], color, 'github'),
                                   link(repo, art))


def details(repo, art):
    if not art:
        return '—'
    run = art['workflow_run']
    day = art['created_at'][:10]
    return '%s · %s · [`%s`](https://github.com/%s/commit/%s)' % (size(art['size_in_bytes']), day,
                                                              run['head_sha'][:7], repo, run['head_sha'])


def optifine_cell(versions_dir, mc):
    path = os.path.join(versions_dir, mc, 'optifine.json')
    if not os.path.isfile(path):
        path = optifine.config_path(mc)
    if not os.path.isfile(path):
        return '—'
    with open(path) as fh:
        cfg = json.load(fh)
    name = os.path.splitext(os.path.basename(cfg['file']))[0].replace('beta_', '').replace('OptiFine_', '')
    view = 'https://github.com/%s/blob/%s/%s' % (optifine.REPO, cfg['commit'], urllib.parse.quote(cfg['file']))
    return '[![OptiFine %s](%s)](%s) <sub>[view](%s)</sub>' % (
        name, badge('OptiFine', name.replace('_', ' '), ORANGE), optifine.url_of(cfg), view)


def mc_label(mc):
    return {'a': 'Alpha ', 'b': 'Beta '}.get(mc[:1], '') + (mc[1:] if mc[:1] in 'ab' else mc)


def latest(arts):
    return max((a['version'] for a in arts.values()), key=optifine.version_key, default='?')


KIRMOD_PAGE = 'https://github.com/%s/tree/downloads' % KIRMOD_REPO
EXTRAS_PAGE = 'https://github.com/%s/tree/downloads' % EXTRAS_REPO


def header(title, repo, badges, note):
    now = datetime.datetime.now(datetime.timezone.utc).strftime('%Y-%m-%d %H:%M UTC')
    return ['# ' + title, '', ' '.join(badges), '',
            note + ' Updated %s. Downloads need a GitHub sign-in; tagged versions are on '
            '[Releases](https://github.com/%s/releases).' % (now, repo), '']


def details_table(rows):
    out = ['## Build details', '', 'Size, build date and commit of each linked build.', '',
           '| Minecraft | ' + ' | '.join(n for n, _ in rows[0][1]) + ' |',
           '|:--|' + ':--|' * len(rows[0][1])]
    out += ['| %s | %s |' % (mc, ' | '.join(d for _, d in cells)) for mc, cells in rows]
    return out


def kirmod_page(versions, versions_dir):
    arts = newest_artifacts(KIRMOD_REPO, KIRMOD_NAME, {(e, v) for v in versions for e in ('full', 'lite')})
    out = header('Kirmod Downloads', KIRMOD_REPO, [
        '[![Kirmod](%s)](https://github.com/%s)' % (badge('Kirmod', latest(arts), GREEN), KIRMOD_REPO),
        '[![Kirmod Extras](%s)](%s)' % (badge('Kirmod Extras', 'downloads', PURPLE), EXTRAS_PAGE)],
        'The newest build of `main` for each Minecraft version.')
    out += ['| Minecraft | Kirmod | Kirmod Lite | OptiFine |', '|:--|:--|:--|:--|']
    for mc in versions:
        out.append('| **%s** | %s | %s | %s |' % (
            mc_label(mc), button(KIRMOD_REPO, arts.get(('full', mc)), 'Download', GREEN),
            button(KIRMOD_REPO, arts.get(('lite', mc)), 'Lite', BLUE), optifine_cell(versions_dir, mc)))
    out += ['', '- **Kirmod**: the full mod, with bundled texture packs, skin packs and capes.',
            '- **Kirmod Lite**: the same mod without them.',
            '- **OptiFine**: optional, and not inside Kirmod\'s zips. This is the build made for that version of '
            'Kirmod, from [OptiArchive](https://github.com/%s); install it into the game jar to turn on Kirmod\'s '
            'OptiFine tab (grayed out without it).' % optifine.REPO, '']
    out += details_table([(mc_label(mc), [('Kirmod', details(KIRMOD_REPO, arts.get(('full', mc)))),
                                          ('Kirmod Lite', details(KIRMOD_REPO, arts.get(('lite', mc))))])
                          for mc in versions])
    return '\n'.join(out) + '\n'


def extras_page(versions, versions_dir, repo):
    arts = newest_artifacts(repo, EXTRAS_NAME, {('full', v) for v in versions})
    kir = newest_artifacts(KIRMOD_REPO, KIRMOD_NAME, {(e, v) for v in versions for e in ('full', 'lite')})
    out = header('Kirmod Extras Downloads', repo, [
        '[![Kirmod Extras](%s)](https://github.com/%s)' % (badge('Kirmod Extras', latest(arts), PURPLE), repo),
        '[![Kirmod](%s)](%s)' % (badge('Requires', 'Kirmod', GREEN), KIRMOD_PAGE)],
        'The newest build of `main` for each Minecraft version.')
    out += ['| Minecraft | Kirmod Extras | Kirmod | Kirmod Lite | OptiFine |', '|:--|:--|:--|:--|:--|']
    for mc in versions:
        out.append('| **%s** | %s | %s | %s | %s |' % (
            mc_label(mc), button(repo, arts.get(('full', mc)), 'Download', PURPLE),
            button(KIRMOD_REPO, kir.get(('full', mc)), 'Kirmod', GREEN),
            button(KIRMOD_REPO, kir.get(('lite', mc)), 'Lite', BLUE), optifine_cell(versions_dir, mc)))
    out += ['', '- **Kirmod Extras**: the plugin; goes in `.minecraft/mods/`.',
            '- **Kirmod / Kirmod Lite**: Extras needs one of them, for the same Minecraft version.',
            '- **OptiFine**: optional, and not inside Kirmod\'s zips. This is the build made for that version of '
            'Kirmod, from [OptiArchive](https://github.com/%s); install it into the game jar to turn on Kirmod\'s '
            'OptiFine tab (grayed out without it).' % optifine.REPO, '']
    out += details_table([(mc_label(mc), [('Kirmod Extras', details(repo, arts.get(('full', mc))))])
                          for mc in versions])
    return '\n'.join(out) + '\n'


def main():
    ap = argparse.ArgumentParser(description=__doc__.split('\n')[0])
    ap.add_argument('product', choices=['kirmod', 'extras'])
    ap.add_argument('--repo', help='the repository whose artifacts are listed (default: the product\'s)')
    ap.add_argument('--versions', help='versions folder listing the Minecraft versions (default: Kirmod\'s)')
    ap.add_argument('--out', default='-', help='file to write (default: stdout)')
    args = ap.parse_args()

    vdir = os.path.abspath(args.versions or optifine.VERSIONS)
    versions = sorted((v for v in os.listdir(vdir) if os.path.isdir(os.path.join(vdir, v))), key=optifine.version_key)
    if args.product == 'kirmod':
        page = kirmod_page(versions, optifine.VERSIONS)
    else:
        page = extras_page(versions, optifine.VERSIONS, args.repo or EXTRAS_REPO)
    if args.out == '-':
        sys.stdout.write(page)
    else:
        with open(args.out, 'w', encoding='utf-8') as fh:
            fh.write(page)


if __name__ == '__main__':
    main()
