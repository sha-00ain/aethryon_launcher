package com.aethryon.launcher.di

import android.content.Context
import androidx.room.Room
import com.aethryon.launcher.data.db.AethryonDatabase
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
            .fallbackToDestructiveMigrationFrom(1)   // v1 was the pre-release M2 test build
            .build()
}
