package Controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;
import java.util.ArrayList;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import javax.naming.Context;
import javax.naming.InitialContext;
import javax.sql.DataSource;
import logica.Usuario;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.naming.NamingException;

@WebServlet(name = "AdministradorServelet", urlPatterns = {"/Administrador", "/CambiarEstadoUsuario"})
public class AdministradorServelet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        // Verificar si se trata de una solicitud para cambiar el estado de un usuario
        String path = request.getServletPath();
        if ("/CambiarEstadoUsuario".equals(path)) {
            cambiarEstadoUsuario(request, response);
            return;
        }

        // Si no es cambio de estado, continúa con la visualización normal
        response.setContentType("text/html;charset=UTF-8");
        PrintWriter out = response.getWriter();

        // Obtener la sesión actual
        HttpSession session = request.getSession();

        // Obtener parámetros de búsqueda
        String busqueda = request.getParameter("busqueda");

        // Obtener el nombre del usuario actualmente logueado
        String nombreAdmin = (String) session.getAttribute("nombreUsuario");
        if (nombreAdmin == null) {
            nombreAdmin = "Administrador"; // Valor por defecto
        }

        // Obtener estadísticas
        int totalClientes = 0;
        try {
            totalClientes = obtenerTotalClientes();
        } catch (NamingException ex) {
            Logger.getLogger(AdministradorServelet.class.getName()).log(Level.SEVERE, null, ex);
        }

        int totalReservas = 0;
        try {
            totalReservas = obtenerTotalReservas();
        } catch (NamingException ex) {
            Logger.getLogger(AdministradorServelet.class.getName()).log(Level.SEVERE, null, ex);
        }

        int totalInventario = 0;
        try {
            totalInventario = obtenerTotalInventario();
        } catch (NamingException ex) {
            Logger.getLogger(AdministradorServelet.class.getName()).log(Level.SEVERE, null, ex);
        }

        double totalPagos = 0;
        try {
            totalPagos = obtenerTotalPagos();
        } catch (NamingException ex) {
            Logger.getLogger(AdministradorServelet.class.getName()).log(Level.SEVERE, null, ex);
        }

        // Obtener lista de usuarios
        List<Usuario> listaUsuarios = null;
        try {
            listaUsuarios = obtenerUsuarios(busqueda);
        } catch (NamingException ex) {
            Logger.getLogger(AdministradorServelet.class.getName()).log(Level.SEVERE, null, ex);
        }

        // Generar la página HTML
        out.println("<!DOCTYPE html>");
        out.println("<html lang='es'>");
        out.println("<head>");
        out.println("  <meta charset='UTF-8'>");
        out.println("  <meta name='viewport' content='width=device-width, initial-scale=1.0'>");
        out.println("  <title>Panel de Administración | Camaleon Reserva</title>");
        
        // CDNs para estilos modernos
        out.println("  <link href='https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css' rel='stylesheet'>");
        out.println("  <link rel='stylesheet' href='https://cdn.jsdelivr.net/npm/bootstrap-icons@1.10.0/font/bootstrap-icons.css'>");
        out.println("  <link rel='stylesheet' href='https://unpkg.com/aos@next/dist/aos.css'>");
        out.println("  <link href='https://fonts.googleapis.com/css2?family=Poppins:wght@300;400;500;600&display=swap' rel='stylesheet'>");
        
        // Estilos personalizados mejorados
        out.println("  <style>");
        out.println("    :root {");
        out.println("      --primary: #15b5b0;");
        out.println("      --primary-hover: #129a96;");
        out.println("      --primary-light: #e0f7f6;");
        out.println("      --secondary: #6c757d;");
        out.println("      --light: #f8f9fa;");
        out.println("      --dark: #212529;");
        out.println("      --success: #28a745;");
        out.println("      --danger: #dc3545;");
        out.println("      --warning: #ffc107;");
        out.println("      --info: #17a2b8;");
        out.println("      --border-radius: 12px;");
        out.println("      --box-shadow: 0 8px 24px rgba(0,0,0,0.08);");
        out.println("      --sidebar-width: 240px;");
        out.println("    }");
        out.println("    body {");
        out.println("      font-family: 'Poppins', sans-serif;");
        out.println("      background-color: #f5f7fa;");
        out.println("      color: var(--dark);");
        out.println("      min-height: 100vh;");
        out.println("    }");
        out.println("    .app-container {");
        out.println("      display: flex;");
        out.println("      min-height: 100vh;");
        out.println("    }");
        out.println("    .sidebar {");
        out.println("      width: var(--sidebar-width);");
        out.println("      background: white;");
        out.println("      box-shadow: 2px 0 10px rgba(0,0,0,0.05);");
        out.println("      padding: 1.5rem 0;");
        out.println("      position: fixed;");
        out.println("      height: 100vh;");
        out.println("      z-index: 100;");
        out.println("    }");
        out.println("    .sidebar-brand {");
        out.println("      padding: 0 1.5rem 1.5rem;");
        out.println("      font-weight: 600;");
        out.println("      font-size: 1.25rem;");
        out.println("      color: var(--primary);");
        out.println("      display: flex;");
        out.println("      align-items: center;");
        out.println("    }");
        out.println("    .sidebar-brand i {");
        out.println("      margin-right: 0.5rem;");
        out.println("    }");
        out.println("    .sidebar-nav {");
        out.println("      list-style: none;");
        out.println("      padding: 0;");
        out.println("    }");
        out.println("    .sidebar-nav-item {");
        out.println("      margin-bottom: 0.25rem;");
        out.println("    }");
        out.println("    .sidebar-nav-link {");
        out.println("      display: flex;");
        out.println("      align-items: center;");
        out.println("      padding: 0.75rem 1.5rem;");
        out.println("      color: var(--secondary);");
        out.println("      text-decoration: none;");
        out.println("      transition: all 0.3s;");
        out.println("      font-weight: 500;");
        out.println("    }");
        out.println("    .sidebar-nav-link:hover, .sidebar-nav-link.active {");
        out.println("      color: var(--primary);");
        out.println("      background-color: var(--primary-light);");
        out.println("    }");
        out.println("    .sidebar-nav-link i {");
        out.println("      margin-right: 0.75rem;");
        out.println("      font-size: 1.1rem;");
        out.println("    }");
        out.println("    .main-content {");
        out.println("      flex: 1;");
        out.println("      margin-left: var(--sidebar-width);");
        out.println("      padding: 2rem;");
        out.println("    }");
        out.println("    .top-bar {");
        out.println("      display: flex;");
        out.println("      justify-content: space-between;");
        out.println("      align-items: center;");
        out.println("      margin-bottom: 2rem;");
        out.println("      padding: 1rem 1.5rem;");
        out.println("      background: white;");
        out.println("      border-radius: var(--border-radius);");
        out.println("      box-shadow: var(--box-shadow);");
        out.println("    }");
        out.println("    .page-title {");
        out.println("      font-weight: 600;");
        out.println("      margin: 0;");
        out.println("      color: var(--dark);");
        out.println("    }");
        out.println("    .user-profile {");
        out.println("      display: flex;");
        out.println("      align-items: center;");
        out.println("    }");
        out.println("    .user-avatar {");
        out.println("      width: 40px;");
        out.println("      height: 40px;");
        out.println("      border-radius: 50%;");
        out.println("      object-fit: cover;");
        out.println("      margin-right: 0.75rem;");
        out.println("      border: 2px solid var(--primary-light);");
        out.println("    }");
        out.println("    .user-name {");
        out.println("      font-weight: 500;");
        out.println("      margin-right: 1rem;");
        out.println("    }");
        out.println("    .nav-icons {");
        out.println("      display: flex;");
        out.println("      align-items: center;");
        out.println("      gap: 1rem;");
        out.println("    }");
        out.println("    .nav-icon {");
        out.println("      color: var(--secondary);");
        out.println("      font-size: 1.25rem;");
        out.println("      transition: color 0.3s;");
        out.println("      position: relative;");
        out.println("    }");
        out.println("    .nav-icon:hover {");
        out.println("      color: var(--primary);");
        out.println("    }");
        out.println("    .stats-container {");
        out.println("      display: grid;");
        out.println("      grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));");
        out.println("      gap: 1.5rem;");
        out.println("      margin-bottom: 2rem;");
        out.println("    }");
        out.println("    .stat-card {");
        out.println("      background: white;");
        out.println("      border-radius: var(--border-radius);");
        out.println("      padding: 1.5rem;");
        out.println("      box-shadow: var(--box-shadow);");
        out.println("      transition: transform 0.3s;");
        out.println("    }");
        out.println("    .stat-card:hover {");
        out.println("      transform: translateY(-5px);");
        out.println("    }");
        out.println("    .stat-icon {");
        out.println("      width: 48px;");
        out.println("      height: 48px;");
        out.println("      border-radius: 50%;");
        out.println("      display: flex;");
        out.println("      align-items: center;");
        out.println("      justify-content: center;");
        out.println("      margin-bottom: 1rem;");
        out.println("    }");
        out.println("    .stat-icon.users { background-color: rgba(21, 181, 176, 0.1); color: var(--primary); }");
        out.println("    .stat-icon.reservas { background-color: rgba(40, 167, 69, 0.1); color: var(--success); }");
        out.println("    .stat-icon.inventario { background-color: rgba(255, 193, 7, 0.1); color: var(--warning); }");
        out.println("    .stat-icon.pagos { background-color: rgba(23, 162, 184, 0.1); color: var(--info); }");
        out.println("    .stat-value {");
        out.println("      font-size: 1.75rem;");
        out.println("      font-weight: 600;");
        out.println("      margin-bottom: 0.25rem;");
        out.println("    }");
        out.println("    .stat-label {");
        out.println("      color: var(--secondary);");
        out.println("      font-size: 0.875rem;");
        out.println("    }");
        out.println("    .search-container {");
        out.println("      margin-bottom: 2rem;");
        out.println("    }");
        out.println("    .search-box {");
        out.println("      position: relative;");
        out.println("      max-width: 400px;");
        out.println("    }");
        out.println("    .search-input {");
        out.println("      width: 100%;");
        out.println("      padding: 0.75rem 1rem 0.75rem 3rem;");
        out.println("      border: 1px solid #e0e0e0;");
        out.println("      border-radius: var(--border-radius);");
        out.println("      font-size: 0.9375rem;");
        out.println("      transition: all 0.3s;");
        out.println("    }");
        out.println("    .search-input:focus {");
        out.println("      border-color: var(--primary);");
        out.println("      box-shadow: 0 0 0 3px rgba(21, 181, 176, 0.2);");
        out.println("      outline: none;");
        out.println("    }");
        out.println("    .search-icon {");
        out.println("      position: absolute;");
        out.println("      left: 1rem;");
        out.println("      top: 50%;");
        out.println("      transform: translateY(-50%);");
        out.println("      color: var(--secondary);");
        out.println("    }");
        out.println("    .users-table {");
        out.println("      background: white;");
        out.println("      border-radius: var(--border-radius);");
        out.println("      box-shadow: var(--box-shadow);");
        out.println("      overflow: hidden;");
        out.println("    }");
        out.println("    .table-header {");
        out.println("      display: grid;");
        out.println("      grid-template-columns: 2fr 1fr 2fr 1fr 120px;");
        out.println("      padding: 1rem 1.5rem;");
        out.println("      background-color: #f8f9fa;");
        out.println("      font-weight: 600;");
        out.println("      color: var(--dark);");
        out.println("      border-bottom: 1px solid #e9ecef;");
        out.println("    }");
        out.println("    .table-row {");
        out.println("      display: grid;");
        out.println("      grid-template-columns: 2fr 1fr 2fr 1fr 120px;");
        out.println("      padding: 1rem 1.5rem;");
        out.println("      border-bottom: 1px solid #e9ecef;");
        out.println("      transition: background-color 0.3s;");
        out.println("    }");
        out.println("    .table-row:last-child {");
        out.println("      border-bottom: none;");
        out.println("    }");
        out.println("    .table-row:hover {");
        out.println("      background-color: #f8f9fa;");
        out.println("    }");
        out.println("    .status-badge {");
        out.println("      display: inline-flex;");
        out.println("      align-items: center;");
        out.println("      padding: 0.25rem 0.75rem;");
        out.println("      border-radius: 50px;");
        out.println("      font-size: 0.75rem;");
        out.println("      font-weight: 600;");
        out.println("    }");
        out.println("    .status-active {");
        out.println("      background-color: rgba(40, 167, 69, 0.1);");
        out.println("      color: var(--success);");
        out.println("    }");
        out.println("    .status-inactive {");
        out.println("      background-color: rgba(220, 53, 69, 0.1);");
        out.println("      color: var(--danger);");
        out.println("    }");
        out.println("    .action-buttons {");
        out.println("      display: flex;");
        out.println("      gap: 0.5rem;");
        out.println("    }");
        out.println("    .btn-action {");
        out.println("      width: 32px;");
        out.println("      height: 32px;");
        out.println("      display: flex;");
        out.println("      align-items: center;");
        out.println("      justify-content: center;");
        out.println("      border-radius: 6px;");
        out.println("      border: none;");
        out.println("      transition: all 0.3s;");
        out.println("      cursor: pointer;");
        out.println("    }");
        out.println("    .btn-edit {");
        out.println("      background-color: rgba(21, 181, 176, 0.1);");
        out.println("      color: var(--primary);");
        out.println("    }");
        out.println("    .btn-edit:hover {");
        out.println("      background-color: var(--primary);");
        out.println("      color: white;");
        out.println("    }");
        out.println("    .btn-delete {");
        out.println("      background-color: rgba(220, 53, 69, 0.1);");
        out.println("      color: var(--danger);");
        out.println("    }");
        out.println("    .btn-delete:hover {");
        out.println("      background-color: var(--danger);");
        out.println("      color: white;");
        out.println("    }");
        out.println("    .no-users {");
        out.println("      padding: 2rem;");
        out.println("      text-align: center;");
        out.println("      color: var(--secondary);");
        out.println("    }");
        out.println("    .no-users i {");
        out.println("      font-size: 2rem;");
        out.println("      margin-bottom: 1rem;");
        out.println("      color: #e0e0e0;");
        out.println("    }");
        out.println("    @media (max-width: 992px) {");
        out.println("      .app-container {");
        out.println("        flex-direction: column;");
        out.println("      }");
        out.println("      .sidebar {");
        out.println("        width: 100%;");
        out.println("        height: auto;");
        out.println("        position: relative;");
        out.println("        padding: 1rem;");
        out.println("      }");
        out.println("      .main-content {");
        out.println("        margin-left: 0;");
        out.println("        padding: 1.5rem;");
        out.println("      }");
        out.println("      .table-header, .table-row {");
        out.println("        grid-template-columns: 1fr 1fr;");
        out.println("        gap: 0.5rem;");
        out.println("      }");
        out.println("      .table-header div:nth-child(3), .table-row div:nth-child(3),");
        out.println("      .table-header div:nth-child(4), .table-row div:nth-child(4),");
        out.println("      .table-header div:nth-child(5), .table-row div:nth-child(5) {");
        out.println("        grid-column: span 1;");
        out.println("      }");
        out.println("    }");
        out.println("  </style>");
        out.println("</head>");
        out.println("<body>");
        
        // Contenedor principal
        out.println("<div class='app-container'>");
        
        // Sidebar
        out.println("  <aside class='sidebar'>");
        out.println("    <div class='sidebar-brand'>");
        out.println("      <i class='bi bi-box-seam'></i>");
        out.println("      <span>Camaleón</span>");
        out.println("    </div>");
        out.println("    <ul class='sidebar-nav'>");
        out.println("      <li class='sidebar-nav-item'>");
        out.println("        <a href='Reportes' class='sidebar-nav-link active'>");
        out.println("          <i class='bi bi-graph-up'></i>");
        out.println("          <span>Reportes</span>");
        out.println("        </a>");
        out.println("      </li>");
        out.println("      <li class='sidebar-nav-item'>");
        out.println("        <a href='#' class='sidebar-nav-link'>");
        out.println("          <i class='bi bi-people'></i>");
        out.println("          <span>Usuarios</span>");
        out.println("        </a>");
        out.println("      </li>");
        out.println("      <li class='sidebar-nav-item'>");
        out.println("        <a href='#' class='sidebar-nav-link'>");
        out.println("          <i class='bi bi-person-badge'></i>");
        out.println("          <span>Roles</span>");
        out.println("        </a>");
        out.println("      </li>");
        out.println("      <li class='sidebar-nav-item'>");
        out.println("        <a href='#' class='sidebar-nav-link'>");
        out.println("          <i class='bi bi-calendar-event'></i>");
        out.println("          <span>Eventos</span>");
        out.println("        </a>");
        out.println("      </li>");
        out.println("      <li class='sidebar-nav-item'>");
        out.println("        <a href='#' class='sidebar-nav-link'>");
        out.println("          <i class='bi bi-box-seam'></i>");
        out.println("          <span>Inventario</span>");
        out.println("        </a>");
        out.println("      </li>");
        out.println("      <li class='sidebar-nav-item'>");
        out.println("        <a href='#' class='sidebar-nav-link'>");
        out.println("          <i class='bi bi-credit-card'></i>");
        out.println("          <span>Pagos</span>");
        out.println("        </a>");
        out.println("      </li>");
        out.println("    </ul>");
        out.println("  </aside>");
        
        // Contenido principal
        out.println("  <main class='main-content'>");
        
        // Barra superior
        out.println("    <div class='top-bar'>");
        out.println("      <h1 class='page-title'>Administración de Usuarios</h1>");
        out.println("      <div class='user-profile'>");
        out.println("        <span class='user-name'>" + nombreAdmin + "</span>");
        out.println("        <div class='nav-icons'>");
        out.println("          <a href='notificaciones' class='nav-icon'>");
        out.println("            <i class='bi bi-bell'></i>");
        out.println("          </a>");
        out.println("          <a href='todas-reservas' class='nav-icon'>");
        out.println("            <i class='bi bi-calendar-check'></i>");
        out.println("          </a>");
        out.println("          <a href='perfil'>");
        out.println("            <img src='https://cdn-icons-png.flaticon.com/512/149/149071.png' alt='Perfil' class='user-avatar'>");
        out.println("          </a>");
        out.println("        </div>");
        out.println("      </div>");
        out.println("    </div>");
        
        // Tarjetas de estadísticas
        out.println("    <div class='stats-container'>");
        out.println("      <div class='stat-card' data-aos='fade-up'>");
        out.println("        <div class='stat-icon users'>");
        out.println("          <i class='bi bi-people-fill'></i>");
        out.println("        </div>");
        out.println("        <div class='stat-value'>" + totalClientes + "</div>");
        out.println("        <div class='stat-label'>Clientes</div>");
        out.println("      </div>");
        out.println("      <div class='stat-card' data-aos='fade-up' data-aos-delay='100'>");
        out.println("        <div class='stat-icon reservas'>");
        out.println("          <i class='bi bi-calendar-check-fill'></i>");
        out.println("        </div>");
        out.println("        <div class='stat-value'>" + totalReservas + "</div>");
        out.println("        <div class='stat-label'>Reservas</div>");
        out.println("      </div>");
        out.println("      <div class='stat-card' data-aos='fade-up' data-aos-delay='200'>");
        out.println("        <div class='stat-icon inventario'>");
        out.println("          <i class='bi bi-box-seam-fill'></i>");
        out.println("        </div>");
        out.println("        <div class='stat-value'>" + totalInventario + "</div>");
        out.println("        <div class='stat-label'>Inventario</div>");
        out.println("      </div>");
        out.println("      <div class='stat-card' data-aos='fade-up' data-aos-delay='300'>");
        out.println("        <div class='stat-icon pagos'>");
        out.println("          <i class='bi bi-currency-dollar'></i>");
        out.println("        </div>");
        out.println("        <div class='stat-value'>$" + totalPagos + "</div>");
        out.println("        <div class='stat-label'>Pagos</div>");
        out.println("      </div>");
        out.println("    </div>");
        
        // Barra de búsqueda
        out.println("    <div class='search-container'>");
        out.println("      <form method='GET' action='" + request.getContextPath() + "/Administrador' class='search-box'>");
        out.println("        <i class='bi bi-search search-icon'></i>");
        out.println("        <input type='text' name='busqueda' class='search-input' placeholder='Buscar usuario...' value='" + (busqueda != null ? busqueda : "") + "'>");
        out.println("      </form>");
        out.println("    </div>");
        
        // Tabla de usuarios
        out.println("    <div class='users-table'>");
        out.println("      <div class='table-header'>");
        out.println("        <div>Usuario</div>");
        out.println("        <div>Rol</div>");
        out.println("        <div>Correo</div>");
        out.println("        <div>Estado</div>");
        out.println("        <div>Acciones</div>");
        out.println("      </div>");
        
        if (listaUsuarios == null || listaUsuarios.isEmpty()) {
            out.println("      <div class='no-users'>");
            out.println("        <i class='bi bi-people'></i>");
            out.println("        <p>No se encontraron usuarios</p>");
            out.println("      </div>");
        } else {
            for (Usuario usuario : listaUsuarios) {
                out.println("      <div class='table-row'>");
                out.println("        <div>" + usuario.nombreusuario + "</div>");
                try {
                    out.println("        <div>" + obtenerNombreRol(usuario.fkidrol) + "</div>");
                } catch (NamingException ex) {
                    Logger.getLogger(AdministradorServelet.class.getName()).log(Level.SEVERE, null, ex);
                    out.println("        <div>Error al cargar rol</div>");
                }
                out.println("        <div>" + usuario.correousuario + "</div>");
                
                // Mostrar estado del usuario con badge
                String estadoClase = "ACTIVO".equalsIgnoreCase(usuario.estadousuario) ? "status-active" : "status-inactive";
                out.println("        <div><span class='status-badge " + estadoClase + "'><i class='bi bi-circle-fill me-1'></i>" + usuario.estadousuario + "</span></div>");
                
                out.println("        <div class='action-buttons'>");
                out.println("          <a href='" + request.getContextPath() + "/editarUsuario?cedulausuario=" + usuario.cedulausuario + "' class='btn-action btn-edit' title='Editar'>");
                out.println("            <i class='bi bi-pencil'></i>");
                out.println("          </a>");
                
                // Solo mostrar botón de eliminar si el usuario está activo
                if ("ACTIVO".equalsIgnoreCase(usuario.estadousuario)) {
                    out.println("          <a href='#' onclick='confirmarDesactivar(" + usuario.cedulausuario + ")' class='btn-action btn-delete' title='Desactivar'>");
                    out.println("            <i class='bi bi-trash'></i>");
                    out.println("          </a>");
                }
                
                out.println("        </div>");
                out.println("      </div>");
            }
        }
        
        out.println("    </div>");
        out.println("  </main>");
        out.println("</div>");

        // Scripts
        out.println("<script src='https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/js/bootstrap.bundle.min.js'></script>");
        out.println("<script src='https://unpkg.com/aos@next/dist/aos.js'></script>");
        out.println("<script>");
        out.println("  AOS.init({ duration: 800, once: true });");
        out.println("  function confirmarDesactivar(id) {");
        out.println("    if (confirm('¿Está seguro que desea desactivar este usuario?')) {");
        out.println("      window.location.href = '" + request.getContextPath() + "/CambiarEstadoUsuario?id=' + id;");
        out.println("    }");
        out.println("  }");
        out.println("</script>");

        out.println("</body>");
        out.println("</html>");
    }

    // Resto de los métodos permanecen igual...
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        doGet(request, response);
    }

    private List<Usuario> obtenerUsuarios(String busqueda) throws NamingException {
        List<Usuario> usuarios = new ArrayList<>();
        Connection con = null;
        PreparedStatement ps = null;
        ResultSet rs = null;

        try {
            Context ctx = new InitialContext();
            DataSource ds = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
            con = ds.getConnection();

            String sql = "SELECT * FROM usuario";
            if (busqueda != null && !busqueda.trim().isEmpty()) {
                sql += " WHERE nombreusuario LIKE ? OR correousuario LIKE ?";
            }
            sql += " ORDER BY nombreusuario ASC";

            ps = con.prepareStatement(sql);
            
            if (busqueda != null && !busqueda.trim().isEmpty()) {
                ps.setString(1, "%" + busqueda + "%");
                ps.setString(2, "%" + busqueda + "%");
            }

            rs = ps.executeQuery();

            while (rs.next()) {
                Usuario usuario = new Usuario();
                usuario.cedulausuario = rs.getInt("cedulausuario");
                usuario.nombreusuario = rs.getString("nombreusuario");
                usuario.correousuario = rs.getString("correousuario");
                usuario.estadousuario = rs.getString("estadousuario");
                usuario.fkidrol = rs.getInt("fkidrol");
                usuario.telefonousuario = rs.getString("telefonousuario");
                usuario.direccionusuario = rs.getString("direccionusuario");
                usuario.contraseñausuario = rs.getString("contraseniausuario");

                usuarios.add(usuario);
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
        return usuarios;
    }

    private String obtenerNombreRol(int rolId) throws NamingException {
        String rol = "Desconocido";
        Connection con = null;
        PreparedStatement ps = null;
        ResultSet rs = null;

        try {
            Context ctx = new InitialContext();
            DataSource ds = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
            con = ds.getConnection();

            String sql = "SELECT nombrerol FROM rol WHERE pkidrol = ?";
            ps = con.prepareStatement(sql);
            ps.setInt(1, rolId);
            rs = ps.executeQuery();

            if (rs.next()) {
                rol = rs.getString("nombrerol");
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
        return rol;
    }

    private int obtenerTotalClientes() throws NamingException {
        int total = 0;
        Connection con = null;
        PreparedStatement ps = null;
        ResultSet rs = null;

        try {
            Context ctx = new InitialContext();
            DataSource ds = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
            con = ds.getConnection();

            String sql = "SELECT COUNT(*) FROM usuario";
            ps = con.prepareStatement(sql);
            rs = ps.executeQuery();

            if (rs.next()) {
                total = rs.getInt(1);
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
        return total;
    }

    private int obtenerTotalReservas() throws NamingException {
        int total = 0;
        Connection con = null;
        PreparedStatement ps = null;
        ResultSet rs = null;

        try {
            Context ctx = new InitialContext();
            DataSource ds = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
            con = ds.getConnection();

            String sql = "SELECT COUNT(*) FROM reserva";
            ps = con.prepareStatement(sql);
            rs = ps.executeQuery();

            if (rs.next()) {
                total = rs.getInt(1);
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
        return total;
    }

    private int obtenerTotalInventario() throws NamingException {
        int total = 0;
        Connection con = null;
        PreparedStatement ps = null;
        ResultSet rs = null;

        try {
            Context ctx = new InitialContext();
            DataSource ds = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
            con = ds.getConnection();

            String sql = "SELECT COUNT(*) FROM mobiliario";
            ps = con.prepareStatement(sql);
            rs = ps.executeQuery();

            if (rs.next()) {
                total = rs.getInt(1);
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
        return total;
    }

    private double obtenerTotalPagos() throws NamingException {
        double total = 0;
        Connection con = null;
        PreparedStatement ps = null;
        ResultSet rs = null;

        try {
            Context ctx = new InitialContext();
            DataSource ds = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
            con = ds.getConnection();

            String sql = "SELECT SUM(montopago) FROM pago";
            ps = con.prepareStatement(sql);
            rs = ps.executeQuery();

            if (rs.next()) {
                total = rs.getDouble(1);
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
        return total;
    }

    private void cambiarEstadoUsuario(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String idStr = request.getParameter("id");

        if (idStr == null || idStr.isEmpty()) {
            response.sendRedirect(request.getContextPath() + "/Administrador?error=parametros");
            return;
        }

        try {
            int id = Integer.parseInt(idStr);
            
            boolean exito = actualizarEstadoUsuario(id, "INACTIVO");
            
            if (exito) {
                response.sendRedirect(request.getContextPath() + "/Administrador?mensaje=usuario_desactivado");
            } else {
                response.sendRedirect(request.getContextPath() + "/Administrador?error=actualizar");
            }
            
        } catch (NumberFormatException e) {
            response.sendRedirect(request.getContextPath() + "/Administrador?error=id_invalido");
        } catch (NamingException ex) {
            Logger.getLogger(AdministradorServelet.class.getName()).log(Level.SEVERE, null, ex);
            response.sendRedirect(request.getContextPath() + "/Administrador?error=conexion");
        }
    }

    private boolean actualizarEstadoUsuario(int idUsuario, String nuevoEstado) throws NamingException {
        Connection con = null;
        PreparedStatement ps = null;
        boolean resultado = false;

        try {
            Context ctx = new InitialContext();
            DataSource ds = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
            con = ds.getConnection();
            
            String sql = "UPDATE usuario SET estadousuario = ? WHERE cedulausuario = ?";
            ps = con.prepareStatement(sql);
            ps.setString(1, nuevoEstado);
            ps.setInt(2, idUsuario);
            
            int filasAfectadas = ps.executeUpdate();
            
            resultado = (filasAfectadas > 0);
            
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            try {
                if (ps != null) ps.close();
                if (con != null) con.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }

        return resultado;
    }
}