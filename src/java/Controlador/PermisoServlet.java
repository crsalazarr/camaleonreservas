package Controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import interfaces.IPermiso;
import logica.Permiso;
import java.io.IOException;
import java.io.PrintWriter;

@WebServlet("/permiso")
public class PermisoServlet extends HttpServlet {
    
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        String action = request.getParameter("action");
        String idPermiso = request.getParameter("id");
        
        if (action == null || action.isEmpty() || action.equals("mostrar")) {
            showPermisoForm(response, null, null, null, null);
            return;
        }
        
        if (action.equals("buscar") && idPermiso != null && !idPermiso.isEmpty()) {
            buscarPermiso(response, idPermiso);
            return;
        }
    }
    
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String action = request.getParameter("action");
        String idPermiso = request.getParameter("idPermiso");
        String nombrePermiso = request.getParameter("nombrePermiso");
        String descripcionPermiso = request.getParameter("descripcionPermiso");
        String estadoPermiso = request.getParameter("estadoPermiso");
        
        try {
            if (action == null || action.isEmpty()) {
                showPermisoForm(response, null, null, null, "Error: No se especificó una acción");
                return;
            }
            
            IPermiso ePermiso = new Permiso();
            
            switch (action) {
                case "agregar":
                    ePermiso.agregarPermiso(nombrePermiso, descripcionPermiso);
                    showPermisoForm(response, nombrePermiso, descripcionPermiso, "ACTIVO", "Permiso agregado correctamente");
                    break;
                case "actualizar":
                    if (idPermiso == null || idPermiso.trim().isEmpty()) {
                        showPermisoForm(response, nombrePermiso, descripcionPermiso, estadoPermiso, "Se requiere el ID del permiso para actualizar");
                        return;
                    }
                    ePermiso.actualizarPermiso(Integer.parseInt(idPermiso), nombrePermiso, descripcionPermiso, estadoPermiso);
                    showPermisoForm(response, nombrePermiso, descripcionPermiso, estadoPermiso, "Permiso actualizado correctamente", idPermiso);
                    break;
                case "eliminar":
                    if (idPermiso == null || idPermiso.trim().isEmpty()) {
                        showPermisoForm(response, null, null, null, "Se requiere el ID del permiso para eliminarlo");
                        return;
                    }
                    ePermiso.eliminarPermiso(Integer.parseInt(idPermiso));
                    showPermisoForm(response, null, null, null, "Permiso eliminado correctamente");
                    break;
                case "buscar":
                    buscarPermiso(response, nombrePermiso != null ? nombrePermiso : idPermiso);
                    break;
                default:
                    showPermisoForm(response, null, null, null, "Acción no válida");
                    break;
            }
        } catch (NumberFormatException e) {
            showPermisoForm(response, nombrePermiso, descripcionPermiso, estadoPermiso, "Error: ID de permiso no válido", idPermiso);
        } catch (IllegalArgumentException e) {
            showPermisoForm(response, nombrePermiso, descripcionPermiso, estadoPermiso, "Error: " + e.getMessage(), idPermiso);
        } catch (IllegalStateException e) {
            showPermisoForm(response, nombrePermiso, descripcionPermiso, estadoPermiso, "Error: " + e.getMessage(), idPermiso);
        } catch (Exception e) {
            e.printStackTrace();
            showPermisoForm(response, nombrePermiso, descripcionPermiso, estadoPermiso, "Error en el sistema: " + e.getMessage(), idPermiso);
        }
    }

    private void buscarPermiso(HttpServletResponse response, String busqueda) throws IOException {
        String mensaje = null;
        String nombre = null;
        String descripcion = null;
        String estado = null;
        String idPermiso = null;
        
        try {
            IPermiso ePermiso = new Permiso();
            Permiso permiso = ePermiso.buscarPermiso(busqueda);
            
            if (permiso != null) {
                idPermiso = String.valueOf(permiso.pkidpermiso);
                nombre = permiso.nombrepermiso;
                descripcion = permiso.descripcionpermiso;
                estado = permiso.estadopermiso;
            } else {
                mensaje = "No se encontró el permiso.";
            }
        } catch (Exception e) {
            e.printStackTrace();
            mensaje = "Error al buscar el permiso: " + e.getMessage();
        }
        
        showPermisoForm(response, nombre, descripcion, estado, mensaje, idPermiso);
    }
    
    private void showPermisoForm(HttpServletResponse response, String nombre, String descripcion, String estado, String mensaje) throws IOException {
        showPermisoForm(response, nombre, descripcion, estado, mensaje, null);
    }
    
    private void showPermisoForm(HttpServletResponse response, String nombre, String descripcion, String estado, String mensaje, String idPermiso) throws IOException {
        response.setContentType("text/html;charset=UTF-8");
        try (PrintWriter out = response.getWriter()) {
            out.println("<!DOCTYPE html>");
            out.println("<html lang=\"es\">");
            out.println("<head>");
            out.println("  <meta charset=\"UTF-8\">");
            out.println("  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">");
            out.println("  <title>Gestión de Permisos | Camaleon Reserva</title>");
            out.println("  <style>");
            out.println("    * {");
            out.println("      margin: 0;");
            out.println("      padding: 0;");
            out.println("      box-sizing: border-box;");
            out.println("      font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif;");
            out.println("    }");
            out.println("    body {");
            out.println("      background-color: #f5f5f5;");
            out.println("      min-height: 100vh;");
            out.println("      display: flex;");
            out.println("      justify-content: center;");
            out.println("      align-items: center;");
            out.println("      padding: 20px;");
            out.println("    }");
            out.println("    .permission-container {");
            out.println("      background: white;");
            out.println("      border-radius: 10px;");
            out.println("      box-shadow: 0 5px 15px rgba(0,0,0,0.1);");
            out.println("      width: 100%;");
            out.println("      max-width: 400px;");
            out.println("      padding: 30px 30px;");
            out.println("      text-align: center;");
            out.println("    }");
            out.println("    .title {");
            out.println("      font-size: 24px;");
            out.println("      font-weight: bold;");
            out.println("      margin-bottom: 20px;");
            out.println("      color: #333;");
            out.println("    }");
            out.println("    .search-bar {");
            out.println("      display: flex;");
            out.println("      justify-content: center;");
            out.println("      margin-bottom: 20px;");
            out.println("      gap: 10px;");
            out.println("    }");
            out.println("    .search-bar input {");
            out.println("      width: 200px;");
            out.println("      padding: 8px 12px;");
            out.println("      border: 1px solid #ddd;");
            out.println("      border-radius: 6px;");
            out.println("      font-size: 14px;");
            out.println("    }");
            out.println("    .search-bar button {");
            out.println("      background-color: #15b5b0;");
            out.println("      border: none;");
            out.println("      padding: 8px;");
            out.println("      border-radius: 6px;");
            out.println("      cursor: pointer;");
            out.println("    }");
            out.println("    .search-bar img {");
            out.println("      width: 16px;");
            out.println("      height: 16px;");
            out.println("    }");
            out.println("    .form-group {");
            out.println("      margin-bottom: 15px;");
            out.println("      text-align: left;");
            out.println("    }");
            out.println("    label {");
            out.println("      display: block;");
            out.println("      font-size: 14px;");
            out.println("      color: #555;");
            out.println("      margin-bottom: 5px;");
            out.println("    }");
            out.println("    input[type=\"text\"], select {");
            out.println("      width: 100%;");
            out.println("      padding: 10px;");
            out.println("      border: 1px solid #ddd;");
            out.println("      border-radius: 6px;");
            out.println("      font-size: 14px;");
            out.println("    }");
            out.println("    .status {");
            out.println("      margin-top: 20px;");
            out.println("      font-size: 18px;");
            out.println("      font-weight: bold;");
            out.println("      color: #15b5b0;");
            out.println("    }");
            out.println("    .message {");
            out.println("      margin: 15px 0;");
            out.println("      padding: 10px;");
            out.println("      border-radius: 6px;");
            out.println("      font-size: 14px;");
            out.println("      background-color: #f9f9f9;");
            out.println("      border: 1px solid #ddd;");
            out.println("    }");
            out.println("    .message.error {");
            out.println("      color: #c0392b;");
            out.println("      background-color: #fdeaea;");
            out.println("      border-color: #f5b7b1;");
            out.println("    }");
            out.println("    .message.success {");
            out.println("      color: #27ae60;");
            out.println("      background-color: #eafaf1;");
            out.println("      border-color: #a9dfbf;");
            out.println("    }");
            out.println("    .button-group {");
            out.println("      display: flex;");
            out.println("      justify-content: center;");
            out.println("      gap: 20px;");
            out.println("      margin-top: 30px;");
            out.println("    }");
            out.println("    .button-blue {");
            out.println("      background-color: #15b5b0;");
            out.println("      color: white;");
            out.println("      border: none;");
            out.println("      border-radius: 6px;");
            out.println("      padding: 10px 20px;");
            out.println("      font-size: 14px;");
            out.println("      cursor: pointer;");
            out.println("      transition: background-color 0.3s;");
            out.println("    }");
            out.println("    .button-blue:hover {");
            out.println("      background-color: #109e99;");
            out.println("    }");
            out.println("  </style>");
            out.println("</head>");
            out.println("<body>");
            out.println("  <div class=\"permission-container\">");
            out.println("    <div class=\"title\">Gestión de Permisos</div>");
            
            out.println("    <form action=\"permiso\" method=\"post\" class=\"search-bar\">");
            out.println("      <input type=\"hidden\" name=\"action\" value=\"buscar\">");
            out.println("      <input type=\"text\" name=\"nombrePermiso\" placeholder=\"Buscar permiso\" required>");
            out.println("      <button type=\"submit\"><img src=\"https://cdn-icons-png.flaticon.com/512/622/622669.png\" alt=\"Buscar\"></button>");
            out.println("    </form>");
            
            if (mensaje != null && !mensaje.isEmpty()) {
                String messageClass = mensaje.toLowerCase().contains("error") ? "error" : "success";
                out.println("    <div class=\"message " + messageClass + "\">" + mensaje + "</div>");
            }
            
            out.println("    <form action=\"permiso\" method=\"post\" id=\"permisoForm\">");
            out.println("      <input type=\"hidden\" name=\"action\" id=\"formAction\" value=\"agregar\">");
            if (idPermiso != null && !idPermiso.isEmpty()) {
                out.println("      <input type=\"hidden\" name=\"idPermiso\" id=\"idPermisoHidden\" value=\"" + idPermiso + "\">");
            }
            
            out.println("      <div class=\"form-group\">");
            out.println("        <label for=\"nombrePermiso\">Nombre Permiso</label>");
            out.println("        <input type=\"text\" id=\"nombrePermiso\" name=\"nombrePermiso\" value=\"" + (nombre != null ? nombre : "") + "\">");
            out.println("      </div>");
            
            out.println("      <div class=\"form-group\">");
            out.println("        <label for=\"descripcionPermiso\">Descripción del Permiso</label>");
            out.println("        <input type=\"text\" id=\"descripcionPermiso\" name=\"descripcionPermiso\" value=\"" + (descripcion != null ? descripcion : "") + "\">");
            out.println("      </div>");
            
            if (estado != null && !estado.isEmpty()) {
                out.println("      <div class=\"form-group\">");
                out.println("        <label for=\"estadoPermiso\">Estado</label>");
                out.println("        <select id=\"estadoPermiso\" name=\"estadoPermiso\">");
                out.println("          <option value=\"ACTIVO\"" + (estado.equalsIgnoreCase("ACTIVO") ? " selected" : "") + ">ACTIVO</option>");
                out.println("          <option value=\"INACTIVO\"" + (estado.equalsIgnoreCase("INACTIVO") ? " selected" : "") + ">INACTIVO</option>");
                out.println("        </select>");
                out.println("      </div>");
                
                out.println("      <div class=\"status\">" + estado + "</div>");
            }
            
            out.println("      <div class=\"button-group\">");
            out.println("        <button type=\"button\" class=\"button-blue\" onclick=\"setAction('eliminar')\">Eliminar</button>");
            out.println("        <button type=\"button\" class=\"button-blue\" onclick=\"setAction('agregar')\">Agregar</button>");
            out.println("        <button type=\"button\" class=\"button-blue\" onclick=\"setAction('actualizar')\">Actualizar</button>");
            out.println("      </div>");
            out.println("    </form>");
            
            out.println("    <script>");
            out.println("      function setAction(action) {");
            out.println("        document.getElementById('formAction').value = action;");
            out.println("        document.getElementById('permisoForm').submit();");
            out.println("      }");
            out.println("    </script>");
            
            out.println("  </div>");
            out.println("</body>");
            out.println("</html>");
        }
    }
}