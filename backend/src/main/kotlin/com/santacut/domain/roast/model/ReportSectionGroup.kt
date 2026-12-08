package com.santacut.domain.roast.model

/**
 * 장문 보고서를 나눠 쓰는 묶음(recap-report 프롬프트 7판). 세 묶음을 같은 입력으로 동시에 부르고(입력의 write_sections가 묶음의 절 key다),
 * 끝난 묶음부터 저장해 보여 준다. 보고서는 판결 묶음([LEAD])이 저장돼야 보이고, 판결 묶음이 끝내 실패하면 보고서 없이 둔다.
 * 다른 묶음이 실패하면 그 절 없이 보고서를 마친다.
 *
 * @property sections 이 묶음이 쓰는 절([ReportSectionKind] 순서)
 * @property writesHead 제목과 요약 줄도 쓰는지. 판결 묶음만 쓴다.
 * @property length 이 묶음의 제목·요약·한 줄 판정·근거 칩·문단을 더한 글자 수 범위. 보고서 전체 범위(2,000~7,000자)를 절 수에 맞춰 나눈 값이다(절 하나에 300~1,100자, 판결 묶음은 제목·요약 몫을 더한다).
 * @property outputShare 보고서 한 번의 어림 출력 토큰 가운데 이 묶음 호출 몫(비용 예약). 세 몫을 더하면 1이다.
 */
enum class ReportSectionGroup(val sections: List<ReportSectionKind>, val writesHead: Boolean, val length: IntRange, val outputShare: Double) {
    LEAD(listOf(ReportSectionKind.RULING, ReportSectionKind.SCORES), true, 700..2800, 0.4),
    DEEDS(listOf(ReportSectionKind.NICE, ReportSectionKind.NAUGHTY), false, 600..2200, 0.3),
    EVIDENCE(listOf(ReportSectionKind.SCENES, ReportSectionKind.ADVICE), false, 600..2200, 0.3),
    ;

    /** 이 묶음의 절 key(보고서 순서). */
    fun keys(): List<String> = sections.map(ReportSectionKind::key)
}
