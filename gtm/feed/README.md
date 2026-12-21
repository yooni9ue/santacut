# 산타컷 피드 릴스(Remotion)

인스타그램 브랜드 계정에 올릴 릴스와 그리드 커버를 코드로 만든다. 장면, 자막, 숫자, 효과음은 모두 이 폴더에 있고, 같은 명령으로 언제든 다시 렌더할 수 있다. 기획 근거는 `gtm/02-instagram-playbook.md` 7절 아이디어 목록과 `gtm/05-december-calendar.md`다.

**2026-12-21에 지금 결과 화면(심판 덱)을 기준으로 릴스를 처음부터 다시 만들었다.** 남은 게시일(12/21~12/24)에 맞춘 새 묶음 R12~R14만 올리고, 예전 R1~R9는 내렸다(아래 「내린 릴스」). 제품 화면이 나오지 않는 춤 릴스 R10·R11은 그대로 둔다.

## 결과물

**영상은 [renders/ 갤러리](renders/README.md)에서 미리보기(GIF)로 바로 볼 수 있다.** GitHub은 저장소 안 MP4를 페이지에서 재생하지 않아서, 갤러리의 그림이나 「MP4 받기」를 누르면 원본을 내려받는다.

| slug | 길이 | 게시(캘린더) | 훅 | 제품 장면 | 게시 시트 |
| --- | --- | --- | --- | --- | --- |
| `r12-deadline-d3` | 18.3초 | **12/21(월) 21:00** | 마감 D-3 / 산타 판결문 / 아직 안 받음? | 대기 화면 → 덱 화면(지금 카드 01~05 / 12): 착한 짓 1·2위 → 나쁜 짓 1·2위 → 산타의 판정 | [posts/r12-deadline-d3.md](posts/r12-deadline-d3.md) |
| `r13-evidence-cards` | 20.3초 | **12/22(화) 21:00** | 산타 판결 / 증거 공개 | 착한 짓 1·2위, 나쁜 짓 1·2위 큰 카드와 이유 줄 → 05 산타의 판정 → 06~12 나머지 덱 | [posts/r13-evidence-cards.md](posts/r13-evidence-cards.md) |
| `r14-poster-share` | 17.7초 | **12/23(수) 21:00**, 12/24 18:00 스토리 | 단톡방에 / 판정서 올림 | 판정 패널 「결론 카드 공유하기 ↗」 → 판정서 포스터(착한 아이·나쁜 아이) | [posts/r14-poster-share.md](posts/r14-poster-share.md) |
| `r12-deadline-dday` | 18.3초 | **12/24(목) 12:00**, 22:30 스토리 | 마감 D-DAY / 오늘 밤 0시 / 컷 닫힘 | R12와 같음 | [posts/r12-deadline-d3.md](posts/r12-deadline-d3.md) |
| `r10-arrest-dance` | 29.1초, 무음 | 미정 | 착한 척한 죄로 / 체포하겠어. | 없음 | [posts/r10-arrest-dance.md](posts/r10-arrest-dance.md) |
| `r11-neon-dance` | 22.3초, 무음 | 미정 | 산타·루돌프 니욘앤비욘 | 없음 | [posts/r11-neon-dance.md](posts/r11-neon-dance.md) |
| `grid-cover` | 정지 1080×1350 | 프로필 고정 게시물 | 너 올해 착한 아이 가능? | 없음 | 아래 「그리드 커버」 |

- `renders/<slug>.mp4`: 본편. 1080×1920, 30fps, H.264(yuv420p, BT.709), CRF 25(저장소 용량), 소리 AAC 128k(직접 합성한 효과음과 배경 비트, loudnorm으로 약 -16 LUFS). R10·R11은 무음이다
- `renders/<slug>-cover.png`: 릴스 커버(훅 자막이 다 박힌 1.3초 지점)
- `renders/grid-cover-1080x1350.png`: 프로필 그리드용 4:5 정지 이미지
- R12~R14에는 티저 판이 없다. 마감 주간이라 관문을 통과한 운영 링크로만 올린다

## 관문: 운영 화면이 다르면 대체 캡션

올리기 전에 운영 결과 화면이 영상과 같은지 확인한다.

1. 대기 화면 다음 결과가 착한 짓 1위 카드부터 열리는가
2. 착한 짓(크림·빨간 칠 띠)·나쁜 짓(검정·흰 테두리 띠) 카드에 「이유」 줄이 있는가
3. 덱이 12장인가
4. 공유 버튼을 누르면 판정서 포스터가 나오는가

하나라도 다르면 시트의 「대체 캡션」("화면은 예시이고 실제 카드 모양은 다를 수 있어요")을 쓴다. 12/25 0시가 지나면 어떤 릴스로도 새 심사를 권하지 않는다(05 문서 체크포인트 ④).

## 명령

Node 20 이상이 필요하다. 처음 렌더할 때 Remotion이 Chrome Headless Shell(약 130MB)을 `node_modules/.remotion/`에 내려받는다.

```bash
cd gtm/feed
npm ci                              # 정확한 버전으로 설치(package-lock.json)
npm run render                      # R12 D-3·D-DAY, R13, R14 본편 + 커버 + 그리드 커버 → renders/
node scripts/render-all.mjs r13     # slug 일부로 골라 렌더
npm run stills                      # 안전 영역 가이드를 켠 QA 스틸 → qa/
node scripts/qa-stills.mjs r12 0,215 # 특정 릴스·프레임만
PYTHONUTF8=1 python scripts/contact-sheet.py  # QA 스틸을 릴스별 한 장으로(qa/sheet-r12.png 등, Pillow 필요)
npm run studio                      # 브라우저 미리보기(Remotion Studio)
npm run typecheck
npm run check:terms                 # 제품에서 빠진 문구가 src/·posts/·갤러리에 남았는지, 판정 유형이 서버 enum과 같은지 검사. 실패하면 render도 멈춤
npm run previews                    # 본편마다 GIF 미리보기(previews/)를 만들고 renders/README.md 갤러리를 다시 씀
npm run render:dance                # R10(춤 릴스는 따로 렌더, 무음)
npm run render:neon                 # R11
```

`render`, `stills`, `studio`는 먼저 `npm run assets`를 돈다. 폰트를 `public/fonts/`에 복사하고 효과음을 `public/sfx/`에 합성한다. 둘 다 렌더할 때 만들어지는 파일이라 git에 넣지 않는다.

D-3판과 D-DAY판은 `daysLeft`만 다른 컴포지션 `r12-deadline-d3`(3), `r12-deadline-dday`(0)다. D-숫자는 마지막 심사일 12/24까지 남은 날이다(05 문서와 같음).

## 소리

- 효과음(쾅, 휙, 뽁, 넘김, 똑딱, 띵, 실패음, 두구두구, 삑)과 120BPM 배경 비트는 `scripts/make-sfx.mjs`가 코드로 합성한다. 외부 음원이 없어 저작권·라이선스 문제가 생기지 않는다.
- 장면 전환(휙)과 도장·착지(쾅)는 박자에 맞췄다. 카드가 바뀔 때마다 넘김 소리가 난다.
- 렌더 뒤 `scripts/render-all.mjs`가 ffmpeg loudnorm 2패스를 두 번 돌려 약 -16 LUFS로 맞추고, 결과 RMS·피크를 출력한다.
- 업로드할 때 소리를 더 얹는다면 **상업 이용이 허용된 음원(Meta 사운드 컬렉션 등)만** 쓴다. 비즈니스 계정은 인기 상업 음원을 쓸 수 없다.

## 지금 결과 화면과 맞춘 것

기준 파일은 `frontend/src/components/flow/judgment-cards.tsx`, `result-extras.tsx`, `(flow)/result-polish.css`, `flow.css`, `docs/design/recap-judgment-deck.md`, `docs/api/frontend-api-guide.md`다.

- **덱 순서(12장)**: 착한 짓 1위 → 착한 짓 2위 → 나쁜 짓 1위 → 나쁜 짓 2위 → 산타의 판정 → 방 안 칭호 → 올해의 장면 → 올해의 활동 → 올해의 단짝 → 최종 선고 → 판결 요약 → 우리 방 판결표. 데이터는 `src/deck.ts` 한 곳에 있다. 항목 점수를 늘어놓던 카드는 2026-12-18에 덱에서 빠져서 쓰지 않는다.
- **착한 짓·나쁜 짓 카드**: 쪽마다 두 장이다. 착한 짓은 크림 `#fffaf0` 바탕에 빨간 칠 띠("착한 짓 1위/2위"), 나쁜 짓은 검정 `#161514` 바탕에 흰 테두리·흰 글자 띠("나쁜 짓 1위/2위")다. 띠는 기울이지 않는다. 제목 바로 아래 「이유」 줄이 온다. 착한 짓은 `#f4ead8` 바탕에 빨간 "이유" 딱지, 나쁜 짓은 반투명 흰 바탕에 흰 딱지다. 그 아래로 큰 숫자(나쁜 짓은 `#ff7a6e`), 본인 인용문과 날짜(`M월 D일 HH:mm`), 한 줄이 차례로 놓인다. 그 밖의 카드는 흰 바탕이다.
- **이유 문장**: 서버 규칙 꼴 `{관찰}. 이 행동이 {항목} 점수를 올렸어요/깎았어요.`를 따른다. 항목은 공감·응원·존중·협력(가중치 30·25·25·20) 가운데 하나이고, 숫자는 칩에 찍힌 값만 쓴다.
- **움직임**: 카드는 넘기거나 뒤집는 움직임 없이 톡 누르면 바로 바뀐다(`Phone`의 `swipes`, R13 큰 카드도 같다). 움직임은 장면 사이 편집 전환에만 있다. R13이 이유 줄에 두르는 노란 테두리는 설명용 표시이고 제품에는 없다.
- **결과 화면 흐름**: 대기 화면("산타가 리캡 카드를 만드는 중." / "판정은 나왔어요. 카드 덱을 끝까지 다 만들면 바로 결과로 넘어가요.")이 끝나면 결과가 덱 전체로 바로 열린다. 덱 끝에서 남은 카드를 기다리는 자리는 보여 주지 않는다.
- **공유**: 결과 화면 판정 패널의 「결론 카드 공유하기 ↗」(판정 제목 바로 아래)를 한 번 누르면 9:16 판정서 포스터가 나온다. 포스터에는 SANTA CUT / 2026 산타 판정서, 선물 명단 등재·석탄 배송 확정 띠, 착한 아이·나쁜 아이, 유형, 산타 점수, 전체 등수, 선물 순서, 선물 도착 예정, 받을 선물(나쁜 아이는 받을 것 "석탄 한 덩이"), "너도 산타 판정 받아 봐 · santacut.me"가 들어간다.
- **서비스 사실**: 컷 65점(이상이면 착한 아이·선물, 아래면 나쁜 아이·석탄), 업로드 마감 12/25 0시(권장 문구 "12월 24일 밤 11시 전에"), 서비스 종료 12/31, 재미로 보는 시뮬레이션, 선물 도착 예정은 12/25 분 단위(착한 아이만).
- **등수는 늘 보인다**(제품 조건). 표기는 `참가자 1,284명 중 N등`이고 상위 비율은 쓰지 않는다. 판정 카드만 방 안 순위를 덧붙인다(`· 방 5명 중 선톡 1등`).
- `npm run check:terms`는 예전 결과 화면 문구(6구간 이름, 예전 도장, `전국 N등`, `상위 N%`, 입버릇·따옴표 낱말 칩 등)와 2026-12-18에 빠진 카드·동작 문구를 찾는다. `src/`·`posts/`·갤러리에 하나라도 있으면 줄 번호와 함께 실패한다. `src/data.ts`의 유형 7개가 `JudgmentType.kt`와 달라도 실패한다.

| 인물 | 점수 | 판정 | 유형 | 전체 등수 | 선물 순서 | 선물 도착 예정 | 받을 선물 | 나오는 곳 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 나 | 72.40 | 착한 아이 | 총대 메는 애 | 311등 | 311번째 | 12월 25일 새벽 2:24 | 모임장 전용 메가폰 | R12, R13, R14 |
| 친구 | 41.30 | 나쁜 아이 | 눈팅 장인 | 1,203등 | 해당 없음 | 없음 | 석탄 한 덩이 | R14 |

유형 이름과 한 줄은 `JudgmentType.kt`에 고정된 문구다. 받을 선물은 서버 `GiftName` 규칙(85점 이상 "황금", 75점 이상 "반짝이는")을 따른다. 우리 방 판결표의 상대1~4는 "간이 N점"으로만 나온다.

## 내린 릴스

2026-12-21에 R1~R9와 R4 변형(D-7·D-3·D-DAY)을 저장소에서 내렸다. R1·R2·R3·R5·R6·R7·R8과 R4 D-7은 게시일이 지났고, 아직 남은 자리(R4 D-3·D-DAY, R9)는 R12·R14가 맡는다. 화면도 지금 제품과 달랐다(판정 카드 순서, 기울인 나쁜 짓 띠, 이유 줄 없음). 이미 인스타에 올린 게시물은 그대로 두되 광고·재공유에는 쓰지 않는다. 소스·게시 시트·렌더는 이 브랜치의 앞선 git 기록에 남아 있다.

| 내린 것 | 대신 쓰는 것 |
| --- | --- |
| R4 `r4-countdown-d3`(12/21), `r4-countdown-dday`(12/24 12:00) | R12 `r12-deadline-d3`, `r12-deadline-dday` |
| R9 `r9-santa-delivery`(12/24 18:00) | R14 `r14-poster-share`를 스토리에 다시 올림 |
| R1~R8, R4 D-7(게시일 지남) | 없음 |

## 브랜드 소스

| 항목 | 값 | 출처 |
| --- | --- | --- |
| 색 | 흰 `#ffffff`, 먹색 `#242424`, 빨강 `#d9362b`, 면 `#f5f5f3` | `frontend/src/app/toon.css`, `docs/design/visual-direction.md` |
| 제목 폰트 | Gaegu Bold(SIL OFL 1.1) | `frontend/public/fonts/Gaegu-Bold.ttf` |
| 본문 폰트 | Pretendard(SIL OFL 1.1) | npm `pretendard@1.3.9` |
| 로고 | `산타컷✳` 워드마크 | `frontend/src/app/page.tsx`의 `toon-logo` |
| 일러스트 | 굴뚝에 낀 산타 | `frontend/src/components/stuck-santa.tsx`를 `src/components.tsx`의 `Santa`로 옮김 |
| 심판 덱 카드 | R12 덱 화면 속 카드, R13 큰 카드(`JudgmentCard`) | `judgment-cards.tsx`의 `JudgmentFace`, `(flow)/flow.css`의 `.flow-recap-card*`, `result-polish.css`의 `.flow-judge-*`와 맨 끝 2026-12-18 블록(착한 짓·나쁜 짓 띠, `.flow-judge-reason`). 카드 순서·필드는 `docs/design/recap-judgment-deck.md` |
| 덱 화면 | R12 휴대폰(`DeckPage`: 지금 카드 N / 12, 목차, 진행 막대, 무대) | `result-extras.tsx`의 `ResultExtras`, `result-polish.css`의 `.flow-recap-top`·`.flow-recap-progress`·`.flow-recap-stage` |
| 대기 화면 | R12 휴대폰 첫 화면(`WaitingPage`) | `screens.tsx` 분석 화면 문구(`RECAP`)와 산타·루돌프 춤(`center-motion.json`, `src/DanceCharacter.tsx`) |
| 결과 화면 판정 패널 | R14 휴대폰 화면(`ResultPage`, `GiftVerdict`) | `result-extras.tsx`의 `GiftVerdict`와 `result-polish.css`의 `.flow-gift-verdict*`. 데이터는 예시 |
| 공유 이미지 | 9:16 판정서 포스터(`ConclusionPoster`, R14) | `result-extras.tsx`의 `ConclusionPoster`와 `.flow-conclusion-poster*` |
| 판정 유형 | 유형 이름·선물·한 줄 | `backend/.../domain/roast/model/JudgmentType.kt`, 선물 꾸밈말은 `GiftName.kt`. `src/data.ts`에 옮겨 두고 `check:terms`가 대조 |

## 제작 규칙

- **안전 영역**: 위 220px, 아래 380px, 아래쪽 오른편 버튼 줄(폭 150px)에는 글자를 두지 않는다. 로고는 그리드 4:5 미리보기 영역(y 285~1635) 안의 아래쪽 브랜드 띠(y 1432~1520)에 둔다. 기준값은 `src/brand.ts`의 `SAFE`다. `npm run stills` 스틸에는 이 영역이 파랑·분홍·초록 점선으로 칠해져 나온다.
- **첫 1.5초**: 단어가 하나씩 박히는 손글씨 키네틱 자막, 펀치 인, 흔들림으로 시작한다. 0프레임에도 첫 단어가 보인다. 첫 장면 배경과 소품은 편마다 다르다(R12 흰색·알람 시계, R13 크림과 검정으로 비스듬히 나뉜 바탕·착한 짓/나쁜 짓 띠, R14 판정서 색 진홍·판정서). 그리드에 나란히 놓여도 구분된다.
- **장면 전환**: `@remotion/transitions`로 10프레임씩 겹쳐 빈 프레임이 없다.
- **대화·결과는 전부 가짜다**: 인물("나", "친구", 상대1~4)과 메시지, 점수는 지어낸 것이다. 결과 카드와 화면에 `예시`를 붙이고, 말풍선 속 이름 자리는 `○○`로 가린다.
- **메신저 UI를 흉내 내지 않는다**: 회색·먹색 말풍선만 쓰고, 카카오톡·인스타그램 로고나 고유 화면 요소는 넣지 않는다.
- **문구 점검**: `gtm/agents/marketing-creative-copy.md` 체크리스트를 따랐다. 보는 사람의 대화를 읽었다고 암시하는 2인칭 문구는 쓰지 않는다. 훅은 1인칭("단톡방에 판정서 올림")이나 마감 안내로 쓴다. 캡션마다 07 문서의 상대 메시지 배려 문구를 넣는다. 파일을 남에게 돌리라고 부추기지 않는다(각자 자기 대화로 심사).

## 그리드 커버

`renders/grid-cover-1080x1350.png`는 프로필 첫 줄에 고정할 4:5 정지 게시물이다. 캡션은 R13 게시 시트의 캡션을 줄여 쓰고, 이미지에 "재미용 · 12/25 0시 마감"이 들어 있다.

## 저장소 용량

`renders/`에서 git에 올라가는 파일은 30MB 이하로 유지한다. 본편은 CRF 25로 인코딩한다(`scripts/shared.mjs`의 `crf`). 합계는 `git ls-files gtm/feed/renders | xargs du -ch`로 확인한다. GitHub 갤러리용 GIF 미리보기(`previews/`, 216px·6fps·소리 없음)는 이 한도와 따로 센다. 렌더를 바꾸면 `npm run previews`로 함께 다시 만든다.

## 파일 구성

```
src/brand.ts                 색·폰트·안전 영역
src/components.tsx           키네틱 자막, 흔들림, 브랜드 띠, 도장, 말풍선, 산타, 엔드 카드, 효과음
src/data.ts                  예시 인물(점수·유형·등수·선물 순서·도착)과 판정 유형 표
src/deck.ts                  "나"의 심판 덱 12장(이유 줄 포함)
src/ProductScreen.tsx        심판 덱 카드·덱 화면·대기 화면·판정 패널·판정서 포스터·휴대폰 틀
src/DanceCharacter.tsx       산타·루돌프(대기 화면, R10·R11)
src/reels/Deadline.tsx       R12 마감 D-3 / D-DAY
src/reels/EvidenceCards.tsx  R13 착한 짓·나쁜 짓 증거 카드
src/reels/PosterShare.tsx    R14 판정서 공유
src/reels/ArrestDance.tsx    R10
src/reels/NeonDance.tsx      R11
src/GridCover.tsx            그리드 커버
scripts/make-sfx.mjs         효과음·배경 비트 합성
scripts/render-all.mjs       MP4·커버 렌더
scripts/check-terms.mjs      빠진 문구·판정 유형 검사
scripts/make-previews.mjs    GitHub 갤러리용 GIF 미리보기와 renders/README.md
scripts/qa-stills.mjs        QA 스틸
scripts/contact-sheet.py     QA 접촉 시트
posts/*.md                   게시 시트(캡션, 해시태그, 자막 대본, 게시 시각, 링크 계획)
```

## R10. 산타·루돌프 체포하겠어 릴스

- [MP4](renders/r10-arrest-dance.mp4) · [커버](renders/r10-arrest-dance-cover.png) · [게시 시트](posts/r10-arrest-dance.md)
- 서비스의 `center-motion.json` 872프레임을 그대로 사용한 1080×1920, 30fps, 약 29.1초 영상이다. 산타·루돌프 그림체와 호루라기도 기존 `santa-dance.tsx` 기준이다.
- 무음 마스터이므로 인스타 릴스 편집기에서 원하는 음원을 선택해 붙인다. 원곡이나 보컬을 합성하거나 포함하지 않았다. 동작 원본 0초부터 시작한다.
- `npm run render:dance`로 R10과 확인용 스틸(80·250·600프레임)을 렌더한다. 기존 전체 렌더 명령과는 별도다. Chrome 경로가 필요하면 `REMOTION_CHROME`에 실행 파일 경로를 지정한다.

## R11. 산타·루돌프 니욘앤비욘 릴스

- [MP4](renders/r11-neon-dance.mp4) · [커버](renders/r11-neon-dance-cover.png) · [게시 시트](posts/r11-neon-dance.md)
- `neon-motion.json`의 두 트랙 668프레임을 원래 30fps로 사용한 1080×1920, 약 22.3초 무음 릴스다. 서비스처럼 루돌프는 33프레임 이후 등장한다.
- `npm run render:neon`으로 렌더한다. 인스타에서 원하는 음원을 별도로 선택하고 미리보기에서 싱크를 맞춘다.
