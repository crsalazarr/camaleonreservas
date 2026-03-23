package logica;

import interfaces.IRol;
import java.util.Date;
import java.util.List;
import persistencia.ERol;

public class Rol implements IRol {

    // Atributos públicos, sin getter ni setter
    public int pkidrol;
    public String nombrerol;
    public String descripcionrol;
    public String estadorol;
    public Date fecharol;

    // Constructor vacío
    public Rol() {}

    // Constructor con parámetros
    public Rol(int id, String nombre, String descripcion, String estado) {
        this.pkidrol = id;
        this.nombrerol = nombre;
        this.descripcionrol = descripcion;
        this.estadorol = estado;
    }

    @Override
    public Rol buscarRol(String busqueda) throws Exception {
        ERol eRol = new ERol();
        return eRol.selectRol(busqueda);
    }

    @Override
    public void agregarRol(String nombre, String descripcion) throws Exception {
        ERol eRol = new ERol();
        eRol.insertRol(nombre, descripcion);
    }

    @Override
    public void actualizarRol(int id, String nombre, String descripcion, String estado) throws Exception {
        ERol eRol = new ERol();
        eRol.updateRol(id, nombre, descripcion, estado);
    }

    @Override
    public void eliminarRol(int idRol) throws Exception {
        ERol eRol = new ERol();
        eRol.deleteRol(idRol);
    }

    @Override
    public Rol obtenerRolPorId(int id) throws Exception {
        ERol eRol = new ERol();
        return eRol.selectRolPorId(id);
    }

    @Override
    public List<Rol> obtenerTodosLosRoles() throws Exception {
        ERol eRol = new ERol();
        return eRol.selectTodosLosRoles();
    }
}