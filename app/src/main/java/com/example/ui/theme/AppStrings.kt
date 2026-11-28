package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.data.AppLanguage

@Immutable
data class WebNestStrings(
    val navHome: String,
    val navProjects: String,
    val navEditor: String,
    val navServer: String,
    val navSettings: String,
    val greetingPrefix: String,
    val continuePlaying: String,
    val openLabel: String,
    val statsProjects: String,
    val statsFavorites: String,
    val statsCategories: String,
    val statsStorage: String,
    val quickImport: String,
    val quickEditor: String,
    val quickServer: String,
    val quickSearch: String,
    val sectionRecent: String,
    val sectionFavorites: String,
    val sectionImported: String,
    val newButtonLabel: String,
    val allProjectsTitle: String,
    val settingsTitle: String,
    val settingsSubtitle: String,
    val searchSettingsHint: String,
    val resetSection: String,
    val resetConfirmTitle: String,
    val resetConfirmBody: String,
    val cancelLabel: String,
    val confirmResetLabel: String,
    val livePreviewTitle: String,
    val livePreviewBody: String,
    val emptyProjectsHint: String
)

val EnglishStrings = WebNestStrings(
    navHome = "Home",
    navProjects = "Projects",
    navEditor = "Editor",
    navServer = "Server",
    navSettings = "Settings",
    greetingPrefix = "Good workspace,",
    continuePlaying = "Continue",
    openLabel = "Open",
    statsProjects = "Projects",
    statsFavorites = "Favorites",
    statsCategories = "Categories",
    statsStorage = "Storage",
    quickImport = "Import",
    quickEditor = "Editor",
    quickServer = "Server",
    quickSearch = "Search",
    sectionRecent = "Recently Opened",
    sectionFavorites = "Favorites",
    sectionImported = "Recently Imported",
    newButtonLabel = "New",
    allProjectsTitle = "Projects",
    settingsTitle = "Settings",
    settingsSubtitle = "Appearance, runtime & system",
    searchSettingsHint = "Search settings, colors, editor, privacy...",
    resetSection = "Reset to default",
    resetConfirmTitle = "Reset section?",
    resetConfirmBody = "All settings inside this section will return to their factory defaults.",
    cancelLabel = "Cancel",
    confirmResetLabel = "Reset",
    livePreviewTitle = "Live Clay Preview",
    livePreviewBody = "Colors, depth, corners & fonts update instantly",
    emptyProjectsHint = "Tap + New to import or build your first offline web app."
)

val BengaliStrings = WebNestStrings(
    navHome = "হোম",
    navProjects = "প্রজেক্ট",
    navEditor = "এডিটর",
    navServer = "সার্ভার",
    navSettings = "সেটিংস",
    greetingPrefix = "স্বাগতম,",
    continuePlaying = "চালিয়ে যান",
    openLabel = "খুলুন",
    statsProjects = "প্রজেক্ট",
    statsFavorites = "প্রিয়",
    statsCategories = "ক্যাটাগরি",
    statsStorage = "স্টোরেজ",
    quickImport = "ইমপোর্ট",
    quickEditor = "এডিটর",
    quickServer = "সার্ভার",
    quickSearch = "খুঁজুন",
    sectionRecent = "সম্প্রতি খোলা",
    sectionFavorites = "প্রিয়সমূহ",
    sectionImported = "সম্প্রতি যুক্ত",
    newButtonLabel = "নতুন",
    allProjectsTitle = "প্রজেক্টসমূহ",
    settingsTitle = "সেটিংস",
    settingsSubtitle = "চেহারা, রানার ও সিস্টেম কনফিগ",
    searchSettingsHint = "সেটিংস, রঙ, এডিটর, প্রাইভেসি খুঁজুন...",
    resetSection = "ডিফল্টে ফেরান",
    resetConfirmTitle = "সেকশন রিসেট করবেন?",
    resetConfirmBody = "এই সেকশনের সব সেটিংস আগের ডিফল্ট অবস্থায় ফিরে যাবে।",
    cancelLabel = "বাতিল",
    confirmResetLabel = "রিসেট করুন",
    livePreviewTitle = "লাইভ ক্লে প্রিভিউ",
    livePreviewBody = "রঙ, গভীরতা, কর্নার এবং ফন্ট সাথে সাথেই বদলাচ্ছে",
    emptyProjectsHint = "প্রথম অফলাইন ওয়েব অ্যাপ তৈরি বা ইমপোর্ট করতে + নতুন চাপুন।"
)

fun stringsForLanguage(language: AppLanguage): WebNestStrings = when (language) {
    AppLanguage.EN -> EnglishStrings
    AppLanguage.BN -> BengaliStrings
}

val LocalWebNestStrings = staticCompositionLocalOf { EnglishStrings }
