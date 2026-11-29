# 06. 측정: UTM, 대시보드, 일일 판독

담당: `marketing-growth-analyst`. 목표 범위 숫자는 모두 **추정치**이고, 실측이 나오면 이 문서를 고친다.

## 1. UTM 규칙

모든 값은 소문자, 공백 없이 밑줄(`_`)만 쓴다. 한글은 쓰지 않는다(인코딩 깨짐 방지).

| 파라미터 | 규칙 | 허용 값 |
| --- | --- | --- |
| `utm_source` | 유입 플랫폼·주체 | `instagram`, `facebook`(Meta 광고 배치), `ig_creator`, `kakao`, `share_page` |
| `utm_medium` | 유입 방식 | `social`(오가닉), `paid_social`, `influencer`, `story`, `referral` |
| `utm_campaign` | `sc26_{단계}` | `sc26_bio`, `sc26_launch`, `sc26_seed`, `sc26_challenge`, `sc26_conv`, `sc26_rt`, `sc26_lastcall` |
| `utm_content` | 개별 소재·게시물 | 광고: `{훅}_{포맷}_{버전}`(예: `h2_f1_v1`). 오가닉: `{yymmdd}_{기둥}_{번호}`(예: `261201_p1_01`). 크리에이터: 핸들(`@` 제외) |
| `utm_term` | 쓰지 않음(검색 광고 없음) | - |

예시

```
바이오   https://santacut.me/?utm_source=instagram&utm_medium=social&utm_campaign=sc26_bio&utm_content=bio_link
스토리   https://santacut.me/?utm_source=instagram&utm_medium=story&utm_campaign=sc26_launch&utm_content=261201_p4_02
광고     https://santacut.me/?utm_source=facebook&utm_medium=paid_social&utm_campaign=sc26_conv&utm_content=h2_f1_v1
크리에이터 https://santacut.me/?utm_source=ig_creator&utm_medium=influencer&utm_campaign=sc26_seed&utm_content=handle_name
```

- Meta 광고는 URL 매개변수 칸에 `utm_content={{ad.name}}`처럼 동적 매개변수를 쓸 수 있다. 광고 이름을 위 규칙대로 지어 두면 그대로 들어간다.
- 링크 관리표(시트)에 모든 발급 링크와 게시 위치를 남긴다. 같은 `utm_content`를 두 곳에 쓰지 않는다.

## 2. 지금 있는 데이터(코드 확인 결과)

| 데이터 | 위치 | 알 수 있는 것 | 한계 |
| --- | --- | --- | --- |
| GA4 페이지뷰 | `frontend/src/app/analytics.tsx`, `NEXT_PUBLIC_GA_MEASUREMENT_ID`가 설정됐을 때만 | 경로별 페이지뷰, 랜딩 URL의 UTM(GA4 기본 수집 기준) | 맞춤 이벤트 없음. 환경 변수 설정 여부와 UTM 수집은 **실제 확인 필요** |
| 참가자 | DB `participants`(`created_at`, `region_code`) | 일별 참가 등록 수 | 유입 출처 없음. `DELETE /v1/me`로 지워진 참가자는 빠진다 |
| 분석 작업 | DB `analysis_jobs`(`source`, `status`, `error_code`, `created_at`, `finished_at`) | 일별 업로드 수, 카톡/인스타 비중, 성공·실패율, 실패 코드 분포, 처리 시간 | 유입 출처 없음 |
| 원본 업로드 | DB `analysis_uploads`(`created_at`) | 업로드 접수 시각 | 검증 후 지워지므로 누적 집계에는 쓰지 않는다 |
| 공유 링크 | DB `shares`(`created_at`, `stage`, `rank`, `top_percent`) | 일별 공유 링크 생성 수, 공유한 사람의 구간 분포 | **방문 수 없음.** 링크를 끄면 행이 지워져 집계에서 빠진다 |
| 랭킹 | `GET /v1/rankings`, DB `result_populations` | 순위 계산 참가자 수, 유형 분포 | - |
| 서버 상태 | Actuator `health`만 공개 | 살아 있는지 여부 | 처리량·대기열 지표 없음 |

일일 집계 쿼리 예시. 백엔드 DB는 SQLite(`backend/data/santacut.db`)이고 시각은 UTC 텍스트(`YYYY-MM-DD HH:MM:SS.fff`)로 저장된다. 운영 DB 사본이나 읽기 전용 연결에서 실행하고, KST 날짜로 묶는다.

```sql
-- 일별 업로드·성공·실패
SELECT date(created_at, '+9 hours') AS d, source, status, COUNT(*) FROM analysis_jobs GROUP BY 1,2,3;
-- 실패 코드 상위
SELECT error_code, COUNT(*) FROM analysis_jobs WHERE status IN ('FAILED','INSUFFICIENT_DATA') GROUP BY 1 ORDER BY 2 DESC;
-- 일별 공유 링크 생성
SELECT date(created_at, '+9 hours') AS d, COUNT(*) FROM shares GROUP BY 1;
```

- `shares.created_at`은 기본값 없는 `TEXT` 컬럼이라 저장 형식이 다를 수 있다. 첫 실행 때 몇 행을 눈으로 확인한다.
- `analysis_jobs`는 참가자 삭제 시 함께 지워진다(`ON DELETE CASCADE`). 누적 수치는 삭제분만큼 적게 나온다.
- 운영 DB 접근 권한과 방법은 개발팀과 정한다. 운영 DB에 직접 쓰기 쿼리를 실행하지 않는다.

## 3. 필요한 것(공백 목록, 개발 요청)

이 브랜치는 코드를 바꾸지 않는다. 아래는 요청 목록이다.

| # | 필요 | 이유 | 우선순위 |
| --- | --- | --- | --- |
| N1 | GA4 맞춤 이벤트: `source_selected`, `file_selected`, `upload_submitted`, `result_viewed`, `share_link_created`, `share_png_saved` | 퍼널 단계별 전환과 광고 최적화. UI 기획 §8 제안 이벤트와 이름을 맞춘다 | 높음 |
| N2 | Meta Pixel + CAPI(`upload_submitted`, `share_link_created`) | 03 문서 전환 최적화 | 광고 집행 시 높음 |
| N3 | `/s/{token}` 방문 집계(서버 측 카운트 또는 접근 로그 집계) | 공유 루프와 k-factor 측정. 백엔드 HTML이라 GA 스크립트가 없다 | 높음 |
| N4 | 공개 페이지 `나도 산타컷 받아보기` 링크에 `?utm_source=share_page&utm_medium=referral&utm_campaign=sc26_share` | 공유 경유 신규 유입 구분 | 높음 |
| N5 | 첫 유입 UTM을 세션에 보관해 `upload_submitted` 이벤트에 싣기(개인 식별 없이) | 채널별 업로드당 비용 | 중간 |
| N6 | 공유 링크 삭제 시 집계용 카운터 유지(행 삭제와 별개) | 생성 수 과소 집계 방지 | 낮음 |
| N7 | 업로드 대기·`UPLOAD_BUSY` 발생 수 지표 | 광고 예산 상한 판단(03 문서 G2) | 높음 |
| N8 | 쿠키·추적 고지 반영(처리방침) | N1·N2의 전제 | 높음 |

## 4. 대시보드 지표

| 묶음 | 지표 | 출처 | 목표 범위(추정) |
| --- | --- | --- | --- |
| 유입 | 랜딩 세션(UTM별) | GA4 | - |
| 퍼널 | 시작률(`/start` ÷ 랜딩) | GA4 페이지뷰 | 30~50% |
| 퍼널 | 업로드 전환율(업로드 ÷ 랜딩) | DB ÷ GA4 | 5~15% |
| 품질 | 분석 성공률(SUCCEEDED ÷ 전체) | DB | 80% 이상 |
| 품질 | 실패 코드 상위 3개 | DB | `UNSUPPORTED_FILE_FORMAT`·`SPEAKER_NOT_IDENTIFIED`가 10%를 넘으면 안내 콘텐츠 보강 |
| 공유 | 공유율(공유 링크 생성 ÷ 성공 결과) | DB | 15~30% |
| 공유 | 공유 방문 수, 방문당 신규 업로드 | N3·N4 이후 | 3~10% |
| 바이럴 | k-factor 추정 | 위 값의 곱 | 0.3~0.8 |
| 광고 | 지출, CTR, CPC, 업로드당 비용 | Meta 광고 관리자 + DB | 03 문서 6절 |
| 오가닉 | 릴스 도달·3초 시청률·저장·공유, 프로필 링크 클릭 | 인스타 인사이트 | 3초 시청률 25% 이상 |
| 인플루언서 | 크리에이터별 랜딩 세션, 추정 업로드당 비용 | GA4 UTM | 광고 CPA 이하 |
| 용량 | `UPLOAD_BUSY` 발생, 대기 작업 수 | N7 이후 | 0에 가깝게 |

- 비율은 같은 기간 창으로 나눈다. 예를 들어 하루 지출을 일주일 업로드로 나누지 않는다.
- 업로드와 결과는 DB, 랜딩은 GA4로 출처가 달라 합칠 때 날짜 기준(KST)을 맞춘다.

## 5. 일일 판독 템플릿

```
[산타컷 일일 판독] 2026-12-__ (어제 00:00~23:59 KST)  작성: marketing-growth-analyst

1) 한 줄 요약: ____ (예: 업로드 +18%, 공유율 하락, 석탄 소재가 CPA 최저)
2) 퍼널: 랜딩 __ → 시작 __ (__%) → 업로드 __ (__%) → 성공 __ (__%) → 공유 링크 __ (__%)
3) 출처: 카톡 __% / 인스타 __%
4) 실패 코드 TOP3: __ __건, __ __건, __ __건
5) 광고: 지출 __원, CTR __%, CPC __원, 업로드당 비용 __원(추정, UTM·DB 대조)
6) 오가닉: 최고 릴스 __(3초 시청률 __%, 공유 __), 프로필 링크 클릭 __
7) 인플루언서·UGC: 신규 게시 __건, #산타컷인증 __건(수작업 집계)
8) 용량·오류: UPLOAD_BUSY __회(측정 가능 시), 장애 __
9) 제안(최대 3개, 담당 표기): ① __ → marketing-meta-ads ② __ → marketing-instagram-content ③ __
10) 측정 공백·주의: __ (예: 공유 방문 미측정이라 k-factor 추정 불가)
```

- 숫자가 측정 불가이면 빈칸 대신 `측정 불가(사유)`라고 쓴다. 추정치에는 `(추정)`을 붙인다.
