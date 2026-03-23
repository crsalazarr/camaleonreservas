package persistencia;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.sql.DataSource;
import logica.Tipoevento;

public class ETipoevento {

    /**
     * Obtiene todos los tipos de evento con estado ACTIVO desde la base de datos
     * @return Lista de Tipoevento activos
     */
    public List<Tipoevento> selectTiposEventoActivos() {
        Connection con = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<Tipoevento> tiposEvento = new ArrayList<>();
        
        try {
            Context ctx = new InitialContext();
            DataSource ds = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
            con = ds.getConnection();
            
            // Consulta SQL que filtra solo los tipos de evento ACTIVOS
            String sql = "SELECT pkidtipoevento, nombretipoevento, descripciontipoevento, estadotipoevento " +
                         "FROM tipoevento WHERE estadotipoevento = 'ACTIVO'";
            ps = con.prepareStatement(sql);
            rs = ps.executeQuery();
            
            while (rs.next()) {
                Tipoevento tipo = new Tipoevento();
                tipo.pkidtipoevento = rs.getInt("pkidtipoevento");
                tipo.nombretipoevento = rs.getString("nombretipoevento");
                tipo.descripciontipoevento = rs.getString("descripciontipoevento");
                tipo.estadotipoevento = rs.getString("estadotipoevento");
                tiposEvento.add(tipo);
            }
            
        } catch (NamingException | SQLException e) {
            System.err.println("Error al obtener tipos de evento activos: " + e.getMessage());
            e.printStackTrace();
        } finally {
            cerrarRecursos(con, ps, rs);
        }
        
        return tiposEvento;
    }

    /**
     * Método privado para cerrar recursos de base de datos
     */
  
        public Tipoevento selecttipoEvento(String busqueda) {
        Connection con = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        Tipoevento tipoEvento = null;
        
        try {
            Context ctx = new InitialContext();
            DataSource ds = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
            con = ds.getConnection();
            
            String sql = "SELECT * FROM tipoevento WHERE pkidtipoevento = ? OR nombretipoevento LIKE ?";
            ps = con.prepareStatement(sql);
            
            // Intentar convertir a entero si es un ID
            try {
                int eventoId = Integer.parseInt(busqueda);
                ps.setInt(1, eventoId);
            } catch (NumberFormatException e) {
                ps.setInt(1, -1); // ID inválido que no existirá
            }
            
            ps.setString(2, "%" + busqueda + "%");
            
            rs = ps.executeQuery();
            if (rs.next()) {
                tipoEvento = new Tipoevento();
                tipoEvento.pkidtipoevento = rs.getInt("pkidtipoevento");
                tipoEvento.nombretipoevento = rs.getString("nombretipoevento");
                tipoEvento.descripciontipoevento = rs.getString("descripciontipoevento");
                tipoEvento.estadotipoevento = rs.getString("estadotipoevento");
            }
        } catch (NamingException | SQLException e) {
            System.err.println("Error al buscar el tipo de evento: " + e.getMessage());
            e.printStackTrace();
        } finally {
            cerrarRecursos(con, ps, rs);
        }
        
        return tipoEvento;
    }

    /**
     * Agrega un nuevo tipo de evento a la base de datos
     * @param nombreEvento nombre del tipo de evento
     * @param descripcionEvento descripción del tipo de evento
     * @return mensaje con el resultado de la operación
     */
    public String inserrtipoEvento(String nombreEvento, String descripcionEvento) {
        Connection con = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        String mensaje = null;
        
        if (nombreEvento == null || nombreEvento.trim().isEmpty() || 
            descripcionEvento == null || descripcionEvento.trim().isEmpty()) {
            return "Todos los campos son obligatorios";
        }
        
        try {
            Context ctx = new InitialContext();
            DataSource ds = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
            con = ds.getConnection();
            
            // Primero verificamos si ya existe un evento con ese nombre
            String checkSql = "SELECT COUNT(*) FROM tipoevento WHERE nombretipoevento = ?";
            ps = con.prepareStatement(checkSql);
            ps.setString(1, nombreEvento);
            rs = ps.executeQuery();
            
            if (rs.next() && rs.getInt(1) > 0) {
                return "Ya existe un tipo de evento con ese nombre";
            }
            
            cerrarRecursos(null, ps, rs);
            
            // Si no existe, lo insertamos
            String sql = "INSERT INTO tipoevento (nombretipoevento, descripciontipoevento, estadotipoevento) VALUES (?, ?, 'ACTIVO')";
            ps = con.prepareStatement(sql);
            ps.setString(1, nombreEvento);
            ps.setString(2, descripcionEvento);
            
            int result = ps.executeUpdate();
            if (result > 0) {
                mensaje = "Tipo de evento agregado correctamente";
            } else {
                mensaje = "No se pudo agregar el tipo de evento";
            }
        } catch (NamingException | SQLException e) {
            System.err.println("Error al agregar el tipo de evento: " + e.getMessage());
            e.printStackTrace();
            mensaje = "Error al agregar el tipo de evento: " + e.getMessage();
        } finally {
            cerrarRecursos(con, ps, rs);
        }
        
        return mensaje;
    }

    /**
     * Actualiza un tipo de evento existente
     * @param idEvento ID del tipo de evento a actualizar
     * @param nombreEvento nuevo nombre (o null para no modificar)
     * @param descripcionEvento nueva descripción (o null para no modificar)
     * @param estadoEvento nuevo estado (o null para no modificar)
     * @return mensaje con el resultado de la operación
     */
    public String updatetipoEvento(String idEvento, String nombreEvento, String descripcionEvento, String estadoEvento) {
        Connection con = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        String mensaje = null;
        
        if (idEvento == null || idEvento.trim().isEmpty()) {
            return "Se requiere el ID del tipo de evento para actualizar";
        }
        
        try {
            Context ctx = new InitialContext();
            DataSource ds = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
            con = ds.getConnection();
            
            // Primero verificamos si el evento existe y obtenemos sus valores actuales
            String selectSql = "SELECT * FROM tipoevento WHERE pkidtipoevento = ?";
            ps = con.prepareStatement(selectSql);
            ps.setInt(1, Integer.parseInt(idEvento));
            rs = ps.executeQuery();
            
            if (!rs.next()) {
                return "No se encontró el tipo de evento con ID: " + idEvento;
            }
            
            // Si algún campo no se proporciona, conservamos el valor actual
            if (nombreEvento == null || nombreEvento.trim().isEmpty()) {
                nombreEvento = rs.getString("nombretipoevento");
            }
            if (descripcionEvento == null || descripcionEvento.trim().isEmpty()) {
                descripcionEvento = rs.getString("descripciontipoevento");
            }
            if (estadoEvento == null || estadoEvento.trim().isEmpty()) {
                estadoEvento = rs.getString("estadotipoevento");
            }
            
            cerrarRecursos(null, ps, rs);
            
            // Ahora actualizamos con los valores existentes o nuevos
            String updateSql = "UPDATE tipoevento SET nombretipoevento = ?, descripciontipoevento = ?, estadotipoevento = ? WHERE pkidtipoevento = ?";
            ps = con.prepareStatement(updateSql);
            ps.setString(1, nombreEvento);
            ps.setString(2, descripcionEvento);
            ps.setString(3, estadoEvento);
            ps.setInt(4, Integer.parseInt(idEvento));
            
            int result = ps.executeUpdate();
            if (result > 0) {
                mensaje = "Tipo de evento actualizado correctamente";
            } else {
                mensaje = "No se pudo actualizar el tipo de evento";
            }
        } catch (NamingException | SQLException e) {
            System.err.println("Error al actualizar el tipo de evento: " + e.getMessage());
            e.printStackTrace();
            mensaje = "Error al actualizar el tipo de evento: " + e.getMessage();
        } finally {
            cerrarRecursos(con, ps, rs);
        }
        
        return mensaje;
    }

    /**
     * Elimina un tipo de evento si no está siendo utilizado
     * @param idEvento ID del tipo de evento a eliminar
     * @return mensaje con el resultado de la operación
     */
    public String deletetipoEvento(String idEvento) {
        Connection con = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        String mensaje = null;
        
        if (idEvento == null || idEvento.trim().isEmpty()) {
            return "Se requiere el ID del tipo de evento para eliminarlo";
        }
        
        try {
            Context ctx = new InitialContext();
            DataSource ds = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
            con = ds.getConnection();
            
            // Verificar si hay eventos programados con este tipo
            String checkSql = "SELECT COUNT(*) FROM evento WHERE fkidtipoevento = ?";
            ps = con.prepareStatement(checkSql);
            ps.setInt(1, Integer.parseInt(idEvento));
            rs = ps.executeQuery();
            
            if (rs.next() && rs.getInt(1) > 0) {
                return "No se puede eliminar el tipo de evento porque hay eventos programados con este tipo";
            }
            
            cerrarRecursos(null, ps, rs);
            
            // Si no hay eventos, procedemos a eliminar
            String sql = "DELETE FROM tipoevento WHERE pkidtipoevento = ?";
            ps = con.prepareStatement(sql);
            ps.setInt(1, Integer.parseInt(idEvento));
            
            int result = ps.executeUpdate();
            if (result > 0) {
                mensaje = "Tipo de evento eliminado correctamente";
            } else {
                mensaje = "No se pudo eliminar el tipo de evento";
            }
        } catch (NamingException | SQLException e) {
            System.err.println("Error al eliminar el tipo de evento: " + e.getMessage());
            e.printStackTrace();
            mensaje = "Error al eliminar el tipo de evento: " + e.getMessage();
        } finally {
            cerrarRecursos(con, ps, rs);
        }
        
        return mensaje;
    }
    
      private void cerrarRecursos(Connection con, PreparedStatement ps, ResultSet rs) {
        try {
            if (rs != null) rs.close();
            if (ps != null) ps.close();
            if (con != null) con.close();
        } catch (SQLException e) {
            System.err.println("Error al cerrar recursos: " + e.getMessage());
        }
    }
}
    

