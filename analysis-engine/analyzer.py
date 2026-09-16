import time
from typing import Any, Dict


# ---------------------------------------------------------
# CRITICAL SCAM INDICATORS
# Strong signs that sensitive information or money
# may be requested.
# ---------------------------------------------------------

CRITICAL_INDICATORS = {
    "otp": "Caller requested or mentioned an OTP",
    "one time password": "Caller requested or mentioned a one-time password",
    "one-time password": "Caller requested or mentioned a one-time password",

    "password": "Caller requested or mentioned a password",

    "pin": "Caller requested or mentioned a PIN",
    "pin number": "Caller requested or mentioned a PIN",

    "cvv": "Caller requested or mentioned a CVV",
    "security code": "Caller requested or mentioned a card security code",

    "card number": "Caller requested card information",
    "credit card number": "Caller requested credit card information",
    "debit card number": "Caller requested debit card information",

    "bank account": "Caller requested or mentioned bank account information",
    "account number": "Caller requested or mentioned account information",

    "transfer money": "Caller requested a money transfer",
    "transfer the money": "Caller requested a money transfer",
    "send money": "Caller requested money",
    "send the money": "Caller requested money",

    "urgent payment": "Caller demanded an urgent payment",
    "make a payment": "Caller requested a payment",
}


# ---------------------------------------------------------
# SUSPICIOUS INDICATORS
# Language commonly seen in impersonation or account scams.
# ---------------------------------------------------------

SUSPICIOUS_INDICATORS = {
    # Account verification
    "verify your account": "Caller requested account verification",
    "verify the account": "Caller requested account verification",
    "verify your bank account": "Caller requested bank account verification",

    # Identity verification
    "verify your identity": "Caller requested identity verification",
    "verify the identity": "Caller requested identity verification",
    "confirm your identity": "Caller requested identity confirmation",

    # Suspended account
    "account suspended": "Caller claimed the account was suspended",
    "account is suspended": "Caller claimed the account was suspended",
    "account has been suspended": "Caller claimed the account was suspended",
    "your account is suspended": "Caller claimed the account was suspended",

    # Blocked account
    "account blocked": "Caller claimed the account was blocked",
    "account is blocked": "Caller claimed the account was blocked",
    "account has been blocked": "Caller claimed the account was blocked",
    "your account is blocked": "Caller claimed the account was blocked",

    # Locked account
    "account locked": "Caller claimed the account was locked",
    "account is locked": "Caller claimed the account was locked",
    "your account is locked": "Caller claimed the account was locked",

    # Security warnings
    "security alert": "Caller mentioned a security alert",
    "security warning": "Caller mentioned a security warning",
    "suspicious activity": "Caller claimed suspicious account activity",
    "unusual activity": "Caller claimed unusual account activity",

    # Bank impersonation
    "bank security": "Caller claimed to be contacting about bank security",
    "security department": "Caller claimed to represent a security department",
    "fraud department": "Caller claimed to represent a fraud department",
}


# ---------------------------------------------------------
# PRESSURE / SOCIAL ENGINEERING INDICATORS
# Language designed to make the victim act quickly
# or keep the conversation secret.
# ---------------------------------------------------------

PRESSURE_INDICATORS = {
    "immediately": "Caller used urgency or pressure",
    "right now": "Caller used urgency or pressure",
    "urgent": "Caller used urgent language",
    "urgently": "Caller used urgent language",

    "do it now": "Caller pressured the victim to act immediately",
    "act now": "Caller pressured the victim to act immediately",

    "do not tell": "Caller asked the victim to keep information secret",
    "don't tell": "Caller asked the victim to keep information secret",
    "do not tell anyone": "Caller requested secrecy",
    "don't tell anyone": "Caller requested secrecy",

    "keep this secret": "Caller requested secrecy",
    "keep it secret": "Caller requested secrecy",

    "you will lose": "Caller used threatening or pressure language",
    "will be closed": "Caller threatened account closure",
    "will be blocked": "Caller threatened account blocking",
}


def _add_evidence(
    evidence,
    segment,
    indicator,
    confidence,
):
    """
    Add evidence while avoiding exact duplicate evidence
    from the same audio segment.
    """

    new_item = {
        "start_sec": segment["start_sec"],
        "end_sec": segment["end_sec"],
        "indicator": indicator,
        "transcript_quote": segment["text"],
        "confidence": confidence,
    }

    # Prevent identical evidence from being added twice.
    for existing in evidence:
        if (
            existing["start_sec"] == new_item["start_sec"]
            and existing["end_sec"] == new_item["end_sec"]
            and existing["indicator"] == new_item["indicator"]
        ):
            return

    evidence.append(new_item)


def analyze_transcription(
    call_id: str,
    transcription_result: Dict[str, Any],
) -> Dict[str, Any]:

    start_time = time.perf_counter()

    evidence = []

    # Normal calls start with a very low scam score.
    score = 0.05

    segments = transcription_result.get("segments", [])

    for segment in segments:

        text = str(segment.get("text", "")).strip()

        if not text:
            continue

        lowered = text.lower()

        # -------------------------------------------------
        # Check critical indicators
        # -------------------------------------------------

        for phrase, indicator in CRITICAL_INDICATORS.items():

            if phrase in lowered:

                _add_evidence(
                    evidence=evidence,
                    segment=segment,
                    indicator=indicator,
                    confidence=0.95,
                )

                score = max(score, 0.90)

        # -------------------------------------------------
        # Check suspicious indicators
        # -------------------------------------------------

        for phrase, indicator in SUSPICIOUS_INDICATORS.items():

            if phrase in lowered:

                _add_evidence(
                    evidence=evidence,
                    segment=segment,
                    indicator=indicator,
                    confidence=0.80,
                )

                score = max(score, 0.55)

        # -------------------------------------------------
        # Check urgency / pressure indicators
        # -------------------------------------------------

        for phrase, indicator in PRESSURE_INDICATORS.items():

            if phrase in lowered:

                _add_evidence(
                    evidence=evidence,
                    segment=segment,
                    indicator=indicator,
                    confidence=0.75,
                )

                score = max(score, 0.45)

    # -----------------------------------------------------
    # Multiple warning signs increase confidence
    # -----------------------------------------------------

    evidence_count = len(evidence)

    if evidence_count >= 2:
        score += 0.05

    if evidence_count >= 3:
        score += 0.05

    if evidence_count >= 4:
        score += 0.05

    # Never allow the score above 1.0.
    score = min(score, 1.0)

    score = round(score, 2)

    # -----------------------------------------------------
    # Risk classification
    # -----------------------------------------------------

    if score >= 0.75:

        risk_level = "HIGH"

        recommended_action = "URGENT_WARNING"

        reason_summary = (
            "The call contains strong indicators commonly associated "
            "with scams or social engineering."
        )

    elif score >= 0.35:

        risk_level = "MEDIUM"

        recommended_action = "REVIEW"

        reason_summary = (
            "The call contains suspicious language or pressure tactics "
            "that should be reviewed."
        )

    else:

        risk_level = "LOW"

        recommended_action = "NO_ACTION"

        reason_summary = (
            "No strong scam indicators were detected in the call."
        )

    # -----------------------------------------------------
    # Processing time
    # -----------------------------------------------------

    processing_ms = int(
        (time.perf_counter() - start_time) * 1000
    )

    # -----------------------------------------------------
    # Final VoiceShield result
    # -----------------------------------------------------

    return {
        "schema_version": "1.0",
        "call_id": call_id,
        "risk_level": risk_level,
        "scam_score": score,
        "reason_summary": reason_summary,
        "recommended_action": recommended_action,
        "evidence": evidence[:50],
        "model": "voiceshield-rules-v1.1",
        "processing_ms": processing_ms,
    }