# 프론트엔드 API 연동 가이드

> 프론트 팀의 할 일 목록(우선순위·기한·관련 관문)은 [프론트엔드 할 일](../frontend-todo.md)에 있다. 이 문서는 API 규칙의 기준으로 남고, 할 일 목록은 이 문서의 절을 링크한다.

산타컷 백엔드 API를 화면에서 부를 때 알아야 할 흐름을 정리한 문서다. 요청·응답 필드의 정확한 정의는 OpenAPI(Swagger)가 기준이고, 이 문서는 호출 순서와 규칙을 설명한다. 이 문서의 엔드포인트와 필드는 2026-11-17 dev 서버의 `/v3/api-docs`와 맞췄다.

이 문서의 항목에는 아래 표시 중 하나를 붙인다. 예정 항목을 이미 된 것처럼 붙이지 않는다.

| 표시 | 뜻 |
| --- | --- |
| **지금 동작함** | `develop`에 들어가 dev 서버에서 부를 수 있다. 코드와 대조했다 |
| **예정(서버 작업 전)** | 방향은 정했지만 서버 코드가 아직 없다. 응답 모양과 이름은 바뀔 수 있다 |
| **프론트 작업** | 서버 변경 없이 화면에서 만든다 |

PR #81(문구 v3)과 PR #82(사실 다양화, 새 지표, `slang.json`, 임시 프롬프트 v4)는 `develop`에 합쳐졌다.

## 프론트 반영 체크리스트 (백엔드 계약 요구사항)

> 항목의 진행 상태(끝냄·확인 필요)는 [프론트엔드 할 일](../frontend-todo.md)에서만 바꾼다. 아래 체크박스는 계약 요구사항 목록으로 두고, 상태 추적은 그 문서 하나로 한다.

백엔드 계약을 화면에 적용할 때의 요구사항이다. 아래 체크박스는 통합 검증 완료 표시가 아니다. 2026-11-18 현재 실제 연결·미반영 항목은 [화면별 구현 범위](../../frontend/docs/screens.md), [전체 점검 기록](../development/implementation-audit.md)에 구분한다.

표시가 없는 항목은 모두 지금 동작하는 API에 화면을 붙이는 프론트 작업이다.

- [x] **리캡이 다 만들어질 때까지 춤 화면 유지, 그 뒤 자동 이동**(프론트 작업, 2026-12-02 바뀜): `QUEUED`·`ANALYZING`·`RECAP` 동안에는 산타·루돌프 춤 화면에 머문다. `RANKING_PENDING`이나 `SUCCEEDED`를 받으면 리캡 덱이 이미 저장된 것이므로 `/result`로 자동 이동한다(`router.replace`). 순위가 아직이면 결과 화면의 리캡이 순위를 다시 부른다(6.0절).
- [ ] **API 주소**: Vercel Preview·Development에 `https://api-dev.santacut.me`, Production은 운영 서버를 켠 뒤 `https://api.santacut.me`(0절).
- [ ] **도메인 연결**: Vercel Settings → Domains에 `santacut.me`, `www.santacut.me`(main), `dev.santacut.me`(develop)를 추가한다. DNS는 백엔드가 Route 53에 걸어 두었다.
- [ ] **쿠키·CSRF**: 모든 `fetch`에 `credentials: 'include'`, SSE는 `{ withCredentials: true }`. 쓰기 요청 전 `GET /v1/csrf` 본문의 토큰을 `X-XSRF-TOKEN` 헤더로 보낸다. 쿠키는 다른 출처라 읽을 수 없다(2·3절).
- [ ] **분석 제출**: `Idempotency-Key` 헤더 필수. 업로드가 몰리면 `503 UPLOAD_BUSY`(`Retry-After` 10초)가 오니 같은 키로 잠시 뒤 다시 보낸다. 같은 IP에서 너무 많이 내면 `429 CLIENT_RATE_LIMITED`(`retry_at`, `Retry-After`)다(8·9절).
- [ ] **동의 문구**: 상대 메시지를 포함한 올해 대화가 Google Gemini로 전송되고 채점 뒤 삭제된다는 고지를 업로드 동의 화면에 넣는다. 리캡 비교를 위해 상대 메시지에서 센 개수(원문·이름 없음)를 보관한다는 한 줄도 함께 넣는다(2026-12-02, 6.1절, 법률 검토 필요).
- [ ] **분석 범위 표기**: 업로드 화면과 동의 문구의 분석 범위를 "최근 90일"에서 "올해 1월 1일부터"로 바꾼다. 상한 표기도 "최대 2,000개"에서 "본인 메시지 2,000개(상대 포함 6,000개)"로 함께 고친다. 이벤트 JSON 제출은 그대로 2,000개까지다(6·6.1절).
- [ ] **내 결과 화면** `GET /v1/me/result`: 새 필드 `archetype`, `dimension_scores`, `weakest_dimension`, `top_percent`(100명 미만이면 null), `archetype_share_percent`(30명 미만이면 null), `badges`, `quote`(null 가능), `low_confidence_dimensions`(근거 부족 항목에 "근거 적음" 표시). 정확한 도착 시각 `eta`는 본인 결과에만 있다(7절).
- [ ] **산타 조서 화면** `GET /v1/me/dossier`(2026-11-20 추가): 결과 화면을 `scenes` 배열 순서대로 한 장씩 넘기는 세로 스냅 스크롤로 그린다. 장면마다 저장(공유 카드) 버튼을 두되 `shareable`이 true인 장면에만 둔다. 카드에는 `shareable`이 true인 줄만 싣는다(삐 처리·하위 판정·느린 답장 줄은 화면에만). `404 DOSSIER_NOT_FOUND`(또는 결과의 `dossier_available`이 false)면 조서 대신, 시즌 마감 전(`stage`가 마감 전)이면 "대화를 다시 올리면 새 조서를 받는다"는 재업로드 안내를, 마감 뒤에는 "이 결과에는 조서가 없다"는 안내만 띄운다(마감 뒤에는 재업로드할 수 없다). `tone` 값은 화면 문구에만 쓰고 분석 이벤트·로그·에러 리포트에 싣지 않는다. 기존 점수·유형 화면은 "자세히 보기"로 접어 남긴다(7절 산타 조서).
- [x] **리캡 v9 덱 새 카드 그리기**(2026-11-27 바뀜, 프론트 작업) `GET /v1/me/recap`: 카드 종류가 `VERDICT`, `CUTLINE`, `REASON`, `CUT`, `KEEP`, `CONCLUSION`으로 바뀌었다. 선물 덱은 판정 → 산타컷 표 → 선물 받는 이유(1~3) → 점수 깎인 말(0~2) → 결론, 컷 아래 덱(`COAL`)은 판정 → 산타컷 표 → 점수 깎인 말(1~3) → 살아남은 말(1) → 결론이고 5~8장이다. 지난 `ROAST`·`LETTER`·`STORY`·`ARCHETYPE`·`DIMENSIONS` 카드와 `flip` 필드는 없어졌으니 그 화면을 지운다. 근거 카드의 `quote`가 `null`이면 말풍선 없이 `chip_text`를 크게 찍는다. 결론 카드가 공유 기본 이미지다([7절 리캡 카드 덱](#리캡-카드-덱-get-v1merecap)).
- [x] **"농담 빼고 보기" 토글 지우기**(2026-11-27 바뀜, 프론트 작업): `share_text_mild`, `stamp_mild`, `verdict_mild`가 응답에서 빠졌다. 담백 보기 토글과 그 분기를 화면·공유 미리보기에서 모두 지운다. 공유 문구는 `share_text` 하나다.
- [ ] **순위 대기 중 리캡 다시 부르기**(2026-11-27 바뀜, 2026-11-30 고침, 프론트 작업): 리캡 응답의 `ranking_pending`이 `true`면 `GET /v1/me/recap`을 몇 초 간격으로 다시 불러 `false`가 되면 상단 바를 채운다. 상단 바는 `rank_label`을 그대로 찍는다. `rank_label`은 모든 카드에 늘 있고(2026-12-02부터), 순위 반영 전에는 `"곧 나올 등수"`가 온다. 순위는 참가자 수와 상관없이 늘 오고 모든 카드에 `rank`가 있다. `top_percent`는 순위 계산 참가자가 100명보다 적으면 `null`이지만(2026-11-27 바뀜, 작은 방의 '상위 100%'가 꼴찌처럼 읽혀서다) 숨는 것은 비율뿐이고 순위는 `rank_label`(`참가자 4명 중 2등`)로 늘 보인다. 지금 프론트는 `ranking_pending`을 읽지 않고 `rank == null`로 대기를 판단한다([프론트엔드 할 일](../frontend-todo.md)).
- [x] **"순위 집계 전" 문구 지우기**(2026-11-27 바뀜, 프론트 작업): 참가자가 100명보다 적어 순위를 숨기던 때의 "순위 집계 전" 문구를 리캡 화면에서 지운다. 순위를 기다리는 몇 초 동안은 상단 바 자리를 비워 두거나 스켈레톤으로 둔다.
- [ ] **리캡이 없는 사용자에게 재업로드 안내**(프론트 작업, 지금 동작함 API 기준): `GET /v1/me/result`의 `recap_available`이 `false`이거나 `GET /v1/me/recap`이 `404 RECAP_NOT_FOUND`면 덱 대신 기존 결과 화면을 보여 준다. 시즌 마감(12월 25일 0시 KST) 전이면 "대화를 다시 올리면 팩폭 산타 카드를 받을 수 있다"는 재업로드 버튼을 함께 둔다. 마감 뒤에는 안내 없이 결과 화면만 둔다. 재업로드도 하루 3번 한도(9절)에 들어간다.
- [ ] **인스타 스토리 이미지 저장·공유**(프론트 작업): 화면에 그린 리캡 카드 DOM을 9:16(1080×1920) PNG로 떠서 Web Share API 파일 공유로 넘긴다. 파일 공유를 못 하면 이미지 내려받기로 대신한다. 서버는 이 이미지를 만들지 않는다(7절 [공유 방식 나누기](#공유-방식-나누기)).
- [ ] **카카오톡 공유 버튼**(프론트 작업): Kakao JS SDK로 붙인다. Kakao Developers에 앱을 등록하고 JavaScript 키와 사이트 도메인을 넣어야 한다. 공유할 링크는 `POST /v1/shares`가 돌려준 `url`이다(지금 동작함).
- [ ] **랭킹 화면** `GET /v1/rankings`: 행의 도착 정보는 `eta_date`(서울 날짜)를 쓴다. `eta`는 항상 null이다. 페이지 사이에 순위가 다시 계산되면 `409 RANKING_SNAPSHOT_CHANGED`가 오니 목록을 비우고 첫 페이지부터 다시 읽는다. 예전 숫자 cursor는 `400`이다(7절).
- [ ] **리캡 문구 v3**(2026-11-20 바뀜): 등급 이름·공유 문구가 등급별 6종으로 바뀌었다. 유형 이름 두 개(`WORKSHOP_ELF`, `RUDOLPH_DRIVER`)도 바뀌었다. 덱 구성은 2026-11-27 v9 덱 항목을 따른다.
- [ ] **순위 반영 대기와 리캡 먼저 보여 주기**(2026-11-20 바뀜): 서버가 작업 성공 직후 순위를 다시 계산하므로 `RANKING_PENDING`은 보통 1~2초, 작업이 몰리면 최대 약 6초 만에 `SUCCEEDED`로 바뀐다. `RANKING_PENDING`을 받으면 덱은 이미 저장돼 있으니 대기 화면에 머물지 말고 `/result`로 넘어가 `GET /v1/me/recap`으로 덱을 그리고(2026-12-02부터 심사 화면 안에서 미리 그리지 않는다), 순위는 위 "순위 대기 중 리캡 다시 부르기" 항목대로 채운다(6.0절, 7절 리캡 카드 덱의 전체 흐름).
- [ ] **근거 칩 글자**(2026-11-27 바뀜): 근거 카드 칩은 서버가 이름과 값을 이어 만든 `chip_text` 하나로 온다(예: `'고마워' 0번`). 그대로 찍는다. AI 글에 "티~원", "엄…" 같은 유행어가 덱 전체에서 세 개까지 들어올 수 있다.
- [ ] **컷 아래 덱 문구에서 석탄 빼기**(2026-12-02 바뀜, 프론트 작업) `GET /v1/me/recap`: 컷 아래 덱의 큰 글자 `verdict`가 `"나쁜 아이"`에서 `"내년 유망주"`로 바뀌었다. 컷 아래 세 등급의 `grade`·`stamp`·`band_detail`·`band_tag`·`share_text`·`friend_call`도 석탄·반품·읽씹 없는 말로 바뀌었다(표는 [7절 컷 아래 덱 문구](#컷-아래-덱-문구)). `skin` 값 `COAL`, `grade_code`, 점수·컷·순위 필드는 그대로다. 화면에 손으로 넣은 석탄·나쁜 아이 문구(배지 `COAL` 글자, "석탄은 택배로 감" 같은 대체 문구)를 지우고 서버 글자만 찍는다. `COAL` 스킨은 석탄색 대신 밤하늘 톤으로 다시 칠한다. 이미 저장한 공유 덱은 저장 당시 문구 그대로다. 할 일은 [프론트엔드 할 일](../frontend-todo.md)에 있다.
- [ ] **리캡 판정 카드 순위·도착 크게 보이기**(2026-11-29 추가, 프론트 작업) `GET /v1/me/recap`의 `VERDICT`: 새 필드 `rank_label`(예: `"전국 3등 · 상위 12%"`)을 큰 도장처럼 크게 찍고, 새 필드 `delivery_label`(예: `"12월 25일 새벽 2:24"`)로 날짜와 시각을 함께 `"12월 25일 새벽 2:24 굴뚝 도착"`처럼 찍는다. 지금 화면은 `formatKoreanDay`로 날짜만, 순위는 작은 상단 바에만 보여 준다. 운영자는 둘 다 크게 보이길 원한다. 컷 아래 덱은 `delivery_label`이 `null`이고 2026-12-02부터 서버 `delivery_note`를 그대로 찍는다(화면에서 대체 문구를 만들지 않는다). `stamp`(도장 문구)도 새로 온다(7절 [리캡 v11 새 필드 그리기](#리캡-v11-새-필드-그리기)).
- [x] ~~**산타컷 표 아래 순위 칩**~~(2026-11-29 추가, 2026-12-02 은퇴): `CUTLINE` 카드가 새 덱에서 빠져 할 일이 없다. 순위는 모든 카드 상단 바의 `rank_label`로 보인다.
- [ ] **근거 카드 칩 아래 비교 문구 `chip_note`**(2026-11-29 추가, 프론트 작업): `REASON`, `CUT`, `KEEP` 카드의 칩 바로 아래에 `chip_note`(예: `"상위 8%급"`, `"남들의 2.4배"`, `"내 최다 입버릇"`)를 작게 찍는다. `null`이면 그 줄을 비운다. 근거 `line`은 이제 50자까지 오는 두 문장(관찰. 펀치.)이라(2026-11-30 32자에서 45자로, 11차에 50자로 늘림) 폭 320px에서 세 줄까지 허용하거나 글자 크기를 줄여 말줄임 없이 들어가게 한다.
- [ ] **작은 모집단 순위 표시와 친구 소환 문구**(2026-11-30 추가, 프론트 작업): 순위 계산 참가자가 100명보다 적어 `top_percent`가 `null`이면 `rank_label`이 `"참가자 4명 중 2등"`처럼 온다(2026-11-30 9차: 둘이 나눈 대화에서도 참가자 사이 순위로 읽히게 `참가자`를 붙였다). 상단 바·순위 칩도 `전국 {rank}등`을 직접 만들지 말고 `rank_label`을 그대로 찍는다. `CONCLUSION`의 `friend_call`은 이제 판정과 대화 종류(여럿·둘)마다 참가자별로 다른 문구가 오므로 고정 문구로 비교하거나 바꿔 쓰지 않는다. 근거 `line`은 50자까지 와서 폭 320px에서 세 줄까지 허용하거나 글자 크기를 줄인다.
- [ ] **결론 카드 `final_line` 순위 포함**(2026-11-30 추가, 프론트 작업): `CONCLUSION`의 `final_line`에 서버가 순위를 넣어 보낸다(`"'빨리' 독촉 끝에 참가자 4명 중 4등 찍음."`). 순위는 `rank_label`과 같은 값이고, 순위 반영 전에는 `곧 나올 등수`가 들어간다. `ranking_pending`으로 다시 부를 때 `final_line`도 새로 찍고, 30자 안팎까지 두 줄을 허용한다([프론트엔드 할 일](../frontend-todo.md)).
- [ ] **결론 카드 산타의 한마디 `santa_memo`**(2026-11-29 추가, 프론트 작업): `CONCLUSION` 카드에 `santa_memo`(40자 이하, 늘 있음)를 손글씨 느낌의 "산타의 한마디" 메모로 찍는다. 결론 카드에도 순위를 크게 보인다. 순위 글은 그 카드의 `rank_label`을 그대로 찍는다(순위 반영 전에는 `"곧 나올 등수"`).
- [ ] **모든 카드의 `rank_label`**(2026-12-02 바뀜, 프론트 작업): `rank_label`이 이제 모든 카드(`NUMBERS`, `STAT`, `REASON`, `CUT`, `KEEP`, `PERSONA`, `VERDICT`, `CONCLUSION`)에 늘 온다. 값은 `"전국 3등 · 상위 12%"`, `"참가자 4명 중 2등"`, `"전국 3등"` 가운데 하나이고, 순위 반영 전(`ranking_pending: true`)에는 `null` 대신 `"곧 나올 등수"`다. 상단 바와 순위 칩은 각 카드의 `rank_label`을 그대로 찍고, `null` 분기와 스켈레톤 분기는 옛 응답 대비로만 남긴다. 순위는 늘 보인다(오너 규칙).
- [ ] **기록 카드 `STAT`**(2026-12-02 추가, 프론트 작업) `GET /v1/me/recap`: `NUMBERS` 뒤, 근거 카드 앞에 기록 카드가 최대 세 장 온다. `stat`(`TIME`, `HABIT`, `DAYS`, `STYLE`)이 달라도 필드 모양은 같아 컴포넌트 하나로 그린다. 모르는 `stat` 값도 같은 모양으로 그린다. 덱은 아홉 장(말풍선 300개 아래면 여덟 장)을 넘지 않아서 말수 적은 사용자는 기록 카드가 두 장까지다(7절 [`STAT` 기록 카드](#stat-기록-카드), [프론트엔드 할 일](../frontend-todo.md)).
- [ ] **리캡 2판 덱 모양**(2026-12-02 바뀜, 프론트 작업) `GET /v1/me/recap`: 덱이 "올해의 단톡 리캡" 순서로 바뀌었다. 숫자 → 기록(최대 3) → "산타 픽" 근거 카드(2) → 새 `PERSONA`(올해의 단톡 캐릭터) → `VERDICT`(뒤로 옮김, 미니 컷 표 포함) → `CONCLUSION`(요약 칸 `highlights` 포함)이고 4~9장이다. `CUTLINE` 카드는 더 오지 않는다(옛 공유 링크에만 남음). 근거 카드 키커는 서버 `kicker`를 그대로 찍고 `dim_tag`는 늘 `null`이다. 판정 큰 글자를 덱 첫 장으로 가정하지 않는다(7절 [리캡 2판 덱 모양](#리캡-2판-덱-모양), [프론트엔드 할 일](../frontend-todo.md)).
- [ ] **숫자 카드 방 비교·기록 카드 표기**(2026-12-02 13차 바뀜, 프론트 작업 없음·선택) `GET /v1/me/recap`: `NUMBERS`에 nullable `room_member_count`, `room_rank`, `room_share_percent`가 붙고 `comparison`이 같은 방과 견준 글(`"방 평균의 2.4배 · 5명 중 1위"`, `"대화의 58%가 내 말"`)이 된다. 기준 분포 비교 글은 `"남들의"` 대신 `"보통 사람의"`다. `STAT` `HABIT`의 입버릇은 본인이 실제로 가장 많이 친 꼴과 그 횟수(`"'고마워' 55번"`)다. 글은 그대로 찍으면 되고 새 필드는 쓰지 않아도 된다(7절 [`NUMBERS` 숫자 카드](#numbers-숫자-카드)).
- [ ] **숫자 카드 `NUMBERS`**(2026-12-02 추가, 프론트 작업) `GET /v1/me/recap`: 덱 맨 앞(`index` 0)에 `VERDICT`보다 먼저 숫자 카드가 온다. `teaser` 다음에 `big_value`를 터뜨리는 두 박자로 그리고 `comparison`·`streak_line`·`santa_aside`를 아래에 둔다. 조서 집계가 없는 옛 결과에는 이 카드가 없어 `VERDICT`가 `index` 0이다. 첫 카드를 `VERDICT`로 가정하지 않는다(7절 [`NUMBERS` 숫자 카드](#numbers-숫자-카드), [프론트엔드 할 일](../frontend-todo.md)).
- [ ] **짧은 말풍선 카드**(2026-11-30 추가, 프론트 작업): 13차(작가 프롬프트 18판)부터 '짧은 말풍선' 칩 카드의 `quote`가 두세 글자(`"3번"`, `"가지마"`)일 수 있다. 말풍선 최소 폭을 두고 한 줄로 찍는다([프론트엔드 할 일](../frontend-todo.md)).
- [ ] **지역 변경**: 24시간 2번, 시즌 5번까지. 넘으면 `429 REGION_CHANGE_LIMITED`(`retry_at` 있음) 또는 `REGION_CHANGE_SEASON_LIMIT`(없음)(5절).
- [ ] **공유 링크**(지금 동작함): `POST /v1/shares` 본문 `include_quote`(기본 false)로 본인 한마디를 카드에 넣을지 고른다. 이미 만든 링크가 있으면 같은 링크에 바뀐 값이 반영되니 켜기·끄기 토글로 만든다. 공유 카드에는 날짜만 보이고 상대 대화는 절대 나오지 않는다(7절 공유 카드 구성).
- [ ] **참가 등록 한도**: 같은 IP에서 1시간에 60번 넘게 등록하면 `429 CLIENT_RATE_LIMITED`다. `retry_at`으로 다시 시도할 시각을 보여 준다(9절).
- [ ] **큰 요청 본문**: 파일 업로드가 아닌 요청 본문이 2MB를 넘으면 `413 REQUEST_TOO_LARGE`다(8절).
- [ ] **관리 API 제외**: `/v1/admin/**`는 dev 전용 운영 도구다. `X-Admin-Token`이 있어야 하고 운영은 404다. dev OpenAPI에 보이더라도 화면과 타입 생성 대상에서 뺀다(4절).

## 0. 환경별 주소

| 환경 | 화면(Vercel) | API | 상태 |
| --- | --- | --- | --- |
| 로컬 | `http://localhost:3000` | `http://localhost:8080` | `backend/`에서 `./gradlew.bat bootRun`(JDK 25) |
| dev | `https://dev.santacut.me` | `https://api-dev.santacut.me` | `develop` 브랜치가 자동 배포된다 |
| 운영 | `https://santacut.me`, `https://www.santacut.me` | `https://api.santacut.me` | 아직 켜지 않았다 |

- Swagger UI: `https://api-dev.santacut.me/swagger-ui.html`(로컬은 `http://localhost:8080/swagger-ui.html`)
- OpenAPI JSON: `https://api-dev.santacut.me/v3/api-docs`. 타입 생성 도구 입력으로 쓴다.
- API는 HTTPS만 받는다. Caddy가 Let's Encrypt 인증서로 TLS를 끝내고, `http://` 요청은 `308`로 HTTPS로 넘긴다. 응답에는 HSTS(`Strict-Transport-Security: max-age=31536000`)가 붙는다.

## 1. 서비스 흐름

1. 닉네임과 지역(시·도 → 시·군·구)을 골라 참가 등록한다. 지역은 전국 시·도 16개와 그 아래 시·군·구 255개다.
2. 카카오톡·인스타그램 내보내기 원본 파일을 올리거나, 정규화한 이벤트 목록을 보내 분석을 요청한다.
3. 분석 진행 상황은 SSE로 받고, 끊기면(연결 오류, 스트림 상한, 5분 종료) 같은 작업의 상태 GET을 3초마다 폴링해 이어서 기다린다(2026-12-02 바뀜).
4. 내 점수·순위·선물 도착 예정 시각, 산타 유형·배지·항목 막대와 전체 랭킹을 본다. 2026-11-20부터는 같은 결과를 「팩폭 산타」 리캡 카드 덱(`GET /v1/me/recap`)과 산타 조서(`GET /v1/me/dossier`)로도 본다.
5. 결과 공유 링크를 만들거나 폐기한다.

점수와 도착 시각은 재미를 위한 시뮬레이션이다. 원본 내보내기 파일(카카오톡 TXT, 인스타그램 `message_1.json`)은 `POST /v1/analyses/files`로 그대로 올린다(§6.1).

## 2. 호출 경로와 CORS

### 권장: 같은 출처 프록시

프론트엔드는 Next.js `rewrites`(`frontend/next.config.ts`)로 아래 경로를 `BACKEND_ORIGIN`(dev는 `https://api-dev.santacut.me`)에 넘긴다. 브라우저는 화면과 같은 출처(`https://dev.santacut.me/v1/...`)를 부르므로 CORS도, 서드파티 쿠키 차단도 신경 쓸 일이 없다. 로컬에서는 `BACKEND_ORIGIN`을 비우면 `http://127.0.0.1:8080`으로 간다.

| 경로 | 용도 |
| --- | --- |
| `/v1/**` | API |
| `/s/**` | 공개 공유 페이지와 이미지 |
| `/swagger-ui/**`, `/swagger-ui.html`, `/v3/**` | API 문서 |

분석 제출에 쓰는 `Idempotency-Key` 헤더도 CORS 허용 헤더에 있어서 API 주소로 바로 보내도 된다. 그래도 서드파티 쿠키 차단을 피하려면 이 프록시를 쓰는 편이 낫다.

### API 주소로 바로 부를 때

- 서버는 `APP_CORS_ALLOWED_ORIGINS`에 적은 출처만 허용한다. 코드 기본값은 `https://www.santacut.me,https://santacut.me`다. dev 서버는 여기에 `https://dev.santacut.me`와 `http://localhost:3000`을 더해 둔다. 다른 출처(예: Vercel 미리보기 주소)에서 부르려면 백엔드에 그 출처를 넣어 달라고 한다. 허용하지 않은 출처의 사전 요청(preflight)은 `403`이다.
- 허용 메서드는 `GET`, `POST`, `PATCH`, `DELETE`이고, 허용 요청 헤더는 `Content-Type`, `X-XSRF-TOKEN`, `Last-Event-ID`, `Idempotency-Key`다. 응답 헤더 가운데 `Retry-After`를 읽을 수 있다. 사전 요청 결과는 3,600초 캐시된다.
- 모든 `fetch`에 `credentials: 'include'`를 넣는다. 빠뜨리면 세션 쿠키도 CSRF 쿠키도 가지 않아 `401`이나 `403`이 난다. `EventSource`는 `{ withCredentials: true }`로 연다.
- CSRF 쿠키(HTTPS인 dev·운영은 `__Host-XSRF-TOKEN`, 로컬 HTTP는 `XSRF-TOKEN`)는 API 호스트의 HttpOnly 쿠키라 화면의 `document.cookie`로는 읽을 수 없다. 토큰은 쿠키가 아니라 `GET /v1/csrf` 응답 본문에서 꺼낸다(§3).
- dev 서버는 쿠키를 `SameSite=None; Secure`로 내린다(`APP_SESSION_SECURE=true`, `APP_SESSION_SAME_SITE=None`). 그래서 `http://localhost:3000`에서 `https://api-dev.santacut.me`를 바로 불러도 쿠키가 실린다. 다만 브라우저가 서드파티 쿠키를 막으면(Safari 기본값, Chrome 시크릿 창 등) 쿠키가 빠져 `401`이나 `403`이 나므로, 이때는 프록시를 쓴다.
- 운영은 화면과 API가 같은 사이트(`santacut.me`)라 `SameSite=Lax`(기본값)로도 쿠키가 간다.

## 3. 인증과 CSRF

1. 페이지 로드 시 `GET /v1/me`를 호출한다. `200`이면 로그인 상태, `401`이면 미등록 상태다.
2. 쓰기 요청(`POST`, `PATCH`, `DELETE`) 직전에 `GET /v1/csrf`를 호출한다. 응답 `{ headerName, token }`의 `token`을 `headerName`(기본 `X-XSRF-TOKEN`) 헤더로 보낸다. 같은 응답이 CSRF 쿠키(`__Host-XSRF-TOKEN`, 로컬 HTTP는 `XSRF-TOKEN`)도 설정하므로 쿠키를 지우지 않는다. 화면은 쿠키 이름에 기대지 않는다.
3. `POST /v1/participants`로 등록하면 세션이 HttpOnly 쿠키로 설정된다. 쿠키 이름은 HTTPS로 띄운 dev·운영(`APP_SESSION_SECURE=true`)에서 `__Host-sc_session`, 로컬 HTTP(`APP_SESSION_SECURE=false`)에서 `sc_session`이다. 프론트엔드는 HttpOnly라 쿠키를 직접 읽지 않으므로 이름에 기대지 않는다. 세션은 30일간 유효하며 JSON 응답에는 세션 값이 없다.
4. 이후 요청은 쿠키가 자동으로 실려 인증된다. 세션이 없거나 만료되면 `401`이다.

## 4. API 목록

| 메서드 | 경로 | 인증 | CSRF | 설명 |
| --- | --- | --- | --- | --- |
| GET | `/v1/csrf` | - | - | CSRF 토큰 발급 |
| GET | `/v1/regions` | - | - | 지역 목록(`?parent=`로 하위 지역) |
| GET | `/v1/nicknames/availability` | - | - | 닉네임 가용성 확인 |
| POST | `/v1/participants` | - | 필요 | 참가 등록 (`201`) |
| GET | `/v1/me` | 필요 | - | 내 참가 정보 |
| PATCH | `/v1/me/region` | 필요 | 필요 | 내 지역 변경(시즌 마감 전) |
| DELETE | `/v1/me` | 필요 | 필요 | 내 데이터 삭제 (`204`) |
| POST | `/v1/analyses` | 필요 | 필요 | 이벤트 목록으로 분석 요청 (`202`) |
| POST | `/v1/analyses/files` | 필요 | 필요 | 원본 파일로 분석 요청 (`202`, multipart) |
| GET | `/v1/analyses/{id}` | 필요 | - | 분석 작업 진행 상태 |
| GET | `/v1/analyses/{id}/events` | 필요 | - | 분석 작업 진행 상황 스트림(SSE, `text/event-stream`) |
| GET | `/v1/me/analysis` | 필요 | - | 내 최근 분석 작업 상태 |
| GET | `/v1/me/result` | 필요 | - | 내 최신 점수·순위·도착 시각·확정 상태 |
| GET | `/v1/me/dossier` | 필요 | - | 내 결과의 「2026 산타 조서」 장면 목록 |
| GET | `/v1/me/recap` | 필요 | - | 내 최신 결과의 「팩폭 산타」 리캡 카드 덱(9:16 카드 목록) |
| GET | `/v1/rankings` | - | - | 랭킹 50명씩(cursor 페이지네이션) |
| POST | `/v1/shares` | 필요 | 필요 | 공유 링크 생성·재사용 |
| DELETE | `/v1/shares/{token}` | 필요 | 필요 | 공유 링크 폐기 (`204`) |
| GET | `/s/{token}` | - | - | 공개 공유 HTML 페이지 |
| GET | `/s/{token}/image.png` | - | - | 공개 공유 이미지(1200×630) |

`/v1/admin/prompts/**` 세 개는 dev 전용 운영 도구다. `X-Admin-Token` 헤더로만 열리고(없거나 틀리면 `401`), 운영 서버에는 없다(`404`). 화면은 부르지 않으며, dev OpenAPI로 타입을 만들 때도 뺀다.

## 5. 참가 등록

- 닉네임: 앞뒤 공백 제거 후 NFKC 정규화, 한글·영문·숫자·밑줄 2~16자. 대소문자 구분 없이 중복을 막는다(`409`).
- 입력을 멈추면 `GET /v1/nicknames/availability?nickname=`로 확인한다. 응답은 `{ available }`이다. 로그인은 필요 없다.
- 가용성 확인은 예약이 아니다. `available`이 `true`여도 등록 때 `NICKNAME_TAKEN`이 날 수 있다. 화면에 "예약됨"으로 쓰지 않는다.
- 형식이 틀리면 `400`(`INVALID_NICKNAME`), `nickname` 쿼리가 없으면 `400`(`INVALID_REQUEST`)이다.
- 지역은 두 단계로 고른다. `GET /v1/regions`로 시·도를 받고, `GET /v1/regions?parent={시·도 code}`로 그 아래 지역을 받는다.
- 각 지역은 `{ code, name, parent_code, selectable }`이다. 최상위 지역은 `parent_code`가 `null`이다.
- `regionCode`에는 `selectable`이 `true`인 `code`만 쓴다. 구가 없는 시·도는 그 자체로 `selectable`이 `true`다.
- 하위 지역이 있는 시·도나 없는 코드를 보내면 `400`(`UNSUPPORTED_REGION`)이다. 시·도를 바꾸면 하위 선택을 비운다.

### 지역 변경 `PATCH /v1/me/region`

- 본문은 `{ regionCode }`이다. 규칙은 등록과 같다(`selectable`인 코드만).
- 성공하면 `200`과 `GET /v1/me`와 같은 참가 정보를 준다. 순위와 도착 예정 시각은 서버가 몇 초 안에 다시 계산한다. 그동안 내 결과의 `eta`는 이전 지역 기준이다.
- 지금과 같은 지역을 보내면 아무것도 바꾸지 않고 `200`을 주며, 변경 횟수도 세지 않는다.
- 지역은 24시간에 2번, 한 시즌에 5번까지 바꿀 수 있다(서버 설정). 24시간 한도를 넘으면 `429`(`REGION_CHANGE_LIMITED`)이고 본문 `retry_at`과 `Retry-After` 헤더가 다시 바꿀 수 있는 시점이다. 시즌 한도를 넘으면 `429`(`REGION_CHANGE_SEASON_LIMIT`)이고 `retry_at`이 없다. 도착 예정 시각 차이로 다른 사람의 지역을 좁혀 가지 못하게 하려는 한도다.
- 시즌 마감(12월 25일 0시, 한국 시간) 뒤에는 `409`(`SEASON_FROZEN`)다. 마감 뒤에는 변경 버튼 대신 안내를 보여준다.
- 이미 만든 공유 링크는 만든 당시 결과를 그대로 보여준다.

### 내 데이터 삭제 `DELETE /v1/me`

- 지우기 전에 삭제 범위와 복구 불가를 확인받는다(기획 §5).
- 참가 정보, 세션, 분석 작업과 아직 남은 원본 파일, 평가, 순위 기록, 공유 링크가 모두 지워진다. 되돌릴 수 없다.
- 성공하면 `204`이고 세션 쿠키가 만료된다(`Max-Age=0`). 이후 `GET /v1/me`는 `401`이다. 완료 화면을 보여준다.
- 시즌 마감 전이면 남은 참가자로 순위를 다시 계산한다. 마감 뒤에는 다시 계산하지 않는다.
- 이미 저장되거나 전달된 공유 이미지는 회수할 수 없다. 화면에 회수된다고 쓰지 않는다.

## 6. 분석 요청과 상태 확인

`POST /v1/analyses` 요청 규칙:

- `Idempotency-Key` 헤더 필수: 영문·숫자·`_`·`-` 16~100자(아니면 `400` `INVALID_IDEMPOTENCY_KEY`, 헤더가 없으면 `400` `INVALID_REQUEST`). 같은 요청을 다시 보낼 때(네트워크 재시도)만 같은 키를 쓴다. 같은 키에 다른 본문을 보내면 `409`(`IDEMPOTENCY_CONFLICT`).
- 서버에 AI 모델이 설정되지 않았으면 `503`(`AI_NOT_CONFIGURED`)이다. 두 제출 API 모두 같다.
- 본문: `source`(`KAKAO` 또는 `INSTAGRAM`), `events` 20~2,000개. 각 이벤트는 `occurredAt`(ISO-8601 UTC)과 `text`(1~2,000자).
- 이벤트 수가 20개 미만이면 `INSUFFICIENT_EVENTS`, 2,000개 초과면 `TOO_MANY_EVENTS`(`400`).
- 전체 글자 수 20만 자 이하, 이벤트 시각은 올해 1월 1일 0시(한국 시각) 이후이고 현재보다 5분 넘게 미래가 아니어야 한다(`400`, `INVALID_EVENT_RANGE`).
- 한 사람당 24시간에 3번까지(`429`, `DAILY_USER_LIMIT`). 응답의 `retry_at`과 `Retry-After` 헤더가 다시 낼 수 있는 시점이다. 12월 25일 0시(한국 시간) 이후에는 시즌 마감(`409`).

응답 `202 { id, status }`의 `id`로 진행 단계를 따라간다. 초기 상태 GET 이후 SSE(§6.0)로 변경을 받는다. 끊기면 SSE를 닫고 같은 작업의 상태 GET을 3초마다 폴링한다. 폴링 요청이 실패해도 멈추지 않고 다음 간격에 다시 묻는다. 새 분석은 자동으로 제출하지 않는다. 202 응답의 `status`도 상태 조회와 같은 값을 쓴다.

작업은 리캡 덱(팩폭 작가·편집 호출, 검증, 실패 때 서버 대체 문장)을 평가와 같은 트랜잭션에 저장한 뒤에야 `RANKING_PENDING`이 된다. 그래서 `RANKING_PENDING`이나 `SUCCEEDED`를 받은 순간 `GET /v1/me/recap`은 완성된 덱을 돌려준다(2026-12-02 바뀜. 저장 순서는 전에도 같았고, 리캡을 만드는 시간이 `ANALYZING`에 들어 있었다).

| `status` | 화면 문구(기획 §4.7) | 다음 행동 |
| --- | --- | --- |
| `VALIDATING` | 파일 형식을 확인하고 있어요 | 계속 조회. 원본 파일 제출에서만 나온다 |
| `QUEUED` | 산타 심사를 기다리고 있어요 | 계속 조회 |
| `ANALYZING` | 산타가 기록을 읽고 있어요 | 계속 조회 |
| `RECAP` | 산타가 리캡 카드를 만드는 중 | 계속 조회(2026-12-02 새 값). 채점은 끝났고 팩폭 작가·편집 호출로 덱을 만드는 중이다. 보통 수십 초, 최대 약 3분(아래 최대 대기) |
| `RANKING_PENDING` | 리캡 완성, 결과로 가는 중 | 덱이 저장됐다. 조회를 멈추고 `/result`로 이동해 덱(`GET /v1/me/recap`)을 그린다. 순위는 보통 1~2초(몰리면 최대 약 6초) 뒤 나오며 결과 화면의 리캡이 다시 부른다 |
| `SUCCEEDED` | 리캡 완성, 결과로 가는 중 | 조회를 멈추고 `/result`로 이동 |
| `FAILED` | `error_code`로 구분 | 조회를 멈추고 실패 안내 |

- `FAILED`의 `error_code`: `INSUFFICIENT_EVIDENCE`(근거 부족), `EXPIRED`(24시간 대기 만료), `RETRY_EXHAUSTED`·`ANALYSIS_FAILED`(AI 오류), `SEASON_FROZEN`(시즌 마감).
- 원본 파일 제출에서만 나오는 `error_code`: `UNSUPPORTED_FILE_FORMAT`(형식 오류), `SPEAKER_NOT_IDENTIFIED`(본인 이름 없음), `INSUFFICIENT_EVENTS`(본인 메시지 20개 미만). `RETRY_EXHAUSTED`는 파일 검증을 세 번 넘게 시작했을 때도 나온다.
- 점수·순위는 상태 응답에 없다. 결과는 `GET /v1/me/result` 하나로 읽는다.
- 창을 닫아도 심사는 계속된다. 재방문하면 `GET /v1/me/analysis`로 가장 최근 작업 상태를 읽는다. 진행 중이면 심사 화면, `SUCCEEDED`면 결과 화면으로 보낸다. 낸 작업이 없으면 `404`(`NOT_FOUND`)다.
- 오래 걸려도 새 분석을 자동으로 만들지 않는다. 같은 `id`를 다시 조회한다. 화면 쪽 시간 제한도 두지 않는다. 서버가 아래 상한 안에서 반드시 끝내거나 대기열로 돌린다.
- 최대 대기(작업자가 잡은 뒤 한 번의 시도): Gemini 호출 하나의 상한은 60초(`santacut.ai.call-timeout`, 작가는 `santacut.ai.roast.call-timeout`)이고 SDK 재시도는 없다. 채점은 짧은 대화면 호출 한 묶음(약 60초 이내), 긴 대화는 첫 구간 뒤 4구간씩 동시에 불러 최대 8구간(상한 약 3분)이다. `RECAP`은 작가 호출 최대 3번(첫 호출 + 편집 + 고쳐 쓰기, `1 + max-rewrites`)이라 최대 약 3분이다. 작가가 실패하거나, 시간 상한에 걸리거나, 비용 가드에 막히면 서버 대체 문장 덱으로 채우고 작업을 끝낸다. 작업 리스는 모든 호출이 차례로 상한까지 걸린 경우로 잡는다(채점 8 × 60초 + 작가 3 × 60초 + 여유 60초 = 12분). 작업자가 죽으면 12분 뒤 다른 작업자가 다시 잡는다(시도 3번까지).
- 서버의 한 달 AI 비용 한도에 닿았거나, Gemini가 호출을 막았거나(선불 크레딧 소진 `429` 포함), 연달아 실패하면 작업자가 15분 쉬었다가 다시 잡는다. 이때 작업은 실패하지 않고 `QUEUED`에 머문다. 하루 비용 한도는 기본으로 없다. 24시간이 지나도록 못 잡으면 `EXPIRED`로 끝난다.
- 본인 메시지가 8개 또는 300자보다 적으면 AI를 부르지 않고 `INSUFFICIENT_EVIDENCE`로 끝난다. 이 밖의 근거 부족 실패는 본인 말이 거의 없어 어느 항목도 판단할 수 없을 때만 난다. 한두 항목만 근거가 약하면 실패하지 않고 그 항목을 사전값(중립 점수와 본인의 다른 항목 평균)으로 매긴다(§7 `low_confidence_dimensions`).
- 같은 참가자가 같은 내용으로 다시 내면 AI를 다시 부르지 않고 지난번과 같은 결과(점수 또는 근거 부족)로 끝난다.

### 6.0 진행 상황 스트림 `GET /v1/analyses/{id}/events`

현재 프론트 정책은 SSE 우선, 끊기면 폴링이다(2026-12-02 바뀜). 구현 기준은 `frontend/src/lib/analyses.ts`의 `watchAnalysis`·`pollAnalysis`(3초 간격, `ANALYSIS_POLL_INTERVAL_MS`)와 `screens.tsx`의 `LiveAnalysisScreen`이다. 새로고침하면 `GET /v1/me/analysis`로 가장 최근 작업을 찾아 이어서 기다린다.

- 진행 상황은 SSE로 받기를 권한다. 상태가 바뀌는 순간 서버가 보내므로, 순위 반영(`RANKING_PENDING` → `SUCCEEDED`)처럼 1~2초 만에 끝나는 단계도 놓치지 않는다.
- 연결하자마자 현재 단계를 한 번 받고, 단계가 바뀔 때마다 하나씩 받는다.
- 이벤트 이름은 `status`, `data`는 `GET /v1/analyses/{id}`와 같은 JSON이다.
- `id`는 진행 단계 순번이다(`VALIDATING` 0, `QUEUED` 1, `ANALYZING` 2, `RANKING_PENDING` 3, `SUCCEEDED` 4, `FAILED` 5, `RECAP` 6). `RECAP`은 화면 순서로는 `ANALYZING` 다음이지만 기존 번호를 바꾸지 않으려고 맨 뒤 번호를 받았다. 순서 비교에 `id`를 쓰지 말고 `status` 값으로 판단한다. AI 제공자가 잠시 막아 대기열로 돌아가면 작아질 수 있다.
- `SUCCEEDED`나 `FAILED`를 보낸 뒤 서버가 닫는다. 이미 끝난 작업에 연결하면 끝난 단계를 받고 바로 닫힌다.
- 15초마다 주석 줄(`: heartbeat`)이 온다. `EventSource`는 이 줄을 이벤트로 넘기지 않는다.
- 5분이 지나면 서버가 닫는다. 리캡까지 오래 걸리면 이 종료를 만날 수 있다. 현재 프론트는 오류나 종료 때 `close()`하고 상태 GET 폴링(3초)으로 바꿔 춤 화면을 그대로 이어 간다. 상태 GET은 늘 현재 단계를 돌려주므로 과거 이벤트 재생에 의존하지 않는다.
- 인증과 소유 규칙은 상태 조회와 같다. 세션이 없으면 `401`, 다른 참가자의 작업이면 `404`다.
- 참가자 한 명은 스트림을 하나만 쓴다. 새로 열면 이전 스트림이 닫힌다(탭을 여러 개 열면 마지막 탭만 받는다).
- 서버 전체 스트림 수가 상한에 닿으면 `503`(`ANALYSIS_STREAM_LIMIT`)과 `Retry-After`가 온다. 프론트는 폴링으로 바꾼다.

`EventSource`는 응답 코드와 본문을 알려 주지 않는다. 연결 실패 사유를 확정하지 말고 폴링으로 넘어간다. 폴링 요청이 실패하면 "연결이 잠깐 불안정해요" 안내만 띄우고 다음 간격에 다시 묻는다. 아래는 호출 형태이며 검증·중복 종료 방지는 실제 유틸에서 수행한다.

```ts
function watchAnalysis(id: string, onStatus: (status: AnalysisStatus) => void, onDisconnect: () => void) {
  const source = new EventSource(`/v1/analyses/${id}/events`, { withCredentials: true });

  source.addEventListener("status", (event) => {
    const status = JSON.parse((event as MessageEvent).data) as AnalysisStatus;
    onStatus(status);
    if (status.status === "SUCCEEDED" || status.status === "FAILED") source.close();
  });
  source.addEventListener("error", () => {
    source.close();
    onDisconnect(); // 화면은 같은 작업의 상태 GET 폴링(pollAnalysis)으로 넘어간다.
  });
  return () => source.close();
}
```

- 예시는 §2의 같은 출처 프록시를 쓴다고 보고 상대 경로로 연다. API 주소로 바로 열 때는 앞에 API 주소를 붙이고, 그때는 `withCredentials: true`가 있어야 세션 쿠키가 함께 간다.
- 화면을 떠나면 `close()`로 닫는다. 동시에 여러 스트림을 열지 않는다.

### 6.1 원본 파일 업로드 `POST /v1/analyses/files`

지원 형식은 카카오톡 대화 TXT(PC·iOS·Android 내보내기)와 인스타그램 `messages/inbox/<대화방>/message_1.json`이다. zip, CSV, EUC-KR 파일은 받지 않는다. 인스타그램은 zip을 풀어 `message_1.json` 하나만 고른다.

흐름:

1. 파일을 고르면 브라우저에서 읽어 화자 목록을 뽑는다(아래 정규식). 등록 전에는 파일을 서버로 보내지 않는다(기획 §2·§4.4).
2. 화자 목록에서 본인을 고르게 한다. 카카오톡과 인스타그램 모두 고른다. 인스타그램 파일에는 소유자 표시가 없다.
3. 참가 등록과 동의를 마친 뒤 multipart로 올린다. 파트는 `file`(필수), `source`(`KAKAO`·`INSTAGRAM`), `self_speaker`(1~100자)다. 헤더는 `Idempotency-Key`와 `X-XSRF-TOKEN`이다.
4. 응답은 `202 { id, status: "VALIDATING" }`이다. 이후 상태 확인은 §6의 SSE 흐름을 따른다. 검증을 통과하면 `QUEUED`로 바뀐다. 같은 키 재전송은 기존 작업의 현재 상태를 반환할 수 있다.

규칙:

- 서버는 올해 대화를 달마다 고르게 골라 채점에 쓴다. 점수는 본인 행동만 매기지만, 본인 말의 뜻을 읽으려고 상대(다른 참여자) 메시지도 함께 Google Gemini에 보낸다. 참여자 이름은 `나`·`상대`(단체 대화는 `상대1`, `상대2`)로 바꿔 보낸다. 원본 파일 제출은 팩폭 문장에서 이름을 가리려고 참여자 이름을 작업이 끝날 때까지만 서버에 두고 지운다. 이름은 AI에 보내지 않는다.
- 상대 메시지를 포함한 대화 내용은 채점 작업에만 쓰고 작업이 끝나면(성공·실패 모두) 지운다.
- 동의 화면 문구 제안(출시 전 법률 검토 필요): "고른 대화방의 올해(1월 1일부터) 대화(내 메시지와 상대방 메시지)를 점수 산정을 위해 Google Gemini로 보냅니다. 상대방 이름은 보내지 않고 '상대'로 바꿉니다. 점수는 내 말만 평가하며, 대화 내용은 채점이 끝나면 지웁니다. 상대방 메시지가 포함되므로 상대방이 원하지 않을 만한 대화는 올리지 마세요."
- 동의 화면에 함께 둘 한 줄(2026-12-02 13차): 리캡 숫자 카드·기록 카드가 같은 방과 견주도록 상대 메시지에서 센 개수(방 말풍선 수, 사람 수, 시간대 칸 네 개의 개수, 내 입버릇을 상대가 쓴 횟수)를 조서 집계와 함께 보관한다. 상대 말 원문과 이름은 보관하지 않는다. 문구 제안: "리캡 숫자 비교를 위해 상대방 메시지는 개수만 세어 보관해요(내용과 이름은 보관하지 않아요)."
- 올해 1월 1일 0시(한국 시각)부터의 메시지 중 본인 메시지 2,000개, 상대 포함 6,000개, 누적 200,000자까지만 쓴다. 넘으면 오류 없이 달마다 고르게 골라 줄인다. 카카오톡 TXT가 100만 줄을, 인스타그램 JSON이 객체 100만 개를 넘으면 `UNSUPPORTED_FILE_FORMAT`이다. 메시지 하나는 2,000자에서 자른다.
- 원본과 본인 이름은 검증이 끝나면 지운다. 늦어도 24시간 뒤에는 지운다. 파일 이름은 저장하지 않는다.
- 하루 3번 한도는 `POST /v1/analyses`와 함께 센다.
- 같은 키로 같은 파일·출처·본인 이름을 다시 보내면 처음 작업을 준다. 하나라도 다르면 `409`(`IDEMPOTENCY_CONFLICT`)다. 같은 키를 두 엔드포인트에 같이 써도 `409`다.
- 빈 파일, zip, 바이너리 파일은 바로 `422`(`UNSUPPORTED_FILE_FORMAT`)다. 그 밖의 형식 오류는 상태 조회의 `error_code`로 온다.
- 서버는 파일 이름, 확장자, Content-Type을 보지 않는다. 내용만 본다.

브라우저 화자 추출(카카오톡). 파일을 UTF-8로 읽고 맨 앞 BOM을 뗀다. 줄마다 아래 정규식을 `^…$`로 맞춘다. 처음 맞은 메시지 줄의 형식(PC 또는 모바일)으로 정하고, 그 뒤로는 같은 형식 줄만 메시지로 본다. 이름은 PC 패턴의 1번 그룹, 모바일 패턴의 7번 그룹이다.

| 줄 | 정규식 |
| --- | --- |
| PC 날짜 구분선 | `^-{5,} (\d{4})년 (\d{1,2})월 (\d{1,2})일 \S요일 -{5,}$` |
| PC 메시지 | `^\[(.{1,100}?)\] \[(오전\|오후) (\d{1,2}):(\d{2})\] (.*)$` |
| iOS 메시지 | `^(\d{4})\. (\d{1,2})\. (\d{1,2})\. (?:(오전\|오후) )?(\d{1,2}):(\d{2}), (.{1,100}?) : (.*)$` |
| Android 메시지 | `^(\d{4})년 (\d{1,2})월 (\d{1,2})일 (오전\|오후) (\d{1,2}):(\d{2}), (.{1,100}?) : (.*)$` |

- 표 안의 `\|`는 마크다운 표 때문에 붙인 것이다. 정규식에서는 `|`다.
- 모바일 날짜 구분선(`\d{4}년 \d{1,2}월 \d{1,2}일 \S요일`, `\d{4}년 \d{1,2}월 \d{1,2}일 (오전|오후) \d{1,2}:\d{2}`)과 시스템 줄(시각 접두어는 있지만 `, 이름 : `가 없는 줄)은 화자가 아니다.
- 인스타그램은 JSON의 `messages[].sender_name`에서 뽑는다. 모든 글자가 U+00FF 이하이면 ISO-8859-1 바이트로 보고 UTF-8로 다시 읽는다. 다시 읽은 결과에 U+FFFD가 생기면 원래 값을 쓴다.
- 화자 비교 규칙: 앞뒤 공백을 떼고(`trim`) NFC로 정규화한 값이 완전히 같아야 같은 사람이다. `self_speaker`에는 목록에서 고른 값을 그대로 보낸다.
- 정규식은 공개된 내보내기 예시로 만들었다. 실제 샘플로는 아직 검증하지 않았다.

파일 크기:

- 20MB 이하만 받는다. 고를 때 브라우저에서 먼저 크기를 확인한다.
- 넘으면 `413`이다. 서버는 `code: FILE_TOO_LARGE`를 준다. 앞단 프록시가 막으면 `code` 없는 `413`이 올 수 있다. 화면은 `413`이면 `code`가 없어도 `FILE_TOO_LARGE`로 다룬다.

## 7. 표시 규칙

- `score_hundredths`는 정수다. 100으로 나눠 소수 둘째 자리까지 표시한다(`8245` → `82.45점`).
- `eta`, `computed_at` 등 시각은 ISO-8601 UTC 문자열이다. 화면에는 `Asia/Seoul`로 바꿔 보여준다.
- 정확한 도착 예정 시각(`eta`)은 본인 결과(`GET /v1/me/result`)에만 있다. 랭킹처럼 다른 사람이 보는 곳에는 날짜(`eta_date`, `Asia/Seoul`)만 온다. 공유 카드도 날짜만 싣는다.
- 도착 예정일은 참가자가 아무리 많아도 12월 25일부터 12월 31일(하루 0~6시) 안에 들어온다. 참가자가 많으면 산타가 그만큼 빨라진다고 보고 모든 작업 시간을 같은 비율로 줄인다.
- 순위는 동점이면 같은 순위를 공유한다. `tied`가 `true`면 `공동 N위`로 표시한다. 배송 순번(`delivery_sequence`)은 항상 서로 다르다.
- `stage`는 `PREVIEW`(시즌 마감 전 미리보기)나 `FINAL`(시즌 확정)이다. 계산 시각과 함께 보여준다.

### 내 결과 `GET /v1/me/result`

- 점수와 순위는 늘 같은 심사 것이다. 서로 다른 심사의 점수와 순위를 섞지 않는다.
- `ranking_pending`이 `true`면 새 심사가 아직 순위에 반영되지 않았다. 이전 스냅숏이 있으면 그 점수·순위를 그대로 보여주고 반영 중임을 따로 알린다.
- 첫 순위 계산 전이면 `rank`, `delivery_sequence`, `eta`, `computed_at`이 `null`이다. 점수·판정을 먼저 보여주고 순위·도착일은 `계산 중`으로 둔다.
- 점수가 나온 심사가 없으면 `404`(`RESULT_NOT_FOUND`)다.
- `low_confidence_dimensions`는 근거가 부족해 사전값(중립 점수 55와 근거 있는 다른 항목 평균들의 평균)을 준 채점 항목 키 배열이다(`care_empathy`, `positivity_support`, `respectful_communication`, `cooperation_sharing`). 없으면 빈 배열이다. 화면은 이 항목에 "대화에서 판단할 근거가 적었어요"처럼 신뢰도가 낮다는 표시를 붙인다. 이 필드가 생기기 전 평가는 빈 배열이다.
- 아래 필드는 2026-11-17에 더했다. 기존 필드는 그대로다. 모두 재미용 꾸밈이고 점수·순위에는 영향이 없다.
  - `archetype`: `{ code, name }`. 산타 유형 10가지 가운데 하나다(예: `{"code":"HOT_COCOA_COURIER","name":"핫초코 배달부"}`). `code`로 일러스트를 고른다. 코드 목록은 OpenAPI 스키마에 있다.
  - `dimension_scores`: 항목 막대 4개 배열. 각 원소는 `{ key, label, score }`이고 순서는 공감·응원·존중·협력이다. `score`는 0~100, 소수 둘째 자리까지다. 이 필드가 생기기 전 평가도 저장한 항목 점수로 채운다.
  - `weakest_dimension`: 점수가 가장 낮은 항목 하나(`{ key, label, score }`).
  - `top_percent`: 상위 몇 %(1~100, 올림)다. 순위 계산 참가자가 100명보다 적거나 첫 순위 계산 전이면 `null`이다. `null`이면 비율만 숨기고 순위는 늘 보인다.
  - `archetype_share_percent`: 같은 유형인 참가자 비율(%)이다. "참가자 중 8%만 이 유형" 같은 희귀도 표시에 쓴다. 점수를 받은 참가자가 30명보다 적으면 `null`이고, 이때는 숨긴다.
  - 유형은 위 두 항목 점수 차이로 고른다. 차이가 3점보다 작으면 균형형, 7점 이상이면 가장 높은 항목의 유형이고, 그 사이는 수축 전 평균의 차이(6점 미만이면 균형형)와 순서로 가른다. 같은 대화를 다시 채점할 때 생기는 작은 점수 흔들림으로 유형이 바뀌는 일을 줄이려는 규칙이다.
  - `badges`: 본인 말에서 낱말 횟수로 받은 배지 라벨 배열이다(예: `고마워 12회 · 감사 자판기`, `미안 0회 · 사과 품절`). 없으면 빈 배열이다. 앞 원소가 우선이다.
  - `quote`: 본인 근거 줄에서 고른 20자 이하 한마디다. 상대 말은 절대 들어가지 않는다. 없으면 `null`이다. 내 결과 화면에만 보여 주고, 공유 카드에는 사용자가 고를 때만 싣는다(아래 공유).
- `recap_available`(2026-11-20 추가): 최신 결과에 리캡 카드 덱(`GET /v1/me/recap`)이 있으면 `true`다. `ranking_pending`이 true여도 최신 평가 기준이다. 이 기능 전에 받은 결과면 `false`이고, 이때는 리캡 대신 이 결과 화면을 보여 주고 시즌 마감 전이면 재업로드 안내를 둔다(7절 리캡 카드 덱의 전체 흐름).
- `dossier_available`(2026-11-20 추가): 최신 결과에 산타 조서가 있으면 `true`다. `ranking_pending`이 true(재업로드 직후 순위 계산 전)여도 최신 평가 기준이다. 이 기능 전에 받은 결과면 `false`이고, 조서 대신 시즌 마감 전에만 재업로드 안내를 띄운다.

### 산타 조서 `GET /v1/me/dossier`

- 최신 결과(평가)의 조서다. 평소에는 `GET /v1/me/result`와 같은 평가라 점수·순위·판정이 같다. 재업로드 직후 순위 다시 계산(보통 1~2초) 전(`ranking_pending`이 true)에는 결과 화면이 지난 평가를 보여 주는 동안에도 조서는 새 평가의 것을 주고, 그동안 판결 장의 순위(`big_value`)는 `null`이다. 순위가 반영되면 둘이 다시 같아진다. 결과가 없으면 `404 RESULT_NOT_FOUND`, 최신 결과에 조서가 없으면(이 기능 전 결과, 예전 집계 규칙으로 센 조서) `404 DOSSIER_NOT_FOUND`다.
- 응답: `{ title, tone, scenes[] }`. `title`은 칭호, `tone`은 `normal`이나 `mild`(죄목과 놀림 문구를 끈 담백 톤)다. `tone`은 문구를 고르는 데만 쓰고 분석 이벤트·로그에 싣지 않는다.
- 장면: `{ id, kind, speaker, headline, big_value, lines[], memo, chart, shareable }`. 줄은 `{ id, text, shareable }`, 그래프는 `{ type, values }`(`bar24`는 0~23시 24칸, `bar12`는 1~12월 12칸)다. `headline`, `big_value`, `memo`, `chart`는 `null`일 수 있다.
- 장면 순서는 `teaser`(가린 숫자 티저, 공유 불가) → `hook`(올해의 한마디) → `ledger`(입버릇 장부) → `extreme_1`~`extreme_3`(가장 튀는 지표) → `acts`(올해의 너 3막) → `dossier`(칭호·죄목·공로·총평) → `verdict`(판결, 순위, 지역·도착 예정) → `summons`(공유 도발 문구)다. 받은 순서 그대로 그린다.
- 본인 메시지가 100개 미만이면 `ledger`·`acts`·`dossier`가 빠지고 극값은 2장이며, 티저 첫 줄에 "더 시끄러운 방을 올리라"는 안내가 붙는다. 100~299개면 장부 3줄, 극값 2장이다.
- `speaker`는 `elf`(계수 요정), `rudolph`(루돌프), `lawyer`(변호 요정), `santa`(산타) 중 하나다. 장면마다 화자 일러스트를 바꾼다.
- 숫자는 모두 서버가 단위까지 붙여 준다(`1,234번`, `23%`, `2시간 40분대`, `새벽 1시대`). 화면에서 다시 포맷하지 않는다.
- 문구는 결과 ID로 고정돼 다시 열어도 같다. 원문은 저장하지 않으므로 대화 내용 인용은 나오지 않는다.

```json
{
  "title": "웃음 과다 야간 근무자",
  "tone": "normal",
  "scenes": [
    {"id": "hook", "kind": "hook", "speaker": "elf", "headline": "네 엄지가 올해 제일 편애한 말", "big_value": "킹받네",
     "lines": [{"id": "l1", "text": "312번", "shareable": true}], "memo": "산타 사전에 없는 말이라 요정이 검색해 봄.", "chart": null, "shareable": true}
  ]
}
```

### 리캡 카드 덱 `GET /v1/me/recap`

「팩폭 산타」 결과를 9:16 카드 4~9장으로 보여 주는 덱(리캡 2판)이다. 이 절만 읽고 화면을 붙일 수 있게 흐름, 응답 예시, 필드, 그리는 규칙을 모았다. 필드 정의의 기준은 OpenAPI의 `getMyRecap`이다. 카드 종류마다 스키마가 하나씩 있다(`NumbersCardResponse`, `StatCardResponse`, `ReasonCardResponse`, `CutCardResponse`, `KeepCardResponse`, `PersonaCardResponse`, `VerdictCardResponse`, `ConclusionCardResponse`). `CutlineCardResponse`는 2026-12-02에 뺐다.

2026-11-27에 덱을 바꿨다. 지난 덱의 `ROAST`, `LETTER`, `STORY`, `ARCHETYPE`, `DIMENSIONS` 카드와 `flip`, "농담 빼고 보기"용 필드(`share_text_mild`, `stamp_mild`, `verdict_mild`)는 응답에서 빠졌다.

#### 숫자는 서버, 짧은 글은 AI

- 숫자와 고정 문구는 모두 서버가 정한다. 점수, 컷 거리, 순위, 상위 비율, 칩 글자, 구간 이름과 구간 고정 문구, 친구 소환 고정문, 해시태그 낱말이 그렇다.
- 근거 카드의 말풍선(`quote`, `hero_quote`)은 사용자 **본인이 보낸 말**이다. 서버가 원문에서 이름을 `○○`로 가리고 전화번호·링크·계좌번호를 지운 뒤 20자에서 잘라(`…`) 넣는다. 상대 말은 말풍선에 없다. 2026-11-30 13차(작가 프롬프트 18판)부터 '짧은 말풍선' 칩 카드의 말풍선(`quote`)과 대표 말풍선(`hero_quote`)은 두세 글자(`"3번"`, `"가지마"`)일 수 있다. AI 글(`line`)에는 다른 사람이 받아친 말이 한 어절 네 자 이하로 작은따옴표에 들어갈 수 있다(`'아마'라는 답에`).
- AI가 쓰는 것은 짧은 글 일곱 가지뿐이다. 판정 한 줄(`verdict_line`), 근거 카드의 라벨(`label`)과 한 줄(`line`), 결론의 칭호(`title`)와 마지막 한 줄(`final_line`), 산타의 한마디(`santa_memo`), 캐릭터 한 줄(`persona_line`, 작가 프롬프트 19판부터)이다. 분석할 때 쓰고 서버가 검증해 저장한다. 검증에 떨어지면 구간별 대체 문장이 들어간다. 같은 결과는 다시 열어도 같은 글이다.
- AI 글에는 서버가 센 숫자만 온다. 13차(18판)부터 칩 값(`chip_text`의 `41번`, `51%`)과 고른 말풍선 장면에 그대로 있는 수는 AI 글에도 들어갈 수 있다(`"그 뒤로도 '넵넵'만 27번 보냄."`). 프론트가 계산하는 숫자는 여전히 숫자 필드로만 온다.
- **프론트는 숫자가 들어간 문장을 만들지 않는다.** 숫자는 받은 필드를 그 자리에 그대로 찍는다. 숫자 없는 고정 UI 라벨("점수", "컷", "전국")과 시각의 KST 변환은 괜찮다.

#### 전체 흐름

1. **업로드**: `POST /v1/analyses/files`(6.1절)로 원본 파일을 올린다. 응답 `202 { id, status: "VALIDATING" }`의 `id`를 잡아 둔다.
2. **작업 따라가기**: 처음 한 번 `GET /v1/analyses/{id}`로 상태를 읽고, 그다음은 SSE `GET /v1/analyses/{id}/events`(6.0절)로 받는다. `RECAP`(리캡 만드는 중) 동안은 기다리고, `RANKING_PENDING`이나 `SUCCEEDED`를 받으면 덱이 저장된 것이니 4번(덱 받기)으로 간다. `FAILED`면 `error_code`로 실패 안내를 띄운다.
3. **결과 확인**: `GET /v1/me/result`를 부르고 `recap_available`을 본다.
   - `true`면 리캡 덱으로 간다.
   - `false`면 이 결과는 리캡 기능(2026-11-20) 전에 받은 것이다. 덱 대신 기존 결과 화면을 보여 주고, 시즌 마감 전이면 재업로드 안내를 함께 둔다. 마감(12월 25일 0시 KST) 뒤에는 안내 없이 결과 화면만 둔다. 재업로드도 하루 3번 한도(9절)에 들어간다.
4. **덱 받기**: `GET /v1/me/recap`을 부른다(세션 쿠키 필요, CSRF 없음).
   - `200`: 아래 응답대로 덱을 그린다.
   - `404 RESULT_NOT_FOUND`: 점수가 나온 심사가 없다. 업로드 화면으로 보낸다.
   - `404 RECAP_NOT_FOUND`: 최신 결과에 카드 문장이 없다(기능 전 결과). 3번의 `recap_available: false`와 똑같이 처리한다.
   - `401`: 세션이 없다. 참가 안내로 보낸다.
5. **순위 기다리기**: 응답의 `ranking_pending`이 `true`면 덱은 그대로 그리고, 같은 API를 몇 초 간격으로 다시 불러 `ranking_pending`이 `false`가 되면 상단 바를 새 `rank_label`로 바꿔 찍는다. 보통 1~2초, 몰리면 약 6초 걸린다. 기다리는 동안에도 모든 카드의 `rank_label`은 `"곧 나올 등수"`로 오니 그대로 찍는다(2026-12-02부터, 순위는 늘 보인다). 대기 중 모양(흐리게, 깜빡임 등)은 `rank_label` 글이 아니라 응답의 `ranking_pending`으로 고른다. "순위 집계 전" 같은 문구는 쓰지 않는다.
6. **공유**: 결론 카드(`CONCLUSION`)를 공유 기본 이미지로 쓴다. 카드를 1080×1920 PNG로 그려 Web Share API(`navigator.share({ files, text })`)에 넘기고, `text`는 응답의 `share_text`를 그대로 쓴다. 파일 공유를 못 하면 이미지 내려받기와 `share_text` 복사로 대신한다.

순위는 순위 계산이 끝나면 참가자 수와 상관없이 늘 온다(참가자가 셋이어도 온다). `rank`가 `null`인 것은 재업로드 직후처럼 최신 결과가 아직 순위에 반영되지 않았을 때(`ranking_pending: true`)뿐이다.

#### 카드 순서

| 덱 | 순서 | 장수 |
| --- | --- | --- |
| 선물(`skin: "GIFT"`) | (`NUMBERS`) → (`STAT` 0~3장) → `REASON`(1~2장) → `CUT`(0~1장) → (`PERSONA`) → `VERDICT` → `CONCLUSION` | 4~9장 |
| 컷 아래(`skin: "COAL"`) | (`NUMBERS`) → (`STAT` 0~3장) → `CUT`(1장) → `KEEP`(1장) → (`PERSONA`) → `VERDICT` → `CONCLUSION` | 4~9장 |

2026-12-02 리캡 2판부터의 순서다. 그 전 덱은 `VERDICT` → `CUTLINE` → 근거 카드(최대 5장) → `CONCLUSION`이었다. 자세한 바뀐 점은 [리캡 2판 덱 모양](#리캡-2판-덱-모양)에 있다.

- 근거 카드는 누구나 두 장이다. 선물 덱은 이유 하나·깎인 말 하나, 컷 아래 덱은 깎인 말 하나·살아남은 말 하나다. 같은 종류 안에서는 작가 문장, 본인 말풍선이 있는 카드, 대표 버릇(결론의 `hero_chip_text`)이 아닌 카드를 먼저 고른다. 한 종류가 말풍선 없는 항목 점수 대체 카드뿐이면 다른 종류 둘째 카드로 채운다(선물 덱에 깎인 말이 없으면 이유 두 장).
- 근거 카드는 늘 두 장 이상이다. 근거가 모자라면 말풍선 없이 칩만 크게 찍는 통계 카드로 채운다.
- 선물 덱은 `CUT` 카드가 0장일 수 있다(2026-11-30 11차). 말풍선 없는 항목 점수 깎인 말("존중 점수가 꼴찌 줄에 섰음")을 다른 버릇 칩 카드로 바꿀 수 없으면 서버가 뺀다. 작가 프롬프트 17판(12차)부터는 나쁜 버릇 칩이 없어도 아직 안 쓴 버릇 칩으로 '굳이 하나 꼽자면' 카드를 만들어 0장은 드물다(2026-12-02부터 '깎' 같은 벌주는 말을 쓰지 않는다). `CUT` 구간이 비어도 빈 자리나 안내 문구를 그리지 않고 `REASON` 다음 카드를 바로 잇는다.
- `NUMBERS`(2026-12-02 추가)는 조서 집계가 있는 결과에만 맨 앞에 붙는다. 조서가 없거나 집계 판이 지난 옛 결과는 이 카드 없이 근거 카드부터 시작한다. 말풍선이 적은 사용자도 집계만 있으면 카드를 받는다.
- `STAT`(2026-12-02 추가)은 조서 집계가 있는 결과에만 `NUMBERS` 뒤에 붙는다. 시간대·입버릇·날짜·스타일 순이고 많아야 세 장이다. 덱 전체가 아홉 장(말풍선 300개 아래면 여덟 장)을 넘지 않는 만큼만 붙고 자리가 모자라면 입버릇, 시간대, 날짜, 스타일 순으로 남긴다. 말풍선 300개 이상이면 숫자 1 + 기록 3 + 근거 2 + 캐릭터·판정·결론 3 = 9장, 300개 아래면 기록이 두 장까지라 7~8장이다.
- `PERSONA`(2026-12-02 추가)는 칭호와 특징(또는 캐릭터 한 줄)이 있을 때만 붙는다. 조서 집계가 없는 옛 결과에는 없다.
- `index`는 0부터 순서대로다. 모르는 `kind`가 오면 그 카드는 건너뛰고 나머지를 그린다.

#### 컷 아래 덱 문구

2026-12-02 바뀜(백엔드 PR 머지 후 **지금 동작함**). 오너 지시(2026-12-02) "석탄 노잼. 못 받는 것에 중점 두지 마. 리캡 느낌."에 따라 컷 아래 덱의 서버 문구에서 석탄·반품·읽씹·유턴·나쁜 아이를 뺐다. 오너가 정한 것은 큰 글자 "내년 유망주"와 "블랙리스트"를 쓰지 않는다는 것이고, 등급 이름은 팀이 골랐다. 점수, 컷 65점, 등급 경계, `grade_code`, `skin`(`COAL`), 순위 필드는 그대로다.

| `grade_code` | `grade` | `stamp` | `band_detail` | `band_tag` | `share_text`(여럿이 나눈 대화) |
| --- | --- | --- | --- | --- | --- |
| `ONE_STEP_SHORT` | 내년 맨 앞줄 대기 | 아깝다 진짜 | 대기표 맨 앞 장 뽑음 | 내년맨앞줄 | 산타가 내 단톡방 다 읽음. {점수}점, 내년 맨 앞줄 대기래. 너는 몇 점 나오나 보자. |
| `OFF_LIST` | 내년 다크호스 | 판 뒤집을 상 | 산타가 별표 쳐 둠 | 내년다크호스 | 산타가 내 단톡방 다 읽고 별표 쳐 감. {점수}점, 내년 다크호스래. 너도 읽혀 봐. |
| `COAL` | 대기만성형 | 크게 될 상 | 늦게 터지는 타입 | 대기만성형 | 산타가 내 단톡방 다 읽더니 대기만성형이래. 크게 될 상이라는데 그게 언제냐. 너도 읽혀 봐. |

- 큰 글자 `verdict`는 컷 아래 세 등급 모두 `"내년 유망주"`다.
- `friend_call` 후보: 여럿이 나눈 대화는 "이 방에 내년 유망주 또 있음?", "단톡 캐릭터 겹치는 사람 나와", "너는 뭐라고 적혔는지 까 봐"다. 둘이 나눈 대화는 "너는 올해 무슨 캐릭터인지 확인해 봐", "너는 뭐라고 적혔는지 보여 줘", "너도 장부 열어 보고 결과 보여 줘"다.
- 선물 덱도 두 문구가 바뀌었다. `GIFT_DEPARTED` 공유 문구 끝이 "넌 읽히면 뭐 나올지 궁금함."이 됐고, 둘이 나눈 대화 친구 소환 후보 "너는 선물인지 석탄인지 확인해 봐"는 "너는 올해 몇 점인지 확인해 봐"가 됐다.
- `VERDICT`의 `delivery_label`은 컷 아래 덱에서 `null`이다. 도착 칩만 빼고 대체 문구는 넣지 않는다.
- 이미 저장한 공유 덱(`/s/{token}`)과 저장된 AI 글은 저장 당시 문구 그대로다. 화면은 받은 글자를 그대로 찍고 문구로 분기하지 않는다. 서버 공유 페이지의 `.skin-coal` 색(옅은 회색 카드)은 이번에 바꾸지 않았다.

#### 응답 예시

선물 덱 예시다(리캡 2판). 문장은 중립 예시이고 실제 대화가 아니다. `assessment_id`는 형식 예시다. 공통 필드(`width`, `height`, `score_text`, `rank`, `top_percent`)는 첫 카드에만 적었다.

```json
{
  "assessment_id": "0b9f7c1e-3f2a-4c55-9b61-5c0f2e8a1234",
  "skin": "GIFT",
  "score": 72.40,
  "score_text": "72.40",
  "share_text": "산타가 내 단톡방 다 읽음. 72.40점, 굴뚝에 걸쳐서 겨우 통과. 넌 넘냐? #산타컷 #걸쳐서통과",
  "rank": 48213,
  "top_percent": 38,
  "ranking_pending": false,
  "cards": [
    {"index": 0, "kind": "NUMBERS", "width": 1080, "height": 1920, "score_text": "72.40", "rank": 48213, "top_percent": 38,
     "total": 126000, "rank_label": "전국 48,213등 · 상위 38%", "teaser": "올해 단톡방에 보낸 말풍선은…",
     "message_count": 3412, "big_value": "3,412개", "comparison": "보통 사람의 2.3배", "longest_streak_days": 23,
     "streak_line": "최장 23일 연속 단톡 출근", "santa_aside": "조용할 틈을 안 주는 타입 인정"},
    {"index": 1, "kind": "STAT", "rank_label": "전국 48,213등 · 상위 38%", "stat": "TIME", "metric_key": "peak_hour",
     "teaser": "올해 가장 자주 출몰한 시간은…", "big_value": "밤 11시", "caption": "자기 전 수다가 하루 중 최고치", "comparison": null,
     "secondary_line": "새벽 비율 31% · 상위 1%급", "santa_aside": "내일의 나한테 졸음 떠넘김",
     "chart": {"type": "bar24", "values": [0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 249], "highlight": 23}, "reveal": "SLOT"},
    {"index": 2, "kind": "STAT", "rank_label": "전국 48,213등 · 상위 38%", "stat": "HABIT", "metric_key": "phrase_giyeok_q",
     "teaser": "올해 제일 많이 친 입버릇은…", "big_value": "'ㄱ?' 19번", "caption": "2위랑 격차가 꽤 남", "comparison": "보통 사람의 4.4배",
     "secondary_line": "2위 '진짜' 12번", "santa_aside": "'ㄱ?' 하면 떠오르는 얼굴", "chart": null, "reveal": "FLIP"},
    {"index": 3, "kind": "STAT", "rank_label": "전국 48,213등 · 상위 38%", "stat": "DAYS", "metric_key": "busiest_day_multiple",
     "teaser": "가장 불탔던 하루엔…", "big_value": "하루 214개", "caption": "8월의 어느 날이었음", "comparison": "내 평소의 12배",
     "secondary_line": "올해 출석 187일", "santa_aside": "그날 단톡은 사실상 개인 방송",
     "chart": {"type": "bar12", "values": [250, 240, 260, 270, 280, 290, 300, 420, 280, 270, 260, 292], "highlight": 7}, "reveal": "COUNT_UP"},
    {"index": 4, "kind": "REASON", "rank_label": "전국 48,213등 · 상위 38%", "kicker": "산타 픽 · 인정 부문",
     "ordinal": 1, "quote": "○○이는 언제 가능?", "chip_text": "'ㄱ?' 19번", "chip_note": "내 최다 입버릇", "label": "약속발사상",
     "line": "판은 늘 여기서 열렸다. 거절은 받아 본 적 없다.", "dim_tag": null},
    {"index": 5, "kind": "CUT", "rank_label": "전국 48,213등 · 상위 38%", "kicker": "산타 픽 · 뻔뻔 부문",
     "ordinal": 1, "quote": null, "chip_text": "'고마워' 0번", "chip_note": "말풍선 1,204개 중 0번", "label": "감사품절상",
     "line": "고맙다는 말이 품절됐다. 산타가 서운하다.", "dim_tag": null},
    {"index": 6, "kind": "PERSONA", "rank_label": "전국 48,213등 · 상위 38%", "kicker": "올해의 단톡 캐릭터",
     "title": "약속 발사대", "persona_line": null, "traits": ["최고 17연타", "평균 11자"],
     "archetype_code": "CAROL_LEADER", "archetype_name": "호들갑 원탑", "type_percent": 12,
     "hero_quote": "○○이는 언제 가능?", "hero_chip_text": null},
    {"index": 7, "kind": "VERDICT", "rank_label": "전국 48,213등 · 상위 38%", "teaser": "그래서 산타의 올해 판정은…",
     "verdict": "착한 아이", "passed": true, "score": 72.40, "cut": 65, "cut_distance": "+7.40", "cut_distance_value": 7.40,
     "grade": "굴뚝에 걸쳐서 통과", "grade_code": "SCRAPED_THROUGH", "verdict_line": "물음표 살포 들고 겨우 통과야~",
     "delivery_eta": "2026-12-24T17:24:00Z", "delivery_label": "12월 25일 새벽 2:24", "delivery_note": null,
     "stamp": "겨우 실었다", "band_position": 2,
     "bands": [{"code": "PREMIUM", "label": "굴뚝 프리패스", "range": "90+", "current": false},
               {"code": "GIFT_DEPARTED", "label": "썰매 탑승 완료", "range": "75~89", "current": false},
               {"code": "SCRAPED_THROUGH", "label": "굴뚝에 걸쳐서 통과", "range": "65~74", "current": true},
               {"code": "ONE_STEP_SHORT", "label": "내년 맨 앞줄 대기", "range": "55~64", "current": false},
               {"code": "OFF_LIST", "label": "내년 다크호스", "range": "50~54", "current": false},
               {"code": "COAL", "label": "대기만성형", "range": "≤49", "current": false}]},
    {"index": 8, "kind": "CONCLUSION", "rank_label": "전국 48,213등 · 상위 38%",
     "verdict": "착한 아이", "passed": true, "grade": "굴뚝에 걸쳐서 통과", "grade_code": "SCRAPED_THROUGH",
     "band_tag": "걸쳐서통과", "band_position": 2, "title": "약속 발사대", "archetype_code": "CAROL_LEADER",
     "archetype_name": "호들갑 원탑", "type_percent": 12, "hero_quote": "○○이는 언제 가능?",
     "hero_chip_text": null, "final_line": "약속은 네가 쏘고 선물은 산타가.",
     "santa_memo": "내년에도 'ㄱ?' 소리 보이면 산타가 제일 먼저 알아본다.", "cut_distance": "+7.40",
     "friend_call": "우리 방에서 나보다 착한 애 나와",
     "highlights": [{"label": "말풍선", "value": "3,412개"}, {"label": "최장 연속", "value": "23일"},
                    {"label": "올해 ㅋㅎ", "value": "4,210개"}]}
  ]
}
```

구간 이름은 서버 문구를 그대로 찍는다. 컷 아래 덱은 `CUT` 한 장, `KEEP` 한 장이고 `VERDICT`의 `delivery_label`이 `null`, `delivery_note`가 `"선물은 내년 크리스마스로 예약됨"`이다.

#### 최상위 필드

| 필드 | 타입 | null | 설명 |
| --- | --- | --- | --- |
| `assessment_id` | string | 아님 | 카드를 만든 결과(평가) ID. 최신 평가다 |
| `skin` | string | 아님 | `GIFT`(착한 아이) 또는 `COAL`(컷 아래, 내년 유망주). `COAL`은 스킨 코드일 뿐이니 화면에 글자로 찍지 않고 밤하늘 톤으로 그린다 |
| `score` | number | 아님 | 총점(소수 둘째 자리) |
| `score_text` | string | 아님 | 총점 표시(`"72.40"`) |
| `share_text` | string | 아님 | 서버가 고정한 공유 문구. 등급마다 다르고 총점이 들어 있으며, 끝에 `#산타컷 #구간 태그` 해시태그가 붙는다. 둘이 나눈 대화(`group_chat` false)면 `단톡방` 대신 `갠톡`이라 쓴다(2026-11-30 9차) |
| `rank` | number | 가능 | 전국 순위. `ranking_pending`일 때만 `null` |
| `top_percent` | number | 가능 | 상위 비율(%, 1~100). 순위와 그 계산의 참가자 수로 낸다. 순위가 없거나 참가자가 100명보다 적으면 `null` |
| `ranking_pending` | boolean | 아님 | 최신 결과가 아직 순위에 반영되지 않았으면 `true`. 이때 이 API를 다시 불러 기다린다 |
| `cards` | array | 아님 | 카드 목록(위 순서) |

#### 카드 공통 필드

| 필드 | 타입 | 설명 |
| --- | --- | --- |
| `index` | number | 카드 순서(0부터) |
| `kind` | string | `NUMBERS`, `STAT`, `REASON`, `CUT`, `KEEP`, `PERSONA`, `VERDICT`, `CONCLUSION`. `CUTLINE`은 2026-12-02부터 오지 않는다 |
| `width`, `height` | number | 1080, 1920 |
| `score_text` | string | 총점 표시 |
| `rank`, `top_percent` | number 또는 null | 모든 카드에 같은 값이 있다. 상단 바 글은 화면에서 만들지 말고 `rank_label`을 그대로 찍는다 |
| `rank_label` | string | (2026-12-02부터 모든 카드) 서버가 만든 순위 표시. 모든 카드에 같은 값이 늘 있다. `top_percent`가 있으면 `"전국 3등 · 상위 12%"`, 100명 아래 모집단이면 `"참가자 4명 중 2등"`, 참가자 수를 모르면 `"전국 3등"`, 순위 반영 전(`ranking_pending`)이면 `"곧 나올 등수"`다. 순위를 숨기는 경우는 없다(오너 규칙) |

#### `NUMBERS` 숫자 카드

2026-12-02에 더한 카드로, 덱 맨 앞에서 판정보다 먼저 큰 숫자 하나와 보통 사람과의 비교 하나, 연속 기록 하나를 보여 준다. 모든 값은 서버가 조서 집계로 만들고 AI를 부르지 않는다. 화면은 받은 글을 그대로 찍는다.

| 필드 | 타입 | 설명 |
| --- | --- | --- |
| `teaser` | string | 첫 박자 문구. `"올해 단톡방에 보낸 말풍선은…"`, 둘이 나눈 대화면 `"올해 갠톡에 보낸 말풍선은…"`이다. 이 줄만 먼저 띄운다 |
| `big_value` | string | 두 번째 박자에 크게 터뜨리는 숫자. 천 단위 쉼표와 단위가 붙어 있다(`"3,412개"`) |
| `message_count` | number | `big_value`의 숫자(사진·이모티콘 포함 말풍선 수). 숫자가 올라가는 연출에만 쓰고, 마지막 글은 `big_value`를 찍는다 |
| `comparison` | string 또는 null | 비교 한 줄(2026-12-02 13차 바뀜). 방 집계가 있으면 같은 방과 견준다. 방 평균은 본인을 뺀 남들 한 사람 평균이다. 단톡은 방 평균의 1.5배 이상이면 `"방 평균의 2.4배 · 5명 중 1위"`(순위는 2위까지만 붙인다), 방 평균 이상이면 `"단톡 지분 41% · 6명 중 2위"`, 방 평균보다 적으면 `"6명 중 5위 · 말은 아껴 씀"`이다. 단톡은 몇 위든 방 순위를 늘 붙인다(2026-12-02 15차, 오너 규칙). 2026-12-02 16차부터 방 순위 앞에 `이 방`을 붙인다(`"방 평균의 2.4배 · 이 방 5명 중 1위"`, `"이 방 6명 중 5위 · 말은 아껴 씀"`). 상단 바의 참가자 순위(`"참가자 4명 중 4등"`)와 헷갈리지 않게 하려는 것이다. 방 평균의 사람 수는 말풍선 10개 이상 보낸 남들만 센다. 1:1은 `"대화의 58%가 내 말"`(1~99%)이다. 공유 링크의 1:1 덱은 이 지분 대신 기준 분포 비교를 싣는다. 방 집계가 없는 옛 결과만 기록 카드(`STAT`)와 같은 기준 분포 규칙이다. 중앙값의 1.5배 이상이면 늘 `"보통 사람의 N배"`, 아니면 백분위 70 이상일 때만 `"상위 N%급"`(5%급보다 세게 말하지 않음)이다. `"상위 43%급"` 같은 밋밋한 중간은 `null`이다. 기준 분포는 손으로 정한 값이라 `전국`을 붙이지 않는다. 리캡은 축하하는 자리라(2026-12-02 오너 방향) 보통보다 많이 보낸 쪽(백분위 50 이상)만 견준다. 보통보다 적게 보냈거나 말풍선이 30개 아래라 견줄 수 없으면 `null`이고 그 줄을 비운다. `"하위 N%급"`, `"N분의 1"`은 이 카드에 오지 않는다. 같은 방으로 읽히지 않게 기준 분포 비교는 `"남들의"` 대신 `"보통 사람의"`라 쓴다 |
| `longest_streak_days` | number 또는 null | 하루도 빠짐없이 말풍선을 보낸 가장 긴 연속 일수. 하루 경계는 조서와 같은 새벽 5시(KST)다. 이 값을 세기 전(2026-12-02)에 만든 결과는 `null`이다 |
| `streak_line` | string 또는 null | 연속 기록 한 줄(20자 이하, 일수는 999일에서 자른다). `"최장 23일 연속 단톡 출근"`, 30일 이상은 `"최장 45일 연속, 단톡 개근상"`, 100일 이상은 `"최장 120일 연속, 거의 단톡 상주"`, 하루뿐이면 `"연속 출근은 1일, 자유로운 영혼"`이다. 둘이 나눈 대화는 `단톡` 대신 `갠톡`이다. `longest_streak_days`가 `null`이면 `null` |
| `santa_aside` | string | 산타 혼잣말(22자 이하). 말풍선 수 구간마다 서버 후보가 있고 참가자마다 하나를 고른다. 구간은 방 집계가 있으면 방 안 자리로 정하고(방 1위는 늘 많은 쪽이라 과묵 문구가 붙지 않는다), 없으면 백분위(85 이상, 55 이상, 45 이상, 그 아래)다. 2026-12-02 16차부터 말풍선 수·방 순위·지분·방 평균 배수·최장 연속 가운데 이 덱의 값을 하나 이상 짚어 숫자가 들 수 있다(예: `"말풍선 3,412개, 조용할 틈을 안 줌"`). 덱 숫자와 거꾸로인 말(569개에 '조용한 한 해', 지분 43%에 '대부분')은 고르지 않는다. 고정 문구로 가정하지 않는다 |
| `details` | string[] | (2026-12-02 16차 추가) 보조 사실 0~3줄(줄마다 18자 이하, `"이름 값"` 꼴). 예: `"이 방 5명 중 1위"`, `"사진·이모티콘 42개"`, `"물음표 말풍선 31개"`. 한 사실은 덱 전체에서 두 장을 넘지 않게 서버가 나눈다. 빈 배열이면 그리지 않는다 |
| `room_member_count` | number 또는 null | 분석 기간에 한 번이라도 말한 사람 수(본인 포함, 2면 1:1). 방 집계를 세기 전(2026-12-02 13차)에 만든 결과면 `null`이다(2026-12-02 추가) |
| `room_rank` | number 또는 null | 말풍선 수로 본 방 안 본인 순위(1부터, 같으면 같은 순위). 방 집계가 없으면 `null` |
| `room_share_percent` | number 또는 null | 방 전체 말풍선 가운데 본인 몫(%, 반올림해 1~99로 자름). 방 집계가 없으면 `null`. 세 필드는 개수만이고 이름이나 남의 말은 담지 않는다 |
| `total` | number 또는 null | 그 순위 계산의 참가자 수 |

그리는 법:

- **두 박자**: `teaser`만 먼저 띄우고 약 1.2초 뒤 `big_value`를 별 터짐이나 배지 모양 안에서 튀어나오게 한다. 누르면 바로 마지막 상태로 간다. `prefers-reduced-motion: reduce`면 연출 없이 마지막 상태를 그린다.
- **저장 PNG는 마지막 상태**: 모든 줄이 보이는 모습으로 뜬다.
- `teaser`와 `comparison`은 명도 대비가 큰 상자 캡션으로 찍는다.
- 공유 링크(2판 덱)에도 이 카드가 맨 앞에 저장되고 `/s/{token}` 공개 페이지가 그린다. 공개 페이지는 연출 없이 `teaser`를 제목으로, 그 아래 `big_value`, `comparison`, `streak_line`, `santa_aside`를 차례로 둔다. 이 카드 전에 만든 링크에는 없다.

세 사용자 예시(가상의 값):

```json
[
  {"kind": "NUMBERS", "teaser": "올해 단톡방에 보낸 말풍선은…", "message_count": 18240, "big_value": "18,240개",
   "comparison": "보통 사람의 12배", "longest_streak_days": 141, "streak_line": "최장 141일 연속, 거의 단톡 상주",
   "santa_aside": "이 정도면 키보드가 먼저 퇴사함"},
  {"kind": "NUMBERS", "teaser": "올해 단톡방에 보낸 말풍선은…", "message_count": 1500, "big_value": "1,500개",
   "comparison": null, "longest_streak_days": 9, "streak_line": "최장 9일 연속 단톡 출근",
   "santa_aside": "할 말만 하는 국룰 사용자"},
  {"kind": "NUMBERS", "teaser": "올해 갠톡에 보낸 말풍선은…", "message_count": 400, "big_value": "400개",
   "comparison": null, "longest_streak_days": 1, "streak_line": "연속 출근은 1일, 자유로운 영혼",
   "santa_aside": "말은 아껴도 읽기는 다 읽었다며"}
]
```

공통 필드(`index`, `width`, `height`, `score_text`, `rank`, `top_percent`)는 예시에서 뺐다. 세 예시의 `comparison`·`santa_aside`는 지금 기준 분포(`message_count` p10 150, p50 1,500, p90 12,000)와 시드에 따라 달라질 수 있다.

#### `STAT` 기록 카드

2026-12-02에 더한 카드다. 숫자 카드 다음에 올해의 기록 한 가지를 숫자 카드와 같은 두 박자로 보여 준다. 네 종류가 한 모양을 쓰고 `stat`으로 나뉜다. 모든 값은 서버가 조서 집계로 만들고 AI를 부르지 않는다. 글은 서버 후보(`recap/stats.json`) 가운데 참가자마다 하나를 고르고, 화면은 받은 글을 그대로 찍는다.

| 필드 | 타입 | 설명 |
| --- | --- | --- |
| `stat` | string | `TIME`(가장 많이 보낸 시), `HABIT`(입버릇, 없으면 ㅋ·ㅎ, 그것도 없으면 최애 이모지), `DAYS`(가장 불탄 날, 말풍선 300개 아래면 출석 일수), `STYLE`(가장 튀는 말투 지표). 값이 늘 수 있으니 모르는 값도 같은 모양으로 그린다 |
| `metric_key` | string | 카드가 말하는 지표 key(`peak_hour`, `phrase_ppalri`, `busiest_day_multiple`, `active_days`, `avg_length` 등). 분석용이라 화면에 찍지 않는다. 한 덱 안에서 겹치지 않는다 |
| `teaser` | string | 첫 박자 문구(20자 이하, `…`로 끝남). 예: `"올해 가장 자주 출몰한 시간은…"`, `"올해 제일 많이 친 입버릇은…"`, `"올해의 시그니처 멘트는…"` |
| `big_value` | string | 두 번째 박자에 크게 터뜨리는 값(10자 이하, 글자 수는 이모지를 한 글자로 센다, 단위까지 서버가 붙임). 예: `"밤 11시"`, `"'빨리' 141번"`, `"하루 214개"`, `"41일"`, `"14자"` |
| `caption` | string | 큰 값 아래 한 줄(22자 이하) |
| `comparison` | string 또는 null | 비교(14자 이하). 카드에 찍힌 숫자와 같은 수로 서버가 계산한다. `"방 평균의 5.2배"`, `"이 방에선 나만 씀"`, `"상대의 2.1배"`, `"상대는 0번"`, `"보통 사람의 5.2배"`, `"보통 사람의 10배 이상"`, `"상위 20%급"`, `"내 평소의 12배"`, `"100명 중 5명꼴"`, `"말풍선 12개 중 1개꼴"` 꼴이다. 중앙값의 1.5배 이상이면 늘 배수로 말하고, 비율은 `"상위 5%급"`·`"100명 중 5명꼴"`보다 세게 말하지 않는다(손으로 정한 기준 분포의 끝값에서 잘린 값이라서다). 입버릇은 방 집계가 있고 남들 글 메시지가 100개 이상이면 본인 횟수를 남들 한 사람 평균 횟수(남들 횟수 ÷ 말풍선 10개 이상 보낸 남들 수)와 견주고(`"방 평균의 N배"`, 숫자 카드의 방 평균과 같은 정의, 2026-12-02 15차, 9.95배 이상은 `"방 평균의 10배 이상"`, 남들이 0번이면 `"이 방에선 나만 씀"`, 1:1은 `"상대의 N배"`·`"상대는 0번"`, 1.5배가 안 되면 `"말풍선 N개 중 1개꼴"`), 없을 때만 기준 분포와 견줘 10배를 넘으면 `"보통 사람의 10배 이상"`으로 묶는다. 근거 칩 `chip_note`도 같은 함수라 한 입버릇이 카드마다 다른 배수로 나오지 않는다. 최애 이모지 카드와 짧은 쪽 최장 말풍선 카드에는 비교가 없다. 기준 분포와 견준 비교는 같은 방으로 읽히지 않게 늘 `"남들의"` 대신 `"보통 사람의"`라 쓴다(2026-12-02 13차). 적은 쪽 기록은 `"하위 N%급"`이나 `"N분의 1"` 대신 드문 정도(`"100명 중 N명꼴"`)로만 말한다. 상위 30~50% 같은 밋밋한 중간처럼 정직하게 말할 거리가 없으면 `null`이다. `TIME`은 늘 `null`이고 비교는 `secondary_line` 안에 있다 |
| `secondary_line` | string 또는 null | 숫자가 든 사실 한 줄(24자 이하). 예: `"새벽 비율 31% · 남들의 5.2배"`, `"2위 '진짜' 31번"`, `"공동 1위 'ㅇㅋ' 300번"`, `"올해 출석 187일"`, `"주로 수요일에 나타남"`. 입버릇이 길어 `big_value`가 `"'메리크리스마스'"`처럼 횟수 없이 오면 횟수는 여기(`"올해 1,234번 침"`)에 있다 |
| `secondary_metric_key` | string 또는 null | `secondary_line`이 말하는 다른 지표 key(`TIME`의 `night_ratio` 등). 분석용이라 화면에 찍지 않는다 |
| `santa_aside` | string | 산타 혼잣말(22자 이하). 변형(때, 하루 개수 구간, 지표 등)마다 후보가 여섯 개 이상 있고 참가자마다 하나를 고른다. 한 덱 안에서 겹치지 않는다. 2026-12-02 16차부터 후보마다 이 덱의 값(시각, 입버릇, 횟수, 달, 출석 일수 등)을 하나 이상 짚어 숫자가 들 수 있다(예: `"하루 정산은 늘 밤 11시에 함"`). 덱 숫자와 거꾸로인 말은 고르지 않는다. 둘이 나눈 대화에는 여럿을 전제하는 문구("다들", "방이 술렁임")를 고르지 않는다 |
| `details` | string[] | (2026-12-02 16차 추가) 보조 사실 0~3줄(줄마다 18자 이하, `"이름 값"` 꼴). 그 카드 종류에 어울리는 사실을 먼저 싣는다(시간대 카드는 `"주말 비율 41%"`, 날짜 카드는 `"제일 바쁜 달 8월 · 40개"`). 한 사실은 덱 전체에서 두 장을 넘지 않는다. 빈 배열이면 그리지 않는다 |
| `ranking` | string[] | (2026-12-02 16차 추가) `HABIT` 입버릇 카드의 TOP 5 줄(예: `["'빨리' 41번", "'ㄱㄱ' 23번", "'뭐임' 12번"]`). 많이 친 순서이고 첫 줄이 `big_value`의 입버릇이다. 입버릇이 세 개 미만이거나 웃음·이모지 카드, 다른 `stat`이면 빈 배열이다. 1위부터 번호를 붙여 세로 목록으로 그린다 |
| `chart` | object 또는 null | 막대 그래프 `{type, values, highlight}`. `TIME`은 `bar24`(0~23시), `DAYS`는 `bar12`(1~12월)다. `highlight`는 밝힐 칸 번호(0부터, 시 또는 달-1)다. `HABIT`·`STYLE`이거나 칸이 모자란 옛 집계면 `null` |
| `reveal` | string | `big_value` 연출 힌트. `COUNT_UP`(숫자 올리기, `DAYS`), `SLOT`(슬롯 돌리기, `TIME`), `FLIP`(뒤집기, `HABIT`·`STYLE`). 모르는 값이면 연출 없이 그린다 |
| `total` | number 또는 null | 그 순위 계산의 참가자 수 |

카드가 생기는 조건:

- `TIME`: 말풍선 200개 이상이고 가장 많이 보낸 시가 있을 때. 문구의 때는 `big_value`의 시간대 이름과 맞춘다(0시는 밤, 1~5시는 새벽).
- `HABIT`: 허용 어휘 입버릇이 3번 이상 있거나, ㅋ·ㅎ가 있고 기준 분포로 읽을 수 있거나(말풍선 100개 이상), 최애 이모지를 10번 이상 썼을 때. 실제 1위만 "제일 많이 친 입버릇"이라 부른다. 1위가 흔한 말이거나 화나거나 남을 깎아내리는 말(싫어, 짜증, 화난다, 열받네, 어이없네, 노답)이면 특이도 상위 입버릇 가운데 남들보다 두 배 넘게 쓴 말을 `"올해의 시그니처 멘트는…"`으로 싣고, 1위가 내세울 수 있는 말이면 `secondary_line`에 적는다. 1위와 2위가 같으면 공동 1위 문구다. 이 여섯 말은 2위·3위 줄에도 적지 않는다. `빨리`, `귀찮아`처럼 놀려도 웃긴 입버릇은 그대로 내세운다. ㅋ·ㅎ 카드는 백분위에 따라 아껴 쓰는 쪽, 무난한 쪽(비교 없음), 많은 쪽 문구가 따로 있다.
- `DAYS`: 말풍선 30개 이상일 때. 300개 이상이면 가장 불탄 날(날짜는 저장하지 않아 달만), 아니면 출석 일수다. `"주로 ○요일에 나타남"`은 가장 많은 요일이 두 번째의 1.3배 이상일 때만 온다.
- `STYLE`: 백분위가 50에서 20 넘게 떨어진 말투 지표(연타, 가장 긴 말풍선, 짧은 말풍선 비율, 평균 길이, 물음표, 느낌표, 사진·짤, 따뜻한 말, 이모지)가 있을 때. 삐 처리·답장·울음은 쓰지 않는다. 2026-12-02 16차부터 그런 지표가 둘 이상이면 `STYLE` 카드가 두 장(서로 다른 `metric_key`) 올 수 있다.

그리는 법:

- `NUMBERS`와 같은 컴포넌트를 쓴다. `teaser`만 먼저 띄우고 약 1.2초 뒤 `reveal`대로 `big_value`를 터뜨린다. 이어서 `caption`, `comparison`, `secondary_line`, `ranking`(있으면), `details`, `santa_aside`를 차례로 보인다. 누르면 마지막 상태로 가고, `prefers-reduced-motion: reduce`면 연출 없이 그린다. 저장 PNG는 마지막 상태다.
- `chart`가 있으면 큰 값 아래에 작은 막대로 그리고 `highlight` 칸만 강조색으로 칠한다. 축 글자는 없어도 된다.
- 공유 링크(2판 덱)에도 저장된다. `/s/{token}` 공개 페이지는 `teaser`를 제목으로, 그 아래 `big_value`, `caption`, `comparison`, `secondary_line`, `santa_aside`를 연출 없이 그린다. 그래프는 공개 페이지에 그리지 않는다.

세 사용자 예시(가상의 값, 공통 필드와 `chart.values`는 뺐다). 첫째는 밤 11시에 몰리는 헤비 사용자, 둘째는 입버릇 1위가 흔한 말인 평범한 사용자, 셋째는 말풍선 124개인 말수 적은 사용자다.

```json
[
  {"kind": "STAT", "stat": "TIME", "metric_key": "peak_hour", "teaser": "올해 가장 자주 출몰한 시간은…", "big_value": "밤 11시",
   "caption": "자기 전 수다가 하루 중 최고치", "comparison": null, "secondary_line": "새벽 비율 31% · 남들의 5.2배",
   "santa_aside": "내일의 나한테 졸음 떠넘김", "chart": {"type": "bar24", "highlight": 23}, "reveal": "SLOT",
   "secondary_metric_key": "night_ratio"},
  {"kind": "STAT", "stat": "HABIT", "metric_key": "phrase_giyeok_q", "teaser": "올해의 시그니처 멘트는…", "big_value": "'ㄱ?' 12번",
   "caption": "이 말 들리면 다들 나인 줄 앎", "comparison": "남들의 4.4배", "secondary_line": "입버릇 1위는 '진짜' 40번",
   "santa_aside": "'ㄱ?' 하면 떠오르는 얼굴", "chart": null, "reveal": "FLIP"},
  {"kind": "STAT", "stat": "STYLE", "metric_key": "longest_message_length", "teaser": "올해 가장 길었던 말풍선도…", "big_value": "14자",
   "caption": "짧고 굵게가 철칙", "comparison": null, "secondary_line": "평소 평균은 5.8자",
   "santa_aside": "요점만 남기는 편집 장인", "chart": null, "reveal": "FLIP"}
]
```

#### 리캡 2판 덱 모양

2026-12-02에 바뀐 덱 모양이다. 덱이 "올해 그 사람의 단톡"을 축하하는 리캡이 되도록 숫자와 기록을 앞에 두고 선물 판정은 뒤에 가볍게 둔다. 순위(`rank_label`)는 모든 카드에 그대로 있다.

| 바뀐 점 | 내용 |
| --- | --- |
| 순서 | 숫자 → 기록(최대 5, 2026-12-02 16차에 3에서 늘림) → 근거(2) → 캐릭터 → 판정 → 결론. 판정은 끝에서 두 번째다 |
| `CUTLINE` | 새 응답에는 없다. 여섯 칸 표는 `VERDICT`의 `bands`, `band_position`으로 옮겼다. 옛 공유 링크(`/s/{token}`)에 저장된 `CUTLINE`은 그대로 보인다 |
| 근거 카드 | 두 장. 선물 덱은 이유 1·깎인 말 1, 컷 아래 덱은 깎인 말 1·살아남은 말 1. 새 필드 `kicker`(`"산타 픽 · 인정 부문"`, `"산타 픽 · 명장면 부문"`(16차에 `"뻔뻔 부문"`에서 바꿨다), `"산타 픽 · 의외 부문"`)를 그대로 찍고 "점수 깎인 말" 같은 고정 문구는 쓰지 않는다. 깎인 말은 애정 섞인 놀림으로 둔다. `dim_tag`는 늘 `null`이다(필드는 남김) |
| `PERSONA` | 새 카드. 아래 표 |
| `VERDICT` | `teaser`, `bands`, `band_position`, `delivery_note`를 더했다. 큰 글자는 가볍게, 미니 표는 작게 그린다 |
| `CONCLUSION` | 요약 칸 `highlights`(최대 6칸, 16차에 4칸에서 늘림)를 더했다. 2×3 격자로 그린다 |
| 장수 | 4~11장(2026-12-02 16차에 9장에서 늘림). 말풍선 300개 이상은 많아야 11장(기록 5), 300개 아래는 9장 안(기록 3까지)이다. 기록 카드는 데이터가 받쳐 줄 때만 생기니 상한보다 적을 수 있다. 자리가 모자라면 기록 카드를 입버릇, 시간대, 날짜, 스타일 순으로 남긴다 |

모두 더하기만 한 필드다. 판정 카드 위치와 `CUTLINE`이 빠진 것만 화면 흐름에 영향을 준다. 모르는 `kind`는 건너뛰는 규칙이라 지금 프론트는 `PERSONA`를 빼고 그린다.

#### `PERSONA` 캐릭터 카드

올해의 단톡 캐릭터다. 근거 카드 다음, 판정 앞에 한 장 온다.

| 필드 | 타입 | 설명 |
| --- | --- | --- |
| `kicker` | string | 서버 상수 `"올해의 단톡 캐릭터"`. 둘이 나눈 대화면 `"올해의 갠톡 캐릭터"` |
| `title` | string | 밈형 칭호(8자 이하, 결론 카드와 같은 값). 가장 크게 찍는다 |
| `persona_line` | string 또는 null | 캐릭터 한 줄(12~30자, 예: `"설명은 길게 하고 답장은 '오키'로 닫는 사람."`). 작가 프롬프트 19판부터 AI 문장으로 채우고, 21판부터는 작가가 비워 오면 편집 호출이 새로 쓴다. 2026-12-02 16차부터 AI 문장이 없거나 검증에 떨어졌으면 특징을 엮은 서버 한 줄(`"ㅋㅎ 639개에 최고 9연타까지, 숫자로 남긴 한 해."`)이라 실제로는 늘 있다. 타입은 옛 응답 호환으로 nullable이다 |
| `traits` | string[] | 특징 0~3줄(서버 값, 한 줄 12자 이하, 숫자 있음). 덱의 기록 카드가 이미 보여 준 사실은 되도록 피하고 덱에 싣지 못한 기록, 최장 연속, 덧붙는 사실(출석 일수, 단골 요일, ㅋㅎ 수, 최고 연타, 평균 길이)을 먼저 쓴다. 예: `"최장 23일 연속"`, `"ㅋㅎ 4,210개"`, `"최고 17연타"`. 모자랄 때만 기록 카드 사실로 채운다 |
| `archetype_code`, `archetype_name`, `type_percent` | | 결론 카드와 같은 산타 유형 |
| `hero_quote`, `hero_chip_text` | string 또는 null | 결론 카드와 같은 대표 말풍선과 칩. 대표 칩이 기록 카드나 근거 카드에 이미 나왔으면 `hero_chip_text`는 `null`이다(2026-12-02 15차, 한 사실을 세 장에 되풀이하지 않는다) |

`traits`도 `persona_line`도 없으면(조서 집계 없는 옛 결과) 이 카드는 오지 않는다.

#### `VERDICT` 판정 카드

| 필드 | 타입 | 설명 |
| --- | --- | --- |
| `verdict` | string | 큰 글자. `"착한 아이"` 또는 `"내년 유망주"`(2026-12-02 전에는 `"나쁜 아이"`). 화면의 60%쯤을 차지하게 가장 크게 찍는다 |
| `passed` | boolean | 선물이면 `true`. 스킨 코드(GIFT/COAL)는 화면에 글자로 찍지 않는다. 판정은 `verdict`와 `stamp` 도장으로 보인다(2026-12-02 바뀜) |
| `score`, `cut`, `cut_distance`, `cut_distance_value` | | 칩 `{score_text}점`, `컷 {cut_distance}`에 쓴다 |
| `grade`, `grade_code` | string | 구간 이름과 코드 |
| `verdict_line` | string | AI 한 줄. 작가 프롬프트 20판(2026-12-02)부터 28자 이하, 그 전에는 24자 이하다. 19판부터는 올해를 축하하는 한 줄 평이다(그 전에는 버릇을 찌르는 펀치). 옛 결과는 더 길 수 있다. 좁은 화면에서 두 줄로 줄바꿈될 수 있으니 말줄임으로 자르지 않는다 |
| `delivery_eta` | string 또는 null | 선물 도착 예정 시각(UTC). 선물이고 순위가 있을 때만 있다 |
| `delivery_label` | string 또는 null | (2026-11-29 추가) 서버가 만든 서울 시각 도착 표시. 날짜와 때(1~5시 새벽, 6~11시 오전, 12~17시 오후, 18~23시와 0시 밤), 12시간제 시:분이다(예: `"12월 25일 새벽 2:24"`). 그대로 찍는다. `delivery_eta`가 `null`이면 `null` |
| `rank_label` | string | (2026-11-29 추가) 서버가 만든 순위 표시. `top_percent`가 있으면 `"전국 3등 · 상위 12%"`, 상위 비율이 없는 100명 아래 모집단이면 `"참가자 4명 중 2등"`(2026-11-30 바뀜), 참가자 수도 모르면 `"전국 3등"`이다. 순위 반영 전(`ranking_pending`)이면 `"곧 나올 등수"`(2026-12-02 바뀜, 전에는 `null`). 공통 필드와 같은 값이다 |
| `stamp` | string | (2026-11-29 추가) 도장 문구. 구간마다 다른 서버 상수다(예: `"겨우 실었다"`) |
| `teaser` | string | (2026-12-02 추가) 첫 박자 문구 `"그래서 산타의 올해 판정은…"`. 이 글 다음에 `verdict`를 드러낸다 |
| `bands`, `band_position` | array, number | (2026-12-02 추가) 미니 컷 표 여섯 칸과 내 칸 자리. 모양은 옛 `CUTLINE`과 같다(`code`, `label`, `range`, `current`). 작게 그리고 `current` 칸만 밝힌다 |
| `delivery_note` | string 또는 null | (2026-12-02 추가) 컷 아래 덱의 배송 한 줄 `"선물은 내년 크리스마스로 예약됨"`(서버 상수). 선물 덱은 `null`이고 `delivery_label`을 쓴다 |

#### `CUTLINE` 산타컷 표 카드(2026-12-02 은퇴)

새 리캡 응답에는 더 오지 않는다. 표는 `VERDICT`의 `bands`로 옮겼다. 2026-12-02 전에 만든 공유 링크에 저장된 카드만 아래 모양으로 남아 있고 공개 페이지는 서버가 그대로 그린다.

| 필드 | 타입 | 설명 |
| --- | --- | --- |
| `bands` | array | 여섯 칸(`code`, `label`, `range`, `current`). 위에서부터 높은 구간이다. `current`가 `true`인 칸만 불을 켜고 점수 점을 찍는다 |
| `band_position` | number | 내 칸의 자리(0부터) |
| `grade`, `grade_code` | string | 내 구간 |
| `band_detail` | string | 구간 고정 문구(예: "바지 걸렸는데 통과") |
| `total` | number 또는 null | 그 순위 계산의 참가자 수. 큰 순위 칩(`rank_label`) 옆에 둘 수 있다 |

#### 근거 카드 `REASON`, `CUT`, `KEEP`

세 종류 모두 필드가 같다.

| 필드 | 타입 | 설명 |
| --- | --- | --- |
| `kicker` | string | (2026-12-02 추가) 상 부문 키커(서버 상수). `REASON`은 `"산타 픽 · 인정 부문"`, `CUT`은 `"산타 픽 · 명장면 부문"`(16차에 `"뻔뻔 부문"`에서 바꿨다. 위로·감사 장면에 '뻔뻔'이 붙었다), `KEEP`은 `"산타 픽 · 의외 부문"`이다. 카드 위에 그대로 찍는다 |
| `ordinal` | number | 같은 종류 안 순번(1부터). 2026-12-02 전에는 화면이 `선물 받는 이유 {ordinal}`처럼 키커를 만들었지만 이제 `kicker`를 쓴다 |
| `quote` | string 또는 null | 본인 말풍선(이름 가림, 20자 이하). `null`이면 말풍선을 그리지 않고 `chip_text`를 크게 찍는 통계 카드다 |
| `chip_text` | string | 서버 칩 글자(예: `'고마워' 0번`, `물음표 살포율 34%`, `공감 점수 82점`). 2026-12-02 16차부터 칩이 기록·숫자 카드에 이미 찍힌 숫자(같은 입버릇 같은 횟수)를 되풀이하면 칩 비교 문구(`"방 평균의 7.4배"`)가 이 자리에 오고 `chip_note`는 `null`이다 |
| `label` | string | 상 이름 꼴 라벨(8자 이하, 예: 답장독촉상). 상장 테두리나 양식은 그리지 않고 글자로만 둔다 |
| `chip_note` | string 또는 null | (2026-11-29 추가) 칩 아래 비교 문구. 서버가 기준 분포의 백분위·중앙값으로 낸다. 기준 분포는 보통 사용자를 어림해 정한 값이고 실제 전국 순위가 아니다. 그래서 `전국`을 붙이지 않고 `상위 N%급`처럼 보통 사람과 견준 꼴로만 쓴다. `남들의 N분의 1`은 내림한 값이고, 20분의 1보다 작으면 비율로 바뀐다. `내 최다 입버릇`은 본인이 가장 많이 친 말이라는 뜻이지 방 안 순위가 아니다(예: `"상위 8%급"`, `"남들의 2.4배"`, `"하위 5%급"`, `"내 최다 입버릇"`, `"말풍선 10개 중 1개꼴"`). 견줄 근거가 없으면(항목 점수 칩 등) `null` |
| `line` | string | 한 줄(50자 이하, 2026-11-30 32자에서 45자로, 11차에 50자로 늘림). 관찰 한 문장과 펀치 한 문장을 마침표로 끊은 두 문장이다. 옛 결과는 32자 이하이거나 20자 이하 한 박자일 수 있다. 폭 320px에서 세 줄까지 허용하거나 글자 크기를 줄인다 |
| `dim_tag` | string 또는 null | 2026-12-02부터 늘 `null`이다(점수 장부라 리캡에서 뺐다). 그리지 않는다. 전에는 영역 태그였다. 칩이 가리키는 항목에 부호를 붙인다. 선물 받는 이유·살아남은 말은 `"공감 +"`, 점수 깎인 말은 `"존중 −"` 꼴이다. 항목 점수 칩은 그 항목, 지표·고마워·칭찬 입버릇 칩은 서버가 이어 둔 항목(물음표는 협력, 고마워는 존중 등)이다. 이어 둔 항목이 없는 칩은 `null`이라 태그 자리를 비운다 |

#### `CONCLUSION` 결론 카드

덱의 마지막 장이고 공유 기본 이미지다. 3초 안에 읽혀야 할 것은 구간 이름, 순위, 말풍선 세 가지다.

| 필드 | 타입 | 설명 |
| --- | --- | --- |
| `grade` | string | 구간 이름. 덱에서 가장 큰 글자다. 선물은 금색, 컷 아래는 밤하늘 톤 |
| `verdict`, `passed`, `grade_code` | | 배지와 색 |
| `title` | string | 밈형 칭호(8자 이하). `{title} · {archetype_name}` 한 줄로 쓴다 |
| `archetype_code`, `archetype_name` | string | 산타 유형. 이름은 늘 API 값을 찍는다 |
| `type_percent` | number 또는 null | 같은 유형 비율(%). 있으면 `이 유형 {type_percent}%` 칩을 단다 |
| `hero_quote` | string 또는 null | 대표 본인 말풍선. 근거 카드와 같을 수 있다. 13차(18판)부터 '짧은 말풍선' 대표 칩이면 두세 글자일 수 있다 |
| `hero_chip_text` | string 또는 null | 대표 칩. 대표 칩이 기록 카드나 근거 카드에 이미 나왔으면 요약 칸에도 특징에도 없는 다른 사실(예: `"ㅋㅎ 639개"`)을 싣고, 그런 사실이 없으면 `null`이다(2026-12-02 15차). 그때는 `hero_quote`와 칩이 다른 사실을 말할 수 있다 |
| `final_line` | string | 마지막 한 줄. 작가 글은 22자 이하지만 2026-11-30 12차, 작가 프롬프트 17판부터 서버가 순위 자리를 `rank_label`과 같은 순위(`참가자 4명 중 2등`, `전국 3등`)로 채워 보내 30자 안팎까지 길어질 수 있다. 13차(18판)부터는 대체 문장도 순위를 품어 거의 모든 덱이 순위를 담고, 순위는 문장 앞·가운데·끝 어디에나 온다(`참가자 4명 중 3등. 소감은 '헐' 한마디.`). 순위 반영 전(`ranking_pending`)에는 `곧 나올 등수`가 들어가고 다시 부르면 바뀐다. 두 줄까지 허용한다 |
| `santa_memo` | string | (2026-11-29 추가) 산타의 한마디(40자 이하). 13차(작가 프롬프트 18판)부터 칩 값의 수(`27번` 등)는 들어갈 수 있다. 대표 버릇을 받아 한 해를 묶는 맺음말이다. AI 문장이거나 서버 대체 문장이고, 옛 결과도 서버가 채워 늘 있다 |
| `cut_distance` | string | 칩 `컷 {cut_distance}`. 점수 칩은 `score_text`, 상위 비율 칩은 `top_percent`로 찍는다 |
| `band_position` | number | 6칸 미니 컷 표 띠에서 내 칸의 자리 |
| `friend_call` | string | 친구 소환 문구(2026-11-30 바뀜). 판정(선물·컷 아래)과 대화 종류(여럿·둘)마다 서버 후보 가운데 참가자마다 하나를 고른다. 예: 선물 "우리 방에서 나보다 착한 애 나와", 둘이 나눈 대화 선물 "너도 해 보고 몇 등인지 알려 줘"(2026-11-30 12차, 작가 프롬프트 17판: 둘 사이 순위처럼 읽히는 "둘 중 누가 더 착한지"를 뺐다), 컷 아래 "이 방에 내년 유망주 또 있음?"(2026-12-02 바뀜). 고정 문구로 가정하지 말고 받은 글자를 그대로 찍는다 |
| `band_tag` | string | 해시태그 낱말. `#산타컷 #{band_tag}`로 찍는다 |
| `highlights` | array | (2026-12-02 추가) 요약 칸 0~6개 `{label, value}`(16차에 4개에서 늘림). 말풍선 수, 방 지분(방 집계가 있으면 `{"label": "단톡 지분", "value": "41%"}`, 1:1은 `"내 말 지분"`), 최장 연속 일수(있으면), 그리고 기록 카드에 없는 사실 순이다(예: `{"label": "올해 ㅋㅎ", "value": "4,210개"}`). 모자랄 때만 기록 카드 사실로 채운다. 2×3 격자로 찍는다(4개 이하면 2×2). 조서 집계가 없으면 빈 배열이다 |

#### 타입 예시(TypeScript)

```ts
type RecapTop = { score_text: string; rank: number | null; top_percent: number | null };
type RecapCardBase = RecapTop & { index: number; width: 1080; height: 1920; rank_label: string };

type NumbersCard = RecapCardBase & {
  kind: "NUMBERS"; total: number | null; teaser: string; message_count: number;
  big_value: string; comparison: string | null; longest_streak_days: number | null; streak_line: string | null;
  santa_aside: string; details: string[];
};
type StatCard = RecapCardBase & {
  kind: "STAT"; total: number | null; stat: "TIME" | "HABIT" | "DAYS" | "STYLE" | string; metric_key: string;
  teaser: string; big_value: string; caption: string; comparison: string | null; secondary_line: string | null;
  santa_aside: string; chart: { type: "bar24" | "bar12" | string; values: number[]; highlight: number } | null;
  reveal: "COUNT_UP" | "SLOT" | "FLIP" | string; secondary_metric_key: string | null;
  details: string[]; ranking: string[];
};
type RecapBand = { code: string; label: string; range: string; current: boolean };
type VerdictCard = RecapCardBase & {
  kind: "VERDICT"; verdict: string; passed: boolean; score: number; cut: number;
  cut_distance: string; cut_distance_value: number; grade: string; grade_code: string;
  verdict_line: string; delivery_eta: string | null;
  delivery_label: string | null; stamp: string;
  teaser: string; band_position: number; bands: RecapBand[]; delivery_note: string | null;
};
type EvidenceCard = RecapCardBase & {
  kind: "REASON" | "CUT" | "KEEP"; ordinal: number; quote: string | null; chip_text: string;
  chip_note: string | null; label: string; line: string; dim_tag: null; kicker: string;
};
type PersonaCard = RecapCardBase & {
  kind: "PERSONA"; kicker: string; title: string; persona_line: string | null; traits: string[];
  archetype_code: string; archetype_name: string; type_percent: number | null;
  hero_quote: string | null; hero_chip_text: string | null;
};
type ConclusionCard = RecapCardBase & {
  kind: "CONCLUSION"; verdict: string; passed: boolean; grade: string; grade_code: string;
  band_tag: string; band_position: number; title: string; archetype_code: string; archetype_name: string;
  type_percent: number | null; hero_quote: string | null; hero_chip_text: string | null;
  final_line: string; santa_memo: string; cut_distance: string; friend_call: string;
  highlights: { label: string; value: string }[];
};
type RecapCard = NumbersCard | StatCard | EvidenceCard | PersonaCard | VerdictCard | ConclusionCard;

type RecapResponse = {
  assessment_id: string; skin: "GIFT" | "COAL"; score: number; score_text: string; share_text: string;
  rank: number | null; top_percent: number | null; ranking_pending: boolean; cards: RecapCard[];
};
```

#### 리캡 v11 새 필드 그리기

2026-11-29에 더한 필드다. 모두 **더하기만 한 필드**라 옛 클라이언트는 그대로 동작한다(모르는 필드를 무시하면 된다). 이름을 바꾸거나 뺀 필드는 없다.

| 카드 | 필드 | null | 예시 | 그리는 법 |
| --- | --- | --- | --- | --- |
| `VERDICT` | `rank_label` | 아님(2026-12-02부터, 순위 반영 전에는 `"곧 나올 등수"`) | `"전국 3등 · 상위 12%"`, `"참가자 4명 중 2등"`, `"전국 3등"` | 큰 도장처럼 크게 찍는다. 작은 상단 바에만 두지 않는다. 순위가 들어오면 다시 불러 바꿔 찍는다 |
| `VERDICT` | `delivery_label` | 가능(컷 아래, 순위 반영 전) | `"12월 25일 새벽 2:24"` | 날짜와 시각을 함께 `"12월 25일 새벽 2:24 굴뚝 도착"`처럼 찍고 아래에 재미있는 한 줄(예: "산타 썰매 배차 완료")을 둔다. 컷 아래 덱은 `null`이고 `delivery_note`를 그대로 찍는다(2026-12-02) |
| `VERDICT` | `stamp` | 아님 | `"겨우 실었다"` | 도장 문구. 판정 큰 글자 옆 도장에 쓴다 |
| `REASON`, `CUT`, `KEEP` | `chip_note` | 가능 | `"상위 8%급"`, `"남들의 2.4배"`, `"내 최다 입버릇"` | 칩 바로 아래에 작게 찍는다. `null`이면 그 줄을 비운다 |
| `REASON`, `CUT`, `KEEP` | `line`(바뀜) | 아님 | `"토요일 약속 잡자마자 물음표부터 돌렸음. 달력 앱보다 일 잘하는 사람이 등장함."` | 50자까지 오는 두 문장이다. 폭 320px에서 세 줄까지 허용하거나 글자 크기를 줄이고 말줄임하지 않는다 |
| `CONCLUSION` | `santa_memo` | 아님 | `"내년에도 물음표 살포 보이면 산타가 제일 먼저 답장한다."` | 손글씨 느낌의 "산타의 한마디" 메모로 찍는다. 결론 카드에도 순위를 크게 보인다 |

- 지금 프론트는 `delivery_eta`를 `formatKoreanDay`로 날짜만 보이고, 순위는 작은 상단 바에만 보인다. 운영자는 판정 카드의 순위와 도착 시각이 사라졌다고 느꼈다. `rank_label`과 `delivery_label`을 그대로 크게 찍으면 화면에서 날짜·시각을 따로 다듬지 않아도 된다.
- `chip_note`의 비율(`상위 8%급`)은 손으로 정한 기준 분포와 견준 값이다. 실제 참가자 순위인 `rank_label`(`전국 3등`)과 달리 "전국"을 붙이지 않는다.
- 근거 `line`의 첫 박자는 문장(`약속마다 물음표를 쏟는다. …`)이거나 쉼표로 잇는 명사구(`물음표 폭격, 방이 얼었다.`)다.
- 숫자가 든 글(`rank_label`, `delivery_label`, `chip_note`)은 모두 서버가 만든다. 화면에서 숫자를 새로 셈하거나 문구를 덧붙이지 않는다.
- 공유 링크 카드(2판)에도 `chip_note`, `santa_memo`가 실린다. 이 필드 전에 만든 링크에는 없다.

#### 그리는 규칙

- **9:16 한 장씩**: 카드 한 장이 화면 하나다. 좌우 넘김이나 세로 스냅으로 한 장씩 넘긴다.
- **상단 바는 모든 카드에**: 각 카드의 `rank_label`을 그대로 카드 위에 고정한다. 순위 반영 전에는 `"곧 나올 등수"`가 오니 그대로 찍고 5번(순위 기다리기)대로 다시 부른다.
- **모든 글을 보인다**: 받은 글·칩·숫자는 말줄임이나 접기 없이 다 보인다. 말풍선은 서버가 이미 20자로 잘라 보낸다.
- **토글 없음**: "농담 빼고 보기"와 점수·순위·칩을 가리는 토글은 두지 않는다.
- **스킨**: `skin`으로 배경과 색을 고른다. 탈락 세 등급(`ONE_STEP_SHORT`, `OFF_LIST`, `COAL`)은 모두 `COAL` 스킨이다.
- **공유 문구는 서버 것**: `share_text`를 그대로 쓴다. 화면에서 숫자나 닉네임을 덧붙인 문구를 만들지 않는다.
- **이름 가림은 서버가 한다**: 말풍선에는 이미 `○○`가 들어 있다. 화면에서 따로 지울 것은 없다.

#### 유형 이름 바꾸기(완료)

**서버 반영 완료(2026-11-27).** 유형 이름(`archetype_name`)이 아래 이름으로 바뀌었다. `archetype_code`는 그대로다. 옛 크리스마스 이름에서 온 코드라 이름과 뜻이 어긋나도 코드로만 쓴다.

| 항목 | 장난기 높음 | 장난기 낮음 |
| --- | --- | --- |
| 맞장구(공감) | 헐 먼저 치는 애 (`HOT_COCOA_COURIER`) | 읽씹 안 하는 애 (`FIREPLACE_KEEPER`) |
| 기 살려주기(응원) | 호들갑 원탑 (`CAROL_LEADER`) | 하트 먼저 누르는 애 (`TREE_TOP_STAR`) |
| 선 지키기(존중) | 웃긴데 무해한 애 (`MANNER_SNOWMAN`) | 선 안 넘는 애 (`GIFT_WRAPPER`) |
| 판 깔기(협력) | 갑자기 약속 잡는 애 (`RUDOLPH_DRIVER`) | 총대 메는 애 (`WORKSHOP_ELF`) |

균형형(네 항목 점수가 고르게 나온 사람): 평균이 높으면 육각형 인간(`SANTA_CANDIDATE`), 낮으면 ㅇㅇ만 치는 애(`GRINCH_APPRENTICE`).

컷 아래 덱 결론 카드는 차분한 쪽 이름을 싣는다. 장난기 높음 유형은 같은 항목의 장난기 낮음 이름으로, 육각형 인간은 ㅇㅇ만 치는 애로 바뀐다. 이미 만든 공유 링크는 만든 순간의 이름을 그대로 보여 줄 수 있다.

**프론트는 유형 이름을 하드코딩하지 않는다.** 화면은 늘 API의 `archetype_name`을 찍는다. 일러스트처럼 코드로 고르는 것은 `archetype_code`로 고르되, 모르는 코드면 기본 그림을 쓴다.

### 랭킹 `GET /v1/rankings`

- 로그인 없이 볼 수 있다. 내 순위 카드는 `GET /v1/me/result`로 따로 읽는다.
- 응답: `{ season_year, participant_count, computed_at, stage, rows[], next_cursor }`. 각 행은 `nickname`, `rank`, `tied`, `score_hundredths`, `eta_date`, `eta`다.
- `eta_date`는 `2026-12-26` 같은 `Asia/Seoul` 날짜다. `eta`는 더 쓰지 않는 필드로 늘 `null`이다(2026-11-17까지는 정확한 시각이었다). 행의 도착일은 `eta_date`로 보여준다.
- 한 번에 50줄이 온다. `더 보기`는 `next_cursor`를 `cursor` 쿼리로 보낸다. `next_cursor`가 `null`이면 마지막 페이지다.
- `cursor`는 불투명 문자열이다. 직접 만들지 말고 받은 값만 보낸다. 잘못된 값이나 2026-11-17 이전 형식(숫자)은 `400`(`INVALID_CURSOR`)이다.
- `cursor`에는 그 페이지의 순위 계산 시각이 들어 있다. 페이지 사이에 순위가 다시 계산되면 `409`(`RANKING_SNAPSHOT_CHANGED`)다. 이때는 목록을 비우고 `cursor` 없이 첫 페이지부터 다시 읽는다. 줄이 겹치거나 빠지지 않게 하려는 규칙이다.
- 순위는 서버가 변경 직후(1초쯤 모아서) 다시 계산하고, 첫 페이지는 계산 시각이 바뀌기 전까지 30초쯤 캐시한다. 새로 계산하면 캐시를 바로 버린다.
- 아직 순위가 없으면 `participant_count`는 `0`, `computed_at`은 `null`, `rows`는 빈 배열이다(빈 상태 화면).

### 공유 `POST /v1/shares`, `/s/{token}`

- 공유 링크는 만든 순간의 결과를 고정한다. 순위, 공동 순위, 계산 시각, 상태(`미리보기`·`시즌 확정`), 공유 시각을 그때 값으로 담는다.
- 카드 이미지와 공개 페이지는 공동 순위를 `공동 N위`로, 계산 시각과 공유 시각을 한국 시간으로 보여준다.
- 공개 페이지에는 `공유 당시 결과`와 공유 시각이 나온다. 주요 버튼은 `나도 산타컷 받아보기`다.
- 링크가 없거나 취소됐을 때 `Accept`에 `text/html`이 있는 요청은 `404`와 "더 이상 볼 수 없는 결과" HTML을 받는다. 시작 링크(`내 산타 점수 알아보기`)가 있다. 공개 페이지(`/s/{token}`)와 이미지(`/s/{token}/image.png`) 모두 같다. 브라우저 주소창에서 이미지 주소를 열 때도 `Accept`에 `text/html`이 들어가므로 이 HTML이 온다.
- 같은 경우 그 밖의 요청(`fetch`, `<img>` 등 `Accept`에 `text/html`이 없는 요청)은 지금처럼 `404` JSON(`SHARE_NOT_FOUND`)이다.
- 링크를 비활성화해도 이미 저장·전달된 이미지는 회수할 수 없다.
- 요청 본문은 생략할 수 있다. `{"include_quote": true}`를 보내면 내 한마디(`quote`)를 카드에 싣는다. 기본은 `false`다. 같은 결과로 이미 만든 링크가 있으면 그 링크(같은 토큰)를 돌려주되, 보낸 `include_quote`를 반영해 한마디를 넣거나 뺀다.
- 서버가 그리는 카드(PNG, 공개 페이지)에는 유형, 점수, 판정, 순위, 상위 %, 도착 예정일, 항목 막대 4개 요약, 배지 1개, 가장 약한 항목이 들어간다. 상대 말은 어떤 경우에도 들어가지 않는다.

#### 공유 카드 구성 안내

앱 안에서 카드를 직접 그릴 때도 같은 구성을 쓴다. 값은 `GET /v1/me/result`에서 읽는다.

| 자리 | 필드 | 비고 |
| --- | --- | --- |
| 유형 이름과 일러스트 자리 | `archetype.name`, `archetype.code` | 일러스트는 `code`별로 준비한다. 희귀도는 `archetype_share_percent` |
| 점수 | `score_hundredths` | 100으로 나눠 소수 둘째 자리 |
| 판정 | `verdict` | |
| 순위 | `rank`, `tied` | `공동 N위` |
| 상위 % | `top_percent` | `null`이면 비율만 숨김. 순위(`rank`)는 늘 보인다 |
| 도착 예정일 | `eta` | `Asia/Seoul` 날짜만(예: `12월 26일`). 남이 보는 카드라 시각은 넣지 않는다 |
| 항목 막대 4개 | `dimension_scores` | `label`과 `score` |
| 배지 1개 | `badges[0]` | 없으면 숨김 |
| 가장 약한 항목 | `weakest_dimension.label` | "아쉬운 항목" 같은 가벼운 문구 |
| 한마디(선택) | `quote` | 사용자가 켰을 때만. 기본은 끔 |

- 카드에는 상대 말을 넣지 않는다. 대화 원문은 `quote`(본인 말, 사용자 선택)만 쓴다.

#### 공유 링크 만들기(지금 동작함)

카톡·X 같은 메신저에 링크를 붙이면 미리보기(OG)가 뜨는 공유다. 서버가 맡는다.

1. CSRF 토큰을 받고(3절) `POST /v1/shares`를 부른다. 본문은 생략하거나 `{"include_quote": true}`다. 세션 쿠키가 필요하다.
2. 응답은 `{ token, url, imageUrl }`이다. `url`은 공개 페이지(`{APP_PUBLIC_BASE_URL}/s/{token}`), `imageUrl`은 1200×630 PNG(`/s/{token}/image.png`)다. 이 응답은 다른 응답과 달리 키가 camelCase(`imageUrl`)다.
3. 사용자에게 `url`을 공유한다. 메신저는 `/s/{token}` HTML의 `og:title`, `og:description`, `og:image`(1200×630), `twitter:card=summary_large_image`를 읽어 미리보기를 만든다. 링크 복사 버튼과 Web Share의 `url`에도 이 값을 쓴다.
4. 링크를 끄려면 `DELETE /v1/shares/{token}`(`204`)을 부른다.
5. 아직 순위가 없으면 `409 NO_RANKED_RESULT`다(8절). 공유 버튼을 잠시 숨기거나 조금 뒤 다시 부른다.

미리보기 PNG는 위 "공유 카드 구성 안내"의 기존 가로형 결과 카드(유형·점수·판정·순위·막대)다. 메신저 미리보기(OG)는 지금처럼 이 PNG 한 장이다.

공개 HTML 페이지(`/s/{token}`)는 링크를 만든 시점에 따라 두 가지로 보인다.

- 새 링크: `POST /v1/shares`를 부를 때 서버가 그 결과의 리캡 카드 전체를 함께 저장한다. 카드 수와 순서는 `GET /v1/me/recap`의 `cards`와 같다. 공개 페이지는 카드 장수, 목차, 모든 카드(판정·팩폭·쪽지·줄거리·유형·항목 막대)를 보여 준다. 2026-11-27 뒤에 만든 링크는 v9 덱 카드(판정, 산타컷 표, 근거 카드, 결론)를 저장하고 모든 카드에 순위 바를 붙인다. 2026-12-02 뒤에 만든 링크는 리캡 2판 덱(숫자, 기록, "산타 픽" 근거, 캐릭터, 미니 컷 표가 든 판정, 요약 칸이 든 결론)을 저장한다. 그 전 링크의 `CUTLINE` 카드는 저장한 그대로 보인다. 그 전에 만든 링크는 저장할 때의 옛 카드(판정·팩폭·쪽지·줄거리·유형·항목 막대) 그대로 보인다. 스크립트가 꺼져 있어도 모든 카드가 본문에 있고, 켜져 있으면 이전·다음 버튼과 좌우 방향키로 한 장씩 넘긴다. 기존 PNG와 요약은 「미리보기 이미지와 요약 보기」 안에 있다.
- 예전 링크(카드를 저장하기 전에 만든 링크)와 팩폭 문장이 없는 결과의 링크: 지금까지처럼 요약 페이지가 뜨고 PNG와 상세 요약은 「자세한 결과 보기」 안에 있다. 같은 결과로 다시 공유하면 같은 토큰에 카드가 채워진다.
- 요청 본문과 응답 형식은 바뀌지 않는다. 카드 내용은 서버가 만들며 프론트가 보내지 않는다. 카드에는 AI 문장과 서버 숫자만 들어가고 원문 대화, 상대 말, 참가자 목록은 들어가지 않는다.
- **프론트 안내 필요:** 링크를 가진 사람은 누구나 리캡 카드 전체를 볼 수 있다. 공유 버튼이나 공유 시트 근처에 "링크를 받은 사람은 리캡 카드를 모두 볼 수 있어요" 같은 안내를 넣는다. 링크를 끄려면 `DELETE /v1/shares/{token}`이다.

공개 페이지는 메인과 같은 흰색·먹색·빨강과 손글씨 제목을 쓴다. 응답에는 `Cache-Control: no-store`, `Referrer-Policy: no-referrer`, `Content-Security-Policy`(인라인 스크립트는 해시로만 허용, 글꼴은 공개 출처의 `/fonts`, 이미지는 같은 출처)가 붙는다. 이 HTML은 백엔드 템플릿이므로 변경 반영에는 백엔드 배포가 필요하다.

#### 공유 방식 나누기

| 공유 | 누가 | 상태 |
| --- | --- | --- |
| 인스타 스토리 9:16 이미지 | 프론트 | **프론트 작업.** 아래 방법대로 만든다 |
| 카톡·X 링크 미리보기(OG) | 서버 | **지금 동작함.** 위 "공유 링크 만들기" |
| OG 이미지·공개 페이지를 새 판정 모양으로 | 서버 | **예정(서버 작업 전).** 착한 아이/내년 유망주, 점수, 이유 인용 하나, 산타 일러스트로 다시 그린다 |
| 카카오톡 공유 버튼 | 프론트 | **프론트 작업.** Kakao JS SDK. 앱 키 등록이 필요하다 |
| 산타 일러스트 에셋 | - | 오너 결정 대기 |

인스타 스토리 이미지(프론트 작업):

- 화면에 그린 리캡 카드 DOM을 PNG로 뜬다(예: `html-to-image`). 크기는 1080×1920이다.
- 뜨기 전에 `await document.fonts.ready`로 글꼴을 기다린다. 기다리지 않으면 대체 글꼴로 찍힌다.
- 카드 안 이미지는 같은 출처에서 불러온다. 다른 출처 이미지는 캔버스가 오염돼 PNG를 만들 수 없다.
- `navigator.canShare({ files: [file] })`가 `true`면 `navigator.share({ files: [file], text })`로 넘긴다. `text`는 `share_text`다. 안 되면 이미지 내려받기로 대신한다.

카카오톡 공유 버튼(프론트 작업): Kakao Developers에 앱을 등록해 JavaScript 키를 받고, 플랫폼에 사이트 도메인(`santacut.me`, `dev.santacut.me` 등)을 넣는다. 버튼은 `POST /v1/shares`의 `url`을 링크로 쓴다. 미리보기 이미지를 SDK에 직접 넘길 때는 `imageUrl`을 쓴다.

함께 논의할 것: OG 이미지를 서버 대신 Next.js `next/og`로 그리는 방법도 있다. 프론트 팀과 정한다. 정하기 전까지는 서버의 `/s/{token}/image.png`가 기준이다.

## 8. 오류 응답

오류 응답 본문 형식은 Swagger의 `ApiErrorResponse` 스키마를 따른다. 엔드포인트별로 발생하는 상태 코드와 의미는 Swagger 각 API 설명에 있다. 화면 분기는 HTTP 상태가 아니라 `code`로 한다. `403`(CSRF 토큰 누락·불일치)과 없는 경로 같은 프레임워크 오류에만 `code`가 없다. 예외로 `413`은 프록시가 막으면 `code`가 없으므로 상태만 보고 `FILE_TOO_LARGE`로 다룬다.

| 기획 §5 상황 | 상태 | `code` | 비고 |
| --- | --- | --- | --- |
| 요청 형식 오류(본문 파싱·필드 검증 실패, 필수 헤더 누락, 잘못된 ID 형식) | `400` | `INVALID_REQUEST` | 화면 버그로 보고 입력을 유지한다 |
| 최근 기록·근거 부족(보낼 이벤트가 적음) | `400` | `INSUFFICIENT_EVENTS` | 20개 미만 |
| 한 번에 너무 많은 이벤트 | `400` | `TOO_MANY_EVENTS` | 이벤트 JSON 제출에서 2,000개 초과. 파일 업로드는 서버가 본인 2,000개·상대 포함 6,000개 안으로 골라 쓰므로 화면에서 다룰 일이 없다 |
| 이벤트 시각·글자 수 범위 밖 | `400` | `INVALID_EVENT_RANGE` | |
| 최근 기록·근거 부족(AI 판정) | - | 상태 조회의 `error_code` `INSUFFICIENT_EVIDENCE` | 작업은 `FAILED`로 끝난다 |
| 파일이 너무 큼 | `413` | `FILE_TOO_LARGE` | 20MB 초과. `code`가 없어도 같은 뜻 |
| 지원하지 않는 파일 형식(빈 파일·zip·바이너리) | `422` | `UNSUPPORTED_FILE_FORMAT` | 업로드 즉시 거절. 파일 다시 고르기 |
| 지원하지 않는 파일 형식(검증 중 발견) | - | 상태 조회의 `error_code` `UNSUPPORTED_FILE_FORMAT` | 인코딩·스키마 오류, 메시지 0개 |
| 본인 이름을 대화에서 못 찾음 | - | 상태 조회의 `error_code` `SPEAKER_NOT_IDENTIFIED` | 본인 다시 고르기 |
| 본인 메시지 부족 | - | 상태 조회의 `error_code` `INSUFFICIENT_EVENTS` | 올해(1월 1일부터) 본인 메시지 20개 미만 |
| AI 일시 오류 | - | 상태 조회의 `error_code` `ANALYSIS_FAILED`, `RETRY_EXHAUSTED` | 같은 작업 상태를 다시 확인한다 |
| 닉네임 형식 오류 | `400` | `INVALID_NICKNAME` | 등록·가용성 확인 공통. 닉네임 입력란에 표시 |
| 닉네임 동시 등록 충돌 | `409` | `NICKNAME_TAKEN` | 닉네임만 수정 |
| 지역 선택 오류 | `400` | `UNSUPPORTED_REGION` | 없는 코드이거나 하위 지역을 골라야 하는 시·도 |
| 요청 한도 초과 | `429` | `DAILY_USER_LIMIT` | 본문 `retry_at`(UTC)과 `Retry-After` 헤더(초)로 다시 가능한 시점을 안내 |
| 같은 네트워크(IP)의 요청이 너무 많음 | `429` | `CLIENT_RATE_LIMITED` | 참가 등록·분석 제출. 본문 `retry_at`과 `Retry-After`로 안내 |
| 요청 본문이 너무 큼 | `413` | `REQUEST_TOO_LARGE` | 파일 업로드가 아닌 본문 2MB 초과. 프록시가 막으면 `code`가 없다 |
| 원본 파일 접수가 몰림 | `503` | `UPLOAD_BUSY` | 같은 `Idempotency-Key`로 `Retry-After` 뒤 다시 올린다 |
| 세션 만료·쿠키 분실 | `401` | `NOT_AUTHENTICATED` | 공개 링크 보기 / 새 참여 안내 |
| 시즌 동결 | `409` | `SEASON_FROZEN` | 분석 요청·지역 변경 모두. 결과 보기 |
| 공유 비활성·존재하지 않음 | `404` | `SHARE_NOT_FOUND` | `Accept`에 `text/html`이 있는 `/s/{token}`·`/s/{token}/image.png` 요청은 JSON 대신 안내 HTML |
| 결과 없음 | `404` | `RESULT_NOT_FOUND` | 점수가 나온 심사가 없음 |
| 조서 없음 | `404` | `DOSSIER_NOT_FOUND` | `GET /v1/me/dossier`. 최신 결과에 조서가 없음. 시즌 마감 전이면 재업로드 안내, 마감 뒤에는 조서 없음 안내만 |
| 리캡 카드 없음 | `404` | `RECAP_NOT_FOUND` | `GET /v1/me/recap`. 최신 결과에 카드 문장이 없음(이 기능 전 결과). 덱 대신 기존 결과 화면, 시즌 마감 전이면 재업로드 안내 |
| 공유할 순위 없음 | `409` | `NO_RANKED_RESULT` | `POST /v1/shares`. 첫 순위 계산 전이면 공유 버튼을 숨기거나 잠시 뒤 다시 |
| 분석 작업 없음 | `404` | `NOT_FOUND` | `GET /v1/analyses/{id}`(없거나 남의 작업), `GET /v1/me/analysis`(낸 작업 없음) |
| 세션의 참가자가 지워짐 | `404` | `PARTICIPANT_NOT_FOUND` | 새 참여 안내 |
| 잘못된 Idempotency-Key | `400` | `INVALID_IDEMPOTENCY_KEY` | 키 생성 코드 버그 |
| 같은 키로 다른 요청 | `409` | `IDEMPOTENCY_CONFLICT` | 새 제출에는 새 키를 만든다 |
| 진행 상황 스트림이 꽉 참 | `503` | `ANALYSIS_STREAM_LIMIT` | 상태 GET 폴링(3초)으로 바꿔 계속 기다림. EventSource에서는 Retry-After 헤더를 직접 읽을 수 없음 |
| AI 모델 미설정 | `503` | `AI_NOT_CONFIGURED` | 지금은 분석을 받을 수 없다고 안내 |
| 랭킹 cursor 오류 | `400` | `INVALID_CURSOR` | 받은 `next_cursor`만 보낸다 |
| 페이지 사이에 순위가 다시 계산됨 | `409` | `RANKING_SNAPSHOT_CHANGED` | 목록을 비우고 `cursor` 없이 첫 페이지부터 다시 읽는다 |
| 지역을 너무 자주 바꿈 | `429` | `REGION_CHANGE_LIMITED` | 본문 `retry_at`과 `Retry-After`로 다시 가능한 시점을 안내 |
| 시즌 지역 변경 횟수 소진 | `429` | `REGION_CHANGE_SEASON_LIMIT` | 이번 시즌에는 더 바꿀 수 없다고 안내(`retry_at` 없음) |

## 9. 요청 한도

| 대상 | 한도 | 넘으면 |
| --- | --- | --- |
| 분석 제출(`POST /v1/analyses`·`/files` 합산) | 참가자당 최근 24시간 3회 | `429` `DAILY_USER_LIMIT`. 본문 `retry_at`과 `Retry-After`(초) |
| 참가 등록(`POST /v1/participants`) | IP당 1시간 60회 | `429` `CLIENT_RATE_LIMITED`. 본문 `retry_at`과 `Retry-After`(초) |
| 분석 제출(IP 단위, `POST /v1/analyses`·`/files` 합산) | IP당 24시간 100회 | `429` `CLIENT_RATE_LIMITED`. 본문 `retry_at`과 `Retry-After`(초) |
| 지역 변경(`PATCH /v1/me/region`) | 참가자당 최근 24시간 2회, 시즌 5회(같은 지역은 세지 않음) | `429` `REGION_CHANGE_LIMITED`(본문 `retry_at`과 `Retry-After`) 또는 `REGION_CHANGE_SEASON_LIMIT`(`retry_at` 없음) |
| 원본 파일 | 20MB | `413` `FILE_TOO_LARGE` |
| 원본 파일 동시 접수 | 서버 전체 2개 | `503` `UPLOAD_BUSY`. `Retry-After` 10초 |
| 파일이 아닌 요청 본문 | 2MB | `413` `REQUEST_TOO_LARGE` |
| 이벤트 JSON | 20~2,000개, 이벤트당 1~2,000자, 합계 200,000자 | `400` |
| 진행 상황 스트림 | 참가자당 1개(새로 열면 이전 것이 닫힘), 서버 전체 200개, 연결당 5분 | `503` `ANALYSIS_STREAM_LIMIT`. `Retry-After` 30초 |
| 순위표 | 한 페이지 50줄 | `next_cursor`로 다음 페이지 |

IP 한도는 서버 메모리에서 센다. 같은 키로 다시 보낸 제출(`Idempotency-Key` 재전송)은 한도를 새로 쓰지 않고 처음 작업을 돌려준다. 원본 파일은 한도를 먼저 확인하고 나서 내용을 읽으므로, 한도에 걸린 요청은 파일 검사(`422`)보다 `429`가 먼저 온다.
