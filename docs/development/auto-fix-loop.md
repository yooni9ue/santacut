# 자동 수정 루프 (auto-fix)

이슈가 올라오면 고치고, 테스트하고, dev에 배포하고, dev를 다시 테스트해서
여전히 안 되면 새 이슈를 여는 루프다. 사람이 매번 시키지 않아도 돌게 만드는
것이 목표지만, **GitHub Actions가 코드를 직접 고치지는 않는다**는 한계가 있다.
이 문서는 그 한계를 숨기지 않고, 루프의 각 단계를 누가 맡는지 밝힌다.

## 루프 한눈에 보기

```text
이슈에 auto-fix 라벨
  -> Actions: 인계(triAGE) — needs-fixer 라벨 + 고칠 코드 경로를 이슈에 남김, 코드 미작성
  -> 수정자: 로컬 오르카 또는 Muse 정기 확인이 코드를 고쳐 PR을 연다
  -> 기존 CI: PR에서 frontend.yml / backend.yml이 린트·타입·테스트·빌드·E2E를 돌린다
  -> develop 머지: 기존 워크플로가 dev에 배포한다 (백엔드 자동, 프론트 Vercel)
  -> Actions: dev 스모크 (api-dev, dev.santacut.me)
  -> 실패하면: 같은 커밋의 후속 이슈가 없을 때만 새 이슈를 연다 (auto-fix 라벨)
  -> 그 이슈가 다시 위 루프의 시작점이 된다
```

운영 배포는 이 루프에 없다. `main` 운영 배포는 `backend.yml`의 수동
`workflow_dispatch(deploy=true)`만 한다. 프론트 운영 배포도 기존
`frontend.yml`의 게이트(`VERCEL_DEPLOY_ENABLED`, 수동 deploy 입력)를 그대로 둔다.

## 트리거와 동작

| 트리거 | 하는 일 | 하지 않는 일 |
| --- | --- | --- |
| 이슈에 `auto-fix` 라벨 | `needs-fixer` 라벨 추가, 고칠 코드 경로·검증 명령을 담은 인계 댓글 작성 | 코드 수정, 배포, 이슈 종료 |
| `workflow_dispatch` (이슈 번호 입력) | `scripts/auto-fix/verify-report-counts.py --self-test` 실행, 결과 아티팩트 저장 | 원본 대화 파일 업로드·커밋 |
| `develop`에 push (backend/frontend 변경) | dev 배포를 기다린 뒤 `api-dev.santacut.me/v3/api-docs`와 `dev.santacut.me` 스모크 (최대 10분 대기) | 운영 스모크, 운영 배포 |
| dev 스모크 실패 | 같은 커밋의 열린 후속 이슈가 없을 때만 `[auto-fix] dev 스모크 실패` 이슈를 새로 연다 | 같은 실패로 이슈를 반복 생성 |

워크플로 파일: `.github/workflows/auto-fix.yml`.
권한은 `contents: read`, `issues: write`, `pull-requests: read`만 쓴다.
비밀값은 쓰지 않는다. `GITHUB_TOKEN`만으로 라벨·댓글·이슈를 다룬다.

## Actions가 할 수 없는 것 — 정직한 한계

- **로컬 오르카를 실행할 수 없다.** 오르카는 사용자의 컴퓨터에서 돌아가는
  로컬 코딩 에이전트다. GitHub Actions는 클라우드 러너에서 돌고, 그 컴퓨터에
  닿지 않는다. 이 워크플로는 오르카를 깨우지도, 오르카에게 일을 시키지도 않는다.
- **GitHub Copilot 코딩 에이전트를 증명하지 못했다.** 2026-12-10에 저장소
  코드를 `copilot`, `coding agent`로 검색했을 때 일치 항목이 0개였고,
  Copilot 구독·할당 설정이 이 저장소/조직에 있는지를 읽을 수 있는 근거도
  없었다. 그래서 이 워크플로는 Copilot에 이슈를 할당하지 않고,
  Copilot이 코드를 고친다고도 쓰지 않는다. Copilot을 쓰려면 먼저 조직·저장소
  설정에서 Copilot 코딩 에이전트가 켜져 있는지 확인하고, 그 결과를 이 문서에
  적어야 한다.
- **클라우드 AI 수정자는 아직 없다.** `AUTO_FIXER_TOKEN`이라는 비밀값 이름은
  워크플로에 언급만 돼 있다. 값이 설정돼 있는지 여부만 확인하고, 값이 있어도
  자동 실행하지 않는다. 어떤 AI를 부르는지, 어떤 권한으로 코드를 고치는지가
  정해지지 않았기 때문이다. 비밀값을 새로 만들 때는 이름과 용도만 문서에 적고,
  값은 절대 저장소·PR·로그에 넣지 않는다.

## 수정자는 누구인가

| 수정자 | 어떻게 시작하나 | 주의할 점 |
| --- | --- | --- |
| 로컬 오르카 | 사용자가 로컬에서 저장소를 받고 이슈(예: #217)를 보고 고친다 | Actions가 자동으로 깨우지 않는다. 사용자가 직접 시켜야 한다. |
| Muse 정기 확인 | 저장소 이슈를 보고 고친 뒤 PR을 연다 | 이 저장소의 PR 규칙(`docs/development/pr-guide.md`)을 따른다. 기본 대상은 `develop`이다. |
| 클라우드 수정자 | 아직 없음 | 위 한계 절을 먼저 해결해야 한다. |

## 라벨

| 라벨 | 뜻 | 만드는 주체 |
| --- | --- | --- |
| `auto-fix` | 자동 수정 루프 대상 이슈. 이 라벨이 붙어야 triage가 돈다. | 사람이 이슈에 붙인다. 없으면 워크플로가 처음 triage할 때 만든다. |
| `needs-fixer` | Actions가 코드를 고치지 못해 수정자 인계가 필요한 상태 | 워크플로가 triage할 때 붙인다. |

이슈 #217에는 2026-12-10 확인 기준으로 라벨이 없었다. 첫 테스트에서
`auto-fix`를 붙이면 triage가 돈다.

## 검증 스크립트

`scripts/auto-fix/verify-report-counts.py` — 표준 라이브러리만 쓰고
네트워크를 쓰지 않는다. 카카오톡 내보내기 TXT를 파싱해 화자·카운트를 센다.

```bash
python3 scripts/auto-fix/verify-report-counts.py --self-test
python3 scripts/auto-fix/verify-report-counts.py \
  --file <카카오톡 내보내기 txt> \
  --expected scripts/auto-fix/expected-issue-217.json
```

기대값 파일 `scripts/auto-fix/expected-issue-217.json`은 이슈 #217의
원본 파일을 직접 파싱해 얻은 값이다. 전체 10,909개, 2026년 880개
(윤현식 244개 / 평친성필 452개 / 평친동준 184개), 윤현식 2026년
ㄱㄱ 24회·ㅇㅋ 21회·ㅇㅋㅇㅋ 10회·ㄱ? 22회·물음표 포함 82개,
2026년 첫 메시지 2026-01-16, 첫 ㄱㄱ 2026-03-16이다.

**원본 대화 파일은 저장소에 커밋하지 않는다.** 검증은 로컬에서 자기 파일로
돌리거나, `--self-test`로 카운트 로직만 CI에서 확인한다.

## 고칠 때 볼 코드 경로 (이슈 #217 기준)

- 점수 가중치: `backend/src/main/kotlin/com/santacut/domain/analysis/model/ScoreDimension.kt`
  (공감 30, 응원 25, 존중 25, 협력 20)
- 총점 공식: `backend/src/main/kotlin/com/santacut/domain/analysis/model/Score.kt`
  (`RULE_VERSION = 8`, 근거 부족 항목 제외 시 남은 가중치로 다시 나눔)
- 가중 합산: `backend/src/main/kotlin/com/santacut/domain/analysis/model/ScoreComponents.kt`
- 공식 판: `backend/src/main/kotlin/com/santacut/domain/analysis/model/ScoreFormulaVersion.kt`
- 시스템: `backend/docs/system-architecture.md` §5
  (결과 캐시 키에 파일 hash·본인 화자·parser/prompt/model/score 버전 포함,
  `request_sequence` 없음 — 늦게 끝난 이전 제출이 최신 결과를 덮을 수 있음)
- 닉네임: `backend/src/main/kotlin/com/santacut/domain/participant/model/Nickname.kt`
- 분석 입력: `backend/docs/system-architecture.md` — 카카오톡 TXT와
  인스타그램 `message_1.json` 파서가 있고, AI는 Gemini(`GEMINI_API_KEY`)를
  부른다. 파서는 “공개 내보내기 예시로 만든 것이라 실제 샘플 검증은 출시 전에
  해야 한다”고 문서에 적혀 있다.

## 설정 단계

1. 이슈에 `auto-fix` 라벨을 붙인다. 라벨이 없으면 triage가 처음에 만든다.
2. 비밀값은 필요 없다. 클라우드 수정자를 나중에 붙일 때만
   `AUTO_FIXER_TOKEN`의 용도를 정해 문서에 적고, 그때 워크플로를 바꾼다.
3. dev 배포 게이트는 이미 있는 것을 그대로 쓴다. 백엔드 dev 자동 배포,
   프론트 Vercel 배포(`VERCEL_DEPLOY_ENABLED`)를 이 PR에서 바꾸지 않았다.
4. 운영 배포는 수동으로만 한다. 이 루프는 운영에 배포하지 않는다.

## 첫 테스트

1. 이슈 #217에 `auto-fix` 라벨을 붙인다.
   기대 결과: `needs-fixer` 라벨이 붙고, 코드를 고치지 않았다는 인계 댓글이
   남는다. 코드 변경은 없다.
2. Actions 탭에서 `자동 수정 루프`를 `workflow_dispatch`로 실행한다
   (이슈 번호 217). 기대 결과: 검증 스크립트 자체 테스트가 통과한다.
3. 수정자(로컬 오르카 또는 Muse)가 #217을 고쳐 `develop` 대상 PR을 연다.
   기대 결과: 기존 CI가 돌고, 머지 뒤 dev 배포와 이 워크플로의 dev 스모크가
   돈다. 스모크가 실패하면 같은 커밋의 후속 이슈가 하나만 열린다.

## 워크플로 파일 추가 권한

`.github/workflows/auto-fix.yml`은 GitHub API로 올릴 때 `workflow` 권한이
필요하다. 이 권한이 없는 통합(예: Muse GitHub App의 현재 설치)으로는
403 `Resource not accessible by integration`이 나며 파일이 올라가지 않는다.
그럴 때는 워크플로 파일을 로컬에서 직접 커밋한다. 로컬 오르카나 사용자가
저장소를 받아 같은 브랜치에 파일을 넣고 푸시하면 된다. 워크플로 내용은
PR 본문에 그대로 붙여 두었다.
