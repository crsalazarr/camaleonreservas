package logica;

import interfaces.IPermiso;
import java.util.List;
import persistencia.EPermiso;

public class Permiso implements IPermiso {

    // Atributos públicos
    public int pkidpermiso;
    public String nombrepermiso;
    public String descripcionpermiso;
    public String estadopermiso;
    public int fkidrol;

    // Constructor vacío
    public Permiso() {}

    // Constructor con parámetros
    public Permiso(int id, String nombre, String descripcion, String estado) {
        this.pkidpermiso = id;
        this.nombrepermiso = nombre;
        this.descripcionpermiso = descripcion;
        this.estadopermiso = estado;
    }

    @Override
    public void agregarPermiso(String nombrePermiso, String descripcionPermiso) throws Exception {
        EPermiso ePermiso = new EPermiso();
        ePermiso.insertPermiso(nombrePermiso, descripcionPermiso);
    }

    @Override
    public Permiso buscarPermiso(String busqueda) throws Exception {
        EPermiso ePermiso = new EPermiso();
        return ePermiso.selectPermiso(busqueda);
    }

    @Override
    public void actualizarPermiso(int id, String nombrePermiso, String descripcionPermiso, String estadoPermiso) throws Exception {
        EPermiso ePermiso = new EPermiso();
        ePermiso.updatePermiso(id, nombrePermiso, descripcionPermiso, estadoPermiso);
    }

    @Override
    public void eliminarPermiso(int idPermiso) throws Exception {
        EPermiso ePermiso = new EPermiso();
        ePermiso.deletePermiso(idPermiso);
    }

    
   @Override
public Permiso obtenerPermisoPorId(int id) throws Exception {
    EPermiso ePermiso = new EPermiso();
    return ePermiso.selectPermisoPorId(id);
}

    @Override
    public List<Permiso> obtenerTodosLosPermisos() throws Exception {
        EPermiso ePermiso = new EPermiso();
        return ePermiso.selectTodosLosPermisos();
    }

    @Override
    public boolean asignarPermisoARol(int idPermiso, int idRol) throws Exception {
        EPermiso ePermiso = new EPermiso();
        return ePermiso.selectPermisoARol(idPermiso, idRol);
    }

    @Override
    public boolean removerPermisoDeRol(int idPermiso, int idRol) throws Exception {
        EPermiso ePermiso = new EPermiso();
        return ePermiso.deletePermisoDeRol(idPermiso, idRol);
    }
}