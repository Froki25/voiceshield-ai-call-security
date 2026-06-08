import os
import json
import time
import argparse
from dataclasses import dataclass, asdict
from typing import List

import sounddevice as sd
from scipy.io.wavfile import write as wav_write
from faster_whisper import WhisperModel

from llm_scorer import score_transcript_with_llm


@dataclass
class Report:
    audio_file: str
    duration_sec: float
    transcript: str
    scam_score: float
    risk: str                 # SAFE / SUSPICIOUS / SCAM
    action: str               # FORWARD / WARN / BLOCK
    reasons: List[str]
    reason_summary: str
    created_at_utc: str


def utc_iso() -> str:
    return time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime())


def ensure_dirs() -> None:
    os.makedirs("incoming_audio", exist_ok=True)
    os.makedirs("outputs", exist_ok=True)


def record_to_wav(out_path: str, seconds: int = 8, sr: int = 16000) -> float:
    print(f"\nRecording {seconds}s... Speak now.")
    audio = sd.rec(int(seconds * sr), samplerate=sr, channels=1, dtype="int16")
    sd.wait()
    wav_write(out_path, sr, audio)
    return seconds


def transcribe_whisper(wav_path: str, model: WhisperModel, language: str = "en") -> str:
    segments, info = model.transcribe(
        wav_path,
        language=language,
        beam_size=5,
        vad_filter=True,
    )
    text_parts = [seg.text.strip() for seg in segments if seg.text.strip()]
    return " ".join(text_parts).strip()


def label_to_action(label: str) -> str:
    label = (label or "").upper()
    if label == "SCAM":
        return "BLOCK"
    if label == "SUSPICIOUS":
        return "WARN"
    return "FORWARD"


def save_json(report: Report) -> str:
    ts = time.strftime("%Y%m%d_%H%M%S")
    out_path = os.path.join("outputs", f"report_{ts}.json")
    with open(out_path, "w", encoding="utf-8") as f:
        json.dump(asdict(report), f, ensure_ascii=False, indent=2)
    return out_path


def main():
    ensure_dirs()

    p = argparse.ArgumentParser(description="VoiceShield offline demo: mic -> faster-whisper -> Ollama -> risk report")
    p.add_argument("--seconds", type=int, default=8, help="Recording length in seconds")
    p.add_argument("--whisper-model", default="small", help="Whisper model size: tiny, base, small, medium")
    p.add_argument("--language", default="en", help="Language code, e.g. en")
    args = p.parse_args()

    print("Loading faster-whisper model...")
    print("First run may take a bit because the model may download.\n")

    whisper_model = WhisperModel(
        args.whisper_model,
        device="cpu",
        compute_type="int8",
    )

    print("VoiceShield offline demo started.")
    print("Press ENTER to start a call. Type q then ENTER to quit.\n")

    while True:
        cmd = input("> ").strip().lower()
        if cmd == "q":
            break

        ts = time.strftime("%Y%m%d_%H%M%S")
        wav_path = os.path.join("incoming_audio", f"call_{ts}.wav")

        dur = record_to_wav(wav_path, seconds=args.seconds, sr=16000)
        transcript = transcribe_whisper(wav_path, whisper_model, language=args.language)

        result = score_transcript_with_llm(transcript)

        risk = str(result.get("label", "SUSPICIOUS")).upper()
        scam_score = float(result.get("scam_score", 0.5))
        reasons = result.get("reasons", [])
        reason_summary = result.get("reason_summary", "")
        action = label_to_action(risk)

        report = Report(
            audio_file=os.path.basename(wav_path),
            duration_sec=round(dur, 2),
            transcript=transcript,
            scam_score=round(scam_score, 2),
            risk=risk,
            action=action,
            reasons=reasons,
            reason_summary=reason_summary,
            created_at_utc=utc_iso(),
        )

        out_json = save_json(report)

        print("\n=== VoiceShield Report ===")
        print(f"Transcript     : {report.transcript}")
        print(f"Scam score     : {report.scam_score}")
        print(f"Reason summary : {report.reason_summary}")
        print(f"Reasons        : {', '.join(report.reasons) if report.reasons else '-'}")
        print(f"Decision       : {report.risk} / {report.action}")
        print(f"Saved JSON     : {out_json}")
        print("==========================\n")


if __name__ == "__main__":
    main()