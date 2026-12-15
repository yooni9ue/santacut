package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonProperty

/**
 * 팩폭 작가의 입력 안전장치와 출력 검증 규칙(roast/rules.json). 목록은 앱이 뜰 때 정규식으로 한 번 바꿔 둔다.
 *
 * 입력: 줄을 통째로 빼지는 않는다(사람 이름만 가린다는 결정). 영문 낱말은 (영문),
 * 숫자열은 (숫자), 사람 이름은 호칭([honorificSuffixes] 등) 패턴과 호칭 없이 부른 이름([NameStems]) 규칙으로 (이름), 아파트·빌라 같은
 * 사는 곳 이름([residenceSuffixes])은 (집)으로 바꾼다. 지명·가게·행사 이름은 가리지 않는다(사람 이름만 가린다는 결정).
 * 접미사 패턴은 오탐이 잦은 낱말([suffixExceptions]: '…아님', '아저씨', '정사각형' 등)을 건너뛴다. 자세한 가림 규칙은 [maskToken]에 적었다.
 * 출력: 숫자·셈말 표현([numberPatterns], 허용 [allowedNumberPhrases]), 금지어([bannedWords]), 옛말투·유행어·이모지·느낌표·ㅋㅋ([tonePatterns]),
 * 판정 방향([coalForbidden], [giftForbidden])과 칭찬 뒤집기 말([flipWords])을 막는다.
 *
 * @property residenceSuffixes 줄기 한 글자 이상에 붙으면 사는 곳(주소에 가까운 단지) 이름으로 보는 접미사(아파트, 빌라 등)
 * @property honorificSuffixes 이름 줄기([NameStems.accepts]) 뒤에 붙으면 사람 이름으로 보는 호칭(누나, 언니 등). 호칭만 홀로 쓰면 가리지 않는다.
 * @property honorificShortSuffixes 이름 줄기([NameStems.accepts]) 뒤에 붙으면 사람 이름으로 보는 한 글자 호칭(형, 님, 씨)
 * @property particles 낱말 뒤에 붙어도 같은 낱말로 보는 조사
 * @property nameSurnames 세 글자 이름 줄기로 볼 첫 글자(흔한 성)
 * @property nameExceptions 이름 줄기로 보지 않는 흔한 말(친구, 얘들, 사람 등)
 * @property nameTitles 참여자 표시 이름 끝에 붙여 쓰면 떼는 직함(대리, 과장 등)
 * @property unquotablePhrases quotable로 넘기지 않는 입버릇 key(비속어, 사람 부르는 말). 조서 통계에는 그대로 남는다.
 * @property quotableMaxLength quotable로 넘기는 입버릇 표기의 최대 글자 수
 * @property excludedTopics 화제 후보로 넘기지 않는 조서 주제 key. 직장 이야기도 보낸다는 결정에 따라 지금은 비어 있다.
 * @property allowedNumberPhrases 숫자 검사 전에 빼는 관용 표현. 붙여 쓴 "한마디"(짧은 말이라는 한 낱말)는 허용하고, 띄어 쓴 "한 마디"는 셈말로 본다.
 * @property tonePatterns 쓰면 안 되는 말투 정규식(옛말투 어미, 훈화 낱말, 유행어, 이모지, 느낌표, ㅋㅋ). 따옴표 인용 안은 보지 않는다.
 * 옛 명령형은 줄여 쓰는 꼴이 있는 것(두어라→둬라, 보아라→봐라, 하여라→해라)과 ~거라·오너라만 막고, 봐라·해라·먹어라 같은 반말 명령은 둔다.
 * @property titleBannedWords 결론 칭호에만 막는 말(요정, 천사, 분위기 메이커). 누구에게나 붙는 칭호라 이 사람의 자리를 말하지 못한다.
 * @property flipWords 칭찬 뒤집기로 읽히는 말(근데, 덕분에, 그래도). 리캡 덱은 칭찬 뒤집기를 쓰지 않는다.
 * @property labelSuffix 근거 카드 라벨이 끝나야 하는 글자("상"). 답장독촉상처럼 상 이름 꼴로만 쓴다.
 * @property timeWords 시간대·요일을 말하는 낱말(새벽, 점심, 근무, 주말 등). 칩이나 말풍선이 그 시간대를 말하지 않는데 근거 한 줄이 쓰면 떨어진다.
 * @property repeatStems 덱 안에서 두 번 쓰면 틀에 찍은 말로 읽히는 라벨·칭호 줄기(발사, 품절, 가뭄 등). 라벨이나 칭호 둘이 같은 줄기를 쓰면 뒤의 것이 떨어진다.
 * @property promptExamples 작가 프롬프트(옛 판 포함)와 명세에 실린 예시 문장. 작가 문장이 이것과 같으면 베낀 것으로 보고 떨어뜨린다.
 * @property titleBannedEndings 칭호 끝에 쓰지 못하는 말(왕, 장인). '재촉 왕', '턱걸이 장인'처럼 아무 버릇에나 붙여 찍어 낸 칭호가 된다.
 * @property nearMissWords 컷에 바짝 붙었다는 말(턱걸이, 간신히 등). 컷과 붙지 않은 사람의 칭호에 쓰면 점수와 어긋난다([RoastBrief.farNearMissIn]).
 * @property personalityWords 인격을 단정하는 말(냉정함, 인성 등). 놀림은 행동에만 한다(명세 검증 규칙 8).
 * @property stockPhrases 명세·프롬프트 예시에 실려 덱마다 그대로 찍혀 나오던 문구('산타도 인정'). 판정 한 줄·근거·결론 어디에도 쓰지 않는다.
 * @property cutFillerWords 점수 깎인 말 칩으로 쓰지 않는 채움말·기능어 입버릇 표기(오늘, 가능, 진짜, 그냥, 나, 너, 우리 등). 이런 말을 많이 쳤다는 건 버릇이 아니라
 * '가능' 84번 같은 깎인 말이 아무것도 말하지 못한다.
 * @property labelSynonyms 한 라벨에 함께 쓰면 같은 말을 두 번 한 것이 되는 비슷한 말 짝(재촉·독촉, 새벽·심야 등). '재촉독촉상'을 막는다.
 * @property titlePlaceEndings 칭호 끝에 쓰지 못하는 곳·추상 명사(왕국, 일상, 나라 등). 칭호는 사람을 부르는 말이어야 한다('다정왕국', '다정한 일상' 금지).
 * @property wornTails 서버 대체 문장에서 빼는 닳은 밈 끝말(아뇨아뇨아뇨, 티~원, 통과야~). 9차 실측 덱마다 대체 문장에 같은 끝말이 찍혀 대체 판정 한 줄·마지막 한 줄은
 * 이 끝말을 쓴 틀을 건너뛴다([isWornIn]). 작가에게 주는 구간 말투 힌트에는 그대로 둔다.
 * @property templateTails 판정 한 줄·마지막 한 줄 끝에 붙던 틀 끝말(겨우 통과야~, 티~원, 딸깍, 아뇨아뇨아뇨). 이 끝말로 맺으면 이 사람 대화의 구체 낱말을 함께 써야 한다([RoastBrief.concreteWordIn]).
 * 덱마다 'X 들고 겨우 통과야~'처럼 같은 농담이 찍히지 않게 한다.
 * @property badCollocations 어색한 말 짝(틀린 꼴 → 바른 꼴, '보초 들' → '보초 서'). 음슴체로 줄이다 깨진 꼴을 싸게 막는다.
 * @property frequencyWords 자주 그랬다고 말하는 낱말 정규식(마다, 매일, 남발, 늘 등). 칩 횟수·비율이 받쳐 줄 때만 근거 한 줄에 쓴다([TextProblems.frequencyClaims]).
 * @property lazyBeatEndings 첫 박자를 '입버릇 + 연발함'처럼 맺는 끝 낱말(연발함, 남발함, 외침, 덧붙임). 관찰 대신 칩을 되읽는 꼴이라 떨어진다.
 * @property groupWords 단톡방을 가리키는 말 정규식(단톡, 방, 다들). 둘이 나눈 대화(1:1)에는 쓰지 않는다([RoastBrief.isOneOnOne]).
 * @property roomSubjects 둘째 박자 주어로 자주 찍히던 방 낱말(방, 단톡, 분위기, 공기). 한 덱에서 한 장만 이 낱말로 둘째 박자를 연다.
 * @property evaluativeClosers 근거 한 줄 펀치·마지막 한 줄·산타의 한마디를 칭찬 평가로 맺는 끝말(대단함, 매끄러움, 에너지가 됨 등). 놀림·반전·결과 대신 평가로 닫으면 떨어진다.
 * @property praiseWords 칭찬 평가 낱말 줄기(다정, 훈훈, 대단 등). 덱의 이유·살아남은 말 펀치가 모두 이 낱말로 칭찬만 하면 한 장은 놀림으로 비틀게 한다.
 * @property firstPersonPatterns 판정 한 줄·마지막 한 줄이 본인 말투(1인칭, '~줘서 고마워')로 쓰였는지 보는 정규식. 그 두 줄은 산타가 하는 말이다.
 * @property rankClaimWords 순위를 자랑하는 말(등극, 우승, 앞자리 등). 작가는 순위를 모르고 덱 순위가 꼴찌일 수도 있어 쓰지 않는다.
 * @property appearanceWords 외모·성별을 단정하는 말(훈남, 미녀 등). 본인 말풍선에 그 말이 있을 때만 쓴다.
 * @property inventedCompounds 지어낸 합성어 꼴(선제시, 의사물음 등). 칭호·라벨·판정 한 줄이 말이 안 되는 합성어를 만들지 않게 한다.
 * @property toneExemptPatterns 금지 말투 검사에서 빼는 밈 틀 정규식(후기 말투 '~지만 또 ~입니다'). 그 틀 안의 합쇼체만 허용한다.
 * @property frameHints 요즘 밈 틀과 쓸 자리, 유행 단계. 덱마다 지금 도는 틀을 시드로 골라 자리마다 정해 준다([currentFramesFor], 작가 프롬프트 17판).
 * @property verdictBannedMarks 판정 한 줄에 쓰지 못하는 닳은 밈(티~원, 딸깍, 통과야~, 아뇨아뇨아뇨). 10차 실측 판정 한 줄이 이 밈에 기대 같은 농담이 찍혔다.
 * @property verdictTails 마지막 한 줄 판결 끝말 가족(자루행, 자루로 등). 10차 실측 마지막 한 줄 여섯 개가 모두 이 끝말이었다. 쓰면 벌점이 크다.
 * @property deckWords 대화에 없어도 지어낸 낱말로 치지 않는 덱 공용 낱말과 흔한 말(산타, 선물, 자루, 썰매, 컷, 점수 등). [RoastBrief.inventedNounIn]이 쓴다.
 * @property nameLikeCommonWords 성으로 시작하는 세 글자지만 이름이 아닌 흔한 말(어차피, 이번주, 제대로 등). 상대 메시지의 호칭 없는 성명 가리기([bareFullNamesIn])가 거른다.
 * @property denialFeelings 부인 꼬리표('~한 건 아님')가 부인하면 안 되는 본인 마음 낱말(감동, 다정, 고마워서 등). 마음이 드러난 장면에서 이 마음을 부인하면 떨어진다([deniedFeelingIn]).
 * @property affectMarks 말풍선에 마음이 드러났다고 보는 표지(고마, 최고, ㅠ, 축하 등)
 * @property negativeJudgements 앞뒤 메시지에 근거가 있을 때만 쓰는 부정 판단 꼴 정규식('무시함', '말 안 들음', '모른 척'). 11차 실측 '상대 의견 무시함'처럼 근거 없이 단정했다.
 * 낱말 꼴까지 맞춰 '씹다'(먹는 말) 같은 흔한 말을 잘못 막지 않는다.
 * @property blandGreetings 대표 말로 띄우기엔 밋밋한 인사말(새해 복, 메리 크리스마스, 잘 자 등)
 * @property habitStopwords 버릇 칩으로 쓰지 않는 기능어 입버릇 표기(또, 그, 좀, 아). 이런 말은 버릇이 아니라 문장에 늘 붙는 말이다.
 * @property hookMarks 훅 줄 표시([HookFlag])를 가르는 표지 낱말(13차). 다른 사람이 뒤집은 답, 본인 말 어긋남, 바로 실행한 말을 어림한다.
 * @property finalShapes 마지막 한 줄 꼴([FinalShape], 13차). 덱마다 시드로 하나를 정해 순위 자리가 문장의 다른 곳에 오게 한다.
 * @property finalBannedEndings 마지막 한 줄의 닳은 끝말(확정, 배송 도착, 접수 등, 13차). 12차 실측 마지막 한 줄이 모두 이 끝말이었다. 쓰면 벌점이 크다.
 * @property pairRankPatterns 둘이 나눈 대화(1:1)에서 둘 사이 순위로 읽히는 말 정규식(둘 중, 누가 더 등, 13차). 순위는 산타컷 참가자 전체 사이 순위라 떨어진다.
 * @property silenceWords 아무도 답하지 않았다는 말(조용, 아무도 답, 읽씹 등, 13차). 다른 사람이 실제로 답했으면 떨어진다([RoastBrief.silenceClaimIn]).
 * @property punitiveWords 벌주는 말(석탄, 반품, 나쁜 아이, 깎, 탈락, 블랙리스트, 감점, 19판). 리캡 2판은 컷 아래를 내년 유망주로 부르고 놀려도 벌주지 않는다. 작가 문장에 쓰면 떨어진다([punitiveIn]).
 * @property retiredFrames 은퇴한 밈 틀 표지(여기서 난, 이 부분 진짜 감동, 54000, 거북아, 시상대, 19판). 13차 심사에서 장면과 어긋나 웃음이 꺾이고 문장이 깨졌다. 작가 문장에 쓰면 떨어진다([retiredFrameIn]).
 * @property staleFrames 덱마다 되풀이된 작가 틀(트로피에 새김, 수첩에, 굴뚝 앞에서 등, 22판). 16차 심사에서 같은 틀이 여러 덱에 찍혀 범용 문구로 읽혔다. 쓰면 무거운 벌점이고 작가 입력 avoid_frames로 미리 알린다([staleFrameIn]).
 * @property avoidOnlyFrames 작가에게 피하라고만 알리는 틀(서버 대체 문장에도 있는 '수첩에', '썰매 좌석', 문장 끝 '라우럴.' 등, 22판). 서버 대체 문장도 쓰는 말이라 검사로 막지 않고 작가 입력 avoid_frames와 판정·펀치 틀 힌트 거르기에만 쓴다.
 * @property receptionMarks 다른 사람이 한 말·일을 이 사람이 받은 말로 쓴다는 표지(라는, 냐는, 답, 물음, 돌아옴 등, 22판). 다른 사람 말에만 나온 낱말을 이 표지 없이 쓰면 남의 일을 본인 일로 쓴 것이다([RoastBrief.partnerActIn]).
 * @property actVerbs 무엇을 먼저 꺼냈다는 행동 말(제안, 던짐, 꺼냄, 띄움, 추진함 등, 23판). 창에서 다른 사람이 먼저 꺼낸 낱말에 이 말을 붙이면 남의 제안을 본인 일로 쓴 것이다([RoastBrief.partnerActIn]).
 * @property sharedAdverbs 누가 했는지와 상관없이 두 사람 말에 함께 붙는 부사·때 말의 앞 두 글자(먼저, 벌써, 바로, 오늘 등, 22판). 다른 사람 말에만 나왔어도 남의 일로 보지 않는다.
 * @property twistMarks 근거 한 줄 펀치가 뒤집는다고 보는 표지(정작, 알고 보니, ~더니, 대신, 벌써 등, 22판). 둘째 박자에 이 표지도 숫자도 인용도 밈 틀도 없으면 서술만 한 것이다([twistIn]).
 * @property narrationEndings 일만 이어 말한 펀치의 끝말(옴, 돌아옴, 잇따름, 나섬, 전함 등, 22판). [narrates]가 본다.
 * @property narrationOpeners 일만 이어 말한 펀치의 여는 말(뒤이어, 이어서, 그리고 등, 22판). [narrates]가 본다.
 * @property nonEumseumEndings 음슴체가 아닌 문장 끝 정규식(~이야, ~했다, ~어요 등, 22판). 16차 심사 '바지 걸린 손님이야~'. 카드 문장에 쓰면 떨어지고 편집이 고쳐 쓴다([nonEumseumEndingIn]).
 * @property orderClaims 장면의 순서를 단정하는 표지(기도 전에, 20판). 14차 심사에서 '답장 오기도 전에 주소부터'가 창의 순서와 거꾸로였다.
 * 고른 말풍선과 앞뒤 창에 순서를 말한 표지([ORDER_SUPPORTS])가 없으면 근거 한 줄이 떨어진다([orderClaimIn]).
 * @property fillerPunches 누구에게나 붙는 채움말 펀치(하루가 됨, 정이 넘쳐 등, 20판). 14차 심사 '온종일 다정한 인사가 이어지는 하루가 됨'. 근거 한 줄·산타의 한마디에 쓰면 떨어진다.
 * @property translationese 번역투 표지(답변을 받, 라고 덧붙, 반감된 등, 21판). 15차 심사 '감사가 반감된다고 덧붙임'. 어느 필드든 떨어지고 편집이 고쳐 쓴다([translationeseIn]).
 * @property emptyFrames 장면 없이도 붙는 빈 틀(장부에, 밑줄, 빨간 줄, 산타 눈썹, 펜이 멈 등, 23판). 서버 대체 문장 꼴이라 작가 근거 한 줄에만 막는다([emptyFrameIn], [EvidenceDraft]).
 * @property idiomMisuses 뜻과 다르게 쓰기 쉬운 관용구(입이 무거, 23판). 서버 대체 문장도 쓰는 꼴이라 작가 근거 한 줄·산타의 한마디·캐릭터 한 줄에만 번역투 낌새 벌점을 준다([idiomMisuseIn]).
 * @property translationeseSoft 맥락에 따라 자연스러울 수도 있는 번역투 낌새(하는 것이, 에 대해, 을 통해 등, 21판). '좋아하는 것이 티 남'처럼 멀쩡한 말도 걸려 벌점만 준다([translationeseSoftIn]).
 * @property misspellings 활용을 틀리게 쓴 꼴 → 바른 꼴(낫았 → 나았, 깔음 → 깖 등, 21판). 15차 심사 '비염 낫았다는', '판부터 깔음'. 근거 한 줄·판정 한 줄 같은 문장 필드는 떨어지고 편집이 고쳐 쓴다([misspellingIn]).
 * @property misspellingWordStarts [misspellings] 가운데 낱말 첫머리일 때만 보는 꼴(금새, 몇일 등). '지금새로'처럼 다른 낱말 속 조각을 잡지 않게 한다.
 * @property glosses 헷갈리는 짧은 말과 그 풀이([GlossRule], 21판: 문장 끝 '와'는 오라는 말, '마음만 받을게'는 사양). 작가·편집 입력에 줄마다 싣는다([glossesIn]).
 * @property revealNouns 털어놓음 낱말(실토, 폭로, 자백, 선언, 20판). 대화에 없어도 고른 장면에 반전 훅이 있을 때만 지어낸 낱말로 치지 않는다([isRevealNoun]).
 * @property narratorPatterns 작가 문장이 이 사람 시점 1인칭으로 흐른 꼴 정규식(문장 끝 '나', 20판). 14차 심사 '곱창 먹자 하기엔 너무 내향적인 나'. 어느 필드든 떨어진다([narratorIn]).
 * @property currentExamples 지금 작가·편집 프롬프트(18판, 편집 2판)에 실린 예문(13차). 글자 그대로 옮기면 떨어지고, 여섯 자 이어서 옮겨도 떨어진다([exampleOverlapIn]).
 * @property slang 유행어 목록(roast/slang.json). 금지 목록은 [bannedWords]와 함께 막고, 허용 목록은 필드마다 [RoastSlang.maxPerField]개까지만 쓰게 한다.
 * 허용 유행어 안의 알파벳('L을 가져가')은 알파벳 검사에서 뺀다. 느낌표는 허용 목록에 필요한 말이 없어 그대로 막는다.
 */
data class RoastRules(
    @JsonProperty("residence_suffixes") val residenceSuffixes: List<String>,
    @JsonProperty("honorific_suffixes") val honorificSuffixes: List<String>,
    @JsonProperty("honorific_short_suffixes") val honorificShortSuffixes: List<String>,
    val particles: List<String>,
    @JsonProperty("suffix_exceptions") val suffixExceptions: List<String>,
    @JsonProperty("name_surnames") val nameSurnames: String,
    @JsonProperty("name_exceptions") val nameExceptions: List<String>,
    @JsonProperty("name_titles") val nameTitles: List<String>,
    @JsonProperty("unquotable_phrases") val unquotablePhrases: List<String>,
    @JsonProperty("quotable_max_length") val quotableMaxLength: Int,
    @JsonProperty("excluded_topics") val excludedTopics: List<String>,
    @JsonProperty("banned_words") val bannedWords: List<String>,
    @JsonProperty("number_patterns") val numberPatterns: List<String>,
    @JsonProperty("allowed_number_phrases") val allowedNumberPhrases: List<String>,
    @JsonProperty("coal_forbidden") val coalForbidden: List<String>,
    @JsonProperty("gift_forbidden") val giftForbidden: List<String>,
    @JsonProperty("tone_patterns") val tonePatterns: List<String>,
    @JsonProperty("title_banned_words") val titleBannedWords: List<String>,
    @JsonProperty("flip_words") val flipWords: List<String>,
    @JsonProperty("label_suffix") val labelSuffix: String,
    @JsonProperty("time_words") val timeWords: List<String> = emptyList(),
    @JsonProperty("repeat_stems") val repeatStems: List<String> = emptyList(),
    @JsonProperty("prompt_examples") val promptExamples: List<String> = emptyList(),
    @JsonProperty("title_banned_endings") val titleBannedEndings: List<String> = emptyList(),
    @JsonProperty("near_miss_words") val nearMissWords: List<String> = emptyList(),
    @JsonProperty("personality_words") val personalityWords: List<String> = emptyList(),
    @JsonProperty("stock_phrases") val stockPhrases: List<String> = emptyList(),
    @JsonProperty("cut_filler_words") val cutFillerWords: List<String> = emptyList(),
    @JsonProperty("label_synonyms") val labelSynonyms: List<List<String>> = emptyList(),
    @JsonProperty("title_place_endings") val titlePlaceEndings: List<String> = emptyList(),
    @JsonProperty("template_tails") val templateTails: List<String> = emptyList(),
    @JsonProperty("worn_tails") val wornTails: List<String> = emptyList(),
    @JsonProperty("bad_collocations") val badCollocations: Map<String, String> = emptyMap(),
    @JsonProperty("frequency_words") val frequencyWords: List<String> = emptyList(),
    @JsonProperty("lazy_beat_endings") val lazyBeatEndings: List<String> = emptyList(),
    @JsonProperty("group_words") val groupWords: List<String> = emptyList(),
    @JsonProperty("room_subjects") val roomSubjects: List<String> = emptyList(),
    @JsonProperty("evaluative_closers") val evaluativeClosers: List<String> = emptyList(),
    @JsonProperty("praise_words") val praiseWords: List<String> = emptyList(),
    @JsonProperty("first_person_patterns") val firstPersonPatterns: List<String> = emptyList(),
    @JsonProperty("rank_claim_words") val rankClaimWords: List<String> = emptyList(),
    @JsonProperty("appearance_words") val appearanceWords: List<String> = emptyList(),
    @JsonProperty("invented_compounds") val inventedCompounds: List<String> = emptyList(),
    @JsonProperty("tone_exempt_patterns") val toneExemptPatterns: List<String> = emptyList(),
    @JsonProperty("frame_hints") val frameHints: List<FrameHint> = emptyList(),
    @JsonProperty("verdict_banned_marks") val verdictBannedMarks: List<String> = emptyList(),
    @JsonProperty("verdict_tails") val verdictTails: List<String> = emptyList(),
    @JsonProperty("deck_words") val deckWords: List<String> = emptyList(),
    @JsonProperty("habit_stopwords") val habitStopwords: List<String> = emptyList(),
    @JsonProperty("name_like_common_words") val nameLikeCommonWords: List<String> = emptyList(),
    @JsonProperty("denial_feelings") val denialFeelings: List<String> = emptyList(),
    @JsonProperty("affect_marks") val affectMarks: List<String> = emptyList(),
    @JsonProperty("negative_judgements") val negativeJudgements: List<String> = emptyList(),
    @JsonProperty("bland_greetings") val blandGreetings: List<String> = emptyList(),
    @JsonProperty("hook_marks") val hookMarks: HookMarks = HookMarks.EMPTY,
    @JsonProperty("final_shapes") val finalShapes: List<FinalShape> = emptyList(),
    @JsonProperty("final_banned_endings") val finalBannedEndings: List<String> = emptyList(),
    @JsonProperty("pair_rank_patterns") val pairRankPatterns: List<String> = emptyList(),
    @JsonProperty("silence_words") val silenceWords: List<String> = emptyList(),
    @JsonProperty("punitive_words") val punitiveWords: List<String> = emptyList(),
    @JsonProperty("retired_frames") val retiredFrames: List<String> = emptyList(),
    @JsonProperty("stale_frames") val staleFrames: List<String> = emptyList(),
    @JsonProperty("avoid_only_frames") val avoidOnlyFrames: List<String> = emptyList(),
    @JsonProperty("reception_marks") val receptionMarks: List<String> = emptyList(),
    @JsonProperty("shared_adverbs") val sharedAdverbs: List<String> = emptyList(),
    @JsonProperty("act_verbs") val actVerbs: List<String> = emptyList(),
    @JsonProperty("twist_marks") val twistMarks: List<String> = emptyList(),
    @JsonProperty("narration_endings") val narrationEndings: List<String> = emptyList(),
    @JsonProperty("narration_openers") val narrationOpeners: List<String> = emptyList(),
    @JsonProperty("non_eumseum_endings") val nonEumseumEndings: List<String> = emptyList(),
    @JsonProperty("current_examples") val currentExamples: List<String> = emptyList(),
    @JsonProperty("order_claims") val orderClaims: List<String> = emptyList(),
    @JsonProperty("filler_punches") val fillerPunches: List<String> = emptyList(),
    @JsonProperty("empty_frames") val emptyFrames: List<String> = emptyList(),
    val translationese: List<String> = emptyList(),
    @JsonProperty("translationese_soft") val translationeseSoft: List<String> = emptyList(),
    @JsonProperty("idiom_misuses") val idiomMisuses: List<String> = emptyList(),
    val misspellings: Map<String, String> = emptyMap(),
    @JsonProperty("misspelling_word_starts") val misspellingWordStarts: List<String> = emptyList(),
    val glosses: List<GlossRule> = emptyList(),
    @JsonProperty("narrator_patterns") val narratorPatterns: List<String> = emptyList(),
    @JsonProperty("reveal_nouns") val revealNouns: List<String> = emptyList(),
    val slang: RoastSlang = RoastSlang.EMPTY,
) {
    private val particleGroup = alternation(particles)
    private val nameStems = NameStems(nameSurnames.toSet(), nameExceptions.toSet())
    private val exceptions = Regex("[가-힣]*(?:${alternation(suffixExceptions)})(?:$particleGroup)?")
    private val residences = tokenRegex(STEM_ONE_OR_MORE, residenceSuffixes)
    private val honorifics = tokenRegex(STEM_ANY, honorificSuffixes)
    private val shortHonorifics = tokenRegex(STEM_TWO_OR_MORE, honorificShortSuffixes)
    private val numbers = Regex(alternationOfPatterns(numberPatterns))
    private val allowedNumbers = Regex(alternation(allowedNumberPhrases))
    private val banned = Regex(alternationOfPatterns(listOf(alternation(bannedWords + slang.banned + slang.dated)) + slang.bannedPatterns))
    private val quotableBans = Regex(alternationOfPatterns(listOf(alternation(bannedWords + slang.banned)) + slang.bannedPatterns))
    private val slangStems = Regex(alternationOfPatterns(slang.allowed.countPatterns()))
    private val slangMatchers = slang.allowed.toList().map { word -> word.stem to Regex(word.countPattern()) }
    private val nonEumseum = nonEumseumEndings.takeIf(List<String>::isNotEmpty)?.let { patterns -> Regex(alternationOfPatterns(patterns)) }
    private val slangTails = slang.allowed.toList().map { word -> word.word.removeSuffix(TILDE).trim() }.filter(String::isNotEmpty)
    private val slangBans = Regex(alternationOfPatterns(listOf(alternation(slang.banned + slang.dated)) + slang.bannedPatterns))
    private val coreBans = Regex(alternation(bannedWords))
    private val punchMarkers = Regex(alternation(slang.punchMarkers))
    private val coalWrong = Regex(alternation(coalForbidden))
    private val giftWrong = Regex(alternation(giftForbidden))
    private val tone = Regex(alternationOfPatterns(tonePatterns))
    private val titleBanned = Regex(alternation(titleBannedWords))
    private val flips = Regex(alternation(flipWords))
    private val times = Regex(timeWords.joinToString(ALTERNATION) { word -> Regex.escape(word) + (ADJECTIVE_HOMONYM_TAILS[word]?.let { tails -> "(?![$tails])" } ?: "") }.ifEmpty { NOTHING })
    private val nearMisses = Regex(alternation(nearMissWords))
    private val personalities = Regex(alternation(personalityWords))
    private val stocks = Regex(alternation(stockPhrases))
    private val frequencies = Regex(alternationOfPatterns(frequencyWords))
    private val groups = Regex(alternationOfPatterns(groupWords))
    private val roomOpening = Regex("^(?:${alternation(roomSubjects.sortedByDescending(String::length))})(?:$ROOM_PARTICLES)?(?![가-힣])")
    private val invented = Regex(alternationOfPatterns(listOf(alternation(slang.invented)) + slang.inventedPatterns))
    private val praises = Regex(alternation(praiseWords))
    private val firstPersons = Regex(alternationOfPatterns(firstPersonPatterns))
    private val narrators = Regex(alternationOfPatterns(narratorPatterns))
    private val rankClaims = Regex(alternation(rankClaimWords))
    private val appearances = Regex(alternation(appearanceWords))
    private val compounds = Regex(alternation(inventedCompounds))
    private val toneExempt = Regex(alternationOfPatterns(toneExemptPatterns))
    private val negatives = Regex(alternationOfPatterns(negativeJudgements))

    /**
     * 작가 입력용으로 가린 본문. 호칭·부르는 말에서 떼어 낸 이름 줄기('현규형'의 '현규')는
     * [ScrubbedText.names]로 따로 내보내, 모든 줄을 다시 가리고([namePattern]) 차단 목록에 넣게 한다.
     */
    fun scrub(text: String): ScrubbedText {
        val masked = mutableListOf<String>()
        val names = mutableListOf<String>()
        val latinMasked = LATIN.replace(text) { word ->
            masked += word.value
            LATIN_LABEL
        }
        val scrubbed = HANGUL_TOKEN.replace(DIGITS.replace(latinMasked, DIGITS_LABEL)) { token -> maskToken(token.value, masked, names) }
        return ScrubbedText(scrubbed, masked, names)
    }

    /** 이름 줄기 [names]가 낱말 앞 경계에 나오면 뒤에 무엇이 붙든 (이름)으로 바꾸는 패턴. 줄기가 없으면 null이다. */
    fun namePattern(names: Collection<String>): MaskPattern? {
        if (names.isEmpty()) return null
        val words = names.distinct().sortedByDescending(String::length).joinToString(ALTERNATION) { name -> Regex.escape(name) }
        return MaskPattern(Regex("(?<![가-힣])(?:$words)"), NAME_LABEL)
    }

    /** 근거 카드 말풍선 표시에서 [names]를 ○○([QuoteText.NAME_MASK])로 바꾸는 패턴. 낱말 앞 경계에서만 맞춘다. 낱말이 없으면 null이다. */
    fun quotePattern(names: Collection<String>): MaskPattern? {
        val words = names.filter(String::isNotBlank).distinct().sortedByDescending(String::length)
        if (words.isEmpty()) return null
        return MaskPattern(Regex("(?<![가-힣])(?:${words.joinToString(ALTERNATION) { name -> Regex.escape(name) }})"), QuoteText.NAME_MASK)
    }

    /** 참여자 표시 이름 [speakers]로 만든 가릴 이름. 붙여 쓴 호칭·직함([honorificSuffixes], [honorificShortSuffixes], [nameTitles])은 떼고 이름 예외 목록으로 거른다. */
    fun participantNames(speakers: List<String>): ParticipantNames =
        ParticipantNames.of(speakers, honorificSuffixes + honorificShortSuffixes + nameTitles, nameExceptions.toSet())

    /** 출력 문장에서 사람 이름이나 사는 곳 이름으로 의심되는 낱말(호칭, 단지 접미사). 없으면 빈 목록이다. */
    fun suspectsIn(text: String): List<String> {
        val masked = mutableListOf<String>()
        HANGUL_TOKEN.replace(text) { token -> maskToken(token.value, masked, null) }
        return masked
    }

    /** [text]에 닳은 밈 끝말([wornTails])이 있는지. 서버 대체 문장을 고를 때 이 끝말을 쓴 틀을 건너뛴다. */
    fun isWornIn(text: String): Boolean = wornTails.any(text::contains)

    /**
     * 허용 표현("한 해", "한마디", "넷째", "54000")을 뺀 뒤 처음 나온 숫자·수량·셈말 표현("세 번", "한 포대", "하나"). 없으면 null이다.
     * 고른 말풍선을 보낸 시 [sentHour]를 알면 그 시간대가 받쳐 주는 시각 말('새벽 두 시')은 빼고 본다([ClockPhrase]).
     * 근거 글 [sources](칩 값, 고른 말풍선, 그 앞뒤 본인 메시지)에 그대로 있는 숫자·셈말은 지어낸 수가 아니라 빼고 본다('프레임 144' 말풍선의 144).
     * 숫자는 앞뒤에 다른 숫자가 붙지 않은 통째로 같아야 한다('53번' 칩이 '5번'을 받쳐 주지 않는다).
     * 횟수·개수 단위([COUNT_UNIT])가 붙은 수('6회', '하루 6개')는 근거 글에도 같은 수에 횟수·개수 단위가 붙어 있어야 받는다(이슈 #260).
     * 앞뒤 창의 '6시'가 '하루 6개'를, '1시'가 'ㄱ? 1회'를 받쳐 주어 서버가 센 값과 다른 횟수가 카드에 실렸다.
     */
    fun numberIn(text: String, sentHour: Int? = null, sources: List<String> = emptyList()): String? {
        val allowed = allowedNumbers.replace(ClockPhrase.withoutSupported(text, sentHour), "")
        val stripped = DIGIT_RUN.replace(allowed) { run ->
            val counted = COUNT_UNIT_AHEAD.containsMatchIn(allowed.substring(run.range.last + 1))
            val whole = Regex("(?<![0-9０-９,])" + Regex.escape(run.value) + "(?![0-9０-９,])" + if (counted) COUNT_UNIT.pattern else "")
            if (sources.any(whole::containsMatchIn)) "" else run.value
        }
        return numbers.findAll(stripped).map { match -> match.value }
            .firstOrNull { found -> DIGIT_RUN.containsMatchIn(found) || sources.none { source -> found in source } }
    }

    /**
     * 상대 메시지 [text]에서 호칭 없이 쓴 성+이름 세 글자 낱말('박승우', 뒤에 조사만 붙은 꼴 포함). 첫 글자가 흔한 성([nameSurnames])이고 흔한 말([nameExceptions])이 아니며
     * 본인 말에 나온 적 없는 낱말([common]이 거짓)만 이름으로 본다. '이번주'처럼 성으로 시작하는 흔한 말은 본인도 쓰기 쉬워 거른다.
     * 요일('금요일')과 용언 어미 '~해야'에서 '야'를 뗀 꼴('주문해야'의 주문해)은 이름이 아니다(13차: 앞뒤 창의 '오늘 주문해야 금요일 도착함'이 '(이름)야 (이름) 도착함'으로 가려졌다).
     */
    fun bareFullNamesIn(text: String, common: (String) -> Boolean): List<String> =
        HANGUL_TOKEN.findAll(text).map { match -> match.value }
            .filterNot(::isOwnedWordForm)
            .mapNotNull { token ->
                val particle = particles.sortedByDescending(String::length).firstOrNull { particle -> token.length > FULL_NAME && token.endsWith(particle) && token.length - particle.length == FULL_NAME }
                val stem = particle?.let { token.dropLast(particle.length) } ?: token
                stem.takeUnless { particle in VOCATIVE_PARTICLES && stem.last() in VERB_BEFORE_VOCATIVE }
            }
            .filterNot { stem -> stem.endsWith(WEEKDAY_TAIL) || stem.last() in ORDINAL_ENDINGS }
            .filter { stem -> stem.length == FULL_NAME && stem.first() in nameSurnames && stem !in nameExceptions && !common(stem) && !isOwnedWordForm(stem) }
            .filterNot { stem -> stem.last() in NOT_NAME_ENDINGS }
            .distinct().toList()

    /**
     * 상대 메시지 [text]에서 호칭·성 없이 부른 두 글자 이름('승우가 늦는대', '승우야'). 낱말 바로 뒤에 이름에 붙는 조사(가·는·이·도·랑·한테)가 있거나,
     * 메시지 맨 앞이나 맨 끝에서 부르는 말(야·아)이 붙은 두 글자 낱말 가운데 본인 말에 없고([common]이 거짓) 흔한 말·규칙 낱말이 아닌 것이다.
     * 창 안에서만 가리는 어림이라 흔한 말을 잘못 가려도 싸다(차단 목록에는 넣지 않는다). 조사 없이 쓴 두 글자 이름('승우 늦는대')은 찾지 못한다.
     */
    fun bareGivenNamesIn(text: String, common: (String) -> Boolean): List<String> {
        val tokens = HANGUL_TOKEN.findAll(text).toList()
        return tokens.mapIndexedNotNull { index, match ->
            val edge = index == 0 || index == tokens.lastIndex
            (GIVEN_NAME_PARTICLES.matchEntire(match.value) ?: VOCATIVE.matchEntire(match.value)?.takeIf { edge })?.groupValues?.get(1)
        }.filter { stem -> stem.length == GIVEN_NAME && stem !in nameExceptions && !isOwnedWordForm(stem) && !common(stem) && stem.last() !in ORDINAL_ENDINGS }.distinct()
    }

    /**
     * [token]이 이름이 아닌 흔한 말 꼴인지. 흔한 말 목록([nameLikeCommonWords]: 어차피, 이번주, 제대로)이거나, 규칙이 가진 낱말(덱 공용 낱말, 유행어, 시간대, 칭찬 낱말)이거나,
     * 뒤의 조사를 떼면 그런 낱말인 꼴('선물을', '석탄은', '오늘은', '진짜로')이다. 부르는 말 조사(아·야)는 이름 끝과 같아 떼지 않는다.
     */
    private fun isOwnedWordForm(token: String): Boolean {
        if (token in nameLikeCommonWords || token in ownedWords) return true
        return particles.filterNot(VOCATIVE_PARTICLES::contains)
            .any { particle -> token.endsWith(particle) && token.dropLast(particle.length).let { stem -> stem.length >= MIN_OWNED_STEM && stem in ownedWords } }
    }

    /** 이름 꼴 검사에서 이름으로 치지 않는 규칙 낱말. */
    private val ownedWords: Set<String> by lazy {
        (deckWords + timeWords + praiseWords + slang.allowed.toList().flatMap { word -> listOf(word.word, word.stem) } + nameLikeCommonWords).toSet()
    }

    /**
     * 로그 사유의 값 [value]를 가리지 않고 남겨도 되는지. 한글이 없거나, 숫자·단위만이거나('12~45자'), 쉼표·화살표로 나눈 조각이 모두 규칙 목록의 낱말([logSafeWords]:
     * 유행어·펀치 표지·닳은 밈·판결 끝말·시간대·칭찬·버릇 묘사 끝말·칭호 금지어 등)이면 참이다. 그 밖의 한글 값은 대화에서 온 낱말일 수 있어 가린다.
     */
    fun isLogSafe(value: String): Boolean {
        val trimmed = value.trim()
        if (HANGUL_TOKEN.find(trimmed) == null || LOG_NUMERIC.matches(trimmed)) return true
        return trimmed.split(LOG_PART_SEPARATOR).map(String::trim).filter(String::isNotEmpty).all(logSafeWords::contains)
    }

    /** 로그 사유에 그대로 남겨도 되는 규칙 목록 낱말. */
    private val logSafeWords: Set<String> = (
        slang.allowed.toList().flatMap { word -> listOf(word.word, word.stem) } + slang.punchMarkers + slang.banned + verdictBannedMarks + verdictTails +
            templateTails + wornTails + timeWords + evaluativeClosers + praiseWords + lazyBeatEndings + titleBannedEndings + titleBannedWords + repeatStems +
            personalityWords + rankClaimWords + appearanceWords + stockPhrases + flipWords + bannedWords + punitiveWords + retiredFrames + staleFrames + titlePlaceEndings + inventedCompounds +
            orderClaims + fillerPunches + emptyFrames + idiomMisuses + translationese + translationeseSoft + misspellings.keys +
            frequencyWords.filter { word -> word.all { character -> character in '가'..'힣' } } + listOf(labelSuffix)
        ).toSet()

    /** 판정 한 줄 [text]에 쓴 닳은 밈([verdictBannedMarks]). 표기 흔들림('티원')도 맞춰 본다. 없으면 null이다. */
    fun verdictBannedIn(text: String): String? {
        val bare = normalized(TextProblems.QUOTE.replace(text, SPACE))
        return verdictBannedMarks.firstOrNull { mark -> normalized(mark) in bare }
    }

    /** 마지막 한 줄 [text]에 쓴 판결 끝말 가족([verdictTails]). 없으면 null이다. */
    fun verdictTailIn(text: String): String? = verdictTails.firstOrNull { tail -> tail in text }

    /** 시드 [seed]로 정한 이 덱의 밈 틀 힌트. 힌트 목록이 비면 null이다. */
    /**
     * 덱마다 정해 줄 요즘 밈 틀 후보: 지금 도는 틀([FrameHint.isCurrent], Tier A·B)을 시드 [seed] 자리부터 돌린 순서. 같은 틀이 덱마다 같은 자리에 몰리지 않게 한다.
     * 어느 자리에 몇 개를 줄지는 [RoastAngles]가 정한다.
     */
    fun currentFramesFor(seed: Int): List<FrameHint> {
        val current = frameHints.filter(FrameHint::isCurrent)
        if (current.isEmpty()) return current
        val start = Math.floorMod(seed, current.size)
        return current.drop(start) + current.take(start)
    }

    /**
     * [text]의 부인 꼬리표('감동받은 건 아님', '좋아서 그런 건 아니었음', '감동한 것은 아님')가 든 박자에 본인 마음 낱말([denialFeelings])이 있으면 그 낱말과 꼬리표.
     * 마음 낱말은 꼬리표 바로 앞이 아니어도 그 박자 어디든 본다. 산타나 보는 사람의 태도를 부인한 박자('산타가 감동한 건 아님')는 빼고 본다. 없으면 null이다.
     */
    fun deniedFeelingIn(text: String): String? = TextProblems.beatsOf(text, this).asSequence()
        .filterNot { beat -> OBSERVERS.any(beat::contains) }
        .filter { beat -> DENIAL.containsMatchIn(beat) }
        .firstNotNullOfOrNull { beat -> denialFeelings.firstOrNull(beat::contains)?.let { feeling -> "$feeling, ${DENIAL.find(beat)?.value}" } }

    /** [text]에 부인 꼬리표('~한 건 아님', '~ 건 아님')가 있는지. 덱에 두 번 넘게 쓰면 벌점이다. */
    fun hasDenialTag(text: String): Boolean = DENIAL.containsMatchIn(text)

    /** [text]에 마음이 드러난 표지([affectMarks])가 있는지. */
    fun hasAffect(text: String): Boolean = affectMarks.any(text::contains)

    /** [text]에 처음 나온 부정 판단 꼴([negativeJudgements]). 없으면 null이다. */
    fun negativeJudgementIn(text: String): String? = negatives.find(TextProblems.QUOTE.replace(text, SPACE))?.value

    /** [text]가 부정 판단 꼴([negativeJudgements])을 품었는지. 고른 말풍선과 앞뒤 창에 같은 꼴이 있으면 근거가 있는 것이다. */
    fun hasNegativeJudgement(text: String): Boolean = negatives.containsMatchIn(text)

    /** [text]가 밋밋한 인사말([blandGreetings])을 품었는지. */
    fun isBlandGreeting(text: String): Boolean = blandGreetings.any(text::contains)


    /** 입버릇 표기 [display]가 버릇 칩으로 쓰지 않는 기능어([habitStopwords])인지. */
    fun isHabitStopword(display: String): Boolean = display.trim().trimEnd('?', '~', '.') in habitStopwords

    /** [slang]을 끼운 규칙. 앱이 뜰 때 rules.json과 slang.json을 합친다. */
    fun withSlang(slang: RoastSlang): RoastRules = copy(slang = slang)

    /** 허용 유행어를 [RoastSlang.maxPerField]개보다 많이 썼으면 쓴 유행어들, 아니면 null이다. 따옴표로 든 본인 입버릇('스불재')은 세지 않는다. */
    fun slangOverflowIn(text: String): String? {
        val found = slangStems.findAll(normalized(TextProblems.QUOTE.replace(text, ""))).toList()
        return if (found.size > slang.maxPerField) found.joinToString(", ") { match -> match.value } else null
    }

    /** 처음 나온 금지어(대화 상대를 사람으로 가리키는 말, 지어낸 추억, 재심, 금지 유행어). 따옴표로 든 본인 말은 보지 않는다. 없으면 null이다. */
    fun bannedIn(text: String): String? = banned.find(TextProblems.QUOTE.replace(text, SPACE))?.value

    /** [word]가 금지 유행어(slang.json banned)인지. 본인이 대화에서 실제로 쓴 유행어는 작가가 짚어도 막지 않을 때 가린다. */
    fun isSlangBan(word: String): Boolean = slangBans.matches(word) && !coreBans.matches(word)

    /**
     * 따옴표 인용 밖에 처음 나온 지어낸 유행어([RoastSlang.invented], [RoastSlang.inventedPatterns]). 허용 유행어 줄기는 빼고 본다.
     * '따뜻한 말에 산타도 라우럴.'처럼 slang 목록 밖 밈 낱말이 덱에 새지 않게 한다. 실제로 쓰는 외래어([RoastSlang.inventedExceptions])는 빼고 본다. 없으면 null이다.
     */
    fun inventedIn(text: String): String? = invented.findAll(slangStems.replace(TextProblems.QUOTE.replace(text, ""), SPACE))
        .map { match -> match.value }.firstOrNull { word -> word !in slang.inventedExceptions }

    /** 판정과 어긋난 말. 석탄인데 선물을 받는다거나, 선물인데 석탄이라는 말이다. 없으면 null이다. */
    fun wrongDirectionIn(text: String, passed: Boolean): String? = (if (passed) giftWrong else coalWrong).find(text)?.value

    /** 처음 나온 금지 말투(옛말투 어미, 훈화 낱말, 유행어, 이모지, 느낌표, ㅋㅋ). 허용한 밈 틀([toneExemptPatterns]) 안은 보지 않는다. 없으면 null이다. */
    fun toneIn(text: String): String? = tone.find(toneExempt.replace(text, SPACE))?.value

    /** 칭호에 처음 나온 칭호 금지어([titleBannedWords]). 없으면 null이다. */
    fun titleBannedIn(text: String): String? = titleBanned.find(text)?.value

    /** 칭호 [text] 끝의 곳·추상 명사([titlePlaceEndings]). 띄어쓰기는 무시한다. 없으면 null이다. */
    fun titlePlaceIn(text: String): String? = titlePlaceEndings.firstOrNull { ending -> text.replace(WHITESPACE, "").endsWith(ending) }

    /** 라벨 [text]에 함께 든 비슷한 말 짝([labelSynonyms]). '재촉·독촉'처럼 가운뎃점으로 이어 돌려준다. 없으면 null이다. */
    fun synonymPairIn(text: String): String? =
        labelSynonyms.firstOrNull { pair -> pair.size == SYNONYM_PAIR && pair.all { word -> word in text } }?.joinToString(MIDDLE_DOT)

    /** 입버릇 표기 [display]가 깎인 말 칩으로 쓰지 않는 채움말([cutFillerWords])인지. */
    fun isCutFiller(display: String): Boolean = display.trim() in cutFillerWords

    /** 칭호 [text] 끝의 금지 끝말([titleBannedEndings]). 없으면 null이다. */
    fun titleEndingIn(text: String): String? = titleBannedEndings.firstOrNull { ending -> text.trim().endsWith(ending) }

    /** 따옴표 인용 밖에 처음 나온 컷에 바짝 붙었다는 말([nearMissWords]). 없으면 null이다. */
    fun nearMissWordIn(text: String): String? = nearMisses.find(TextProblems.QUOTE.replace(text, ""))?.value

    /** 따옴표 인용 밖에 처음 나온 인격 단정어([personalityWords]). 없으면 null이다. */
    fun personalityIn(text: String): String? = personalities.find(TextProblems.QUOTE.replace(text, ""))?.value

    /** 띄어쓰기를 무시하고 처음 나온 예시 상투 문구([stockPhrases]). 없으면 null이다. */
    fun stockPhraseIn(text: String): String? =
        stockPhrases.firstOrNull { phrase -> phrase.replace(SPACE, "") in text.replace(SPACE, "") }

    /**
     * 근거 카드 라벨의 모양 문제. 따옴표를 쓰면('했어?'생존상) 상 이름이 아니라 인용이고, 상 앞이 꾸밈말로 끝나면(따뜻한 상) 행동 이름이 없다.
     * 라벨은 {행동 명사}{상} 꼴이어야 한다. 문제가 없으면 null이다.
     */
    fun labelShapeProblemIn(text: String): String? {
        val stem = text.replace(WHITESPACE, "").removeSuffix(labelSuffix)
        return when {
            LABEL_QUOTES.containsMatchIn(text) -> "라벨에 따옴표를 쓰지 않는다(행동 이름 + 상으로 쓴다)"
            ADNOMINAL_STEM.containsMatchIn(stem) -> "라벨이 꾸밈말로 끝난다(따뜻한 상이 아니라 행동 이름 + 상으로 쓴다)"
            else -> null
        }
    }

    /** 처음 나온 칭찬 뒤집기 말([flipWords]). 없으면 null이다. */
    fun flipIn(text: String): String? = flips.find(text)?.value

    /** [text]에 나온 시간대·요일 낱말([timeWords]). 따옴표 인용 안은 보지 않는다. */
    fun timeWordsIn(text: String): List<String> = times.findAll(TextProblems.QUOTE.replace(text, "")).map { match -> match.value }.distinct().toList()

    /**
     * [text]가 끝에 단 틀 끝말([templateTails]). 끝 마침표·공백은 떼고 보고, 표기 흔들림('티원', '엄...')은 맞춰 본다. 없으면 null이다.
     */
    fun templateTailIn(text: String): String? {
        val bare = TRAILING_PERIOD.replace(normalized(text.trim()), "")
        return templateTails.firstOrNull { tail -> bare.endsWith(TRAILING_PERIOD.replace(tail, "")) }
    }

    /** [text]에 든 어색한 말 짝([badCollocations])의 '틀린 꼴 → 바른 꼴'. 없으면 null이다. */
    fun badCollocationIn(text: String): String? {
        val bare = TextProblems.QUOTE.replace(text, SPACE)
        return badCollocations.entries.firstOrNull { (wrong, _) -> wrong in bare }?.let { (wrong, right) -> "$wrong → $right" }
    }

    /** 따옴표 인용 밖에 처음 나온 자주 그랬다는 말([frequencyWords]). 없으면 null이다. */
    fun frequencyWordIn(text: String): String? = frequencies.find(TextProblems.QUOTE.replace(text, ""))?.value

    /**
     * 박자 [beat]가 '입버릇 + 연발함' 꼴(끝 낱말이 [lazyBeatEndings]이고 낱말이 [MAX_LAZY_WORDS]개 이하이며 칩 버릇 낱말 [habits] 가운데 하나를 품는다)이면 그 끝 낱말.
     * 끝 부호는 떼고 본다. 아니면 null이다. '고마워를 매번 덧붙임.'은 걸리고, '새벽에 프레임 고치자고 먼저 외침.'이나 '회식 가자고 외침.'은 걸리지 않는다.
     */
    fun lazyBeatEndingIn(beat: String, habits: List<String>): String? {
        val core = TRAILING_MARKS.replace(beat.trim(), "")
        if (core.split(WHITESPACE).size > MAX_LAZY_WORDS || habits.none { habit -> habit.isNotBlank() && habit in core }) return null
        val last = core.substringAfterLast(SPACE)
        return lazyBeatEndings.firstOrNull { ending -> last == ending || (last.length > ending.length && last.endsWith(ending) && ending.length >= MIN_LAZY_SUFFIX) }
    }

    /**
     * 박자 [beat]를 맺은 칭찬 평가 끝말([evaluativeClosers]). 끝 부호를 떼고 끝이 그 말과 같을 때만 본다('솜씨가 대단함.'). 평가로 닫지 않은 박자는 null이다.
     * '속도만 빠름', '핑계 하나는 완벽함'처럼 범위를 좁히는 말([LIMITING])이 들거나 유행어·밈 틀이 든 박자는 비꼬는 놀림이라 보지 않는다.
     */
    fun evaluativeCloserIn(beat: String): String? {
        val core = TRAILING_MARKS.replace(TextProblems.QUOTE.replace(beat.trim(), ""), "")
        if (LIMITING.containsMatchIn(core) || slangCountIn(core) > 0) return null
        return evaluativeClosers.firstOrNull { closer -> core.endsWith(closer) }
    }

    /**
     * 박자 [beat]에서 칭찬하는 낱말([praiseWords]). 따옴표 인용은 보지 않고, 범위를 좁히는 비꼼([LIMITING], '핑계 하나는 완벽함')이나 유행어·밈 틀('~한 건 아님')이 든 박자는 놀림이라 null이다.
     * 근거 카드 둘째 박자가 칭찬으로 끝나는지 볼 때 쓴다([EvidenceDraft]).
     */
    fun sincerePraiseIn(beat: String): String? {
        val core = TextProblems.QUOTE.replace(beat.trim(), "")
        if (LIMITING.containsMatchIn(core) || slangCountIn(core) > 0) return null
        return praises.find(core)?.value
    }

    /**
     * 근거 한 줄 [line]의 펀치(마지막 박자)가 칭찬 평가 낱말([praiseWords])로 칭찬만 하는지. 허용 유행어·밈 틀이 든 박자('← 이 부분 진짜 감동')는 놀림 틀이라 칭찬으로 치지 않는다.
     */
    fun praisesIn(line: String): Boolean {
        val punch = TextProblems.beatsOf(line, this).lastOrNull() ?: return false
        return slangCountIn(punch) == 0 && praiseIn(punch) != null
    }

    /** 따옴표 인용 밖에 처음 나온 칭찬 평가 낱말([praiseWords]). 없으면 null이다. */
    fun praiseIn(text: String): String? = praises.find(TextProblems.QUOTE.replace(text, ""))?.value

    /** 따옴표 인용과 허용 밈 틀('이것은 내가') 밖에 처음 나온 본인 말투 표지([firstPersonPatterns]: 끝의 고마워, '~줘서 고마', 내가·나는). 없으면 null이다. */
    fun firstPersonIn(text: String): String? = firstPersons.find(slangStems.replace(TextProblems.QUOTE.replace(text, ""), SPACE))?.value?.trim()

    /** 따옴표 인용 밖에 처음 나온 순위 자랑 말([rankClaimWords]). 없으면 null이다. */
    fun rankClaimIn(text: String): String? = rankClaims.find(TextProblems.QUOTE.replace(text, ""))?.value

    /** 따옴표 인용 밖에 처음 나온 외모·성별 단정어([appearanceWords]). 없으면 null이다. */
    fun appearanceWordIn(text: String): String? = appearances.find(TextProblems.QUOTE.replace(text, ""))?.value

    /** 따옴표 인용 밖에 처음 나온 지어낸 합성어 꼴([inventedCompounds]). 없으면 null이다. */
    fun inventedCompoundIn(text: String): String? = compounds.find(TextProblems.QUOTE.replace(text, ""))?.value

    /** 따옴표 인용 밖에 처음 나온 단톡방을 가리키는 말([groupWords]). 없으면 null이다. */
    fun groupWordIn(text: String): String? = groups.find(TextProblems.QUOTE.replace(text, ""))?.value?.trim()

    /** 박자 [beat]가 방 낱말([roomSubjects])을 주어로 여는지. '방 공기 말랑해짐', '단톡이 조용해짐'. */
    fun opensWithRoom(beat: String): Boolean = roomSubjects.isNotEmpty() && roomOpening.containsMatchIn(beat.trim())

    /** [text]에 든 덱 되풀이 금지 줄기([repeatStems]). */
    fun repeatStemsIn(text: String): Set<String> = repeatStems.filter { stem -> stem in text }.toSet()

    /**
     * 근거 카드 라벨이 상 이름 꼴인지. [MIN_AWARD_LABEL]자 이상이고 [labelSuffix]로 끝나야 한다.
     * 마지막 낱말이 일상·영상처럼 상으로 끝나는 흔한 낱말([COMMON_SANG_WORDS])이면 상 이름이 아니다.
     * 낱말 안에서 끝 두 글자만 견주지는 않는다(산타인정상은 정상이 아니다).
     */
    fun isAwardLabel(text: String): Boolean {
        val label = text.trim()
        return label.codePointCount(0, label.length) >= MIN_AWARD_LABEL && label.endsWith(labelSuffix) &&
            label.split(WHITESPACE).last() !in COMMON_SANG_WORDS
    }

    /**
     * 결론 마지막 한 줄 [text]가 밈 펀치인지. 따옴표 인용 밖에 허용 유행어([RoastSlang.allowed])나 구간 펀치 틀 표지([RoastSlang.punchMarkers])가 하나 이상 있어야 한다.
     * 본인 입버릇을 따옴표로 든 것('딸깍')은 작가 펀치가 아니라 세지 않는다.
     * 조언·설명·덕담으로 끝나는 밋밋한 한 줄("'빨리'를 적게 써라.")을 막는다.
     */
    fun isPunch(text: String): Boolean = punchMarksIn(text).isNotEmpty()

    /**
     * [text]에 쓴 펀치 표지: 허용 유행어 줄기와 구간 펀치 틀 표지([RoastSlang.punchMarkers]). 유행어 세기처럼 따옴표로 든 본인 말('딸깍')은 보지 않는다.
     * 펀치 틀([PunchTemplate.marker])을 가려내고, 판정 한 줄과 마지막 한 줄이 같은 틀·같은 유행어를 되풀이하는지 볼 때 쓴다.
     */
    fun punchMarksIn(text: String): Set<String> {
        val bare = normalized(TextProblems.QUOTE.replace(text, ""))
        val slangs = slangStems.findAll(bare).toList()
        val markers = punchMarkers.findAll(bare).filter { marker -> isStandaloneMarker(marker, slangs, bare) }
        return (slangs.asSequence() + markers).map { match -> match.value }.toSet()
    }

    /**
     * 구간 펀치 틀 표지 [marker]가 혼자 선 표지인지. 허용 유행어 안에 든 표지('줴줴이야~'의 '야~')는 그 유행어로만 센다.
     * 물결표로 끝나는 표지('야~')는 문장 끝에 올 때만 센다('너야~ 근데'처럼 가운데 든 것은 틀이 아니다).
     */
    private fun isStandaloneMarker(marker: MatchResult, slangs: List<MatchResult>, text: String): Boolean {
        val insideSlang = slangs.any { slang -> marker.range.first <= slang.range.last && slang.range.first <= marker.range.last }
        val atEnd = !marker.value.endsWith(TILDE) || SENTENCE_TAIL.matches(text.substring(marker.range.last + 1))
        return !insideSlang && atEnd
    }

    /**
     * 유행어 표기 흔들림을 맞춘 글. 마침표 셋('엄...')은 말줄임표('엄…')로, 물결표를 빼거나 다른 물결표로 쓴 '티원'·'티～원'은 '티~원'으로,
     * 받침 있는 칭호 뒤의 '은 너야'는 '는 너야' 틀 표지로 본다. 세기·펀치 검사에만 쓰고 저장 문장은 바꾸지 않는다.
     */
    private fun normalized(text: String): String =
        YOU_ARE_AFTER_FINAL.replace(TEE_WON.replace(THREE_DOTS.replace(text, ELLIPSIS), TEE_WON_CANONICAL), YOU_ARE_CANONICAL)

    /**
     * [text]에 쓴 허용 유행어·밈 틀의 줄기([SlangWord.stem]). 틀 정규식으로 맞춘 꼴('웃은 건 아님', '감동한 건 아님')도 같은 줄기로 돌려주고, 긴 줄기에 든 짧은 줄기('개야르'의 '야르')는 뺀다.
     * 따옴표로 든 본인 말은 보지 않는다. 한 덱에서 같은 틀을 두 번 쓰는지 볼 때 쓴다.
     */
    fun slangStemsIn(text: String): Set<String> {
        val bare = normalized(TextProblems.QUOTE.replace(text, ""))
        val found = slangMatchers.filter { (_, matcher) -> matcher.containsMatchIn(bare) }.map { (stem, _) -> stem }
        return found.filterNot { stem -> found.any { other -> other != stem && stem in other } }.toSet()
    }

    /** 덱에 정해 줄 마지막 한 줄 꼴([finalShapes]). [finalShapesFor]의 첫 꼴이다. 꼴이 없으면 null이다. */
    fun finalShapeFor(seed: Int): FinalShape? = finalShapesFor(seed).firstOrNull()

    /**
     * 시드 [seed]로 정한 꼴부터 돌린 마지막 한 줄 꼴 전부. 시드를 곱셈으로 섞어(밈 틀 순서 [currentFramesFor]와 따로 돌게) 시작 꼴을 고르고,
     * 서버 대체 마지막 한 줄은 정해 준 꼴을 채울 수 없으면 다음 꼴을 차례로 써 본다.
     */
    fun finalShapesFor(seed: Int): List<FinalShape> {
        if (finalShapes.isEmpty()) return finalShapes
        val mixed = (seed * SHAPE_MULTIPLIER) xor (seed ushr SHAPE_SHIFT)
        val start = Math.floorMod(mixed, finalShapes.size)
        return finalShapes.drop(start) + finalShapes.take(start)
    }

    /** [text]가 끝에 쓴 닳은 결론 끝말([finalBannedEndings]). 끝 문장 부호와 띄어쓰기는 떼고 본다. 없으면 null이다. */
    fun bannedFinalEndingIn(text: String): String? {
        val bare = TRAILING_MARKS.replace(text.trim(), "")
        return finalBannedEndings.firstOrNull(bare::endsWith)
    }

    /** [text]에 쓴 침묵 말([silenceWords]). 따옴표 인용은 보지 않는다. 없으면 null이다. */
    fun silenceWordIn(text: String): String? = TextProblems.QUOTE.replace(text, "").let { bare -> silenceWords.firstOrNull(bare::contains) }

    /** [text]에 쓴 순서 단정 표지([orderClaims], 20판). 따옴표로 든 본인 말은 보지 않는다. 없으면 null이다. */
    fun orderClaimIn(text: String): String? = TextProblems.QUOTE.replace(text, "").let { bare -> orderClaims.firstOrNull(bare::contains) }

    /** 장면 글 [scene](고른 말풍선과 앞뒤 본인 메시지)이 순서를 말했는지([ORDER_SUPPORT]: 낱말째 전에, 먼저, 자마자). 말했으면 순서 단정을 받는다. */
    fun saysOrder(scene: List<String>): Boolean = scene.any(ORDER_SUPPORT::containsMatchIn)

    /** [noun]이 털어놓음 낱말([revealNouns])로 시작하는지('실토까지'의 실토). */
    fun isRevealNoun(noun: String): Boolean = revealNouns.any(noun::startsWith)

    /** [text]에 쓴 채움말 펀치([fillerPunches], 20판). 따옴표로 든 본인 말은 보지 않는다. 없으면 null이다. */
    fun fillerPunchIn(text: String): String? = TextProblems.QUOTE.replace(text, "").let { bare -> fillerPunches.firstOrNull(bare::contains) }

    /** [text]에 쓴 빈 틀([emptyFrames], 23판). 따옴표로 든 본인 말은 보지 않는다. 없으면 null이다. */
    fun emptyFrameIn(text: String): String? = TextProblems.QUOTE.replace(text, "").let { bare -> emptyFrames.firstOrNull(bare::contains) }

    /** [text]에 뜻과 다르게 쓰기 쉬운 관용구([idiomMisuses], 23판). 따옴표로 든 본인 말은 보지 않는다. 없으면 null이다. */
    fun idiomMisuseIn(text: String): String? = TextProblems.QUOTE.replace(text, "").let { bare -> idiomMisuses.firstOrNull(bare::contains) }

    /** 메시지 본문 [text]에 든 헷갈리는 짧은 말의 풀이([glosses], 21판). 풀이는 찾은 말의 뜻만 담아 본문이 새지 않는다. 없으면 빈 목록이다. */
    fun glossesIn(text: String): List<String> = glosses.mapNotNull { gloss -> gloss.noteFor(text.trim()) }.distinct()

    /** [text]에 쓴 번역투 표지([translationese], 21판). 따옴표로 든 본인 말은 보지 않는다. 없으면 null이다. */
    fun translationeseIn(text: String): String? = TextProblems.QUOTE.replace(text, "").let { bare -> translationese.firstOrNull(bare::contains) }

    /** [text]에 쓴 번역투 낌새([translationeseSoft], 21판, 벌점). 따옴표로 든 본인 말은 보지 않는다. 없으면 null이다. */
    fun translationeseSoftIn(text: String): String? = TextProblems.QUOTE.replace(text, "").let { bare -> translationeseSoft.firstOrNull(bare::contains) }

    /**
     * [text]에 쓴 틀린 활용 꼴과 바른 꼴(`낫았→나았`, 21판). 따옴표로 든 본인 말은 보지 않는다. '음'으로 끝나는 꼴('깔음')은 뒤에 한글이 바로 붙지 않을 때만 본다
     * ('팔음식' 같은 낱말 조각을 잡지 않게 한다). 없으면 null이다.
     */
    fun misspellingIn(text: String): String? {
        val bare = TextProblems.QUOTE.replace(text, "")
        return misspellingPatterns.firstOrNull { (_, pattern) -> pattern.containsMatchIn(bare) }?.let { (wrong, _) -> "$wrong→${misspellings.getValue(wrong)}" }
    }

    private val misspellingPatterns: List<Pair<String, Regex>> by lazy {
        misspellings.keys.map { wrong ->
            val start = if (wrong in misspellingWordStarts) NOT_HANGUL_BEFORE else ""
            wrong to Regex(start + Regex.escape(wrong) + if (wrong.endsWith(NOUN_ENDING)) NOT_HANGUL_AFTER else "")
        }
    }

    /** 따옴표 인용 밖에 처음 나온 1인칭 시점 꼴([narratorPatterns], 20판). 없으면 null이다. */
    fun narratorIn(text: String): String? = narrators.find(TextProblems.QUOTE.replace(text, ""))?.value?.trim()

    /** [text]에 쓴 벌주는 말([punitiveWords], 19판). 따옴표로 든 본인 말은 보지 않는다. 없으면 null이다. */
    fun punitiveIn(text: String): String? = TextProblems.QUOTE.replace(text, "").let { bare -> punitiveWords.firstOrNull(bare::contains) }

    /** [text]에 쓴 은퇴한 밈 틀 표지([retiredFrames], 19판). 따옴표로 든 본인 말은 보지 않는다. 없으면 null이다. */
    fun retiredFrameIn(text: String): String? = TextProblems.QUOTE.replace(text, "").let { bare -> retiredFrames.firstOrNull(bare::contains) }

    /** [text]에 쓴 덱마다 되풀이된 틀([staleFrames], 22판, 벌점). 따옴표로 든 본인 말은 보지 않는다. 없으면 null이다. */
    fun staleFrameIn(text: String): String? = TextProblems.QUOTE.replace(text, "").let { bare -> staleFrames.firstOrNull(bare::contains) }

    /** 박자 [beat]가 다른 사람의 말·일을 받은 말로 쓰는지([receptionMarks], 22판). 따옴표 인용 안도 본다('아니'라는 답). */
    fun receives(beat: String): Boolean = receptionMarks.any(beat::contains)

    /**
     * 박자 [beat]가 무엇을 먼저 꺼냈다는 행동 말([actVerbs])을 쓰고, 그 말을 빼고도 받은 말 표지([receives])가 없는지(23판). '가평 제안을 바로 던져 버림'은
     * '제안'이 받은 말 표지이기도 해 [receives]만으로는 남의 제안을 본인 일로 쓴 것을 못 가른다. '가자는 제안을 받음'은 '자는'·'받음'이 남아 받은 말이다.
     */
    fun actsFirst(beat: String): Boolean = actVerbs.any(beat::contains) && !receives(actVerbs.fold(beat) { rest, verb -> rest.replace(verb, SPACE) })

    /**
     * 펀치 박자 [punch]가 일만 이어 말하는지(22판): 여는 말([narrationOpeners])로 열거나 마지막 낱말이 서술 끝말([narrationEndings])이다.
     * 16차 심사 '뒤이어 예약까지 일찌감치 마침', '플러스 등급이 아니라는 답이 돌아옴'. 뒤집는지는 [twistIn]이 따로 본다.
     */
    fun narrates(punch: String): Boolean {
        val bare = TRAILING_MARKS.replace(TextProblems.QUOTE.replace(punch, " ").trim(), "")
        val last = bare.substringAfterLast(SPACE)
        return narrationOpeners.any(bare::startsWith) || narrationEndings.any { ending -> last == ending || (ending.length > 1 && last.endsWith(ending)) }
    }

    /** 펀치 박자 [punch]의 뒤집는 표지([twistMarks], 22판). 따옴표로 든 본인 말은 보지 않는다. 없으면 null이다. */
    fun twistIn(punch: String): String? = TextProblems.QUOTE.replace(punch, " ").let { bare -> twistMarks.firstOrNull(bare::contains) }

    /**
     * [text]의 문장 가운데 음슴체가 아닌 끝([nonEumseumEndings], 22판)으로 맺은 첫 끝말. 문장 끝 부호·따옴표를 떼고 보며, 따옴표 인용이나 허용 유행어([RoastSlang.allowed], '줴줴이야'),
     * 구간 펀치 틀 표지([RoastSlang.punchMarkers], '올해 너는 ○○이야~'의 '야~')로 끝난 문장은 보지 않는다(서버 구간 펀치 틀과 대체 문장이 쓰는 꼴이다).
     * 16차 심사에서 '바지 걸린 손님이야~'가 음슴체 덱에서 튀었다. 없으면 null이다.
     */
    fun nonEumseumEndingIn(text: String): String? {
        val pattern = nonEumseum ?: return null
        return SENTENCE_END.split(text).asSequence()
            .map(String::trim)
            .filterNot(QUOTED_END::containsMatchIn)
            .filterNot { sentence -> slang.punchMarkers.any(sentence::endsWith) }
            .map { sentence -> TRAILING_MARKS.replace(sentence, "") }
            .filter { sentence -> sentence.isNotEmpty() && slangTails.none(sentence::endsWith) }
            .mapNotNull { sentence -> pattern.find(sentence)?.value }
            .firstOrNull()
    }

    /** [text]에 쓴 둘 사이 순위 말([pairRankPatterns]). 따옴표 인용은 보지 않는다. 없으면 null이다. */
    fun pairRankIn(text: String): String? = pairRanks.find(TextProblems.QUOTE.replace(text, ""))?.value

    private val pairRanks: Regex by lazy { Regex(alternationOfPatterns(pairRankPatterns.ifEmpty { listOf(NEVER) })) }

    /** [stem]이 덱마다 정해 주는 밈 틀([frameHints])의 줄기인지. 밈 틀은 덱에 한 번만 쓴다(13차부터 두 번째는 떨어진다). */
    fun isFrameStem(stem: String): Boolean = slang.allowed.toList().any { word -> word.stem == stem && frameHints.any { hint -> hint.frame == word.word } }

    /**
     * [text]가 지금 프롬프트 예문([currentExamples])·밈 틀 예문(유행어 예문)과 [EXAMPLE_OVERLAP]자 이어서 같은 첫 구간(13차). 12차 실측이 라우럴 예문을 거의 그대로 옮겼다.
     * 옛 판 예시([promptExamples])는 글자 그대로 옮길 때만 막는다.
     * 견주기 전에 양쪽에서 따옴표 인용과 밈 틀 표기 조각을 빼고 한글만 남긴다(틀 자체는 써도 된다). 그 구간이 이 사람 대화에 있으면([exempt]) 베낀 것이 아니다. 없으면 null이다.
     */
    fun exampleOverlapIn(text: String, exempt: (String) -> Boolean): String? {
        val bare = exampleBare(text)
        if (bare.length < EXAMPLE_OVERLAP) return null
        return bare.windowed(EXAMPLE_OVERLAP).firstOrNull { run -> exampleBares.any { example -> run in example } && !exempt(run) }
    }

    /** 예시 문장을 [exampleBare]로 만든 것. */
    private val exampleBares: List<String> by lazy { (currentExamples + slang.allowed.examples()).map(::exampleBare).filter { bare -> bare.length >= EXAMPLE_OVERLAP } }

    /** 밈 틀 표기 조각('여기서 난?', '해 버려'의 버려 등 물결표로 나눈 두 글자 이상 조각). */
    private val framePieces: List<String> by lazy {
        slang.allowed.toList().flatMap { word -> word.word.split(TILDE) }.map(String::trim).filter { piece -> piece.length >= MIN_FRAME_PIECE }.sortedByDescending(String::length)
    }

    private fun exampleBare(text: String): String =
        NOT_HANGUL_SYLLABLE.replace(framePieces.fold(TextProblems.QUOTE.replace(text, SPACE)) { rest, piece -> rest.replace(piece, SPACE) }, "")

    /** [first]와 [second]가 함께 쓴 펀치 표지(같은 유행어나 같은 펀치 틀). 없으면 null이다. */
    fun punchClashIn(first: String, second: String): String? = punchFramesIn(first).intersect(punchFramesIn(second)).firstOrNull()

    /**
     * [text]에 쓴 펀치 표지의 정체: 허용 유행어·밈 틀은 그 줄기([SlangWord.stem]), 구간 펀치 틀 표지는 표지 글자다. 정규식 틀은 맞춘 글자가 달라도
     * ('웃은 건 아님', '감동한 건 아님') 같은 틀로 본다. 판정 한 줄과 마지막 한 줄이 같은 펀치를 되풀이하는지 볼 때 쓴다.
     */
    private fun punchFramesIn(text: String): Set<String> = punchMarksIn(text).map { mark ->
        slangMatchers.firstOrNull { (_, matcher) -> matcher.matches(mark) }?.first ?: mark
    }.toSet()

    /**
     * [text]에 쓴 허용 유행어 수. 덱 전체 상한([RoastSlang.maxPerDeck])을 셀 때 쓴다.
     * 따옴표로 든 본인 입버릇('스불재')은 작가 말투가 아니라 본인이 친 말이라 세지 않는다.
     */
    fun slangCountIn(text: String): Int = slangStems.findAll(normalized(TextProblems.QUOTE.replace(text, ""))).count()

    /** 영문 낱말이 있는지. 허용 유행어 안의 알파벳은 보지 않는다. */
    fun hasLatin(text: String): Boolean = LATIN.containsMatchIn(slangStems.replace(text, ""))

    /**
     * [phraseKey] 입버릇의 표기 [display]를 작가에게 인용 후보로 넘겨도 되는지. 입버릇 칩 후보도 이 기준으로 고른다.
     * 금지어나 셈말을 품은 입버릇(킹받네, 몇 시 등)은 칩·대체 문구에도 싣지 않는다. 9차에 낡은 유행어로 옮긴 말([RoastSlang.dated]: 억까 등)을 품은
     * 입버릇만은 따옴표 인용이 금지 검사에서 빠지므로 그 사람의 대표 입버릇 칩으로 남긴다.
     */
    fun isQuotable(phraseKey: String, display: String): Boolean =
        phraseKey !in unquotablePhrases && display.codePointCount(0, display.length) <= quotableMaxLength &&
            !hasLatin(display) && !DIGITS.containsMatchIn(display) && quotableBans.find(display) == null && numberIn(display) == null

    /**
     * 낱말 하나를 가린다. 이름 줄기를 모을 [names]가 없으면(출력 검사) 호칭 없이 부른 이름은 보지 않는다.
     *
     * 가림 규칙(리캡 인용 가림 수정): 사람 이름은 다음만 가린다. 아무 낱말이나 가리지 않는다(욕설도 인용에서 가리지 않는다).
     * - 호칭이 붙은 낱말('현규형', '민지님', '지은언니')은 떼어 낸 줄기가 이름 줄기 검사([NameStems.accepts]: 두세 글자 한글, 세 글자면 흔한 성으로 시작, 흔한 말 [nameExceptions]이 아님)를
     *   통과할 때만 이름으로 본다. 호칭만 홀로 쓴 말('형 뭐함', '언니')과 호칭 글자로 끝나는 흔한 말([suffixExceptions]: '…아님', '아저씨', '정사각형')은 그대로 둔다.
     *   예전에는 '[가-힣]{2,}' + 형·님·씨를 통째로 이름으로 봐 '픽스된거아님'이 인용에서 '○○'로 가려졌다.
     * - 실제 참여자 표시 이름([ParticipantNames])은 이 규칙과 따로 모든 줄에서 가린다([quotePattern]).
     * - 사는 곳 이름(단지 접미사 '…아파트')은 따로 가린다.
     */
    private fun maskToken(token: String, masked: MutableList<String>, names: MutableList<String>?): String {
        if (exceptions.matches(token)) return token
        val residence = residences.matchEntire(token)
        val honorific = if (residence == null) honorificOf(token) else null
        val match = residence ?: honorific
        if (match != null) {
            masked += match.groupValues[CORE]
            honorific?.groupValues?.get(STEM)?.let { stem -> names?.add(stem) }
            return (if (residence != null) RESIDENCE_LABEL else NAME_LABEL) + match.groupValues[PARTICLE]
        }
        if (names == null) return token
        val (stem, suffix) = nameStems.split(token) ?: return token
        if (nameStems.spreads(suffix)) {
            masked += stem
            names += stem
        }
        return NAME_LABEL + suffix
    }

    /** [token]이 이름 줄기([NameStems.accepts]) + 호칭(+조사)이면 그 맞춤, 아니면 null이다. 긴 호칭('형님')을 먼저 본다. */
    private fun honorificOf(token: String): MatchResult? =
        listOfNotNull(honorifics.matchEntire(token), shortHonorifics.matchEntire(token)).firstOrNull { match -> nameStems.accepts(match.groupValues[STEM]) }

    private fun tokenRegex(stem: String, suffixes: List<String>): Regex =
        Regex("(($stem)(?:${alternation(suffixes)}))((?:$particleGroup)?)")

    companion object {
        /**
         * 시간대 낱말과 글자가 같은 형용사 줄기 뒤에 오는 어미 글자(20판). '낮다', '낮아', '낮게', '낮은', '낮음', '낮고'의 낮은 시간대가 아니다('낮에', '낮 12시'는 본다).
         * 14차 실측 '등급이 생각보다 낮다는 소식'이 칩이 말하지 않는 시간대로 떨어졌다.
         */
        private val ADJECTIVE_HOMONYM_TAILS = mapOf("낮" to "다아았게춰추은음고지네으")

        /**
         * 장면이 순서를 말했다고 보는 표지(20판). 이 표지가 고른 말풍선이나 앞뒤 본인 메시지에 있으면 근거 한 줄의 순서 단정([orderClaims])을 받는다.
         * '전에'는 낱말째일 때만 본다(오전에·예전에·이전에는 순서 말이 아니다).
         */
        private val ORDER_SUPPORT = Regex("(?<![가-힣])전에|먼저|자마자")

        /** 부인 꼬리표 꼴: '건 아님', '게 아님', '것은 아님', '건 아니었음'. */
        private val DENIAL = Regex("(?:건|게|것은|거는)\\s*아니(?:었|었음|었다|다|야|에요)?|(?:건|게|것은|거는)\\s*아님")

        /** 부인 꼬리표가 이 사람 마음이 아니라 보는 사람의 태도를 부인할 때 쓰는 주어. */
        private val OBSERVERS = listOf("산타", "남들", "보는 사람", "구경꾼")
        private const val SYNONYM_PAIR = 2

        /** 마지막 한 줄 꼴을 고를 때 시드를 섞는 곱수(황금비 상수)와 자리 이동. 밈 틀([currentFramesFor])과 다른 순서로 돌게 한다. */
        private const val SHAPE_MULTIPLIER = -0x61c88647
        private const val SHAPE_SHIFT = 16
        private const val NEVER = "(?!)"
        private const val NOUN_ENDING = "음"
        private const val NOT_HANGUL_AFTER = "(?![가-힣])"
        private const val NOT_HANGUL_BEFORE = "(?<![가-힣])"

        /** 예시 문장과 이어서 같으면 베낀 것으로 보는 글자 수(한글만 센다, 13차). */
        const val EXAMPLE_OVERLAP = 6
        private const val MIN_FRAME_PIECE = 2
        private val NOT_HANGUL_SYLLABLE = Regex("[^가-힣]")
        private const val MIDDLE_DOT = "·"

        /** 상 이름 라벨의 최소 글자 수. */
        const val MIN_AWARD_LABEL = 3

        /** 상으로 끝나지만 상 이름이 아닌 흔한 낱말. 라벨이 이것으로 끝나면 떨어진다. */
        private val WHITESPACE = Regex("\\s+")
        private val COMMON_SANG_WORDS = setOf("일상", "밥상", "이상", "정상", "세상", "화상", "영상", "인상", "대상", "현상")
        private const val SPACE = " "

        /** 라벨에 쓰면 안 되는 따옴표·낫표. */
        private val LABEL_QUOTES = Regex("['\"‘’“”「」『』]")

        /** 상 앞이 꾸밈말(관형형)로 끝나는 꼴. 따뜻한·웃기는·빛나던·소중한·귀여운. */
        private val ADNOMINAL_STEM = Regex("(?:[한는던된쁜픈]|스러운|여운)$")
        private const val ALTERNATION = "|"
        private const val NOTHING = "(?!)"
        private const val CORE = 1
        private const val STEM = 2
        private const val PARTICLE = 3
        private const val STEM_ANY = "[가-힣]*"
        private const val STEM_ONE_OR_MORE = "[가-힣]+"
        private const val STEM_TWO_OR_MORE = "[가-힣]{2,}"
        private const val RESIDENCE_LABEL = "(집)"
        private const val NAME_LABEL = "(이름)"
        private const val LATIN_LABEL = "(영문)"
        private const val DIGITS_LABEL = "(숫자)"
        private val LATIN = Regex("[A-Za-zＡ-Ｚａ-ｚ]+")
        private val DIGITS = Regex("[0-9０-９]+(?:[,.:][0-9０-９]+)*")
        private val HANGUL_TOKEN = Regex("[가-힣]+")
        private const val TILDE = "~"
        private const val ELLIPSIS = "…"
        private const val TEE_WON_CANONICAL = "티~원"
        private val THREE_DOTS = Regex("\\.{3}|‥")
        private val TEE_WON = Regex("(?<![가-힣])티[~～〜]?원")
        private val YOU_ARE_AFTER_FINAL = Regex("(?<=[가-힣'’])은 너야")
        private const val YOU_ARE_CANONICAL = "는 너야"

        private val TRAILING_PERIOD = Regex("[\\s.]+$")
        private val DIGIT_RUN = Regex("[0-9０-９][0-9０-９,]*")

        /** 수 바로 뒤의 횟수·개수 단위(이슈 #260). 날짜('18일'), 시각('7시'), 달('6개월')은 대화에 나온 수를 옮겨 써도 되어 넣지 않는다. */
        private val COUNT_UNIT = Regex("\\s?(?:개(?!월)|번|회|자|장|명|위|등|배|연타|%|퍼센트)")

        /** 글 맨 앞의 [COUNT_UNIT]. */
        private val COUNT_UNIT_AHEAD = Regex("^" + COUNT_UNIT.pattern)
        private const val FULL_NAME = 3
        private const val MIN_OWNED_STEM = 2

        /** 부르는 말 조사. '박수아'처럼 이름 끝 음절과 같아, 떼고 남은 낱말이 흔한 말(박수)이어도 흔한 말 꼴로 치지 않는다. */
        private val VOCATIVE_PARTICLES = setOf("아", "야")

        /** 이 음절로 끝나는 세 글자 낱말은 이름이 거의 받지 않는 서술어·부사 끝이라 이름으로 치지 않는다(고마워, 조용히). 아·라·니·해로 끝나는 이름(김윤아, 박보라)은 가린다. */
        private val NOT_NAME_ENDINGS = setOf('워', '요', '다', '게', '네', '까', '함', '임', '음', '히', '어')

        /** 이 음절 뒤 '야'·'아'는 부르는 말이 아니라 용언 어미('해야', '봐야', '줘야')다. 세 글자 이름 꼴로 떼지 않는다. */
        private val VERB_BEFORE_VOCATIVE = setOf('해', '봐', '줘', '워', '어', '와', '돼', '써', '쳐')

        /** 요일 낱말 끝('금요일'). 성으로 시작해도 이름이 아니다. */
        private const val WEEKDAY_TAIL = "요일"

        /** 차례 말 끝 글자('두 번째야'의 번째). 이 글자로 끝나는 두 글자 낱말은 이름이 아니다(13차, [NameStems]와 같은 기준). */
        private val ORDINAL_ENDINGS = setOf('째')

        /** 두 글자 이름 바로 뒤에 붙는 조사('승우가', '승우는', '승우한테'). 부르는 말(야·아)은 메시지 맨 앞이나 맨 끝에서만 본다. */
        private val GIVEN_NAME_PARTICLES = Regex("^([가-힣]{2})(가|는|이|도|랑|한테)$")
        private val VOCATIVE = Regex("^([가-힣]{2})(야|아)$")
        private const val GIVEN_NAME = 2
        private val LOG_NUMERIC = Regex("[0-9０-９~.,% 자번개점분시초배]+")
        private val LOG_PART_SEPARATOR = Regex(",|→|·")
        private val TRAILING_MARKS = Regex("[\\s.,~…?!'\"‘’“”]+$")

        /** 문장을 가르는 자리: 문장 끝 부호(마침표, 물음표, 느낌표, 말줄임표, 물결표) 뒤의 공백(22판 음슴체 끝 검사). */
        private val SENTENCE_END = Regex("(?<=[.?!…~])\\s+")

        /** 따옴표 인용으로 끝난 문장(끝 부호가 뒤에 붙어도 된다). 인용한 본인 말의 끝은 음슴체로 보지 않는다. */
        private val QUOTED_END = Regex("['\"‘’“”」』][.?!…~]*$")

        /** 방 낱말 뒤에 붙어도 주어로 보는 조사·꼬리. */
        private const val ROOM_PARTICLES = "이|가|은|는|도|의|에|에서|까지| 공기| 분위기| 온도| 볼륨"

        /** 칭찬 끝말을 비꼬는 놀림으로 바꾸는 범위 한정 말('속도만', '핑계 하나는', '그것만큼은'). */
        private val LIMITING = Regex("[가-힣]만(?:은|큼은)?\\s|하나는\\s")

        /** 게으른 첫 박자로 보는 박자의 낱말 수 상한(입버릇·부사 하나 + 끝말). */
        private const val MAX_LAZY_WORDS = 3

        /** 낱말 끝에 붙어도 게으른 첫 박자로 보는 끝말의 최소 길이('연발함'은 '고마워연발함'에도 맞춘다). */
        private const val MIN_LAZY_SUFFIX = 3

        /** 문장 끝 뒤에 남아도 되는 꼬리(공백, 마침표, 물결표, 말줄임표). */
        private val SENTENCE_TAIL = Regex("[\\s.~…]*")

        /** 목록을 글자 그대로 맞추는 정규식 선택지. 빈 목록이면 아무것도 맞지 않는다. */
        private fun alternation(words: List<String>): String =
            if (words.isEmpty()) NOTHING else words.joinToString(ALTERNATION) { word -> Regex.escape(word) }

        /** 정규식 목록을 하나로 잇는다. 빈 목록이면 아무것도 맞지 않는다. */
        private fun alternationOfPatterns(patterns: List<String>): String =
            if (patterns.isEmpty()) NOTHING else patterns.joinToString(ALTERNATION) { pattern -> "(?:$pattern)" }
    }
}
