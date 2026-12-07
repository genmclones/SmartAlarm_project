package com.smartalarm.interactivealarmpose.squatjump.side

import com.smartalarm.interactivealarmpose.pose.model.PoseLandmarkData

class BodySideSelector(
    private val qualityThreshold: Float = .5f,
    private val switchMargin: Float = .15f,
    private val switchFrames: Int = 5,
) {
    var selected: BodySide = BodySide.Unknown
        private set
    private var candidate = BodySide.Unknown
    private var candidateFrames = 0

    fun select(landmarks: List<PoseLandmarkData>): BodySide {
        val left = score(landmarks, intArrayOf(11, 23, 25))
        val right = score(landmarks, intArrayOf(12, 24, 26))
        val best = when {
            left == null && right == null -> BodySide.Unknown
            right == null -> BodySide.Left
            left == null -> BodySide.Right
            left >= right -> BodySide.Left
            else -> BodySide.Right
        }

        if (selected == BodySide.Unknown) {
            selected = best
            clearCandidate()
        } else if (best != BodySide.Unknown && best != selected && hasSwitchAdvantage(best, left, right)) {
            if (candidate == best) candidateFrames++ else {
                candidate = best
                candidateFrames = 1
            }
            if (candidateFrames >= switchFrames) {
                selected = best
                clearCandidate()
            }
        } else {
            clearCandidate()
        }
        return selected
    }

    fun reset() {
        selected = BodySide.Unknown
        clearCandidate()
    }

    private fun score(landmarks: List<PoseLandmarkData>, indices: IntArray): Float? {
        val points = indices.map { index -> landmarks.firstOrNull { it.index == index } ?: return null }
        if (points.any { it.visibility < qualityThreshold || it.presence < qualityThreshold }) return null
        return points.map { minOf(it.visibility, it.presence) }.average().toFloat()
    }

    private fun hasSwitchAdvantage(best: BodySide, left: Float?, right: Float?): Boolean {
        val selectedScore = if (selected == BodySide.Left) left else right
        val bestScore = if (best == BodySide.Left) left else right
        return bestScore != null && (selectedScore == null || bestScore - selectedScore >= switchMargin)
    }

    private fun clearCandidate() {
        candidate = BodySide.Unknown
        candidateFrames = 0
    }
}
