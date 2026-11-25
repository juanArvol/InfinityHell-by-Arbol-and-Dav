package Display.Settings;

import Display.State.Resolution;
import java.awt.*;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * DisplayDetector — detecta resoluciones nativas y capacidades del sistema.
 *
 * ── RESPONSABILIDAD ───────────────────────────────────────────────────────
 * Detecta automáticamente:
 *   - Resolución nativa del monitor principal
 *   - Resolución nativa de todos los monitores disponibles
 *   - Resoluciones soportadas por el sistema
 *   - Aspect ratio del monitor principal
 *
 * Esta clase permite que el juego se adapte inteligentemente a cualquier
 * dispositivo sin hardcodear resoluciones.
 *
 * ── USO ───────────────────────────────────────────────────────────────────
 * 
 * Detección automática del monitor principal:
 *   Resolution nativeRes = DisplayDetector.getPrimaryNativeResolution();
 *
 * Detección de un monitor específico:
 *   Resolution nativeRes = DisplayDetector.getNativeResolution(monitorIndex);
 *
 * Obtener todas las resoluciones soportadas:
 *   List<Resolution> supported = DisplayDetector.getSupportedResolutions();
 *
 * ── THREADING ─────────────────────────────────────────────────────────────
 * Thread-safe: todos los métodos consultan GraphicsEnvironment que es
 * thread-safe para lectura. No hay estado mutable.
 */
public final class DisplayDetector {

    private static final Logger LOG =
        Logger.getLogger(DisplayDetector.class.getName());

    // ── Resoluciones predefinidas comunes ─────────────────────────────────
    // Estas son las resoluciones "estándar" que siempre estarán disponibles
    // independientemente de lo que el sistema soporte.
    private static final List<Resolution> STANDARD_RESOLUTIONS = List.of(
        new Resolution(640, 360),     // 16:9 pequeña
        new Resolution(800, 450),     // 16:9 pequeña alternativa
        new Resolution(960, 540),     // 16:9 media
        new Resolution(1280, 720),    // 720p HD
        new Resolution(1600, 900),    // 900p
        new Resolution(1920, 1080),   // 1080p Full HD
        new Resolution(2560, 1440),   // 1440p QHD
        new Resolution(3840, 2160)    // 4K UHD
    );

    // Constructor privado - clase utilitaria
    private DisplayDetector() {}

    // ── API pública ───────────────────────────────────────────────────────

    /**
     * Retorna la resolución nativa del monitor principal.
     * Esta es la resolución óptima para fullscreen en el monitor principal.
     *
     * @return resolución nativa del monitor principal
     */
    public static Resolution getPrimaryNativeResolution() {
        return getNativeResolution(0);
    }

    /**
     * Retorna la resolución nativa del monitor especificado.
     *
     * @param monitorIndex índice del monitor (0 = principal)
     * @return resolución nativa del monitor, o 1920x1080 si no se puede detectar
     */
    public static Resolution getNativeResolution(int monitorIndex) {
        try {
            GraphicsDevice[] devices = GraphicsEnvironment
                .getLocalGraphicsEnvironment()
                .getScreenDevices();
            
            if (devices.length == 0) {
                LOG.warning("DisplayDetector: no graphics devices found, using fallback 1920x1080");
                return new Resolution(1920, 1080);
            }
            
            int index = Math.max(0, Math.min(monitorIndex, devices.length - 1));
            GraphicsDevice device = devices[index];
            
            DisplayMode currentMode = device.getDisplayMode();
            int width = currentMode.getWidth();
            int height = currentMode.getHeight();
            
            LOG.info(String.format(
                "DisplayDetector: detected native resolution for monitor %d: %dx%d",
                index, width, height
            ));
            
            return new Resolution(width, height);
            
        } catch (Exception e) {
            LOG.warning("DisplayDetector: failed to detect native resolution: " + e.getMessage());
            return new Resolution(1920, 1080);
        }
    }

    /**
     * Retorna todas las resoluciones soportadas por el sistema.
     * Combina las resoluciones estándar con las resoluciones nativas detectadas.
     *
     * @return lista de resoluciones soportadas, ordenadas de menor a mayor
     */
    public static List<Resolution> getSupportedResolutions() {
        Set<Resolution> resolutions = new HashSet<>(STANDARD_RESOLUTIONS);
        
        try {
            GraphicsDevice[] devices = GraphicsEnvironment
                .getLocalGraphicsEnvironment()
                .getScreenDevices();
            
            // Agregar resoluciones nativas de todos los monitores
            for (GraphicsDevice device : devices) {
                DisplayMode currentMode = device.getDisplayMode();
                Resolution nativeRes = new Resolution(
                    currentMode.getWidth(),
                    currentMode.getHeight()
                );
                resolutions.add(nativeRes);
                
                // También agregar otras resoluciones disponibles del device
                DisplayMode[] modes = device.getDisplayModes();
                for (DisplayMode mode : modes) {
                    // Solo agregar resoluciones razonables (mínimo 640x360)
                    if (mode.getWidth() >= 640 && mode.getHeight() >= 360) {
                        resolutions.add(new Resolution(mode.getWidth(), mode.getHeight()));
                    }
                }
            }
            
        } catch (Exception e) {
            LOG.warning("DisplayDetector: failed to detect supported resolutions: " + e.getMessage());
        }
        
        // Convertir a lista y ordenar
        List<Resolution> sortedResolutions = new ArrayList<>(resolutions);
        sortedResolutions.sort((r1, r2) -> {
            int pixels1 = r1.width * r1.height;
            int pixels2 = r2.width * r2.height;
            return Integer.compare(pixels1, pixels2);
        });
        
        LOG.info("DisplayDetector: detected " + sortedResolutions.size() + " supported resolutions");
        return sortedResolutions;
    }

    /**
     * Retorna las resoluciones estándar predefinidas.
     * Estas son independientes del hardware y siempre están disponibles.
     *
     * @return lista de resoluciones estándar
     */
    public static List<Resolution> getStandardResolutions() {
        return new ArrayList<>(STANDARD_RESOLUTIONS);
    }

    /**
     * Retorna el aspect ratio del monitor principal.
     *
     * @return aspect ratio (ej: 1.777 para 16:9, 1.6 para 16:10)
     */
    public static float getPrimaryAspectRatio() {
        Resolution nativeRes = getPrimaryNativeResolution();
        return (float) nativeRes.width / nativeRes.height;
    }

    /**
     * Encuentra la mejor resolución del juego para el monitor actual.
     * Busca una resolución estándar que se ajuste bien al aspect ratio nativo.
     *
     * @return mejor resolución de juego para el monitor actual
     */
    public static Resolution getBestGameResolution() {
        Resolution nativeRes = getPrimaryNativeResolution();
        float nativeAspect = (float) nativeRes.width / nativeRes.height;
        
        // Buscar la resolución estándar más cercana al aspect ratio nativo
        // y que no exceda el 80% de la resolución nativa (para rendimiento)
        Resolution bestMatch = STANDARD_RESOLUTIONS.get(2); // default 720p
        float bestScore = Float.MAX_VALUE;
        
        int maxPixels = (int) (nativeRes.width * nativeRes.height * 0.8f);
        
        for (Resolution res : STANDARD_RESOLUTIONS) {
            float aspect = (float) res.width / res.height;
            float aspectDiff = Math.abs(aspect - nativeAspect);
            int pixels = res.width * res.height;
            
            // Si excede el 80% de la resolución nativa, penalizar
            if (pixels > maxPixels) {
                aspectDiff += 1.0f;
            }
            
            if (aspectDiff < bestScore) {
                bestScore = aspectDiff;
                bestMatch = res;
            }
        }
        
        LOG.info(String.format(
            "DisplayDetector: best game resolution for %dx%d monitor: %dx%d (aspect diff: %.3f)",
            nativeRes.width, nativeRes.height,
            bestMatch.width, bestMatch.height,
            bestScore
        ));
        
        return bestMatch;
    }

    /**
     * Retorna información sobre todos los monitores disponibles.
     *
     * @return lista de información de monitores
     */
    public static List<MonitorInfo> getAllMonitors() {
        List<MonitorInfo> monitors = new ArrayList<>();
        
        try {
            GraphicsDevice[] devices = GraphicsEnvironment
                .getLocalGraphicsEnvironment()
                .getScreenDevices();
            
            for (int i = 0; i < devices.length; i++) {
                GraphicsDevice device = devices[i];
                DisplayMode mode = device.getDisplayMode();
                Rectangle bounds = device.getDefaultConfiguration().getBounds();
                
                monitors.add(new MonitorInfo(
                    i,
                    device.getIDstring(),
                    new Resolution(mode.getWidth(), mode.getHeight()),
                    bounds.x,
                    bounds.y,
                    device.isFullScreenSupported()
                ));
            }
            
        } catch (Exception e) {
            LOG.warning("DisplayDetector: failed to get monitor info: " + e.getMessage());
        }
        
        return monitors;
    }

    /**
     * Verifica si una resolución es soportada por el sistema.
     *
     * @param resolution resolución a verificar
     * @return true si la resolución es soportada
     */
    public static boolean isResolutionSupported(Resolution resolution) {
        List<Resolution> supported = getSupportedResolutions();
        return supported.contains(resolution);
    }

    /**
     * Encuentra la resolución soportada más cercana a la deseada.
     *
     * @param desired resolución deseada
     * @return resolución soportada más cercana
     */
    public static Resolution findClosestSupportedResolution(Resolution desired) {
        List<Resolution> supported = getSupportedResolutions();
        
        if (supported.isEmpty()) {
            return new Resolution(1920, 1080);
        }
        
        Resolution closest = supported.get(0);
        int minDiff = Integer.MAX_VALUE;
        
        for (Resolution res : supported) {
            int diff = Math.abs(res.width - desired.width) + Math.abs(res.height - desired.height);
            if (diff < minDiff) {
                minDiff = diff;
                closest = res;
            }
        }
        
        return closest;
    }

    // ── Clase auxiliar: MonitorInfo ───────────────────────────────────────

    /**
     * Información sobre un monitor del sistema.
     */
    public static final class MonitorInfo {
        public final int index;
        public final String id;
        public final Resolution nativeResolution;
        public final int x;
        public final int y;
        public final boolean supportsFullscreen;

        public MonitorInfo(int index, String id, Resolution nativeResolution,
                          int x, int y, boolean supportsFullscreen) {
            this.index = index;
            this.id = id;
            this.nativeResolution = nativeResolution;
            this.x = x;
            this.y = y;
            this.supportsFullscreen = supportsFullscreen;
        }

        @Override
        public String toString() {
            return String.format(
                "Monitor %d [%s]: %dx%d at (%d,%d)%s",
                index, id,
                nativeResolution.width, nativeResolution.height,
                x, y,
                supportsFullscreen ? "" : " (no fullscreen support)"
            );
        }
    }
}
