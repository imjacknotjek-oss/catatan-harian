package com.jackmiller.com
import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName="records", indices=[Index("dayKey"),Index("type")])
data class RecordEntity(@PrimaryKey(autoGenerate=true) val id:Long=0,val type:String,val title:String,val note:String="",val amount:Long=0,val km:Double=0.0,val liters:Double=0.0,val start:String="",val end:String="",val dayKey:String,val createdAt:Long=System.currentTimeMillis())
@Dao interface RecordDao {
 @Query("SELECT * FROM records ORDER BY createdAt DESC") fun all():Flow<List<RecordEntity>>
 @Query("SELECT COALESCE(SUM(amount),0) FROM records WHERE type IN ('INCOME','TOPUP')") fun income():Flow<Long>
 @Query("SELECT COALESCE(SUM(amount),0) FROM records WHERE type IN ('EXPENSE','TRIP')") fun expense():Flow<Long>
 @Query("SELECT * FROM records WHERE dayKey=:day ORDER BY createdAt DESC") fun day(day:String):Flow<List<RecordEntity>>
 @Query("SELECT * FROM records ORDER BY createdAt ASC") suspend fun snapshot():List<RecordEntity>
 @Insert suspend fun addAll(rows:List<RecordEntity>)
 @Transaction suspend fun replaceAll(rows:List<RecordEntity>) { clear(); if(rows.isNotEmpty()) addAll(rows) }
 @Insert suspend fun add(r:RecordEntity):Long
 @Update suspend fun update(r:RecordEntity)
 @Delete suspend fun delete(r:RecordEntity)
 @Query("DELETE FROM records") suspend fun clear()
}
@Database(entities=[RecordEntity::class],version=1,exportSchema=false)
abstract class AppDatabase:RoomDatabase(){
 abstract fun records():RecordDao
 companion object { @Volatile private var db:AppDatabase?=null; fun get(c:Context)=db?: synchronized(this){db?:Room.databaseBuilder(c.applicationContext,AppDatabase::class.java,"catatan.db").build().also{db=it}} }
}