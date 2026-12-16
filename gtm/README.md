# 산타컷 GTM(인스타그램 우선)

`gtm/`은 Go-To-Market의 줄임말이다. 구글·스트라이프·메타 같은 회사에서 출시와 성장 전략을 맡는 조직을 부르는 이름이고, 이 폴더는 산타컷의 시즌 출시·성장 계획과 전담 에이전트를 담는다.

기준일 2026-11-29. 시즌 마감 2026-12-25 0시(KST)까지 약 4주가 남았다. 이 폴더는 마케팅 계획 문서이며 `backend/`, `frontend/` 코드는 바꾸지 않는다. 제품 사실은 저장소 문서·코드와 대조했고, 확인하지 못한 항목은 문서 안에 "확인 필요"나 "필요"로 표시했다.

## 문서 목록

**진행 현황은 [STATUS.md](STATUS.md)에서 먼저 본다.** 관문(D1~D5, G1~G5), 업무 흐름, 막힌 일, 결정 기록을 매일 갱신한다. AdSense 프론트 연동 조건은 [`docs/development/adsense-guide.md`](../docs/development/adsense-guide.md)에 있다.

| 파일 | 내용 | 주 담당 에이전트 |
| --- | --- | --- |
| [01-positioning.md](01-positioning.md) | 한 줄 피치, 페르소나, 인사이트, 경쟁·유사 서비스, 톤, 금지 주장 | marketing-lead |
| [02-instagram-playbook.md](02-instagram-playbook.md) | 계정 세팅, 콘텐츠 기둥, 규격, 주기, 해시태그, 응대, 아이디어 20개 | marketing-instagram-content |
| [03-meta-ads-plan.md](03-meta-ads-plan.md) | 집행 관문, 단계별 목표, 구조, 테스트 매트릭스, Pixel·CAPI, 예산, KPI, 정책 | marketing-meta-ads |
| [04-influencer-ugc.md](04-influencer-ugc.md) | 시딩, 브리프, 광고 표기, UGC 리포스트, 인증 챌린지 | marketing-lead |
| [05-december-calendar.md](05-december-calendar.md) | 11/30~12/25 주간·일간 행동, 12/24·12/25 시간표, 체크포인트 | marketing-lead |
| [06-measurement.md](06-measurement.md) | UTM 규칙, 기존 데이터, 측정 공백, 대시보드, 일일 판독 | marketing-growth-analyst |
| [07-risk-and-compliance.md](07-risk-and-compliance.md) | 개인정보 사실 확인표, 안심 문구, 미성년자, 표기법, 위기 대응 | marketing-lead |
| [08-adsense-monetization.md](08-adsense-monetization.md) | AdSense 광고 위치·금지 경로, RPM 추정, 업로드당 수익 대 AI 비용, Meta 랜딩 영향, 코호트 테스트, 중단 기준 | marketing-lead, marketing-growth-analyst |
| [09-adsense-application-runbook.md](09-adsense-application-runbook.md) | AdSense 신청 따라하기: 신청 전 준비(처리방침·약관·글 페이지), 가입, `ads.txt` 소유권 확인, 심사 요청, 승인·반려 대응, 지급까지 | marketing-lead(운영자) |
| [skills.md](skills.md) | 추천 스킬·에이전트, 설치 명령(실행 안 함) | marketing-lead |
| [../.agents/product-marketing.md](../.agents/product-marketing.md) | marketingskills 스킬이 읽는 제품 맥락 요약 | marketing-lead |

## 한 장 전략

**목표(가정)**: 12/24 22시까지 **업로드(분석 요청) 기준 10,000건**을 모은다. 결과 공유가 다음 업로드를 부르는 루프를 만든다. 전환은 "분석 요청(`analysis_requested`)"과 "공유 링크 생성(`share_link_created`)"이다.

| 시나리오 | 업로드 목표 | 전제 |
| --- | --- | --- |
| 최소 | 3,000건 | 오가닉 + 크리에이터 10명, 광고 없음 또는 소형 |
| 기준 | 10,000건 | 위 + 소형→중형 광고, 단톡방 루프 작동(k-factor 0.4 안팎) |
| 확장 | 30,000건 | 위 + 대형 광고, k-factor 0.6 이상 |

숫자는 모두 가정치다. 12/6 체크포인트에서 첫 주 실측으로 시나리오를 다시 고른다.

**메시지**: "너 올해 산타컷 통과 가능?" 단톡방 버릇을 산타가 65점 컷으로 심사하고, 도장·전국 순위·선물 도착 시각이 찍힌 카드를 준다. 탈락(석탄)도 자랑거리다.

**채널 순서**: 새 브랜드 계정은 팔로워가 0이라 혼자서는 힘이 약하다. 크리에이터와 제품 공유 루프가 앞에 서고, 브랜드 계정은 뒤에서 받친다.

1. **단톡방 루프(주 바이럴 루프)**: 대화 파일 하나로 방 멤버 모두가 각자 자기 이름을 골라 심사받을 수 있다. 결과는 다시 그 단톡방에 올라온다(01 문서 「핵심 루프」). 단, 각자 자기 대화 파일을 내보내 올리는 것이 원칙이고, 파일을 남에게 돌리라고 부추기는 문구는 쓰지 않는다(01 문서).
2. **크리에이터 + `#산타컷인증` 챌린지**: 단톡·커플·직장 밈 계정 10명 안팎이 첫 노출을 맡는다.
3. **사용자 공유**: 결론 카드 PNG는 스토리로, `/s/{token}` 링크는 카톡으로 퍼진다. 친구 소환 문구와 `#산타컷 #구간태그`는 서버 공유 문구에 이미 들어 있다.
4. **브랜드 계정 오가닉(보조)**: 리빌 릴스, 샘플 카드, 신뢰 콘텐츠, 리포스트 허브.
5. **Meta 광고(관문 통과 시)**: 브로드 18~34, 소형은 광고세트 하나에 소재 4~5개.

**타임라인**: Day-0 관문 → 소프트 런칭(관문·안정성 확인, 순위는 첫날부터 노출) → W1 런칭·훅 검증 → W2 챌린지·단톡방 루프 → W3 전환 확장·카운트다운 → W4 12/24 밤 피크(22시 광고 중지, 0시 마감) → 12/25 선물 도착 순간·확정 랭킹 → 12/31 종료. 운영 공개가 늦어질 때의 일정은 05 문서에 있다.

**통합 예산(가정, KRW, VAT 별도)**

| 항목 | 소형 | 중형 | 대형 | 근거 |
| --- | --- | --- | --- | --- |
| Meta 광고 | 약 110만 원(일 5만 × 22일) | 약 440만 원 | 약 1,100만 원 | 03 문서 5절 |
| 크리에이터 원고료 | 0~100만 원 | 200만 원 | 500만 원 | 04 문서 1절 |
| 챌린지 경품 | 20만 원 | 50만 원 | 100만 원 | 04 문서 5절 |
| AI 비용(업로드 3천/1만/3만 건 × 건당 약 4센트) | 약 120달러(약 17만 원) | 약 400달러(약 58만 원) | 약 1,200달러(약 174만 원) | 03 문서 0절, 환율 1달러 1,450원 가정 |
| 합계(대략) | 약 150만~250만 원 | 약 750만 원 | 약 1,870만 원 | |

AI 비용은 업로드 수에 비례하므로 광고를 쓰지 않아도 생긴다. 업로드 목표를 정하면 운영 AI 한도(`AI_BUDGET_MONTHLY_USD`, 기본 9달러)와 Gemini 선불 크레딧을 먼저 그만큼 올린다.

**운영 인원**: 최소 1명, 권장 2~3명이다. 1~2명일 때의 최소 운영 주기는 05 문서 「운영 인원」 절에 있다.

**가장 큰 위험 세 가지**

1. **AI 예산 한도**: 운영 한 달 AI 한도 기본값은 9달러(`AI_BUDGET_MONTHLY_USD`)다. 건당 약 4센트(추정)면 200건 남짓에서 막힌다. 한도에 닿거나 크레딧이 떨어지면 작업은 `QUEUED`로 돌아가 15분씩 멈춘다. 12/25 0시까지 끝나지 않은 작업은 `SEASON_FROZEN`으로 끝난다. 업로드 접수 자체는 병목이 아니다(dev 실측 시간당 약 3,200건, 업로드 응답 p95 0.8초). 03 문서 G2를 본다.
2. **Day-0 관문 미통과**: 운영 미공개, 실제와 다른 동의 문구(FE 차단 이슈), 실기기 미검증 상태에서는 어떤 채널도 열지 않는다(05 문서 0절).
3. **측정 공백**: GA4 페이지뷰만 있고 맞춤 이벤트, Pixel, 공유 페이지 방문 집계가 없다. 그동안은 GA4 경로 퍼널(`/upload` → `/review` → `/result`)과 DB 집계로 본다(06 문서).

## 에이전트 사용법

에이전트 정의 다섯 개는 `gtm/agents/`에 있다. `.claude/`는 커밋 89f8da0에서 버전 관리에서 빠졌고, 로컬 체크아웃은 `.gitignore`가 아니라 `.git/info/exclude`로 이 폴더를 제외한다. 그래서 정의는 `gtm/agents/`에 두고, 쓰기 전에 각자 로컬로 복사한다.

```bash
mkdir -p .claude/agents && cp gtm/agents/marketing-*.md .claude/agents/
```

복사한 뒤 Claude Code 세션에서 이름을 불러 맡긴다. 서브에이전트는 다른 에이전트를 직접 부르지 못하므로, `marketing-lead`는 **인계 지시서**를 내고 메인 세션이 해당 에이전트를 부른다.

| 에이전트 | 모델 | 역할 | 이렇게 부른다 |
| --- | --- | --- | --- |
| `marketing-lead` | fable | 전략·주간 우선순위·Go/No-Go·인플루언서 시딩 소유 | "marketing-lead로 이번 주 우선순위와 광고 Go/No-Go 판단해 줘" |
| `marketing-instagram-content` | opus | 릴스·캐러셀·스토리 기획, 촬영 목록, 캘린더 | "marketing-instagram-content로 12/8 캐러셀 촬영 목록 만들어 줘" |
| `marketing-creative-copy` | opus | 훅·캡션·광고 문구·화면 자막, 금지 주장 점검 | "marketing-creative-copy로 H2 훅 변형 10개, 금지 주장 점검 포함" |
| `marketing-meta-ads` | opus | 캠페인 구조·예산·테스트, Pixel·CAPI 요구사항의 단일 소유자 | "marketing-meta-ads로 중형 예산 배분안 갱신" |
| `marketing-growth-analyst` | fable | UTM, 퍼널·단톡방 루프 지표, AI 사용량, 일일 판독, 개발 백로그 추적, 인플루언서 ROI, Pixel·CAPI 데이터 검증 | "marketing-growth-analyst로 어제 일일 판독 써 줘" |

일반 흐름: growth-analyst 판독 → lead 우선순위·인계 → content/copy/ads 실행 → growth-analyst 측정.

산출물 규칙: 사람이 읽을 한국어 문서는 마지막에 `humanize-korean` 스킬로 윤문한다. 코드·명령·경로·수치는 바꾸지 않는다.

## 출처와 라이선스(Credits)

이 패키지의 문서와 에이전트는 산타컷 팀이 직접 썼다. 아래 공개 자료에서 구조와 아이디어를 참고했고, 문구를 그대로 옮기지 않았다.

- **coreyhaines31/marketingskills**: MIT License. 설치된 마케팅 스킬의 출처이며, `.agents/product-marketing.md` 경로 규칙과 섹션 구성을 따랐다. https://github.com/coreyhaines31/marketingskills
- **msitarzewski/agency-agents**: MIT License. Instagram curator, carousel growth engine, paid social strategist, creative strategist, tracking specialist의 역할 분담과 섹션 구조를 참고했다. https://github.com/msitarzewski/agency-agents
- **AgriciDaniel/claude-ads**: MIT License. Meta 광고 감사·추적 점검용 참고 자료로 소개한다(이번 작업에서는 README만 확인했다). https://github.com/AgriciDaniel/claude-ads
- **contains-studio/agents**: 라이선스 표기가 없다. `instagram-curator`는 아이디어 수준으로만 참고했고 내용을 복사하지 않았다. https://github.com/contains-studio/agents

MIT 자료를 앞으로 일부 옮겨 쓰게 되면 해당 파일에 원저작권 표시와 MIT 고지문을 함께 넣는다.
