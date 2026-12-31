"""Prepare a separate checkout of the first Aurora wizard for the 19-action menu.

This is a measurement fixture. It never edits the working tree. Retain the
original wizard, buttons, surfaces, fonts, sizing, scroll container, popup and
gallery. Only the data provider for menu entries is replaced with static labels.
"""
import argparse
from pathlib import Path
import subprocess


REVISION = 'd301269ad3c2e5a82ef300af733a7ec3549e5fc3'
OPTIONS = (
    ('Полужирный', ''), ('Курсив', ''), ('Подчёркивание', ''), ('Зачёркивание', ''),
    ('Код', 'Code'), ('Ссылка', 'Link'), ('Список', 'Tasks'), ('Нумерованный список', ''),
    ('Список с флажками', ''), ('Цитата Markdown', ''), ('Заголовок 1', ''), ('Заголовок 2', ''),
    ('Заголовок 3', ''), ('Обычный абзац', ''), ('Увеличить отступ', ''), ('Уменьшить отступ', ''),
    ('Снять оформление текста', ''), ('Отменить правку', 'ChevronLeft'), ('Повторить правку', 'ChevronRight'),
)


def prepare(path):
    path.mkdir(parents=True, exist_ok=False)
    with subprocess.Popen(['git', 'archive', REVISION, '--', 'gradle', 'gradlew', 'gradle.properties',
                           'settings.gradle.kts', 'build.gradle.kts', 'shared', 'desktopApp', 'androidApp',
                           'webApp', 'kotlin-js-store', 'skills', 'scripts'], stdout=subprocess.PIPE) as child:
        subprocess.run(['tar', '-xf', '-', '-C', str(path)], stdin=child.stdout, check=True)
        if child.wait():
            raise RuntimeError('The reference revision was not available')
    fixture = path / 'shared/uikit/composer/agent-chat/commonMain/Composer.kt'
    prefix, marker, _ = fixture.read_text().partition('private fun formatOptions(ui: ChatUi): List<ChatOption>')
    if not marker:
        raise ValueError('Unexpected reference source')
    data = []
    for text, icon in OPTIONS:
        suffix = ', AuroraIcons.' + icon if icon else ''
        data.append('    ChatOption("' + text + '"' + suffix + ') {},')
    fixture.write_text(prefix + marker + ' = listOf(\n' + '\n'.join(data) + '\n)\n')



def measure(path, output):
    """Keep the rendered reference size and derive the specified 10-row viewport separately."""
    import json
    import hashlib
    from islands import frame, geometry, SURFACE, SAMPLES

    base = path / 'desktopApp/build/visual-gate/agent-chat/islands'
    reference = {
        'revision': REVISION, 'actions': len(OPTIONS),
        'menu': {'rows': 10, 'item': 32, 'gutter': 4},
        'captures': {}, 'originalHeights': {},
    }
    for platform in ['desktop', 'web']:
        web = platform == 'web'
        cases = {}
        for mode in SURFACE:
            if web and not mode.endswith('light'):
                continue
            for scale in ([1] if web else [1, 2]):
                for phase in SAMPLES:
                    label = f'{mode}-{scale}-{phase}'
                    name = "mono" if mode.startswith("mono") else "web"
                    file = (base / 'web-wizardReference-js' / f'{name}-{phase}' if web
                            else base / ('pass-wizardReference-'+label))
                    raster = file.with_suffix('.png')
                    reference['captures'][str(raster.relative_to(base))] = hashlib.sha256(raster.read_bytes()).hexdigest()
                    pixels, bounds = frame(file, web)
                    if phase == 'share':
                        x,y,r,b = bounds['chat-action-menu']
                        reference['originalHeights'][platform+'-'+label] = b-y
                        # The original cutoff shows a fraction of item 11. On the
                        # independent fixture take the first ten complete rows. On
                        # the tested application always inspect the full popup.
                        menu = reference['menu']
                        cap = (menu['rows']*menu['item']+2*menu['gutter'])*scale
                        if b-y < cap:
                            raise ValueError('The original viewport cannot hold all ten rows')
                        bounds['chat-action-menu'] = x,y,r,y+cap
                    metrics = geometry(pixels, bounds, mode, scale, phase == 'share')
                    if metrics['separator.count'] != 2 or phase == 'share' and metrics['popup.rows'] != 10:
                        raise ValueError((label, metrics.get('popup.rows'), metrics['separator.count']))
                    prefix = ('settings.', 'setting0.', 'setting1.', 'setting2.', 'divider', 'separator.',
                              'action-menu.', 'popup.', 'format.x')
                    cases[label] = {k: v for k,v in metrics.items() if k.startswith(prefix)}
        columns = sorted(set().union(*(row.keys() for row in cases.values())))
        reference[platform] = {'columns': columns}
        reference[platform].update({name: [data.get(c) for c in columns] for name,data in cases.items()})
    output.write_text('{\n' + ',\n'.join(
        '  "' + name + '": ' + json.dumps(value, indent=2, default=int)
        if name not in ('desktop','web') else
        '  "' + name + '": {\n' + ',\n'.join(
            '    "' + k + '": ' + json.dumps(v,default=int) for k,v in value.items()) + '\n  }'
        for name,value in reference.items()) + '\n}\n')


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('destination', type=Path)
    parser.add_argument('--measure', type=Path, help='write geometry after both original renders')
    args = parser.parse_args()
    if args.measure:
        measure(args.destination.resolve(), args.measure)
    else:
        prepare(args.destination.resolve())
