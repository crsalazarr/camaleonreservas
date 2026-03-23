/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package interfaces;

import java.sql.Connection;
import java.sql.SQLException;
import logica.*;

/**
 *
 * @author USUARIO
 */
public interface IEvento {
int registrarEvento(Connection con, String direccionEvento, String nombreEvento, 
                             String descripcionEvento, int fkTipoEvento) throws SQLException;
    void actualizarEvento(String direccionEvento, String nombreEvento, String descripcionEvento, int fkTipoEvento);
}
