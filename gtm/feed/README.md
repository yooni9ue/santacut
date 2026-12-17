# 산타컷 피드 릴스(Remotion)

인스타그램 브랜드 계정에 올릴 릴스 9편(1차 R1~R4, 2차 R5~R9)과 각 편의 티저, 그리드 커버를 코드로 만든다. 장면, 자막, 숫자, 효과음은 모두 이 폴더에 있고, 같은 명령으로 언제든 다시 렌더할 수 있다. 기획 근거는 `gtm/02-instagram-playbook.md` 7절 아이디어 목록과 `gtm/05-december-calendar.md`다.

## 결과물

**영상은 [renders/ 갤러리](renders/README.md)에서 미리보기(GIF)로 바로 볼 수 있다.** GitHub은 저장소 안 MP4를 페이지에서 재생하지 않아서, 갤러리의 그림이나 「MP4 받기」를 누르면 원본을 내려받는다.

| slug | 길이 | 기둥·아이디어 | 게시(캘린더) | 제품 장면 | 게시 시트 |
| --- | --- | --- | --- | --- | --- |
| `r1-santa-read-groupchat` | 19.3초 | P1 리빌 · #1 | 12/3(목) 공개 런칭 | 판정 패널 → 착한 짓 1·2위 → 나쁜 짓 1·2위 → 판정 카드(JUDGMENT) | [posts/r1-santa-read-groupchat.md](posts/r1-santa-read-groupchat.md) |
| `r2-coal-vs-gift` | 20초 | P1·P2 · #2 | 12/4(금) 탈락 유머 | 판정서 선물판 vs 석탄판, 나쁜 짓 카드, 석탄 판정 패널 | [posts/r2-coal-vs-gift.md](posts/r2-coal-vs-gift.md) |
| `r3-summon-friends` | 21초 | P2 단톡방 루프 · #5 | 12/10(목) | 우리 방 판결표(GROUP_TABLE), 각자 판정 패널(참가자 등수) | [posts/r3-summon-friends.md](posts/r3-summon-friends.md) |
| `r4-countdown-d7` | 20.7초 | P5 카운트다운 · #15 | 12/17(목) D-7 (변형 `r4-countdown-d3` 12/21, `r4-countdown-dday` 12/24) | 선물 순서·도착 티켓, 판정 패널 공유 버튼 → 판정서 | [posts/r4-countdown-d7.md](posts/r4-countdown-d7.md) |
| `r5-nice-naughty-top` | 16.7초 | P1 리빌 | 12/6(일) 12:00 | 착한 짓 1·2위, 나쁜 짓 1·2위 카드 | [posts/r5-nice-naughty-top.md](posts/r5-nice-naughty-top.md) |
| `r6-group-types` | 22.6초 | P2 리액션 · #14 응용 | 12/8(화) 21:00 | 판정 유형 7가지와 방 안 칭호 | [posts/r6-group-types.md](posts/r6-group-types.md) |
| `r7-thanks-counter` | 19초 | P1 리빌 | 12/13(일) 12:00 | 착한 짓 1·2위 → 나쁜 짓 1위 카드 횟수, 석탄 판정 패널 | [posts/r7-thanks-counter.md](posts/r7-thanks-counter.md) |
| `r8-one-point` | 17.9초 | P2 탈락 리액션 · #4 응용 | 12/15(화) 21:00 | 65.10 vs 64.10 판정서 나란히 | [posts/r8-one-point.md](posts/r8-one-point.md) |
| `r9-santa-delivery` | 18.7초 | P5 마감 · #3 응용 | 12/24(목) 18:00(관문 통과 때만) | 선물 순서·분 단위 도착이 있는 판정 패널 → 판정서 공유 | [posts/r9-santa-delivery.md](posts/r9-santa-delivery.md) |
| `grid-cover` | 정지 1080×1350 | 프로필 고정 게시물 | 12/3 | 없음 | 아래 「그리드 커버」 |

2026-12-16에 지금 결과 화면(main)을 기준으로 R1~R9와 그리드 커버를 다시 만들었다. 예전 결과 화면(6구간·도장·전국 순위·입버릇 칩)은 제품에서 사라졌다. R5는 입버릇 카드가 명세에서 빠져서 착한 짓·나쁜 짓 카드 릴스(`r5-nice-naughty-top`)로 바꿨다.

2026-12-18에 제품 심판 덱이 또 바뀌어 다시 렌더했다. 덱은 착한 짓 1위, 착한 짓 2위, 나쁜 짓 1위, 나쁜 짓 2위 다음에 산타의 판정(JUDGMENT)이 온다. 그 뒤로 점수 계산서, 방 안 칭호, 올해의 장면, 올해의 활동, 올해의 단짝, 최종 선고, 판결 요약, 우리 방 판결표가 이어진다. 첫 카드는 판정이 아니라 착한 짓 카드다. 나쁜 짓 카드는 검은 바탕(`#161514`)이고, 카드는 넘기거나 뒤집는 움직임 없이 바로 바뀐다. 그래서 R1은 결과 화면에서 착한 짓·나쁜 짓 카드 넷을 훑은 뒤 판정 카드에서 멈추고(장면이 20프레임 길어짐), R7은 착한 짓 1·2위 다음 나쁜 짓 1위(212번)에서 멈춘다.

- `renders/<slug>.mp4`: 본편. 1080×1920, 30fps, H.264(yuv420p, BT.709), CRF 25(저장소 용량 때문에. 춤 릴스 R10·R11도 2026-12-17에 CRF 25로 다시 인코딩), 소리 AAC 128k(직접 합성한 효과음과 배경 비트, loudnorm으로 약 -16 LUFS, 아래 「소리」 참고)
- `renders/<slug>-teaser.mp4`: 티저. 본편과 같고 엔드 카드와 아래쪽 띠만 다르다. DM·링크 안내 없이 "12월, 산타가 단톡방 심사하러 옴"만 나온다. **git에는 넣지 않는다**(저장소 용량). 필요하면 `node scripts/render-all.mjs <slug>`로 본편과 함께 로컬에 다시 만든다
- `renders/<slug>-cover.png`: 릴스 커버(훅 자막이 다 박힌 1.3초 지점). 티저 커버 `-teaser-cover.png`도 렌더 때 함께 나오지만 git에는 넣지 않는다
- `renders/grid-cover-1080x1350.png`: 프로필 그리드용 4:5 정지 이미지

## 관문: D1~D5 통과 전에는 티저만, 운영 화면이 다르면 대체 캡션

Day-0 관문 D1~D5(운영 공개, 동의 문구 수정, 실기기 검증, AI 예산, 처리방침 게시)를 **모두 통과한 뒤에만** 본편을 올리고 DM 자동 응답·링크 스티커를 연다(05 문서 0절). D5는 기한이 12/3이다. 그 전에는 `-teaser` 판과 각 게시 시트의 티저 캡션을 쓴다. 소프트 런칭도 D5 통과 뒤로 미룬다. R4는 12/17까지 관문을 통과하지 못하면 올리지 않는다.

제품 장면은 지금 결과 화면을 옮긴 근사치다(판정 패널, 판정 카드, 결론 카드 공유 이미지). 본편을 올리기 전에 운영 화면과 같은지 확인하고, 다르면 시트의 「대체 캡션」("화면은 예시이고 실제 카드 모양은 다를 수 있어요")을 쓴다.

## 명령

Node 20 이상이 필요하다. 처음 렌더할 때 Remotion이 Chrome Headless Shell(약 130MB)을 `node_modules/.remotion/`에 내려받는다.

```bash
cd gtm/feed
npm ci                              # 정확한 버전으로 설치(package-lock.json)
npm run render                      # 본편 9 + 티저 9 + R4 변형 2 + 커버 + 그리드 커버 → renders/
node scripts/render-all.mjs main    # 티저 빼고 본편만
node scripts/render-all.mjs r3      # slug 일부로 골라 렌더
npm run stills                      # 안전 영역 가이드를 켠 QA 스틸 → qa/
node scripts/qa-stills.mjs r2 0,120 # 특정 릴스·프레임만
PYTHONUTF8=1 python scripts/contact-sheet.py  # QA 스틸을 릴스별 한 장으로(qa/sheet-r1.png 등, Pillow 필요)
node scripts/render-all.mjs teaser  # 티저만 다시 만들기(git 제외 파일)
npm run studio                      # 브라우저 미리보기(Remotion Studio)
npm run typecheck
npm run check:terms                 # 예전 결과 화면 문구가 src/·posts/에 남았는지, 판정 유형이 서버 enum과 같은지 검사. 실패하면 render도 멈춤
npm run previews                    # 본편마다 GIF 미리보기(previews/)를 만들고 renders/README.md 갤러리를 다시 씀
```

`render`, `stills`, `studio`는 먼저 `npm run assets`를 돈다. 폰트를 `public/fonts/`에 복사하고 효과음을 `public/sfx/`에 합성한다. 둘 다 만들어지는 파일이라 git에 넣지 않는다.

카운트다운 변형은 `daysLeft`만 다른 컴포지션 `r4-countdown-d3`(12/21), `r4-countdown-dday`(12/24)로 두었고 `npm run render`에 함께 들어 있다. D-숫자는 마지막 심사일 12/24까지 남은 날이다(05 문서와 같음).

## 소리

- 효과음(쾅, 휙, 뽁, 넘김, 똑딱, 띵, 실패음, 두구두구, 삑)과 120BPM 배경 비트는 `scripts/make-sfx.mjs`가 코드로 합성한다. 외부 음원이 들어가지 않아 저작권·라이선스 문제가 없다.
- 장면 전환(휙)과 도장(쾅)은 박자에 맞췄다. 쾅과 킥에는 150~400Hz 몸통과 2~4kHz 딸깍을 넣어 폰 스피커에서도 들린다.
- 렌더 뒤 `scripts/render-all.mjs`가 ffmpeg loudnorm 2패스로 소리를 약 -16 LUFS에 맞추고, 결과 RMS·피크를 출력한다. AAC 인코딩이 피크를 1dB쯤 올려서 2차 묶음부터 loudnorm의 true peak 목표를 -3dB로 낮췄다. 결과는 약 -16.7 LUFS, true peak -2dB 안팎이다(1차 R1~R4는 예전 설정이라 true peak가 -1.1dB 안팎이다).
- 업로드할 때 소리를 더 얹는다면 **상업 이용이 허용된 음원(Meta 사운드 컬렉션 등)만** 쓴다. 비즈니스 계정은 인기 상업 음원을 쓸 수 없다.

## 카드 문구와 숫자

- 화면에는 지금 제품에 있는 문구만 쓴다. 판정 패널: "2026 산타컷 판정", 점수 알약, "착한 아이"/"나쁜 아이", "결론 카드 공유하기 ↗", 선물 판정("선물 받을 수 있어요"/"올해 선물은 없어요"), 전체 등수, 선물 순서("N번째로 받아요"/"해당 없음"), 선물 도착 예정(착한 아이만, 분 단위). 판정서: "SANTA CUT / 2026 산타 판정서", "선물 명단 등재"/"석탄 배송 확정", 유형, 산타 점수, 받을 선물(나쁜 아이는 받을 것 "석탄 한 덩이"), "너도 산타 판정 받아 봐 · santacut.me". 판정 카드 꼬리말은 "SANTA CUT · 착한 아이·나쁜 아이 심판 2026"이다.
- **등수는 늘 보인다**(제품 조건). 표기는 참가자 순위만 담은 `참가자 1,284명 중 N등`이고, 방 순위나 상위 비율은 쓰지 않는다. 모든 인물의 숫자는 참가자 1,284명짜리 순위 계산 하나에서 나온 것처럼 `src/data.ts`에 모아 맞췄다. 점수가 높을수록 등수가 앞선다. 선물 순서는 등수와 같은 순서로 매기고(착한 아이만), 도착 시각은 순서가 빠를수록 이르다.
- 컷은 65점이다(65 이상은 착한 아이·선물, 그 아래는 나쁜 아이·석탄). 받을 선물은 서버 `GiftName` 규칙에 따라 유형별 선물에 꾸밈말(85점 이상 "황금", 75점 이상 "반짝이는")을 붙인다.

| 인물 | 점수 | 판정 | 유형 | 전체 등수 | 선물 순서 | 선물 도착 예정 | 나오는 곳 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 칼답 요정(유형 대표) | 93.60 | 착한 아이 | 칼답 요정 | 3등 | 3번째 | 12월 25일 새벽 1:01 | R6 |
| 도토리 | 82.10 | 착한 아이 | 단톡방 확성기 | 41등 | 41번째 | 12월 25일 새벽 1:11 | R2, R3 |
| 총대 메는 애(유형 대표) | 81.40 | 착한 아이 | 총대 메는 애 | 47등 | 47번째 | 12월 25일 새벽 1:12 | R6 |
| 나(R1 화자) | 72.40 | 착한 아이 | 총대 메는 애 | 311등 | 311번째 | 12월 25일 새벽 2:24 | R1, R4, R5, R9 |
| 무난한 모범생(유형 대표) | 70.20 | 착한 아이 | 무난한 모범생 | 402등 | 402번째 | 12월 25일 새벽 2:49 | R6 |
| 단톡방 확성기(유형 대표) | 67.80 | 착한 아이 | 단톡방 확성기 | 540등 | 540번째 | 12월 25일 새벽 3:26 | R6 |
| 땅콩 | 65.10 | 착한 아이 | 무난한 모범생 | 618등 | 618번째 | 12월 25일 새벽 3:47 | R8 |
| 나(R8 화자) | 64.10 | 나쁜 아이 | 새벽 감성 올빼미 | 652등 | 해당 없음 | 없음 | R8 |
| 호두 | 63.90 | 나쁜 아이 | 총대 메는 애 | 660등 | 해당 없음 | 없음 | R3 |
| 새벽 감성 올빼미(유형 대표) | 61.20 | 나쁜 아이 | 새벽 감성 올빼미 | 760등 | 해당 없음 | 없음 | R6 |
| 감자 | 58.20 | 나쁜 아이 | 칼답 요정 | 851등 | 해당 없음 | 없음 | R3 |
| 물음표 살포기(유형 대표) | 57.40 | 나쁜 아이 | 물음표 살포기 | 880등 | 해당 없음 | 없음 | R6 |
| 민트 | 52.70 | 나쁜 아이 | 물음표 살포기 | 1,019등 | 해당 없음 | 없음 | R3 |
| 눈팅 장인(유형 대표) | 51.30 | 나쁜 아이 | 눈팅 장인 | 1,044등 | 해당 없음 | 없음 | R6 |
| 귤 | 47.80 | 나쁜 아이 | 새벽 감성 올빼미 | 1,127등 | 해당 없음 | 없음 | R3, R7 |
| 나(R2·R3 화자) | 41.30 | 나쁜 아이 | 눈팅 장인 | 1,203등 | 해당 없음 | 없음 | R2, R3 |

- 유형 이름과 산타 한 줄은 `JudgmentType.kt`에 고정된 문구다(착한 아이는 착한 줄, 나쁜 아이는 매운맛 나쁜 줄). 착한 짓·나쁜 짓 카드의 큰 숫자는 "약속 제안 19번", "하루 넘긴 답장 23번"처럼 행동과 횟수로 쓰고, 따옴표 친 낱말 횟수 칩이나 비교 문구는 쓰지 않는다. 입버릇 카드와 퀴즈 카드는 제품 명세에서 빠졌으니 다시 넣지 않는다.
- 판정 카드 색은 제품 `result-polish.css`를 따른다. 착한 짓 카드와 다른 카드는 크림 `#fffaf0`이고, 착한 짓 알약은 빨간 바탕이다(`.flow-recap-side.is-nice`). 나쁜 짓 카드는 검은 바탕 `#161514`, 글자 `#f6f3ea`, 아래 띠 `#0b0b0a`, 큰 숫자 `#ff7a6e`, 한 줄 `#e9e6df`다. 말풍선은 흰 바탕에 먹색 글자이고 그림자가 없다. 나쁜 짓 알약은 흰 테두리·흰 글자에 -4도 기울인다(`.is-naughty`). 석탄 판정 카드는 `#2a2927`이다.
- 덱 순서를 보여 주는 장면은 착한 짓 1·2위 → 나쁜 짓 1·2위 → 산타의 판정 순서를 지킨다. 휴대폰 속 카드는 `Phone`의 `swipes` 프레임에 손가락이 톡 누르면 바로 바뀐다(미끄러지는 넘김은 제품에 없다). 장면 사이 편집 전환은 그대로 쓴다.
- `npm run check:terms`(`scripts/check-terms.mjs`)는 예전 문구(6구간 이름, 예전 도장, 구간 문구, `전국 N등`, `상위 N%`, 입버릇·따옴표 낱말 칩, 예전 R6 별명, 프론트 테스트 픽스처에만 있는 유형 이름)가 `src/`나 `posts/`에 있으면 줄 번호와 함께 출력하고 종료 코드 1로 끝난다. `src/data.ts`의 유형 7개(이름·선물·한 줄)가 `JudgmentType.kt`와 다를 때도 실패한다. `npm run render`는 이 검사를 먼저 돌리고, 실패하면 렌더하지 않는다.

## 브랜드 소스

| 항목 | 값 | 출처 |
| --- | --- | --- |
| 색 | 흰 `#ffffff`, 먹색 `#242424`, 빨강 `#d9362b`, 면 `#f5f5f3` | `frontend/src/app/toon.css`, `docs/design/visual-direction.md` |
| 제목 폰트 | Gaegu Bold(SIL OFL 1.1) | `frontend/public/fonts/Gaegu-Bold.ttf` |
| 본문 폰트 | Pretendard(SIL OFL 1.1) | npm `pretendard@1.3.9` |
| 로고 | `산타컷✳` 워드마크 | `frontend/src/app/page.tsx`의 `toon-logo` |
| 일러스트 | 굴뚝에 낀 산타 | `frontend/src/components/stuck-santa.tsx`를 `src/components.tsx`의 `Santa`로 옮김 |
| 결과 화면 판정 패널 | 휴대폰 첫 화면, 릴스 장면의 판정 패널(`GiftVerdict`, `VerdictCard`) | `frontend/src/components/flow/result-extras.tsx`의 `GiftVerdict`와 `result-polish.css`의 `.flow-gift-verdict*`를 `src/ProductScreen.tsx`로 옮김. 데이터는 예시 |
| 판정 카드 | 휴대폰을 톡 누른 다음 화면(`JudgmentPage`) | `frontend/src/components/flow/judgment-cards.tsx`의 `JudgmentFace`와 `.flow-judge-*`. 카드 순서·필드는 `docs/design/recap-judgment-deck.md` |
| 결론 카드 공유 이미지 | 9:16 판정서(`ConclusionPoster`) | `result-extras.tsx`의 `ConclusionPoster`와 `.flow-conclusion-poster*` |
| 판정 유형 | 유형 이름·선물·한 줄 | `backend/.../domain/roast/model/JudgmentType.kt`, 선물 꾸밈말은 `GiftName.kt`. `src/data.ts`에 옮겨 두고 `check:terms`가 대조 |

## 제작 규칙

- **안전 영역**: 위 220px, 아래 380px, 아래쪽 오른편 버튼 줄(폭 150px)에는 글자를 두지 않는다. 로고는 그리드 4:5 미리보기 영역(y 285~1635) 안의 아래쪽 브랜드 띠(y 1432~1520)에 둔다. 기준값은 `src/brand.ts`의 `SAFE`다. `npm run stills` 스틸에는 이 영역이 파랑·분홍·초록 점선으로 칠해져 나온다.
- **첫 1.5초**: 단어가 하나씩 박히는 키네틱 자막, 펀치 인, 흔들림으로 시작한다. 0프레임에도 첫 단어가 보인다. 첫 장면 배경과 소품은 편마다 다르다(R1 빨강·산타, R2 먹색·석탄, R3 연분홍·이름표, R4 흰색·알람 시계, R5 겨자색·착한 짓 나쁜 짓 장부, R6 초록·유형 이름표, R7 남색·숫자 212, R8 빨강·석탄색 사선, R9 연회색·배송 조회 띠). 그리드에 나란히 놓여도 구분된다.
- **장면 전환**: `@remotion/transitions`로 10프레임씩 겹쳐 빈 프레임이 없다.
- **대화·결과는 전부 가짜다**: 닉네임(감자, 도토리, 민트, 호두, 귤)과 메시지, 점수는 지어낸 것이다. 결과 카드와 화면에 `예시`를 붙이고, 말풍선 속 이름 자리는 `○○`로 가린다.
- **메신저 UI를 흉내 내지 않는다**: 회색·먹색 말풍선만 쓰고, 카카오톡·인스타그램 로고나 고유 화면 요소는 넣지 않는다.
- **문구 점검**: `gtm/agents/marketing-creative-copy.md` 체크리스트를 따랐다. 보는 사람의 대화를 읽었다고 암시하는 2인칭 문구는 쓰지 않고, 훅은 1인칭("우리 단톡방")으로 쓴다. 캡션마다 07 문서의 상대 메시지 배려 문구를 넣는다.

## 그리드 커버

`renders/grid-cover-1080x1350.png`는 프로필 첫 줄에 고정할 4:5 정지 게시물이다. 캡션은 R1 게시 시트의 캡션을 줄여 쓰고(D1~D5 전이면 티저 캡션), 이미지에 "재미용 · 12/25 0시 마감"이 들어 있다.

## 저장소 용량

`renders/`에서 git에 올라가는 파일은 30MB 이하로 유지한다. 그래서 티저 MP4와 티저 커버는 `.gitignore`로 빼고, 본편·커버·그리드 커버만 올린다. R1~R9와 R4 변형은 CRF 25로 인코딩한다(`scripts/shared.mjs`의 `crf`). 2026-12-18 기준 합계는 약 25.7MiB(26.9MB)이고, 그중 춤 릴스 R10·R11(CRF 25)이 약 5.1MB다. 새 릴스를 더할 때도 `git ls-files gtm/feed/renders | xargs du -ch`로 합계를 확인한다. GitHub 갤러리용 GIF 미리보기(`previews/`, 216px·6fps·소리 없음)는 한 편에 0.4~0.6MB, 모두 약 5MB이고 이 한도와 따로 센다. 렌더를 바꾸면 `npm run previews`로 함께 다시 만든다.

## 파일 구성

```
src/brand.ts               색·폰트·안전 영역
src/components.tsx         키네틱 자막, 흔들림, 브랜드 띠, 도장, 말풍선, 칩, 결과 카드, 산타, 엔드 카드, 효과음
src/data.ts                예시 인물(점수·유형·등수·선물 순서·도착)과 판정 유형 표
src/ProductScreen.tsx      판정 패널·판정 카드·결론 카드 공유 이미지·휴대폰 틀
src/reels/*.tsx            릴스 9편(본편·티저 겸용)
src/GridCover.tsx          그리드 커버
scripts/make-sfx.mjs       효과음·배경 비트 합성
scripts/render-all.mjs     MP4·커버 렌더
scripts/check-terms.mjs    예전 문구·판정 유형 검사
scripts/make-previews.mjs  GitHub 갤러리용 GIF 미리보기와 renders/README.md
previews/*.gif             GIF 미리보기
scripts/qa-stills.mjs      QA 스틸
scripts/contact-sheet.py   QA 접촉 시트
posts/*.md                 게시 시트(캡션, 해시태그, 자막 대본, 게시 시각, 링크 계획)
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
