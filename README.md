# 꾸미기 대결

아바타를 꾸미고 AI와 대결하는 게임입니다. 안드로이드 앱은 켜질 때 `app/` 의 새 버전을 받아 바로 적용합니다.

## 설치 (안드로이드)

**[설치 파일 받기](https://github.com/heokwangjung/dressup-battle/releases/latest/download/dressup-battle.apk)**

휴대폰에서 받은 파일을 열고, "출처를 알 수 없는 앱" 설치를 허용합니다.

## 구성

| 폴더 | 내용 |
|---|---|
| `src/` | 게임 원본 (여기를 고칩니다) |
| `app/` | 휴대폰 앱이 받아 가는 파일 (`publish.py` 가 만듭니다. 직접 고치지 않습니다) |
| `android/` | 안드로이드 앱 코드 |
| `vendor/three/` | three.js (MIT 라이선스) |

## 게임 수정 후 배포

1. `src/` 를 고친다.
2. `node make_thumbs.js` (작은 그림을 다시 만든다. Playwright 필요)
3. `python3 publish.py`
4. 커밋하고 `main` 에 푸시한다.

APK를 다시 만들 일은 `android/` 를 고쳤거나 앱 이름·아이콘을 바꿀 때뿐입니다 (`apk.py` 참고). 새 APK는 GitHub 릴리즈에 `dressup-battle.apk` 라는 이름으로 올립니다.
