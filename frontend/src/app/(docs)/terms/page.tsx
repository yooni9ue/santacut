import type { Metadata } from "next";
import Link from "next/link";
import { SITE_CONTACT_EMAIL } from "@/lib/site";
import { DocShell } from "../doc-shell";

export const metadata: Metadata = {
  title: "이용약관 | 산타컷",
  description: "산타컷 이용 조건, 재미용 시뮬레이션 고지, 공유 링크, 서비스 종료일과 광고 게재를 안내합니다.",
};

export default function TermsPage() {
  return <DocShell kicker="TERMS OF SERVICE" title="이용약관" updated="시행일 2026년 12월 18일" intro="산타컷을 이용하기 전에 아래 약관을 읽어 주세요. 서비스를 이용하면 이 약관에 동의한 것으로 봅니다.">
    <section aria-labelledby="terms-service">
      <h2 id="terms-service">제1조 서비스 소개</h2>
      <p>산타컷(이하 &lsquo;서비스&rsquo;)은 이용자가 올린 카카오톡 대화 내보내기 파일을 AI가 읽고, 크리스마스 콘셉트의 산타 점수와 판정, 리캡 카드, 랭킹, 선물 도착 예정 시각을 보여 주는 시즌 한정 웹 서비스입니다.</p>
    </section>

    <section aria-labelledby="terms-fun">
      <h2 id="terms-fun">제2조 재미를 위한 시뮬레이션</h2>
      <ol>
        <li>점수와 판정은 AI가 대화를 해석해 만든 오락용 결과입니다. 이용자의 실제 성품이나 인간관계를 평가하거나 증명하지 않습니다.</li>
        <li>선물 도착 예정 시각과 배송 순서는 순위에 따라 계산한 가상의 시뮬레이션입니다.</li>
        <li><strong>서비스는 실제 선물이나 경품을 보내지 않습니다.</strong></li>
      </ol>
    </section>

    <section aria-labelledby="terms-use">
      <h2 id="terms-use">제3조 이용 방법</h2>
      <ol>
        <li>이용자는 닉네임과 사는 지역을 등록하고, 대화 파일을 올린 뒤 AI 분석에 동의해야 결과를 받을 수 있습니다.</li>
        <li>닉네임은 결과와 랭킹에 공개되며 등록한 뒤에는 바꿀 수 없습니다.</li>
        <li>개인정보의 처리는 <Link href="/privacy">개인정보 처리방침</Link>을 따릅니다.</li>
      </ol>
    </section>

    <section aria-labelledby="terms-duty">
      <h2 id="terms-duty">제4조 이용자의 책임</h2>
      <ol>
        <li>이용자는 본인이 참여한 대화만 올려야 하며, 파일에서 본인 이름을 정확히 골라야 합니다.</li>
        <li>올린 대화에는 다른 참여자의 메시지가 들어 있고, 이 메시지도 분석을 위해 AI에 함께 전달됩니다(이름은 &lsquo;상대&rsquo;로 바꿉니다). 다른 사람의 대화를 올리는 데 따른 책임은 이를 올린 이용자에게 있습니다. 상대방이 원하지 않을 만한 대화는 올리지 말아 주세요.</li>
        <li>다른 사람을 사칭하거나 다른 사람의 권리를 침해하는 닉네임을 쓰지 않아야 합니다.</li>
        <li>서비스를 비정상적으로 이용하거나 운영을 방해하면 이용이 제한될 수 있습니다.</li>
      </ol>
    </section>

    <section aria-labelledby="terms-share">
      <h2 id="terms-share">제5조 공유 링크</h2>
      <ol>
        <li>이용자는 결과 화면에서 공유 링크를 만들 수 있습니다. 링크를 받은 사람은 누구나 그 링크의 리캡 카드를 볼 수 있습니다.</li>
        <li>공유 링크는 만든 당시의 결과를 보여 줍니다.</li>
        <li>이용자가 저장하거나 다른 사람에게 보낸 공유 이미지는 서비스가 회수할 수 없습니다.</li>
      </ol>
    </section>

    <section aria-labelledby="terms-end">
      <h2 id="terms-end">제6조 시즌 마감과 서비스 종료</h2>
      <ol>
        <li>파일 업로드와 분석 요청은 <strong>2026년 12월 25일 0시(한국 시각)</strong>에 마감합니다. 마감 뒤에 끝난 분석은 순위에 반영되지 않습니다.</li>
        <li>서비스는 <strong>2026년 12월 31일</strong>에 종료합니다.</li>
        <li>서비스가 끝나면 참가 정보와 분석 결과, 공유 링크를 지체 없이 파기합니다. 원본 파일과 대화 내용은 이보다 먼저, 분석이 끝나는 대로 지웁니다.</li>
      </ol>
    </section>

    <section aria-labelledby="terms-ads">
      <h2 id="terms-ads">제7조 광고 게재</h2>
      <p>서비스 화면에는 Google AdSense 등 제3자 광고가 실릴 수 있습니다. 광고와 관련된 쿠키 사용과 맞춤 광고를 끄는 방법은 <Link href="/privacy">개인정보 처리방침</Link> 6절에 안내합니다. 광고 속 상품이나 서비스는 광고주가 책임지며, 산타컷이 보증하지 않습니다.</p>
    </section>

    <section aria-labelledby="terms-liability">
      <h2 id="terms-liability">제8조 책임의 한계</h2>
      <ol>
        <li>서비스는 무료로 제공되는 오락용 서비스입니다. 서비스는 AI 결과의 정확성을 보증하지 않으며, 결과를 근거로 한 이용자의 판단에 대해 책임지지 않습니다.</li>
        <li>점검, 장애, AI 사용량 한도 등으로 분석이 늦어지거나 일시적으로 멈출 수 있습니다.</li>
        <li>다만 서비스의 고의 또는 중대한 과실로 생긴 손해는 관련 법령에 따릅니다.</li>
      </ol>
    </section>

    <section aria-labelledby="terms-contact">
      <h2 id="terms-contact">제9조 문의</h2>
      <p>약관이나 서비스에 관한 문의는 <a href={`mailto:${SITE_CONTACT_EMAIL}`}>{SITE_CONTACT_EMAIL}</a>로 보내 주세요.</p>
    </section>

    <section aria-labelledby="terms-supplement">
      <h2 id="terms-supplement">부칙</h2>
      <p>이 약관은 2026년 12월 18일부터 적용합니다. 약관이 바뀌면 이 페이지에 변경 내용과 시행일을 알립니다.</p>
    </section>
  </DocShell>;
}
