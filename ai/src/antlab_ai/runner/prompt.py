"""Prompt building: a fixed system message and the TurnView as the user message, nothing added or removed."""

from __future__ import annotations

import json
import re
from collections.abc import Iterable, Mapping
from decimal import Decimal
from pathlib import Path
from typing import Any

from antlab_ai.modelport.port import Message
from antlab_ai.runner.decision import (
    KEYWORDS,
    MAX_TEXT_BYTES,
    MAX_VIOLATIONS,
    POINTER_PATTERN,
    SCHEMA_PATH,
    Violation,
)
from antlab_ai.runner.persona import Persona

PROMPTS_DIR = Path(__file__).resolve().parent / "prompts"
# A season keeps the template it was started with; a new season records the current one.
TEMPLATES: dict[str, Path] = {
    "td1-p1": PROMPTS_DIR / "turn-decision-1.md",
    "td1-p2": PROMPTS_DIR / "turn-decision-2.md",
}
PROMPT_TEMPLATE_VERSION = "td1-p2"
TEMPLATE_PATH = TEMPLATES[PROMPT_TEMPLATE_VERSION]

# The provider body adds the model id and options around the messages; keep that much of the 256 KiB free.
REQUEST_HEADROOM = 4096

# Names the turn screen must never carry (compared without case and underscores).
FORBIDDEN_KEYS = frozenset(
    {"seed", "monthblockid", "yearmonth", "engineversion", "seasonpath", "returnkind"}
)
# The holdings keys the turn-decision prompts were written with. A later holdings field (the team balance card)
# stays out of the prompt until a new template id lists it here.
HOLDINGS_PROMPT_KEYS = frozenset(
    {
        "seasonId", "turnNo", "cashBalance", "holdingsValue", "totalValue", "goalkeeperValue",
        "defenderValue", "midfielderValue", "forwardValue", "goalkeeperWeight", "defenderWeight",
        "midfielderWeight", "forwardWeight", "currentFormation", "goalkeeperGap", "defenderGap",
        "midfielderGap", "forwardGap", "formationDeviation", "unrealizedPnl", "holdings",
    }
)  # fmt: skip
_YEAR_MONTH = re.compile(r"(?<!\d)(19|20)\d{2}[-/]\d{2}")
_PLACEHOLDER = re.compile(r"\{\{(PERSONA|SCHEMA)\}\}")


class PromptError(ValueError):
    pass


class LookAheadGuard(PromptError):
    """The turn screen holds a date, seed or month-block marker the agent must not see."""


def _guard(node: Any, path: str = "") -> None:
    if isinstance(node, Mapping):
        for key, value in node.items():
            if str(key).replace("_", "").lower() in FORBIDDEN_KEYS:
                raise LookAheadGuard(f"forbidden key at {path or '/'}")
            if _YEAR_MONTH.search(str(key)):
                raise LookAheadGuard(f"year-month key at {path or '/'}")
            _guard(value, f"{path}/{key}")
    elif isinstance(node, list):
        for index, value in enumerate(node):
            _guard(value, f"{path}/{index}")
    elif isinstance(node, str):
        if _YEAR_MONTH.search(node):
            raise LookAheadGuard(f"year-month value at {path or '/'}")
    elif isinstance(node, float | Decimal):
        raise PromptError(f"decimal values are strings in the turn screen; number at {path or '/'}")


def canonical_json(turn_view: Mapping[str, Any]) -> str:
    # The league a season sits in is bookkeeping for the runner; the agent never sees it.
    season = turn_view.get("season")
    if isinstance(season, Mapping) and "leagueId" in season:
        turn_view = {**turn_view, "season": {k: v for k, v in season.items() if k != "leagueId"}}
    holdings = turn_view.get("holdings")
    if isinstance(holdings, Mapping) and not holdings.keys() <= HOLDINGS_PROMPT_KEYS:
        turn_view = {
            **turn_view,
            "holdings": {k: v for k, v in holdings.items() if k in HOLDINGS_PROMPT_KEYS},
        }
    _guard(turn_view)
    return json.dumps(turn_view, sort_keys=True, ensure_ascii=False, separators=(",", ":"))


def fill_template(template_path: Path, persona: Persona, schema_path: Path) -> str:
    template = template_path.read_text(encoding="utf-8")
    schema = schema_path.read_text(encoding="utf-8")
    values = {"PERSONA": persona.body, "SCHEMA": schema}
    # One pass, so placeholder text inside the persona body is never substituted again.
    return _PLACEHOLDER.sub(lambda m: values[m.group(1)], template)


def system_message(persona: Persona, template_id: str = PROMPT_TEMPLATE_VERSION) -> str:
    if template_id not in TEMPLATES:
        raise PromptError("unknown prompt template id")
    return fill_template(TEMPLATES[template_id], persona, SCHEMA_PATH)


def _size(messages: Iterable[Message]) -> int:
    # The adapters store the body written with ASCII escapes, so a Korean character counts 6 bytes here.
    return len(
        json.dumps([{"role": m.role, "content": m.content} for m in messages]).encode("utf-8")
    )


def require_storable(messages: Iterable[Message]) -> None:
    if _size(messages) > MAX_TEXT_BYTES - REQUEST_HEADROOM:
        raise PromptError("prompt is too large to store as a call record")


def build_messages(
    persona: Persona, turn_view: Mapping[str, Any], template_id: str = PROMPT_TEMPLATE_VERSION
) -> tuple[Message, ...]:
    messages = (
        Message("system", system_message(persona, template_id)),
        Message("user", canonical_json(turn_view)),
    )
    require_storable(messages)
    return messages


def reask_messages(
    messages: tuple[Message, ...], violations: Iterable[Violation]
) -> tuple[Message, ...]:
    """The same messages plus one note. The bad reply is never echoed; the note holds pointers and keywords only."""
    pairs = list(violations)[:MAX_VIOLATIONS]
    for pointer, keyword in pairs:
        if not POINTER_PATTERN.fullmatch(pointer):
            raise PromptError("violation pointer is outside the fixed vocabulary")
        if keyword not in KEYWORDS:
            raise PromptError("violation keyword is outside the fixed vocabulary")
    lines = "\n".join(f"- {pointer}: {keyword}" for pointer, keyword in pairs)
    note = (
        "Your previous answer was not accepted. Where it failed (location: rule):\n"
        f"{lines}\n"
        "Answer the same turn again with exactly one JSON object that follows the schema, and nothing else."
    )
    return (*messages, Message("user", note))
