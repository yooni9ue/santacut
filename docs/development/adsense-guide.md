# Google AdSense 연동 가이드

산타컷 프론트(`frontend/`, Next.js 16 App Router, Vercel 배포)에 Google AdSense를 붙일 때 이 문서를 따른다. 어디에 광고를 둘지, 언제 끌지 같은 사업 판단은 [GTM 08 AdSense 수익화](../../gtm/08-adsense-monetization.md)가 정하고, 이 문서는 구현 조건만 다룬다.

2026-12-20에 프론트 연결 코드를 준비했고, 2026-12-21에 게시자 ID `ca-pub-9223279517916727`을 전달받아 Vercel Production의 `NEXT_PUBLIC_ADSENSE_CLIENT`에 등록했다. PR #297의 배포 전까지 운영 사이트에는 소유권 메타 태그와 `/ads.txt`가 반영되지 않는다. 광고 단위 ID와 사이트 승인은 아직 필요하다. 구글 정책과 승인 조건은 활성화 전에 다시 확인한다.

## 1. 승인 전제 조건

AdSense는 사이트를 심사한 뒤 광고를 내보낸다. 아래 항목이 없으면 신청하지 않는다.

| # | 조건 | 산타컷 현재 상태 | 할 일 |
| --- | --- | --- | --- |
| P1 | 운영 사이트가 공개돼 있음 | 2026-12-20에 `santacut.me`가 200으로 응답함 | AdSense 사이트 목록에 추가 |
| P2 | 사이트 소유권 확인 | 게시자 ID 운영 환경 변수 등록, 배포 전 | PR 배포 뒤 메타 태그와 `ads.txt` 확인 |
| P3 | 개인정보 처리방침 페이지 | `/privacy` 200, 광고 고지 있음 | 법률 검토와 실제 운영 설정 대조 |
| P4 | 이용약관 페이지 | `/terms` 구현됨 | 법률 검토 |
| P5 | 충분한 원본 콘텐츠 | `/about`·`/guide`·`/faq` 200 | AdSense 심사 결과 확인 |
| P6 | `ads.txt`가 사이트 루트에서 응답 | 게시자 ID 등록, 배포 전 | PR 배포 뒤 운영 URL 확인 |

참고:

- 사이트 자격: https://support.google.com/adsense/answer/9724 (고유하고 원본인 콘텐츠)
- 메타 태그 확인: https://developers.google.com/adsense/platforms/direct/meta-tags · 사이트 관리 개선(메타 태그로 확인) https://support.google.com/adsense/answer/13996652
- `ads.txt` 안내: https://support.google.com/adsense/answer/12171612 · https://developers.google.com/adsense/platforms/direct/ads-txt

## 2. `ads.txt`

`frontend/src/app/ads.txt/route.ts`가 `NEXT_PUBLIC_ADSENSE_CLIENT`의 `ca-pub-…`를 `pub-…`로 바꿔 `https://santacut.me/ads.txt`에 내보낸다. ID가 없거나 형식이 틀리면 404를 반환한다. 백엔드(`api.santacut.me`)에는 두지 않는다.

```text
google.com, pub-9223279517916727, DIRECT, f08c47fec0942fa0
```

- `NEXT_PUBLIC_ADSENSE_CLIENT=ca-pub-…`에는 AdSense 계정의 게시자 ID를 넣는다. 마지막 값 `f08c47fec0942fa0`은 구글의 인증 기관 ID라 코드가 그대로 출력한다.
- 배포 뒤 브라우저로 `https://santacut.me/ads.txt`를 열어 확인하고, AdSense 「사이트」 화면에서 상태가 "승인됨"으로 바뀌는지 본다. 반영까지 며칠 걸릴 수 있다.
- `dev.santacut.me`(Preview)에는 광고를 켜지 않는다. 광고 환경 변수는 Production에만 등록한다.

## 3. 자동 광고와 수동 광고 단위

| 방식 | 장점 | 산타컷에서의 문제 |
| --- | --- | --- |
| 자동 광고(Auto ads) | 스크립트 한 줄로 구글이 위치·개수를 정한다 | 업로드·동의 흐름, 분석 대기, 결과 카드에도 광고가 들어갈 수 있다. 앵커·전면(vignette) 광고는 모바일 흐름을 가린다. App Router의 클라이언트 이동 뒤 동작을 예측하기 어렵다 |
| 수동 광고 단위(`<ins class="adsbygoogle">`) | 허용한 슬롯에만, 정해진 크기로 나간다 | 슬롯마다 코드가 필요하다 |

**결정: 수동 광고 단위만 쓴다. 자동 광고는 끈다.** 실수로 켜질 때를 대비해 AdSense 자동 광고 설정의 페이지 제외 목록에 금지 경로(아래)를 넣어 둔다.

광고 금지 경로(GTM 08 1절과 같다):

```text
/start  /prepare  /upload  /join  /review  /analysis  /result  /s/*
/classic  /original  /post-office
```

`/result`와 디자인 시안(`/classic`, `/original`, `/post-office`)도 금지다. `/result`는 대화 문장이 렌더링되는 화면이라 영구 금지다. 허용은 `/ranking`과 새 콘텐츠 페이지이고, 랜딩 `/`는 12/25 이후 후보다(GTM 08 1절).

## 4. Next.js 연동 메모

### 4.1 스크립트 로딩

- AdSense 로더(`https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js?client=ca-pub-…`)는 **루트 레이아웃에 넣지 않는다.** 루트에 두면 금지 경로에서도 로드된다. 광고 슬롯 컴포넌트 안에서 `next/script`로 부른다. 같은 `id`의 `next/script`는 한 번만 로드된다.
- `strategy="lazyOnload"`를 쓴다. 브라우저가 한가할 때 받으므로 랜딩 첫 화면(LCP)을 덜 늦춘다. `beforeInteractive`는 쓰지 않는다.
- `crossOrigin="anonymous"`를 붙인다(AdSense가 주는 스니펫과 같게).
- 환경 변수 `NEXT_PUBLIC_ADSENSE_CLIENT`(예: `ca-pub-…`)와 `NEXT_PUBLIC_ADSENSE_SLOT`(디스플레이 광고 단위의 숫자 ID)이 모두 있어야 슬롯을 그린다. 기존 GA4 컴포넌트(`frontend/src/app/analytics.tsx`)가 `NEXT_PUBLIC_GA_MEASUREMENT_ID`로 하는 방식과 같다. 게시자 ID 변수를 지우고 재배포하면 광고가 모두 꺼진다(중단 스위치).
- 두 변수는 Vercel Production에만 등록하고 재배포한다. 승인 전이나 Preview에는 등록하지 않는다. `/about`·`/guide`·`/faq`와 실제 랭킹 목록이 있는 `/ranking`에만 수동 슬롯이 있다.

### 4.2 클라이언트 이동(SPA)

- Next.js 문서대로 레이아웃에 둔 스크립트는 클라이언트 이동 때 다시 실행되지 않는다. 그래서 슬롯이 마운트될 때마다 `(window.adsbygoogle = window.adsbygoogle || []).push({})`를 한 번 부른다.
- 같은 `<ins>`에 두 번 `push`하면 오류가 난다. 경로가 바뀌면 `key={pathname}`으로 `<ins>`를 새로 만든다.
- 이미 로드된 스크립트는 금지 경로로 이동해도 메모리에 남는다. 수동 단위만 쓰면 금지 경로에는 `<ins>`가 없으므로 광고가 나오지 않는다. 자동 광고를 끄는 이유가 이것이다.
- 광고 코호트(GTM 08 5절)가 `ads_off`이면 슬롯 자체를 그리지 않는다.
- 첫 방문 때 URL의 `utm_medium`이 `paid_social`이면 그 사실을 브라우저 저장소에 남기고 코호트를 `ads_off`로 고정한다. 이후 어느 경로로 들어와도 바꾸지 않는다(GTM 03 G5). 첫 유입 UTM 보관은 GTM 06 N5와 같은 값을 쓴다.

### 4.3 CLS를 막는 고정 슬롯

- 슬롯 컨테이너에 높이를 먼저 잡는다. 모바일 기준 `min-height: 280px`(반응형 디스플레이 단위가 흔히 쓰는 높이, 실측 뒤 조정)를 주고, 광고가 오지 않아도 같은 높이의 빈 상자로 둔다.
- 첫 화면 안에 슬롯을 두지 않는다. 랜딩에서도 주요 버튼(시작하기) 아래, 스크롤해야 보이는 위치에 둔다.
- 광고가 버튼 바로 옆에 붙어 오클릭을 부르지 않게 위아래 여백을 24px 이상 둔다.
- 슬롯 위에 작은 `광고` 라벨을 붙인다.

### 4.4 사용자 대화가 보이는 화면에는 광고를 두지 않는다

- 결과 카드는 사용자가 올린 단톡방 대화 일부(본인 말, 20자, 이름 `○○` 가림)를 보여 준다. 구글 정책은 사적인 대화가 중심인 화면에 광고를 금지한다. 게시자는 사용자 생성 콘텐츠(UGC)가 정책을 지키는지도 책임진다.
- 대화 내용은 본인과 제3자의 개인정보다. 연애·갈등·건강 같은 민감한 이야기도 섞인다. 그 옆에 맞춤 광고가 붙으면 "내 대화로 광고를 고른다"는 오해를 산다.
- 그래서 대화 문장이 렌더링되는 컴포넌트(결과 카드 덱, 말풍선, 공유 페이지)와 같은 화면에는 슬롯을 두지 않는다. `/result`는 영구 금지 경로다(GTM 08 1절).
- 광고 요청 URL에 공유 토큰, 분석 ID, 닉네임 같은 값이 쿼리로 붙지 않게 한다. AdSense는 페이지 URL을 읽는다. GA4 문서([`frontend/docs/analytics.md`](../../frontend/docs/analytics.md))의 "URL에 개인정보·토큰을 넣지 않는다" 원칙을 그대로 따른다.

정책 근거:

- AdSense 프로그램 정책(콘텐츠 없는 페이지, 사적 대화가 중심인 화면, 팝업, 클릭 유도 금지): https://support.google.com/publisherpolicies/answer/48182
- 게시자 콘텐츠가 없는 화면의 광고(UGC는 게시자가 관리할 때 게시자 콘텐츠로 본다): https://support.google.com/publisherpolicies/answer/11112688
- 광고가 콘텐츠보다 많으면 안 된다: https://support.google.com/publisherpolicies/answer/11169917

## 5. 동의와 고지

### 5.1 한국(개인정보 보호법)

- AdSense는 제3자(Google) 쿠키로 행태정보를 모아 맞춤 광고를 고른다. 개인정보보호위원회의 「개인정보 처리방침 작성지침」(2024-04-30 개정)은 제3자가 행태정보를 수집할 때 **수집 도구 이름, 수집 사업자, 도구 종류, 수집 항목, 거부 방법**을 처리방침에 적게 한다.
- 처리방침에 넣을 내용(초안, 법률 검토 필요):
  - 수집 사업자: Google LLC / 도구: Google AdSense 쿠키·광고 식별자 / 목적: 광고 게재와 맞춤 광고 / 항목: 방문 페이지, 광고 노출·클릭 기록, 기기·브라우저 정보, IP 주소
  - 거부 방법: Google 광고 설정(https://adssettings.google.com), 브라우저 쿠키 차단
  - 국외 이전 여부(이미 Gemini 국외 이전 항목이 법률 검토 대상이다. GTM 07 6절)
- GA4(이미 있음), Meta Pixel(N2)과 함께 한 번에 고지한다(GTM 06 N8). GA4가 처리방침 없이 이미 켜져 있으므로 처리방침 페이지는 Day-0 관문 D5(GTM 05 0절, 06 N10, 기한 12/3)로 둔다.
- 신뢰와 미성년자 문제(연령 확인 없음, GTM 06 B3) 때문에 맞춤 광고를 끄고 비맞춤 광고만 내보내는 안을 검토한다(GTM 08 0절). 설정 위치와 RPM 영향은 승인 뒤 AdSense 화면에서 확인한다.
- 참고 보도: https://m.boannews.com/html/detail.html?idx=129433 (작성지침 개정), https://www.etoday.co.kr/news/view/2327015 (맞춤형 광고 행태정보 정책 방안, 2024-01-31). 원문은 개인정보보호위원회 누리집 「법령·정책」에서 내려받아 확인한다.

### 5.2 구글 공통 요구

- 구글 게시자 정책은 처리방침에 "제3자가 사용자 브라우저에 쿠키를 설정·읽거나 웹 비컨·IP 주소로 정보를 모을 수 있다"는 사실을 적게 한다: https://support.google.com/publisherpolicies/answer/10437794
- 광고를 내보내는 제3자 업체와 광고 네트워크를 알리고 링크를 걸라고 안내한다: https://support.google.com/adsense/answer/1348695

### 5.3 EEA·영국·스위스

- 구글은 EEA·영국 사용자에게 맞춤 광고를 내보내려면 2024-01-16부터 TCF와 연동된 **구글 인증 CMP**를 요구한다. 스위스는 2024-07-31부터다: https://support.google.com/adsense/answer/13554116
- 산타컷은 한국 대상이지만 해외에서도 열린다. CMP가 없으면 그 지역 트래픽은 비맞춤·제한 광고만 받거나 광고가 나가지 않는다.
- 권장: AdSense 「개인정보 보호 및 메시지」의 유럽 규정 메시지(구글 자체 인증 CMP)를 켠다. 별도 CMP 계약이 필요 없고, 한국 사용자에게는 이 메시지가 뜨지 않는다. 켜지 않기로 하면 그 결정을 GTM STATUS 결정 기록에 남긴다.

## 6. CSP와 보안 헤더

### 6.1 지금 상태(코드 확인 결과)

| 위치 | CSP | AdSense 영향 |
| --- | --- | --- |
| 프론트(Vercel, `santacut.me`) | **없다.** `frontend/next.config.ts`에 `headers()`가 없고 `frontend/vercel.json`에도 헤더 설정이 없다 | 지금은 막히지 않는다. 이후 CSP를 넣으면 6.3을 따른다 |
| 백엔드 Caddy(`backend/ci-cd/deploy/Caddyfile`) | **CSP를 붙이지 않는다.** HSTS, `X-Content-Type-Options nosniff`, `Referrer-Policy no-referrer`, `X-Frame-Options DENY`만 붙인다 | `api.santacut.me`는 API 응답이라 광고와 무관하다. **Caddyfile에 추가할 지시어는 없다** |
| 백엔드 Spring 기본 정책(`SecurityConfiguration.kt`) | `default-src 'self'; script-src 'self'; … frame-ancestors 'none'` | API 응답 전용. 바꾸지 않는다 |
| 공개 공유 페이지 `/s/{token}`(`SharePageRenderer.kt`) | `default-src 'none'; script-src 'sha256-…'; img-src 'self' data:; … frame-ancestors 'none'` | 프론트가 `/s/*`를 백엔드로 rewrite하므로 `santacut.me/s/…`에서도 이 정책이 나간다. 광고 스크립트·iframe이 모두 막힌다. **의도된 상태이며 풀지 않는다**(공유 페이지 광고 금지) |

### 6.2 하지 말 것

- 공유 페이지 CSP에 `pagead2.googlesyndication.com` 같은 출처를 더하지 않는다.
- 프론트 CSP를 도메인 허용 목록으로 만들지 않는다. AdSense가 쓰는 도메인은 수시로 바뀌어 구글은 허용 목록 방식을 지원하지 않는다.

### 6.3 프론트에 CSP를 넣게 되면

구글은 nonce 기반 엄격 CSP만 지원한다(https://support.google.com/adsense/answer/16283098):

```text
script-src 'nonce-{random}' 'unsafe-inline' 'unsafe-eval' 'strict-dynamic' https: http:;
object-src 'none';
base-uri 'none';
```

- 모든 `<script>`(AdSense 로더, GA4 포함)에 같은 nonce를 붙여야 한다. 하나라도 빠지면 광고가 사라진다.
- Next.js에서 nonce를 쓰려면 요청마다 nonce를 만드는 `proxy.ts`(Next.js 16의 미들웨어)가 필요하다. Next.js 문서는 nonce를 쓰면 **모든 페이지가 동적 렌더링**이어야 하고, 정적 최적화·CDN 캐시가 꺼지며 Partial Prerendering과는 함께 쓸 수 없다고 적는다. 지금 `next.config.ts`는 `cacheComponents`를 켜 두었으므로 nonce CSP를 넣는 일은 렌더링 구조를 바꾸는 별도 작업이다. 광고 때문에 CSP를 새로 넣지는 않는다: https://nextjs.org/docs/app/guides/content-security-policy
- 광고는 iframe으로 그려지므로 `frame-src`를 따로 제한한다면 `https:`를 허용해야 한다. 제한하지 않으면 `default-src`를 따른다.
- 처음에는 `Content-Security-Policy-Report-Only`로 위반만 모으고, 광고가 정상으로 나오는지 본 뒤 강제로 바꾼다.

## 7. 성능 예산

| 지표(모바일, 75퍼센타일) | 예산 | 비고 |
| --- | --- | --- |
| LCP | 2.5초 이하, 광고 켬 그룹이 끔 그룹보다 300ms 넘게 느려지지 않음 | GTM 08 중단 기준 K3 |
| CLS | 0.1 이하 | 슬롯 높이 고정(4.3) |
| INP | 200ms 이하 | 광고 스크립트가 메인 스레드를 오래 잡지 않는지 확인 |
| 광고 슬롯 | 화면당 1개, 첫 화면 밖 | |
| 금지 경로의 AdSense 요청 | 0건 | 개발자 도구 네트워크 탭에서 `googlesyndication` 검색 |

- 인스타그램 인앱 브라우저(iOS·Android)에서 직접 잰다. 데스크톱 Lighthouse만으로 판단하지 않는다.
- Web Vitals 기준: https://web.dev/articles/vitals

## 8. 체크리스트

승인 전

- [ ] 운영 사이트 공개(GTM D1)
- [ ] 개인정보 처리방침 페이지: 제3자 광고 쿠키(Google), 행태정보 수집 도구·사업자·항목·거부 방법, GA4·Pixel 포함, 법률 검토 완료
- [ ] 이용약관 페이지
- [ ] 사용 안내·FAQ·소개 등 원본 콘텐츠 페이지
- [ ] `NEXT_PUBLIC_ADSENSE_CLIENT` 설정 뒤 `https://santacut.me/ads.txt` 응답 확인
- [ ] 사이트 소유권 확인(메타 태그 `metadata.other` 또는 `ads.txt`)
- [ ] 푸터에 처리방침·약관 링크

구현

- [x] `NEXT_PUBLIC_ADSENSE_CLIENT`·`NEXT_PUBLIC_ADSENSE_SLOT`가 없으면 광고 슬롯을 그리지 않음(Production에만 등록)
- [x] 로더는 슬롯 컴포넌트 안 `next/script`, `strategy="lazyOnload"`, 루트 레이아웃에는 없음
- [ ] 수동 광고 단위만 사용, 자동 광고 끔, 자동 광고 페이지 제외 목록에 금지 경로 등록
- [x] 금지 경로(`/start` `/prepare` `/upload` `/join` `/review` `/analysis` `/result` `/s/*` `/classic` `/original` `/post-office`)에 슬롯 없음. 랜딩 `/`는 시즌 중(12/24까지) 슬롯 없음
- [x] 첫 방문 UTM이 `utm_medium=paid_social`이면 클라이언트에 저장하고, 그 브라우저는 모든 경로에서 영구 `ads_off`(GTM 03 G5)
- [x] 코호트 `ads_on`/`ads_off` 배정, `ads_off`면 슬롯 미표시, GA4 페이지 설정에 `ads_cohort` 기록
- [x] 경로 변경마다 `<ins>` 새로 만들고 `push` 1회
- [x] 슬롯 높이 고정, 첫 화면 밖, 버튼과 24px 이상 간격, `광고` 라벨
- [ ] 광고 요청 URL에 토큰·ID·닉네임 쿼리 없음

배포 전후 확인

- [ ] 공유 페이지 CSP 변경 없음(`SharePageRenderer.kt`, `ShareApiTest` 통과)
- [ ] 프론트에 CSP를 넣었다면 nonce 방식, Report-Only로 먼저 확인
- [ ] 인앱 브라우저에서 LCP·CLS·INP 예산 확인
- [ ] 금지 경로에서 `googlesyndication` 요청 0건
- [ ] EEA·영국·스위스 메시지(구글 CMP) 켬 또는 끄기로 한 결정 기록
- [ ] 중단 절차 확인: Vercel Production에서 `NEXT_PUBLIC_ADSENSE_CLIENT` 삭제 → 재배포 → 광고 사라짐
