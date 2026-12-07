package com.smartalarm.interactivealarmpose.domain

class ValidateRepetitionTargetUseCase {
    operator fun invoke(target: String): Boolean = target.toIntOrNull() in 1..100
}
