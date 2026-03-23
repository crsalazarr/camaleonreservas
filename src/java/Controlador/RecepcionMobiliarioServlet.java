package Controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import interfaces.IRecepcion;

import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.sql.DataSource;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import logica.Recepcion;

@WebServlet(name = "RecepcionMobiliarioServlet", urlPatterns = {"/recepcion-mobiliario"})
public class RecepcionMobiliarioServlet extends HttpServlet {

    private IRecepcion recepcion;
    private DataSource dataSource;

    @Override
    public void init() throws ServletException {
        try {
            InitialContext initContext = new InitialContext();
            dataSource = (DataSource) initContext.lookup("java:comp/env/jdbc/miConexion");
            recepcion = new Recepcion(dataSource);
        } catch (NamingException e) {
            throw new ServletException("Error al inicializar el DataSource", e);
        }
    }

    private List<MobiliarioReserva> obtenerMobiliarioPorReserva(int reservaId) throws ServletException {
        List<MobiliarioReserva> lista = new ArrayList<>();
        String sql = "SELECT m.pkidmobiliario, m.nombremobiliario, dr.cantidad, "
                   + "(SELECT IFNULL(SUM(r.cantidadrecibida), 0) FROM recepcion r "
                   + "WHERE r.fkidmobiliario = dr.fkidmobiliario) as cantidad_recibida "
                   + "FROM detallereserva dr "
                   + "JOIN mobiliario m ON dr.fkidmobiliario = m.pkidmobiliario "
                   + "JOIN reserva re ON dr.fkidreserva = re.pkidreserva "
                   + "JOIN estadoreserva er ON re.fkidestadoreserva = er.pkidestadoreserva "
                   + "WHERE dr.fkidreserva = ? "
                   + "AND er.nombreestadoreserva = 'FINALIZADA' "
                   + "HAVING dr.cantidad > cantidad_recibida";

        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            
            ps.setInt(1, reservaId);
            
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    MobiliarioReserva mob = new MobiliarioReserva();
                    mob.pkidMobiliario = rs.getInt("pkidmobiliario");
                    mob.nombreMobiliario = rs.getString("nombremobiliario");
                    mob.cantidadReservada = rs.getInt("cantidad");
                    mob.cantidadRecibida = rs.getInt("cantidad_recibida");
                    lista.add(mob);
                }
            }
        } catch (SQLException e) {
            throw new ServletException("Error al consultar mobiliario por reserva", e);
        }
        
        return lista;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession();
        String reservaIdParam = request.getParameter("reservaId");
        int reservaId = 0;
        boolean mostrarResultados = false;

        if (reservaIdParam != null && !reservaIdParam.trim().isEmpty()) {
            try {
                reservaId = Integer.parseInt(reservaIdParam);
                session.setAttribute("reservaId", reservaId);
                mostrarResultados = true;
            } catch (NumberFormatException e) {
                reservaId = 0;
            }
        }

        List<MobiliarioReserva> listaMobiliario = mostrarResultados ? obtenerMobiliarioPorReserva(reservaId) : null;

        response.setContentType("text/html;charset=UTF-8");
        PrintWriter out = response.getWriter();

        out.println("<!DOCTYPE html><html lang='es'><head><meta charset='UTF-8'>");
        out.println("<meta name='viewport' content='width=device-width, initial-scale=1.0'>");
        out.println("<title>Recepción de Mobiliario | Camaleon Reserva</title>");
        out.println("<style>");
        out.println("body { background-color: #f5f5f5; font-family: 'Segoe UI', sans-serif; padding: 20px; }");
        out.println(".reception-container { background: white; padding: 30px; border-radius: 10px; max-width: 1200px; margin: auto; box-shadow: 0 0 15px rgba(0,0,0,0.1); }");
        out.println(".title { font-size: 22px; font-weight: bold; text-align: center; color: #333; margin-bottom: 30px; }");
        out.println(".search-section { display: flex; justify-content: center; gap: 10px; margin-bottom: 20px; }");
        out.println(".search-section input { padding: 10px; width: 300px; border: 1px solid #ccc; border-radius: 5px; }");
        out.println(".search-section button { background-color: #15b5b0; border: none; padding: 10px; border-radius: 5px; cursor: pointer; }");
        out.println(".client-info { text-align: center; margin-bottom: 20px; color: #333; font-size: 16px; }");
        out.println(".table-header, .table-row { display: grid; grid-template-columns: 2fr 1fr 1fr 2fr 1fr 1fr; gap: 10px; margin-bottom: 10px; }");
        out.println(".table-header { font-weight: bold; background: #eee; padding: 10px; }");
        out.println(".table-row { align-items: center; padding: 10px; background: #fafafa; border-radius: 5px; }");
        out.println("input, select { width: 100%; padding: 8px; border: 1px solid #ccc; border-radius: 5px; }");
        out.println(".upload-btn { background-color: #15b5b0; color: white; padding: 8px; border: none; border-radius: 5px; cursor: pointer; }");
        out.println(".button-group { text-align: center; margin-top: 20px; }");
        out.println(".button-group button { background-color: #15b5b0; color: white; padding: 12px 20px; border: none; border-radius: 5px; margin: 5px; cursor: pointer; }");
        out.println(".report-btn { background-color: #FF7043; }");
        out.println(".error-message { background-color: #FFCDD2; color: #B71C1C; padding: 10px; border-radius: 5px; margin-bottom: 15px; text-align: center; }");
        out.println("</style>");
        out.println("</head><body><div class='reception-container'>");

        out.println("<div class='title'>RECEPCIÓN DE MOBILIARIO</div>");

        if (request.getAttribute("error") != null) {
            out.println("<div class='error-message'>" + request.getAttribute("error") + "</div>");
        }

        out.println("<form method='get' action='" + request.getContextPath() + "/recepcion-mobiliario'>");
        out.printf("<div class='search-section'><input type='text' name='reservaId' placeholder='ID de Reserva' value='%s'>", 
                reservaIdParam != null ? reservaIdParam : "");
        out.println("<button type='submit'><img src='https://cdn-icons-png.flaticon.com/512/622/622669.png' alt='Buscar' width='20'></button></div></form>");

        if (mostrarResultados && (listaMobiliario == null || listaMobiliario.isEmpty())) {
            out.println("<p style='text-align:center; color:#999;'>No se encontró mobiliario pendiente de recepción para esta reserva o la reserva no está finalizada.</p>");
        } else if (mostrarResultados) {
            out.printf("<div class='client-info'>ID de Reserva: %d</div>", reservaId);
            out.println("<form method='post' action='" + request.getContextPath() + "/recepcion-mobiliario'>");
            out.println("<input type='hidden' name='reservaId' value='" + reservaId + "'>");
            out.println("<div class='table-header'><div>Artículo</div><div>Recibido</div><div>Condición</div><div>Observación</div><div>Imágenes</div><div>Dañado</div></div>");
            
            listaMobiliario.forEach(m -> {
                int pendiente = m.cantidadReservada - m.cantidadRecibida;
                out.println("<div class='table-row'>");
                out.printf("<div>%s (Reservado: %d, Pendiente: %d)</div>", 
                        m.nombreMobiliario, m.cantidadReservada, pendiente);
                out.printf("<div><input type='number' name='cantidadRecibida_%d' min='1' max='%d' required></div>", 
                        m.pkidMobiliario, pendiente);
                out.printf("<div><select name='condicion_%d'><option value='Perfecto'>Perfecto</option><option value='Levemente dañado'>Levemente dañado</option><option value='Muy dañado'>Muy dañado</option></select></div>", 
                        m.pkidMobiliario);
                out.printf("<div><input type='text' name='observacion_%d' placeholder='Observación'></div>", 
                        m.pkidMobiliario);
                out.println("<div><button type='button' class='upload-btn'>Subir Imagen</button></div>");
                out.printf("<div><input type='number' name='cantidadDaniada_%d' min='0' max='%d' value='0'></div>", 
                        m.pkidMobiliario, pendiente);
                out.println("</div>");
            });
            
            out.println("<div class='button-group'>");
            out.println("<button type='button' class='report-btn'>REPORTAR PROBLEMA</button>");
            out.println("<button type='submit'>CONFIRMAR RECEPCIÓN</button>");
            out.println("</div></form>");
        }

        out.println("</div></body></html>");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("reservaId") == null) {
            response.sendRedirect(request.getContextPath() + "/recepcion-mobiliario");
            return;
        }

        int reservaId = (int) session.getAttribute("reservaId");
        Map<String, String[]> paramMap = request.getParameterMap();

        for (String key : paramMap.keySet()) {
            if (key.startsWith("cantidadRecibida_")) {
                try {
                    int id = Integer.parseInt(key.substring("cantidadRecibida_".length()));
                    int cantidadRecibida = Integer.parseInt(request.getParameter(key));
                    String condicion = request.getParameter("condicion_" + id);
                    String observacion = request.getParameter("observacion_" + id);
                    String cantidadDaniadaParam = request.getParameter("cantidadDaniada_" + id);
                    int cantidadDaniada = 0;

                    if (cantidadDaniadaParam != null && !cantidadDaniadaParam.isEmpty()) {
                        cantidadDaniada = Integer.parseInt(cantidadDaniadaParam);
                    }

                    String resultado = recepcion.actualizarRecepcionMobiliario(
                            id, reservaId, cantidadRecibida, condicion, observacion, cantidadDaniada);

                    if (!"OK".equals(resultado)) {
                        request.setAttribute("error", "Error al actualizar mobiliario ID " + id + ": " + resultado);
                    }
                } catch (NumberFormatException e) {
                    request.setAttribute("error", "Error en formato de número: " + e.getMessage());
                } catch (Exception e) {
                    request.setAttribute("error", "Error inesperado: " + e.getMessage());
                    e.printStackTrace();
                }
            }
        }

        if (request.getAttribute("error") != null) {
            doGet(request, response);
            return;
        }

        response.sendRedirect(request.getContextPath() + "/recepcion-mobiliario?reservaId=" + reservaId);
    }

    private static class MobiliarioReserva {
        public int pkidMobiliario;
        public String nombreMobiliario;
        public int cantidadReservada;
        public int cantidadRecibida;
    }
}