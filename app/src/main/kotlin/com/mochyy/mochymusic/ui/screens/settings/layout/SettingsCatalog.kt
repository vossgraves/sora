package com.mochyy.mochymusic.ui.screens.settings.layout

object SettingsCatalog {
    const val AudioLab = "audio_lab"
    const val Playback = "playback"
    const val Behaviour = "app_behaviour"
    const val Customisation = "customisation"
    const val Storage = "storage"
    const val Integrations = "integrations"
    const val ListenTogether = "listen_together"
    const val Profile = "profile"

    val all: List<String> = listOf(AudioLab, Playback, Behaviour, Customisation, Storage, Integrations, ListenTogether, Profile)

    val popupEntries: Set<String> = setOf(Profile, ListenTogether)

    val tiles: List<String> get() = settingsCatalogWithoutPopup(all, popupEntries)
}

enum class NavTab { Home, Search, Library, Settings, ListenTogether }

fun navBarTabs(listenTogether: Boolean): List<NavTab> =
    listOfNotNull(NavTab.Home, NavTab.Search, NavTab.Library, NavTab.ListenTogether.takeIf { listenTogether })
