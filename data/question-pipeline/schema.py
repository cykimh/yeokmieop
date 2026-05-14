"""구조화된 문제 JSON 스키마."""
from pydantic import BaseModel, Field, conint
from typing import Optional


class ParsedQuestion(BaseModel):
    content: str = Field(..., description="문제 본문 (마크다운 가능)")
    options: list[str] = Field(..., min_length=4, max_length=4, description="4지선다")
    answer_idx: conint(ge=0, le=3) = Field(..., description="0-base 정답 인덱스")
    explanation: Optional[str] = Field(None, description="해설")
    difficulty: conint(ge=1, le=5) = Field(..., description="1~5")


class ParsedBatch(BaseModel):
    category_code: str  # e.g. KH_INTRO
    questions: list[ParsedQuestion]
