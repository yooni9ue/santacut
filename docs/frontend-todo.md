# 프론트엔드 할 일

마지막 갱신 **2026-11-30**(코드 대조 반영)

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

## 출시 전 필요(P1)

- [ ] **순위를 항상 보여 준다(오너 규칙)**
  - 무엇을: 참가자 수와 상관없이 모든 카드(상단 바, 판정 카드, 산타컷 표 칩, 결론 카드)에 순위를 찍는다. 순위 글은 화면에서 `전국 {rank}등 · 상위 {top_percent}%`로 직접 만들지 말고 서버의 `rank_label`을 그대로 찍는다. 참가자 100명 미만이면 `top_percent`가 `null`이고 `rank_label`은 `참가자 N명 중 M등`으로 온다. 순위를 숨기는 분기나 순위 없는 변형을 두지 않는다.
  - 왜: 오너 결정(2026-11-30, [GTM STATUS 결정 기록](../gtm/STATUS.md)). API 가이드 체크리스트 「작은 모집단 순위 표시」「산타컷 표 아래 순위 칩」 항목과 7절 그리는 규칙.
  - 어디:
    - `frontend/src/components/flow/result-extras.tsx:242` 상단 바: 지금 `전국 {rank}등`을 손으로 만든다. 작은 방에서는 `참가자 4명 중 2등` 대신 `전국 2등`으로 읽힌다. `rank_label`로 바꾸고, `rank == null`일 때의 "순위 계산 중" 글 대신 스켈레톤을 둔다.
    - `frontend/src/components/flow/result-extras.tsx:226` 결론 카드 칩: `top_percent`가 있을 때만 `상위 N%` 칩을 찍고 순위 칩이 없다. `rank_label` 칩을 더한다.
    - API: `GET /v1/me/recap`의 `VERDICT`·`CUTLINE`·`CONCLUSION` 카드, 필드 `rank_label`, `rank`, `top_percent`
  - 기한·관문: 공개 런칭 전(12/3). 모든 소재에 순위를 넣기로 했으므로 D3 실기기 검증 화면에도 보여야 한다
- [ ] **리캡 v11 새 필드 그리기**
  - 무엇을: 판정 카드 `rank_label`·`delivery_label`·`stamp`를 크게 찍는다(석탄 덱은 `delivery_label`이 `null`이니 대체 문구). 근거 카드 칩 아래 `chip_note`, 결론 카드 `santa_memo`(40자 이하).
  - 왜·어디: API 가이드 체크리스트 「리캡 판정 카드 순위·도착 크게 보이기」「근거 카드 칩 아래 비교 문구」「결론 카드 산타의 한마디」, 7절 「리캡 v11 새 필드 그리기」
  - 기한·관문: 공개 런칭 전(12/3). 리빌 릴스·샘플 카드 소재가 이 화면으로 찍힌다
- [ ] **근거 문장 길이 대응(50자)**
  - 무엇을: 근거 카드 `line`이 50자까지 오는 두 문장(관찰. 펀치.)이다(리캡 11차에서 45자에서 늘림). 폭 320px에서 세 줄까지 허용하거나 글자 크기를 줄여 말줄임 없이 넣는다.
  - 왜: API 가이드 7절 근거 카드 `line` 설명(50자, 2026-11-30), 리캡 11차 PR
  - 어디: `REASON`, `CUT`, `KEEP` 카드의 `line`
  - 기한: 공개 런칭 전(12/3)
- [ ] **선물 덱에 `CUT` 카드가 0장일 때**
  - 무엇을: 선물 덱의 점수 깎인 말(`CUT`) 카드는 0~2장이다(API 가이드 7절, 리캡 11차). 작가 프롬프트 17판(12차)부터 서버가 나쁜 버릇 칩이 없는 덱에도 '굳이 깎자면' 카드를 만들어 0장은 드물어졌지만, 붙일 칩·말풍선이 없으면 아직 나온다. 빈 자리나 깨진 넘김 없이 판정 → 산타컷 표 → 선물 받는 이유 → 결론으로 이어지게 한다.
  - 기한: 공개 런칭 전(12/3)
- [ ] **결론 카드 `final_line`이 순위를 품는다**
  - 무엇을: 리캡 12차(작가 프롬프트 17판)부터 `CONCLUSION`의 `final_line`에 서버가 순위를 넣어 보낸다(예: `"'빨리' 독촉 끝에 참가자 4명 중 4등 찍음."`). 순위 반영 전(`ranking_pending: true`)에는 `"곧 나올 등수"`이 들어가고, 순위가 들어온 뒤 다시 부르면 바뀐다. 화면에서 `final_line`을 고정 글로 캐시하지 말고 `rank_label`과 함께 다시 불러 찍는다. 순위가 들어가면 22자를 넘을 수 있어(많아야 30자 안팎) 두 줄까지 허용한다.
  - 왜: API 가이드 7절 결론 카드 `final_line` 설명(2026-11-30 12차, 작가 프롬프트 17판), 리캡 12차(작가 프롬프트 17판) PR
  - 어디: `CONCLUSION` 카드 `final_line`(`result-extras.tsx`의 결론 카드)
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
