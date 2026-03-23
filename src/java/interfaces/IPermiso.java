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
public interface IPermiso {
void agregarPermiso(String nombrePermiso, String descripcionPermiso) throws Exception;
Permiso buscarPermiso(String busqueda) throws Exception;
void actualizarPermiso(int id, String nombrePermiso, String descripcionPermiso, String estadoPermiso) throws Exception;
void eliminarPermiso(int idPermiso) throws Exception;
Permiso obtenerPermisoPorId(int id) throws Exception;
List<Permiso> obtenerTodosLosPermisos() throws Exception;
boolean asignarPermisoARol(int idPermiso, int idRol) throws Exception;
boolean removerPermisoDeRol(int idPermiso, int idRol) throws Exception;
}
