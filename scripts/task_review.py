"""Validate the per-task Markdown review required before closing a BE task."""

from pathlib import Path

REQUIRED_HEADINGS = (
    "## Thay đổi đã thực hiện",
    "## Luồng kiến trúc sau task",
    "## Kết quả kiểm thử",
    "## Nhận xét và rủi ro",
)
PLACEHOLDER_MARKERS = (
    "|  |  |  |",
    "- Mục tiêu và tiêu chí nghiệm thu:",
    "- Phát hiện khi review diff/code:",
)


def review_path(root: Path, task_id: str) -> Path:
    return root / "backend-java" / "docs" / "reviews" / f"{task_id}.md"


def validate_review(root: Path, task_id: str) -> list[str]:
    path = review_path(root, task_id)
    if not path.is_file():
        return [f"Missing review for {task_id}: {path.relative_to(root)}"]
    content = path.read_text()
    errors = []
    if not content.startswith(f"# Rà soát {task_id}\n"):
        errors.append(f"Review title does not match {task_id}")
    for heading in REQUIRED_HEADINGS:
        if heading not in content:
            errors.append(f"Review {task_id} is missing {heading}")
    if any(marker in content for marker in PLACEHOLDER_MARKERS):
        errors.append(f"Review {task_id} still contains template placeholders")
    return errors
