package Controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import interfaces.IRol;
import logica.Rol;

import java.io.IOException;
import java.io.PrintWriter;

@WebServlet("/rol")
public class RolServlet extends HttpServlet {
    
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        String action = request.getParameter("action");
        String idRol = request.getParameter("id");
        
        // Si no hay acción específica o es "mostrar", mostrar el formulario
        if (action == null || action.isEmpty() || action.equals("mostrar")) {
            showRolForm(response, null, null, null, null);
            return;
        }
        
        // Si es buscar, buscar el rol
        if (action.equals("buscar") && idRol != null && !idRol.isEmpty()) {
            buscarRol(response, idRol);
            return;
        }
    }
    
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String action = request.getParameter("action");
        String idRol = request.getParameter("idRol");
        String nombreRol = request.getParameter("nombreRol");
        String descripcionRol = request.getParameter("descripcionRol");
        String estadoRol = request.getParameter("estadoRol");
        
        try {
            // Seleccionar la acción a realizar
            if (action == null || action.isEmpty()) {
                showRolForm(response, null, null, null, "Error: No se especificó una acción");
                return;
            }
            
            IRol eRol = new Rol();
            
            switch (action) {
                case "agregar":
                    eRol.agregarRol(nombreRol, descripcionRol);
                    showRolForm(response, nombreRol, descripcionRol, "ACTIVO", "Rol agregado correctamente");
                    break;
                case "actualizar":
                    if (idRol == null || idRol.trim().isEmpty()) {
                        showRolForm(response, nombreRol, descripcionRol, estadoRol, "Se requiere el ID del rol para actualizar");
                        return;
                    }
                    eRol.actualizarRol(Integer.parseInt(idRol), nombreRol, descripcionRol, estadoRol);
                    showRolForm(response, nombreRol, descripcionRol, estadoRol, "Rol actualizado correctamente", idRol);
                    break;
                case "eliminar":
                    if (idRol == null || idRol.trim().isEmpty()) {
                        showRolForm(response, null, null, null, "Se requiere el ID del rol para eliminarlo");
                        return;
                    }
                    eRol.eliminarRol(Integer.parseInt(idRol));
                    showRolForm(response, null, null, null, "Rol eliminado correctamente");
                    break;
                case "buscar":
                    buscarRol(response, nombreRol != null ? nombreRol : idRol);
                    break;
                default:
                    showRolForm(response, null, null, null, "Acción no válida");
                    break;
            }
        } catch (NumberFormatException e) {
            showRolForm(response, nombreRol, descripcionRol, estadoRol, "Error: ID de rol no válido", idRol);
        } catch (IllegalArgumentException e) {
            showRolForm(response, nombreRol, descripcionRol, estadoRol, "Error: " + e.getMessage(), idRol);
        } catch (IllegalStateException e) {
            showRolForm(response, nombreRol, descripcionRol, estadoRol, "Error: " + e.getMessage(), idRol);
        } catch (Exception e) {
            e.printStackTrace();
            showRolForm(response, nombreRol, descripcionRol, estadoRol, "Error en el sistema: " + e.getMessage(), idRol);
        }
    }

    private void buscarRol(HttpServletResponse response, String busqueda) throws IOException {
        String mensaje = null;
        String nombre = null;
        String descripcion = null;
        String estado = null;
        String idRol = null;
        
        try {
            IRol eRol = new Rol();
            Rol rol = eRol.buscarRol(busqueda);
            
            if (rol != null) {
                idRol = String.valueOf(rol.pkidrol);
                nombre = rol.nombrerol;
                descripcion = rol.descripcionrol;
                estado = rol.estadorol;
            } else {
                mensaje = "No se encontró el rol.";
            }
        } catch (Exception e) {
            e.printStackTrace();
            mensaje = "Error al buscar el rol: " + e.getMessage();
        }
        
        showRolForm(response, nombre, descripcion, estado, mensaje, idRol);
    }
    
    // Método auxiliar para mostrar el formulario de gestión de roles con ID oculto
    private void showRolForm(HttpServletResponse response, String nombre, String descripcion, String estado, String mensaje) throws IOException {
        showRolForm(response, nombre, descripcion, estado, mensaje, null);
    }
    
    // Método auxiliar para mostrar el formulario de gestión de roles
    private void showRolForm(HttpServletResponse response, String nombre, String descripcion, String estado, String mensaje, String idRol) throws IOException {
        response.setContentType("text/html;charset=UTF-8");
        try (PrintWriter out = response.getWriter()) {
            out.println("<!DOCTYPE html>");
            out.println("<html lang=\"es\">");
            out.println("<head>");
            out.println("  <meta charset=\"UTF-8\">");
            out.println("  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">");
            out.println("  <title>Gestión de Rol | Camaleon Reserva</title>");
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
            out.println("    .role-container {");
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
            out.println("  <div class=\"role-container\">");
            out.println("    <div class=\"title\">Gestión de Rol</div>");
            
            // Formulario de búsqueda
            out.println("    <form action=\"rol\" method=\"post\" class=\"search-bar\">");
            out.println("      <input type=\"hidden\" name=\"action\" value=\"buscar\">");
            out.println("      <input type=\"text\" name=\"nombreRol\" placeholder=\"Buscar rol\" required>");
            out.println("      <button type=\"submit\"><img src=\"https://cdn-icons-png.flaticon.com/512/622/622669.png\" alt=\"Buscar\"></button>");
            out.println("    </form>");
            
            // Mensaje de resultado (éxito o error)
            if (mensaje != null && !mensaje.isEmpty()) {
                String messageClass = mensaje.toLowerCase().contains("error") ? "error" : "success";
                out.println("    <div class=\"message " + messageClass + "\">" + mensaje + "</div>");
            }
            
            // Formulario principal
            out.println("    <form action=\"rol\" method=\"post\" id=\"rolForm\">");
            out.println("      <input type=\"hidden\" name=\"action\" id=\"formAction\" value=\"agregar\">");
            if (idRol != null && !idRol.isEmpty()) {
                out.println("      <input type=\"hidden\" name=\"idRol\" id=\"idRolHidden\" value=\"" + idRol + "\">");
            }
            
            out.println("      <div class=\"form-group\">");
            out.println("        <label for=\"nombreRol\">Nombre Rol</label>");
            out.println("        <input type=\"text\" id=\"nombreRol\" name=\"nombreRol\" value=\"" + (nombre != null ? nombre : "") + "\">");
            out.println("      </div>");
            
            out.println("      <div class=\"form-group\">");
            out.println("        <label for=\"descripcionRol\">Descripción del Rol</label>");
            out.println("        <input type=\"text\" id=\"descripcionRol\" name=\"descripcionRol\" value=\"" + (descripcion != null ? descripcion : "") + "\">");
            out.println("      </div>");
            
            if (estado != null && !estado.isEmpty()) {
                out.println("      <div class=\"form-group\">");
                out.println("        <label for=\"estadoRol\">Estado</label>");
                out.println("        <select id=\"estadoRol\" name=\"estadoRol\">");
                out.println("          <option value=\"ACTIVO\"" + (estado.equalsIgnoreCase("ACTIVO") ? " selected" : "") + ">ACTIVO</option>");
                out.println("          <option value=\"INACTIVO\"" + (estado.equalsIgnoreCase("INACTIVO") ? " selected" : "") + ">INACTIVO</option>");
                out.println("        </select>");
                out.println("      </div>");
                
                out.println("      <div class=\"status\">" + estado + "</div>");
            }
            
            // Botones de acción
            out.println("      <div class=\"button-group\">");
            out.println("        <button type=\"button\" class=\"button-blue\" onclick=\"setAction('eliminar')\">Eliminar</button>");
            out.println("        <button type=\"button\" class=\"button-blue\" onclick=\"setAction('agregar')\">Agregar</button>");
            out.println("        <button type=\"button\" class=\"button-blue\" onclick=\"setAction('actualizar')\">Actualizar</button>");
            out.println("      </div>");
            out.println("    </form>");
            
            // JavaScript para manejar las acciones de los botones
            out.println("    <script>");
            out.println("      function setAction(action) {");
            out.println("        document.getElementById('formAction').value = action;");
            out.println("        document.getElementById('rolForm').submit();");
            out.println("      }");
            out.println("    </script>");
            
            out.println("  </div>");
            out.println("</body>");
            out.println("</html>");
        }
    }
}