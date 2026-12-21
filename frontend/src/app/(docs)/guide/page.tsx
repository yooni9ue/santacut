import type { Metadata } from "next";
import Link from "next/link";
import { DocShell } from "../doc-shell";

export const metadata: Metadata = {
  title: "사용 안내 | 산타컷",
  description: "카카오톡 대화 내보내기 방법(아이폰·안드로이드·PC), 파일 올리는 법, 결과 보는 법을 차례대로 안내해요.",
};

export default function GuidePage() {
  return <DocShell kicker="HOW TO USE" title="산타컷 사용 안내" intro="대화 파일 하나만 준비하면 돼요. 카카오톡에서 대화를 내보내고, 파일을 올리고, 결과를 받는 순서를 차례대로 알려 드릴게요." adSlot>
    <section aria-labelledby="guide-export">
      <h2 id="guide-export">1. 카카오톡 대화 내보내기</h2>
      <p>심사받고 싶은 대화방을 골라 대화 내용을 텍스트(TXT) 파일로 저장해요. 내가 참여한 대화방이면 1:1 대화도, 단체 대화방도 괜찮아요. 메뉴 이름과 위치는 카카오톡 버전에 따라 조금 다를 수 있어요.</p>
      <h3>아이폰</h3>
      <ol>
        <li>심사받을 대화방에 들어가 오른쪽 위 메뉴(≡)를 눌러요.</li>
        <li>아래쪽 톱니바퀴(설정)를 누르고 &lsquo;대화 내용 내보내기&rsquo;를 골라요.</li>
        <li>&lsquo;텍스트만 보내기&rsquo;를 고른 뒤, 공유 창에서 &lsquo;파일에 저장&rsquo;을 눌러 TXT 파일을 저장해요.</li>
      </ol>
      <h3>안드로이드</h3>
      <ol>
        <li>심사받을 대화방에 들어가 오른쪽 위 메뉴(≡)를 눌러요.</li>
        <li>아래쪽 톱니바퀴(설정)를 누르고 &lsquo;대화 내용 내보내기&rsquo;를 골라요.</li>
        <li>&lsquo;텍스트만 보내기&rsquo;를 고른 뒤, 기기에 저장하거나 나에게 보내기로 TXT 파일을 받아요.</li>
      </ol>
      <h3>PC(윈도우·맥)</h3>
      <ol>
        <li>PC 카카오톡에서 심사받을 대화방 창을 열어요.</li>
        <li>오른쪽 위 메뉴(≡)에서 &lsquo;대화 내용&rsquo; → &lsquo;대화 내보내기&rsquo;를 골라요.</li>
        <li>저장할 위치를 정하면 TXT 파일이 만들어져요.</li>
      </ol>
      <p className="doc-note">파일이 ZIP으로 받아졌다면 압축을 풀어 안에 있는 TXT 파일을 골라 주세요. 산타컷은 UTF-8 텍스트 파일만 읽고, ZIP·CSV 파일은 받지 않아요. 지금은 카카오톡 대화만 올릴 수 있어요.</p>
    </section>

    <section aria-labelledby="guide-file">
      <h2 id="guide-file">2. 올릴 수 있는 파일</h2>
      <ul>
        <li>카카오톡에서 내보낸 대화 TXT 파일, 20MB 이하</li>
        <li>올해 1월 1일부터의 대화를 읽어요. 내 메시지는 2,000개, 상대방을 포함하면 6,000개까지 쓰고, 이보다 많으면 달마다 고르게 골라요.</li>
        <li>심사는 내가 보낸 메시지로만 해요. 올해 보낸 메시지가 너무 적으면 근거가 부족해 결과가 나오지 않을 수 있어요.</li>
      </ul>
    </section>

    <section aria-labelledby="guide-upload">
      <h2 id="guide-upload">3. 파일 올리고 심사받기</h2>
      <ol>
        <li><strong>기록 고르기</strong>: 첫 화면에서 &lsquo;내 기록으로 심사 시작하기&rsquo;를 누르고 카카오톡 대화를 골라요.</li>
        <li><strong>파일 선택</strong>: 저장해 둔 TXT 파일을 고르면 대화 참여자 목록이 나와요. 이 목록에서 내 이름을 골라 주세요. 이 이름으로 보낸 메시지만 심사해요. 이 단계까지는 파일이 서버로 가지 않아요.</li>
        <li><strong>참가 정보 등록</strong>: 결과와 랭킹에 쓸 닉네임과 사는 지역(시·군·구)을 등록해요. 닉네임은 등록한 뒤 바꿀 수 없어요.</li>
        <li><strong>마지막 확인</strong>: 대화 내용이 어떻게 처리되는지 읽고 동의하면 파일을 전송하고 심사가 시작돼요.</li>
        <li><strong>심사 기다리기</strong>: AI 산타가 대화를 읽고 점수와 카드를 만드는 동안 진행 상황이 화면에 보여요.</li>
      </ol>
      <p className="doc-note">상대방 메시지도 맥락을 이해하려고 AI에 함께 전달돼요(이름은 &lsquo;상대&rsquo;로 바꿔요). 상대가 원하지 않을 만한 대화방은 올리지 말아 주세요.</p>
    </section>

    <section aria-labelledby="guide-result">
      <h2 id="guide-result">4. 결과 보는 법</h2>
      <ul>
        <li><strong>점수와 판정</strong>: 총점이 65점 이상이면 착한 아이, 아래면 내년이 기대되는 유망주예요.</li>
        <li><strong>리캡 카드</strong>: 착한 짓과 나쁜 짓, 산타의 판정을 카드로 넘겨 봐요. 순위가 나오면 결과 카드를 이미지로 저장하거나 공유할 수 있어요.</li>
        <li><strong>순위와 선물 도착 예정일</strong>: 전체 참가자 중 내 등수와, 착한 아이라면 선물이 도착할 예정 시각을 보여 줘요. 순위는 다른 참가자의 결과에 따라 바뀔 수 있어요.</li>
        <li><strong>결과 링크 공유</strong>: 링크를 만들어 친구에게 보내면 받은 사람도 리캡 카드를 볼 수 있어요.</li>
      </ul>
      <p>같은 닉네임으로 파일을 다시 올리면 다시 심사받을 수 있어요. 궁금한 점은 <Link href="/faq">자주 묻는 질문</Link>에서 확인해 주세요.</p>
      <Link className="doc-cta" href="/start">내 기록으로 심사 시작하기 ↗</Link>
    </section>
  </DocShell>;
}
