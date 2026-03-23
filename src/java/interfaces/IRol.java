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
public interface IRol {
Rol buscarRol(String busqueda) throws Exception;
void agregarRol(String nombre, String descripcion) throws Exception;
void actualizarRol(int id, String nombre, String descripcion, String estado) throws Exception;
void eliminarRol(int idRol) throws Exception;
Rol obtenerRolPorId(int id) throws Exception;
List<Rol> obtenerTodosLosRoles() throws Exception;
}
