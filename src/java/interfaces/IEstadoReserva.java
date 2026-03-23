/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package interfaces;

import java.util.List;
import logica.*;

/**
 *
 * @author USUARIO
 */

public interface IEstadoReserva {

    EstadoReserva crearEstado(String nombreestadoreserva, String descripcionestadoreserva);

    boolean actualizarEstado(String nuevoEstado, String descripcionestadoreserva);

    EstadoReserva obtenerEstado(String nombreestadoreserva);
    EstadoReserva buscarEstadoPorId(int idEstado);
    boolean eliminarEstado(int idEstado);
    List<EstadoReserva> buscarAllEstados();
    boolean buscarexisteEstado(String nombreEstado);
    boolean eliminarpuedeEliminarEstado(int idEstado);
    EstadoReserva buscarEstado(String busqueda);

    boolean eliminarEstado();
}
