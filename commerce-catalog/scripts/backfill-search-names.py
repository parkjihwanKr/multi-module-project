"""GSI Query로 기존 카탈로그의 상품명 검색 키를 보정한다. 기본 동작은 미리 보기다."""

import argparse
import hashlib
import json
import subprocess
import unicodedata


SOURCE_TYPES = ("PRODUCT", "EMOJI", "MEME_EMOJI", "EMOJI_ITEM")


def name_key(value):
    normalized = unicodedata.normalize("NFKC", value).lower()
    compact = "".join(character for character in normalized if character.isalnum())
    return hashlib.sha256(compact.encode("utf-8")).hexdigest()


def aws(args, command):
    base = ["aws", "--region", args.region, "--no-cli-pager", "--output", "json"]
    if args.profile:
        base += ["--profile", args.profile]
    result = subprocess.run(base + command, capture_output=True)
    # Windows AWS CLI의 CP949 출력에서도 원래 상품명을 손상 없이 읽는다.
    def decode(value):
        try:
            return value.decode("utf-8")
        except UnicodeDecodeError:
            return value.decode("cp949")
    stdout = decode(result.stdout)
    stderr = decode(result.stderr)
    if result.returncode:
        if "ConditionalCheckFailedException" in stderr:
            return None
        raise RuntimeError(stderr.strip())
    return json.loads(stdout) if stdout.strip() else {}


def backfill(args):
    examined = 0
    updated = 0
    skipped = 0

    for source_type in SOURCE_TYPES:
        cursor = None
        while True:
            command = [
                "dynamodb", "query", "--table-name", args.catalog_table,
                "--index-name", "SourceTypeUpdatedAtIndex",
                "--key-condition-expression", "#type = :type",
                "--expression-attribute-names", json.dumps({
                    "#type": "sourceType", "#id": "id", "#name": "name", "#key": "searchNameKey"
                }),
                "--expression-attribute-values", json.dumps({":type": {"S": source_type}}),
                "--projection-expression", "#id, #name, #key",
                "--limit", "100", "--no-paginate",
            ]
            if cursor:
                command += ["--exclusive-start-key", json.dumps(cursor)]
            page = aws(args, command)

            for item in page.get("Items", []):
                examined += 1
                title = item.get("name", {}).get("S", "")
                if not title:
                    skipped += 1
                    continue
                target = name_key(title)
                if item.get("searchNameKey", {}).get("S") == target:
                    continue
                if not args.apply:
                    updated += 1
                    continue

                result = aws(args, [
                    "dynamodb", "update-item", "--table-name", args.catalog_table,
                    "--key", json.dumps({"id": item["id"]}),
                    "--update-expression", "SET #key = :key",
                    "--condition-expression",
                    "attribute_exists(#id) AND #name = :observed "
                    "AND (attribute_not_exists(#key) OR #key <> :key)",
                    "--expression-attribute-names",
                    json.dumps({"#id": "id", "#name": "name", "#key": "searchNameKey"}),
                    "--expression-attribute-values",
                    json.dumps({":key": {"S": target}, ":observed": {"S": title}}),
                ])
                if result is None:
                    skipped += 1
                else:
                    updated += 1

            cursor = page.get("LastEvaluatedKey")
            if not cursor:
                break

    mode = "APPLY" if args.apply else "DRY RUN"
    print(f"{mode}: examined={examined}, update candidates/completed={updated}, skipped/raced={skipped}")
    print("For skipped concurrent edits, run again after catalog projection settles.")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--catalog-table", required=True)
    parser.add_argument("--region", default="ap-northeast-2")
    parser.add_argument("--profile")
    parser.add_argument("--apply", action="store_true", help="실제로 검색 키를 저장한다.")
    backfill(parser.parse_args())

