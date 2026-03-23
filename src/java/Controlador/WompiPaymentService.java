package Controlador;

import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.util.Base64;

public class WompiPaymentService {
    private static final String PUBLIC_KEY = "pub_prod_V0XJWvKwGHBSJUT2NNwpQW6evClpoVmc";
    private static final String PRIVATE_KEY = "prv_prod_O8ScBI6XSo3qssHsWPy2zqtGJwEpq1E8";
    private static final String BASE_URL = "https://api.wompi.co/v1";
    private static final String CHECKOUT_URL = "https://checkout.wompi.co/l/";
    private static final String WEBHOOK_SECRET = "prod_integrity_vvmwdnWt1UojcipoWdPfXQLAbALA0wlm";
    
    public static class WompiApiException extends Exception {
        private final int statusCode;
        
        public WompiApiException(String message, int statusCode) {
            super(message);
            this.statusCode = statusCode;
        }
        
        public int getStatusCode() {
            return statusCode;
        }
    }

    public String createPaymentLink(double amount, String reference, String description, 
                                  String customerEmail, boolean singleUse) throws WompiApiException {
        try {
            URL url = new URL(BASE_URL + "/payment_links");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("Accept", "application/json");
            conn.setRequestProperty("Authorization", "Bearer " + PRIVATE_KEY);
            conn.setDoOutput(true);

            JSONObject requestBody = new JSONObject();
            requestBody.put("name", "Reserva #" + reference);
            requestBody.put("description", description);
            requestBody.put("single_use", singleUse);
            requestBody.put("collect_shipping", false);
            requestBody.put("currency", "COP");
            requestBody.put("amount_in_cents", (int)(amount * 100));
            requestBody.put("reference", reference);

            JSONObject customerData = new JSONObject();
            customerData.put("email", customerEmail);
            customerData.put("full_name", "Cliente");
            requestBody.put("customer_data", customerData);

            JSONObject redirectUrls = new JSONObject();
            redirectUrls.put("success", "https://tudominio.com/tucontexto/pago-exitoso");
            redirectUrls.put("failure", "https://tudominio.com/tucontexto/pago-fallido");
            redirectUrls.put("pending", "https://tudominio.com/tucontexto/pago-pendiente");
            requestBody.put("redirect_urls", redirectUrls);

            try(OutputStream os = conn.getOutputStream()) {
                byte[] input = requestBody.toString().getBytes(StandardCharsets.UTF_8);
                os.write(input, 0, input.length);
            }

            int responseCode = conn.getResponseCode();
            if (responseCode == HttpURLConnection.HTTP_CREATED) {
                try(BufferedReader br = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                    StringBuilder response = new StringBuilder();
                    String responseLine;
                    while ((responseLine = br.readLine()) != null) {
                        response.append(responseLine.trim());
                    }
                    
                    JSONObject jsonResponse = new JSONObject(response.toString());
                    JSONObject data = jsonResponse.getJSONObject("data");
                    
                    if (data.has("id")) {
                        String paymentLinkId = data.getString("id");
                        return CHECKOUT_URL + paymentLinkId;
                    } else {
                        throw new WompiApiException("No se encontró el ID del payment link", 0);
                    }
                }
            } else {
                try(BufferedReader br = new BufferedReader(
                    new InputStreamReader(conn.getErrorStream(), StandardCharsets.UTF_8))) {
                    StringBuilder errorResponse = new StringBuilder();
                    String responseLine;
                    while ((responseLine = br.readLine()) != null) {
                        errorResponse.append(responseLine.trim());
                    }
                    
                    throw new WompiApiException("Error " + responseCode + ": " + errorResponse.toString(), responseCode);
                }
            }
        } catch (Exception e) {
            throw new WompiApiException("Error creando link: " + e.getMessage(), 0);
        }
    }

    public boolean validateWebhookSignature(String payload, String signature) {
        try {
            if (signature == null || payload == null) {
                return false;
            }

            Mac sha256_HMAC = Mac.getInstance("HmacSHA256");
            SecretKeySpec secret_key = new SecretKeySpec(WEBHOOK_SECRET.getBytes(), "HmacSHA256");
            sha256_HMAC.init(secret_key);

            byte[] hashBytes = sha256_HMAC.doFinal(payload.getBytes());
            String calculatedSignature = Base64.getEncoder().encodeToString(hashBytes);

            return calculatedSignature.equals(signature);
        } catch (Exception e) {
            System.err.println("Error validating webhook signature: " + e.getMessage());
            return false;
        }
    }

    public JSONObject getTransactionInfo(String transactionId) throws WompiApiException {
        try {
            URL url = new URL(BASE_URL + "/transactions/" + transactionId);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setRequestProperty("Accept", "application/json");
            conn.setRequestProperty("Authorization", "Bearer " + PUBLIC_KEY);

            int responseCode = conn.getResponseCode();
            if (responseCode == HttpURLConnection.HTTP_OK) {
                try(BufferedReader br = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                    StringBuilder response = new StringBuilder();
                    String responseLine;
                    while ((responseLine = br.readLine()) != null) {
                        response.append(responseLine.trim());
                    }
                    
                    return new JSONObject(response.toString());
                }
            } else {
                try(BufferedReader br = new BufferedReader(
                    new InputStreamReader(conn.getErrorStream(), StandardCharsets.UTF_8))) {
                    StringBuilder errorResponse = new StringBuilder();
                    String responseLine;
                    while ((responseLine = br.readLine()) != null) {
                        errorResponse.append(responseLine.trim());
                    }
                    
                    throw new WompiApiException("Error " + responseCode + ": " + errorResponse.toString(), responseCode);
                }
            }
        } catch (Exception e) {
            throw new WompiApiException("Error getting transaction: " + e.getMessage(), 0);
        }
    }
}