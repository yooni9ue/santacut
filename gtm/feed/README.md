# 산타컷 피드 릴스(Remotion)

인스타그램 브랜드 계정에 올릴 첫 릴스 4편과 그리드 커버를 코드로 만든다. 장면, 자막, 숫자는 모두 `src/`에 있고, 같은 명령으로 언제든 다시 렌더할 수 있다. 기획 근거는 `gtm/02-instagram-playbook.md` 7절 아이디어 목록과 `gtm/05-december-calendar.md`다.

## 결과물

| slug | 길이 | 기둥·아이디어 | 게시(캘린더) | 게시 시트 |
| --- | --- | --- | --- | --- |
| `r1-santa-read-groupchat` | 16초 | P1 리빌 · #1 | 12/3(목) 공개 런칭 | [posts/r1-santa-read-groupchat.md](posts/r1-santa-read-groupchat.md) |
| `r2-coal-vs-gift` / `-norank` | 19초 | P1·P2 · #2 | 12/4(금) 탈락 유머 | [posts/r2-coal-vs-gift.md](posts/r2-coal-vs-gift.md) |
| `r3-summon-friends` | 18초 | P2 단톡방 루프 · #5 | 12/10(목) | [posts/r3-summon-friends.md](posts/r3-summon-friends.md) |
| `r4-countdown-d7` | 15초 | P5 카운트다운 · #15 | 12/17(목) D-7 | [posts/r4-countdown-d7.md](posts/r4-countdown-d7.md) |
| `grid-cover` | 정지 1080×1350 | 프로필 고정 게시물 | 12/3 | 아래 「그리드 커버」 |

- `renders/<slug>.mp4`: 1080×1920, 30fps, H.264(yuv420p, BT.709), CRF 20, **무음**. 5편 합계 약 5.4MB라 git에 넣는다
- `renders/<slug>-cover.png`: 릴스 커버(훅 자막이 다 뜬 1초 지점)
- `renders/grid-cover-1080x1350.png`: 프로필 그리드용 4:5 정지 이미지

## 명령

Node 20 이상이 필요하다. 처음 렌더할 때 Remotion이 Chrome Headless Shell(약 130MB)을 `node_modules/.remotion/`에 내려받는다.

```bash
cd gtm/feed
npm ci                        # 정확한 버전으로 설치(package-lock.json)
npm run render                # 릴스 전부 + 커버 + 그리드 커버 → renders/
node scripts/render-all.mjs r3   # slug 일부로 하나만 렌더
npm run stills                # 안전 영역 가이드를 켠 QA 스틸 → qa/
npm run studio                # 브라우저 미리보기(Remotion Studio)
npm run typecheck
```

`npm run render`/`stills`/`studio`는 먼저 `scripts/copy-fonts.mjs`로 폰트를 `public/fonts/`에 복사한다(복사본은 git에 넣지 않는다).

카운트다운 변형(D-4, D-1)은 props만 바꿔 렌더한다.

```bash
npx remotion render src/index.ts r4-countdown-d7 renders/r4-countdown-d4.mp4 --props='{"daysLeft":4}' --crf=20 --color-space=bt709 --muted
```

## 브랜드 소스

| 항목 | 값 | 출처 |
| --- | --- | --- |
| 색 | 흰 `#ffffff`, 먹색 `#242424`, 빨강 `#d9362b`, 면 `#f5f5f3` | `frontend/src/app/toon.css`, `docs/design/visual-direction.md` |
| 제목 폰트 | Gaegu Bold(SIL OFL 1.1) | `frontend/public/fonts/Gaegu-Bold.ttf` |
| 본문 폰트 | Pretendard(SIL OFL 1.1) | npm `pretendard@1.3.9` |
| 로고 | `산타컷✳` 워드마크(컷과 별표만 빨강) | `frontend/src/app/page.tsx`의 `toon-logo` |
| 일러스트 | 굴뚝에 낀 산타 | `frontend/src/components/stuck-santa.tsx`를 `src/components.tsx`의 `Santa`로 옮김 |

## 제작 규칙

- **안전 영역**: 위 220px, 아래 380px에는 글자를 두지 않는다. 화면 아래쪽 오른편의 버튼 줄(폭 150px)도 비운다. 기준값은 `src/brand.ts`의 `SAFE`다. `npm run stills`로 만든 스틸에는 이 영역이 파랑·분홍으로 칠해져 나온다.
- **첫 1.5초 훅**: 모든 릴스는 0프레임부터 훅 자막이 다 보이도록 시작한다.
- **대화·결과는 전부 가짜다**: 닉네임(감자, 도토리, 민트, 호두, 귤)과 메시지, 점수는 모두 지어낸 것이다. 결과 카드에는 `예시` 표기를 붙이고, 말풍선 속 이름 자리는 `○○`로 가린 모습을 보여 준다.
- **메신저 UI를 흉내 내지 않는다**: 회색·먹색 말풍선만 쓴다. 카카오톡·인스타그램 로고나 고유 화면 요소는 넣지 않는다.
- **음원 없음**: 저작권 문제가 없도록 무음으로 렌더한다. 인기 오디오는 업로드할 때 인스타그램 앱에서 붙인다.
- **문구 점검**: `gtm/agents/marketing-creative-copy.md` 체크리스트를 따랐다. 보는 사람의 대화를 읽었다고 암시하는 2인칭 문구("니 카톡 다 봤음")는 쓰지 않고, 훅은 1인칭("우리 단톡방")으로 쓴다.
- **상위 % 관문**: 참가자가 100명을 넘기 전에는 `상위 N%`가 보이는 소재를 올리지 않는다(05 문서 0절). R2는 순위를 뺀 `r2-coal-vs-gift-norank`를 함께 둔다.

## 그리드 커버

`renders/grid-cover-1080x1350.png`는 프로필 첫 줄에 고정할 4:5 정지 게시물이다. 캡션은 R1 게시 시트의 캡션을 줄여 쓴다. 이미지에 "재미용 · 12/25 0시 마감"이 들어 있다.

## 파일 구성

```
src/brand.ts            색·폰트·안전 영역
src/components.tsx      자막, 도장, 말풍선, 칩, 결과 카드, 산타, 엔드 카드
src/reels/*.tsx         릴스 4편
src/GridCover.tsx       그리드 커버
scripts/render-all.mjs  MP4·커버 렌더
scripts/qa-stills.mjs   QA 스틸
posts/*.md              게시 시트(캡션, 해시태그, 자막 대본, 게시 시각, 링크 계획)
```
