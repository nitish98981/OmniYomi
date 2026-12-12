OmniYomi/
├── .github/
│   └── workflows/
│       └── build-apk.yml
├── gradle.properties
├── settings.gradle.kts
├── build.gradle.kts
└── app/
    ├── build.gradle.kts
    ├── proguard-rules.pro
    └── src/
        └── main/
            ├── AndroidManifest.xml
            ├── res/
            │   ├── drawable/
            │   │   └── ic_launcher_vector.xml
            │   └── values/
            │       └── strings.xml
            └── java/com/omniyomi/app/
                ├── MainActivity.kt
                ├── model/
                │   └── MediaModels.kt
                ├── source/
                │   ├── MediaSource.kt
                │   └── LegalSources.kt
                ├── data/
                │   └── LibraryStore.kt
                └── ui/
                    ├── theme/
                    │   └── Theme.kt
                    ├── OmniYomiApp.kt
                    └── screens/
                        ├── BrowseScreen.kt
                        ├── DetailScreen.kt
                        ├── LibraryHistoryMoreScreens.kt
                        ├── VideoPlayerScreen.kt
                        ├── ComicReaderScreen.kt
                        └── NovelReaderScreen.kt
