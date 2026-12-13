package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ProjectEntity::class,
        ExportRecordEntity::class,
        MediaClipEntity::class,
        TimelineTrackItemEntity::class,
    ],
    version = 12,
    exportSchema = false,
)
abstract class NccProDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun exportRecordDao(): ExportRecordDao
    abstract fun mediaClipDao(): MediaClipDao
    abstract fun timelineTrackItemDao(): TimelineTrackItemDao

    companion object {
        @Volatile
        private var INSTANCE: NccProDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `media_clips` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `projectId` INTEGER NOT NULL,
                        `uri` TEXT NOT NULL,
                        `displayName` TEXT NOT NULL,
                        `mediaType` TEXT NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `width` INTEGER NOT NULL,
                        `height` INTEGER NOT NULL,
                        `rotationDegrees` INTEGER NOT NULL,
                        `fileSizeBytes` INTEGER NOT NULL,
                        `hasAudio` INTEGER NOT NULL,
                        `orderIndex` INTEGER NOT NULL,
                        `addedAtMs` INTEGER NOT NULL,
                        FOREIGN KEY(`projectId`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_media_clips_projectId` ON `media_clips` (`projectId`)"
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `media_clips` ADD COLUMN `sourceDurationMs` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `media_clips` ADD COLUMN `trimStartMs` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `media_clips` ADD COLUMN `trimEndMs` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `media_clips` ADD COLUMN `cropLeft` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `media_clips` ADD COLUMN `cropTop` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `media_clips` ADD COLUMN `cropRight` REAL NOT NULL DEFAULT 1.0")
                db.execSQL("ALTER TABLE `media_clips` ADD COLUMN `cropBottom` REAL NOT NULL DEFAULT 1.0")
                db.execSQL("ALTER TABLE `media_clips` ADD COLUMN `transitionType` TEXT NOT NULL DEFAULT 'none'")
                db.execSQL("ALTER TABLE `media_clips` ADD COLUMN `transitionDurationMs` INTEGER NOT NULL DEFAULT 400")
                db.execSQL("UPDATE `media_clips` SET `sourceDurationMs` = `durationMs`, `trimEndMs` = `durationMs`")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `timeline_track_items` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `projectId` INTEGER NOT NULL,
                        `trackType` TEXT NOT NULL,
                        `label` TEXT NOT NULL,
                        `content` TEXT NOT NULL,
                        `startMs` INTEGER NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `posX` REAL NOT NULL,
                        `posY` REAL NOT NULL,
                        `scale` REAL NOT NULL,
                        `volume` REAL NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        FOREIGN KEY(`projectId`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_timeline_track_items_projectId` ON `timeline_track_items` (`projectId`)"
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `media_clips` ADD COLUMN `brightness` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `media_clips` ADD COLUMN `contrast` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `media_clips` ADD COLUMN `saturation` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `media_clips` ADD COLUMN `exposure` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `media_clips` ADD COLUMN `temperature` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `media_clips` ADD COLUMN `tint` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `media_clips` ADD COLUMN `sharpness` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `media_clips` ADD COLUMN `highlights` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `media_clips` ADD COLUMN `shadows` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `media_clips` ADD COLUMN `blurRadius` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `media_clips` ADD COLUMN `opacity` REAL NOT NULL DEFAULT 1.0")
                db.execSQL("ALTER TABLE `media_clips` ADD COLUMN `editRotationDegrees` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `media_clips` ADD COLUMN `flipHorizontal` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `media_clips` ADD COLUMN `flipVertical` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `media_clips` ADD COLUMN `speed` REAL NOT NULL DEFAULT 1.0")
                db.execSQL("ALTER TABLE `media_clips` ADD COLUMN `isReversed` INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `media_clips` ADD COLUMN `volume` REAL NOT NULL DEFAULT 1.0")
                db.execSQL("ALTER TABLE `media_clips` ADD COLUMN `isMuted` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `media_clips` ADD COLUMN `fadeInMs` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `media_clips` ADD COLUMN `fadeOutMs` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `media_clips` ADD COLUMN `noiseReductionLevel` REAL NOT NULL DEFAULT 0.0")

                db.execSQL("ALTER TABLE `timeline_track_items` ADD COLUMN `isMuted` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `timeline_track_items` ADD COLUMN `fadeInMs` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `timeline_track_items` ADD COLUMN `fadeOutMs` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `timeline_track_items` ADD COLUMN `noiseReductionLevel` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `timeline_track_items` ADD COLUMN `waveformPeaks` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `timeline_track_items` ADD COLUMN `originalContent` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `timeline_track_items` ADD COLUMN `audioCategory` TEXT NOT NULL DEFAULT 'music'")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `timeline_track_items` ADD COLUMN `fontId` TEXT NOT NULL DEFAULT 'space_grotesk'")
                db.execSQL("ALTER TABLE `timeline_track_items` ADD COLUMN `fontSizeSp` REAL NOT NULL DEFAULT 20.0")
                db.execSQL("ALTER TABLE `timeline_track_items` ADD COLUMN `textColorArgb` INTEGER NOT NULL DEFAULT 4294967295")
                db.execSQL("ALTER TABLE `timeline_track_items` ADD COLUMN `strokeColorArgb` INTEGER NOT NULL DEFAULT 4278190080")
                db.execSQL("ALTER TABLE `timeline_track_items` ADD COLUMN `strokeWidth` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `timeline_track_items` ADD COLUMN `shadowEnabled` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE `timeline_track_items` ADD COLUMN `bgColorArgb` INTEGER NOT NULL DEFAULT 4278651928")
                db.execSQL("ALTER TABLE `timeline_track_items` ADD COLUMN `bgAlpha` REAL NOT NULL DEFAULT 0.72")
                db.execSQL("ALTER TABLE `timeline_track_items` ADD COLUMN `animationType` TEXT NOT NULL DEFAULT 'fade_in'")
                db.execSQL("ALTER TABLE `timeline_track_items` ADD COLUMN `rotationDegrees` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `timeline_track_items` ADD COLUMN `isSubtitle` INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `media_clips` ADD COLUMN `filterId` TEXT NOT NULL DEFAULT 'none'")
                db.execSQL("ALTER TABLE `media_clips` ADD COLUMN `filterIntensity` REAL NOT NULL DEFAULT 1.0")
                db.execSQL("ALTER TABLE `media_clips` ADD COLUMN `effectId` TEXT NOT NULL DEFAULT 'none'")
                db.execSQL("ALTER TABLE `media_clips` ADD COLUMN `effectIntensity` REAL NOT NULL DEFAULT 0.8")
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `export_records` ADD COLUMN `codecLabel` TEXT NOT NULL DEFAULT 'MP4 · H.264'")
                db.execSQL("ALTER TABLE `export_records` ADD COLUMN `audioBitrateKbps` INTEGER NOT NULL DEFAULT 192")
                db.execSQL("ALTER TABLE `export_records` ADD COLUMN `qualityPreset` TEXT NOT NULL DEFAULT 'High'")
                db.execSQL("ALTER TABLE `export_records` ADD COLUMN `status` TEXT NOT NULL DEFAULT 'completed'")
                db.execSQL("ALTER TABLE `export_records` ADD COLUMN `errorMessage` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `export_records` ADD COLUMN `savedToGalleryUri` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `export_records` ADD COLUMN `aspectRatio` TEXT NOT NULL DEFAULT '9:16'")
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `media_clips` ADD COLUMN `speedCurveData` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `timeline_track_items` ADD COLUMN `cutoutStyleId` TEXT NOT NULL DEFAULT 'none'")
                db.execSQL("ALTER TABLE `timeline_track_items` ADD COLUMN `cutoutAccentArgb` INTEGER NOT NULL DEFAULT 4278255615")
                db.execSQL("ALTER TABLE `timeline_track_items` ADD COLUMN `cutoutMotionId` TEXT NOT NULL DEFAULT 'none'")
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `timeline_track_items` ADD COLUMN `cartoonPayload` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `timeline_track_items` ADD COLUMN `zOrder` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `timeline_track_items` ADD COLUMN `flipHorizontal` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `timeline_track_items` ADD COLUMN `isLocked` INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `timeline_track_items` ADD COLUMN `threeDPayload` TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `media_clips` ADD COLUMN `maskData` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `media_clips` ADD COLUMN `keyframesData` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `media_clips` ADD COLUMN `removeBgData` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `timeline_track_items` ADD COLUMN `opacity` REAL NOT NULL DEFAULT 1.0")
                db.execSQL("ALTER TABLE `timeline_track_items` ADD COLUMN `blendMode` TEXT NOT NULL DEFAULT 'normal'")
                db.execSQL("ALTER TABLE `timeline_track_items` ADD COLUMN `maskData` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `timeline_track_items` ADD COLUMN `keyframesData` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `timeline_track_items` ADD COLUMN `removeBgData` TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): NccProDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NccProDatabase::class.java,
                    "ncc_pro_studio.db",
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9,
                        MIGRATION_9_10,
                        MIGRATION_10_11,
                        MIGRATION_11_12,
                    )
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
