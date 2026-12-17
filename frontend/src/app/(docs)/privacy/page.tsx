import type { Metadata } from "next";
import { SITE_CONTACT_EMAIL } from "@/lib/site";
import { DocShell } from "../doc-shell";

export const metadata: Metadata = {
  title: "개인정보 처리방침 | 산타컷",
  description: "산타컷이 어떤 정보를 왜 처리하고 언제 지우는지, 광고·분석 도구와 국외 이전을 안내합니다.",
};

export default function PrivacyPage() {
  return <DocShell kicker="PRIVACY POLICY" title="개인정보 처리방침" updated="시행일 2026년 12월 18일" intro={<>산타컷(이하 &lsquo;서비스&rsquo;)은 이용자의 개인정보를 소중히 다루며, 「개인정보 보호법」에 따라 어떤 정보를 왜 처리하고 언제 지우는지 아래와 같이 알려 드립니다.</>}>
    <section aria-labelledby="privacy-items">
      <h2 id="privacy-items">1. 처리하는 개인정보와 목적</h2>
      <h3>참가 등록</h3>
      <ul>
        <li>항목: 닉네임, 사는 지역(시·도와 시·군·구). 상세 주소는 받지 않습니다.</li>
        <li>목적: 결과와 랭킹 표시, 선물 도착 예정 시각 계산</li>
      </ul>
      <h3>대화 파일 분석</h3>
      <ul>
        <li>항목: 이용자가 올린 대화 내보내기 파일(카카오톡 대화 TXT 등)과 그 안의 메시지, 대화에 나오는 참여자 이름, 이용자가 본인으로 고른 이름</li>
        <li>목적: 산타 점수 채점, 결과 카드 문장 작성</li>
        <li>올해 1월 1일 0시(한국 시각)부터의 대화 중 본인 메시지 2,000개, 상대방을 포함해 6,000개까지만 쓰며, 이보다 많으면 달마다 고르게 골라 씁니다.</li>
        <li>파일 이름은 저장하지 않습니다.</li>
      </ul>
      <h3>분석 결과</h3>
      <ul>
        <li>항목: 항목별 점수와 총점, 판정, 순위와 도착 예정 시각, 결과 카드 문장(본인 메시지 일부 인용이 들어갈 수 있음), 산타 조서 집계값과 문구 톤 플래그, 상대방 메시지에서 센 개수(대화방 말풍선 수, 참여자 수, 시간대별 개수, 내 입버릇을 상대가 쓴 횟수)</li>
        <li>목적: 결과 화면, 리캡 카드, 랭킹, 공유 링크 제공</li>
        <li>상대방 메시지의 원문과 이름은 보관하지 않습니다.</li>
      </ul>
      <h3>자동으로 만들어지는 정보</h3>
      <ul>
        <li>참가 세션 쿠키: 새로고침해도 참가 정보를 이어서 쓰기 위해 사용합니다.</li>
        <li>보안 쿠키: 다른 사이트가 이용자 몰래 요청을 보내지 못하도록 막는 데 사용합니다.</li>
        <li>방문 기록: 아래 6절의 분석 도구가 수집합니다.</li>
      </ul>
    </section>

    <section aria-labelledby="privacy-retention">
      <h2 id="privacy-retention">2. 보관 기간과 파기</h2>
      <ul>
        <li><strong>원본 파일과 본인 이름</strong>: 파일 검증이 끝나면 바로 지우고, 어떤 경우에도 올린 뒤 24시간 안에 삭제합니다.</li>
        <li><strong>대화 내용(상대방 메시지 포함)과 참여자 이름</strong>: 채점 작업에만 쓰고, 작업이 끝나면 성공·실패와 관계없이 지웁니다.</li>
        <li><strong>참가 정보와 분석 결과</strong>: 서비스 종료일인 2026년 12월 31일까지 보관하고, 종료 후 지체 없이 파기합니다.</li>
        <li><strong>서버 백업</strong>: 장애 복구용 백업 사본은 최대 21일 동안 보관된 뒤 자동으로 삭제됩니다.</li>
      </ul>
      <p>전자 파일은 복구할 수 없는 방법으로 삭제합니다.</p>
    </section>

    <section aria-labelledby="privacy-ai">
      <h2 id="privacy-ai">3. AI 분석과 개인정보 국외 이전</h2>
      <p>점수 채점과 결과 문장 작성을 위해 대화 내용을 Google의 AI(Gemini)로 보냅니다.</p>
      <ul>
        <li>이전받는 자: Google LLC</li>
        <li>이전 국가: 미국 등 Google이 서버를 운영하는 국가</li>
        <li>이전 항목: 고른 대화방의 올해 메시지(본인 메시지와 상대방 메시지). 참여자 이름은 보내지 않고 &lsquo;나&rsquo;, &lsquo;상대&rsquo;(단체 대화는 &lsquo;상대1&rsquo;, &lsquo;상대2&rsquo;)로 바꿔 보냅니다.</li>
        <li>이전 시기와 방법: 이용자가 동의하고 분석을 요청할 때 암호화된 네트워크로 전송합니다.</li>
        <li>이용 목적: 점수 채점과 결과 카드 문장 작성</li>
        <li>보관: 산타컷은 채점이 끝나면 작업 데이터를 지웁니다. Google 측 처리는 Google의 Gemini API 약관을 따릅니다.</li>
      </ul>
      <p>점수는 본인 메시지만 평가합니다. 상대방 메시지는 본인 말의 뜻을 이해하기 위한 맥락으로만 함께 보냅니다. 국외 이전에 동의하지 않으면 분석을 이용할 수 없습니다.</p>
    </section>

    <section aria-labelledby="privacy-share">
      <h2 id="privacy-share">4. 공개되는 정보와 제3자 제공</h2>
      <ul>
        <li>닉네임, 점수, 순위, 판정은 결과와 랭킹 화면에 공개될 수 있습니다.</li>
        <li>이용자가 공유 링크를 만들면 링크를 받은 사람은 누구나 리캡 카드를 볼 수 있습니다.</li>
        <li>대화 원문과 상대방 이름은 결과에 공개하지 않습니다.</li>
        <li>법령에 따른 경우를 빼고 개인정보를 제3자에게 제공하지 않습니다.</li>
      </ul>
    </section>

    <section aria-labelledby="privacy-processors">
      <h2 id="privacy-processors">5. 처리 위탁</h2>
      <p>서비스 운영을 위해 아래 업체에 업무를 맡깁니다.</p>
      <table>
        <thead><tr><th scope="col">수탁자</th><th scope="col">맡기는 업무</th></tr></thead>
        <tbody>
          <tr><td>Google LLC</td><td>AI 분석(Gemini), 방문 통계(Google Analytics)</td></tr>
          <tr><td>Amazon Web Services</td><td>서버 운영과 데이터 백업</td></tr>
          <tr><td>Vercel Inc.</td><td>웹 화면 제공</td></tr>
        </tbody>
      </table>
    </section>

    <section aria-labelledby="privacy-ads">
      <h2 id="privacy-ads">6. 광고와 분석 도구</h2>
      <p>산타컷은 서비스 개선과 광고 게재를 위해 아래 제3자 도구를 씁니다. 이 도구들은 쿠키나 기기 식별자로 방문 기록을 모을 수 있습니다. 올리신 대화 파일의 내용은 광고나 분석 도구에 전달하지 않습니다.</p>
      <h3>1) Google Analytics 4</h3>
      <ul>
        <li>수집 사업자: Google LLC</li>
        <li>수집 항목: 방문한 페이지, 방문 시각, 기기·브라우저 정보, 대략적인 위치(국가·도시)</li>
        <li>목적: 방문 통계와 서비스 개선</li>
        <li>거부 방법: 브라우저 쿠키 차단, 또는 Google 애널리틱스 차단 부가 기능(<a href="https://tools.google.com/dlpage/gaoptout" rel="noopener noreferrer" target="_blank">https://tools.google.com/dlpage/gaoptout</a>)</li>
      </ul>
      <h3>2) Google AdSense(광고를 시작한 뒤 적용)</h3>
      <ul>
        <li>수집 사업자: Google LLC와 Google이 허용한 광고 사업자</li>
        <li>수집 항목: 방문한 페이지, 광고 노출·클릭 기록, 기기·브라우저 정보, IP 주소, 쿠키·광고 식별자</li>
        <li>목적: 광고 게재, 맞춤 광고, 광고 성과 측정</li>
        <li>Google을 포함한 제3자 광고 사업자는 쿠키를 써서 이용자의 이 사이트와 다른 사이트 방문 기록을 바탕으로 광고를 보여 줍니다. Google의 광고 쿠키 사용 방식은 <a href="https://policies.google.com/technologies/ads" rel="noopener noreferrer" target="_blank">https://policies.google.com/technologies/ads</a>에서 확인할 수 있습니다.</li>
        <li>거부 방법: Google 광고 설정(<a href="https://adssettings.google.com" rel="noopener noreferrer" target="_blank">https://adssettings.google.com</a>)에서 맞춤 광고를 끄거나, <a href="https://www.aboutads.info" rel="noopener noreferrer" target="_blank">https://www.aboutads.info</a>에서 다른 광고 사업자의 맞춤 광고를 끌 수 있습니다. 브라우저 설정에서 쿠키를 차단해도 됩니다.</li>
      </ul>
      <h3>3) 국외 이전</h3>
      <ul>
        <li>위 도구는 Google LLC(미국)가 운영하며, 수집 정보는 미국 등 해외 서버에 저장될 수 있습니다.</li>
      </ul>
    </section>

    <section aria-labelledby="privacy-rights">
      <h2 id="privacy-rights">7. 이용자의 권리와 행사 방법</h2>
      <p>이용자는 언제든지 자신의 개인정보를 열람하거나 정정·삭제·처리 정지를 요구할 수 있습니다. 아래 문의처로 닉네임과 함께 요청하시면 확인 후 지체 없이 처리합니다.</p>
      <p>삭제를 요청하면 참가 정보, 세션, 분석 작업과 남아 있는 원본 파일, 평가, 순위 기록, 공유 링크가 모두 지워지며 되돌릴 수 없습니다. 이미 저장하거나 다른 사람에게 보낸 공유 이미지는 회수할 수 없습니다.</p>
    </section>

    <section aria-labelledby="privacy-safety">
      <h2 id="privacy-safety">8. 안전성 확보 조치</h2>
      <ul>
        <li>모든 통신은 HTTPS로 암호화합니다.</li>
        <li>원본 파일은 외부에 공개되지 않는 서버 저장 공간에만 두고 검증이 끝나면 지웁니다.</li>
        <li>AI에 보내는 요청문, 이용자 메시지, AI 응답은 서버 로그에 남기지 않습니다.</li>
        <li>공개 결과와 공유 링크에는 대화 원문을 싣지 않습니다.</li>
      </ul>
    </section>

    <section aria-labelledby="privacy-contact">
      <h2 id="privacy-contact">9. 개인정보 보호책임자와 문의처</h2>
      <ul>
        <li>개인정보 보호책임자: 산타컷 운영자</li>
        <li>문의: <a href={`mailto:${SITE_CONTACT_EMAIL}`}>{SITE_CONTACT_EMAIL}</a></li>
      </ul>
      <p>개인정보 침해에 대한 상담이 필요하면 개인정보침해 신고센터(국번 없이 118, privacy.kisa.or.kr)나 개인정보 분쟁조정위원회(1833-6972, www.kopico.go.kr)에 문의할 수 있습니다.</p>
    </section>

    <section aria-labelledby="privacy-changes">
      <h2 id="privacy-changes">10. 처리방침의 변경</h2>
      <p>이 처리방침은 2026년 12월 18일부터 적용합니다. 내용이 바뀌면 이 페이지에 변경 내용과 시행일을 알립니다.</p>
    </section>
  </DocShell>;
}
