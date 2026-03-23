/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package interfaces;

/**
 *
 * @author USUARIO
 */
import java.sql.Connection;
import java.sql.SQLException;
import logica.*;
public interface IPago {
    int insertarPago(Connection con, Pago pago, String descripcion) throws SQLException;
}
