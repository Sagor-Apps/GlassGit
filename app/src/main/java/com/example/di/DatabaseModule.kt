package com.example.di

import android.content.Context
import androidx.room.Room
import com.example.data.local.AppDatabase
import com.example.data.local.FileContentDao
import com.example.data.local.IssueDao
import com.example.data.local.RepoDao
import com.example.data.local.SearchHistoryDao
import com.example.data.local.WorkflowRunDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

  @Provides
  @Singleton
  fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase =
    Room.databaseBuilder(context, AppDatabase::class.java, "glassgit_cache.db")
      .fallbackToDestructiveMigration(dropAllTables = true)
      .build()

  @Provides
  fun provideRepoDao(db: AppDatabase): RepoDao = db.repoDao()

  @Provides
  fun provideIssueDao(db: AppDatabase): IssueDao = db.issueDao()

  @Provides
  fun provideFileContentDao(db: AppDatabase): FileContentDao = db.fileContentDao()

  @Provides
  fun provideWorkflowRunDao(db: AppDatabase): WorkflowRunDao = db.workflowRunDao()

  @Provides
  fun provideSearchHistoryDao(db: AppDatabase): SearchHistoryDao = db.searchHistoryDao()
}
