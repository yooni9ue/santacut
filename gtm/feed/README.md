# 산타컷 피드 릴스(Remotion)

인스타그램 브랜드 계정에 올릴 첫 릴스 4편과 각 편의 티저, 그리드 커버를 코드로 만든다. 장면, 자막, 숫자, 효과음은 모두 이 폴더에 있고, 같은 명령으로 언제든 다시 렌더할 수 있다. 기획 근거는 `gtm/02-instagram-playbook.md` 7절 아이디어 목록과 `gtm/05-december-calendar.md`다.

## 결과물

| slug | 길이 | 기둥·아이디어 | 게시(캘린더) | 게시 시트 |
| --- | --- | --- | --- | --- |
| `r1-santa-read-groupchat` | 18.3초 | P1 리빌 · #1 | 12/3(목) 공개 런칭 | [posts/r1-santa-read-groupchat.md](posts/r1-santa-read-groupchat.md) |
| `r2-coal-vs-gift` | 20초 | P1·P2 · #2 | 12/4(금) 탈락 유머 | [posts/r2-coal-vs-gift.md](posts/r2-coal-vs-gift.md) |
| `r3-summon-friends` | 17.3초 | P2 단톡방 루프 · #5 | 12/10(목) | [posts/r3-summon-friends.md](posts/r3-summon-friends.md) |
| `r4-countdown-d7` | 16.7초 | P5 카운트다운 · #15 | 12/17(목) D-7 (변형 `r4-countdown-d3` 12/21, `r4-countdown-dday` 12/24) | [posts/r4-countdown-d7.md](posts/r4-countdown-d7.md) |
| `grid-cover` | 정지 1080×1350 | 프로필 고정 게시물 | 12/3 | 아래 「그리드 커버」 |

- `renders/<slug>.mp4`: 본편. 1080×1920, 30fps, H.264(yuv420p, BT.709), CRF 20, 소리 AAC 128k(직접 합성한 효과음과 배경 비트, loudnorm으로 약 -16 LUFS·true peak -1.5dB)
- `renders/<slug>-teaser.mp4`: 티저. 본편과 같고 엔드 카드와 아래쪽 띠만 다르다. DM·링크 안내 없이 "12월, 산타가 단톡방 심사하러 옴"만 나온다
- `renders/<slug>-cover.png`, `renders/<slug>-teaser-cover.png`: 릴스 커버(훅 자막이 다 박힌 1.3초 지점)
- `renders/grid-cover-1080x1350.png`: 프로필 그리드용 4:5 정지 이미지

## 관문: D1~D5 통과 전에는 티저만, v11 화면 확인 전에는 대체 캡션

Day-0 관문 D1~D5(운영 공개, 동의 문구 수정, 실기기 검증, AI 예산, 처리방침 게시)를 **모두 통과한 뒤에만** 본편을 올리고 DM 자동 응답·링크 스티커를 연다(05 문서 0절). D5는 기한이 12/3이다. 그 전에는 `-teaser` 판과 각 게시 시트의 티저 캡션을 쓴다. 소프트 런칭도 D5 통과 뒤로 미룬다. R4는 12/17까지 관문을 통과하지 못하면 올리지 않는다.

결과 카드 장면은 리캡 v11 화면(도장, 큰 순위 칩, 도착 시각)을 보여 준다. 프론트는 아직 이 필드를 그리지 않는다(`docs/frontend-todo.md` P1 「리캡 v11 새 필드 그리기」, 기한 12/3). 본편을 올리기 전에 운영 화면에서 표시를 확인하고(D3 실기기 검증 때), 아직이면 시트의 「대체 캡션」("화면은 예시이고 실제 카드 모양은 다를 수 있어요")을 쓴다.

## 명령

Node 20 이상이 필요하다. 처음 렌더할 때 Remotion이 Chrome Headless Shell(약 130MB)을 `node_modules/.remotion/`에 내려받는다.

```bash
cd gtm/feed
npm ci                              # 정확한 버전으로 설치(package-lock.json)
npm run render                      # 본편 4 + 티저 4 + 커버 + 그리드 커버 → renders/
node scripts/render-all.mjs main    # 티저 빼고 본편만
node scripts/render-all.mjs r3      # slug 일부로 골라 렌더
npm run stills                      # 안전 영역 가이드를 켠 QA 스틸 → qa/
node scripts/qa-stills.mjs r2 0,120 # 특정 릴스·프레임만
python scripts/contact-sheet.py     # QA 스틸을 릴스별 한 장으로(qa/sheet-r1.png 등, Pillow 필요)
npm run studio                      # 브라우저 미리보기(Remotion Studio)
npm run typecheck
```

`render`, `stills`, `studio`는 먼저 `npm run assets`를 돈다. 폰트를 `public/fonts/`에 복사하고 효과음을 `public/sfx/`에 합성한다. 둘 다 만들어지는 파일이라 git에 넣지 않는다.

카운트다운 변형은 `daysLeft`만 다른 컴포지션 `r4-countdown-d3`(12/21), `r4-countdown-dday`(12/24)로 두었고 `npm run render`에 함께 들어 있다. D-숫자는 마지막 심사일 12/24까지 남은 날이다(05 문서와 같음).

## 소리

- 효과음(쾅, 휙, 뽁, 넘김, 똑딱, 띵, 실패음)과 120BPM 배경 비트는 `scripts/make-sfx.mjs`가 코드로 합성한다. 외부 음원이 들어가지 않아 저작권·라이선스 문제가 없다.
- 장면 전환(휙)과 도장(쾅)은 박자에 맞췄다. 쾅과 킥에는 150~400Hz 몸통과 2~4kHz 딸깍을 넣어 폰 스피커에서도 들린다.
- 렌더 뒤 `scripts/render-all.mjs`가 ffmpeg loudnorm 2패스로 소리를 약 -16 LUFS(true peak -1.5dB)에 맞추고, 결과 RMS·피크를 출력한다.
- 업로드할 때 소리를 더 얹는다면 **상업 이용이 허용된 음원(Meta 사운드 컬렉션 등)만** 쓴다. 비즈니스 계정은 인기 상업 음원을 쓸 수 없다.

## 카드 문구와 숫자

- 결과 카드에 들어가는 글자는 실제 제품 값만 쓴다. 도장(`선물 실었다`, `겨우 실었다`, `반품 불가`), 구간 이름과 범위(`≤49`), 구간 문구(`바지 걸렸는데 통과`, `석탄 특송 출발`), 공유 문구(`share_text`)는 `backend/.../analysis/model/GiftGrade.kt`에서 가져왔다. 칩·비교 문구·순위·도착 형식은 `docs/api/frontend-api-guide.md` 7절을 따른다. 석탄 덱은 도착 시각이 없어 "석탄은 택배로 감"을 쓴다.
- **순위는 결과 카드마다 늘 보인다**(제품 조건). 형식은 `rank_label`의 `전국 N등 · 상위 N%`다. 모든 숫자는 참가자 약 400명인 순위 계산 하나에서 나온 값처럼 서로 맞춘다.

| 인물 | 점수 | 구간 | 순위 | 나오는 곳 |
| --- | --- | --- | --- | --- |
| (이름 없음) | 72.40 | 굴뚝에 걸쳐서 통과 | 전국 97등 · 상위 25% | R1 |
| 도토리 | 82.10 | 썰매 탑승 완료 | 전국 12등 · 상위 3% | R2, R3 |
| 호두 | 63.90 | 굴뚝 앞 유턴 | 전국 141등 · 상위 36% | R3 |
| 감자 | 58.20 | 굴뚝 앞 유턴 | 전국 203등 · 상위 51% | R3 |
| 민트 | 52.70 | 명단에 없음 | 전국 268등 · 상위 67% | R3 |
| 귤 | 47.80 | 석탄 당첨 | 전국 330등 · 상위 83% | R3 |
| 나 | 41.30 | 석탄 당첨 | 전국 352등 · 상위 88% | R2, R3 |

## 브랜드 소스

| 항목 | 값 | 출처 |
| --- | --- | --- |
| 색 | 흰 `#ffffff`, 먹색 `#242424`, 빨강 `#d9362b`, 면 `#f5f5f3` | `frontend/src/app/toon.css`, `docs/design/visual-direction.md` |
| 제목 폰트 | Gaegu Bold(SIL OFL 1.1) | `frontend/public/fonts/Gaegu-Bold.ttf` |
| 본문 폰트 | Pretendard(SIL OFL 1.1) | npm `pretendard@1.3.9` |
| 로고 | `산타컷✳` 워드마크 | `frontend/src/app/page.tsx`의 `toon-logo` |
| 일러스트 | 굴뚝에 낀 산타 | `frontend/src/components/stuck-santa.tsx`를 `src/components.tsx`의 `Santa`로 옮김 |
| 결과 화면 | R1의 휴대폰 화면 | `frontend/src/components/flow/result-extras.tsx`(RecapFace)와 `flow.css`의 `.flow-recap-*`를 `src/ProductScreen.tsx`로 옮김. 데이터는 예시 |

## 제작 규칙

- **안전 영역**: 위 220px, 아래 380px, 아래쪽 오른편 버튼 줄(폭 150px)에는 글자를 두지 않는다. 로고는 그리드 4:5 미리보기 영역(y 285~1635) 안의 아래쪽 브랜드 띠(y 1432~1520)에 둔다. 기준값은 `src/brand.ts`의 `SAFE`다. `npm run stills` 스틸에는 이 영역이 파랑·분홍·초록 점선으로 칠해져 나온다.
- **첫 1.5초**: 단어가 하나씩 박히는 키네틱 자막, 펀치 인, 흔들림으로 시작한다. 0프레임에도 첫 단어가 보인다. 첫 장면 배경과 소품은 편마다 다르다(R1 빨강·산타, R2 먹색·석탄, R3 연분홍·이름표, R4 흰색·알람 시계). 그리드에 나란히 놓여도 구분된다.
- **장면 전환**: `@remotion/transitions`로 10프레임씩 겹쳐 빈 프레임이 없다.
- **대화·결과는 전부 가짜다**: 닉네임(감자, 도토리, 민트, 호두, 귤)과 메시지, 점수는 지어낸 것이다. 결과 카드와 화면에 `예시`를 붙이고, 말풍선 속 이름 자리는 `○○`로 가린다.
- **메신저 UI를 흉내 내지 않는다**: 회색·먹색 말풍선만 쓰고, 카카오톡·인스타그램 로고나 고유 화면 요소는 넣지 않는다.
- **문구 점검**: `gtm/agents/marketing-creative-copy.md` 체크리스트를 따랐다. 보는 사람의 대화를 읽었다고 암시하는 2인칭 문구는 쓰지 않고, 훅은 1인칭("우리 단톡방")으로 쓴다. 캡션마다 07 문서의 상대 메시지 배려 문구를 넣는다.

## 그리드 커버

`renders/grid-cover-1080x1350.png`는 프로필 첫 줄에 고정할 4:5 정지 게시물이다. 캡션은 R1 게시 시트의 캡션을 줄여 쓰고(D1~D5 전이면 티저 캡션), 이미지에 "재미용 · 12/25 0시 마감"이 들어 있다.

## 파일 구성

```
src/brand.ts               색·폰트·안전 영역
src/components.tsx         키네틱 자막, 흔들림, 브랜드 띠, 도장, 말풍선, 칩, 결과 카드, 산타, 엔드 카드, 효과음
src/ProductScreen.tsx      실제 결과 화면 모양의 휴대폰 화면
src/reels/*.tsx            릴스 4편(본편·티저 겸용)
src/GridCover.tsx          그리드 커버
scripts/make-sfx.mjs       효과음·배경 비트 합성
scripts/render-all.mjs     MP4·커버 렌더
scripts/qa-stills.mjs      QA 스틸
scripts/contact-sheet.py   QA 접촉 시트
posts/*.md                 게시 시트(캡션, 해시태그, 자막 대본, 게시 시각, 링크 계획)
```
