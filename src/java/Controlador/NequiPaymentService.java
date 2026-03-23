package Controlador;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.json.JSONObject;

public class NequiPaymentService {
    private static final String NEQUI_API_URL = "https://api.nequi.com/payments/v1/-services-paymentservice-generatecodeqr";
    private static final String API_KEY = "tu_api_key_de_nequi";
    private static final String CLIENT_ID = "tu_client_id";
    private static final String CLIENT_SECRET = "tu_client_secret";
    
    public boolean procesarPagoNequi(String telefono, double monto, String referencia, String descripcion) {
        try {
            // Validar parámetros
            if (telefono == null || telefono.length() != 10 || !telefono.matches("\\d+")) {
                throw new IllegalArgumentException("Número de teléfono Nequi inválido");
            }
            
            if (monto <= 0) {
                throw new IllegalArgumentException("Monto debe ser mayor a cero");
            }
            
            if (referencia == null || referencia.isEmpty()) {
                throw new IllegalArgumentException("Referencia de pago inválida");
            }
            
            // Convertir monto a formato Nequi (sin decimales, multiplicado por 100)
            int montoNequi = (int) (monto * 100);
            
            // Crear el cuerpo de la solicitud JSON
            JSONObject requestBody = new JSONObject();
            JSONObject message = new JSONObject();
            JSONObject request = new JSONObject();
            
            request.put("phoneNumber", telefono);
            request.put("code", "NIT");
            request.put("value", montoNequi);
            request.put("reference", referencia);
            request.put("description", descripcion);
            
            message.put("Request", request);
            requestBody.put("Message", message);
            
            // Crear cliente HTTP
            HttpClient client = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_2)
                .build();
            
            // Crear solicitud HTTP
            HttpRequest httpRequest = HttpRequest.newBuilder()
                .uri(URI.create(NEQUI_API_URL))
                .header("Content-Type", "application/json")
                .header("Authorization", "Basic " + 
                    java.util.Base64.getEncoder().encodeToString((CLIENT_ID + ":" + CLIENT_SECRET).getBytes()))
                .header("x-api-key", API_KEY)
                .POST(HttpRequest.BodyPublishers.ofString(requestBody.toString()))
                .build();
            
            // Enviar solicitud y obtener respuesta
            HttpResponse<String> response = client.send(httpRequest, HttpResponse.BodyHandlers.ofString());
            
            // Verificar la respuesta
            if (response.statusCode() == 200) {
                JSONObject responseJson = new JSONObject(response.body());
                return responseJson.optJSONObject("ResponseMessage")
                    .optJSONObject("ResponseHeader")
                    .optJSONObject("Status")
                    .optBoolean("success", false);
            } else {
                System.err.println("Error en API Nequi. Código: " + response.statusCode() + 
                                 ", Respuesta: " + response.body());
                return false;
            }
            
        } catch (Exception e) {
            System.err.println("Error al procesar pago Nequi: " + e.getMessage());
            return false;
        }
    }
    
    public boolean verificarEstadoPago(String referenciaPago) {
        try {
            // Implementar lógica para verificar estado del pago en Nequi
            // Esto depende de la API de Nequi
            // Por ahora simulamos que el pago fue exitoso
            return true;
        } catch (Exception e) {
            System.err.println("Error al verificar estado de pago: " + e.getMessage());
            return false;
        }
    }
}