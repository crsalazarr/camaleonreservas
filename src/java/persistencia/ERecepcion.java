package persistencia;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javax.sql.DataSource;

public class ERecepcion {
    private DataSource dataSource;

    public ERecepcion(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public String updateRecepcionMobiliario(
        int idMobiliario,
        int idReserva,
        int cantidadRecibida,
        String condicion,
        String observacion,
        int cantidadDaniada) {
        
        // Consulta para verificar estado de reserva
        String sqlVerificarEstado = "SELECT er.nombreestadoreserva FROM reserva r "
                                 + "JOIN estadoreserva er ON r.fkidestadoreserva = er.pkidestadoreserva "
                                 + "WHERE r.pkidreserva = ?";
        
        String sqlVerificar = "SELECT cantidad FROM detallereserva "
                           + "WHERE fkidmobiliario = ? AND fkidreserva = ?";
        
        String sqlUpdateMobiliario = "UPDATE mobiliario SET "
                                  + "cantidadmobiliario = cantidadmobiliario + ?, "
                                  + "estadomobiliario = CASE WHEN ? < cantidadmobiliario + ? THEN 'disponible' ELSE estadomobiliario END "
                                  + "WHERE pkidmobiliario = ?";
        
        String sqlInsertRecepcion = "INSERT INTO recepcion (condicion, observacion, cantidaddaniada, fkidmobiliario, entrega, cantidadrecibida) "
                                 + "VALUES (?, ?, ?, ?, ?, ?)";
        
        String sqlCheckReservaCompleta = "SELECT COUNT(*) as pendientes FROM detallereserva dr "
                                      + "WHERE dr.fkidreserva = ? AND dr.cantidad > "
                                      + "(SELECT IFNULL(SUM(r.cantidadrecibida), 0) FROM recepcion r "
                                      + "WHERE r.fkidmobiliario = dr.fkidmobiliario)";
        
        // Corregido: usar nombreestadoreserva y el valor correcto "FINALIZADA"
        String sqlUpdateReserva = "UPDATE reserva SET fkidestadoreserva = "
                               + "(SELECT pkidestadoreserva FROM estadoreserva WHERE nombreestadoreserva = 'FINALIZADA') "
                               + "WHERE pkidreserva = ?";
        
        try (Connection con = dataSource.getConnection()) {
            con.setAutoCommit(false);
            
            try {
                // 1. Verificar estado de la reserva
                try (PreparedStatement ps = con.prepareStatement(sqlVerificarEstado)) {
                    ps.setInt(1, idReserva);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            String estadoReserva = rs.getString("nombreestadoreserva");
                            if (!"FINALIZADA".equals(estadoReserva)) {
                                return "Error: La recepción solo puede realizarse para reservas FINALIZADAS. Estado actual: " + estadoReserva;
                            }
                        } else {
                            return "Error: No se encontró la reserva especificada";
                        }
                    }
                }
                
                // 2. Verificar cantidad reservada
                int cantidadReservada = 0;
                
                try (PreparedStatement ps = con.prepareStatement(sqlVerificar)) {
                    ps.setInt(1, idMobiliario);
                    ps.setInt(2, idReserva);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            cantidadReservada = rs.getInt("cantidad");
                        } else {
                            return "Error: No se encontró el mobiliario en la reserva especificada";
                        }
                    }
                }
                
                // 3. Obtener cantidad ya recibida
                int cantidadYaRecibida = 0;
                String sqlCantidadRecibida = "SELECT IFNULL(SUM(cantidadrecibida), 0) as total "
                                          + "FROM recepcion WHERE fkidmobiliario = ?";
                try (PreparedStatement ps = con.prepareStatement(sqlCantidadRecibida)) {
                    ps.setInt(1, idMobiliario);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            cantidadYaRecibida = rs.getInt("total");
                        }
                    }
                }
                
                int cantidadTotalRecibida = cantidadYaRecibida + cantidadRecibida;
                if (cantidadTotalRecibida > cantidadReservada) {
                    return "Error: La cantidad recibida (" + cantidadTotalRecibida + 
                           ") excede la cantidad reservada (" + cantidadReservada + ")";
                }
                
                // 4. Actualizar inventario
                try (PreparedStatement ps = con.prepareStatement(sqlUpdateMobiliario)) {
                    ps.setInt(1, cantidadRecibida);
                    ps.setInt(2, cantidadDaniada);
                    ps.setInt(3, cantidadRecibida);
                    ps.setInt(4, idMobiliario);
                    int filasActualizadas = ps.executeUpdate();
                    
                    if (filasActualizadas == 0) {
                        return "Error: No se pudo actualizar el mobiliario";
                    }
                }
                
                // 5. Determinar tipo de entrega
                String tipoEntrega = (cantidadTotalRecibida == cantidadReservada) ? "COMPLETA" : "PARCIAL";
                
                // 6. Insertar registro de recepción
                try (PreparedStatement ps = con.prepareStatement(sqlInsertRecepcion)) {
                    ps.setString(1, condicion);
                    ps.setString(2, observacion);
                    ps.setInt(3, cantidadDaniada);
                    ps.setInt(4, idMobiliario);
                    ps.setString(5, tipoEntrega);
                    ps.setInt(6, cantidadRecibida);
                    ps.executeUpdate();
                }
                
                // 7. Verificar si toda la reserva está completa
                int pendientes = 1;
                try (PreparedStatement ps = con.prepareStatement(sqlCheckReservaCompleta)) {
                    ps.setInt(1, idReserva);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            pendientes = rs.getInt("pendientes");
                        }
                    }
                }
                
                // 8. Si no hay pendientes, marcar reserva como completada
                if (pendientes == 0) {
                    try (PreparedStatement ps = con.prepareStatement(sqlUpdateReserva)) {
                        ps.setInt(1, idReserva);
                        ps.executeUpdate();
                    }
                }
                
                con.commit();
                return "OK";
            } catch (SQLException e) {
                con.rollback();
                e.printStackTrace();
                return "Error: " + e.getMessage();
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return "Error de conexión: " + e.getMessage();
        }
    }
}