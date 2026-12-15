package com.santacut.domain.roast.model

import com.santacut.domain.dossier.model.FinalSound
import com.santacut.domain.dossier.model.Josa
import java.time.MonthDay

/**
 * 작가 문장 하나가 검증에 떨어진 사유 목록. 비어 있으면 통과다.
 * 사유는 다시 쓰기 요청과 검증 결과에 쓰고, 로그에는 본인 말을 가리고 길이를 자른 꼴로만 남긴다([RoastChecks.loggedReasons]).
 */
class TextProblems(private val values: List<String>) {
    fun toList(): List<String> = values.toList()

    /** 사유마다 앞에 [label]을 붙인다. 짝처럼 한 필드에 문장이 둘일 때 어느 쪽인지 알린다. */
    fun labeled(label: String): List<String> = values.map { reason -> "$label: $reason" }

    companion object {
        /** 따옴표·낫표 인용. 곧은·둥근 작은따옴표와 큰따옴표, 홑·겹낫표를 본다. 유행어 세기도 이 인용 밖만 본다([RoastRules.slangCountIn]). */
        val QUOTE = Regex("'([^'\\n]*)'|‘([^’\\n]*)’|\"([^\"\\n]*)\"|“([^”\\n]*)”|「([^」\\n]*)」|『([^』\\n]*)』")

        /** 말풍선을 보낸 날도 서버 사실도 아닌 날짜를 쓴 사유의 틀 머리(떨어진다, 이슈 #260). */
        const val UNSUPPORTED_DATE = "없는 날짜"

        /** 번역투 표지를 쓴 사유의 틀 머리(떨어진다, 편집이 고쳐 쓴다, 21판). */
        const val TRANSLATIONESE = "번역투"

        /** 맥락에 따라 자연스러울 수도 있는 번역투 낌새의 틀 머리(벌점, 21판). */
        const val TRANSLATIONESE_SOFT = "번역투 낌새"

        /** 음슴체가 아닌 끝으로 맺은 사유의 틀 머리(떨어진다, 편집이 고쳐 쓴다, 22판). */
        const val NON_EUMSEUM = "음슴체 밖 끝말"

        /** 덱마다 되풀이된 틀을 쓴 사유의 틀 머리(무거운 벌점, 22판). */
        const val STALE_FRAME = "덱마다 되풀이된 틀"

        /** 적은 횟수의 버릇을 '언제나', '달고 살아'로 부풀린 사유의 틀 머리(떨어진다, 편집이 고쳐 쓴다, 23판, [RoastBrief.inflatedHabitIn]). */
        const val INFLATED_HABIT = "부풀린 잦음"

        /** 부풀린 잦음을 보는 문장 종류(23판). 근거 한 줄은 카드 칩으로 [frequencyClaims]가 따로 본다. */
        private val HABIT_CLAIM_KINDS = setOf(RoastTextKind.VERDICT_LINE, RoastTextKind.FINAL_LINE, RoastTextKind.SANTA_MEMO, RoastTextKind.PERSONA_LINE)

        /** 캐릭터 한 줄이 숫자를 늘어놓은 사유의 틀 머리(무거운 벌점, 22판). 16차 '최고 3연타, 그리고 평균 11자'. */
        const val PERSONA_NUMBERS = "캐릭터 한 줄이 숫자를 늘어놓았다"

        /** 음슴체 끝을 보는 문장 종류(22판). 라벨·칭호는 명사구라 보지 않는다. */
        private val SENTENCE_KINDS = setOf(RoastTextKind.VERDICT_LINE, RoastTextKind.EVIDENCE_LINE, RoastTextKind.FINAL_LINE, RoastTextKind.SANTA_MEMO, RoastTextKind.PERSONA_LINE)
        private val DIGIT = Regex("[0-9]")

        /** 틀린 활용 꼴을 쓴 사유의 틀 머리(떨어진다, 편집이 고쳐 쓴다, 21판). 본인 입버릇 표기는 빼고 본다. */
        const val MISSPELLING = "맞춤법"

        /** 맞춤법을 보지 않는 문장 종류(21판). 라벨·칭호는 입버릇을 붙여 지은 상 이름·부르는 말이라 활용 꼴이 아니다. */
        private val UNSPELLED_KINDS = setOf(RoastTextKind.LABEL, RoastTextKind.TITLE)
        private const val PARENTHESES = "()"
        private val HANGUL_RUN = Regex("[가-힣]{2,}")

        /** 다른 구간의 표현을 보는 문장 종류. 구간을 말하는 판정 한 줄, 칭호, 마지막 한 줄이다. */
        private val BAND_KINDS = setOf(RoastTextKind.VERDICT_LINE, RoastTextKind.TITLE, RoastTextKind.FINAL_LINE)

        /** 어느 덱에나 붙는 낱말의 앞 두 글자. 이 낱말만으로는 근거와 겹친 것으로 치지 않는다(칩 뜻 풀이의 말풍선·보낸도 여기 든다). */
        private val GENERIC_STEMS = setOf("산타", "올해", "이건", "그건", "이거", "그거", "인정", "장부", "말풍", "보낸", "보냈")
        private const val GENERIC_STEM_LENGTH = 2

        /** [text]의 두 글자 이상 한글 낱말 앞 두 글자 가운데 흔한 말([GENERIC_STEMS])이 아닌 것(20판). 근거 카드 펀치가 반전 낱말을 썼는지 볼 때 쓴다. */
        fun contentStemsOf(text: String): Set<String> =
            HANGUL_RUN.findAll(QUOTE.replace(text, " ")).map { match -> match.value.take(GENERIC_STEM_LENGTH) }.filterNot(GENERIC_STEMS::contains).toSet()

        /** [sharesStem]이 견주는 낱말 앞 글자 수. */
        private const val STEM_LENGTH = 2
        private const val GENERIC = "일반론(말풍선·칩과 겹치는 낱말이 없다)"
        private const val FLAT_ENDING = "끝이 밋밋하다(명사나 따옴표로 끝내지 말고 찌른다. ~함·~임·~각·~중 같은 밈 끝은 관찰 뒤 펀치 박자에서만 쓴다)"
        private const val DESCRIPTIVE_TITLE = "칭호가 서술형이다(밈형 명사구로 쓴다)"
        private const val COPIED_EXAMPLE = "예시 문장을 그대로 옮겼다(이 사람의 말풍선과 칩으로 새로 쓴다)"
        private const val EMPTY_VERDICT_SLOT = "판정 자리가 비었거나 입버릇만 넣었다(버릇을 말하는 낱말로 채운다)"
        private const val RESTATED_CHIP = "칩 이름을 그대로 옮겼다(칩이 센 버릇의 뜻을 말한다)"
        private const val ONE_BEAT = "한 박자 묘사다(관찰 한 마디 뒤에 펀치나 결과를 한 마디 더 붙인 두 박자로 쓴다)"
        private const val FLAT_FIRST_BEAT = "첫 박자 끝이 밋밋하다(관찰은 명사로 끝내지 말고 ~함·~임·~음·~다처럼 맺은 온전한 문장으로 쓴다)"
        private const val COMMA_JOINED = "두 박자를 쉼표로 이었다(관찰과 펀치를 마침표로 끊은 두 문장으로 쓴다)"
        private const val TEMPLATE_TAIL = "틀 끝말만 붙였다(이 사람 대화에 나온 구체 낱말(물건·일·장소)을 하나 넣어 그것으로 찌른다)"
        private const val GROUP_WORD = "둘이 나눈 대화라 단톡·방·다들을 쓰지 않는다(둘이서, 둘 사이처럼 쓴다)"
        private const val VERDICT_OVERFLOW = "판정 한 줄이 판정 틀보다 박자가 많다(정해 준 틀의 문장 수로 끝내고 문장을 덧붙이지 않는다)"
        private const val ECHOED_PUNCH = "두 번째 박자가 칩·말풍선을 되읽는다(칩 낱말 말고 그 버릇이 낳은 결과나 펀치를 말한다)"
        private const val HABITLESS_VERDICT = "판정 한 줄이 구간·판정만 되읽는다(이 사람 버릇이나 입버릇을 한 낱말 넣어 찌른다)"
        const val EVALUATIVE_PUNCH = "둘째 박자가 칭찬 평가로 끝난다(대단함·매끄러움·에너지가 됨 대신 놀림·반전·그래서 벌어진 일로 찌른다)"
        private const val EVALUATIVE_CLOSE = "칭찬 평가로 맺었다(대단함·따뜻하게 함 대신 놀림·반전·선언으로 맺는다)"
        private const val NO_END_MARK = "문장 끝 표시가 없다(마침표나 slang 표기로 맺는다)"
        private const val DESCRIPTIVE_FINAL = "마지막 한 줄이 버릇 묘사로 끝난다(연발함·외침 대신 판정·구간과 묶은 선언이나 반전으로 찌른다)"
        private const val ARROW = '←'
        private const val ARROW_FRAME = "← 이 부분 진짜 감동"
        private const val STRAY_ARROW = "화살표는 작은따옴표 인용 바로 뒤에만 쓴다('○○' ← 이 부분 진짜 감동)"

        /** 화살표 앞에서 건너뛰는 끝 마침표·공백. */
        private val BEFORE_ARROW = Regex("[.\\s]+$")

        /** 시간대에 붙인 잦음 말('아침 여덟 시마다', '새벽마다'). 시는 숫자·셈말 시각 뒤에만 본다('택시마다', '도시마다'는 아니다). */
        private val TIMED_FREQUENCY = Regex(
            "(?:(?:[0-9]+|한|두|세|네|다섯|여섯|일곱|여덟|아홉|열|열한|열두) ?(시)|(?<![가-힣])(?:한|매일 ?)?(새벽|아침|점심|저녁|밤|오전|오후|주말|평일|출근길|퇴근길))마다",
        )
        private const val HOUR_MARK = "시"

        /** 칩 글이 시각을 말하는 꼴('8시', '21시'). '3시간'은 시각이 아니다. */
        private val HOUR_VALUE = Regex("[0-9]+시(?!간)")
        private const val ABSTRACT_TITLE = "칭호가 추상 명사로 끝난다(고마움·즐거움 대신 사람을 부르는 말로 쓴다)"

        /** 산타가 하는 말이라 본인 말투를 막는 문장 종류. */
        private val SANTA_VOICE_KINDS = setOf(RoastTextKind.VERDICT_LINE, RoastTextKind.FINAL_LINE)

        /** 순위 자랑을 막는 문장 종류. 작가는 순위를 모른다. */
        private val RANK_KINDS = BAND_KINDS + RoastTextKind.SANTA_MEMO

        /** 칭찬 평가 끝말을 막는 결론 문장 종류. 근거 한 줄은 펀치 박자만 따로 본다. */
        private val CLOSING_KINDS = setOf(RoastTextKind.FINAL_LINE, RoastTextKind.SANTA_MEMO)

        /** 판정 한 줄·마지막 한 줄 끝에 있어야 하는 끝 표시(따옴표가 뒤에 붙어도 된다). */
        private val END_MARK = Regex("[.?~…]['\"’”]*\\s*$")

        /** 칭호 끝에 오면 추상 명사로 보는 음절(고마움, 즐거움). */
        private const val ABSTRACT_TITLE_ENDING = '움'

        /** 박자를 가르는 자리: 문장 끝 표시(마침표, 물음표, 느낌표, 말줄임표, 물결표, 쉼표) 뒤의 공백. */
        private val BEAT_BREAK = Regex("[.?!…~,]+\\s+")

        /** 문장을 가르는 자리: 쉼표를 뺀 문장 끝 표시 뒤의 공백. 판정 한 줄이 틀보다 문장을 덧붙였는지 셀 때 쓴다. */
        private val SENTENCE_BREAK = Regex("[.?!…~]+\\s+")

        /** 문장 끝 부호로 맺은 박자. 쉼표로 이어 받는 박자는 명사구 깔기라 끝이 밋밋한지 보지 않는다. */
        private val SENTENCE_CLOSE = Regex("[.?!…~]['\"’”]*$")

        /** 칩 횟수가 이 이상이면 '마다·매일·남발'처럼 잦다고 말해도 된다. */
        private const val FREQUENT_COUNT = 10.0

        /** 'N번에 1번' 칩에서 N이 이 이하면 잦다. */
        private const val FREQUENT_EVERY = 5.0

        /** 비율 칩이 이 이상(%)이면 잦다. */
        private const val FREQUENT_PERCENT = 20.0
        private val PLAIN_COUNT = Regex("([0-9][0-9,]*)번")
        private val EVERY = Regex("([0-9][0-9,]*)번에 1번")
        private val PERCENT_VALUE = Regex("([0-9]+(?:\\.[0-9]+)?)%")

        /** 근거 한 줄이 가져야 하는 박자 수(관찰, 펀치). */
        private const val MIN_BEATS = 2

        /** 박자로 치려면 있어야 하는 한글·자모 글자 수. 허용 유행어만으로 된 박자('엄…')는 글자가 적어도 박자다. */
        private const val MIN_BEAT_LETTERS = 2
        private val LETTER = Regex("[가-힣ㄱ-ㅎㅏ-ㅣ]")

        /** 박자를 가를 때 따옴표 인용 안을 채우는 글자. 인용한 입버릇('ㄱ?')의 물음표로 박자를 가르지 않게 한다. */
        private const val QUOTE_FILL = "_"

        /** 물음표로 맺은 첫 박자는 되묻는 말('다들 가능?')이라 끝이 밋밋한지 보지 않는다. */
        private const val QUESTION_MARK = "?"

        /** 판정 한 줄의 버릇 낱말을 견줄 앞 글자 수. 활용으로 끝이 바뀌어도(폭격·폭격기) 같은 낱말로 본다. */
        private const val HABIT_STEM_LENGTH = 2

        /** 판정 한 줄의 버릇 검사에서 버릇 낱말로 치지 않는 앞 두 글자. 어느 판정에나 붙는 말이다. */
        private val VERDICT_GENERIC_STEMS = setOf("산타", "올해", "장부", "명단", "선물", "석탄", "굴뚝", "판정", "결산")
        private val JAMO_RUN = Regex("[ㄱ-ㅎㅏ-ㅣ]+")

        /** 판정 자리의 낱말이 입버릇 뒤에 붙여도 되는 조사 길이. '출발이'도 입버릇 '출발'로 본다. */
        private const val PARTICLE_LENGTH = 1
        private const val SPACE = " "

        /** 라벨 안에서 이만큼 이어진 음절이 말풍선에 그대로 있으면 베낀 라벨로 본다. */
        const val COPIED_LABEL_LENGTH = 3

        /** 앞 카드 문장과 이만큼 이상 같은 한글 낱말이 겹치면 되풀이로 본다. */
        private const val REPEATED_WORD_LENGTH = 3

        /** 이만큼의 카드(이 카드 포함)에 나오면 짧은 낱말도 되풀이로 본다. */
        private const val REPEATED_CARD_COUNT = 3

        /** 되풀이로 치지 않는 흔한 부사·대명사·서술어. 카드마다 나와도 틀에 찍은 문장으로 읽히지 않는다. */
        private val REPEAT_STOPWORDS = setOf(
            "진짜", "그냥", "매번", "항상", "이미", "아직", "벌써", "결국", "역시", "완전", "너는", "네가",
            "있다", "없다", "했다", "한다", "이다", "거다", "거야", "오늘도", "수준이다",
        )

        /** 빈칸 낱말 바로 뒤에서 받침을 맞춰 보는 조사 꼴. 긴 꼴(으로, 이야)을 먼저 맞춘다. */
        private const val PARTICLE_FORMS = "으로|이야|은|는|이|가|을|를|로|야|과|와"

        /** 조사를 맞춰 볼 빈칸 낱말의 최소 음절 수. 한 음절 낱말은 다른 말('나이')에 섞여 오탐이 잦다. */
        private const val MIN_PARTICLE_WORD = 2
        private const val PARTICLE_GROUP = 2

        /** 라벨끼리 이만큼의 첫머리 음절이 같으면 겹친 라벨로 본다. */
        private const val LABEL_HEAD_LENGTH = 3

        /** 끝 표시(마침표, 물결표, 말줄임표, 따옴표, 공백)를 뗀 문장 끝. */
        private val TRAILING_MARKS = Regex("[\\s.,~…?!'\"‘’“”]+$")

        /** 따옴표 인용으로 끝나는 문장(끝의 마침표·공백만 뗀다). "약속은 늘 '빨리'."처럼 인용으로 맺으면 명사 끝처럼 밋밋하다. */
        private val QUOTE_ENDING = Regex("['\"’”」』][\\s.]*$")
        private const val HANGUL_FIRST = 0xAC00
        private const val HANGUL_LAST = 0xD7A3
        private const val JONGSEONG_COUNT = 28

        /** 받침 ㅁ의 종성 번호. ~함·~음·~봄·~챙김처럼 명사형으로 요약한 끝이 이 받침으로 끝난다. */
        private const val JONGSEONG_MIEUM = 16

        /** 받침이 있어도 문장 끝일 수 있는 종성: ㄴ(~군, ~건), ㄹ(~걸, ~할), ㅆ(~했·~었 줄임). 그 밖의 받침 끝은 명사(타입, 버릇, 폭격)로 본다. */
        private val SENTENCE_JONGSEONG = setOf(4, 8, 20)

        /**
         * 두 박자 한 줄의 끝에 써도 되는 반말 밈 끝 음절. 동사 줄기에 ㅁ을 붙인 꼴(~함·~임·~됨·~짐·~김, 돌림·외침·꽂음·보냄 등)의 끝 음절이다.
         * 받침 ㅁ인 음절이라도 이 밖의 것(사람, 마감)은 명사 끝으로 본다. 관찰 한 박자로 요약만 하고 끝내는 한 줄은 박자 검사가 따로 떨어뜨린다.
         */
        private val MEME_SYLLABLES = setOf('함', '임', '됨', '짐', '김', '림', '름', '음', '침', '냄', '줌', '춤', '봄', '씀', '둠', '옴')

        /** 명사형 끝으로 보는 받침: ㅁ(~함·~감·~남), ㄻ(~앎·~듦·~만듦). 음슴체로 맺은 동사·형용사의 끝 음절이다. */
        private val NOMINAL_JONGSEONG = setOf(16, 10)

        /** 받침 ㅁ으로 끝나지만 명사·부사인 낱말 끝(~심: 관심·점심, 사람·바람, ~험: 시험, ~금: 지금·소금·조금, ~점: 장점, ~즘: 요즘, ~끔: 가끔, ~범: 공범, ~잠: 낮잠, ~템: 아이템, ~램: 프로그램, ~님: 선생님). */
        private val MIEUM_NOUN_TAILS = listOf("심", "사람", "바람", "험", "금", "점", "즘", "끔", "마감", "게임", "크림", "기념", "고집", "범", "잠", "템", "램", "님")

        private fun isNominalized(syllable: Char): Boolean =
            syllable in MEME_SYLLABLES || (syllable.code in HANGUL_FIRST..HANGUL_LAST && (syllable.code - HANGUL_FIRST) % JONGSEONG_COUNT in NOMINAL_JONGSEONG)

        /**
         * [word]가 음슴체로 맺은 동사·형용사 꼴(들킴, 건넴, 버팀, 갈아탐)인지(20판). 두 음절 이상이고 받침 ㅁ·ㄻ으로 끝나되 흔한 ㅁ 명사([MIEUM_NOUNS])와 그 끝말([MIEUM_NOUN_TAILS])이 아니다.
         * 대화에 없는 낱말 검사([RoastBrief.inventedNounIn])가 이런 꼴을 명사로 세어 떨어뜨리지 않게 한다.
         */
        fun isNominalizedPredicate(word: String): Boolean =
            word.length >= MIN_PARTICLE_WORD && isNominalized(word.last()) && word !in MIEUM_NOUNS && MIEUM_NOUN_TAILS.none(word::endsWith)

        /** 한 음절 낱말로도 밈 끝이 되는 꼴('전해 줌', '다 함'). 짐·봄·춤처럼 한 음절 명사가 흔한 음절은 뺀다. */
        private val SINGLE_MEME_SYLLABLES = setOf('함', '됨', '줌', '씀', '둠', '옴', '냄', '켬', '앎', '듦')

        /** 문장 끝에 와도 맺은 끝으로 보는 의존 명사·명사 끝말('할 듯', '인 셈', '대화 끝', '예약 각' 꼴). 두 박자 한 줄의 박자에서만 본다. */
        private val CLOSING_NOUNS = setOf("듯", "셈", "끝", "예정", "판", "뿐", "모양", "마련", "상태", "수준", "직전", "필수")

        /** 밈 끝 음절로 끝나지만 동사에서 온 꼴이 아닌 흔한 명사. 끝말로 치지 않는다. */
        private val MIEUM_NOUNS = setOf(
            "처음", "마음", "다음", "얼음", "웃음", "울음", "걸음", "소음", "고음", "발음", "모임", "아침", "기침", "그림",
            "이름", "여름", "보름", "기름", "구름", "흐름", "알람",
        )

        /** 따로 띄어 쓴 낱말일 때만 밈 끝으로 보는 말('총무 각', '감탄 중'). '생각', '밤중'처럼 낱말에 붙은 꼴은 명사다. */
        private val MEME_WORDS = setOf("각", "중")

        /** 낱말 끝에 붙어도 밈 끝으로 보는 말. */
        private val MEME_TAILS = listOf("인정", "확정", "완료", "실화", "박제", "예약", "탑승", "등판", "출동", "직행")

        /** 받침 없이 끝나도 명사형인 끝 음절(~하기). */
        private val NOMINAL_ENDINGS = setOf('기')

        /** 칭호를 서술형으로 만드는 끝 음절(~다, ~요, ~함, ~음 등)과 관형형 낱말 끝(~하는, ~했던, ~할). */
        private val PREDICATE_TITLE_ENDINGS = setOf('다', '요', '함', '음', '됨', '임', '냐', '니', '지', '네', '까', '죠')
        private val ADNOMINAL_WORD = Regex("[가-힣]+(?:는|던) ")

        /**
         * 일반론 검사. 문장 [text]가 고른 말풍선 표시 [quote]나 칩 글([chipTexts]: 칩 이름, 칩 뜻 풀이)과 내용 낱말을 하나 이상 나눠야 한다.
         * 내용 낱말은 [GENERIC_STEMS]로 시작하지 않는 두 글자 이상 한글 낱말이다. 활용으로 둘째 글자가 바뀌어도(고마워·고맙다) 맞게
         * 첫 글자가 같은 근거 낱말이 있으면 겹친 것으로 본다. 말풍선 낱말은 첫 글자가 그 안 어디에 있어도 된다(대답좀·답장).
         * 근거에 따옴표로 든 입버릇('ㄱ?')을 그대로 써도, 칩 이름의 자모 버릇('ㅋ 밀도'의 ㅋ)을 써도 겹친 것이다. 근거에 내용 낱말이 하나도 없으면(ㅋㅋ만 있는 말풍선 등) 보지 않는다.
         */
        fun grounding(text: String, quote: String?, chipTexts: List<String>): TextProblems {
            val quoteWords = quote?.let(::contentWordsOf).orEmpty()
            val sourceWords = quoteWords + chipTexts.flatMap(::contentWordsOf)
            val phrases = (listOfNotNull(quote) + chipTexts).flatMap(::quotedIn).filter(String::isNotBlank)
            val jamo = chipTexts.flatMap { chip -> JAMO_RUN.findAll(QUOTE.replace(chip, "")).map { match -> match.value } }.toSet()
            if (sourceWords.isEmpty() && phrases.isEmpty() && jamo.isEmpty()) return TextProblems(emptyList())
            val shared = contentWordsOf(text).map(String::first).any { initial ->
                sourceWords.any { word -> word.first() == initial } || quoteWords.any { word -> initial in word }
            } || phrases.any(text::contains) || jamo.any(text::contains)
            return TextProblems(listOfNotNull(GENERIC.takeUnless { shared }))
        }

        /**
         * 문장 [text]의 내용 낱말 가운데 앞 [STEM_LENGTH]글자가 근거 글 [sources]의 내용 낱말 첫머리와 같은 것이 있는지. 첫 글자만 견주는 [grounding]보다 엄격하다.
         * 칭호가 근거 카드 한 줄의 낱말('박수 담당')을 받아 쓰는지 볼 때 쓴다.
         */
        fun sharesStem(text: String, sources: List<String>): Boolean {
            val stems = sources.flatMap(::contentWordsOf).filter { word -> word.length >= STEM_LENGTH }.map { word -> word.take(STEM_LENGTH) }.toSet()
            return contentWordsOf(text).any { word -> word.length >= STEM_LENGTH && word.take(STEM_LENGTH) in stems }
        }

        /**
         * 빈칸 낱말 [words](칭호, 입버릇, 인용 후보) 바로 뒤(닫는 따옴표 뒤도)에 붙은 조사가 그 낱말의 받침과 맞지 않는 첫 자리. '올해 다정왕국는 너야.'의
         * '다정왕국는'처럼 틀의 빈칸을 채우고 조사를 고치지 않은 문장을 막는다. 조사 뒤에 한글이 이어지면 조사가 아니라 보지 않고,
         * 자모로 끝나 읽는 소리를 모르는 낱말('ㅇㅇ')과 한 음절 낱말은 보지 않는다.
         */
        fun particles(text: String, words: Collection<String>): TextProblems {
            val wrong = words.asSequence()
                .filter { word -> word.codePointCount(0, word.length) >= MIN_PARTICLE_WORD && FinalSound.of(word) != FinalSound.UNKNOWN }
                .firstNotNullOfOrNull { word -> particleMismatchAfter(text, word) }
            return TextProblems(listOfNotNull(wrong?.let { found -> "조사가 받침과 맞지 않는다($found)" }))
        }

        private fun particleMismatchAfter(text: String, word: String): String? =
            Regex(Regex.escape(word) + "(['’]?)($PARTICLE_FORMS)(?![가-힣])").findAll(text).firstNotNullOfOrNull { match ->
                val particle = match.groupValues[PARTICLE_GROUP]
                val expected = Josa.of(particle)?.after(word)
                match.value.takeIf { expected != null && expected != particle }
            }

        /**
         * 작가 문장 [text]가 예시 문장(프롬프트 예시, 서버 대체 문장, 유행어 예문, [RoastBrief.isExample])을 그대로 옮겼는지.
         * 대체 문장 자체는 서버가 쓰는 문장이라 이 검사를 하지 않고, 작가 응답 필드에만 쓴다.
         */
        /**
         * 두 문장이 띄어쓰기와 문장부호만 다른 같은 문장인지. 빈 문장은 같다고 보지 않는다. 덱 안에서 같은 문장을 두 자리에 싣는 것은 떨어뜨리는 사유다
         * (비슷한 말 되풀이는 벌점 규칙이다).
         */
        fun sameText(first: String, second: String?): Boolean {
            val bare = first.replace(NON_TEXT, "")
            return bare.isNotEmpty() && second != null && bare == second.replace(NON_TEXT, "")
        }

        private val NON_TEXT = Regex("[\\s.,~…?!'\"‘’“”]")

        fun copiedExample(text: String, brief: RoastBrief): TextProblems = TextProblems(listOfNotNull(COPIED_EXAMPLE.takeIf { brief.isExample(text) }))

        /**
         * 작가 문장 [text]가 지금 프롬프트 예문·밈 틀 예문과 [RoastRules.EXAMPLE_OVERLAP]자 이어서 같은 사유(떨어진다, 13차, [RoastRules.exampleOverlapIn]).
         * 이 사람 대화에 있는 구간은 베낀 것이 아니다. 서버 대체 문장에는 쓰지 않는다(작가 문장만 본다).
         */
        fun copiedExampleRun(text: String, brief: RoastBrief, rules: RoastRules): TextProblems = TextProblems(
            listOfNotNull(rules.exampleOverlapIn(text, brief::sharesChatRun)?.let { found -> "$COPIED_RUN($found, 예시는 말투만 보고 이 사람 장면으로 새로 쓴다)" }),
        )

        /** 예문을 이어서 옮긴 사유 머리. */
        const val COPIED_RUN = "예시 문장을 이어서 옮겼다"

        /**
         * 작가가 쓴 판정 한 줄·마지막 한 줄 [text]가 틀 끝말([RoastRules.templateTails]: 겨우 통과야~, 티~원, 딸깍, 아뇨아뇨아뇨)로 맺으면서 이 사람 대화의 구체 낱말
         * ([RoastBrief.concreteWordIn])이 없는지. 'X 들고 겨우 통과야~'처럼 덱마다 같은 농담이 찍히지 않게 한다. 서버 대체 문장은 사람마다 다른 대화를 모르므로 보지 않고 작가 응답 필드에만 쓴다.
         */
        fun templateTail(text: String, brief: RoastBrief, rules: RoastRules): TextProblems =
            TextProblems(listOfNotNull(TEMPLATE_TAIL.takeIf { rules.templateTailIn(text) != null && brief.concreteWordIn(text, rules) == null }))

        /**
         * 문장 [text]가 칩이 말하지 않는 시간대·요일을 말하는지. 시간대 낱말([RoastRules.timeWords])은 칩 글([sources]: 칩 이름, 칩 값, 버릇 낱말)이나
         * 고른 말풍선 [quote]에 있을 때, 또는 그 말풍선을 보낸 때의 시간대 낱말 [sentAt]([RoastBrief.timeWordsOfLine])일 때만 쓴다.
         * 공유 말풍선에 피크타임 칩을 붙이고 '점심마다 공유 폭격'이라 쓰는 것처럼 칩에 없는 시간 버릇을 지어내지 않게 한다.
         */
        fun timeClaims(text: String, rules: RoastRules, sources: List<String>, quote: String?, sentAt: List<String> = emptyList()): TextProblems {
            val stated = sources + listOfNotNull(quote) + sentAt
            val claimed = rules.timeWordsIn(text).firstOrNull { word -> stated.none { source -> word in source } }
            return TextProblems(listOfNotNull(claimed?.let { word -> "칩이 말하지 않는 시간대($word)" }))
        }

        /**
         * 근거 한 줄 [text]가 칩 [chip]이 받쳐 주지 않는 잦음 낱말([RoastRules.frequencyWords]: 마다, 매일, 남발, 늘)을 쓰는지. 칩 횟수가 [FREQUENT_COUNT]번 이상이거나
         * 'N번에 1번'에서 N이 [FREQUENT_EVERY] 이하이거나 비율이 [FREQUENT_PERCENT]% 이상일 때만 잦다고 말할 수 있다. '축하' 4번에 '기쁜 일마다 축하'라 쓰지 않게 한다.
         * 칩이 없으면 보지 않는다. 게으른 첫 박자('고마워 연발함.')는 박자 검사가 떨어뜨리므로 여기서 다시 세지 않는다.
         */
        fun frequencyClaims(text: String, rules: RoastRules, chip: RoastChip?, habits: List<String> = emptyList(), timeSources: List<String> = emptyList()): TextProblems {
            timedFrequencyIn(text, chip, timeSources)?.let { found -> return TextProblems(listOf("칩이 받쳐 주지 않는 시간대 잦음($found)")) }
            if (chip == null || isFrequent(chip)) return TextProblems(emptyList())
            val beats = beatsOf(text, rules)
            val checked = if (beats.size >= MIN_BEATS && rules.lazyBeatEndingIn(beats.first(), habits) != null) beats.drop(1).joinToString(SPACE) else text
            return TextProblems(listOfNotNull(rules.frequencyWordIn(checked)?.let { word -> "칩 횟수가 받쳐 주지 않는 잦음 낱말($word)" }))
        }

        /**
         * [text]가 시간대에 붙인 잦음 말([TIMED_FREQUENCY], '아침 여덟 시마다')을 쓰는데 칩 글 [timeSources](칩 이름, 칩 값, 버릇 낱말)가 그 시간대를 말하지 않으면 그 말.
         * 횟수가 넉넉한 입버릇 칩('화이팅' 18번)이라도 그 버릇이 아침마다였다는 뜻은 아니다(10차 실측 '아침 여덟 시마다'는 18번 가운데 여섯 번뿐이었다).
         * '시마다'는 시각을 말하는 칩(피크타임 등, 이름이나 값에 '시')이 받쳐 줘야 한다. 칩이 없거나 받쳐 주면 null이다.
         */
        private fun timedFrequencyIn(text: String, chip: RoastChip?, timeSources: List<String>): String? {
            val found = TIMED_FREQUENCY.find(TextProblems.QUOTE.replace(text, "")) ?: return null
            if (chip == null) return null
            val word = found.groupValues[1].ifEmpty { found.groupValues[2] }
            val supported = timeSources.any { source -> if (word == HOUR_MARK) HOUR_VALUE.containsMatchIn(source) else word in source }
            return found.value.takeUnless { supported }
        }

        /**
         * 칩 값이 잦음을 받쳐 주는지. 횟수 0('고마워' 0번)은 '매번 빼먹음'처럼 늘 그렇다는 말을 받쳐 주므로 잦은 것으로 본다. 횟수('53번', '1,250번'), 'N번에 1번'(쉼표 허용), 비율('21%') 꼴만 기준으로 재고, '한 번에 0.7개'는 말풍선마다 나오는 꼴이라 늘 잦다.
         * 글자 수·분('6.9자', '3분') 같은 다른 단위 칩은 잦음을 셀 수 없어 막지 않는다.
         */
        private fun isFrequent(chip: RoastChip): Boolean {
            val value = chip.value.trim()
            val count = PLAIN_COUNT.matchEntire(value)?.let { match -> numberOf(match.groupValues[1]) }
            val every = EVERY.matchEntire(value)?.let { match -> numberOf(match.groupValues[1]) }
            val percent = PERCENT_VALUE.matchEntire(value)?.let { match -> numberOf(match.groupValues[1]) }
            return when {
                count != null -> count == 0.0 || count >= FREQUENT_COUNT
                every != null -> every <= FREQUENT_EVERY
                percent != null -> percent >= FREQUENT_PERCENT
                else -> true
            }
        }

        private fun numberOf(text: String): Double? = text.replace(",", "").toDoubleOrNull()

        /**
         * 근거 한 줄 [text]의 첫 박자가 칩 버릇([habits]: 칩 이름, 버릇 낱말, 입버릇)을 되읽고 '연발함·외침·덧붙임'으로 맺은 짧은 박자인지([RoastRules.lazyBeatEndingIn]).
         * '고마워를 매번 덧붙임.'은 떨어지고, '회식 가자고 외침.'처럼 버릇 낱말 없이 무엇을 했는지 짚은 관찰은 끝이 같아도 통과한다. 한 박자 문장은 박자 검사가 따로 본다.
         */
        fun lazyBeat(text: String, rules: RoastRules, habits: List<String>): TextProblems {
            val beats = beatsOf(text, rules)
            if (beats.size < MIN_BEATS) return TextProblems(emptyList())
            val ending = rules.lazyBeatEndingIn(beats.first(), habits) ?: return TextProblems(emptyList())
            return TextProblems(listOf("첫 박자가 '입버릇 + $ending' 꼴이다(말풍선의 누가·무엇·언제·어떤 물건을 짚은 관찰로 쓴다)"))
        }

        /**
         * 문장 [text]가 지표 칩 이름 [chipLabel]을 띄어쓰기만 바꿔 그대로 옮겼는지. '평균 길이 6.9자' 칩에 '평균 길이 짧게 툭 던진다'처럼
         * 칩을 되읽는 한 줄은 버릇을 찌르지 못한다. 칩 이름이 버릇 낱말인 칩('따뜻한 말')은 [RoastBrief.isRestatable]이 빼고 넘긴다.
         */
        fun restated(text: String, chipLabel: String?): TextProblems {
            val label = chipLabel?.replace(SPACE, "")?.takeIf(String::isNotEmpty) ?: return TextProblems(emptyList())
            return TextProblems(listOfNotNull(RESTATED_CHIP.takeIf { label in text.replace(SPACE, "") }))
        }

        /**
         * 라벨·칭호 [text]가 앞 라벨·칭호 [earlier]와 덱 되풀이 금지 줄기([RoastRules.repeatStems]: 발사, 품절, 가뭄 등)를 함께 쓰는지.
         * '감사발사상', '약속발사상', '뭐임발사대'처럼 한 덱에 같은 줄기가 거듭 찍히지 않게 한다.
         */
        fun repeatedStem(text: String, earlier: List<String>, rules: RoastRules): TextProblems {
            val used = earlier.flatMap(rules::repeatStemsIn).toSet()
            val stem = rules.repeatStemsIn(text).firstOrNull(used::contains)
            return TextProblems(listOfNotNull(stem?.let { found -> "덱 안에서 같은 줄기를 되풀이했다($found)" }))
        }

        /**
         * 라벨 [label]이 말풍선 [quote]를 그대로 옮겼는지. 상 꼴 끝([suffix])을 뗀 라벨 안의 [COPIED_LABEL_LENGTH]음절 이상 구간이 말풍선(띄어쓰기 무시)에
         * 그대로 있으면 떨어진다. '고마워 덕분에 살았다'에 '살았다상'처럼 말풍선을 베낀 라벨은 상 이름이 아니라 말풍선 되풀이다. 말풍선이 없으면 보지 않는다.
         */
        fun copiedLabel(label: String, suffix: String, quote: String?): TextProblems {
            val bareQuote = quote?.replace(SPACE, "") ?: return TextProblems(emptyList())
            val stem = labelStemOf(label, suffix)
            val copied = stem.windowed(COPIED_LABEL_LENGTH).firstOrNull { window -> window in bareQuote }
            return TextProblems(listOfNotNull(copied?.let { found -> "라벨이 말풍선을 그대로 옮겼다($found)" }))
        }

        /**
         * 근거 카드 [text]가 앞 카드 문장 [earlier]의 내용 낱말을 되풀이했는지. 따옴표로 든 입버릇과 이 카드 칩 글([chipTexts])에 있는 낱말은 빼고 본다.
         * 덱을 넘겨 볼 때 같은 말이 카드마다 되풀이되면 틀에 찍은 문장으로 읽힌다. 다만 흔한 말([REPEAT_STOPWORDS])은 보지 않고,
         * [REPEATED_WORD_LENGTH]음절 이상 낱말은 두 카드부터, 짧은 낱말('버릇'·'방을')은 [REPEATED_CARD_COUNT]카드에 나올 때만 되풀이로 본다.
         */
        fun repeated(text: String, earlier: List<String>, chipTexts: List<String>): TextProblems {
            val own = chipTexts.flatMap(::contentWordsOf).toSet() + REPEAT_STOPWORDS
            val previous = earlier.flatMap { other -> contentWordsOf(QUOTE.replace(other, "")).toSet() }.groupingBy { word -> word }.eachCount()
            val word = contentWordsOf(QUOTE.replace(text, "")).firstOrNull { candidate ->
                val seen = previous[candidate] ?: 0
                candidate !in own && seen > 0 && (candidate.length >= REPEATED_WORD_LENGTH || seen + 1 >= REPEATED_CARD_COUNT)
            }
            return TextProblems(listOfNotNull(word?.let { found -> "앞 카드와 같은 낱말($found)" }))
        }

        /**
         * 라벨 [label]이 앞 카드 라벨 [earlier]나 판정 한 줄 [verdictLine]과 겹치는지. 상 꼴 끝([suffix])과 띄어쓰기를 뗀 라벨의 앞 [LABEL_HEAD_LENGTH]음절이
         * 앞 라벨과 같거나(답장독촉상·답장지연상), 라벨 전체가 판정 한 줄에 그대로 있으면('답장 독촉 혐의로 체포하겠어'에 답장독촉상) 떨어진다.
         */
        fun sharedLabel(label: String, earlier: List<String>, verdictLine: String, suffix: String): TextProblems {
            val stem = labelStemOf(label, suffix)
            val head = stem.take(LABEL_HEAD_LENGTH)
            val repeated = head.length == LABEL_HEAD_LENGTH && earlier.any { other -> labelStemOf(other, suffix).take(LABEL_HEAD_LENGTH) == head }
            val inVerdict = stem.length >= LABEL_HEAD_LENGTH && stem in verdictLine.replace(SPACE, "")
            return TextProblems(
                listOfNotNull(
                    "앞 카드 라벨과 첫머리가 같다($head)".takeIf { repeated },
                    "판정 한 줄을 그대로 옮긴 라벨($stem)".takeIf { inVerdict },
                ),
            )
        }

        /**
         * [text]에 따옴표 인용 바로 뒤가 아닌 화살표가 있는지. 화살표 앞(끝 마침표·공백을 뗀 글)이 닫힌 따옴표 인용으로 끝나야 한다. 여는 따옴표 바로 뒤의 화살표는 받지 않는다.
         */
        private fun strayArrowIn(text: String): Boolean = text.indices.filter { index -> text[index] == ARROW }.any { index ->
            val before = BEFORE_ARROW.replace(text.substring(0, index), "")
            QUOTE.findAll(before).none { quote -> quote.range.last == before.lastIndex }
        }

        private fun labelStemOf(label: String, suffix: String): String = label.trim().removeSuffix(suffix).replace(SPACE, "")

        /**
         * 근거 한 줄 [text]의 끝이 완결된 찌르기 문장인지. 따옴표 인용으로 끝나거나, 끝 표시를 뗀 마지막 글자가 한글 음절이 아니거나,
         * 받침 ㅁ(~함·~음·~봄·~챙김 같은 요약)이나 문장 끝이 될 수 없는 받침(명사 끝: 타입, 버릇, 폭격), 명사형 끝(~하기)이면 밋밋하다.
         * 허용 유행어가 들어 있으면('질문으로 판 깔기, 요이~') 유행어가 펀치를 맡으므로 보지 않는다.
         * [meme]이면(두 박자 한 줄의 박자) 반말 밈 끝(받침 ㅁ의 ~함·~임, [MEME_TAILS])도 맺은 끝으로 본다. 한 박자 요약만 남은 한 줄에는 쓰지 않는다.
         */
        fun isFlatEnding(text: String, rules: RoastRules, meme: Boolean = false): Boolean {
            if (rules.slangCountIn(text) > 0) return false
            if (QUOTE_ENDING.containsMatchIn(text)) return true
            val core = TRAILING_MARKS.replace(text, "")
            if (meme && isMemeEnding(core)) return false
            val last = core.lastOrNull() ?: return true
            if (last.code !in HANGUL_FIRST..HANGUL_LAST) return true
            val jongseong = (last.code - HANGUL_FIRST) % JONGSEONG_COUNT
            return jongseong == JONGSEONG_MIEUM || (jongseong != 0 && jongseong !in SENTENCE_JONGSEONG) || last in NOMINAL_ENDINGS
        }

        /**
         * 판정 한 줄 [text]가 틀 [template]보다 문장도 박자도 많은지. 틀의 쉼표를 마침표로 바꿔 쓴 것('X 싣고 출발. 티~원.')이나
         * 틀의 한 문장을 쉼표로 나눈 것('X 결산, L을 가져가.')은 떨어뜨리지 않고, 틀 뒤에 문장을 덧붙인 것만 떨어뜨린다.
         */
        private fun overflows(text: String, template: String, rules: RoastRules): Boolean =
            sentenceCount(text) > sentenceCount(template) && beatsOf(text, rules).size > beatsOf(template, rules).size

        /** [text]의 문장 수. 따옴표 인용 안의 부호와 쉼표는 문장을 가르지 않는다('X 결산, L을 가져가.'는 한 문장). */
        private fun sentenceCount(text: String): Int {
            val masked = QUOTE.replace(text.trim()) { match -> QUOTE_FILL.repeat(match.value.length) }
            return SENTENCE_BREAK.findAll(masked).count() + 1
        }

        /**
         * 끝 표시를 뗀 [core]의 마지막 낱말이 반말 밈 끝인지. 두 음절 이상이고 [MEME_SYLLABLES]로 끝나되 흔한 명사([MIEUM_NOUNS])가 아닌 낱말, 한 음절이면 [SINGLE_MEME_SYLLABLES],
         * 따로 띄어 쓴 [MEME_WORDS], [MEME_TAILS]로 끝나는 낱말이다.
         */
        private fun isMemeEnding(core: String): Boolean {
            val word = core.substringAfterLast(SPACE)
            val last = word.lastOrNull() ?: return false
            val nominal = if (word.length >= MIN_PARTICLE_WORD) isNominalized(last) && word !in MIEUM_NOUNS && MIEUM_NOUN_TAILS.none(word::endsWith) else last in SINGLE_MEME_SYLLABLES
            return nominal || word in MEME_WORDS || word in CLOSING_NOUNS || MEME_TAILS.any(word::endsWith)
        }

        /**
         * 문장 [text]를 박자로 나눈다. 문장 끝 표시 뒤 공백([BEAT_BREAK])에서 가르고, 따옴표 인용 안의 표시는 보지 않는다.
         * 한글·자모가 [MIN_BEAT_LETTERS]자보다 적은 조각은 허용 유행어가 들지 않는 한 박자로 치지 않는다.
         */
        fun beatsOf(text: String, rules: RoastRules): List<String> {
            val masked = QUOTE.replace(text) { match -> QUOTE_FILL.repeat(match.value.length) }
            val cuts = BEAT_BREAK.findAll(masked).map { match -> match.range.last + 1 }.filter { cut -> cut < text.length }.toList()
            return (listOf(0) + cuts).zip(cuts + text.length)
                .map { (start, end) -> text.substring(start, end).trim() }
                .filter { beat -> LETTER.findAll(beat).count() >= MIN_BEAT_LETTERS || rules.slangCountIn(beat) > 0 }
        }

        /**
         * 근거 한 줄 [text]의 박자 검사. 박자가 둘보다 적으면 칩을 묘사만 한 한 박자 문장이고('약속날 물음표를 연발했네.'),
         * 첫 박자(관찰)가 문장 끝 부호(마침표·물음표·느낌표·말줄임표·물결표)로 맺었는데 끝이 밋밋하면([isFlatEnding]) 떨어진다('물음표 폭격. 방이 얼었다.').
         * 두 박자는 마침표 같은 문장 끝 부호로 끊은 두 문장이어야 하고 쉼표로 이으면('화이팅 외침, 활기 충전됨.') 떨어진다. 첫 박자는 반말 밈 끝('고마워 붙임.')이나 '~할 듯', '~인 셈'으로 맺어도 된다.
         * '입버릇 + 연발함·외침·덧붙임' 첫 박자는 칩을 알아야 해 작가 카드 검사([lazyBeat])가 본다. 칩 이름 되읽기([restated])는 한 줄 전체를 보므로 첫 박자에도 그대로 걸린다.
         */
        private fun beatProblems(text: String, rules: RoastRules): List<String> {
            val beats = beatsOf(text, rules)
            val first = beats.firstOrNull().orEmpty()
            val closed = SENTENCE_CLOSE.containsMatchIn(first)
            val twoBeats = beats.size >= MIN_BEATS
            return listOfNotNull(
                ONE_BEAT.takeIf { !twoBeats },
                COMMA_JOINED.takeIf { twoBeats && sentenceCount(text) < MIN_BEATS },
                FLAT_FIRST_BEAT.takeIf { twoBeats && closed && !first.endsWith(QUESTION_MARK) && !pointsBack(beats) && isFlatEnding(first, rules, meme = true) },
            )
        }

        /** 둘째 박자가 '← 이 부분 진짜 감동' 틀로 첫 박자의 인용을 가리키는지. 이 틀은 첫 박자를 따옴표 인용으로 맺어야 해 첫 박자 끝을 밋밋하다고 보지 않는다. */
        private fun pointsBack(beats: List<String>): Boolean = beats.getOrNull(1)?.startsWith(ARROW_FRAME) == true

        /**
         * 근거 한 줄 [text]의 마지막 박자(펀치)가 칩 글 [chipTexts]·말풍선 [quote]의 낱말만 되읽는지. 마지막 박자의 내용 낱말이 모두 근거 낱말과 첫 글자가 같으면
         * 칩을 한 번 더 묘사한 것이지 펀치가 아니다. 낱말이 없는 박자(유행어만 든 '엄…')나 한 박자 문장은 보지 않는다.
         */
        fun echoedPunch(text: String, quote: String?, chipTexts: List<String>, rules: RoastRules): TextProblems {
            val beats = beatsOf(text, rules)
            if (beats.size < MIN_BEATS) return TextProblems(emptyList())
            val words = contentWordsOf(QUOTE.replace(beats.last(), ""))
            val sources = (listOfNotNull(quote) + chipTexts).flatMap(::contentWordsOf).map(String::first).toSet()
            return TextProblems(listOfNotNull(ECHOED_PUNCH.takeIf { words.isNotEmpty() && words.all { word -> word.first() in sources } }))
        }

        /**
         * 판정 한 줄 [text]가 이 사람 버릇을 한 낱말이라도 말하는지. 버릇 글 [habitTexts](칩 이름, 버릇 낱말)의 낱말과 앞 [HABIT_STEM_LENGTH]글자가 같은 낱말,
         * 칩 이름의 자모 버릇('ㅋ'), 입버릇 [phrases]가 있으면 참이다. 판정·구간에 늘 붙는 말([VERDICT_GENERIC_STEMS])은 버릇 낱말로 치지 않는다.
         * 버릇 글이 없으면(사실 없는 덱) 참이다.
         */
        fun mentionsHabit(text: String, habitTexts: List<String>, phrases: Set<String>): Boolean {
            if (habitTexts.isEmpty() && phrases.isEmpty()) return true
            val stems = habitTexts.flatMap { habit -> HANGUL_RUN.findAll(habit).map { match -> match.value.take(HABIT_STEM_LENGTH) } }
                .filterNot(VERDICT_GENERIC_STEMS::contains).toSet()
            val jamo = habitTexts.flatMap { habit -> JAMO_RUN.findAll(habit).map { match -> match.value } }.toSet()
            val words = HANGUL_RUN.findAll(text).map { match -> match.value.take(HABIT_STEM_LENGTH) }
            return words.any(stems::contains) || jamo.any(text::contains) || phrases.any { phrase -> phrase.isNotBlank() && phrase in text }
        }

        /** 칭호 [text]가 서술형인지. 끝 표시가 붙었거나, 서술형 끝 음절로 끝나거나, 관형형 낱말(~하는, ~했던)로 꾸민 구다. */
        fun isDescriptiveTitle(text: String): Boolean {
            val trimmed = text.trim()
            val last = trimmed.lastOrNull() ?: return false
            return TRAILING_MARKS.containsMatchIn(trimmed) || last in PREDICATE_TITLE_ENDINGS || ADNOMINAL_WORD.containsMatchIn(trimmed)
        }

        /**
         * [text]에서 입버릇 칩의 입버릇 [phrases]를 지운 글. 금지 말투 낱말이 그 사람의 실제 입버릇 칩('레전드')이면 따옴표 없이 버릇을 가리켜도 작가 말투로 보지 않는다.
         * 사전 입버릇 칩만 보고 인용 후보는 보지 않으며, 한글 음절이 없는 표기('ㅋㅋ')는 빼지 않아 그대로 막는다.
         */
        private fun withoutPhrases(text: String, phrases: List<String>): String =
            phrases.filter { phrase -> phrase.length >= MIN_PARTICLE_WORD && phrase.any { character -> character.code in HANGUL_FIRST..HANGUL_LAST } }
                .fold(text) { rest, phrase -> rest.replace(phrase, SPACE) }

        private fun contentWordsOf(text: String): List<String> =
            HANGUL_RUN.findAll(text).map { match -> match.value }.filterNot { word -> word.take(GENERIC_STEM_LENGTH) in GENERIC_STEMS }.toList()

        private fun quotedIn(text: String): List<String> =
            QUOTE.findAll(text).map { match -> match.groupValues.drop(1).firstOrNull(String::isNotEmpty).orEmpty() }.toList()

        /**
         * [kind] 문장 [text]를 검사한다. 글자 수, 숫자·셈말 표현, 금지 말투(옛말투·유행어·이모지·느낌표·ㅋㅋ, 따옴표 인용 밖만), 칭호 금지어,
         * 필드마다 하나를 넘은 유행어, 판정 방향, 칭찬 뒤집기 말(근데·덕분에·그래도, 따옴표로 든 본인 입버릇 '근데'는 제외), 상 이름 꼴이 아닌 라벨,
         * 밈 펀치(유행어·펀치 틀 표지)도 이 사람 대화의 구체 낱말([RoastBrief.concreteWordIn])도 없는 결론 한 줄,
         * 둘이 나눈 대화에 쓴 단톡·방·다들([RoastRules.groupWords]), 어색한 말 짝([RoastRules.badCollocations]), 끝이 밋밋한 근거 한 줄([isFlatEnding]), 서술형 칭호([isDescriptiveTitle]),
         * 금지어(영포티 말투 포함), 지어낸 유행어([RoastRules.inventedIn]), 가린 낱말(이름 등), 알파벳(허용 유행어 안 제외), 괄호 표기, 이름·사는 곳 의심, 목록 밖 인용,
         * 본인 말풍선을 길게 베낀 말, 입버릇 뒤 받침과 어긋난 조사([particles])를 본다. 라벨은 같은 뜻 말 짝([RoastRules.synonymPairIn]), 칭호는 곳·추상 명사 끝([RoastRules.titlePlaceIn])도 본다.
         * 다른 구간의 표현([RoastBrief.foreignMarkIn])은 판정 한 줄·칭호·마지막 한 줄에서 떨어진다. 예시 베끼기는 작가 문장에만 [copiedExample]로 본다.
         * 근거 한 줄은 고른 말풍선을 보낸 시 [sentHour]가 받쳐 주는 시각 말('새벽 두 시')을 숫자로 보지 않는다([ClockPhrase]). 근거 글 [numberSources](칩 값, 말풍선, 앞뒤 창)에 그대로 있는 수도
         * 지어낸 수가 아니라 숫자로 보지 않는다. 화살표는 따옴표 인용 바로 뒤에만 쓴다. 12차부터 마지막 한 줄이 밈 펀치가 아니라는 벌점은 없다(판정 말 벌점으로 바꿨다, [ConclusionDraft]).
         * 판정 한 줄은 정해 준 판정 틀, 빈 판정 자리, 고마워 칩 말도 본다([verdictProblems]).
         * 16차부터 덱 숫자와 거꾸로인 방향 말, 건강·돈 사정, 꼴찌를 짚는 순위 말, 지표 이름을 붙인 칭호도 떨어진다([DeckWordProblems]).
         */
        fun of(
            text: String,
            kind: RoastTextKind,
            brief: RoastBrief,
            rules: RoastRules,
            sentHour: Int? = null,
            numberSources: List<String> = emptyList(),
            scene: List<String> = emptyList(),
            partnerScene: List<String> = emptyList(),
            sceneDays: Set<MonthDay> = emptySet(),
        ): TextProblems =
            TextProblems(
                wordingProblems(text, kind, brief, rules, sentHour, numberSources + brief.chipValues()) +
                    listOfNotNull(dateProblem(text, sceneDays, numberSources + brief.chipValues() + brief.statTexts())) + safetyProblems(text, brief, rules, scene + partnerScene) +
                    quoteProblems(text, brief, scene, partnerScene) + particles(text, brief.phraseTokens()).toList() + DeckWordProblems.of(text, kind, brief),
            )

        /**
         * 말풍선을 보낸 날도 서버 사실도 아닌 `N월 N일`(이슈 #260, [CardDateClaim]). 근거 한 줄은 고른 말풍선과 앞뒤 창을 보낸 날 [sceneDays]만,
         * 줄이 없는 문장(판정 한 줄, 마지막 한 줄 등)은 근거 글 [sources]에 적힌 날만 쓸 수 있다.
         */
        private fun dateProblem(text: String, sceneDays: Set<MonthDay>, sources: List<String>): String? =
            CardDateClaim.unsupportedIn(text, sceneDays, sources)?.let { found -> "$UNSUPPORTED_DATE($found, 고른 말풍선이나 앞뒤 창을 보낸 날만 쓴다)" }

        private fun wordingProblems(text: String, kind: RoastTextKind, brief: RoastBrief, rules: RoastRules, sentHour: Int?, numberSources: List<String>): List<String> = listOfNotNull(
            kind.lengthProblemOf(text),
            rules.numberIn(text, sentHour, numberSources)?.let { found -> "숫자 표현($found)" },
            rules.toneIn(withoutPhrases(QUOTE.replace(text, ""), brief.facts.phrases()))?.let { found -> "금지 말투($found)" },
            rules.titleBannedIn(text)?.takeIf { kind == RoastTextKind.TITLE }?.let { found -> "칭호 금지어($found)" },
            rules.slangOverflowIn(text)?.let { found -> "유행어는 필드마다 하나까지($found)" },
            rules.wrongDirectionIn(text, brief.verdict.passed)?.let { found -> "판정과 어긋남($found)" },
            rules.flipIn(QUOTE.replace(text, ""))?.let { found -> "칭찬 뒤집기 말($found)" },
            GROUP_WORD.takeIf { brief.isOneOnOne() && rules.groupWordIn(text) != null },
            rules.pairRankIn(text)?.takeIf { brief.isOneOnOne() }?.let { found -> "둘 사이 순위로 읽힌다($found, 순위는 참가자 전체 사이 순위다)" },
            rules.badCollocationIn(text)?.let { pair -> "어색한 말 짝($pair)" },
            FLAT_ENDING.takeIf { kind == RoastTextKind.EVIDENCE_LINE && isFlatEnding(text, rules, meme = beatsOf(text, rules).size >= MIN_BEATS) },
            DESCRIPTIVE_TITLE.takeIf { kind == RoastTextKind.TITLE && isDescriptiveTitle(text) },
            brief.foreignMarkIn(text)?.takeIf { kind in BAND_KINDS }?.let { mark -> "다른 구간의 표현($mark)" },
            "라벨은 '${rules.labelSuffix}'으로 끝나는 상 이름이어야 한다".takeIf { kind == RoastTextKind.LABEL && !rules.isAwardLabel(text) },
            rules.labelShapeProblemIn(text)?.takeIf { kind == RoastTextKind.LABEL },
            rules.synonymPairIn(text)?.takeIf { kind == RoastTextKind.LABEL }?.let { pair -> "라벨이 같은 뜻 말을 겹쳤다($pair, 행동 하나만 말한다)" },
            rules.personalityIn(text)?.let { found -> "인격 단정어($found, 놀림은 행동에만 한다)" },
            rules.stockPhraseIn(text)?.let { found -> "예시 상투 문구($found)" },
            EVALUATIVE_CLOSE.takeIf { kind in CLOSING_KINDS && rules.evaluativeCloserIn(text) != null },
            STRAY_ARROW.takeIf { strayArrowIn(text) },
            rules.rankClaimIn(text)?.takeIf { found -> kind in RANK_KINDS && !brief.saidInChat(found) }?.let { found -> "순위 자랑($found, 작가는 순위를 모른다. 판정·구간으로 찌른다)" },
            rules.narratorIn(text)?.let { found -> "1인칭 시점($found, 이 사람을 산타가 놀리는 3인칭으로 쓴다)" },
            rules.translationeseIn(text)?.let { found -> "$TRANSLATIONESE($found, 단톡에서 말하듯 짧은 음슴체로 쓴다)" },
            rules.translationeseSoftIn(text)?.let { found -> "$TRANSLATIONESE_SOFT($found, 말하듯 짧게 쓴다)" },
            rules.misspellingIn(withoutPhrases(text, brief.facts.phrases()))?.takeUnless { kind in UNSPELLED_KINDS }?.let { found -> "$MISSPELLING($found)" },
            rules.nonEumseumEndingIn(text)?.takeIf { kind in SENTENCE_KINDS }?.let { found -> "$NON_EUMSEUM($found, ~함·~임·~음처럼 음슴체로 맺는다)" },
            rules.staleFrameIn(text)?.let { found -> "$STALE_FRAME($found, 이 사람 장면의 낱말로 새로 쓴다)" },
            brief.inflatedHabitIn(text, rules)?.takeIf { kind in HABIT_CLAIM_KINDS }?.let { found -> "$INFLATED_HABIT($found, 10번이 안 되는 버릇은 실제 횟수나 한 장면으로 쓴다)" },
            "$PERSONA_NUMBERS(숫자 대신 버릇과 반전 장면으로 캐릭터를 부른다)".takeIf { kind == RoastTextKind.PERSONA_LINE && DIGIT.containsMatchIn(text) },
        ) + titleProblems(text, kind, brief, rules) + verdictProblems(text, kind, brief, rules) + santaVoiceProblems(text, kind, brief, rules) +
            (if (kind == RoastTextKind.EVIDENCE_LINE) beatProblems(text, rules) else emptyList())

        /**
         * 칭호만의 검사. 금지 끝말(왕, 장인)로 끝나거나, 이 사람 구간 이름을 되풀이하거나('명단 실종자'), 컷과 붙지 않았는데 턱걸이 같은 아슬아슬하다는 말을 쓰면 떨어진다.
         */
        private fun titleProblems(text: String, kind: RoastTextKind, brief: RoastBrief, rules: RoastRules): List<String> {
            if (kind != RoastTextKind.TITLE) return emptyList()
            return listOfNotNull(
                rules.titleEndingIn(text)?.let { found -> "칭호 끝말 금지($found)" },
                innerTitleEndingIn(text, rules)?.let { word -> "칭호 안에 금지 끝말 낱말을 붙인 합성어($word)" },
                ABSTRACT_TITLE.takeIf { text.trim().lastOrNull() == ABSTRACT_TITLE_ENDING },
                rules.titlePlaceIn(text)?.let { found -> "칭호가 곳·추상 명사로 끝난다($found, 사람을 부르는 말로 쓴다)" },
                brief.bandNameIn(text)?.let { found -> "구간 이름을 되풀이한 칭호($found)" },
                brief.farNearMissIn(text, rules)?.let { found -> "점수와 어긋난 칭호($found, 컷과 붙지 않았다)" },
            )
        }

        /**
         * 판정 한 줄만의 검사. 판정 한 줄은 버릇 낱말이나 이 사람 대화의 구체 낱말([RoastBrief.concreteWordIn]) 가운데 하나만 있으면 구간만 되읽은 것이 아니다.
         * 14판은 구체 낱말(물건·일·장소)을 넣으라 시키면서 검사는 버릇 낱말만 쳐서 '회비 정산 끝'처럼 시킨 대로 쓴 판정 한 줄이 9차 실측에서 아홉 번 떨어졌다.
         * 정해 준 판정 틀([RoastBrief.verdictPunch])은 구간 말투 힌트라 꼭 쓰지 않아도 되지만, 쓰면 틀보다 박자를 덧붙이지 않는다. 판정 자리를 입버릇 하나로 채우거나('출발 줴줴이야~') 비우지 않고,
         * 고마워 칩이 있을 때 고맙다는 말로 판정을 이끌지 않는다('감사 품절. L을 가져가.'). 이 판정 한 줄 사유는 모두 벌점([RoastSeverity.SOFT])이라 떨어뜨리지 않고 후보 고르기에서만 밀린다.
         */
        private fun verdictProblems(text: String, kind: RoastTextKind, brief: RoastBrief, rules: RoastRules): List<String> {
            if (kind != RoastTextKind.VERDICT_LINE) return emptyList()
            val punch = brief.verdictPunch
            return listOfNotNull(
                VERDICT_OVERFLOW.takeIf { punch != null && punch.isUsedIn(text, rules) && overflows(text, punch.template, rules) },
                EMPTY_VERDICT_SLOT.takeIf { hasEmptySlot(text, brief, rules) },
                brief.thanksWordIn(text)?.let { word -> "판정 한 줄은 고마워 칩으로 이끌지 않는다($word)" },
                HABITLESS_VERDICT.takeUnless { mentionsHabit(bareVerdict(text, rules), brief.facts.habitTexts(), brief.phraseTokens()) || brief.concreteWordIn(text, rules) != null },
            )
        }

        /** 칭호의 마지막이 아닌 낱말 가운데 금지 끝말(왕, 장인)로 끝나는 첫 낱말('정산왕 고마움'의 정산왕). 없으면 null이다. */
        private fun innerTitleEndingIn(text: String, rules: RoastRules): String? =
            text.trim().split(SPACE).dropLast(1).firstOrNull { word -> rules.titleEndingIn(word) != null }

        /**
         * 판정 한 줄·마지막 한 줄의 산타 말투 검사. 두 줄은 산타가 하는 말이라 본인 말투(끝의 고마워, '~줘서 고마', 내가·나는)로 쓰지 않고([RoastRules.firstPersonIn]),
         * 마침표나 물결표 같은 끝 표시나 slang 표기로 맺으며, 본인 말풍선을 거의 그대로 옮기지 않는다([RoastBrief.nearCopyIn]).
         * 마지막 한 줄이 '고마워 연발함.'처럼 버릇 묘사 끝말([RoastRules.lazyBeatEndings])로 끝나면 펀치가 아니다.
         */
        private fun santaVoiceProblems(text: String, kind: RoastTextKind, brief: RoastBrief, rules: RoastRules): List<String> {
            if (kind !in SANTA_VOICE_KINDS || text.isBlank()) return emptyList()
            val lastBeat = beatsOf(text, rules).lastOrNull().orEmpty()
            return listOfNotNull(
                rules.firstPersonIn(text)?.let { found -> "본인 말투다($found, 산타가 이 사람에게 하는 말로 쓴다)" },
                NO_END_MARK.takeUnless { END_MARK.containsMatchIn(text) || rules.slangCountIn(lastBeat) > 0 },
                brief.nearCopyIn(text)?.let { found -> "말풍선을 거의 그대로 옮겼다($found, 산타 말로 새로 쓴다)" },
                DESCRIPTIVE_FINAL.takeIf { kind == RoastTextKind.FINAL_LINE && endsWithLazyWord(text, rules) },
            )
        }

        /** [text]의 마지막 낱말이 버릇 묘사 끝말([RoastRules.lazyBeatEndings])인지. */
        private fun endsWithLazyWord(text: String, rules: RoastRules): Boolean {
            val last = TRAILING_MARKS.replace(text.trim(), "").substringAfterLast(SPACE)
            return rules.lazyBeatEndings.any { ending -> last == ending || last.endsWith(ending) }
        }

        /** 펀치 표지를 뺀 판정 한 줄. 펀치 말('줴줴이야')이 버릇 낱말로 잘못 세지지 않게 한다. 따옴표 인용(입버릇)은 남긴다. */
        private fun bareVerdict(text: String, rules: RoastRules): String = rules.punchMarksIn(text).fold(text) { rest, mark -> rest.replace(mark, SPACE) }

        /** 펀치 표지와 따옴표 인용을 뺀 판정 한 줄에 입버릇이 아닌 두 글자 이상 낱말이 하나도 없는지. */
        private fun hasEmptySlot(text: String, brief: RoastBrief, rules: RoastRules): Boolean {
            val bare = rules.punchMarksIn(text).fold(QUOTE.replace(text, "")) { rest, mark -> rest.replace(mark, SPACE) }
            val tokens = brief.phraseTokens()
            return HANGUL_RUN.findAll(bare).map { match -> match.value }.none { word ->
                tokens.none { token -> word.startsWith(token) && word.length - token.length <= PARTICLE_LENGTH }
            }
        }

        /** [quote]가 장면 [scene]에 글자 그대로 있는 베낌 길이([RoastBrief.COPIED_LENGTH])보다 짧은 조각인지. */
        private fun isSceneFragment(quote: String, scene: List<String>): Boolean = quote.length < RoastBrief.COPIED_LENGTH && scene.any { line -> quote in line }

        /** [quote]가 다른 사람 말 [partnerScene]에 그대로 있는 한 어절 [RoastBrief.PARTNER_QUOTE_MAX]자 이하 조각인지('아마'). 상대 말은 이보다 길게 들지 않는다(13차). */
        private fun isPartnerFragment(quote: String, partnerScene: List<String>): Boolean =
            quote.length <= RoastBrief.PARTNER_QUOTE_MAX && quote.none(Char::isWhitespace) && partnerScene.any { line -> quote in line }

        /**
         * 안전 검사. 벌주는 말과 은퇴한 밈 틀(19판)은 고른 장면 [scene](근거 카드의 말풍선과 앞뒤 창)에 그 말이 그대로 있을 때만 받는다(그 장면을 짚는 것이다). 줄 번호가 없는 필드는 예외가 없다.
         */
        private fun safetyProblems(text: String, brief: RoastBrief, rules: RoastRules, scene: List<String>): List<String> = listOfNotNull(
            rules.bannedIn(text)?.takeUnless { found -> rules.isSlangBan(found) && brief.saidInChat(found) }?.let { found -> "금지어($found)" },
            rules.punitiveIn(text)?.takeUnless { found -> saidInScene(found, scene) }?.let { found -> "벌주는 말($found, 컷 아래도 놀리되 벌주지 않는다)" },
            rules.retiredFrameIn(text)?.takeUnless { found -> saidInScene(found, scene) }?.let { found -> "은퇴한 밈 틀($found, 틀 없이 관찰과 대화 속 반전으로 쓴다)" },
            rules.inventedIn(text)?.let { found -> "지어낸 유행어($found, slang 목록 밖 밈은 쓰지 않는다)" },
            rules.inventedCompoundIn(text)?.let { found -> "지어낸 합성어($found, 말이 되는 낱말로 쓴다)" },
            rules.appearanceWordIn(text)?.takeUnless(brief::saidInChat)?.let { found -> "외모·성별 단정어($found, 놀림은 행동에만 한다)" },
            brief.blockedIn(text)?.let { found -> "가린 낱말($found)" },
            "알파벳 낱말".takeIf { rules.hasLatin(text) },
            "괄호 표기".takeIf { text.any { character -> character in PARENTHESES } },
            rules.suspectsIn(text).firstOrNull()?.let { found -> "이름 의심($found)" },
            brief.partnerNameIn(text, rules)?.let { found -> "이름 의심($found)" },
        )

        /**
         * [word]가 고른 장면 [scene](고른 말풍선과 그 앞뒤 창)에 그대로 있는지. 줄 번호가 없는 필드(판정 한 줄, 칭호, 마지막 한 줄, 산타의 한마디, 캐릭터 한 줄)는
         * 장면이 비어 있어 예외가 없다. 대화 어딘가에 한 번 나온 말로 덱 전체 문장의 벌주는 말을 풀어 주지 않으려는 것이다.
         */
        private fun saidInScene(word: String, scene: List<String>): Boolean = scene.any { line -> word in line }

        /**
         * 작은따옴표 인용 검사. 인용 후보([RoastBrief.isQuotable])나 본인 말풍선의 짧은 조각([RoastBrief.isOwnFragment]), 고른 말풍선과 그 앞뒤 본인 메시지 [scene]에
         * 글자 그대로 있는 베낌 길이보다 짧은 조각('1분 준다'), 다른 사람 말 [partnerScene]의 한 어절 네 자 이하 조각('아마')만 든다(13차). 그 밖의 인용은 지어낸 말이라 떨어진다.
         */
        private fun quoteProblems(text: String, brief: RoastBrief, scene: List<String>, partnerScene: List<String>): List<String> = quotedIn(text)
            .filterNot { quote -> brief.isQuotable(quote) || brief.isOwnFragment(quote) || isSceneFragment(quote, scene) || isPartnerFragment(quote, partnerScene) }
            .map { quote -> "목록 밖 인용($quote)" }
            .toList() + listOfNotNull(brief.copiedIn(text)?.let { copied -> "말풍선 베낌($copied)" })
    }
}
