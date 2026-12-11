"""Writes the downloads page: for every Minecraft version, the newest GitHub Actions artifact of each zip.

    python3 ci/downloads.py kirmod --out DOWNLOADS.md
    python3 ci/downloads.py extras --repo Korwith/Kirmod-Extras --versions ../Kirmod-Extras/versions --out DOWNLOADS.md

Artifacts are looked up per version, not per run: a run in which one version failed still leaves the others' newest
zips, and the failed version keeps pointing at the last run that built it (until GitHub expires that artifact).
Only builds of the main branch count. CI runs this after every build of main and pushes the page to the
`downloads` branch (see .github/workflows/deploy.yml); set GITHUB_TOKEN to lift the API's rate limit locally.

Artifact links open the run's artifact on github.com, which asks the visitor to sign in to GitHub. The OptiFine
column links straight to the file in Korwith/OptiArchive that the version's zip already carries
(versions/<minecraft>/optifine.json): a standalone copy, for anyone who wants OptiFine without Kirmod's zip.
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
        return '![not built](%s)' % badge(label, 'not built', GREY)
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
    return 'Beta ' + mc[1:] if mc.startswith('b') else mc


def latest(arts):
    return max((a['version'] for a in arts.values()), key=optifine.version_key, default='?')


HEADER = '''<div align="center">

# %(title)s

%(blurb)s

%(badges)s

<sub>Generated %(now)s from the newest GitHub Actions build of `main` for each version.
Artifact downloads need a GitHub sign-in. Tagged versions are on the [Releases](https://github.com/%(repo)s/releases) page.</sub>

</div>

---
'''


def kirmod_page(versions, versions_dir):
    want = {(e, v) for v in versions for e in ('full', 'lite')}
    arts = newest_artifacts(KIRMOD_REPO, KIRMOD_NAME, want)
    out = [HEADER % dict(
        title='⛏️ Kirmod Downloads',
        blurb='Performance enhancement and improvement mod for Minecraft Beta 1.7.3 to 1.7.10.',
        badges=' '.join([
            '![Kirmod](%s)' % badge('Kirmod', latest(arts), GREEN),
            '![Versions](%s)' % badge('Minecraft', '%s – %s' % (mc_label(versions[0]), versions[-1]), BLUE),
            '[![Extras](%s)](https://github.com/%s/blob/downloads/DOWNLOADS.md)' % (badge('Kirmod Extras', 'downloads', PURPLE), EXTRAS_REPO),
        ]),
        now=datetime.datetime.now(datetime.timezone.utc).strftime('%Y-%m-%d %H:%M UTC'), repo=KIRMOD_REPO)]
    out.append('''
## 📦 Pick your version

| Minecraft | Kirmod | Kirmod Lite | OptiFine (standalone) |
|:--|:--|:--|:--|''')
    for mc in versions:
        out.append('| **%s** | %s | %s | %s |' % (
            mc_label(mc), button(KIRMOD_REPO, arts.get(('full', mc)), 'Download', GREEN),
            button(KIRMOD_REPO, arts.get(('lite', mc)), 'Lite', BLUE), optifine_cell(versions_dir, mc)))
    out.append('''
> **Regular or Lite?** Lite is the same mod without the bundled texture packs, skin packs and capes (and the
> Texture Packs, Skin Packs and Capes screens), at a fraction of the size.
>
> **OptiFine** is already inside both zips; you don't need the standalone file. It runs only from the game jar,
> so on Beta 1.7.3–1.5.2 install Kirmod into `minecraft.jar` (with ModLoader) to use it, and remove any other
> OptiFine you installed. The standalone link is the exact same build, from [OptiArchive](https://github.com/%s).

## 🧭 Which install?

```mermaid
flowchart LR
    A([Your Minecraft version]) --> B{Beta 1.7.3 – 1.5.2?}
    B -- yes --> C[Install Risugami's ModLoader]
    C --> D{Want OptiFine?}
    D -- no --> E[Put the zip in .minecraft/mods/]
    D -- yes --> F[Merge the zip into minecraft.jar<br/>and delete META-INF]
    B -- "no (1.6.4, 1.7.10)" --> G[Add the zip as a jar mod<br/>MultiMC/Prism: Add to Minecraft.jar]
```

## 📊 Build details

| Minecraft | Kirmod | Kirmod Lite |
|:--|:--|:--|''' % optifine.REPO)
    for mc in versions:
        out.append('| %s | %s | %s |' % (mc_label(mc), details(KIRMOD_REPO, arts.get(('full', mc))),
                                        details(KIRMOD_REPO, arts.get(('lite', mc)))))
    out.append('\n<sub>Size · build date · commit. Each version links to its own newest build, so a version whose '
               'last build failed keeps its previous one.</sub>\n')
    return '\n'.join(out)


def extras_page(versions, versions_dir, repo):
    arts = newest_artifacts(repo, EXTRAS_NAME, {('full', v) for v in versions})
    kir = newest_artifacts(KIRMOD_REPO, KIRMOD_NAME, {(e, v) for v in versions for e in ('full', 'lite')})
    out = [HEADER % dict(
        title='🧰 Kirmod Extras Downloads',
        blurb='Gameplay extras for Kirmod: Item Magnet, Mining Delay, Fullbright, Freecam, the Recipe Book and more.',
        badges=' '.join([
            '![Extras](%s)' % badge('Kirmod Extras', latest(arts), PURPLE),
            '![Versions](%s)' % badge('Minecraft', '%s – %s' % (mc_label(versions[0]), versions[-1]), BLUE),
            '[![Kirmod](%s)](https://github.com/%s/blob/downloads/DOWNLOADS.md)' % (badge('Requires', 'Kirmod', GREEN), KIRMOD_REPO),
        ]),
        now=datetime.datetime.now(datetime.timezone.utc).strftime('%Y-%m-%d %H:%M UTC'), repo=repo)]
    out.append('''
## 📦 Pick your version

Kirmod Extras is a Kirmod plugin: install **one** Kirmod zip (regular or Lite) for the same Minecraft version, then
put the Extras zip in `.minecraft/mods/`.

| Minecraft | Kirmod Extras | Requires Kirmod | or Kirmod Lite | OptiFine (standalone) |
|:--|:--|:--|:--|:--|''')
    for mc in versions:
        out.append('| **%s** | %s | %s | %s | %s |' % (
            mc_label(mc), button(repo, arts.get(('full', mc)), 'Download', PURPLE),
            button(KIRMOD_REPO, kir.get(('full', mc)), 'Kirmod', GREEN),
            button(KIRMOD_REPO, kir.get(('lite', mc)), 'Lite', BLUE), optifine_cell(versions_dir, mc)))
    out.append('''
> **OptiFine** comes inside Kirmod's zip; Extras needs nothing more. The standalone link is the same build, from
> [OptiArchive](https://github.com/%s).
>
> **Upgrading from the Recipe Book plugin?** Extras 1.5 and later include it: take `mod_KirmodRecipeBook-*.zip`
> out of `mods/`. Its settings are kept.

## 📊 Build details

| Minecraft | Kirmod Extras |
|:--|:--|''' % optifine.REPO)
    for mc in versions:
        out.append('| %s | %s |' % (mc_label(mc), details(repo, arts.get(('full', mc)))))
    out.append('\n<sub>Size · build date · commit. Each version links to its own newest build, so a version whose '
               'last build failed keeps its previous one.</sub>\n')
    return '\n'.join(out)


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
