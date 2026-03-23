/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package persistencia;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import logica.*;

/**
 *
 * @author USUARIO
 */
public class EEvento {

    public EEvento() {
    }

       public int insertEvento(Connection con, String nombre, String descripcion, int tipoEvento, String direccion) 
            throws SQLException {
        String sql = "INSERT INTO evento (fechaevento, nombreevento, descripcionevento, fkidtipoevento, direccionevento) "
                   + "VALUES (CURDATE(), ?, ?, ?, ?)";

        try (PreparedStatement ps = con.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, nombre);
            ps.setString(2, descripcion);
            ps.setInt(3, tipoEvento);
            ps.setString(4, direccion);
            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1);
                } else {
                    throw new SQLException("No se pudo obtener el ID del evento");
                }
            }
        }
    }
   public int selectpkidevento(Connection con) throws SQLException {
    String sql = "SELECT MAX(idevento) FROM evento";
    
    try (PreparedStatement ps = con.prepareStatement(sql);
         ResultSet rs = ps.executeQuery()) {
        if (rs.next()) {
            return rs.getInt(1);
        }
        return 0; // Si no hay eventos registrados
    }
   }

    public boolean updateEvento() {
        return true;
    }

    public void updateEvento(String direccionevento, String nombreevento, String descripcionevento, Tipoevento fktipoevento) {
    }
    
    
}
