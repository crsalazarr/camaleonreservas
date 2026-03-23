package Controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import interfaces.IUsuario;

import java.io.IOException;
import java.io.PrintWriter;
import logica.Usuario;

@WebServlet("/login")
public class LoginServlet extends HttpServlet {
    
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        showLoginForm(response, null, null);
    }
    
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        long startTime = System.currentTimeMillis();

        try {
            String correo = request.getParameter("email");
            String contrasena = request.getParameter("password");
            String rememberMe = request.getParameter("remember");

            if (correo == null || correo.trim().isEmpty() || contrasena == null || contrasena.trim().isEmpty()) {
                showLoginForm(response, "Todos los campos son obligatorios", rememberMe);
                return;
            }

            IUsuario eUsuario = new Usuario();
            String[] datosLogin = eUsuario.iniciarSesion(correo, contrasena);

            if (datosLogin == null) {
                showLoginForm(response, "Correo o contraseña incorrectos", rememberMe);
                return;
            }

            if (datosLogin.length == 1 && "INACTIVO".equals(datosLogin[0])) {
                showLoginForm(response, "Su cuenta está inactiva. Contacte al administrador.", rememberMe);
                return;
            }

            // Login exitoso
            int cedula = Integer.parseInt(datosLogin[0]);
            String nombre = datosLogin[1];
            String rol = datosLogin[2];
            String estado = datosLogin[3];

            HttpSession session = request.getSession();
            session.setAttribute("cedulaUsuario", cedula);
            session.setAttribute("nombreUsuario", nombre);
            session.setAttribute("rolUsuario", rol);

            // Redireccionar según rol
            String redirectPage = "catalogo";
            if ("Empleado".equalsIgnoreCase(rol)) {
                redirectPage = "Empleado";
            } else if ("Administrador".equalsIgnoreCase(rol)) {
                redirectPage = "Administrador";
            }

            response.sendRedirect(redirectPage);

        } catch (Exception e) {
            e.printStackTrace();
            showLoginForm(response, "Error en el sistema: " + e.getMessage(), null);
        }
    }
    
    private void showLoginForm(HttpServletResponse response, String errorMessage, String rememberMe) throws IOException {
        response.setContentType("text/html;charset=UTF-8");
        PrintWriter out = response.getWriter();
        
        out.println("<!DOCTYPE html>");
        out.println("<html lang=\"es\" data-bs-theme=\"light\">");
        out.println("<head>");
        out.println("    <meta charset=\"UTF-8\">");
        out.println("    <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">");
        out.println("    <title>Iniciar Sesión | Camaleon Reserva</title>");
        
        // CDNs para diseño moderno
        out.println("    <link href=\"https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css\" rel=\"stylesheet\">");
        out.println("    <link rel=\"stylesheet\" href=\"https://cdn.jsdelivr.net/npm/bootstrap-icons@1.10.0/font/bootstrap-icons.css\">");
        out.println("    <link href=\"https://fonts.googleapis.com/css2?family=Poppins:wght@300;400;500;600;700&display=swap\" rel=\"stylesheet\">");
        out.println("    <link rel=\"stylesheet\" href=\"https://cdnjs.cloudflare.com/ajax/libs/animate.css/4.1.1/animate.min.css\"/>");
        
        // Estilos personalizados
        out.println("    <style>");
        out.println("        :root {");
        out.println("            --primary: #15b5b0;");
        out.println("            --primary-hover: #129a96;");
        out.println("            --primary-light: #e0f7f6;");
        out.println("            --secondary: #6c757d;");
        out.println("            --light: #f8f9fa;");
        out.println("            --dark: #212529;");
        out.println("            --border-radius: 12px;");
        out.println("            --box-shadow: 0 8px 24px rgba(0,0,0,0.08);");
        out.println("        }");
        out.println("        body {");
        out.println("            font-family: 'Poppins', sans-serif;");
        out.println("            background: linear-gradient(135deg, rgba(21,181,176,0.1) 0%, rgba(16,158,153,0.1) 100%), url('https://images.unsplash.com/photo-1556740738-b6a63e27c4df') no-repeat center center fixed;");
        out.println("            background-size: cover;");
        out.println("            min-height: 100vh;");
        out.println("            display: flex;");
        out.println("            justify-content: center;");
        out.println("            align-items: center;");
        out.println("            padding: 20px;");
        out.println("        }");
        out.println("        .login-container {");
        out.println("            background: rgba(255, 255, 255, 0.96);");
        out.println("            border-radius: var(--border-radius);");
        out.println("            box-shadow: var(--box-shadow);");
        out.println("            width: 100%;");
        out.println("            max-width: 480px;");
        out.println("            padding: 2.5rem;");
        out.println("            position: relative;");
        out.println("            overflow: hidden;");
        out.println("        }");
        out.println("        .login-container::before {");
        out.println("            content: '';");
        out.println("            position: absolute;");
        out.println("            top: 0;");
        out.println("            left: 0;");
        out.println("            width: 100%;");
        out.println("            height: 5px;");
        out.println("            background: linear-gradient(90deg, var(--primary) 0%, var(--primary-hover) 100%);");
        out.println("        }");
        out.println("        .logo-container {");
        out.println("            text-align: center;");
        out.println("            margin-bottom: 2rem;");
        out.println("            position: relative;");
        out.println("            display: inline-block;");
        out.println("            width: 100%;");
        out.println("        }");
        out.println("        .logo-circle {");
        out.println("            width: 120px;");
        out.println("            height: 120px;");
        out.println("            background-color: #15b5b0;");
        out.println("            border-radius: 50%;");
        out.println("            display: flex;");
        out.println("            align-items: center;");
        out.println("            justify-content: center;");
        out.println("            margin: 0 auto 1rem auto;");
        out.println("            box-shadow: 0 4px 15px rgba(21, 181, 176, 0.3);");
        out.println("            transition: transform 0.3s ease, box-shadow 0.3s ease;");
        out.println("        }");
        out.println("        .logo-circle:hover {");
        out.println("            transform: scale(1.05);");
        out.println("            box-shadow: 0 6px 20px rgba(21, 181, 176, 0.4);");
        out.println("        }");
        out.println("        .logo {");
        out.println("            height: 80px;");
        out.println("            width: auto;");
        out.println("            filter: brightness(0) invert(1);");
        out.println("        }");
        out.println("        .login-title {");
        out.println("            font-weight: 700;");
        out.println("            color: var(--dark);");
        out.println("            margin-bottom: 0.5rem;");
        out.println("            text-align: center;");
        out.println("        }");
        out.println("        .login-subtitle {");
        out.println("            color: var(--secondary);");
        out.println("            font-weight: 400;");
        out.println("            text-align: center;");
        out.println("            margin-bottom: 2rem;");
        out.println("        }");
        out.println("        .form-label {");
        out.println("            font-weight: 500;");
        out.println("            margin-bottom: 0.5rem;");
        out.println("            color: #495057;");
        out.println("        }");
        out.println("        .form-control {");
        out.println("            border-radius: 8px;");
        out.println("            padding: 0.75rem 1rem;");
        out.println("            border: 1px solid #e0e0e0;");
        out.println("            margin-bottom: 1.25rem;");
        out.println("        }");
        out.println("        .form-control:focus {");
        out.println("            border-color: var(--primary);");
        out.println("            box-shadow: 0 0 0 0.25rem rgba(21, 181, 176, 0.25);");
        out.println("        }");
        out.println("        .btn-primary {");
        out.println("            background-color: var(--primary);");
        out.println("            border-color: var(--primary);");
        out.println("            font-weight: 500;");
        out.println("            padding: 0.75rem 1.5rem;");
        out.println("            border-radius: 8px;");
        out.println("            transition: all 0.3s ease;");
        out.println("            width: 100%;");
        out.println("        }");
        out.println("        .btn-primary:hover {");
        out.println("            background-color: var(--primary-hover);");
        out.println("            border-color: var(--primary-hover);");
        out.println("            transform: translateY(-2px);");
        out.println("        }");
        out.println("        .btn-outline-primary {");
        out.println("            color: var(--primary);");
        out.println("            border-color: var(--primary);");
        out.println("            font-weight: 500;");
        out.println("            padding: 0.75rem 1.5rem;");
        out.println("            border-radius: 8px;");
        out.println("            transition: all 0.3s ease;");
        out.println("            width: 100%;");
        out.println("        }");
        out.println("        .btn-outline-primary:hover {");
        out.println("            background-color: var(--primary-light);");
        out.println("            transform: translateY(-2px);");
        out.println("        }");
        out.println("        .form-check-input:checked {");
        out.println("            background-color: var(--primary);");
        out.println("            border-color: var(--primary);");
        out.println("        }");
        out.println("        .form-check-label {");
        out.println("            color: var(--secondary);");
        out.println("            font-size: 0.875rem;");
        out.println("        }");
        out.println("        .login-footer {");
        out.println("            text-align: center;");
        out.println("            margin-top: 1.5rem;");
        out.println("            color: var(--secondary);");
        out.println("            font-size: 0.875rem;");
        out.println("        }");
        out.println("        .login-footer a {");
        out.println("            color: var(--primary);");
        out.println("            text-decoration: none;");
        out.println("            font-weight: 500;");
        out.println("        }");
        out.println("        .login-footer a:hover {");
        out.println("            text-decoration: underline;");
        out.println("        }");
        out.println("        .alert {");
        out.println("            border-radius: 8px;");
        out.println("            margin-bottom: 1.5rem;");
        out.println("        }");
        out.println("    </style>");
        out.println("</head>");
        out.println("<body>");
        out.println("    <div class=\"login-container animate__animated animate__fadeIn\">");
        out.println("        <div class=\"logo-container\">");
        out.println("            <div class=\"logo-circle\">");
        out.println("                <img src=\"https://res.cloudinary.com/dcrodhq5j/image/upload/v1744199194/opqpgnxi48r6rk1n6jof.png\" alt=\"Camaleon Reserva\" class=\"logo\">");
        out.println("            </div>");
        out.println("        </div>");
        out.println("        <h2 class=\"login-title\">Iniciar Sesión</h2>");
        out.println("        <p class=\"login-subtitle\">Ingresa tus credenciales para acceder al sistema</p>");
        
        // Mostrar mensaje de error si existe
        if (errorMessage != null && !errorMessage.isEmpty()) {
            out.println("        <div class=\"alert alert-danger alert-dismissible fade show\" role=\"alert\">");
            out.println("            <i class=\"bi bi-exclamation-triangle-fill me-2\"></i>" + errorMessage);
            out.println("            <button type=\"button\" class=\"btn-close\" data-bs-dismiss=\"alert\" aria-label=\"Close\"></button>");
            out.println("        </div>");
        }
        
        out.println("        <form action=\"login\" method=\"post\">");
        out.println("            <div class=\"mb-3\">");
        out.println("                <label for=\"email\" class=\"form-label\">Correo Electrónico</label>");
        out.println("                <input type=\"email\" class=\"form-control\" id=\"email\" name=\"email\" placeholder=\"tu@correo.com\" required>");
        out.println("            </div>");
        out.println("            <div class=\"mb-3\">");
        out.println("                <label for=\"password\" class=\"form-label\">Contraseña</label>");
        out.println("                <input type=\"password\" class=\"form-control\" id=\"password\" name=\"password\" placeholder=\"••••••••\" required>");
        out.println("            </div>");
        out.println("            <div class=\"mb-3 form-check\">");
        out.println("                <input type=\"checkbox\" class=\"form-check-input\" id=\"remember\" name=\"remember\" " + ("on".equals(rememberMe) ? "checked" : "") + ">");
        out.println("                <label class=\"form-check-label\" for=\"remember\">Recordar mi sesión</label>");
        out.println("            </div>");
        out.println("            <div class=\"d-grid gap-2 mb-3\">");
        out.println("                <button type=\"submit\" class=\"btn btn-primary\">");
        out.println("                    <i class=\"bi bi-box-arrow-in-right me-2\"></i>Iniciar Sesión");
        out.println("                </button>");
        out.println("            </div>");
        out.println("            <div class=\"d-grid gap-2\">");
        out.println("                <a href=\"registro\" class=\"btn btn-outline-primary\">");
        out.println("                    <i class=\"bi bi-person-plus-fill me-2\"></i>Crear Cuenta");
        out.println("                </a>");
        out.println("            </div>");
        out.println("        </form>");
        out.println("        <div class=\"login-footer\">");
        out.println("            <a href=\"recuperar-contrasena\">¿Olvidaste tu contraseña?</a>");
        out.println("        </div>");
        out.println("    </div>");
        
        // Scripts
        out.println("    <script src=\"https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/js/bootstrap.bundle.min.js\"></script>");
        out.println("    <script>");
        out.println("        // Animación para los inputs al cargar");
        out.println("        document.addEventListener('DOMContentLoaded', function() {");
        out.println("            const inputs = document.querySelectorAll('.form-control');");
        out.println("            inputs.forEach((input, index) => {");
        out.println("                setTimeout(() => {");
        out.println("                    input.classList.add('animate__animated', 'animate__fadeInUp');");
        out.println("                    input.style.setProperty('--animate-duration', '0.5s');");
        out.println("                    input.style.setProperty('--animate-delay', `${index * 0.1}s`);");
        out.println("                }, 100);");
        out.println("            });");
        out.println("        });");
        out.println("    </script>");
        out.println("</body>");
        out.println("</html>");
        
        out.close();
    }
}