import os
import tempfile
import uuid
from pathlib import Path

from fastapi import FastAPI, File, HTTPException, UploadFile
from pydantic import BaseModel, Field

from analyzer import analyze_transcription
from gemma_analyzer import analyze_with_gemma
from hybrid_analyzer import combine_analyses
from transcription import transcribe_audio


app = FastAPI(
    title="VoiceShield Analysis Engine",
    description=(
        "VoiceShield API for call transcription "
        "and hybrid scam-risk analysis."
    ),
    version="1.3.0",
)


class TextAnalysisRequest(BaseModel):
    transcript: str = Field(min_length=1)


@app.get("/")
def root():
    return {
        "service": "VoiceShield Analysis Engine",
        "status": "running",
        "version": "1.3.0",
    }


@app.get("/health")
def health():
    return {
        "status": "ok",
        "rule_model": "voiceshield-rules-v1.1",
        "gemma_model": "gemma3:1b",
        "hybrid_model": "voiceshield-hybrid-v1.0",
    }


@app.post("/analyze-text")
def analyze_text(request: TextAnalysisRequest):
    transcript = request.transcript.strip()

    if not transcript:
        raise HTTPException(
            status_code=400,
            detail="Transcript cannot be empty.",
        )

    try:
        gemma_result = analyze_with_gemma(transcript)

        return {
            "gemma_analysis": gemma_result,
        }

    except Exception as error:
        raise HTTPException(
            status_code=500,
            detail=f"Gemma analysis failed: {str(error)}",
        )


@app.post("/analyze")
async def analyze_call(
    file: UploadFile = File(...),
):
    call_id = str(uuid.uuid4())

    original_filename = file.filename or "audio.m4a"
    suffix = Path(original_filename).suffix.lower()

    if not suffix:
        suffix = ".m4a"

    allowed_extensions = {
        ".m4a",
        ".mp3",
        ".wav",
        ".mp4",
        ".aac",
        ".flac",
        ".ogg",
    }

    if suffix not in allowed_extensions:
        raise HTTPException(
            status_code=400,
            detail=f"Unsupported audio format: {suffix}",
        )

    temp_path = None

    try:
        with tempfile.NamedTemporaryFile(
            delete=False,
            suffix=suffix,
        ) as temp_file:

            temp_path = temp_file.name
            audio_data = await file.read()

            if not audio_data:
                raise HTTPException(
                    status_code=400,
                    detail="Uploaded audio file is empty.",
                )

            temp_file.write(audio_data)

        # Step 1: Transcribe the audio using Whisper.
        transcription_result = transcribe_audio(
            temp_path
        )

        transcript = transcription_result.get(
            "transcript",
            "",
        )

        # Step 2: Run the rule-based analyzer.
        rule_analysis = analyze_transcription(
            call_id,
            transcription_result,
        )

        # Step 3: Run Gemma.
        # A Gemma failure will not stop the rule analyzer.
        gemma_analysis = None
        gemma_error = None

        try:
            gemma_analysis = analyze_with_gemma(
                transcript
            )

        except Exception as error:
            gemma_error = str(error)

        # Step 4: Combine both analysis results.
        final_analysis = combine_analyses(
            call_id=call_id,
            rule_analysis=rule_analysis,
            gemma_analysis=gemma_analysis,
        )

        # Step 5: Return the final result and details.
        return {
            "call_id": call_id,

            # Main result used by the Android app.
            "analysis": final_analysis,

            # Individual results retained for testing.
            "rule_analysis": rule_analysis,
            "gemma_analysis": gemma_analysis,
            "gemma_error": gemma_error,

            "transcription": {
                "language": transcription_result["language"],
                "language_probability": transcription_result[
                    "language_probability"
                ],
                "transcript": transcript,
                "segments": transcription_result["segments"],
            },
        }

    except HTTPException:
        raise

    except Exception as error:
        raise HTTPException(
            status_code=500,
            detail=f"Analysis failed: {str(error)}",
        )

    finally:
        if temp_path and os.path.exists(temp_path):
            os.remove(temp_path)