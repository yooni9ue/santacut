# 산타컷 피드 릴스(Remotion)

인스타그램 브랜드 계정에 올릴 릴스 10편(1차 R1~R4, 2차 R5~R9, 3차 R12)과 각 편의 티저, 그리드 커버를 코드로 만든다. 장면, 자막, 숫자, 효과음은 모두 이 폴더에 있고, 같은 명령으로 언제든 다시 렌더할 수 있다. 기획 근거는 `gtm/02-instagram-playbook.md` 7절 아이디어 목록과 `gtm/05-december-calendar.md`다.

## 결과물

**영상은 [renders/ 갤러리](renders/README.md)에서 미리보기(GIF)로 바로 볼 수 있다.** GitHub은 저장소 안 MP4를 페이지에서 재생하지 않아서, 갤러리의 그림이나 「MP4 받기」를 누르면 원본을 내려받는다.

| slug | 길이 | 기둥·아이디어 | 게시(캘린더) | 게시 시트 |
| --- | --- | --- | --- | --- |
| `r1-santa-read-groupchat` | 20초 | P1 리빌 · #1 | 12/3(목) 공개 런칭 | [posts/r1-santa-read-groupchat.md](posts/r1-santa-read-groupchat.md) |
| `r2-coal-vs-gift` | 20초 | P1·P2 · #2 | 12/4(금) 탈락 유머 | [posts/r2-coal-vs-gift.md](posts/r2-coal-vs-gift.md) |
| `r3-summon-friends` | 17.3초 | P2 단톡방 루프 · #5 | 12/10(목) | [posts/r3-summon-friends.md](posts/r3-summon-friends.md) |
| `r4-countdown-d7` | 16.7초 | P5 카운트다운 · #15 | 12/17(목) D-7 (변형 `r4-countdown-d3` 12/21, `r4-countdown-dday` 12/24) | [posts/r4-countdown-d7.md](posts/r4-countdown-d7.md) |
| `r5-habit-top3` | 19.3초 | P1 리빌 · #7 응용 | 12/6(일) 12:00 | [posts/r5-habit-top3.md](posts/r5-habit-top3.md) |
| `r6-group-types` | 21.7초 | P2 리액션 · #14 응용(산타 판정 유형 7종) | 12/18(금) 21:00(12/8 판을 다시 만듦) | [posts/r6-group-types.md](posts/r6-group-types.md) |
| `r7-thanks-counter` | 18초 | P1 리빌 · #12 응용(R2의 짝) | 12/13(일) 12:00 | [posts/r7-thanks-counter.md](posts/r7-thanks-counter.md) |
| `r8-one-point` | 17.9초 | P2 탈락 리액션 · #4·#8 응용 | 12/15(화) 21:00 | [posts/r8-one-point.md](posts/r8-one-point.md) |
| `r9-santa-delivery` | 15초 | P5 마감 · #3 응용 | 12/24(목) 18:00(관문 통과 때만) | [posts/r9-santa-delivery.md](posts/r9-santa-delivery.md) |
| `r12-share-link` | 17초 | P2 단톡방 루프 · 결과 링크 공유 | 12/23(수) 21:00(관문 통과 때만) | [posts/r12-share-link.md](posts/r12-share-link.md) |
| `grid-cover` | 정지 1080×1350 | 프로필 고정 게시물 | 12/3 | 아래 「그리드 커버」 |

- `renders/<slug>.mp4`: 본편. 1080×1920, 30fps, H.264(yuv420p, BT.709), CRF 20(R5~R9·R12는 용량 때문에 CRF 23), 소리 AAC 128k(직접 합성한 효과음과 배경 비트, loudnorm으로 약 -16 LUFS, 아래 「소리」 참고)
- `renders/<slug>-teaser.mp4`: 티저. 본편과 같고 엔드 카드와 아래쪽 띠만 다르다. DM·링크 안내 없이 "12월, 산타가 단톡방 심사하러 옴"만 나온다. **git에는 넣지 않는다**(저장소 용량). 필요하면 `node scripts/render-all.mjs <slug>`로 본편과 함께 로컬에 다시 만든다
- `renders/<slug>-cover.png`: 릴스 커버(훅 자막이 다 박힌 1.3초 지점). 티저 커버 `-teaser-cover.png`도 렌더 때 함께 나오지만 git에는 넣지 않는다
- `renders/grid-cover-1080x1350.png`: 프로필 그리드용 4:5 정지 이미지

## 관문: D1~D5 통과 전에는 티저만, 결과 화면이 다르면 대체 캡션

Day-0 관문 D1~D5(운영 공개, 동의 문구 수정, 실기기 검증, AI 예산, 처리방침 게시)를 **모두 통과한 뒤에만** 본편을 올리고 DM 자동 응답·링크 스티커를 연다(05 문서 0절). D5는 기한이 12/3이다. 그 전에는 `-teaser` 판과 각 게시 시트의 티저 캡션을 쓴다. 소프트 런칭도 D5 통과 뒤로 미룬다. R4는 12/17까지 관문을 통과하지 못하면 올리지 않는다.

결과 장면은 2026-12-16에 지금 결과 화면을 본떠 다시 만들었다. 덱 위 선물 판정 패널(착한 아이·나쁜 아이, 선물 판정, 전체 등수, 선물 순서, 도착 예정)과 심판 덱(`deck_version` 3) 카드(판정, 착한 짓·나쁜 짓 1·2위, 점수 계산서, 최종 선고)를 Noto Sans KR로 그린다. 공유 페이지(`/s/{token}`)는 결과 화면과 같은 모양이라 R12에서 그대로 보여 준다. 올해의 장면·판결표 카드는 상대 말이나 방 사람 판정이 나올 수 있어 영상에 쓰지 않는다. 본편을 올리기 전에 운영 화면이 영상과 같은지 보고, 달라 보이면 시트의 「대체 캡션」("화면은 예시이고 실제 카드 모양은 다를 수 있어요")을 쓴다.

## 명령

Node 20 이상이 필요하다. 처음 렌더할 때 Remotion이 Chrome Headless Shell(약 130MB)을 `node_modules/.remotion/`에 내려받는다.

```bash
cd gtm/feed
npm ci                              # 정확한 버전으로 설치(package-lock.json)
npm run render                      # 본편 10 + 티저 10 + R4 변형 2 + 커버 + 그리드 커버 → renders/
node scripts/render-all.mjs main    # 티저 빼고 본편만
node scripts/render-all.mjs r3      # slug 일부로 골라 렌더
npm run stills                      # 안전 영역 가이드를 켠 QA 스틸 → qa/
node scripts/qa-stills.mjs r2 0,120 # 특정 릴스·프레임만
python scripts/contact-sheet.py     # QA 스틸을 릴스별 한 장으로(qa/sheet-r1.png 등, Pillow 필요)
node scripts/render-all.mjs teaser  # 티저만 다시 만들기(git 제외 파일)
npm run studio                      # 브라우저 미리보기(Remotion Studio)
npm run typecheck
npm run check:chips                 # 칩 글자를 서버 규칙과 대조(화면·게시 시트). 실패하면 render도 멈춤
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

- 결과 장면 글자는 실제 제품 값만 쓴다. 판정 패널 문구(`선물 받을 수 있어요`·`올해 선물은 없어요`·`N번째로 받아요`·`해당 없음`)는 `frontend/src/components/flow/result-extras.tsx`, 카드 문구(딱지 `선물 명단 등재`·`석탄 배송 확정`, `선물 컷 65 · +7.40`, 점수 계산서 가중치, 최종 선고)는 `judgment-cards.tsx`, 유형 이름·한 줄·선물 이름은 `backend/.../JudgmentType.kt`, 공유 문구(`share_text`)는 서버 값에서 가져왔다. 화면 모양은 `docs/design/recap-judgment-deck.md`를 따른다.
- **순위는 결과 장면마다 늘 보인다**(제품 조건). 형식은 `참가자 N명 중 N등`이고, 판정 카드 아래 줄은 `참가자 N명 중 N등 · 방 N명 중 말풍선 N등`이다. 지금 화면에는 상위 몇 %와 "전국"이 없다. 모든 숫자는 참가자 400명인 순위 계산 하나에서 나온 값처럼 서로 맞춘다.

| 인물 | 점수 | 판정 · 유형 | 순위(참가자 400명 중) | 나오는 곳 |
| --- | --- | --- | --- | --- |
| (이름 없음) | 72.40 | 착한 아이 · 칼답 요정 | 97등 | R1, R4, R5, R6 |
| 도토리 | 82.10 | 착한 아이 · 총대 메는 애 | 12등 | R2, R3, R6, R9, R12 |
| 땅콩 | 65.10 | 착한 아이 · 무난한 모범생 | 133등 | R6, R8 |
| 나(R8 화자) | 64.10 | 나쁜 아이 | 140등 | R8 |
| 호두 | 63.90 | 나쁜 아이 · 무난한 모범생 | 141등 | R3 |
| 감자 | 58.20 | 나쁜 아이 · 눈팅 장인 | 203등 | R3, R6 |
| 민트 | 52.70 | 나쁜 아이 · 새벽 감성 올빼미 | 268등 | R3, R6 |
| 귤 | 47.80 | 나쁜 아이 · 단톡방 확성기 | 330등 | R3, R6, R7 |
| 나 | 41.30 | 나쁜 아이 · 물음표 살포기 | 352등 | R2, R3, R4, R6 |

- 점수 계산서(R2)는 항목 점수 × 가중치(공감 30·응원 25·존중 25·협력 20)의 합이 총점과 정확히 맞게 잡았다(11.40+11.25+10.50+8.15=41.30).
- R5·R7 칩 글자는 `node scripts/chips.mjs`가 서버 규칙(`MetricSpec.chipFormat`, 기준 분포 `backend/.../dossier/metrics.json`)으로 계산한다. 이 스크립트는 `src/reels/*.tsx`와 게시 시트에 같은 글자가 있는지도 검사하고, 다르면 종료 코드 1을 낸다. 지금 쓰는 칩: `새벽 출몰률 18%`, `'ㅇㅇ' 61번`, `ㅋ 밀도 한 번에 2.1개`, `'고마워' 0번`. 심판 덱은 방 밖과 견주지 않아 칩 아래 비교 문구(`남들의 3배`, `상위 6%급` 등)를 2026-12-16에 뺐다. R7의 `말풍선 2,318개 중 0번`만 릴스 설명용으로 남겼다.
- 딱지는 판정에 따라 둘뿐이다. 착한 아이는 `선물 명단 등재`, 나쁜 아이는 `석탄 배송 확정`.

## 브랜드 소스

| 항목 | 값 | 출처 |
| --- | --- | --- |
| 색 | 흰 `#ffffff`, 먹색 `#242424`, 빨강 `#d9362b`, 면 `#f5f5f3` | `frontend/src/app/toon.css`, `docs/design/visual-direction.md` |
| 제목 폰트 | Gaegu Bold(SIL OFL 1.1) | `frontend/public/fonts/Gaegu-Bold.ttf` |
| 본문 폰트 | Pretendard(SIL OFL 1.1), 결과 장면은 Noto Sans KR Variable(SIL OFL 1.1) | npm `pretendard@1.3.9`, `frontend/public/fonts/NotoSansKR-Variable.woff2` |
| 로고 | `산타컷✳` 워드마크 | `frontend/src/app/page.tsx`의 `toon-logo` |
| 일러스트 | 굴뚝에 낀 산타 | `frontend/src/components/stuck-santa.tsx`를 `src/components.tsx`의 `Santa`로 옮김 |
| 결과 화면 | 선물 판정 패널, 심판 덱 카드, 공유 페이지 | `frontend/src/components/flow/result-extras.tsx`(GiftVerdict), `judgment-cards.tsx`, `shared-deck.tsx`, `result-link-share.tsx`를 `src/JudgmentUI.tsx`로 옮김. 데이터는 예시 |

## 제작 규칙

- **안전 영역**: 위 220px, 아래 380px, 아래쪽 오른편 버튼 줄(폭 150px)에는 글자를 두지 않는다. 로고는 그리드 4:5 미리보기 영역(y 285~1635) 안의 아래쪽 브랜드 띠(y 1432~1520)에 둔다. 기준값은 `src/brand.ts`의 `SAFE`다. `npm run stills` 스틸에는 이 영역이 파랑·분홍·초록 점선으로 칠해져 나온다.
- **첫 1.5초**: 단어가 하나씩 박히는 키네틱 자막, 펀치 인, 흔들림으로 시작한다. 0프레임에도 첫 단어가 보인다. 첫 장면 배경과 소품은 편마다 다르다(R1 빨강·산타, R2 먹색·석탄, R3 연분홍·이름표, R4 흰색·알람 시계, R5 겨자색·산타 메모, R6 초록·유형 이름표, R7 남색·숫자 0, R8 빨강·석탄색 사선, R9 연회색·배송 조회 띠, R12 하늘색·링크 칩). 그리드에 나란히 놓여도 구분된다.
- **장면 전환**: `@remotion/transitions`로 10프레임씩 겹쳐 빈 프레임이 없다.
- **대화·결과는 전부 가짜다**: 닉네임(감자, 도토리, 민트, 호두, 귤)과 메시지, 점수는 지어낸 것이다. 결과 카드와 화면에 `예시`를 붙이고, 말풍선 속 이름 자리는 `○○`로 가린다.
- **메신저 UI를 흉내 내지 않는다**: 회색·먹색 말풍선만 쓰고, 카카오톡·인스타그램 로고나 고유 화면 요소는 넣지 않는다.
- **문구 점검**: `gtm/agents/marketing-creative-copy.md` 체크리스트를 따랐다. 보는 사람의 대화를 읽었다고 암시하는 2인칭 문구는 쓰지 않고, 훅은 1인칭("우리 단톡방")으로 쓴다. 캡션마다 07 문서의 상대 메시지 배려 문구를 넣는다.

## 그리드 커버

`renders/grid-cover-1080x1350.png`는 프로필 첫 줄에 고정할 4:5 정지 게시물이다. 캡션은 R1 게시 시트의 캡션을 줄여 쓰고(D1~D5 전이면 티저 캡션), 이미지에 "재미용 · 12/25 0시 마감"이 들어 있다.

## 저장소 용량

`renders/`에서 git에 올라가는 파일은 30MB 이하로 유지한다. 그래서 티저 MP4와 티저 커버는 `.gitignore`로 빼고, 본편·커버·그리드 커버만 올린다. 2차 묶음(R5~R9)과 R12는 CRF 23으로 인코딩한다(`scripts/shared.mjs`의 `crf`). 2026-12-16 기준 R1~R9·R12와 커버 합계는 약 30.2MB로 한도를 조금 넘고, R10·R11 무음 원본(약 10.4MB)을 더하면 약 40.6MB다. 새 릴스를 더할 때도 `git ls-files gtm/feed/renders | xargs du -ch`로 합계를 확인한다. GitHub 갤러리용 GIF 미리보기(`previews/`, 216px·6fps·소리 없음)는 한 편에 0.4~0.6MB, 모두 약 5MB이고 이 한도와 따로 센다. 렌더를 바꾸면 `npm run previews`로 함께 다시 만든다.

## 파일 구성

```
src/brand.ts               색·폰트·안전 영역
src/components.tsx         키네틱 자막, 흔들림, 브랜드 띠, 도장, 말풍선, 칩, 산타, 엔드 카드, 효과음
src/JudgmentUI.tsx         선물 판정 패널, 심판 덱 카드, 딱지, 휴대폰 틀(지금 결과 화면 모양)
src/reels/*.tsx            릴스 10편(본편·티저 겸용)
src/GridCover.tsx          그리드 커버
scripts/make-sfx.mjs       효과음·배경 비트 합성
scripts/render-all.mjs     MP4·커버 렌더
scripts/chips.mjs          칩 글자 계산과 검사(서버 규칙)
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
