package com.santacut.domain.prompt.model

import com.santacut.TestRoasts
import com.santacut.domain.roast.model.EvidenceDraft
import com.santacut.domain.roast.model.RoastTextKind
import com.santacut.infrastructure.roast.client.RoastResponseSchema
import org.junit.jupiter.api.Test
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 팩폭 작가 프롬프트 시드. 1판은 사람 이름만 가리는 입력 규칙과 연말 장부·다양성 지시를 담는다.
 * 2판은 1판을 그대로 두고 첫 응답이 떨어지던 까닭(글자 수, 수 세는 말, 목록 밖 인용)과 문장부호·사건 단정·오타 지시를 더한다.
 * 3판은 2판에 v3 말투 규칙(짧은 반말, "근데 "로 여는 뒤집기, 등급 온도)을 더하고, 서버 검증과 같은 글자 수 범위를 준다.
 * 5판은 리캡 덱 스키마(판정 한 줄, 근거 카드, 결론)로 새로 쓰고, 그때 서버 검증과 같은 글자 수 범위를 준다.
 * 6판은 5판에 밈 펀치 마지막 한 줄, 찌르는 관찰형 판정·근거 한 줄, 근거 말풍선 규칙(짧은 반응 금지, 입버릇 칩은 그 입버릇이 든 말풍선)을 더한다.
 * 7판은 6판에 추천 펀치 틀(punch_templates), 판정 한 줄과 마지막 한 줄의 펀치 되풀이 금지, 칩별 말풍선 조건, 완결된 근거 한 줄 끝을 더한다.
 * 8판은 구간별 판정 틀을 모두 싣지 않고 정해 준 틀(verdict_template) 하나만 받게 하고, 칩 방향(kinds), 시간대 칩 말풍선 금지, 대표 사실,
 * 다른 구간 표현·예시 베끼기 금지를 더한다. 베낄 수 있는 구체 예문은 싣지 않는다.
 * 9판은 본인 말 깎인 말(quote_cut_chip_key), 고마워 칩 순서, 살아남은 말 버릇, 라벨 꼴, 칭호 끝말·구간 이름·점수 어긋남, 인격 단정어 규칙을 더한다.
 * 10판은 대표 본인 말(hero_quote_chip_key), 한 버릇 한쪽만, 입버릇 표기 그대로, 같은 뜻 라벨 금지, 사람을 부르는 칭호, 빈칸 조사 받침, 지어낸 유행어 금지를 더한다.
 * 11판은 두 박자 근거 한 줄(관찰 + 펀치, 12~32자), 버릇을 넣은 판정 한 줄(6~24자), 산타의 한마디(santa_memo, 10~40자), 칩 아래 서버 비교 문구를 더한다.
 * 12판은 반말 밈 말투(~함·~임·~각·~중 펀치 끝, 분석조 금지)를 좋은 예·나쁜 예와 함께 주고, 결론 조각을 따로 받는다는 것과 판정 틀 문장 수를 알린다.
 * 15판은 문장 필드마다 후보 두세 개를 배열로 받고, 떨어지는 규칙(사실·안전)과 감점 규칙(맛)을 나눠 알리며, 칩마다 붙여도 되는 줄과 횟수 적은 칩을 주고,
 * 빈 필드만 맡기는 고쳐 쓰기 입력과 덱에 하나만 쓰는 밈 틀(합성 대화로 지은 예)을 알린다.
 * 14판은 놀림을 되살린다: 둘째 박자는 평가가 아니라 놀림·반전·결과이고, 칭찬 카드 한 장은 칭찬을 비틀며, 판정·마지막 한 줄은 산타 말투로 순위 자랑 없이 쓰고, 요즘 밈 틀을 덱에 한 번씩 쓴다.
 * 13판은 판정·펀치 틀을 힌트로 낮추고 이 사람 대화의 구체 낱말로 찌르게 하며, 30~45자 두 문장 근거, 대화 종류(1:1), 잦음·시간대 근거, 음슴체 좋은 예·나쁜 예, 카드끼리 다른 이야기를 알린다.
 */
class RoastPromptSeedTest {
    private val sql: String by lazy { Files.readString(Path.of("src/main/resources/prompts.sql")) }
    private val prompt: String by lazy { contentOf(HEAD) }
    private val second: String by lazy { contentOf(SECOND_HEAD) }
    private val third: String by lazy { contentOf(THIRD_HEAD) }
    private val fourth: String by lazy { contentOf(FOURTH_HEAD) }
    private val fifth: String by lazy { contentOf(FIFTH_HEAD) }
    private val sixth: String by lazy { contentOf(SIXTH_HEAD) }
    private val seventh: String by lazy { contentOf(SEVENTH_HEAD) }
    private val eighth: String by lazy { contentOf(EIGHTH_HEAD) }
    private val ninth: String by lazy { contentOf(NINTH_HEAD) }
    private val tenth: String by lazy { contentOf(TENTH_HEAD) }
    private val eleventh: String by lazy { contentOf(ELEVENTH_HEAD) }
    private val twelfth: String by lazy { contentOf(TWELFTH_HEAD) }
    private val thirteenth: String by lazy { contentOf(THIRTEENTH_HEAD) }
    private val fourteenth: String by lazy { contentOf(FOURTEENTH_HEAD) }
    private val fifteenth: String by lazy { contentOf(FIFTEENTH_HEAD) }
    private val sixteenth: String by lazy { contentOf(SIXTEENTH_HEAD) }

    private fun contentOf(head: String): String {
        val start = sql.indexOf(head).also { index -> check(index >= 0) { "시드 없음: $head" } } + head.length
        return sql.substring(start, sql.indexOf("');", start)).replace("''", "'")
    }

    @Test
    fun `입력 표기는 지금 가리는 것만 적고 지명·돈·직장 이야기를 막지 않는다`() {
        assertTrue(prompt.contains("(이름), (집), (숫자), (링크), (영문)"))
        assertFalse(prompt.contains("(장소)"))
        assertFalse(prompt.contains("직장과 휴가"))
        assertTrue(prompt.contains("지명, 가게, 행사 이름은 말풍선에 나온 대로 써도 된다"))
        assertFalse(prompt.contains("\"다들\""))
    }

    @Test
    fun `연말 장부 맛과 짝·줄거리 다양성, 글자 수 세기 금지를 지시한다`() {
        assertTrue(prompt.contains("# 연말 장부의 맛"))
        assertTrue(prompt.contains("두 개까지만"))
        assertTrue(prompt.contains("\"판을 깔다\""))
        assertTrue(prompt.contains("\"두 글자\""))
        assertTrue(prompt.contains("세 막은 서로 다른 일을 다룬다"))
    }

    @Test
    fun `2판은 1판의 입력·안전 규칙을 그대로 지닌다`() {
        assertTrue(second.contains("(이름), (집), (숫자), (링크), (영문)"))
        assertTrue(second.contains("# 연말 장부의 맛"))
        assertTrue(second.contains("실제 사람 이름과 별명을 쓰지 않는다"))
        assertTrue(second.contains("\"상대\", \"모두\", \"남들\", \"친구\", \"우리\""))
        assertTrue(second.contains("욕설과 비속어는 인용하지도 쓰지도 않는다"))
    }

    @Test
    fun `2판은 필드별 글자 수 범위와 목표 길이, 길이 자를 준다`() {
        assertTrue(second.contains("# 글자 수"))
        assertTrue(second.contains("18자 이상 40자 이하, 목표는 24~34자다"))
        assertTrue(second.contains("8자 이상 18자 이하, 목표는 10~15자다"))
        assertTrue(second.contains("60자 이상 120자 이하, 목표는 80~105자다"))
        assertTrue(second.contains("16자 이상 34자 이하, 목표는 20~28자다"))
        val ruler = Regex("""- (\d+)자: 「([^」]+)」""").findAll(second).toList()
        assertEquals(listOf(20, 30, 40), ruler.map { match -> match.groupValues[1].toInt() })
        ruler.forEach { match -> assertEquals(match.groupValues[1].toInt(), match.groupValues[2].length) }
    }

    @Test
    fun `2판은 수 세는 말, 목록 밖 인용, 문장부호, 사건 단정, 오타를 따로 지시한다`() {
        assertTrue(second.contains("\"한 번\", \"두 번\", \"한두 번\""))
        assertTrue(second.contains("\"한 번 던지고\"는 \"툭 던지고\""))
        assertTrue(second.contains("말풍선에 글자 그대로 있으면 따옴표로 써도 된다"))
        assertTrue(second.contains("# 문장부호"))
        assertTrue(second.contains("놀림과 뒤집기 열 문장은 특히 끝을 똑같이 맞춘다"))
        assertTrue(second.contains("\"실패했다\""))
        assertTrue(second.contains("오타 없이 쓴다"))
        assertFalse(second.contains("두세 문장"))
    }

    @Test
    fun `3판은 말투 규칙과 2판의 입력·안전 규칙을 함께 지닌다`() {
        assertTrue(third.contains("# 말투 규칙"))
        assertTrue(third.contains("'~하거라', '~보아라', '~하였다', '~구나', '~습니다'"))
        assertTrue(third.contains("letter의 마지막 문장에서만 '~마', '~거라'를 써도 된다"))
        assertTrue(third.contains("(이름), (집), (숫자), (링크), (영문)"))
        assertTrue(third.contains("실제 사람 이름과 별명을 쓰지 않는다"))
        assertTrue(third.contains("욕설과 비속어는 인용하지도 쓰지도 않는다"))
    }

    @Test
    fun `3판은 '말끝마다'를 level이 훨씬일 때만 허용해 말투 규칙과 반드시 지킬 것이 어긋나지 않는다`() {
        assertTrue(third.contains("'말끝마다', '밤만 되면'처럼 늘 그렇다는 말은 그 사실의 level이 '훨씬'일 때만 쓰고"))
        assertTrue(third.contains("\"말끝마다\", \"매번\", \"항상\", \"모든\"은 그 사실의 level이 \"훨씬\"일 때만 쓴다"))
        assertFalse(third.contains("양은 '말끝마다', '밤만 되면', '듣기도 전에'로 말한다"))
    }

    @Test
    fun `3판의 뒤집기는 근데로 시작하고 글자 수 범위가 서버 검증과 같다`() {
        assertTrue(third.contains("반드시 \"근데 \"로 시작한다"))
        assertTrue(third.contains("화면은 \"근데\"를 따로 붙이지 않으니"))
        V3_RANGES.forEach { range -> assertTrue(third.contains(range), range) }
        val ruler = Regex("""- (\d+)자: 「([^」]+)」""").findAll(third).toList()
        ruler.forEach { match -> assertEquals(match.groupValues[1].toInt(), match.groupValues[2].length) }
    }

    @Test
    fun `3판은 작가 입력의 등급 온도를 따르고 셈말과 붙여 쓴 한마디를 구분한다`() {
        assertTrue(third.contains("- temperature: 등급 온도다."))
        assertTrue(third.contains("\"아슬아슬 통과\"(SCRAPED_THROUGH)"))
        assertTrue(third.contains("'아슬아슬 통과'에 '넉넉하다'고 쓰지 않는다"))
        assertTrue(third.contains("\"한 포대\", \"세 줄\", \"하나\", \"첫째\""))
        assertTrue(third.contains("띄어 쓴 \"한 마디\"는 수를 세는 말이다"))
    }

    @Test
    fun `4판은 3판의 말투·안전 규칙을 지니고 유행어는 입력 slang 목록에서 필드마다 하나까지만 쓰게 한다`() {
        assertTrue(fourth.contains("'~하거라', '~보아라', '~하였다', '~구나', '~습니다'"))
        assertTrue(fourth.contains("실제 사람 이름과 별명을 쓰지 않는다"))
        assertTrue(fourth.contains("반드시 \"근데 \"로 시작한다"))
        assertTrue(fourth.contains("- slang: 써도 되는 유행어 표기와 그 뜻."))
        assertTrue(fourth.contains("필드 하나에 하나까지만 쓰고, 모든 필드에 넣지 않는다"))
        assertTrue(fourth.contains("유행어를 빼고 읽어도 웃겨야 한다"))
        assertTrue(fourth.contains("성별, 나이, 세대, 사는 곳, 외모, 형편(돈), 마음 건강"))
        assertFalse(fourth.contains("유행어('갑'"))
    }

    @Test
    fun `4판은 밈 틀과 앞의 세 짝 계열 규칙을 주고 글자 수 범위는 서버 검증과 같다`() {
        listOf("- 대조형:", "- 헤드라인형:", "- 번복형:", "- 칭호형:", "- 선언형:").forEach { frame -> assertTrue(fourth.contains(frame), frame) }
        assertTrue(fourth.contains("앞의 세 짝은 group이 모두 다른 사실로 쓰고"))
        V3_RANGES.forEach { range -> assertTrue(fourth.contains(range), range) }
    }

    @Test
    fun `5판은 리캡 덱 필드만 쓰게 하고 글자 수 범위가 그때 서버 검증과 같다`() {
        V5_RANGES.forEach { range -> assertTrue(fifth.contains(range), range) }
        listOf("verdict_line", "evidence", "conclusion", "line_id", "chip_key", "hero_line_id", "hero_chip_key", "final_line", "slots", "chips")
            .forEach { field -> assertTrue(fifth.contains(field), field) }
        assertFalse(fifth.contains("verdict_mild"))
        assertFalse(fifth.contains("letter"))
        assertTrue(RoastResponseSchema.JSON.contains("\"verdict_line_options\""))
    }

    @Test
    fun `5판은 상 이름 라벨, 칭찬 뒤집기 금지, 덱 전체 유행어 상한, 본인 줄만 고르기를 지시한다`() {
        assertTrue(fifth.contains("반드시 '상'으로 끝낸다"))
        assertTrue(fifth.contains("'근데', '덕분에', '그래도'는 어떤 글에도 쓰지 않는다"))
        assertTrue(fifth.contains("결과 전체에서 세 개까지만 쓴다"))
        assertTrue(fifth.contains("다른 사람의 말풍선은 들어 있지 않다"))
        assertTrue(fifth.contains("숫자와 셈말을 쓰지 않는다"))
    }

    @Test
    fun `5판의 판정 틀은 모두 빈칸을 두고 고마워 칩은 cut 전용이며 일반론은 떨어진다고 알린다`() {
        assertFalse(fifth.contains("\"나쁜 아이냐고? 아뇨아뇨아뇨.\""))
        assertFalse(fifth.contains("\"착한 아이 명단에서 퇴사할게여.\""))
        assertTrue(fifth.contains("\"(버릇)이 나쁘냐고? 아뇨아뇨아뇨.\""))
        assertTrue(fifth.contains("\"(버릇) 때문에 명단 퇴사할게여.\""))
        assertTrue(fifth.contains("kinds가 있는 칩은 그 kind 카드에만 쓰고"))
        assertTrue(fifth.contains("겹치는 낱말이 없으면 일반론으로 보고 서버 검사에서 떨어진다"))
    }

    @Test
    fun `6판은 리캡 덱 필드를 지니고 글자 수 범위가 그때 서버 검증과 같다`() {
        V6_RANGES.forEach { range -> assertTrue(sixth.contains(range), range) }
        listOf("verdict_line", "evidence", "conclusion", "line_id", "chip_key", "hero_line_id", "hero_chip_key", "final_line", "slots", "chips")
            .forEach { field -> assertTrue(sixth.contains(field), field) }
        assertTrue(sixth.contains("반드시 '상'으로 끝낸다"))
        assertTrue(sixth.contains("숫자와 셈말을 쓰지 않는다"))
        assertTrue(sixth.contains("겹치는 낱말이 없으면 일반론으로 보고 서버 검사에서 떨어진다"))
    }

    @Test
    fun `6판의 마지막 한 줄은 slang 표기나 펀치 틀을 쓰는 선언형 펀치이고 실제 실패 예를 나쁜 예로 든다`() {
        assertTrue(sixth.contains("반드시 slang 표기 하나를 쓰거나 아래 펀치 틀 하나를 빌린다"))
        listOf("\"올해 너는 '(입버릇)'이야~\"", "\"(혐의) 혐의로 체포하겠어.\"", "\"(판정). L을 가져가.\"", "\"(본인 말)로 굴뚝 프리패스. 요이~\"", "\"(습관), 딸깍.\"")
            .forEach { template -> assertTrue(sixth.contains(template), template) }
        listOf("\"'빨리'를 적게 써라.\"", "\"고마워 넘치는 따뜻한 말.\"", "\"강릉 약속 잘 잡으니 선물 챙겨 가.\"")
            .forEach { bad -> assertTrue(sixth.contains(bad), bad) }
        V6_PUNCH_MARKERS.forEach { marker -> assertTrue(sixth.contains(marker), marker) }
    }

    @Test
    fun `6판은 판정·근거 한 줄을 찌르는 관찰로 쓰게 하고 근거 말풍선 규칙을 알린다`() {
        assertTrue(sixth.contains("설명하지 말고 찌른다"))
        assertTrue(sixth.contains("판정을 풀어 설명하지 말고 선언한다"))
        assertTrue(sixth.contains("한글이 세 음절 이하인 줄은 고르지 않는다"))
        assertTrue(sixth.contains("'ㅇㅇ', 'ㅋㅋ', 'ㄴㄴ'"))
        assertTrue(sixth.contains("그 입버릇이 글자 그대로 든 말풍선만 고른다"))
        assertTrue(sixth.contains("'푹 자 내일 보자'에 '수고' 칩"))
    }

    @Test
    fun `7판은 리캡 덱 필드를 지니고 글자 수 범위가 지금 서버 검증과 같다`() {
        V7_RANGES.forEach { range -> assertTrue(seventh.contains(range), range) }
        listOf("verdict_line", "evidence", "conclusion", "line_id", "chip_key", "hero_line_id", "hero_chip_key", "final_line", "slots", "chips", "punch_templates")
            .forEach { field -> assertTrue(seventh.contains(field), field) }
        assertTrue(seventh.contains("반드시 '상'으로 끝낸다"))
        assertTrue(seventh.contains("숫자와 셈말을 쓰지 않는다"))
    }

    @Test
    fun `7판의 마지막 한 줄은 추천 펀치 틀 가운데 하나를 쓰고 판정 한 줄과 같은 유행어·틀을 되풀이하지 않는다`() {
        assertTrue(seventh.contains("반드시 punch_templates 가운데 하나를 골라"))
        assertTrue(seventh.contains("verdict_line과 final_line은 같은 slang 표기나 같은 펀치 틀"))
        listOf("체포하겠어", "L을 가져가", "딸깍", "요이~", "아뇨아뇨아뇨", "줴줴이야", "엄…", "예?", "넌 나가라", "넌 남아라", "티~원", "퇴사할게여", "프리패스", "이야~")
            .forEach { punch -> assertTrue(seventh.contains(punch), punch) }
        assertFalse(seventh.contains("\"올해 너는 'ㄱ?'이야~\""))
    }

    @Test
    fun `7판은 칩별 말풍선 조건과 실제로 어긋났던 짝을 나쁜 예로 든다`() {
        assertTrue(seventh.contains("말풍선은 반드시 그 칩의 quote 조건에 맞아야 한다"))
        assertTrue(seventh.contains("kind와 상관없이 line_id를 null로 둔다"))
        listOf("'언제 가능?'에 피크타임 칩", "'미안 늦게 봤어'에 짧은 말풍선 칩").forEach { bad -> assertTrue(seventh.contains(bad), bad) }
        assertTrue(seventh.contains("`줄번호|월-일 요일 시|본문`"))
        assertTrue(seventh.contains("'연달아'"))
    }

    @Test
    fun `7판의 근거 한 줄은 완결된 문장 끝으로 맺고 요약·명사 끝을 나쁜 예로 든다`() {
        listOf("\"조심히 가라고 챙김\"", "\"들어줘서 따뜻함\"", "\"미안 늦게 봄\"").forEach { bad -> assertTrue(seventh.contains(bad), bad) }
        assertTrue(seventh.contains("'~함', '~음', '~봄', '~됨', '~챙김'"))
        assertTrue(seventh.contains("카드끼리 같은 낱말을 되풀이하지 않는다"))
        assertTrue(seventh.contains("말풍선 글자를 그대로 옮긴 라벨은 떨어진다"))
    }

    @Test
    fun `8판은 리캡 덱 필드와 지금 서버 검증의 글자 수 범위, 새 입력 필드를 지닌다`() {
        V7_RANGES.forEach { range -> assertTrue(eighth.contains(range), range) }
        listOf(
            "verdict_line", "evidence", "conclusion", "line_id", "chip_key", "hero_line_id", "hero_chip_key", "final_line", "slots", "chips",
            "punch_templates", "verdict_template", "near_miss", "signature_chip_key", "kinds", "topics", "banned_marks",
        ).forEach { field -> assertTrue(eighth.contains(field), field) }
    }

    @Test
    fun `회귀 - 8판은 다른 구간의 판정 틀을 늘어놓지 않고 베낄 수 있는 예문을 싣지 않는다`() {
        listOf("(혐의) 혐의로 체포하겠어.", "(판정). 아 줴줴이야~", "PREMIUM(굴뚝 프리패스)", "약속발사대", "'ㄱ?'", "약속발사상", "답장독촉상", "감사품절상")
            .forEach { copied -> assertFalse(eighth.contains(copied), copied) }
        TestRoasts.catalog.rules.promptExamples.forEach { example -> assertFalse(eighth.contains(example), example) }
    }

    @Test
    fun `8판은 칩 방향·시간대·칭찬 뒤집기 말풍선·대표 사실·라벨 꼬리말 규칙을 알린다`() {
        assertTrue(eighth.contains("kinds가 빈 칩은 좋다 나쁘다 할 수 없는 칩이라 근거 카드에 쓰지 않고"))
        assertTrue(eighth.contains("그 시간에 보낸 말이라고 아무 말풍선이나 붙이지 않는다"))
        assertTrue(eighth.contains("reason·keep에는 칭찬을 뒤집는 말"))
        assertTrue(eighth.contains("signature_chip_key"))
        assertTrue(eighth.contains("지어낸 한자어"))
        TestRoasts.catalog.rules.repeatStems.forEach { stem -> assertTrue(eighth.contains(stem), stem) }
    }

    @Test
    fun `9판은 8판의 필드와 지금 서버 검증의 글자 수 범위, 본인 말 깎인 말 입력을 지닌다`() {
        V7_RANGES.forEach { range -> assertTrue(ninth.contains(range), range) }
        listOf(
            "verdict_line", "evidence", "conclusion", "line_id", "chip_key", "hero_line_id", "hero_chip_key", "final_line", "slots", "chips",
            "punch_templates", "verdict_template", "near_miss", "signature_chip_key", "kinds", "topics", "banned_marks", "quote_cut_chip_key",
        ).forEach { field -> assertTrue(ninth.contains(field), field) }
        assertTrue(sql.indexOf(NINTH_HEAD) > sql.indexOf(EIGHTH_HEAD))
    }

    @Test
    fun `9판은 본인 말 깎인 말, 고마워 칩 순서, 살아남은 말 버릇, 라벨 꼴, 칭호 끝말·구간 이름·점수 어긋남, 인격 단정어를 알린다`() {
        listOf(
            "cut 가운데 한 장은 반드시 이 칩에", "구체적인 나쁜 버릇 칩이 모자랄 때만 cut에", "cut에서 깎은 버릇을 keep으로 다시 띄우지 않는다",
            "따옴표, 물음표, 띄어쓰기를 넣지 않는다", "꾸밈말만 붙인 라벨은 떨어진다", "'왕'이나 '장인'으로 끝내지 않는다",
            "구간 이름(명단, 유턴, 프리패스 같은 말)을 되풀이하지 않는다", "컷에 바짝 붙은 사람", "사람됨을 단정하는 말", "구간마다 주인이 정해져 있다",
        ).forEach { rule -> assertTrue(ninth.contains(rule), rule) }
        TestRoasts.catalog.rules.promptExamples.forEach { example -> assertFalse(ninth.contains(example), example) }
        assertFalse(ninth.contains("이건 산타도 인정한다는 온도"))
    }

    @Test
    fun `10판은 대표 본인 말, 한 버릇 한쪽만, 입버릇 표기, 같은 뜻 라벨, 사람을 부르는 칭호, 빈칸 조사, 지어낸 유행어 규칙을 알린다`() {
        listOf(
            "hero_quote_chip_key", "한 버릇은 한쪽에만 쓴다", "칩에 찍힌 표기가 글자 그대로", "같은 뜻 말 두 개를 겹친 라벨", "title은 사람을 부르는 말이다",
            "받침에 맞게 조사를 고친다", "slang에 없는 밈 낱말을 지어내지 않는다", "90점 이상 구간 틀", "quote_cut_chip_key", "banned_marks",
        ).forEach { rule -> assertTrue(tenth.contains(rule), rule) }
        TestRoasts.catalog.rules.promptExamples.forEach { example -> assertFalse(tenth.contains(example), example) }
        assertFalse(tenth.contains("라우럴"))
        assertTrue(sql.indexOf(TENTH_HEAD) > sql.indexOf(NINTH_HEAD))
    }

    @Test
    fun `11판은 지금 서버 검증의 글자 수 범위와 두 박자 한 줄, 버릇을 넣은 판정 한 줄, 산타의 한마디 규칙을 알린다`() {
        listOf(RoastTextKind.EVIDENCE_LINE, RoastTextKind.VERDICT_LINE, RoastTextKind.SANTA_MEMO, RoastTextKind.LABEL, RoastTextKind.TITLE, RoastTextKind.FINAL_LINE)
            .map(::v11RangeOf)
            .forEach { range -> assertTrue(eleventh.contains(range), range) }
        listOf(
            "line은 두 박자다", "한 박자 문장은 떨어진다", "뒤 박자에 칩이나 말풍선 낱말만 다시 쓰면 떨어진다", "앞 박자를 마침표로 맺으면 완결된 문장 끝으로 맺는다", "명사구로 깔려면 쉼표로 이어",
            "구간이나 판정(통과, 탈락, 선물, 석탄 같은 말)만 다시 말하고", "santa_memo", "칩 아래 서버 비교 문구", "hero_quote_chip_key", "banned_marks",
        ).forEach { rule -> assertTrue(eleventh.contains(rule), rule) }
        assertTrue(RoastResponseSchema.JSON.contains("\"santa_memo_options\""))
        TestRoasts.catalog.rules.promptExamples.forEach { example -> assertFalse(eleventh.contains(example), example) }
        assertFalse(eleventh.contains("10자 이상 20자 이하"))
        assertTrue(sql.indexOf(ELEVENTH_HEAD) > sql.indexOf(TENTH_HEAD))
        assertTrue(tenth.contains("10자 이상 20자 이하"), "10판은 고치지 않는다")
    }

    @Test
    fun `12판은 반말 밈 말투와 좋은 예·나쁜 예, 결론 조각 따로 받기, 판정 틀 문장 수를 알리고 11판의 필드 규칙을 지닌다`() {
        listOf(RoastTextKind.EVIDENCE_LINE, RoastTextKind.VERDICT_LINE, RoastTextKind.SANTA_MEMO, RoastTextKind.LABEL, RoastTextKind.TITLE, RoastTextKind.FINAL_LINE)
            .map(::v11RangeOf)
            .forEach { range -> assertTrue(twelfth.contains(range), range) }
        listOf(
            "line은 두 박자다", "한 박자 문장은 떨어진다", "반말 밈 말투", "'~함', '~임', '~각', '~중'", "'책임감이다', '건넨다', '훈훈해진다'",
            "근거 한 줄 좋은 예", "근거 한 줄 나쁜 예", "conclusion.title, conclusion.hero, conclusion.final_line", "따로 검사하고 따로 받는다", "틀의 문장 수를 넘기지 않는다",
            "'ㅋㅋ' 없이", "hero_quote_chip_key", "banned_marks", "santa_memo",
        ).forEach { rule -> assertTrue(twelfth.contains(rule), rule) }
        assertFalse(twelfth.contains("'~함', '~음', '~봄' 같은 요약이나 명사로 끝내지 않는다"))
        assertFalse(twelfth.contains("펀치 박자에서만 쓴다"))
        assertFalse(twelfth.contains("판정을 말하는 낱말"))
        val examples = TestRoasts.catalog.rules.promptExamples
        Regex("'([^']{6,})'").findAll(twelfth.substringAfter("근거 한 줄 좋은 예").substringBefore("# 반드시 지킬 것"))
            .map { match -> match.groupValues[1] }.filter { quoted -> quoted.endsWith(".") }
            .forEach { example -> assertTrue(example in examples, "예문은 베끼기 검사 목록에 있어야 한다: $example") }
        assertTrue(sql.indexOf(TWELFTH_HEAD) > sql.indexOf(ELEVENTH_HEAD))
        assertTrue(eleventh.contains("'~함', '~음', '~봄' 같은 요약이나 명사로 끝내지 않는다"), "11판은 고치지 않는다")
    }

    @Test
    fun `13판은 구체 낱말 펀치, 꽉 찬 두 문장 근거, 대화 종류, 잦음·시간대 근거, 음슴체 예를 알리고 12판은 고치지 않는다`() {
        listOf(RoastTextKind.VERDICT_LINE, RoastTextKind.SANTA_MEMO, RoastTextKind.LABEL, RoastTextKind.TITLE, RoastTextKind.FINAL_LINE)
            .map(::legacyRangeOf)
            .forEach { range -> assertTrue(thirteenth.contains(range), range) }
        listOf(
            "30자에서 45자", "${EvidenceDraft.MIN_WRITTEN_LINE}자보다 짧으면", "chat_type", "participant_count", "둘이서",
            "쉼표로 두 박자를 잇지 않는다", "연발함·남발함·외침·덧붙임", "한 장까지다", "칭찬을 놀림으로 비튼다", "10번 이상", "보낸 시가 그 시간대",
            "힌트", "구체 낱말", "같은 이야기", "보초는 서는 것", "음슴체 좋은 예", "음슴체 나쁜 예", "hero_quote_chip_key", "banned_marks", "santa_memo",
        ).forEach { rule -> assertTrue(thirteenth.contains(rule), rule) }
        assertFalse(thirteenth.contains("verdict_template을 반드시 쓰고"))
        assertFalse(thirteenth.contains("반드시 punch_templates의 틀을 쓰고"))
        assertFalse(thirteenth.contains("명사구로 깔려면 쉼표로"))
        val examples = TestRoasts.catalog.rules.promptExamples
        Regex("'([^']{6,})'").findAll(thirteenth.substringAfter("# 말투").substringBefore("# 반드시 지킬 것"))
            .map { match -> match.groupValues[1] }.filter { quoted -> quoted.endsWith(".") }
            .forEach { example -> assertTrue(example in examples, "예문은 베끼기 검사 목록에 있어야 한다: $example") }
        assertTrue(sql.indexOf(THIRTEENTH_HEAD) > sql.indexOf(TWELFTH_HEAD))
        assertTrue(twelfth.contains("명사구로 깔려면 쉼표로 이어"), "12판은 고치지 않는다")
    }

    @Test
    fun `14판은 놀림 펀치, 칭찬 비틀기, 산타 말투, 순위 자랑 금지, 요즘 밈 틀을 알리고 13판은 고치지 않는다`() {
        listOf(RoastTextKind.VERDICT_LINE, RoastTextKind.SANTA_MEMO, RoastTextKind.LABEL, RoastTextKind.TITLE, RoastTextKind.FINAL_LINE)
            .map(::legacyRangeOf)
            .forEach { range -> assertTrue(fourteenth.contains(range), range) }
        listOf(
            "놀림 카드", "평가가 아니다", "칭찬을 놀림으로 비튼다", "산타가 이 사람에게 하는 말", "순위 자랑", "끝 표시 없이", "버릇 묘사",
            "지어낸 합성어", "# 요즘 밈 틀", "← 이 부분 진짜 감동", "어차피 오늘 울려고 했음", "덱 전체에서 한 번만", "덱마다 다른 틀", "괄호 없이",
            "chat_type", "hero_quote_chip_key", "banned_marks", "santa_memo",
        ).forEach { rule -> assertTrue(fourteenth.contains(rule), rule) }
        val examples = TestRoasts.catalog.rules.promptExamples
        val memeExamples = Regex("예: '(.+)'$", RegexOption.MULTILINE).findAll(fourteenth.substringAfter("# 요즘 밈 틀").substringBefore("# 말투"))
            .map { match -> match.groupValues[1] }.toList()
        assertTrue(memeExamples.size >= MIN_MEME_EXAMPLES, memeExamples.toString())
        memeExamples.forEach { example -> assertTrue(example in examples, "예문은 베끼기 검사 목록에 있어야 한다: $example") }
        assertTrue(sql.indexOf(FOURTEENTH_HEAD) > sql.indexOf(THIRTEENTH_HEAD))
        assertFalse(thirteenth.contains("# 요즘 밈 틀"), "13판은 고치지 않는다")
        val raw = sql.substringAfter(FOURTEENTH_HEAD).substringBefore("');")
        assertFalse(Regex("(?<!')'(?!')").containsMatchIn(raw.replace("''", "")), "회귀 - 14판 본문의 작은따옴표는 모두 겹쳐 써야 시드 SQL이 깨지지 않는다")
    }

    @Test
    fun `15판은 필드마다 후보 배열, 떨어지는 규칙과 감점 규칙, 칩별 맞는 줄, 고쳐 쓰기 입력, 덱에 하나인 밈 틀을 알리고 14판은 고치지 않는다`() {
        listOf(RoastTextKind.VERDICT_LINE, RoastTextKind.SANTA_MEMO, RoastTextKind.LABEL, RoastTextKind.TITLE, RoastTextKind.FINAL_LINE)
            .map(::legacyRangeOf)
            .forEach { range -> assertTrue(fifteenth.contains(range), range) }
        listOf(
            "verdict_line_options", "label_options", "line_options", "title_options", "final_line_options", "santa_memo_options", "떨어지는 규칙", "감점 규칙",
            "low_count", "lines", "\"repair\"", "한 장면으로 엮지 않는다", "덱 전체에서 한 번만", "← 이 부분 진짜 감동", "음슴체", "signature_chip_key", "hero_quote_chip_key",
        ).forEach { rule -> assertTrue(fifteenth.contains(rule), rule) }
        assertFalse(Regex("\"상대\", \"모두\", \"남들\", \"친구\"").containsMatchIn(fifteenth), "15판은 흔한 말을 금지어로 알리지 않는다")
        val examples = TestRoasts.catalog.rules.promptExamples
        val memeExamples = Regex("예: '(.+)'$", RegexOption.MULTILINE).findAll(fifteenth.substringAfter("# 요즘 밈 틀").substringBefore("# 말투"))
            .map { match -> match.groupValues[1] }.toList()
        assertTrue(memeExamples.size >= MIN_MEME_EXAMPLES, memeExamples.toString())
        memeExamples.forEach { example -> assertTrue(example in examples, "예문은 베끼기 검사 목록에 있어야 한다: $example") }
        assertTrue(sql.indexOf(FIFTEENTH_HEAD) > sql.indexOf(FOURTEENTH_HEAD))
        assertFalse(fourteenth.contains("verdict_line_options"), "14판은 고치지 않는다")
        val raw = sql.substringAfter(FIFTEENTH_HEAD).substringBefore("');")
        assertFalse(Regex("(?<!')'(?!')").containsMatchIn(raw.replace("''", "")), "회귀 - 15판 본문의 작은따옴표는 모두 겹쳐 써야 시드 SQL이 깨지지 않는다")
    }

    @Test
    fun `16판은 앞뒤 메시지 창, 판정 말 마지막 한 줄, 둘째 박자 꼬리표, 밈 틀 힌트, 근거 50자를 알리고 구간 예문을 베끼기 목록에 넣으며 15판은 고치지 않는다`() {
        listOf(RoastTextKind.VERDICT_LINE, RoastTextKind.SANTA_MEMO, RoastTextKind.LABEL, RoastTextKind.TITLE, RoastTextKind.FINAL_LINE)
            .map(::legacyRangeOf)
            .forEach { range -> assertTrue(sixteenth.contains(range), range) }
        listOf(
            "contexts", "verdict_words", "band_detail", "frame_hint", "angle", "30자에서 50자", "감격한 건 아님", "자루행", "티~원, 딸깍, 통과야~, 아뇨아뇨아뇨",
            "'빨리' 독촉", "안 잠 화장실", "54000", "low_count 칩은 hero_chip_key와 title에 쓰지 않는다", "\"repair\"",
        ).forEach { rule -> assertTrue(sixteenth.contains(rule), rule) }
        assertFalse(sixteenth.contains("밈 펀치가 아니다"), "16판은 마지막 한 줄을 밈 펀치로 몰지 않는다")
        val examples = TestRoasts.catalog.rules.promptExamples
        val bandExamples = sixteenth.substringAfter("구간마다 쓰는 법").substringBefore("- santa_memo_options").lines().drop(1)
            .filter { line -> line.isNotBlank() }
            .flatMap { line -> line.substringAfter(": ").removePrefix("'").removeSuffix("'").split("', '") }
        assertTrue(bandExamples.size >= MIN_BAND_EXAMPLES, bandExamples.toString())
        bandExamples.forEach { example -> assertTrue(example in examples, "구간 예문은 베끼기 검사 목록에 있어야 한다: $example") }
        val memeExamples = Regex("예: '(.+)'$", RegexOption.MULTILINE).findAll(sixteenth.substringAfter("# 요즘 밈 틀").substringBefore("# 말투"))
            .map { match -> match.groupValues[1] }.toList()
        memeExamples.forEach { example -> assertTrue(example in examples, "예문은 베끼기 검사 목록에 있어야 한다: $example") }
        assertTrue(sql.indexOf(SIXTEENTH_HEAD) > sql.indexOf(FIFTEENTH_HEAD))
        assertFalse(fifteenth.contains("verdict_words"), "15판은 고치지 않는다")
        val raw = sql.substringAfter(SIXTEENTH_HEAD).substringBefore("');")
        assertFalse(Regex("(?<!')'(?!')").containsMatchIn(raw.replace("''", "")), "회귀 - 16판 본문의 작은따옴표는 모두 겹쳐 써야 시드 SQL이 깨지지 않는다")
    }

    companion object {
        /** 20판 전 프롬프트가 준 글자 수 범위. 판정 한 줄만 그때 상한(24자)이고 나머지는 지금과 같다. 20판에서 판정 한 줄이 28자까지 길어졌다. */
        private fun legacyRangeOf(kind: RoastTextKind): String =
            "${kind.minLength}자 이상 ${if (kind == RoastTextKind.VERDICT_LINE) LEGACY_VERDICT_MAX else kind.maxLength}자 이하"
        private const val LEGACY_VERDICT_MAX = 24

        private const val MIN_MEME_EXAMPLES = 8
        private const val MIN_BAND_EXAMPLES = 18
        private const val SIXTEENTH_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8b0016','roast',16,'"
        private const val FIFTEENTH_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8b0015','roast',15,'"
        private const val FOURTEENTH_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8b0014','roast',14,'"
        private const val THIRTEENTH_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8b0013','roast',13,'"

        /** 11·12판이 준 글자 수 범위. 근거 한 줄만 그때 서버 검증(12~32자)이고 나머지는 지금과 같다. 13판에서 근거 한 줄이 45자까지 길어졌다. */
        private fun v11RangeOf(kind: RoastTextKind): String =
            if (kind == RoastTextKind.EVIDENCE_LINE) "12자 이상 32자 이하" else legacyRangeOf(kind)
        private const val TWELFTH_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8b0012','roast',12,'"
        private const val ELEVENTH_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8b0011','roast',11,'"
        private const val TENTH_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8b0010','roast',10,'"

        /** 6판 때의 구간 펀치 틀 표지. 그 뒤에 더한 표지(앞자리 예약 등)는 10판부터 작가 입력으로만 받는다. */
        private val V6_PUNCH_MARKERS = listOf("야~", "혐의로", "프리패스", "퇴사할게여", "는 너야")
        private const val NINTH_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8b0009','roast',9,'"
        private const val EIGHTH_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8b0008','roast',8,'"
        private const val SEVENTH_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8b0007','roast',7,'"

        /** 7~10판이 준 글자 수 범위(판정 한 줄, 라벨, 근거 한 줄, 칭호, 마지막 한 줄). 그때 서버 검증과 같았다. 11판에서 판정 한 줄·근거 한 줄이 길어졌다. */
        private val V7_RANGES = listOf("6자 이상 18자 이하", "3자 이상 8자 이하", "10자 이상 20자 이하", "2자 이상 8자 이하", "8자 이상 22자 이하")

        /** 6판이 준 글자 수 범위(판정 한 줄, 라벨, 근거 한 줄, 칭호, 마지막 한 줄). 그때 서버 검증과 같았다. */
        private val V6_RANGES = listOf("6자 이상 18자 이하", "3자 이상 8자 이하", "6자 이상 20자 이하", "2자 이상 8자 이하", "8자 이상 22자 이하")
        private const val SIXTH_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8b0006','roast',6,'"

        /** 5판이 준 글자 수 범위(판정 한 줄, 라벨, 근거 한 줄, 칭호, 마지막 한 줄). 그때 서버 검증과 같았다. */
        private val V5_RANGES = listOf("6자 이상 18자 이하", "3자 이상 8자 이하", "6자 이상 20자 이하", "2자 이상 8자 이하", "6자 이상 22자 이하")
        private const val FIFTH_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8b0005','roast',5,'"

        /** 3·4판이 준 글자 수 범위(칭호, 판결, 놀림, 뒤집기, 쪽지, 줄거리). 그때 서버 검증과 같았다. */
        private val V3_RANGES = listOf("8자 이상 18자 이하", "18자 이상 42자 이하", "18자 이상 40자 이하", "18자 이상 43자 이하", "60자 이상 120자 이하", "16자 이상 34자 이하")
        private const val FOURTH_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8b0004','roast',4,'"
        private const val HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8b0001','roast',1,'"
        private const val SECOND_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8b0002','roast',2,'"
        private const val THIRD_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8b0003','roast',3,'"
    }
}
