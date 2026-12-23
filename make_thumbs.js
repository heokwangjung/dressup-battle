// 선택 목록의 작은 그림을 미리 그려 src/thumbs.js 에 저장한다.  사용법: node make_thumbs.js
const { chromium } = require('playwright');
const fs = require('fs'), path = require('path'), crypto = require('crypto');
const root = __dirname;
const libs = { 'three.min.js': 'vendor/three/three.min.js', 'GLTFLoader.js': 'vendor/three/GLTFLoader.js' };

(async () => {
  const browser = await chromium.launch({ args: ['--use-gl=swiftshader', '--enable-unsafe-swiftshader'] });
  const page = await browser.newPage({ viewport: { width: 390, height: 780 } });
  const errors = [];
  page.on('pageerror', e => errors.push(e.message));
  await page.route('**/*', route => {
    const name = new URL(route.request().url()).pathname.slice(1) || 'index.html';
    const file = path.join(root, libs[path.basename(name)] || path.join('src', name));
    // 이전 그림이 섞이지 않게 thumbs.js 는 비워서 보냄
    if (name === 'thumbs.js') return route.fulfill({ body: '', contentType: 'application/javascript' });
    if (!fs.existsSync(file)) return route.fulfill({ status: 404, body: '' });
    const type = name.endsWith('.html') ? 'text/html' : name.endsWith('.js') ? 'application/javascript' : 'model/gltf-binary';
    route.fulfill({ body: fs.readFileSync(file), contentType: type });
  });
  await page.goto('https://thumbs.local/');
  await page.waitForFunction(() => window.P && !P.isLoading(), null, { timeout: 600000 });
  const total = () => page.evaluate(() => Object.keys(P.thumbs).length);
  for (let last = -1, now = await total(); now !== last; last = now, now = await total()) await page.waitForTimeout(8000);
  const thumbs = await page.evaluate(() => P.thumbs);
  await browser.close();
  if (errors.length) throw new Error(errors.join('\n'));
  const source = crypto.createHash('sha256').update(fs.readFileSync(path.join(root, 'src/index.html'))).digest('hex');
  fs.writeFileSync(path.join(root, 'src/thumbs.js'), `// source ${source}\nwindow.THUMBS=${JSON.stringify(thumbs)};\n`);
  console.log('작은 그림', Object.keys(thumbs).length, '개 저장');
})();
