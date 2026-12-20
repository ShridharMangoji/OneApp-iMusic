package com.example.core.navigation

object NavRoutes {
    const val SPLASH = "splash"
    const val HOME = "home"
    const val LIBRARY = "library"
    const val STUDIO = "studio"
    const val PROFILE = "profile"
    const val NOW_PLAYING = "now_playing"
    const val PLAYLIST = "playlist/{playlistId}"
    const val SEARCH = "search"
    const val EQUALIZER = "equalizer"
    const val SETTINGS = "settings"
    const val DOWNLOADS = "downloads"
    const val QUEUE = "queue"
    const val LYRICS = "lyrics"
    const val SLEEP_TIMER = "sleep_timer"
    const val DEVICES = "devices"
    const val ABOUT = "about"
    const val PRIVACY = "privacy"

    fun playlistRoute(playlistId: Long) = "playlist/$playlistId"
}
