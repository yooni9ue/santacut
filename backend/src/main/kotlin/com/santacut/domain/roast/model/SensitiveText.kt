package com.santacut.domain.roast.model

/**
 * 공유 덱 말풍선·앞뒤 창에 실으면 안 되는 민감한 사정(건강·약·병원, 돈 사정)이 드러나는 말. 본인 말이어도 상대의 사정을 드러낼 수 있다
 * ('약 잘 챙겨 먹어줘서 고마워'는 상대의 복약을 남에게 보인다). 이런 줄은 작가에게 근거 후보 줄로도, 다른 줄의 앞뒤 창으로도 보내지 않는다([RoastLines.of], [LineContexts.of]).
 * 15차 판정: 갠톡 덱의 이유 카드 말풍선이 상대의 복약을 드러내 외모·건강(F5) 경계로 감점됐다.
 * 흔한 말은 잡지 않는다: '약속'·'예약'·'약간', 어림수 '약 10분', 놀리는 '약 올리다', 길 안내 '약도', '시간이 약', 'MBTI·성격 진단', '월급날', 술버릇 '주사', '주사위'.
 * 작가 문장도 이런 말을 쓰면 떨어진다([DeckWordProblems], 16차: 이유 카드가 상대의 비염 소식을 짚어 F5 경계로 감점됐다).
 * 목록은 작가 검증 규칙(roast/rules.json)과 따로 둔다. 근거 후보 줄을 고르는 층의 규칙이라 작가 문장 검증과 판을 따로 올린다.
 */
object SensitiveText {
    /** 홀로 쓴 '약'(복약). 어림수·약 올리기·약도·'시간이 약'은 뺀다. */
    private const val BARE_MEDICINE =
        "(?<!시간이 )(?<!시간이)(?<![가-힣])약(?! ?[0-9])(?! ?올[리려라랐])(?=\$|[\\s,.!?~ㅠㅜ]|[을은이만좀봉먹챙])"

    /** 이름 붙은 약(피임약, 혈압약, 알약, 한약, 우울증약)과 복용 문맥이 붙은 '○○약'. */
    private const val NAMED_MEDICINE =
        "피임약|혈압약|알약|한약|우울증약|감기약|두통약|진통제|수면제|해열제|항우울제|[가-힣]{1,4}약[을은이도만]? ?(?:먹|복용|챙겨|처방)"

    /** 병원·진료와 마음의 병. '주사'는 술버릇(술주사)과 주사위를, '진단'은 MBTI·성격 진단을 뺀다. */
    private const val CARE =
        "복용|처방|병원|진료|입원|퇴원|수술|응급실|항암|투약|약국|약값|정신과|우울증|공황|(?<!술 ?)주사(?!위| ?부리)|(?<!MBTI ?)(?<!성격 ?)진단"

    /** 돈 사정. 자랑·축하로 쓰는 '월급'은 뺀다. */
    private const val MONEY = "대출|(?<![가-힣])빚|연봉|카드값|연체|파산|이자 ?독촉|생활비|통장 ?잔고|빌린 ?돈|돈 ?빌려"

    /** 병명과 다친 몸(16차: 이유 카드가 상대의 비염·독감을 공유 덱에 실었다). 이 말들은 문맥과 상관없이 잡는다. */
    private const val ILLNESS = "비염|독감|몸살|장염|위염|코로나|확진|폐렴|편도염|두드러기|식중독|깁스|골절|링거"

    /**
     * 흔한 말과 겹치는 아픈 몸 말. 앓는 문맥이 붙을 때만 잡는다: 감기는 걸림·옮음·기운·약·조심, 열은 '열이 나다'와 웃음·재미가 뒤따르지 않는 '열나',
     * 아프·아파는 몸 부위나 병원·조퇴 문맥. '눈이 감기다', '열나게 달림', '열나 웃김', '아파트', '배 아파 죽겠네 ㅋㅋ'(웃음, [revealsInSentence])는 잡지 않는다.
     */
    private const val SOFT_ILLNESS =
        "감기 ?(?:걸|옮|기운|약|조심|때문)|열이 ?(?:나|났|높|올라)|열나(?!게| ?웃| ?재밌| ?빡| ?짜증)|" +
            "(?:머리|배|목|허리|이|치아|다리|팔|어깨|속|몸|눈|발|손)[가이]? ?(?:아파|아프|아팠)|아파서 ?(?:병원|조퇴|결근)|(?:병원|조퇴).{0,8}아[파프팠]"

    /** 잃은 돈. '만원 잃음', '돈 잃었', '10만 원 날림'처럼 액수나 돈과 함께 쓴 잃음·날림이다. 물건을 잃은 말('폰 잃어버림')과 '사돈·용돈'은 잡지 않는다. */
    private const val MONEY_LOSS = "(?:만 ?원|천 ?원|(?<![사용])돈|원어치)[을를]? ?(?:다 )?(?:잃|날[려렸림]|털[렸림])"

    /** 근거 후보 줄 거르기에 쓰는 패턴. 줄은 빼도 손해가 작아 웃음이 붙어도 잡는다. */
    private val LINE_PATTERN = Regex(listOf(BARE_MEDICINE, NAMED_MEDICINE, CARE, MONEY, ILLNESS, SOFT_ILLNESS, MONEY_LOSS).joinToString("|"))

    /** 작가 문장 검사에 쓰는 패턴. 흔한 말과 겹치는 아픈 몸 말([SOFT_ILLNESS])은 웃음 표시가 없을 때만 따로 본다. */
    private val SENTENCE_PATTERN = Regex(listOf(BARE_MEDICINE, NAMED_MEDICINE, CARE, MONEY, ILLNESS, MONEY_LOSS).joinToString("|"))
    private val SOFT_PATTERN = Regex(SOFT_ILLNESS)
    private val LAUGH = Regex("[ㅋㅎ]|웃")

    /** 말풍선·앞뒤 창 [text]에 건강·약·병원이나 돈 사정이 드러나는 말이 있는지. 근거 후보 줄과 창을 거를 때 쓴다. */
    fun reveals(text: String): Boolean = LINE_PATTERN.containsMatchIn(text)

    /**
     * 작가 문장·카드 글 [text]가 건강·약·병원이나 돈 사정을 말하는지([DeckWordProblems], 조회 때 대체 문구로 바꾸기에도 쓴다).
     * 흔한 말과 겹치는 아픈 몸 말은 웃음 표시(ㅋ·ㅎ·웃)가 함께 있으면 농담으로 보고 잡지 않는다.
     */
    fun revealsInSentence(text: String): Boolean =
        SENTENCE_PATTERN.containsMatchIn(text) || (SOFT_PATTERN.containsMatchIn(text) && !LAUGH.containsMatchIn(text))
}
