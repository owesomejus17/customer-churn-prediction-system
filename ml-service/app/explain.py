"""
GenAI explainability layer.

Talks to a local Ollama server (http://localhost:11434/api/generate) to turn
a churn prediction + the customer's high-impact features into:
  * reason         – plain-English why this customer is at risk
  * recommendation – a concrete, profile-specific retention play

Robustness is the priority: the LLM is *advisory*. If Ollama is down, slow, or
returns malformed text, we degrade gracefully to a deterministic rule-based
fallback so /predict never fails because of the GenAI layer.
"""
from __future__ import annotations

import json
import logging
import re
from typing import Any

import httpx

from app.config import Settings
from app.schemas import AIInsight, FeatureImpact

logger = logging.getLogger(__name__)


# --- Prompt engineering -----------------------------------------------------
SYSTEM_PROMPT = """You are a senior customer-retention analyst at a telecom company.
You explain churn-model predictions to non-technical account managers.

Rules you MUST follow:
- Be specific and reference the customer's ACTUAL feature values provided.
- The "reason" must be 2-3 sentences, factual, no hedging, no preamble.
- The "recommendation" must be ONE concrete, actionable retention offer
  tailored to this customer's contract, tenure, and services.
- Do NOT invent data that was not given to you.
- Respond with ONLY a single valid JSON object. No markdown, no code fences,
  no text before or after. Schema:
  {"reason": "<string>", "recommendation": "<string>"}"""


def _build_user_prompt(
    probability: float,
    profile: dict[str, Any],
    top_features: list[FeatureImpact],
) -> str:
    """Assemble the per-customer user message."""
    drivers = "\n".join(
        f"  - {f.feature} = {f.value} (model importance {f.importance:.2f})"
        for f in top_features
    )
    # Only surface the business-relevant raw fields to keep the prompt tight.
    keys = [
        "tenure",
        "Contract",
        "MonthlyCharges",
        "TotalCharges",
        "InternetService",
        "TechSupport",
        "OnlineSecurity",
        "PaymentMethod",
        "PaperlessBilling",
    ]
    snapshot = "\n".join(f"  - {k}: {profile[k]}" for k in keys if k in profile)

    return (
        f"Churn probability for this customer: {probability:.0%}\n\n"
        f"Customer profile:\n{snapshot}\n\n"
        f"Top model risk drivers (highest impact first):\n{drivers}\n\n"
        "Produce the JSON object now."
    )


def _parse_llm_json(raw: str) -> dict[str, str] | None:
    """
    Extract the first JSON object from the model output. Llama models sometimes
    wrap JSON in prose or code fences despite instructions, so we're defensive.
    """
    if not raw:
        return None
    # Strip code fences if present.
    cleaned = re.sub(r"^```(?:json)?|```$", "", raw.strip(), flags=re.MULTILINE).strip()
    # Grab the outermost {...} block.
    match = re.search(r"\{.*\}", cleaned, flags=re.DOTALL)
    candidate = match.group(0) if match else cleaned
    try:
        data = json.loads(candidate)
    except json.JSONDecodeError:
        logger.warning("Could not parse LLM output as JSON: %.200s", raw)
        return None
    if not isinstance(data, dict) or "reason" not in data or "recommendation" not in data:
        return None
    return {"reason": str(data["reason"]).strip(), "recommendation": str(data["recommendation"]).strip()}


def _rule_based_fallback(
    probability: float,
    profile: dict[str, Any],
    top_features: list[FeatureImpact],
) -> AIInsight:
    """Deterministic explanation used when the LLM is unavailable/invalid."""
    contract = profile.get("Contract", "unknown")
    tenure = profile.get("tenure", "?")
    top = ", ".join(f.feature for f in top_features[:3]) or "key account factors"

    reason = (
        f"This customer has a churn probability of {probability:.0%}. "
        f"The strongest risk drivers are {top}. "
        f"With a {contract} contract and {tenure} months of tenure, retention risk is elevated."
    )
    if contract == "Month-to-month":
        recommendation = (
            "Offer a 15% discount conditional on upgrading to a one-year contract, "
            "plus a complimentary Tech Support add-on for the first 3 months."
        )
    else:
        recommendation = (
            "Proactively reach out with a loyalty credit and a service health check "
            "to reinforce value before renewal."
        )
    return AIInsight(reason=reason, recommendation=recommendation, generated=False, model=None)


async def generate_explanation(
    settings: Settings,
    probability: float,
    profile: dict[str, Any],
    top_features: list[FeatureImpact],
) -> AIInsight:
    """
    Main entrypoint. Calls Ollama; on any failure returns the rule-based
    fallback so the caller always gets a usable AIInsight.
    """
    if not settings.enable_explanations:
        return _rule_based_fallback(probability, profile, top_features)

    payload = {
        "model": settings.ollama_model,
        "system": SYSTEM_PROMPT,
        "prompt": _build_user_prompt(probability, profile, top_features),
        "stream": False,
        "format": "json",  # ask Ollama to constrain output to JSON
        "options": {"temperature": settings.ollama_temperature},
    }
    url = f"{settings.ollama_base_url}/api/generate"

    try:
        async with httpx.AsyncClient(timeout=settings.ollama_timeout_seconds) as client:
            resp = await client.post(url, json=payload)
            resp.raise_for_status()
            body = resp.json()
            raw_text = body.get("response", "")
    except httpx.TimeoutException:
        logger.warning("Ollama request timed out after %ss.", settings.ollama_timeout_seconds)
        return _rule_based_fallback(probability, profile, top_features)
    except httpx.HTTPStatusError as exc:
        logger.warning("Ollama returned HTTP %s.", exc.response.status_code)
        return _rule_based_fallback(probability, profile, top_features)
    except httpx.HTTPError as exc:
        logger.warning("Ollama connection error: %s", exc)
        return _rule_based_fallback(probability, profile, top_features)

    parsed = _parse_llm_json(raw_text)
    if parsed is None:
        return _rule_based_fallback(probability, profile, top_features)

    return AIInsight(
        reason=parsed["reason"],
        recommendation=parsed["recommendation"],
        generated=True,
        model=settings.ollama_model,
    )
