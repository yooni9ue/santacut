import type { Metadata } from "next";
import Link from "next/link";
import { DocShell } from "../doc-shell";

export const metadata: Metadata = {
  title: "산타컷 소개 | 산타컷",
  description: "카톡 대화로 받는 산타 점수와 선물 도착 예정일. 산타컷이 무엇이고 점수를 어떻게 매기는지 소개해요.",
};

export default function AboutPage() {
  return <DocShell kicker="ABOUT SANTA CUT" title="산타컷은 이런 서비스예요" intro="올해 단톡방에서 나는 착한 아이였을까요? 산타컷은 카카오톡 대화를 AI 산타가 읽고 점수와 판정, 선물 도착 예정일을 알려 주는 크리스마스 시즌 한정 놀이예요." adSlot>
    <section aria-labelledby="about-what">
      <h2 id="about-what">무엇을 하는 서비스인가요</h2>
      <p>카카오톡 대화방에서 내보낸 대화 파일을 올리면, AI가 올해 1월 1일부터 내가 보낸 메시지를 읽고 산타 점수를 매겨요. 결과는 「팩폭 산타」 리캡 카드로 나와요. 올해의 입버릇, 단톡방에서 내 캐릭터, 착한 짓과 아쉬운 말, 산타의 최종 판정까지 카드로 넘겨 보면서 친구들과 웃자고 만든 서비스예요.</p>
      <p>점수 순서대로 산타가 선물을 들고 출발하기 때문에 순위와 선물 도착 예정일도 함께 볼 수 있어요. 물론 실제 선물은 오지 않아요. 진지함은 내려놓고 가볍게 즐겨 주세요.</p>
    </section>

    <section aria-labelledby="about-score">
      <h2 id="about-score">점수는 이렇게 매겨요</h2>
      <p>AI 산타는 내 메시지를 네 가지 항목으로 나눠 채점해요. 항목마다 0~100점을 주고, 정해진 비율로 합쳐 총점을 내요.</p>
      <table>
        <thead><tr><th scope="col">항목</th><th scope="col">비율</th><th scope="col">보는 것</th></tr></thead>
        <tbody>
          <tr><td>공감</td><td>30%</td><td>배려하고 공감하는 말과 행동</td></tr>
          <tr><td>응원</td><td>25%</td><td>구체적으로 격려하고 응원하는 말</td></tr>
          <tr><td>존중</td><td>25%</td><td>상대를 존중하는 말투와 소통</td></tr>
          <tr><td>협력</td><td>20%</td><td>구체적으로 돕고 나누는 모습</td></tr>
        </tbody>
      </table>
      <p>대화에서 근거를 충분히 찾지 못한 항목은 총점에서 빼고, 남은 항목의 비율을 다시 나눠 계산해요. 총점이 <strong>65점 이상이면 &lsquo;착한 아이&rsquo;</strong>로 선물 명단에 오르고, 65점보다 낮으면 내년이 기대되는 유망주가 돼요.</p>
      <p>점수는 내 메시지만 평가해요. 상대방 메시지는 내 말이 어떤 맥락에서 나왔는지 이해하는 데만 써요.</p>
    </section>

    <section aria-labelledby="about-delivery">
      <h2 id="about-delivery">선물 도착 예정일은 어떻게 정해지나요</h2>
      <p>산타는 점수 순위대로, 사는 지역을 따라 썰매를 몰아요. 루돌프의 워라밸을 지키느라 매일 새벽 0시부터 6시까지만 움직이고, 12월 25일부터 31일 사이에 모든 배송을 마치도록 계산해요. 그래서 지역은 상세 주소 없이 시·군·구까지만 받아요.</p>
      <p>도착 예정일은 재미로 보는 시뮬레이션이에요. 날짜가 늦게 나와도 계산 오류는 아니랍니다.</p>
    </section>

    <section aria-labelledby="about-privacy">
      <h2 id="about-privacy">개인정보는 이렇게 다뤄요</h2>
      <ul>
        <li>파일은 참가 등록과 마지막 동의를 마친 뒤에만 서버로 보내요.</li>
        <li>채점을 위해 대화 내용을 Google의 AI(Gemini)로 보내요. 이때 참여자 이름은 &lsquo;나&rsquo;, &lsquo;상대&rsquo;로 바꿔서 보내요.</li>
        <li>원본 파일은 검증이 끝나면 지우고, 늦어도 24시간 안에 삭제해요. 대화 내용은 채점이 끝나면 지워요.</li>
        <li>결과와 랭킹에는 닉네임, 점수, 순위, 판정만 공개돼요. 대화 원문과 상대방 이름은 공개하지 않아요.</li>
      </ul>
      <p>자세한 내용은 <Link href="/privacy">개인정보 처리방침</Link>에 있어요.</p>
    </section>

    <section aria-labelledby="about-season">
      <h2 id="about-season">시즌 일정</h2>
      <ul>
        <li>파일 업로드 마감: 2026년 12월 25일 0시(한국 시각)</li>
        <li>선물 배송 시뮬레이션: 12월 25일~31일 새벽</li>
        <li>서비스 종료: 2026년 12월 31일</li>
      </ul>
      <p>처음이라면 <Link href="/guide">사용 안내</Link>부터 읽어 보세요.</p>
      <Link className="doc-cta" href="/start">내 기록으로 심사 시작하기 ↗</Link>
    </section>
  </DocShell>;
}
