package persistencia;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import javax.naming.Context;
import javax.naming.InitialContext;
import javax.sql.DataSource;
import logica.Usuario;

public class EUsuario {

    /**
     * Inserta un nuevo usuario en la base de datos utilizando un procedimiento almacenado.
     * 
     * @param nombre Nombre del usuario
     * @param correo Correo electrónico del usuario
     * @param telefono Teléfono del usuario
     * @param direccion Dirección del usuario
     * @param contrasena Contraseña del usuario
     * @param cedula Cédula del usuario
     * @return Mensaje de éxito o error
     */
    public String insertUsuario(String nombre, String correo, String telefono, String direccion, String contrasena, int cedula) {
        Connection con = null;
        PreparedStatement ps = null;

        try {
            // Establecer la conexión
            Context ctx = new InitialContext();
            DataSource ds = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
            con = ds.getConnection();

            // Llamar al procedimiento almacenado
            String sql = "{CALL insertar_usuario(?, ?, ?, ?, ?, ?)}";
            ps = con.prepareStatement(sql);
            ps.setString(1, nombre);
            ps.setString(2, telefono);
            ps.setString(3, direccion);
            ps.setInt(4, cedula);
            ps.setString(5, correo);
            ps.setString(6, contrasena);

            // Ejecutar el procedimiento
            ps.executeUpdate();
            return "OK"; // Si todo fue exitoso

        } catch (Exception e) {
            e.printStackTrace();
            return "Error al insertar usuario: " + e.getMessage();
        } finally {
            // Cerrar los recursos de manera segura
            try {
                if (ps != null) ps.close();
                if (con != null) con.close();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    /**
     * Valida un usuario en la base de datos.
     * 
     * @param correo Correo electrónico del usuario
     * @param contrasena Contraseña del usuario
     * @return true si el usuario y la contraseña son correctos, false en caso contrario
     */
    public boolean selectUsuario(String correo, String contrasena) {
        Connection con = null;
        PreparedStatement ps = null;
        ResultSet rs = null;

        try {
            Context ctx = new InitialContext();
            DataSource ds = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
            con = ds.getConnection();

            // Preparar la consulta SQL para validar el usuario
            String sql = "SELECT * FROM usuario WHERE correousuario = ? AND contraseniausuario = ?";
            ps = con.prepareStatement(sql);
            ps.setString(1, correo);
            ps.setString(2, contrasena);

            // Ejecutar la consulta
            rs = ps.executeQuery();
            return rs.next(); // Si encuentra un resultado, el usuario existe y la contraseña es correcta

        } catch (Exception e) {
            e.printStackTrace();
            return false;
        } finally {
            // Cerrar los recursos de manera segura
            try {
                if (rs != null) rs.close();
                if (ps != null) ps.close();
                if (con != null) con.close();
            } catch (Exception e) {
                System.err.println("Error al cerrar conexión: " + e.getMessage());
            }
        }
    }

    /**
     * Actualiza los datos de un usuario en la base de datos.
     * 
     * @param usuario Usuario con los datos actualizados
     * @return true si la actualización fue exitosa, false en caso contrario
     */
    public boolean updateUsuario(Usuario usuario) {
        Connection con = null;
        PreparedStatement ps = null;

        try {
            // Establecer la conexión
            Context ctx = new InitialContext();
            DataSource ds = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
            con = ds.getConnection();

            // Llamar al procedimiento almacenado
            String sql = "UPDATE usuario SET nombreusuario = ?, correousuario = ?, telefonousuario = ?, direccionusuario = ?, contraseniausuario = ? WHERE cedulausuario = ?";
            ps = con.prepareStatement(sql);
            ps.setString(1, usuario.nombreusuario);
            ps.setString(2, usuario.correousuario);
            ps.setString(3, usuario.telefonousuario);
            ps.setString(4, usuario.direccionusuario);
            ps.setString(5, usuario.contraseñausuario);
            ps.setInt(6, usuario.cedulausuario);

            // Ejecutar la actualización
            int rowsUpdated = ps.executeUpdate();
            return rowsUpdated > 0; // Si se actualizaron filas, el proceso fue exitoso

        } catch (Exception e) {
            e.printStackTrace();
            return false;
        } finally {
            // Cerrar los recursos de manera segura
            try {
                if (ps != null) ps.close();
                if (con != null) con.close();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }
    
    public Usuario selectUsuarioPorCedula(int cedula) {
    Connection con = null;
    PreparedStatement ps = null;
    ResultSet rs = null;

    try {
        Context ctx = new InitialContext();
        DataSource ds = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
        con = ds.getConnection();

        String sql = "SELECT * FROM usuario WHERE cedulausuario = ?";
        ps = con.prepareStatement(sql);
        ps.setInt(1, cedula);
        rs = ps.executeQuery();

        if (rs.next()) {
            Usuario u = new Usuario();
            u.cedulausuario = rs.getInt("cedulausuario");
            u.nombreusuario = rs.getString("nombreusuario");
            u.correousuario = rs.getString("correousuario");
            u.telefonousuario = rs.getString("telefonousuario");
            u.direccionusuario = rs.getString("direccionusuario");
            u.contraseñausuario = rs.getString("contraseniausuario");
            u.estadousuario = rs.getString("estadousuario");
            u.fkidrol = rs.getInt("fkidrol");
            return u;
        }

        return null;

    } catch (Exception e) {
        e.printStackTrace();
        return null;
    } finally {
        try {
            if (rs != null) rs.close();
            if (ps != null) ps.close();
            if (con != null) con.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
public boolean deleteUsuario(int cedula) {
    Connection con = null;
    PreparedStatement ps = null;

    try {
        Context ctx = new InitialContext();
        DataSource ds = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
        con = ds.getConnection();

        // Cambiar el estado del usuario a INACTIVO
        String sql = "UPDATE usuario SET estadousuario = 'INACTIVO' WHERE cedulausuario = ?";
        ps = con.prepareStatement(sql);
        ps.setInt(1, cedula);

        int filasAfectadas = ps.executeUpdate();
        return filasAfectadas > 0;

    } catch (Exception e) {
        e.printStackTrace();
        return false;
    } finally {
        try {
            if (ps != null) ps.close();
            if (con != null) con.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}


public String[] selectsesion(String correo, String contrasena) {
    Connection con = null;
    PreparedStatement ps = null;
    ResultSet rs = null;

    try {
        Context ctx = new InitialContext();
        DataSource ds = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
        con = ds.getConnection();

        // Consulta JOIN para obtener datos específicos del login
        String sql = "SELECT u.cedulausuario, u.nombreusuario, r.nombrerol, u.estadousuario " +
                     "FROM usuario u " +
                     "JOIN rol r ON u.fkidrol = r.pkidrol " +
                     "WHERE u.correousuario = ? AND u.contraseniausuario = ?";
        
        ps = con.prepareStatement(sql);
        ps.setString(1, correo);
        ps.setString(2, contrasena);
        rs = ps.executeQuery();

        if (rs.next()) {
            String estado = rs.getString("estadousuario");
            
            // Verificar si el usuario está activo
            if (!"Activo".equalsIgnoreCase(estado)) {
                return new String[]{"INACTIVO"}; // Indicador de usuario inactivo
            }

            // Retornar los datos necesarios para el login
            return new String[]{
                String.valueOf(rs.getInt("cedulausuario")),
                rs.getString("nombreusuario"),
                rs.getString("nombrerol"),
                rs.getString("estadousuario")
            };
        }

        return null; // Credenciales incorrectas

    } catch (Exception e) {
        e.printStackTrace();
        return null;
    } finally {
        try {
            if (rs != null) rs.close();
            if (ps != null) ps.close();
            if (con != null) con.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
    
}
