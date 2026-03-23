package Controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import com.mongodb.MongoClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import org.bson.Document;
import interfaces.*;
import logica.*;
import persistencia.*;

@WebServlet(name = "CatalogoServlet", urlPatterns = {"/catalogo"})
public class CatalogoServlet extends HttpServlet {

    private class GrupoMobiliario {
        String nombreMobiliario;
        String descripcionMobiliario;
        int precioMobiliario;
        int fkidCategoria;
        List<VarianteColor> variantes;
        
        public GrupoMobiliario() {
            this.variantes = new ArrayList<>();
        }
    }
    
    private class VarianteColor {
        int pkidMobiliario;
        String color;
        int cantidadDisponible;
        String estadoMobiliario;
        
        public VarianteColor(int id, String color, int cantidad, String estado) {
            this.pkidMobiliario = id;
            this.color = color;
            this.cantidadDisponible = cantidad;
            this.estadoMobiliario = estado;
        }
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        HttpSession session = request.getSession();
        if (session.getAttribute("nombreUsuario") == null) {
            response.sendRedirect("login");
            return;
        }

        response.setContentType("text/html;charset=UTF-8");
        PrintWriter out = response.getWriter();
        LocalDate hoy = LocalDate.now();

        // Configurar fechas por defecto si no existen
        if (session.getAttribute("fechaInicio") == null) {
            session.setAttribute("fechaInicio", hoy.toString());
            session.setAttribute("fechaFin", hoy.plusDays(1).toString());
        }

        // Validar y corregir fechas si es necesario
        String fechaInicio = (String) session.getAttribute("fechaInicio");
        String fechaFin = (String) session.getAttribute("fechaFin");
        
        try {
            LocalDate inicio = LocalDate.parse(fechaInicio);
            LocalDate fin = LocalDate.parse(fechaFin);
            
            if (fin.isBefore(inicio)) {
                session.setAttribute("fechaFin", inicio.plusDays(1).toString());
                fechaFin = inicio.plusDays(1).toString();
            }
        } catch (Exception e) {
            session.setAttribute("fechaInicio", hoy.toString());
            session.setAttribute("fechaFin", hoy.plusDays(1).toString());
            fechaInicio = hoy.toString();
            fechaFin = hoy.plusDays(1).toString();
        }

        String filtro = request.getParameter("filtro");
        String busqueda = request.getParameter("busqueda");

        // Obtener datos del usuario
        String nombreUsuario = (String) session.getAttribute("nombreUsuario");
        Integer cedulaUsuario = (Integer) session.getAttribute("cedulaUsuario");
        String imagenPerfilUrl = obtenerImagenPerfilDeMongoDB(cedulaUsuario);
        if (imagenPerfilUrl == null) {
            imagenPerfilUrl = "https://cdn-icons-png.flaticon.com/512/149/149071.png";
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

        // Obtener y filtrar mobiliario
        IMobiliario daoMobiliario = new Mobiliario();
        List<Mobiliario> lista = daoMobiliario.obtenerTodosLosMobiliarios();
        lista.removeIf(m -> !daoMobiliario.estaDisponible(m.pkidMobiliario));

        if (busqueda != null && !busqueda.isEmpty()) {
            lista.removeIf(m -> !m.nombreMobiliario.toLowerCase().contains(busqueda.toLowerCase()));
        }

        if (filtro != null && !filtro.isEmpty()) {
            lista.removeIf(m -> !String.valueOf(m.fkidCategoria).equals(filtro));
        }

        // Obtener carrito
        List<Mobiliario> carrito = (List<Mobiliario>) session.getAttribute("carrito");
        if (carrito == null) {
            carrito = new ArrayList<>();
            session.setAttribute("carrito", carrito);
        }

        // Actualizar disponibilidad basada en el carrito
        actualizarDisponibilidadSegunCarrito(lista, carrito);

        // Agrupar por nombre de mobiliario
        Map<String, GrupoMobiliario> gruposMobiliario = agruparPorNombre(lista);

        // Obtener categorías
        ICategoria daoCategoria = new Categoria();
        List<Categoria> categorias = daoCategoria.obtenerTodasLasCategorias();
        Map<Integer, String> categoriasMap = new HashMap<>();
        for (Categoria categoria : categorias) {
            categoriasMap.put(categoria.pkidCategoria, categoria.nombreCategoria);
        }

        // Mostrar mensajes de error/éxito
        String error = (String) session.getAttribute("error");
        if (error != null) {
            out.println("<script>alert('" + error + "');</script>");
            session.removeAttribute("error");
        }

        // Generar HTML
        generarHTMLCompleto(request, response, out, nombreUsuario, imagenPerfilUrl, 
                          gruposMobiliario, categorias, categoriasMap, carrito, 
                          fechaInicio, fechaFin, diasReserva, hoy, busqueda, filtro);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession();

        // Manejar eliminación de items del carrito
        if ("eliminar".equals(request.getParameter("action"))) {
            eliminarDelCarrito(request, response);
            return;
        }

        // Manejar actualización de fechas
        if (request.getParameter("fechaInicio") != null && request.getParameter("fechaFin") != null) {
            try {
                LocalDate fechaInicio = LocalDate.parse(request.getParameter("fechaInicio"));
                LocalDate fechaFin = LocalDate.parse(request.getParameter("fechaFin"));
                
                if (fechaFin.isBefore(fechaInicio)) {
                    session.setAttribute("error", "La fecha de fin no puede ser anterior a la de inicio");
                } else {
                    session.setAttribute("fechaInicio", fechaInicio.toString());
                    session.setAttribute("fechaFin", fechaFin.toString());
                }
            } catch (Exception e) {
                session.setAttribute("error", "Formato de fecha inválido");
            }
            response.sendRedirect(request.getContextPath() + "/catalogo");
            return;
        }

        // Agregar items al carrito
        List<Mobiliario> carrito = (List<Mobiliario>) session.getAttribute("carrito");
        if (carrito == null) {
            carrito = new ArrayList<>();
            session.setAttribute("carrito", carrito);
        }

        try {
            int id = Integer.parseInt(request.getParameter("id"));
            String nombre = request.getParameter("nombre");
            int precio = Integer.parseInt(request.getParameter("precio"));
            int cantidad = Integer.parseInt(request.getParameter("cantidad"));
            String descripcion = request.getParameter("descripcion");
            int fkidCategoria = Integer.parseInt(request.getParameter("fkidCategoria"));

            // Verificar disponibilidad
            EMobiliario eMobiliario = new EMobiliario();
            Mobiliario mobiliario = eMobiliario.obtenerMobiliarioPorId(id);
            
            if (mobiliario == null || !"disponible".equalsIgnoreCase(mobiliario.estadoMobiliario)) {
                session.setAttribute("error", "Este artículo no está disponible.");
                response.sendRedirect(request.getContextPath() + "/catalogo");
                return;
            }

            // Calcular cantidad ya reservada en el carrito
            int cantidadEnCarrito = carrito.stream()
                .filter(item -> item.pkidMobiliario == id)
                .mapToInt(item -> item.cantidadMobiliario)
                .sum();

            // Verificar disponibilidad real
            if (mobiliario.cantidadMobiliario < (cantidadEnCarrito + cantidad)) {
                session.setAttribute("error", "No hay suficientes unidades disponibles. Solo quedan " + 
                    (mobiliario.cantidadMobiliario - cantidadEnCarrito) + " unidades.");
                response.sendRedirect(request.getContextPath() + "/catalogo");
                return;
            }

            // Buscar si ya existe en el carrito
            boolean encontrado = false;
            for (Mobiliario item : carrito) {
                if (item.pkidMobiliario == id) {
                    item.cantidadMobiliario += cantidad;
                    encontrado = true;
                    break;
                }
            }

            if (!encontrado) {
                Mobiliario nuevoItem = new Mobiliario();
                nuevoItem.pkidMobiliario = id;
                nuevoItem.nombreMobiliario = nombre;
                nuevoItem.precioMobiliario = precio;
                nuevoItem.cantidadMobiliario = cantidad;
                nuevoItem.descripcionMobiliario = descripcion;
                nuevoItem.fkidCategoria = fkidCategoria;
                nuevoItem.colorMobiliario = mobiliario.colorMobiliario;
                carrito.add(nuevoItem);
            }

        } catch (NumberFormatException e) {
            session.setAttribute("error", "Error en los datos del formulario.");
        }

        response.sendRedirect(request.getContextPath() + "/catalogo");
    }

    private void actualizarDisponibilidadSegunCarrito(List<Mobiliario> listaMobiliario, List<Mobiliario> carrito) {
        if (carrito == null || carrito.isEmpty()) {
            return;
        }

        // Crear un mapa de cantidades reservadas por ID de mobiliario
        Map<Integer, Integer> cantidadesReservadas = new HashMap<>();
        for (Mobiliario item : carrito) {
            cantidadesReservadas.merge(item.pkidMobiliario, item.cantidadMobiliario, Integer::sum);
        }

        // Actualizar la disponibilidad en la lista de mobiliario
        for (Mobiliario mobiliario : listaMobiliario) {
            if (cantidadesReservadas.containsKey(mobiliario.pkidMobiliario)) {
                int reservado = cantidadesReservadas.get(mobiliario.pkidMobiliario);
                mobiliario.cantidadMobiliario -= reservado;
                if (mobiliario.cantidadMobiliario < 0) {
                    mobiliario.cantidadMobiliario = 0;
                }
            }
        }
    }

    private void eliminarDelCarrito(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession();
        List<Mobiliario> carrito = (List<Mobiliario>) session.getAttribute("carrito");

        try {
            int idProducto = Integer.parseInt(request.getParameter("idProducto"));
            if (carrito != null) {
                carrito.removeIf(item -> item.pkidMobiliario == idProducto);
            }
        } catch (NumberFormatException e) {
            session.setAttribute("error", "Error al eliminar el producto del carrito");
        }

        response.sendRedirect(request.getContextPath() + "/catalogo");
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

    private Map<String, GrupoMobiliario> agruparPorNombre(List<Mobiliario> lista) {
        Map<String, GrupoMobiliario> grupos = new HashMap<>();
        EMobiliario eMobiliario = new EMobiliario();
        
        for (Mobiliario m : lista) {
            if (m == null || m.nombreMobiliario == null) continue;
            
            String clave = m.nombreMobiliario.trim();
            
            if (!grupos.containsKey(clave)) {
                GrupoMobiliario grupo = new GrupoMobiliario();
                grupo.nombreMobiliario = m.nombreMobiliario;
                grupo.descripcionMobiliario = m.descripcionMobiliario;
                grupo.precioMobiliario = m.precioMobiliario;
                grupo.fkidCategoria = m.fkidCategoria;
                grupos.put(clave, grupo);
            }
            
            VarianteColor variante = new VarianteColor(
                m.pkidMobiliario, 
                m.colorMobiliario != null ? m.colorMobiliario.trim() : "No especificado", 
                m.cantidadMobiliario, 
                m.estadoMobiliario
            );
            
            grupos.get(clave).variantes.add(variante);
        }
        
        return grupos;
    }

    private double calcularTotalCarrito(List<Mobiliario> carrito, long diasReserva) {
        if (carrito == null || carrito.isEmpty()) {
            return 0.0;
        }

        return carrito.stream()
                .mapToDouble(item -> item.precioMobiliario * item.cantidadMobiliario * diasReserva)
                .sum();
    }

    private void generarHTMLCompleto(HttpServletRequest request, HttpServletResponse response,
                                   PrintWriter out, String nombreUsuario, String imagenPerfilUrl,
                                   Map<String, GrupoMobiliario> gruposMobiliario,
                                   List<Categoria> categorias, Map<Integer, String> categoriasMap,
                                   List<Mobiliario> carrito, String fechaInicio, 
                                   String fechaFin, long diasReserva, LocalDate hoy,
                                   String busqueda, String filtro) throws IOException {
        
        out.println("<!DOCTYPE html>");
        out.println("<html lang='es' data-bs-theme='light'>");
        out.println("<head>");
        out.println("<meta charset='UTF-8'>");
        out.println("<meta name='viewport' content='width=device-width, initial-scale=1.0'>");
        out.println("<title>Catálogo de Mobiliario | Camaleon Reserva</title>");
        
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
        out.println(".hero-section {");
        out.println("  background: linear-gradient(135deg, rgba(21,181,176,0.9) 0%, rgba(16,158,153,0.9) 100%), url('https://images.unsplash.com/photo-1556740738-b6a63e27c4df') no-repeat center;");
        out.println("  background-size: cover;");
        out.println("  color: white;");
        out.println("  padding: 4rem 0;");
        out.println("  margin-bottom: 2rem;");
        out.println("  border-radius: 0 0 var(--border-radius) var(--border-radius);");
        out.println("}");
        out.println(".hero-title {");
        out.println("  font-weight: 700;");
        out.println("  font-size: 2.5rem;");
        out.println("  margin-bottom: 1rem;");
        out.println("}");
        out.println(".hero-subtitle {");
        out.println("  font-weight: 400;");
        out.println("  font-size: 1.1rem;");
        out.println("  opacity: 0.9;");
        out.println("}");
        out.println(".date-picker-card {");
        out.println("  background: rgba(255,255,255,0.95);");
        out.println("  border-radius: var(--border-radius);");
        out.println("  box-shadow: var(--box-shadow);");
        out.println("  padding: 1.5rem;");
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
        out.println("  transform: translateY(-8px);");
        out.println("  box-shadow: 0 12px 28px rgba(0,0,0,0.12);");
        out.println("}");
        out.println(".product-img {");
        out.println("  height: 200px;");
        out.println("  object-fit: cover;");
        out.println("  transition: transform 0.3s ease;");
        out.println("}");
        out.println(".product-card:hover .product-img {");
        out.println("  transform: scale(1.03);");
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
        out.println(".filter-card {");
        out.println("  border: none;");
        out.println("  border-radius: var(--border-radius);");
        out.println("  box-shadow: var(--box-shadow);");
        out.println("}");
        out.println(".filter-header {");
        out.println("  background: var(--primary);");
        out.println("  color: white;");
        out.println("  font-weight: 500;");
        out.println("  border-radius: var(--border-radius) var(--border-radius) 0 0 !important;");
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
        
        // Estilos para el modal de imagen ampliada
        out.println(".image-modal { ");
        out.println("    display: none;");
        out.println("    position: fixed;");
        out.println("    z-index: 1000;");
        out.println("    left: 0;");
        out.println("    top: 0;");
        out.println("    width: 100%;");
        out.println("    height: 100%;");
        out.println("    background-color: rgba(0,0,0,0.9);");
        out.println("    overflow: auto;");
        out.println("}");
        out.println(".modal-content {");
        out.println("    display: block;");
        out.println("    margin: auto;");
        out.println("    max-width: 90%;");
        out.println("    max-height: 90%;");
        out.println("    position: absolute;");
        out.println("    top: 50%;");
        out.println("    left: 50%;");
        out.println("    transform: translate(-50%, -50%);");
        out.println("}");
        out.println(".close {");
        out.println("    position: absolute;");
        out.println("    top: 20px;");
        out.println("    right: 35px;");
        out.println("    color: #f1f1f1;");
        out.println("    font-size: 40px;");
        out.println("    font-weight: bold;");
        out.println("    cursor: pointer;");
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
        
        // Sección hero con selector de fechas
        out.println("<section class='hero-section'>");
        out.println("<div class='container'>");
        out.println("<div class='row align-items-center'>");
        out.println("<div class='col-md-6 mb-4 mb-md-0'>");
        out.println("<h1 class='hero-title'>Mobiliario para tu evento</h1>");
        out.println("<p class='hero-subtitle'>Encuentra los mejores productos para hacer de tu evento algo memorable</p>");
        out.println("</div>");
        
        out.println("<div class='col-md-6'>");
        out.println("<div class='date-picker-card' data-aos='fade-up'>");
        out.println("<h5 class='mb-4 fw-medium text-dark'><i class='bi bi-calendar-range me-2'></i> Fechas de reserva</h5>");
        out.println("<form method='post' action='catalogo'>");
        out.println("<div class='row g-3'>");

        out.println("<div class='col-md-6'>");
        out.println("<label class='form-label fw-medium text-dark'>Fecha inicio</label>");
        out.println("<input type='date' class='form-control' name='fechaInicio' value='" + fechaInicio + "' min='" + hoy + "' required>");
        out.println("</div>");

        out.println("<div class='col-md-6'>");
        out.println("<label class='form-label fw-medium text-dark'>Fecha fin</label>");
        out.println("<input type='date' class='form-control' name='fechaFin' value='" + fechaFin + "' min='" + fechaInicio + "' required>");
        out.println("</div>");

        out.println("<div class='mt-3 d-flex justify-content-between align-items-center'>");
        out.println("<span class='badge bg-white text-primary fw-medium px-3 py-2'>");
        out.println("<i class='bi bi-clock-history me-1'></i>");
        out.println(diasReserva + (diasReserva > 1 ? " días" : " día"));
        out.println("</span>");
        out.println("<button type='submit' class='btn btn-primary btn-sm px-3 py-2'>Actualizar fechas</button>");
        out.println("</div>");
        out.println("</form>");
        out.println("</div>");
        out.println("</div>");
        out.println("</div>");
        out.println("</div>");
        out.println("</section>");
        
        // Contenido principal
        out.println("<section class='container mb-5'>");
        out.println("<div class='row'>");
        
        // Filtros
        out.println("<div class='col-lg-3 mb-4'>");
        out.println("<div class='card filter-card mb-4'>");
        out.println("<div class='card-header filter-header py-3'>Filtrar por</div>");
        out.println("<div class='card-body'>");
        out.println("<form method='get' action='catalogo'>");
        out.println("<div class='mb-3'>");
        out.println("<label class='form-label fw-medium'>Buscar</label>");
        out.println("<input type='text' name='busqueda' class='form-control' placeholder='Nombre del producto' value='" + (busqueda != null ? busqueda : "") + "'>");
        out.println("</div>");
        out.println("<div class='mb-3'>");
        out.println("<label class='form-label fw-medium'>Categorías</label>");
        out.println("<select name='filtro' class='form-select'>");
        out.println("<option value=''>Todas las categorías</option>");
        for (Categoria categoria : categorias) {
            out.println("<option value='"+categoria.pkidCategoria+"' " + 
                       (filtro != null && filtro.equals(String.valueOf(categoria.pkidCategoria)) ? "selected" : "") + ">" + 
                       categoria.nombreCategoria + "</option>");
        }
        out.println("</select>");
        out.println("</div>");
        out.println("<button type='submit' class='btn btn-primary w-100'>Aplicar filtros</button>");
        out.println("</form>");
        out.println("</div>");
        out.println("</div>");
        
        // Carrito resumen (versión sidebar)
        if (!carrito.isEmpty()) {
            out.println("<div class='card filter-card'>");
            out.println("<div class='card-header filter-header py-3'>Tu reserva</div>");
            out.println("<div class='card-body'>");
            
            // Lista de artículos con opción de eliminar
            out.println("<div class='mb-3' style='max-height: 300px; overflow-y: auto;'>");
            for (Mobiliario item : carrito) {
                out.println("<div class='d-flex align-items-center mb-2 p-2 bg-light rounded'>");
                out.println("<img src='mostrar-imagen?id="+item.pkidMobiliario+"' class='rounded me-2' width='40' height='40' onclick='openImageModal(this.src)'>");
                out.println("<div class='flex-grow-1'>");
                out.println("<div class='fw-medium'>"+item.nombreMobiliario+"</div>");
                out.println("<small class='text-muted'>"+item.cantidadMobiliario+" × $"+item.precioMobiliario*diasReserva+"</small>");
                out.println("</div>");
                out.println("<form method='POST' action='catalogo' class='ms-2'>");
                out.println("<input type='hidden' name='action' value='eliminar'>");
                out.println("<input type='hidden' name='idProducto' value='"+item.pkidMobiliario+"'>");
                out.println("<button type='submit' class='btn btn-sm btn-outline-danger'><i class='bi bi-trash'></i></button>");
                out.println("</form>");
                out.println("</div>");
            }
            out.println("</div>");
            
            out.println("<div class='d-flex justify-content-between mb-2'>");
            out.println("<span>Artículos:</span>");
            out.println("<strong>"+carrito.size()+"</strong>");
            out.println("</div>");
            out.println("<div class='d-flex justify-content-between mb-3'>");
            out.println("<span>Total ("+diasReserva+" días):</span>");
            out.println("<strong class='price-tag'>$"+calcularTotalCarrito(carrito, diasReserva)+"</strong>");
            out.println("</div>");
            out.println("<a href='confirmar-reserva' class='btn btn-primary w-100'>");
            out.println("Continuar <i class='bi bi-arrow-right ms-1'></i>");
            out.println("</a>");
            out.println("</div>");
            out.println("</div>");
        }
        out.println("</div>");
        
        // Productos
        out.println("<div class='col-lg-9'>");
        if (gruposMobiliario.isEmpty()) {
            out.println("<div class='card product-card'>");
            out.println("<div class='card-body text-center py-5'>");
            out.println("<i class='bi bi-search display-4 text-muted mb-3'></i>");
            out.println("<h5 class='fw-medium'>No se encontraron productos</h5>");
            out.println("<p class='text-muted'>Intenta con otros filtros de búsqueda</p>");
            out.println("</div>");
            out.println("</div>");
        } else {
            out.println("<div class='row'>");
            for (GrupoMobiliario grupo : gruposMobiliario.values()) {
                out.println("<div class='col-xl-4 col-md-6 mb-4'>");
                out.println("<div class='card product-card h-100' data-aos='fade-up'>");
                out.println("<img src='mostrar-imagen?id="+grupo.variantes.get(0).pkidMobiliario+"' class='card-img-top product-img' alt='"+grupo.nombreMobiliario+"' onclick='openImageModal(this.src)'>");
                out.println("<div class='card-body'>");
                out.println("<div class='d-flex justify-content-between mb-2'>");
                out.println("<span class='badge badge-category'>"+categoriasMap.get(grupo.fkidCategoria)+"</span>");
                out.println("<span class='price-tag'>$"+grupo.precioMobiliario*diasReserva+"</span>");
                out.println("</div>");
                out.println("<h5 class='card-title fw-medium'>"+grupo.nombreMobiliario+"</h5>");
                out.println("<p class='card-text text-muted small mb-3'>"+grupo.descripcionMobiliario+"</p>");
                
                // Formulario para agregar al carrito
                out.println("<form class='mt-auto' method='post' action='catalogo'>");
                out.println("<input type='hidden' name='id' value='"+grupo.variantes.get(0).pkidMobiliario+"'>");
                out.println("<input type='hidden' name='nombre' value='"+grupo.nombreMobiliario+"'>");
                out.println("<input type='hidden' name='precio' value='"+grupo.precioMobiliario+"'>");
                out.println("<input type='hidden' name='descripcion' value='"+grupo.descripcionMobiliario+"'>");
                out.println("<input type='hidden' name='fkidCategoria' value='"+grupo.fkidCategoria+"'>");
                
                // Selector de color
                out.println("<div class='mb-3'>");
                out.println("<label class='form-label small fw-medium'>Color</label>");
                out.println("<select name='colorSeleccionado' class='form-select form-select-sm' onchange='actualizarCantidadDisponible(this, \""+grupo.nombreMobiliario+"\")'>");
                for (VarianteColor variante : grupo.variantes) {
                    out.println("<option value='"+variante.pkidMobiliario+"' data-cantidad='"+variante.cantidadDisponible+"'>"+variante.color+" ("+variante.cantidadDisponible+" disponibles)</option>");
                }
                out.println("</select>");
                out.println("</div>");
                
                // Cantidad
                int cantidadInicialDisponible = grupo.variantes.get(0).cantidadDisponible;
                boolean hayStock = cantidadInicialDisponible > 0;
                
                out.println("<div class='mb-3'>");
                out.println("<label class='form-label small fw-medium'>Cantidad</label>");
                out.println("<input type='number' name='cantidad' class='form-control form-control-sm' value='1' min='1' max='"+cantidadInicialDisponible+"' " + (!hayStock ? "disabled" : "") + ">");
                out.println("<small class='text-muted'>Disponible: "+cantidadInicialDisponible+"</small>");
                out.println("</div>");
                
                // Botón agregar
                out.println("<button type='submit' class='btn btn-primary w-100 mt-2' " + (!hayStock ? "disabled" : "") + ">");
                out.println("<i class='bi bi-cart-plus me-1'></i> " + (hayStock ? "Agregar" : "Sin stock"));
                out.println("</button>");
                out.println("</form>");
                
                out.println("</div>");
                out.println("<div class='card-footer bg-white border-0 pt-0'>");
                out.println("<small class='text-muted'>$"+grupo.precioMobiliario+"/día × "+diasReserva+" días</small>");
                out.println("</div>");
                out.println("</div>");
                out.println("</div>");
            }
            out.println("</div>");
        }
        out.println("</div>");
        out.println("</div>");
        out.println("</section>");
        
        // Carrito flotante (para móviles)
        if (!carrito.isEmpty()) {
            out.println("<div class='d-lg-none position-fixed bottom-0 end-0 p-3' style='z-index: 11; width: 100%'>");
            out.println("<div class='toast show toast-cart w-100' role='alert' aria-live='assertive' aria-atomic='true'>");
            out.println("<div class='toast-header toast-header-cart'>");
            out.println("<strong class='me-auto'><i class='bi bi-cart-fill me-1'></i> Tu reserva</strong>");
            out.println("<small>"+carrito.size()+" items</small>");
            out.println("<button type='button' class='btn-close btn-close-white' data-bs-dismiss='toast' aria-label='Close'></button>");
            out.println("</div>");
            out.println("<div class='toast-body bg-white'>");
            
            // Mostrar items del carrito
            for (Mobiliario item : carrito) {
                out.println("<div class='d-flex align-items-center mb-2'>");
                out.println("<img src='mostrar-imagen?id="+item.pkidMobiliario+"' class='rounded me-2' width='40' height='40' onclick='openImageModal(this.src)'>");
                out.println("<div class='flex-grow-1'>");
                out.println("<div class='fw-medium'>"+item.nombreMobiliario+"</div>");
                out.println("<small class='text-muted'>"+item.cantidadMobiliario+" × $"+item.precioMobiliario*diasReserva+"</small>");
                out.println("</div>");
                out.println("<form method='POST' action='catalogo' class='ms-2'>");
                out.println("<input type='hidden' name='action' value='eliminar'>");
                out.println("<input type='hidden' name='idProducto' value='"+item.pkidMobiliario+"'>");
                out.println("<button type='submit' class='btn btn-sm btn-outline-danger'><i class='bi bi-trash'></i></button>");
                out.println("</form>");
                out.println("</div>");
            }
            
            out.println("<hr>");
            out.println("<div class='d-flex justify-content-between'>");
            out.println("<span>Total ("+diasReserva+" días):</span>");
            out.println("<strong>$"+calcularTotalCarrito(carrito, diasReserva)+"</strong>");
            out.println("</div>");
            out.println("<a href='confirmar-reserva' class='btn btn-primary btn-sm w-100 mt-2'>");
            out.println("Continuar <i class='bi bi-arrow-right ms-1'></i>");
            out.println("</a>");
            out.println("</div>");
            out.println("</div>");
            out.println("</div>");
        }
        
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
        out.println("function actualizarCantidadDisponible(selectColor, productoNombre) {");
        out.println("    const selectedOption = selectColor.options[selectColor.selectedIndex];");
        out.println("    const cantidadDisponible = selectedOption.getAttribute('data-cantidad');");
        out.println("    const idProducto = selectedOption.value;");
        out.println("    ");
        out.println("    const form = selectColor.closest('form');");
        out.println("    const inputCantidad = form.querySelector('input[name=\"cantidad\"]');");
        out.println("    const inputId = form.querySelector('input[name=\"id\"]');");
        out.println("    const spanDisponible = form.querySelector('.text-muted');");
        out.println("    const botonAgregar = form.querySelector('button[type=\"submit\"]');");
        out.println("    ");
        out.println("    // Cambiar la imagen según el color seleccionado");
        out.println("    const imgProducto = form.closest('.product-card').querySelector('img');");
        out.println("    imgProducto.src = 'mostrar-imagen?id=' + idProducto;");
        out.println("    ");
        out.println("    inputId.value = idProducto;");
        out.println("    inputCantidad.max = cantidadDisponible;");
        out.println("    inputCantidad.value = Math.min(inputCantidad.value, cantidadDisponible);");
        out.println("    spanDisponible.textContent = 'Disponible: ' + cantidadDisponible;");
        out.println("    ");
        out.println("    if (cantidadDisponible == 0) {");
        out.println("        inputCantidad.disabled = true;");
        out.println("        botonAgregar.disabled = true;");
        out.println("        botonAgregar.innerHTML = '<i class=\"bi bi-cart-plus me-1\"></i> Sin stock';");
        out.println("    } else {");
        out.println("        inputCantidad.disabled = false;");
        out.println("        botonAgregar.disabled = false;");
        out.println("        botonAgregar.innerHTML = '<i class=\"bi bi-cart-plus me-1\"></i> Agregar';");
        out.println("    }");
        out.println("}");
        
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
        
        out.println("document.querySelector('input[name=\"fechaInicio\"]').addEventListener('change', function() {");
        out.println("  document.querySelector('input[name=\"fechaFin\"]').min = this.value;");
        out.println("});");
        out.println("</script>");
        
        out.println("</body>");
        out.println("</html>");
    }
 
}