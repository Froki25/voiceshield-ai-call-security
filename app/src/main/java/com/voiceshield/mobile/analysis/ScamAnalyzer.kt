package com.voiceshield.mobile.analysis

import com.voiceshield.mobile.data.RiskLevel


// =====================================================================
// FINAL ANALYSIS RESULT
// =====================================================================

data class ScamAnalysisResult(
    val schemaVersion: String,
    val callId: String,
    val riskLevel: RiskLevel,
    val scamScore: Double,
    val reasonSummary: String,
    val recommendedAction: RecommendedAction,
    val evidence: List<ScamEvidence>,
    val model: String,
    val processingMs: Long,
)


// =====================================================================
// EVIDENCE FOUND IN THE TRANSCRIPT
// =====================================================================

data class ScamEvidence(
    val startSec: Double,
    val endSec: Double,
    val indicator: String,
    val transcriptQuote: String,
    val confidence: Double,
)


// =====================================================================
// RECOMMENDED ACTION
// =====================================================================

enum class RecommendedAction {
    NO_ACTION,
    REVIEW,
    URGENT_WARNING,
}


// =====================================================================
// VOICESHIELD RULE-BASED SCAM ANALYZER
// =====================================================================

class ScamAnalyzer {

    // -----------------------------------------------------------------
    // CRITICAL SCAM INDICATORS
    //
    // Strong signs that sensitive information or money
    // may be requested.
    // -----------------------------------------------------------------

    private val criticalIndicators =
        linkedMapOf(

            "otp" to
                "Caller requested or mentioned an OTP",

            "one time password" to
                "Caller requested or mentioned a one-time password",

            "one-time password" to
                "Caller requested or mentioned a one-time password",

            "password" to
                "Caller requested or mentioned a password",

            "pin" to
                "Caller requested or mentioned a PIN",

            "pin number" to
                "Caller requested or mentioned a PIN",

            "cvv" to
                "Caller requested or mentioned a CVV",

            "security code" to
                "Caller requested or mentioned a card security code",

            "card number" to
                "Caller requested card information",

            "credit card number" to
                "Caller requested credit card information",

            "debit card number" to
                "Caller requested debit card information",

            "bank account" to
                "Caller requested or mentioned bank account information",

            "account number" to
                "Caller requested or mentioned account information",

            "transfer money" to
                "Caller requested a money transfer",

            "transfer the money" to
                "Caller requested a money transfer",

            "send money" to
                "Caller requested money",

            "send the money" to
                "Caller requested money",

            "urgent payment" to
                "Caller demanded an urgent payment",

            "make a payment" to
                "Caller requested a payment",
        )


    // -----------------------------------------------------------------
    // SUSPICIOUS INDICATORS
    //
    // Language commonly seen in impersonation or account scams.
    // -----------------------------------------------------------------

    private val suspiciousIndicators =
        linkedMapOf(

            // Account verification

            "verify your account" to
                "Caller requested account verification",

            "verify the account" to
                "Caller requested account verification",

            "verify your bank account" to
                "Caller requested bank account verification",


            // Identity verification

            "verify your identity" to
                "Caller requested identity verification",

            "verify the identity" to
                "Caller requested identity verification",

            "confirm your identity" to
                "Caller requested identity confirmation",


            // Suspended account

            "account suspended" to
                "Caller claimed the account was suspended",

            "account is suspended" to
                "Caller claimed the account was suspended",

            "account has been suspended" to
                "Caller claimed the account was suspended",

            "your account is suspended" to
                "Caller claimed the account was suspended",


            // Blocked account

            "account blocked" to
                "Caller claimed the account was blocked",

            "account is blocked" to
                "Caller claimed the account was blocked",

            "account has been blocked" to
                "Caller claimed the account was blocked",

            "your account is blocked" to
                "Caller claimed the account was blocked",


            // Locked account

            "account locked" to
                "Caller claimed the account was locked",

            "account is locked" to
                "Caller claimed the account was locked",

            "your account is locked" to
                "Caller claimed the account was locked",


            // Security warnings

            "security alert" to
                "Caller mentioned a security alert",

            "security warning" to
                "Caller mentioned a security warning",

            "suspicious activity" to
                "Caller claimed suspicious account activity",

            "unusual activity" to
                "Caller claimed unusual account activity",


            // Bank impersonation

            "bank security" to
                "Caller claimed to be contacting about bank security",

            "security department" to
                "Caller claimed to represent a security department",

            "fraud department" to
                "Caller claimed to represent a fraud department",
        )


    // -----------------------------------------------------------------
    // PRESSURE / SOCIAL ENGINEERING INDICATORS
    //
    // Language designed to make the victim act quickly
    // or keep the conversation secret.
    // -----------------------------------------------------------------

    private val pressureIndicators =
        linkedMapOf(

            "immediately" to
                "Caller used urgency or pressure",

            "right now" to
                "Caller used urgency or pressure",

            "urgent" to
                "Caller used urgent language",

            "urgently" to
                "Caller used urgent language",

            "do it now" to
                "Caller pressured the victim to act immediately",

            "act now" to
                "Caller pressured the victim to act immediately",

            "do not tell" to
                "Caller asked the victim to keep information secret",

            "don't tell" to
                "Caller asked the victim to keep information secret",

            "do not tell anyone" to
                "Caller requested secrecy",

            "don't tell anyone" to
                "Caller requested secrecy",

            "keep this secret" to
                "Caller requested secrecy",

            "keep it secret" to
                "Caller requested secrecy",

            "you will lose" to
                "Caller used threatening or pressure language",

            "will be closed" to
                "Caller threatened account closure",

            "will be blocked" to
                "Caller threatened account blocking",
        )


    // =================================================================
    // ANALYZE WHISPER TRANSCRIPTION
    // =================================================================

    fun analyze(
        callId: String,
        transcription: TranscriptionResult,
    ): ScamAnalysisResult {


        val startTime =
            System.nanoTime()


        val evidence =
            mutableListOf<ScamEvidence>()


        // Normal calls begin with a very low scam score,
        // matching analyzer.py.

        var score =
            0.05


        // =============================================================
        // CHECK EVERY WHISPER SEGMENT
        // =============================================================

        transcription.segments.forEach { segment ->


            val text =
                segment.text.trim()


            if (
                text.isBlank()
            ) {

                return@forEach
            }


            val lowered =
                text.lowercase()


            // ---------------------------------------------------------
            // CRITICAL INDICATORS
            // ---------------------------------------------------------

            criticalIndicators.forEach {
                    (phrase, indicator) ->


                if (
                    phrase in lowered
                ) {


                    addEvidence(

                        evidence =
                            evidence,

                        segment =
                            segment,

                        indicator =
                            indicator,

                        confidence =
                            0.95,
                    )


                    score =
                        maxOf(
                            score,
                            0.90,
                        )
                }
            }


            // ---------------------------------------------------------
            // SUSPICIOUS INDICATORS
            // ---------------------------------------------------------

            suspiciousIndicators.forEach {
                    (phrase, indicator) ->


                if (
                    phrase in lowered
                ) {


                    addEvidence(

                        evidence =
                            evidence,

                        segment =
                            segment,

                        indicator =
                            indicator,

                        confidence =
                            0.80,
                    )


                    score =
                        maxOf(
                            score,
                            0.55,
                        )
                }
            }


            // ---------------------------------------------------------
            // PRESSURE / SOCIAL ENGINEERING
            // ---------------------------------------------------------

            pressureIndicators.forEach {
                    (phrase, indicator) ->


                if (
                    phrase in lowered
                ) {


                    addEvidence(

                        evidence =
                            evidence,

                        segment =
                            segment,

                        indicator =
                            indicator,

                        confidence =
                            0.75,
                    )


                    score =
                        maxOf(
                            score,
                            0.45,
                        )
                }
            }
        }


        // =============================================================
        // MULTIPLE WARNING SIGNS INCREASE CONFIDENCE
        // =============================================================

        val evidenceCount =
            evidence.size


        if (
            evidenceCount >= 2
        ) {

            score +=
                0.05
        }


        if (
            evidenceCount >= 3
        ) {

            score +=
                0.05
        }


        if (
            evidenceCount >= 4
        ) {

            score +=
                0.05
        }


        // Never allow score above 1.0.

        score =
            score.coerceAtMost(
                1.0
            )


        // Match Python round(score, 2).

        score =
            roundToTwoDecimals(
                score
            )


        // =============================================================
        // RISK CLASSIFICATION
        // =============================================================

        val riskLevel: RiskLevel

        val recommendedAction:
            RecommendedAction

        val reasonSummary:
            String


        if (
            score >= 0.75
        ) {


            riskLevel =
                RiskLevel.HIGH


            recommendedAction =
                RecommendedAction
                    .URGENT_WARNING


            reasonSummary =
                "The call contains strong indicators commonly associated " +
                    "with scams or social engineering."


        } else if (
            score >= 0.35
        ) {


            riskLevel =
                RiskLevel.MEDIUM


            recommendedAction =
                RecommendedAction.REVIEW


            reasonSummary =
                "The call contains suspicious language or pressure tactics " +
                    "that should be reviewed."


        } else {


            riskLevel =
                RiskLevel.LOW


            recommendedAction =
                RecommendedAction.NO_ACTION


            reasonSummary =
                "No strong scam indicators were detected in the call."
        }


        // =============================================================
        // PROCESSING TIME
        // =============================================================

        val processingMs =
            (
                System.nanoTime() -
                    startTime
                ) /
                1_000_000L


        // =============================================================
        // FINAL VOICESHIELD RESULT
        // =============================================================

        return ScamAnalysisResult(

            schemaVersion =
                "1.0",

            callId =
                callId,

            riskLevel =
                riskLevel,

            scamScore =
                score,

            reasonSummary =
                reasonSummary,

            recommendedAction =
                recommendedAction,

            evidence =
                evidence.take(
                    MAX_EVIDENCE
                ),

            model =
                "voiceshield-rules-v1.1",

            processingMs =
                processingMs,
        )
    }


    // =================================================================
    // ADD EVIDENCE WITHOUT DUPLICATES
    // =================================================================

    private fun addEvidence(
        evidence: MutableList<ScamEvidence>,
        segment: TranscriptSegment,
        indicator: String,
        confidence: Double,
    ) {


        val duplicate =
            evidence.any {

                it.startSec ==
                    segment.startSec &&

                    it.endSec ==
                    segment.endSec &&

                    it.indicator ==
                    indicator
            }


        if (
            duplicate
        ) {

            return
        }


        evidence.add(

            ScamEvidence(

                startSec =
                    segment.startSec,

                endSec =
                    segment.endSec,

                indicator =
                    indicator,

                transcriptQuote =
                    segment.text,

                confidence =
                    confidence,
            )
        )
    }


    // =================================================================
    // ROUND SCORE TO TWO DECIMAL PLACES
    // =================================================================

    private fun roundToTwoDecimals(
        value: Double,
    ): Double {


        return kotlin.math.round(
            value * 100.0
        ) / 100.0
    }


    private companion object {

        const val MAX_EVIDENCE =
            50
    }
}