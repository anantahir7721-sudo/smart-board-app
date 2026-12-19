package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow
import java.util.UUID

@Entity(tableName = "boards")
data class BoardEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val backgroundName: String = BoardBackground.WHITE.name,
    val gridPatternName: String = GridPattern.GRID.name,
    val pageCount: Int = 1,
    val activePageIndex: Int = 0,
    val splitBoard: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "board_pages")
data class BoardPageEntity(
    @PrimaryKey val pageId: String,
    val boardId: String,
    val pageIndex: Int,
    val payloadJson: String,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Dao
interface BoardDao {
    @Query("SELECT * FROM boards ORDER BY updatedAt DESC")
    fun observeAllBoards(): Flow<List<BoardEntity>>

    @Query("SELECT * FROM boards WHERE id = :boardId LIMIT 1")
    suspend fun getBoard(boardId: String): BoardEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBoard(board: BoardEntity)

    @Query("DELETE FROM boards WHERE id = :boardId")
    suspend fun deleteBoard(boardId: String)

    @Query("SELECT * FROM board_pages WHERE boardId = :boardId ORDER BY pageIndex ASC")
    suspend fun getPagesForBoard(boardId: String): List<BoardPageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPage(page: BoardPageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPages(pages: List<BoardPageEntity>)

    @Query("DELETE FROM board_pages WHERE boardId = :boardId")
    suspend fun deletePagesForBoard(boardId: String)

    @Query("DELETE FROM board_pages WHERE pageId = :pageId")
    suspend fun deletePage(pageId: String)
}

@Database(
    entities = [BoardEntity::class, BoardPageEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class BoardDatabase : RoomDatabase() {
    abstract fun boardDao(): BoardDao

    companion object {
        @Volatile
        private var INSTANCE: BoardDatabase? = null

        fun getInstance(context: Context): BoardDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BoardDatabase::class.java,
                    "boardsync_local.db",
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

class BoardRepository(private val dao: BoardDao) {
    val allBoards: Flow<List<BoardEntity>> = dao.observeAllBoards()

    suspend fun loadBoardPages(boardId: String): List<BoardPageData> {
        val entities = dao.getPagesForBoard(boardId)
        if (entities.isEmpty()) {
            return listOf(BoardPageData(pageIndex = 0))
        }
        return entities.map {
            PageSerializer.deserializePage(it.pageId, it.pageIndex, it.payloadJson)
        }
    }

    suspend fun getBoard(boardId: String): BoardEntity? = dao.getBoard(boardId)

    suspend fun createBoard(
        title: String,
        background: BoardBackground,
        gridPattern: GridPattern,
        splitBoard: Boolean = false,
    ): Pair<BoardEntity, List<BoardPageData>> {
        val boardId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val board = BoardEntity(
            id = boardId,
            title = title,
            backgroundName = background.name,
            gridPatternName = gridPattern.name,
            pageCount = 1,
            activePageIndex = 0,
            splitBoard = splitBoard,
            createdAt = now,
            updatedAt = now,
        )
        val firstPage = BoardPageData(
            pageId = UUID.randomUUID().toString(),
            pageIndex = 0,
            background = background,
            gridPattern = gridPattern,
        )
        dao.upsertBoard(board)
        dao.upsertPage(
            BoardPageEntity(
                pageId = firstPage.pageId,
                boardId = boardId,
                pageIndex = 0,
                payloadJson = PageSerializer.serializePage(firstPage),
                updatedAt = now,
            )
        )
        return board to listOf(firstPage)
    }

    suspend fun saveBoardAndPages(
        board: BoardEntity,
        pages: List<BoardPageData>,
    ) {
        val now = System.currentTimeMillis()
        val activePage = pages.getOrNull(board.activePageIndex.coerceIn(0, (pages.size - 1).coerceAtLeast(0)))
        val updatedBoard = board.copy(
            pageCount = pages.size,
            backgroundName = (activePage?.background?.name ?: board.backgroundName),
            gridPatternName = (activePage?.gridPattern?.name ?: board.gridPatternName),
            updatedAt = now,
        )
        dao.upsertBoard(updatedBoard)
        dao.upsertPages(
            pages.mapIndexed { idx, p ->
                BoardPageEntity(
                    pageId = p.pageId,
                    boardId = board.id,
                    pageIndex = idx,
                    payloadJson = PageSerializer.serializePage(p.copy(pageIndex = idx)),
                    updatedAt = now,
                )
            }
        )
    }

    suspend fun saveSinglePage(boardId: String, page: BoardPageData, totalPages: Int, activeIndex: Int) {
        val now = System.currentTimeMillis()
        dao.upsertPage(
            BoardPageEntity(
                pageId = page.pageId,
                boardId = boardId,
                pageIndex = page.pageIndex,
                payloadJson = PageSerializer.serializePage(page),
                updatedAt = now,
            )
        )
        dao.getBoard(boardId)?.let { existing ->
            dao.upsertBoard(
                existing.copy(
                    pageCount = totalPages,
                    activePageIndex = activeIndex,
                    backgroundName = page.background.name,
                    gridPatternName = page.gridPattern.name,
                    updatedAt = now,
                )
            )
        }
    }

    suspend fun deletePage(pageId: String) = dao.deletePage(pageId)

    suspend fun renameBoard(boardId: String, newTitle: String) {
        dao.getBoard(boardId)?.let {
            dao.upsertBoard(it.copy(title = newTitle.trim().ifEmpty { it.title }, updatedAt = System.currentTimeMillis()))
        }
    }

    suspend fun duplicateBoard(boardId: String): BoardEntity? {
        val src = dao.getBoard(boardId) ?: return null
        val srcPages = dao.getPagesForBoard(boardId)
        val newBoardId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val copy = src.copy(
            id = newBoardId,
            title = "${src.title} Copy",
            createdAt = now,
            updatedAt = now,
        )
        dao.upsertBoard(copy)
        dao.upsertPages(
            srcPages.map {
                it.copy(
                    pageId = UUID.randomUUID().toString(),
                    boardId = newBoardId,
                    updatedAt = now,
                )
            }
        )
        return copy
    }

    suspend fun deleteBoard(boardId: String) {
        dao.deletePagesForBoard(boardId)
        dao.deleteBoard(boardId)
    }
}
