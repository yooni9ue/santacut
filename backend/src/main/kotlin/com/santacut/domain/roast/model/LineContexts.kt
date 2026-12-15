package com.santacut.domain.roast.model

import com.santacut.domain.analysis.model.ScoringMessage
import java.time.Duration
import java.time.MonthDay

/**
 * 작가에게 앞뒤 창을 보내는 본인 줄마다 그 줄 앞 [RADIUS]개, 뒤 [FORWARD_RADIUS]개 메시지(본인·상대, 가린 뒤). 리캡 12차(작가 프롬프트 16판)에서 더했다.
 * 10차 실측에서 작가가 말풍선 하나만 보고 장면('장부', '자취')을 지어내거나, 상대가 받아친 말('안 잠 화장실')을 모른 채 '칼같은 포착'이라 썼다.
 * 작가 입력([toInput])과 검증([textsOf])이 같은 창을 본다. 상대 말은 이 창과 검증에만 쓰고 저장하지 않으며, 로그 사유에서도 가린다([containsBare]).
 */
class LineContexts(
    private val values: Map<Int, List<ContextLine>>,
    private val hiddenNames: Set<String> = emptySet(),
    private val glosses: Map<Int, List<String>> = emptyMap(),
    private val centers: Map<Int, ContextLine> = emptyMap(),
    private val scenes: Map<Int, SceneFact> = emptyMap(),
    private val days: Set<MonthDay> = emptySet(),
) {
    /**
     * 분석한 메시지(본인·상대, 자리표시 포함)가 하나라도 있는 날(월·일, 한국 시각, 자정 경계). 보고서 문장의 날짜가 대화가 없던 날을 가리키는지 볼 때 쓴다(이슈 #217:
     * 메시지가 없는 '1월 9일'을 첫 ㄱㄱ 날로 썼다). 창을 만들지 않았으면 비었고, 그때는 날짜를 따지지 않는다.
     */
    fun messageDays(): Set<MonthDay> = days

    /** [lineId]번 줄의 장면 사실([SceneFact], recap-report 13판). 창을 만들지 않은 줄이면 null이다. */
    fun sceneOf(lineId: Int): SceneFact? = scenes[lineId]

    /**
     * 일정 장면 줄(이슈 #232): 장면 사실에 날짜 표현([SceneFact.mentionedDates])이 있는 줄을 장면마다 하나씩. 본인과 다른 사람이 날짜를 주고받은 장면([SceneFact.exchangesDates]),
     * 가운데 말풍선에 날짜가 든 줄, 날짜 표현이 많은 줄, 최근 줄 순이다. 운영 보고서가 칩 후보 줄 창만 받아 11월 23일 일정 장면(상대 '19일 점심 이후', 본인 '18일 당일치기')을 아예 몰랐다.
     */
    fun scheduleLineIds(): List<Int> = scenes.entries.filter { (_, fact) -> fact.mentionedDates.isNotEmpty() }
        .sortedWith(
            compareByDescending<Map.Entry<Int, SceneFact>> { (_, fact) -> fact.exchangesDates() }
                .thenByDescending { (id, _) -> centers[id]?.let { center -> SceneDate.allIn(center.text, center.self).isNotEmpty() } == true }
                .thenByDescending { (_, fact) -> fact.mentionedDates.size }
                .thenByDescending { (id, _) -> id },
        )
        .distinctBy { (_, fact) -> fact.scene }.map { (id, _) -> id }

    /** 작가 입력에 싣는 장면 사실(scene_facts). 줄 [lineIds] 가운데 장면 사실이 있는 것만 `줄번호 → 사실`로 싣는다. */
    fun sceneFactsFor(lineIds: Collection<Int>): Map<String, SceneFact> =
        lineIds.distinct().mapNotNull { id -> scenes[id]?.let { fact -> id.toString() to fact } }.toMap()

    /**
     * [lineId]번 줄 말풍선과 앞뒤 창의 헷갈리는 짧은 말 풀이(21판, [RoastRules.glossesIn]). `말풍선: 풀이`, `뒤1: 풀이`처럼 어느 메시지의 말인지 붙인다. 없으면 빈 목록이다.
     */
    fun glossesOf(lineId: Int?): List<String> = lineId?.let(glosses::get).orEmpty()

    /** 작가 입력에 싣는 풀이. 줄 [lineIds] 가운데 풀이가 있는 것만 `줄번호 → 풀이 목록`으로 싣는다. */
    fun glossesFor(lineIds: Collection<Int>): Map<String, List<String>> =
        lineIds.distinct().mapNotNull { id -> glosses[id]?.takeIf(List<String>::isNotEmpty)?.let { notes -> id.toString() to notes } }.toMap()

    /** [word]가 창 안에서 어림으로 가린 상대 쪽 성명('김윤아')인지. 차단 목록에는 넣지 않지만 작가 문장에 나오면 이름 의심으로 떨어뜨린다. */
    fun hidesName(word: String): Boolean = word in hiddenNames

    /** [lineId]번 줄 앞뒤 창 메시지를 보낸 날(월·일, 이슈 #260). 창이 없거나 보낸 때를 모르면 빈 집합이다. */
    fun daysOf(lineId: Int?): Set<MonthDay> = lineId?.let(values::get).orEmpty().mapNotNull { line -> line.at?.let(MonthDay::from) }.toSet()

    /** [lineId]번 줄 앞뒤 메시지 본문. [selfOnly]면 본인 메시지만이다. 창이 없으면 빈 목록이다. */
    fun textsOf(lineId: Int?, selfOnly: Boolean = false): List<String> =
        lineId?.let(values::get).orEmpty().filter { line -> !selfOnly || line.self }.map(ContextLine::text)

    /** [lineId]번 줄 창에서 자리 [offset](앞은 음수, 뒤는 양수)의 메시지를 작가 입력 꼴(`[다른 사람] +1분|본문`)로. 없으면 null이다(20판 훅 반전 글). */
    fun lineAt(lineId: Int?, offset: Int): String? = lineId?.let(values::get).orEmpty().firstOrNull { line -> line.offset == offset }?.toInputLine()

    /**
     * [lineId]번 줄 말풍선과 그 줄을 스스로 무른 창 자리 [offset]의 본인 말을 `지금 [본인]|본문 → 뒤2 [본인] +1분|본문`으로(23판 자기모순 짝). 창이나 그 자리가 없으면 null이다.
     */
    fun pairOf(lineId: Int?, offset: Int): String? {
        val id = lineId ?: return null
        val center = centers[id] ?: return null
        val undone = values[id].orEmpty().firstOrNull { line -> line.offset == offset && line.self } ?: return null
        return "${center.toInputLine()}$PAIR_ARROW${undone.toInputLine()}"
    }

    /** [lineId]번 줄 뒤 창(다음 답, 본인 다음 말)의 메시지 본문(20판). 창이 없으면 빈 목록이다. */
    fun textsAfter(lineId: Int?): List<String> = lineId?.let(values::get).orEmpty().filter { line -> line.offset > 0 }.map(ContextLine::text)

    /**
     * [lineId]번 줄 창에서 다른 사람이 본인보다 먼저 꺼낸 낱말 줄기(23판). 다른 사람 메시지에 처음 나온 자리가 본인(고른 말풍선과 창의 본인 메시지)에 처음 나온 자리보다 앞서면 든다.
     * 17차 심사 '가평 제안을 바로 던져 버림'은 다른 사람이 '가평?'이라 먼저 묻고 본인은 'ㅇㅇ 가평이나 양평'으로 받은 장면이었다. 창이 없으면 빈 집합이다.
     */
    fun partnerFirstStems(lineId: Int?): Set<String> {
        val id = lineId ?: return emptySet()
        val scene = (values[id].orEmpty() + listOfNotNull(centers[id])).sortedBy(ContextLine::offset)
        val firstOwn = scene.filter(ContextLine::self).flatMap { line -> TextProblems.contentStemsOf(line.text).map { stem -> stem to line.offset } }
            .groupBy({ (stem, _) -> stem }, { (_, offset) -> offset }).mapValues { (_, offsets) -> offsets.min() }
        return scene.filterNot(ContextLine::self).flatMap { line -> TextProblems.contentStemsOf(line.text).map { stem -> stem to line.offset } }
            .filter { (stem, offset) -> firstOwn[stem]?.let { own -> offset < own } ?: true }
            .map { (stem, _) -> stem }.toSet()
    }

    /** [lineId]번 줄 창의 상대 메시지 본문. 고른 말풍선 카드는 상대 반응의 낱말을 근거로 써도 된다(이름 꼴은 창에서 이미 가렸다). */
    fun partnerTextsOf(lineId: Int?): List<String> = lineId?.let(values::get).orEmpty().filterNot(ContextLine::self).map(ContextLine::text)

    /** [lineId]번 줄 뒤 창에 다른 사람 메시지가 있는지(그 말에 누가 답했는지, 13차). 창이 없으면 거짓이다. */
    fun repliedAfter(lineId: Int?): Boolean = lineId?.let(values::get).orEmpty().any { line -> !line.self && line.offset > 0 }

    /** 뒤 창이 있는 줄 가운데 다른 사람이 답한 줄의 비율(13차). 뒤 창이 하나도 없으면 0이다. 덱 전체 문장의 '조용함' 같은 말을 잰다. */
    fun replyShare(): Double {
        val answered = values.values.filter { lines -> lines.any { line -> line.offset > 0 } }
        if (answered.isEmpty()) return 0.0
        return answered.count { lines -> lines.any { line -> !line.self && line.offset > 0 } }.toDouble() / answered.size
    }

    /** 모든 창의 상대 메시지 본문. 상대에게서만 나온 이름 꼴 낱말을 찾을 때 쓴다. */
    fun partnerTexts(): List<String> = values.values.flatten().filterNot(ContextLine::self).map(ContextLine::text).distinct()

    /** 모든 창의 본인 메시지 본문(겹침 없음). 지어낸 낱말을 볼 때 대화 근거로 쓴다. 상대 말은 고른 말풍선의 창에서만 근거로 친다([partnerTextsOf]). */
    fun selfTexts(): List<String> = values.values.flatten().filter(ContextLine::self).map(ContextLine::text).distinct()

    /** 작가 입력에 싣는 앞뒤 창. 줄 [lineIds] 가운데 창이 있는 것을 `줄번호 → 줄 목록`으로 싣는다. */
    fun toInput(lineIds: Collection<Int>): Map<String, List<String>> = lineIds.distinct()
        .mapNotNull { id -> values[id]?.takeIf(List<ContextLine>::isNotEmpty)?.let { lines -> id.toString() to lines.map(ContextLine::toInputLine) } }
        .toMap()

    /**
     * 작가·편집 입력에 싣는 장면(22판). [toInput]의 앞뒤 창 사이에 가운데 말풍선을 `지금 [본인]|본문`으로 끼워, 누가 어떤 순서로 무슨 말을 했는지 한 줄로 읽게 한다.
     * 16차 심사에서 다른 사람이 거절한 일('출근 아니라서')을 본인이 한 일처럼 썼다. 가운데 말풍선은 검증 근거([textsOf])에는 넣지 않는다(말풍선 베낌 검사가 따로 본다).
     */
    fun sceneInput(lineIds: Collection<Int>): Map<String, List<String>> = lineIds.distinct()
        .mapNotNull { id -> values[id]?.takeIf(List<ContextLine>::isNotEmpty)?.let { lines -> id.toString() to (lines + listOfNotNull(centers[id])).sortedBy(ContextLine::offset).map(ContextLine::toInputLine) } }
        .toMap()

    /** [text]가 어느 창 메시지에 띄어쓰기를 빼고 그대로 있는지. 로그 사유에서 상대 말을 가릴 때 쓴다. */
    fun containsBare(text: String): Boolean {
        val bare = text.replace(WHITESPACE, "")
        return bare.isNotEmpty() && values.values.flatten().any { line -> bare in line.text.replace(WHITESPACE, "") }
    }

    /**
     * [text]에서 [length]자 이상 이어져 어느 창 메시지에 그대로 있는 첫 구간. 상대 말이 카드 문장에 그대로 실리지 않게 한다. 없으면 null이다.
     * [partnersOnly]면 다른 사람 메시지만 견준다(장문 보고서는 본인 말을 짧게 옮겨도 되고 다른 사람 말만 막는다).
     */
    fun sharedRun(text: String, length: Int, partnersOnly: Boolean = false): String? {
        if (text.length < length) return null
        val joined = linesFor(partnersOnly).joinToString(LINE_BREAK, transform = ContextLine::text)
        return text.windowed(length).firstOrNull { window -> window.isNotBlank() && window in joined }
    }

    /**
     * [text]에서 띄어쓰기·문장 부호를 뺀 [length]자 이상 구간이 어느 창 메시지(같은 방식으로 뺀 것)에 그대로 있는 첫 구간(13차).
     * 띄어쓰기를 바꾸거나 따옴표로 쪼개 상대 말을 옮기는 길을 막는다. [partnersOnly]면 다른 사람 메시지만 견준다([sharedRun]). 없으면 null이다.
     */
    fun sharedBareRun(text: String, length: Int, partnersOnly: Boolean = false): String? {
        val bare = NOT_WORD.replace(text, "")
        if (bare.length < length) return null
        val joined = linesFor(partnersOnly).joinToString(LINE_BREAK) { line -> NOT_WORD.replace(line.text, "") }
        return bare.windowed(length).firstOrNull { window -> window in joined }
    }

    private fun linesFor(partnersOnly: Boolean): List<ContextLine> = values.values.flatten().filter { line -> !partnersOnly || !line.self }

    companion object {
        val EMPTY = LineContexts(emptyMap())
        private const val QUOTE_TAG = "말풍선: "
        private const val PAIR_ARROW = " → "
        private val NOT_WORD = Regex("[^가-힣ㄱ-ㅎㅏ-ㅣ0-9A-Za-z]")

        /** 작가 입력과 검증이 보는 앞 메시지 수. */
        const val RADIUS = 2

        /**
         * 작가 입력과 검증이 보는 뒤 메시지 수(작가 프롬프트 20판에서 2에서 늘렸다). 14차 심사에서 반전이 다른 사람 되물음 다음 본인 실토('서폿도 …이었음')에 있었는데
         * 창이 되물음에서 끊겨 작가가 그 반전을 쓰면 대화에 없는 낱말로 떨어졌다.
         */
        const val FORWARD_RADIUS = 4

        /** 앞뒤 창을 같은 장면으로 보는 이웃 메시지 사이 최대 간격. 이보다 벌어지면 창을 끊는다. */
        val MAX_GAP: Duration = Duration.ofMinutes(30)

        /** 날짜가 바뀐 이웃 메시지를 다른 장면으로 보는 최소 간격. 자정 앞뒤로 이어진 대화는 끊지 않는다. */
        val MIN_DATE_GAP: Duration = Duration.ofMinutes(5)
        private val WHITESPACE = Regex("\\s+")
        private const val LINE_BREAK = "\n"

        /**
         * 메시지 [messages](시각순)에서 본인 줄 번호 [numbers]마다 앞뒤 창을 만든다. 줄 번호는 [RoastLines.of]와 같게 자리표시가 아닌 본인 메시지 순번이다.
         * 본문은 [rules]로 가리고 이름 줄기 패턴 [names]로 다시 가린다. 상대 메시지는 성으로 시작하는 세 글자 낱말 가운데 본인 말([ownText])에 없는 것도 이름으로 가린다
         * ([RoastRules.bareFullNamesIn], '박승우 경기 곧 시작'), 조사가 붙은 두 글자 이름도 가린다([RoastRules.bareGivenNamesIn], '승우가 늦는대'). 이 어림 이름은 창 안에서만 가리고
         * 차단 목록·배운 이름에는 넣지 않는다(흔한 말을 잘못 막지 않게 한다). 어림 성명은 작가 문장에 나오면 이름 의심으로 떨어뜨리게 따로 둔다([hidesName]).
         * 호칭으로 찾은 이름 줄기('승우형'의 승우)와 가린 낱말은 [masked]에, 새로 배운 이름 줄기는 [learned]에 더한다(본인 줄도 다시 가리게 한다).
         */
        fun of(
            messages: List<ScoringMessage>,
            numbers: Set<Int>,
            rules: RoastRules,
            names: MaskPattern?,
            ownText: String,
            masked: MutableList<String>,
            learned: MutableList<String>,
        ): LineContexts {
            val selfIndices = messages.indices.filter { index -> messages[index].isSelf() && !messages[index].isPlaceholder() }
            val hidden = mutableSetOf<String>()
            val values = numbers.mapNotNull { number ->
                val center = selfIndices.getOrNull(number - 1) ?: return@mapNotNull null
                val before = neighbors(messages, center, BACKWARD)
                val after = neighbors(messages, center, FORWARD)
                val lines = before.mapIndexed { order, index -> lineOf(messages[center], messages[index], -(order + 1), rules, names, ownText, Collected(masked, learned, hidden)) } +
                    after.mapIndexed { order, index -> lineOf(messages[center], messages[index], order + 1, rules, names, ownText, Collected(masked, learned, hidden)) }
                number to lines.sortedBy(ContextLine::offset)
            }.toMap()
            val glosses = numbers.mapNotNull { number -> selfIndices.getOrNull(number - 1)?.let { center -> glossesAt(messages, center, rules)?.let { notes -> number to notes } } }.toMap()
            val centers = numbers.mapNotNull { number ->
                selfIndices.getOrNull(number - 1)?.let { center -> number to lineOf(messages[center], messages[center], ContextLine.CENTER, rules, names, ownText, Collected(masked, learned, hidden)) }
            }.toMap()
            val timeline = SceneTimeline.of(messages, selfIndices)
            val scenes = numbers.mapNotNull { number -> selfIndices.getOrNull(number - 1)?.let { center -> number to timeline.factAt(center, windowAt(messages, center)) } }.toMap()
            return LineContexts(values, hidden, glosses, centers, scenes, messages.map { message -> MonthDay.from(message.localTime) }.toSet())
        }

        /**
         * 메시지 [messages](시각순)에서 일정을 말한 본인 줄 번호(이슈 #232). 본인 말풍선에 날짜 표현([SceneDate])이 있고 앞뒤 창에 다른 사람 메시지가 있는 줄이다.
         * 앞뒤 창에서 다른 사람도 날짜를 말한 줄(날짜를 주고받은 장면)이 앞이고, 같으면 최근 줄이 앞이다. 줄 번호는 [of]와 같다.
         * 작가에게 보낼 줄을 막마다 글자 수로 줄일 때([RoastLines.trimmed]) 이 줄이 빠져 일정 장면이 보고서 재료에서 사라지지 않게 한다. 본문은 남기지 않는다.
         */
        fun scheduleNumbersOf(messages: List<ScoringMessage>): List<Int> =
            messages.indices.filter { index -> messages[index].isSelf() && !messages[index].isPlaceholder() }.withIndex()
                .filter { (_, center) -> SceneDate.allIn(messages[center].normalizedText(), true).isNotEmpty() && windowAt(messages, center).any { (_, index) -> !messages[index].isSelf() } }
                .sortedWith(compareByDescending<IndexedValue<Int>> { (_, center) -> partnerDated(messages, center) }.thenByDescending(IndexedValue<Int>::index))
                .map { (order, _) -> order + 1 }

        /** 가운데 메시지 [center]의 앞뒤 창에 다른 사람이 말한 날짜 표현이 있는지. */
        private fun partnerDated(messages: List<ScoringMessage>, center: Int): Boolean =
            windowAt(messages, center).any { (_, index) -> !messages[index].isSelf() && SceneDate.allIn(messages[index].normalizedText(), false).isNotEmpty() }

        /**
         * 가운데 메시지 [center]와 그 앞뒤 창의 헷갈리는 짧은 말 풀이(21판). 풀이는 찾은 짧은 말의 뜻만 담고 본문은 담지 않으므로 [hooksOf]처럼 가리기 전 원문에서 찾는다
         * (가린 본문에서는 '마음만'이 이름 꼴로 가려져 사양 풀이를 놓쳤다). 창 메시지는 순서 표시([ContextLine.orderTagOf])를 붙인다. 풀이가 없으면 null이다.
         */
        private fun glossesAt(messages: List<ScoringMessage>, center: Int, rules: RoastRules): List<String>? {
            val own = rules.glossesIn(messages[center].normalizedText()).map { note -> "$QUOTE_TAG$note" }
            val window = windowAt(messages, center).flatMap { (offset, index) ->
                rules.glossesIn(messages[index].normalizedText()).map { note -> "${ContextLine.orderTagOf(offset)}: $note" }
            }
            return (own + window).distinct().takeIf(List<String>::isNotEmpty)
        }

        /** 가운데 메시지 [center]의 앞뒤 창 자리(앞은 음수, 뒤는 양수)와 메시지 순번 짝. 자리 순서다. */
        private fun windowAt(messages: List<ScoringMessage>, center: Int): List<Pair<Int, Int>> {
            val before = neighbors(messages, center, BACKWARD).mapIndexed { order, index -> -(order + 1) to index }
            val after = neighbors(messages, center, FORWARD).mapIndexed { order, index -> order + 1 to index }
            return (before + after).sortedBy { (offset, _) -> offset }
        }

        /**
         * 메시지 [messages](시각순)의 본인 줄마다 훅 표시([HookFlag], 13차). 줄 번호는 [of]와 같다. 앞뒤 창과 같은 장면 끊기로 본 바로 다음·바로 앞 메시지가
         * 다른 사람의 뒤집는 답이면 [HookFlag.REPLY_FLIP], 본인의 어긋나는 말이면 [HookFlag.SELF_FLIP], 본인의 실행 말이면 [HookFlag.FOLLOW_THROUGH]이다.
         * 뒤 창의 본인 말이 이 말을 스스로 무르면([HookMarks.contradicts]) [HookFlag.SELF_CONTRADICTION]이고(23판), 반전 글 자리는 그 무른 말이다.
         * 표시만 남기고 본문은 남기지 않는다(가리기 전 원문을 보지만 표지 낱말만 찾는다).
         */
        fun hooksOf(messages: List<ScoringMessage>, marks: HookMarks): LineHooks {
            val selfIndices = messages.indices.filter { index -> messages[index].isSelf() && !messages[index].isPlaceholder() }
            val flagged = selfIndices.mapIndexedNotNull { order, center ->
                val previous = neighbors(messages, center, BACKWARD).firstOrNull()
                val after = neighbors(messages, center, FORWARD)
                val undoneAt = contradictionOffsetOf(messages, center, after, marks)
                val flags = flagsAt(messages, previous, after, marks) + setOfNotNull(HookFlag.SELF_CONTRADICTION.takeIf { undoneAt != null })
                flags.takeIf { found -> found.isNotEmpty() }?.let { found -> HookedLine(order + 1, found, undoneAt ?: triggerOffsetOf(found, messages, after, marks)) }
            }
            val reactions = selfIndices.mapIndexedNotNull { order, center ->
                neighbors(messages, center, FORWARD).map(messages::get).filterNot(ScoringMessage::isSelf)
                    .sumOf { reply -> marks.reactionOf(reply.normalizedText()) }.takeIf { score -> score > 0 }?.let { score -> order + 1 to score }
            }.toMap()
            return LineHooks(
                flagged.associate { line -> line.number to line.flags }, flagged.mapNotNull { line -> line.trigger?.let { offset -> line.number to offset } }.toMap(), reactions,
            )
        }

        /** 앞 메시지 [previous]와 뒤 메시지들 [after](가까운 것부터)로 본 표시. 뒤집는 답은 뒤 창의 첫 다른 사람 메시지에서 본다. */
        private fun flagsAt(messages: List<ScoringMessage>, previous: Int?, after: List<Int>, marks: HookMarks): Set<HookFlag> {
            val next = after.firstOrNull()?.let(messages::get)
            val reply = after.map(messages::get).firstOrNull { message -> !message.isSelf() }
            val ownNeighbors = listOfNotNull(previous?.let(messages::get), next).filter(ScoringMessage::isSelf)
            return setOfNotNull(
                HookFlag.REPLY_FLIP.takeIf { reply != null && marks.flipsReply(reply.normalizedText()) },
                HookFlag.SELF_FLIP.takeIf { ownNeighbors.any { message -> marks.flipsSelf(message.normalizedText()) } },
                HookFlag.FOLLOW_THROUGH.takeIf { next != null && next.isSelf() && marks.followsThrough(next.normalizedText()) },
            )
        }

        /**
         * 뒤 창 [after]에서 가운데 본인 말 [center]를 스스로 무른 첫 본인 메시지의 창 자리(23판, [HookMarks.contradicts]). 없으면 null이다.
         * 17차 심사에서 가장 웃긴 문장은 이런 자기모순('양심상 랭은 안 돌린다더니 펜타킬부터 올림')이었는데, 작가가 찾지 못한 덱은 범용 문장으로 채웠다.
         */
        private fun contradictionOffsetOf(messages: List<ScoringMessage>, center: Int, after: List<Int>, marks: HookMarks): Int? {
            val said = messages[center].normalizedText()
            return after.indexOfFirst { index -> messages[index].isSelf() && marks.contradicts(said, messages[index].normalizedText()) }.takeIf { at -> at >= 0 }?.plus(1)
        }

        /**
         * 표시 [flags] 가운데 뒤 창에서 반전을 낸 메시지의 창 자리(20판). 다른 사람이 뒤집었으면 그 답, 아니면 실제로 어긋나거나([HookMarks.flipsSelf]) 바로 실행한([HookMarks.followsThrough])
         * 본인 다음 말([after]의 첫 메시지)이다. 본인 앞 말만 어긋난 표시처럼 뒤 창에 반전 글이 없으면 null이다. 작가 입력에 반전 글을 싣는 데 쓴다([LineHooks.triggerOf]).
         */
        private fun triggerOffsetOf(flags: Set<HookFlag>, messages: List<ScoringMessage>, after: List<Int>, marks: HookMarks): Int? {
            val replyAt = after.indexOfFirst { index -> !messages[index].isSelf() }.takeIf { at -> at >= 0 }
            val next = after.firstOrNull()?.let(messages::get)?.takeIf(ScoringMessage::isSelf)?.normalizedText()
            val nextFlips = next != null && (marks.flipsSelf(next) || marks.followsThrough(next))
            return when {
                HookFlag.REPLY_FLIP in flags && replyAt != null -> replyAt + 1
                nextFlips && (HookFlag.SELF_FLIP in flags || HookFlag.FOLLOW_THROUGH in flags) -> 1
                else -> null
            }
        }

        /** 훅 표시가 붙은 본인 줄 [number]의 표시 [flags]와 반전 글의 창 자리 [trigger](없으면 null). */
        private class HookedLine(val number: Int, val flags: Set<HookFlag>, val trigger: Int?)

        /** 창을 만들며 모으는 것: 차단 목록에 넣을 가린 낱말 [masked], 다시 가릴 이름 줄기 [learned], 창 안에서만 가린 어림 성명 [hidden]. */
        private class Collected(val masked: MutableList<String>, val learned: MutableList<String>, val hidden: MutableSet<String>)

        private const val BACKWARD = -1
        private const val FORWARD = 1

        /**
         * [center] 앞([step] -1, [RADIUS]개)이나 뒤([step] 1, [FORWARD_RADIUS]개)로 자리표시·빈 메시지를 건너뛴 메시지 순번(가까운 것부터).
         * 날짜가 바뀌거나 이웃한 메시지 사이가 [MAX_GAP]보다 벌어지면 거기서 끊는다(작가 프롬프트 17판: 다음 날 다른 이야기를 같은 장면으로 엮었다).
         * 건강·약·돈 사정이 드러나는 메시지([SensitiveText])는 본인 말이든 남의 말이든 창에 넣지 않고 건너뛴다(15차).
         */
        private fun neighbors(messages: List<ScoringMessage>, center: Int, step: Int): List<Int> {
            val picked = mutableListOf<Int>()
            val radius = if (step == FORWARD) FORWARD_RADIUS else RADIUS
            var previous = messages[center]
            var index = center + step
            while (index in messages.indices && picked.size < radius) {
                val message = messages[index]
                if (breaksScene(previous, message)) break
                if (!message.isPlaceholder() && message.normalizedText().isNotBlank() && !SensitiveText.reveals(message.normalizedText())) picked += index
                previous = message
                index += step
            }
            return picked
        }

        /** 두 메시지 [first], [second] 사이에서 장면이 끊기는지: [MAX_GAP]보다 벌어졌거나, 날짜가 바뀌었고 [MIN_DATE_GAP] 이상 벌어졌다(자정을 넘긴 한 대화는 잇는다). */
        internal fun breaksScene(first: ScoringMessage, second: ScoringMessage): Boolean {
            val gap = Duration.between(first.localTime, second.localTime).abs()
            return gap > MAX_GAP || (first.localTime.toLocalDate() != second.localTime.toLocalDate() && gap >= MIN_DATE_GAP)
        }

        private fun lineOf(
            center: ScoringMessage,
            message: ScoringMessage,
            offset: Int,
            rules: RoastRules,
            names: MaskPattern?,
            ownText: String,
            collected: Collected,
        ): ContextLine {
            val scrubbed = rules.scrub(message.normalizedText())
            collected.masked += scrubbed.masked + scrubbed.names
            collected.learned += scrubbed.names
            val renamed = names?.maskIn(scrubbed.text, collected.masked) ?: scrubbed.text
            val common = { stem: String -> stem in ownText }
            val fullNames = if (message.isSelf()) emptyList() else rules.bareFullNamesIn(renamed, common)
            val givenNames = if (message.isSelf()) emptyList() else rules.bareGivenNamesIn(renamed, common)
            collected.hidden += fullNames
            val text = rules.namePattern(fullNames + givenNames)?.maskIn(renamed, mutableListOf()) ?: renamed
            return ContextLine(message.isSelf(), offset, Duration.between(center.localTime, message.localTime).toMinutes(), ContextLine.clipped(text), message.localTime)
        }
    }
}
