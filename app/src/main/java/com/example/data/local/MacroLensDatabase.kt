package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
  entities = [
    UserProfileEntity::class,
    WeightReadingEntity::class,
    FoodLogEntity::class,
    WorkoutLogEntity::class,
    SavedFoodEntity::class,
    SavedMealEntity::class,
    DayScheduleEntity::class,
    WaterLogEntity::class,
    CoachMessageEntity::class,
  ],
  version = 1,
  exportSchema = false,
)
abstract class MacroLensDatabase : RoomDatabase() {
  abstract fun dao(): MacroLensDao

  companion object {
    @Volatile
    private var INSTANCE: MacroLensDatabase? = null

    fun getInstance(context: Context): MacroLensDatabase {
      return INSTANCE ?: synchronized(this) {
        val instance = Room.databaseBuilder(
          context.applicationContext,
          MacroLensDatabase::class.java,
          "macrolens_local.db",
        )
          .addCallback(object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
              super.onCreate(db)
              CoroutineScope(Dispatchers.IO).launch {
                val dao = getInstance(context).dao()
                if (dao.countSavedFoods() == 0) {
                  dao.insertSavedFoods(IndianFoodSeedData.defaultSavedFoods)
                }
                if (dao.countSavedMeals() == 0) {
                  dao.insertSavedMeals(IndianFoodSeedData.defaultSavedMeals)
                }
              }
            }
          })
          .build()
        INSTANCE = instance
        instance
      }
    }
  }
}
