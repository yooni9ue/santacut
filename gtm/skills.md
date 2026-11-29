# 추천 스킬·에이전트와 설치 방법

조사일 2026-11-29. 별 수는 조사 시점의 대략값이다. **아래 설치 명령은 이 브랜치에서 실행하지 않았다.** 설치 여부는 `marketing-lead`가 정한다.

## 1. 이미 설치된 스킬(사용자 전역 `~/.claude/skills/`)

`humanize-korean`을 뺀 나머지의 출처는 coreyhaines31/marketingskills(MIT)다. `humanize-korean`은 별도로 설치한 한국어 윤문 스킬이며 marketingskills에 속하지 않는다. 산타컷 에이전트가 쓰는 곳:

| 스킬 | 쓰는 에이전트 | 쓰는 일 |
| --- | --- | --- |
| `product-marketing` | lead | `.agents/product-marketing.md` 갱신·학습 기록 |
| `marketing-plan` | lead | 주간 우선순위, 채널 배분 |
| `launch` | lead | 런칭 주간 점검 |
| `social` | instagram-content | 릴스·캐러셀·스토리 기획, 캘린더 |
| `content-strategy` | instagram-content | 기둥 비중 조정 |
| `copywriting` | creative-copy | 훅·캡션·광고 문구 |
| `marketing-psychology` | creative-copy, lead | 마감·사회적 증거 사용의 정직성 점검 |
| `influencer-marketing` | lead | 시딩, 브리프, 권리 |
| `community-marketing` | instagram-content | 댓글·UGC 운영 |
| `referrals` | growth-analyst | 공유 루프 설계 |
| `analytics` | growth-analyst | 이벤트 이름, UTM, 비율 계산 |
| `humanize-korean` | 전원 | 사람이 읽을 한국어 문서 마지막 윤문 |

## 2. 빠진 marketingskills 스킬(설치 권장)

| 스킬 | 필요한 이유 | 쓰는 에이전트 |
| --- | --- | --- |
| `ad-creative` | 광고 소재 변형, 크리에이터 소재의 광고 활용 | creative-copy, meta-ads |
| `ads` | 캠페인 구조·예산(Meta 플레이북 포함) | meta-ads |
| `conversion-tracking` | Pixel·CAPI 이벤트 설계(`references/meta.md`) | meta-ads, growth-analyst |
| `attribution` | 플랫폼 과대 집계 보정, 채널별 비용 비교 | growth-analyst |
| `ab-testing` | 훅 테스트 판정 기준 | meta-ads, growth-analyst |
| `image` | 정지 카드 소재 제작 | instagram-content |
| `offers` | 챌린지 보상 설계 | lead |

설치 명령(README 기준, 실행하지 않음). 저장소 루트에서 실행한다.

```bash
# 목록 확인
npx skills add coreyhaines31/marketingskills --list

# 빠진 7개만 설치(Claude Code 세션 안이면 -a claude-code를 붙인다)
npx skills add coreyhaines31/marketingskills --skill ad-creative ads conversion-tracking attribution ab-testing image offers -a claude-code
```

대안: Claude Code 플러그인(전체 설치)

```bash
claude plugin marketplace add coreyhaines31/marketingskills
claude plugin install marketing-skills@marketingskills
```

- 이미 전역에 깔린 스킬과 이름이 겹친다. 플러그인으로 전체를 설치하면 같은 스킬이 두 군데에 생길 수 있으니 한 방식만 쓴다.
- 설치 뒤 각 스킬의 `SKILL.md`에서 `.agents/product-marketing.md`를 읽는지 확인한다.

## 3. 참고한 에이전트 저장소

| 저장소 | 라이선스 | 별(대략) | 참고한 파일 | 쓰는 법 |
| --- | --- | --- | --- | --- |
| [msitarzewski/agency-agents](https://github.com/msitarzewski/agency-agents) | MIT | 171k | `marketing/marketing-instagram-curator.md`, `marketing/marketing-carousel-growth-engine.md`, `paid-media/paid-media-paid-social-strategist.md`, `paid-media/paid-media-creative-strategist.md`, `paid-media/paid-media-tracking-specialist.md` | 역할 나누기와 섹션 구조만 참고했다. 산타컷 에이전트는 직접 썼다 |
| [AgriciDaniel/claude-ads](https://github.com/AgriciDaniel/claude-ads) | MIT | 11k | `skills/ads-meta`, `agents/audit-meta.md`, `agents/audit-tracking.md`, `agents/copy-writer.md`(경로는 조사 메모 기준, 직접 확인 못 함) | Meta 계정 감사 체크리스트가 필요할 때 설치 |
| [contains-studio/agents](https://github.com/contains-studio/agents) | 라이선스 없음 | - | `instagram-curator` | 아이디어만 참고. 코드·문구를 복사하지 않는다 |
| wshobson/agents, VoltAgent/awesome-claude-code-subagents | - | - | - | 산타컷 용도에는 맞지 않아 쓰지 않았다 |

선택 설치 명령(실행하지 않음)

```bash
# agency-agents: 저장소를 받은 뒤 필요한 파일만 복사(전체 설치 스크립트는 쓰지 않는다)
cp agency-agents/paid-media/paid-media-tracking-specialist.md ~/.claude/agents/

# claude-ads: Claude Code 플러그인
/plugin marketplace add agricidaniel/claude-ads
/plugin install claude-ads@ai-marketing-hub-claude-ads
```

- 외부 에이전트를 설치하면 이름이 겹치지 않는지 `.claude/agents/`를 먼저 확인한다. 산타컷 에이전트는 모두 `marketing-` 접두어를 쓴다.

## 4. 어디에도 없는 한국 특화 항목(직접 채움)

| 항목 | 산타컷 문서 |
| --- | --- |
| 카카오톡 공유·대화 내보내기 안내 | 02 문서 아이디어 #11, 06 문서 `kakao` 소스 |
| 공정위 「추천·보증 등에 관한 표시·광고 심사지침」 표기 | 04 문서 3절, 07 문서 5절 |
| 한국어 반말 밈 톤과 피해야 할 영포티 말투 | 01 문서 톤과 보이스 |
| 만 14세 미만 개인정보 처리 | 07 문서 4절 |
