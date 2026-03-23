package Controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import interfaces.IReserva;
import interfaces.ITipoevento;
import interfaces.INotificacion;
import logica.Tipoevento;
import logica.Mobiliario;

import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.List;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.sql.DataSource;
import logica.Notificacion;
import logica.Reserva;
import com.mongodb.MongoClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import org.bson.Document;

@WebServlet(name = "ConfirmarReservaServlet", urlPatterns = {"/confirmar-reserva"})
public class ConfirmarReservaServlet extends HttpServlet {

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

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        String action = request.getParameter("action");
        
        if ("actualizar".equals(action)) {
            HttpSession session = request.getSession(false);
            if (session == null || session.getAttribute("cedulaUsuario") == null) {
                response.sendRedirect(request.getContextPath() + "/Login.html");
                return;
            }
            actualizarCantidad(request, response, session);
        } else {
            mostrarPaginaConfirmacion(request, response);
        }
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

        if ("eliminar".equals(action)) {
            eliminarProducto(request, response, session);
        } else if ("confirmar".equals(action)) {
            confirmarReserva(request, response, session);
        } else {
            response.sendRedirect(request.getContextPath() + "/confirmar-reserva");
        }
    }

    private void mostrarPaginaConfirmacion(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("cedulaUsuario") == null) {
            response.sendRedirect(request.getContextPath() + "/Login.html");
            return;
        }

        response.setContentType("text/html;charset=UTF-8");
        PrintWriter out = response.getWriter();

        String nombreUsuario = (String) session.getAttribute("nombreUsuario");
        List<Mobiliario> carrito = (List<Mobiliario>) session.getAttribute("carrito");
        String mensajeExito = (String) session.getAttribute("mensajeExito");
        String mensajeError = (String) session.getAttribute("mensajeError");
        
        if (mensajeExito != null) {
            session.removeAttribute("mensajeExito");
        }
        if (mensajeError != null) {
            session.removeAttribute("mensajeError");
        }

        // Obtener imagen de perfil desde MongoDB
        Integer cedulaUsuario = (Integer) session.getAttribute("cedulaUsuario");
        String imagenPerfilUrl = obtenerImagenPerfilDeMongoDB(cedulaUsuario);
        if (imagenPerfilUrl == null) {
            imagenPerfilUrl = "https://cdn-icons-png.flaticon.com/512/149/149071.png";
        }

        ITipoevento daoTipoEvento = new Tipoevento();
        List<Tipoevento> tiposEvento = daoTipoEvento.obtenerTiposEventoActivos();
        
        // Obtener fechas de reserva de la sesión (formato yyyy-MM-dd)
        String fechaInicio = (String) session.getAttribute("fechaInicio");
        String fechaFin = (String) session.getAttribute("fechaFin");
        
        // Calcular días de reserva (mismo método que en CatalogoServlet)
        long diasReserva = 1;
        try {
            LocalDate inicio = LocalDate.parse(fechaInicio);
            LocalDate fin = LocalDate.parse(fechaFin);
            diasReserva = ChronoUnit.DAYS.between(inicio, fin);
            diasReserva = diasReserva < 1 ? 1 : diasReserva;
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        double total = calcularTotalCarrito(carrito, diasReserva);

        out.println("<!DOCTYPE html>");
        out.println("<html lang='es' data-bs-theme='light'>");
        out.println("<head>");
        out.println("<meta charset='UTF-8'>");
        out.println("<meta name='viewport' content='width=device-width, initial-scale=1.0'>");
        out.println("<title>Confirmar Reserva | Camaleon Reserva</title>");
        
        // CDNs y estilos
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
        out.println(".reservation-container {");
        out.println("  background: white;");
        out.println("  border-radius: var(--border-radius);");
        out.println("  box-shadow: var(--box-shadow);");
        out.println("  padding: 2rem;");
        out.println("  margin-bottom: 2rem;");
        out.println("}");
        out.println(".product-card {");
        out.println("  transition: all 0.3s ease;");
        out.println("  border: none;");
        out.println("  border-radius: var(--border-radius);");
        out.println("  box-shadow: var(--box-shadow);");
        out.println("  margin-bottom: 1.5rem;");
        out.println("  overflow: hidden;");
        out.println("}");
        out.println(".product-card:hover {");
        out.println("  transform: translateY(-5px);");
        out.println("  box-shadow: 0 12px 28px rgba(0,0,0,0.12);");
        out.println("}");
        out.println(".product-img {");
        out.println("  height: 120px;");
        out.println("  object-fit: cover;");
        out.println("  transition: transform 0.3s ease;");
        out.println("}");
        out.println(".badge-category {");
        out.println("  background: var(--primary-light);");
        out.println("  color: var(--primary);");
        out.println("  font-weight: 500;");
        out.println("  font-size: 0.75rem;");
        out.println("  text-transform: uppercase;");
        out.println("  letter-spacing: 0.5px;");
        out.println("}");
        out.println(".price-tag {");
        out.println("  font-weight: 600;");
        out.println("  color: var(--primary);");
        out.println("  font-size: 1.1rem;");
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
        out.println(".btn-outline-danger {");
        out.println("  color: #dc3545;");
        out.println("  border-color: #dc3545;");
        out.println("}");
        out.println(".btn-outline-danger:hover {");
        out.println("  background-color: #dc3545;");
        out.println("  color: white;");
        out.println("}");
        out.println(".btn-add-more {");
        out.println("  position: fixed;");
        out.println("  bottom: 20px;");
        out.println("  right: 20px;");
        out.println("  z-index: 1000;");
        out.println("  background-color: var(--primary);");
        out.println("  color: white;");
        out.println("  border: none;");
        out.println("  border-radius: 50%;");
        out.println("  width: 50px;");
        out.println("  height: 50px;");
        out.println("  font-size: 24px;");
        out.println("  font-weight: bold;");
        out.println("  box-shadow: var(--box-shadow);");
        out.println("  transition: all 0.3s ease;");
        out.println("  display: flex;");
        out.println("  align-items: center;");
        out.println("  justify-content: center;");
        out.println("  text-decoration: none;");
        out.println("}");
        out.println(".btn-add-more:hover {");
        out.println("  background-color: var(--primary-hover);");
        out.println("  color: white;");
        out.println("  transform: scale(1.1);");
        out.println("}");
        out.println(".toast-cart {");
        out.println("  border-radius: var(--border-radius);");
        out.println("  box-shadow: var(--box-shadow);");
        out.println("  border: none;");
        out.println("}");
        out.println(".toast-header-cart {");
        out.println("  background: var(--primary);");
        out.println("  color: white;");
        out.println("  border-radius: var(--border-radius) var(--border-radius) 0 0 !important;");
        out.println("}");
        out.println(".summary-card {");
        out.println("  background-color: #f8f9fa;");
        out.println("  border-radius: var(--border-radius);");
        out.println("  padding: 1.5rem;");
        out.println("}");
        out.println(".image-modal {");
        out.println("  display: none;");
        out.println("  position: fixed;");
        out.println("  z-index: 1050;");
        out.println("  left: 0;");
        out.println("  top: 0;");
        out.println("  width: 100%;");
        out.println("  height: 100%;");
        out.println("  background-color: rgba(0,0,0,0.9);");
        out.println("  overflow: auto;");
        out.println("}");
        out.println(".modal-content {");
        out.println("  display: block;");
        out.println("  margin: auto;");
        out.println("  max-width: 90%;");
        out.println("  max-height: 90%;");
        out.println("  position: absolute;");
        out.println("  top: 50%;");
        out.println("  left: 50%;");
        out.println("  transform: translate(-50%, -50%);");
        out.println("}");
        out.println(".close {");
        out.println("  position: absolute;");
        out.println("  top: 20px;");
        out.println("  right: 35px;");
        out.println("  color: #f1f1f1;");
        out.println("  font-size: 40px;");
        out.println("  font-weight: bold;");
        out.println("  cursor: pointer;");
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
        out.println("<a href='mis-reservas' class='mx-2 text-secondary'><i class='bi bi-calendar-check fs-5'></i></a>");
        out.println("<a href='perfil' class='mx-2'><img src='"+imagenPerfilUrl+"' class='rounded-circle' width='40' height='40' onerror=\"this.src='https://cdn-icons-png.flaticon.com/512/149/149071.png'\"></a>");
        out.println("<span class='ms-2 d-none d-md-inline fw-medium'>"+nombreUsuario+"</span>");
        out.println("</div>");
        out.println("</div>");
        out.println("</nav>");
        
        // Contenido principal
        out.println("<section class='container my-4'>");
        
        // Botón flotante para agregar más productos
        out.println("<a href='"+request.getContextPath()+"/catalogo' class='btn-add-more' title='Agregar más productos'>");
        out.println("<i class='bi bi-plus'></i>");
        out.println("</a>");
        
        // Mensajes de éxito/error
        if (mensajeExito != null) {
            out.println("<div class='toast show toast-cart' role='alert' aria-live='assertive' aria-atomic='true'>");
            out.println("<div class='toast-header toast-header-cart'>");
            out.println("<strong class='me-auto'>Éxito</strong>");
            out.println("<button type='button' class='btn-close btn-close-white' data-bs-dismiss='toast' aria-label='Close'></button>");
            out.println("</div>");
            out.println("<div class='toast-body bg-white'>");
            out.println(mensajeExito);
            out.println("</div>");
            out.println("</div>");
        }

        if (mensajeError != null) {
            out.println("<div class='toast show toast-cart' role='alert' aria-live='assertive' aria-atomic='true'>");
            out.println("<div class='toast-header bg-danger text-white'>");
            out.println("<strong class='me-auto'>Error</strong>");
            out.println("<button type='button' class='btn-close btn-close-white' data-bs-dismiss='toast' aria-label='Close'></button>");
            out.println("</div>");
            out.println("<div class='toast-body bg-white'>");
            out.println(mensajeError);
            out.println("</div>");
            out.println("</div>");
        }
        
        out.println("<div class='reservation-container' data-aos='fade-up'>");
        out.println("<h2 class='mb-4 fw-bold'><i class='bi bi-cart-check me-2'></i>Confirmar tu reserva</h2>");
        
        // Mostrar fechas de reserva
        out.println("<div class='alert alert-info mb-4'>");
        out.println("<h5 class='alert-heading'><i class='bi bi-calendar-range me-2'></i>Fechas de reserva</h5>");
        out.println("<div class='d-flex justify-content-between'>");
        out.println("<div>");
        out.println("<strong>Inicio:</strong> " + fechaInicio);
        out.println("</div>");
        out.println("<div>");
        out.println("<strong>Fin:</strong> " + fechaFin);
        out.println("</div>");
        out.println("<div>");
        out.println("<strong>Duración:</strong> " + diasReserva + (diasReserva > 1 ? " días" : " día"));
        out.println("</div>");
        out.println("</div>");
        out.println("<a href='"+request.getContextPath()+"/catalogo' class='btn btn-sm btn-outline-primary mt-2'>Cambiar fechas</a>");
        out.println("</div>");
        
        // Sección de productos
        out.println("<div class='mb-4'>");
        out.println("<h4 class='mb-3'><i class='bi bi-box-seam me-2'></i>Productos seleccionados</h4>");
        
        if (carrito == null || carrito.isEmpty()) {
            out.println("<div class='alert alert-warning'>No hay productos en tu reserva</div>");
        } else {
            out.println("<div class='row row-cols-1 row-cols-md-2 row-cols-lg-3 g-4'>");
            
            try (Connection con = dataSource.getConnection()) {
                for (Mobiliario item : carrito) {
                    // Obtener cantidad disponible actual
                    String sql = "SELECT cantidadmobiliario FROM mobiliario WHERE pkidmobiliario = ? AND estadomobiliario = 'disponible'";
                    try (PreparedStatement ps = con.prepareStatement(sql)) {
                        ps.setInt(1, item.pkidMobiliario);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next()) {
                                int cantidadDisponible = rs.getInt("cantidadmobiliario");
                                
                                out.println("<div class='col'>");
                                out.println("<div class='card product-card h-100'>");
                                out.println("<div class='card-body'>");
                                out.println("<div class='d-flex justify-content-between mb-2'>");
                                out.println("<span class='badge badge-category'>"+item.fkidCategoria+"</span>");
                                out.println("<span class='price-tag'>$"+item.precioMobiliario*diasReserva+"</span>");
                                out.println("</div>");
                                out.println("<img src='"+request.getContextPath()+"/mostrar-imagen?id="+item.pkidMobiliario+"' class='product-img mb-3 w-100 rounded' alt='"+item.nombreMobiliario+"' onclick='openImageModal(this.src)'>");
                                out.println("<h5 class='card-title'>"+item.nombreMobiliario+"</h5>");
                                out.println("<p class='card-text text-muted small'>"+item.descripcionMobiliario+"</p>");
                                out.println("<div class='d-flex align-items-center justify-content-between mb-3'>");
                                out.println("<div>");
                                out.println("<label class='form-label small fw-medium'>Cantidad</label>");
                                out.println("<input type='number' class='form-control form-control-sm' value='"+item.cantidadMobiliario+"' min='1' max='"+cantidadDisponible+"' id='cantidad-"+item.pkidMobiliario+"' style='width: 80px;' onchange='validarCantidad("+item.pkidMobiliario+", "+cantidadDisponible+")'>");
                                out.println("</div>");
                                out.println("<button class='btn btn-primary btn-sm' onclick='actualizarCantidad("+item.pkidMobiliario+", "+cantidadDisponible+")'>Actualizar</button>");
                                out.println("</div>");
                                out.println("<form method='POST' action='"+request.getContextPath()+"/confirmar-reserva' class='w-100'>");
                                out.println("<input type='hidden' name='action' value='eliminar'>");
                                out.println("<input type='hidden' name='idProducto' value='"+item.pkidMobiliario+"'>");
                                out.println("<button type='submit' class='btn btn-outline-danger btn-sm w-100'>");
                                out.println("<i class='bi bi-trash me-1'></i>Eliminar");
                                out.println("</button>");
                                out.println("</form>");
                                out.println("</div>");
                                out.println("<div class='card-footer bg-white border-0'>");
                                out.println("<small class='text-muted'>Subtotal: $"+(item.precioMobiliario * item.cantidadMobiliario * diasReserva)+"</small>");
                                out.println("</div>");
                                out.println("</div>");
                                out.println("</div>");
                            }
                        }
                    }
                }
            } catch (SQLException e) {
                System.err.println("Error al obtener cantidad disponible: " + e.getMessage());
                out.println("<div class='alert alert-danger'>Error al cargar información de disponibilidad</div>");
            }
            
            out.println("</div>"); // Cierre del row
        }
        out.println("</div>");
        
        // Sección de información del evento
        out.println("<div class='mb-4'>");
        out.println("<h4 class='mb-3'><i class='bi bi-calendar-event me-2'></i>Información del evento</h4>");
        out.println("<form method='POST' action='"+request.getContextPath()+"/confirmar-reserva'>");
        out.println("<input type='hidden' name='action' value='confirmar'>");
        
        out.println("<div class='mb-3'>");
        out.println("<label for='direccion' class='form-label'>Dirección del evento</label>");
        out.println("<input type='text' class='form-control' id='direccion' name='direccion' placeholder='Ingrese la dirección del evento' required>");
        out.println("</div>");
        
        out.println("<div class='mb-3'>");
        out.println("<label for='tipo-evento' class='form-label'>Tipo de evento</label>");
        out.println("<select class='form-select' id='tipo-evento' name='tipoEvento' required>");
        out.println("<option value='' selected disabled>Seleccione un tipo de evento</option>");
        for (Tipoevento tipo : tiposEvento) {
            out.println("<option value='"+tipo.pkidtipoevento+"'>"+tipo.nombretipoevento+"</option>");
        }
        out.println("</select>");
        out.println("</div>");
        
        out.println("<div class='mb-3'>");
        out.println("<label for='nombre-evento' class='form-label'>Nombre del evento</label>");
        out.println("<input type='text' class='form-control' id='nombre-evento' name='nombreEvento' placeholder='Ingrese el nombre del evento' required>");
        out.println("</div>");
        
        out.println("<div class='mb-4'>");
        out.println("<label for='descripcion-evento' class='form-label'>Descripción (opcional)</label>");
        out.println("<textarea class='form-control' id='descripcion-evento' name='descripcionEvento' rows='3' placeholder='Describa el evento'></textarea>");
        out.println("</div>");
        
        // Resumen de costos
        out.println("<div class='summary-card mb-4'>");
        out.println("<h5 class='mb-3'><i class='bi bi-receipt me-2'></i>Resumen de costos</h5>");
        
        if (carrito != null && !carrito.isEmpty()) {
            // Mostrar información de días de reserva
            out.println("<div class='d-flex justify-content-between mb-2'>");
            out.println("<span>Duración de la reserva:</span>");
            out.println("<span>"+diasReserva+" día"+(diasReserva > 1 ? "s" : "")+"</span>");
            out.println("</div>");
            
            for (Mobiliario item : carrito) {
                out.println("<div class='d-flex justify-content-between mb-2'>");
                out.println("<span>"+item.nombreMobiliario+" (x"+item.cantidadMobiliario+")</span>");
                out.println("<span>$"+item.precioMobiliario+" x "+item.cantidadMobiliario+" x "+diasReserva+" día"+(diasReserva > 1 ? "s" : "")+"</span>");
                out.println("</div>");
            }
            out.println("<hr>");
            out.println("<div class='d-flex justify-content-between fw-bold'>");
            out.println("<span>TOTAL:</span>");
            out.println("<span class='price-tag'>$"+total+"</span>");
            out.println("</div>");
        } else {
            out.println("<p class='text-muted'>No hay productos en tu reserva</p>");
        }
        out.println("</div>");
        
        // Botones de acción
        out.println("<div class='d-flex justify-content-between'>");
        out.println("<a href='"+request.getContextPath()+"/catalogo' class='btn btn-secondary'>");
        out.println("<i class='bi bi-arrow-left me-1'></i> Seguir reservando");
        out.println("</a>");
        out.println("<button type='submit' class='btn btn-primary'>");
        out.println("Confirmar reserva <i class='bi bi-arrow-right ms-1'></i>");
        out.println("</button>");
        out.println("</div>");
        
        out.println("</form>");
        out.println("</div>");
        
        out.println("</div>"); // Cierre del reservation-container
        out.println("</section>");
        
        // Modal para imagen ampliada
        out.println("<div id='imageModal' class='image-modal'>");
        out.println("<span class='close' onclick='closeImageModal()'>&times;</span>");
        out.println("<img class='modal-content' id='modalImage'>");
        out.println("</div>");
        
        // Scripts
        out.println("<script src='https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/js/bootstrap.bundle.min.js'></script>");
        out.println("<script src='https://unpkg.com/aos@next/dist/aos.js'></script>");
        out.println("<script>");
        out.println("AOS.init({ duration: 800, once: true });");
        
        out.println("function validarCantidad(id, max) {");
        out.println("  var input = document.getElementById('cantidad-' + id);");
        out.println("  var valor = parseInt(input.value);");
        out.println("  if (isNaN(valor)) {");
        out.println("    input.value = 1;");
        out.println("    return false;");
        out.println("  }");
        out.println("  if (valor < 1) {");
        out.println("    input.value = 1;");
        out.println("    return false;");
        out.println("  }");
        out.println("  if (valor > max) {");
        out.println("    input.value = max;");
        out.println("    alert('No puede reservar más de ' + max + ' unidades');");
        out.println("    return false;");
        out.println("  }");
        out.println("  return true;");
        out.println("}");
        out.println("");
        out.println("function actualizarCantidad(id, max) {");
        out.println("  var input = document.getElementById('cantidad-' + id);");
        out.println("  var cantidad = parseInt(input.value);");
        out.println("  ");
        out.println("  if (!validarCantidad(id, max)) {");
        out.println("    input.focus();");
        out.println("    return;");
        out.println("  }");
        out.println("  ");
        out.println("  window.location.href = '"+request.getContextPath()+"/confirmar-reserva?action=actualizar&id=' + id + '&cantidad=' + cantidad;");
        out.println("}");
        out.println("");
        out.println("// Permitir actualizar con Enter");
        out.println("document.addEventListener('DOMContentLoaded', function() {");
        out.println("  var inputs = document.querySelectorAll('input[type=\"number\"]');");
        out.println("  inputs.forEach(function(input) {");
        out.println("    input.addEventListener('keypress', function(e) {");
        out.println("      if (e.key === 'Enter') {");
        out.println("        e.preventDefault();");
        out.println("        var id = this.id.replace('cantidad-', '');");
        out.println("        var max = parseInt(this.getAttribute('max'));");
        out.println("        actualizarCantidad(id, max);");
        out.println("      }");
        out.println("    });");
        out.println("  });");
        out.println("});");
        
        // Funciones para el modal de imagen ampliada
        out.println("function openImageModal(imgSrc) {");
        out.println("    const modal = document.getElementById('imageModal');");
        out.println("    const modalImg = document.getElementById('modalImage');");
        out.println("    modal.style.display = 'block';");
        out.println("    modalImg.src = imgSrc;");
        out.println("}");
        out.println("function closeImageModal() {");
        out.println("    document.getElementById('imageModal').style.display = 'none';");
        out.println("}");
        out.println("// Cerrar al hacer click fuera de la imagen");
        out.println("window.onclick = function(event) {");
        out.println("    const modal = document.getElementById('imageModal');");
        out.println("    if (event.target == modal) {");
        out.println("        closeImageModal();");
        out.println("    }");
        out.println("};");
        
        out.println("// Ocultar mensajes después de 5 segundos");
        out.println("setTimeout(function() {");
        out.println("  var toast = document.querySelector('.toast');");
        out.println("  if (toast) {");
        out.println("    var bsToast = new bootstrap.Toast(toast);");
        out.println("    bsToast.hide();");
        out.println("  }");
        out.println("}, 5000);");
        out.println("</script>");
        
        out.println("</body>");
        out.println("</html>");
    }

    private void eliminarProducto(HttpServletRequest request, HttpServletResponse response, HttpSession session) 
            throws IOException {
        List<Mobiliario> carrito = (List<Mobiliario>) session.getAttribute("carrito");
        int idProducto = Integer.parseInt(request.getParameter("idProducto"));

        if (carrito != null) {
            String nombreProducto = "";
            for (Mobiliario item : carrito) {
                if (item.pkidMobiliario == idProducto) {
                    nombreProducto = item.nombreMobiliario;
                    break;
                }
            }
            
            carrito.removeIf(item -> item.pkidMobiliario == idProducto);
            session.setAttribute("carrito", carrito);
            
            session.setAttribute("mensajeExito", "Se ha eliminado \"" + nombreProducto + "\" del carrito");
            
            try {
                Integer cedulaUsuario = (Integer) session.getAttribute("cedulaUsuario");
                if (cedulaUsuario != null) {
                    INotificacion eNotificacion = new Notificacion();
                    Connection con = dataSource.getConnection();
                    String mensaje = "Producto eliminado: " + nombreProducto;
                    eNotificacion.registrarNotificacion(con, cedulaUsuario, mensaje, "ENVIADA");
                    con.close();
                }
            } catch (Exception e) {
                System.err.println("Error al registrar notificación de eliminación: " + e.getMessage());
            }
        }

        response.sendRedirect(request.getContextPath() + "/confirmar-reserva");
    }

    private void actualizarCantidad(HttpServletRequest request, HttpServletResponse response, HttpSession session) 
            throws IOException {
        try {
            List<Mobiliario> carrito = (List<Mobiliario>) session.getAttribute("carrito");
            String idParam = request.getParameter("id");
            String cantidadParam = request.getParameter("cantidad");
            
            if (idParam == null || cantidadParam == null) {
                session.setAttribute("mensajeError", "Error: Parámetros inválidos");
                response.sendRedirect(request.getContextPath() + "/confirmar-reserva");
                return;
            }
            
            int idProducto = Integer.parseInt(idParam);
            int cantidadDeseada = Integer.parseInt(cantidadParam);
            
            if (cantidadDeseada < 1) {
                session.setAttribute("mensajeError", "Error: La cantidad debe ser mayor a 0");
                response.sendRedirect(request.getContextPath() + "/confirmar-reserva");
                return;
            }

            // Verificar disponibilidad en la base de datos
            try (Connection con = dataSource.getConnection()) {
                String sql = "SELECT cantidadmobiliario FROM mobiliario WHERE pkidmobiliario = ? AND estadomobiliario = 'disponible'";
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setInt(1, idProducto);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            int cantidadDisponible = rs.getInt("cantidadmobiliario");
                            
                            // Verificar si hay suficiente stock
                            if (cantidadDeseada > cantidadDisponible) {
                                session.setAttribute("mensajeError", "Error: Solo hay " + cantidadDisponible + " unidades disponibles");
                                response.sendRedirect(request.getContextPath() + "/confirmar-reserva");
                                return;
                            }
                        } else {
                            session.setAttribute("mensajeError", "Error: Producto no disponible");
                            response.sendRedirect(request.getContextPath() + "/confirmar-reserva");
                            return;
                        }
                    }
                }
            }

            if (carrito != null) {
                boolean encontrado = false;
                for (Mobiliario item : carrito) {
                    if (item.pkidMobiliario == idProducto) {
                        item.cantidadMobiliario = cantidadDeseada;
                        session.setAttribute("mensajeExito", "Cantidad actualizada: " + item.nombreMobiliario + " x" + cantidadDeseada);
                        encontrado = true;
                        
                        try {
                            Integer cedulaUsuario = (Integer) session.getAttribute("cedulaUsuario");
                            if (cedulaUsuario != null) {
                                INotificacion eNotificacion = new Notificacion();
                                Connection con = dataSource.getConnection();
                                String mensaje = "Cantidad actualizada: " + item.nombreMobiliario + " x" + cantidadDeseada;
                                eNotificacion.registrarNotificacion(con, cedulaUsuario, mensaje, "ENVIADA");
                                con.close();
                            }
                        } catch (Exception e) {
                            System.err.println("Error al registrar notificación de actualización: " + e.getMessage());
                        }
                        
                        break;
                    }
                }
                
                if (!encontrado) {
                    session.setAttribute("mensajeError", "Error: Producto no encontrado en el carrito");
                }
                
                session.setAttribute("carrito", carrito);
            } else {
                session.setAttribute("mensajeError", "Error: Carrito vacío");
            }
            
        } catch (NumberFormatException e) {
            session.setAttribute("mensajeError", "Error: Valores numéricos inválidos");
        } catch (SQLException e) {
            session.setAttribute("mensajeError", "Error al verificar disponibilidad: " + e.getMessage());
            System.err.println("Error en actualizarCantidad: " + e.getMessage());
        } catch (Exception e) {
            session.setAttribute("mensajeError", "Error al actualizar la cantidad");
            System.err.println("Error en actualizarCantidad: " + e.getMessage());
        }

        response.sendRedirect(request.getContextPath() + "/confirmar-reserva");
    }

   private void confirmarReserva(HttpServletRequest request, HttpServletResponse response, HttpSession session)
        throws ServletException, IOException {
    List<Mobiliario> carrito = (List<Mobiliario>) session.getAttribute("carrito");
    
    if (carrito == null || carrito.isEmpty()) {
        session.setAttribute("mensajeError", "Error: No hay productos en el carrito");
        response.sendRedirect(request.getContextPath() + "/confirmar-reserva");
        return;
    }

    // Obtener parámetros del formulario
    String direccion = request.getParameter("direccion");
    String tipoEvento = request.getParameter("tipoEvento");
    String nombreEvento = request.getParameter("nombreEvento");
    String descripcionEvento = request.getParameter("descripcionEvento");
    
    // Validar campos obligatorios
    if (direccion == null || direccion.trim().isEmpty() ||
        tipoEvento == null || tipoEvento.trim().isEmpty() ||
        nombreEvento == null || nombreEvento.trim().isEmpty()) {
        
        session.setAttribute("mensajeError", "Error: Todos los campos obligatorios deben ser completados");
        response.sendRedirect(request.getContextPath() + "/confirmar-reserva");
        return;
    }

    // Obtener fechas de la sesión
    String fechaInicio = (String) session.getAttribute("fechaInicio");
    String fechaFin = (String) session.getAttribute("fechaFin");
    
    if (fechaInicio == null || fechaFin == null) {
        session.setAttribute("mensajeError", "Error: Las fechas de reserva no están definidas");
        response.sendRedirect(request.getContextPath() + "/catalogo");
        return;
    }
    
    // Calcular días de reserva
    long diasReserva = 1;
    try {
        LocalDate inicio = LocalDate.parse(fechaInicio);
        LocalDate fin = LocalDate.parse(fechaFin);
        diasReserva = ChronoUnit.DAYS.between(inicio, fin);
        diasReserva = diasReserva < 1 ? 1 : diasReserva;
    } catch (Exception e) {
        e.printStackTrace();
    }
    
    // Guardar toda la información de la reserva en la sesión para procesar después del pago
    session.setAttribute("reservaPendiente", true);
    session.setAttribute("direccionEvento", direccion);
    session.setAttribute("tipoEvento", tipoEvento);
    session.setAttribute("nombreEvento", nombreEvento);
    session.setAttribute("descripcionEvento", descripcionEvento);
    session.setAttribute("fechaInicio", fechaInicio);
    session.setAttribute("fechaFin", fechaFin);
    session.setAttribute("carrito", carrito);
    
    // Calcular el total para mostrar en el pago
    double total = calcularTotalCarrito(carrito, diasReserva);
    session.setAttribute("totalReserva", total);
    
    // Redirigir al método de pago sin ID de reserva
    response.sendRedirect(request.getContextPath() + "/metodo-pago");
}

    private double calcularTotalCarrito(List<Mobiliario> carrito, long diasReserva) {
        if (carrito == null || carrito.isEmpty()) {
            return 0.0;
        }

        return carrito.stream()
                .mapToDouble(item -> item.precioMobiliario * item.cantidadMobiliario * diasReserva)
                .sum();
    }
}