import { render, screen, within } from "@testing-library/react";
import { describe, expect, test } from "vitest";
import { SITE_CONTACT_EMAIL, SITE_PAGES } from "@/lib/site";
import robots from "../robots";
import sitemap from "../sitemap";
import AboutPage from "./about/page";
import FaqPage from "./faq/page";
import GuidePage from "./guide/page";
import PrivacyPage from "./privacy/page";
import TermsPage from "./terms/page";

function footerLinks() {
  const nav = screen.getByRole("navigation", { name: "산타컷 안내" });
  return within(nav).getAllByRole("link").map(link => link.getAttribute("href"));
}

describe("text pages", () => {
  test.each([
    ["/privacy", PrivacyPage, "개인정보 처리방침"],
    ["/terms", TermsPage, "이용약관"],
    ["/about", AboutPage, "산타컷은 이런 서비스예요"],
    ["/guide", GuidePage, "산타컷 사용 안내"],
    ["/faq", FaqPage, "자주 묻는 질문"],
  ])("%s has its heading and links to every text page", (_path, Page, heading) => {
    render(<Page />);
    expect(screen.getByRole("heading", { level: 1, name: heading })).toBeInTheDocument();
    expect(footerLinks()).toEqual(SITE_PAGES.map(page => page.href));
  });

  test("privacy policy carries the Google ad cookie and analytics disclosure", () => {
    const { container } = render(<PrivacyPage />);
    const text = container.textContent ?? "";
    expect(screen.getByRole("heading", { name: "6. 광고와 분석 도구" })).toBeInTheDocument();
    expect(text).toContain("Google을 포함한 제3자 광고 사업자는 쿠키를 써서 이용자의 이 사이트와 다른 사이트 방문 기록을");
    expect(text).toContain("Google Analytics 4");
    expect(text).toContain("Google LLC(미국)");
    expect(screen.getByRole("link", { name: "https://adssettings.google.com" })).toHaveAttribute("href", "https://adssettings.google.com");
    expect(screen.getByRole("link", { name: "https://policies.google.com/technologies/ads" })).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "https://www.aboutads.info" })).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "https://tools.google.com/dlpage/gaoptout" })).toBeInTheDocument();
    expect(text).toContain("Google의 AI(Gemini)");
    expect(text).toContain("24시간");
    expect(screen.getByRole("link", { name: SITE_CONTACT_EMAIL })).toHaveAttribute("href", `mailto:${SITE_CONTACT_EMAIL}`);
  });

  test("terms cover the simulation notice, other people's chats, share links, the end date and ads", () => {
    const { container } = render(<TermsPage />);
    const text = container.textContent ?? "";
    expect(text).toContain("실제 선물이나 경품을 보내지 않습니다");
    expect(text).toContain("다른 사람의 대화를 올리는 데 따른 책임");
    expect(screen.getByRole("heading", { name: "제5조 공유 링크" })).toBeInTheDocument();
    expect(text).toContain("2026년 12월 31일");
    expect(text).toContain("2026년 12월 25일 0시");
    expect(text).toContain("Google AdSense");
  });

  test("about and faq explain the four scoring dimensions and the 65 cut", () => {
    for (const Page of [AboutPage, FaqPage]) {
      const { container, unmount } = render(<Page />);
      const text = container.textContent ?? "";
      for (const part of ["공감", "30%", "응원", "25%", "존중", "협력", "20%", "65점"]) expect(text).toContain(part);
      unmount();
    }
  });

  test("faq answers storage, names and deletion", () => {
    render(<FaqPage />);
    for (const question of ["올린 대화가 저장되나요?", "상대방 이름은 어떻게 되나요?", "점수는 왜 이렇게 나왔나요?", "결과를 지우고 싶어요."]) {
      expect(screen.getByText(question)).toBeInTheDocument();
    }
  });

  test("guide covers each device", () => {
    render(<GuidePage />);
    for (const device of ["아이폰", "안드로이드", "PC(윈도우·맥)"]) expect(screen.getByRole("heading", { name: device })).toBeInTheDocument();
  });
});

describe("crawler files", () => {
  test("robots.txt hides the design samples and points at the sitemap", () => {
    expect(robots()).toEqual({
      rules: { userAgent: "*", allow: "/", disallow: ["/classic", "/original", "/post-office"] },
      sitemap: "https://santacut.me/sitemap.xml",
    });
  });

  test("sitemap.xml lists the home page and the five text pages only", () => {
    expect(sitemap().map(entry => entry.url)).toEqual([
      "https://santacut.me",
      "https://santacut.me/about",
      "https://santacut.me/guide",
      "https://santacut.me/faq",
      "https://santacut.me/terms",
      "https://santacut.me/privacy",
    ]);
  });
});
