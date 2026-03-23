package persistencia;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Date;
import java.sql.ResultSet;
import java.util.List;
import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.sql.DataSource;
import logica.Mobiliario;

/**
 * Clase para manejar la persistencia de reservas.
 */
public class EReserva {
    private DataSource dataSource;

    public EReserva() {
        try {
            Context ctx = new InitialContext();
            dataSource = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
        } catch (NamingException e) {
            throw new RuntimeException("Error al inicializar el DataSource", e);
        }
    }
    /**
     * Inserta una nueva reserva utilizando un procedimiento almacenado.
     * 
     * @param fechainicioreserva Fecha de inicio
     * @param fechafinreserva Fecha de fin
     * @param horainioreserva Hora de inicio
     * @param horafinreserva Hora de fin
     * @param fkidusuario ID del usuario que realiza la reserva
     * @return "OK" si fue exitosa, o un mensaje de error
     */
    public String insertReserva(Date fechainicioreserva, Date fechafinreserva, 
                          int fkidusuario, int fkidestado, int fkidevento) {
    Connection con = null;
    PreparedStatement ps = null;

    try {
        // Obtener conexión del pool
        Context ctx = new InitialContext();
        DataSource ds = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
        con = ds.getConnection();

        // Llamar al procedimiento almacenado con 5 parámetros (sin horas)
        String sql = "{CALL InsertarReserva(?, ?, ?, ?, ?)}";
        ps = con.prepareStatement(sql);
        
        // Establecer parámetros
        ps.setDate(1, fechainicioreserva);
        ps.setDate(2, fechafinreserva);
        ps.setInt(3, fkidusuario);
        ps.setInt(4, fkidestado);
        ps.setInt(5, fkidevento);

        // Ejecutar la inserción
        ps.executeUpdate();

        return "OK";

    } catch (Exception e) {
        e.printStackTrace();
        return "Error al insertar reserva: " + e.getMessage();
    } finally {
        try {
            if (ps != null) ps.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        try {
            if (con != null) con.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}

    /**
     * Inserta el detalle de la reserva utilizando un procedimiento almacenado
     * para cada producto en el carrito.
     * 
     * @param idReserva ID de la reserva
     * @param carrito Lista de productos en la reserva
     * @return "OK" si fue exitosa, o un mensaje de error
     */
    
    
    public String insertDetallesReserva(int idReserva, List<Mobiliario> carrito) throws NamingException {
    Connection con = null;
    PreparedStatement ps = null;

    try {
        // Establecer la conexión
        Context ctx = new InitialContext();
        DataSource ds = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
        con = ds.getConnection();

        // Iniciar transacción
        con.setAutoCommit(false);  // Desactivar autocommit

        // Llamar al procedimiento almacenado para insertar los detalles de la reserva
        String sqlDetalle = "{CALL InsertarDetallesReserva(?, ?, ?)}";  // Procedimiento almacenado para insertar detalles
        ps = con.prepareStatement(sqlDetalle);

        for (Mobiliario item : carrito) {
            ps.setInt(1, item.cantidadMobiliario); // Cantidad de mobiliario
            ps.setInt(2, idReserva); // ID de la reserva
            ps.setInt(3, item.pkidMobiliario); // ID del mobiliario
            ps.addBatch(); // Agregar al batch
        }

        // Ejecutar el batch de inserciones
        ps.executeBatch();

        // Confirmar la transacción
        con.commit();  // Confirmar los cambios

        return "OK"; // Retorna OK si la inserción fue exitosa

    } catch (SQLException e) {
        // Si ocurre algún error, realizar un rollback
        try {
            if (con != null) {
                con.rollback();  // Revertir en caso de error
            }
        } catch (SQLException rollbackEx) {
            rollbackEx.printStackTrace();
        }
        e.printStackTrace();
        return "Error al insertar los detalles de la reserva: " + e.getMessage(); // Manejo de error
    } finally {
        // Asegúrate de cerrar el PreparedStatement y la conexión
        try {
            if (ps != null) ps.close();  // Cerrar PreparedStatement
            if (con != null) con.close();  // Cerrar la conexión
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
   public void updateEstadoReserva(Connection con, int idReserva, int nuevoEstado) throws SQLException {
        String sql = "UPDATE reserva SET fkidestadoreserva = ? WHERE pkidreserva = ?";
        
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, nuevoEstado);
            ps.setInt(2, idReserva);
            ps.executeUpdate();
        }
    }
    
     public double selectMontoTotalReserva(int idReserva) {
        double montoTotal = 0.0;
        
        try (Connection con = dataSource.getConnection()) {
            String sql = "SELECT SUM(dr.cantidad * m.preciomobiliario) AS total " +
                       "FROM detallereserva dr " +
                       "JOIN mobiliario m ON dr.fkidmobiliario = m.pkidmobiliario " +
                       "WHERE dr.fkidreserva = ?";
            
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setInt(1, idReserva);
                
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        montoTotal = rs.getDouble("total");
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        
        return montoTotal;
    }

}
