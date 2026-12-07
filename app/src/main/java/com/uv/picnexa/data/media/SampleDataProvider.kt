package com.uv.picnexa.data.media

data class MediaItem(
    val id: String,
    val title: String,
    val url: String,
    val date: String,
    val groupDate: String, // e.g. "Today", "Yesterday"
    val location: String = "San Francisco, CA",
    val size: String = "3.2 MB",
    val resolution: String = "4032 x 3024",
    val isVideo: Boolean = false,
    val duration: String = "",
    val isFavorite: Boolean = false,
    val isTrash: Boolean = false,
    val isVault: Boolean = false,
    val isDuplicate: Boolean = false,
    val isBlurry: Boolean = false,
    val tags: List<String> = emptyList(),
    val ocrText: String = "",
    val retentionDaysLeft: Int = 30,
    val dateMillis: Long = System.currentTimeMillis()
)

data class AlbumItem(
    val id: String,
    val title: String,
    val coverUrl: String,
    val itemCount: Int,
    val type: String = "standard",
    val isVideo: Boolean = false
)

data class MemoryCollection(
    val id: String,
    val title: String,
    val subtitle: String,
    val coverUrl: String,
    val date: String,
    val mediaCount: Int,
    val tag: String = "Monthly Memory"
)

data class TimeCapsuleItem(
    val id: String,
    val title: String,
    val unlockDate: String,
    val daysRemaining: Int,
    val photoCount: Int,
    val isLocked: Boolean = true,
    val coverUrl: String
)

data class StorageBreakdown(
    val totalGb: Float = 128.0f,
    val usedGb: Float = 78.4f,
    val photosGb: Float = 42.1f,
    val videosGb: Float = 28.3f,
    val vaultGb: Float = 3.2f,
    val trashGb: Float = 4.8f,
    val recoverableGb: Float = 12.4f,
    val duplicateCount: Int = 142,
    val blurryCount: Int = 38,
    val largeFilesCount: Int = 19
)

object SampleDataProvider {

    val sampleMediaList = listOf(
        // Today Group
        MediaItem(
            id = "1",
            title = "Ocean Sunset Waves",
            url = "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?w=800&auto=format&fit=crop",
            date = "18:20 PM",
            groupDate = "Today",
            location = "Malibu Beach, CA",
            tags = listOf("sunset", "ocean", "beach", "waves")
        ),
        MediaItem(
            id = "2",
            title = "Tropical Paradise & Palm",
            url = "https://images.unsplash.com/photo-1510414842594-a61c69b5ae57?w=800&auto=format&fit=crop",
            date = "16:45 PM",
            groupDate = "Today",
            location = "Hawaii, USA",
            tags = listOf("tropical", "beach", "palm", "vacation")
        ),
        MediaItem(
            id = "3",
            title = "Coastal Sunset Silhouette",
            url = "https://images.unsplash.com/photo-1495616811223-4d98c6e9c869?w=800&auto=format&fit=crop",
            date = "15:30 PM",
            groupDate = "Today",
            location = "Big Sur Coast",
            tags = listOf("sunset", "silhouette", "coast")
        ),
        MediaItem(
            id = "4",
            title = "Alpine Peak & Yellow Flowers",
            url = "https://images.unsplash.com/photo-1464822759023-fed622ff2c3b?w=800&auto=format&fit=crop",
            date = "14:10 PM",
            groupDate = "Today",
            location = "Swiss Alps",
            tags = listOf("mountain", "flowers", "hiking")
        ),
        MediaItem(
            id = "5",
            title = "Golden Retriever Dog",
            url = "https://images.unsplash.com/photo-1552053831-71594a27632d?w=800&auto=format&fit=crop",
            date = "12:00 PM",
            groupDate = "Today",
            location = "Sunny Meadow Park",
            isFavorite = true,
            tags = listOf("dog", "pet", "golden retriever")
        ),
        MediaItem(
            id = "6",
            title = "Yellow Meadow Flowers",
            url = "https://images.unsplash.com/photo-1470240731273-7821a6eeb6bd?w=800&auto=format&fit=crop",
            date = "10:30 AM",
            groupDate = "Today",
            location = "Botanical Garden",
            tags = listOf("flowers", "yellow", "nature")
        ),
        MediaItem(
            id = "7",
            title = "Mountain Twilight Video",
            url = "https://images.unsplash.com/photo-1426604966848-d7adac402bff?w=800&auto=format&fit=crop",
            date = "09:15 AM",
            groupDate = "Today",
            location = "Yosemite Valley",
            isVideo = true,
            duration = "0:42",
            tags = listOf("video", "mountain", "yosemite")
        ),
        MediaItem(
            id = "8",
            title = "Sunset Mountain Range",
            url = "https://images.unsplash.com/photo-1506744038136-46273834b3fb?w=800&auto=format&fit=crop",
            date = "08:40 AM",
            groupDate = "Today",
            location = "Rocky Mountains",
            tags = listOf("mountain", "sunset", "range")
        ),
        MediaItem(
            id = "9",
            title = "Alpine Lake Reflection",
            url = "https://images.unsplash.com/photo-1501785888041-af3ef285b470?w=800&auto=format&fit=crop",
            date = "07:30 AM",
            groupDate = "Today",
            location = "Lake Louise",
            isFavorite = true,
            tags = listOf("lake", "reflection", "mountains")
        ),

        // Yesterday Group
        MediaItem(
            id = "10",
            title = "Mountain Village",
            url = "https://images.unsplash.com/photo-1476514525535-ce74f452623d?w=800&auto=format&fit=crop",
            date = "17:00 PM",
            groupDate = "Yesterday",
            location = "Hallstatt, Austria",
            tags = listOf("village", "mountains", "travel")
        ),
        MediaItem(
            id = "11",
            title = "Lush Green Valley",
            url = "https://images.unsplash.com/photo-1448375240586-882707db888b?w=800&auto=format&fit=crop",
            date = "14:20 PM",
            groupDate = "Yesterday",
            location = "Green Forest Reserve",
            tags = listOf("forest", "valley", "green")
        ),
        MediaItem(
            id = "12",
            title = "Snowy Mountain Summit",
            url = "https://images.unsplash.com/photo-1486870591958-9b9d0d1dda99?w=800&auto=format&fit=crop",
            date = "11:05 AM",
            groupDate = "Yesterday",
            location = "Matterhorn Peak",
            tags = listOf("mountain", "snow", "peak")
        )
    )

    // Primary Albums matching reference image exactly
    val sampleAlbums = listOf(
        AlbumItem("camera", "Camera", "https://images.unsplash.com/photo-1506744038136-46273834b3fb?w=800&auto=format&fit=crop", 1248, "camera"),
        AlbumItem("videos", "Videos", "https://images.unsplash.com/photo-1426604966848-d7adac402bff?w=800&auto=format&fit=crop", 214, "videos", isVideo = true),
        AlbumItem("screenshots", "Screenshots", "https://images.unsplash.com/photo-1544716278-ca5e3f4abd8c?w=800&auto=format&fit=crop", 328, "screenshots"),
        AlbumItem("favorites", "Favorites", "https://images.unsplash.com/photo-1518709268805-4e9042af9f23?w=800&auto=format&fit=crop", 186, "favorites"),
        AlbumItem("people", "People", "https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=800&auto=format&fit=crop", 42, "people"),
        AlbumItem("places", "Places", "https://images.unsplash.com/photo-1464822759023-fed622ff2c3b?w=800&auto=format&fit=crop", 18, "places")
    )

    // App & Category Albums under "More Albums"
    val moreAlbums = listOf(
        AlbumItem("whatsapp_img", "WhatsApp Images", "https://images.unsplash.com/photo-1611746872915-64382b5c76da?w=800&auto=format&fit=crop", 420, "whatsapp"),
        AlbumItem("whatsapp_vid", "WhatsApp Videos", "https://images.unsplash.com/photo-1526170375885-4d8ecf77b99f?w=800&auto=format&fit=crop", 85, "whatsapp", isVideo = true),
        AlbumItem("instagram", "Instagram", "https://images.unsplash.com/photo-1611162617213-7d7a39e9b1d7?w=800&auto=format&fit=crop", 310, "instagram"),
        AlbumItem("map_locations", "Map & Locations", "https://images.unsplash.com/photo-1524661135-423995f22d0b?w=800&auto=format&fit=crop", 54, "map"),
        AlbumItem("downloads", "Downloads", "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?w=800&auto=format&fit=crop", 89, "downloads"),
        AlbumItem("snapchat", "Snapchat", "https://images.unsplash.com/photo-1511707171634-5f897ff02aa9?w=800&auto=format&fit=crop", 64, "snapchat")
    )

    val sampleMemories = listOf(
        MemoryCollection("m1", "Summer Coast Roadtrip", "32 photos • California Coast", "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?w=800", "July 2024", 32, "Travel"),
        MemoryCollection("m2", "Autumn in the Park", "18 photos • Golden Trees", "https://images.unsplash.com/photo-1470240731273-7821a6eeb6bd?w=800", "September 2024", 18, "Seasonal"),
        MemoryCollection("m3", "Maya's 5th Birthday", "45 photos & videos", "https://images.unsplash.com/photo-1552053831-71594a27632d?w=800", "October 2024", 45, "Event")
    )

    val sampleTimeCapsules = listOf(
        TimeCapsuleItem("tc1", "Graduation Memories 2024", "Locked until June 1, 2025", 210, 24, true, "https://images.unsplash.com/photo-1464822759023-fed622ff2c3b?w=600"),
        TimeCapsuleItem("tc2", "Letter to My Future Self", "Locked until Dec 31, 2025", 412, 12, true, "https://images.unsplash.com/photo-1501785888041-af3ef285b470?w=600")
    )

    val sampleStorage = StorageBreakdown()
}
