package modelo;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;


public final class contactoJSON {

    // Límite de tamaño para evitar cargar en memoria archivos enormes por error
    private static final long TAMANIO_MAXIMO_BYTES = 10L * 1024 * 1024;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private contactoJSON() {
    }


    // Convierte la lista de contactos a un texto JSON con la categoría normalizada
    public static String serializar(List<persona> contactos) {
        List<persona> copia = new ArrayList<>(contactos.size());
        for (persona p : contactos) {
            String categoria = normalizarCategoria(p.getCategoria());
            copia.add(new persona(
                    p.getNombre(),
                    p.getTelefono(),
                    p.getEmail(),
                    categoria != null ? categoria : p.getCategoria(),
                    p.isFavorito()));
        }
        return GSON.toJson(copia);
    }

    // Escribe la lista de contactos en un archivo JSON
    public static void exportar(List<persona> contactos, File destino) throws IOException {
        File padre = destino.getAbsoluteFile().getParentFile();
        if (padre != null && !padre.exists() && !padre.mkdirs()) {
            throw new IOException("No se pudo crear el directorio: " + padre.getAbsolutePath());
        }
        Files.writeString(destino.toPath(), serializar(contactos), StandardCharsets.UTF_8);
    }

    // Deserialización
    public static List<persona> deserializar(String json, List<String> errores) throws IOException {
        if (json != null && !json.isEmpty() && json.charAt(0) == '\uFEFF') {
            json = json.substring(1); 
        }
        if (json == null || json.isBlank()) {
            throw new IOException("El archivo JSON está vacío.");
        }

        JsonElement raiz;
        try {
            raiz = JsonParser.parseString(json);
        } catch (JsonParseException e) {
            throw new IOException("El archivo no contiene un JSON válido.", e);
        }

        JsonArray registros;
        if (raiz.isJsonArray()) {
            registros = raiz.getAsJsonArray();
        } else if (raiz.isJsonObject()
                && raiz.getAsJsonObject().has("contactos")
                && raiz.getAsJsonObject().get("contactos").isJsonArray()) {
            registros = raiz.getAsJsonObject().getAsJsonArray("contactos");
        } else {
            throw new IOException(
                    "Formato no reconocido: se esperaba un arreglo de contactos o un objeto con la propiedad \"contactos\".");
        }

        List<persona> validos = new ArrayList<>();
        int numero = 0;
        for (JsonElement elemento : registros) {
            numero++;
            String motivo = null;
            persona p = null;
            if (!elemento.isJsonObject()) {
                motivo = "no es un objeto";
            } else {
                try {
                    p = GSON.fromJson(elemento, persona.class);
                    motivo = validar(p, elemento.getAsJsonObject());
                } catch (JsonParseException e) {
                    motivo = "tipos de datos incorrectos";
                }
            }
            if (motivo == null) {
                validos.add(limpiar(p));
            } else {
                errores.add("Registro #" + numero + ": " + motivo + ".");
            }
        }
        return validos;
    }

    // Lee un archivo JSON (UTF-8) y devuelve los contactos válidos que contiene
    public static List<persona> importar(File origen, List<String> errores) throws IOException {
        if (origen == null || !origen.isFile()) {
            throw new IOException("El archivo seleccionado no existe.");
        }
        if (origen.length() > TAMANIO_MAXIMO_BYTES) {
            throw new IOException("El archivo supera el tamaño máximo permitido (10 MB).");
        }
        return deserializar(Files.readString(origen.toPath(), StandardCharsets.UTF_8), errores);
    }


    // Devuelve el motivo del rechazo, o null si el registro es válido
    private static String validar(persona p, JsonObject original) {
        if (p == null) {
            return "registro vacío";
        }
        String[] campos = {"nombre", "telefono", "email", "categoria"};
        String[] valores = {p.getNombre(), p.getTelefono(), p.getEmail(), p.getCategoria()};
        for (int i = 0; i < campos.length; i++) {
            String v = valores[i] == null ? "" : valores[i].trim();
            if (v.isEmpty()) {
                return "falta el campo '" + campos[i] + "'";
            }
            if (v.indexOf(';') >= 0 || v.indexOf('\n') >= 0 || v.indexOf('\r') >= 0) {
                return "el campo '" + campos[i] + "' contiene caracteres no permitidos (; o saltos de línea)";
            }
        }
        if (normalizarCategoria(p.getCategoria()) == null) {
            return "categoría desconocida '" + p.getCategoria().trim() + "' (use Familia, Amigos o Trabajo)";
        }
        return null;
    }

    // Devuelve una copia con los textos recortados y la categoría normalizada
    private static persona limpiar(persona p) {
        return new persona(
                p.getNombre().trim(),
                p.getTelefono().trim(),
                p.getEmail().trim(),
                normalizarCategoria(p.getCategoria()),
                p.isFavorito());
    }


    public static String normalizarCategoria(String categoria) {
        if (categoria == null) {
            return null;
        }
        switch (categoria.trim().toLowerCase()) {
            case "familia":
            case "family":
            case "ayllu":
                return "Familia";
            case "amigos":
            case "friends":
            case "masiykuna":
                return "Amigos";
            case "trabajo":
            case "work":
            case "llamkay":
                return "Trabajo";
            default:
                return null;
        }
    }
}