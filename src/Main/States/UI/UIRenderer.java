package Main.States.UI;

import java.awt.*;

/**
 * UIRenderer — Helpers estáticos para renderizado de UI de alta calidad.
 *
 * ──────────────────────────────────────────────────────────────────────────
 * PROPÓSITO
 *
 * Centraliza la configuración de RenderingHints y el renderizado de elementos
 * UI comunes (títulos, secciones, texto) para evitar duplicación de código
 * entre diferentes states (SettingsState, MenuState, PauseState, etc.).
 *
 * ──────────────────────────────────────────────────────────────────────────
 * USO
 *
 * Al inicio del draw() de un state con UI:
 *
 *   Graphics2D g = frame.getLayerGraphics(LayerIndex.WORLD_BACKGROUND);
 *   UIRenderer.applyUIHints(g);  // ✅ Configurar hints de calidad
 *
 * Para renderizar elementos:
 *
 *   UIRenderer.renderTitle(g, "SETTINGS", y, layout, Color.WHITE);
 *   UIRenderer.renderSection(g, "DISPLAY", y, layout, Color.CYAN);
 *
 * ──────────────────────────────────────────────────────────────────────────
 * RENDERING HINTS
 *
 * UI de menús usa:
 *   - Antialiasing ON (texto suave)
 *   - Text antialiasing ON (legibilidad)
 *   - Rendering QUALITY (no SPEED)
 *
 * Esto contrasta con el pixel-art del juego (GameState) que usa NEAREST_NEIGHBOR.
 */
public final class UIRenderer {
    
    private UIRenderer() {}  // Utility class, no instanciar
    
    /**
     * Aplica RenderingHints optimizados para UI de alta calidad.
     *
     * Debe llamarse al inicio del draw() de cualquier state con UI.
     * Configura antialiasing completo para texto y formas.
     *
     * @param g contexto gráfico a configurar
     */
    public static void applyUIHints(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
    }
    
    /**
     * Crea una fuente escalada basada en el UILayout.
     *
     * El tamaño base se escala proporcionalmente a la resolución actual.
     * Garantiza un tamaño mínimo de 5px para evitar fuentes ilegibles.
     *
     * @param name nombre de la fuente (ej: "Arial")
     * @param style estilo (Font.PLAIN, Font.BOLD, Font.ITALIC)
     * @param baseSize tamaño en la resolución de referencia
     * @param layout layout con factor de escala actual
     * @return fuente escalada
     */
    public static Font createScaledFont(String name, int style, int baseSize, UILayout layout) {
        int scaledSize = layout.scaleSize(baseSize);
        return new Font(name, style, Math.max(5, scaledSize));
    }
    
    /**
     * Renderiza un título grande centrado horizontalmente.
     *
     * Uso típico: título principal del menú.
     *
     * @param g contexto gráfico
     * @param title texto del título
     * @param y coordenada Y donde renderizar
     * @param layout layout para centrado
     * @param color color del texto
     */
    public static void renderTitle(Graphics2D g, String title, int y, UILayout layout, Color color) {
        Font titleFont = createScaledFont("Arial", Font.BOLD, 32, layout);
        g.setFont(titleFont);
        g.setColor(color);
        int titleWidth = g.getFontMetrics().stringWidth(title);
        g.drawString(title, layout.centerX(titleWidth), y);
    }
    
    /**
     * Renderiza un encabezado de sección centrado.
     *
     * Uso típico: separadores de categorías en menú de settings.
     *
     * @param g contexto gráfico
     * @param title texto de la sección
     * @param y coordenada Y donde renderizar
     * @param layout layout para centrado
     * @param color color del texto
     */
    public static void renderSection(Graphics2D g, String title, int y, UILayout layout, Color color) {
        Font sectionFont = createScaledFont("Arial", Font.BOLD, 24, layout);
        g.setFont(sectionFont);
        g.setColor(color);
        int titleWidth = g.getFontMetrics().stringWidth(title);
        g.drawString(title, layout.centerX(titleWidth), y);
    }
    
    /**
     * Renderiza texto normal centrado horizontalmente.
     *
     * Uso típico: instrucciones, hints, mensajes informativos.
     *
     * @param g contexto gráfico
     * @param text texto a renderizar
     * @param y coordenada Y donde renderizar
     * @param layout layout para centrado
     * @param color color del texto
     */
    public static void renderCenteredText(Graphics2D g, String text, int y, UILayout layout, Color color) {
        Font normalFont = createScaledFont("Arial", Font.PLAIN, 18, layout);
        g.setFont(normalFont);
        g.setColor(color);
        int textWidth = g.getFontMetrics().stringWidth(text);
        g.drawString(text, layout.centerX(textWidth), y);
    }
    
    /**
     * Renderiza texto pequeño centrado horizontalmente.
     *
     * Uso típico: footer con instrucciones, créditos, versión.
     *
     * @param g contexto gráfico
     * @param text texto a renderizar
     * @param y coordenada Y donde renderizar
     * @param layout layout para centrado
     * @param color color del texto
     */
    public static void renderSmallText(Graphics2D g, String text, int y, UILayout layout, Color color) {
        Font smallFont = createScaledFont("Arial", Font.PLAIN, 14, layout);
        g.setFont(smallFont);
        g.setColor(color);
        int textWidth = g.getFontMetrics().stringWidth(text);
        g.drawString(text, layout.centerX(textWidth), y);
    }
    
    /**
     * Renderiza un fondo sólido cubriendo toda el área virtual.
     *
     * Debe llamarse primero en draw() para limpiar el frame anterior.
     *
     * @param g contexto gráfico
     * @param layout layout con dimensiones virtuales
     * @param color color del fondo
     */
    public static void renderBackground(Graphics2D g, UILayout layout, Color color) {
        g.setColor(color);
        g.fillRect(0, 0, layout.getVirtualWidth(), layout.getVirtualHeight());
    }
}
