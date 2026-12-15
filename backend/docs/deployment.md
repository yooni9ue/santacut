# 초저예산 서버 배포 운영서

## 배포 구조와 전제

서버와 AWS 자원은 [`santacut-infra`](https://github.com/yooni9ue/santacut-infra)가 만든다. 서버 쪽 약속(비밀값 파일, 백업 버킷, 사용자)은 그 레포 `docs/operations.md` 6·7절이 기준이다. 이 문서는 앱 레포가 그 약속에 맞춘 부분을 적는다.

- dev 서버는 Lightsail `micro_3_0`(1GB, 2 vCPU, 40GB)이고 스왑 1GB가 있다. 2026-11-16에 `nano_3_0`(512MB)에서 올렸다(기동 212초 → 26초). 운영(`main`)은 2026-12-03에 Lightsail `small_3_0`(2GB, 2 vCPU, 60GB)으로 켰다. 고정 IP는 `3.37.39.102`다.
- 주소는 dev `https://api-dev.santacut.me`, 운영 `https://api.santacut.me`다. DNS는 Route 53 호스팅 영역(`santacut.me`)이 맡고, 가비아에서 네임서버를 위임했다. 화면은 Vercel(`dev.santacut.me`, `santacut.me`, `www.santacut.me`)에 있다.
- `backend/ci-cd/deploy/compose.yml`은 Caddy와 Spring Boot 앱 두 컨테이너다. SQLite 파일은 Docker named volume에 둔다.
- AI는 Google Gemini 3.5 Flash-Lite(Gemini Developer API)다. API 키(`GEMINI_API_KEY`)로 부른다.
- SQLite 한 파일이라 앱 인스턴스는 하나만 띄운다. 여러 서버에서 같은 파일을 쓰지 않는다.

## 메모리 예산

| 대상 | 설정 |
| --- | --- |
| 앱 컨테이너 | `mem_limit: 512m` |
| JVM | `-Xms64m -Xmx256m -Xmn24m -XX:MinHeapFreeRatio=10 -XX:MaxHeapFreeRatio=30 -XX:MaxMetaspaceSize=160m -XX:ReservedCodeCacheSize=48m -XX:+UseSerialGC -Xss512k -XX:+ExitOnOutOfMemoryError` |
| JVM AOT 캐시 | 이미지 빌드 때 `/app/app.aot`를 만들고 `-XX:AOTCache=/app/app.aot`로 띄운다 |
| glibc | `MALLOC_ARENA_MAX=2` |
| Caddy | `mem_limit: 64m` |

- 힙이 모자라면 JVM이 바로 죽고 `restart: unless-stopped`가 다시 띄운다.
- 1GB 번들 기준 값이다. 처음에는 512MB 번들에 맞춰 메타스페이스 128MB, 컨테이너 400m로 두었다.
- 2026-11-17 dev 부하 시험에서 동시 15명부터 `OutOfMemoryError: Metaspace`로 앱이 두 번 다시 떴다. 워밍업이 끝난 앱은 GC 뒤에도 메타스페이스를 126~128MB 썼다(`jcmd 1 VM.metaspace`). 192MB로 올린 뒤 같은 시험에서는 133MB를 쓰고 다시 뜨지 않았다. 컨테이너 메모리는 최대 409MiB였다.

### 2026-11-17 NMT 측정과 조정

dev에서 `-XX:NativeMemoryTracking=summary`를 잠깐 켜고 런타임 이미지에 없는 `jcmd`는 JDK 사이드카(`docker run --pid=container:santacut-app-1 --user 10001:10001 eclipse-temurin:25-jdk-jammy jcmd 1 VM.native_memory summary`)로 읽었다. 단위는 MB, 유휴는 기동 60초 뒤다.

| 항목 | 조정 전 유휴 | 조정 전 30명 직후 | 조정 후 유휴 |
| --- | --- | --- | --- |
| 힙 커밋(사용) | 145(64) | 171(72) | 109(68) |
| 메타스페이스 + 클래스 공간 | 96 + 18 | 111 + 20 | 14 + 3 |
| AOT·CDS 공유 영역 | 13 | 13 | 141(파일 매핑) |
| 클래스 수 | 24,912 | 27,665 | 25,421 |
| 심볼 | 24 | 26 | 3 |
| 코드 캐시 | 31 | 38 | 30 |
| 스레드(개수) | 3(31) | 8(64) | 3(31) |
| NMT 합계 커밋 | 346 | 401 | 312 |
| 컨테이너(`docker stats`) | 372MiB | 최대 432MiB | 310MiB |
| 기동 시간 | 26.6초 | | 12.2초 |

- 메타스페이스·심볼이 가장 컸다(유휴 138MB). JVM AOT 캐시(JEP 483·514)로 클래스 메타데이터를 공유 캐시로 옮겼다. 캐시는 파일에서 매핑되므로 익명 메모리가 줄고 기동이 절반이 된다. 캐시 파일은 약 150MB라 이미지가 그만큼 커진다.
- 힙은 쓰는 양(64~72MB)보다 두 배를 커밋했다. 젊은 세대를 `-Xmn24m`으로 고정하고 `-Xms`를 64m로 내렸다. Free 비율 옵션은 전체 GC 뒤 남는 힙을 OS에 돌려준다.
- 메타스페이스 상한은 캐시가 맞지 않아 캐시 없이 뜨는 경우(최대 111MB)를 견디도록 160MB로 둔다. 코드 캐시는 30명 직후 38MB라 48MB를 유지한다.
- 버린 후보: 지연 초기화(`spring.main.lazy-initialization`)는 클래스가 결국 캐시로 옮겨져 이득이 작고 운영에서 빈 누락을 늦게 드러낸다. 자동 구성·Jackson·Hibernate 기능 제외도 같은 이유로 하지 않았다. Tomcat 스레드(최대 40)는 30명 직후 스레드 스택이 8MB라 줄일 이득이 없다. C1만 쓰는 옵션은 지연 시간 영향을 잴 비용에 비해 이득(코드 캐시 수 MB)이 작다.
- 캐시를 다시 만들어야 하는 경우: JDK 이미지나 의존성이 바뀌면 이미지 빌드가 매번 새로 만든다. 맞지 않는 캐시는 JVM이 경고를 남기고 무시하므로 기동은 막히지 않는다(기동 26초, 메타스페이스 최대 111MB로 돌아간다).
- 스왑은 비상용이다. 자주 죽거나 느리면 번들을 올린다(인프라 레포 9절).

## HTTPS와 도메인

Caddy 사이트 주소는 `DOMAIN`을 따른다. Caddyfile은 `{$SITE_ADDRESS::80}` 하나로 두 경우를 모두 처리한다.

| 경우 | `DOMAIN` | `ACME_EMAIL` | `PUBLIC_BASE_URL` | `SESSION_SECURE` | Caddy |
| --- | --- | --- | --- | --- | --- |
| dev(지금) | `api-dev.santacut.me` | 운영자 이메일 | `https://api-dev.santacut.me` | `true` | Let's Encrypt 인증서 자동 발급, 443 |
| 운영 | `api.santacut.me` | 운영자 이메일 | `https://api.santacut.me` | `true` | 같음 |
| 도메인 없음(로컬 점검용) | 비움 | 비움 | `http://<고정 IP>` | `false` | `:80` 평문 HTTP |

- Caddy는 80번으로 온 요청을 HTTPS로 넘기고(`308`), 모든 응답에 HSTS(`max-age=31536000`), `X-Content-Type-Options`, `Referrer-Policy`, `X-Frame-Options`를 붙인다. `/actuator`는 밖에서 `404`다.
- 진행 상황 스트림(`/v1/analyses/*/events`)은 압축하지 않고 버퍼 없이 바로 흘려보낸다.
- 운영 프로필은 Caddy가 붙인 `X-Forwarded-*` 헤더를 믿는다(`server.forward-headers-strategy: native`, 내부 프록시 대역만). 그래서 앱은 원래 요청이 HTTPS였다는 것을 안다.
- HTTP에서 `SESSION_SECURE=true`면 브라우저가 `__Host-` 세션 쿠키를 보내지 않는다.
- 서버의 앱은 운영 프로필(`SPRING_PROFILES_ACTIVE=production`)로 뜨고, 이 프로필은 `SESSION_SECURE=true`가 아니면 뜨지 않는다. Compose도 `SESSION_SECURE`가 비어 있으면 멈춘다. 그래서 위 표의 "도메인 없음" 평문 HTTP 점검은 서버 배포가 아니라 운영 프로필 없이 띄운 로컬 앱에서만 한다.
- Secure일 때 CSRF 쿠키 이름은 `__Host-XSRF-TOKEN`이다(로컬 HTTP는 `XSRF-TOKEN`). 화면은 쿠키를 읽지 않고 `GET /v1/csrf` 본문의 토큰을 쓰므로 이름이 바뀌어도 영향이 없다.

## 환경 설정과 배포

앱 설정은 서버 디스크에 두지 않는다. 운영자가 인프라 레포 `scripts/put-secrets.sh`로 KMS 암호화해 S3에 올리고, 서버는 부팅 때 `/run/santacut/app.env`(tmpfs, 600)로 받는다. 키 목록은 `backend/ci-cd/deploy/.env.example`에 있다.

- Compose는 이 파일을 두 번 쓴다. 앱 컨테이너의 `env_file`이고, `deploy.sh`·`backup.sh`의 `--env-file`(보간용)이다.
- 앱은 AWS 기본 자격 증명 체인으로 환경 변수의 키를 읽는다. 키를 Spring 설정에 따로 적지 않는다.
- CI는 `APP_ENV_FILE=.env.example`로 예시 파일을 넣어 Compose 구문만 검사한다.

GitHub Actions는 PR, `develop`, `main`에서 검증한다. `develop`과 `main`에 푸시된 커밋 이미지는 GHCR에 게시한다(`ghcr.io/yooni9ue/santacut:<sha>`, `develop`은 `:develop` 태그도 붙인다). `develop`은 이어서 dev 서버에 자동 배포하고(아래), `main`은 이미지 게시까지만 한다. 운영 배포는 `workflow_dispatch`에서 `deploy=true`를 고른다.

- 서버가 이미지를 받을 때 쓰는 GHCR 자격 증명은 `app.env`의 `GHCR_USER`, `GHCR_TOKEN`(`read:packages`만)이다. 인프라의 `fetch-secrets.sh`가 이 두 키로 `docker login ghcr.io`를 하고, 앱 컨테이너에 넘기는 파일에서는 뺀다. 릴리스 묶음에는 `compose.yml`, `Caddyfile`, `deploy.sh`, `backup.sh`가 들어간다. 배포 스크립트는 검증한 image digest를 쓰고 readiness를 확인한다.

### dev 자동 배포

`backend/**`를 바꾼 커밋이 `develop`에 푸시되면 `deploy-dev` 잡이 `test` → `publish` 다음에 dev 서버(`https://api-dev.santacut.me`)로 배포한다. 동시에 하나만 돈다(`concurrency: dev-deploy`).

배포 순서 보호: 늦게 끝난 옛 실행이 새 배포를 덮지 않게 두 번 확인한다. 건너뛸 때는 `Skip deploy:`로 시작하는 notice를 남기고 잡은 성공으로 끝난다.

- 배포 전: GitHub API로 `develop` 머리를 읽는다. 머리가 이 커밋이 아니고 그 사이에 `backend/**`나 이 워크플로가 바뀌었다면 그 push가 띄운 더 새 실행이 배포하므로 건너뛴다. 프런트엔드만 바뀐 커밋은 이 워크플로를 띄우지 않으므로 배포를 이어 간다.
- 서버 접속 뒤: `/opt/santacut/current`가 가리키는 릴리스 sha를 읽어 compare API로 비교한다. 서버가 이 커밋과 같거나 앞서 있으면(`identical`, `ahead`) 옛 실행을 다시 돌린 경우이므로 건너뛴다. 같은 커밋을 다시 올려야 하면 서버에서 `deploy.sh`를 직접 돌린다.
- 운영(`main`) 배포 잡은 수동 실행이라 이 보호를 두지 않는다.

1. GitHub Environment `dev`(배포 브랜치는 `develop`만)에서 OIDC로 `santacut-app-deploy-dev` 역할을 맡는다.
2. 러너 IP `/32`에 Lightsail 22번을 연다.
3. 릴리스 묶음을 `scp`로 올리고 `deploy.sh <image@digest> /opt/santacut/releases/<sha>`를 돌린다. 이어서 `/opt/santacut/current-image`가 방금 올린 digest와 같은지 대조한다.
4. `https://api-dev.santacut.me/v3/api-docs`를 호출해 응답을 확인한다.
5. 성공하든 실패하든(`if: always()`) 러너 CIDR만 닫는다. 닫은 뒤 22번에 러너 CIDR이 남아 있으면 잡을 실패시킨다. 운영자 CIDR이 빠졌으면 다시 연다.

Lightsail의 열기는 기존 CIDR에 더하는 방식이고, 닫기는 지정한 CIDR만 뺀다(2026-11-17 dev에서 확인). 그래서 운영자 CIDR은 배포 뒤에도 그대로 남는다.

`dev` Environment 설정:

| 종류 | 이름 | 값 |
| --- | --- | --- |
| 변수 | `AWS_DEPLOY_ROLE_ARN` | 인프라 출력 `app_deploy_role_arns.dev` |
| 변수 | `DEV_DEPLOY_HOST`, `DEV_DEPLOY_USER` | `54.180.194.120`, `ubuntu` |
| 변수 | `DEV_OPERATOR_SSH_CIDR` | 운영자 SSH CIDR(`SSH_ALLOWED_CIDRS`와 같은 값) |
| 시크릿 | `DEV_DEPLOY_SSH_KEY` | 배포용 SSH 개인 키 |
| 시크릿 | `DEV_DEPLOY_KNOWN_HOSTS` | `ssh-keyscan 54.180.194.120` 결과 |

### 운영 배포

`main`에서 `workflow_dispatch`를 `deploy=true`로 돌리면 `deploy` 잡이 `test` → `publish` 다음에 운영 서버(`https://api.santacut.me`)로 배포한다. 동시에 하나만 돈다(`concurrency: production-deploy`). 흐름은 dev 자동 배포의 1~5단계와 같다. 다른 점은 다음과 같다.

- GitHub Environment `main`(배포 브랜치는 `main`만)에서 OIDC로 `santacut-app-deploy-main` 역할을 맡는다. 운영 서버도 SSH(22)를 운영자 CIDR에만 열어 두므로, 러너 IP를 잠깐 열지 않으면 배포가 닿지 않는다.
- 배포 순서 보호(develop 머리 비교, 서버 릴리스 비교)는 없다. 사람이 고른 커밋을 그대로 올린다.
- 운영은 Swagger가 꺼져 있어(`/v3/api-docs`가 `404`) 확인은 `https://api.santacut.me/v1/regions`로 한다.

`main` Environment 설정:

| 종류 | 이름 | 값 |
| --- | --- | --- |
| 변수 | `AWS_DEPLOY_ROLE_ARN` | 인프라 출력 `app_deploy_role_arns.main` |
| 변수 | `MAIN_DEPLOY_HOST`, `MAIN_DEPLOY_USER` | `3.37.39.102`, `ubuntu` |
| 변수 | `MAIN_OPERATOR_SSH_CIDR` | 운영자 SSH CIDR(`SSH_ALLOWED_CIDRS`와 같은 값) |
| 시크릿 | `MAIN_DEPLOY_SSH_KEY` | 배포용 SSH 개인 키. 인프라 레포 `SSH_PUBLIC_KEY` 하나를 두 환경이 함께 쓰므로 dev와 같은 키다 |
| 시크릿 | `MAIN_DEPLOY_KNOWN_HOSTS` | `ssh-keyscan 3.37.39.102` 결과 |

### 운영 설정 키

| 키(환경 변수) | 기본값 | 뜻 |
| --- | --- | --- |
| `app.public-base-url` (`APP_PUBLIC_BASE_URL`, Compose에서는 `PUBLIC_BASE_URL`) | `http://localhost:8080` | 공유 링크·Open Graph에 쓰는 공개 출처. 경로 없는 URL이어야 한다 |
| `app.session-secure` (`APP_SESSION_SECURE`, Compose에서는 `SESSION_SECURE`) | `false`(운영 프로필 `true`) | 세션·CSRF 쿠키 Secure·`__Host-` 이름 사용. 운영 프로필은 `app.require-secure-session=true`라 `false`면 앱이 뜨지 않고, Compose는 `SESSION_SECURE`를 꼭 넣어야 한다 |
| `app.cors.allowed-origins` (`APP_CORS_ALLOWED_ORIGINS`) | `https://www.santacut.me,https://santacut.me` | 쿠키를 실어 API를 부를 수 있는 프론트엔드 출처. 쉼표로 나눈다. dev는 `https://dev.santacut.me`와 `http://localhost:3000`을 더한다. 자격 증명을 허용하므로 `*`는 쓸 수 없고, 넣으면 앱이 뜨지 않는다 |
| `app.session-same-site` (`APP_SESSION_SAME_SITE`) | `Lax` | 세션·CSRF 쿠키의 SameSite(`Strict`, `Lax`, `None`). `None`은 `APP_SESSION_SECURE=true`일 때만 쓸 수 있고, 아니면 앱이 뜨지 않는다. dev만 `None`으로 둬 `http://localhost:3000`에서도 쿠키가 실리게 한다 |
| `app.season-year` (`APP_SEASON_YEAR`) | `2026` | 시즌 연도. 그해 12월 25일 0시(KST)에 마감한다 |
| `app.origin-lat`, `app.origin-lon` (`SANTA_ORIGIN_LAT`, `SANTA_ORIGIN_LON`) | 여의도 좌표 | 산타 출발 좌표. 응답에 내보내지 않는다 |
| `santacut.ai.poll-delay-ms` | `1000` | 분석 작업자가 다음 작업을 찾기 전에 쉬는 시간 |
| `santacut.upload.poll-delay-ms` | `1000` | 원본 파일 검증 작업자가 다음 원본을 찾기 전에 쉬는 시간 |
| `santacut.analysis.reuse-same-digest` (`ANALYSIS_REUSE_SAME_DIGEST`) | `false` | 같은 참가자가 같은 채점 입력으로 다시 내면 AI 없이 지난 결과를 옮겨 적을지. 기본은 꺼서 다시 올릴 때마다 채점·팩폭 작가·장문 보고서를 새로 부르고, 그만큼 비용이 든다 |
| `santacut.ai.roast.report-enabled` (`RECAP_REPORT_ENABLED`) | `false` | 리캡 장문 보고서 호출을 부를지. 2026-12-14 오너 결정으로 기본을 껐다. 꺼져 있으면 카드 덱만 쓰고 새 평가의 리캡은 `report: null`, `report_pending: false`다. 되살리려면 `true`를 넣고 앱을 다시 띄운다. 아래 `report-*` 키는 켰을 때만 쓴다 |
| `santacut.ai.roast.thinking-level` (`ROAST_THINKING_LEVEL`) | `LOW` | 카드 작가 호출의 생각 수준. 2026-12-15 오너 결정(속도 우선)으로 `MEDIUM`에서 내렸다. 운영 실측 `MEDIUM` 작가 호출은 17~35초였다. 2026-12-08의 품질 설정으로 되돌리려면 `MEDIUM`을 넣고 앱을 다시 띄운다 |
| `santacut.ai.roast.editor-enabled` (`ROAST_EDITOR_ENABLED`) | `false` | 작가 뒤 편집 호출을 부를지. 2026-12-15에 기본을 껐다(운영 실측 편집 9~14초). 켤 때는 `ROAST_MAX_REWRITES=2`도 함께 넣어야 편집 뒤 고쳐 쓰기 몫이 남는다 |
| `santacut.ai.roast.max-rewrites` (`ROAST_MAX_REWRITES`) | `1` | 작가 첫 호출 뒤 더 부르는 최대 횟수(0~2). 기본 1이면 작가와 고쳐 쓰기 한 번이라 카드 단계를 15초 안팎으로 본다. 빈 착한 짓·나쁜 짓 자리는 서버 카드가 채운다 |
| `santacut.ai.roast.report-thinking-level` (`ROAST_REPORT_THINKING_LEVEL`) | `LOW` | 장문 보고서 절 호출의 생각 수준. 2026-12-10(#226)에 `MEDIUM`에서 내렸다. 절 하나가 20~25초에서 3~6초로 줄 것으로 본다. 글이 눈에 띄게 나빠지면 `MEDIUM`을 넣고 앱을 다시 띄운다 |
| `santacut.ai.roast.report-polish-only-when-trimmed` (`RECAP_REPORT_POLISH_ONLY_WHEN_TRIMMED`) | `true` | 검증이 문장을 뺀 절만 윤문한다. `false`면 예전처럼 모든 절을 윤문한다(절마다 3~4초 더 걸린다) |
| `santacut.ai.roast.report-polish-timeout` (`RECAP_REPORT_POLISH_TIMEOUT`) | `8s` | 윤문을 기다리는 최대 시간. 넘으면 원본을 쓴다. 넣지 않아도 된다 |
| `santacut.ai.worker.concurrency` (`ANALYSIS_WORKER_CONCURRENCY`) | `3` | 동시에 채점하는 분석 작업 수. 작업 하나가 Gemini를 보통 3번 동시에 부르므로 동시 호출은 이 값의 3~6배다 |
| `spring.ai.google.genai.api-key` (`GEMINI_API_KEY`) | 없음 | Gemini Developer API 키. 없으면 앱이 뜨지 않는다 |
| `spring.ai.google.genai.chat.model` (`GEMINI_MODEL`) | `gemini-3.5-flash-lite` | 채점 모델. 비우면 AI 분석을 끈다 |
| `santacut.prompt-admin.enabled` (`PROMPT_ADMIN_ENABLED`) | `false` | dev 전용 프롬프트 관리 API(`/v1/admin/prompts`). dev의 `app.env`에만 `true`를 둔다. 운영은 두지 않아 404다 |
| `santacut.prompt-admin.token` (`PROMPT_ADMIN_TOKEN`) | 없음 | 관리 API 토큰. 요청은 `X-Admin-Token` 헤더에 이 값을 싣고, 앱은 시간 차이가 나지 않게 비교한다. 없거나 틀리면 `401`이다. 비어 있으면 `PROMPT_ADMIN_ENABLED=true`여도 API가 뜨지 않는다(`404`). dev `app.env`(KMS 암호화)에만 둔다. 예: `openssl rand -hex 32` |
| `springdoc.api-docs.enabled`, `springdoc.swagger-ui.enabled` (`SWAGGER_ENABLED`) | `true`(운영 프로필 `false`) | OpenAPI 명세(`/v3/api-docs`)와 Swagger UI. dev와 운영 모두 운영 프로필로 뜨므로 dev `app.env`에만 `SWAGGER_ENABLED=true`를 두고, 운영은 두지 않아 `404`다 |
| `santacut.rate-limit.enabled` (`CLIENT_RATE_LIMIT_ENABLED`) | `false` | IP별 참가 등록·분석 제출 한도의 비상 스위치. 같은 와이파이·CGNAT·Vercel 뒤의 사용자를 IP로 막지 않도록 기본으로 끈다. 비용 상한은 AI 비용 가드가 맡는다. 꺼져 있으면 아래 `rate-limit`·`client-ip` 값은 쓰이지 않는다 |
| `santacut.rate-limit.registrations-per-client`, `registration-window` | `60`, `1h` | 한도를 켰을 때 클라이언트 IP 하나가 창 동안 만들 수 있는 참가자 수. 넘으면 `429 CLIENT_RATE_LIMITED`와 `retry_at`. 이동통신사 CGNAT·공용 와이파이를 생각해 넉넉히 둔다 |
| `santacut.rate-limit.submissions-per-client`, `submission-window` | `100`, `24h` | 비상시에 IP 한도를 켰을 때 클라이언트 IP 하나가 창 동안 낼 수 있는 분석 제출 수(JSON·원본 파일 합산). 기본은 꺼져 있다. 비용 상한은 AI 비용 가드가 맡는다 |
| `santacut.client-ip.proxy-secrets` (`PROXY_SHARED_SECRET`) | 없음 | 선택. 없어도 막히는 것은 없다. 프론트엔드(Vercel)가 `X-SantaCut-Proxy-Key`로 보내는 공유 비밀. 바꾸는 동안은 쉼표로 `새값,옛값`을 둔다. 값마다 32자 이상이어야 하고, 아니면 앱이 뜨지 않는다. 로그에 남기지 않는다. `app.env`(KMS 암호화)에만 둔다. 예: `openssl rand -hex 32` |
| `santacut.client-ip.enforce` (`CLIENT_IP_ENFORCE`) | `true` | 비밀이 있을 때 맞는 요청의 `X-Real-IP`만 믿는다. `false`면 보고 전용(맞음·틀림·없음을 세어 로그만 남기고 헤더는 믿는다). 프론트 배포를 확인하는 동안만 `false`로 둔다 |
| `santacut.client-ip.trust-without-secret` (`CLIENT_IP_TRANSITION`) | `false`(운영 프로필 `true`) | 비밀이 없을 때 `X-Real-IP`를 확인 없이 믿는다(전환 모드). 비상 스위치를 켰을 때 방문자가 Vercel 주소 하나로 묶이지 않게 해 주는 값이다. 비밀을 넣으면 쓰이지 않는다 |
| `santacut.upload-intake.max-concurrent-uploads`, `retry-after` | `2`, `10s` | 동시에 메모리로 읽어 저장하는 원본 파일 수. 넘으면 기다리지 않고 `503 UPLOAD_BUSY`와 `Retry-After` |
| `santacut.request-body.max-size` | `2MB` | 파일 업로드가 아닌 요청 본문 상한. 넘으면 `413 REQUEST_TOO_LARGE` |
| `santacut.ai.budget.daily-usd` (`AI_BUDGET_DAILY_USD`) | `0`(끔) | 앱 안의 AI 비용 가드 하루 한도(달러). 0이면 하루 한도가 없다. Gemini를 선불 크레딧으로 쓰므로 기본으로 끈다 |
| `santacut.ai.budget.monthly-usd` (`AI_BUDGET_MONTHLY_USD`) | `15` | 앱 안의 AI 비용 가드 한 달 한도(달러). 호출 전 어림 비용을 더해 넘을 것 같아도 부르지 않는다. 넣지 않아도 된다 |

- 단가(입력·출력 100만 토큰당 0.3·2.5달러), 멈춤 시간(15분), 연속 실패 기준(3번)은 `application.yml`의 `santacut.ai.budget`에 있다.
- 출력 토큰 상한(`max-output-tokens`)은 250이고 `application.yml`에 있다. 3.5 Flash-Lite는 생각을 끌 수 없어 `thinking-level: MINIMAL`로 둔다. 생각 토큰은 출력 단가로 청구되고 이 상한을 함께 쓴다. `thinking-budget`을 넣으면 Gemini가 요청을 거절하므로 두지 않는다.
- Gemini 호출 하나의 시간 상한은 60초이고 SDK 재시도는 하지 않는다. `GeminiClientConfiguration`에 있다.
- 선불 크레딧이 떨어지면 Gemini가 `429 RESOURCE_EXHAUSTED`로 막는다. 작업은 실패하지 않고 `QUEUED`에 남으며 작업자는 15분씩 멈췄다 다시 시도한다. AI Studio에서 크레딧을 채우면 이어서 처리한다.

IP 한도는 기본으로 꺼져 있다. 켜면 앱 메모리에서 센다. 앱이 하나뿐이라 충분하지만 앱이 다시 뜨면 처음부터 센다. IP는 운영 프로필에서 Tomcat이 믿는 프록시(Caddy)가 붙인 `X-Forwarded-For`로 바꾼 값이다. Caddy는 밖에서 온 `X-Forwarded-For`를 믿지 않고 실제 접속 IP로 덮어쓰므로 클라이언트가 IP를 꾸밀 수 없다. 통신사 NAT처럼 여러 사람이 IP 하나를 함께 쓰면 한도에 먼저 닿을 수 있으니, 문의가 오면 한도를 올리거나 스위치를 다시 끈다. 사람인지 확인(Turnstile 같은 캡차)은 후속 과제다.

`poll-delay-ms` 두 키는 Compose에 넣지 않았다. 바꿀 때는 `SANTACUT_AI_POLL_DELAY_MS`, `SANTACUT_UPLOAD_POLL_DELAY_MS` 환경 변수(Spring 완화 바인딩)를 앱 서비스에 더한다.

### 클라이언트 IP 프록시 비밀 적용 순서

> **선택 사항이라 지금은 하지 않아도 된다.** IP별 한도가 기본으로 꺼져 있어서(2026-12-02 오너 결정) 비밀이 없어도 막히거나 느려지는 곳은 없고, 출시 전 기한도 없다. 비상 스위치(`CLIENT_RATE_LIMIT_ENABLED=true`)를 오래 켜 두면서 방문자 주소 위조까지 막고 싶을 때만 아래 순서를 따른다.

브라우저 요청은 Vercel을 거쳐 오므로 한도를 켜면 Vercel이 넣은 `X-Real-IP`로 센다. 모드별 동작은 [백엔드 README](../README.md#클라이언트-ip와-ip별-한도)에 있다. 비밀은 dev와 운영에 따로 만든다. 백엔드를 강제 모드로 먼저 바꾸면 프론트가 비밀을 보내기 전까지 모든 요청이 Vercel 주소로 묶여 다시 막히므로 순서를 지킨다.

1. **한도 켜기**: `app.env`에 `CLIENT_RATE_LIMIT_ENABLED=true`를 넣고 앱을 다시 띄운다. 운영 프로필은 `CLIENT_IP_TRANSITION` 기본값이 `true`라 `TRANSITION`으로 뜨고, 앱 로그에 `클라이언트 IP 모드 TRANSITION` WARN이 한 번 찍힌다. 이때부터 방문자 주소로 센다.
2. **Vercel 비밀**: `openssl rand -hex 32`로 비밀을 만들어 Vercel 프로젝트 환경 변수 `PROXY_SHARED_SECRET`에 넣는다(해당 환경, 서버 전용, `NEXT_PUBLIC_` 아님).
3. **프론트 배포**: 비밀 헤더 작업([프론트엔드 TODO](../../docs/frontend-todo.md) P2, 선택)을 배포한다. 이제 Vercel이 `X-SantaCut-Proxy-Key`를 붙인다.
4. **보고 전용**: 같은 값을 인프라 레포 `scripts/put-secrets.sh`로 `app.env`에 `PROXY_SHARED_SECRET=...`, `CLIENT_IP_ENFORCE=false`로 올리고 앱을 다시 띄운다(재배포 또는 서버 재부팅으로 `app.env`를 다시 받는다). 로그에 `클라이언트 IP 모드 REPORT_ONLY`가 찍힌다.
5. **로그 확인**: 화면에서 참가 등록을 몇 번 해 본 뒤 `docker compose logs app | grep '클라이언트 IP'`로 본다. `X-SantaCut-Proxy-Key가 맞는 요청 N건(최근 peer=<가린 Vercel 주소>)` INFO가 나오고, Vercel 주소에서 온 `틀린 요청`·`없는 요청` WARN이 없어야 한다. Vercel 주소에서 `없는 요청`이 나오면 프론트 헤더가 빠졌고, `틀린 요청`이 나오면 두 비밀 값이 다르다. 고칠 때까지 강제하지 않는다.
6. **강제 모드**: `app.env`에서 `CLIENT_IP_ENFORCE=false` 줄을 지우고(기본값 `true`) 앱을 다시 띄운다. 로그에 `클라이언트 IP 모드 ENFORCE` INFO가 찍힌다.
7. **Vercel을 거친 위조 확인**: 방문자가 보낸 `X-Real-IP`를 Vercel이 덮어써서 새 칸이 생기지 않는지 본다. 같은 PC에서 `X-Real-IP`를 매번 바꿔 dev 화면 주소로 한도보다 한 번 더 등록한다. 마지막 한 번이 `429`면 된다. 한도만큼 dev 참가자가 생기므로, 확인하는 동안 dev `app.env`에 `SANTACUT_RATE_LIMIT_REGISTRATIONS_PER_CLIENT=3`을 잠시 둬도 된다.

   ```bash
   limit=60   # 한도를 낮췄으면 그 값
   for i in $(seq 1 $((limit + 1))); do
     jar=$(mktemp)
     csrf=$(curl -s -c "$jar" -b "$jar" https://dev.santacut.me/v1/csrf)
     curl -s -o /dev/null -w '%{http_code}\n' -c "$jar" -b "$jar" -X POST https://dev.santacut.me/v1/participants \
       -H 'Content-Type: application/json' \
       -H "$(echo "$csrf" | jq -r .headerName): $(echo "$csrf" | jq -r .token)" \
       -H "X-Real-IP: 198.51.100.$i" \
       -d "{\"nickname\":\"iptest$i$RANDOM\",\"regionCode\":\"KR-11-110\"}"
     rm -f "$jar"
   done | sort | uniq -c   # 기대: 201이 limit번, 429가 1번
   ```

   모두 `201`이면 Vercel이 위조한 `X-Real-IP`를 그대로 넘긴 것이다. 그러면 강제 모드라도 프론트를 거쳐 주소를 속일 수 있으니 바로 알린다. 원본을 바로 부르는 경로(`https://api-dev.santacut.me/v1/participants`에 위조한 `X-Real-IP`, 비밀 없음)도 같은 방법으로 보고, 마지막이 `429`인지와 로그에 `없는 요청` WARN이 남는지 확인한다. 확인이 끝나면 한도를 낮춘 줄을 지운다.

**비밀 바꾸기**(겹쳐 두기): ① `app.env`에 `PROXY_SHARED_SECRET=새값,옛값`을 넣고 앱을 다시 띄운다. ② Vercel 값을 새 값으로 바꾸고 다시 배포한다. ③ 5단계처럼 `맞는 요청`만 나오는지 본 뒤 `app.env`를 `PROXY_SHARED_SECRET=새값`으로 줄이고 다시 띄운다. 전환 모드로 내리지 않으므로 그 사이에도 주소를 속일 수 없다.

### 분석 처리량

2026-11-17에 dev(1GB, 2vCPU)에서 동시 5·15·30명이 짧은 대화(89줄)를 한꺼번에 올리게 했다. 참가자는 사람마다 따로 등록하고 끝나면 지웠다. 결과까지 걸린 시간은 업로드부터 `SUCCEEDED`를 확인할 때까지다(1초 간격 폴링).

| 동시 업로드 | 변경 전(작업자 1개) p50 / p95 | 변경 후(동시 3개) p50 / p95 / 최대 |
| --- | --- | --- |
| 5명 | 12~19초 / 22~28초 | 7.5초 / 9.6초 / 9.6초 |
| 15명 | 34초 / 59초 | 11.5초 / 16.2초 / 18.6초 |
| 30명 | 앱이 Metaspace OOM으로 다시 떠 측정 실패 | 17.3초 / 33.3초 / 33.4초 |

- 변경 후 시험에서는 오류가 없었고 Gemini 429와 작업자 멈춤도 없었다. 업로드 응답은 p95 0.8초 안이다. 앱 CPU는 평균 25%, 순간 최대 111%였다.
- 작업 하나의 Gemini 호출은 1~2초다. 변경 전에는 작업이 끝날 때마다 3초를 쉬고, 같은 스레드에서 원본 검증도 번갈아 해 작업당 약 4.2초가 걸렸다(시간당 약 850건).
- 지금은 채점 스레드 3개가 쉬지 않고 이어서 채점한다. 30명이 몰려도 33초 안에 끝나 시간당 약 3,200건을 처리한다. 이때 병목은 원본 파일 검증 작업자다(한 번에 하나, 1초 간격). 이벤트 제출(`POST /v1/analyses`)은 검증을 거치지 않는다.
- 시간당 300건(12초에 1건)이면 대기열이 거의 쌓이지 않는다. 결과까지는 5~10초다. 검증 대기 1초, 작업자 폴링 3초, 채점 2초 안팎을 더한 값이다(2026-11-20 전 기록, 지금 폴링은 1초다).
- 동시 작업 수를 더 올리기 전에 Gemini 요청 한도(429)와 순위 재계산 시간을 본다. 순위 재계산은 작업마다 하나뿐인 DB 커넥션을 쥐고 줄을 선다. 참가자가 많아지면 이 부분이 먼저 느려진다.

### 업로드 크기 제한

원본 파일은 20MB까지 받는다. 앞단과 앱이 함께 막는다. 원본 파일 업로드(`/v1/analyses/files`)가 아닌 요청 본문은 2MB까지만 받는다.

| 위치 | 설정 | 값 |
| --- | --- | --- |
| `ci-cd/deploy/Caddyfile` | `request_body @upload max_size` | 21MB |
| `ci-cd/deploy/Caddyfile` | `request_body @notUpload max_size` | 2MB |
| `application.yml` | `santacut.request-body.max-size`(multipart가 아닌 요청의 Content-Length) | 2MB |
| `application.yml` | `spring.servlet.multipart.max-file-size` / `max-request-size` | 20MB / 21MB |
| `application.yml` | `server.tomcat.max-swallow-size` | 21MB |

Caddy 한도는 multipart 경계와 다른 파트를 감안해 파일 한도보다 1MB 크다. Tomcat `max-swallow-size`는 업로드를 거절한 뒤에도 남은 본문을 읽어, 연결을 끊지 않고 `413 FILE_TOO_LARGE` JSON을 보내게 한다. Caddy가 먼저 막으면 `code` 없는 `413`이 간다. 한도를 바꿀 때는 세 곳을 함께 바꾼다.

256MB 힙을 지키려고 원본 파일 접수는 이 순서로 한다. 시즌·참가자·같은 `Idempotency-Key`의 기존 작업·선택적 IP 한도를 먼저 보고, 통과한 요청만 파일 내용을 메모리로 한 번 읽는다. 요청 해시는 내용을 이어 붙이지 않고 해시에 바로 흘려 넣으며, 저장할 때도 복사하지 않는다. 내용을 읽고 저장하는 일은 동시에 2개(`santacut.upload-intake.max-concurrent-uploads`)까지만 하고, 넘으면 `503 UPLOAD_BUSY`로 바로 돌려보낸다. 업로드 원본은 `analysis_uploads` 테이블에 잠깐 머물다 검증이 끝나면 지워지므로 별도 볼륨은 필요 없다.

### 지역 시드

지역 데이터는 앱이 뜰 때마다 들어간다. Hibernate가 엔티티대로 테이블을 만든 뒤 `spring.sql.init.data-locations: classpath:seed.sql,classpath:regions.sql,classpath:prompts.sql`이 차례로 돈다. `seed.sql`은 유일 인덱스와 순위 계산 요청 행, 서울 26행을 넣는다. `regions.sql`은 나머지 시·도와 시·군·구를 넣고(모두 271개), `prompts.sql`은 채점 프롬프트(`score`) 판을 넣는다. 모두 `IF NOT EXISTS`나 `INSERT OR IGNORE`라 기존 DB에는 새 지역만 들어가고, 이미 있는 프롬프트 판은 건드리지 않는다. `regions.parent_code`는 앱 시작 때 `RegionFacade`가 채운다. 별도 마이그레이션 단계는 없다. 이미 있는 지역의 이름·좌표를 바꾸려면 시드만으로는 안 되고 DB를 직접 고쳐야 한다.

## SQLite 백업과 복구

`backend/ci-cd/scripts/backup.sh`가 한 시간마다 돈다(cron 설치는 인프라 레포 7절).

1. 실행 중인 앱 컨테이너에서 `sqlite3 .backup`으로 일관된 복사본을 뜬다. 복사본은 데이터 볼륨의 `/app/data/backup-tmp/`에 뜨고, 서버로 옮긴 뒤 바로 지운다. 컨테이너 `/tmp`는 64MB tmpfs라 DB가 60MB를 넘으면 `.backup`이 실패해 배포까지 막혔기 때문이다. 그래서 볼륨에는 DB 크기만큼 빈 공간이 더 있어야 한다.
2. 서버에서 `PRAGMA integrity_check`로 확인하고 `/opt/santacut/backups/santacut-<시각>.sqlite`(600)로 둔다.
3. rclone으로 `$BACKUP_REMOTE/santacut-<시각>.sqlite`(버킷의 `backups/sqlite/`)에 올린다. 암호화는 S3가 환경 KMS 키로 한다.
4. 올린 파일을 내려받아 바이트 단위로 대조한다(`rclone check --download`). 이게 통과해야 성공이다.
5. 서버의 로컬 복사본은 2일만 남긴다.

`VACUUM`은 자동으로 돌리지 않는다. DB 크기만큼 공간을 더 쓰고 도는 동안 쓰기를 모두 막아, 연결이 하나뿐인 앱이 그동안 멈추기 때문이다. 순위 스냅숏은 계산할 때마다 지우고 다시 쓰므로 빈 페이지는 SQLite가 다시 쓴다. 파일이 지나치게 커졌으면 점검 시간에 앱을 멈추고 `sqlite3 santacut.db 'VACUUM;'`을 한 번 돌린다.

`/opt/santacut/backup.env`(600)에 `BACKUP_REMOTE`를 둔다. 예시는 `backend/ci-cd/deploy/backup.env.example`이다. 비밀값은 없다.

- 버킷 정책이 SSE-KMS와 환경 키 ARN을 둘 다 요구한다. 그래서 remote에 `server_side_encryption='aws:kms'`, `sse_kms_key_id='<키 ARN>'`이 꼭 있어야 한다.
- `upload_cutoff=5G`로 멀티파트 업로드를 피한다.
- 앱 사용자는 `backups/*`에만 쓸 수 있다.

age 암호화는 뺐다. 2026-11 전에 age로 만든 `sqlite/*.age` 백업만 PC에서 `age -d -i <개인키 파일>`로 푼다.

복구는 인프라 레포 `docs/operations.md` 9절 "S3 백업에서 SQLite 복원"을 그대로 따른다. 2026-11-17 dev에서 그 절차로 리허설했다(앱 중단 37초, 전체 56초, 복원 전후 지문 일치). 리허설에서 드러나 그 문서에 반영한 점은 다음과 같다.

- 서버에서 `docker compose`를 직접 부를 때는 `APP_IMAGE=$(cat /opt/santacut/current-image)`를 먼저 export한다. `compose.yml`이 이 값을 요구해서, 없으면 `stop`부터 보간 오류로 실패한다.
- 운영 볼륨에 바로 덮어쓰지 않는다. 내려받은 파일의 `PRAGMA integrity_check`가 `ok`인지부터 본다.
- 앱과 Caddy를 함께 멈춘다. 다시 띄울 때는 앱이 healthy가 된 뒤 Caddy를 띄운다.
- 바꾸기 전 DB는 `/opt/santacut/backups/pre-restore-<시각>.sqlite`(600)로 남긴다. 볼륨의 새 DB는 UID 10001 소유, 600으로 둔다.
- 오래된 백업은 운영 DB가 아니라 임시 디렉터리에 받아 점검한다. 3시간 전 객체와 가장 오래된 객체 모두 KMS로 풀렸고 `ok`였다.

### 스키마와 외래 키 확인

`schema.sql`은 없다. 테이블은 엔티티가 정하고 `ddl-auto: update`가 만든다([컨벤션 §12](backend-conventions.md#12-jpa-엔티티와-스키마)). 예전에 `schema.sql`로 만든 dev·운영 DB는 외래 키, CHECK, 유일 제약을 그대로 가지고 있다. `ddl-auto: update`는 이미 있는 제약을 지우거나 바꾸지 않고, `seed.sql`의 유일 인덱스도 `IF NOT EXISTS`라 같은 이름이 있으면 건너뛴다. 그래서 기존 DB는 손대지 않고 그대로 쓴다.

앱은 뜰 때 참가자 삭제가 기대는 외래 키 12개(`ON DELETE CASCADE` 11개와 `analysis_jobs.assessment_id`의 `SET NULL`)가 있는지 `PRAGMA foreign_key_list`로 확인한다. 하나라도 없으면 `DB에 외래 키 삭제 규칙이 없어 앱을 띄우지 않는다`로 시작하는 로그에 없는 규칙을 적고 뜨지 않는다. 그대로 띄우면 참가자를 지워도 행이 남기 때문이다. 배포 뒤 직접 확인할 때는 다음을 돌린다.

```bash
DB=/var/lib/docker/volumes/santacut_santacut_data/_data/santacut.db
sudo sqlite3 -readonly "$DB" "SELECT m.name, f.\"from\", f.\"table\", f.on_delete FROM sqlite_master m JOIN pragma_foreign_key_list(m.name) f WHERE m.type = 'table'"
sudo sqlite3 -readonly "$DB" "SELECT name, sql FROM sqlite_master WHERE type = 'index' AND sql LIKE 'CREATE UNIQUE%'"
```

dev DB가 이 확인에 걸리거나 스키마를 처음부터 다시 만들어야 하면 DB를 지우지 말고 옮겨 둔 뒤 새로 만든다. `APP_IMAGE=$(cat /opt/santacut/current-image)`를 export하고 앱과 Caddy를 멈춘다. 데이터 볼륨의 `santacut.db`를 `/opt/santacut/backups/pre-recreate-<시각>.sqlite`(600)로 옮기고 앱을 띄우면, 빈 DB에 Hibernate가 테이블을 만들고 시드가 돈다. 참가자 데이터는 새 DB로 넘어가지 않으므로 운영 DB에는 이 방법을 쓰지 않는다.

`ddl-auto: update`는 스키마를 자동으로 되돌리지 않는다. 컬럼 삭제·변경이 든 릴리스는 이전 앱 이미지만으로 롤백된다고 가정하지 않는다. 배포 전 백업은 `deploy.sh`가 두 번째 배포부터 자동으로 뜬다.

## 데이터 삭제와 백업의 차이

`backup.sh`는 SQLite 전체를 복사한다. 처리 중인 `analysis_uploads` 원본과 `analysis_jobs.payload`를 제외하는 필터는 없다. 따라서 라이브 DB에서 검증·채점 후 데이터를 지워도 이미 생성한 백업에는 해당 데이터가 남을 수 있다. 위의 로컬 2일·원격 최대 21일 보존 설명과 함께 해석해야 한다. 사용자에게 원문 삭제 시점을 고지할 때 백업까지 즉시 삭제된다고 안내하지 않는다. 복원 시 삭제된 참가자·만료 원본을 재적용하는 구체적 절차는 후속 운영 정책으로 확정해야 한다.

## 아직 운영 전에 필요한 것

- 카카오톡·인스타그램 실제 내보내기 샘플로 원본 파서 검증(지금 파서는 공개 예시로 만들었다)
