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
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.naming.Context;
import javax.naming.InitialContext;
import javax.sql.DataSource;

@WebServlet("/Reportes")
public class ReportesServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        String action = request.getParameter("action");
        
        if ("download".equals(action)) {
            generarReporteDescargable(request, response);
        } else {
            mostrarPaginaReportes(request, response);
        }
    }
    
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        doGet(request, response);
    }
    
    private void mostrarPaginaReportes(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("text/html;charset=UTF-8");
        PrintWriter out = response.getWriter();
        
        // Obtener parámetros
        String fechaInicio = request.getParameter("fechaInicio");
        String fechaFin = request.getParameter("fechaFin");
        String terminoBusqueda = request.getParameter("searchTerm");
        
        try {
            Context ctx = new InitialContext();
            DataSource ds = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
            Connection conn = ds.getConnection();
            
            // Generar HTML
            out.println("<!DOCTYPE html>");
            out.println("<html lang='es'>");
            out.println("<head>");
            out.println("<meta charset='UTF-8'>");
            out.println("<meta name='viewport' content='width=device-width, initial-scale=1.0'>");
            out.println("<title>Reportes | Camaleon Reserva</title>");
            
            // CDNs para diseño moderno
            out.println("<link href='https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css' rel='stylesheet'>");
            out.println("<link rel='stylesheet' href='https://cdn.jsdelivr.net/npm/bootstrap-icons@1.10.0/font/bootstrap-icons.css'>");
            out.println("<link href='https://fonts.googleapis.com/css2?family=Poppins:wght@300;400;500;600;700&display=swap' rel='stylesheet'>");
            
            // Estilos CSS embebidos mejorados
            out.println("<style>");
            out.println(":root {");
            out.println("  --primary: #15b5b0;");
            out.println("  --primary-hover: #109e99;");
            out.println("  --primary-light: #e0f7f6;");
            out.println("  --secondary: #6c757d;");
            out.println("  --light: #f8f9fa;");
            out.println("  --dark: #212529;");
            out.println("  --success: #28a745;");
            out.println("  --warning: #ffc107;");
            out.println("  --danger: #dc3545;");
            out.println("  --border-radius: 10px;");
            out.println("  --box-shadow: 0 4px 20px rgba(0, 0, 0, 0.08);");
            out.println("  --transition: all 0.3s ease;");
            out.println("}");
            out.println("body {");
            out.println("  font-family: 'Poppins', sans-serif;");
            out.println("  background-color: #f8fafc;");
            out.println("  color: var(--dark);");
            out.println("  line-height: 1.6;");
            out.println("}");
            out.println(".report-container {");
            out.println("  background: white;");
            out.println("  border-radius: var(--border-radius);");
            out.println("  box-shadow: var(--box-shadow);");
            out.println("  width: 100%;");
            out.println("  max-width: 1200px;");
            out.println("  padding: 2rem;");
            out.println("  margin: 2rem auto;");
            out.println("}");
            out.println(".navbar-brand {");
            out.println("  font-weight: 700;");
            out.println("  color: var(--primary);");
            out.println("  font-size: 1.5rem;");
            out.println("}");
            out.println(".search-bar {");
            out.println("  position: relative;");
            out.println("  width: 100%;");
            out.println("  max-width: 400px;");
            out.println("}");
            out.println(".search-bar input {");
            out.println("  padding: 0.75rem 1rem 0.75rem 2.5rem;");
            out.println("  border: 1px solid #e2e8f0;");
            out.println("  border-radius: 50px;");
            out.println("  font-size: 0.9rem;");
            out.println("  transition: var(--transition);");
            out.println("}");
            out.println(".search-bar input:focus {");
            out.println("  border-color: var(--primary);");
            out.println("  box-shadow: 0 0 0 3px rgba(21, 181, 176, 0.2);");
            out.println("}");
            out.println(".search-icon {");
            out.println("  position: absolute;");
            out.println("  left: 1rem;");
            out.println("  top: 50%;");
            out.println("  transform: translateY(-50%);");
            out.println("  color: var(--secondary);");
            out.println("}");
            out.println(".user-profile {");
            out.println("  display: flex;");
            out.println("  align-items: center;");
            out.println("  gap: 0.75rem;");
            out.println("}");
            out.println(".user-avatar {");
            out.println("  width: 40px;");
            out.println("  height: 40px;");
            out.println("  border-radius: 50%;");
            out.println("  object-fit: cover;");
            out.println("  border: 2px solid var(--primary);");
            out.println("}");
            out.println(".user-name {");
            out.println("  font-weight: 500;");
            out.println("  font-size: 0.9rem;");
            out.println("}");
            out.println(".section-title {");
            out.println("  font-size: 1.25rem;");
            out.println("  font-weight: 600;");
            out.println("  color: var(--dark);");
            out.println("  margin: 2rem 0 1.5rem;");
            out.println("  position: relative;");
            out.println("  padding-bottom: 0.75rem;");
            out.println("}");
            out.println(".section-title:after {");
            out.println("  content: '';");
            out.println("  position: absolute;");
            out.println("  bottom: 0;");
            out.println("  left: 0;");
            out.println("  width: 50px;");
            out.println("  height: 3px;");
            out.println("  background: var(--primary);");
            out.println("  border-radius: 3px;");
            out.println("}");
            out.println(".date-range {");
            out.println("  display: flex;");
            out.println("  gap: 1rem;");
            out.println("  margin-bottom: 2rem;");
            out.println("  flex-wrap: wrap;");
            out.println("}");
            out.println(".form-group {");
            out.println("  flex: 1;");
            out.println("  min-width: 200px;");
            out.println("}");
            out.println(".form-group label {");
            out.println("  font-weight: 500;");
            out.println("  margin-bottom: 0.5rem;");
            out.println("  display: block;");
            out.println("}");
            out.println(".form-control {");
            out.println("  padding: 0.75rem 1rem;");
            out.println("  border: 1px solid #e2e8f0;");
            out.println("  border-radius: var(--border-radius);");
            out.println("  transition: var(--transition);");
            out.println("}");
            out.println(".form-control:focus {");
            out.println("  border-color: var(--primary);");
            out.println("  box-shadow: 0 0 0 3px rgba(21, 181, 176, 0.2);");
            out.println("}");
            out.println(".btn {");
            out.println("  padding: 0.75rem 1.5rem;");
            out.println("  border-radius: var(--border-radius);");
            out.println("  font-weight: 500;");
            out.println("  transition: var(--transition);");
            out.println("}");
            out.println(".btn-primary {");
            out.println("  background-color: var(--primary);");
            out.println("  border-color: var(--primary);");
            out.println("}");
            out.println(".btn-primary:hover {");
            out.println("  background-color: var(--primary-hover);");
            out.println("  border-color: var(--primary-hover);");
            out.println("  transform: translateY(-2px);");
            out.println("}");
            out.println(".stats-container {");
            out.println("  display: grid;");
            out.println("  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));");
            out.println("  gap: 1.5rem;");
            out.println("  margin: 2rem 0;");
            out.println("}");
            out.println(".stat-card {");
            out.println("  background: white;");
            out.println("  border-radius: var(--border-radius);");
            out.println("  padding: 1.5rem;");
            out.println("  box-shadow: var(--box-shadow);");
            out.println("  text-align: center;");
            out.println("  transition: var(--transition);");
            out.println("}");
            out.println(".stat-card:hover {");
            out.println("  transform: translateY(-5px);");
            out.println("}");
            out.println(".stat-value {");
            out.println("  font-size: 2rem;");
            out.println("  font-weight: 700;");
            out.println("  color: var(--primary);");
            out.println("  margin: 0.5rem 0;");
            out.println("}");
            out.println(".stat-label {");
            out.println("  font-size: 0.9rem;");
            out.println("  color: var(--secondary);");
            out.println("}");
            out.println(".table-responsive {");
            out.println("  overflow-x: auto;");
            out.println("  margin: 2rem 0;");
            out.println("  border-radius: var(--border-radius);");
            out.println("  box-shadow: var(--box-shadow);");
            out.println("}");
            out.println(".table {");
            out.println("  margin-bottom: 0;");
            out.println("}");
            out.println(".table th {");
            out.println("  background-color: var(--primary);");
            out.println("  color: white;");
            out.println("  font-weight: 500;");
            out.println("  padding: 1rem;");
            out.println("}");
            out.println(".table td {");
            out.println("  padding: 1rem;");
            out.println("  vertical-align: middle;");
            out.println("}");
            out.println(".table-striped tbody tr:nth-of-type(odd) {");
            out.println("  background-color: rgba(21, 181, 176, 0.05);");
            out.println("}");
            out.println(".badge {");
            out.println("  padding: 0.35em 0.65em;");
            out.println("  font-weight: 500;");
            out.println("  border-radius: 50px;");
            out.println("}");
            out.println(".badge-success {");
            out.println("  background-color: var(--success);");
            out.println("}");
            out.println(".badge-warning {");
            out.println("  background-color: var(--warning);");
            out.println("  color: var(--dark);");
            out.println("}");
            out.println(".badge-danger {");
            out.println("  background-color: var(--danger);");
            out.println("}");
            out.println(".action-btn {");
            out.println("  display: inline-flex;");
            out.println("  align-items: center;");
            out.println("  gap: 0.5rem;");
            out.println("}");
            out.println(".no-results {");
            out.println("  text-align: center;");
            out.println("  padding: 3rem;");
            out.println("  color: var(--secondary);");
            out.println("}");
            out.println(".no-results i {");
            out.println("  font-size: 3rem;");
            out.println("  color: #e2e8f0;");
            out.println("  margin-bottom: 1rem;");
            out.println("}");
            out.println(".total-row {");
            out.println("  font-weight: 600;");
            out.println("  background-color: rgba(21, 181, 176, 0.1) !important;");
            out.println("}");
            out.println("@media (max-width: 768px) {");
            out.println("  .report-container {");
            out.println("    padding: 1.5rem;");
            out.println("  }");
            out.println("  .stats-container {");
            out.println("    grid-template-columns: 1fr;");
            out.println("  }");
            out.println("}");
            out.println("</style>");
            out.println("</head>");
            out.println("<body>");
            out.println("<div class='report-container'>");

            // Barra Superior con búsqueda
            out.println("<div class='d-flex flex-column flex-md-row justify-content-between align-items-center mb-4 gap-3'>");
            out.println("<div>");
            out.println("<h1 class='navbar-brand mb-0'><i class='bi bi-clipboard-data me-2'></i>Reportes</h1>");
            out.println("</div>");
            
            out.println("<div class='d-flex flex-column flex-md-row align-items-center gap-3 w-100 w-md-auto'>");
            out.println("<form method='get' action='Reportes' class='search-bar w-100'>");
            out.println("<i class='bi bi-search search-icon'></i>");
            out.println("<input type='text' name='searchTerm' placeholder='Buscar reserva...' class='form-control' value='" + (terminoBusqueda != null ? terminoBusqueda : "") + "'>");
            out.println("</form>");
            
            out.println("<div class='user-profile'>");
            out.println("<img src='https://cdn-icons-png.flaticon.com/512/149/149071.png' alt='Administrador' class='user-avatar'>");
            out.println("<span class='user-name d-none d-md-block'>Administrador</span>");
            out.println("</div>");
            out.println("</div>");
            out.println("</div>");

            // Mostrar resultados de búsqueda si existe término
            if (terminoBusqueda != null && !terminoBusqueda.isEmpty()) {
                List<Map<String, Object>> resultadosBusqueda = buscarReservas(conn, terminoBusqueda);
                
                out.println("<div class='mb-5'>");
                out.println("<h2 class='section-title'>Resultados de Búsqueda</h2>");
                
                if (resultadosBusqueda.isEmpty()) {
                    out.println("<div class='no-results'>");
                    out.println("<i class='bi bi-search'></i>");
                    out.println("<h5>No se encontraron resultados</h5>");
                    out.println("<p>No hay reservas que coincidan con: \"" + terminoBusqueda + "\"</p>");
                    out.println("</div>");
                } else {
                    out.println("<div class='table-responsive'>");
                    out.println("<table class='table table-striped'>");
                    out.println("<thead>");
                    out.println("<tr>");
                    out.println("<th>ID Reserva</th>");
                    out.println("<th>Fecha Inicio</th>");
                    out.println("<th>Fecha Fin</th>");
                    out.println("<th>Usuario</th>");
                    out.println("<th>Evento</th>");
                    out.println("<th>Estado</th>");
                    out.println("</tr>");
                    out.println("</thead>");
                    out.println("<tbody>");
                    
                    for (Map<String, Object> reserva : resultadosBusqueda) {
                        out.println("<tr>");
                        out.println("<td>" + reserva.get("id") + "</td>");
                        out.println("<td>" + reserva.get("fechaInicio") + "</td>");
                        out.println("<td>" + reserva.get("fechaFin") + "</td>");
                        out.println("<td>" + reserva.get("usuario") + "</td>");
                        out.println("<td>" + reserva.get("evento") + "</td>");
                        
                        // Estado con badge de color
                        String estado = reserva.get("estado").toString();
                        String badgeClass = "badge-light";
                        if (estado.toLowerCase().contains("confirm")) {
                            badgeClass = "badge-success";
                        } else if (estado.toLowerCase().contains("pendiente")) {
                            badgeClass = "badge-warning";
                        } else if (estado.toLowerCase().contains("cancel")) {
                            badgeClass = "badge-danger";
                        }
                        
                        out.println("<td><span class='badge " + badgeClass + "'>" + estado + "</span></td>");
                        out.println("</tr>");
                    }
                    
                    out.println("</tbody>");
                    out.println("</table>");
                    out.println("</div>");
                }
                out.println("</div>");
            }

            // Formulario de fechas (solo mostrar si no hay búsqueda activa)
            if (terminoBusqueda == null || terminoBusqueda.isEmpty()) {
                out.println("<form method='get' action='Reportes'>");
                out.println("<h2 class='section-title'>Filtrar por Fecha</h2>");
                out.println("<div class='date-range'>");
                
                out.println("<div class='form-group'>");
                out.println("<label for='fechaInicio'>Fecha Inicio</label>");
                out.println("<input type='date' id='fechaInicio' name='fechaInicio' class='form-control' value='" + (fechaInicio != null ? fechaInicio : "") + "'>");
                out.println("</div>");
                
                out.println("<div class='form-group'>");
                out.println("<label for='fechaFin'>Fecha Fin</label>");
                out.println("<input type='date' id='fechaFin' name='fechaFin' class='form-control' value='" + (fechaFin != null ? fechaFin : "") + "'>");
                out.println("</div>");
                
                out.println("<div class='form-group d-flex align-items-end'>");
                out.println("<button type='submit' class='btn btn-primary w-100'>");
                out.println("<i class='bi bi-funnel me-2'></i>Filtrar");
                out.println("</button>");
                out.println("</div>");
                
                out.println("</div>");
                out.println("</form>");

                // Reporte de ingresos (solo mostrar si no hay búsqueda activa)
                out.println("<div class='mb-5'>");
                out.println("<h2 class='section-title'>Reporte de Ingresos</h2>");
                
                List<Map<String, Object>> ingresos = obtenerIngresos(conn, fechaInicio, fechaFin);
                double totalIngresos = ingresos.stream().mapToDouble(i -> Double.parseDouble(i.get("montopago").toString())).sum();
                
                out.println("<div class='stats-container'>");
                out.println("<div class='stat-card'>");
                out.println("<div class='stat-label'>Total Ingresos</div>");
                out.println("<div class='stat-value'>$" + String.format("%,.2f", totalIngresos) + "</div>");
                out.println("<small class='text-muted'>En el período seleccionado</small>");
                out.println("</div>");
                
                out.println("<div class='stat-card'>");
                out.println("<div class='stat-label'>Número de Pagos</div>");
                out.println("<div class='stat-value'>" + ingresos.size() + "</div>");
                out.println("<small class='text-muted'>Transacciones registradas</small>");
                out.println("</div>");
                
                out.println("<div class='stat-card'>");
                out.println("<div class='stat-label'>Promedio por Pago</div>");
                out.println("<div class='stat-value'>$" + (ingresos.size() > 0 ? String.format("%,.2f", totalIngresos/ingresos.size()) : "0.00") + "</div>");
                out.println("<small class='text-muted'>Valor promedio</small>");
                out.println("</div>");
                out.println("</div>");
                
                out.println("<div class='table-responsive'>");
                out.println("<table class='table table-striped'>");
                out.println("<thead>");
                out.println("<tr>");
                out.println("<th>Fecha</th>");
                out.println("<th>Monto</th>");
                out.println("<th>Método</th>");
                out.println("<th>Usuario</th>");
                out.println("<th>Reserva ID</th>");
                out.println("<th>Estado</th>");
                out.println("</tr>");
                out.println("</thead>");
                out.println("<tbody>");
                
                for (Map<String, Object> ingreso : ingresos) {
                    out.println("<tr>");
                    out.println("<td>" + ingreso.get("fechapago") + "</td>");
                    out.println("<td>$" + String.format("%,.2f", ingreso.get("montopago")) + "</td>");
                    out.println("<td>" + ingreso.get("nombremetodopago") + "</td>");
                    out.println("<td>" + ingreso.get("nombreusuario") + "</td>");
                    out.println("<td>" + ingreso.get("pkidreserva") + "</td>");
                    
                    // Estado con badge de color
                    String estado = ingreso.get("estado").toString();
                    String badgeClass = "badge-light";
                    if (estado.equalsIgnoreCase("completado")) {
                        badgeClass = "badge-success";
                    } else if (estado.equalsIgnoreCase("pendiente")) {
                        badgeClass = "badge-warning";
                    } else if (estado.equalsIgnoreCase("rechazado")) {
                        badgeClass = "badge-danger";
                    }
                    
                    out.println("<td><span class='badge " + badgeClass + "'>" + estado + "</span></td>");
                    out.println("</tr>");
                }
                
                // Fila de total
                out.println("<tr class='total-row'>");
                out.println("<td colspan='5' class='text-end'><strong>Total:</strong></td>");
                out.println("<td><strong>$" + String.format("%,.2f", totalIngresos) + "</strong></td>");
                out.println("<td></td>");
                out.println("</tr>");
                
                out.println("</tbody>");
                out.println("</table>");
                out.println("</div>");
                
                out.println("<div class='d-flex justify-content-end'>");
                out.println("<button class='btn btn-primary action-btn' onclick=\"descargarReporte('ingresos', '" + (fechaInicio != null ? fechaInicio : "") + "', '" + (fechaFin != null ? fechaFin : "") + "')\">");
                out.println("<i class='bi bi-download me-1'></i> Descargar Reporte");
                out.println("</button>");
                out.println("</div>");
                out.println("</div>");

                // Reporte de artículos alquilados (solo mostrar si no hay búsqueda activa)
                out.println("<div class='mb-5'>");
                out.println("<h2 class='section-title'>Artículos Alquilados</h2>");
                
                List<Map<String, Object>> articulosAlquilados = obtenerArticulosAlquilados(conn, fechaInicio, fechaFin);
                int totalArticulos = articulosAlquilados.stream().mapToInt(a -> Integer.parseInt(a.get("total_alquilado").toString())).sum();
                double totalValorAlquiler = articulosAlquilados.stream()
                    .mapToDouble(a -> Double.parseDouble(a.get("preciomobiliario").toString()) * 
                                     Double.parseDouble(a.get("total_alquilado").toString()))
                    .sum();
                
                out.println("<div class='stats-container'>");
                out.println("<div class='stat-card'>");
                out.println("<div class='stat-label'>Total Artículos</div>");
                out.println("<div class='stat-value'>" + totalArticulos + "</div>");
                out.println("<small class='text-muted'>Unidades alquiladas</small>");
                out.println("</div>");
                
                out.println("<div class='stat-card'>");
                out.println("<div class='stat-label'>Tipos de Artículos</div>");
                out.println("<div class='stat-value'>" + articulosAlquilados.size() + "</div>");
                out.println("<small class='text-muted'>Diferentes modelos</small>");
                out.println("</div>");
                
                out.println("<div class='stat-card'>");
                out.println("<div class='stat-label'>Valor Total</div>");
                out.println("<div class='stat-value'>$" + String.format("%,.2f", totalValorAlquiler) + "</div>");
                out.println("<small class='text-muted'>En alquileres</small>");
                out.println("</div>");
                out.println("</div>");
                
                out.println("<div class='table-responsive'>");
                out.println("<table class='table table-striped'>");
                out.println("<thead>");
                out.println("<tr>");
                out.println("<th>Artículo</th>");
                out.println("<th>Cantidad</th>");
                out.println("<th>Categoría</th>");
                out.println("<th>Precio Unitario</th>");
                out.println("<th>Subtotal</th>");
                out.println("</tr>");
                out.println("</thead>");
                out.println("<tbody>");
                
                for (Map<String, Object> articulo : articulosAlquilados) {
                    double precioUnitario = Double.parseDouble(articulo.get("preciomobiliario").toString());
                    int cantidad = Integer.parseInt(articulo.get("total_alquilado").toString());
                    double subtotal = precioUnitario * cantidad;
                    
                    out.println("<tr>");
                    out.println("<td>" + articulo.get("nombremobiliario") + "</td>");
                    out.println("<td>" + cantidad + "</td>");
                    out.println("<td>" + articulo.get("nombrecategoria") + "</td>");
                    out.println("<td>$" + String.format("%,.2f", precioUnitario) + "</td>");
                    out.println("<td>$" + String.format("%,.2f", subtotal) + "</td>");
                    out.println("</tr>");
                }
                
                // Fila de total
                out.println("<tr class='total-row'>");
                out.println("<td colspan='4' class='text-end'><strong>Total:</strong></td>");
                out.println("<td><strong>$" + String.format("%,.2f", totalValorAlquiler) + "</strong></td>");
                out.println("</tr>");
                
                out.println("</tbody>");
                out.println("</table>");
                out.println("</div>");
                
                out.println("<div class='d-flex justify-content-end'>");
                out.println("<button class='btn btn-primary action-btn' onclick=\"descargarReporte('articulos', '" + (fechaInicio != null ? fechaInicio : "") + "', '" + (fechaFin != null ? fechaFin : "") + "')\">");
                out.println("<i class='bi bi-download me-1'></i> Descargar Reporte");
                out.println("</button>");
                out.println("</div>");
                out.println("</div>");

                // Reporte de artículos dañados (solo mostrar si no hay búsqueda activa)
                out.println("<div class='mb-5'>");
                out.println("<h2 class='section-title'>Artículos Dañados</h2>");
                
                List<Map<String, Object>> articulosDanados = obtenerArticulosDanados(conn);
                double totalReparacion = articulosDanados.stream()
                    .mapToDouble(a -> Double.parseDouble(a.get("costo_estimado_reparacion").toString()))
                    .sum();
                
                out.println("<div class='stats-container'>");
                out.println("<div class='stat-card'>");
                out.println("<div class='stat-label'>Artículos Dañados</div>");
                out.println("<div class='stat-value'>" + articulosDanados.size() + "</div>");
                out.println("<small class='text-muted'>Unidades afectadas</small>");
                out.println("</div>");
                
                out.println("<div class='stat-card'>");
                out.println("<div class='stat-label'>Costo Estimado</div>");
                out.println("<div class='stat-value'>$" + String.format("%,.2f", totalReparacion) + "</div>");
                out.println("<small class='text-muted'>Total reparaciones</small>");
                out.println("</div>");
                
                out.println("<div class='stat-card'>");
                out.println("<div class='stat-label'>Promedio por Artículo</div>");
                out.println("<div class='stat-value'>$" + (articulosDanados.size() > 0 ? String.format("%,.2f", totalReparacion/articulosDanados.size()) : "0.00") + "</div>");
                out.println("<small class='text-muted'>Costo promedio</small>");
                out.println("</div>");
                out.println("</div>");
                
                out.println("<div class='table-responsive'>");
                out.println("<table class='table table-striped'>");
                out.println("<thead>");
                out.println("<tr>");
                out.println("<th>Artículo</th>");
                out.println("<th>Tipo de Daño</th>");
                out.println("<th>Costo Estimado</th>");
                out.println("<th>Condición</th>");
                out.println("<th>Cantidad</th>");
                out.println("</tr>");
                out.println("</thead>");
                out.println("<tbody>");
                
                for (Map<String, Object> articulo : articulosDanados) {
                    out.println("<tr>");
                    out.println("<td>" + articulo.get("articulo") + "</td>");
                    out.println("<td><span class='badge badge-danger'>" + articulo.get("tipo_dano") + "</span></td>");
                    out.println("<td>$" + String.format("%,.2f", articulo.get("costo_estimado_reparacion")) + "</td>");
                    out.println("<td>" + articulo.get("condicion") + "</td>");
                    out.println("<td>" + articulo.get("cantidaddaniada") + "</td>");
                    out.println("</tr>");
                }
                
                // Fila de total
                out.println("<tr class='total-row'>");
                out.println("<td colspan='2' class='text-end'><strong>Total:</strong></td>");
                out.println("<td><strong>$" + String.format("%,.2f", totalReparacion) + "</strong></td>");
                out.println("<td colspan='2'></td>");
                out.println("</tr>");
                
                out.println("</tbody>");
                out.println("</table>");
                out.println("</div>");
                
                out.println("<div class='d-flex justify-content-end'>");
                out.println("<button class='btn btn-primary action-btn' onclick=\"descargarReporte('danados', '" + (fechaInicio != null ? fechaInicio : "") + "', '" + (fechaFin != null ? fechaFin : "") + "')\">");
                out.println("<i class='bi bi-download me-1'></i> Descargar Reporte");
                out.println("</button>");
                out.println("</div>");
                out.println("</div>");

                // Botón descargar todo (solo mostrar si no hay búsqueda activa)
                out.println("<div class='text-center mt-5'>");
                out.println("<button class='btn btn-primary btn-lg action-btn' onclick=\"descargarReporte('todo', '" + (fechaInicio != null ? fechaInicio : "") + "', '" + (fechaFin != null ? fechaFin : "") + "')\">");
                out.println("<i class='bi bi-file-earmark-zip me-2'></i> Descargar Todos los Reportes");
                out.println("</button>");
                out.println("</div>");
            }

            // Script JavaScript
            out.println("<script src='https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/js/bootstrap.bundle.min.js'></script>");
            out.println("<script>");
            out.println("function descargarReporte(tipo, fechaInicio, fechaFin) {");
            out.println("  window.location.href = 'Reportes?action=download&tipo=' + tipo + '&fechaInicio=' + (fechaInicio || '') + '&fechaFin=' + (fechaFin || '');");
            out.println("}");
            out.println("</script>");

            out.println("</div></body></html>");
            
            conn.close();
            
        } catch (Exception e) {
            e.printStackTrace();
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Error al conectar con la base de datos: " + e.getMessage());
        }
    }
    
    // Los métodos de búsqueda en BD y generación de reportes se mantienen igual...
    // ... (mismos métodos que en el código original)
    
    private List<Map<String, Object>> buscarReservas(Connection conn, String termino) throws SQLException {
        List<Map<String, Object>> resultados = new ArrayList<>();
        if (termino == null || termino.trim().isEmpty()) {
            return resultados;
        }
        
        String sql = "SELECT r.pkidreserva, r.fechainicoreserva, r.fechafinreserva, " +
                     "u.nombreusuario, e.nombreevento, es.nombreestadoreserva " +
                     "FROM reserva r " +
                     "JOIN usuario u ON r.fkidusuario = u.cedulausuario " +
                     "LEFT JOIN evento e ON r.fkidevento = e.pkidevento " +
                     "JOIN estadoreserva es ON r.fkidestadoreserva = es.pkidestadoreserva " +
                     "WHERE r.pkidreserva LIKE ? OR u.nombreusuario LIKE ? OR e.nombreevento LIKE ? " +
                     "ORDER BY r.fechainicoreserva DESC";
        
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            String likeTerm = "%" + termino + "%";
            stmt.setString(1, likeTerm);
            stmt.setString(2, likeTerm);
            stmt.setString(3, likeTerm);
            
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                Map<String, Object> reserva = new HashMap<>();
                reserva.put("id", rs.getInt("pkidreserva"));
                reserva.put("fechaInicio", rs.getDate("fechainicoreserva"));
                reserva.put("fechaFin", rs.getDate("fechafinreserva"));
                reserva.put("usuario", rs.getString("nombreusuario"));
                reserva.put("evento", rs.getString("nombreevento"));
                reserva.put("estado", rs.getString("nombreestadoreserva"));
                resultados.add(reserva);
            }
        }
        return resultados;
    }
    
    private List<Map<String, Object>> obtenerIngresos(Connection conn, String fechaInicio, String fechaFin) throws SQLException {
        List<Map<String, Object>> ingresos = new ArrayList<>();
        String sql = "SELECT p.fechapago, p.montopago, m.nombremetodopago, u.nombreusuario, r.pkidreserva, p.estado " +
                     "FROM pago p " +
                     "JOIN metodopago m ON p.fkidmetodopago = m.pkidmetodopago " +
                     "JOIN reserva r ON p.fkidreserva = r.pkidreserva " +
                     "JOIN usuario u ON r.fkidusuario = u.cedulausuario " +
                     "WHERE 1=1";
        
        if (fechaInicio != null && !fechaInicio.isEmpty()) {
            sql += " AND p.fechapago >= ?";
        }
        if (fechaFin != null && !fechaFin.isEmpty()) {
            sql += " AND p.fechapago <= ?";
        }
        
        sql += " ORDER BY p.fechapago DESC";
        
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            int paramIndex = 1;
            if (fechaInicio != null && !fechaInicio.isEmpty()) {
                stmt.setString(paramIndex++, fechaInicio);
            }
            if (fechaFin != null && !fechaFin.isEmpty()) {
                stmt.setString(paramIndex, fechaFin);
            }
            
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                Map<String, Object> ingreso = new HashMap<>();
                ingreso.put("fechapago", rs.getDate("fechapago"));
                ingreso.put("montopago", rs.getDouble("montopago"));
                ingreso.put("nombremetodopago", rs.getString("nombremetodopago"));
                ingreso.put("nombreusuario", rs.getString("nombreusuario"));
                ingreso.put("pkidreserva", rs.getInt("pkidreserva"));
                ingreso.put("estado", rs.getString("estado"));
                ingresos.add(ingreso);
            }
        }
        return ingresos;
    }
    
    private List<Map<String, Object>> obtenerArticulosAlquilados(Connection conn, String fechaInicio, String fechaFin) throws SQLException {
        List<Map<String, Object>> articulos = new ArrayList<>();
        String sql = "SELECT m.nombremobiliario, SUM(dr.cantidad) as total_alquilado, c.nombrecategoria, m.preciomobiliario " +
                     "FROM detallereserva dr " +
                     "JOIN mobiliario m ON dr.fkidmobiliario = m.pkidmobiliario " +
                     "LEFT JOIN categoria c ON m.fkidcategoria = c.pkidcategoria " +
                     "JOIN reserva r ON dr.fkidreserva = r.pkidreserva " +
                     "WHERE 1=1";
        
        if (fechaInicio != null && !fechaInicio.isEmpty()) {
            sql += " AND r.fechainicoreserva >= ?";
        }
        if (fechaFin != null && !fechaFin.isEmpty()) {
            sql += " AND r.fechafinreserva <= ?";
        }
        
        sql += " GROUP BY m.pkidmobiliario ORDER BY total_alquilado DESC";
        
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            int paramIndex = 1;
            if (fechaInicio != null && !fechaInicio.isEmpty()) {
                stmt.setString(paramIndex++, fechaInicio);
            }
            if (fechaFin != null && !fechaFin.isEmpty()) {
                stmt.setString(paramIndex, fechaFin);
            }
            
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                Map<String, Object> articulo = new HashMap<>();
                articulo.put("nombremobiliario", rs.getString("nombremobiliario"));
                articulo.put("total_alquilado", rs.getInt("total_alquilado"));
                articulo.put("nombrecategoria", rs.getString("nombrecategoria"));
                articulo.put("preciomobiliario", rs.getDouble("preciomobiliario"));
                articulos.add(articulo);
            }
        }
        return articulos;
    }
    
    private List<Map<String, Object>> obtenerArticulosDanados(Connection conn) throws SQLException {
        List<Map<String, Object>> articulos = new ArrayList<>();
        String sql = "SELECT m.nombremobiliario as articulo, m.estadomobiliario as tipo_dano, " +
                     "(m.preciomobiliario * 0.25) as costo_estimado_reparacion, " +
                     "r.condicion, r.cantidaddaniada " +
                     "FROM mobiliario m " +
                     "JOIN recepcion r ON m.pkidmobiliario = r.fkidmobiliario " +
                     "WHERE m.estadomobiliario IN ('en mantenimiento', 'fuera de servicio') " +
                     "ORDER BY costo_estimado_reparacion DESC";
        
        try (PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            
            while (rs.next()) {
                Map<String, Object> articulo = new HashMap<>();
                articulo.put("articulo", rs.getString("articulo"));
                articulo.put("tipo_dano", rs.getString("tipo_dano"));
                articulo.put("costo_estimado_reparacion", rs.getDouble("costo_estimado_reparacion"));
                articulo.put("condicion", rs.getString("condicion"));
                articulo.put("cantidaddaniada", rs.getInt("cantidaddaniada"));
                articulos.add(articulo);
            }
        }
        return articulos;
    }
    
    private void generarReporteIngresos(Connection conn, PrintWriter writer, String fechaInicio, String fechaFin) throws SQLException {
        writer.println("Fecha,Monto,Método de Pago,Usuario,Reserva ID,Estado");
        
        List<Map<String, Object>> ingresos = obtenerIngresos(conn, fechaInicio, fechaFin);
        for (Map<String, Object> ingreso : ingresos) {
            writer.println(String.format("\"%s\",%.2f,\"%s\",\"%s\",%d,\"%s\"",
                ingreso.get("fechapago"),
                ingreso.get("montopago"),
                ingreso.get("nombremetodopago"),
                ingreso.get("nombreusuario"),
                ingreso.get("pkidreserva"),
                ingreso.get("estado")));
        }
    }
    
    private void generarReporteArticulosAlquilados(Connection conn, PrintWriter writer, String fechaInicio, String fechaFin) throws SQLException {
        writer.println("Artículo,Cantidad Alquilada,Categoría,Precio Unitario,Subtotal");
        
        List<Map<String, Object>> articulos = obtenerArticulosAlquilados(conn, fechaInicio, fechaFin);
        for (Map<String, Object> articulo : articulos) {
            double precioUnitario = Double.parseDouble(articulo.get("preciomobiliario").toString());
            int cantidad = Integer.parseInt(articulo.get("total_alquilado").toString());
            double subtotal = precioUnitario * cantidad;
            
            writer.println(String.format("\"%s\",%d,\"%s\",%.2f,%.2f",
                articulo.get("nombremobiliario"),
                articulo.get("total_alquilado"),
                articulo.get("nombrecategoria"),
                precioUnitario,
                subtotal));
        }
    }
    
    private void generarReporteArticulosDanados(Connection conn, PrintWriter writer) throws SQLException {
        writer.println("Artículo,Tipo de Daño,Costo Estimado Reparación,Condición,Cantidad Dañada");
        
        List<Map<String, Object>> articulos = obtenerArticulosDanados(conn);
        for (Map<String, Object> articulo : articulos) {
            writer.println(String.format("\"%s\",\"%s\",%.2f,\"%s\",%d",
                articulo.get("articulo"),
                articulo.get("tipo_dano"),
                articulo.get("costo_estimado_reparacion"),
                articulo.get("condicion"),
                articulo.get("cantidaddaniada")));
        }
    }
    
    private void generarReporteCompleto(Connection conn, PrintWriter writer, String fechaInicio, String fechaFin) throws SQLException {
        // Encabezado del reporte
        writer.println("=== REPORTE COMPLETO - CAMALEON RESERVA ===");
        writer.println("Generado el: " + new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
        if (fechaInicio != null && !fechaInicio.isEmpty() || fechaFin != null && !fechaFin.isEmpty()) {
            writer.println("Rango de fechas: " + 
                (fechaInicio != null ? fechaInicio : "Desde inicio") + " - " + 
                (fechaFin != null ? fechaFin : "Hoy"));
        }
        writer.println();
        
        // Reporte de ingresos
        writer.println("=== REPORTE DE INGRESOS ===");
        writer.println();
        generarReporteIngresos(conn, writer, fechaInicio, fechaFin);
        
        // Reporte de artículos alquilados
        writer.println("\n=== REPORTE DE ARTÍCULOS ALQUILADOS ===");
        writer.println();
        generarReporteArticulosAlquilados(conn, writer, fechaInicio, fechaFin);
        
        // Reporte de artículos dañados
        writer.println("\n=== REPORTE DE ARTÍCULOS DAÑADOS ===");
        writer.println();
        generarReporteArticulosDanados(conn, writer);
    }
    
    private void generarReporteDescargable(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String tipo = request.getParameter("tipo");
        String fechaInicio = request.getParameter("fechaInicio");
        String fechaFin = request.getParameter("fechaFin");
        
        try {
            Context ctx = new InitialContext();
            DataSource ds = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
            Connection conn = ds.getConnection();
            
            // Generar nombre de archivo con fecha y hora
            String filename = "reporte_" + tipo + "_" + new SimpleDateFormat("yyyyMMddHHmmss").format(new Date()) + ".csv";
            
            // Configurar respuesta para descarga
            response.setContentType("text/csv");
            response.setCharacterEncoding("UTF-8");
            response.setHeader("Content-Disposition", "attachment; filename=\"" + filename + "\"");
            
            PrintWriter writer = response.getWriter();
            
            // Generar BOM para UTF-8 (opcional, ayuda con Excel)
            writer.write('\ufeff');
            
            switch (tipo) {
                case "ingresos":
                    generarReporteIngresos(conn, writer, fechaInicio, fechaFin);
                    break;
                case "articulos":
                    generarReporteArticulosAlquilados(conn, writer, fechaInicio, fechaFin);
                    break;
                case "danados":
                    generarReporteArticulosDanados(conn, writer);
                    break;
                case "todo":
                    generarReporteCompleto(conn, writer, fechaInicio, fechaFin);
                    break;
                default:
                    response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Tipo de reporte no válido");
                    return;
            }
            
            conn.close();
            
        } catch (Exception e) {
            e.printStackTrace();
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Error al generar el reporte: " + e.getMessage());
        }
    }
}