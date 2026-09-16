from llm_scorer import score_transcript_with_llm


text = "This is the bank, please tell me your OTP code now."
result = score_transcript_with_llm(text)
print(result)
