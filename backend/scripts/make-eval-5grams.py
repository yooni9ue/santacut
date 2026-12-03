"""평가 자료의 한글 다섯 자 조각을 모아 테스트 자료(eval-forbidden-5grams.txt.gz)를 다시 만든다.

프롬프트 예문과 마지막 한 줄 꼴이 평가 자료(합성 대화, 골드 덱)의 글을 옮기지 않았는지 RoastPromptV18SeedTest가 이 자료로 본다.
자료 글은 저장소에 넣지 않고 이 스크립트가 인자로 받은 경로에서 읽는다. 합성 대화가 아닌 실제 대화로 평가하게 되면
조각을 그대로 싣지 말고 해시만 싣도록 바꾼다(실제 대화 글이 저장소에 남지 않게 한다).

쓰는 법:
  python make-eval-5grams.py --chats <합성 대화 *.txt 폴더> --gold-json <gold.json> --gold-md <골드 덱 *.md 폴더> \
      --out ../src/test/resources/fixtures/eval-forbidden-5grams.txt.gz
"""
import argparse
import glob
import gzip
import json
import os
import re

GRAM = 5
NOT_HANGUL = re.compile('[^가-힣]')
CHAT_LINE = re.compile(r'\[(.+?)\] \[(.+?)\] (.*)')


def grams(text):
    bare = NOT_HANGUL.sub('', text)
    return {bare[i:i + GRAM] for i in range(len(bare) - GRAM + 1)}


def chat_grams(folder):
    found = set()
    for path in glob.glob(os.path.join(folder, '*.txt')):
        with open(path, encoding='utf-8-sig') as chat:
            for line in chat:
                match = CHAT_LINE.match(line)
                if match:
                    found |= grams(match.group(3))
    return found


def gold_grams(gold_json, gold_md):
    found = set()
    with open(gold_json, encoding='utf-8') as source:
        decks = json.load(source)
    for deck in decks.values():
        for key in ('verdict', 'title', 'final', 'memo'):
            found |= grams(deck[key])
        for card in deck['cards']:
            for key in ('line', 'label', 'text'):
                found |= grams(card[key])
    for path in glob.glob(os.path.join(gold_md, '*.md')):
        with open(path, encoding='utf-8') as source:
            found |= grams(source.read())
    return found


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument('--chats', required=True)
    parser.add_argument('--gold-json', required=True)
    parser.add_argument('--gold-md', required=True)
    parser.add_argument('--out', required=True)
    args = parser.parse_args()
    found = chat_grams(args.chats) | gold_grams(args.gold_json, args.gold_md)
    with gzip.open(args.out, 'wt', encoding='utf-8') as out:
        out.write('\n'.join(sorted(found)) + '\n')
    print(len(found), 'grams ->', args.out)


if __name__ == '__main__':
    main()
