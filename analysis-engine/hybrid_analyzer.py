from typing import Any, Dict, Optional


def combine_analyses(
    call_id: str,
    rule_analysis: Dict[str, Any],
    gemma_analysis: Optional[Dict[str, Any]],
) -> Dict[str, Any]:

    rule_score = float(
        rule_analysis.get("scam_score", 0)
    ) * 100

    if gemma_analysis is None:
        gemma_score = 0
        gemma_reasons = []
        gemma_evidence = []
        gemma_processing_ms = 0
    else:
        gemma_score = float(
            gemma_analysis.get("risk_score", 0)
        )
        gemma_reasons = gemma_analysis.get(
            "reasons",
            [],
        )
        gemma_evidence = gemma_analysis.get(
            "evidence",
            [],
        )
        gemma_processing_ms = int(
            gemma_analysis.get("processing_ms", 0)
        )

    # Safety-first combination:
    # use the highest risk detected by either analyzer.
    final_score_percent = max(
        rule_score,
        gemma_score,
    )

    final_score_percent = max(
        0,
        min(final_score_percent, 100),
    )

    if final_score_percent >= 75:
        risk_level = "HIGH"
        recommended_action = "URGENT_WARNING"

        if rule_score >= 75 and gemma_score >= 75:
            reason_summary = (
                "Both the rule-based analyzer and Gemma "
                "detected strong scam indicators."
            )
        elif gemma_score >= 75:
            reason_summary = (
                "Gemma detected strong contextual signs "
                "of a scam or social-engineering attempt."
            )
        else:
            reason_summary = (
                "The rule-based analyzer detected strong "
                "scam indicators."
            )

    elif final_score_percent >= 35:
        risk_level = "MEDIUM"
        recommended_action = "REVIEW"
        reason_summary = (
            "The call contains suspicious language or "
            "behaviour that should be reviewed."
        )

    else:
        risk_level = "LOW"
        recommended_action = "NO_ACTION"
        reason_summary = (
            "No strong scam indicators were detected "
            "by either analysis system."
        )

    rule_processing_ms = int(
        rule_analysis.get("processing_ms", 0)
    )

    return {
        "schema_version": "1.1",
        "call_id": call_id,
        "risk_level": risk_level,
        "scam_score": round(
            final_score_percent / 100,
            2,
        ),
        "reason_summary": reason_summary,
        "recommended_action": recommended_action,

        # Timestamped evidence from the rule analyzer.
        "evidence": rule_analysis.get(
            "evidence",
            [],
        ),

        # Additional semantic explanations from Gemma.
        "ai_reasons": gemma_reasons,
        "ai_evidence": gemma_evidence,

        "component_scores": {
            "rule_score": round(rule_score),
            "gemma_score": round(gemma_score),
        },

        "model": "voiceshield-hybrid-v1.0",
        "processing_ms": (
            rule_processing_ms
            + gemma_processing_ms
        ),
    }