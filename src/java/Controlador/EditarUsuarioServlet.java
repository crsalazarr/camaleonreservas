package Controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import javax.naming.Context;
import javax.naming.InitialContext;
import javax.sql.DataSource;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@WebServlet(urlPatterns = {"/editarUsuario", "/agregarPermiso", "/eliminarPermiso"})
public class EditarUsuarioServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        // Establecer la codificación para evitar problemas con caracteres especiales
        response.setContentType("text/html; charset=UTF-8");
        PrintWriter out = response.getWriter();

        // Obtener la cédula del usuario a editar
        String cedulausuario = request.getParameter("cedulausuario");

        // Si no se proporciona cedulausuario como parámetro, intentar obtenerlo de la sesión
        if (cedulausuario == null || cedulausuario.isEmpty()) {
            HttpSession session = request.getSession(false);
            if (session != null && session.getAttribute("cedulaUsuario") != null) {
                cedulausuario = String.valueOf(session.getAttribute("cedulaUsuario"));
            }
        }

        // Conexión a la base de datos
        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;
        PreparedStatement stmtRolPermisos = null;
        ResultSet rsRolPermisos = null;
        PreparedStatement stmtAllPermisos = null;
        ResultSet rsAllPermisos = null;

        try {
            // Usar DataSource en lugar de conexión directa
            Context ctx = new InitialContext();
            DataSource ds = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
            conn = ds.getConnection();

            // Consulta SQL para obtener los datos del usuario
            String query = "SELECT nombreusuario, direccionusuario, telefonousuario, correousuario, fkidrol, estadousuario FROM usuario WHERE cedulausuario = ?";
            stmt = conn.prepareStatement(query);
            stmt.setString(1, cedulausuario);
            rs = stmt.executeQuery();

            // Lista para almacenar los permisos activos del rol del usuario
            List<Map<String, String>> permisosRol = new ArrayList<>();
            List<Map<String, String>> permisosDisponibles = new ArrayList<>();

            // Si el usuario existe, obtenemos los datos
            if (rs.next()) {
                String nombre = rs.getString("nombreusuario");
                String direccion = rs.getString("direccionusuario");
                String telefono = rs.getString("telefonousuario");
                String correo = rs.getString("correousuario");
                String rolId = rs.getString("fkidrol");
                String estado = rs.getString("estadousuario");

                // Consulta para obtener los permisos asociados al rol del usuario
                String queryRolPermisos = "SELECT p.pkidpermiso, p.nombrepermiso, p.descripcionpermiso FROM permiso p " +
                                          "INNER JOIN rolpermiso rp ON p.pkidpermiso = rp.fkidpermiso " +
                                          "WHERE rp.fkidrol = ? AND p.estadopermiso = 'ACTIVO'";
                stmtRolPermisos = conn.prepareStatement(queryRolPermisos);
                stmtRolPermisos.setString(1, rolId);
                rsRolPermisos = stmtRolPermisos.executeQuery();
                
                // Guardar los permisos del rol
                while (rsRolPermisos != null && rsRolPermisos.next()) {
                    Map<String, String> permiso = new HashMap<>();
                    permiso.put("id", rsRolPermisos.getString("pkidpermiso"));
                    permiso.put("nombre", rsRolPermisos.getString("nombrepermiso"));
                    permiso.put("descripcion", rsRolPermisos.getString("descripcionpermiso"));
                    permisosRol.add(permiso);
                }

                // Consulta para obtener todos los permisos disponibles que NO estén en el rol actual
                String queryAllPermisos = "SELECT p.pkidpermiso, p.nombrepermiso, p.descripcionpermiso FROM permiso p " +
                                         "WHERE p.estadopermiso = 'ACTIVO' AND p.pkidpermiso NOT IN " +
                                         "(SELECT rp.fkidpermiso FROM rolpermiso rp WHERE rp.fkidrol = ?)";
                stmtAllPermisos = conn.prepareStatement(queryAllPermisos);
                stmtAllPermisos.setString(1, rolId);
                rsAllPermisos = stmtAllPermisos.executeQuery();
                
                // Guardar todos los permisos disponibles
                while (rsAllPermisos != null && rsAllPermisos.next()) {
                    Map<String, String> permiso = new HashMap<>();
                    permiso.put("id", rsAllPermisos.getString("pkidpermiso"));
                    permiso.put("nombre", rsAllPermisos.getString("nombrepermiso"));
                    permiso.put("descripcion", rsAllPermisos.getString("descripcionpermiso"));
                    permisosDisponibles.add(permiso);
                }

                // HTML dinámico con los datos del usuario
                out.println("<!DOCTYPE html>");
                out.println("<html lang='es'>");
                out.println("<head>");
                out.println("<meta charset='UTF-8'>");
                out.println("<meta name='viewport' content='width=device-width, initial-scale=1.0'>");
                out.println("<title>Editar Usuario | Camaleon Reserva</title>");
                out.println("<style>");
                out.println("* { margin: 0; padding: 0; box-sizing: border-box; }");
                out.println("body { background-color: #f5f5f5; min-height: 100vh; display: flex; justify-content: center; align-items: center; padding: 20px; font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; }");
                out.println(".form-container { background: white; border-radius: 10px; box-shadow: 0 5px 15px rgba(0, 0, 0, 0.1); width: 100%; max-width: 750px; padding: 30px 40px; }");
                out.println(".title { font-size: 24px; font-weight: bold; text-align: center; margin-bottom: 30px; color: #333; }");
                out.println(".form-grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 20px; margin-bottom: 30px; }");
                out.println(".form-group { display: flex; flex-direction: column; margin-bottom: 20px; }");
                out.println("label { font-size: 14px; color: #555; margin-bottom: 6px; }");
                out.println("input[type=\"text\"], input[type=\"email\"], select { padding: 10px; border: 1px solid #ddd; border-radius: 6px; font-size: 14px; width: 100%; }");
                out.println("input[type=\"text\"]:focus, input[type=\"email\"]:focus, select:focus { border-color: #15b5b0; outline: none; }");
                out.println(".permissions-section { margin-top: 20px; }");
                out.println(".permissions-add { display: flex; gap: 10px; margin-top: 10px; align-items: center; }");
                out.println(".permissions-list { margin-top: 10px; font-size: 14px; color: #555; }");
                out.println(".button-blue { background-color: #15b5b0; color: white; border: none; border-radius: 6px; padding: 10px 20px; font-size: 14px; cursor: pointer; transition: background-color 0.3s; }");
                out.println(".button-blue:hover { background-color: #109e99; }");
                out.println(".buttons-bottom { display: flex; justify-content: center; gap: 30px; margin-top: 40px; }");
                out.println(".large-button { background-color: #15b5b0; color: white; border: none; border-radius: 6px; padding: 14px 20px; font-size: 16px; cursor: pointer; transition: background-color 0.3s; width: 220px; }");
                out.println(".large-button:hover { background-color: #109e99; }");
                out.println(".message { padding: 12px; border-radius: 6px; margin-bottom: 20px; text-align: center; }");
                out.println(".error { background-color: #fdeaea; color: #e74c3c; border: 1px solid #f5b7b1; }");
                out.println(".success { background-color: #e8f8f5; color: #27ae60; border: 1px solid #a9dfbf; }");
                out.println(".permission-item { display: flex; justify-content: space-between; align-items: center; padding: 8px 12px; background-color: #f8f9fa; border-radius: 6px; margin-bottom: 8px; }");
                out.println(".permission-item .name { flex-grow: 1; }");
                out.println(".permission-item .action { color: #e74c3c; cursor: pointer; font-size: 13px; padding: 2px 5px; }");
                out.println(".permission-item .action:hover { text-decoration: underline; }");
                out.println("</style>");
                out.println("</head>");
                out.println("<body>");
                out.println("<div class='form-container'>");
                out.println("<div class='title'>Editar Usuario</div>");
                
                // Mostrar mensaje si existe
                String message = request.getParameter("message");
                String messageType = request.getParameter("type");
                if (message != null && !message.isEmpty()) {
                    out.println("<div class='message " + (messageType != null && messageType.equals("error") ? "error" : "success") + "'>");
                    out.println(message);
                    out.println("</div>");
                }
                
                out.println("<form method='POST' action='" + request.getContextPath() + "/editarUsuario'>");
                out.println("<input type='hidden' name='cedulausuario' value='" + cedulausuario + "'/>");
                
                out.println("<div class='form-grid'>");
                out.println("<div class='form-group'>");
                out.println("<label for='nombre'>Nombre completo</label>");
                out.println("<input type='text' id='nombre' name='nombre' value='" + nombre + "' required>");
                out.println("</div>");
                out.println("<div class='form-group'>");
                out.println("<label for='direccion'>Dirección</label>");
                out.println("<input type='text' id='direccion' name='direccion' value='" + direccion + "' required>");
                out.println("</div>");
                out.println("<div class='form-group'>");
                out.println("<label for='telefono'>Teléfono</label>");
                out.println("<input type='text' id='telefono' name='telefono' value='" + telefono + "' required>");
                out.println("</div>");
                out.println("<div class='form-group'>");
                out.println("<label for='correo'>Correo Electrónico</label>");
                out.println("<input type='email' id='correo' name='correo' value='" + correo + "' required>");
                out.println("</div>");
                out.println("</div>");
                
                // Añadir selector de estado del usuario
                out.println("<div class='form-group'>");
                out.println("<label for='estado'>Estado</label>");
                out.println("<select id='estado' name='estado' required>");
                out.println("<option value='ACTIVO' " + ("ACTIVO".equals(estado) ? "selected" : "") + ">ACTIVO</option>");
                out.println("<option value='INACTIVO' " + ("INACTIVO".equals(estado) ? "selected" : "") + ">INACTIVO</option>");
                out.println("</select>");
                out.println("</div>");
                
                out.println("<div class='form-group'>");
                out.println("<label for='rol'>Rol</label>");
                out.println("<select id='rol' name='rol' required>");
                // Los roles según la base de datos son: 1=Cliente, 2=Administrador, 3=Empleado
                out.println("<option value='3' " + ("3".equals(rolId) ? "selected" : "") + ">Cliente</option>");
                out.println("<option value='1' " + ("1".equals(rolId) ? "selected" : "") + ">Administrador</option>");
                out.println("<option value='2' " + ("2".equals(rolId) ? "selected" : "") + ">Empleado</option>");
                out.println("</select>");
                out.println("</div>");
                
                // Mostrar permisos asociados al rol
                out.println("<div class='permissions-section'>");
                out.println("<label>Permisos actuales del rol</label>");
                out.println("<div class='permissions-list'>");

                // Mostrar los permisos actuales del rol con opción para eliminar
                if (permisosRol.isEmpty()) {
                    out.println("<p>Este rol no tiene permisos asignados.</p>");
                } else {
                    for (Map<String, String> permiso : permisosRol) {
                        out.println("<div class='permission-item'>");
                        out.println("<div class='name'>" + permiso.get("nombre") + "</div>");
                        out.println("<a class='action' href='" + request.getContextPath() + 
                                    "/eliminarPermiso?cedulausuario=" + cedulausuario + 
                                    "&rolid=" + rolId + 
                                    "&permisoid=" + permiso.get("id") + 
                                    "'>Eliminar</a>");
                        out.println("</div>");
                    }
                }

                out.println("</div>"); // Cierre de permissions-list
                
                // Agregar nuevos permisos
                out.println("<div class='permissions-add'>");
                out.println("<select id='permisoNuevo' name='permisoNuevo' style='flex-grow: 1;'>");
                
                if (permisosDisponibles.isEmpty()) {
                    out.println("<option value=''>No hay permisos disponibles</option>");
                } else {
                    out.println("<option value=''>Seleccione un permiso...</option>");
                    for (Map<String, String> permiso : permisosDisponibles) {
                        out.println("<option value='" + permiso.get("id") + "'>" + permiso.get("nombre") + "</option>");
                    }
                }
                
                out.println("</select>");
                out.println("<a class='button-blue' href='#' onclick='agregarPermiso(); return false;'>Agregar</a>");
                out.println("</div>"); // Cierre de permissions-add
                
                // Script para agregar permiso
                out.println("<script>");
                out.println("function agregarPermiso() {");
                out.println("  var permisoId = document.getElementById('permisoNuevo').value;");
                out.println("  if (permisoId) {");
                out.println("    window.location.href = '" + request.getContextPath() + "/agregarPermiso?cedulausuario=" + 
                            cedulausuario + "&rolid=" + rolId + "&permisoid=' + permisoId;");
                out.println("  }");
                out.println("}");
                out.println("</script>");
                
                out.println("</div>"); // Cierre de permissions-section
                
                out.println("<div class='buttons-bottom'>");
                out.println("<button type='button' class='large-button' onclick='window.location.href=\"" + 
                            request.getContextPath() + "/restablecerContrasena?cedulausuario=" + cedulausuario + "\"'>Restablecer Contraseña</button>");
                out.println("<button class='large-button' type='submit'>Guardar cambios</button>");
                out.println("</div>");
                out.println("</form>");
                out.println("</div>");
                
                out.println("</body>");
                out.println("</html>");
            } else {
                out.println("<p>Error: Usuario no encontrado.</p>");
            }

        } catch (Exception e) {
            e.printStackTrace();
            out.println("<p>Error al procesar la solicitud.</p>");
        } finally {
            try {
                if (rsAllPermisos != null) rsAllPermisos.close();
                if (stmtAllPermisos != null) stmtAllPermisos.close();
                if (rsRolPermisos != null) rsRolPermisos.close();
                if (stmtRolPermisos != null) stmtRolPermisos.close();
                if (rs != null) rs.close();
                if (stmt != null) stmt.close();
                if (conn != null) conn.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        // Establecer la codificación para los parámetros
        request.setCharacterEncoding("UTF-8");
        
        // Obtener los parámetros del formulario
        String nombre = request.getParameter("nombre");
        String direccion = request.getParameter("direccion");
        String telefono = request.getParameter("telefono");
        String correo = request.getParameter("correo");
        String rol = request.getParameter("rol");
        String cedulausuario = request.getParameter("cedulausuario");
        String estado = request.getParameter("estado");

        // Validar que todos los campos requeridos estén presentes
        if (nombre == null || nombre.trim().isEmpty() || 
            direccion == null || direccion.trim().isEmpty() || 
            telefono == null || telefono.trim().isEmpty() || 
            correo == null || correo.trim().isEmpty() || 
            rol == null || rol.trim().isEmpty() || 
            estado == null || estado.trim().isEmpty() ||
            cedulausuario == null || cedulausuario.trim().isEmpty()) {
            
            // Redirigir con mensaje de error
            response.sendRedirect(request.getContextPath() + "/editarUsuario?cedulausuario=" + cedulausuario 
                                + "&message=Todos los campos son obligatorios&type=error");
            return;
        }

        // Conexión a la base de datos
        Connection conn = null;
        PreparedStatement stmt = null;

        try {
            // Usar DataSource en lugar de conexión directa
            Context ctx = new InitialContext();
            DataSource ds = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
            conn = ds.getConnection();
            
            // Iniciar transacción
            conn.setAutoCommit(false);

            // Consulta para actualizar los datos del usuario incluyendo el estado
            String query = "UPDATE usuario SET nombreusuario = ?, direccionusuario = ?, telefonousuario = ?, correousuario = ?, fkidrol = ?, estadousuario = ? WHERE cedulausuario = ?";
            stmt = conn.prepareStatement(query);
            stmt.setString(1, nombre);
            stmt.setString(2, direccion);
            stmt.setString(3, telefono);
            stmt.setString(4, correo);
            stmt.setString(5, rol);
            stmt.setString(6, estado);
            stmt.setString(7, cedulausuario);

            int filasActualizadas = stmt.executeUpdate();
            
            // Confirmar la transacción
            conn.commit();

            if (filasActualizadas > 0) {
                // Actualizar la sesión con el nuevo nombre si corresponde
                HttpSession session = request.getSession(false);
                if (session != null && session.getAttribute("cedulaUsuario") != null) {
                    int cedulaSesion = (int) session.getAttribute("cedulaUsuario");
                    if (String.valueOf(cedulaSesion).equals(cedulausuario)) {
                        session.setAttribute("nombreUsuario", nombre);
                    }
                }
                
                // Redirigir con mensaje de éxito
                response.sendRedirect(request.getContextPath() + "/editarUsuario?cedulausuario=" + cedulausuario 
                                    + "&message=Usuario actualizado correctamente&type=success");
            } else {
                // Redirigir con mensaje de error
                response.sendRedirect(request.getContextPath() + "/editarUsuario?cedulausuario=" + cedulausuario 
                                    + "&message=No se pudo actualizar el usuario&type=error");
            }

        } catch (Exception e) {
            // Revertir la transacción en caso de error
            try {
                if (conn != null) {
                    conn.rollback();
                }
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
            
            e.printStackTrace();
            // Redirigir con mensaje de error
            response.sendRedirect(request.getContextPath() + "/editarUsuario?cedulausuario=" + cedulausuario 
                                + "&message=Error: " + e.getMessage() + "&type=error");
        } finally {
            try {
                if (stmt != null) stmt.close();
                if (conn != null) {
                    conn.setAutoCommit(true);
                    conn.close();
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }
    
    // Método para agregar un permiso al rol
    private void agregarPermiso(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        
        String cedulausuario = request.getParameter("cedulausuario");
        String rolId = request.getParameter("rolid");
        String permisoId = request.getParameter("permisoid");
        
        if (rolId == null || rolId.trim().isEmpty() || 
            permisoId == null || permisoId.trim().isEmpty()) {
            response.sendRedirect(request.getContextPath() + "/editarUsuario?cedulausuario=" + cedulausuario + 
                                "&message=Datos incompletos para agregar permiso&type=error");
            return;
        }
        
        Connection conn = null;
        PreparedStatement stmt = null;
        
        try {
            // Usar DataSource en lugar de conexión directa
            Context ctx = new InitialContext();
            DataSource ds = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
            conn = ds.getConnection();
            
            // Verificar si el permiso ya existe para este rol
            PreparedStatement checkStmt = conn.prepareStatement(
                "SELECT 1 FROM rolpermiso WHERE fkidrol = ? AND fkidpermiso = ?");
            checkStmt.setString(1, rolId);
            checkStmt.setString(2, permisoId);
            ResultSet checkRs = checkStmt.executeQuery();
            
            if (checkRs.next()) {
                // El permiso ya existe
                response.sendRedirect(request.getContextPath() + "/editarUsuario?cedulausuario=" + cedulausuario + 
                                    "&message=El permiso ya está asignado a este rol&type=error");
                return;
            }
            
            // Insertar el nuevo permiso
            stmt = conn.prepareStatement("INSERT INTO rolpermiso (fkidrol, fkidpermiso) VALUES (?, ?)");
            stmt.setString(1, rolId);
            stmt.setString(2, permisoId);
            int filasInsertadas = stmt.executeUpdate();
            
            if (filasInsertadas > 0) {
                response.sendRedirect(request.getContextPath() + "/editarUsuario?cedulausuario=" + cedulausuario + 
                                    "&message=Permiso agregado correctamente&type=success");
            } else {
                response.sendRedirect(request.getContextPath() + "/editarUsuario?cedulausuario=" + cedulausuario + 
                                    "&message=No se pudo agregar el permiso&type=error");
            }
            
        } catch (Exception e) {
            e.printStackTrace();
            response.sendRedirect(request.getContextPath() + "/editarUsuario?cedulausuario=" + cedulausuario + 
                                "&message=Error: " + e.getMessage() + "&type=error");
        } finally {
            try {
                if (stmt != null) stmt.close();
                if (conn != null) conn.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }
    
    // Método para eliminar un permiso del rol
    private void eliminarPermiso(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        
        String cedulausuario = request.getParameter("cedulausuario");
        String rolId = request.getParameter("rolid");
        String permisoId = request.getParameter("permisoid");
        
        if (rolId == null || rolId.trim().isEmpty() || 
            permisoId == null || permisoId.trim().isEmpty()) {
            response.sendRedirect(request.getContextPath() + "/editarUsuario?cedulausuario=" + cedulausuario + 
                                "&message=Datos incompletos para eliminar permiso&type=error");
            return;
        }
        
        Connection conn = null;
        PreparedStatement stmt = null;
        
        try {
            // Usar DataSource en lugar de conexión directa
            Context ctx = new InitialContext();
            DataSource ds = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
            conn = ds.getConnection();
            
            // Eliminar el permiso del rol
            stmt = conn.prepareStatement("DELETE FROM rolpermiso WHERE fkidrol = ? AND fkidpermiso = ?");
            stmt.setString(1, rolId);
            stmt.setString(2, permisoId);
            int filasEliminadas = stmt.executeUpdate();
            
            if (filasEliminadas > 0) {
                response.sendRedirect(request.getContextPath() + "/editarUsuario?cedulausuario=" + cedulausuario + 
                                    "&message=Permiso eliminado correctamente&type=success");
            } else {
                response.sendRedirect(request.getContextPath() + "/editarUsuario?cedulausuario=" + cedulausuario + 
                                    "&message=No se pudo eliminar el permiso&type=error");
            }
            
        } catch (Exception e) {
            e.printStackTrace();
            response.sendRedirect(request.getContextPath() + "/editarUsuario?cedulausuario=" + cedulausuario + 
                                "&message=Error: " + e.getMessage() + "&type=error");
        } finally {
            try {
                if (stmt != null) stmt.close();
                if (conn != null) conn.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }
    
    @Override
    protected void service(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        String uri = request.getRequestURI();
        String path = uri.substring(uri.lastIndexOf('/') + 1);
        
        if ("agregarPermiso".equals(path)) {
            agregarPermiso(request, response);
        } else if ("eliminarPermiso".equals(path)) {
            eliminarPermiso(request, response);
        } else {
            super.service(request, response);
        }
    }
}