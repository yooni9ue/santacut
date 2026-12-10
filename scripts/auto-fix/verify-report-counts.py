#!/usr/bin/env python3
"""카카오톡 내보내기 TXT의 화자·카운트를 재현 검증한다.

산타컷 이슈 #217의 재검증에 쓴 것과 같은 파싱 규칙이다.
파일 형식 (한 줄): ``2026. 3. 16. 오후 1:56, 윤현식 : 4월첫재쭈 ㄱㄱㅍ``
이어지는 줄은 앞 메시지의 이어짐으로 본다. 원본 대화 파일은 저장소에
커밋하지 않는다. 이 스크립트는 표준 라이브러리만 쓰고 네트워크를 쓰지 않는다.

사용법:
    python3 scripts/auto-fix/verify-report-counts.py --self-test
    python3 scripts/auto-fix/verify-report-counts.py \
        --file <카카오톡 내보내기 txt> \
        --expected scripts/auto-fix/expected-issue-217.json

종료 코드: 0=통과, 1=불일치, 2=사용법·파일 오류.
"""

from __future__ import annotations

import argparse
import json
import re
import sys
from collections import Counter
from pathlib import Path

MESSAGE_RE = re.compile(
    r"^(\d{4})\. (\d{1,2})\. (\d{1,2})\. (오전|오후) \d{1,2}:\d{2}, ([^:]+?) : (.*)$"
)

# --self-test용 작은 내보내기. 기대값은 아래 EXPECTED_FIXTURE와 같다.
FIXTURE = """\
2026. 1. 16. 오후 9:13, 평친성필 : 방탈출
2026. 3. 16. 오후 1:56, 윤현식 : 4월첫재쭈 ㄱㄱㅍ
2026. 3. 16. 오후 3:09, 윤현식 : 그럼 금토 ㄱㄱ?
2026. 3. 16. 오후 3:10, 평친동준 : ㅇㅋㅇㅋ
2026. 3. 16. 오후 3:11, 윤현식 : ㅇㅋ
"""

EXPECTED_FIXTURE = {
    "total": 5,
    "year_2026_total": 5,
    "year_2026_speakers": {"윤현식": 3, "평친성필": 1, "평친동준": 1},
    "self_2026": {
        "messages": 3,
        "go_go_occurrences": 2,
        "ok_occurrences": 1,
        "ok_ok_occurrences": 0,
        "go_question_occurrences": 1,
        "question_messages": 1,
    },
    "first_message_date": "2026-01-16",
    "first_go_go": "2026-03-16",
}


def parse(text: str) -> list[dict]:
    """카카오톡 내보내기를 메시지 목록으로 바꾼다. 이어짐 줄은 앞 메시지에 붙인다."""
    messages: list[dict] = []
    for line in text.splitlines():
        match = MESSAGE_RE.match(line)
        if match:
            year, month, day, _ampm, speaker, body = match.groups()
            messages.append(
                {
                    "date": f"{int(year):04d}-{int(month):02d}-{int(day):02d}",
                    "year": int(year),
                    "speaker": speaker,
                    "body": body,
                }
            )
        elif messages:
            messages[-1]["body"] += "\n" + line
    return messages


def count(messages: list[dict], self_speaker: str, year: int = 2026) -> dict:
    year_messages = [m for m in messages if m["year"] == year]
    own = [m for m in year_messages if m["speaker"] == self_speaker]
    bodies = [m["body"] for m in own]
    go_go = [m for m in own if "ㄱㄱ" in m["body"]]
    return {
        "total": len(messages),
        "year_2026_total": len(year_messages),
        "year_2026_speakers": dict(Counter(m["speaker"] for m in year_messages)),
        "self_2026": {
            "messages": len(own),
            "go_go_occurrences": sum(b.count("ㄱㄱ") for b in bodies),
            "ok_occurrences": sum(b.count("ㅇㅋ") for b in bodies),
            "ok_ok_occurrences": sum(b.count("ㅇㅋㅇㅋ") for b in bodies),
            "go_question_occurrences": sum(b.count("ㄱ?") for b in bodies),
            "question_messages": sum(1 for b in bodies if "?" in b),
        },
        "first_message_date": min((m["date"] for m in year_messages), default=None),
        "first_go_go": min((m["date"] for m in go_go), default=None),
    }


def compare(actual: dict, expected: dict, prefix: str = "") -> list[str]:
    failures: list[str] = []
    for key, want in expected.items():
        got = actual.get(key)
        path = f"{prefix}{key}"
        if isinstance(want, dict) and isinstance(got, dict):
            failures.extend(compare(got, want, prefix=path + "."))
        elif got != want:
            failures.append(f"{path}: expected {want!r}, got {got!r}")
    return failures


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--file", type=Path, help="카카오톡 내보내기 txt 경로")
    parser.add_argument("--expected", type=Path, help="기대값 JSON 경로")
    parser.add_argument("--self-speaker", default="윤현식", help="본인 화자 이름")
    parser.add_argument("--self-test", action="store_true", help="내장 작은 내보내기로 카운트 로직을 검증한다")
    args = parser.parse_args(argv)

    if args.self_test:
        actual = count(parse(FIXTURE), "윤현식")
        failures = compare(actual, EXPECTED_FIXTURE)
        if failures:
            print("FAIL (self-test)")
            print("\n".join(failures))
            return 1
        print("PASS (self-test)")
        return 0

    if args.file is None:
        parser.error("--file 또는 --self-test가 필요하다")
    if not args.file.is_file():
        print(f"파일이 없다: {args.file}", file=sys.stderr)
        return 2

    actual = count(parse(args.file.read_text(encoding="utf-8", errors="ignore")), args.self_speaker)
    print(json.dumps(actual, ensure_ascii=False, indent=2))
    if args.expected is None:
        return 0
    expected = json.loads(args.expected.read_text(encoding="utf-8"))
    failures = compare(actual, expected)
    if failures:
        print("FAIL")
        print("\n".join(failures))
        return 1
    print("PASS")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
