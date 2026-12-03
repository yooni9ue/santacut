"use client";

import { useRef } from "react";
import { LogoStar } from "@/components/logo-star";

function SantaSeal() {
  return (
    <svg viewBox="0 0 160 160" fill="none" aria-hidden="true">
      <defs><filter id="pencil-santa" x="-10%" y="-10%" width="120%" height="120%"><feTurbulence type="fractalNoise" baseFrequency="0.045" numOctaves="2" seed="7" result="noise" /><feDisplacementMap in="SourceGraphic" in2="noise" scale="1.6" xChannelSelector="R" yChannelSelector="G" /></filter></defs>
      <g filter="url(#pencil-santa)" strokeLinecap="round" strokeLinejoin="round">
      <path d="M40 65 67 18c5-8 15-8 21 0l30 43" fill="#d43c2e" stroke="#163e34" strokeWidth="3" />
      <path d="m76 20 33 7 11 30" stroke="#163e34" strokeWidth="3" strokeLinecap="round" />
      <circle cx="121" cy="59" r="11" fill="#fff9ec" stroke="#163e34" strokeWidth="3" />
      <path d="M37 74c-8 14-6 41 7 53 10 11 25 20 36 24 19-8 39-22 42-44 2-12 0-24-5-33" fill="#fff9ec" stroke="#163e34" strokeWidth="3" />
      <rect x="36" y="57" width="83" height="25" rx="12" fill="#fff9ec" stroke="#163e34" strokeWidth="3" />
      <path d="M54 83v19c0 17 50 17 50 0V83" fill="#f4c4a0" />
      <path d="M62 91h5m23 0h5" stroke="#163e34" strokeWidth="4" strokeLinecap="round" />
      <ellipse cx="79" cy="101" rx="9" ry="7" fill="#df6b50" />
      <path d="M79 108c-10-11-24-7-25 5 9 6 19 4 25-5Zm0 0c10-11 24-7 25 5-9 6-19 4-25-5Z" fill="#fff9ec" stroke="#163e34" strokeWidth="2" />
      <path d="M72 127c5 4 10 4 15 0" stroke="#163e34" strokeWidth="2" strokeLinecap="round" />
      <path d="m45 32 5-8m-13 0-3-6m98 93 8 2" stroke="#c65a42" strokeWidth="2" />
      </g>
    </svg>
  );
}

const steps = [
  ["01", "올해의 기록을 꺼내요", "카카오톡 대화 TXT을 준비해 주세요."],
  ["02", "산타의 심사를 기다려요", "AI 산타가 기록을 읽고 나만의 점수와 유쾌한 판정을 만들어요."],
  ["03", "내 선물은 언제 올까요?", "통합 순위로 달라지는 선물 도착 예정일을 확인하고 공유해요."],
];

export default function Home() {
  const noticeRef = useRef<HTMLDialogElement>(null);
  return (
    <div className="site-shell sketch-theme">
      <div className="airmail-border" />
      <header className="site-header">
        <a className="wordmark" href="#" aria-label="산타컷 홈"><span className="brand-star"><LogoStar /></span> 산타컷<span className="wordmark-en">SANTA CUT</span></a>
        <a href="#how-it-works" className="header-link">산타컷 이용 방법 <span>↗</span></a>
      </header>

      <main>
        <section className="hero" aria-labelledby="hero-title">
          <div className="hero-copy">
            <div className="eyebrow"><span /> NORTH POLE POST OFFICE <span className="edition">2026 EDITION</span></div>
            <div className="invitation"><span aria-hidden="true"><svg aria-hidden="true" width="1em" height="1em" viewBox="0 0 24 24" fill="none"><rect x="2" y="5" width="20" height="14" rx="2" stroke="currentColor" strokeWidth="2" /><path d="m3 7 9 7 9-7" stroke="currentColor" strokeWidth="2" /></svg></span> 산타 심사 초대장이 도착했어요</div>
            <h1 id="hero-title">너 올해<br /><span className="title-red">산타컷</span> <span className="title-outline">통과</span><br />가능<span className="question-mark">?</span><svg className="title-spark sketch-star" viewBox="0 0 60 60" fill="none" aria-hidden="true"><path d="m31 4 4 17 18-5-13 15 15 11-20-2-6 17-5-18-19 4 14-14L9 14l17 8Z" stroke="currentColor" strokeWidth="2" strokeLinejoin="round"/><path d="m29 9 3 16 15-5" stroke="currentColor" strokeWidth="1" /></svg></h1>
            <p className="hero-description">내 기록으로 받는 산타 점수,<br />그리고 나의 선물 도착 예정일.</p>

          </div>

          <div className="hero-art" aria-label="산타 심사 결과 예시: 97.82점, 산타 친자 의혹">
            <svg className="sketch-doodles" viewBox="0 0 360 390" fill="none" aria-hidden="true"><path d="m9 45 5 9 10 2-8 7 1 11-9-6-9 4 3-10-6-8 11-1Zm319 269 6 13 14 1-11 10 3 14-13-7-12 8 2-15-11-9 15-2Z" stroke="#b85c43" strokeWidth="1.8" strokeLinejoin="round"/><path d="m18 102-7 4m15 4-3 7m310 151 8-5m-1 15 11 2" stroke="#7c8c70" strokeWidth="2" strokeLinecap="round"/></svg>
            <div className="postmark"><span>SANTA CLAUS</span><strong>DEC<br />25</strong><span>SPECIAL DELIVERY</span></div>
            <div className="envelope"><div className="envelope-lines" /><span className="envelope-label">TO. 올해도 열심히 산 너에게</span></div>
            <article className="result-ticket"><span className="sketch-tape" aria-hidden="true" />
              <div className="ticket-top"><span>SANTA’S OFFICIAL REPORT</span><span className="example-label">예시 결과</span></div>
              <div className="ticket-heading"><div><p>2026 산타 자격 심사</p><h2>산타 친자 의혹</h2></div><div className="santa-icon"><SantaSeal /></div></div>
              <div className="ticket-score"><span>97.82</span><span className="score-unit">/ 100</span><span className="passed-stamp">산타컷<br /><b>PASS</b></span></div>
              <p className="verdict">“이 정도면 선물 말고 상속을 기다려라.”</p>
              <div className="ticket-perforation"><span /><span /></div>
              <div className="ticket-delivery"><div><span className="small-label">선물 도착 예정</span><strong>12월 25일 <span>오전 01:03</span></strong></div><span className="gift-icon" aria-hidden="true"><LogoStar /></span></div>
              <div className="ticket-bottom"><span>수신인 &nbsp; 루돌프인턴 님</span><span className="barcode" aria-hidden="true" /></div>
            </article>
            <div className="art-caption"><svg viewBox="0 0 55 50" fill="none" aria-hidden="true"><path d="M50 44C23 43 14 32 17 8m-11 12L17 6l13 12" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round"/></svg> 올해의 나는 어느 쪽일까?</div>
            <span className="north-pole-tag">CHECKED TWICE. JUDGED ONCE.</span>
          </div>
        </section>

        <div className="ticker" aria-hidden="true"><div>기록은 거짓말을 안 하니까 <span><LogoStar /></span> 산타는 지금 심사 중 <span><LogoStar /></span> 선물에도 순서가 있다 <span><LogoStar /></span> 기록은 거짓말을 안 하니까 <span><LogoStar /></span> 산타는 지금 심사 중 <span><LogoStar /></span></div></div>

        <section className="how-section" id="how-it-works" aria-labelledby="how-title">
          <div className="section-intro"><p className="section-label">HOW TO GET YOUR GIFT</p><h2 id="how-title">선물까지, 딱 세 걸음.</h2><p>기록은 네가 준비해.<br />판정은 산타가 할게.</p></div>
          <div className="steps">{steps.map(([number, title, description]) => <article className="step" key={number}><span className="step-number">{number}</span><h3>{title}</h3><p>{description}</p></article>)}</div>
        </section>

        <section className="delivery-note"><span className="note-star" aria-hidden="true"><LogoStar /></span><div><p className="section-label">A LITTLE NOTE FROM SANTA</p><h2>크리스마스 선물인데,<br className="mobile-break" /> 새해에 도착할 수도.</h2><p>산타도 하루 6시간만 일하거든요. 점수가 높은 순서대로 출발하니까,<br className="desktop-break" /> 내 순위에 따라 선물 도착 예정일도 달라져요.</p></div><span className="note-signature">From,<br /><b>Santa.</b></span></section>
      </main>
      <div className="start-dock"><button className="primary-button" onClick={() => noticeRef.current?.showModal()}>내 산타 점수 알아보기 <span aria-hidden="true">↗</span></button><p className="button-note">카카오톡 대화 기록으로 참여해요</p></div>
      <footer className="site-footer"><a className="footer-brand" href="#"><LogoStar /> 산타컷</a><p>기록으로 웃고, 판정은 가볍게.<br />오락용 AI 해석과 배송 시뮬레이션이며 실제 선물을 배송하지 않습니다.</p><span>© 2026 SANTA CUT</span></footer>
      <dialog ref={noticeRef} className="launch-notice" aria-labelledby="notice-title"><button className="close-button" aria-label="안내 닫기" onClick={() => noticeRef.current?.close()} autoFocus>×</button><span className="notice-star"><LogoStar /></span><p className="section-label">A LETTER FROM SANTA</p><h2 id="notice-title">산타가 심사실을<br />준비하고 있어요.</h2><p>아직 심사는 시작되지 않았어요.<br />데이터 업로드와 AI 심사 기능은 준비 중입니다.</p><button className="primary-button" onClick={() => noticeRef.current?.close()}>알겠어요 <span>↗</span></button></dialog>
    </div>
  );
}
