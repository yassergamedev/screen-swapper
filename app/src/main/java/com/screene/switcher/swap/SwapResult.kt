package com.screene.switcher.swap

enum class SwapResult(val code: Int, val messageRes: Int) {
    SUCCESS(0, com.screene.switcher.R.string.swap_success),
    NO_DUAL_DISPLAYS(1, com.screene.switcher.R.string.swap_no_displays),
    TOP_EMPTY(2, com.screene.switcher.R.string.swap_top_empty),
    BOTTOM_EMPTY(3, com.screene.switcher.R.string.swap_bottom_empty),
    SAME_TASK(4, com.screene.switcher.R.string.swap_same_task),
    SHIZUKU_NOT_READY(5, com.screene.switcher.R.string.swap_shizuku_not_ready),
    SHIZUKU_DENIED(6, com.screene.switcher.R.string.swap_shizuku_denied),
    ERROR(7, com.screene.switcher.R.string.swap_error);

    companion object {
        fun fromServiceCode(code: Int, errorDetail: String?): SwapResult {
            if (!errorDetail.isNullOrBlank()) {
                lastErrorDetail = errorDetail
            }
            return entries.firstOrNull { it.code == code } ?: ERROR
        }

        var lastErrorDetail: String? = null
    }
}
