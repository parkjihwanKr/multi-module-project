import importlib.util
import json
import pathlib
import types
import unittest
from unittest.mock import patch


spec = importlib.util.spec_from_file_location(
    "backfill_search_names", pathlib.Path(__file__).with_name("backfill-search-names.py")
)
backfill = importlib.util.module_from_spec(spec)
spec.loader.exec_module(backfill)


class BackfillSearchNamesTest(unittest.TestCase):
    def test_cli_utf8_and_windows_cp949_preserve_korean_product_names(self):
        payload = {"Items": [{"name": {"S": "상품#2"}}]}
        for encoding in ("utf-8", "cp949"):
            result = types.SimpleNamespace(
                returncode=0,
                stdout=json.dumps(payload, ensure_ascii=False).encode(encoding),
                stderr=b"",
            )
            with self.subTest(encoding=encoding), patch.object(backfill.subprocess, "run", return_value=result):
                self.assertEqual(backfill.aws(self.args(False), ["dynamodb", "query"]), payload)

    def args(self, apply):
        return types.SimpleNamespace(
            apply=apply, catalog_table="catalog", region="ap-northeast-2", profile=None
        )

    def fake_aws(self, commands, update_result):
        def invoke(args, command):
            commands.append(command)
            if command[:2] == ["dynamodb", "update-item"]:
                return update_result
            values = __import__("json").loads(
                command[command.index("--expression-attribute-values") + 1]
            )
            if values[":type"]["S"] == "PRODUCT":
                return {"Items": [{"id": {"S": "PRODUCT#p"}, "name": {"S": "ＣＡＴ 키링-12"}}]}
            return {"Items": []}
        return invoke

    def test_normalization_matches_the_java_name_key_contract(self):
        self.assertEqual(backfill.name_key("ＣＡＴ 키링-12"), backfill.name_key("cat키링12"))
        self.assertEqual(backfill.name_key("고양이 머그컵"), backfill.name_key("고양이머그컵"))

    def test_default_dry_run_only_queries_existing_gsi(self):
        commands = []
        with patch.object(backfill, "aws", side_effect=self.fake_aws(commands, {})):
            backfill.backfill(self.args(False))
        self.assertEqual(4, len(commands))
        self.assertTrue(all(command[:2] == ["dynamodb", "query"] for command in commands))
        self.assertTrue(all("SourceTypeUpdatedAtIndex" in command for command in commands))

    def test_apply_checks_the_observed_name_before_updating(self):
        commands = []
        with patch.object(backfill, "aws", side_effect=self.fake_aws(commands, None)):
            backfill.backfill(self.args(True))
        updates = [command for command in commands if command[:2] == ["dynamodb", "update-item"]]
        self.assertEqual(1, len(updates))
        condition = updates[0][updates[0].index("--condition-expression") + 1]
        self.assertIn("attribute_exists(#id)", condition)
        self.assertIn("#name = :observed", condition)


if __name__ == "__main__":
    unittest.main()

