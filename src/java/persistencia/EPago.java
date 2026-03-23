package persistencia;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import javax.naming.Context;
import javax.naming.InitialContext;
import javax.sql.DataSource;
import logica.Pago;

public class EPago {

     public int insertPago(Connection con, Pago pago, String descripcion) throws SQLException {
    String sql = "INSERT INTO pago (montopago, fechapago, descripcion, fkidreserva, porcentaje, fkidmetodopago) " +
                 "VALUES (?, ?, ?, ?, ?, ?)";
    
    try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
        ps.setDouble(1, pago.montopago);
        ps.setDate(2, new java.sql.Date(pago.fechapago.getTime()));
        ps.setString(3, descripcion);
        ps.setInt(4, pago.fkidreserva);
        ps.setDouble(5, pago.porcentaje);
        ps.setDouble(6, pago.fkidmetodopago);
        
        int affectedRows = ps.executeUpdate();
        
        if (affectedRows == 0) {
            throw new SQLException("No se pudo insertar el pago, ninguna fila afectada");
        }
        
        try (ResultSet generatedKeys = ps.getGeneratedKeys()) {
            if (generatedKeys.next()) {
                return generatedKeys.getInt(1); // Retorna el ID generado
            } else {
                throw new SQLException("No se pudo obtener el ID del pago insertado");
            }
        }
    }
}
}
