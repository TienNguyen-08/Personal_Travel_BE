"""Focused checks for the Markdown review gate."""

import tempfile
import unittest
from pathlib import Path

from task_review import REQUIRED_HEADINGS, review_path, validate_review


class TaskReviewTest(unittest.TestCase):
    def test_missing_review_is_rejected(self):
        with tempfile.TemporaryDirectory() as directory:
            errors = validate_review(Path(directory), "BE-030")
        self.assertEqual(len(errors), 1)
        self.assertIn("Missing review", errors[0])

    def test_review_requires_task_title_and_every_section(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            path = review_path(root, "BE-030")
            path.parent.mkdir(parents=True)
            path.write_text("# Rà soát BE-031\n## Thay đổi đã thực hiện\n")
            errors = validate_review(root, "BE-030")
        self.assertEqual(len(errors), 4)

    def test_complete_review_is_accepted(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            path = review_path(root, "BE-030")
            path.parent.mkdir(parents=True)
            path.write_text("# Rà soát BE-030\n" + "\n".join(REQUIRED_HEADINGS))
            errors = validate_review(root, "BE-030")
        self.assertEqual(errors, [])

    def test_unfilled_template_is_rejected(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            path = review_path(root, "BE-030")
            path.parent.mkdir(parents=True)
            path.write_text(
                "# Rà soát BE-030\n"
                + "\n".join(REQUIRED_HEADINGS)
                + "\n|  |  |  |\n"
            )
            errors = validate_review(root, "BE-030")
        self.assertIn("template placeholders", errors[0])


if __name__ == "__main__":
    unittest.main()
