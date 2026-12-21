# 프론트엔드 할 일

마지막 갱신 **2026-12-18**(심사 화면이 산타가 착한 짓·나쁜 짓을 다 정리할 때까지 기다렸다가 결과를 착한 짓 1위부터 연다. 같은 날 앞서 심판 덱: 착한 짓·나쁜 짓 카드마다 이유 줄, 나쁜 짓 1위·2위 흰 테두리 띠, 점수 계산서 카드 뺌, 리캡을 쓰는 동안 옛 덱이 비치던 문제 수정. 같은 날 앞서 AdSense 신청 준비: `/privacy`·`/terms`·`/about`·`/guide`·`/faq` 글 페이지, 푸터 링크, `robots.txt`·`sitemap.xml`. 같은 날 앞서 심판 덱 나쁜 짓 카드를 검은 배경으로, 착한 짓·나쁜 짓 늘 두 장씩). 그 전 갱신 **2026-12-17**(리캡 카드 넘김·등장 애니메이션을 모두 없앰, 심판 덱이 착한 짓 2장·나쁜 짓 2장으로 시작). 그 전 갱신 **2026-12-16**(판정서 포스터 글꼴·배치를 다듬고 공유 버튼을 첫 화면에 둠, 결론 카드 공유를 판정서 포스터 PNG로 바꿈, 덱 위 "쓰는 중" 문구와 카드별 `이 카드 공유` 버튼 뺌, 전체 등수는 참가자 순위만). 그 전 갱신 **2026-12-15**(심판 덱 `deck_version: 3` 화면: 판정 카드 첫 장, 덱 위 선물 판정 카드 없앰, 카드마다 저장·공유, 순한맛/매운맛 토글, 공유 카드 이름 가리기·인용문 숨기기, 옛 덱 대체. 같은 날 앞서 리캡 카드 글 사라짐 수정·최종 판정 카드 다시 그리기, 착한 짓·나쁜 짓 리캡 덱 F2~F9 반영: 스토리형 진행 막대·자동 넘김·표지·쪽별 카드·요약 카드·접힌 안내 하나·카드 문장까지 춤 유지. 같은 날 앞서 오너가 장문 보고서 끄기를 다시 확인, develop #244의 보고서 다시 켜기·판정 아래 보고서 본문을 되돌림). 그 전 갱신 **2026-12-14**(결과 화면을 장문 보고서에서 리캡 카드 캐러셀로 되돌림, 심사 화면이 보고서를 기다리지 않음, 생성 시간에서 보고서 부분 뺌). 그 전 갱신 **2026-12-11**(대체 보고서 null 글자·첫 입버릇 말·물음표 개수·나의 순위 닉네임(#232), 입버릇 기록·분석 기간 첫 메시지·물음표 소수 첫째 자리(#226), 화자별 메시지 수·셈 규칙·리포트 생성 시간·랭킹 참가자 수·같은 제출 합치기·리캡 캐시 키(#217), 분석 범위·점수와 지표 기준·근거 부족 항목·배송 시뮬레이션 안내를 결과 화면에 밝힘, 가린 인용에 "이름은 가렸어요" 표시, #217 프론트 반영: 생성 시간·화자별 메시지 수·랭킹 참가자 수와 기준 시각·리캡 캐시 비우기)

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

- [ ] **동의 화면 문구 법률 검토**(2026-12-02 추가)
  - 무엇을: 동의 화면 문구는 실제 처리에 맞춰 바꿨다(「완료」 참고). 문구는 API 가이드 6.1절 초안을 옮긴 것이라 출시 전 법률 검토를 받고, 고칠 곳이 나오면 `frontend/src/components/flow/screens.tsx`의 `/review` `flow-privacy` 목록만 바꾼다.
  - 기한·관문: 12/3, **D2**
- [ ] **개인정보 처리방침·이용약관 페이지와 쿠키·추적 고지**
  - 왜: 프론트에 처리방침·약관 경로나 링크가 없는데 GA4는 이미 켜져 있다. 그래서 처리방침 게시가 Day-0 관문 D5가 됐다. Pixel(G3)과 AdSense 승인도 이 페이지가 있어야 한다. 근거: [GTM 06](../gtm/06-measurement.md) N8·N10, [AdSense 연동 가이드 1·5절](development/adsense-guide.md)
  - 어디: 새 경로(예: `/privacy`, `/terms`), 모든 화면 푸터 링크. 고지 항목은 GA4, Meta Pixel(도입 시), Google AdSense(도입 시)의 수집 도구·사업자·항목·거부 방법이다.
  - 기한·관문: 12/3, **D5**(미통과면 유료 광고도 집행하지 않는다)
  - 상태(2026-12-18): 페이지와 푸터 링크는 `feat/adsense-pages`에서 만들었다(「완료」 맨 위 참고). 법률 검토와 서비스용 문의 메일 넣기가 남았다. Meta Pixel은 코드에 없어 고지에 넣지 않았다.
- [ ] **운영 API 주소와 도메인 연결**
  - 왜: 운영 공개(D1)의 프론트 쪽 몫이다. 근거: [API 가이드 체크리스트 「API 주소」「도메인 연결」, 0절](api/frontend-api-guide.md#프론트-반영-체크리스트-백엔드-계약-요구사항), [Vercel 배포](../frontend/docs/deployment.md)
  - 어디: Vercel Production `BACKEND_ORIGIN=https://api.santacut.me`(운영 서버를 켠 뒤), Settings → Domains에 `santacut.me`, `www.santacut.me`
  - 기한·관문: 12/1, **D1**(백엔드 운영 서버 켜기에 달림). 운영 서버는 2026-12-03에 켰다(`https://api.santacut.me`). 이제 Vercel 값만 넣으면 된다

## 출시 전 필요(P1)

- [ ] **심판 덱이 실제 응답으로 켜지는지 확인**(2026-12-15 추가, 백엔드 PR 머지 후)
  - 무엇을: 프론트는 `GET /v1/me/recap`의 `deck_version`이 3 이상일 때만 심판 덱 렌더러를 쓴다. 백엔드가 `deck_version: 3`과 11종 카드를 보내기 전에는 옛 덱 화면이 그대로 보인다. 백엔드가 머지되면 dev에서 네 가지를 본다. 덱이 `JUDGMENT`로 시작하는가. `*_mild`·`*_spicy` 문구가 톤 버튼을 따라 바뀌는가. 화면과 PNG 어디에도 `null`·`undefined` 글자가 없는가. 320px 화면에서 카드가 넘치지 않는가.
  - 근거: [리캡 심판 덱 계약](design/recap-judgment-deck.md), [API 가이드 「심판 덱」](api/frontend-api-guide.md#심판-덱-deck_version-3-2026-12-15)
  - 어디: `frontend/src/lib/results.ts`(`isJudgmentDeck`, `drawableRecap`), `frontend/src/components/flow/judgment-cards.tsx`

- [ ] **리포트 생성 시간·랭킹 N·합쳐진 중복 줄·리캡 캐시**(2026-12-10 추가, #217, 백엔드 PR 머지 후)
  - 무엇을:
    1. 결과 화면에 `GET /v1/me/recap`의 `timing`을 초 단위로 찍는다. 예: "점수 6.42초 · 리포트 48.21초"(`scored_ms`, `report_ms`를 1000으로 나눠 소수 둘째 자리). `report_ms`가 `null`이면 리포트 시간은 빼고, `timing`이 `null`이면 줄 전체를 뺀다.
    2. 랭킹 화면 표 위에 `GET /v1/rankings`의 `participant_count`와 `computed_at`을 "참가자 128명 · 12월 10일 14:03 기준"처럼 찍는다(서울 시각).
    3. 같은 파일을 같은 본인 이름으로 다른 닉네임에서 낸 결과는 순위표에 최근 한 줄만 남는다. 화면이 따로 할 일은 없다. 합쳐져 빠진 앞 닉네임의 결과 화면에는 남은 줄과 같은 순위가 오므로, 순위표에서 그 닉네임을 찾는 화면(내 줄 강조 등)이 있다면 줄이 없을 수 있다고 보고 그린다.
    4. 다시 분석하기: `GET /v1/me`가 되면 등록 화면(`/join`)을 건너뛰고 업로드로 보낸다. 서버도 지금 세션의 자기 닉네임 재등록은 `409` 대신 같은 참가자로 받는다.
    5. 리캡 캐시 키에 평가를 넣는다. 지금 `["me", "recap"]` 캐시는 참가자·평가와 상관없는 키라, 같은 탭에서 다른 닉네임으로 다시 분석하면 앞 참가자의 리캡이 잠깐 보일 수 있다. `["me", "recap", assessment_id]`로 바꾸거나, 받은 리캡의 `assessment_id`가 `GET /v1/me/result`의 최신 평가와 다르면 버린다.
  - 프론트 반영(2026-12-10, `fix/issue217-fe`): 1번(생성 시간, 소수 첫째 자리 "점수 6.4초 · 보고서 생성 48.2초"를 분석 범위 아래에), 2번(랭킹 표 제목 옆 "참가자 N명 · 12월 10일 14:03 기준"), 5번(새 파일을 보내면 `["me","recap"]` 캐시를 지움)을 반영했다. `scope.speaker_counts`는 분석 범위 안 "화자별 메시지:" 줄로, 새 정의 항목은 기존 "점수와 지표 기준"에 그대로 찍힌다. 4번(다시 분석하기에서 `/join` 건너뛰기)은 남았다.
  - 왜: 이슈 #217. 오너가 같은 파일을 닉네임만 바꿔 올리자 순위표에 두 줄이 생기고 총점이 달랐다. 새로 고침하면 리캡 숫자가 바뀌었다(서버는 리캡이 완성되면 고정하도록 고쳤다). 생성 시간을 초 단위로 보고 싶어 한다(목표 10초).
  - 어디: `frontend/src/components/flow/screens.tsx`(212·270행 `["me","recap"]`), `frontend/src/components/flow/result-extras.tsx`, `frontend/src/lib/use-recap-stream.ts`, `frontend/src/lib/results.ts`(`RecapResponse.timing`), `frontend/src/lib/rankings.ts`와 `frontend/src/app/(flow)/ranking/page.tsx`
  - 근거: [API 가이드 「리캡은 완성되면 고정」·`timing`](api/frontend-api-guide.md#리캡은-완성되면-고정-2026-12-10-217), [API 가이드 「랭킹」](api/frontend-api-guide.md#랭킹-get-v1rankings), [5절 참가 등록](api/frontend-api-guide.md#5-참가-등록)
- [ ] **화자별 메시지 수와 셈 규칙 보여 주기**(2026-12-10 추가, 이슈 #217, 백엔드 PR 머지 후)
  - 무엇을: 분석 범위 줄 아래에 `scope.speaker_counts`로 "본인 244개 · 상대1 452개 · 상대2 184개"처럼 화자별 메시지 수를 찍는다(`null`이면 줄을 숨긴다). 화자 표시는 서버 값 그대로 쓰고, 업로드 화면에서 아는 이름으로 바꾸지 않는다. "점수와 지표 기준" 칸에는 새 정의 `message_count`·`phrase_count`·`question_ratio`가 오므로 키를 막지 말고 서버 순서대로 그대로 찍는다.
  - 왜: 사용자가 손으로 센 메시지 수·입버릇 횟수와 보고서 숫자가 달랐다. 서버는 사진·이모티콘 말풍선을 세도록 고쳤고, 세는 법을 정의 글로 밝힌다. 화자별 수의 합은 `analyzed_message_count`와 같다. 근거: [API 가이드 「분석 범위와 점수·지표 기준」](api/frontend-api-guide.md#분석-범위와-점수지표-기준-2026-12-10)
  - 어디: 결과 화면 분석 범위 영역, `frontend/src/lib/results.ts`의 scope 타입(`speaker_counts?: { speaker: string; count: number }[] | null`)

- [ ] **가린 인용 표시 "이름은 가렸어요"**(2026-12-10 추가, `fix/quote-mask`)
  - 무엇을: 보고서 인용 `report.sections[].quotes[].masked`가 `true`이면 인용 아래에 "이름은 가렸어요"를 작게 붙인다(칩 설명과 같은 `flow-recap-chip-note` 모양). 근거 카드도 `quote_masked`가 오지만 카드 그림은 공유 이미지용이라 지금은 그리지 않는다.
  - 왜: 오너 실측에서 '일정 픽스된거아님ㅍ'이 '일정 ○○ㅍ'으로 가려졌다. 서버 가림 규칙을 참여자 이름과 이름 줄기+호칭만으로 좁혔고, 가린 인용에는 표시를 단다. 근거: [API 가이드 「장문 보고서 `report`」](api/frontend-api-guide.md#장문-보고서-report)
  - 어디: `frontend/src/components/flow/recap-report.tsx`의 `ReportQuote`, `frontend/src/lib/results.ts`의 `RecapReportQuote.masked`
  - 프론트 반영(2026-12-10, `fix/quote-mask`): 같은 PR에서 반영했다. PR 머지 뒤 「완료」로 옮긴다.

- [x] **리캡 카드 → 장문 보고서 화면**(2026-12-08 추가, **2026-12-14 오너 결정으로 되돌림**. 결과 화면은 다시 리캡 카드 캐러셀이다. 「완료」의 「결과 화면을 리캡 카드 캐러셀로 되돌린다」를 본다. 아래 내용은 기록으로만 남긴다)
  - 무엇을: `GET /v1/me/recap`의 `report`를 위에서 아래로 스크롤하며 읽는 긴 글 화면으로 그린다. 순서는 제목(`report.title`) → 요약(`report.lead`) → 절마다 제목(`heading`), 문단(`paragraphs`, 문단마다 `<p>`), 인용 블록(`quotes[].text`, 아래에 `note`)이다. `scenes` 절은 `quotes[i]`와 `paragraphs[i]`가 한 장면이라 인용 블록 바로 뒤에 그 문단을 붙인다. 다른 절의 인용은 문단 뒤에 둔다. 글은 서버 글을 그대로 찍고 화면에서 고치지 않는다.
  - 기다리기: 지금처럼 `ranking_pending`이 `true`인 동안 다시 부른다. 카드는 `recap_pending`, 보고서는 `report_pending`(2026-12-08 추가)으로 따로 알린다. 카드가 먼저 끝나면 보고서를 기다리는 동안에도 완성 덱이 오니 카드는 바로 보여 주고, `report_pending`이 `true`인 동안 보고서 자리에 "산타 감사팀이 보고서를 쓰는 중" 같은 자리 표시를 둔다. 기다림이 끝났는데도(`report_pending: false`) `report`가 `null`이면 보고서가 꺼졌거나 떨어진 것이다. 이때도 카드 캐러셀이 아니라 카드 문장으로 만든 보고서 꼴로 보여 준다(아래 캐러셀 내림).
  - 공유: 공유 흐름은 당분간 카드(결론 카드 PNG, `share_text`)로 둔다. 공유 링크에는 보고서가 없다.
  - 정리: 보고서 화면을 내보낸 뒤에는 카드 캐러셀을 결과 화면에서 내린다(공유 이미지용 카드 그리기는 남긴다).
  - 왜: 오너 지적(2026-12-08) "리캡 카드 내용이 너무 부실하다. 카드 수만 많다." 보고서는 카드가 다 담지 못한 숫자 해석, 장면 분석, 항목 점수 근거를 채우려고 따로 쓰는 글이다. 근거: [API 가이드 「장문 보고서 `report`」](api/frontend-api-guide.md#장문-보고서-report)
  - 어디: 결과 화면(`/result`)의 리캡 영역. 필드는 `report.title`, `report.lead`, `report.sections[].key/heading/paragraphs/quotes[].text/note`다.
  - 프론트 반영(2026-12-08, `feat/fe-recap-report`): `report`가 있으면 캐러셀 대신 카드 스킨(`flow-recap-card`, `is-coal`) 그대로 늘린 긴 글 화면을 그린다(`frontend/src/components/flow/recap-report.tsx`). 상단 순위 바, 등급·점수·컷 칩, 말풍선 인용을 카드와 같은 모양으로 쓴다. 공유는 결론 카드 PNG·전체 카드 저장·링크 공유 그대로다. `report`가 `null`이면 지금 카드 화면이고, `report_pending`이 `true`인 동안 카드 위에 "산타 감사팀이 보고서를 쓰는 중이에요" 표시를 둔다. 다시 부르기는 `ranking_pending`·`recap_pending`·`report_pending` 가운데 하나라도 `true`면 이어 간다(최대 40번). PR 머지 뒤 이 항목을 「완료」로 옮긴다.
  - 캐러셀 내림(2026-12-08, `feat/report-always`): 오너 지시 "보고서 형태로 가야 한다, 리캡 카드가 아니라"에 따라 결과 화면에서 카드 캐러셀(넘기기·카드 목록·이전/다음)을 지웠다. 새 결과는 늘 보고서 꼴로 보인다.
    - `report`가 있으면: 지금의 보고서 화면.
    - `report_pending`이나 `recap_pending`이 `true`이면: 같은 보고서 화면의 뼈대(순위 바, 제목 자리, `flow-status-pill` "산타 감사팀이 보고서를 쓰는 중이에요", 일곱 절 제목 "1. 조사 개요"~"7. 산타의 권고"와 흐린 자리 줄, 4판부터 아래처럼 바뀜). 카드를 아직 쓰는 중(`recap_pending`)이면 공유 버튼은 숨긴다.
    - 기다림이 끝났는데 `report`가 `null`이면(두 번 다 떨어짐, 기능 전 결과): 카드 문장으로 만든 보고서 꼴(제목은 결론 카드 `title`, 요약은 판정 한 줄, 절은 올해의 숫자·산타 픽 장면·캐릭터·판정·결론). 서버 카드 글만 옮기고 새 글은 짓지 않는다.
    - 공유·저장은 그대로 결론 카드 PNG·전체 카드 개별 저장·링크 공유다. 카드 그리기(`recap-cards.tsx`)는 공유 이미지용으로만 남는다.
  - 산타 분석관 보고서(2026-12-08, `feat/report-analyst`): 오너 지적 "내용 별로, 가독성 나쁨, 산타 분석관처럼"과, 카드 문장을 " · "로 이어 붙인 덩어리 화면("리캡 하나로 합친 거지")에 따라 보고서 화면 짜임을 바꿨다. 색·글꼴·칩·말풍선 모양은 그대로다.
    - 서버 보고서(`recap-report` 4판): 제목 아래 `report.summary_points`를 "분석 요약" 목록(굵은 글, 빨간 왼쪽 선)으로 찍는다. 비었으면(예전 보고서) 지금처럼 `lead` 단락이다. 절마다 제목(`heading`) → 한 줄 판정(`headline`, 굵게, 없으면 생략) → 근거 칩(`facts`, 카드와 같은 `flow-recap-chips` 칩) → 문단 → 인용 순이다. 절 사이 간격을 넓혔다(위 여백 20px, 선 아래 24px). 본문은 15px다.
    - 뼈대: 절 제목을 4판 이름(1. 기본 현황 ~ 7. 분석관 권고)으로, 표시 글을 "산타 분석관이 보고서를 쓰는 중이에요"로 바꿨다.
  - [x] 보고서 6판 절 key(2026-12-09, `feat/report-v6-naughty-nice`): 서버 보고서가 착한 짓·나쁜 짓 장부가 되면서 절이 여섯 개로 바뀌었다. key는 `ruling`, `nice`, `naughty`, `scenes`, `scores`, `advice`이고 제목은 "1. 산타의 판결" ~ "6. 내년 선물 받는 법"이다. 화면은 서버 `heading`을 그대로 찍고 `scenes`만 따로 그려서 고칠 곳이 없다. 쓰는 중 뼈대의 절 제목(`frontend/src/components/flow/recap-report.tsx`의 `REPORT_HEADINGS`)도 6판 제목 여섯 개로 바꿨다. 5판까지 저장한 보고서는 옛 key와 제목 그대로 온다.
    - 보고서가 없을 때(카드 문장으로 만든 보고서): 카드 글을 " · "로 이어 붙이지 않는다. 카드 하나가 절 하나이고(올해의 숫자, 기록 카드마다 시간대·입버릇·날짜·말투, 산타 픽 장면, 캐릭터, 판정, 결론), 카드의 큰 줄이 한 줄 판정, 비교·세부 사실·칩이 근거 칩, 짧은 줄은 문단 하나씩이다. 서버 카드 글만 옮긴다.
  - 보고서까지 춤 유지(2026-12-08, `feat/dance-until-report`): 오너 지적 "보고서는 떴는데 내용이 너무 늦게 떠, 보고서 완성될 동안 춤추는 걸 보여 주는 게 낫다"에 따라, 심사 화면(`/analysis`)이 작업 준비(`RANKING_PENDING`·`SUCCEEDED`) 뒤에도 바로 넘어가지 않는다. 2.5초마다 `GET /v1/me/recap`을 부르고 `recap_pending`·`report_pending`이 모두 `false`가 되거나(리캡이 아예 없어도 끝으로 본다) 준비 뒤 110초가 지나면 `/result`로 넘어간다. 부르다 실패해도 110초까지는 계속 춤춘다. 기다리는 동안 제목은 "산타가 보고서를 쓰는 중."이고 안내 세 줄을 4초마다 돌린다. 넘어가기 전 마지막 응답을 결과 화면 캐시(`["me", "recap"]`)에 넣어 보고서가 바로 보인다. 110초를 넘기면 결과 화면의 뼈대·다시 부르기가 이어받는다. 코드는 `frontend/src/lib/results.ts`의 `waitForSettledRecap`이다.

- [ ] **컷 아래 덱에서 석탄 문구 빼고 COAL 스킨을 밤하늘 톤으로**(백엔드 PR 머지 후)
  - 무엇을: 화면에 손으로 넣은 석탄·나쁜 아이 문구를 지우고 서버 글자(`verdict`, `grade`, `stamp`, `band_detail`, `friend_call`, `share_text`)만 찍는다. 컷 아래 덱 큰 글자는 서버가 `"내년 유망주"`로 보낸다. `skin: "COAL"`은 스킨 코드로만 쓰고 석탄색(`#262523`, `#3a3835`) 대신 밤하늘 톤(남색 바탕, 별빛 포인트)으로 다시 칠한다. 화면에서 문구로 분기하지 않는다.
  - 왜: 오너 지시(2026-12-02) "석탄 노잼. 못 받는 것에 중점 두지 마. 리캡 느낌." 서버 문구는 [API 가이드 7절 「컷 아래 덱 문구」](api/frontend-api-guide.md#컷-아래-덱-문구)에 있다. 점수·컷·등급 코드·순위는 그대로다. 결정 기록은 [GTM STATUS](../gtm/STATUS.md)에 있다.
  - 지금 상태(2026-12-02, `feat/fe-recap-v2`): 판정 카드의 `GIFT`/`COAL` 배지 글자를 지웠고 서버 `stamp`·`delivery_note`만 찍는다. 단위·e2e 테스트 고정값의 구간 이름도 새 이름으로 바꿨고 컷 아래 덱 예시(`verdict: "내년 유망주"`, `skin: "COAL"`)를 더했다. **남은 일은 `.is-coal` 밤하늘 톤 색칠 하나다.**
  - 어디:
    - `frontend/src/app/(flow)/flow.css`의 `.is-coal` 석탄색을 밤하늘 톤으로 바꾼다.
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
- [ ] **숫자 카드에 방 순위·지분을 그릴지 정한다** (선택, 백엔드 13차 PR 머지 후, 2026-12-02 추가)
  - 무엇을: `NUMBERS`에 nullable `room_member_count`, `room_rank`, `room_share_percent`가 새로 온다. `comparison` 글에 이미 담겨(`"방 평균의 2.4배 · 5명 중 1위"`, `"대화의 58%가 내 말"`) 지금 화면은 고칠 것이 없다. 숫자를 따로 연출하고 싶을 때만 쓴다. 옛 결과는 세 필드가 `null`이다.
  - 왜·어디: 13차 판정에서 방과 견준 숫자가 가장 큰 개선으로 꼽혔다. 필드는 [API 가이드 7절 `NUMBERS` 숫자 카드](api/frontend-api-guide.md#numbers-숫자-카드), 타입은 `frontend/src/lib/results.ts`.
  - 기한: 공개 런칭 뒤 언제든

- [ ] **모든 카드와 저장 PNG에 브랜드·주소 꼬리표**
  - 무엇을: 카드 아래쪽 한 줄 왼쪽에 "산타컷" 워드마크, 오른쪽에 `santacut.me`를 둔다. 화면 카드와 저장 PNG(현재 카드 저장, 전체 N장 저장) 모두에 넣는다. 캡처가 스토리로 돌아다녀도 어디서 왔는지 보이게 하려는 것이다. 주소는 운영 도메인 `santacut.me`로 고정하고 개발 서버 주소나 공유 토큰은 넣지 않는다.
  - 지금 상태(코드 대조, 2026-12-02): `recap-cards.tsx`의 `RecapFace` 카드 위쪽 왼쪽에 "산타컷" 글자가 있고 아래쪽(`flow-recap-card-bottom`)에는 `SANTA CUT · CHRISTMAS 2026`만 있다. 주소는 어느 카드에도 없고 `result-share.tsx`의 공유 경로도 PNG에 주소를 넣지 않는다. 아래쪽 줄을 "산타컷 … santacut.me"로 바꾸는 일이 남았다.
  - 어디: `frontend/src/components/flow/recap-cards.tsx`의 `RecapFace`(`flow-recap-card-bottom`), 저장 PNG를 그리는 `result-extras.tsx`의 `renderCard`
  - 기한: 공개 런칭 전(12/3)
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

## 개선(P2)

- [ ] **리캡 문장을 쓰는 동안 자리 카드 보여 주기**(선택, 2026-12-08 백엔드 바뀜)
  - 무엇: 채점 직후 `GET /v1/me/recap`은 `recap_pending: true`와 함께 앞부분(`NUMBERS`, `STAT`)만 준다. 지금 화면도 `ranking_pending`(이때 함께 `true`)으로 다시 불러 나머지 카드를 붙이므로 고칠 것은 없다. 다듬는다면 `recap_pending`이 `true`인 동안 덱 끝에 "산타가 나머지 카드를 쓰는 중" 자리 카드를 두고, 공유·전체 저장 버튼은 `false`가 된 뒤에 켠다.
  - 근거: [API 연동 가이드 7절 리캡 카드 덱](api/frontend-api-guide.md#리캡-카드-덱-get-v1merecap)의 전체 흐름 5번과 `recap_pending` 필드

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
  - 무엇을: `/ads.txt` 응답, 소유권 확인 메타 태그, `/ranking`·콘텐츠 페이지에만 수동 광고 단위, `ads_on`/`ads_off` 코호트와 GA4 `ads_cohort`. 유료 첫 유입 브라우저는 모든 경로에서 영구 `ads_off`(G5). 금지 경로 `/start` `/prepare` `/upload` `/join` `/review` `/analysis` `/result` `/s/*` `/classic` `/original` `/post-office`, 시즌 중(12/24까지) 랜딩 `/`도 금지.
  - 상태(2026-12-20): 프론트 연결 코드는 구현·로컬 검증 완료. 게시자 ID·광고 단위 ID·사이트 승인과 Production 환경 변수 설정 전이라 실제 광고는 아직 꺼져 있다.
  - 왜·어디: [AdSense 연동 가이드](development/adsense-guide.md) 8절 체크리스트, [GTM 08](../gtm/08-adsense-monetization.md), GTM 06 N11
  - 기한·관문: AdSense 승인 뒤, N5 완료 후. **G5**
- [ ] **서버 렌더링 콘텐츠 페이지**(사용 안내·FAQ·소개)
  - 왜: AdSense 승인에 필요한 원본 콘텐츠. 랜딩·랭킹은 클라이언트 렌더링이라 심사 크롤러가 읽을 글이 적다. 근거: [GTM 08](../gtm/08-adsense-monetization.md) 7절, [STATUS 승인 추적](../gtm/STATUS.md) P5
  - 기한: 문안 초안 12/3, 배포 12/5
- [ ] **내 데이터 삭제 화면**
  - 왜: 서버에 `DELETE /v1/me`가 있지만 프론트 화면이 없다. 화면이 생기기 전에는 마케팅에서 "언제든 삭제 가능"이라고 말하지 않는다. 근거: [GTM 07 §1](../gtm/07-risk-and-compliance.md), [API 가이드 5절 「내 데이터 삭제」](api/frontend-api-guide.md)
- [ ] **내 결과 화면 새 필드**(`GET /v1/me/result`): API 가이드 체크리스트 「내 결과 화면」. 산타 조서 화면은 2026-12-02에 뺐다(「완료」 참고)
- [ ] **오류·한도 안내**: 지역 변경 한도(`429 REGION_CHANGE_LIMITED`, `REGION_CHANGE_SEASON_LIMIT`), 참가 등록 한도(`429 CLIENT_RATE_LIMITED`의 `retry_at`), `413 REQUEST_TOO_LARGE`. `/v1/admin/**`는 화면과 타입 생성에서 뺀다(API 가이드 체크리스트 해당 항목, 8·9절)

## 완료

- [x] **카드 문장을 다 쓸 때까지 심사 화면에 머물다가 결과로 넘어감**(2026-12-18, `fix/result-after-recap-ready`)
  - 왜: 오너 요청 "산타가 착한 짓 나쁜 짓 정리하는 중으로 로딩 걸리잖아. 그러지 말고 다 정리되면 그때 리캡 화면으로 넘어가셈." 결과 화면이 쓰는 중 자리 카드로 열리던 흐름을 없앤다.
  - 무엇을: 작업이 `RANKING_PENDING`·`SUCCEEDED`가 돼도 바로 넘어가지 않는다. 심사 화면이 리캡 스트림(`useRecapStream`)과 리캡 다시 부르기(`["me", "recap"]`, 결과 화면과 같은 키·간격)로 `recap_pending`을 보다가 `false`가 되면 `/result`로 간다. 기다리는 동안 제목은 `산타가 착한 짓·나쁜 짓을 정리하는 중.`, 안내는 `판정은 나왔어요. 다 정리되면 바로 결과로 넘어가요.`이고 `내 결과 보기` 링크는 숨긴다. 결과 화면은 받아 둔 완성 덱으로 착한 짓 1위부터 연다.
  - 상한: 리캡 조회가 오류를 내거나 다시 부르기 상한(`RECAP_POLL_LIMIT` 80번. 3초 간격이면 약 4분, 스트림이 살아 있어 5초 간격이면 약 6분 40초)을 다 쓰면 더 기다리지 않고 넘어간다(`isRecapWaitOver`, `frontend/src/lib/results.ts`). 서버가 채점 뒤 약 100초 안에 대체 문장으로라도 덱을 끝내므로 보통은 상한에 닿기 전에 넘어간다.
  - 예외: 새로고침하거나 주소로 `/result`에 바로 들어왔는데 아직 쓰는 중이면 지금처럼 쓰는 중 자리 카드가 기다린다.
  - 어디: `frontend/src/components/flow/screens.tsx`(`LiveAnalysisScreen`). 테스트는 `analysis-screen.test.tsx`, `results.test.ts`, `e2e/result.spec.ts`.

- [x] **심판 덱: 착한 짓·나쁜 짓 이유 줄, 나쁜 짓 1위·2위 띠, 점수 계산서 뺌, 옛 덱 비침 수정**(2026-12-18, `fix/recap-reason-flicker`)
  - 왜: 오너 신고 "옛 리캡 덱이 잠깐 보였다가 개선된 게 나옴", 요구 "이유 필수", "점수 계산서 빼". 나쁜 짓 카드에 "나쁜 짓 1위/2위"가 또렷이 보여야 한다.
  - 이유 줄: `NICE_TOP`·`NAUGHTY_TOP`의 `reason`을 제목 바로 아래 "이유" 줄로 화면·저장 PNG·공유 덱에 그린다(`frontend/src/components/flow/judgment-cards.tsx`). 이유가 없는 옛 공유 링크는 줄을 숨긴다.
  - 띠·색: 나쁜 짓 카드는 검은 바탕에 흰 테두리 띠, 착한 짓은 크림 바탕에 빨간 칠 띠다(`frontend/src/app/(flow)/result-polish.css` 끝 블록). 흰 카드 규칙(`:not(...)` 여러 개)이 나쁜 짓 검은 바탕을 덮던 우선순위를 바로잡았다. 둘째 장은 목차·버튼 이름·PNG 모두 2위다.
  - 점수 계산서: 서버가 `SCORE_BREAKDOWN`을 보내지 않고, 결과 화면은 이 카드가 와도 거른다(`drawableRecap`). 옛 공유 링크에서만 그린다. 덱은 보통 12장이다.
  - 옛 덱 비침: 리캡을 쓰는 동안 서버가 착한 짓·나쁜 짓만 빼고 판정 → 점수 계산서 → 방 칭호 순으로 보냈고, 화면은 그 덱을 그렸다가 완성되면 착한 짓 네 장을 앞에 끼워 넣었다. 이제 서버는 `JUDGMENT` 한 장만 보내고, 화면은 `recap_pending` 동안 쓰는 중 자리 한 장만 두었다가 착한 짓 1위부터 연다(`frontend/src/components/flow/result-extras.tsx` `slidesOf`). [API 가이드 심판 덱](api/frontend-api-guide.md#심판-덱-deck_version-3-2026-12-15)

- [x] **AdSense 신청 준비: 글 페이지 5개, 푸터 링크, robots·sitemap**(2026-12-18, [GTM 09](../gtm/09-adsense-application-runbook.md) 2단계, `feat/adsense-pages`)
  - 페이지: `/privacy`(개인정보 처리방침), `/terms`(이용약관), `/about`(소개), `/guide`(카카오톡 내보내기·올리기·결과 보기), `/faq`. `frontend/src/app/(docs)/`의 서버 컴포넌트라 정적으로 미리 렌더링되고, 자바스크립트 없이 본문이 HTML에 들어 있다.
  - 처리방침 6절 「광고와 분석 도구」는 런북 2-1 초안을 그대로 옮겼다(Google 광고 쿠키, `adssettings.google.com`, `aboutads.info`, GA4 차단 부가 기능, 국외 이전). 나머지 절(처리 항목, 보관 기간, Gemini 국외 이전, 공개 정보, 위탁, 삭제 요청, 안전 조치)은 `/review` 동의 문구, API 가이드 5·6.1절, 백엔드 설계 10.3절에서 가져왔다. **출시 전 법률 검토가 필요하다.**
  - 문의 메일: `frontend/src/lib/site.ts`의 `SITE_CONTACT_EMAIL` 한 곳만 바꾸면 처리방침·약관·FAQ에 모두 들어간다. 운영 문의 메일로 정했다(2026-12-18 오너 지정).
  - 결과 삭제: 프론트에 삭제 화면이 없어 FAQ와 처리방침은 "문의 메일로 닉네임과 함께 요청"으로 안내한다. 삭제 화면(`DELETE /v1/me`)이 생기면 두 페이지 문구를 바꾼다.
  - 서비스 종료 뒤 파기: 약관·처리방침은 "12/31 종료 뒤 참가 정보·결과를 지체 없이 파기"로 적었다. 백엔드에 자동 파기 작업은 없으니 운영자가 종료 뒤 직접 지워야 한다(백업은 최대 21일 뒤 자동 삭제).
  - 푸터: `SiteLinks`(`frontend/src/components/site-footer.tsx`)를 랜딩 `toon-footer`, 흐름 화면 공통 `FlowFrame`(안내 문구 아래), 글 페이지에 붙였다. 기존 화면은 링크만 더했다.
  - 크롤러: `app/robots.ts`는 `/classic`·`/original`·`/post-office`를 막고, `app/sitemap.ts`는 `/`와 글 페이지 5개만 싣는다.
  - 인스타그램: 서버는 인스타그램 DM JSON도 받지만 지금 화면은 카카오톡만 고를 수 있어 `/guide`는 카카오톡 내보내기만 안내한다.
  - 테스트: `frontend/src/app/(docs)/docs-pages.test.tsx`(페이지 제목, 광고 쿠키 고지·링크, 약관 필수 항목, 네 항목·65점 컷, robots·sitemap). `next build` 뒤 `next start`에서 다섯 경로와 `robots.txt`·`sitemap.xml`이 200이고 본문이 원본 HTML에 있는 것을 확인했다.

- [x] **판정서 포스터를 덜 촌스럽게, 공유 버튼은 첫 화면에**(2026-12-16, 오너 요구 "공유이미지 덜 촌스럽게 다듬어줘 특히 글꼴. 이미지 공유하기가 화면 첫 랜딩부터 버튼이 노출되면 좋겠어", `fix/share-poster-type`)
  - 포스터(`ConclusionPoster`): 눈송이 점, 금색 이중 테두리, 기울인 리본, 글로 그림자, 크림색 표 상자를 뺐다. 서체는 Noto Sans KR 가변 하나로 두고 굵기 대비로 위계를 잡는다. 판정 58px/800, 점수 72px/300 가는 숫자, 항목은 12px/400 이름과 15px/600 값을 가는 줄로 나눈다. 왼쪽 정렬이고 마스코트는 점수 오른쪽에 작게 둔다. 바닥 문구는 `santacut.me`로, WebKit에서 이모지로 찍히던 ✳는 뺐다.
  - 한글 자간은 0으로 두지 않는다. html2canvas는 자간이 0이면 단어 단위로 그리는데, WebKit에서 숫자와 한글이 섞인 단어 폭을 잘못 재서 글자가 겹친다. 같은 이유로 `font-feature-settings: "tnum"`도 쓰지 않는다.
  - 공유 버튼: 선물 판정 패널 맨 아래에 있던 `결론 카드 공유하기`를 "착한 아이/나쁜 아이" 제목 바로 아래로 옮겨 첫 화면에서 보이게 했다. 카드를 아직 쓰는 중(`recap_pending`)이거나 결론 카드가 없으면 `공유 이미지 준비 중`으로 보이고 눌리지 않는다. 화면의 다른 UI는 그대로다.
  - 테스트: `result-extras.test.tsx`에 버튼 위치와 대기 상태 테스트를 더했다(182개 통과). e2e 포스터 테스트(1080×1920, 글 넘침 없음)는 Chromium·WebKit 모두 통과했다.

- [x] **결론 카드 공유를 판정서 포스터로, "쓰는 중" 문구·카드별 공유 버튼 빼기**(2026-12-16, 오너 요구, `fix/conclusion-share`)
  - 결론 카드 공유: 덱 위 선물 판정의 `결론 카드 공유하기`는 이제 화면 밖에서만 그리는 9:16 판정서 포스터(`ConclusionPoster`, 360×640 → 1080×1920 PNG)를 내보낸다. 포스터에는 착한 아이/나쁜 아이, 총점, 판정 유형(`type_title`), 전체 등수, 선물 순서, 선물 도착 예정, 받을 선물이 들어간다. 나쁜 아이면 선물 순서와 도착 예정이 `해당 없음`, 받을 것이 `석탄 한 덩이`다. 파일 이름은 `santacut-conclusion.png`다. 브라우저가 파일 공유를 받으면 Web Share로 `share_text`와 함께 보내고, 받지 않으면 내려받는다. 화면에 보이는 선물 판정 카드 모양은 그대로다.
  - 전체 등수: 선물 판정과 포스터의 전체 등수는 `rank_label`에서 ` · ` 앞의 참가자 순위만 찍는다(`participantRank`). 예를 들어 `참가자 10명 중 3등 · 방 3명 중 말풍선 2등`은 `참가자 10명 중 3등`이 된다. 옛 덱 라벨의 `· 상위 38%`도 같은 규칙으로 빠진다. 라벨이 없으면 응답의 `rank`로 `311등`처럼 찍는다.
  - 뺀 것: 카드를 아직 쓰는 중(`recap_pending`)일 때 덱 위에 띄우던 "산타가 남은 카드를 쓰는 중이에요" 문구를 없앴다. 덱 끝의 쓰는 중 자리 카드는 그대로다. 카드 아래 `이 카드 공유` 버튼도 없앴다. `이 카드 저장`과 `전체 N장 개별 저장`은 남겼다.
  - 어디: `frontend/src/components/flow/result-extras.tsx`, `frontend/src/app/(flow)/result-polish.css`
  - 테스트: `result-extras.test.tsx`(공유 테스트를 결론 카드 공유로 옮김, `participantRank`, 전체 등수에 방 순위 없음, 포스터 내용, 나쁜 아이 포스터), `e2e/result.spec.ts`(쓰는 중 문구 없음, 착한 아이·나쁜 아이 포스터 PNG가 1080×1920이고 글이 포스터 안에 들어가는지)

- [x] **나쁜 짓 카드 검은 배경, 착한 짓·나쁜 짓 늘 두 장씩**(2026-12-18, 오너 요구, `fix/recap-min-two-sides`): 오너 요구는 "착한 짓 나쁜 짓 리캡 2장씩은 무조건 필수, 나쁜 짓은 검은 배경으로 착한 짓이랑 대비되게"였다.
  - 화면(`result-polish.css`): 심판 덱 `NAUGHTY_TOP` 카드(`.flow-judge-card.is-naughty-top`)를 검은 배경·흰 글씨로 바꿨다. 그전에는 착한 짓과 같은 크림 배경이라 흰 `나쁜 짓` 딱지가 거의 안 보였다. 저장 PNG와 공유 링크 페이지도 같은 클래스라 함께 바뀐다.
  - 서버(`RecapJudgmentDeck`): 근거 카드가 두 장보다 적은 쪽을 항목 점수 카드로 채워 쪽마다 늘 두 장이다.
- [x] **리캡 넘김 애니메이션 없애기, 착한 짓·나쁜 짓을 맨 앞에 두 장씩**(2026-12-17, 오너 요구, `fix/recap-order-nice-naughty`): 오너 요구는 "리캡 넘길 때 애니메이션 지워, 착한 짓 나쁜 짓 각각 2개씩, 착한 짓 나쁜 짓이 제일 첫 순서"였다.
  - 서버: 심판 덱 순서를 착한 짓 1·2위 → 나쁜 짓 1·2위 → 판정 → 나머지로 바꿨다(`RecapJudgmentDeck`). 쪽마다 두 장까지 싣는 규칙은 그대로다.
  - 화면(`result-extras.tsx`, `shared-deck.tsx`): 카드 등장 연출(`is-staged`)과 스와이프 때 카드가 손가락을 따라 미끄러지는 모션(`is-settling`, 옆 카드 미리 보기)을 지웠다. 이제 스와이프가 끝나면 다음 카드가 바로 바뀐다. 관련 CSS 키프레임도 지웠다. 등수는 첫 장 대신 `JUDGMENT` 카드에서 읽는다.
  - 공유 링크 페이지도 같은 규칙이다.
- [x] **공유 링크 페이지를 결과 화면과 같은 모양으로**(2026-12-15, 오너 요구, `feat/share-page-like-result`): 오너 요구는 "링크로 공유하기 페이지를 본 결과페이지랑 똑같이 생기도록, 단 본 결과페이지는 절대로 건드리지 마"였다. `/s/{token}`을 프론트 화면(`app/(flow)/s/[token]/page.tsx`)으로 옮겼다. 결과 화면의 틀(`FlowFrame`), 덱 위 선물 판정, 카드 얼굴(`JudgmentFace`, `RecapFace`), 진행 막대·목차·스와이프를 그대로 쓴다. 착한 짓·나쁜 짓은 결과 화면처럼 쪽마다 두 장까지 `1위`·`2위`로 번호를 붙인다. 결과 화면처럼 자동 넘김과 말투 선택은 없다. 새 덱 컴포넌트(`shared-deck.tsx`)는 읽기 전용이라 카드 저장·공유, 이름 가리기·인용문 숨기기, 결론 카드 공유 바로가기, 링크 관리가 없다. 선물 판정에는 선물 순서 없이 도착 예정일만 날짜로 보인다. 결과 화면 파일은 한 줄도 바꾸지 않았다.
  - 데이터: 새 API `GET /v1/public/shares/{token}`([API 가이드](api/frontend-api-guide.md))을 서버에서 읽는다. 링크 미리보기 메타 태그(제목·설명·1200×630 이미지)는 `generateMetadata`가 백엔드 페이지와 같은 문구로 만든다. 이미지는 여전히 백엔드의 `/s/{token}/image.png`다.
  - 라우팅: `next.config.ts`의 `/s/:path*` rewrite를 `fallback`으로 옮겼다. 화면이 있는 `/s/{token}`은 프론트가 받고, `image.png`와 글꼴은 백엔드가 받는다.
  - 남은 차이: 표지 카드가 없다. 21판 전에 만든 심판 덱 링크에는 구조 값이 없어 막대·표 자리가 빈다(다시 공유하면 채워진다). 링크가 없을 때 안내 화면은 같지만 응답 코드는 `200`이다.
  - 테스트: `shared-result-screen.test.tsx`, `next-config.test.ts`.

- [x] **덱 도입부를 한 장으로**(2026-12-15, 오너 요구, `fix/issue-260`): 새 덱은 기록 카드(`STAT`) 없이 숫자 카드 한 장으로 시작한다. 숫자 카드가 입버릇 TOP 5(`ranking`, `phrase_facts`의 처음 쓴 때 포함)와 시간대 한 줄(`peak_line`)을 함께 그린다. 320px에 맞추려고 숫자 카드에는 막대 그래프를 그리지 않는다. `drawableRecap`이 `phrase_facts`를 순위가 있는 `NUMBERS` 카드에도 붙인다. `STAT` 카드가 든 옛 덱은 그대로 그린다.
- [x] **카드 숫자·날짜 바로잡기 화면 몫**(2026-12-15, 이슈 #260, `fix/issue-260`): 입버릇 기록 카드 TOP 5 줄마다 `phrase_facts`의 처음 쓴 때와 말을 붙이고, 목록 아래에 세는 기준("나온 자리를 모두 센 값")을 찍는다. `drawableRecap`이 응답의 `phrase_facts`를 그 카드로 옮긴다. 분석 범위의 2026년 첫 메시지 뒤에는 `first_message_speaker`(`상대1` 등)를 붙인다. 결론 카드 착한 짓·나쁜 짓 칸의 접근성 이름도 실제 줄 수(`TOP 1`)에 맞췄다. 숫자 카드 비교의 방 순위는 서버가 빼서 프론트 작업이 없다. 테스트: `recap-cards.test.tsx`, `result-disclosure.test.tsx`.

API 가이드 체크리스트에서 이미 체크된 항목과 프론트가 끝낸 항목이다. 2026-12-02 항목은 `feat/fe-recap-v2` 브랜치에서 했고 PR 번호는 PR을 열 때 붙인다.

- [x] **심판 덱 UI(`deck_version: 3`)**(2026-12-15 밤, `feat/recap-judgment-deck`): 오너 지시는 "리캡은 연말 결산이 아니라 선물을 받을 만큼 착한 아이였나를 가리는 심판"이다. [리캡 심판 덱 계약](design/recap-judgment-deck.md)의 11종 카드를 새 렌더러로 그렸다([API 가이드 「심판 덱」](api/frontend-api-guide.md#심판-덱-deck_version-3-2026-12-15)).
  - 덱: 판정(`JUDGMENT`)이 첫 장이고, 착한 짓 1위 → 나쁜 짓 1위 → 점수 계산서 → 방 안 칭호 → 올해의 장면 → 올해의 활동 → 올해의 단짝 → 최종 선고 → 판결 요약 → 우리 방 판결표 순이다. 표지는 없다. 카드 한 장에 큰 숫자 하나와 한 줄 해석만 둔다. 착한 짓·나쁜 짓 카드의 진행 막대 칸 색과 딱지는 앞 덱과 같다.
  - 덱 위 선물 판정 카드(`GiftVerdict`)를 지웠다. 판정 카드와 내용이 겹친다. `ResultExtras`의 `deliverySequence` prop도 함께 뺐다. 옛 덱에서도 선물 판정 카드는 더 나오지 않고, 착한 아이·도착은 판정·요약 카드에서 본다.
  - 저장·공유: 결론 카드 한 장만 공유하던 버튼을 카드마다 `이 카드 공유`·`이 카드 저장`으로 바꿨다(옛 덱도 같다). 지금 카드의 최종 상태 사본을 PNG로 만들고, 공유는 브라우저가 파일 공유를 받으면 Web Share로 PNG 파일을 보내며 받지 않으면 내려받는다. `전체 N장 개별 저장`은 그대로다.
  - 톤: 덱 위 `매운맛`/`순한맛` 버튼(기본 매운맛)이 `type_line`·`line`·`sentence_line`의 `_mild`·`_spicy`를 고른다. 고른 톤은 `localStorage`(`santacut.recap.tone`)에 남고, 저장소를 못 쓰면 그 방문 동안만 유지한다. PNG도 고른 톤으로 그린다.
  - 공유 토글: `SHARE_SUMMARY`·`GROUP_TABLE`이 보일 때만 `이름 가리기`(본인 `나`, 나머지 `○○`)와 `인용문 숨기기`가 나온다(`aria-pressed`). PNG에도 그대로 들어간다. 판결 요약에는 덱의 `NICE_TOP`·`NAUGHTY_TOP` 실제 인용문을 칭호 아래 함께 싣고, `인용문 숨기기`를 켜면 뺀다.
  - 옛 덱 대체: `deck_version`이 없거나 3보다 작으면 지금까지의 렌더러로 그린다. 심판 덱에서는 모르는 `kind`를 건너뛰고, 없는 필드는 그 줄을 자리째 숨긴다. 빈 문자열과 `"null"`·`"undefined"` 글자도 없는 값으로 보아 찍지 않는다.
  - 크기: 320×569 카드에 맞췄고, 덱 위 톤 버튼·공유 토글·저장 버튼의 누르는 곳은 높이 44px 이상이다.
  - 어디: `frontend/src/lib/results.ts`(`JudgmentCard`, `RecapTone`, `isJudgmentDeck`, `drawableRecap`의 `judgment_cards`), `frontend/src/components/flow/judgment-cards.tsx`(새 파일), `frontend/src/components/flow/result-extras.tsx`, `frontend/src/components/flow/screens.tsx`, `frontend/src/app/(flow)/result-polish.css`(`flow-judge-*`, `flow-recap-tone`, `flow-recap-toggles`), 테스트 덱 `frontend/src/test/judgment-deck.ts`.
  - 남은 것: 백엔드가 `deck_version: 3`을 보내야 새 화면이 켜진다(P1 「심판 덱이 실제 응답으로 켜지는지 확인」).

- [x] **결론 카드를 연말 포스터로 새로 그리기, 착한 짓·나쁜 짓 TOP 3**(2026-12-15 밤, `feat/recap-conclusion-redesign`): 오너 지적은 "결론이 병신이야 아예 새롭게 바꿔", "착한 짓 나쁜 짓 항목 더 추가"였다. Spotify Wrapped 마지막 요약 카드처럼 한 장에 다 보이고 캡처해서 돌리기 좋은 포스터로 바꿨다. 결론 카드 공유·저장 PNG(1080×1920)도 같은 모양이다.
  - 위에서 아래로: 빨강(선물)·숯검정(석탄) 띠에 "착한 아이"/"나쁜 아이" 도장, 점수, 등급과 `컷 65 · {거리}`. 그 아래 "착한 짓 TOP 3"(크림 바탕·빨간 리본)과 "나쁜 짓 TOP 3"(숯색 바탕·석탄 표시)을 두 칸으로 나란히 놓고 번호·상 이름·짧은 칩을 찍는다. 375px 화면과 내보내기 사본에서는 칩 옆 인용문도 한 줄 더 보인다. 마지막으로 캐릭터(`title`), 순위(`rank_label`), "선물 도착 예정 …" 또는 석탄 안내를 장부 줄로 찍고, 맨 아래는 `santacut.me · 2026`이다.
  - 뺀 것: 네 숫자(`highlights`), `final_line`, `santa_memo`, 칩 줄, `friend_call`, 해시태그, 영웅 인용 말풍선. 필드는 그대로 오지만 결론 카드에는 그리지 않는다. 결론 카드에는 카드 머리 순위와 "결론" 머리말이 없고, 순위는 장부 줄에 있다(목차 이름은 그대로 "결론").
  - 데이터: 새 선택 필드 `top_nice`·`top_naughty`(각각 최대 3개, `{label, quote, chip_text}`)를 쓴다. 필드가 없거나 `null`이면 덱의 착한 짓·나쁜 짓 카드(`side`, 없으면 종류) 앞 세 장, 그것도 없으면 `best_nice`·`worst_naughty` 한 칸으로 채운다. 이름도 줄도 없는 줄은 버리고, 한쪽이 비면 그 칸에만 "산타가 못 찾았어요"를 찍는다.
  - 덱은 근거 카드 착한 짓 4장·나쁜 짓 4장까지 받는다. 최악 길이 e2e 덱을 18장(표지 포함 19칸)으로 늘려 진행 막대·목차 칸 수를 확인한다.
  - 어디: `frontend/src/components/flow/recap-cards.tsx`(`ConclusionBody`), `frontend/src/lib/results.ts`(`top_nice`·`top_naughty` 타입과 덱 대체), `frontend/src/app/(flow)/result-polish.css`(`flow-concl-*`). 검증: 단위 테스트(도장·점수·컷·장부 줄, 서버 TOP 3·대체·빈 칸, `null` 글자 없음), e2e 320/360/375 맞춤과 PNG 저장.
- [x] **리캡 카드 글이 사라지는 문제 고치기, 최종 판정 카드 다시 그리기**(2026-12-15 저녁, `fix/recap-verdict-reveal`): 오너 지적은 "리캡 화면마다 랜딩이 이상해 — 보였다가 사라졌다 클릭해야 다시 보임", "최종판정 UI 구리고 내용도 구려"였다.
  - 원인: 덱이 선물 판정 카드 아래에 있어서 첫 카드는 글이 다 보이는 상태로 먼저 그려졌다. 무대가 화면에 절반 넘게 들어오는 순간 `viewed`가 켜지면서 같은 카드에 `is-staged`가 붙었고, `.flow-beat`가 `animation-fill-mode: both` 때문에 투명도 0으로 돌아갔다. 줄마다 최대 3.5초쯤 늦게 다시 나타나니, 읽던 글이 사라졌다가 기다리거나 눌러야(탭하면 연출을 건너뜀) 돌아오는 것처럼 보였다.
  - 고친 것: 연출 여부는 카드가 처음 그려지기 직전(`useLayoutEffect`)에 한 번만 정한다. 그 순간 무대가 화면에 절반 넘게 있고 처음 보는 카드일 때만 연출한다. 아니면 최종 상태로 고정하고, 나중에 스크롤로 들어와도 다시 숨기지 않는다. 연출 시간표도 줄여서 모든 줄이 3초 안에 나타난다(`VALUE_AT` 1.2→0.9초, 줄 간격 0.25→0.2초).
  - 최종 판정 카드: 착한 아이/나쁜 아이와 서버 도장, 등급(`grade`, 서버 `verdict`가 다르면 덧붙임), 0~100 게이지 하나(선물 컷 65 점선, 내 점수 표시, `컷 +7.40` 배지), 덱에 든 착한 짓·나쁜 짓 카드 수와 쪽별 첫 상 이름, 참가자 수가 든 순위, 도착 예정(시뮬레이션 안내 포함, 나쁜 아이는 "올해 선물은 없어요"), `verdict_line`을 산타의 한마디로 넣었다. 구간표, 점수 칩 세 개, 산타 그림은 뺐다. 선물 덱은 크림·빨강, 석탄 덱은 숯색이다. 게이지가 차오르는 연출은 연출할 때만 돌고, 동작 줄이기 설정에서는 꺼진다.
  - 서버 필드는 그대로 쓴다. 착한 짓·나쁜 짓 수는 덱 카드의 `side`를 세서 만들기 때문에 서버에 새로 요청할 필드는 없다.
  - 어디: `frontend/src/components/flow/result-extras.tsx`, `recap-cards.tsx`, `frontend/src/app/(flow)/result-polish.css`, `flow.css`. 검증: 단위 테스트(화면 밖에서 처음 그려진 첫 장은 끝까지 최종 상태, 판정 카드 게이지·집계·석탄 덱), e2e "리캡 카드 글은 클릭하지 않아도 사라지지 않는다"(첫 장, 반쯤 걸친 덱, 다음 장을 각각 3초씩 지켜봄).
- [x] **리캡 덱 오너 피드백 반영: 착한 아이·도착 되살리기, 입버릇 기록 빼기, 바로 결과로**(2026-12-15 오후, `fix/recap-deck-followups`): 오너 지적은 "선물받는날짜 어디감", "착한아이 나쁜아이 어디감", "장부 왤케 느림", "입버릇기록은 또 왜함", "리캡 내용 별론데"다. 착한 아이와 도착은 위쪽 선물 판정 카드에만 있어서, 덱을 넘기거나 공유하면 사라졌다. 결론 카드의 "두구두구 짠" 도착 연출은 바로 전 작업에서 지웠다.
  - 판정·요약 카드(`recap-cards.tsx`의 `giftLine`, `DeliveryLine`): 판정 카드의 큰 글자를 `착한 아이`·`나쁜 아이`로 바꾸고, 서버 `verdict`가 다르면(`내년 유망주`) 구간 이름 뒤에 붙인다. 요약 카드는 `착한 아이`와 점수 → 구간 이름 → `선물 도착 예정 12월 25일 새벽` 순으로 시작한다. 공유 PNG도 같은 카드를 그리므로 두 줄이 들어간다. 착한 아이는 카드 `gift_eligible` → 판정 카드 → 응답 `gift_eligible` → `skin` 순으로, 도착은 요약 카드 `delivery_label` → 판정 카드 `delivery_label`·`delivery_eta` 순으로 고른다. 백엔드가 더하는 카드 필드는 모두 선택이다. 판정 카드 도착 줄도 `{label} 굴뚝 도착`에서 `선물 도착 예정 {날짜} {때}`로 바꿨다. 320px에서는 요약 칸 4개를 한 줄로 놓아 자리를 냈다(`result-polish.css`).
  - 입버릇 기록: `PhraseRecord`와 `phraseFactLine`, 그 테스트를 지웠다. `PhraseFact` 타입과 `phrase_facts` 필드는 남겼다.
  - 바로 결과로(`screens.tsx`, `results.ts`): 심사 화면은 `RANKING_PENDING`·`SUCCEEDED`(`isRecapReady`)에서 바로 `/result`로 간다. 오전에 넣은 `waitForSettledRecap`(110초 대기)·`RECAP_WAIT_*`, 25초 `먼저 결과 보기` 링크(`WRITING_SKIP_MS`), "산타가 카드를 쓰는 중." 제목은 지웠다.
  - 쓰는 중 자리 카드(`result-extras.tsx`의 `WritingCard`): `산타가 착한 짓·나쁜 짓 장부를 정리하는 중`, `벌써 카드 N장 도착 · 남은 카드는 이 자리에 바로 나타나요`, 2.5초마다 넘어가는 세 단계(`WRITING_STEPS`)를 보여 준다. 줄인 움직임이면 첫 단계에 머물고, 자동 넘김은 여기서 멈춘다.
  - 이 브랜치의 "덱이 보일 때만 자동 넘김"과 접근성 수정은 그대로 두었다. e2e 자동 넘김 테스트는 덱을 화면에 올린 뒤 `자동 넘김` 토글(`aria-pressed`)로 확인하게 고쳤다.
  - 테스트: `recap-cards.test.tsx`(착한 아이·나쁜 아이와 도착을 고르는 순서), `result-extras.test.tsx`(판정·요약 장, 나쁜 아이 응답, 쓰는 중 자리의 단계), `result-disclosure.test.tsx`(접힌 칸에 입버릇 기록 없음), `analysis-screen.test.tsx`(카드 문장을 기다리지 않고 바로 이동). e2e `result.spec.ts`는 결론 장의 착한 아이·도착, 바로 결과로 가는 흐름, 쓰는 중 자리 글, 320/360/375px 최악 길이 덱의 판정·요약 카드 맞춤을 본다. `✳` PNG 저장 테스트도 통과한다.
  - 남은 것: "리캡 내용 별론데"는 카드 문장(백엔드) 쪽 일이다. 이 작업에서는 화면 연결만 했다.

- [x] **착한 짓·나쁜 짓 리캡 덱(F2~F9)**(2026-12-15, 오너 요청 "리캡 내용 국밥처럼 채워놔 대기업 레퍼런스 참고해서", `feat/recap-deck`): [리캡 덱 설계](design/recap-deck.md)의 프론트 단위 F2~F9를 반영했다. 백엔드가 붙이는 `side`·`sent_at`·`best_nice`·`worst_naughty`는 모두 없어도 되게 그렸다([API 가이드 「착한 짓·나쁜 짓 덱」](api/frontend-api-guide.md#착한-짓나쁜-짓-덱-2026-12-15)).
  - F2·F6 조작(`result-extras.tsx`): 카드마다 누르던 진행 버튼을 `role="progressbar"` 막대 하나로 바꿨다. 칸은 카드 수만큼이고, 착한 짓 칸은 빨강, 나쁜 짓 칸은 먹색이며, 지금 칸이 머무는 시간만큼 차오른다. 카드 왼쪽 3분의 1을 누르면 이전, 나머지를 누르면 다음이다. 연출 중에 누르면 먼저 마지막 모습을 보여 준다. 밀기·좌우 화살표·`이전`·`다음`·`목차`(쪽 표시와 상 이름이 붙는다)로도 넘긴다. 6초(글이 많은 카드 8초, 연출 카드는 2초 더) 뒤 다음 장으로 가고 마지막 장과 쓰는 중 자리에서 멈춘다. `자동 넘김` 토글 버튼(이름은 그대로 두고 `aria-pressed`로 켜짐을 알린다), 길게 누르기, 탭 가림, 목차 열림, 덱이 화면에 절반 넘게 보이지 않을 때(`IntersectionObserver`)가 남은 시간을 지킨 채 멈추게 한다. 첫 장 연출도 덱이 절반 넘게 보인 뒤에 시작한다. 카드 무대는 `role="group"`이다. `prefers-reduced-motion`이면 연출과 자동 넘김, 멈춤 버튼이 없다. 마지막 장에는 `처음부터 다시 보기`가 있다.
  - F3 착한 짓·나쁜 짓 카드(`recap-cards.tsx`): `side`(없으면 `kind`)로 쪽을 정한다. 착한 짓은 흰 카드에 빨간 `착한 짓` 딱지와 리본·선물 그림, 나쁜 짓은 먹색 카드에 테두리 `나쁜 짓` 도장(−4도)과 석탄 그림이다. 순서는 상 이름 → 말풍선(없으면 칩을 크게) → 칩 → `chip_note` → `보낸 때 3월 16일 13:56`(`sent_at`) → `line`이고, 빈 값은 자리를 남기지 않는다. 옛 키커(`산타 픽 · 인정 부문`)는 `착한 짓 · 산타 픽 · 인정 부문`으로 찍는다. 이 카드들도 첫 방문에 등장 연출을 한다.
  - F4 표지: `scope`가 있으면 첫 장이 표지다(`산타가 2026년 대화를 읽었어요`, 분석 메시지 수를 0부터 센다, 일부만 채점했으면 그 줄, `착한 짓 → 나쁜 짓 → 산타 판정` 길잡이, `착한 짓부터 볼게요`). 표지는 서버 카드가 아니라 저장·공유하지 않는다.
  - F5 판정·요약 카드: 판정 카드 칩이 `{점수}점 · 선물 컷 65점 · 컷 {거리}`가 되었고, 도착 줄 바로 아래 `재미로 보는 배송 시뮬레이션이에요`가 붙는다. 결론 카드는 요약 카드로 다시 짰다. 구간 이름·점수·순위 → `올해의 착한 짓`·`올해의 나쁜 짓` 칸(없으면 `… · 산타가 못 찾았어요`) → 칭호·유형 → 요약 칸 4개 → 마지막 한 줄 → 칩 → 산타의 한마디 → 친구 소환 → 해시태그 순이다. 두 칸이 모두 비었을 때만 `hero_quote`를 찍는다. 요약 칸 필드가 없는 옛 덱은 덱의 첫 착한 짓·나쁜 짓 카드에서 옮긴다(`results.ts`의 `withSummarySlots`). 공간을 내려고 결론 카드의 배송 그림(`ArrivalReveal`)은 지웠다. 배송은 판정 카드에 있다.
  - 캐릭터 카드: 서버가 `rarity_line`(`참가자 1,204명 중 12%가 같은 유형`)을 보내면 유형 이름 아래에 찍고 `이 유형 N%` 칩은 뺀다. 없으면 예전처럼 칩만 둔다.
  - 기록 카드: 그래프·TOP 5가 없고 세부 사실이 한 줄 이하이면 숫자를 가운데 크게 두는 `is-solo` 모양이다. 서버가 기록 카드를 더 보내도 카드 수를 자르지 않는다(15장까지 e2e로 확인).
  - F7 덱 아래 안내(`result-disclosure.tsx`): 접힌 칸 하나 `분석 범위와 기준 확인`에 분석 범위 → 점수와 지표 기준(접는 칸이 아니라 안의 한 절) → 배송 시뮬레이션 안내(`DeliveryNotice`) → 입버릇 기록 → 생성 시간 순으로 싣는다. `보고서`라는 말은 없다.
  - F8 쓰는 중(`screens.tsx`, `results.ts`): 2026-12-15 오후에 되돌렸다(위 항목). 그 전에는 심사 화면이 `RANKING_PENDING`·`SUCCEEDED` 뒤에도 `recap_pending`이 `false`가 될 때까지(상한 110초, `waitForSettledRecap`) 춤을 이어 갔고, 25초 뒤 `먼저 결과 보기` 링크를 띄웠다. 결과 화면은 쓰는 중 자리 카드로 남은 카드를 기다린다. 주소로 바로 들어와 반쪽 덱을 받으면 지금처럼 끝에 쓰는 중 자리 카드가 붙고 자동 넘김이 거기서 멈춘다.
  - F9 접근성·320px: 카드는 `aria-roledescription="카드"`와 `9장 가운데 4장, 착한 짓 1 · 감사장인상` 꼴의 이름을 갖고, 장이 바뀌면 `aria-live` 영역이 같은 글을 읽는다. 카드 영역은 초점을 받고(`tabIndex=0`) 넘겨도 초점이 남는다. 누르는 버튼은 44px 이상이다. 320/360/375px에서 표지와 15장 모두 가로 스크롤과 잘린 글이 없다.
  - 테스트: 단위는 `recap-cards.test.tsx`(쪽 모양·대체·날짜·`null` 글자 없음·요약 칸·표지·`is-solo`), `result-extras.test.tsx`(진행 막대·눌러 넘기기·화살표·자동 넘김·멈춤·화면 밖 멈춤·탭 가림·길게 누르기·줄인 움직임·표지·옛 요약 칸), `result-disclosure.test.tsx`(접힌 칸 순서), `analysis-screen.test.tsx`(25초 뒤 `먼저 결과 보기`), `results.test.ts`(`waitForSettledRecap`, 요약 칸 옮기기)다. e2e `result.spec.ts`는 눌러 넘기기·화살표, 자동 넘김과 멈춤, 카드 문장까지 춤 유지, 표지를 포함한 15장 최악 길이 덱의 320/360/375px 맞춤을 본다.
  - 남은 것: 다른 장의 `이 카드 저장` 버튼(설계 6절 공유)과 첫 나쁜 짓 카드로 넘어갈 때의 0.3초 바탕 전환은 넣지 않았다. 먹색 위 빨강 대비는 큰 글자에만 쓰지만 도구로 다시 재지 않았다.

- [x] **결과 화면을 리캡 카드 캐러셀로 되돌린다**(2026-12-14, 오너 결정, 서버 보고서 끄기와 함께, `feat/recap-only`): 오너가 장문 보고서를 접고 리캡 카드 덱으로 돌아가기로 했다. 서버는 `RECAP_REPORT_ENABLED` 기본값을 `false`로 바꿔 새 결과에 `report: null`, `report_pending: false`를 준다. 프론트에서 바꾼 것은 아래와 같다.
  - 결과 화면(`result-extras.tsx`)은 `recap.report`가 있든 없든 늘 `RecapFace` 카드 캐러셀을 그린다. 2026-12-08 `5199a395`에서 지운 캐러셀을 지금 코드 위에 되살렸다. 손으로 밀어 넘기기, 이전·다음 버튼, "지금 카드 n / N", 진행 막대 버튼, "전체 카드 보기" 목록(`recapListName`), 카드마다 처음 볼 때만 도는 등장 연출(`STAGED_KINDS`, 누르면 건너뜀)이 다시 들어갔다. 예전 결과에 `report`가 실려 와도 보고서 절(판결·착한 짓 장부·나쁜 짓 장부 등)은 어디에도 그리지 않는다. `recap-report.tsx`(보고서 화면, 뼈대, 카드로 만든 대체 보고서)와 `quoteAttribution`은 지웠다.
  - #241에서 판결과 점수를 맨 앞에 둔 배치는 develop의 #242·#243(Seoheeda)과 합치면서 덱 위 선물 판정 카드(`GiftVerdict`, `flow-recap-verdict`)로 바꿨다. "착한 아이/나쁜 아이", 총점(`score_text`), 선물 판정, 선물 순서(`gift_eligible`·`delivery_sequence`, 리캡에 없으면 내 결과의 `delivery_sequence`), "결론 카드 공유하기" 바로가기가 들어 있다. 총점이 두 번 찍히지 않게 따로 두던 "산타 판정" 머리(`VerdictCover`, `flow-recap-ruling`)는 지웠다. 등급과 선물 컷 거리는 판정·결론 카드에서 본다. #242가 예전 저장 보고서를 접어 두던 "자세한 분석 보기"도 장문 보고서를 어디에도 두지 않는다는 오너 결정에 따라 넣지 않았다.
  - 카드 문장을 아직 쓰는 중(`recap_pending`)이면 덱 끝에 "산타가 쓰는 중인 카드" 자리 카드(흐린 자리 줄)를 두고, 덱 위에 "산타가 남은 카드를 쓰는 중이에요"를 띄운다. 완성 덱이 오면 자리 카드가 새 카드로 바뀌고 보던 자리는 그대로다. 결론 카드 공유·저장, 전체 카드 저장, "결론 카드 공유하기" 바로가기는 카드를 다 쓴 뒤에만 보인다.
  - 그대로 둔 것: 결론 카드 공유·저장, 전체 카드 개별 저장, 링크 공유, 접어 둔 "분석 범위와 기록 확인"(분석 범위·입버릇 기록·생성 시간), "점수와 지표 기준", 배송 시뮬레이션 안내, 순위 문구.
  - 생성 시간은 "점수 6.4초"만 찍고 "보고서 생성 …"은 뺐다(`timingLine`). 고정 안내 문구는 #242의 "점수와 판정은 생성 시점에 고정돼요. 선물 순서는 다른 참가자 결과에 따라 바뀔 수 있어요."로 합쳤다.
  - 심사 화면(`screens.tsx`)은 보고서를 기다리지 않는다. 작업이 `RANKING_PENDING`·`SUCCEEDED`가 되면(`isRecapReady`) 바로 `/result`로 넘어가고, 남은 카드 문장은 결과 화면이 리캡 스트림과 다시 부르기로 채운다. "산타가 보고서를 쓰는 중." 제목과 안내 문구, `waitForSettledRecap`·`isReportSettled`·`RECAP_WAIT_*`는 지웠다.
  - 2026-12-15 오너 재확인: develop의 #244(Seoheeda, `RECAP_REPORT_ENABLED` 기본 `true`, 판정 카드 아래 보고서 본문·작성 중 안내·카드로 만든 대체 보고서)와 #246(보고서 요약 `RecapDigest`·「전체 분석 보기」, 그에 맞춘 겨울 회색 색 정리)을 합치면서 보고서 쪽은 모두 우리 쪽으로 되돌렸다. 기본값은 `false`이고, 결과 화면은 판정 카드와 리캡 카드 캐러셀뿐이며 보고서를 기다리지 않는다. `recap-report.tsx`는 지운 채로 둔다. "리캡이 너무 짧다"는 지적은 다음 작업인 착한 아이·나쁜 아이 덱([`docs/design/recap-deck.md`](design/recap-deck.md), 근거 카드를 더 싣는다)으로 푼다.
  - 테스트: 단위 테스트는 `result-extras.test.tsx`(캐러셀 넘기기·밀기·목록·등장 연출, `report`가 있어도 보고서를 그리지 않음, 쓰는 중 자리 카드와 공유 도구 숨김), `result-disclosure.test.tsx`(생성 시간), `results.test.ts`(리캡 스트림 닫힘)다. e2e `result.spec.ts`는 캐러셀 화면, 밀어 넘기기, 쓰는 중 자리 카드, 보고서를 기다리지 않는 심사 화면, 보고서가 실린 예전 결과, 320/360/375px에서 모든 카드 글이 카드 안에 들어가는지를 본다([API 가이드 「장문 보고서 `report`」](api/frontend-api-guide.md#장문-보고서-report)).

- [x] **대체 보고서 null 글자 없애기, 첫 입버릇 말, 나의 순위 닉네임**(2026-12-11, 이슈 #232, 백엔드와 함께, `fix/issue-232`): 서버 보고서가 없을 때 카드로 만드는 대체 보고서(`reportFromCards`, `recap-report.tsx`)가 근거 카드 한 줄(`line`, nullable)을 `${label}: ${line}`으로 이어 "물음표장인상: null"을 찍었다. 한 줄이 없으면 상 이름만 싣고(`evidenceParagraph`) 근거 카드도 한 줄이 없으면 그 줄을 그리지 않는다(`recap-cards.tsx`, 타입 `line: string | null`). "입버릇 기록"은 서버 `phrase_facts[].first_text`로 "ㄱㄱ 24번 · 첫 03.16 13:56 '4월첫재쭈 ㄱㄱㅍ'"처럼 첫 말을 함께 찍는다(`phraseFactLine`). 랭킹 "나의 순위" 카드는 이 탭에 저장한 닉네임이 없으면 "참가자"로 찍었다. 이제 `GET /v1/me`의 닉네임을 먼저 쓴다(`LiveRankingScreen`). 물음표 개수는 서버 글에 함께 오므로 프론트 변경이 없다. 테스트는 `result-extras.test.tsx`, `result-disclosure.test.tsx`, `ranking-screen.test.tsx`에 있다([API 가이드 「분석 범위와 점수·지표 기준」](api/frontend-api-guide.md#분석-범위와-점수지표-기준-2026-12-10)).
- [x] **입버릇 기록과 분석 기간 첫 메시지 보여 주기**(2026-12-10, 이슈 #226, 백엔드와 함께, `fix/issue226-accuracy`): 리포트에 'ㅇㅋ' 횟수, 2026년 첫 메시지 날짜, 첫 ㄱㄱ 날짜·시간이 없어 원본과 대조할 수 없다는 보고다. 분석 범위 안내(`ScopeNotice`)에 서버 `scope.first_message_at`으로 "2026년 첫 메시지 2026.01.16 21:13"을 더하고, 그 아래 "입버릇 기록"(`PhraseRecord`, `result-disclosure.tsx`)에 서버 `phrase_facts`를 "ㄱㄱ 24번 · 첫 03.16 13:56"처럼 찍는다(`phraseFactLine`, `results.ts`). 'ㅇㅋㅇㅋ'가 'ㅇㅋ' 2번으로도 세어진다는 안내를 함께 둔다. 값이 없는 옛 결과는 예전 화면 그대로다. 단위 테스트는 `result-disclosure.test.tsx`에 더했다([API 가이드 「분석 범위와 점수·지표 기준」](api/frontend-api-guide.md#분석-범위와-점수지표-기준-2026-12-10)).
- [x] **분석 범위·점수와 지표 기준·근거 부족 항목을 결과 화면에 밝힌다**(2026-12-10, 오너 보고, 백엔드와 함께, `fix/report-scope-scoring`): 2019~2026년 카카오톡 파일로 받은 보고서가 2026년 대화만 본 것인데 그 사실이 없었고, '방 평균'·'보통 사람'·'전체 평균' 같은 비교 집단과 점수 공식도 알 수 없었다는 보고다. 2026년만 분석하는 규칙은 그대로 두고 밝히기만 한다. 결과 화면(`result-extras.tsx`) 맨 위에 서버 `scope`로 "2026년 대화만 분석했어요 · 분석 메시지 880개(전체 10,909개 중) · 파일 기간 2019.04.01~2026.12.07 · 2019.04.01~2025.12.31은 제외"를 두고(일부만 골라 채점했으면 그 안내도 붙인다, `ScopeNotice`), 보고서 절 제목마다 "2026년 대화 기준"을 단다(`recap-report.tsx`). 보고서 아래에는 접는 "점수와 지표 기준"(`ScoreDefinitions`, 서버 `definitions.items` 그대로)을 둔다. 근거 부족 항목을 총점에서 뺀 결과면 항목 막대 아래와 기준 칸에 "근거 부족으로 총점에서 뺀 항목: 존중 · 바꾸기 전 72.25점 → 지금 78.00점"을 찍는다(`LowConfidenceNote`, `score_formula`). 결과 화면 맨 위에 "실제 선물은 배송되지 않아요. 점수와 배송 시각은 재미용 시뮬레이션이에요."를 두고, 도착 시각은 분 없이 날짜와 대략의 때("12월 26일 새벽")로만 찍는다(`formatDeliveryDate`, 판정 카드가 `delivery_eta`로 직접 만들 때도 같다). 새 컴포넌트는 `result-disclosure.tsx`, 단위 테스트는 `result-disclosure.test.tsx`다. 서버 글이 바뀌어(`"나를 뺀 4명 평균의 2.4배"`, `"이 방 참여자 5명 중 1위"`, `"참가자 126,000명 중 48,213등 · 상위 38%"`, `"12월 25일 새벽"`) 단위 테스트 목과 e2e 목도 맞췄다. 화면 스냅숏(`verdict-export`)에 들어가는 판정 카드 목은 바꾸지 않았다. `scope`·`definitions`·`score_formula`가 없는 옛 결과는 예전 화면 그대로다([API 가이드 「분석 범위와 점수·지표 기준」](api/frontend-api-guide.md#분석-범위와-점수지표-기준-2026-12-10)).
- [x] **보고서가 다 될 때까지 결과로 넘어가지 않고 결과 화면도 한 번에 그리기**(2026-12-10, 오너 요청, `feat/result-wait-full`): "보고서가 100% 완성되기 전에는 결과 보기로 보고서에 들어가지 못하게 하라", "보고서 페이지에서 항목이 안 나와 기다리는 시간이 너무 길다"는 지적이다. 결과 화면에 들어가서 절마다 뼈대가 남아 있는 걸 지켜보는 게 더 답답하다는 뜻이라, 2026-12-09의 "판결 묶음이 보이면 바로 넘어가기"를 되돌렸다. 심사 화면(`screens.tsx`의 `LiveAnalysisScreen`)은 `waitForSettledRecap`이 `isRecapSettled`(`recap_pending`·`report_pending` 모두 `false`, 리캡이 없어도 끝난 것으로 본다)를 만족할 때까지 춤을 추고 "보고서 쓰는 중" 안내를 돌린다. `내 결과 보기` 링크는 그 뒤나 110초 상한(`RECAP_WAIT_CAP_MS`)이 지난 뒤에만 보인다. 넘어가기 전에 다 쓴 리캡으로 `["me","recap"]` 캐시를 채운다. 결과 화면(`result-extras.tsx`)은 `report_pending`이 `true`인 동안 와 있는 절을 그리지 않고 기존 보고서 뼈대(`RecapReportSkeleton`)와 "산타 분석관이 보고서를 쓰는 중이에요" 문구만 보여 준다. 스트림이나 폴링으로 `report_pending: false`를 받으면 보고서 전체를 한 번에 그린다. 그래서 `isRecapShowable`, `pendingReportSections`, `RecapReportView`의 절별 뼈대(`pendingKeys`), `REPORT_KEYS`를 지웠다. 화면 모양과 스냅숏은 그대로다. 단위 테스트는 `results.test.ts`, `result-extras.test.tsx`, `use-recap-stream.test.tsx`를 고쳤다. e2e `result.spec.ts`에서는 "카드 문장을 쓰는 중이어도 보고서 첫 묶음이 보이면 넘어간다"를 "다 될 때까지 머물고 링크도 숨긴다"로 바꾸고, 결과 화면을 먼저 열었을 때 뼈대 하나로 기다리는지 보는 테스트를 더했다.
- [x] **춤은 보고서만 기다린다**(2026-12-10, `feat/result-wait-report`): 운영에서 재 보니 보고서는 업로드 뒤 34초에 다 됐는데, 카드 문장은 56초에야 끝나서 춤이 20초 넘게 더 이어졌다. 그래서 `waitForSettledRecap`은 이제 `isReportSettled`(`report_pending`이 `false`, 리캡이 없어도 끝난 것으로 본다)만 기다린다. 카드 문장이 뒤에 끝나면 결과 화면이 스트림·폴링으로 판정 칩과 공유 도구를 그 자리에 채운다. 결과 화면이 보고서를 한 번에 그리는 동작은 그대로다. 단위 테스트는 `results.test.ts`에 더했다.
- [x] **공유 도구도 보고서가 다 된 뒤에 보인다**(2026-12-10, `fix/share-after-report`): 카드 문장이 보고서보다 먼저 끝나면 결론 카드 공유·저장 버튼이 보고서 뼈대 옆에 먼저 나왔다. 이제 `!recap.recap_pending && !writing`일 때만 보인다.
- [x] **리캡 스트림: 보고서를 SSE로 받고 카드를 기다리지 않고 결과로 넘어가기**(2026-12-09, 백엔드와 함께, `feat/report-sse`): 판정이 나왔다는 화면에서 결과를 눌러도 "로딩"이 너무 길다는 오너 지적이다. 판결 묶음은 채점 뒤 약 17초에 오는데, 심사 화면은 카드 문장(30~40초)까지 기다렸고 단계마다 다시 부르기 간격(2.5초, 1.5초)만큼 더 늦었다. 이제 `isRecapShowable`은 `recap_pending`을 보지 않는다. `report`가 보이거나 `report_pending`이 `false`면 넘어간다. 심사 화면의 `waitForSettledRecap`은 리캡 스트림(`GET /v1/me/recap/events`, [API 가이드 「리캡 스트림」](api/frontend-api-guide.md#리캡-카드-덱-get-v1merecap))을 먼저 듣고, 끊기면 예전 폴링으로 돌아간다. 결과 화면(`LiveResultScreen`)은 결과 조회가 `recap_available: true`를 주면 `useRecapStream`으로 스트림을 열어 리캡 캐시를 채운다. 스트림이 살아 있는 동안 `ResultExtras`는 5초에 한 번만 안전하게 다시 부른다(`streaming` 속성, `RECAP_STREAM_SAFETY_POLL_MS`, 시간으로 끝나는 대기나 순위 반영처럼 스트림이 알리지 않는 변화 때문이다), 스트림이 다 쓴 리캡을 받아 닫히거나 끊기면 지금의 다시 부르기(`recapRefetchInterval`)가 이어 받는다. 카드 문장을 쓰는 동안에는 앞부분 카드로 상단 바를 그리고, 판정 칩과 공유 도구는 완성 덱이 오면 나타난다. 화면 모양은 바꾸지 않았다. 단위 테스트는 `results.test.ts`, `use-recap-stream.test.tsx`, `result-extras.test.tsx`에 더했다. e2e `result.spec.ts`는 리캡 스트림을 `503`으로 막아 폴링 경로를 그대로 보고, 카드 문장을 쓰는 중에도 보고서가 보이면 결과로 넘어가는지 새로 본다. 화면 스냅숏은 바꾸지 않았다.
- [x] **장문 보고서 나눠 쓰기: 끝난 절부터 보여 주기**(2026-12-09, 백엔드와 함께, `feat/report-parallel`): 보고서가 너무 늦게 뜬다는 오너 지적에 따라 서버가 보고서를 세 묶음으로 나눠 동시에 쓰고 끝난 절부터 보낸다([API 가이드 `report_sections_pending`](api/frontend-api-guide.md#장문-보고서-report)). 화면 모양은 그대로 두고 동작만 바꿨다. `lib/results.ts`에 `report_sections_pending` 타입과 `pendingReportSections`·`isRecapShowable` 도우미를 더했다. 심사 화면(`screens.tsx`의 `waitForSettledRecap`)은 보고서가 다 끝날 때까지가 아니라 카드 문장이 끝나고 판결 묶음이 와서 `report`가 보이거나 `report_pending`이 `false`가 되면 넘어간다(110초 상한은 그대로). 결과 화면(`recap-report.tsx`)은 끝난 절을 보고서 순서로 그리고, `report_sections_pending`에 남은 절 자리에는 기존 뼈대 절(같은 6판 절 제목과 자리표시 줄)을 둔다. 보고서를 기다리는 동안은 1.5초마다 다시 부르고(`RECAP_REPORT_POLL_MS`), 다시 부르기 상한은 80번이다. 단위 테스트는 `results.test.ts`, `result-extras.test.tsx`에 더했고 e2e 목·화면 스냅숏은 바꾸지 않았다.
- [x] **결과 화면의 「산타 조서 더 보기」를 뺀다**(2026-12-02, 오너 결정, `feat/min-dance-time`): 리캡 덱 아래 접어 두던 조서 장면 목록은 필요 없다는 결정이다. `result-extras.tsx`의 조서 블록·`DossierContent`·조서 조회, `lib/results.ts`의 `getMyDossier`·`DossierScene`·`DossierResponse`·`dossier_available` 타입, `flow.css`의 조서 전용 클래스를 지웠다. 리캡 덱은 그대로다. 서버의 `GET /v1/me/dossier`와 `dossier_available` 필드는 남아 있지만 프론트는 더 부르지 않는다. e2e `result.spec.ts`는 조서 대신 「산타 조서 더 보기」가 없는지 본다(이번에는 돌리지 않았다).
- [x] **산타 춤 최소 노출 시간**(2026-12-02, 백엔드, `feat/min-dance-time`): 같은 대화를 다시 올리면 서버가 지난 결과를 다시 써서 1~2초 만에 끝나고, 춤 화면이 번쩍 지나갔다. 이제 서버는 작업을 만든 뒤 12초(`santacut.analysis.min-visible-seconds`) 동안 상태 조회와 SSE에 `RANKING_PENDING`·`SUCCEEDED` 대신 `VALIDATING` → `ANALYZING` → `RECAP`을 시간에 맞춰 보낸다. `FAILED`는 바로 온다. 프론트는 바꿀 것이 없고, 지금처럼 상태만 보고 `/result`로 넘어가면 된다([API 가이드 6절](api/frontend-api-guide.md)).

- [x] **리캡 16차: 카드를 꽉 채운다**(2026-12-02, P0, `feat/fe-recap-r16`): `NUMBERS`·`STAT`의 `details`(0~3줄)를 `secondary_line`(숫자 카드는 연속 기록) 아래, `santa_aside` 위에 점 목록으로 그린다. `HABIT`의 `ranking`(0~5줄)은 번호 1~5를 붙인 세로 TOP 5로 크게 그리고 1위 줄을 노란색으로 칠한다(횟수는 오른쪽). 둘 다 빈 배열이거나 없으면 그리지 않는다. TOP 5나 사실이 두 줄 이상 오는 카드는 `is-dense`로 간격·큰 값·혼잣말을 줄이고, 굴뚝 산타가 남는 자리만큼 줄어든다. 결론 요약 칸은 5~6칸이면 3열 2줄 격자로 꽉 채운다. 덱 장수는 원래 고정값이 없어 11장도 그대로 된다. 키커(`명장면 부문`)·`이 방 N명 중 M위`·혼잣말 숫자·`persona_line`은 서버 문자열 그대로라 코드 변경이 없고, 방 순위는 비교 상자 안, 참가자 순위는 작은 상단 바에 있어 두 줄이 섞이지 않는다.
  - 확인: 오너 지시(선 배포 후 테스트)대로 린트·타입 검사·단위 테스트·빌드만 돌렸다. e2e 고정값(`result.spec.ts`의 덱과 최악 길이 덱)에 `details`·`ranking`을 더했지만 이번에는 돌리지 않았다. 폭 320·360·375px 최악 길이 e2e와 실제 기기 화면은 배포 뒤 확인한다.
- [x] **리캡 덱을 서버 2판에 맞춘다**(2026-12-02, P0): `NUMBERS`·`STAT`·`PERSONA`를 그리고(`results.ts`의 `recapKinds`에 더함), 덱 장수와 판정 카드 위치를 가정하지 않는다. 옛 응답 대비로 `CUTLINE` 분기는 남겼다. 카드는 `frontend/src/components/flow/recap-cards.tsx`로 옮겼다. 화면 기준은 [리캡 디자인 문서 「리캡 2판 카드 구성」](../frontend/docs/design/result-recap.md#리캡-2판-카드-구성)에 있다.
  - `NUMBERS` 두 박자: `teaser` 상자 캡션 → 약 1.2초 뒤 별 터짐 안에서 `big_value`(숫자 올리기) → `comparison`·`streak_line`·`santa_aside`. 키커 「올해의 숫자」.
  - `STAT`: 같은 두 박자에 `reveal`별 연출(`SLOT`·`FLIP`·`COUNT_UP`, 모르는 값은 연출 없음), `chart`(`bar24`·`bar12`, `highlight` 칸만 강조), `caption`·`comparison`·`secondary_line`·`santa_aside`. 모르는 `stat`도 같은 모양, 키커 「올해의 기록」.
  - 리캡 2판 덱 모양: `PERSONA`(칭호, `persona_line`, 특징 칩, 유형, 대표 말풍선, `hero_chip_text`는 따로 칩), 판정 카드 `teaser`·미니 표(`bands`, `current`만 밝힘)·`delivery_note`, 결론 `highlights` 격자(0~6칸, 5칸부터 3열), 근거 카드 서버 `kicker`, `dim_tag` 미표시. `verdict_line` 28자는 말줄임 없이 폭 320px·360px e2e로 확인했다.
  - 리뷰 반영(2026-12-02): 화면이 순위 글을 만들던 대체 경로를 지웠다(라벨이 없으면 덱의 라벨을 빌리고, 없으면 스켈레톤). 연출은 보이는 카드에서 처음 볼 때만 재생하고 Enter·Space로도 건너뛴다. 크기 규칙은 카드 폭 기준(container query, `cqi`)으로 바꿨고, 두 덱(선물·컷 아래)의 최악 길이를 폭 320·360·375px e2e로 확인한다. 그릴 카드가 0장이면 리캡이 없는 것으로 본다.
  - 공통: 누르면 연출을 건너뛰고 `prefers-reduced-motion: reduce`면 연출 없이 그린다. 저장 PNG는 화면 밖에서 연출 없이 다시 그린 카드에서 떠서 늘 마지막 상태다. 파일 이름은 그린 순서대로 `santacut-recap-01.png`처럼 매긴다. `null`인 줄은 요소째 빼고 굴뚝 산타가 남는 자리를 채운다(글이 길면 줄어든다).
- [x] **동의 화면 문구를 실제 처리와 맞춘다**(2026-12-02, P0): `/review` 목록에 Google Gemini 전송(상대 메시지 포함, 채점 뒤 삭제), 상대 이름 가림, 상대 배려 문구(굵게), "리캡 숫자 비교를 위해 상대방 메시지는 개수만 세어 보관해요(내용과 이름은 보관하지 않아요).", 상한 "본인 메시지 2,000개(상대 포함 6,000개)"를 넣었다. 분석 범위는 "올해 1월 1일부터"로 바꿨다(`/prepare` 안내, `analyses.ts`의 `INSUFFICIENT_EVENTS`). 법률 검토는 P0에 따로 남겼다.
- [x] **순위를 항상 보여 준다(오너 규칙)**(2026-12-02, P1): 상단 바, 판정 카드 큰 순위, 결론 순위 칩이 모두 서버 `rank_label`을 그대로 찍는다. 결론의 손으로 만든 `상위 N%` 칩은 지웠다. 대기 모양은 `recap.ranking_pending`으로 고르고, `rank_label`이 없는 옛 응답의 대기 중에는 글 대신 스켈레톤을 둔다.
- [x] **리캡 v11 새 필드 그리기**(2026-12-02, P1): 판정 카드에 `rank_label`을 크게, `{delivery_label} 굴뚝 도착`과 "산타 썰매 배차 완료", `stamp` 도장을 찍는다. 컷 아래 덱은 도착 줄 대신 `delivery_note`를 그대로 찍는다. 근거 `chip_note`, 결론 `santa_memo`는 전부터 그렸다.
- [x] **티저·비교 문구를 상자 캡션으로**(2026-12-02, P1): `NUMBERS`·`STAT`의 `teaser`는 흰 바탕 먹색 글자, `comparison`은 먹색 또는 노란 바탕 상자다. 근거 `chip_note`에는 아직 쓰지 않았다.
- [x] **결론 카드 `final_line`이 순위를 품는다**(2026-12-02, P1): 두 줄 말줄임을 지워 줄 수 제한 없이 찍고, 순위를 다시 불러올 때마다 새 응답의 `final_line`을 그린다(캐시하지 않는다).
- [x] 순위 대기 다시 부르기(2026-12-02 확인, P1 「API 가이드 체크리스트의 남은 화면 작업」에서 옮김): `recapRefetchInterval`이 응답의 `ranking_pending`으로 약 3초마다 다시 부르고 `false`·오류·40번에서 멈춘다. 대기 모양도 `ranking_pending`으로 고른다.

- [x] 심사 완료 뒤 결과 화면 이동(`내 결과 보기` 버튼)
- [x] 리캡 완성까지 산타·루돌프 춤 화면 유지(2026-12-02, `feat/recap-ready-before-done`)
  - 무엇을: 서버 새 진행 단계 `RECAP`(리캡 만드는 중)을 받아 "산타가 리캡 카드를 만드는 중." 문구를 띄우고 춤을 이어 간다. `RANKING_PENDING`·`SUCCEEDED`(덱 저장 완료)를 받으면 `/result`로 자동 이동한다. 심사 화면 안에 덱을 미리 그리던 동작은 뺐다. SSE가 끊기면(5분 종료, 스트림 상한, 연결 오류) 수동 재연결 버튼 대신 상태 GET을 폴링한다. 간격은 3초이고 오류가 이어지면 6·12·30초로 늘리며, 탭이 가려지면 건너뛴다. `401`·`403`이면 멈추고 오류를 띄우며, 낸 심사가 없으면(`404`) 업로드로 안내한다. 화면 쪽 시간 제한은 두지 않는다. 모르는 단계는 "아직 작업 중"으로 본다. 결과 화면의 뒤로 가기는 `/`, 오류 버튼은 결과 다시 불러오기이고, 리캡 순위가 나오면 결과(`GET /v1/me/result`)도 다시 불러 순위를 채운다.
  - 왜: 오너 요구(2026-12-02) "AI 다 돌리고 리캡이 100% 완성될 때까지 응답 내려주지 마".
  - 어디: `frontend/src/lib/analyses.ts`(`RECAP`, `isRecapReady`, `isDone`, `pollAnalysis`), `frontend/src/components/flow/screens.tsx`(`LiveAnalysisScreen`), API 가이드 6절·6.0절.
- [x] 리캡 v9 덱 새 카드 그리기(`VERDICT`, `CUTLINE`, `REASON`, `CUT`, `KEEP`, `CONCLUSION`)
- [x] "농담 빼고 보기" 토글 지우기
- [x] "순위 집계 전" 문구 지우기
