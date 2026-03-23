package Controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.sql.DataSource;

@WebServlet(name = "TodasLasReservasServlet", urlPatterns = {"/todas-reservas"})
public class Todaslasreservas extends HttpServlet {

    private DataSource dataSource;

    @Override
    public void init() throws ServletException {
        try {
            Context ctx = new InitialContext();
            dataSource = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
        } catch (NamingException e) {
            throw new ServletException("Error al inicializar el DataSource", e);
        }
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("cedulaUsuario") == null) {
            response.sendRedirect(request.getContextPath() + "/Login.html");
            return;
        }

        response.setContentType("text/html;charset=UTF-8");
        PrintWriter out = response.getWriter();

        String nombreUsuario = (String) session.getAttribute("nombreUsuario");
        String termino = request.getParameter("termino");
        String fechaBusqueda = request.getParameter("fecha");
        
        // Obtener TODAS las reservas del sistema
        List<ReservaCompleta> todasLasReservas = obtenerTodasLasReservas(termino, fechaBusqueda);

        generarPaginaHTML(out, nombreUsuario, todasLasReservas, termino, fechaBusqueda, request);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("cedulaUsuario") == null) {
            response.sendRedirect(request.getContextPath() + "/Login.html");
            return;
        }
        
        String action = request.getParameter("action");
        
        if (action == null) {
            response.sendRedirect(request.getContextPath() + "/todas-reservas");
            return;
        }
        
    }

    private static class ReservaCompleta {
        public int idReserva;
        public Date fechaInicio;
        public Date fechaFin;
        public String direccion;
        public String nombreEvento;
        public String tipoEvento;
        public List<DetalleReserva> detalles;
        public double totalReserva;
        public double totalPagado;
        public String estadoReserva;
        public int cedulaUsuario;
        public String nombreUsuario;
        public String correoUsuario;
        public String telefonoUsuario;
        
        public ReservaCompleta() {
            this.detalles = new ArrayList<>();
        }
        
        public int getPorcentajePagado() {
            if (totalReserva <= 0) return 0;
            return (int) ((totalPagado / totalReserva) * 100);
        }
    }

    private static class DetalleReserva {
        public int idMobiliario;
        public String nombreMobiliario;
        public int cantidad;
        public double precio;
        public String categoria;
        public int disponible;
    }

    private List<ReservaCompleta> obtenerTodasLasReservas(String termino, String fechaBusqueda) {
        List<ReservaCompleta> reservas = new ArrayList<>();
        Connection con = null;
        PreparedStatement ps = null;
        ResultSet rs = null;

        try {
            con = dataSource.getConnection();

            // Query principal para obtener las reservas
            StringBuilder sql = new StringBuilder();
            sql.append("SELECT r.pkidreserva, r.fechainicoreserva, r.fechafinreserva, ");
            sql.append("e.nombreevento, e.direccionevento, te.nombretipoevento, ");
            sql.append("er.nombreestadoreserva, u.cedulausuario, u.nombreusuario, ");
            sql.append("u.correousuario, u.telefonousuario, ");
            sql.append("COALESCE(SUM(dr.cantidad * m.preciomobiliario * DATEDIFF(r.fechafinreserva, r.fechainicoreserva)), 0) as total_reserva, ");
            sql.append("COALESCE((SELECT SUM(p.montopago) FROM pago p WHERE p.fkidreserva = r.pkidreserva), 0) as total_pagado ");
            sql.append("FROM reserva r ");
            sql.append("LEFT JOIN evento e ON r.fkidevento = e.pkidevento ");
            sql.append("LEFT JOIN tipoevento te ON e.fkidtipoevento = te.pkidtipoevento ");
            sql.append("LEFT JOIN estadoreserva er ON r.fkidestadoreserva = er.pkidestadoreserva ");
            sql.append("LEFT JOIN usuario u ON r.fkidusuario = u.cedulausuario ");
            sql.append("LEFT JOIN detallereserva dr ON r.pkidreserva = dr.fkidreserva ");
            sql.append("LEFT JOIN mobiliario m ON dr.fkidmobiliario = m.pkidmobiliario ");
            sql.append("WHERE 1=1 ");
            
            // Filtros de búsqueda
            if (termino != null && !termino.trim().isEmpty()) {
                sql.append("AND (e.nombreevento LIKE ? OR e.direccionevento LIKE ? OR ");
                sql.append("te.nombretipoevento LIKE ? OR u.nombreusuario LIKE ? OR ");
                sql.append("u.cedulausuario LIKE ? OR u.correousuario LIKE ? OR u.telefonousuario LIKE ?) ");
            }
            
            if (fechaBusqueda != null && !fechaBusqueda.trim().isEmpty()) {
                try {
                    SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
                    Date fecha = sdf.parse(fechaBusqueda);
                    sql.append("AND (r.fechainicoreserva <= ? AND r.fechafinreserva >= ?) ");
                } catch (ParseException e) {
                    // Si la fecha no es válida, no se filtra por fecha
                }
            }
            
            sql.append("GROUP BY r.pkidreserva, r.fechainicoreserva, r.fechafinreserva, ");
            sql.append("e.nombreevento, e.direccionevento, te.nombretipoevento, ");
            sql.append("er.nombreestadoreserva, u.cedulausuario, u.nombreusuario, ");
            sql.append("u.correousuario, u.telefonousuario ");
            sql.append("ORDER BY r.fechainicoreserva DESC");

            ps = con.prepareStatement(sql.toString());
            
            int paramIndex = 1;
            if (termino != null && !termino.trim().isEmpty()) {
                String termSearch = "%" + termino.trim() + "%";
                ps.setString(paramIndex++, termSearch);
                ps.setString(paramIndex++, termSearch);
                ps.setString(paramIndex++, termSearch);
                ps.setString(paramIndex++, termSearch);
                ps.setString(paramIndex++, termSearch);
                ps.setString(paramIndex++, termSearch);
                ps.setString(paramIndex++, termSearch);
            }
            
            if (fechaBusqueda != null && !fechaBusqueda.trim().isEmpty()) {
                try {
                    SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
                    Date fecha = sdf.parse(fechaBusqueda);
                    ps.setDate(paramIndex++, new java.sql.Date(fecha.getTime()));
                    ps.setDate(paramIndex++, new java.sql.Date(fecha.getTime()));
                } catch (ParseException e) {
                    // Si la fecha no es válida, no se filtra por fecha
                }
            }

            rs = ps.executeQuery();

            while (rs.next()) {
                ReservaCompleta reserva = new ReservaCompleta();
                reserva.idReserva = rs.getInt("pkidreserva");
                reserva.fechaInicio = rs.getDate("fechainicoreserva");
                reserva.fechaFin = rs.getDate("fechafinreserva");
                reserva.nombreEvento = rs.getString("nombreevento");
                reserva.tipoEvento = rs.getString("nombretipoevento");
                reserva.totalReserva = rs.getDouble("total_reserva");
                reserva.totalPagado = rs.getDouble("total_pagado");
                reserva.direccion = rs.getString("direccionevento");
                reserva.estadoReserva = rs.getString("nombreestadoreserva");
                reserva.cedulaUsuario = rs.getInt("cedulausuario");
                reserva.nombreUsuario = rs.getString("nombreusuario");
                reserva.correoUsuario = rs.getString("correousuario");
                reserva.telefonoUsuario = rs.getString("telefonousuario");

                // Obtener los detalles de la reserva
                reserva.detalles = obtenerDetallesReserva(reserva.idReserva);

                reservas.add(reserva);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            try {
                if (rs != null) rs.close();
                if (ps != null) ps.close();
                if (con != null) con.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }

        return reservas;
    }

    private List<DetalleReserva> obtenerDetallesReserva(int idReserva) {
        List<DetalleReserva> detalles = new ArrayList<>();
        Connection con = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        
        try {
            con = dataSource.getConnection();
            
            String sql = "SELECT dr.fkidmobiliario, dr.cantidad, " +
                        "m.nombremobiliario, m.preciomobiliario, m.cantidadmobiliario, " +
                        "c.nombrecategoria " +
                        "FROM detallereserva dr " +
                        "LEFT JOIN mobiliario m ON dr.fkidmobiliario = m.pkidmobiliario " +
                        "LEFT JOIN categoria c ON m.fkidcategoria = c.pkidcategoria " +
                        "WHERE dr.fkidreserva = ?";
            
            ps = con.prepareStatement(sql);
            ps.setInt(1, idReserva);
            
            rs = ps.executeQuery();
            
            while (rs.next()) {
                DetalleReserva detalle = new DetalleReserva();
                detalle.idMobiliario = rs.getInt("fkidmobiliario");
                detalle.nombreMobiliario = rs.getString("nombremobiliario");
                detalle.cantidad = rs.getInt("cantidad");
                detalle.precio = rs.getDouble("preciomobiliario");
                detalle.categoria = rs.getString("nombrecategoria");
                detalle.disponible = rs.getInt("cantidadmobiliario");
                
                detalles.add(detalle);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            try {
                if (rs != null) rs.close();
                if (ps != null) ps.close();
                if (con != null) con.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
        
        return detalles;
    }

    private void cancelarReserva(int idReserva) throws SQLException {
        Connection con = null;
        PreparedStatement ps = null;
        
        try {
            con = dataSource.getConnection();
            con.setAutoCommit(false);
            
            // 1. Actualizar estado de la reserva a cancelado (estado 4)
            String sqlReserva = "UPDATE reserva SET fkidestadoreserva = 4 WHERE pkidreserva = ?";
            ps = con.prepareStatement(sqlReserva);
            ps.setInt(1, idReserva);
            ps.executeUpdate();
            
            // 2. Actualizar estado del mobiliario a disponible
            String sqlMobiliario = "UPDATE mobiliario m " +
                                 "JOIN detallereserva dr ON m.pkidmobiliario = dr.fkidmobiliario " +
                                 "SET m.estadomobiliario = 'disponible' " +
                                 "WHERE dr.fkidreserva = ?";
            ps = con.prepareStatement(sqlMobiliario);
            ps.setInt(1, idReserva);
            ps.executeUpdate();
            
            con.commit();
        } catch (SQLException e) {
            if (con != null) {
                con.rollback();
            }
            throw e;
        } finally {
            try {
                if (ps != null) ps.close();
                if (con != null) {
                    con.setAutoCommit(true);
                    con.close();
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    private void generarPaginaHTML(PrintWriter out, String nombreUsuario, 
                                 List<ReservaCompleta> todasLasReservas,
                                 String termino, String fechaBusqueda,
                                 HttpServletRequest request) {
        
        SimpleDateFormat formatoFecha = new SimpleDateFormat("dd/MM/yyyy");
        SimpleDateFormat formatoFechaInput = new SimpleDateFormat("yyyy-MM-dd");
        
        out.println("<!DOCTYPE html>");
        out.println("<html lang=\"es\">");
        out.println("<head>");
        out.println("<meta charset=\"UTF-8\">");
        out.println("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">");
        out.println("<title>Todas las Reservas | Camaleon Reserva</title>");
        
        // CDNs para diseño moderno
        out.println("<link href=\"https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css\" rel=\"stylesheet\">");
        out.println("<link rel=\"stylesheet\" href=\"https://cdn.jsdelivr.net/npm/bootstrap-icons@1.10.0/font/bootstrap-icons.css\">");
        out.println("<link rel=\"stylesheet\" href=\"https://unpkg.com/aos@next/dist/aos.css\">");
        out.println("<link href=\"https://fonts.googleapis.com/css2?family=Poppins:wght@300;400;500;600&display=swap\" rel=\"stylesheet\">");
        
        // Estilos personalizados
        out.println("<style>");
        out.println(":root {");
        out.println("  --primary: #15b5b0;");
        out.println("  --primary-hover: #129a96;");
        out.println("  --primary-light: #e0f7f6;");
        out.println("  --secondary: #6c757d;");
        out.println("  --light: #f8f9fa;");
        out.println("  --dark: #212529;");
        out.println("  --success: #28a745;");
        out.println("  --danger: #dc3545;");
        out.println("  --warning: #ffc107;");
        out.println("  --info: #17a2b8;");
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
        out.println(".dashboard-container {");
        out.println("  background: white;");
        out.println("  border-radius: var(--border-radius);");
        out.println("  box-shadow: var(--box-shadow);");
        out.println("  padding: 2rem;");
        out.println("  margin-top: 1rem;");
        out.println("}");
        out.println(".user-avatar {");
        out.println("  width: 40px;");
        out.println("  height: 40px;");
        out.println("  border-radius: 50%;");
        out.println("  object-fit: cover;");
        out.println("  border: 2px solid var(--primary-light);");
        out.println("}");
        out.println(".reservation-card {");
        out.println("  background: white;");
        out.println("  border-radius: var(--border-radius);");
        out.println("  box-shadow: var(--box-shadow);");
        out.println("  margin-bottom: 1.5rem;");
        out.println("  overflow: hidden;");
        out.println("  transition: all 0.3s;");
        out.println("}");
        out.println(".reservation-card:hover {");
        out.println("  transform: translateY(-5px);");
        out.println("  box-shadow: 0 12px 28px rgba(0,0,0,0.12);");
        out.println("}");
        out.println(".reservation-header {");
        out.println("  background-color: var(--primary-light);");
        out.println("  padding: 1rem 1.5rem;");
        out.println("  border-bottom: 1px solid rgba(0,0,0,0.05);");
        out.println("}");
        out.println(".reservation-body {");
        out.println("  padding: 1.5rem;");
        out.println("}");
        out.println(".product-img {");
        out.println("  width: 80px;");
        out.println("  height: 80px;");
        out.println("  object-fit: contain;");
        out.println("  border-radius: 8px;");
        out.println("  border: 1px solid #eee;");
        out.println("}");
        out.println(".badge-status {");
        out.println("  font-size: 0.8rem;");
        out.println("  padding: 0.5rem 0.75rem;");
        out.println("  border-radius: 50px;");
        out.println("}");
        out.println(".badge-active {");
        out.println("  background-color: rgba(40, 167, 69, 0.1);");
        out.println("  color: var(--success);");
        out.println("}");
        out.println(".badge-pending {");
        out.println("  background-color: rgba(255, 193, 7, 0.1);");
        out.println("  color: var(--warning);");
        out.println("}");
        out.println(".badge-canceled {");
        out.println("  background-color: rgba(220, 53, 69, 0.1);");
        out.println("  color: var(--danger);");
        out.println("}");
        out.println(".progress {");
        out.println("  height: 10px;");
        out.println("  border-radius: 5px;");
        out.println("}");
        out.println(".progress-bar {");
        out.println("  background-color: var(--primary);");
        out.println("}");
        out.println(".search-box {");
        out.println("  position: relative;");
        out.println("}");
        out.println(".search-icon {");
        out.println("  position: absolute;");
        out.println("  left: 1rem;");
        out.println("  top: 50%;");
        out.println("  transform: translateY(-50%);");
        out.println("  color: var(--secondary);");
        out.println("}");
        out.println(".search-input {");
        out.println("  padding-left: 2.5rem;");
        out.println("  border-radius: var(--border-radius);");
        out.println("}");
        out.println(".btn-primary {");
        out.println("  background-color: var(--primary);");
        out.println("  border-color: var(--primary);");
        out.println("}");
        out.println(".btn-primary:hover {");
        out.println("  background-color: var(--primary-hover);");
        out.println("  border-color: var(--primary-hover);");
        out.println("}");
        out.println(".no-reservations {");
        out.println("  text-align: center;");
        out.println("  padding: 3rem;");
        out.println("  color: var(--secondary);");
        out.println("}");
        out.println(".no-reservations i {");
        out.println("  font-size: 3rem;");
        out.println("  color: #e0e0e0;");
        out.println("  margin-bottom: 1rem;");
        out.println("}");
        out.println("</style>");
        out.println("</head>");
        out.println("<body>");
        
        // Barra de navegación
        out.println("<nav class=\"navbar navbar-expand-lg navbar-light bg-white\">");
        out.println("<div class=\"container\">");
        out.println("<a class=\"navbar-brand fw-bold\" href=\"catalogo\" style=\"color: var(--primary)\">");
        out.println("<i class=\"bi bi-box-seam me-2\"></i>Camaleon Reserva");
        out.println("</a>");
        out.println("<div class=\"d-flex align-items-center\">");
        out.println("<a href=\"notificaciones\" class=\"mx-2 text-secondary\"><i class=\"bi bi-bell fs-5\"></i></a>");
        out.println("<a href=\"todas-reservas\" class=\"mx-2 text-secondary\"><i class=\"bi bi-calendar-check fs-5\"></i></a>");
        out.println("<a href=\"perfil\" class=\"mx-2\"><img src=\"https://cdn-icons-png.flaticon.com/512/149/149071.png\" class=\"user-avatar\"></a>");
        out.println("<span class=\"ms-2 d-none d-md-inline fw-medium\">"+nombreUsuario+"</span>");
        out.println("</div>");
        out.println("</div>");
        out.println("</nav>");
        
        // Contenido principal
        out.println("<div class=\"container my-4\">");
        out.println("<div class=\"dashboard-container\">");
        
        // Título y barra de búsqueda
        out.println("<div class=\"d-flex justify-content-between align-items-center mb-4\">");
        out.println("<h2 class=\"mb-0\">Todas las Reservas</h2>");
        out.println("<span class=\"badge bg-primary\">Total: " + todasLasReservas.size() + "</span>");
        out.println("</div>");
        
        // Mensajes de error/éxito
        String mensaje = request.getParameter("mensaje");
        String error = request.getParameter("error");
        
        if (mensaje != null && !mensaje.isEmpty()) {
            out.println("<div class=\"alert alert-success mb-4\">" + mensaje + "</div>");
        }
        
        if (error != null && !error.isEmpty()) {
            out.println("<div class=\"alert alert-danger mb-4\">" + error + "</div>");
        }

        // Formulario de búsqueda
        out.println("<form method=\"post\" action=\"" + request.getContextPath() + "/todas-reservas\" class=\"mb-4\">");
        out.println("<input type=\"hidden\" name=\"action\" value=\"buscar\">");
        out.println("<div class=\"row g-3\">");
        out.println("<div class=\"col-md-8\">");
        out.println("<div class=\"search-box\">");
        out.println("<i class=\"bi bi-search search-icon\"></i>");
        out.println("<input type=\"text\" name=\"termino\" class=\"form-control search-input\" placeholder=\"Buscar por evento, usuario, cédula, correo o teléfono\" value=\"" + (termino != null ? termino : "") + "\">");
        out.println("</div>");
        out.println("</div>");
        out.println("<div class=\"col-md-3\">");
        out.println("<input type=\"date\" name=\"fecha\" class=\"form-control\" value=\"" + (fechaBusqueda != null ? fechaBusqueda : "") + "\">");
        out.println("</div>");
        out.println("<div class=\"col-md-1\">");
        out.println("<button type=\"submit\" class=\"btn btn-primary w-100\">Buscar</button>");
        out.println("</div>");
        out.println("</div>");
        out.println("</form>");

        if (todasLasReservas.isEmpty()) {
            out.println("<div class=\"no-reservations\">");
            out.println("<i class=\"bi bi-calendar-x\"></i>");
            out.println("<h4>No se encontraron reservas</h4>");
            out.println("<p>Intenta con otros criterios de búsqueda</p>");
            out.println("</div>");
        } else {
            for (ReservaCompleta reserva : todasLasReservas) {
                mostrarReserva(out, reserva, request);
            }
        }

        out.println("</div>");
        out.println("</div>");
        
        // Scripts
        out.println("<script src=\"https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/js/bootstrap.bundle.min.js\"></script>");
        out.println("<script src=\"https://unpkg.com/aos@next/dist/aos.js\"></script>");
        out.println("<script>");
        out.println("AOS.init({ duration: 800, once: true });");
        out.println("function confirmarCancelacion() {");
        out.println("  return confirm('¿Está seguro que desea cancelar esta reserva?');");
        out.println("}");
        out.println("</script>");
        out.println("</body>");
        out.println("</html>");
    }

    private void mostrarReserva(PrintWriter out, ReservaCompleta reserva, HttpServletRequest request) {
        SimpleDateFormat formatoFecha = new SimpleDateFormat("dd/MM/yyyy");
        String estadoClase = "ACTIVA".equalsIgnoreCase(reserva.estadoReserva) ? "badge-active" : 
                           ("PENDIENTE".equalsIgnoreCase(reserva.estadoReserva) ? "badge-pending" : "badge-canceled");
        int porcentajePagado = reserva.getPorcentajePagado();
        
        out.println("<div class=\"reservation-card\" data-aos=\"fade-up\">");
        
        // Encabezado de la reserva
        out.println("<div class=\"reservation-header d-flex justify-content-between align-items-center\">");
        out.println("<div>");
        out.println("<h5 class=\"mb-0\">" + (reserva.nombreEvento != null ? reserva.nombreEvento : "Sin nombre") + "</h5>");
        out.println("<small class=\"text-muted\">ID: " + reserva.idReserva + "</small>");
        out.println("</div>");
        out.println("<span class=\"badge badge-status " + estadoClase + "\">");
        out.println(reserva.estadoReserva != null ? reserva.estadoReserva.toUpperCase() : "SIN ESTADO");
        out.println("</span>");
        out.println("</div>");
        
        // Cuerpo de la reserva
        out.println("<div class=\"reservation-body\">");
        
        // Información del cliente
        out.println("<div class=\"mb-4\">");
        out.println("<h6><i class=\"bi bi-person me-2\"></i>Información del Cliente</h6>");
        out.println("<div class=\"row\">");
        out.println("<div class=\"col-md-6\">");
        out.println("<p class=\"mb-1\"><strong>Cédula:</strong> " + reserva.cedulaUsuario + "</p>");
        out.println("<p class=\"mb-1\"><strong>Nombre:</strong> " + (reserva.nombreUsuario != null ? reserva.nombreUsuario : "No especificado") + "</p>");
        out.println("</div>");
        out.println("<div class=\"col-md-6\">");
        out.println("<p class=\"mb-1\"><strong>Correo:</strong> " + (reserva.correoUsuario != null ? reserva.correoUsuario : "No especificado") + "</p>");
        out.println("<p class=\"mb-1\"><strong>Teléfono:</strong> " + (reserva.telefonoUsuario != null ? reserva.telefonoUsuario : "No especificado") + "</p>");
        out.println("</div>");
        out.println("</div>");
        out.println("</div>");
        
        // Detalles de la reserva
        out.println("<div class=\"mb-4\">");
        out.println("<div class=\"row\">");
        out.println("<div class=\"col-md-6\">");
        out.println("<p class=\"mb-2\"><strong><i class=\"bi bi-calendar me-2\"></i>Fechas:</strong> " + 
                   (reserva.fechaInicio != null ? formatoFecha.format(reserva.fechaInicio) : "No especificada") + 
                   " al " + (reserva.fechaFin != null ? formatoFecha.format(reserva.fechaFin) : "No especificada") + "</p>");
        out.println("<p class=\"mb-0\"><strong><i class=\"bi bi-geo-alt me-2\"></i>Dirección:</strong> " + (reserva.direccion != null ? reserva.direccion : "No especificada") + "</p>");
        out.println("</div>");
        out.println("<div class=\"col-md-6\">");
        out.println("<p class=\"mb-2\"><strong><i class=\"bi bi-tag me-2\"></i>Tipo de Evento:</strong> " + (reserva.tipoEvento != null ? reserva.tipoEvento : "No especificado") + "</p>");
        out.println("</div>");
        out.println("</div>");
        out.println("</div>");
        
        // Productos reservados
        if (!reserva.detalles.isEmpty()) {
            out.println("<div class=\"mb-4\">");
            out.println("<h6><i class=\"bi bi-box-seam me-2\"></i>Productos Reservados</h6>");
            out.println("<div class=\"row g-3\">");
            for (DetalleReserva detalle : reserva.detalles) {
                out.println("<div class=\"col-md-6\">");
                out.println("<div class=\"card h-100\">");
                out.println("<div class=\"card-body d-flex\">");
                out.println("<img src=\"" + request.getContextPath() + "/mostrar-imagen?id=" + detalle.idMobiliario + "\" alt=\"" + detalle.nombreMobiliario + "\" class=\"product-img me-3\">");
                out.println("<div>");
                out.println("<h6 class=\"card-title mb-1\">" + (detalle.nombreMobiliario != null ? detalle.nombreMobiliario : "Sin nombre") + "</h6>");
                out.println("<p class=\"card-text text-muted mb-1\"><small>Cantidad: " + detalle.cantidad + "</small></p>");
                out.println("<p class=\"card-text text-muted mb-1\"><small>Precio: $" + detalle.precio + " x día</small></p>");
                out.println("<p class=\"card-text text-muted\"><small>Categoría: " + (detalle.categoria != null ? detalle.categoria : "Sin categoría") + "</small></p>");
                out.println("</div>");
                out.println("</div>");
                out.println("</div>");
                out.println("</div>");
            }
            out.println("</div>");
            out.println("</div>");
        }
        
        // Resumen de pagos
        out.println("<div class=\"mb-4\">");
        out.println("<h6><i class=\"bi bi-credit-card me-2\"></i>Resumen de Pagos</h6>");
        out.println("<div class=\"row\">");
        out.println("<div class=\"col-md-6\">");
        out.println("<div class=\"d-flex justify-content-between mb-2\">");
        out.println("<span>Total reserva:</span>");
        out.println("<span class=\"fw-semibold\">$" + String.format("%.2f", reserva.totalReserva) + "</span>");
        out.println("</div>");
        out.println("<div class=\"d-flex justify-content-between mb-2\">");
        out.println("<span>Total pagado:</span>");
        out.println("<span class=\"fw-semibold\">$" + String.format("%.2f", reserva.totalPagado) + "</span>");
        out.println("</div>");
        out.println("</div>");
        out.println("<div class=\"col-md-6\">");
        out.println("<div class=\"mb-2\">Progreso de pago:</div>");
        out.println("<div class=\"progress mb-2\">");
        out.println("<div class=\"progress-bar\" role=\"progressbar\" style=\"width: " + porcentajePagado + "%\" aria-valuenow=\"" + porcentajePagado + "\" aria-valuemin=\"0\" aria-valuemax=\"100\"></div>");
        out.println("</div>");
        out.println("<div class=\"text-end\">" + porcentajePagado + "% completado</div>");
        out.println("</div>");
        out.println("</div>");
        out.println("</div>");
        
       
}
}