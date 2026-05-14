"""원본 텍스트/PDF → 구조화 JSON.

사용:
    python parse.py inputs/file.pdf --category KH_INTRO --out parsed/file.json
환경변수:
    ANTHROPIC_API_KEY
"""
from __future__ import annotations

import json
import os
import sys
from pathlib import Path

import typer
from anthropic import Anthropic
from pydantic import ValidationError
from pypdf import PdfReader
from rich.console import Console

from schema import ParsedBatch

console = Console()
app = typer.Typer(add_completion=False)

SYSTEM_PROMPT = """\
당신은 한국사 자격증 기출문제 추출 도우미입니다.
입력 텍스트에서 객관식 4지선다 문제만 추출해 JSON으로 반환하세요.

규칙:
- 출력은 다음 스키마의 JSON 객체 단 하나입니다:
  { "questions": [
      { "content": "...", "options": ["...","...","...","..."],
        "answer_idx": 0, "explanation": "...", "difficulty": 1~5 }
  ] }
- options는 반드시 4개. answer_idx는 0-base.
- difficulty는 1(쉬움)~5(매우 어려움). 해설이 없으면 explanation은 null.
- 이미지/그림이 필수인 문항은 건너뛰세요.
- JSON 외 어떤 텍스트도 출력하지 마세요.
"""


def read_input(path: Path) -> str:
    if path.suffix.lower() == ".pdf":
        reader = PdfReader(str(path))
        return "\n".join(p.extract_text() or "" for p in reader.pages)
    return path.read_text(encoding="utf-8")


@app.command()
def main(
    input_path: Path = typer.Argument(..., exists=True, readable=True),
    category: str = typer.Option(..., "--category", help="categories.code (e.g. KH_INTRO)"),
    out: Path = typer.Option(..., "--out"),
    model: str = typer.Option("claude-sonnet-4-6", "--model"),
):
    api_key = os.environ.get("ANTHROPIC_API_KEY")
    if not api_key:
        console.print("[red]ANTHROPIC_API_KEY 환경변수를 설정하세요.[/red]")
        raise typer.Exit(1)

    raw = read_input(input_path)
    if not raw.strip():
        console.print("[red]입력에서 추출된 텍스트가 비어 있습니다.[/red]")
        raise typer.Exit(1)

    client = Anthropic(api_key=api_key)
    console.print(f"[cyan]{input_path}[/cyan] ({len(raw):,} chars) → Claude {model}")

    resp = client.messages.create(
        model=model,
        max_tokens=8000,
        system=[
            {"type": "text", "text": SYSTEM_PROMPT, "cache_control": {"type": "ephemeral"}}
        ],
        messages=[{"role": "user", "content": raw}],
    )

    text = "".join(b.text for b in resp.content if hasattr(b, "text"))
    try:
        data = json.loads(text)
        batch = ParsedBatch(category_code=category, questions=data["questions"])
    except (json.JSONDecodeError, KeyError, ValidationError) as e:
        console.print(f"[red]검증 실패:[/red] {e}")
        sys.stderr.write(text)
        raise typer.Exit(2)

    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(batch.model_dump_json(indent=2), encoding="utf-8")
    console.print(f"[green]저장 완료:[/green] {out} ({len(batch.questions)}문항)")


if __name__ == "__main__":
    app()
