from pathlib import Path
from typing import Any, Dict, List

from faster_whisper import WhisperModel


print("Loading VoiceShield Whisper model...")

whisper_model = WhisperModel(
    "small",
    device="cpu",
    compute_type="int8",
    download_root="models",
    local_files_only=True,
)

print("Whisper model loaded.")


def transcribe_audio(audio_path: str | Path) -> Dict[str, Any]:
    """
    Transcribe an audio file and return the full transcript
    together with timestamped segments.
    """

    audio_path = Path(audio_path)

    if not audio_path.exists():
        raise FileNotFoundError(f"Audio file not found: {audio_path}")

    segments, info = whisper_model.transcribe(
        str(audio_path),
        vad_filter=True,
    )

    segment_results: List[Dict[str, Any]] = []
    transcript_parts: List[str] = []

    for segment in segments:
        text = segment.text.strip()

        if not text:
            continue

        segment_results.append(
            {
                "start_sec": round(segment.start, 2),
                "end_sec": round(segment.end, 2),
                "text": text,
            }
        )

        transcript_parts.append(text)

    full_transcript = " ".join(transcript_parts)

    return {
        "language": info.language,
        "language_probability": round(info.language_probability, 4),
        "transcript": full_transcript,
        "segments": segment_results,
    }