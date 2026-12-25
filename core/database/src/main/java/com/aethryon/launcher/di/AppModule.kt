package com.aethryon.launcher.di

import android.content.Context
import androidx.room.Room
import com.aethryon.launcher.data.db.AethryonDatabase
import com.aethryon.launcher.data.db.Migrations
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): AethryonDatabase =
        Room.databaseBuilder(context, AethryonDatabase::class.java, "aethryon.db")
            .addMigrations(Migrations.MIGRATION_1_2)
            .build()
}
