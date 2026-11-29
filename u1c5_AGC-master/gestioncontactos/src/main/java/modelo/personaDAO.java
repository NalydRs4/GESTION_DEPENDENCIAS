package modelo;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

public class personaDAO {

    // Directorio persistente dentro de los recursos del proyecto.
    private static final String RUTA_DIRECTORIO = "src/main/resources/gestionContactos";
    private static final String NOMBRE_ARCHIVO = "datosContactos.csv";
    private static final String NOMBRE_ARCHIVO_EXPORTACION = "contactos_exportados.csv";
    private static final String NOMBRE_ARCHIVO_EXPORTACION_JSON = "contactos_exportados.json";

    // Locks para sincronización de acceso a archivos y exportación
    private static final Object LOCK_ARCHIVO = new Object();
    private static final Object LOCK_EXPORTACION = new Object();

    private final File archivo;
    private final File archivoExportacion;
    private final File archivoExportacionJSON;
    private persona persona;

    public personaDAO() {
        this(null);
    }

    // Constructor que inicializa el DAO con un objeto persona y prepara los archivos necesarios
    public personaDAO(persona persona) {
        this.persona = persona;
        File directorio = resolverDirectorioCSV();
        if (!directorio.exists() && !directorio.mkdirs()) {
            throw new IllegalStateException("No se pudo crear el directorio CSV: " + directorio.getAbsolutePath());
        }
        this.archivo = new File(directorio, NOMBRE_ARCHIVO);
        this.archivoExportacion = new File(directorio, NOMBRE_ARCHIVO_EXPORTACION);
        this.archivoExportacionJSON = new File(directorio, NOMBRE_ARCHIVO_EXPORTACION_JSON);
        prepararArchivo();
    }

    private File resolverDirectorioCSV() {
        Path actual = Paths.get(System.getProperty("user.dir")).toAbsolutePath().normalize();

        Path directo = actual.resolve(RUTA_DIRECTORIO);
        if (Files.isDirectory(directo) || Files.exists(actual.resolve("pom.xml"))) {
            return directo.toFile();
        }

        Path dentroDelProyecto = actual.resolve("gestioncontactos").resolve(RUTA_DIRECTORIO);
        if (Files.isDirectory(dentroDelProyecto)
                || Files.exists(actual.resolve("gestioncontactos").resolve("pom.xml"))) {
            return dentroDelProyecto.toFile();
        }

        return directo.toFile();
    }

    // Método privado para preparar el archivo de almacenamiento, creando el archivo si no existe
    private void prepararArchivo() {
        synchronized (LOCK_ARCHIVO) {
            if (!archivo.exists()) {
                try {
                    archivo.createNewFile();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    public boolean escribirArchivo() {
        return persona != null && escribirArchivo(this.persona);
    }

    // Método privado para escribir los datos de una persona en el archivo de almacenamiento de manera sincronizada
    public synchronized boolean escribirArchivo(persona nuevaPersona) {
        synchronized (LOCK_ARCHIVO) {
            try (BufferedWriter writer = new BufferedWriter(new FileWriter(archivo, true))) {
                writer.write(nuevaPersona.datosContacto());
                writer.newLine();
                return true;
            } catch (IOException e) {
                e.printStackTrace();
                return false;
            }
        }
    }

    // Método para leer el archivo de almacenamiento y devolver una lista de objetos persona, manejando la sincronización para evitar conflictos de acceso concurrente
    public synchronized List<persona> leerArchivo() throws IOException {
        synchronized (LOCK_ARCHIVO) {
            List<persona> personas = new ArrayList<>();
            if (!archivo.exists() || archivo.length() == 0) {
                return personas;
            }
            try (BufferedReader reader = new BufferedReader(new FileReader(archivo))) {
                String linea;
                while ((linea = reader.readLine()) != null) {
                    String[] datos = linea.split(";");
                    if (datos.length == 5) {
                        personas.add(new persona(
                                datos[0],
                                datos[1],
                                datos[2],
                                datos[3],
                                Boolean.parseBoolean(datos[4])
                        ));
                    }
                }
            }
            return personas;
        }
    }

    // Método para actualizar la lista completa de contactos en el archivo de almacenamiento, sobrescribiendo el contenido existente de manera sincronizada
    public synchronized void actualizarContactos(List<persona> personas) throws IOException {
        synchronized (LOCK_ARCHIVO) {
            try (BufferedWriter writer = new BufferedWriter(new FileWriter(archivo, false))) {
                for (persona p : personas) {
                    writer.write(p.datosContacto());
                    writer.newLine();
                }
            }
        }
    }

    // Método para verificar si un contacto ya existe en el archivo de almacenamiento, comparando nombre, teléfono y correo electrónico de manera sincronizada
    public synchronized boolean existeContacto(persona candidato) throws IOException {
        return estaDuplicado(candidato, leerArchivo());
    }

    // Criterio de duplicado: coincide el nombre, el teléfono o el correo electrónico
    private static boolean estaDuplicado(persona candidato, List<persona> existentes) {
        for (persona p : existentes) {
            boolean mismoNombre = p.getNombre().equalsIgnoreCase(candidato.getNombre());
            boolean mismoTelefono = p.getTelefono().equalsIgnoreCase(candidato.getTelefono());
            boolean mismoEmail = p.getEmail().equalsIgnoreCase(candidato.getEmail());
            if (mismoNombre || mismoTelefono || mismoEmail) {
                return true;
            }
        }
        return false;
    }

    // Método para exportar la lista de contactos a un archivo CSV separado por punto y coma, asegurando que el acceso al archivo de exportación sea seguro mediante sincronización
    public boolean exportarContactosCSV(List<persona> listaExportar) {
        synchronized (LOCK_EXPORTACION) {
            try (BufferedWriter writer = new BufferedWriter(new FileWriter(archivoExportacion, false))) {
                writer.write("Nombre;Telefono;Email;Categoria;Favorito");
                writer.newLine();
                for (persona p : listaExportar) {
                    writer.write(p.datosContacto());
                    writer.newLine();
                }
                return true;
            } catch (IOException e) {
                e.printStackTrace();
                return false;
            }
        }
    }

    public String getRutaExportacion() {
        return archivoExportacion.getAbsolutePath();
    }

    // Serializa la lista de contactos a JSON y la guarda en el destino indicado
    public boolean exportarContactosJSON(List<persona> listaExportar, File destino) {
        synchronized (LOCK_EXPORTACION) {
            try {
                contactoJSON.exportar(listaExportar, destino != null ? destino : archivoExportacionJSON);
                return true;
            } catch (IOException e) {
                e.printStackTrace();
                return false;
            }
        }
    }

    public String getRutaExportacionJSON() {
        return archivoExportacionJSON.getAbsolutePath();
    }

    // Importa contactos desde un archivo JSON externo
    public synchronized resultadoImportacion importarContactosJSON(File origen) throws IOException {
        List<String> errores = new ArrayList<>();
        List<persona> candidatos = contactoJSON.importar(origen, errores);

        synchronized (LOCK_ARCHIVO) {
            List<persona> existentes = leerArchivo();
            List<persona> nuevos = new ArrayList<>();
            int duplicados = 0;

            for (persona candidato : candidatos) {
                if (estaDuplicado(candidato, existentes) || estaDuplicado(candidato, nuevos)) {
                    duplicados++;
                } else {
                    nuevos.add(candidato);
                }
            }

            if (!nuevos.isEmpty()) {
                try (BufferedWriter writer = new BufferedWriter(new FileWriter(archivo, true))) {
                    for (persona p : nuevos) {
                        writer.write(p.datosContacto());
                        writer.newLine();
                    }
                }
            }
            return new resultadoImportacion(nuevos.size(), duplicados, errores.size(), errores);
        }
    }
}