package persistencia;

import logica.*;
import javax.naming.Context;
import javax.naming.InitialContext;
import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

/**
 *
 * @author USUARIO
 */
public class EEstadoReserva {
    
    public EEstadoReserva() {
        
    }
    
    /**
     * Inserta un nuevo estado de reserva en la base de datos
     * @param nombreestadoreserva Nombre del estado
     * @param descripcionestadoreserva Descripción del estado
     * @return EstadoReserva creado o null si hay error
     */
    public EstadoReserva insertEstado(String nombreestadoreserva, String descripcionestadoreserva) {
        try {
            // Validar que los campos no estén vacíos
            if (nombreestadoreserva == null || nombreestadoreserva.trim().isEmpty() || 
                descripcionestadoreserva == null || descripcionestadoreserva.trim().isEmpty()) {
                return null;
            }
            
            Context ctx = new InitialContext();
            DataSource ds = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
            
            try (Connection con = ds.getConnection()) {
                // Verificar si ya existe un estado con ese nombre
                String checkSql = "SELECT COUNT(*) FROM estadoreserva WHERE nombreestadoreserva = ?";
                try (PreparedStatement checkPs = con.prepareStatement(checkSql)) {
                    checkPs.setString(1, nombreestadoreserva);
                    try (ResultSet rs = checkPs.executeQuery()) {
                        if (rs.next() && rs.getInt(1) > 0) {
                            return null; // Ya existe
                        }
                    }
                }
                
                // Insertar el nuevo estado
                String sql = "INSERT INTO estadoreserva (nombreestadoreserva, descripcionestadoreserva) VALUES (?, ?)";
                try (PreparedStatement ps = con.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, nombreestadoreserva);
                    ps.setString(2, descripcionestadoreserva);
                    
                    int result = ps.executeUpdate();
                    if (result > 0) {
                        try (ResultSet generatedKeys = ps.getGeneratedKeys()) {
                            if (generatedKeys.next()) {
                                int id = generatedKeys.getInt(1);
                                EstadoReserva estado = new EstadoReserva();
                                estado.pkidestadoreserva = id;
                                estado.nombreestadoreserva = nombreestadoreserva;
                                estado.descripcionestadoreserva = descripcionestadoreserva;
                                return estado;
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }
    
    /**
     * Actualiza un estado de reserva existente
     * @param idEstado ID del estado a actualizar
     * @param nombreestadoreserva Nuevo nombre del estado
     * @param descripcionestadoreserva Nueva descripción del estado
     * @return true si se actualizó correctamente, false en caso contrario
     */
    public boolean updateEstado(int idEstado, String nombreestadoreserva, String descripcionestadoreserva) {
        try {
            Context ctx = new InitialContext();
            DataSource ds = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
            
            try (Connection con = ds.getConnection()) {
                // Verificar si el estado existe y obtener valores actuales si es necesario
                String selectSql = "SELECT * FROM estadoreserva WHERE pkidestadoreserva = ?";
                try (PreparedStatement ps = con.prepareStatement(selectSql)) {
                    ps.setInt(1, idEstado);
                    
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            // Si no se proporcionan nuevos valores, mantener los actuales
                            if (nombreestadoreserva == null || nombreestadoreserva.trim().isEmpty()) {
                                nombreestadoreserva = rs.getString("nombreestadoreserva");
                            }
                            if (descripcionestadoreserva == null || descripcionestadoreserva.trim().isEmpty()) {
                                descripcionestadoreserva = rs.getString("descripcionestadoreserva");
                            }
                        } else {
                            return false; // No existe el estado
                        }
                    }
                }
                
                // Actualizar el estado
                String updateSql = "UPDATE estadoreserva SET nombreestadoreserva = ?, descripcionestadoreserva = ? WHERE pkidestadoreserva = ?";
                try (PreparedStatement ps = con.prepareStatement(updateSql)) {
                    ps.setString(1, nombreestadoreserva);
                    ps.setString(2, descripcionestadoreserva);
                    ps.setInt(3, idEstado);
                    
                    int result = ps.executeUpdate();
                    return result > 0;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }
    
    /**
     * Busca un estado de reserva por ID o nombre
     * @param busqueda ID o nombre del estado a buscar
     * @return EstadoReserva encontrado o null si no existe
     */
    public EstadoReserva selectEstado(String busqueda) {
        try {
            Context ctx = new InitialContext();
            DataSource ds = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
            
            try (Connection con = ds.getConnection()) {
                String sql = "SELECT * FROM estadoreserva WHERE pkidestadoreserva = ? OR nombreestadoreserva LIKE ?";
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    try {
                        int estadoId = Integer.parseInt(busqueda);
                        ps.setInt(1, estadoId);
                    } catch (NumberFormatException e) {
                        ps.setInt(1, -1);
                    }
                    
                    ps.setString(2, "%" + busqueda + "%");
                    
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            EstadoReserva estado = new EstadoReserva();
                            estado.pkidestadoreserva = rs.getInt("pkidestadoreserva");
                            estado.nombreestadoreserva = rs.getString("nombreestadoreserva");
                            estado.descripcionestadoreserva = rs.getString("descripcionestadoreserva");
                            return estado;
                        }
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }
    
    /**
     * Busca un estado de reserva por ID específico
     * @param idEstado ID del estado a buscar
     * @return EstadoReserva encontrado o null si no existe
     */
    public EstadoReserva selectEstadoPorId(int idEstado) {
        try {
            Context ctx = new InitialContext();
            DataSource ds = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
            
            try (Connection con = ds.getConnection()) {
                String sql = "SELECT * FROM estadoreserva WHERE pkidestadoreserva = ?";
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setInt(1, idEstado);
                    
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            EstadoReserva estado = new EstadoReserva();
                            estado.pkidestadoreserva = rs.getInt("pkidestadoreserva");
                            estado.nombreestadoreserva = rs.getString("nombreestadoreserva");
                            estado.descripcionestadoreserva = rs.getString("descripcionestadoreserva");
                            return estado;
                        }
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }
    
    /**
     * Elimina un estado de reserva por ID
     * @param idEstado ID del estado a eliminar
     * @return true si se eliminó correctamente, false en caso contrario
     */
    public boolean deleteEstado(int idEstado) {
        try {
            Context ctx = new InitialContext();
            DataSource ds = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
            
            try (Connection con = ds.getConnection()) {
                // Verificar si hay reservas con este estado
                String checkSql = "SELECT COUNT(*) FROM reserva WHERE fkidestadoreserva = ?";
                try (PreparedStatement checkPs = con.prepareStatement(checkSql)) {
                    checkPs.setInt(1, idEstado);
                    try (ResultSet rs = checkPs.executeQuery()) {
                        if (rs.next() && rs.getInt(1) > 0) {
                            return false; // No se puede eliminar porque hay reservas con este estado
                        }
                    }
                }
                
                // Eliminar el estado
                String sql = "DELETE FROM estadoreserva WHERE pkidestadoreserva = ?";
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setInt(1, idEstado);
                    
                    int result = ps.executeUpdate();
                    return result > 0;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }
    
    /**
     * Obtiene todos los estados de reserva
     * @return Lista de todos los estados de reserva
     */
    public List<EstadoReserva> selectAllEstados() {
        List<EstadoReserva> estados = new ArrayList<>();
        try {
            Context ctx = new InitialContext();
            DataSource ds = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
            
            try (Connection con = ds.getConnection()) {
                String sql = "SELECT * FROM estadoreserva ORDER BY pkidestadoreserva";
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            EstadoReserva estado = new EstadoReserva();
                            estado.pkidestadoreserva = rs.getInt("pkidestadoreserva");
                            estado.nombreestadoreserva = rs.getString("nombreestadoreserva");
                            estado.descripcionestadoreserva = rs.getString("descripcionestadoreserva");
                            estados.add(estado);
                        }
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return estados;
    }
    
    /**
     * Verifica si existe un estado con el nombre dado
     * @param nombreEstado Nombre del estado a verificar
     * @return true si existe, false en caso contrario
     */
    public boolean selectexisteEstado(String nombreEstado) {
        try {
            Context ctx = new InitialContext();
            DataSource ds = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
            
            try (Connection con = ds.getConnection()) {
                String sql = "SELECT COUNT(*) FROM estadoreserva WHERE nombreestadoreserva = ?";
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setString(1, nombreEstado);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            return rs.getInt(1) > 0;
                        }
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }
    
    /**
     * Verifica si un estado puede ser eliminado (no tiene reservas asociadas)
     * @param idEstado ID del estado a verificar
     * @return true si puede ser eliminado, false en caso contrario
     */
    public boolean deletepuedeEliminarEstado(int idEstado) {
        try {
            Context ctx = new InitialContext();
            DataSource ds = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
            
            try (Connection con = ds.getConnection()) {
                String sql = "SELECT COUNT(*) FROM reserva WHERE fkidestadoreserva = ?";
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setInt(1, idEstado);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            return rs.getInt(1) == 0;
                        }
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }
    
    
    
    
}