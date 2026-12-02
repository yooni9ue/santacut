# 프론트엔드 할 일

마지막 갱신 **2026-12-02**(컷 아래 덱 석탄 문구 빼기, COAL 스킨 밤하늘 톤, 리캡 기록 카드 `STAT` 추가, 리캡 2판 덱 모양: `PERSONA`·판정 미니 표·요약 칸·키커, `CUTLINE` 은퇴, 캐릭터 한 줄 `persona_line` 채움, 판정 한 줄 28자)

프론트 팀이 해야 할 일을 한곳에 모은 살아 있는 목록이다. 백엔드 변경과 GTM(출시) 계획에서 생긴 프론트 작업을 우선순위별로 적는다. API 요청·응답의 자세한 규칙은 [프론트엔드 API 연동 가이드](api/frontend-api-guide.md)가 기준이고, 이 문서는 그 절을 링크만 한다.

## 사용법

- **항목 추가**: 백엔드·GTM PR이 프론트 작업을 만들면, 그 PR 안에서 이 문서에 항목을 추가하고 맨 위 「마지막 갱신」 날짜를 바꾼다.
- **항목 형식**: 무엇을 / 왜(근거 PR·문서) / 어디(파일·경로·API 필드) / 기한·관련 관문 / 상태 체크박스.
- **끝냈을 때**: 프론트가 끝내면 체크박스를 `[x]`로 바꾸고 날짜와 PR 번호를 붙인 뒤 「완료」 절로 옮긴다.
- **상태를 바꾸는 곳은 이 문서 하나다.** API 가이드 체크리스트는 계약 요구사항 목록이고 이 문서를 링크한다. 두 곳에서 따로 체크해 어긋나지 않게, 진행 상태는 여기서만 바꾼다.
- **관문**: D1~D5는 Day-0 관문(모든 채널 공통, [GTM 05](../gtm/05-december-calendar.md) 0절), G1~G5는 광고 관문([GTM 03](../gtm/03-meta-ads-plan.md) 0절)이다. 진행 현황은 [GTM STATUS](../gtm/STATUS.md)에 있다.
- **"백엔드 PR 머지 후"** 표시는 백엔드 변경이 아직 `develop`에 들어오지 않았다는 뜻이다. 머지되면 표시를 지운다.

## 출시 막힘(P0)

이 절이 끝나기 전에는 어떤 채널에도 서비스 링크를 내보내지 않는다.

- [ ] **동의 화면 문구를 실제 처리와 맞춘다**
  - 왜: 지금 문구 "선택한 본인 화자의 메시지만 분석해요."는 사실과 다르다. 상대 메시지도 이름을 `상대`(단체방은 `상대1`, `상대2`)로 바꿔 Google Gemini에 보낸다. 상대 동의를 권하는 배려 문구도 반드시 함께 보여야 한다. 근거: [API 가이드 6.1절과 체크리스트 「동의 문구」](api/frontend-api-guide.md#프론트-반영-체크리스트-백엔드-계약-요구사항), [GTM 07 §1·§2](../gtm/07-risk-and-compliance.md), GTM 06 B1
  - 함께 넣을 것(2026-12-02 13차): 리캡 숫자 비교를 위해 상대 메시지에서 센 개수(방 말풍선 수, 사람 수, 시간대별 개수, 내 입버릇을 상대가 쓴 횟수)를 결과와 함께 보관한다는 한 줄. 상대 말 원문과 이름은 보관하지 않는다. 문구 제안: "리캡 숫자 비교를 위해 상대방 메시지는 개수만 세어 보관해요(내용과 이름은 보관하지 않아요)."
  - 어디: `frontend/src/components/flow/screens.tsx:127`(`/review` 동의 화면의 `flow-privacy` 목록)
  - 넣을 내용(초안, 법률 검토 필요): 고른 대화방의 올해 대화(상대 메시지 포함)를 Google Gemini가 읽고 채점하며 채점 뒤 지운다. 상대 이름은 가려서 보낸다. 배려 문구 "상대 메시지도 함께 AI에 전달돼요. 상대가 원하지 않을 만한 대화방은 올리지 말아 주세요."
  - 함께 고칠 것: 분석 범위 "최근 90일"을 "올해 1월 1일부터"로 바꾼다. `frontend/src/lib/analyses.ts:63`의 `INSUFFICIENT_EVENTS` 안내에 "최근 90일"이 남아 있다. 상한 표기는 "본인 메시지 2,000개(상대 포함 6,000개)"다(API 가이드 체크리스트 「분석 범위 표기」).
  - 기한·관문: 12/1, **D2**
- [ ] **개인정보 처리방침·이용약관 페이지와 쿠키·추적 고지**
  - 왜: 프론트에 처리방침·약관 경로나 링크가 없는데 GA4는 이미 켜져 있다. 그래서 처리방침 게시가 Day-0 관문 D5가 됐다. Pixel(G3)과 AdSense 승인도 이 페이지가 있어야 한다. 근거: [GTM 06](../gtm/06-measurement.md) N8·N10, [AdSense 연동 가이드 1·5절](development/adsense-guide.md)
  - 어디: 새 경로(예: `/privacy`, `/terms`), 모든 화면 푸터 링크. 고지 항목은 GA4, Meta Pixel(도입 시), Google AdSense(도입 시)의 수집 도구·사업자·항목·거부 방법이다.
  - 기한·관문: 12/3, **D5**(미통과면 유료 광고도 집행하지 않는다)
- [ ] **운영 API 주소와 도메인 연결**
  - 왜: 운영 공개(D1)의 프론트 쪽 몫이다. 근거: [API 가이드 체크리스트 「API 주소」「도메인 연결」, 0절](api/frontend-api-guide.md#프론트-반영-체크리스트-백엔드-계약-요구사항), [Vercel 배포](../frontend/docs/deployment.md)
  - 어디: Vercel Production `BACKEND_ORIGIN=https://api.santacut.me`(운영 서버를 켠 뒤), Settings → Domains에 `santacut.me`, `www.santacut.me`
  - 기한·관문: 12/1, **D1**(백엔드 운영 서버 켜기에 달림)

- [ ] **리캡 덱을 서버 2판에 맞춘다(배포 순서 주의)** (2026-12-02 추가, 리캡 v2 S3)
  - 무엇을: 아래 세 항목(`NUMBERS`, `STAT`, 리캡 2판 덱 모양)을 함께 끝낸다.
  - 왜 P0인가: 백엔드가 먼저 배포돼도 깨지지는 않는다. 지금 프론트는 모르는 `kind`를 건너뛰기 때문이다(`results.ts`의 `recapKinds`). 대신 새 덱에서 `NUMBERS`·`STAT`·`PERSONA`가 모두 빠져 실시간 덱이 근거 두 장, 판정, 결론 **네 장만** 보이고, `CUTLINE`도 더 오지 않는다. 프론트가 세 종류를 그릴 때까지 리캡이 빈약해 보이므로 공개 채널에 리캡을 내보내기 전에 끝낸다.
  - 배포 순서: 백엔드 먼저 배포해도 된다. 그 뒤 프론트를 최대한 빨리 배포한다. 프론트를 먼저 배포하면 옛 응답(`CUTLINE` 포함)도 그대로 그려야 하니 `CUTLINE` 분기를 지우지 않는다.

- [ ] **숫자 카드 `NUMBERS`를 두 박자로 그린다** (백엔드 PR 머지 후)
  - 무엇을: 덱 맨 앞(`index` 0)에 오는 숫자 카드를 그린다. 첫 박자에는 `teaser`("올해 단톡방에 보낸 말풍선은…")만 띄우고 약 1.2초 뒤 `big_value`("3,412개")가 별 터짐(스타버스트)이나 배지 모양 안에서 튀어나오듯 커진다. 이어서 `comparison`, `streak_line`, `santa_aside`를 차례로 보인다. 화면을 누르면 연출을 건너뛰고 마지막 상태로 간다. `prefers-reduced-motion: reduce`면 연출 없이 마지막 상태를 바로 그린다. 저장 PNG는 늘 마지막 상태(모든 글이 보이는 모습)로 뜬다.
  - 값 규칙: 글은 모두 서버 값을 그대로 찍는다. `comparison`·`streak_line`은 `null`일 수 있으니 그 줄만 비운다(보통보다 적게 보낸 사용자는 깎아내리지 않으려고 `comparison`이 늘 `null`이다). 숫자를 화면에서 다시 세거나 문구를 덧붙이지 않는다. 순위는 다른 카드처럼 상단 바에 `rank_label`을 그대로 찍는다(오너 규칙, 숨기지 않는다).
  - 함께 고칠 것: `recapCardName`(`result-extras.tsx:168`)에 `NUMBERS` 키커(예: "올해의 숫자")를 더한다. 지금 코드는 모르는 종류를 건너뛰어 깨지지는 않지만, 그대로 두면 카드가 안 보이고 `VERDICT`가 `index` 1로 온다. 첫 카드를 `index === 0`이나 `kind === "VERDICT"`로 가정하는 곳(첫 장 이동, 진행 표시, e2e)이 있으면 고친다. 저장 이미지 장수("전체 N장")도 한 장 늘어난다. 저장 PNG 파일 이름은 `index`나 `kind`가 아니라 화면에 그린 배열 순서(1부터)로 매긴다. 그래야 건너뛴 카드가 있어도 이름에 빈 번호가 생기지 않는다.
  - 왜·어디: YouTube Recap 2026처럼 숫자를 먼저 보여 주고 판정은 그다음에 둔다([디자인 문서 레퍼런스](../frontend/docs/design/result-recap.md#레퍼런스)). 필드는 [API 가이드 7절 `NUMBERS` 숫자 카드](api/frontend-api-guide.md#numbers-숫자-카드)에 있다. 고칠 곳은 `frontend/src/components/flow/result-extras.tsx`의 `RecapContent`·`recapCardName`, `frontend/src/lib/results.ts` 타입이다.
  - 기한: 공개 런칭 전(12/3)이 좋고, 늦어도 첫 리빌 릴스 촬영 전
- [ ] **기록 카드 `STAT`을 숫자 카드 컴포넌트로 그린다** (백엔드 PR 머지 후, 2026-12-02 추가)
  - 무엇을: `NUMBERS` 뒤, 근거 카드 앞에 오는 기록 카드(많아야 세 장)를 그린다. `stat`이 `TIME`·`HABIT`·`DAYS`·`STYLE` 가운데 무엇이든 필드 모양이 같으니 `NUMBERS` 두 박자 컴포넌트를 그대로 쓴다. 첫 박자에 `teaser`만 띄우고 약 1.2초 뒤 `big_value`를 터뜨린 다음 `caption`, `comparison`, `secondary_line`, `santa_aside`를 차례로 보인다. 누르면 건너뛰고 `prefers-reduced-motion: reduce`면 연출 없이 그린다. 저장 PNG는 마지막 상태다.
  - 연출: `reveal`이 `COUNT_UP`이면 숫자를 올리고, `SLOT`이면 슬롯처럼 돌리고, `FLIP`이면 카드를 뒤집어 `big_value`를 보인다. 모르는 값이면 연출 없이 그린다.
  - 그래프: `chart`가 있으면(`TIME`은 `bar24`, `DAYS`는 `bar12`) 큰 값 아래에 작은 막대로 그리고 `highlight` 칸만 강조색으로 칠한다. 축 글자는 없어도 된다. `chart`가 `null`이면 그래프 자리를 비우지 말고 줄을 위로 당긴다.
  - 모르는 `stat`: 앞으로 종류가 늘 수 있으니 `stat` 값으로 분기하지 말고 같은 모양으로 그린다. 키커가 필요하면 "올해의 기록" 하나로 둔다.
  - 값 규칙: 글은 모두 서버 값을 그대로 찍는다. `comparison`, `secondary_line`, `chart`는 `null`일 수 있으니 그 줄만 비운다. 숫자를 화면에서 다시 세거나 비교 문구를 덧붙이지 않는다. `metric_key`와 `secondary_metric_key`는 분석용이라 화면에 찍지 않는다. `big_value`가 횟수 없이 입버릇만 올 수 있고(긴 입버릇), 그때 횟수는 `secondary_line`에 있다. 순위는 다른 카드처럼 상단 바에 `rank_label`을 그대로 찍는다(오너 규칙).
  - 함께 고칠 것: `recapCardName`(`result-extras.tsx`)에 `STAT` 키커를 더한다. 덱이 아홉 장까지 늘 수 있으니 진행 표시와 저장 이미지 장수를 고정값으로 두지 않는다. `VERDICT`의 `index`를 1로 가정하지 않는다.
  - 왜·어디: YouTube Recap 2026처럼 판정 전에 올해의 기록을 여러 장 보여 준다(리캡 v2 S1). 필드는 [API 가이드 7절 `STAT` 기록 카드](api/frontend-api-guide.md#stat-기록-카드)에 있다. 고칠 곳은 `frontend/src/components/flow/result-extras.tsx`의 `RecapContent`·`recapCardName`, `frontend/src/lib/results.ts` 타입이다.
  - 기한: `NUMBERS` 카드 작업과 함께
- [ ] **리캡 2판 덱 모양으로 그린다** (백엔드 PR 머지 후, 2026-12-02 추가)
  - 무엇을: 덱 순서가 숫자 → 기록(최대 3) → 근거(2) → 캐릭터 → 판정 → 결론으로 바뀌었다. 판정은 끝에서 두 번째다. 아래 다섯 가지를 한다.
    - **`CUTLINE` 카드 빼기**: 새 응답에는 `CUTLINE`이 오지 않는다. 실시간 덱(`RecapContent`)에서 따로 그리는 산타컷 표 카드를 빼고 표는 판정 카드 안 미니 표로 옮긴다. `result-extras.tsx`의 `CUTLINE` 분기와 `results.ts` 타입은 옛 응답 대비로 남겨도 되지만 새 덱에서 그 카드를 기다리지 않는다. 공유 링크의 옛 `CUTLINE` 카드는 서버 공개 페이지가 그리니 프론트 일은 없다.
    - **판정 카드 미니 표**: `VERDICT`에 `teaser`(`"그래서 산타의 올해 판정은…"`), `bands`, `band_position`, `delivery_note`가 온다. `teaser`를 먼저 띄우고 `verdict` 큰 글자를 드러내되 덱 첫 장일 때보다 가볍게 그린다. `bands` 여섯 칸을 작은 표로 그리고 `current` 칸만 밝힌다. 컷 아래 덱은 `delivery_label`이 `null`이고 `delivery_note`(`"선물은 내년 크리스마스로 예약됨"`)를 그대로 찍는다. 화면에서 "석탄은 택배로 감" 같은 대체 문구를 만들지 않는다.
    - **판정 한 줄 길이**(2026-12-02 추가, 작가 프롬프트 20판): `VERDICT`의 `verdict_line` 상한이 24자에서 28자로 늘었다. 지금 `flow-recap-line`은 줄 수 제한 없이 줄바꿈되므로 코드 변경은 없을 수 있다. 360px 폭에서 28자 한 줄 평이 두 줄로 깨지지 않고 보이는지, 공유 이미지(`flow-recap-export`)에서 넘치지 않는지 확인한다. 말줄임(`line-clamp`)을 걸지 않는다.
    - **캐릭터 카드 `PERSONA`**: 키커 `kicker`(`"올해의 단톡 캐릭터"`), 큰 칭호 `title`, 한 줄 `persona_line`, 특징 `traits`(0~3줄), 산타 유형(`archetype_name`, `type_percent`), 대표 말풍선(`hero_quote`)을 그린다. `persona_line`은 작가 프롬프트 19판부터 채워 온다(12~30자 한 문장, 2026-12-02 추가). 19판 전 결과이거나 검증에 떨어지면 `null`이라 그 줄만 비운다. 특징은 칩 모양 세 줄로 찍는다.
    - **결론 카드 요약 칸**: `CONCLUSION`의 `highlights`(0~4칸 `{label, value}`)를 2×2 격자로 그린다. 이 카드가 공유 기본 이미지라 한 해가 한 화면에 담기게 한다. 빈 배열이면 격자를 그리지 않는다.
    - **근거 카드 키커**: `REASON`·`CUT`·`KEEP`의 새 필드 `kicker`(`"산타 픽 · 인정 부문"`(2026-12-02 15차에 `"훈훈 부문"`에서 바꿨다. 서버 문자열을 그대로 찍으면 프론트 작업은 없다), `"산타 픽 · 뻔뻔 부문"`, `"산타 픽 · 의외 부문"`)를 그대로 찍고 `recapCardName`이 만들던 `"점수 깎인 말 {n}"` 같은 키커를 쓰지 않는다. `dim_tag`는 늘 `null`이라 태그 자리를 그리지 않는다.
    - **대표 칩 되풀이 막기(15차)**: 대표 칩이 기록 카드나 근거 카드에 이미 나왔으면 `PERSONA`의 `hero_chip_text`는 `null`이고, `CONCLUSION`의 `hero_chip_text`는 대표 말풍선과 다른 사실(예: `"ㅋㅎ 639개"`)이거나, 쓸 사실이 없으면 `null`일 수 있다. `NUMBERS`의 `comparison`은 단톡이면 늘 방 순위(`"6명 중 5위 · 말은 아껴 씀"`)를 싣는다(서버 문자열 그대로 찍으면 작업 없음). `PERSONA`는 `hero_chip_text`가 `null`이어도 칩 자리 없이 그린다. 칩을 말풍선의 근거처럼 붙여 그리지 않는다.
  - 함께 고칠 것: 판정 카드를 `index` 1이나 덱 앞쪽으로 가정하는 곳(첫 장 이동, 진행 표시, e2e `result.spec.ts`)을 고친다. 덱은 4~9장이다. `results.ts`의 `recapKinds`에 `PERSONA`를 더한다(지금은 모르는 종류로 건너뛴다). 순위는 모든 카드 상단 바에 `rank_label`을 그대로 찍는다(오너 규칙, `PERSONA` 포함).
  - 왜·어디: 리캡을 "선물 못 받은 판정"이 아니라 YouTube Recap 같은 올해의 단톡 리캡으로 바꾼다(리캡 v2 S3, 오너 방향 2026-12-02). 필드는 [API 가이드 7절 리캡 2판 덱 모양](api/frontend-api-guide.md#리캡-2판-덱-모양)에 있다. 고칠 곳은 `frontend/src/components/flow/result-extras.tsx`의 `RecapContent`·`recapCardName`·판정·결론 카드, `frontend/src/lib/results.ts` 타입이다.
  - 기한: `NUMBERS`·`STAT` 카드 작업과 함께

## 출시 전 필요(P1)

- [ ] **순위를 항상 보여 준다(오너 규칙)**
  - 무엇을: 참가자 수와 상관없이 모든 카드(상단 바, 판정 카드, 산타컷 표 칩, 결론 카드)에 순위를 찍는다. 순위 글은 화면에서 `전국 {rank}등 · 상위 {top_percent}%`로 직접 만들지 말고 서버의 `rank_label`을 그대로 찍는다. 참가자 100명 미만이면 `top_percent`가 `null`이고 `rank_label`은 `참가자 N명 중 M등`으로 온다. 순위를 숨기는 분기나 순위 없는 변형을 두지 않는다.
  - 왜: 오너 결정(2026-11-30, [GTM STATUS 결정 기록](../gtm/STATUS.md)). API 가이드 체크리스트 「작은 모집단 순위 표시」「산타컷 표 아래 순위 칩」 항목과 7절 그리는 규칙.
  - 어디:
    - `frontend/src/components/flow/result-extras.tsx:242` 상단 바: 지금 `전국 {rank}등`을 손으로 만든다. 작은 방에서는 `참가자 4명 중 2등` 대신 `전국 2등`으로 읽힌다. `rank_label`로 바꾸고, `rank == null`일 때의 "순위 계산 중" 글 대신 스켈레톤을 둔다.
    - `frontend/src/components/flow/result-extras.tsx:226` 결론 카드 칩: `top_percent`가 있을 때만 `상위 N%` 칩을 찍고 순위 칩이 없다. `rank_label` 칩을 더한다.
    - API: `GET /v1/me/recap`의 모든 카드(2026-12-02부터 `NUMBERS`·`STAT`·`REASON`·`CUT`·`KEEP`·`PERSONA`·`VERDICT`·`CONCLUSION` 모두), 필드 `rank_label`, `rank`, `top_percent`. `rank_label`은 늘 있고 순위 반영 전에는 `null` 대신 `"곧 나올 등수"`다. 지금 상단 바(`result-extras.tsx:251`)가 모든 카드에서 `card.rank_label`을 읽으므로 서버 쪽 빈칸은 더 없다. 대기 중 모양(`is-pending` 등)은 `rank_label`이 비었는지가 아니라 `recap.ranking_pending`으로 고른다. 라벨은 이제 `null`이 아니라서 지금 조건(`card.rank_label ? undefined : "is-pending"`)으로는 대기 모양이 켜지지 않는다
  - 기한·관문: 공개 런칭 전(12/3). 모든 소재에 순위를 넣기로 했으므로 D3 실기기 검증 화면에도 보여야 한다
- [ ] **리캡 v11 새 필드 그리기**
  - 무엇을: 판정 카드 `rank_label`·`delivery_label`·`stamp`를 크게 찍는다(컷 아래 덱은 `delivery_label`이 `null`이니 도착 칩만 뺀다). 근거 카드 칩 아래 `chip_note`, 결론 카드 `santa_memo`(40자 이하).
  - 왜·어디: API 가이드 체크리스트 「리캡 판정 카드 순위·도착 크게 보이기」「근거 카드 칩 아래 비교 문구」「결론 카드 산타의 한마디」, 7절 「리캡 v11 새 필드 그리기」
  - 기한·관문: 공개 런칭 전(12/3). 리빌 릴스·샘플 카드 소재가 이 화면으로 찍힌다
- [ ] **컷 아래 덱에서 석탄 문구 빼고 COAL 스킨을 밤하늘 톤으로**(백엔드 PR 머지 후)
  - 무엇을: 화면에 손으로 넣은 석탄·나쁜 아이 문구를 지우고 서버 글자(`verdict`, `grade`, `stamp`, `band_detail`, `friend_call`, `share_text`)만 찍는다. 컷 아래 덱 큰 글자는 서버가 `"내년 유망주"`로 보낸다. `skin: "COAL"`은 스킨 코드로만 쓰고 석탄색(`#262523`, `#3a3835`) 대신 밤하늘 톤(남색 바탕, 별빛 포인트)으로 다시 칠한다. 화면에서 문구로 분기하지 않는다.
  - 왜: 오너 지시(2026-12-02) "석탄 노잼. 못 받는 것에 중점 두지 마. 리캡 느낌." 서버 문구는 [API 가이드 7절 「컷 아래 덱 문구」](api/frontend-api-guide.md#컷-아래-덱-문구)에 있다. 점수·컷·등급 코드·순위는 그대로다. 결정 기록은 [GTM STATUS](../gtm/STATUS.md)에 있다.
  - 어디:
    - `frontend/src/components/flow/result-extras.tsx`의 판정 배지가 `card.passed ? "GIFT" : "COAL"`을 글자로 찍는다. 스킨 코드를 사용자에게 보이지 않게 지우거나 서버 `stamp`로 바꾼다.
    - `frontend/src/app/(flow)/flow.css`의 `.is-coal` 석탄색을 밤하늘 톤으로 바꾼다.
    - `VERDICT`의 `delivery_label`이 `null`일 때(컷 아래 덱) 도착 칩만 뺀다. 석탄 대체 문구는 넣지 않는다.
    - 테스트 고정값: `frontend/src/components/flow/result-extras.test.tsx:13`과 `frontend/e2e/result.spec.ts:60`의 옛 구간 이름(`굴뚝 앞 유턴`, `명단에 없음`, `석탄 당첨`)을 새 이름(`내년 맨 앞줄 대기`, `내년 다크호스`, `대기만성형`)으로 바꾸고, `verdict_line` 예시 "나쁜 아이냐고? 아뇨."도 고친다. 컷 아래 덱 예시(`verdict: "내년 유망주"`, `skin: "COAL"`)를 하나 더한다.
  - 지킬 것: 이미 저장한 공유 덱(`/s/{token}`)은 저장 당시 문구(`나쁜 아이`, `석탄 당첨`)를 그대로 보여 준다. 변환하지 않는다. 서버 공유 페이지(`share-deck.html`)의 `.skin-coal` 색은 이번에 바꾸지 않았다.
  - 기한·관문: 공개 런칭 전(12/3). 리빌 릴스·샘플 카드 소재가 이 화면으로 찍힌다
- [ ] **근거 문장 길이 대응(50자)**
  - 무엇을: 근거 카드 `line`이 50자까지 오는 두 문장(관찰. 펀치.)이다(리캡 11차에서 45자에서 늘림). 폭 320px에서 세 줄까지 허용하거나 글자 크기를 줄여 말줄임 없이 넣는다.
  - 왜: API 가이드 7절 근거 카드 `line` 설명(50자, 2026-11-30), 리캡 11차 PR
  - 어디: `REASON`, `CUT`, `KEEP` 카드의 `line`
  - 기한: 공개 런칭 전(12/3)
- [ ] **선물 덱에 `CUT` 카드가 0장일 때**
  - 무엇을: 선물 덱의 점수 깎인 말(`CUT`) 카드는 0~2장이다(API 가이드 7절, 리캡 11차). 17판부터 서버가 나쁜 버릇 칩이 없는 덱에도 '굳이 하나 꼽자면' 카드를 만들고, 13차(작가 프롬프트 18판)부터는 깎인 말이 한 장도 없는 덱에 놓을 수 있는 버릇이 셋 이상이면 중립 칩으로도 한 장을 더해 0장은 더 드물다. 붙일 칩·말풍선이 없으면 아직 나온다. 빈 자리나 깨진 넘김 없이 선물 받는 이유 다음 카드(캐릭터 또는 판정)로 이어지게 한다.
  - 기한: 공개 런칭 전(12/3)
- [ ] **결론 카드 `final_line`이 순위를 품는다**
  - 무엇을: 작가 프롬프트 17판부터 `CONCLUSION`의 `final_line`에 서버가 순위를 넣어 보낸다(예: `"'빨리' 41번 쳤는데 참가자 4명 중 4등."`). 13차(18판)부터는 거의 모든 덱의 `final_line`이 순위를 품는다(대체 문장도 순위 꼴로 채운다). 순위 자리는 문장 앞·가운데·끝 어디에나 올 수 있다(`"참가자 4명 중 3등. 소감은 '헐' 한마디."`). 순위 반영 전(`ranking_pending: true`)에는 `"곧 나올 등수"`가 들어가고, 순위가 들어온 뒤 다시 부르면 바뀐다. 화면에서 `final_line`을 고정 글로 캐시하지 말고 `rank_label`과 함께 다시 불러 찍는다. 22자를 넘을 수 있어(많아야 30자 안팎) 두 줄까지 허용한다.
  - 왜: API 가이드 7절 결론 카드 `final_line` 설명(2026-11-30, 17판·18판), 리캡 12차·13차 PR
  - 어디: `CONCLUSION` 카드 `final_line`(`result-extras.tsx`의 결론 카드)
  - 기한: 공개 런칭 전(12/3)
- [ ] **숫자 카드에 방 순위·지분을 그릴지 정한다** (선택, 백엔드 13차 PR 머지 후, 2026-12-02 추가)
  - 무엇을: `NUMBERS`에 nullable `room_member_count`, `room_rank`, `room_share_percent`가 새로 온다. `comparison` 글에 이미 담겨(`"방 평균의 2.4배 · 5명 중 1위"`, `"대화의 58%가 내 말"`) 지금 화면은 고칠 것이 없다. 숫자를 따로 연출하고 싶을 때만 쓴다. 옛 결과는 세 필드가 `null`이다.
  - 왜·어디: 13차 판정에서 방과 견준 숫자가 가장 큰 개선으로 꼽혔다. 필드는 [API 가이드 7절 `NUMBERS` 숫자 카드](api/frontend-api-guide.md#numbers-숫자-카드), 타입은 `frontend/src/lib/results.ts`.
  - 기한: 공개 런칭 뒤 언제든

- [ ] **모든 카드와 저장 PNG에 브랜드·주소 꼬리표**
  - 무엇을: 카드 아래쪽 한 줄 왼쪽에 "산타컷" 워드마크, 오른쪽에 `santacut.me`를 둔다. 화면 카드와 저장 PNG(현재 카드 저장, 전체 N장 저장) 모두에 넣는다. 캡처가 스토리로 돌아다녀도 어디서 왔는지 보이게 하려는 것이다. 주소는 운영 도메인 `santacut.me`로 고정하고 개발 서버 주소나 공유 토큰은 넣지 않는다.
  - 지금 상태(코드 대조, 2026-12-02): `result-extras.tsx:251` 카드 위쪽 왼쪽에 "산타컷" 글자가 있고 아래쪽(`flow-recap-card-bottom`)에는 `SANTA CUT · CHRISTMAS 2026`만 있다. 주소는 어느 카드에도 없고 `result-share.tsx`의 공유 경로도 PNG에 주소를 넣지 않는다. 아래쪽 줄을 "산타컷 … santacut.me"로 바꾸는 일이 남았다.
  - 어디: `frontend/src/components/flow/result-extras.tsx`의 `RecapFace`(`flow-recap-card-bottom`), 저장 PNG를 그리는 `renderCard`
  - 기한: 공개 런칭 전(12/3)
- [ ] **티저·비교 문구를 상자 캡션으로**
  - 무엇을: `NUMBERS`의 `teaser`와 `comparison`을 진한 바탕에 밝은 글자(또는 그 반대) 상자 캡션으로 찍는다. 굵은 고딕에 위아래 여백을 넉넉히 두고 스토리 위에 올려도 읽히도록 명도 대비 4.5:1 이상을 지킨다. 근거 카드의 `chip_note`에도 같은 스타일을 쓸 수 있다. 다른 서비스의 로고·색 조합·서체는 따라 하지 않고 산타컷의 흰색·먹색·빨강 안에서 만든다.
  - 어디: `frontend/src/components/flow/result-extras.tsx`의 카드 스타일
  - 기한: `NUMBERS` 카드 작업과 함께
- [ ] **짧은 말풍선 카드 그리기**
  - 무엇을: 13차(작가 프롬프트 18판)부터 '짧은 말풍선' 칩 카드의 `quote`가 두세 글자(`"3번"`, `"가지마"`)일 수 있다. 짧게 끊은 답 자체가 그 사람 버릇이라서다. 말풍선 폭이 글자 수에 맞게 줄어도 깨지지 않게 최소 폭을 두고, 한 줄로 찍는다.
  - 왜: API 가이드 7절 근거 카드 `quote` 설명(2026-11-30, 18판), 리캡 13차 PR
  - 어디: `REASON`, `CUT`, `KEEP` 카드의 `quote`
  - 기한: 공개 런칭 전(12/3)
- [ ] **첫 유입 UTM을 브라우저에 보관**
  - 무엇을: 첫 방문 URL의 UTM을 개인 식별 없이 브라우저에 남겨 `analysis_requested` 이벤트에 싣는다. 같은 값으로 유료 첫 유입(`utm_medium=paid_social`) 브라우저를 AdSense `ads_off`에 고정한다.
  - 왜: [GTM 06](../gtm/06-measurement.md) N5. AdSense 코호트(N11)와 광고 관문 G5가 이 항목에 의존한다
  - 기한·관문: 12/9, G5
- [ ] **GA4 맞춤 이벤트**
  - 무엇을: `start_clicked`, `source_selected`, `guide_opened`, `file_selected`, `file_validation_failed`, `participant_created`, `analysis_requested`, `analysis_succeeded`, `analysis_failed`, `result_viewed`, `share_opened`, `share_link_created`. 메시지 본문·파일 이름·닉네임·토큰은 싣지 않는다.
  - 왜·어디: [GTM 06](../gtm/06-measurement.md) N1, [GA 수집](../frontend/docs/analytics.md), `frontend/src/app/analytics.tsx`
  - 기한: 12/3(D5 고지 뒤 켠다)
- [ ] **Meta Pixel**
  - 무엇을: `analysis_requested`, `share_link_created`를 Pixel로 보낸다(CAPI는 백엔드). 요구사항 소유는 `marketing-meta-ads`.
  - 왜: [GTM 03](../gtm/03-meta-ads-plan.md) 4절, GTM 06 N2
  - 기한·관문: 12/6(광고 P1 전), **G3**. D5 고지 뒤 켠다
- [ ] **이용 연령 고지 또는 연령 확인**
  - 왜: 연령 확인 절차가 없다. 만 14세 미만 개인정보 처리에는 법정대리인 동의가 필요하다. 근거: [GTM 07 §4](../gtm/07-risk-and-compliance.md), GTM 06 B3
  - 어디: 시작 화면(`/start`) 또는 참가 등록(`/join`)
  - 기한: 12/4(법률 검토와 함께)
- [ ] **API 가이드 체크리스트의 남은 화면 작업**: [API 가이드 체크리스트](api/frontend-api-guide.md#프론트-반영-체크리스트-백엔드-계약-요구사항)의 미체크 항목을 코드와 대조했다(2026-11-30). 세부 규칙은 가이드를 본다.
  - 남은 작업
    - [ ] 순위 대기: 지금 프론트는 `ranking_pending`을 읽지 않고 `rank == null`로 대기를 판단한다(`result-extras.tsx`). 응답의 `ranking_pending`으로 다시 부르기를 멈추게 고친다. 가이드에서 완료로 적혀 있던 항목을 다시 열었다
    - [ ] 쿠키·CSRF: 쓰기 요청의 `X-XSRF-TOKEN`(가이드 2·3절). `lib/api.ts`에 CSRF 처리 코드가 있으니 모든 쓰기 경로에 붙는지 확인하고 닫는다
    - [ ] 업로드 혼잡 `503 UPLOAD_BUSY`(`Retry-After` 10초) 때 같은 `Idempotency-Key`로 다시 보내기
    - [ ] 랭킹 `409 RANKING_SNAPSHOT_CHANGED` 때 목록을 비우고 첫 페이지부터 다시 읽기
    - [ ] 공유 링크 `include_quote` 켜기·끄기 토글(지금 `lib/results.ts`는 `include_quote: false`만 보낸다)
    - [ ] 리캡 문구 v3(등급 이름·공유 문구, 유형 이름 2개) 반영 확인
  - 코드 있음 — FE 확인 필요(동작을 확인하면 체크하고 「완료」로 옮긴다)
    - [ ] 분석 제출 `Idempotency-Key` 헤더(`lib/analyses.ts`)
    - [ ] 근거 칩 `chip_text`, 친구 소환 문구 `friend_call`(`result-extras.tsx`)
    - [ ] 랭킹 행 `eta_date`(`lib/rankings.ts`)
    - [ ] 리캡이 없는 사용자 재업로드 안내 `recap_available`(`screens.tsx`)
    - [ ] 인스타 스토리 이미지 공유 `navigator.share`, 카카오톡 공유(`result-share.tsx`)
    - [ ] 산타 조서 화면(`result-extras.tsx`의 조서 장면, `lib/results.ts`)

## 개선(P2)

- [ ] **API rewrite 요청에 프록시 비밀 헤더 붙이기**(선택, 지금은 하지 않는다)
  - 왜 선택인가: IP별 한도는 기본으로 꺼져 있다(2026-12-02 오너 결정, `CLIENT_RATE_LIMIT_ENABLED=false`). 같은 와이파이·통신사 CGNAT·Vercel 프록시 뒤의 실제 사용자를 IP로 막지 않기 위해서고, 비용은 AI 비용 가드가 막는다. 그래서 이 헤더가 없어도 막히거나 느려지는 곳은 없다. 운영자가 비상시에 IP 한도를 켜고 오래 둬야 할 때만, 원본을 바로 불러 `X-Real-IP`를 속이지 못하게 이 헤더를 붙인다. 근거: [백엔드 README 「클라이언트 IP와 IP별 한도」](../backend/README.md#클라이언트-ip와-ip별-한도), [Vercel: Restricting your origin to Vercel traffic](https://vercel.com/docs/rewrites#restricting-your-origin-to-vercel-traffic)
  - 어디: 새 파일 `frontend/src/proxy.ts`(Next.js 16에서 `middleware`가 `proxy`로 바뀌었다, [proxy.js 문서](https://nextjs.org/docs/app/api-reference/file-conventions/proxy)). Proxy는 `next.config.ts`의 rewrites보다 먼저 돌고, `NextResponse.next({ request: { headers } })`로 바꾼 요청 헤더는 rewrite 목적지까지 간다. Vercel 환경 변수 `PROXY_SHARED_SECRET`(Preview·Production 각각, 서버 전용, `NEXT_PUBLIC_`을 붙이지 않는다)
  - 코드 초안:

    ```ts
    // frontend/src/proxy.ts
    import { NextResponse, type NextRequest } from "next/server";

    const PROXY_KEY_HEADER = "x-santacut-proxy-key";

    export function proxy(request: NextRequest) {
      const headers = new Headers(request.headers);
      // 방문자가 보낸 같은 이름의 헤더는 늘 지운다. 비밀이 없으면(로컬 개발) 붙이지 않는다.
      headers.delete(PROXY_KEY_HEADER);
      const secret = process.env.PROXY_SHARED_SECRET;
      if (secret) headers.set(PROXY_KEY_HEADER, secret);
      return NextResponse.next({ request: { headers } });
    }

    export const config = {
      matcher: ["/v1/:path*", "/s/:path*"],
    };
    ```

  - 지킬 것: 비밀을 로그·응답 헤더·클라이언트 번들에 내보내지 않는다(`NextResponse.next({ headers })`가 아니라 `request.headers`에 넣는다). matcher는 `/v1/*`, `/s/*`만 둬서 정적 파일과 화면 요청에는 Proxy가 돌지 않게 한다. `X-Real-IP`는 Vercel이 넣으므로 프론트가 건드리지 않는다.
  - 다른 방법: `vercel.json`의 `routes` transform(`request.headers` `set`)으로도 붙일 수 있다(위 Vercel 문서). 함수 호출이 없지만 지금 rewrites가 `next.config.ts`에 있어 rewrite를 옮겨야 한다.
  - 배포 순서(할 때만, 어기면 다시 막힌다): ① 백엔드 `app.env`에 `CLIENT_RATE_LIMIT_ENABLED=true`(운영 프로필은 전환 모드라 이때부터 방문자 주소로 센다) → ② Vercel에 `PROXY_SHARED_SECRET` 설정 → ③ 이 프론트 작업 배포 → ④ 백엔드 `app.env`에 같은 값과 `CLIENT_IP_ENFORCE=false`(보고 전용)를 넣고 재시작 → ⑤ 백엔드 로그에서 `맞는 요청`만 나오는지 확인 → ⑥ `CLIENT_IP_ENFORCE=false`를 지워 강제 모드로 재시작 → ⑦ Vercel을 거쳐 위조한 `X-Real-IP`가 새 칸을 만들지 않는지 확인. 자세한 확인 방법은 [배포 운영서](../backend/docs/deployment.md#클라이언트-ip-프록시-비밀-적용-순서)에 있다.
  - 확인: ④~⑤에서 백엔드 로그에 `X-SantaCut-Proxy-Key가 맞는 요청` INFO가 나오고, Vercel 주소에서 온 `없는 요청`·`틀린 요청` WARN이 없으면 된다.
  - 기한·관문: 없음. 비상 스위치를 오래 켜 둘 때만 한다
- [ ] **판정 카드 두 박자 공개**(선택)
  - 무엇을: `VERDICT`도 숫자 카드처럼 첫 박자에 "산타의 판정은…"을 띄우고 약 1초 뒤 `verdict`(착한 아이·내년 유망주)와 `stamp` 도장을 찍는다. 누르면 건너뛰고 `prefers-reduced-motion`이면 연출 없이 그린다. 저장 PNG는 마지막 상태다. "산타의 판정은…"은 숫자가 없는 화면 고정문이라 프론트가 둬도 된다.
  - 왜: 숫자 카드와 같은 리듬으로 판정을 연다. 필수는 아니다.
  - 어디: `result-extras.tsx`의 `VERDICT` 카드
- [ ] **AdSense 연동**(승인 뒤)
  - 무엇을: `frontend/public/ads.txt`, 소유권 확인 메타 태그(루트 레이아웃 `metadata.other`의 `google-adsense-account`), `/ranking`·콘텐츠 페이지에만 수동 광고 단위, `ads_on`/`ads_off` 코호트와 GA4 `ads_cohort`. 유료 첫 유입 브라우저는 모든 경로에서 영구 `ads_off`(G5). 금지 경로 `/start` `/prepare` `/upload` `/join` `/review` `/analysis` `/result` `/s/*` `/classic` `/original` `/post-office`, 시즌 중(12/24까지) 랜딩 `/`도 금지.
  - 왜·어디: [AdSense 연동 가이드](development/adsense-guide.md) 8절 체크리스트, [GTM 08](../gtm/08-adsense-monetization.md), GTM 06 N11
  - 기한·관문: AdSense 승인 뒤, N5 완료 후. **G5**
- [ ] **서버 렌더링 콘텐츠 페이지**(사용 안내·FAQ·소개)
  - 왜: AdSense 승인에 필요한 원본 콘텐츠. 랜딩·랭킹은 클라이언트 렌더링이라 심사 크롤러가 읽을 글이 적다. 근거: [GTM 08](../gtm/08-adsense-monetization.md) 7절, [STATUS 승인 추적](../gtm/STATUS.md) P5
  - 기한: 문안 초안 12/3, 배포 12/5
- [ ] **내 데이터 삭제 화면**
  - 왜: 서버에 `DELETE /v1/me`가 있지만 프론트 화면이 없다. 화면이 생기기 전에는 마케팅에서 "언제든 삭제 가능"이라고 말하지 않는다. 근거: [GTM 07 §1](../gtm/07-risk-and-compliance.md), [API 가이드 5절 「내 데이터 삭제」](api/frontend-api-guide.md)
- [ ] **내 결과 화면 새 필드**(`GET /v1/me/result`): API 가이드 체크리스트 「내 결과 화면」. 산타 조서는 P1 「코드 있음」 목록에서 확인한다
- [ ] **오류·한도 안내**: 지역 변경 한도(`429 REGION_CHANGE_LIMITED`, `REGION_CHANGE_SEASON_LIMIT`), 참가 등록 한도(`429 CLIENT_RATE_LIMITED`의 `retry_at`), `413 REQUEST_TOO_LARGE`. `/v1/admin/**`는 화면과 타입 생성에서 뺀다(API 가이드 체크리스트 해당 항목, 8·9절)

## 완료

API 가이드 체크리스트에서 이미 체크된 항목이다. 「순위 대기 중 리캡 다시 부르기」는 프론트가 `ranking_pending`을 읽지 않아 P1로 다시 옮겼다.

- [x] 심사 완료 뒤 결과 화면 이동(`내 결과 보기` 버튼)
- [x] 리캡 v9 덱 새 카드 그리기(`VERDICT`, `CUTLINE`, `REASON`, `CUT`, `KEEP`, `CONCLUSION`)
- [x] "농담 빼고 보기" 토글 지우기
- [x] "순위 집계 전" 문구 지우기
