package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RepoDao {
  @Query("SELECT * FROM cached_repos WHERE cachedScope = :scope ORDER BY updatedAt DESC")
  fun observeReposByScope(scope: String): Flow<List<CachedRepoEntity>>

  @Query("SELECT * FROM cached_repos WHERE fullName = :fullName LIMIT 1")
  suspend fun getRepoByFullName(fullName: String): CachedRepoEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAll(repos: List<CachedRepoEntity>)

  @Query("DELETE FROM cached_repos WHERE fullName = :fullName")
  suspend fun deleteByFullName(fullName: String)

  @Query("DELETE FROM cached_repos")
  suspend fun clearAll()
}

@Dao
interface IssueDao {
  @Query("SELECT * FROM cached_issues WHERE repoFullName = :repoFullName ORDER BY updatedAt DESC")
  suspend fun getIssuesForRepo(repoFullName: String): List<CachedIssueEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAll(issues: List<CachedIssueEntity>)

  @Query("DELETE FROM cached_issues")
  suspend fun clearAll()
}

@Dao
interface FileContentDao {
  @Query("SELECT * FROM cached_files WHERE cacheKey = :key LIMIT 1")
  suspend fun getFile(key: String): CachedFileEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(file: CachedFileEntity)

  @Query("DELETE FROM cached_files")
  suspend fun clearAll()
}

@Dao
interface WorkflowRunDao {
  @Query("SELECT * FROM cached_workflow_runs WHERE repoFullName = :repoFullName ORDER BY runNumber DESC")
  suspend fun getRunsForRepo(repoFullName: String): List<CachedWorkflowRunEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAll(runs: List<CachedWorkflowRunEntity>)

  @Query("DELETE FROM cached_workflow_runs")
  suspend fun clearAll()
}

@Dao
interface SearchHistoryDao {
  @Query("SELECT * FROM search_history ORDER BY timestampMillis DESC LIMIT 15")
  fun observeRecentSearches(): Flow<List<SearchHistoryEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(item: SearchHistoryEntity)

  @Query("DELETE FROM search_history WHERE `query` = :query")
  suspend fun delete(query: String)

  @Query("DELETE FROM search_history")
  suspend fun clearAll()
}
