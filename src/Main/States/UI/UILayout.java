package Main.States.UI;

/**
 * UILayout — Sistema de coordenadas responsivo para interfaces de usuario.
 *
 * ──────────────────────────────────────────────────────────────────────────
 * PROBLEMA QUE RESUELVE
 *
 * Antes: coordenadas hardcodeadas que se rompían al cambiar resolución
 *   int y = Math.round(virtualHeight * 0.26f);  // ⚠️ No escala proporcionalmente
 *
 * Ahora: coordenadas relativas que mantienen proporciones
 *   int y = layout.relativeY(0.26f);  // ✅ Escala correctamente
 *
 * ──────────────────────────────────────────────────────────────────────────
 * USO
 *
 * Crear instancia con la resolución virtual ACTUAL del frame:
 *
 *   UILayout layout = new UILayout(virtualWidth, virtualHeight, 720);
 *
 * El tercer parámetro (720) es la resolución de REFERENCIA sobre la cual
 * se diseñó el layout original. Todo se escala proporcionalmente desde esa base.
 *
 * Coordenadas absolutas → relativas:
 *   - Tamaños: scaleSize(400) en lugar de "400"
 *   - Posiciones Y: relativeY(0.26f) en lugar de "virtualHeight * 0.26f"
 *   - Centrado X: centerX(width) en lugar de "(virtualWidth - width) / 2"
 *
 * ──────────────────────────────────────────────────────────────────────────
 * GARANTÍAS
 *
 * - Crear nueva instancia en cada frame garantiza que esté sincronizada
 * - Idempotente: mismos parámetros → mismos resultados
 * - Thread-safe: sin estado mutable
 */
public final class UILayout {
    private final int virtualWidth;
    private final int virtualHeight;
    private final float baseScale;
    
    /**
     * Crea un layout responsivo basado en la resolución actual y una referencia.
     *
     * @param virtualWidth      ancho virtual actual
     * @param virtualHeight     alto virtual actual
     * @param referenceHeight   alto de referencia sobre el que se diseñó (ej: 720)
     */
    public UILayout(int virtualWidth, int virtualHeight, int referenceHeight) {
        this.virtualWidth = virtualWidth;
        this.virtualHeight = virtualHeight;
        this.baseScale = virtualHeight / (float) referenceHeight;
    }
    
    /**
     * Escala un tamaño base proporcionalmente a la resolución actual.
     *
     * Ejemplo: scaleSize(400) con 1080p → 600px (1080/720 * 400)
     *
     * @param baseSize tamaño en la resolución de referencia
     * @return tamaño escalado, mínimo 1
     */
    public int scaleSize(int baseSize) {
        return Math.max(1, Math.round(baseSize * baseScale));
    }
    
    /**
     * Calcula una posición Y relativa al alto total.
     *
     * Ejemplo: relativeY(0.26f) → 26% del alto actual
     *
     * @param percentage porcentaje del alto (0.0 a 1.0)
     * @return coordenada Y absoluta
     */
    public int relativeY(float percentage) {
        return Math.round(virtualHeight * percentage);
    }
    
    /**
     * Calcula una posición X relativa al ancho total.
     *
     * Ejemplo: relativeX(0.5f) → 50% del ancho actual (centro)
     *
     * @param percentage porcentaje del ancho (0.0 a 1.0)
     * @return coordenada X absoluta
     */
    public int relativeX(float percentage) {
        return Math.round(virtualWidth * percentage);
    }
    
    /**
     * Centra horizontalmente un elemento de un ancho dado.
     *
     * @param width ancho del elemento a centrar
     * @return coordenada X para centrado perfecto
     */
    public int centerX(int width) {
        return (virtualWidth - width) / 2;
    }
    
    /**
     * Centra verticalmente un elemento de un alto dado.
     *
     * @param height alto del elemento a centrar
     * @return coordenada Y para centrado perfecto
     */
    public int centerY(int height) {
        return (virtualHeight - height) / 2;
    }
    
    /**
     * Retorna el ancho virtual actual.
     */
    public int getVirtualWidth() {
        return virtualWidth;
    }
    
    /**
     * Retorna el alto virtual actual.
     */
    public int getVirtualHeight() {
        return virtualHeight;
    }
    
    /**
     * Retorna el factor de escala actual respecto a la referencia.
     */
    public float getScale() {
        return baseScale;
    }
}
