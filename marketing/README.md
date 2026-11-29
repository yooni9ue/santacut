# 산타컷 마케팅 패키지(인스타그램 우선)

기준일 2026-11-29. 시즌 마감 2026-12-25 0시(KST)까지 약 4주가 남았다. 이 폴더는 마케팅 계획 문서이며 `backend/`, `frontend/` 코드는 바꾸지 않는다. 제품 사실은 저장소 문서·코드와 대조했고, 확인하지 못한 항목은 문서 안에 "확인 필요"나 "필요"로 표시했다.

## 문서 목록

| 파일 | 내용 | 주 담당 에이전트 |
| --- | --- | --- |
| [01-positioning.md](01-positioning.md) | 한 줄 피치, 페르소나, 인사이트, 경쟁·유사 서비스, 톤, 금지 주장 | marketing-lead |
| [02-instagram-playbook.md](02-instagram-playbook.md) | 계정 세팅, 콘텐츠 기둥, 규격, 주기, 해시태그, 응대, 아이디어 20개 | marketing-instagram-content |
| [03-meta-ads-plan.md](03-meta-ads-plan.md) | 집행 관문, 단계별 목표, 구조, 테스트 매트릭스, Pixel·CAPI, 예산, KPI, 정책 | marketing-meta-ads |
| [04-influencer-ugc.md](04-influencer-ugc.md) | 시딩, 브리프, 광고 표기, UGC 리포스트, 인증 챌린지 | marketing-lead |
| [05-december-calendar.md](05-december-calendar.md) | 11/30~12/25 주간·일간 행동, 12/24·12/25 시간표, 체크포인트 | marketing-lead |
| [06-measurement.md](06-measurement.md) | UTM 규칙, 기존 데이터, 측정 공백, 대시보드, 일일 판독 | marketing-growth-analyst |
| [07-risk-and-compliance.md](07-risk-and-compliance.md) | 개인정보 사실 확인표, 안심 문구, 미성년자, 표기법, 위기 대응 | marketing-lead |
| [skills.md](skills.md) | 추천 스킬·에이전트, 설치 명령(실행 안 함) | marketing-lead |
| [../.agents/product-marketing.md](../.agents/product-marketing.md) | marketingskills 스킬이 읽는 제품 맥락 요약 | marketing-lead |

## 한 장 전략

**목표**: 12/24 밤까지 업로드를 최대한 모으고, 결과 공유가 다음 업로드를 부르는 루프를 만든다. 전환은 "업로드 제출"과 "공유 링크 생성"이다.

**메시지**: "너 올해 산타컷 통과 가능?" 단톡방 버릇을 산타가 65점 컷으로 심사하고, 도장·전국 순위·선물 도착 시각이 찍힌 카드를 준다. 탈락(석탄)도 자랑거리다.

**채널 순서**

1. **인스타 오가닉(주력)**: 카드 리빌 릴스, 통과/탈락 리액션, 샘플 카드 캐러셀, 매일 스토리 투표·퀴즈.
2. **사용자 공유(성장 엔진)**: 결론 카드 PNG를 스토리로, `/s/{token}` 링크를 카톡으로. 친구 소환 문구와 `#산타컷 #구간태그`가 이미 서버 공유 문구에 들어 있다.
3. **마이크로 인플루언서 + `#산타컷인증` 챌린지**: 단톡·커플·직장 밈 계정 10명 안팎.
4. **Meta 광고(관문 통과 시)**: 브로드 18~34, 크리에이티브 주도 테스트. 소형 예산부터 시작한다.

**타임라인**: W1 런칭·훅 검증 → W2 챌린지·공유 루프 → W3 전환 확장·카운트다운 → W4 12/24 밤 피크(22시 광고 중지, 0시 마감) → 12/25 선물 도착 순간·확정 랭킹 → 12/31 종료.

**가장 큰 위험 세 가지**

1. **처리량**: 원본 파일 동시 접수가 서버 전체 2개다. 넘으면 `503 UPLOAD_BUSY`가 난다. 광고 증액 전에 반드시 확인한다(03 문서 G2).
2. **측정 공백**: GA4 페이지뷰만 있고 맞춤 이벤트, Pixel, 공유 페이지 방문 집계가 없다(06 문서 3절).
3. **신뢰**: 상대 메시지도 AI에 보낸다. 문구는 07 문서 사실 확인표에서만 가져온다.

## 에이전트 사용법

에이전트 정의 다섯 개는 `marketing/agents/`에 있다. 저장소는 `.claude/`를 버전 관리하지 않으므로(커밋 89f8da0), 쓰기 전에 각자 로컬로 복사한다.

```bash
mkdir -p .claude/agents && cp marketing/agents/marketing-*.md .claude/agents/
```

복사한 뒤 Claude Code 세션에서 이름을 불러 맡긴다. 서브에이전트는 다른 에이전트를 직접 부르지 못하므로, `marketing-lead`는 **인계 지시서**를 내고 메인 세션이 해당 에이전트를 부른다.

| 에이전트 | 모델 | 역할 | 이렇게 부른다 |
| --- | --- | --- | --- |
| `marketing-lead` | fable | 전략·주간 우선순위·Go/No-Go·인플루언서 시딩 소유 | "marketing-lead로 이번 주 우선순위와 광고 Go/No-Go 판단해 줘" |
| `marketing-instagram-content` | opus | 릴스·캐러셀·스토리 기획, 촬영 목록, 캘린더 | "marketing-instagram-content로 12/8 캐러셀 촬영 목록 만들어 줘" |
| `marketing-creative-copy` | opus | 훅·캡션·광고 문구·화면 자막, 금지 주장 점검 | "marketing-creative-copy로 H2 훅 변형 10개, 금지 주장 점검 포함" |
| `marketing-meta-ads` | opus | 캠페인 구조·예산·테스트·Pixel/CAPI 요구사항 | "marketing-meta-ads로 중형 예산 배분안 갱신" |
| `marketing-growth-analyst` | fable | UTM, 퍼널·공유 루프 지표, 일일 판독, 인플루언서 ROI | "marketing-growth-analyst로 어제 일일 판독 써 줘" |

일반 흐름: growth-analyst 판독 → lead 우선순위·인계 → content/copy/ads 실행 → growth-analyst 측정.

산출물 규칙: 사람이 읽을 한국어 문서는 마지막에 `humanize-korean` 스킬로 윤문한다. 코드·명령·경로·수치는 바꾸지 않는다.

## 출처와 라이선스(Credits)

이 패키지의 문서와 에이전트는 산타컷 팀이 직접 썼다. 아래 공개 자료에서 구조와 아이디어를 참고했고, 문구를 그대로 옮기지 않았다.

- **coreyhaines31/marketingskills**: MIT License. 설치된 마케팅 스킬의 출처이며, `.agents/product-marketing.md` 경로 규칙과 섹션 구성을 따랐다. https://github.com/coreyhaines31/marketingskills
- **msitarzewski/agency-agents**: MIT License. Instagram curator, carousel growth engine, paid social strategist, creative strategist, tracking specialist의 역할 분담과 섹션 구조를 참고했다. https://github.com/msitarzewski/agency-agents
- **AgriciDaniel/claude-ads**: MIT License. Meta 광고 감사·추적 점검용 참고 자료로 소개한다(이번 작업에서는 README만 확인했다). https://github.com/AgriciDaniel/claude-ads
- **contains-studio/agents**: 라이선스 표기가 없다. `instagram-curator`는 아이디어 수준으로만 참고했고 내용을 복사하지 않았다. https://github.com/contains-studio/agents

MIT 자료를 앞으로 일부 옮겨 쓰게 되면 해당 파일에 원저작권 표시와 MIT 고지문을 함께 넣는다.
