# WorkManager (Room) creates its database by reflection; R8 full mode strips the no-arg constructor.
-keep class * extends androidx.room.RoomDatabase { <init>(); }
