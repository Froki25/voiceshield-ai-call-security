package com.voiceshield.mobile.analysis

data class SpeakerTranscriptLine(
    val speakerLabel: String,
    val startSec: Double,
    val endSec: Double,
    val text: String,
)

class SpeakerTranscriptFormatter {

    fun format(
        transcriptSegments: List<TranscriptSegment>,
        speakerSegments: List<SpeakerSegment>,
    ): String {

        if (transcriptSegments.isEmpty()) {
            return ""
        }

        if (speakerSegments.isEmpty()) {
            return transcriptSegments
                .joinToString(" ") { it.text.trim() }
                .trim()
        }

        val assigned =
            transcriptSegments
                .map { transcript ->
                    assignSpeaker(
                        transcript = transcript,
                        speakerSegments = speakerSegments,
                    )
                }

        val merged =
            mergeAdjacentSpeakerLines(
                assigned
            )

        return merged
            .joinToString("\n\n") { line ->
                "${line.speakerLabel}: ${line.text}"
            }
            .trim()
    }

    private fun assignSpeaker(
        transcript: TranscriptSegment,
        speakerSegments: List<SpeakerSegment>,
    ): SpeakerTranscriptLine {

        val transcriptStart =
            transcript.startSec

        val transcriptEnd =
            transcript.endSec

        val overlapBySpeaker =
            mutableMapOf<Int, Double>()

        speakerSegments.forEach { speakerSegment ->

            val overlapStart =
                maxOf(
                    transcriptStart,
                    speakerSegment.startSeconds.toDouble(),
                )

            val overlapEnd =
                minOf(
                    transcriptEnd,
                    speakerSegment.endSeconds.toDouble(),
                )

            val overlap =
                (overlapEnd - overlapStart)
                    .coerceAtLeast(0.0)

            if (overlap > 0.0) {

                overlapBySpeaker[
                    speakerSegment.speakerIndex
                ] =
                    overlapBySpeaker
                        .getOrDefault(
                            speakerSegment.speakerIndex,
                            0.0,
                        ) +
                        overlap
            }
        }

        val speakerIndex =
            if (overlapBySpeaker.isNotEmpty()) {

                overlapBySpeaker
                    .maxByOrNull {
                        it.value
                    }
                    ?.key
                    ?: 0

            } else {

                nearestSpeaker(
                    transcript = transcript,
                    speakerSegments = speakerSegments,
                )
            }

        return SpeakerTranscriptLine(
            speakerLabel =
                "Speaker ${speakerIndex + 1}",
            startSec =
                transcript.startSec,
            endSec =
                transcript.endSec,
            text =
                transcript.text.trim(),
        )
    }

    private fun nearestSpeaker(
        transcript: TranscriptSegment,
        speakerSegments: List<SpeakerSegment>,
    ): Int {

        val transcriptMidpoint =
            (
                transcript.startSec +
                    transcript.endSec
                ) / 2.0

        return speakerSegments
            .minByOrNull { speakerSegment ->

                val speakerMidpoint =
                    (
                        speakerSegment.startSeconds +
                            speakerSegment.endSeconds
                        ) / 2.0

                kotlin.math.abs(
                    transcriptMidpoint -
                        speakerMidpoint,
                )
            }
            ?.speakerIndex
            ?: 0
    }

    private fun mergeAdjacentSpeakerLines(
        lines: List<SpeakerTranscriptLine>,
    ): List<SpeakerTranscriptLine> {

        if (lines.isEmpty()) {
            return emptyList()
        }

        val merged =
            mutableListOf<SpeakerTranscriptLine>()

        lines.forEach { current ->

            val previous =
                merged.lastOrNull()

            if (
                previous != null &&
                previous.speakerLabel ==
                    current.speakerLabel
            ) {

                merged[
                    merged.lastIndex
                ] =
                    previous.copy(
                        endSec =
                            current.endSec,
                        text =
                            listOf(
                                previous.text,
                                current.text,
                            )
                                .filter {
                                    it.isNotBlank()
                                }
                                .joinToString(" "),
                    )

            } else {

                merged += current
            }
        }

        return merged
    }

    private companion object {
        const val MIN_CONFIDENCE_WEIGHT =
            0.05f
    }
}
