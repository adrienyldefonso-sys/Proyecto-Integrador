package com.yldefonso.ojodchakra.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.yldefonso.ojodchakra.data.model.PronosticoDia
import kotlinx.coroutines.flow.Flow

@Dao
interface PronosticoDao {

    @Query("SELECT * FROM pronosticos WHERE parcela_id = :parcelaId ORDER BY dia ASC")
    fun observarDeParcela(parcelaId: String): Flow<List<PronosticoDia>>

    @Query("DELETE FROM pronosticos WHERE parcela_id = :parcelaId")
    suspend fun borrarDeParcela(parcelaId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(dias: List<PronosticoDia>)
}
