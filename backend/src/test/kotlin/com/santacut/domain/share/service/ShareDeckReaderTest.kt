package com.santacut.domain.share.service

import com.santacut.TestDossiers
import com.santacut.infrastructure.share.render.ShareCard
import com.santacut.infrastructure.share.render.ShareDeck
import com.santacut.infrastructure.share.render.SharePageRenderer
import org.junit.jupiter.api.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 저장 판마다 공유 리캡 덱 읽기. 이미 저장한 1판 덱은 옛 카드 종류 그대로, 2판 덱은 새 카드 종류로 그린다. */
class ShareDeckReaderTest {
    private val mapper = TestDossiers.mapper
    private val renderer = SharePageRenderer()

    @Test
    fun `저장한 1판 덱은 쪽지·줄거리·유형·항목 막대 카드까지 모두 그린다`() {
        val html = render(read(V1_JSON))

        assertTrue(html.contains("공유 당시 리캡 카드 <strong>6장</strong>"), html)
        listOf("판정", "팩폭", "산타 쪽지", "올해 줄거리", "산타 유형", "항목 점수", "단톡방 자판기", "근데 다정함", "올해 고마웠어", "봄의 시작", "약속 요정")
            .forEach { fragment -> assertTrue(html.contains(fragment), fragment) }
    }

    @Test
    fun `2판 덱은 새 카드 종류와 상단 순위 바를 그린다`() {
        val html = render(read(V2_JSON))

        assertTrue(html.contains("공유 당시 리캡 카드 <strong>3장</strong>"), html)
        listOf("판정", "선물 받는 이유 1", "올해의 결론", "<span class=\"card-rank\">전국 3등 · 상위 50%</span>", "“내일 몇 시에 볼까”", "#산타컷 #걸쳐서통과")
            .forEach { fragment -> assertTrue(html.contains(fragment), fragment) }
    }

    @Test
    fun `회귀 - 참가자가 적어 상위 비율이 없는 2판 덱은 상단 바에 순위만 그린다`() {
        val html = render(read(V2_JSON.replace(",\"topPercent\":50", "")))

        assertTrue(html.contains("<span class=\"card-rank\">전국 3등</span>"), html)
        assertFalse(html.contains("· 상위"), html)
    }

    @Test
    fun `2판 덱 맨 앞의 숫자 카드는 첫 박자를 제목으로, 큰 숫자와 비교, 연속 한 줄, 산타 혼잣말을 그 아래 그린다`() {
        val numbers = "{\"index\":0,\"kind\":\"NUMBERS\",\"scoreText\":\"73.73\",\"rank\":3,\"topPercent\":50,\"teaser\":\"올해 단톡방에 보낸 말풍선은…\"," +
            "\"bigValue\":\"3,412개\",\"comparison\":\"남들의 2.3배\",\"streakLine\":\"최장 23일 연속 단톡 출근\",\"santaAside\":\"조용할 틈을 안 주는 타입 인정\"},"
        val html = render(read(V2_JSON.replaceFirst("\"cards\":[", "\"cards\":[$numbers")))

        assertTrue(html.contains("공유 당시 리캡 카드 <strong>4장</strong>"), html)
        listOf("올해의 숫자", "<h3>올해 단톡방에 보낸 말풍선은…</h3>", "3,412개", "남들의 2.3배", "최장 23일 연속 단톡 출근", "조용할 틈을 안 주는 타입 인정")
            .forEach { fragment -> assertTrue(html.contains(fragment), fragment) }
    }

    @Test
    fun `2판 덱의 기록 카드는 첫 박자를 제목으로, 큰 값과 한 줄, 비교, 덧붙는 사실, 산타 혼잣말을 그 아래 그린다`() {
        val stat = "{\"index\":1,\"kind\":\"STAT\",\"scoreText\":\"73.73\",\"rank\":3,\"rankLabel\":\"전국 3등 · 상위 50%\",\"stat\":\"HABIT\"," +
            "\"metricKey\":\"phrase_ppalri\",\"teaser\":\"올해 제일 많이 친 입버릇은…\",\"bigValue\":\"'빨리' 41번\",\"caption\":\"2위랑 격차가 꽤 남\"," +
            "\"comparison\":\"남들의 4.9배\",\"secondaryLine\":\"2위 '진짜' 31번\",\"santaAside\":\"산타도 읽다가 '빨리' 옮음\"},"
        val html = render(read(V2_JSON.replaceFirst("\"cards\":[", "\"cards\":[$stat")))

        assertTrue(html.contains("공유 당시 리캡 카드 <strong>4장</strong>"), html)
        listOf("올해의 기록", "<h3>올해 제일 많이 친 입버릇은…</h3>", "&#39;빨리&#39; 41번", "2위랑 격차가 꽤 남", "남들의 4.9배", "산타도 읽다가")
            .forEach { fragment -> assertTrue(html.contains(fragment) || html.contains(fragment.replace("&#39;", "'")), fragment) }
    }

    @Test
    fun `2판 덱 안의 모르는 종류 카드는 그 카드만 건너뛰어 되돌린 뒤에도 공유 페이지가 열린다`() {
        val unknown = "{\"index\":0,\"kind\":\"TROPHY\",\"scoreText\":\"73.73\",\"title\":\"레전드 자칭왕\",\"traits\":[\"새벽 2시 출몰\"]},"
        val html = render(read(V2_JSON.replaceFirst("\"cards\":[", "\"cards\":[$unknown")))

        assertTrue(html.contains("공유 당시 리캡 카드 <strong>3장</strong>"), html)
        assertFalse(html.contains("레전드 자칭왕"), html)
    }

    @Test
    fun `옛 2판 덱의 컷 표 카드는 새 덱에서 빠졌어도 그대로 그린다`() {
        val cutline = "{\"index\":1,\"kind\":\"CUTLINE\",\"scoreText\":\"73.73\",\"rank\":3,\"topPercent\":50,\"grade\":\"굴뚝에 걸쳐서 통과\"," +
            "\"bandDetail\":\"바지 걸렸는데 통과\",\"bands\":[{\"label\":\"굴뚝 프리패스\",\"range\":\"90+\",\"current\":false},{\"label\":\"굴뚝에 걸쳐서 통과\",\"range\":\"65~74\",\"current\":true}]},"
        val html = render(read(V2_JSON.replaceFirst("{\"index\":1,", "$cutline{\"index\":1,")))

        assertTrue(html.contains("공유 당시 리캡 카드 <strong>4장</strong>"), html)
        listOf("산타컷 표", "바지 걸렸는데 통과", "굴뚝에 걸쳐서 통과 ◀ 여기", "선물 받는 이유 1", "협력 +")
            .forEach { fragment -> assertTrue(html.contains(fragment), fragment) }
    }

    @Test
    fun `리캡 2판 모양 덱은 상 부문 키커와 둘째 장 순번, 캐릭터 카드, 판정의 첫 박자·미니 컷 표·배송 한 줄, 결론 요약 칸을 그린다`() {
        val second = "{\"index\":1,\"kind\":\"CUT\",\"scoreText\":\"58.10\",\"ordinal\":2,\"quote\":\"얼른\",\"chipText\":\"'얼른' 9번\"," +
            "\"label\":\"재촉2관왕상\",\"line\":\"재촉은 두 번 온다.\",\"kicker\":\"산타 픽 · 뻔뻔 부문\"},"
        val html = render(read(V2_SHAPE_JSON.replaceFirst("{\"index\":1,", "$second{\"index\":1,")))

        assertTrue(html.contains("공유 당시 리캡 카드 <strong>5장</strong>"), html)
        listOf(
            "산타 픽 · 뻔뻔 부문", "산타 픽 · 뻔뻔 부문 2", "그래서 산타의 올해 판정은…", "올해의 단톡 캐릭터", "<h3>레전드 자칭왕</h3>", "새벽 두 시에 혼자 레전드를 수여하는 사람.", "새벽 2시 출몰", "최장 23일 연속",
            "선물은 내년 크리스마스로 예약됨", "내년 맨 앞줄 대기 ◀ 여기", "출몰", "새벽 2시", "말풍선", "3,412개",
        ).forEach { fragment -> assertTrue(html.contains(fragment), fragment) }
        assertFalse(html.contains("점수 깎인 말 1"), html)
    }

    @Test
    fun `저장한 순위 표시가 있으면 상단 바에 그대로 그린다`() {
        val html = render(read(V2_JSON.replace(",\"topPercent\":50", ",\"topPercent\":50,\"rankLabel\":\"참가자 4명 중 3등\"")))

        assertTrue(html.contains("<span class=\"card-rank\">참가자 4명 중 3등</span>"), html)
    }

    @Test
    fun `회귀 - 문구를 바꾸기 전에 저장한 컷 아래 덱은 저장 당시 문구 그대로 그린다`() {
        val html = render(read(V2_COAL_JSON))

        listOf("나쁜 아이", "석탄 당첨", "석탄 특송 출발", "우리 방 석탄 동기 구함 #산타컷 #석탄당첨").forEach { fragment -> assertTrue(html.contains(fragment), fragment) }
        assertFalse(html.contains("내년 유망주"), html)
    }

    @Test
    fun `모르는 판은 예외 없이 null이라 요약 화면으로 보인다`() {
        assertNull(ShareDeckReader.read("{\"version\":99,\"skin\":\"GIFT\",\"cards\":[]}", mapper))
        assertNull(ShareDeckReader.read("{\"skin\":\"GIFT\"}", mapper))
    }

    @Test
    fun `덱 안의 모르는 종류 카드는 그 카드만 건너뛰고 나머지를 그린다`() {
        val deck = read(V1_JSON.replace("\"kind\":\"LETTER\"", "\"kind\":\"SOMETHING_NEW\""))

        assertTrue(render(deck).contains("공유 당시 리캡 카드 <strong>5장</strong>"))
    }

    private fun read(json: String): ShareDeck = assertNotNull(ShareDeckReader.read(json, mapper))

    private fun render(deck: ShareDeck): String = renderer.renderDeck(CARD, deck, PUBLIC_ORIGIN)

    companion object {
        private const val PUBLIC_ORIGIN = "https://santacut.example"
        private val CARD = ShareCard(
            "T".repeat(43), "산타도와줘", "73.73", "3위", "선물 배송 출발", "2026년 12월 25일", "한마디",
            "2026년 12월 1일 10:02", "미리보기", "2026년 12월 2일 12:30",
        )

        /** 공유 브랜치에서 저장하던 1판 JSON 꼴(합성 예시). */
        private val V1_JSON = """
            {"version":1,"skin":"GIFT","cards":[
            {"index":0,"kind":"VERDICT","scoreText":"73.73","title":"단톡방 자판기","verdict":"판결 한 줄","stamp":"겨우 실었다","grade":"굴뚝에 걸쳐서 통과","gradeCode":"SCRAPED_THROUGH","cut":65,"cutDistance":"+8.73","passed":true,"rank":3,"rankingPending":false},
            {"index":1,"kind":"ROAST","scoreText":"73.73","chipLabel":"ㅋ 최대","chipValue":"12개","roast":"ㅋ 폭격기","flip":"근데 다정함"},
            {"index":2,"kind":"LETTER","scoreText":"73.73","letter":"올해 고마웠어"},
            {"index":3,"kind":"STORY","scoreText":"73.73","acts":[{"act":1,"months":"1~4월","line":"봄의 시작"}]},
            {"index":4,"kind":"ARCHETYPE","scoreText":"73.73","archetypeCode":"WORKSHOP_ELF","archetypeName":"약속 요정"},
            {"index":5,"kind":"DIMENSIONS","scoreText":"73.73","bars":[{"label":"공감","score":71.67}]}
            ]}
        """.trimIndent()

        /** 리캡 2판 모양으로 저장한 2판 JSON(합성 예시). 컷 아래 덱이다. */
        private val V2_SHAPE_JSON = """
            {"version":2,"skin":"COAL","cards":[
            {"index":0,"kind":"CUT","scoreText":"58.10","rank":7,"rankLabel":"참가자 9명 중 7등","ordinal":1,"quote":"빨리 와","chipText":"'빨리' 41번","label":"재촉왕상","line":"재촉은 늘 이 사람 몫이었다.","kicker":"산타 픽 · 뻔뻔 부문"},
            {"index":1,"kind":"PERSONA","scoreText":"58.10","rank":7,"rankLabel":"참가자 9명 중 7등","kicker":"올해의 단톡 캐릭터","title":"레전드 자칭왕","archetypeName":"벽난로 지킴이","personaLine":"새벽 두 시에 혼자 레전드를 수여하는 사람.","traits":["새벽 2시 출몰","최장 23일 연속"]},
            {"index":2,"kind":"VERDICT","scoreText":"58.10","rank":7,"rankLabel":"참가자 9명 중 7등","verdict":"내년 유망주","passed":false,"grade":"내년 맨 앞줄 대기","cutDistance":"-6.90","verdictLine":"판정 한 줄.","teaser":"그래서 산타의 올해 판정은…","deliveryNote":"선물은 내년 크리스마스로 예약됨","bandPosition":3,"bands":[{"label":"굴뚝에 걸쳐서 통과","range":"65~74","current":false},{"label":"내년 맨 앞줄 대기","range":"55~64","current":true}]},
            {"index":3,"kind":"CONCLUSION","scoreText":"58.10","rank":7,"rankLabel":"참가자 9명 중 7등","verdict":"내년 유망주","passed":false,"grade":"내년 맨 앞줄 대기","title":"레전드 자칭왕","bandTag":"내년맨앞줄","finalLine":"마지막 한 줄.","friendCall":"너는 뭐라고 적혔는지 까 봐","highlights":[{"label":"말풍선","value":"3,412개"},{"label":"출몰","value":"새벽 2시"}]}
            ]}
        """.trimIndent()

        /** 2판 JSON(합성 예시). */
        private val V2_JSON = """
            {"version":2,"skin":"GIFT","cards":[
            {"index":0,"kind":"VERDICT","scoreText":"73.73","rank":3,"topPercent":50,"verdict":"착한 아이","passed":true,"grade":"굴뚝에 걸쳐서 통과","cutDistance":"+8.73","verdictLine":"판정 한 줄."},
            {"index":1,"kind":"REASON","scoreText":"73.73","rank":3,"topPercent":50,"ordinal":1,"quote":"내일 몇 시에 볼까","chipText":"'ㄱ?' 발사 횟수 19번","label":"약속발사상","line":"판은 늘 여기서 열렸다.","dimTag":"협력 +"},
            {"index":2,"kind":"CONCLUSION","scoreText":"73.73","rank":3,"topPercent":50,"verdict":"착한 아이","passed":true,"grade":"굴뚝에 걸쳐서 통과","title":"약속 발사대","bandTag":"걸쳐서통과","finalLine":"마지막 한 줄.","friendCall":"우리 방에서 나보다 착한 애 나와"}
            ]}
        """.trimIndent()

        /** 컷 아래 덱 문구를 바꾸기(2026-12-02) 전에 저장한 2판 석탄 덱 JSON(합성 예시). 저장 문구는 고치지 않는다. */
        private val V2_COAL_JSON = """
            {"version":2,"skin":"COAL","cards":[
            {"index":0,"kind":"VERDICT","scoreText":"42.10","rank":9,"topPercent":80,"verdict":"나쁜 아이","passed":false,"grade":"석탄 당첨","cutDistance":"-22.90","verdictLine":"판정 한 줄."},
            {"index":1,"kind":"CUTLINE","scoreText":"42.10","rank":9,"topPercent":80,"grade":"석탄 당첨","bandDetail":"석탄 특송 출발"},
            {"index":2,"kind":"CONCLUSION","scoreText":"42.10","rank":9,"topPercent":80,"verdict":"나쁜 아이","passed":false,"grade":"석탄 당첨","title":"재촉 왕","bandTag":"석탄당첨","finalLine":"마지막 한 줄.","friendCall":"우리 방 석탄 동기 구함"}
            ]}
        """.trimIndent()
    }
}
