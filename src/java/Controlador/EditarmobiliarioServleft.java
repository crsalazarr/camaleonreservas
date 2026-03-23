package Controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;
import javax.naming.Context;
import javax.naming.InitialContext;
import javax.sql.DataSource;
import interfaces.IMobiliario;
import logica.Mobiliario;

@WebServlet("/editarmobiliario")
public class EditarmobiliarioServleft extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        // Verificar si hay una acción de eliminación
        String action = request.getParameter("action");
        String idStr = request.getParameter("id");
        
        if (action != null && action.equals("delete") && idStr != null) {
            try {
                int id = Integer.parseInt(idStr);
                String resultado = eliminarMobiliario(id);
                
                request.getSession().setAttribute("mensaje", resultado);
                response.sendRedirect(request.getContextPath() + "/editarmobiliario");
                return;
            } catch (NumberFormatException e) {
                request.getSession().setAttribute("mensaje", "ID no válido");
                response.sendRedirect(request.getContextPath() + "/editarmobiliario");
                return;
            }
        }
        
        response.setContentType("text/html;charset=UTF-8");
        PrintWriter out = response.getWriter();

        String searchQuery = request.getParameter("search");
        String searchValue = (searchQuery != null && !searchQuery.trim().isEmpty()) ? searchQuery.trim() : "";

        IMobiliario mobiliarioDAO = new Mobiliario();
        List<Mobiliario> mobiliarioList;
        
        if (!searchValue.isEmpty()) {
            mobiliarioList = mobiliarioDAO.buscarMobiliarioPorNombre(searchValue);
        } else {
            mobiliarioList = mobiliarioDAO.obtenerTodosLosMobiliarios();
        }

        String mensaje = null;
        if(request.getSession().getAttribute("mensaje") != null) {
            mensaje = (String) request.getSession().getAttribute("mensaje");
            request.getSession().removeAttribute("mensaje");
        }

        out.println("<!DOCTYPE html>");
        out.println("<html lang='es' data-bs-theme='light'>");
        out.println("<head>");
        out.println("<meta charset='UTF-8'>");
        out.println("<meta name='viewport' content='width=device-width, initial-scale=1.0'>");
        out.println("<title>Administrar Mobiliario | Camaleon Reserva</title>");
        
        // CDNs consistentes
        out.println("<link href='https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css' rel='stylesheet'>");
        out.println("<link rel='stylesheet' href='https://cdn.jsdelivr.net/npm/bootstrap-icons@1.10.0/font/bootstrap-icons.css'>");
        out.println("<link href='https://fonts.googleapis.com/css2?family=Poppins:wght@300;400;500;600&display=swap' rel='stylesheet'>");
        
        // Estilos personalizados
        out.println("<style>");
        out.println(":root {");
        out.println("  --primary: #15b5b0;");
        out.println("  --primary-hover: #129a96;");
        out.println("  --primary-light: #e0f7f6;");
        out.println("  --secondary: #6c757d;");
        out.println("  --light: #f8f9fa;");
        out.println("  --dark: #212529;");
        out.println("  --border-radius: 12px;");
        out.println("  --box-shadow: 0 8px 24px rgba(0,0,0,0.08);");
        out.println("}");
        out.println("body {");
        out.println("  font-family: 'Poppins', sans-serif;");
        out.println("  background-color: #f5f7fa;");
        out.println("}");
        out.println(".admin-container {");
        out.println("  max-width: 1200px;");
        out.println("  margin: 2rem auto;");
        out.println("}");
        out.println(".admin-card {");
        out.println("  border: none;");
        out.println("  border-radius: var(--border-radius);");
        out.println("  box-shadow: var(--box-shadow);");
        out.println("}");
        out.println(".admin-header {");
        out.println("  background: var(--primary);");
        out.println("  color: white;");
        out.println("  border-radius: var(--border-radius) var(--border-radius) 0 0 !important;");
        out.println("}");
        out.println(".search-card {");
        out.println("  border: none;");
        out.println("  border-radius: var(--border-radius);");
        out.println("  box-shadow: var(--box-shadow);");
        out.println("  margin-bottom: 1.5rem;");
        out.println("}");
        out.println(".table-responsive {");
        out.println("  border-radius: var(--border-radius);");
        out.println("  overflow: hidden;");
        out.println("}");
        out.println(".table {");
        out.println("  margin-bottom: 0;");
        out.println("}");
        out.println(".table th {");
        out.println("  background-color: var(--primary-light);");
        out.println("  color: var(--primary);");
        out.println("  font-weight: 600;");
        out.println("}");
        out.println(".table-hover tbody tr:hover {");
        out.println("  background-color: rgba(21,181,176,0.05);");
        out.println("}");
        out.println(".status-badge {");
        out.println("  padding: 0.35rem 0.65rem;");
        out.println("  border-radius: 50px;");
        out.println("  font-size: 0.75rem;");
        out.println("  font-weight: 500;");
        out.println("}");
        out.println(".status-disponible {");
        out.println("  background-color: #d1fae5;");
        out.println("  color: #065f46;");
        out.println("}");
        out.println(".status-mantenimiento {");
        out.println("  background-color: #fee2e2;");
        out.println("  color: #991b1b;");
        out.println("}");
        out.println(".status-reservado {");
        out.println("  background-color: #dbeafe;");
        out.println("  color: #1e40af;");
        out.println("}");
        out.println(".status-fuera {");
        out.println("  background-color: #e5e7eb;");
        out.println("  color: #4b5563;");
        out.println("}");
        out.println(".product-img {");
        out.println("  width: 60px;");
        out.println("  height: 60px;");
        out.println("  object-fit: cover;");
        out.println("  border-radius: 8px;");
        out.println("  cursor: pointer;");
        out.println("  transition: transform 0.3s ease;");
        out.println("}");
        out.println(".product-img:hover {");
        out.println("  transform: scale(1.1);");
        out.println("}");
        out.println(".btn-sm {");
        out.println("  padding: 0.35rem 0.75rem;");
        out.println("  font-size: 0.875rem;");
        out.println("  border-radius: 8px;");
        out.println("}");
        out.println(".btn-primary {");
        out.println("  background-color: var(--primary);");
        out.println("  border-color: var(--primary);");
        out.println("}");
        out.println(".btn-primary:hover {");
        out.println("  background-color: var(--primary-hover);");
        out.println("  border-color: var(--primary-hover);");
        out.println("}");
        out.println(".btn-outline-secondary {");
        out.println("  border-color: var(--secondary);");
        out.println("  color: var(--secondary);");
        out.println("}");
        out.println(".btn-outline-danger {");
        out.println("  border-color: #dc3545;");
        out.println("  color: #dc3545;");
        out.println("}");
        out.println(".btn-outline-danger:hover {");
        out.println("  background-color: #dc3545;");
        out.println("  color: white;");
        out.println("}");
        out.println(".no-results {");
        out.println("  padding: 2rem;");
        out.println("  text-align: center;");
        out.println("  background-color: white;");
        out.println("  border-radius: var(--border-radius);");
        out.println("  box-shadow: var(--box-shadow);");
        out.println("}");
        out.println("</style>");
        out.println("</head>");
        
        out.println("<body>");
        
        // Barra de navegación
        out.println("<nav class='navbar navbar-expand-lg navbar-light bg-white mb-4'>");
        out.println("<div class='container'>");
        out.println("<a class='navbar-brand fw-bold' href='catalogo' style='color: var(--primary)'>");
        out.println("<i class='bi bi-box-seam me-2'></i>Camaleon Reserva");
        out.println("</a>");
        out.println("<div class='d-flex align-items-center'>");
        out.println("<a href='ListaMobiliario' class='btn btn-outline-secondary btn-sm me-2'>Volver</a>");
        out.println("</div>");
        out.println("</div>");
        out.println("</nav>");
        
        // Contenedor principal
        out.println("<div class='container admin-container'>");
        out.println("<div class='card admin-card'>");
        
        // Encabezado
        out.println("<div class='card-header admin-header py-3'>");
        out.println("<div class='d-flex justify-content-between align-items-center'>");
        out.println("<h5 class='mb-0 fw-medium'><i class='bi bi-box-seam me-2'></i>Administrar Mobiliario</h5>");
        out.println("<a href='formulariomobiliario' class='btn btn-primary btn-sm'>");
        out.println("<i class='bi bi-plus-lg me-1'></i>Agregar Mobiliario");
        out.println("</a>");
        out.println("</div>");
        out.println("</div>");
        
        // Cuerpo
        out.println("<div class='card-body p-4'>");
        
        // Mostrar mensaje si existe
        if (mensaje != null && !mensaje.isEmpty()) {
            String alertClass = mensaje.contains("correctamente") ? "alert-success" : "alert-danger";
            out.println("<div class='alert " + alertClass + " alert-dismissible fade show mb-4' role='alert'>");
            out.println(mensaje);
            out.println("<button type='button' class='btn-close' data-bs-dismiss='alert' aria-label='Close'></button>");
            out.println("</div>");
        }

        // Barra de búsqueda
        out.println("<div class='card search-card mb-4'>");
        out.println("<div class='card-body'>");
        out.println("<div class='row g-3 align-items-center'>");
        out.println("<div class='col-md-8'>");
        out.println("<div class='input-group'>");
        out.println("<input type='text' class='form-control' id='searchInput' placeholder='Buscar mobiliario...' value='" + searchValue + "' onkeypress='handleKeyPress(event)'>");
        out.println("<button class='btn btn-primary' type='button' onclick='buscarMobiliario()'>");
        out.println("<i class='bi bi-search'></i>");
        out.println("</button>");
        if (!searchValue.isEmpty()) {
            out.println("<button class='btn btn-outline-secondary' type='button' onclick='limpiarBusqueda()'>");
            out.println("<i class='bi bi-x-lg'></i>");
            out.println("</button>");
        }
        out.println("</div>");
        out.println("</div>");
        out.println("<div class='col-md-4 text-md-end'>");
        out.println("<span class='text-muted'>" + mobiliarioList.size() + " items encontrados</span>");
        out.println("</div>");
        out.println("</div>");
        out.println("</div>");
        out.println("</div>");

        // Tabla de resultados
        if (mobiliarioList.isEmpty()) {
            out.println("<div class='no-results'>");
            out.println("<i class='bi bi-search display-4 text-muted mb-3'></i>");
            out.println("<h5 class='fw-medium'>No se encontraron resultados</h5>");
            if (!searchValue.isEmpty()) {
                out.println("<p class='text-muted mb-3'>No hay mobiliarios que coincidan con \"" + searchValue + "\"</p>");
                out.println("<button onclick='limpiarBusqueda()' class='btn btn-primary'>Mostrar todos</button>");
            } else {
                out.println("<p class='text-muted mb-3'>No hay mobiliario registrado en el sistema</p>");
                out.println("<a href='formulariomobiliario' class='btn btn-primary'>Agregar Mobiliario</a>");
            }
            out.println("</div>");
        } else {
            out.println("<div class='table-responsive'>");
            out.println("<table class='table table-hover align-middle'>");
            out.println("<thead>");
            out.println("<tr>");
            out.println("<th width='60px'></th>");
            out.println("<th>Nombre</th>");
            out.println("<th>Precio</th>");
            out.println("<th>Disponibilidad</th>");
            out.println("<th>Estado</th>");
            out.println("<th class='text-end'>Acciones</th>");
            out.println("</tr>");
            out.println("</thead>");
            out.println("<tbody>");
            
            for (Mobiliario item : mobiliarioList) {
                String estadoClass = "";
                switch(item.estadoMobiliario.toLowerCase()) {
                    case "disponible":
                        estadoClass = "status-disponible";
                        break;
                    case "en mantenimiento":
                        estadoClass = "status-mantenimiento";
                        break;
                    case "reservado":
                        estadoClass = "status-reservado";
                        break;
                    case "fuera de servicio":
                        estadoClass = "status-fuera";
                        break;
                    default:
                        estadoClass = "status-disponible";
                }
                
                out.println("<tr>");
                out.println("<td><img src='" + request.getContextPath() + "/mostrar-imagen?id=" + item.pkidMobiliario + "' class='product-img' onclick='openImageModal(this.src)'></td>");
                out.println("<td>");
                out.println("<strong>" + item.nombreMobiliario + "</strong>");
                out.println("<div class='text-muted small'>" + (item.descripcionMobiliario != null && !item.descripcionMobiliario.isEmpty() ? item.descripcionMobiliario : "Sin descripción") + "</div>");
                out.println("</td>");
                out.println("<td>$" + item.precioMobiliario + " <span class='text-muted small'>/día</span></td>");
                out.println("<td>" + item.cantidadMobiliario + " <span class='text-muted small'>unidades</span></td>");
                out.println("<td><span class='status-badge " + estadoClass + "'>" + item.estadoMobiliario + "</span></td>");
                out.println("<td class='text-end'>");
                out.println("<div class='btn-group'>");
                out.println("<a href='Editararticulo?id=" + item.pkidMobiliario + "' class='btn btn-sm btn-outline-secondary'>");
                out.println("<i class='bi bi-pencil'></i>");
                out.println("</a>");
                out.println("<button class='btn btn-sm btn-outline-danger' onclick='confirmarEliminacion(" + item.pkidMobiliario + ", \"" + item.nombreMobiliario + "\")'>");
                out.println("<i class='bi bi-trash'></i>");
                out.println("</button>");
                out.println("</div>");
                out.println("</td>");
                out.println("</tr>");
            }
            
            out.println("</tbody>");
            out.println("</table>");
            out.println("</div>");
        }

        out.println("</div>"); // Cierre del card-body
        out.println("</div>"); // Cierre del card
        out.println("</div>"); // Cierre del container
        
        // Modal para imagen ampliada
        out.println("<div id='imageModal' class='modal fade' tabindex='-1'>");
        out.println("<div class='modal-dialog modal-dialog-centered'>");
        out.println("<div class='modal-content'>");
        out.println("<div class='modal-body text-center'>");
        out.println("<img id='modalImage' class='img-fluid rounded'>");
        out.println("</div>");
        out.println("<div class='modal-footer'>");
        out.println("<button type='button' class='btn btn-secondary' data-bs-dismiss='modal'>Cerrar</button>");
        out.println("</div>");
        out.println("</div>");
        out.println("</div>");
        out.println("</div>");
        
        // Scripts
        out.println("<script src='https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/js/bootstrap.bundle.min.js'></script>");
        out.println("<script>");
        out.println("function confirmarEliminacion(id, nombre) {");
        out.println("  if (confirm('¿Está seguro que desea eliminar el mobiliario: ' + nombre + '?')) {");
        out.println("    window.location.href = '" + request.getContextPath() + "/editarmobiliario?action=delete&id=' + id;");
        out.println("  }");
        out.println("}");
        out.println("function buscarMobiliario() {");
        out.println("  var searchInput = document.getElementById('searchInput');");
        out.println("  var searchValue = searchInput.value.trim();");
        out.println("  window.location.href = '" + request.getContextPath() + "/editarmobiliario?search=' + encodeURIComponent(searchValue);");
        out.println("}");
        out.println("function limpiarBusqueda() {");
        out.println("  window.location.href = '" + request.getContextPath() + "/editarmobiliario';");
        out.println("}");
        out.println("function handleKeyPress(event) {");
        out.println("  if (event.key === 'Enter') {");
        out.println("    buscarMobiliario();");
        out.println("  }");
        out.println("}");
        out.println("function openImageModal(imgSrc) {");
        out.println("  var modalImage = document.getElementById('modalImage');");
        out.println("  modalImage.src = imgSrc;");
        out.println("  var modal = new bootstrap.Modal(document.getElementById('imageModal'));");
        out.println("  modal.show();");
        out.println("}");
        out.println("</script>");
        
        out.println("</body>");
        out.println("</html>");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        doGet(request, response);
    }

    public String eliminarMobiliario(int idMobiliario) {
        Connection con = null;
        PreparedStatement ps = null;

        try {
            Context ctx = new InitialContext();
            DataSource ds = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
            con = ds.getConnection();
            
            String sql = "DELETE FROM mobiliario WHERE pkidmobiliario = ?";
            
            ps = con.prepareStatement(sql);
            ps.setInt(1, idMobiliario);
            
            int filas = ps.executeUpdate();
            return filas > 0 ? "Mobiliario eliminado correctamente" : "No se encontró el mobiliario para eliminar";
        } catch (SQLException e) {
            if (e.getErrorCode() == 1451) {
                return "No se puede eliminar el mobiliario porque está siendo utilizado en reservas";
            }
            e.printStackTrace();
            return "Error al eliminar mobiliario: " + e.getMessage();
        } catch (Exception e) {
            e.printStackTrace();
            return "Error al eliminar mobiliario: " + e.getMessage();
        } finally {
            try {
                if (ps != null) ps.close();
                if (con != null) con.close();
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }
}