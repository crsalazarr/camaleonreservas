package Controlador;

import com.mongodb.MongoClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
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
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.sql.DataSource;
import org.bson.Document;

@WebServlet(name = "MisReservasServlet", urlPatterns = {"/mis-reservas"})
public class MisReservasServlet extends HttpServlet {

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
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }

        response.setContentType("text/html;charset=UTF-8");
        PrintWriter out = response.getWriter();

        Integer cedulaUsuario = (Integer) session.getAttribute("cedulaUsuario");
        String nombreUsuario = (String) session.getAttribute("nombreUsuario");
        String imagenPerfilUrl = obtenerImagenPerfilDeMongoDB(cedulaUsuario);
        if (imagenPerfilUrl == null) {
            imagenPerfilUrl = "https://cdn-icons-png.flaticon.com/512/149/149071.png";
        }
        
        String termino = request.getParameter("termino");
        
        // Obtener todas las reservas sin filtrar por estado
        List<ReservaCompleta> todasLasReservas = obtenerReservas(cedulaUsuario, null, termino);

        generarPaginaHTML(out, nombreUsuario, imagenPerfilUrl, todasLasReservas, termino, request);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("cedulaUsuario") == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        
        String action = request.getParameter("action");
        
        if (action == null) {
            response.sendRedirect(request.getContextPath() + "/mis-reservas");
            return;
        }
        
        switch(action) {
            case "buscar":
                String termino = request.getParameter("termino");
                response.sendRedirect(request.getContextPath() + "/mis-reservas?termino=" + (termino != null ? termino : ""));
                break;
                
            case "completarPago":
                try {
                    int idReserva = Integer.parseInt(request.getParameter("idReserva"));
                    response.sendRedirect(request.getContextPath() + "/metodo-pago?idReserva=" + idReserva);
                } catch (NumberFormatException e) {
                    session.setAttribute("error", "ID de reserva inválido");
                    response.sendRedirect(request.getContextPath() + "/mis-reservas");
                }
                break;
                
            case "modificarReserva":
                try {
                    int idReservaModificar = Integer.parseInt(request.getParameter("idReserva"));
                    response.sendRedirect(request.getContextPath() + "/modificar-reserva?idReserva=" + idReservaModificar);
                } catch (NumberFormatException e) {
                    session.setAttribute("error", "ID de reserva inválido");
                    response.sendRedirect(request.getContextPath() + "/mis-reservas");
                }
                break;
                
            case "cancelarReserva":
                try {
                    int idReservaCancelar = Integer.parseInt(request.getParameter("idReserva"));
                    cancelarReserva(idReservaCancelar);
                    session.setAttribute("mensaje", "Reserva cancelada correctamente");
                } catch (NumberFormatException e) {
                    session.setAttribute("error", "ID de reserva inválido");
                } catch (SQLException e) {
                    session.setAttribute("error", "Error al cancelar la reserva: " + e.getMessage());
                }
                response.sendRedirect(request.getContextPath() + "/mis-reservas");
                break;
                
            default:
                response.sendRedirect(request.getContextPath() + "/mis-reservas");
                break;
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

    private List<ReservaCompleta> obtenerReservas(int cedulaUsuario, String estado, String termino) {
        List<ReservaCompleta> reservas = new ArrayList<>();
        Connection con = null;
        PreparedStatement ps = null;
        ResultSet rs = null;

        try {
            con = dataSource.getConnection();

            // Usar la vista reservacompleta para obtener las reservas
            StringBuilder sql = new StringBuilder();
            sql.append("SELECT * FROM reservacompleta WHERE cedulausuario = ? ");
            
            // Filtrar por estado si se especifica
            if (estado != null) {
                if ("ACTIVA".equals(estado)) {
                    sql.append("AND id_estado_reserva = 1 ");
                } else if ("PENDIENTE".equals(estado)) {
                    sql.append("AND id_estado_reserva = 4 ");
                }
            }
            
            // Búsqueda por término si se proporciona
            if (termino != null && !termino.trim().isEmpty()) {
                sql.append("AND (nombreevento LIKE ? OR direccionevento LIKE ? OR nombretipoevento LIKE ?) ");
            }
            
            sql.append("ORDER BY fechainicoreserva DESC");

            ps = con.prepareStatement(sql.toString());
            ps.setInt(1, cedulaUsuario);
            
            if (termino != null && !termino.trim().isEmpty()) {
                String termSearch = "%" + termino.trim() + "%";
                ps.setString(2, termSearch);
                ps.setString(3, termSearch);
                ps.setString(4, termSearch);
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
            
            // Usar la vista vista_detalles_reserva para obtener los detalles
            String sql = "SELECT * FROM vista_detalles_reserva WHERE id_reserva = ?";
            
            ps = con.prepareStatement(sql);
            ps.setInt(1, idReserva);
            
            rs = ps.executeQuery();
            
            while (rs.next()) {
                DetalleReserva detalle = new DetalleReserva();
                detalle.idMobiliario = rs.getInt("id_mobiliario");
                detalle.nombreMobiliario = rs.getString("nombre_mobiliario");
                detalle.cantidad = rs.getInt("cantidad_reservada");
                detalle.precio = rs.getDouble("precio_unitario");
                detalle.categoria = rs.getString("categoria");
                detalle.disponible = rs.getInt("cantidad_disponible");
                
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
            
            // 1. Actualizar estado de la reserva a cancelado (estado 2)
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
                return "imagen-perfil?cedula=" + cedulaUsuario + "&file=" + fileName;
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (mongoClient != null) {
                mongoClient.close();
            }
        }
        return null;
    }

    private void generarPaginaHTML(PrintWriter out, String nombreUsuario, String imagenPerfilUrl,
                                 List<ReservaCompleta> todasLasReservas,
                                 String termino,
                                 HttpServletRequest request) {
        
        SimpleDateFormat formatoFecha = new SimpleDateFormat("dd/MM/yyyy");
        
        out.println("<!DOCTYPE html>");
        out.println("<html lang='es' data-bs-theme='light'>");
        out.println("<head>");
        out.println("<meta charset='UTF-8'>");
        out.println("<meta name='viewport' content='width=device-width, initial-scale=1.0'>");
        out.println("<title>Mis Reservas | Camaleon Reserva</title>");
        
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
        out.println(".reservation-card {");
        out.println("  transition: all 0.3s ease;");
        out.println("  border: none;");
        out.println("  border-radius: var(--border-radius);");
        out.println("  box-shadow: var(--box-shadow);");
        out.println("  margin-bottom: 1.5rem;");
        out.println("  overflow: hidden;");
        out.println("}");
        out.println(".reservation-card:hover {");
        out.println("  transform: translateY(-5px);");
        out.println("  box-shadow: 0 12px 28px rgba(0,0,0,0.12);");
        out.println("}");
        out.println(".badge-status {");
        out.println("  font-weight: 500;");
        out.println("  font-size: 0.75rem;");
        out.println("  text-transform: uppercase;");
        out.println("  letter-spacing: 0.5px;");
        out.println("  padding: 0.5rem 0.75rem;");
        out.println("}");
        out.println(".badge-active {");
        out.println("  background-color: #d1f5ea;");
        out.println("  color: #0d6e5e;");
        out.println("}");
        out.println(".badge-pending {");
        out.println("  background-color: #fff3cd;");
        out.println("  color: #856404;");
        out.println("}");
        out.println(".badge-cancelled {");
        out.println("  background-color: #f8d7da;");
        out.println("  color: #721c24;");
        out.println("}");
        out.println(".product-img {");
        out.println("  height: 80px;");
        out.println("  width: 80px;");
        out.println("  object-fit: cover;");
        out.println("  border-radius: 8px;");
        out.println("}");
        out.println(".progress {");
        out.println("  height: 12px;");
        out.println("  border-radius: 6px;");
        out.println("}");
        out.println(".progress-bar {");
        out.println("  background-color: var(--primary);");
        out.println("}");
        out.println(".btn-primary {");
        out.println("  background-color: var(--primary);");
        out.println("  border-color: var(--primary);");
        out.println("  font-weight: 500;");
        out.println("  padding: 0.5rem 1.25rem;");
        out.println("  border-radius: 8px;");
        out.println("}");
        out.println(".btn-primary:hover {");
        out.println("  background-color: var(--primary-hover);");
        out.println("  border-color: var(--primary-hover);");
        out.println("}");
        out.println(".btn-outline-primary {");
        out.println("  color: var(--primary);");
        out.println("  border-color: var(--primary);");
        out.println("}");
        out.println(".btn-outline-primary:hover {");
        out.println("  background-color: var(--primary);");
        out.println("  border-color: var(--primary);");
        out.println("}");
        out.println(".search-box {");
        out.println("  position: relative;");
        out.println("}");
        out.println(".search-box .form-control {");
        out.println("  padding-left: 2.5rem;");
        out.println("  border-radius: 8px;");
        out.println("}");
        out.println(".search-box .search-icon {");
        out.println("  position: absolute;");
        out.println("  left: 1rem;");
        out.println("  top: 50%;");
        out.println("  transform: translateY(-50%);");
        out.println("  color: #6c757d;");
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
        out.println("<a href='notificaciones' class='mx-2 text-secondary'><i class='bi bi-bell fs-5'></i></a>");
        out.println("<a href='catalogo' class='mx-2 text-secondary'><i class='bi bi-cart-fill fs-5'></i></a>");
        out.println("<a href='perfil' class='mx-2'><img src='"+imagenPerfilUrl+"' class='rounded-circle' width='40' height='40' onerror=\"this.src='https://cdn-icons-png.flaticon.com/512/149/149071.png'\"></a>");
        out.println("<span class='ms-2 d-none d-md-inline fw-medium'>"+nombreUsuario+"</span>");
        out.println("</div>");
        out.println("</div>");
        out.println("</nav>");
        
        // Contenido principal
        out.println("<section class='container my-5'>");
        out.println("<div class='row'>");
        out.println("<div class='col-12'>");
        
        // Título y barra de búsqueda
        out.println("<div class='d-flex justify-content-between align-items-center mb-4'>");
        out.println("<h2 class='fw-bold mb-0'>Mis Reservas</h2>");
        out.println("<form method='post' action='mis-reservas' class='search-box'>");
        out.println("<input type='hidden' name='action' value='buscar'>");
        out.println("<i class='bi bi-search search-icon'></i>");
        out.println("<input type='text' name='termino' class='form-control' placeholder='Buscar reserva...' value='" + (termino != null ? termino : "") + "'>");
        out.println("</form>");
        out.println("</div>");
        
        // Mensajes de éxito/error
        String mensaje = (String) request.getSession().getAttribute("mensaje");
        String error = (String) request.getSession().getAttribute("error");
        
        if (mensaje != null && !mensaje.isEmpty()) {
            out.println("<div class='alert alert-success alert-dismissible fade show mb-4' role='alert'>");
            out.println(mensaje);
            out.println("<button type='button' class='btn-close' data-bs-dismiss='alert' aria-label='Close'></button>");
            out.println("</div>");
            request.getSession().removeAttribute("mensaje");
        }
        
        if (error != null && !error.isEmpty()) {
            out.println("<div class='alert alert-danger alert-dismissible fade show mb-4' role='alert'>");
            out.println(error);
            out.println("<button type='button' class='btn-close' data-bs-dismiss='alert' aria-label='Close'></button>");
            out.println("</div>");
            request.getSession().removeAttribute("error");
        }
        
        if (todasLasReservas.isEmpty()) {
            out.println("<div class='card'>");
            out.println("<div class='card-body text-center py-5'>");
            out.println("<i class='bi bi-calendar-x display-4 text-muted mb-3'></i>");
            out.println("<h4 class='fw-medium'>No tienes reservas</h4>");
            out.println("<p class='text-muted mb-4'>Cuando hagas una reserva, aparecerá aquí</p>");
            out.println("<a href='catalogo' class='btn btn-primary'>Ver catálogo</a>");
            out.println("</div>");
            out.println("</div>");
        } else {
            for (ReservaCompleta reserva : todasLasReservas) {
                mostrarReserva(out, reserva, request);
            }
        }
        
        out.println("</div>");
        out.println("</div>");
        out.println("</section>");
        
        // Scripts
        out.println("<script src='https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/js/bootstrap.bundle.min.js'></script>");
        out.println("<script src='https://unpkg.com/aos@next/dist/aos.js'></script>");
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
        int porcentajePagado = reserva.getPorcentajePagado();
        
        String badgeClass = "badge-active";
        if ("CANCELADO".equalsIgnoreCase(reserva.estadoReserva)) {
            badgeClass = "badge-cancelled";
        } else if ("PENDIENTE".equalsIgnoreCase(reserva.estadoReserva)) {
            badgeClass = "badge-pending";
        }
        
        out.println("<div class='card reservation-card mb-4'>");
        out.println("<div class='card-body'>");
        
        // Encabezado de la reserva
        out.println("<div class='d-flex justify-content-between align-items-start mb-3'>");
        out.println("<div>");
        out.println("<h5 class='card-title fw-medium mb-1'>" + (reserva.nombreEvento != null ? reserva.nombreEvento : "Sin nombre") + "</h5>");
        out.println("<p class='text-muted small mb-0'>" + (reserva.tipoEvento != null ? reserva.tipoEvento : "") + "</p>");
        out.println("</div>");
        out.println("<span class='badge badge-status " + badgeClass + "'>" + reserva.estadoReserva.toUpperCase() + "</span>");
        out.println("</div>");
        
        // Fechas y dirección
        out.println("<div class='mb-3'>");
        out.println("<div class='d-flex align-items-center mb-2'>");
        out.println("<i class='bi bi-calendar-event me-2 text-muted'></i>");
        out.println("<span>" + formatoFecha.format(reserva.fechaInicio) + " - " + formatoFecha.format(reserva.fechaFin) + "</span>");
        out.println("</div>");
        out.println("<div class='d-flex align-items-center'>");
        out.println("<i class='bi bi-geo-alt me-2 text-muted'></i>");
        out.println("<span>" + (reserva.direccion != null ? reserva.direccion : "No especificada") + "</span>");
        out.println("</div>");
        out.println("</div>");
        
        // Productos reservados
        out.println("<h6 class='fw-medium mb-3'>Productos reservados</h6>");
        out.println("<div class='row g-2 mb-4'>");
        for (DetalleReserva detalle : reserva.detalles) {
            out.println("<div class='col-md-6'>");
            out.println("<div class='d-flex align-items-center p-2 bg-light rounded'>");
            out.println("<img src='" + request.getContextPath() + "/mostrar-imagen?id=" + detalle.idMobiliario + "' alt='" + detalle.nombreMobiliario + "' class='product-img me-3'>");
            out.println("<div>");
            out.println("<h6 class='mb-1 fw-medium'>" + detalle.nombreMobiliario + "</h6>");
            out.println("<small class='text-muted d-block'>" + detalle.cantidad + " × $" + detalle.precio + "/día</small>");
            out.println("<small class='text-muted'>" + detalle.categoria + "</small>");
            out.println("</div>");
            out.println("</div>");
            out.println("</div>");
        }
        out.println("</div>");
        
        // Resumen de pagos
        out.println("<h6 class='fw-medium mb-2'>Resumen de pagos</h6>");
        out.println("<div class='d-flex justify-content-between mb-1'>");
        out.println("<span>Total reserva:</span>");
        out.println("<span class='fw-medium'>$" + reserva.totalReserva + "</span>");
        out.println("</div>");
        out.println("<div class='d-flex justify-content-between mb-2'>");
        out.println("<span>Total pagado:</span>");
        out.println("<span class='fw-medium'>$" + reserva.totalPagado + "</span>");
        out.println("</div>");
        out.println("<div class='progress mb-4'>");
        out.println("<div class='progress-bar' role='progressbar' style='width: " + porcentajePagado + "%' aria-valuenow='" + porcentajePagado + "' aria-valuemin='0' aria-valuemax='100'></div>");
        out.println("</div>");
        
        // Botones de acción
        out.println("<div class='d-flex flex-wrap gap-2'>");
        
        if (porcentajePagado < 100 && !"CANCELADO".equalsIgnoreCase(reserva.estadoReserva)) {
            out.println("<form method='post' action='" + request.getContextPath() + "/mis-reservas'>");
            out.println("<input type='hidden' name='action' value='completarPago'>");
            out.println("<input type='hidden' name='idReserva' value='" + reserva.idReserva + "'>");
            out.println("<button type='submit' class='btn btn-primary'>Completar Pago</button>");
            out.println("</form>");
        }
        
        if (!"CANCELADO".equalsIgnoreCase(reserva.estadoReserva)) {
            out.println("<form method='post' action='" + request.getContextPath() + "/mis-reservas'>");
            out.println("<input type='hidden' name='action' value='modificarReserva'>");
            out.println("<input type='hidden' name='idReserva' value='" + reserva.idReserva + "'>");
            out.println("<button type='submit' class='btn btn-outline-primary'>Modificar</button>");
            out.println("</form>");
            
            out.println("<form method='post' action='" + request.getContextPath() + "/mis-reservas' onsubmit='return confirmarCancelacion()'>");
            out.println("<input type='hidden' name='action' value='cancelarReserva'>");
            out.println("<input type='hidden' name='idReserva' value='" + reserva.idReserva + "'>");
            out.println("<button type='submit' class='btn btn-outline-danger'>Cancelar</button>");
            out.println("</form>");
        }
        
        out.println("</div>");
        
        out.println("</div>");
        out.println("</div>");
    }
}