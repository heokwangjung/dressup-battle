#!/usr/bin/env python3
"""app/ 를 담은 안드로이드 설치 파일을 download/ 에 만든다.
사용법: KEYSTORE=서명키파일 KEY_PASS=암호 python3 apk.py
필요한 것(Ubuntu): aapt apksigner zipalign dalvik-exchange android-sdk-platform-23 JDK, 파이썬 Pillow
서명 키는 저장소에 올리지 않는다. 키가 달라지면 휴대폰에서 앱을 지우고 새로 깔아야 한다."""
import glob, os, pathlib, shutil, subprocess
from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parent
os.chdir(ROOT)
NAME = '꾸미기 대결'
UPDATE_URL = 'https://raw.githubusercontent.com/heokwangjung/dressup-battle/main/app/'
JAR = '/usr/lib/android-sdk/platforms/android-23/android.jar'
key = os.environ['KEYSTORE']
os.environ['KEY_PASS']
version = int(open('app/version.txt').readline())

B = pathlib.Path('build')
shutil.rmtree(B, ignore_errors=True)
shutil.copytree('app', B / 'assets' / 'web')
(B / 'assets' / 'update_url.txt').write_text(UPDATE_URL + '\n')
(B / 'classes').mkdir()
shutil.copytree('android/res', B / 'res')
(B / 'res' / 'mipmap-xxxhdpi').mkdir()
Image.open('src/icon.png').convert('RGB').resize((192, 192), 1).save(B / 'res' / 'mipmap-xxxhdpi' / 'ic_launcher.png')

(B / 'AndroidManifest.xml').write_text(f'''<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="app.mongle.closet" android:versionCode="{version}" android:versionName="1.{version}">
<uses-sdk android:minSdkVersion="24" android:targetSdkVersion="34"/>
<uses-permission android:name="android.permission.INTERNET"/>
<application android:label="{NAME}" android:icon="@mipmap/ic_launcher" android:theme="@style/App" android:allowBackup="true">
<activity android:name=".MainActivity" android:exported="true" android:configChanges="orientation|screenSize|screenLayout|smallestScreenSize|keyboardHidden|uiMode">
<intent-filter><action android:name="android.intent.action.MAIN"/><category android:name="android.intent.category.LAUNCHER"/></intent-filter>
</activity></application></manifest>''', encoding='utf-8')

def run(*args):
    subprocess.run([str(a) for a in args], check=True)

# dalvik-exchange 는 람다를 읽지 못하므로 자바 코드에 람다를 쓰지 않는다
run('javac', '-nowarn', '-encoding', 'utf-8', '-source', '1.8', '-target', '1.8', '-classpath', JAR, '-d', B / 'classes',
    *glob.glob('android/java/app/mongle/closet/*.java'))
run('dalvik-exchange', '--dex', '--min-sdk-version=24', f'--output={B}/classes.dex', B / 'classes')
run('aapt', 'package', '-f', '-M', B / 'AndroidManifest.xml', '-S', B / 'res', '-A', B / 'assets', '-I', JAR, '-F', B / 'unsigned.apk')
subprocess.run(['aapt', 'add', '-k', 'unsigned.apk', 'classes.dex'], cwd=B, check=True)
run('zipalign', '-f', '4', B / 'unsigned.apk', B / 'aligned.apk')
run('apksigner', 'sign', '--ks', key, '--ks-pass', 'env:KEY_PASS', '--out', B / 'dressup-battle.apk', B / 'aligned.apk')
run('apksigner', 'verify', '--min-sdk-version', '24', B / 'dressup-battle.apk')
pathlib.Path('download').mkdir(exist_ok=True)
shutil.copy(B / 'dressup-battle.apk', 'download/dressup-battle.apk')
print('완료: download/dressup-battle.apk (버전', version, ')')
