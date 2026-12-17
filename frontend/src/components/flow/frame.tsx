import Link from "next/link";
import { LogoStar } from "@/components/logo-star";
import { SiteLinks } from "@/components/site-footer";

export function FlowFrame({ children, title, description, back = "/", step, action, registration = false, live = false, holiday = false }: {
  registration?: boolean;
  live?: boolean;
  holiday?: boolean;
  children: React.ReactNode;
  title: React.ReactNode;
  description?: React.ReactNode;
  back?: string;
  step?: number;
  action?: React.ReactNode;
}) {
  return <div className={`flow-app${holiday ? " is-holiday" : ""}`}>
    <header className="flow-header"><Link href={back} className="flow-back" aria-label="이전 단계">←</Link><Link href="/" className="flow-brand">산타<span>컷</span><i><LogoStar /></i></Link><span className="flow-preview-tag">{registration ? "참가 정보 등록" : live ? "파일 분석" : "서비스 안내"}</span></header>
    {step !== undefined && <nav className="flow-stepper" aria-label="진행 단계">{["기록 준비", "참가 정보", "산타 심사"].map((label, index) => <span key={label} aria-current={index === step ? "step" : undefined} className={index <= step ? "is-active" : ""}><b>{index + 1}</b>{label}{index < 2 && <i aria-hidden="true">· · ·</i>}</span>)}</nav>}
    <main className="flow-content"><p className="flow-kicker">SANTA CUT / 2026</p><h1>{title}</h1>{description && <p className="flow-description">{description}</p>}{children}</main>
    <p className="flow-prototype-note">{registration ? "참가 정보는 서버에 저장됩니다. 파일은 마지막 확인과 동의 후 전송됩니다." : live ? "재미로 보는 산타 판정이에요. 실제 선물은 배송되지 않습니다." : "화면의 안내를 확인한 뒤 다음 단계로 진행해 주세요."}</p>
    <SiteLinks className="flow-site-links" />
    {action && <div className="flow-action">{action}</div>}
  </div>;
}

export function NextLink({ href, children, secondary = false }: { href: string; children: React.ReactNode; secondary?: boolean }) {
  return <Link href={href} className={secondary ? "flow-secondary" : "flow-primary"}>{children}<span aria-hidden="true">↗</span></Link>;
}

export function InfoNote({ children }: { children: React.ReactNode }) {
  return <div className="flow-info"><span aria-hidden="true">ⓘ</span><p>{children}</p></div>;
}
