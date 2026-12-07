package com.smartalarm.interactivealarmpose.squatjump.config

import com.smartalarm.interactivealarmpose.BuildConfig

data class SquatJumpDetectionConfig(
    val calibrationFrames: Int = 3,
    val standingLegExtensionAngle: Float = 140f,
    val standingHipAngle: Float = 140f,
    val squatEnterAngle: Float = 140f,
    val squatExitAngle: Float = 140f,
    val minimumSquatAmplitude: Float = 15f,
    val minimumBodyDescent: Float = 0f,
    val recoveryLegExtensionAngle: Float = 140f,
    val recoveryStableFrames: Int = 1,
    val minimumRepDurationMs: Long = 300,
    val maximumRepDurationMs: Long = 10_000,
    val smoothingAlpha: Float = .5f,
    val standingKneeAngle: Float = 140f,
    val squatKneeAngle: Float = 140f,
    val recoveryKneeAngle: Float = 140f,
    val minimumKneeAmplitude: Float = 0f,
    val useKneeAngle: Boolean = false,
    val profileName: String = "SmartAlarm Developed",
) {
    companion object {
        /**
         * Untuk debugging/pengujian: setel ke salah satu profil companion
         * untuk mengesampingkan konfigurasi default. Setel null untuk kembali
         * ke default.
         */
        var debugOverride: SquatJumpDetectionConfig? = null

        /**
         * Baseline penelitian terdahulu yang mengacu pada Figueiredo (2024).
         * Menggunakan sudut lutut (hip-knee-ankle) dengan ambang batas 140° (standing/squatting).
         */
        val priorStudyBaseline = SquatJumpDetectionConfig(
            standingKneeAngle = 140f,
            squatKneeAngle = 140f,
            recoveryKneeAngle = 140f,
            minimumKneeAmplitude = 0f,
            standingHipAngle = 0f, // Figueiredo tidak menggunakan evaluasi sudut pinggul
            useKneeAngle = true,
            profileName = "Figueiredo (2024) Prior Study Baseline",
        )

        /**
         * Konfigurasi hasil pengembangan SmartAlarm menggunakan HKA (hip-knee-ankle)
         * sebagai sudut utama, dengan validasi tambahan sudut pinggul dan amplitudo minimum.
         */
        val smartAlarmDeveloped = SquatJumpDetectionConfig(
            useKneeAngle = false,
            profileName = "SmartAlarm Developed",
        )

        /**
         * Alias untuk kompatibilitas backward dengan pengujian sebelumnya.
         */
        val pilotBaseline = smartAlarmDeveloped

        /**
         * Mengembalikan konfigurasi deteksi yang akan digunakan di production.
         * debugOverride hanya dihormati saat BuildConfig.DEBUG bernilai true.
         */
        fun resolveConfig(): SquatJumpDetectionConfig {
            if (BuildConfig.DEBUG) {
                return debugOverride ?: smartAlarmDeveloped
            }
            return smartAlarmDeveloped
        }
    }
}
