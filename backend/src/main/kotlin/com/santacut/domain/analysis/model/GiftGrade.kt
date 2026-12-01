package com.santacut.domain.analysis.model

/**
 * 「팩폭 산타」 선물 판정 등급. 총점(100분의 1점) 구간으로 나눈다. 기존 [ScoreVerdict]·순위·배지 경계와는 따로 간다.
 *
 * @property label 카드에 찍는 등급 이름
 * @property stamp 도장 문구. 등급의 온도를 말한다.
 * @property shareText 서버가 고정한 공유 문구 틀. [SCORE_SLOT]에 총점 표시가 들어간다(없는 등급도 있다). 끝에 해시태그(#산타컷 #[tag])가 붙는다.
 * @property temperature 팩폭 작가에게 보내는 등급 온도(넉넉한 통과, 아슬아슬 통과, 내년 유망주, 내년 다크호스, 애정 어린 놀림)
 * @property range 리캡 컷 표에 찍는 점수 구간 표시("90+", "≤49")
 * @property detail 리캡 컷 표에 붙는 구간 고정 문구. 서버 상수다.
 * @property tag 결론 카드의 해시태그 낱말(공백 없음)
 */
enum class GiftGrade(
    val label: String,
    val stamp: String,
    val shareText: String,
    val temperature: String,
    val range: String,
    val detail: String,
    val tag: String,
) {
    PREMIUM("굴뚝 프리패스", "산타 최애", "산타가 내 단톡방 다 읽고도 {점수}점 줌. 이게 인성이다. 너도 까봐.", "넉넉한 통과", "90+", "산타가 문 열어둠", "굴뚝프리패스"),
    GIFT_DEPARTED("썰매 탑승 완료", "선물 실었다", "산타가 내 단톡방 다 읽음. {점수}점, 선물 실림. 넌 읽히면 뭐 나올지 궁금함.", "넉넉한 통과", "75~89", "썰매 짐칸 예약됨", "썰매탑승완료"),
    SCRAPED_THROUGH("굴뚝에 걸쳐서 통과", "겨우 실었다", "산타가 내 단톡방 다 읽음. {점수}점, 굴뚝에 걸쳐서 겨우 통과. 넌 넘냐?", "아슬아슬 통과", "65~74", "바지 걸렸는데 통과", "걸쳐서통과"),
    ONE_STEP_SHORT("내년 맨 앞줄 대기", "아깝다 진짜", "산타가 내 단톡방 다 읽음. {점수}점, 내년 맨 앞줄 대기래. 너는 몇 점 나오나 보자.", "내년 유망주", "55~64", "대기표 맨 앞 장 뽑음", "내년맨앞줄"),
    OFF_LIST("내년 다크호스", "판 뒤집을 상", "산타가 내 단톡방 다 읽고 별표 쳐 감. {점수}점, 내년 다크호스래. 너도 읽혀 봐.", "내년 다크호스", "50~54", "산타가 별표 쳐 둠", "내년다크호스"),
    COAL("대기만성형", "크게 될 상", "산타가 내 단톡방 다 읽더니 대기만성형이래. 크게 될 상이라는데 그게 언제냐. 너도 읽혀 봐.", "애정 어린 놀림", "≤49", "늦게 터지는 타입", "대기만성형"),
    ;

    /**
     * 총점 표시 [scoreText]를 넣고 해시태그(#산타컷 #구간 태그)를 붙인 공유 문구. 결론 카드의 해시태그와 같다.
     * 둘이 나눈 대화([groupChat]이 false)면 '단톡방'을 '갠톡'으로 바꾼다. 1:1 대화를 올리고 '내 단톡방 다 읽음'이라 공유하지 않게 한다. 모르면(null) 그대로다.
     */
    fun shareTextWith(scoreText: String, groupChat: Boolean? = null): String {
        val text = shareText.replace(SCORE_SLOT, scoreText).let { filled -> if (groupChat == false) filled.replace(GROUP_ROOM, ONE_ON_ONE_ROOM) else filled }
        return text + HASHTAG_SEPARATOR + BRAND_TAG + HASHTAG_SEPARATOR + HASH + tag
    }

    companion object {
        /** 공유 문구 틀에서 총점 표시가 들어갈 자리. */
        const val SCORE_SLOT = "{점수}"
        private const val GROUP_ROOM = "단톡방"
        private const val ONE_ON_ONE_ROOM = "갠톡"
        private const val HASHTAG_SEPARATOR = " "
        private const val HASH = "#"
        private const val BRAND_TAG = "#산타컷"
        private const val PREMIUM_FROM = 9000
        private const val GIFT_DEPARTED_FROM = 7500
        private const val SCRAPED_THROUGH_FROM = GiftVerdict.CUT_HUNDREDTHS
        private const val ONE_STEP_SHORT_FROM = 5500
        private const val OFF_LIST_FROM = 5000

        /** [hundredths](총점, 100분의 1점)가 든 등급. 9000 이상 굴뚝 프리패스부터 4999 이하 대기만성형까지다. */
        fun of(hundredths: Int): GiftGrade = when {
            hundredths >= PREMIUM_FROM -> PREMIUM
            hundredths >= GIFT_DEPARTED_FROM -> GIFT_DEPARTED
            hundredths >= SCRAPED_THROUGH_FROM -> SCRAPED_THROUGH
            hundredths >= ONE_STEP_SHORT_FROM -> ONE_STEP_SHORT
            hundredths >= OFF_LIST_FROM -> OFF_LIST
            else -> COAL
        }
    }
}
