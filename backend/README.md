<p align="center">
  <img src="docs/images/banner.svg" alt="SantaCut Backend: 대화 기록으로 산타 순위를 매기는 시즌 API. 12/25 시즌 마감까지 D-38(2026-11-17 기준)" width="100%">
</p>

<p align="center">
  <b>대화 기록으로 산타 순위를 매기는 API.</b><br>
  원본을 받아 AI가 채점하고, 순위와 선물 도착 시각은 서버가 계산한다.
</p>

<p align="center">
  <img alt="Kotlin 2.3.21" src="https://img.shields.io/badge/Kotlin-2.3.21-134236?logo=kotlin&logoColor=white">
  <img alt="Spring Boot 4.1.2" src="https://img.shields.io/badge/Spring%20Boot-4.1.2-B5123E?logo=springboot&logoColor=white">
  <img alt="Java 25" src="https://img.shields.io/badge/Java-25-12263F">
  <img alt="SQLite" src="https://img.shields.io/badge/SQLite-3.51.1-0C1B2E?logo=sqlite&logoColor=white">
  <img alt="Google Gemini" src="https://img.shields.io/badge/Google%20Gemini-3.5%20Flash--Lite-1E3A5C">
  <img alt="시즌 마감 2026-12-25" src="https://img.shields.io/badge/season-2026--12--25-8A6410">
</p>

인프라는 [`santacut-infra`](https://github.com/yooni9ue/santacut-infra)에 있다.

| 환경 | API | 화면(Vercel) | 상태 |
| --- | --- | --- | --- |
| dev | `https://api-dev.santacut.me` | `https://dev.santacut.me` | `develop`이 자동 배포된다 |
| 운영 | `https://api.santacut.me` | `https://santacut.me`, `https://www.santacut.me` | 아직 켜지 않았다 |

Swagger는 [`api-dev.santacut.me/swagger-ui.html`](https://api-dev.santacut.me/swagger-ui.html)에서 본다.

<p align="center"><img src="docs/images/divider-snow.svg" alt="" width="100%"></p>

## 문서 기준

현재 API 계약은 DTO·OpenAPI, 런타임 기본값은 `application.yml`, 배포는 워크플로·Compose를 기준으로 확인한다. 아래 그림의 시험 수·성능·비용·시즌 카운트다운은 작성 시점 기록이며 실시간 지표가 아니다. 그림에 남은 폴링 대안도 과거 설명으로, 현재 프론트는 SSE와 수동 재연결을 사용한다. 문서와 코드의 미완료 연결은 [전체 점검 기록](../docs/development/implementation-audit.md)을 참고한다. 그림(`stats.svg`, `api.svg`, `erd.svg` 등)은 2026-11-17 기록이라 그 뒤에 더한 `GET /v1/me/dossier`·`GET /v1/me/recap`(지금 엔드포인트 20개, dev 전용 3개 별도), `dossiers`·`roasts` 테이블(지금 15개), 「팩폭 산타」 작가 호출(`gemini-3.5-flash`)이 빠져 있다. 2026-11-20부터 분석 작업자는 1초마다 돌고 순위는 작업 성공 직후 다시 계산한다. 그림의 3초·30초는 그 전 값이다. 지금 기준은 아래 글과 표다.

## 한눈에 보기

<p align="center"><img src="docs/images/stats.svg" alt="핵심 숫자: HTTP 엔드포인트 18개(dev 전용 3개 별도), SQLite 테이블 13개, 자동 테스트 575개, 오류 코드 39개, 지역 271개, 참가자당 24시간 3회 제출(AI 비용은 앱 안의 토큰 가드가 막음). 검증 작업자 1초, 분석 작업자 3초, 작업 임대 9분, 대기 작업 만료 24시간. 설계 선택 6가지." width="100%"></p>

## 할 수 있는 일

- 닉네임으로 참가한다. 세션은 HttpOnly 쿠키다.
- 지역은 두 단계로 고른다. 시·도 16개, 시·군·구 255개.
- 카카오톡 TXT나 인스타그램 JSON 원본을 그대로 올린다. 20MB, 100만 줄(인스타그램은 메시지 객체 100만 개)까지 받는다.
- 서버가 원본을 파싱해 참여자 이름을 `나`·`상대`로 바꾼 두 화자 대화로 정규화하고, 대화 전체를 Gemini에 보낸다. 점수는 본인 말만 매긴다.
- 상대 말이 담긴 대화 내용은 작업이 끝나면(성공·실패 모두) 지운다. 원본 파일은 검증이 끝나면 바로 지운다.
- AI가 네 항목(공감 30%, 응원 25%, 존중 25%, 협력 20%)을 채점한다. 순위와 선물 도착 시각은 서버가 계산한다.
- 결과는 「2026 산타 조서」로도 본다. 본인 메시지에서 센 숫자(입버릇, ㅋ 밀도, 시간대, 답장 간격 등)만 저장하고, 조회할 때 템플릿으로 장면(한마디, 입버릇 장부, 극값 3장, 3막, 칭호·죄목·공로, 판결)을 만든다(`GET /v1/me/dossier`, [설계 §14.17](docs/backend-design.md)).
- 결과는 「팩폭 산타」 리캡 카드 덱으로도 본다. 채점이 끝나면 AI 작가(기본 `gemini-3.5-flash`)가 칭호, 판결, 말버릇 놀림과 뒤집기, 산타 쪽지, 세 막 줄거리를 쓰고 서버가 검증해 `roasts`에 저장한다. 숫자는 모두 서버가 정하고 문장에는 숫자를 넣지 않는다. 선물 판정은 총점 65점 컷이고 재심은 없다(`GET /v1/me/recap`, [팩폭 산타 작가](#팩폭-산타-작가)).
- 결과에는 크리스마스 유형 10종, 배지, 본인 한마디(`quote`), 항목 막대 4개, 가장 약한 항목, 상위 %, 같은 유형 비율이 함께 나온다.
- 진행 상태 SSE와 단건 조회 API를 제공한다. 현재 프론트는 SSE 연결 종료 시 수동 재연결하며 폴링하지 않는다. 최근 작업 조회 API는 있지만 프론트 새로고침 복귀 동선은 보완이 필요하다.
- 순위표는 공개다. 50줄씩 cursor로 넘기고, 동점은 `공동 N위`로 보인다. 남에게는 도착 날짜(`eta_date`)만 보이고, 정확한 도착 시각은 본인 결과에만 있다.
- 공유 링크는 그 순간의 결과를 1200×630 카드와 HTML로 고정한다. 한마디는 본인이 고를 때만(`include_quote`) 싣고, 다시 공유하면 같은 링크에서 넣고 뺄 수 있다. 상대 말은 싣지 않는다. 취소한 링크는 안내 페이지로 바뀐다.
- 시즌 마감 전에는 지역을 24시간 2번, 시즌 5번까지 바꿀 수 있다. 내 데이터는 언제든 지운다.

## 시즌 일정

산타컷은 크리스마스 시즌에만 연다. 2026-11-17 기준으로 마감까지 D-38이다.

| 시각(KST) | 일어나는 일 |
| --- | --- |
| 지금 ~ 2026-12-25 0시 | 참가, 분석, 지역 변경을 받는다. 순위는 미리보기(`PREVIEW`)다 |
| 2026-12-25 0시 | 시즌 마감. 순위와 배송 계획이 확정(`FINAL`)되고, 새 분석과 지역 변경은 `409 SEASON_FROZEN`이다 |
| 12/25부터 매일 0~6시 | 산타가 순위대로 배송한다. 시속 100km, 한 명에 180초. 6시까지 못 끝내면 다음 날 0시에 잇는다 |
| 2026-12-31 6시 | 배송 마감. 참가자가 많아도 모든 도착이 이 안에 든다([순위와 도착 시각](#순위와-도착-시각)) |

시즌 연도는 `app.season-year`(기본 `2026`)로 정한다.

## 아키텍처

<p align="center"><img src="docs/images/architecture.svg" alt="요청 흐름: 클라이언트가 HTTPS(Caddy, Let's Encrypt 인증서, HSTS)를 거쳐 Lightsail micro_3_0(1GB) 위 Spring Boot 앱의 4계층으로 들어간다. application은 흐름만 쓰는 facade와 실행 기법을 맡는 runner로 나뉜다. 진행 상황은 SSE 스트림이나 폴링으로 받는다. 작업자 셋이 원본 검증(1초), AI 채점(3초, 동시 3개), 순위 모아 계산(30초)을 하고, SQLite에 저장하고, Gemini 3.5 Flash-Lite를 부른다. SQLite는 매시 KMS로 암호화한 S3로 백업한다" width="100%"></p>

- 분석은 큐에 넣는다. 화면은 SSE(`/v1/analyses/{id}/events`)로 상태를 받는다. GET은 초기 확인·복구용이며 주기적인 브라우저 폴링은 하지 않는다.
- 작업자는 셋이다. 원본 검증과 AI 채점은 1초 간격으로 돌고, 채점은 작업 3개를 동시에 한다(`ANALYSIS_WORKER_CONCURRENCY`). 순위는 작업이 성공해 커밋되면 1초 기다려 그 사이 요청을 모아 바로 계산한다. 다만 지난 계산이 끝난 뒤 5초 안에는 다시 계산하지 않는다. 30초마다 도는 예약 작업이 놓친 요청을 처리한다.
- AI 채점은 Spring AI와 Google Gemini 3.5 Flash-Lite(Gemini Developer API)다. 채점 뒤 「팩폭 산타」 작가는 따로 설정한 모델(기본 `gemini-3.5-flash`)을 부른다.
- 채점 프롬프트(`score`)와 작가 프롬프트(`roast`)는 DB(`prompts`)에 판으로 쌓인다. AI를 부를 때마다 최신 판을 읽는다.
- 같은 입력을 다시 내면 AI를 부르지 않고 지난 결과를 쓴다.
- 입구에서 먼저 거른다. 원본 접수는 서버 전체에서 동시에 2개까지다(넘으면 `503 UPLOAD_BUSY`). 같은 클라이언트 IP는 참가 등록 1시간 60회, 분석 제출 24시간 100회까지다(넘으면 `429 CLIENT_RATE_LIMITED`, [클라이언트 IP와 IP별 한도](#클라이언트-ip와-ip별-한도)). 파일이 아닌 요청 본문은 2MB까지 받는다.
- 운영 프로필은 `SESSION_SECURE=true`가 아니면 뜨지 않고 Swagger를 끈다. HTTPS에서는 CSRF 쿠키 이름이 `__Host-XSRF-TOKEN`이다.
- 서버는 환경마다 Lightsail `micro_3_0`(1GB) 한 대다. Caddy가 Let's Encrypt 인증서로 HTTPS를 맡고, HTTP는 HTTPS로 넘기며 HSTS를 붙인다.
- 브라우저는 Vercel 화면의 rewrite로 같은 출처처럼 API를 부른다. API를 바로 부르는 출처는 CORS 허용 목록으로 정한다(dev는 `dev.santacut.me`와 `localhost:3000` 포함).

### 클라이언트 IP와 IP별 한도

브라우저 요청은 Vercel rewrite(`/v1/*`, `/s/*`) → Caddy → 앱으로 온다. 그래서 앱이 보는 연결 주소(`remoteAddr`)는 방문자가 아니라 Vercel 서버 주소다. 2026-12-02 dev에서 확인해 보니 Caddy 앞 주소는 Vercel(AWS 서울) 주소 세 개뿐이었다. IP 한도를 연결 주소로 세면 나라 전체가 IP 세 개를 나눠 쓰는 셈이고, 출시하면 참가 등록은 1시간에 약 30회, 분석은 하루 약 60회에서 막힌다.

`ClientIpFilter`가 요청마다 한도에 쓸 주소를 하나 골라 요청 속성에 두고, 참가 등록과 분석 제출 controller는 그 값만 쓴다. `X-Real-IP`를 믿을지는 모드(`ClientIpTrustMode`)가 정하고, 앱이 뜰 때 모드를 로그로 남긴다(강제 모드는 INFO, 나머지는 WARN).

| 모드 | 설정 | `X-Real-IP` 처리 |
| --- | --- | --- |
| `CONNECTION_ONLY` | 비밀 없음, `CLIENT_IP_TRANSITION=false`(기본 프로필 기본값) | 믿지 않는다. 연결 주소로 센다 |
| `TRANSITION` | 비밀 없음, `CLIENT_IP_TRANSITION=true`(운영 프로필 기본값) | 확인 없이 믿는다. 원본(`api*.santacut.me`)을 바로 부르면 속일 수 있다 |
| `REPORT_ONLY` | `PROXY_SHARED_SECRET` 있음, `CLIENT_IP_ENFORCE=false` | 믿는다. 대신 `X-SantaCut-Proxy-Key`가 맞음·틀림·없음을 세어 로그로 남긴다 |
| `ENFORCE` | `PROXY_SHARED_SECRET` 있음, `CLIENT_IP_ENFORCE=true`(기본값) | 비밀이 맞을 때만 믿는다. 틀리거나 없으면 연결 주소로 센다 |

- **출시 전 기한**: 운영 프로필은 출시 전 전환 기간이라 `CLIENT_IP_TRANSITION`의 기본값을 `true`로 둔다. 소프트 런칭 링크를 돌리기 전, 늦어도 **2026-12-06(유료 광고 전)**까지 비밀을 넣고 `ENFORCE`로 바꾼다([배포 운영서](docs/deployment.md#클라이언트-ip-프록시-비밀-적용-순서)).
- 비밀 확인 로그는 `X-Real-IP`가 실린 요청에서만 남긴다. 종류(맞음·틀림·없음)마다 1분에 한 번, 그동안 센 수와 가린 연결 주소를 남긴다. `ENFORCE`는 틀림·없음만, `REPORT_ONLY`는 맞음까지 남긴다.
- `X-Real-IP`가 없거나 IP 하나가 아니면(호스트 이름, 쉼표 목록, 헤더 여러 개) 어느 모드든 연결 주소로 센다.
- `PROXY_SHARED_SECRET`은 쉼표로 여러 개 적을 수 있다(`새값,옛값`). 값마다 앞뒤 공백을 지우고, 32자보다 짧은 값이 하나라도 있으면 앱이 뜨지 않는다. 비교는 시간 차이가 나지 않게 하고, 어느 값과 맞았는지도 드러나지 않게 모든 값과 끝까지 비교한다.
- 한도 하나가 기억하는 IP는 5만 개까지다(`ClientRateLimit.MAX_TRACKED_CLIENTS`, 꽉 차도 한도 하나에 10MB쯤). 끝난 창을 지워도 꽉 차 있으면 처음 보는 IP는 창을 만들지 않고 `429 CLIENT_RATE_LIMITED`(`tracked-clients-full`)를 받고, `retry_at`은 가장 먼저 닫히는 창의 시각이다. 주소를 바꿔 가며 보내는 요청이 메모리를 끝없이 늘리지 못하게 하려는 것이다. 제출 창이 24시간이라 출시 날 하루 방문 IP가 1만을 넘을 수 있어 상한을 1만에서 5만으로 올렸다.
- IPv4는 주소 하나, IPv6은 앞 64비트(`/64`)를 한 클라이언트로 센다. 가입자 하나가 `/64`를 통째로 받으므로 주소만 바꿔 한도를 피하지 못한다.
- `X-Forwarded-For`를 쓰지 않는 이유: Caddy는 `trusted_proxies`가 없으면 들어온 `X-Forwarded-*`를 버리고 자기 바로 앞 주소(Vercel)로 다시 쓴다. Tomcat도 이 값을 `remoteAddr`로 쓴다. `X-Real-IP`는 Caddy가 손대지 않고 넘긴다([Caddy reverse_proxy 기본 헤더](https://caddyserver.com/docs/caddyfile/directives/reverse_proxy#defaults)).
- 로그에는 IP 원문을 남기지 않는다. IPv4는 마지막 옥텟을, IPv6은 뒤 64비트를 가린다. 한도 초과 오류 메시지에도 주소는 없다(`count=`만).
- IP 한도는 한 네트워크가 비용을 몰아 쓰지 못하게 막는 큰 울타리다. 국내 이동통신사는 공인 IPv4 하나를 많은 가입자가 나눠 쓰고(CGNAT), 학교·회사·카페 와이파이도 한 주소로 나간다. 그래서 등록 60회/1시간, 제출 100회/24시간으로 넉넉히 둔다. 한 사람의 한도는 참가자별 하루 3회 제출이, 전체 비용 상한은 AI 비용 가드(`AiBudgetService`, `santacut.ai.budget.monthly-usd` 기본 9달러)가 맡는다.

Vercel 공식 문서 근거(2026-12-02 확인):

- [Rewrites to external origins → Identifying the visitor at your origin](https://vercel.com/docs/rewrites#identifying-the-visitor-at-your-origin): 외부 원본으로 rewrite하면 `x-real-ip`, `x-forwarded-for`에 방문자 공인 IP를, `x-forwarded-host`, `x-forwarded-proto`도 함께 보낸다. `x-vercel-forwarded-for`는 이 목록에 없다.
- [Request headers → x-forwarded-for](https://vercel.com/docs/headers/request-headers#x-forwarded-for): Vercel은 `X-Forwarded-For`를 덮어쓰고 바깥 IP를 넘기지 않는다(IP 위조 방지). `x-real-ip`는 "`x-forwarded-for`와 같다"고만 적혀 있어, 클라이언트가 보낸 `X-Real-IP`를 덮어쓰는지는 문서에 따로 적혀 있지 않다. 그래서 앱은 `X-Real-IP`가 둘 이상이거나 쉼표 목록이면 믿지 않는다.
- [Restricting your origin to Vercel traffic](https://vercel.com/docs/rewrites#restricting-your-origin-to-vercel-traffic): 원본이 Vercel을 거친 요청만 믿게 하려면 비밀 헤더를 붙이고 원본에서 시간 차이 없이 비교하라고 권한다. 이 문서의 `routes` transform `set`은 방문자가 보낸 같은 이름의 헤더를 덮어쓴다.

프론트 작업과 배포 순서는 [프론트엔드 TODO](../docs/frontend-todo.md)의 P0 항목과 [배포 운영서](docs/deployment.md#클라이언트-ip-프록시-비밀-적용-순서)에 있다.

### AI 채점

| 단계 | 하는 일 |
| --- | --- |
| 정규화 | 올해 1월 1일(한국 시각)부터 본인 2,000개, 상대 포함 6,000개, 200,000자까지 달마다 고르게 쓴다. 같은 사람이 3시간 안에 이어 보낸 메시지는 2,000자까지 한 턴으로 묶고, 보낼 대화는 최대 52,000자다 |
| 구간 나누기 | 약 6,700자씩, 최대 8구간. 구간 경계는 4턴씩 겹치되 겹친 줄은 맥락으로만 쓴다 |
| 채점 | 구간마다 Gemini 3.5 Flash-Lite에서 응답 스키마(`responseJsonSchema`)로 강제한 JSON 점수와 근거 줄 번호를 받는다. 한 구간짜리 대화는 세 번 따로 물어 항목별 중앙값을 낸다(틀린 답은 버리고 과반이면 나머지로) |
| 검증 | 글자 수 상한(판정 한 줄 24, 라벨 8, 근거 한 줄 50, 칭호 8, 마지막 한 줄 22, 산타의 한마디 40), 숫자·셈말 표현, 금지어(영포티 말투 포함), 금지 말투, 칭찬 뒤집기 말(근데·덕분에·그래도), "상"으로 끝나지 않는 라벨, 판정과 어긋난 말, 가린 이름·낱말, 본인 말 8자 이상 베끼기를 막는다. `line_id`는 보낸 본인 줄 안에 있어야 하고(상대 줄은 보내지 않아 고를 수 없다) `chip_key`는 칩 후보 안에 있어야 한다. 근거 카드끼리 같은 줄·칩을 다시 쓰면 떨어진다(결론의 대표 말·칩만 예외). kind별 개수는 슬롯 수와 같아야 하고, 허용 유행어는 필드마다 하나, 덱 전체에 세 개까지다. 근거 카드 한 줄과 결론 마지막 한 줄은 고른 말풍선이나 칩(이름, 뜻 풀이)과 내용 낱말이 하나 이상 겹쳐야 한다(일반론 검사). 두 글자 이상 한글 낱말의 첫 글자가 같거나(고맙다·고마워) 말풍선 낱말 안에 있으면(답장·대답좀) 겹친 것으로 보고, 따옴표 속 입버릇은 그대로 쓰면 된다. 산타·올해·이건·인정처럼 어디에나 붙는 낱말은 세지 않는다. 고마워 칩은 점수 깎인 말에만 쓴다. 검증 사유는 떨어뜨리는 사유(지어낸 숫자, 이름·가린 낱말, 목록 밖 인용·말풍선 베끼기, 외모·인격 단정, 칩에 없는 시간·잦음, 1:1 단톡 말, 다른 구간 밈, 본인 말투, 글자 수, JSON 꼴, 칩과 맞지 않는 줄)와 벌점 사유(밋밋한 끝, 박자, 되풀이, 칭호 다듬기, 일반론 등)로 나뉜다(`RoastSeverity`). 작가 프롬프트 17판은 문장 필드마다 각도가 다른 후보 세 개를 낸다. 서버가 떨어뜨리는 사유가 없는 후보를 추리고, 편집 호출이 그 가운데 가장 웃긴 것을 고른다(편집이 없으면 벌점이 가장 적은 것). 그 뒤 빈 필드는 대화 전문 없이 그 필드의 칩·맞는 줄·떨어진 사유만 실은 좁은 고쳐 쓰기 요청으로 남은 호출 몫만큼 더 부른다(첫 응답을 JSON으로 읽지 못했을 때만 전체를 다시 보낸다). 근거 카드는 통과한 카드를 남긴 채 빈자리만 채운다 |
| 채우기 | 그래도 빈 묶음은 구간(등급)별 고정 문장(`resources/roast/fallback.json`)과 칩 통계 카드(말풍선 없이 칩만)로 채운다. 근거 카드의 말풍선은 서버가 원문에서 이름을 `○○`로 가리고 전화번호·링크·계좌번호를 지운 뒤 20자에서 잘라 만든다 |
| 저장 | 채점 결과와 같은 트랜잭션에서 `roasts`에 저장한다 |

- 작가는 채점과 따로 돈다. 작가가 꺼져 있거나 실패해도(프롬프트 없음, 비용 한도, 제공자 오류, 예외) 채점 결과 저장과 작업 성공을 막지 않고 대체 문장만으로 저장한다. 로그에는 작업 ID와 실패 종류만 남긴다.
- 비용은 채점과 같은 비용 가드가 맡는다. 호출 전에 최대 호출 수(1 + `max-rewrites`)만큼 어림해 예약하고, 호출마다 토큰을 기록한다. 단가는 채점 단가(`santacut.ai.budget.*`)가 아니라 작가 모델 단가(`santacut.ai.roast.*-usd-per-million-tokens`)로 따로 세고, 토큰도 `ai_usage_days`의 작가 칸(`roast_*`)에 따로 쌓는다. 비용 가드나 제공자 차단으로 AI가 쉬는 동안에는 작가를 부르지 않고 대체 문장을 쓴다.
- 생각 토큰은 응답의 `thoughtsTokenCount`를 그대로 기록한다. `thinking-level: LOW`에서는 3.5 Flash가 이 값을 싣지 않아(실측) 로그에 0으로 남고, 청구도 없다.
- 작가 프롬프트는 17판이다(최신 판을 읽는다). 5판에서 v9 리캡 덱(판정, 산타컷 표, 근거 카드, 결론) 스키마로 새로 썼고, 15판부터 문장 필드마다 후보를 받는다. 17판은 아래 각도와 편집 호출을 쓴다. 지난 판은 기록으로 남기고 고치지 않는다. 응답 스키마에는 필드마다 검증과 같은 `maxLength`와 범위 문구(`description`)를 싣고, 근거 카드마다 서버가 읽지 않는 웃음 각도(`angle`)를 한 줄 후보보다 먼저 받는다.
- 후보 각도(17판): 서버가 작가 입력 `angles`에 판정 한 줄, 근거 카드 한 줄마다, 마지막 한 줄, 산타의 한마디의 후보 세 자리 각도를 정해 준다. A는 밈 틀 없는 관찰 비틀기, B는 정해 준 밈 틀(없으면 다른 사람 반응과의 대비), C는 과장된 결과다. 생각 토큰이 0이라 후보 셋이 거의 같은 문장으로 오던 11차 실측을 고친다. 밈 틀은 `rules.json`의 `frame_hints` 가운데 지금 도는 틀(Tier A·B)을 시드 순서로 덱마다 세 개 골라, 맞는 자리 하나씩에 준다. 틀마다 덱에 한 번이고, Tier C인 '~한 건 아님'은 정해 주지 않는다.
- 편집 호출(17판): 편집이 켜져 있을 때만 편집 프롬프트를 읽고(읽다 실패하면 편집 없이 쓴다), 첫 응답을 검증한 뒤 떨어지지 않은 후보를 필드마다 모아 편집 프롬프트(`roast-editor` 1판)로 한 번 더 부른다. 대화에 없는 낱말 하나만 걸린 후보도 그 낱말을 빼고 다듬으라는 표시와 함께 싣는다. 편집 입력에는 다음만 싣고 대화 전문은 싣지 않는다.
  - 후보 문장, 후보의 각도, 벌점 사유 머리
  - 근거 카드의 칩 이름, 가린 말풍선, 그 앞뒤 창
  - 판정 말, 대표 칩과 대표 말풍선
- 편집은 필드마다 가장 웃기면서 근거 있는 후보 번호를 고르고, 원하면 한 번 다듬은 문장을 낸다. 서버는 다듬은 문장을 다른 후보와 똑같이 모든 검증에 돌린다. 떨어지면 편집이 고른 후보, 그것도 떨어지면 원래 벌점 순서로 고른다. 편집 호출이 실패하거나 응답을 읽지 못하면, 또는 편집을 따른 결과가 첫 응답보다 떨어진 필드가 많으면 첫 응답에서 고른 문장을 그대로 쓴다.
- 편집도 호출 수에 센다. 기본값에서 호출은 첫 호출, 편집, 고쳐 쓰기 한 번으로 많아야 세 번이다. `editor-enabled: false`면 전처럼 첫 호출과 고쳐 쓰기 두 번이다. 로그에는 편집 프롬프트 판, 편집의 토큰 수, 맡긴 필드 수, 고른 필드 수(0개 포함), 다듬은 문장 수, 실린 다듬은 문장 수, 되돌렸는지만 남긴다.
- 앞뒤 창(16판, 17판에서 고침): 작가에게 보낼 칩 줄 가운데 15줄까지, 줄마다 앞뒤 두 개 메시지를 `contexts`로 싣는다. 17판부터 이웃한 메시지 사이가 30분보다 벌어지거나, 날짜가 바뀌었고 5분 이상 벌어지면 창을 거기서 끊고, 줄마다 `[본인]`이나 `[다른 사람]`을 붙인다(전에는 `본인`·`상대`). 상대 말도 본인 줄과 같은 규칙으로 가리고, 창에서 호칭으로 찾은 이름 줄기는 참여자 이름에 더해 본인 줄·말풍선 표시까지 다시 가린다(새 이름이 없을 때까지, 많아야 세 번 조립). 상대 말에서 호칭 없이 쓴 성+이름 세 글자와, 조사(가·는·이·도·랑·한테)나 메시지 앞뒤 부르는 말(야·아)이 붙은 두 글자 이름은 창 안에서만 가린다(흔한 말을 잘못 막지 않게 차단 목록에는 넣지 않고, 어림 성명이 작가 문장에 나오면 이름 의심으로 떨어뜨린다). 남은 한계: 호칭·조사 없이 쓴 두 글자 이름('승우 늦는대')은 찾지 못해 창에 그대로 실린다. 상대 말은 고른 말풍선 카드의 근거(지어낸 낱말 검사)로만 치고, 8자 이상 그대로 옮기면 떨어진다. 상대 말은 저장하지 않고, 검증 사유 로그는 규칙 목록에 없는 한글 값을 모두 `○○`로 가린다.
- 판정 한 줄과 마지막 한 줄(17판): 구간 이름·구간 문구('썰매 탑승 완료', '썰매 짐칸 예약됨')를 그대로 옮기면 떨어진다. 마지막 한 줄에는 순위 자리 `{rank}`나 선물 도착 말(배송·특송·도착) 가운데 하나와 대표 칩 버릇 낱말이 함께 있어야 한다(빠지면 무거운 벌점). 판정 한 줄과 내용 낱말(대표 버릇 낱말·산타 낱말·흔한 부사 제외)을 둘 이상 겹치거나, 본인 말풍선·칩에 없는 낱말을 쓰면 떨어진다. '자루행' 같은 닳은 판결 끝말은 무거운 벌점이다.
- 순위 자리(17판): 순위는 작가를 부른 뒤 순위 계산에서 정해지므로 작가가 알 수 없다. 그래서 작가는 마지막 한 줄에 `{rank}`를 그대로 쓰고, 서버는 자리를 둔 채 저장한다. 리캡을 조회할 때 상단 순위 표시(`rank_label`)와 같은 순위로 채운다. 100명 아래 모집단이면 `rank_label`과 같은 `참가자 4명 중 2등`, `전국 3등 · 상위 12%`면 상위 비율을 뗀 `전국 3등`이다. 순위 반영 전(`ranking_pending`)에는 `곧 나올 등수`로 채우고, 순위가 들어온 뒤 다시 조회하면 바뀐다. 공유 링크에는 공유할 때의 순위로 채운 글이 저장된다. 검증은 `{rank}`를 `전국 등수`로 바꿔서 잰다. `{rank}`를 두 번 넘게 쓰거나, 바로 앞에 `전국`·`N명 중`을 쓰거나, 바로 뒤에 한글(등·위·조사)을 붙이면 떨어진다. 가장 긴 순위 말(`참가자 99명 중 99등`)로 채워 30자를 넘어도 떨어진다.
- 근거 카드: 한 줄은 30~50자 두 문장이다. 이유·살아남은 말의 둘째 박자가 칭찬이면 무거운 벌점, 깎인 말 둘째 박자의 칭찬은 떨어진다. 대화·앞뒤 창·칩에 없는 명사는 관찰 문장이면 떨어지고, 펀치·칭호·산타의 한마디면 무거운 벌점이다. 평가 낱말(감동·진심·다정 등)과 산타 낱말은 지어낸 낱말로 치지 않는다(`deck_words`). 17판부터는 아래도 떨어진다.
  - 이 사람이 마음을 드러낸 장면(말풍선이나 앞뒤 본인 말에 고마·최고·ㅠ 같은 표지)에서 부인 꼬리표('~한 건 아님')로 그 사람 마음(감동·다정 등)을 부인한 것. 산타나 보는 사람의 태도를 부인하는 꼬리표는 받는다. 덱에서 두 번째 부인 꼬리표부터는 벌점이다.
  - '무시함', '말 안 들음', '모른 척' 같은 부정 판단 꼴(`negative_judgements` 정규식, 낱말 꼴까지 맞춘다)을 고른 말풍선과 앞뒤 창에 같은 꼴이 없는데 쓴 것
  - 라벨 첫 낱말(상을 뗀 줄기의 앞 두세 글자)이 대화·앞뒤 창·칩에 없는 것. 라벨은 '말풍선 낱말 + 행동 + 상'으로 짓는다.
  - 짧은 답 칩 카드가 존댓말·반말 같은 말투 이야기를 한 것
  - 작가 문장 어디든 '상대', '갑자기 분위기 ○○', '갑분'
- 칭호: '~왕'은 띄어 쓰든 붙여 쓰든 받는다. 주인이 재미를 원해 한 가지 규칙으로 정했다. '장인'·'요정'·'천사' 끝은 벌점이다.
- 대표 말: 밋밋한 인사말(새해 복, 메리 크리스마스, 잘 자 등)을 고르면 벌점이다. 대체 대표를 고를 때도 인사말과 긴 말풍선을 뒤로 민다.
- 근거 카드 수: 근거로 쓸 말풍선이 20줄 이상이면 근거 카드를 세 장 이상 맡긴다(선물 덱은 이유 두 장 + 깎인 말 한 장, 놓을 칩이 있을 때). 선물 덱은 깎인 말이 한 장 이상이 되게 맞춘다.
- 선물 덱의 깎인 말이 말풍선 없는 항목 점수 카드뿐이면 다른 버릇 칩 카드로 바꾼다. 나쁜 버릇 칩이 없으면 덱에 아직 안 쓴 버릇 칩에 말풍선을 붙인 '굳이 깎자면' 카드(`fallback.json`의 `nitpick`)로 바꾼다. 붙일 칩·줄도 없을 때만 그 카드를 빼고 `content_json`에 `cut_dropped: true`를 남긴다. 그래서 선물 덱의 `CUT` 0장은 드물지만 아직 있을 수 있다.
- 대체 문장 틀 빈칸: 말풍선 낱말을 넣는 대체 틀은 그 낱말이 깨끗한 명사일 때만 쓴다. 의존 명사, 조사가 붙은 한 글자 줄기, 조사로 시작하는 조각, 문장 끝말이면 원래 대체 문장을 쓴다. 11차 실측에서 '400장 중에'의 '중에'가 들어가 '중에 꺼낸 말풍선은'이 나갔다.
- 둘이 나눈 대화의 친구 소환 문구는 둘 사이 순위처럼 읽히는 말('둘 중 누가 더 착한지')을 쓰지 않는다. 순위는 산타컷 참가자 사이 순위다.
- 1~4판으로 쓴 옛 결과도 리캡을 돌려준다. 옛 짝에 붙은 칩으로 통계 카드를 만들고 구간별 대체 결론을 붙인다. 저장한 JSON을 읽을 수 없어도 구간별 대체 내용으로 돌려줘 `500`이 나지 않는다.
- 작업 임대 시간은 작가 호출 수만큼 늘어난다.

설정(`application.yml`의 `santacut.ai.roast.*`):

| 키 | 환경 변수 | 기본값 | 뜻 |
| --- | --- | --- | --- |
| `santacut.ai.roast.model` | `ROAST_MODEL` | `gemini-3.5-flash` | 작가 모델 ID. **비우면 작가를 부르지 않고 서버 대체 문장만 쓴다** |
| `santacut.ai.roast.temperature` | - | `1.0` | 같은 사람에게도 매번 다른 문장이 나오게 높게 둔다 |
| `santacut.ai.roast.max-output-tokens` | - | `8192` | 호출 한 번의 출력 상한. 생각 토큰도 이 한도를 함께 써서 넉넉히 둔다 |
| `santacut.ai.roast.thinking-level` | - | `LOW` | `MINIMAL`, `LOW`, `MEDIUM`, `HIGH` 중 하나. 비우면 모델 기본값 |
| `santacut.ai.roast.call-timeout` | - | `60s` | 호출 하나의 시간 상한 |
| `santacut.ai.roast.max-rewrites` | - | `2` | 첫 호출 뒤에 더 부르는 최대 횟수. 편집 호출과 좁은 고쳐 쓰기 호출이 함께 쓴다 |
| `santacut.ai.roast.editor-enabled` | `ROAST_EDITOR_ENABLED` | `true` | 첫 호출 뒤 편집 호출(17판)을 부를지. 끄면 서버 벌점 순서로만 고른다 |
| `santacut.ai.roast.input-usd-per-million-tokens` | - | `1.5` | 작가 입력 토큰 100만 개 단가(달러). Gemini 3.5 Flash 표준 등급 정가(2026-11-20 확인) |
| `santacut.ai.roast.cached-input-usd-per-million-tokens` | - | `0.15` | 암묵적 캐시에서 읽은 작가 입력 토큰 단가 |
| `santacut.ai.roast.output-usd-per-million-tokens` | - | `9` | 작가 출력 토큰 단가 |
| `santacut.ai.roast.thinking-usd-per-million-tokens` | - | `9` | 작가 생각 토큰 단가. Gemini는 출력 단가로 청구한다 |

#### 선물 등급

총점 65점(`GiftVerdict.CUT_HUNDREDTHS` 6500) 이상이면 선물(착한 아이), 아래면 석탄(나쁜 아이)이다. 등급 이름·도장·공유 문구와 리캡 산타컷 표의 구간 표시(`range`)·고정 문구(`detail`)·해시태그 낱말(`tag`)은 `GiftGrade`에 있다. 공유 문구의 `{점수}`에는 서버가 총점 표시를 넣는다.

| 등급 코드 | 총점 | 이름(`label`) | 도장(`stamp`) | 공유 문구(`share_text`) | 온도 |
| --- | --- | --- | --- | --- | --- |
| `PREMIUM` | 90 이상 | 굴뚝 프리패스 | 산타 최애 | 산타가 내 단톡방 다 읽고도 {점수}점 줌. 이게 인성이다. 너도 까봐. | 넉넉한 통과 |
| `GIFT_DEPARTED` | 75 이상 | 썰매 탑승 완료 | 선물 실었다 | 산타가 내 단톡방 다 읽음. {점수}점, 선물 실림. 넌 읽히면 석탄 각. | 넉넉한 통과 |
| `SCRAPED_THROUGH` | 65 이상 | 굴뚝에 걸쳐서 통과 | 겨우 실었다 | 산타가 내 단톡방 다 읽음. {점수}점, 굴뚝에 걸쳐서 겨우 통과. 넌 넘냐? | 아슬아슬 통과 |
| `ONE_STEP_SHORT` | 55 이상 | 굴뚝 앞 유턴 | 아깝다 진짜 | {점수}점. 굴뚝 앞에서 썰매가 유턴함. 억울해서 올린다. 너는 넘나 보자. | 아깝게 탈락 |
| `OFF_LIST` | 50 이상 | 명단에 없음 | 산타 읽씹 | 산타한테 읽씹당함. {점수}점. 나만 당할 수 없다. 너도 까봐. | 석탄 |
| `COAL` | 50 미만 | 석탄 당첨 | 반품 불가 | 산타가 내 단톡방 읽고 석탄 보냄. 반품도 안 된대. 혼자 받긴 억울하다. 너도 까봐. | 석탄 |

- 구간 고정 문구는 굴뚝 프리패스부터 "산타가 문 열어둠", "썰매 짐칸 예약됨", "바지 걸렸는데 통과", "굴뚝 코앞에서 핸들 꺾음", "엄… 이름이 안 보임", "석탄 특송 출발"이다.
- "농담 빼고 보기"(`*_mild`)는 2026-11-27에 없앴다.
- 온도는 작가 입력의 `temperature`로 가고 판결 문장의 온도가 이 값을 따른다.

#### 사실 고르기

작가에게 보낼 사실은 조서 지표와 입버릇에서 사람·방마다 다르게 고른다(`RoastFacts`). 사실의 key가 곧 근거 카드의 칩 후보(`chip_key`)이고, 칩 글자(`chip_text`)는 서버가 칩 이름과 값을 이어 만든다.

- 사실마다 점수 S = 튀는 정도 × 편집 무게다. 튀는 정도는 `(50 − min(p, 100 − p)) / 50`(p는 백분위)이고 편집 무게는 `roast/facts.json`의 `weight`(기본 1)다. 백분위 35~65는 사실로 쓰지 않는다.
- 맨 앞은 S가 가장 큰 사실이다. 나머지는 아직 안 나온 계열에서 softmax(S / 0.2) 무게로 하나씩 뽑으므로, 앞의 세 장은 계열이 모두 다르다. 입버릇은 점수 상위 5개에서 2개까지 뽑는다. 작가에게는 8~9개를 넘긴다.
- 시드는 참가자 id와 서울 기준 해로 만들고 방 집계를 섞는다. 같은 사람이 같은 방을 다시 내면 같은 사실이 나오고 사람이나 방이 다르면 달라진다.
- 메시지 양에 따라 늘 튀는 지표는 무게를 낮췄다. `message_count`·`active_days`는 0.5, `burst_max`·`longest_message_length`·`laugh_max_run`·`messages_per_day`는 0.6, 입버릇은 0.8이다.
- `night_ratio`·`exclaim_ratio`·`morning_ratio`는 아래쪽을 놀리지 않는다(`metrics.json`의 `low_remarkable: false`). 심야 비율 p10이 0.01이라 심야 1%인 보통 사람이 "훨씬 적음"으로 튀던 것을 고쳤다. 중앙값 아래는 백분위 50으로 본다.
- 새 지표 일곱 개는 이미 저장한 집계에서 계산한다. 다시 세지 않으므로 옛 조서에도 나온다.
- 고맙다는 말(고마워·고맙·ㄱㅅ·감사·땡큐)이 든 본인 말풍선 수를 조서 집계(`thanks_count`, 집계 3판)에서 센다. 글 메시지가 50개 이상인데 한 번도 없으면 `thanks_count` 사실을 덧붙이고, 점수 깎인 말 카드가 칩 `'고마워' 0번`으로 먼저 쓴다.

| key | 계산 | 칩 이름 |
| --- | --- | --- |
| `weekend_ratio` | 토·일 말풍선 ÷ 전체 | 주말 출몰률 |
| `morning_ratio` | 6~9시 말풍선 ÷ 전체 | 아침 출몰률 |
| `office_hours_ratio` | 9~18시 말풍선 ÷ 전체(요일 무관) | 근무시간 출몰률 |
| `peak_hour_share` | 가장 바쁜 시간대 ÷ 전체 | 피크타임 몰빵률 |
| `busiest_day_multiple` | 최다일 개수 ÷ 활동일 하루 평균 | 하루 폭주 배수 |
| `media_ratio` | (말풍선 수 − 글 메시지 수) ÷ 말풍선 수 | 사진·이모티콘 투척률 |
| `messages_per_day` | 말풍선 수 ÷ 활동일 | 하루 말풍선 살포량 |

#### 유행어 목록

작가가 써도 되는 유행어와 막는 유행어는 [`resources/roast/slang.json`](src/main/resources/roast/slang.json)에 있다(`updated`, `sources` 포함).

- `allowed`의 표기와 뜻이 작가 입력 `slang`으로 간다. 예문은 문장에 그대로 샐 수 있어 보내지 않는다. 프롬프트 5판은 이 목록만 쓰게 하고 필드 하나에 하나, 덱 전체에 세 개(`max_per_deck`)까지만 넣게 한다. 티~원 같은 스트리머 세트 표현도 이 상한을 따른다. 모든 필드에 넣지 않고 유행어를 빼도 웃겨야 한다.
- 서버는 `banned`·`banned_patterns`(영포티 말투 엘프·공방·추동가·~의 달인·~하는 편·~하는 자·MZ·갓생러·킹받·오히려 좋아 포함)를 금지어로 막고 허용 유행어 줄기(`stem`)가 한 필드에 `max_per_field`(1)개를 넘으면 그 필드를 떨어뜨린다. "L을 가져가"의 L은 알파벳 검사에서 뺀다. 느낌표는 계속 막는다.
- 쌰갈·샤갈은 욕설을 돌려 말한 꼴이라, "장원영OO"은 실존 인물 이름이라 넣지 않고 금지어로 두었다. 성별·나이·사는 곳·외모·형편·마음 건강을 겨냥한 유행어도 막는다.
- 12월 초 갱신: 유행어만 바뀌면 `slang.json`만 고친다. 작가 입력과 서버 검증이 함께 바뀐다. 말투 지시를 바꿔야 하면 `prompts.sql`에 새 판을 더하고(1~5판은 고치지 않는다) `slang.json`도 같이 고친다.

#### 개인정보 가림

작가 입력 가림 범위는 2026-11-20 오너 결정을 따른다. 규칙과 낱말 목록은 [`resources/roast/rules.json`](src/main/resources/roast/rules.json)에 있다.

| 가린다 | 가리지 않는다 |
| --- | --- |
| 사람 이름(호칭이 붙은 이름, 호칭 없이 부른 이름, 대화 참여자 표시 이름) → `(이름)` | 지명, 가게, 행사 이름 |
| 아파트·빌라 같은 사는 곳 이름 → `(집)` | 돈, 직장, 건강, 가족 이야기(민감 줄을 따로 빼지 않는다) |
| 링크(채점 정규화 단계에서 가린다) | |
| 숫자열 → `(숫자)`(전화번호 포함), 영문 낱말 → `(영문)` | |

- 가린 원래 낱말과 이름 줄기는 그 요청의 출력 검증 차단 목록으로만 쓰고 저장하지 않는다. 출력에 나오면 그 필드는 떨어진다.
- 원본 파일 제출은 검증 작업자가 참여자 표시 이름을 작업 페이로드의 `speakerNames`에 담는다. 이름을 가리는 데만 쓰고 AI에는 보내지 않는다. 로그·응답·예외에는 넣지 않고, 작업이 끝나면 페이로드와 함께 지운다. 이벤트 JSON 제출에는 이 값이 없다.
- `roasts.content_json`에는 검증을 통과한 글과 대체 문장, 출처, 근거로 고른 본인 줄의 말풍선 표시만 담는다. 말풍선 표시는 이름을 `○○`로 가리고 전화번호·링크·계좌번호를 지운 뒤 20자에서 자른 것이다. 원문 전체와 상대 말은 담지 않는다.

## 계층 구조

<p align="center"><img src="docs/images/layers.svg" alt="4계층(presentation, application, domain, infrastructure)과 6도메인(participant, session, analysis, ranking, share, prompt) 및 global 격자. application에는 흐름만 쓰는 facade와 실행 기법을 맡는 runner가 있다. 의존은 아래로만 흐르고, facade 간·service 간 주입 금지, runner는 facade·다른 runner를 주입받지 않음, 순회는 일급 컬렉션만, Port·Adapter·UseCase 이름 금지" width="100%"></p>

- 패키지는 계층 → 도메인 → 역할 순서로 나눈다.
- facade는 유스케이스 흐름만 위에서 아래로 읽히게 쓴다. 스레드·슬롯·잠금·리스·트랜잭션 같은 실행 기법은 runner(`@Runner`)가 맡는다. `TransactionRunner`, `AnalysisWorkerRunner`(채점 자리 3개와 스레드), `HeldJobRunner`(작업 잡기·리스·결과 기록), `AiBudgetRunner`(비용 예약과 공유 멈춤)가 있다. 점수 계산과 실패 분류 같은 업무 규칙은 도메인으로 내린다.
- facade에 의존성이 6개 이상이거나 private 함수가 10개 이상이면 나눌 신호다. 그래서 진행 상태 조회는 `AnalysisStatusFacade`로 따로 나눴다. ArchUnit이 runner의 위치·이름과 주입 금지를 검사한다.
- 자세한 규칙은 [코드 컨벤션](docs/backend-conventions.md)에 있다.

## 데이터 모델

<p align="center"><img src="docs/images/erd.svg" alt="ERD: regions, participants, sessions, analysis_jobs, analysis_uploads, assessments, result_snapshots, result_populations, shares, prompts, ai_usage_days, ranking_refresh, region_changes 13개 테이블의 모든 컬럼과 키. result_populations, prompts, ai_usage_days, ranking_refresh는 FK가 없는 독립 테이블이다" width="100%"></p>

- 기준은 JPA 엔티티다. 테이블·컬럼·외래 키·인덱스는 `ddl-auto: update`가 엔티티대로 만들고, SQLite 방언이 만들지 않는 유일 인덱스와 처음 넣을 행은 [`seed.sql`](src/main/resources/seed.sql)이 넣는다. 규칙은 [컨벤션 §12](docs/backend-conventions.md#12-jpa-엔티티와-스키마)에 있다.
- 원본 파일은 `analysis_uploads`에 잠깐 머물다가 검증이 끝나면 지워진다.
- 지역은 `parent_code`로 시·도와 시·군·구를 잇는다.
- `assessments.prompt_version`에는 채점에 쓴 프롬프트 판 번호가 남는다. 프롬프트를 DB로 옮기기 전 평가는 `NULL`이다.
- `analysis_jobs.digest_hash`는 같은 채점 입력의 재제출을 알아보는 해시다. `ai_usage_days`는 날짜별 AI 토큰 합계다. `result_populations`는 순위를 계산할 때 다시 세는 유형별 인원이다.
- `dossiers`는 평가 하나의 산타 조서 집계값(JSON)이다. 원문은 담지 않고, 참가자나 평가를 지우면 함께 지워진다.
- `roasts`는 평가 하나의 「팩폭 산타」 작가 문장이다(평가당 하나). `content_json`은 검증을 통과한 문장·대체 문장·필드별 출처 JSON이고 말풍선 원문은 없다. `prompt_version`은 작가 프롬프트 판(작가를 부르지 않았으면 `NULL`), `model`은 작가 모델 ID(부르지 않았으면 빈 문자열)다. 참가자나 평가를 지우면 함께 지워진다. 이 기능 전 평가에는 행이 없어 `GET /v1/me/recap`이 `404 RECAP_NOT_FOUND`다.
- `ai_usage_days.cached_input_tokens`는 암묵적 캐시에서 읽은 입력 토큰 수다. `ranking_refresh`는 순위 계산 요청 판과 마지막으로 계산한 판을 한 줄에 둔다. `region_changes`는 지역 변경 한도를 세는 기록이다.

## 분석 흐름

<p align="center"><img src="docs/images/analysis-flow.svg" alt="분석 흐름: 1 분석 제출, 2 접수 검사(참가자·IP 한도, 동시 접수 2개), 3 저장하고 202, 4 원본 꺼내기, 5 파싱과 나·상대 두 화자 정규화, 6 대기열로, 7 작업 잡기(동시 3개, 시즌 마감 확인), 8 최신 프롬프트 판과 Gemini 3.5 Flash-Lite로 구간별 채점, 9 평가를 저장하고 대화 내용을 지운 뒤 순위 계산 요청만 표시한다. 순위는 30초마다 모아 계산하고 그때 SUCCEEDED가 된다. 클라이언트는 VALIDATING부터 SUCCEEDED까지 SSE 스트림이나 폴링으로 본다" width="100%"></p>

- 원본은 접수할 때 한 번 보고, 검증 작업자가 한 번 더 본다.
- 빈 파일, zip, 바이너리는 바로 `422`다. 20MB를 넘으면 `413`이다. 카카오톡 TXT는 한 줄씩 읽고, 100만 줄을 넘으면 `UNSUPPORTED_FILE_FORMAT`이다.
- 평가 저장과 대화 내용 삭제는 한 트랜잭션이다. 순위는 계산 요청만 표시해 두고, 커밋되면 1초(`santacut.ranking.rebuild-debounce`) 기다려 그 사이 들어온 요청을 모아 한 번 계산한다. 지난 계산이 끝난 지 5초(`santacut.ranking.rebuild-min-interval`)가 안 됐으면 남은 시간만큼 더 기다린다. 그동안 상태는 `RANKING_PENDING`이고, 계산이 끝나면 SSE로 `SUCCEEDED`가 간다. 보통 1~2초, 작업이 몰리면 최대 약 6초다.
- 24시간 넘게 기다린 작업은 만료된다. AI가 꺼져 있어도 마찬가지다.
- Gemini가 호출을 막으면(선불 크레딧 소진 `429` 포함) 작업은 실패하지 않는다. `QUEUED`로 돌아가고 작업자가 15분 쉰 뒤 다시 잡는다. API 키 오류(401·403·404, 키 오류가 담긴 400)도 설정 오류로 보고 똑같이 쉰다.
- 앞 구간이 과금된 뒤 막힌 시도는 시도 횟수로 센다. 작업 하나의 최악 과금은 3번분이고, 다 쓰면 `RETRY_EXHAUSTED`다.
- 임대가 끝난 채 `ANALYZING`에 멈춘 작업은 AI가 꺼져 있어도 시도를 센 채 대기열 원래 자리로 돌아간다.
- 응답 형식·근거·점수 범위 오류처럼 입력 탓인 실패는 그 작업만 `ANALYSIS_FAILED`로 끝낸다. 연속 실패로 세지 않아 다른 참가자의 채점을 멈추지 않는다.
- 작업을 잡을 때 시즌 마감부터 본다. 마감 뒤에 밀린 작업은 AI를 부르지 않고 `SEASON_FROZEN`으로 끝낸다.

<details>
<summary>시퀀스 다이어그램</summary>

```mermaid
sequenceDiagram
    autonumber
    actor C as 클라이언트
    participant API as AnalysisController
    participant DB as SQLite
    participant V as 검증 워커
    participant W as 분석 워커
    participant R as 순위 계산
    participant AI as Gemini 3.5 Flash-Lite
    C->>API: POST /v1/analyses/files (multipart, Idempotency-Key)
    API->>DB: 원본 + 작업 저장 (VALIDATING)
    API-->>C: 202 Accepted
    loop 1초마다
        V->>DB: 원본 꺼내기
    end
    V->>V: 파싱 · 이름을 나·상대로
    V->>DB: 작업 QUEUED · 원본 삭제
    loop 1초마다
        W->>DB: 작업 임대(동시 3개) · 시즌 확인 · 최신 프롬프트 읽기
    end
    W->>AI: 구간별 채점 요청 (최대 8구간: 첫 구간 뒤 4개씩 동시에, 한 구간이면 3번 동시에, 앱 전체 동시 6개까지)
    AI-->>W: 구조화 점수와 근거 줄 번호
    W->>DB: 평가 저장 + 대화 내용 삭제 + 순위 요청 표시 (한 트랜잭션)
    Note over W,R: 커밋 뒤 1초 기다려 그 사이 요청을 모은다
    R->>DB: 요청을 모아 순위·도착 시각 계산
    loop 30초마다(안전망)
        R->>DB: 남은 요청이 있으면 계산
    end
    C->>API: GET /v1/analyses/{id}/events (SSE)
    API-->>C: event: status (VALIDATING → QUEUED → ANALYZING → RANKING_PENDING → SUCCEEDED)
    Note over C,API: 스트림 종료 안내 후 같은 작업의 SSE를 수동 재연결
```

</details>

## 순위와 도착 시각

| 규칙 | 내용 |
| --- | --- |
| 계산 시점 | 심사 성공, 지역 변경, 삭제는 `ranking_refresh`의 요청 판만 올린다. 그 트랜잭션이 커밋되면 1초(`santacut.ranking.rebuild-debounce`) 기다려 그 사이 요청을 모아 한 번 계산한다. 지난 계산이 끝난 뒤 5초(`santacut.ranking.rebuild-min-interval`) 안에는 다시 계산하지 않는다. 계산은 겹치지 않는다. 30초마다(`RANKING_REBUILD_DELAY_MS`) 도는 예약 작업과 12/25 0시, 앱 시작 때도 남은 요청을 처리한다 |
| 동점 | 점수 → 공감·존중·응원·협력 항목 점수 → 시즌 첫 평가 시각 → 참가자 ID 순으로 가른다. `공동 N위`는 점수가 모두 같을 때만이다 |
| 도착 시각 | 순위대로 시속 100km, 한 명에 180초, 매일 0~6시에 배송한다. 누적 작업 시간이 7일 × 6시간을 넘으면 모든 작업 시간을 같은 비율로 줄여 12/25~12/31 안에 끝낸다. 순서는 그대로다 |
| 공개 범위 | 순위표와 공유 카드에는 서울 날짜(`eta_date`)만 싣고, 정확한 `eta`는 본인 결과에만 준다. 순위표 행의 `eta`는 늘 `null`이다 |
| 지역 변경 | 24시간 2번, 시즌 5번까지다(`429 REGION_CHANGE_LIMITED`, `429 REGION_CHANGE_SEASON_LIMIT`). 같은 지역은 세지 않는다. 도착 시각 차이로 남의 지역을 좁혀 가지 못하게 막는다 |
| 순위표 페이지 | 50줄씩 넘긴다. cursor에 계산 시각이 들어 있어, 페이지 사이에 다시 계산되면 `409 RANKING_SNAPSHOT_CHANGED`다. 첫 페이지는 30초 캐시한다 |
| 표본 통계 | `top_percent`(1~100)는 순위 계산 참가자가 100명 이상일 때만, `archetype_share_percent`는 점수를 받은 참가자가 30명 이상일 때만 나온다 |

## 토큰 최적화 / AI 입력 설계

숫자는 모두 `./gradlew eval`(합성 대화로 운영 채점 경로를 그대로 부르는 수동 평가)로 쟀다. 기록은 [백엔드 설계 §14](docs/backend-design.md)에 있다.

<p align="center"><img src="docs/images/ai-pipeline.svg" alt="원본 대화 내보내기에서 점수까지: 올해 1월 1일부터 본인 2,000개·전체 6,000개를 달마다 고르게 고르고, 이름을 나·상대로 바꾸고 간격 줄·링크·웃음·이모지·긴 글을 줄인 대화문을 약 6,700자씩 최대 8구간으로 나눠 Gemini 3.5 Flash-Lite에 보낸다. 답은 250토큰 이하 JSON이고, 코드가 3번 중앙값·구간 무게·수축으로 합쳐 점수·유형·배지를 만든다" width="100%"></p>

정규화는 뜻을 잃지 않는 것만 줄인다. 모델은 점수만 매기고, 합산과 보정은 코드가 한다.

<p align="center"><img src="docs/images/ai-size-cost.svg" alt="이벤트 2,000개 긴 대화: 대화문 1,866줄, 시스템 프롬프트 포함 53,132자가 한 번 호출 37,838 입력 토큰(실측)이었고, 6구간은 약 46,100 토큰이었다. 지금 8구간은 올해 대화문으로 dev에서 잰 결과 63,268 토큰이다. 분석 한 번 비용은 짧은 대화 0.085센트(1번)에서 0.254센트(3번 중앙값), 응답 스키마 뒤 0.281센트, 긴 대화 약 1.40센트(4구간)에서 약 1.56센트(6구간)를 거쳐 약 2.1센트(8구간, 실측)이고, 6구간 때 캐시 읽기가 걸리면 0.82~1.28센트였다" width="100%"></p>

정확도를 위해 토큰을 더 쓴 곳(3번 중앙값, 8구간, 응답 스키마, 1년치 대화문)을 다 합치면 긴 대화 분석 한 번이 약 2.1센트다. dev에서 1년치 대화로 잰 값이다(입력 63,268 + 출력 925 토큰). 캐시에서 읽은 입력 토큰(`cachedContentTokenCount`)은 따로 기록하고 100만 토큰당 0.03달러로 센다.

<p align="center"><img src="docs/images/ai-evolution.svg" alt="개선 단계: 본인 말 표본에서 대화 전체로 바꿔 짝 대화 구분 0/8에서 8/8, 근거 부족 16/40에서 0/40, MAE 8.96에서 5.50. 5판 프롬프트로 MAE 5.92에서 3.71. 구간 채점으로 긴 대화 위치 차이 42.3에서 6.1, 6구간으로 15.42에서 3.75. 3번 중앙값으로 표준편차 2.05에서 1.07, 유형 바뀜 2/5에서 0/5. 본인 수준 사전값으로 반 길이 차이 5.20에서 3.57. JSON 응답 스키마 강제로 MAE 5.82에서 4.76, 재채점 표준편차 1.34에서 0.59" width="100%"></p>

단계마다 바로 앞 상태와 비교했다. MAE는 양쪽 대화 전문을 넣은 평이한 프롬프트의 점수와의 차이다. 6단계(응답 스키마)는 출력이 호출당 약 94토큰에서 125토큰으로 늘었지만 상한 250 안이다.

모델끼리 비교한 MAE를 넘어 사람 판단과 맞는지는 골든셋으로 잰다. 사람 두 명 이상이 30~50개 대화에 따로 점수를 매기고, `EVAL_GOLDEN_DIR`을 가리켜 `./gradlew eval`을 돌리면 스피어만 순위 상관(목표 0.7 이상)과 항목 MAE가 나온다. 절차는 [설계 §4.6](docs/backend-design.md)에 있다. 라벨은 아직 모으지 않았다.

<p align="center"><img src="docs/images/ai-rejected.svg" alt="채택하지 않은 안: 지시 줄을 대화문 뒤로(MAE 5.92에서 6.46), tone 필드(250토큰 상한 2/40, MAE 3.71에서 5.04), 다섯 단계 눈금(MAE 7.72), 4구간 10,000자(위치 차이 15.42), 컨텍스트 캐시, Batch API, Flex, LLMLingua식 압축, 요약 후 채점" width="100%"></p>

"측정" 카드는 평가에서 지표가 나빠져 되돌렸다. "판단" 카드는 재지 않고 설계 검토에서 뺐다.

<p align="center"><img src="docs/images/ai-cost-guard.svg" alt="AI 비용 가드 흐름: 작업을 잡으면 모든 구간과 반복 호출의 비용을 미리 어림해 진행 중인 작업의 예약분과 함께 더하고, 한 달 9달러를 넘으면 부르지 않고 작업을 QUEUED로 두고 15분 쉰다. 부르면 토큰(캐시 읽기 따로)을 날짜별로 기록한다. Gemini가 429(크레딧 소진 포함)·5xx·시간 초과로 막거나 API 키 오류가 나도 작업은 실패하지 않고 QUEUED로 돌아간다. 과금 뒤 막힌 시도는 3번까지 센다. 24시간이 지나면 EXPIRED" width="100%"></p>

호출 하나가 한도를 넘겨 쓰지 않게 미리 어림한다. 채점 스레드 셋이 동시에 확인을 통과해 한도를 넘지 않도록, 진행 중인 작업의 어림 비용은 예약해 함께 센다. 크레딧이 떨어져도 작업은 사라지지 않는다.

### 올해 대화를 달마다 고르게

분석 기간은 올해 1월 1일 0시(한국 시각)부터 지금까지다. 예전에는 최근 90일을 최신순으로 2,000개까지 썼다. 연말 산타 명단이니 올해 대화를 봐야 하는데, 많이 쓰는 대화방은 2,000개가 최근 몇 주 만에 다 차서 그 앞이 모두 빠졌다.

<p align="center"><img src="docs/images/ai-year-spread.svg" alt="분석 기간과 대화문 고르기: 전에는 최근 90일을 최신순으로 2,000개까지 써서, 많이 쓰는 대화는 최근 몇 주만 남았다. 지금은 올해 1월 1일부터 달마다 같은 몫을 고르고, 모자란 달의 남는 몫은 다른 달로 넘긴다. 상대 말은 150자, 내 말은 300자까지 보낸다. 본인 2,000개, 전체 6,000개, 200,000자로 고른 뒤 AI 대화문은 52,000자, 최대 8구간이다" width="100%"></p>

업로드한 대화는 늘 본인 메시지를 먼저 고르고 상대 메시지는 남은 예산으로 고른다. 개수는 본인 2,000개, 전체 6,000개까지, 글자 수는 전체 200,000자까지다. 그래서 상대가 길게 많이 말하는 단체방에서도 본인 말이 밀려나지 않는다. 단계마다 달마다 같은 몫을 주고, 대화가 적어 몫을 다 못 쓴 달의 남는 몫은 다른 달로 넘긴다. 한 달 안에서는 가장 최근의 이어진 대화를 남겨 맥락이 끊기지 않게 한다. AI에 보내는 대화문도 52,000자를 넘으면 본인 줄을 먼저(기본 70%) 남기고 같은 방식으로 달마다 고르게 줄을 뺀다. 상대 말은 점수에 들어가지 않고 맥락만 주므로 150자에서 자르고, 본인 말은 지금처럼 300자까지 둔다.

1월 1일~11월 17일 합성 대화(하루 5·20·60·200개)로 재 보니 대화문은 약 51,300~51,700자, 1,385~1,424줄이었고 11개월이 모두 들어갔으며 8번 호출했다. 대화문에서 본인 말은 약 55~63%였다. dev에서 1년치 대화(메시지 6,420개, 올해 1월 2일~11월 18일)를 실제로 채점하니 대화문 2,442줄 51,310자, 8구간, 입력 63,268토큰(캐시 0), 출력 925토큰으로 약 2.1센트였다. 처음 추정(약 56,000토큰, 약 1.9센트)보다 많았고, 6구간 때(약 46,100토큰, 약 1.56센트)보다 약 37% 많다. 짧은 대화는 그대로다.

## 결과 화면 API의 지금 상태

2026-11-27 기준이다. v9 리캡 덱(작가 프롬프트 5판)과 공유 덱 저장 형식 2판까지 들어갔다.

| 기능 | 지금 동작함 |
| --- | --- |
| 리캡 덱 `GET /v1/me/recap` | 선물 덱은 `VERDICT` → `CUTLINE` → `REASON`(1~3) → `CUT`(0~2) → `CONCLUSION`, 석탄 덱은 `VERDICT` → `CUTLINE` → `CUT`(1~3) → `KEEP`(1) → `CONCLUSION`이고 5~8장이다. 근거 카드 수는 항목 점수로 정하고, 근거가 모자라면 칩 통계 카드로 다섯 장을 채운다. 리캡 전 결과는 `404 RECAP_NOT_FOUND`이고 결과의 `recap_available`이 `false`다 |
| 순위 | 순위 계산이 끝나면 참가자 수와 상관없이 모든 카드에 `rank`와 `top_percent`가 온다. 상위 비율은 그 계산의 참가자 수로 낸다(결과 화면 `GET /v1/me/result`의 `top_percent`는 지금처럼 100명부터다). 재업로드 직후 최신 결과가 아직 순위에 없을 때만 `ranking_pending: true`이고 순위가 `null`이다 |
| 팩폭 글(roast) | 작가가 판정 한 줄, 근거 카드 라벨(상 이름)·한 줄, 결론 칭호·마지막 한 줄을 쓰고 `roasts`에 저장한다. 말풍선·칩·구간 문구·친구 소환 고정문은 서버가 채운다. 떨어진 묶음은 구간별 고정 문장으로 채운다([팩폭 산타 작가](#팩폭-산타-작가)). 1~4판으로 쓴 옛 결과는 통계 카드와 구간별 대체 결론으로 바꿔 돌려준다 |
| 농담 빼고 보기 | 없앴다. `share_text_mild`, `stamp_mild`, `verdict_mild`는 응답·저장·작가 출력에서 빠졌다 |
| 공유 | `POST /v1/shares`가 리캡 덱을 `shares.recap_json`에 `{"version":2,...}`로 고정하고, `/s/{token}`이 새 카드를 순위 바와 함께 그린다. 그 전에 저장한 1판 덱은 옛 카드(판정·팩폭·쪽지·줄거리·유형·항목 막대) 그대로 그린다. 저장 JSON은 판부터 읽고, 모르는 판이면 요약 화면, 모르는 카드 종류는 그 카드만 건너뛴다. `/s/{token}/image.png`는 1200×630 PNG이고 `DELETE /v1/shares/{token}`으로 끈다 |

### 다음 작업(예정)

- **올해의 하루(`DAY`) 카드**: 명세의 선택 카드다. 근거 카드가 넷 이하이고 가장 바쁜 날에 본인 근거 줄이 있을 때만 넣는다. 아직 만들지 않았다.
- **채점 AI 근거 줄 연결**: 채점 AI가 항목마다 돌려주는 근거 줄을 근거 카드 정렬에 쓴다. 지금은 작가가 본인 줄에서 고르고, 영역 태그는 항목 점수 통계 카드에만 그 칩의 항목으로 붙이고 다른 카드는 비운다.
- **AI 태그 칩**(일정 제안·응원·재촉 횟수)과 일반론 막기(글과 말풍선·칩의 낱말 겹침 검사)는 아직 없다.
- **유형 이름 바꾸기**: 최종 이름은 오너가 고르는 중이다. 화면은 `archetype_name`만 읽으므로 서버만 바꾸면 된다.
- **OG 이미지 새 판정 모양**: 결론 카드 모양으로 다시 그린다. 일러스트 에셋은 오너 결정 대기다.

인스타 스토리 이미지(9:16)와 카카오톡 공유 버튼은 프론트가 만든다. 서버 작업이 아니다.

## API

<p align="center"><img src="docs/images/api.svg" alt="API 지도: 엔드포인트 18개와 dev 전용 프롬프트 관리 3개를 도메인별 카드로 보여 준다. 카드마다 메서드, 하는 일, 경로, 성공 코드, 공개·세션·CSRF·멱등키 표시가 있다. 프롬프트 관리 API는 dev에서만 켜지고 X-Admin-Token 관리 토큰이 있어야 하며 운영은 404다. 화면은 이 API를 쓰지 않는다" width="100%"></p>

- 필드 정의는 Swagger(`/swagger-ui.html`)가 기준이다.
- 호출 순서는 [API 연동 가이드](../docs/api/frontend-api-guide.md)에 있다.

<details>
<summary>엔드포인트 표 (텍스트)</summary>

| 메서드 | 경로 | 하는 일 | 인증 |
| --- | --- | --- | --- |
| GET | `/v1/csrf` | CSRF 토큰 발급 | 공개 |
| GET | `/v1/regions` | 지역 목록(`?parent=`로 하위 지역) | 공개 |
| GET | `/v1/nicknames/availability` | 닉네임 가용성 확인 | 공개 |
| POST | `/v1/participants` | 참가 등록 (`201`) | 공개 · CSRF |
| GET | `/v1/me` | 내 참가 정보 | 세션 |
| PATCH | `/v1/me/region` | 내 지역 변경 (시즌 마감 전) | 세션 · CSRF |
| DELETE | `/v1/me` | 내 데이터 삭제 (`204`) | 세션 · CSRF |
| POST | `/v1/analyses` | 이벤트 JSON으로 분석 요청 (`202`) | 세션 · CSRF · `Idempotency-Key` |
| POST | `/v1/analyses/files` | 원본 파일로 분석 요청 (`202`, 20MB) | 세션 · CSRF · `Idempotency-Key` |
| GET | `/v1/analyses/{id}` | 분석 진행 상태 | 세션 |
| GET | `/v1/analyses/{id}/events` | 분석 진행 상황 스트림(SSE) | 세션 |
| GET | `/v1/me/analysis` | 내 최근 분석 상태 | 세션 |
| GET | `/v1/me/result` | 내 점수·순위·도착 시각 | 세션 |
| GET | `/v1/me/dossier` | 내 산타 조서 장면 목록 | 세션 |
| GET | `/v1/me/recap` | 내 팩폭 산타 리캡 카드 덱 | 세션 |
| GET | `/v1/rankings` | 랭킹 50명씩(cursor) | 공개 |
| POST | `/v1/shares` | 공유 링크 생성·재사용 | 세션 · CSRF |
| DELETE | `/v1/shares/{token}` | 공유 링크 폐기 (`204`) | 세션 · CSRF |
| GET | `/s/{token}` | 공개 공유 HTML | 공개 |
| GET | `/s/{token}/image.png` | 공개 공유 이미지 | 공개 |

dev 전용이다. `PROMPT_ADMIN_ENABLED=true`이고 `PROMPT_ADMIN_TOKEN`이 있을 때만 뜨고, 운영은 404다. 토큰이 없거나 틀리면 `401`이다. 운영 도구라 화면은 쓰지 않는다.

| 메서드 | 경로 | 하는 일 | 인증 |
| --- | --- | --- | --- |
| POST | `/v1/admin/prompts/{name}` | 프롬프트 다음 판 저장 (`201`) | `X-Admin-Token` · CSRF |
| GET | `/v1/admin/prompts/{name}` | 최신 판 | `X-Admin-Token` |
| GET | `/v1/admin/prompts/{name}/versions` | 판 목록(본문 없음) | `X-Admin-Token` |

프롬프트 이름은 영문 소문자, 숫자, 하이픈으로 된 1~40자다. 어기면 `400 INVALID_REQUEST`다.

</details>

## 품질 게이트

<p align="center"><img src="docs/images/quality.svg" alt="품질 게이트: 1 gradlew check(테스트 575개, bootJar), 2 ArchUnit과 파일당 타입 1개 구조 테스트, 3 컨벤션 확인 명령, 4 9인 리뷰 패널" width="100%"></p>

- 자동 검사를 통과한 뒤 리뷰어 9명이 판정한다.

## 부하와 메모리

<p align="center"><img src="docs/images/capacity.svg" alt="부하와 메모리 전후: dev 1GB 서버에 짧은 대화를 동시에 올린 시험에서 결과까지 p95가 5명 22~28초에서 9.6초, 15명 59초에서 16.2초, 30명은 메타스페이스 OOM으로 재시작해 측정 실패에서 33.3초가 됐다. 시간당 처리 약 850건에서 약 3,200건, 앱 재시작 2회에서 0회. JVM AOT 캐시 뒤 30명 시험 후 메타스페이스 133MB에서 32MB, 기동 26초에서 12초, 유휴 컨테이너 372MiB에서 346MiB, 스왑 269MB에서 194MB" width="100%"></p>

- 작업자 하나가 작업을 하나씩 채점하던 때는 동시 15명부터 앱이 메타스페이스 OOM으로 죽었다. 채점 자리를 3개로 늘리고 작업 잡기와 비용 확인을 잠금으로 묶은 뒤에는 30명이 몰려도 p95 33초, 오류 0건이다.
- JVM은 이미지를 빌드할 때 AOT 캐시(`/app/app.aot`)를 만들어 띄운다. 힙은 `-Xms64m -Xmx256m -Xmn24m`, 메타스페이스 상한은 160MB, `MALLOC_ARENA_MAX=2`이고 앱 컨테이너 `mem_limit`은 512MB다. 캐시가 어긋나도 캐시 없이 뜬다.
- 측정 방법과 NMT 표는 [배포 운영서](docs/deployment.md)에 있다.

## 배포

- `develop` 푸시: 테스트 → GHCR 이미지 게시 → dev 자동 배포. GitHub OIDC로 AWS 배포 역할을 맡아 러너 IP에만 SSH를 잠깐 열고, 검증한 이미지 digest로 바꾼 뒤 닫는다. 늦게 끝난 옛 실행이 새 배포를 덮지 않도록, develop 머리에 더 새 백엔드 변경이 있거나 서버 릴리스가 이미 이 커밋을 품으면 배포를 건너뛴다.
- `main` 푸시: 테스트 → 이미지 게시까지만 한다. 운영 배포는 수동 실행(`workflow_dispatch`, `deploy=true`)이다.
- 앱 설정(`GEMINI_API_KEY`, 도메인, CORS 등)은 KMS로 암호화해 S3 `config/app.env`에 두고, 서버가 부팅 때 tmpfs로 받는다. 같은 파일의 `GHCR_USER`, `GHCR_TOKEN`으로 이미지를 받는다.
- SQLite는 매시 S3에 백업하고(SSE-KMS, 최대 21일), Lightsail 자동 스냅숏을 매일 뜬다. `.backup` 사본은 64MB tmpfs `/tmp`가 아니라 데이터 볼륨(`/app/data/backup-tmp`)에 떴다가 바로 지운다.
- 자세한 절차는 [배포 운영서](docs/deployment.md)에 있다.

## 비용

| 항목 | 월 비용(USD) | 메모 |
| --- | ---: | --- |
| Lightsail `micro_3_0`(dev) | 7 | 1GB, 고정 IP·전송량 포함 |
| 스냅숏, S3, KMS 키 2개, Route 53 | 약 3.5 | 인프라 레포 기준 |
| Gemini 3.5 Flash-Lite(채점) + 3.5 Flash(작가) | 합쳐서 최대 9 | 채점은 입력 100만 토큰 0.3달러(캐시 읽기 0.03달러)·출력 2.5달러, 작가는 입력 1.5달러(캐시 읽기 0.15달러)·출력과 생각 9달러로 따로 어림한다 |

- 앱 안의 비용 가드가 날짜별 토큰 합계로 한 달 9달러(`AI_BUDGET_MONTHLY_USD`)를 넘지 않게 막고, 호출 전에 그 호출의 어림 비용도 더해 본다.
- 작가 호출 한 번은 입력 약 7,300토큰, 출력 약 500토큰이라 약 1.5센트이고, 작업 하나가 2~3번 부른다. 전에는 작가도 채점 단가로 세어 한도가 이 비용을 약 5분의 1로 덜 셌다. 호출 전 예약은 (입력 어림 + 어림 출력 1,500토큰(`santacut.ai.roast.estimated-output-tokens`)) × 3번이라 작업 하나에 약 7센트를 잠깐 잡아 둔다. 실제 사용량은 응답 메타데이터로 기록한다.
- 하루 한도는 기본으로 없다(`AI_BUDGET_DAILY_USD=0`). Gemini는 선불 크레딧으로 써서 크레딧이 실제 상한이다.
- 참가자당 24시간 3회 제출 한도는 비용 장치가 아니라 점수를 거듭 다시 뽑지 못하게 하는 제품 규칙이다.

## 기술 스택

<p align="center"><img src="docs/images/tech-stack.svg" alt="기술 스택: Kotlin 2.3.21, Spring Boot 4.1.2, Java 25, SQLite 3.51.1, Spring AI 2.0.0, Springdoc 3.2.0, ArchUnit 1.5.1" width="100%"></p>

## 실행

JDK 25가 필요하다. 환경 변수 `GEMINI_API_KEY`에 Gemini API 키를 넣는다. 「팩폭 산타」 작가 모델은 `ROAST_MODEL`(기본 `gemini-3.5-flash`)이고, 비우면 작가 없이 대체 문장만 쓴다. 키가 틀리면 Gemini가 호출을 막아 분석 작업이 `QUEUED`에 머물고(15분 쉬고 다시 시도, 24시간 뒤 만료), 나머지 API는 그대로 돈다.

```powershell
cd backend
./gradlew.bat bootRun                      # 로컬 실행 (:8080)
./gradlew.bat --no-daemon check bootJar    # 커밋 전 검증
```

- 로컬 DB는 `./data/santacut.db`, 헬스 체크는 `/actuator/health`다.
- `bootRun`은 프롬프트 관리 API(`/v1/admin/prompts`) 스위치를 켠다. 실제로 뜨려면 환경 변수 `PROMPT_ADMIN_TOKEN`도 넣어야 하고, 요청은 `X-Admin-Token` 헤더에 그 값을 싣는다.

## 데이터 출처

전국 시·도·시·군·구 지역과 대표 좌표([`regions.sql`](src/main/resources/regions.sql))는 2026-10-01 기준 행정동 경계로 만들었다. 생성 스크립트는 [`scripts/regions/generate_regions.py`](scripts/regions/generate_regions.py)다.

> 본 데이터는 통계청 통계지리정보서비스(SGIS, https://sgis.kostat.go.kr)에서 공공누리 제1유형으로 개방한 행정동 경계를 가공한 것이며(가공: vuski/admdongkor, https://github.com/vuski/admdongkor), CC BY 4.0으로 배포됩니다.

## 더 읽기

[시스템 아키텍처](docs/system-architecture.md) · [백엔드 설계](docs/backend-design.md) · [코드 컨벤션](docs/backend-conventions.md) · [배포](docs/deployment.md) · [API 연동 가이드](../docs/api/frontend-api-guide.md) · [작업 지침](CLAUDE.md)

<p align="center"><img src="docs/images/footer-season.svg" alt="2026-12-25 0시(KST) 시즌 마감. 순위와 선물 도착 시각이 확정되고, 그 뒤 새 분석과 지역 변경은 409 SEASON_FROZEN이다" width="100%"></p>
