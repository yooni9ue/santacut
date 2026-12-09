package com.santacut.domain.roast.model

/**
 * 장문 보고서를 나눠 쓰는 묶음(recap-report 프롬프트 7판). 한 나누기 방식([ReportGrouping])의 묶음들을 같은 입력으로 동시에 부르고(입력의 write_sections가 묶음의 절 key다),
 * 끝난 묶음부터 저장해 보여 준다. 보고서는 판결 절(ruling)을 쓰는 묶음([writesHead])이 저장돼야 보이고, 그 묶음이 끝내 실패하면 보고서 없이 둔다.
 * 다른 묶음이 실패하면 그 절 없이 보고서를 마친다.
 *
 * 기본 나누기([ReportGrouping.SECTION])는 절 하나에 묶음 하나다(판결 묶음 [RULING]만 제목과 요약 줄을 함께 쓴다). 예전 세 묶음([LEAD], [DEEDS], [EVIDENCE])은
 * [ReportGrouping.TRIO]로 고를 수 있다.
 *
 * @property sections 이 묶음이 쓰는 절([ReportSectionKind] 순서)
 * @property writesHead 제목과 요약 줄도 쓰는지. 판결 절을 쓰는 묶음만 쓴다.
 * @property length 이 묶음의 제목·요약·한 줄 판정·근거 칩·문단을 더한 글자 수 범위. 절 하나에 300~1,300자(recap-report 12판 목표 500~900자에 여유를 둔 값)이고,
 *   판결 묶음은 제목·요약 몫을 더한다. 세 묶음 나누기는 보고서 전체 범위(2,000~7,000자)를 절 수에 맞춰 나눈 예전 값 그대로다.
 * @property outputShare 보고서 한 번의 어림 출력 토큰 가운데 이 묶음 호출 몫(비용 예약). 한 나누기의 몫을 더하면 1이다.
 * @property slangPool 이 묶음 호출이 쓸 수 있는 유행어(recap-report 9판, 입력의 slang_pool). 묶음끼리 서로 볼 수 없어 같은 밈이 묶음마다 되풀이되던 것을 막으려고
 *   한 나누기 안에서 [SLANG_PALETTE]를 겹치지 않게 나눴다. 판결·채점 묶음은 판정에 맞는 말, 장부 묶음은 짓에 맞는 말, 증거·권고 묶음은 장면과 감사에 맞는 말을 받는다.
 */
enum class ReportSectionGroup(
    val sections: List<ReportSectionKind>,
    val writesHead: Boolean,
    val length: IntRange,
    val outputShare: Double,
    val slangPool: List<String>,
) {
    RULING(listOf(ReportSectionKind.RULING), true, 400..1600, 0.2, listOf("반박불가", "예?", "Remember November")),
    NICE(listOf(ReportSectionKind.NICE), false, 300..1300, 0.16, listOf("야르", "아뇨아뇨아뇨")),
    NAUGHTY(listOf(ReportSectionKind.NAUGHTY), false, 300..1300, 0.16, listOf("밤티", "뇌절", "억텐")),
    SCENES(listOf(ReportSectionKind.SCENES), false, 300..1300, 0.16, listOf("아우라 파밍", "엄…")),
    SCORES(listOf(ReportSectionKind.SCORES), false, 300..1300, 0.16, listOf("줴줴이야", "현타")),
    ADVICE(listOf(ReportSectionKind.ADVICE), false, 300..1300, 0.16, listOf("라우럴", "아자스")),
    LEAD(listOf(ReportSectionKind.RULING, ReportSectionKind.SCORES), true, 700..2800, 0.4, listOf("반박불가", "줴줴이야", "현타", "예?", "Remember November")),
    DEEDS(listOf(ReportSectionKind.NICE, ReportSectionKind.NAUGHTY), false, 600..2200, 0.3, listOf("야르", "아뇨아뇨아뇨", "밤티", "뇌절", "억텐")),
    EVIDENCE(listOf(ReportSectionKind.SCENES, ReportSectionKind.ADVICE), false, 600..2200, 0.3, listOf("아우라 파밍", "엄…", "라우럴", "아자스")),
    ;

    /** 이 묶음의 절 key(보고서 순서). */
    fun keys(): List<String> = sections.map(ReportSectionKind::key)

    companion object {
        /** recap-report 8판부터 쓰는 유행어 팔레트 전부(프롬프트에 적은 순서). 한 번에 쓰면(묶음 없이) 이 목록을 모두 넘긴다. */
        val SLANG_PALETTE: List<String> = listOf(
            "야르", "줴줴이야", "아뇨아뇨아뇨", "엄…", "예?", "밤티", "아우라 파밍", "뇌절", "억텐", "현타", "반박불가", "라우럴", "Remember November", "아자스",
        )
    }
}
