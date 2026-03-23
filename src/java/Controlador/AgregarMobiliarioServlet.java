package Controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import interfaces.IMobiliario;

import java.io.IOException;
import logica.Mobiliario;

@WebServlet("/agregarmobiliario")
public class AgregarMobiliarioServlet extends HttpServlet {
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        try {
            // Recoger datos del formulario
            String nombremobiliario = request.getParameter("nombremobiliario");
            int cantidadmobiliario = Integer.parseInt(request.getParameter("cantidadmobiliario"));
            String descripcionmobiliario = request.getParameter("descripcionmobiliario");
            int fkidcategoria = Integer.parseInt(request.getParameter("fkidcategoria"));
            double preciomobiliario = Double.parseDouble(request.getParameter("preciomobiliario"));

            // Insertar en base de datos
            IMobiliario eMobiliario = new Mobiliario();
            String resultado = eMobiliario.insertarMobiliario(
                nombremobiliario,
                cantidadmobiliario,
                descripcionmobiliario,
                fkidcategoria,
                preciomobiliario
            );

            // Responder al usuario
            response.setContentType("text/html");
            response.getWriter().println("<!DOCTYPE html>");
            response.getWriter().println("<html lang='es'>");
            response.getWriter().println("<head>");
            response.getWriter().println("<meta charset='UTF-8'>");
            response.getWriter().println("<meta name='viewport' content='width=device-width, initial-scale=1.0'>");
            response.getWriter().println("<title>Resultado | Camaleon Reserva</title>");
            response.getWriter().println("<style>");
            response.getWriter().println("* { box-sizing: border-box; font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; }");
            response.getWriter().println("body { background-color: #f5f5f5; display: flex; justify-content: center; align-items: center; height: 100vh; margin: 0; }");
            response.getWriter().println(".result-container { background: white; border-radius: 10px; box-shadow: 0 5px 15px rgba(0, 0, 0, 0.1); width: 100%; max-width: 600px; padding: 30px; text-align: center; }");
            response.getWriter().println("h1 { color: #333; font-size: 24px; margin-bottom: 20px; }");
            response.getWriter().println(".success { color: #15b5b0; }");
            response.getWriter().println(".error { color: #e74c3c; }");
            response.getWriter().println("a { display: inline-block; margin-top: 20px; background-color: #15b5b0; color: white; text-decoration: none; padding: 12px 24px; border-radius: 6px; transition: background-color 0.3s; }");
            response.getWriter().println("a:hover { background-color: #109e99; }");
            response.getWriter().println("</style>");
            response.getWriter().println("</head>");
            response.getWriter().println("<body>");
            response.getWriter().println("<div class='result-container'>");
            
            if ("OK".equals(resultado)) {
                response.getWriter().println("<h1 class='success'>Artículo agregado exitosamente</h1>");
                response.getWriter().println("<p>El mobiliario se ha registrado correctamente en el sistema.</p>");
            } else {
                response.getWriter().println("<h1 class='error'>Error al agregar artículo</h1>");
                response.getWriter().println("<p>" + resultado + "</p>");
            }
            
            response.getWriter().println("<a href='Elegirmobiliariodereserva.html'>Volver</a>");
            response.getWriter().println("</div>");
            response.getWriter().println("</body>");
            response.getWriter().println("</html>");

        } catch (Exception e) {
            e.printStackTrace();
            response.setContentType("text/html");
            response.getWriter().println("<!DOCTYPE html>");
            response.getWriter().println("<html lang='es'>");
            response.getWriter().println("<head>");
            response.getWriter().println("<meta charset='UTF-8'>");
            response.getWriter().println("<meta name='viewport' content='width=device-width, initial-scale=1.0'>");
            response.getWriter().println("<title>Error | Camaleon Reserva</title>");
            response.getWriter().println("<style>");
            response.getWriter().println("* { box-sizing: border-box; font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; }");
            response.getWriter().println("body { background-color: #f5f5f5; display: flex; justify-content: center; align-items: center; height: 100vh; margin: 0; }");
            response.getWriter().println(".error-container { background: white; border-radius: 10px; box-shadow: 0 5px 15px rgba(0, 0, 0, 0.1); width: 100%; max-width: 600px; padding: 30px; text-align: center; }");
            response.getWriter().println("h1 { color: #e74c3c; font-size: 24px; margin-bottom: 20px; }");
            response.getWriter().println("p { margin-bottom: 20px; color: #555; }");
            response.getWriter().println("a { display: inline-block; background-color: #15b5b0; color: white; text-decoration: none; padding: 12px 24px; border-radius: 6px; transition: background-color 0.3s; }");
            response.getWriter().println("a:hover { background-color: #109e99; }");
            response.getWriter().println("</style>");
            response.getWriter().println("</head>");
            response.getWriter().println("<body>");
            response.getWriter().println("<div class='error-container'>");
            response.getWriter().println("<h1>Error en el servidor</h1>");
            response.getWriter().println("<p>" + e.getMessage() + "</p>");
            response.getWriter().println("<a href='Elegirmobiliariodereserva.html'>Intentar de nuevo</a>");
            response.getWriter().println("</div>");
            response.getWriter().println("</body>");
            response.getWriter().println("</html>");
        }
    }
}