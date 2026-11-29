package modelo;

import java.util.List;

/**
 * Resumen de una importación de contactos.
 *
 * @param importados contactos nuevos agregados al almacenamiento
 * @param duplicados contactos omitidos por coincidir (nombre, teléfono o email) con uno existente
 * @param invalidos  registros omitidos por datos incompletos o incorrectos
 * @param errores    detalle de los registros inválidos
 */
public record resultadoImportacion(int importados, int duplicados, int invalidos, List<String> errores) {
}