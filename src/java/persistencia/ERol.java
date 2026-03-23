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

public class ERol {
    
    private Connection getConnection() throws Exception {
        Context ctx = new InitialContext();
        DataSource ds = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
        return ds.getConnection();
    }
    
    public Rol selectRol(String busqueda) throws Exception {
        Rol rol = null;
        
        try (Connection con = getConnection()) {
            String sql = "SELECT * FROM rol WHERE pkidrol = ? OR nombrerol LIKE ?";
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                // Intentar convertir a entero si es un ID
                try {
                    int rolId = Integer.parseInt(busqueda);
                    ps.setInt(1, rolId);
                } catch (NumberFormatException e) {
                    ps.setInt(1, -1); // ID inválido que no existirá
                }
                
                ps.setString(2, "%" + busqueda + "%");
                
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        rol = new Rol();
                        rol.pkidrol = rs.getInt("pkidrol");
                        rol.nombrerol = rs.getString("nombrerol");
                        rol.descripcionrol = rs.getString("descripcionrol");
                        rol.estadorol= rs.getString("estadorol");
                    }
                }
            }
        }
        
        return rol;
    }
    
    public void insertRol(String nombre, String descripcion) throws Exception {
        if (nombre == null || nombre.trim().isEmpty() || 
            descripcion == null || descripcion.trim().isEmpty()) {
            throw new IllegalArgumentException("Todos los campos son obligatorios");
        }
        
        try (Connection con = getConnection()) {
            // Verificar si ya existe un rol con ese nombre
            String checkSql = "SELECT COUNT(*) FROM rol WHERE nombrerol = ?";
            try (PreparedStatement checkPs = con.prepareStatement(checkSql)) {
                checkPs.setString(1, nombre);
                try (ResultSet rs = checkPs.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        throw new IllegalArgumentException("Ya existe un rol con ese nombre");
                    }
                }
            }
            
            // Insertar el nuevo rol
            String sql = "INSERT INTO rol (nombrerol, descripcionrol, estadorol) VALUES (?, ?, 'ACTIVO')";
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, nombre);
                ps.setString(2, descripcion);
                
                int result = ps.executeUpdate();
                if (result <= 0) {
                    throw new SQLException("No se pudo agregar el rol");
                }
            }
        }
    }
    
    public void updateRol(int id, String nombre, String descripcion, String estado) throws Exception {
        if (id <= 0) {
            throw new IllegalArgumentException("Se requiere el ID del rol para actualizar");
        }
        
        try (Connection con = getConnection()) {
            // Obtener los valores actuales si algún campo está vacío
            Rol rolActual = selectRolPorId(id);
            
            if (rolActual == null) {
                throw new IllegalArgumentException("No se encontró el rol con ID: " + id);
            }
            
            // Usar los valores existentes si no se proporcionan nuevos
            if (nombre == null || nombre.trim().isEmpty()) {
                nombre = rolActual.nombrerol;
            }
            if (descripcion == null || descripcion.trim().isEmpty()) {
                descripcion = rolActual.descripcionrol;
            }
            if (estado == null || estado.trim().isEmpty()) {
                estado = rolActual.estadorol;
            }
            
            // Actualizar el rol
            String sql = "UPDATE rol SET nombrerol = ?, descripcionrol = ?, estadorol = ? WHERE pkidrol = ?";
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, nombre);
                ps.setString(2, descripcion);
                ps.setString(3, estado);
                ps.setInt(4, id);
                
                int result = ps.executeUpdate();
                if (result <= 0) {
                    throw new SQLException("No se pudo actualizar el rol");
                }
            }
        }
    }
    
    public void deleteRol(int idRol) throws Exception {
        if (idRol <= 0) {
            throw new IllegalArgumentException("Se requiere el ID del rol para eliminarlo");
        }
        
        try (Connection con = getConnection()) {
            // Verificar si hay usuarios con este rol
            String checkSql = "SELECT COUNT(*) FROM usuario WHERE fkidrol = ?";
            try (PreparedStatement checkPs = con.prepareStatement(checkSql)) {
                checkPs.setInt(1, idRol);
                try (ResultSet rs = checkPs.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        throw new IllegalStateException("No se puede eliminar el rol porque hay usuarios asignados a él");
                    }
                }
            }
            
            // Eliminar el rol
            String sql = "DELETE FROM rol WHERE pkidrol = ?";
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setInt(1, idRol);
                
                int result = ps.executeUpdate();
                if (result <= 0) {
                    throw new SQLException("No se pudo eliminar el rol");
                }
            }
        }
    }
    
    public Rol selectRolPorId(int id) throws Exception {
        Rol rol = null;
        
        try (Connection con = getConnection()) {
            String sql = "SELECT * FROM rol WHERE pkidrol = ?";
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setInt(1, id);
                
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        rol = new Rol();
                        rol.pkidrol = rs.getInt("pkidrol");
                        rol.nombrerol = rs.getString("nombrerol");
                        rol.descripcionrol = rs.getString("descripcionrol");
                        rol.estadorol = rs.getString("estadorol");
                    }
                }
            }
        }
        
        return rol;
    }
    
    // Método adicional para obtener todos los roles
    public List<Rol> selectTodosLosRoles() throws Exception {
        List<Rol> roles = new ArrayList<>();
        
        try (Connection con = getConnection()) {
            String sql = "SELECT * FROM rol";
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Rol rol = new Rol();
                        rol.pkidrol = rs.getInt("pkidrol");
                        rol.nombrerol= rs.getString("nombrerol");
                        rol.descripcionrol = rs.getString("descripcionrol");
                        rol.estadorol = rs.getString("estadorol");
                        roles.add(rol);
                    }
                }
            }
        }
        
        return roles;
    }
}