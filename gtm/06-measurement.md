# 06. 측정: UTM, 대시보드, 일일 판독

담당: `marketing-growth-analyst`(측정·판독·데이터 검증). Pixel·CAPI 요구사항은 `marketing-meta-ads`가 정의하고, 이 에이전트는 들어온 데이터가 맞는지만 검증한다. 목표 범위 숫자는 모두 **추정치**이고, 실측이 나오면 이 문서를 고친다.

## 1. UTM 규칙

모든 값은 소문자, 공백 없이 밑줄(`_`)만 쓴다. 한글은 쓰지 않는다(인코딩 깨짐 방지). `utm_source`와 `utm_medium`은 **GA4 기본 채널 그룹**에 맞는 값만 쓴다. 그래야 별도 설정 없이 Organic Social, Paid Social, Referral로 묶인다.

| 파라미터 | 규칙 | 허용 값 |
| --- | --- | --- |
| `utm_source` | 유입 플랫폼 | `instagram`, `facebook`(GA4 소셜 출처 목록에 있는 값), `santacut_share`(공개 공유 페이지) |
| `utm_medium` | 유입 방식 | `social`(오가닉·크리에이터 → Organic Social), `paid_social`(광고 → Paid Social), `referral`(공유 페이지 → Referral) |
| `utm_campaign` | `sc26_{단계}` | `sc26_bio`, `sc26_launch`, `sc26_seed`(크리에이터), `sc26_challenge`, `sc26_conv`, `sc26_rt`, `sc26_lastcall`, `sc26_share` |
| `utm_content` | 개별 위치·소재 | 바이오: `bio_link`. 스토리 링크 스티커: `{yymmdd}_story_{번호}`. 릴스 DM 자동 응답: `dm_{yymmdd}_{번호}`. 광고: `{훅}_{포맷}_{버전}`(예: `h2_f1_v1`). 크리에이터: 핸들(`@` 제외) |
| `utm_term` | 쓰지 않음(검색 광고 없음) | - |

### UTM을 붙일 수 있는 곳

인스타그램 **캡션의 링크는 눌리지 않고, 릴스에는 링크를 달 수 없다.** 그래서 UTM은 아래 네 곳에만 붙인다.

| 위치 | 예시 |
| --- | --- |
| 바이오 링크 | `https://santacut.me/?utm_source=instagram&utm_medium=social&utm_campaign=sc26_bio&utm_content=bio_link` |
| 스토리 링크 스티커 | `https://santacut.me/?utm_source=instagram&utm_medium=social&utm_campaign=sc26_launch&utm_content=261203_story_02` |
| 릴스 댓글 키워드 → DM 링크 | `https://santacut.me/?utm_source=instagram&utm_medium=social&utm_campaign=sc26_launch&utm_content=dm_261203_01` |
| 광고 | `https://santacut.me/?utm_source=instagram&utm_medium=paid_social&utm_campaign=sc26_conv&utm_content=h2_f1_v1` |
| 크리에이터 스토리 스티커 | `https://santacut.me/?utm_source=instagram&utm_medium=social&utm_campaign=sc26_seed&utm_content=handle_name` |

- **릴스 댓글 키워드 → DM 자동화**: 릴스 캡션에 "댓글에 `산타` 남기면 링크 DM으로 보내 줌"을 넣고, Meta가 허용하는 자동 응답(인스타그램 메시지 API 기반 공식 파트너 도구)으로 릴스별 UTM 링크를 DM으로 보낸다. 도구 선정과 연결은 런칭 전에 마친다(N9).
- Meta 광고는 URL 매개변수 칸에 `utm_source={{site_source_name}}&utm_content={{ad.name}}`처럼 동적 매개변수를 쓸 수 있다. 광고 이름을 위 규칙대로 지어 두면 그대로 들어간다. `site_source_name`은 `ig`·`fb` 같은 약어로 들어오므로 GA4 채널 분류를 확인한다.
- 링크 관리표(시트)에 모든 발급 링크와 게시 위치를 남긴다. 같은 `utm_content`를 두 곳에 쓰지 않는다.

## 2. 지금 있는 데이터(코드 확인 결과)

| 데이터 | 위치 | 알 수 있는 것 | 한계 |
| --- | --- | --- | --- |
| GA4 페이지뷰 | `frontend/src/app/analytics.tsx`, `NEXT_PUBLIC_GA_MEASUREMENT_ID`가 설정됐을 때만 | 경로별 페이지뷰, 랜딩 URL의 UTM(GA4 기본 수집 기준) | 맞춤 이벤트 없음. 환경 변수 설정 여부와 UTM 수집은 **실제 확인 필요** |
| 참가자 | DB `participants`(`created_at`, `region_code`) | 일별 참가 등록 수 | 유입 출처 없음. `DELETE /v1/me`로 지워진 참가자는 빠진다 |
| 분석 작업 | DB `analysis_jobs`(`source`, `status`, `error_code`, `created_at`, `finished_at`) | 일별 업로드 수, 카톡/인스타 비중, 성공·실패율, 실패 코드, 처리 시간, **`QUEUED` 적체** | 유입 출처 없음 |
| AI 사용량 | DB `ai_usage_days`(KST 날짜별 채점 `input_tokens`·`cached_input_tokens`·`output_tokens`·`calls`, 작가 `roast_*` 칸) | 하루·한 달 AI 비용, 업로드당 AI 비용, 한도(`AI_BUDGET_MONTHLY_USD`)까지 남은 양 | 크레딧 잔액은 Gemini 콘솔에서 따로 본다 |
| 원본 업로드 | DB `analysis_uploads`(`created_at`) | 업로드 접수 시각 | 검증 후 지워지므로 누적 집계에는 쓰지 않는다 |
| 공유 링크 | DB `shares`(`created_at`, `stage`, `rank`, `top_percent`) | 일별 공유 링크 생성 수, 공유한 사람의 구간 분포 | **방문 수 없음.** 링크를 끄면 행이 지워져 집계에서 빠진다 |
| 랭킹 | `GET /v1/rankings`, DB `result_populations` | 순위 계산 참가자 수, 유형 분포 | - |
| 서버 상태 | Actuator `health`만 공개 | 살아 있는지 여부 | 대기열 지표는 DB 쿼리로 대신한다 |
| AdSense(도입 후) | AdSense 보고서(국가·기기·페이지별) | 페이지 RPM, 노출, 예상 수익 | 아직 계정·승인 없음(08 문서). 코호트별 전환은 GA4 `ads_cohort`로 따로 본다 |

### 오늘 바로 쓸 수 있는 퍼널: GA4 경로 퍼널

맞춤 이벤트가 생기기 전에는 GA4 **경로 탐색(퍼널 탐색 분석)**을 페이지뷰로 만든다. 랜딩 UTM별로 나눠 본다.

```
/  →  /start  →  /prepare  →  /upload  →  /join  →  /review  →  /analysis  →  /result
```

- `/review` 도달은 동의 직전이고, `/analysis` 도달이 사실상 분석 요청이다. DB의 `analysis_jobs` 일별 수와 대조해 차이를 적는다.
- `/s/{token}`은 백엔드 HTML이라 GA4에 잡히지 않는다.

### 일일 집계 쿼리

백엔드 DB는 SQLite(기본 경로 `backend/data/santacut.db`, 운영은 `SPRING_DATASOURCE_URL`)이고 시각은 UTC 텍스트(`YYYY-MM-DD HH:MM:SS.fff`)로 저장된다. 운영 DB 사본이나 읽기 전용 연결에서 실행하고, KST 날짜로 묶는다.

```sql
-- 일별 업로드·성공·실패
SELECT date(created_at, '+9 hours') AS d, source, status, COUNT(*) FROM analysis_jobs GROUP BY 1,2,3;
-- 실패 코드 상위
SELECT error_code, COUNT(*) FROM analysis_jobs WHERE status IN ('FAILED','INSUFFICIENT_DATA') GROUP BY 1 ORDER BY 2 DESC;
-- 지금 쌓인 QUEUED 작업(가장 오래된 것의 접수 시각 포함)
SELECT COUNT(*), MIN(created_at) FROM analysis_jobs WHERE status = 'QUEUED';
-- 일별 공유 링크 생성
SELECT date(created_at, '+9 hours') AS d, COUNT(*) FROM shares GROUP BY 1;
-- 일별 AI 비용(달러, 설정 단가 기준). cached_input_tokens는 input_tokens의 일부다(AiUsageDay 주석)
SELECT usage_date, calls, roast_calls,
  ((input_tokens - cached_input_tokens) * 0.3 + cached_input_tokens * 0.03 + output_tokens * 2.5) / 1e6 AS score_usd,
  ((roast_input_tokens - roast_cached_input_tokens) * 1.5 + roast_cached_input_tokens * 0.15
    + (roast_output_tokens + roast_thought_tokens) * 9) / 1e6 AS roast_usd
FROM ai_usage_days WHERE usage_date >= '2026-12-01' ORDER BY usage_date;
```

- `shares.created_at`은 기본값 없는 `TEXT` 컬럼이라 저장 형식이 다를 수 있다. 첫 실행 때 몇 행을 눈으로 확인한다.
- `analysis_jobs`는 참가자 삭제 시 함께 지워진다(`ON DELETE CASCADE`). 누적 수치는 삭제분만큼 적게 나온다.
- 운영 DB 접근 권한과 방법은 개발팀과 정한다. 운영 DB에 쓰기 쿼리를 실행하지 않는다.

## 3. 개발 요청 백로그(날짜·담당 포함)

이 브랜치는 코드를 바꾸지 않는다. 아래는 요청 목록이며, 진행 상태는 `marketing-growth-analyst`가 매일 판독에 적는다. 날짜는 필요 기한(가정)이다.

| # | 필요 | 이유 | 담당 | 기한 |
| --- | --- | --- | --- | --- |
| B1 | **동의 화면 문구 수정**(`screens.tsx:127` "선택한 본인 화자의 메시지만 분석해요." → 상대 메시지도 `상대`로 바꿔 Gemini에 보낸다는 사실) | Day-0 관문 D2. 제품 차단 이슈 | FE 팀 | 12/1 |
| B2 | 운영 AI 한도·크레딧 증액 | Day-0 관문 D4, 광고 관문 G2-a | 운영 담당 | 12/1 |
| N8 | 쿠키·추적 고지 반영(처리방침) | N1·N2의 전제, Day-0 관문 D5 | 운영 책임자 + 법률 검토 | 12/3(D5) |
| N1 | GA4 맞춤 이벤트(UI 기획 §8 이름): `start_clicked`, `source_selected`, `guide_opened`, `file_selected`, `file_validation_failed`, `participant_created`, `analysis_requested`, `analysis_succeeded`, `analysis_failed`, `result_viewed`, `share_opened`, `share_link_created` | 퍼널 단계별 전환 | FE 팀 | 12/3 |
| N7 | `QUEUED` 적체·AI 한도 사용률 알림(운영 로그 또는 간단한 관리 지표) | 광고 예산 상한 판단(03 문서 G2) | BE 팀 | 12/3 |
| N3 | `/s/{token}` 방문 집계(서버 측 카운트 또는 접근 로그 집계) | 공유 루프·k-factor 측정 | BE 팀 | 12/4 |
| N4 | 공개 페이지 `나도 산타컷 받아보기` 링크에 `?utm_source=santacut_share&utm_medium=referral&utm_campaign=sc26_share` | 공유 경유 신규 유입 구분 | BE 팀(백엔드 템플릿) | 12/4 |
| N2 | Meta Pixel + CAPI(`analysis_requested`, `share_link_created`). 요구사항 소유: `marketing-meta-ads` | 03 문서 광고 관문 G3 | FE 팀(Pixel), BE 팀(CAPI) | 12/6(광고 P1 전) |
| N5 | 첫 유입 UTM을 브라우저에 보관해 `analysis_requested` 이벤트에 싣기(개인 식별 없이). 같은 값으로 유료 첫 유입 브라우저를 AdSense `ads_off`에 고정한다(G5) | 채널별 업로드당 비용, 광고 관문 G5 | FE 팀 | 12/9 |
| N6 | 공유 링크 삭제 시 집계용 카운터 유지(행 삭제와 별개) | 생성 수 과소 집계 방지 | BE 팀 | 12/11 |
| N9 | 릴스 댓글 키워드 → DM 링크 자동화 도구 연결 | 릴스 유입 측정 | `marketing-instagram-content` | 12/2 |
| B3 | 이용 연령 고지 또는 연령 확인 | 07 문서 4절 | FE 팀 + 법률 검토 | 12/4 |
| N10 | **개인정보 처리방침·이용약관 페이지 신설**(지금 프론트에 없다). GA4가 이미 처리방침 없이 켜져 있어 Day-0 관문 D5로 둔다(05 문서 0절). 제3자 광고 쿠키(Google AdSense) 고지, 행태정보 수집 도구·사업자·항목·거부 방법 포함. N8의 고지가 실릴 자리다 | Day-0 관문 D5, N8, AdSense 승인 전제(08 문서 7절) | 운영 책임자 + 법률 검토, FE 팀 | 12/3(D5) |
| N11 | `frontend/public/ads.txt`, `/ranking`·콘텐츠 페이지 수동 광고 슬롯, `ads_on`/`ads_off` 코호트 배정과 GA4 `ads_cohort` 매개변수, 유료 첫 유입 브라우저의 영구 `ads_off`(G5). **N5에 의존한다** | 08 문서 5절 테스트, 광고 관문 G5 | FE 팀(`docs/development/adsense-guide.md`) | AdSense 승인 뒤(N5 완료 후) |

## 4. 대시보드 지표

| 묶음 | 지표 | 출처 | 목표 범위(추정) |
| --- | --- | --- | --- |
| 유입 | 랜딩 세션(UTM별) | GA4 | - |
| 퍼널 | 경로 퍼널(`/upload` → `/review` → `/analysis` → `/result`) | GA4 페이지뷰 | `/upload`→`/review` 40% 이상 |
| 퍼널 | 업로드 전환율(업로드 ÷ 랜딩) | DB ÷ GA4 | 5~15% |
| 품질 | 분석 성공률(SUCCEEDED ÷ 전체) | DB | 80% 이상 |
| 품질 | 실패 코드 상위 3개 | DB | `UNSUPPORTED_FILE_FORMAT`·`SPEAKER_NOT_IDENTIFIED`가 10%를 넘으면 안내 콘텐츠 보강 |
| 용량 | `QUEUED` 적체 수와 가장 오래된 대기 시간 | DB | 0건, 대기 5분 이내 |
| 비용 | 일·월 누적 AI 비용, 업로드당 AI 비용, 한도 사용률 | `ai_usage_days` | 건당 4센트 이하(추정), 한도 80% 전에 증액 |
| 공유 | 공유율(공유 링크 생성 ÷ 성공 결과) | DB | 15~30% |
| 공유 | 공유 방문 수, 방문당 신규 업로드 | N3·N4 이후 | 3~10% |
| 바이럴 | k-factor 추정 | 위 값의 곱 | 0.3~0.8 |
| 광고 | 지출, 훅률, CTR, CPC, 업로드당 비용 | Meta 광고 관리자 + DB | 03 문서 6절 |
| 오가닉 | 릴스 도달·3초 시청률·저장·공유, 프로필 링크 클릭, DM 링크 발송 수 | 인스타 인사이트, DM 도구 | 3초 시청률 25% 이상 |
| 인플루언서 | 크리에이터별 랜딩 세션, 추정 업로드당 비용 | GA4 UTM | 광고 CPA 이하 |
| 수익화 | AdSense 페이지 RPM, 업로드당 AdSense 수익(AI 비용 4센트 대비 %), 코호트별 LCP·CLS(결정용), 코호트별 콘텐츠 페이지·랭킹 → 업로드 전환율(참고, 검정력 부족) | AdSense 보고서 + GA4 `ads_cohort` | RPM 0.3~3달러(추정), 08 문서 중단 기준 K1~K7 미해당 |

- 비율은 같은 기간 창으로 나눈다. 예를 들어 하루 지출을 일주일 업로드로 나누지 않는다.
- 업로드와 결과는 DB, 랜딩은 GA4로 출처가 다르다. 합칠 때 날짜 기준(KST)을 맞춘다.

## 5. 일일 판독 템플릿

```
[산타컷 일일 판독] 2026-12-__ (어제 00:00~23:59 KST)  작성: marketing-growth-analyst

1) 한 줄 요약: ____ (예: 업로드 +18%, 공유율 하락, 석탄 소재가 CPA 최저)
2) 퍼널(GA4 경로): 랜딩 __ → /upload __ → /review __ (__%) → /analysis __ → /result __
   DB: 업로드 __ → 성공 __ (__%) → 공유 링크 __ (__%)
3) 출처: 카톡 __% / 인스타 __%
4) 실패 코드 TOP3: __ __건, __ __건, __ __건
5) AI: 어제 비용 __달러(채점 __ / 작가 __), 업로드당 __센트, 12월 누적 __달러 / 한도 __달러(__%), 크레딧 잔액 __달러
6) 용량: QUEUED __건(가장 오래된 대기 __분), 장애 __
7) 광고: 지출 __원, 훅률 __%, CTR __%, CPC __원, 업로드당 비용 __원(추정, UTM·DB 대조)
8) 오가닉: 최고 릴스 __(3초 시청률 __%, 공유 __), 프로필 링크 클릭 __, DM 링크 발송 __
9) 인플루언서·UGC: 신규 게시 __건, #산타컷인증 __건(수작업 집계)
10) 개발 백로그: 완료 __ / 지연 __ (예: N3 지연 → k-factor 추정 불가)
11) 제안(최대 3개, 담당 표기): ① __ → marketing-meta-ads ② __ → marketing-instagram-content ③ __
12) AdSense(도입 후): 노출 __, 페이지 RPM __달러, 예상 수익 __달러, 전환율 ads_on __% / ads_off __%, LCP p75 __ / __ms, 중단 기준 K1~K7 해당 __
```

- 측정할 수 없는 숫자는 빈칸 대신 `측정 불가(사유)`라고 쓴다. 추정치에는 `(추정)`을 붙인다.
- AI 한도 사용률이 80%를 넘거나 `QUEUED`가 10분 넘게 쌓이면 판독을 기다리지 않고 바로 `marketing-lead`에게 알린다(07 문서 위기 H).
