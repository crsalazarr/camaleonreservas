package persistencia;

import logica.*;
import javax.naming.Context;
import javax.naming.InitialContext;
import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class EPermiso {
    
    private Connection getConnection() throws Exception {
        Context ctx = new InitialContext();
        DataSource ds = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
        return ds.getConnection();
    }
    
    public Permiso selectPermiso(String busqueda) throws Exception {
        Permiso permiso = null;
        
        try (Connection con = getConnection()) {
            String sql = "SELECT * FROM permiso WHERE pkidpermiso = ? OR nombrepermiso LIKE ?";
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                // Intentar convertir a entero si es un ID
                try {
                    int permisoId = Integer.parseInt(busqueda);
                    ps.setInt(1, permisoId);
                } catch (NumberFormatException e) {
                    ps.setInt(1, -1); // ID inválido que no existirá
                }
                
                ps.setString(2, "%" + busqueda + "%");
                
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        permiso = new Permiso();
                        permiso.pkidpermiso = rs.getInt("pkidpermiso");
                        permiso.nombrepermiso = rs.getString("nombrepermiso");
                        permiso.descripcionpermiso = rs.getString("descripcionpermiso");
                        permiso.estadopermiso = rs.getString("estadopermiso");
                    }
                }
            }
        }
        
        return permiso;
    }
    
    public void insertPermiso(String nombrePermiso, String descripcionPermiso) throws Exception {
        if (nombrePermiso == null || nombrePermiso.trim().isEmpty() || 
            descripcionPermiso == null || descripcionPermiso.trim().isEmpty()) {
            throw new IllegalArgumentException("Todos los campos son obligatorios");
        }
        
        try (Connection con = getConnection()) {
            // Verificar si ya existe un permiso con ese nombre
            String checkSql = "SELECT COUNT(*) FROM permiso WHERE nombrepermiso = ?";
            try (PreparedStatement checkPs = con.prepareStatement(checkSql)) {
                checkPs.setString(1, nombrePermiso);
                try (ResultSet rs = checkPs.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        throw new IllegalArgumentException("Ya existe un permiso con ese nombre");
                    }
                }
            }
            
            // Insertar el nuevo permiso
            String sql = "INSERT INTO permiso (nombrepermiso, descripcionpermiso, estadopermiso) VALUES (?, ?, 'ACTIVO')";
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, nombrePermiso);
                ps.setString(2, descripcionPermiso);
                
                int result = ps.executeUpdate();
                if (result <= 0) {
                    throw new SQLException("No se pudo agregar el permiso");
                }
            }
        }
    }
    
    public void updatePermiso(int id, String nombrePermiso, String descripcionPermiso, String estadoPermiso) throws Exception {
        if (id <= 0) {
            throw new IllegalArgumentException("Se requiere el ID del permiso para actualizar");
        }
        
        try (Connection con = getConnection()) {
            // Obtener los valores actuales si algún campo está vacío
            Permiso permisoActual = selectPermisoPorId(id);
            
            if (permisoActual == null) {
                throw new IllegalArgumentException("No se encontró el permiso con ID: " + id);
            }
            
            // Usar los valores existentes si no se proporcionan nuevos
            if (nombrePermiso == null || nombrePermiso.trim().isEmpty()) {
                nombrePermiso = permisoActual.nombrepermiso;
            }
            if (descripcionPermiso == null || descripcionPermiso.trim().isEmpty()) {
                descripcionPermiso = permisoActual.descripcionpermiso;
            }
            if (estadoPermiso == null || estadoPermiso.trim().isEmpty()) {
                estadoPermiso = permisoActual.estadopermiso;
            }
            
            // Actualizar el permiso
            String sql = "UPDATE permiso SET nombrepermiso = ?, descripcionpermiso = ?, estadopermiso = ? WHERE pkidpermiso = ?";
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, nombrePermiso);
                ps.setString(2, descripcionPermiso);
                ps.setString(3, estadoPermiso);
                ps.setInt(4, id);
                
                int result = ps.executeUpdate();
                if (result <= 0) {
                    throw new SQLException("No se pudo actualizar el permiso");
                }
            }
        }
    }
    
    public void deletePermiso(int idPermiso) throws Exception {
        if (idPermiso <= 0) {
            throw new IllegalArgumentException("Se requiere el ID del permiso para eliminarlo");
        }
        
        try (Connection con = getConnection()) {
            // Verificar si hay roles usando este permiso
            String checkSql = "SELECT COUNT(*) FROM rol_permiso WHERE fkidpermiso = ?";
            try (PreparedStatement checkPs = con.prepareStatement(checkSql)) {
                checkPs.setInt(1, idPermiso);
                try (ResultSet rs = checkPs.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        throw new IllegalStateException("No se puede eliminar el permiso porque hay roles asignados a él");
                    }
                }
            }
            
            // Eliminar el permiso
            String sql = "DELETE FROM permiso WHERE pkidpermiso = ?";
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setInt(1, idPermiso);
                
                int result = ps.executeUpdate();
                if (result <= 0) {
                    throw new SQLException("No se pudo eliminar el permiso");
                }
            }
        }
    }
    
    public Permiso selectPermisoPorId(int id) throws Exception {
        Permiso permiso = null;
        
        try (Connection con = getConnection()) {
            String sql = "SELECT * FROM permiso WHERE pkidpermiso = ?";
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setInt(1, id);
                
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        permiso = new Permiso();
                        permiso.pkidpermiso = rs.getInt("pkidpermiso");
                        permiso.nombrepermiso = rs.getString("nombrepermiso");
                        permiso.descripcionpermiso = rs.getString("descripcionpermiso");
                        permiso.estadopermiso = rs.getString("estadopermiso");
                    }
                }
            }
        }
        
        return permiso;
    }
    
    public List<Permiso> selectTodosLosPermisos() throws Exception {
        List<Permiso> permisos = new ArrayList<>();
        
        try (Connection con = getConnection()) {
            String sql = "SELECT * FROM permiso";
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Permiso permiso = new Permiso();
                        permiso.pkidpermiso = rs.getInt("pkidpermiso");
                        permiso.nombrepermiso = rs.getString("nombrepermiso");
                        permiso.descripcionpermiso = rs.getString("descripcionpermiso");
                        permiso.estadopermiso = rs.getString("estadopermiso");
                        permisos.add(permiso);
                    }
                }
            }
        }
        
        return permisos;
    }
    
    public boolean selectPermisoARol(int idPermiso, int idRol) throws Exception {
        try (Connection con = getConnection()) {
            // Verificar si la relación ya existe
            String checkSql = "SELECT COUNT(*) FROM rol_permiso WHERE fkidrol = ? AND fkidpermiso = ?";
            try (PreparedStatement checkPs = con.prepareStatement(checkSql)) {
                checkPs.setInt(1, idRol);
                checkPs.setInt(2, idPermiso);
                try (ResultSet rs = checkPs.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        throw new IllegalArgumentException("El permiso ya está asignado a este rol");
                    }
                }
            }
            
            // Insertar la relación
            String sql = "INSERT INTO rol_permiso (fkidrol, fkidpermiso) VALUES (?, ?)";
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setInt(1, idRol);
                ps.setInt(2, idPermiso);
                
                int result = ps.executeUpdate();
                return result > 0;
            }
        }
    }
    
    public boolean deletePermisoDeRol(int idPermiso, int idRol) throws Exception {
        try (Connection con = getConnection()) {
            String sql = "DELETE FROM rol_permiso WHERE fkidrol = ? AND fkidpermiso = ?";
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setInt(1, idRol);
                ps.setInt(2, idPermiso);
                
                int result = ps.executeUpdate();
                return result > 0;
            }
        }
    }
}