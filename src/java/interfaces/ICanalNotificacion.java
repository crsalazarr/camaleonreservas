/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package interfaces;

/**
 *
 * @author USUARIO
 */
import java.util.List;
import logica.CanalNotificacion;

public interface ICanalNotificacion {
    List<CanalNotificacion> listarCanales();
    CanalNotificacion definirCanal(String nombre, String descripcion);
    boolean eliminarCanal();
}
