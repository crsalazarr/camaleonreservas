package Controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.sql.DataSource;
import com.mongodb.MongoClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import org.bson.Document;

@WebServlet("/notificaciones")
public class NotificacionesServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("cedulaUsuario") == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }

        Integer cedulaUsuario = (Integer) session.getAttribute("cedulaUsuario");
        String nombreUsuario = (String) session.getAttribute("nombreUsuario");
        String imagenPerfilUrl = obtenerImagenPerfilDeMongoDB(cedulaUsuario);
        if (imagenPerfilUrl == null) {
            imagenPerfilUrl = "https://cdn-icons-png.flaticon.com/512/149/149071.png";
        }

        response.setContentType("text/html;charset=UTF-8");
        PrintWriter out = response.getWriter();

        generarPaginaHTML(out, nombreUsuario, imagenPerfilUrl, cedulaUsuario, request);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        doGet(request, response);
    }

    private void generarPaginaHTML(PrintWriter out, String nombreUsuario, String imagenPerfilUrl,
                                 Integer cedulaUsuario, HttpServletRequest request) {
        
        out.println("<!DOCTYPE html>");
        out.println("<html lang='es' data-bs-theme='light'>");
        out.println("<head>");
        out.println("<meta charset='UTF-8'>");
        out.println("<meta name='viewport' content='width=device-width, initial-scale=1.0'>");
        out.println("<title>Notificaciones | Camaleon Reserva</title>");
        
        // CDNs
        out.println("<link href='https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css' rel='stylesheet'>");
        out.println("<link rel='stylesheet' href='https://cdn.jsdelivr.net/npm/bootstrap-icons@1.10.0/font/bootstrap-icons.css'>");
        out.println("<link rel='stylesheet' href='https://unpkg.com/aos@next/dist/aos.css'>");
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
        out.println("  color: var(--dark);");
        out.println("}");
        out.println(".navbar {");
        out.println("  padding: 1rem 0;");
        out.println("  box-shadow: 0 2px 10px rgba(0,0,0,0.05);");
        out.println("}");
        out.println(".navbar-brand {");
        out.println("  font-weight: 600;");
        out.println("  font-size: 1.25rem;");
        out.println("}");
        out.println(".notification-card {");
        out.println("  transition: all 0.3s ease;");
        out.println("  border: none;");
        out.println("  border-radius: var(--border-radius);");
        out.println("  box-shadow: var(--box-shadow);");
        out.println("  margin-bottom: 1rem;");
        out.println("  overflow: hidden;");
        out.println("  cursor: pointer;");
        out.println("}");
        out.println(".notification-card:hover {");
        out.println("  transform: translateY(-3px);");
        out.println("  box-shadow: 0 12px 28px rgba(0,0,0,0.12);");
        out.println("}");
        out.println(".notification-unread {");
        out.println("  border-left: 4px solid var(--primary);");
        out.println("  background-color: rgba(21, 181, 176, 0.05);");
        out.println("}");
        out.println(".notification-icon {");
        out.println("  width: 40px;");
        out.println("  height: 40px;");
        out.println("  border-radius: 50%;");
        out.println("  display: flex;");
        out.println("  align-items: center;");
        out.println("  justify-content: center;");
        out.println("  margin-right: 1rem;");
        out.println("}");
        out.println(".icon-success {");
        out.println("  background-color: #d1f5ea;");
        out.println("  color: #0d6e5e;");
        out.println("}");
        out.println(".icon-warning {");
        out.println("  background-color: #fff3cd;");
        out.println("  color: #856404;");
        out.println("}");
        out.println(".icon-danger {");
        out.println("  background-color: #f8d7da;");
        out.println("  color: #721c24;");
        out.println("}");
        out.println(".icon-info {");
        out.println("  background-color: #cfe2ff;");
        out.println("  color: #084298;");
        out.println("}");
        out.println(".notification-time {");
        out.println("  font-size: 0.8rem;");
        out.println("  color: #6c757d;");
        out.println("}");
        out.println(".empty-state {");
        out.println("  text-align: center;");
        out.println("  padding: 3rem 0;");
        out.println("}");
        out.println(".empty-state-icon {");
        out.println("  font-size: 3rem;");
        out.println("  color: #dee2e6;");
        out.println("  margin-bottom: 1rem;");
        out.println("}");
        out.println(".notification-details {");
        out.println("  display: none;");
        out.println("  padding: 1rem;");
        out.println("  background-color: #f8f9fa;");
        out.println("  border-top: 1px solid #eee;");
        out.println("  margin-top: 0.5rem;");
        out.println("}");
        out.println(".notification-details.active {");
        out.println("  display: block;");
        out.println("}");
        out.println(".detail-item {");
        out.println("  margin-bottom: 0.5rem;");
        out.println("  display: flex;");
        out.println("}");
        out.println(".detail-label {");
        out.println("  font-weight: 500;");
        out.println("  color: var(--secondary);");
        out.println("  min-width: 120px;");
        out.println("}");
        out.println(".detail-value {");
        out.println("  flex-grow: 1;");
        out.println("}");
        out.println(".action-buttons {");
        out.println("  margin-top: 1rem;");
        out.println("  display: flex;");
        out.println("  gap: 0.5rem;");
        out.println("  flex-wrap: wrap;");
        out.println("}");
        out.println(".filter-buttons {");
        out.println("  margin-bottom: 1.5rem;");
        out.println("}");
        out.println(".filter-btn {");
        out.println("  border-radius: 20px;");
        out.println("  padding: 0.25rem 0.75rem;");
        out.println("  font-size: 0.85rem;");
        out.println("  margin-right: 0.5rem;");
        out.println("  margin-bottom: 0.5rem;");
        out.println("}");
        out.println(".search-container {");
        out.println("  position: relative;");
        out.println("  margin-bottom: 1.5rem;");
        out.println("}");
        out.println(".search-input {");
        out.println("  padding-left: 2.5rem;");
        out.println("  border-radius: 20px;");
        out.println("}");
        out.println(".search-icon {");
        out.println("  position: absolute;");
        out.println("  left: 1rem;");
        out.println("  top: 50%;");
        out.println("  transform: translateY(-50%);");
        out.println("  color: #6c757d;");
        out.println("}");
        out.println(".badge-unread {");
        out.println("  position: absolute;");
        out.println("  top: -5px;");
        out.println("  right: -5px;");
        out.println("  font-size: 0.6rem;");
        out.println("}");
        out.println("</style>");
        out.println("</head>");
        
        out.println("<body>");
        
        // Barra de navegación
        out.println("<nav class='navbar navbar-expand-lg navbar-light bg-white'>");
        out.println("<div class='container'>");
        out.println("<a class='navbar-brand fw-bold' href='catalogo' style='color: var(--primary)'>");
        out.println("<i class='bi bi-box-seam me-2'></i>Camaleon Reserva");
        out.println("</a>");
        out.println("<div class='d-flex align-items-center'>");
        out.println("<div class='position-relative'>");
        out.println("<a href='notificaciones' class='mx-2 text-primary position-relative'><i class='bi bi-bell-fill fs-5'></i>");
        out.println("<span class='badge bg-danger badge-unread rounded-circle' id='unread-count'></span>");
        out.println("</a>");
        out.println("</div>");
        out.println("<a href='mis-reservas' class='mx-2 text-secondary'><i class='bi bi-calendar-check fs-5'></i></a>");
        out.println("<a href='perfil' class='mx-2'><img src='"+imagenPerfilUrl+"' class='rounded-circle' width='40' height='40' onerror=\"this.src='https://cdn-icons-png.flaticon.com/512/149/149071.png'\"></a>");
        out.println("<span class='ms-2 d-none d-md-inline fw-medium'>"+nombreUsuario+"</span>");
        out.println("</div>");
        out.println("</div>");
        out.println("</nav>");
        
        // Contenido principal
        out.println("<section class='container my-5'>");
        out.println("<div class='row'>");
        out.println("<div class='col-12'>");
        
        // Título y controles
        out.println("<div class='d-flex justify-content-between align-items-center mb-4'>");
        out.println("<h2 class='fw-bold mb-0'>Notificaciones</h2>");
        out.println("<div>");
        out.println("<button class='btn btn-sm btn-outline-secondary' id='markAllAsRead'>");
        out.println("<i class='bi bi-check-all me-1'></i> Marcar todas como leídas");
        out.println("</button>");
        out.println("</div>");
        out.println("</div>");
        
        // Filtros y búsqueda
        out.println("<div class='filter-buttons'>");
        out.println("<button class='btn btn-sm filter-btn btn-outline-primary active' data-filter='all'>Todas</button>");
        out.println("<button class='btn btn-sm filter-btn btn-outline-success' data-filter='success'><i class='bi bi-check-circle me-1'></i>Confirmadas</button>");
        out.println("<button class='btn btn-sm filter-btn btn-outline-warning' data-filter='warning'><i class='bi bi-exclamation-triangle me-1'></i>Pendientes</button>");
        out.println("<button class='btn btn-sm filter-btn btn-outline-danger' data-filter='danger'><i class='bi bi-x-circle me-1'></i>Canceladas</button>");
        out.println("<button class='btn btn-sm filter-btn btn-outline-info' data-filter='info'><i class='bi bi-info-circle me-1'></i>Informativas</button>");
        out.println("</div>");
        
        out.println("<div class='search-container mb-4'>");
        out.println("<i class='bi bi-search search-icon'></i>");
        out.println("<input type='text' class='form-control search-input' id='search-notifications' placeholder='Buscar en notificaciones...'>");
        out.println("</div>");
        
        // Lista de notificaciones
        out.println("<div class='notifications-list'>");
        
        // Acceso a base de datos
        try {
            Context ctx = new InitialContext();
            DataSource ds = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
            Connection con = ds.getConnection();

            // Consulta SQL corregida
            String sql = "SELECT n.pkidnotificacion, n.fechanotificacion, n.horanotificacion, " +
                         "n.mensajenotificacion, n.estadonotificacion, n.fkidcanalnotificacion, " +
                         "r.pkidreserva, e.nombreevento, es.nombreestadoreserva, " +
                         "p.montopago, p.estado as estado_pago, mp.nombremetodopago, " +
                         "(SELECT GROUP_CONCAT(CONCAT(m.nombremobiliario, ' (', dr.cantidad, ')') SEPARATOR ', ') " +
                         " FROM detallereserva dr " +
                         " JOIN mobiliario m ON dr.fkidmobiliario = m.pkidmobiliario " +
                         " WHERE dr.fkidreserva = r.pkidreserva) AS mobiliarios_con_cantidad " +
                         "FROM notificacion n " +
                         "LEFT JOIN reserva r ON n.mensajenotificacion LIKE CONCAT('%Reserva #', r.pkidreserva, '%') " +
                         "LEFT JOIN evento e ON r.fkidevento = e.pkidevento " +
                         "LEFT JOIN estadoreserva es ON r.fkidestadoreserva = es.pkidestadoreserva " +
                         "LEFT JOIN pago p ON r.pkidreserva = p.fkidreserva " +
                         "LEFT JOIN metodopago mp ON p.fkidmetodopago = mp.pkidmetodopago " +
                         "WHERE n.fkidusuario = ? " +
                         "ORDER BY n.fechanotificacion DESC, n.horanotificacion DESC";

            PreparedStatement ps = con.prepareStatement(sql);
            ps.setInt(1, cedulaUsuario);
            ResultSet rs = ps.executeQuery();

            boolean tieneNotificaciones = false;
            int unreadCount = 0;

            while (rs.next()) {
                tieneNotificaciones = true;

                int idNotificacion = rs.getInt("pkidnotificacion");
                String tipo = rs.getString("estadonotificacion");
                String mensaje = rs.getString("mensajenotificacion");
                Date fecha = rs.getDate("fechanotificacion");
                Time hora = rs.getTime("horanotificacion");
                String tiempo = calcularTiempo(fecha.toLocalDate(), hora.toLocalTime());
                int idReserva = rs.getInt("pkidreserva");
                String nombreEvento = rs.getString("nombreevento");
                String estadoReserva = rs.getString("nombreestadoreserva");
                String mobiliariosConCantidad = rs.getString("mobiliarios_con_cantidad");
                double montoPago = rs.getDouble("montopago");
                String estadoPago = rs.getString("estado_pago");
                String metodoPago = rs.getString("nombremetodopago");
                int idCanal = rs.getInt("fkidcanalnotificacion");

                // Determinar si la notificación está leída o no
                boolean isRead = tipo != null && !tipo.equalsIgnoreCase("PENDIENTE");
                if (!isRead) {
                    unreadCount++;
                }

                // Determinar icono y clase según el tipo de notificación
                String iconClass = "icon-success";
                String icon = "<i class='bi bi-check-circle-fill'></i>";
                String filterClass = "success";
                
                if (tipo != null) {
                    if (tipo.equalsIgnoreCase("PENDIENTE")) {
                        iconClass = "icon-warning";
                        icon = "<i class='bi bi-exclamation-triangle-fill'></i>";
                        filterClass = "warning";
                    } else if (tipo.equalsIgnoreCase("CANCELADA")) {
                        iconClass = "icon-danger";
                        icon = "<i class='bi bi-x-circle-fill'></i>";
                        filterClass = "danger";
                    } else if (tipo.equalsIgnoreCase("INFORMATIVA")) {
                        iconClass = "icon-info";
                        icon = "<i class='bi bi-info-circle-fill'></i>";
                        filterClass = "info";
                    }
                }

                out.println("<div class='card notification-card mb-3 " + (isRead ? "" : "notification-unread") + "' " +
                           "data-id='"+idNotificacion+"' data-reserva='"+idReserva+"' data-filter='"+filterClass+"'>");
                out.println("<div class='card-body'>");
                out.println("<div class='d-flex align-items-start'>");
                out.println("<div class='notification-icon "+iconClass+"'>"+icon+"</div>");
                out.println("<div class='flex-grow-1'>");
                out.println("<h6 class='mb-1 fw-medium'>"+(tipo != null ? tipo : "Notificación")+"</h6>");
                out.println("<p class='mb-2'>"+(mensaje != null ? mensaje : "Sin mensaje")+"</p>");
                out.println("<small class='notification-time'><i class='bi bi-clock me-1'></i>"+tiempo+"</small>");
                out.println("</div>");
                out.println("</div>");
                
                // Detalles adicionales que se mostrarán al hacer clic
                out.println("<div class='notification-details' id='details-"+idNotificacion+"'>");
                
                if (idReserva > 0) {
                    // Mostrar detalles completos de la reserva
                    out.println("<div class='detail-item'><span class='detail-label'>Reserva #:</span> <span class='detail-value'>"+idReserva+"</span></div>");
                    
                    if (nombreEvento != null && !nombreEvento.isEmpty()) {
                        out.println("<div class='detail-item'><span class='detail-label'>Evento:</span> <span class='detail-value'>"+nombreEvento+"</span></div>");
                    }
                    
                    if (estadoReserva != null && !estadoReserva.isEmpty()) {
                        out.println("<div class='detail-item'><span class='detail-label'>Estado:</span> <span class='detail-value'>"+estadoReserva+"</span></div>");
                    }
                    
                    if (mobiliariosConCantidad != null && !mobiliariosConCantidad.isEmpty()) {
                        out.println("<div class='detail-item'><span class='detail-label'>Mobiliario:</span> <span class='detail-value'>"+mobiliariosConCantidad.replaceAll(",", "<br>")+"</span></div>");
                    }
                    
                    if (montoPago > 0) {
                        out.println("<div class='detail-item'><span class='detail-label'>Monto:</span> <span class='detail-value'>$"+String.format("%,.2f", montoPago)+"</span></div>");
                    }
                    
                    if (estadoPago != null && !estadoPago.isEmpty()) {
                        out.println("<div class='detail-item'><span class='detail-label'>Estado pago:</span> <span class='detail-value'>"+estadoPago+"</span></div>");
                    }
                    
                    if (metodoPago != null && !metodoPago.isEmpty()) {
                        out.println("<div class='detail-item'><span class='detail-label'>Método pago:</span> <span class='detail-value'>"+metodoPago+"</span></div>");
                    }
                    
                    // Botones de acción para reservas
                    out.println("<div class='action-buttons'>");
                    if (tipo != null && tipo.equalsIgnoreCase("PENDIENTE")) {
                        out.println("<a href='pagar-reserva?id="+idReserva+"' class='btn btn-sm btn-primary'><i class='bi bi-credit-card me-1'></i>Pagar ahora</a>");
                    }
                    out.println("<a href='mis-reservas?reservaId="+idReserva+"' class='btn btn-sm btn-outline-primary'><i class='bi bi-eye me-1'></i>Ver detalles</a>");
                    out.println("<a href='factura?idReserva="+idReserva+"' class='btn btn-sm btn-outline-success'><i class='bi bi-receipt me-1'></i>Ver factura</a>");
                    out.println("</div>");
                } else {
                    // Para notificaciones que no son de reservas
                    String canal = getCanalNotificacion(idCanal);
                    out.println("<div class='detail-item'><span class='detail-label'>Canal:</span> <span class='detail-value'>"+canal+"</span></div>");
                    
                    // Botones de acción genéricos
                    out.println("<div class='action-buttons'>");
                    out.println("<button class='btn btn-sm btn-outline-secondary mark-as-read' data-id='"+idNotificacion+"'><i class='bi bi-check me-1'></i>Marcar como leída</button>");
                    out.println("</div>");
                }
                out.println("</div>"); // Cierra notification-details
                
                out.println("</div>"); // Cierra card-body
                out.println("</div>"); // Cierra notification-card
            }

            if (!tieneNotificaciones) {
                out.println("<div class='card'>");
                out.println("<div class='card-body empty-state'>");
                out.println("<div class='empty-state-icon'>");
                out.println("<i class='bi bi-bell-slash'></i>");
                out.println("</div>");
                out.println("<h5 class='fw-medium'>No tienes notificaciones</h5>");
                out.println("<p class='text-muted'>Cuando tengas notificaciones, aparecerán aquí</p>");
                out.println("<a href='catalogo' class='btn btn-primary mt-3'>Ver catálogo</a>");
                out.println("</div>");
                out.println("</div>");
            }

            rs.close();
            ps.close();
            con.close();

            // Actualizar contador de notificaciones no leídas
            out.println("<script>document.getElementById('unread-count').textContent = '"+unreadCount+"';</script>");

        } catch (SQLException e) {
            out.println("<div class='alert alert-danger alert-dismissible fade show mb-4' role='alert'>");
            out.println("<strong>Error de base de datos:</strong> No se pudieron cargar las notificaciones. Detalle: " + e.getMessage());
            out.println("<button type='button' class='btn-close' data-bs-dismiss='alert' aria-label='Close'></button>");
            out.println("</div>");
            e.printStackTrace();
        } catch (NamingException e) {
            out.println("<div class='alert alert-danger alert-dismissible fade show mb-4' role='alert'>");
            out.println("<strong>Error de configuración:</strong> No se pudo conectar a la base de datos.");
            out.println("<button type='button' class='btn-close' data-bs-dismiss='alert' aria-label='Close'></button>");
            out.println("</div>");
            e.printStackTrace();
        } catch (Exception e) {
            out.println("<div class='alert alert-danger alert-dismissible fade show mb-4' role='alert'>");
            out.println("<strong>Error inesperado:</strong> " + e.getMessage());
            out.println("<button type='button' class='btn-close' data-bs-dismiss='alert' aria-label='Close'></button>");
            out.println("</div>");
            e.printStackTrace();
        }
        
        out.println("</div>"); // Cierra notifications-list
        out.println("</div>"); // Cierra col-12
        out.println("</div>"); // Cierra row
        out.println("</section>"); // Cierra container
        
        // Scripts
        out.println("<script src='https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/js/bootstrap.bundle.min.js'></script>");
        out.println("<script src='https://unpkg.com/aos@next/dist/aos.js'></script>");
        out.println("<script>");
        out.println("document.addEventListener('DOMContentLoaded', function() {");
        out.println("  AOS.init({ duration: 800, once: true });");
        out.println("  ");
        out.println("  // Manejar clic en notificaciones");
        out.println("  document.querySelectorAll('.notification-card').forEach(card => {");
        out.println("    card.addEventListener('click', function(e) {");
        out.println("      // Evitar que se active si se hace clic en un enlace dentro de la tarjeta");
        out.println("      if (e.target.tagName === 'A' || e.target.parentElement.tagName === 'A') return;");
        out.println("      ");
        out.println("      const notificationId = this.getAttribute('data-id');");
        out.println("      const detailsDiv = document.getElementById('details-' + notificationId);");
        out.println("      detailsDiv.classList.toggle('active');");
        out.println("      ");
        out.println("      // Marcar como leída si no lo está");
        out.println("      if (this.classList.contains('notification-unread')) {");
        out.println("        this.classList.remove('notification-unread');");
        out.println("        updateUnreadCount();");
        out.println("        // Enviar petición al servidor para marcar como leída");
        out.println("        fetch('marcar-notificacion-leida?id=' + notificationId, { method: 'POST' })");
        out.println("          .catch(error => console.error('Error:', error));");
        out.println("      }");
        out.println("    });");
        out.println("  });");
        out.println("  ");
        out.println("  // Marcar todas como leídas");
        out.println("  document.getElementById('markAllAsRead').addEventListener('click', function() {");
        out.println("    document.querySelectorAll('.notification-unread').forEach(card => {");
        out.println("      card.classList.remove('notification-unread');");
        out.println("    });");
        out.println("    updateUnreadCount();");
        out.println("    fetch('marcar-todas-leidas', { method: 'POST' })");
        out.println("      .catch(error => console.error('Error:', error));");
        out.println("  });");
        out.println("  ");
        out.println("  // Marcar como leída individualmente");
        out.println("  document.querySelectorAll('.mark-as-read').forEach(btn => {");
        out.println("    btn.addEventListener('click', function(e) {");
        out.println("      e.stopPropagation();");
        out.println("      const notificationId = this.getAttribute('data-id');");
        out.println("      const card = document.querySelector(`.notification-card[data-id='${notificationId}']`);");
        out.println("      if (card) {");
        out.println("        card.classList.remove('notification-unread');");
        out.println("        updateUnreadCount();");
        out.println("        fetch('marcar-notificacion-leida?id=' + notificationId, { method: 'POST' })");
        out.println("          .catch(error => console.error('Error:', error));");
        out.println("      }");
        out.println("    });");
        out.println("  });");
        out.println("  ");
        out.println("  // Filtrar notificaciones");
        out.println("  document.querySelectorAll('.filter-btn').forEach(btn => {");
        out.println("    btn.addEventListener('click', function() {");
        out.println("      document.querySelectorAll('.filter-btn').forEach(b => b.classList.remove('active'));");
        out.println("      this.classList.add('active');");
        out.println("      ");
        out.println("      const filter = this.getAttribute('data-filter');");
        out.println("      const notifications = document.querySelectorAll('.notification-card');");
        out.println("      ");
        out.println("      notifications.forEach(notification => {");
        out.println("        if (filter === 'all' || notification.getAttribute('data-filter') === filter) {");
        out.println("          notification.style.display = '';");
        out.println("        } else {");
        out.println("          notification.style.display = 'none';");
        out.println("        }");
        out.println("      });");
        out.println("    });");
        out.println("  });");
        out.println("  ");
        out.println("  // Buscar notificaciones");
        out.println("  document.getElementById('search-notifications').addEventListener('input', function() {");
        out.println("    const searchTerm = this.value.toLowerCase();");
        out.println("    const notifications = document.querySelectorAll('.notification-card');");
        out.println("    ");
        out.println("    notifications.forEach(notification => {");
        out.println("      const text = notification.textContent.toLowerCase();");
        out.println("      if (text.includes(searchTerm)) {");
        out.println("        notification.style.display = '';");
        out.println("      } else {");
        out.println("        notification.style.display = 'none';");
        out.println("      }");
        out.println("    });");
        out.println("  });");
        out.println("  ");
        out.println("  // Actualizar contador de no leídas");
        out.println("  function updateUnreadCount() {");
        out.println("    const unreadCount = document.querySelectorAll('.notification-unread').length;");
        out.println("    const badge = document.getElementById('unread-count');");
        out.println("    badge.textContent = unreadCount;");
        out.println("    if (unreadCount === 0) {");
        out.println("      badge.style.display = 'none';");
        out.println("    } else {");
        out.println("      badge.style.display = '';");
        out.println("    }");
        out.println("  }");
        out.println("});");
        out.println("</script>");
        out.println("</body>");
        out.println("</html>");
    }

    private String calcularTiempo(LocalDate fecha, LocalTime hora) {
        try {
            LocalDate hoy = LocalDate.now();
            LocalTime ahora = LocalTime.now();

            long dias = ChronoUnit.DAYS.between(fecha, hoy);
            
            if (dias == 0) {
                long minutos = ChronoUnit.MINUTES.between(hora, ahora);
                if (minutos < 1) return "Justo ahora";
                if (minutos < 60) return minutos + " min";
                long horas = minutos / 60;
                return horas + " h";
            } else if (dias == 1) {
                return "Ayer";
            } else if (dias < 7) {
                return dias + " días";
            } else {
                return fecha.getDayOfMonth() + "/" + fecha.getMonthValue() + "/" + fecha.getYear();
            }
        } catch (Exception e) {
            return "Fecha no disponible";
        }
    }

    private String obtenerImagenPerfilDeMongoDB(Integer cedulaUsuario) {
        if (cedulaUsuario == null) {
            return null;
        }

        MongoClient mongoClient = null;
        try {
            mongoClient = new MongoClient("localhost", 27017);
            MongoDatabase database = mongoClient.getDatabase("imagenes");
            MongoCollection<Document> userImages = database.getCollection("user_profiles");
            
            Document imageDoc = userImages.find(new Document("user_id", cedulaUsuario)).first();
            if (imageDoc != null) {
                String fileName = imageDoc.getString("file_name");
                if (fileName != null && !fileName.isEmpty()) {
                    return "imagen-perfil?cedula=" + cedulaUsuario + "&file=" + fileName;
                }
            }
        } catch (Exception e) {
            System.err.println("Error obteniendo imagen de perfil: " + e.getMessage());
            e.printStackTrace();
        } finally {
            if (mongoClient != null) {
                try {
                    mongoClient.close();
                } catch (Exception e) {
                    System.err.println("Error cerrando conexión MongoDB: " + e.getMessage());
                }
            }
        }
        return null;
    }
    
    private String getCanalNotificacion(int idCanal) {
        switch(idCanal) {
            case 1: return "Email";
            case 2: return "SMS";
            case 3: return "Aplicación";
            default: return "Desconocido";
        }
    }
}