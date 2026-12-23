#!/usr/bin/env python3
"""src/ 의 게임을 앱이 받아 가는 app/ 폴더로 만든다.  사용법: python3 publish.py
버전 번호는 내용이 바뀌었을 때만 1 올라간다."""
import hashlib, pathlib, shutil

ROOT = pathlib.Path(__file__).resolve().parent
SRC, APP, LIB = ROOT / 'src', ROOT / 'app', ROOT / 'vendor' / 'three'

page = (SRC / 'index.html').read_text(encoding='utf-8')
for url, local in (('https://cdnjs.cloudflare.com/ajax/libs/three.js/r128/three.min.js', 'lib/three.min.js'),
                   ('https://cdn.jsdelivr.net/npm/three@0.128.0/examples/js/loaders/GLTFLoader.js', 'lib/GLTFLoader.js')):
    assert page.count(url) == 1, url
    page = page.replace(url, local)
assert page.count('</head>') == 1
page = page.replace('</head>', '<style>body{-webkit-user-select:none;user-select:none;overscroll-behavior:none}'
                    'button{touch-action:manipulation}</style></head>')

thumbs = (SRC / 'thumbs.js').read_text(encoding='utf-8')
source = hashlib.sha256((SRC / 'index.html').read_bytes()).hexdigest()
assert thumbs.startswith(f'// source {source}\n'), 'src/index.html 이 바뀌었습니다. 먼저 node make_thumbs.js 를 실행하세요.'
files = {'index.html': page.encode('utf-8'), 'thumbs.js': thumbs.encode('utf-8')}
for name in ('three.min.js', 'GLTFLoader.js'):
    files['lib/' + name] = (LIB / name).read_bytes()
for glb in sorted(SRC.glob('*.glb')):
    files[glb.name] = glb.read_bytes()
listing = ''.join(f'{hashlib.sha256(data).hexdigest()} {name}\n' for name, data in files.items())

old = (APP / 'version.txt').read_text().split('\n', 1) if (APP / 'version.txt').exists() else ['0', '']
if old[1] == listing:
    print('바뀐 것이 없습니다. 버전', old[0])
else:
    version = max(int(old[0]) + 1, 3)
    shutil.rmtree(APP, ignore_errors=True)
    for name, data in files.items():
        (APP / name).parent.mkdir(parents=True, exist_ok=True)
        (APP / name).write_bytes(data)
    (APP / 'lib' / 'LICENSE-three.txt').write_bytes((LIB / 'LICENSE').read_bytes())
    (APP / 'version.txt').write_text(f'{version}\n{listing}')
    print('새 버전', version)
