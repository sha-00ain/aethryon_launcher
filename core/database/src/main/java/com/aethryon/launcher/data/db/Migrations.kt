package com.aethryon.launcher.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object Migrations {
    /** v1 (M1/M2 test build) -> v2: adds themes, profiles, icon overrides, usage buckets, notes, contact shortcuts, action cards. */
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("CREATE TABLE IF NOT EXISTS `themes` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `mode` TEXT NOT NULL, `config` TEXT NOT NULL)")
            db.execSQL("CREATE TABLE IF NOT EXISTS `profiles` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `kind` TEXT NOT NULL, `isDefault` INTEGER NOT NULL, `config` TEXT NOT NULL)")
            db.execSQL("CREATE TABLE IF NOT EXISTS `icon_overrides` (`key` TEXT NOT NULL, `type` TEXT NOT NULL, `value` TEXT NOT NULL, PRIMARY KEY(`key`))")
            db.execSQL("CREATE TABLE IF NOT EXISTS `usage_buckets` (`key` TEXT NOT NULL, `slot` INTEGER NOT NULL, `count` INTEGER NOT NULL, PRIMARY KEY(`key`, `slot`))")
            db.execSQL("CREATE TABLE IF NOT EXISTS `notes` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `text` TEXT NOT NULL, `time` INTEGER NOT NULL)")
            db.execSQL("CREATE TABLE IF NOT EXISTS `contact_shortcuts` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `number` TEXT NOT NULL)")
            db.execSQL("CREATE TABLE IF NOT EXISTS `action_cards` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `action` TEXT NOT NULL)")
        }
    }
}
