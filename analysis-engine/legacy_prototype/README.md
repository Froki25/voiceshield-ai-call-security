# Legacy Semester 1 prototype

These files preserve the supplied short-recording demonstration as a reference baseline. They are not connected to the Week 4 Android app and should not be used for real scam decisions.

Original pipeline:

```text
8-second microphone clip → Faster-Whisper → Ollama/Gemma 3 1B → JSON report
```

See `../../docs/LEGACY_CODE_REVIEW.md` before changing or reusing this code.

To run the old demonstration in an isolated Python environment:

```powershell
python -m venv .venv
.venv\Scripts\activate
pip install -r requirements.txt
ollama pull gemma3:1b
python mic_call_demo.py --seconds 8
```

Ollama must already be installed and running. Faster-Whisper may download its model on first use.
