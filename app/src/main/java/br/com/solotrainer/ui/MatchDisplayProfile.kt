package br.com.solotrainer.ui

/** Window width alone must not turn a landscape phone into a tablet. */
internal data class MatchDisplayProfile(val phone: Boolean, val landscape: Boolean) {
    val compactControls get() = phone
    val sideBySideBoards get() = phone && landscape
    companion object {
        fun forWindow(smallestWidth: Int, width: Int, height: Int) =
            MatchDisplayProfile(phone = smallestWidth < 600 || (width < 600 && width < height), landscape = width > height)
    }
}
