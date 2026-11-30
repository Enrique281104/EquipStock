package edu.sv.ues.dam235.equipstock.database;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import java.util.List;

@Dao
public interface MantenimientoDao {

    /**
     * estado: "" (todos), COMPLETADO, EN_PROCESO o VENCIDO.
     * Vencido = En Proceso con fecha anterior a hoy.
     * tecnicoId y equipoLocalId: 0 significa "sin filtro".
     */
    @Query("SELECT m.*, e.nombre AS equipoNombre, e.numeroSerie AS equipoSerie, "
            + "e.codigoActivo AS equipoCodigo, c.icono AS equipoCategoriaIcono, "
            + "u.nombre AS equipoUbicacion "
            + "FROM mantenimientos m "
            + "LEFT JOIN equipos e ON e.localId = m.equipoLocalId "
            + "LEFT JOIN categorias c ON c.localId = e.categoriaLocalId "
            + "LEFT JOIN ubicaciones u ON u.localId = e.ubicacionLocalId "
            + "WHERE m.syncStatus <> 'PENDING_DELETE' AND (:tecnicoId = 0 OR m.tecnicoId = :tecnicoId) "
            + "AND (:equipoLocalId = 0 OR m.equipoLocalId = :equipoLocalId) "
            + "AND (:estado = '' "
            + "  OR (:estado = 'COMPLETADO' AND m.estado = 'COMPLETADO') "
            + "  OR (:estado = 'EN_PROCESO' AND m.estado = 'EN_PROCESO' "
            + "      AND (m.fechaProgramada IS NULL OR m.fechaProgramada >= :hoy)) "
            + "  OR (:estado = 'VENCIDO' AND m.estado = 'EN_PROCESO' "
            + "      AND m.fechaProgramada < :hoy)) "
            + "AND (:texto = '' OR e.nombre LIKE '%' || :texto || '%' "
            + "  OR e.numeroSerie LIKE '%' || :texto || '%' "
            + "  OR e.codigoActivo LIKE '%' || :texto || '%') "
            + "ORDER BY m.fechaProgramada DESC, m.localId DESC")
    LiveData<List<MantenimientoConDetalle>> buscar(String texto, String estado,
                                                   long tecnicoId, long equipoLocalId,
                                                   String hoy);

    @Query("SELECT m.*, e.nombre AS equipoNombre, e.numeroSerie AS equipoSerie, "
            + "e.codigoActivo AS equipoCodigo, c.icono AS equipoCategoriaIcono, "
            + "u.nombre AS equipoUbicacion "
            + "FROM mantenimientos m "
            + "LEFT JOIN equipos e ON e.localId = m.equipoLocalId "
            + "LEFT JOIN categorias c ON c.localId = e.categoriaLocalId "
            + "LEFT JOIN ubicaciones u ON u.localId = e.ubicacionLocalId "
            + "WHERE m.localId = :localId")
    LiveData<MantenimientoConDetalle> observarDetalle(long localId);

    @Query("SELECT "
            + "COALESCE(SUM(CASE WHEN estado = 'COMPLETADO' THEN 1 ELSE 0 END), 0) AS completados, "
            + "COALESCE(SUM(CASE WHEN estado = 'EN_PROCESO' "
            + "  AND (fechaProgramada IS NULL OR fechaProgramada >= :hoy) THEN 1 ELSE 0 END), 0) "
            + "  AS enProceso, "
            + "COALESCE(SUM(CASE WHEN estado = 'EN_PROCESO' AND fechaProgramada < :hoy "
            + "  THEN 1 ELSE 0 END), 0) AS vencidos "
            + "FROM mantenimientos WHERE syncStatus <> 'PENDING_DELETE' AND (:tecnicoId = 0 OR tecnicoId = :tecnicoId)")
    LiveData<ResumenMantenimientos> resumen(long tecnicoId, String hoy);

    @Query("SELECT * FROM mantenimientos WHERE equipoLocalId = :equipoLocalId "
            + "AND syncStatus <> 'PENDING_DELETE' "
            + "ORDER BY fechaProgramada DESC, localId DESC LIMIT :limite")
    LiveData<List<MantenimientoEntity>> ultimosDeEquipo(long equipoLocalId, int limite);

    @Query("SELECT COUNT(*) FROM mantenimientos WHERE syncStatus <> 'SYNCED'")
    LiveData<Integer> contarPendientes();

    @Query("SELECT * FROM mantenimientos WHERE localId = :id")
    MantenimientoEntity porLocalId(long id);

    @Query("SELECT * FROM mantenimientos WHERE serverId = :id")
    MantenimientoEntity porServerId(long id);

    @Query("SELECT * FROM mantenimientos WHERE syncStatus <> 'SYNCED' ORDER BY localId")
    List<MantenimientoEntity> pendientes();

    @Query("SELECT * FROM mantenimientos WHERE syncStatus = 'SYNCED' AND serverId IS NOT NULL")
    List<MantenimientoEntity> sincronizados();

    @Query("SELECT COUNT(*) FROM mantenimientos WHERE notificar = 1 "
            + "AND tecnicoId = :tecnicoId AND estado = 'EN_PROCESO' "
            + "AND syncStatus <> 'PENDING_DELETE'")
    int contarNuevosPara(long tecnicoId);

    @Query("UPDATE mantenimientos SET notificar = 0 WHERE notificar = 1")
    void limpiarNuevos();

    @Query("SELECT COUNT(*) FROM mantenimientos WHERE estado = 'EN_PROCESO' "
            + "AND fechaProgramada < :hoy "
            + "AND syncStatus <> 'PENDING_DELETE' "
            + "AND (:tecnicoId = 0 OR tecnicoId = :tecnicoId)")
    int contarVencidosAhora(long tecnicoId, String hoy);

    @Query("SELECT COUNT(*) FROM mantenimientos WHERE estado = 'EN_PROCESO' "
            + "AND fechaProgramada = :hoy "
            + "AND syncStatus <> 'PENDING_DELETE' "
            + "AND (:tecnicoId = 0 OR tecnicoId = :tecnicoId)")
    int contarDeHoyAhora(long tecnicoId, String hoy);

    @Insert
    long insertar(MantenimientoEntity m);

    @Update
    void actualizar(MantenimientoEntity m);

    @Query("DELETE FROM mantenimientos WHERE localId = :id")
    void borrar(long id);
}