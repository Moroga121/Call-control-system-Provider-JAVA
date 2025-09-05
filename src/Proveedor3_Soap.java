import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.Date;
import java.sql.DriverManager;
import java.sql.SQLException;

import java.sql.Types;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.NodeList;

public class Proveedor3_Soap {

    public static void main(String[] args) {

        final int PUERTO = 9090;

        try (ServerSocket serverSocket = new ServerSocket(PUERTO)) {
            System.out.println("Proveedor 3 escuchando en puerto " + PUERTO);

            while (true) {
                Socket socket = serverSocket.accept();
                System.out.println("Conexión entrante...");

                try (
                        BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                        PrintWriter out = new PrintWriter(socket.getOutputStream(), true)) {

                    // Leer la trama entrante
                    StringBuilder xmlBuilder = new StringBuilder();
                    String linea;
                    while ((linea = in.readLine()) != null && !linea.isEmpty()) {
                        xmlBuilder.append(linea);
                    }

                    String base64Cifrado = xmlBuilder.toString();
                    System.out.println("Trama cifrada recibida (Base64):\n" + base64Cifrado);

                    // Descifrar la trama
                    String clave = "0123456789abcdef";
                    String iv = "abcdef0123456789";
                    String entradaXML = null;
                    Document doc = null;

                    // Intentar parsear directamente como XML
                    try {
                        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
                        DocumentBuilder builder = factory.newDocumentBuilder();
                        InputStream xmlInput = new ByteArrayInputStream(base64Cifrado.getBytes("UTF-8"));
                        doc = builder.parse(xmlInput);
                        entradaXML = base64Cifrado;
                        
                    } catch (Exception parsePlainError) {
                        // Si falla, intentar descifrar
                        try {
                            entradaXML = descifrarAES(base64Cifrado, clave, iv);
                            System.out.println("Trama descifrada:\n" + entradaXML);

                            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
                            DocumentBuilder builder = factory.newDocumentBuilder();
                            InputStream xmlInput = new ByteArrayInputStream(entradaXML.getBytes("UTF-8"));
                            doc = builder.parse(xmlInput);
                        } catch (Exception decryptError) {
                            String error = "{\"estado\": \"ERROR\", \"mensaje\": \"No se pudo procesar la entrada: ni XML válido ni trama cifrada válida.\"}";
                            out.println(error);
                            System.err.println("Error al procesar la entrada:\n" + decryptError.getMessage());
                            return;
                        }

                    }
                    String accion = getTagValue(doc, "accion");

                    if (accion != null && accion.equalsIgnoreCase("agregar_linea")) {
                        String numTel = getTagValue(doc, "numTel");
                        String identificadorTel = getTagValue(doc, "identificadorTel");
                        String identificadorChip = getTagValue(doc, "identificadorChip");
                        String tipo = getTagValue(doc, "tipo");
                        String estado = getTagValue(doc, "estado");

                        Proveedor3_Soap obj_proveedor = new Proveedor3_Soap();
                        String respuesta = obj_proveedor.AgregarLineaTelefonica(numTel, identificadorTel,
                                identificadorChip, tipo, estado);

                        out.println(respuesta);
                        System.out.println("Respuesta enviada:\n" + respuesta);

                    } else if (accion != null && accion.equalsIgnoreCase("eliminar_linea")) {
                        String numTel = getTagValue(doc, "numTel");
                        

                        Proveedor3_Soap obj_proveedor = new Proveedor3_Soap();
                        String respuesta = obj_proveedor.EliminarLineaTelefonica(numTel);

                        out.println(respuesta);
                        System.out.println("Respuesta enviada:\n" + respuesta);

                    } else if (accion != null && accion.equalsIgnoreCase("activar_servicio")) {
                        String numTel = getTagValue(doc, "numTel");
                        String idTel = getTagValue(doc, "identificadorTel");
                        String idChip = getTagValue(doc, "identificadorChip");
                        String tipo = getTagValue(doc, "tipo");
                        String idCliente = getTagValue(doc, "idCliente");
                        String estado = getTagValue(doc, "estado");

                        Proveedor3_Soap obj_proveedor = new Proveedor3_Soap();
                        String respuesta = obj_proveedor.Activar_Desactivar_Linea(numTel, idTel, idChip, tipo,
                                idCliente, estado);

                        out.println(respuesta);
                        System.out.println("Respuesta enviada:\n" + respuesta);

                    } else if (accion != null && accion.equalsIgnoreCase("calculotarifa")) {
                        // Pasar datos a tipo date
                        Date fechaCalculoSql = Date.valueOf(getTagValue(doc, "fechacalculo")); // funcion para pasar a
                                                                                               // Date
                        Date fechaMaximaSql = Date.valueOf(getTagValue(doc, "fechamaxima"));

                        String num = getTagValue(doc, "NumTel");

                        // Llamar al metodo para calculo de la tarifa
                        Proveedor3_Soap obj_proveedor = new Proveedor3_Soap();
                        String respuesta = obj_proveedor.CalcularMontoFacturacion(fechaCalculoSql, fechaMaximaSql, num);

                        out.println(respuesta);
                        System.out.println("Respuesta enviada:\n" + respuesta);

                    }

                    else {
                        String error = "{\"estado\": \"ERROR\", \"mensaje\": \"Acción no permitida\"}";
                        out.println(error);
                        System.out.println("Acción inválida:\n" + error);
                    }

                } catch (Exception ex) {
                    System.err.println("Error al procesar la solicitud:");
                    ex.printStackTrace();
                }

                socket.close();
            }

        } catch (IOException e) {
            System.err.println("Error iniciando el servidor: " + e.getMessage());
        }
    }

    // Método para extraer valores de etiquetas XML
    private static String getTagValue(Document doc, String tag) {
        NodeList list = doc.getElementsByTagName(tag);
        if (list != null && list.getLength() > 0 && list.item(0).getFirstChild() != null) {
            return list.item(0).getTextContent();
        }
        return "";
    }

    // Método Para Agregar Línea Telefónica
    public String AgregarLineaTelefonica(String numTel, String idTel, String idTarjeta, String tipo, String estado) {
        String url = "jdbc:sqlserver://localhost:1433;databaseName=Proyecto_Progra;user=Proveedor;password=Proveedor1;encrypt=true;trustServerCertificate=true";

        try (Connection conn = DriverManager.getConnection(url);
                CallableStatement stmt = conn.prepareCall("{call SP_Registrar_Linea_Telefonica(?, ?, ?, ?, ?, ?)}")) {

            stmt.setLong(1, Long.parseLong(numTel));
            stmt.setString(2, idTel);
            stmt.setString(3, idTarjeta);
            stmt.setString(4, tipo);
            stmt.setString(5, estado);
            stmt.registerOutParameter(6, Types.VARCHAR);

            stmt.execute();

            String resultado = stmt.getString(6);

            return String.format("{\"estado\":\"%s\"}", resultado);

        } catch (SQLException e) {
            return String.format("{\"estado\": \"ERROR\", \"mensaje\": \"%s\"}", e.getMessage().replace("\"", "\\\""));
        }
    }

    public String EliminarLineaTelefonica(String numTel) {
        String url = "jdbc:sqlserver://localhost:1433;databaseName=Proyecto_Progra;user=Proveedor;password=Proveedor1;encrypt=true;trustServerCertificate=true";

        try (Connection conn = DriverManager.getConnection(url);
                CallableStatement stmt = conn.prepareCall("{call SP_Eliminar_Linea_Telefonica(?,?)}")) {

            stmt.setLong(1, Long.parseLong(numTel));
            stmt.registerOutParameter(2, Types.VARCHAR);

            stmt.execute();

            String resultado = stmt.getString(2);

            return String.format("{\"estado\":\"%s\"}", resultado);

        } catch (SQLException e) {
            return String.format("{\"estado\": \"ERROR\", \"mensaje\": \"%s\"}", e.getMessage().replace("\"", "\\\""));
        }
    }

    // Método para activar o desactivar línea

    public String Activar_Desactivar_Linea(String numTel, String idTel, String idChip, String tipo, String idCliente,
            String estado) {

        // Construcción del XML en el formato esperado
        String xmlTrama = "<solicitud>"
                + "<numTel>" + numTel + "</numTel>"
                + "<identificadorTel>" + idTel + "</identificadorTel>"
                + "<identificadorChip>" + idChip + "</identificadorChip>"
                + "<tipo>" + tipo + "</tipo>"
                + "<idCliente>" + idCliente + "</idCliente>"
                + "<estado>" + (estado.equalsIgnoreCase("activar") ? "activo" : "inactivo") + "</estado>"
                + "</solicitud>";

        // Envío del XML al Proveedor (por socket)
        String respuestaProveedor = notificarIdentificador(xmlTrama);
        if (!respuestaProveedor.toLowerCase().contains("ok")) {
            return "{\"estado\":\"Activación fallida\"}";
        }

        // Conexión a la base de datos y ejecución del procedimiento
        String url = "jdbc:sqlserver://localhost:1433;databaseName=Proyecto_Progra;user=Proveedor;password=Proveedor1;encrypt=true;trustServerCertificate=true";

        try (Connection conn = DriverManager.getConnection(url);
                CallableStatement stmt = conn.prepareCall("{call SP_Sctivar_Desactivar_Linea(?, ?, ?, ?, ?, ?, ?)}")) {

            stmt.setLong(1, Long.parseLong(numTel));
            stmt.setString(2, idTel);
            stmt.setString(3, idChip);
            stmt.setString(4, tipo);
            stmt.setString(5, idCliente);
            stmt.setString(6, estado);
            stmt.registerOutParameter(7, Types.VARCHAR);
            stmt.execute();

            String resultado = stmt.getString(7);
            return String.format("{\"estado\":\"%s\"}", resultado);

        } catch (SQLException e) {
            return String.format("{\"estado\":\"ERROR\", \"mensaje\":\"%s\"}", e.getMessage().replace("\"", "\\\""));
        }
    }

    // Método para enviar el XML por socket
    private String notificarIdentificador(String xml) {
        try (Socket socket = new Socket("localhost", 9092);
                BufferedWriter out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream()));
                BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

            out.write(xml + "\n\n"); // enviar XML con doble salto de línea
            out.flush();
            return in.readLine(); // leer respuesta (esperamos "ok")

        } catch (IOException e) {
            return "ERROR";
        }
    }

    // Metofo para calcular monto de pago para telefonos postpago
    public String CalcularMontoFacturacion(Date FechaCalculo, Date FechaMaxima, String Numero) {
        String url = "jdbc:sqlserver://localhost:1433;databaseName=Proyecto_Progra;user=Proveedor;password=Proveedor1;encrypt=true;trustServerCertificate=true";

        try (Connection conn = DriverManager.getConnection(url);
                CallableStatement stmt = conn.prepareCall("{call SP_Calcular_Tarifa_Postpago(?, ?, ?, ?)}")) {

            // Conversión correcta de LocalDateTime a java.sql.Date

            // Parámetros de entrada
            stmt.setLong(1, Long.parseLong(Numero));
            stmt.setDate(2, FechaCalculo);
            stmt.setDate(3, FechaMaxima);

            // Parámetro de salida
            stmt.registerOutParameter(4, Types.VARCHAR);

            // Ejecutar el procedimiento
            stmt.execute();

            String resultado = stmt.getString(4); // índice corregido

            return String.format("{\"estado\":\"%s\"}", resultado);

        } catch (SQLException e) {
            return String.format("{\"estado\": \"ERROR\", \"mensaje\": \"%s\"}", e.getMessage().replace("\"", "\\\""));
        }
    }

    public static String descifrarAES(String base64Texto, String clave, String iv) throws Exception {
        byte[] encryptedBytes = Base64.getDecoder().decode(base64Texto);
        SecretKeySpec secretKey = new SecretKeySpec(clave.getBytes("UTF-8"), "AES");
        IvParameterSpec ivSpec = new IvParameterSpec(iv.getBytes("UTF-8"));

        Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
        cipher.init(Cipher.DECRYPT_MODE, secretKey, ivSpec);

        byte[] decryptedBytes = cipher.doFinal(encryptedBytes);
        return new String(decryptedBytes, "UTF-8");
    }

}
