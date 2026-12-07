package com.santacut.domain.roast.model

/**
 * 작업 하나의 팩폭 작가 호출 준비물. 작업 성공이 제출 원문(페이로드)을 지우므로, 원문을 읽는 작가 입력 조립은 작업을 끝내기 전에 해 둔다.
 *
 * @property jobId 로그에 남길 작업 ID
 * @property fallback 서버 대체 문장만으로 만든 결과. 작가를 기다리는 동안 먼저 저장하고, 작가가 실패하면 그대로 완성본이 된다.
 * @property brief 작가 입력. 작가가 꺼졌거나 입력을 조립하지 못했으면 null이고 작가를 부르지 않는다.
 */
class RoastPlan(val jobId: String, val fallback: RoastDraft, val brief: RoastBrief?)
