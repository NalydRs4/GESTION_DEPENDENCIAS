package vista;

import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.FlatDarculaLaf;
import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLightLaf;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.icons.FlatAbstractIcon;
import com.formdev.flatlaf.icons.FlatSearchIcon;
import com.formdev.flatlaf.util.UIScale;
import controlador.logica_ventana;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.axis.CategoryAxis;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.renderer.category.BarRenderer;
import org.jfree.chart.renderer.category.StandardBarPainter;
import org.jfree.data.category.DefaultCategoryDataset;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.net.URL;
import java.text.MessageFormat;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.MissingResourceException;
import java.util.ResourceBundle;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

public class ventana extends JFrame {

    private static final int COL_CATEGORIA = 3;
    private static final String[] IDIOMAS = {"es", "en", "qu"};

    // Componentes públicos: los utiliza logica_ventana
    public JPanel contentPane, panelContactos, panelEstadisticas;
    public JTabbedPane tabbedPane;
    public JTextField txt_nombres, txt_telefono, txt_email, txt_buscar;
    public JCheckBox chb_favorito;
    public JComboBox<String> cmb_categoria, cmb_idioma;
    public JButton btn_add, btn_modificar, btn_eliminar, btn_limpiar, btn_exportar;
    public JButton btn_exportarJSON, btn_importarJSON;
    public JTable tbl_contactos;
    public DefaultTableModel modeloTabla;
    public JProgressBar prg_carga;
    public JLabel lbl_notificacion;
    public ResourceBundle textos;
    public JLabel lbl_totalContactos;
    public JTextArea txt_distribucionCategoria;
    public final Font fuentePrincipal = UIManager.getFont("Label.font");
    public final Font fuenteNegrita = fuentePrincipal.deriveFont(Font.BOLD);
    private Map<String, Color> coloresCategoria;
    private final DefaultCategoryDataset datosGrafica = new DefaultCategoryDataset();
    private final Map<String, JLabel> filasCategoria = new LinkedHashMap<>();

    public static void main(String[] args) {
        instalarTema();
        EventQueue.invokeLater(() -> new ventana(Locale.forLanguageTag("es-ES")).setVisible(true));
    }

    private static void instalarTema() {
        // Personalización global: sobrevive a cambios de tema y se aplica antes de crear la UI
        FlatLaf.setGlobalExtraDefaults(Map.of(
                "Button.arc", "999",
                "Component.arc", "999",
                "TextComponent.arc", "999",
                "ProgressBar.arc", "999"));

        // Barra de título 
        JFrame.setDefaultLookAndFeelDecorated(true);
        JDialog.setDefaultLookAndFeelDecorated(true);

        // Intenta usar el tema oscuro, si falla usa el tema claro
        if (!FlatDarkLaf.setup()) {
            System.err.println("No se pudo inicializar FlatDarkLaf");
        }
    }

    public ventana(Locale localizacion) {
        this.textos = ResourceBundle.getBundle("textos", localizacion);
        configurarVentana();
        inicializarPaneles(localizacion);
        new logica_ventana(this);
    }

    // Estructura principal
    private void configurarVentana() {
        setTitle(textos.getString("app.titulo"));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(px(1050), px(680));
        setMinimumSize(new Dimension(px(900), px(560)));
        setLocationRelativeTo(null);

        contentPane = new JPanel(new BorderLayout());
        contentPane.setBorder(new EmptyBorder(px(10), px(10), px(10), px(10)));
        setContentPane(contentPane);

        tabbedPane = new JTabbedPane();
        contentPane.add(tabbedPane, BorderLayout.CENTER);
    }

    private void inicializarPaneles(Locale localizacion) {
        panelContactos = new JPanel(new BorderLayout(px(10), px(10)));
        panelContactos.add(crearPanelFormulario(localizacion), BorderLayout.NORTH);
        panelContactos.add(crearPanelTabla(), BorderLayout.CENTER);
        panelContactos.add(crearPanelSur(), BorderLayout.SOUTH);
        tabbedPane.addTab(textos.getString("tab.contactos"), panelContactos);

        panelEstadisticas = crearPanelEstadisticas();
        tabbedPane.addTab(textos.getString("tab.estadisticas"), panelEstadisticas);
    }

    // Formulario y botones
    private JPanel crearPanelFormulario(Locale localizacion) {
        JPanel panel = new JPanel(new GridBagLayout());

        txt_nombres = new JTextField(20);
        txt_telefono = new JTextField(20);
        txt_email = new JTextField(20);

        chb_favorito = negrita(new JCheckBox(textos.getString("chk.favorito")));
        chb_favorito.setHorizontalAlignment(SwingConstants.CENTER);

        cmb_categoria = new JComboBox<>(new String[]{
            textos.getString("cmb.categoria.defecto"),
            textos.getString("cat.familia"),
            textos.getString("cat.amigos"),
            textos.getString("cat.trabajo")
        });

        cmb_idioma = new JComboBox<>(new String[]{"Español", "English", "Kichwa"});
        cmb_idioma.setSelectedIndex(indiceIdioma(localizacion));

        agregarFila(panel, 0, textos.getString("lbl.nombres"), txt_nombres);
        agregarFila(panel, 1, textos.getString("lbl.telefono"), txt_telefono);
        agregarFila(panel, 2, textos.getString("lbl.email"), txt_email);
        panel.add(chb_favorito, celda(0, 3, 0));
        panel.add(cmb_categoria, celda(1, 3, 1));
        agregarFila(panel, 4, textos.getString("lbl.idioma"), cmb_idioma);

        GridBagConstraints gbcBotones = celda(2, 0, 0);
        gbcBotones.gridheight = 5;
        gbcBotones.fill = GridBagConstraints.BOTH;
        panel.add(crearPanelBotones(), gbcBotones);

        return panel;
    }

    private JPanel crearPanelBotones() {
        btn_add = crearBoton(textos.getString("btn.agregar"), "iconos/add.png");
        btn_modificar = crearBoton(textos.getString("btn.modificar"), "iconos/edit.png");
        btn_eliminar = crearBoton(textos.getString("btn.eliminar"), "iconos/delete.png");
        btn_limpiar = crearBoton(textos.getString("btn.limpiar"), "iconos/clear.png");
        btn_exportar = crearBoton(obtenerTexto("btn.exportar", "EXPORTAR CSV"), "iconos/export.png");
        btn_exportarJSON = crearBoton(obtenerTexto("btn.exportarJson", "EXPORTAR JSON"), "iconos/export.png");
        btn_importarJSON = crearBoton(obtenerTexto("btn.importarJson", "IMPORTAR JSON"), "iconos/add.png");

        JPanel panel = new JPanel(new GridLayout(0, 1, px(5), px(5)));
        for (JButton boton : new JButton[]{btn_add, btn_modificar, btn_eliminar, btn_limpiar,
                btn_exportar, btn_exportarJSON, btn_importarJSON}) {
            panel.add(boton);
        }
        return panel;
    }

    // Tabla
    private JScrollPane crearPanelTabla() {
        String[] columnas = {
            textos.getString("tbl.nombre"),
            textos.getString("tbl.telefono"),
            textos.getString("tbl.email"),
            textos.getString("tbl.categoria"),
            textos.getString("tbl.favorito")
        };

        modeloTabla = new DefaultTableModel(null, columnas) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        coloresCategoria = Map.of(
                textos.getString("cat.familia"), new Color(193, 225, 193),
                textos.getString("cat.amigos"), new Color(137, 207, 240),
                textos.getString("cat.trabajo"), new Color(255, 240, 225));

        tbl_contactos = new JTable(modeloTabla);
        tbl_contactos.setRowHeight(px(26));
        tbl_contactos.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tbl_contactos.setDefaultRenderer(Object.class, new RenderizadorCategoria());

        // El encabezado conserva el estilo de FlatLaf
        if (tbl_contactos.getTableHeader().getDefaultRenderer() instanceof DefaultTableCellRenderer cabecera) {
            cabecera.setHorizontalAlignment(SwingConstants.CENTER);
        }

        return new JScrollPane(tbl_contactos);
    }

    // Colorea las filas según su categoría y respeta los colores de selección del tema
    private class RenderizadorCategoria extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            if (!isSelected) {
                int filaModelo = table.convertRowIndexToModel(row);
                Color fondo = coloresCategoria.get(
                        String.valueOf(table.getModel().getValueAt(filaModelo, COL_CATEGORIA)));
                if (fondo != null) {
                    c.setBackground(fondo);
                    c.setForeground(Color.BLACK); 
                }
            }
            return c;
        }
    }

    // Búsqueda, notificaciones y progreso
    private JPanel crearPanelSur() {
        txt_buscar = new JTextField(40);
        txt_buscar.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON, new FlatSearchIcon());
        txt_buscar.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);

        JPanel panelBusqueda = new JPanel(new FlowLayout(FlowLayout.CENTER));
        panelBusqueda.add(negrita(new JLabel(textos.getString("lbl.buscar"))));
        panelBusqueda.add(txt_buscar);

        lbl_notificacion = negrita(new JLabel(" "));
        lbl_notificacion.setHorizontalAlignment(SwingConstants.CENTER);

        prg_carga = new JProgressBar();
        prg_carga.setStringPainted(true);

        JPanel panelEstado = new JPanel(new BorderLayout(px(3), px(3)));
        panelEstado.add(lbl_notificacion, BorderLayout.NORTH);
        panelEstado.add(prg_carga, BorderLayout.SOUTH);

        JPanel panelSur = new JPanel(new BorderLayout(px(5), px(5)));
        panelSur.add(panelBusqueda, BorderLayout.CENTER);
        panelSur.add(panelEstado, BorderLayout.SOUTH);
        return panelSur;
    }

    // Estadísticas
    private JPanel crearPanelEstadisticas() {
        JLabel lblTitulo = new JLabel(textos.getString("est.autor"));
        lblTitulo.putClientProperty(FlatClientProperties.STYLE_CLASS, "h3");

        lbl_totalContactos = new JLabel(textoTotal(0));
        lbl_totalContactos.putClientProperty(FlatClientProperties.STYLE_CLASS, "h2");

        txt_distribucionCategoria = new JTextArea(textoDistribucion() + "\n");

        JLabel lblDistribucion = new JLabel(textoDistribucion(), SwingConstants.CENTER);

        // Una fila centrada por categoría, con el icono del color de su categoría
        JPanel panelCategorias = new JPanel(new GridLayout(0, 1, 0, px(6)));
        panelCategorias.setOpaque(false);
        filasCategoria.clear();
        String[] claves = {"cat.familia", "cat.amigos", "cat.trabajo"};
        TipoIcono[] tipos = {TipoIcono.FAMILIA, TipoIcono.AMIGOS, TipoIcono.TRABAJO};
        for (int i = 0; i < claves.length; i++) {
            String categoria = textos.getString(claves[i]);
            JLabel fila = new JLabel(categoria + ": 0", new IconoCategoria(tipos[i], coloresCategoria.get(categoria)),
                    SwingConstants.CENTER);
            fila.setIconTextGap(px(8));
            filasCategoria.put(categoria, fila);
            panelCategorias.add(fila);
        }

        JPanel info = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(px(10), px(10), px(10), px(10));
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.anchor = GridBagConstraints.CENTER;

        for (JComponent componente : new JComponent[]{lblTitulo, lbl_totalContactos, lblDistribucion, panelCategorias}) {
            info.add(componente, gbc);
            gbc.gridy++;
        }

        // La gráfica se redibuja cada vez que cambia el texto de distribución
        txt_distribucionCategoria.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                sincronizarGrafica();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                sincronizarGrafica();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                sincronizarGrafica();
            }
        });

        JPanel panel = new JPanel(new BorderLayout(px(10), px(10)));
        panel.setBorder(new EmptyBorder(px(10), px(10), px(10), px(10)));
        panel.add(info, BorderLayout.WEST);
        panel.add(crearGrafica(), BorderLayout.CENTER);
        sincronizarGrafica(); 
        return panel;
    }


    // Gráfica (JFreeChart)
    private ChartPanel crearGrafica() {
        JFreeChart grafica = ChartFactory.createBarChart(
                textos.getString("est.graficaTitulo"),
                null, null, datosGrafica, PlotOrientation.VERTICAL, false, true, false);

        // Colores y fuentes tomados del tema activo de FlatLaf
        Color fondo = colorTema("Panel.background", Color.WHITE);
        Color texto = colorTema("Label.foreground", Color.BLACK);
        Color lineas = colorTema("Component.borderColor", Color.GRAY);

        grafica.setBackgroundPaint(fondo);
        grafica.getTitle().setPaint(texto);
        grafica.getTitle().setFont(fuenteNegrita.deriveFont(fuenteNegrita.getSize2D() + 2f));

        CategoryPlot plot = grafica.getCategoryPlot();
        plot.setBackgroundPaint(fondo);
        plot.setOutlineVisible(false);
        plot.setRangeGridlinePaint(lineas);

        CategoryAxis ejeX = plot.getDomainAxis();
        NumberAxis ejeY = (NumberAxis) plot.getRangeAxis();
        ejeY.setStandardTickUnits(NumberAxis.createIntegerTickUnits()); // solo enteros
        for (var eje : new org.jfree.chart.axis.Axis[]{ejeX, ejeY}) {
            eje.setTickLabelFont(fuentePrincipal);
            eje.setTickLabelPaint(texto);
            eje.setAxisLinePaint(lineas);
            eje.setTickMarkPaint(lineas);
        }

        // Cada barra usa el mismo color que las filas de su categoría en la tabla
        BarRenderer renderizador = new BarRenderer() {
            @Override
            public java.awt.Paint getItemPaint(int fila, int columna) {
                Color color = coloresCategoria.get(String.valueOf(datosGrafica.getColumnKey(columna)));
                return color != null ? color : super.getItemPaint(fila, columna);
            }
        };
        renderizador.setBarPainter(new StandardBarPainter()); // sin degradado
        renderizador.setShadowVisible(false);
        renderizador.setMaximumBarWidth(0.2);
        plot.setRenderer(renderizador);

        ChartPanel panelGrafica = new ChartPanel(grafica);
        panelGrafica.setBackground(fondo);
        panelGrafica.setDomainZoomable(false);
        panelGrafica.setRangeZoomable(false);
        panelGrafica.setPopupMenu(null);
        return panelGrafica;
    }

    
    // Actualiza la gráfica con el número de contactos por categoría.

    public void actualizarGrafica(Map<String, Integer> conteo) {
        String serie = textos.getString("est.serie");
        for (String categoria : new String[]{
            textos.getString("cat.familia"),
            textos.getString("cat.amigos"),
            textos.getString("cat.trabajo")}) {
            datosGrafica.setValue(conteo.getOrDefault(categoria, 0), serie, categoria);
        }
    }

    // Lee las líneas "Categoría: N" de la distribución y actualiza la gráfica con esos valores
    private void sincronizarGrafica() {
        Map<String, Integer> conteo = new HashMap<>();
        for (String linea : txt_distribucionCategoria.getText().split("\\R")) {
            int i = linea.lastIndexOf(':');
            if (i <= 0) {
                continue;
            }
            try {
                conteo.put(linea.substring(0, i).trim(), Integer.parseInt(linea.substring(i + 1).trim()));
            } catch (NumberFormatException e) {

            }
        }
        filasCategoria.forEach((categoria, fila) ->
                fila.setText(categoria + ": " + conteo.getOrDefault(categoria, 0)));
        actualizarGrafica(conteo);
    }


    // Iconos de categoría
    private enum TipoIcono { FAMILIA, AMIGOS, TRABAJO }

    private static final class IconoCategoria extends FlatAbstractIcon {

        private final TipoIcono tipo;

        IconoCategoria(TipoIcono tipo, Color color) {
            super(20, 20, color != null ? color : Color.GRAY);
            this.tipo = tipo;
        }

        @Override
        protected void paintIcon(Component c, Graphics2D g) {
            switch (tipo) {
                case FAMILIA -> {
                    persona(g, 3.5, 9, 2.2, 5.5, 8);  
                    persona(g, 16.5, 9, 2.2, 5.5, 8);  
                    persona(g, 10, 5.5, 3.2, 7.5, 12); 
                }
                case AMIGOS -> {
                    persona(g, 5.5, 6, 3, 8, 12);
                    persona(g, 14.5, 6, 3, 8, 12);
                }
                case TRABAJO -> maletin(c, g);
            }
        }

        private static void persona(Graphics2D g, double cx, double cyCabeza, double radio,
                double anchoTorso, double alto) {
            g.fill(new Ellipse2D.Double(cx - radio, cyCabeza - radio, radio * 2, radio * 2));
            double yTorso = cyCabeza + radio + 1;
            double altoTorso = Math.min(alto - (yTorso - (cyCabeza - radio)) + 1, 20 - yTorso);
            g.fill(new RoundRectangle2D.Double(cx - anchoTorso / 2, yTorso, anchoTorso, altoTorso, 4, 4));
        }

        private static void maletin(Component c, Graphics2D g) {
            Stroke original = g.getStroke();
            g.setStroke(new BasicStroke(1.8f));
            g.draw(new RoundRectangle2D.Double(7, 3, 6, 4.5, 2, 2)); 
            g.setStroke(original);
            g.fill(new RoundRectangle2D.Double(1.5, 6, 17, 11.5, 3, 3)); 

            g.setColor(c != null && c.getBackground() != null ? c.getBackground() : Color.DARK_GRAY);
            g.fill(new RoundRectangle2D.Double(1.5, 10.5, 17, 1.4, 0, 0));
            g.fill(new RoundRectangle2D.Double(8.5, 9.5, 3, 3.4, 1, 1));
        }
    }

    private static Color colorTema(String clave, Color porDefecto) {
        Color color = UIManager.getColor(clave);
        return color != null ? color : porDefecto;
    }

    private static int px(int valor) {
        return UIScale.scale(valor);
    }

    // Texto en negrita relativo a la fuente del tema
    private static <T extends JComponent> T negrita(T componente) {
        componente.putClientProperty(FlatClientProperties.STYLE, "font: bold");
        return componente;
    }

    private static GridBagConstraints celda(int x, int y, double pesoX) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = x;
        gbc.gridy = y;
        gbc.weightx = pesoX;
        gbc.insets = new Insets(px(5), px(5), px(5), px(5));
        gbc.fill = GridBagConstraints.HORIZONTAL;
        return gbc;
    }

    private static void agregarFila(JPanel panel, int fila, String etiqueta, JComponent campo) {
        JLabel label = negrita(new JLabel(etiqueta, SwingConstants.CENTER));
        panel.add(label, celda(0, fila, 0));
        panel.add(campo, celda(1, fila, 1));
    }

    private JButton crearBoton(String texto, String rutaIcono) {
        JButton boton = negrita(new JButton(texto));
        boton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        URL recurso = ventana.class.getResource("/" + rutaIcono);
        if (recurso != null) {
            boton.setIcon(new ImageIcon(recurso));
        } else {
            System.err.println("No se pudo cargar el icono: " + rutaIcono);
        }
        return boton;
    }

    // Texto de "Total de contactos: N" en el idioma actual. Úsalo desde el controlador
    public String textoTotal(int total) {
        return MessageFormat.format(textos.getString("est.total"), total);
    }

    // Encabezado de "Distribución por Categoría:" en el idioma actual. Úsalo desde el controlador
    public String textoDistribucion() {
        return textos.getString("est.distribucion");
    }

    // Devuelve el texto del ResourceBundle o un valor por defecto si la clave no existe
    private String obtenerTexto(String clave, String valorPorDefecto) {
        try {
            return textos.getString(clave);
        } catch (MissingResourceException e) {
            return valorPorDefecto;
        }
    }

    private static int indiceIdioma(Locale localizacion) {
        return Math.max(0, Arrays.asList(IDIOMAS).indexOf(localizacion.getLanguage()));
    }
}