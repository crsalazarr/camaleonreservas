package Controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import interfaces.IReserva;
import java.io.IOException;
import java.sql.Date;
import java.sql.Time;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import logica.Reserva;

@WebServlet(name = "GuardarReservaServlet", urlPatterns = {"/GuardarReservaServlet"})
public class GuardarReservaServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession();
        Integer cedulaUsuario = (Integer) session.getAttribute("cedulaUsuario");
        
        if (cedulaUsuario == null) {
            response.sendRedirect(request.getContextPath() + "/Login.html");
            return;
        }

        try {
            // Validación y obtención de parámetros
            String fechaInicioStr = validarParametro(request, "fechainicoreserva");
            String fechaFinStr = validarParametro(request, "fechafinreserva");
            String horaInicioStr = validarParametro(request, "horainioreserva");
            String horaFinStr = validarParametro(request, "horafinreserva");
            String idEventoStr = validarParametro(request, "fkidevento");

            // Conversión a tipos SQL
            SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");
            SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss");

            Date fechaInicio = new Date(dateFormat.parse(fechaInicioStr).getTime());
            Date fechaFin = new Date(dateFormat.parse(fechaFinStr).getTime());
            Time horaInicio = new Time(timeFormat.parse(horaInicioStr).getTime());
            Time horaFin = new Time(timeFormat.parse(horaFinStr).getTime());
            int fkidevento = Integer.parseInt(idEventoStr);

            // Validación lógica de fechas
            if (fechaInicio.after(fechaFin)) {
                throw new IllegalArgumentException("La fecha de inicio no puede ser posterior a la fecha final");
            }
            if (fechaInicio.equals(fechaFin) && horaInicio.after(horaFin)) {
                throw new IllegalArgumentException("La hora de inicio no puede ser posterior a la hora final");
            }

            // Inserción en BD
            IReserva eReserva = new Reserva();
            // Estado por defecto: 4 (asumiendo que es "pendiente" o similar)
            String resultado = eReserva.insertarReserva(fechaInicio, fechaFin, 
                                                    cedulaUsuario, 4, fkidevento);

            if (!"OK".equals(resultado)) {
                throw new ServletException(resultado);
            }

            // Guardar en sesión
            session.setAttribute("fechaHoraInicio", fechaInicioStr + " " + horaInicioStr);
            session.setAttribute("fechaHoraFin", fechaFinStr + " " + horaFinStr);

            // Redirección exitosa
            response.sendRedirect(request.getContextPath() + "/confirmar-reserva");

        } catch (ParseException e) {
            manejarError(request, response, session, "Formato de fecha/hora inválido. Use YYYY-MM-DD para fechas y HH:MM:SS para horas.", e);
        } catch (NumberFormatException e) {
            manejarError(request, response, session, "El ID de evento debe ser un número válido", e);
        } catch (IllegalArgumentException | ServletException e) {
            manejarError(request, response, session, e.getMessage(), e);
        } catch (Exception e) {
            manejarError(request, response, session, "Error interno del sistema. Por favor, intente nuevamente.", e);
        }
    }

    private String validarParametro(HttpServletRequest request, String paramName) throws ServletException {
        String value = request.getParameter(paramName);
        if (value == null || value.trim().isEmpty()) {
            throw new ServletException("El campo " + paramName + " es requerido");
        }
        return value.trim();
    }

    private void manejarError(HttpServletRequest request, HttpServletResponse response, 
                            HttpSession session, String mensaje, Exception e) throws IOException {
        e.printStackTrace();
        session.setAttribute("errorReserva", mensaje);
        response.sendRedirect(request.getContextPath() + "/Tiempodereserva.html");
    }
}