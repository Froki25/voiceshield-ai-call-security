import json
from typing import Dict, Any
import ollama


SYSTEM_PROMPT = """
You are VoiceShield AI, a scam detection assistant.

Task:
Analyze a phone call transcript and classify it into:

- SAFE
- SUSPICIOUS
- SCAM

You MUST also explain your reasoning.

Rules:

SAFE:
- normal conversations
- invitations
- meetings
- classes
- appointments
- greetings

SUSPICIOUS:
- account verification requests
- identity checks
- vague security warnings
- unclear banking requests

SCAM:
- OTP requests
- password requests
- PIN or CVV requests
- bank/card details
- urgent money transfer requests
- threats or pressure

Return ONLY valid JSON:

{
  "label": "SAFE",
  "scam_score": 0.0,
  "reason_summary": "short explanation",
  "indicators": ["key reason 1", "key reason 2"]
}
""".strip()


def _extract_json(text: str) -> Dict[str, Any]:

    start = text.find("{")
    end = text.rfind("}")

    if start == -1 or end == -1:
        raise ValueError("No JSON found in AI response")

    json_text = text[start:end + 1]

    return json.loads(json_text)


def score_transcript_with_llm(transcript: str) -> Dict[str, Any]:

    text = transcript.lower().strip()

    # 🔥 HARD SAFETY OVERRIDE
    hard_scam_keywords = [
        "otp",
        "password",
        "pin",
        "cvv",
        "card number",
        "bank account",
        "send money",
        "transfer money",
        "urgent payment"
    ]

    if any(k in text for k in hard_scam_keywords):

        return {
            "label": "SCAM",
            "scam_score": 0.98,
            "reason_summary": "Critical scam keywords detected",
            "reasons": ["hard scam keyword match"]
        }

    try:

        # 🤖 OLLAMA AI CALL
        response = ollama.chat(
            model="gemma3:1b",
            messages=[
                {
                    "role": "system",
                    "content": SYSTEM_PROMPT
                },
                {
                    "role": "user",
                    "content": transcript
                }
            ],
            options={
                "temperature": 0,
                "num_predict": 120
            }
        )

        content = response["message"]["content"]

        print("\n=== RAW AI RESPONSE ===")
        print(content)
        print("=======================\n")

        # 🔥 TRY JSON PARSING
        try:

            data = _extract_json(content)

            return {
                "label": data.get("label", "SUSPICIOUS"),
                "scam_score": float(data.get("scam_score", 0.5)),
                "reason_summary": data.get("reason_summary", ""),
                "reasons": data.get("indicators", [])
            }

        except Exception:

            # 🔥 FALLBACK IF AI RETURNS BAD JSON
            lowered = content.lower()

            if "safe" in lowered:

                return {
                    "label": "SAFE",
                    "scam_score": 0.1,
                    "reason_summary": "AI classified call as safe",
                    "reasons": ["safe wording detected"]
                }

            elif "scam" in lowered:

                return {
                    "label": "SCAM",
                    "scam_score": 0.95,
                    "reason_summary": "AI classified call as scam",
                    "reasons": ["scam wording detected"]
                }

            else:

                return {
                    "label": "SUSPICIOUS",
                    "scam_score": 0.5,
                    "reason_summary": "AI response parsing fallback used",
                    "reasons": ["non-json AI response"]
                }

    except Exception as e:

        print("\nOLLAMA ERROR:")
        print(e)
        print()

        # 🛡 SAFE FALLBACK
        return {
            "label": "SUSPICIOUS",
            "scam_score": 0.5,
            "reason_summary": "AI unavailable, fallback mode used",
            "reasons": ["system fallback triggered"]
        }