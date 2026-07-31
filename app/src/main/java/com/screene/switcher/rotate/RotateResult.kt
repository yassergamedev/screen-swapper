package com.screene.switcher.rotate

enum class RotateResult(val code: Int, val messageRes: Int) {
    SUCCESS(0, com.screene.switcher.R.string.rotate_success),
    RESTORED(1, com.screene.switcher.R.string.rotate_restored),
    NO_DISPLAY(2, com.screene.switcher.R.string.rotate_no_display),
    SHIZUKU_NOT_READY(3, com.screene.switcher.R.string.swap_shizuku_not_ready),
    SHIZUKU_DENIED(4, com.screene.switcher.R.string.swap_shizuku_denied),
    ERROR(5, com.screene.switcher.R.string.rotate_error);

    companion object {
        fun fromServiceCode(code: Int, restore: Boolean, errorDetail: String?): RotateResult {
            if (!errorDetail.isNullOrBlank()) {
                lastErrorDetail = errorDetail
            }
            return when (code) {
                0 -> if (restore) RESTORED else SUCCESS
                1 -> NO_DISPLAY
                else -> ERROR
            }
        }

        var lastErrorDetail: String? = null
    }
}
