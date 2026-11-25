package Main.States;

import Display.Managers.DisplayManager;
import Display.Settings.ResolutionManager;
import Display.Settings.ScalingMode;
import Display.State.DisplayMode;
import Display.State.Resolution;
import Display.Surface.LayerIndex;
import Display.Surface.RenderFrame;
import Display.ViewportInfo;
import Inputs.KeyBoard;
import Inputs.MouseInput;
import Main.States.UI.UILayout;
import Main.States.UI.UIRenderer;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

/**
 * SettingsState — Menú de configuración responsive con scroll vertical automático.
 * 
 * ──────────────────────────────────────────────────────────────────────────
 * MEJORAS DE LAYOUT v2.0
 * 
 * ✅ Sistema de scroll vertical cuando el contenido excede la pantalla
 * ✅ Espaciados consistentes y proporcionales usando UILayout
 * ✅ Layout dinámico que ajusta posiciones basándose en contenido previo
 * ✅ Mejor manejo de dropdowns para evitar solapamientos
 * ✅ Responsive completo en todas las resoluciones (720p, 1080p, 1440p, 4K)
 * 
 * ──────────────────────────────────────────────────────────────────────────
 */
public final class SettingsState implements State {

    private final DisplayManager displayManager;
    private final ResolutionManager resolutionManager;
    private final MouseInput mouseInput;
    private final KeyBoard keyBoard;
    private final Runnable onExitCallback;
    
    private boolean leftButtonWasPressed = false;
    private boolean needsButtonRecreation = false;
    
    private int virtualWidth;
    private int virtualHeight;
    
    // Sistema de scroll
    private int scrollOffset = 0;
    private int contentHeight = 0;
    private int maxScrollOffset = 0;
    private static final int SCROLL_SPEED = 30;
    
    private ScalingMode currentScalingMode = ScalingMode.INTEGER_SCALE;
    private DisplayMode currentDisplayMode = DisplayMode.WINDOWED;
    
    // Selector de resolución con flechas
    private UIButton resolutionLeftArrow;
    private UIButton resolutionRightArrow;
    private int currentResolutionIndex = 0;
    
    // Dropdown para scaling mode
    private UIButton scalingModeButton;
    private boolean scalingDropdownOpen = false;
    private List<UIButton> scalingDropdownButtons = new ArrayList<>();
    
    // Color picker para letterbox bars
    private UIButton fillColorButton;
    private boolean fillColorDropdownOpen = false;
    private List<UIButton> fillColorDropdownButtons = new ArrayList<>();
    private Color currentFillColor = Color.BLACK;
    
    // Color picker para background del framebuffer
    private UIButton backgroundColorButton;
    private boolean backgroundColorDropdownOpen = false;
    private List<UIButton> backgroundColorDropdownButtons = new ArrayList<>();
    private Color currentBackgroundColor = Color.WHITE;
    
    private UIButton toggleFullscreenButton;
    private UIButton backButton;
    private UIButton hoveredButton = null;
    
    private Font titleFont;
    private Font sectionFont;
    private Font normalFont;
    private Font smallFont;
    
    private static final Color BG_COLOR = new Color(20, 20, 30);
    private static final Color BUTTON_COLOR = new Color(60, 60, 70);
    private static final Color BUTTON_HOVER = new Color(80, 80, 100);
    private static final Color BUTTON_ACTIVE = new Color(100, 180, 100);
    private static final Color TEXT_COLOR = new Color(220, 220, 220);
    private static final Color ACCENT_COLOR = new Color(100, 200, 255);
    
    public SettingsState(DisplayManager displayManager, 
                         ResolutionManager resolutionManager,
                         KeyBoard keyBoard,
                         MouseInput mouseInput,
                         Runnable onExitCallback) {
        this.displayManager = displayManager;
        this.resolutionManager = resolutionManager;
        this.keyBoard = keyBoard;
        this.mouseInput = mouseInput;
        this.virtualWidth = displayManager.getVirtualWidth();
        this.virtualHeight = displayManager.getVirtualHeight();
        this.onExitCallback = onExitCallback;
        
        this.currentDisplayMode = displayManager.getMode();
        this.currentScalingMode = displayManager.getScalingMode();
        
        // Obtener el color de relleno actual del viewport
        ViewportInfo viewport = displayManager.getViewport();
        if (viewport != null && !viewport.fillAreas.isEmpty()) {
            this.currentFillColor = viewport.fillAreas.get(0).color;
        }
        
        // El background color se mantiene como está (WHITE por defecto)
        // No hay forma de leerlo del DisplayManager, así que usamos el default
        
        createFonts();
        createButtons();
    }
    
    @Override
    public void onEnter() {
        virtualWidth = displayManager.getVirtualWidth();
        virtualHeight = displayManager.getVirtualHeight();
        currentDisplayMode = displayManager.getMode();
        currentScalingMode = displayManager.getScalingMode();
        
        // Actualizar color de relleno
        ViewportInfo viewport = displayManager.getViewport();
        if (viewport != null && !viewport.fillAreas.isEmpty()) {
            currentFillColor = viewport.fillAreas.get(0).color;
        }
        
        // El background color se mantiene como está configurado
        
        // Resetear scroll
        scrollOffset = 0;
        
        createFonts();
        createButtons();
        leftButtonWasPressed = false;
    }
    
    @Override
    public void onExit() {
    }
    
    @Override
    public void update(Main.TemporalContext temporalContext) {
        keyBoard.update();
        
        // Manejar scroll con rueda del mouse
        int wheelRotation = mouseInput.getWheelRotation();
        if (wheelRotation != 0) {
            scrollOffset += wheelRotation * SCROLL_SPEED; // ✅ Invertido: + en lugar de -
            
            // Clampear scroll
            if (scrollOffset < 0) {
                scrollOffset = 0;
            } else if (scrollOffset > maxScrollOffset) {
                scrollOffset = maxScrollOffset;
            }
        }
        
        mouseInput.flushEvents();
        
        // Actualizar dimensiones virtuales si cambiaron
        int newVirtualWidth = displayManager.getVirtualWidth();
        int newVirtualHeight = displayManager.getVirtualHeight();
        
        if (newVirtualWidth != virtualWidth || newVirtualHeight != virtualHeight) {
            virtualWidth = newVirtualWidth;
            virtualHeight = newVirtualHeight;
            scrollOffset = 0; // Resetear scroll al cambiar resolución
            createFonts();
            createButtons();
        }
        
        // Refrescar el estado actual para sincronizar con F11 y cambios externos
        DisplayMode newDisplayMode = displayManager.getMode();
        ScalingMode newScalingMode = displayManager.getScalingMode();
        
        if (newDisplayMode != currentDisplayMode || newScalingMode != currentScalingMode) {
            currentDisplayMode = newDisplayMode;
            currentScalingMode = newScalingMode;
            needsButtonRecreation = true;
        }
        
        // Mouse hover - coordenadas virtuales con scroll offset
        float mouseVirtualX = mouseInput.mouseVirtualX;
        float mouseVirtualY = mouseInput.mouseVirtualY + scrollOffset; // Ajustar por scroll
        
        hoveredButton = null;
        
        // Check resolution arrows
        if (resolutionLeftArrow != null && resolutionLeftArrow.bounds.contains((int)mouseVirtualX, (int)mouseVirtualY)) {
            hoveredButton = resolutionLeftArrow;
        } else if (resolutionRightArrow != null && resolutionRightArrow.bounds.contains((int)mouseVirtualX, (int)mouseVirtualY)) {
            hoveredButton = resolutionRightArrow;
        }
        
        // Check scaling mode dropdown
        if (hoveredButton == null) {
            if (scalingModeButton != null && scalingModeButton.bounds.contains((int)mouseVirtualX, (int)mouseVirtualY)) {
                hoveredButton = scalingModeButton;
            } else if (scalingDropdownOpen) {
                for (UIButton btn : scalingDropdownButtons) {
                    if (btn.bounds.contains((int)mouseVirtualX, (int)mouseVirtualY)) {
                        hoveredButton = btn;
                        break;
                    }
                }
            }
        }
        
        // Check fill color dropdown
        if (hoveredButton == null) {
            if (fillColorButton != null && fillColorButton.bounds.contains((int)mouseVirtualX, (int)mouseVirtualY)) {
                hoveredButton = fillColorButton;
            } else if (fillColorDropdownOpen) {
                for (UIButton btn : fillColorDropdownButtons) {
                    if (btn.bounds.contains((int)mouseVirtualX, (int)mouseVirtualY)) {
                        hoveredButton = btn;
                        break;
                    }
                }
            }
        }
        
        // Check background color dropdown
        if (hoveredButton == null) {
            if (backgroundColorButton != null && backgroundColorButton.bounds.contains((int)mouseVirtualX, (int)mouseVirtualY)) {
                hoveredButton = backgroundColorButton;
            } else if (backgroundColorDropdownOpen) {
                for (UIButton btn : backgroundColorDropdownButtons) {
                    if (btn.bounds.contains((int)mouseVirtualX, (int)mouseVirtualY)) {
                        hoveredButton = btn;
                        break;
                    }
                }
            }
        }
        
        // Check other buttons
        if (hoveredButton == null) {
            if (toggleFullscreenButton.bounds.contains((int)mouseVirtualX, (int)mouseVirtualY)) {
                hoveredButton = toggleFullscreenButton;
            } else if (backButton.bounds.contains((int)mouseVirtualX, (int)mouseVirtualY)) {
                hoveredButton = backButton;
            }
        }
        
        // Mouse clicks
        boolean leftButtonCurrentlyPressed = mouseInput.getInstanceButtonState("leftPressed");
        if (leftButtonCurrentlyPressed && !leftButtonWasPressed) {
            if (hoveredButton != null) {
                System.out.println("[SettingsState] Button clicked: " + hoveredButton.label);
                hoveredButton.action.run();
            } else if (scalingDropdownOpen || fillColorDropdownOpen || backgroundColorDropdownOpen) {
                // Click fuera de los dropdowns los cierra
                scalingDropdownOpen = false;
                fillColorDropdownOpen = false;
                backgroundColorDropdownOpen = false;
                createButtons();
            }
        }
        leftButtonWasPressed = leftButtonCurrentlyPressed;
        
        // Recrear botones si es necesario
        if (needsButtonRecreation) {
            createButtons();
            needsButtonRecreation = false;
        }
    }
    
    @Override
    public void draw(RenderFrame frame) {
        Graphics2D g = frame.getLayerGraphics(LayerIndex.WORLD_BACKGROUND);
        UIRenderer.applyUIHints(g);
        
        // ✅ Crear layout responsive basado en resolución actual
        UILayout layout = new UILayout(virtualWidth, virtualHeight, 720);
        
        // Background
        UIRenderer.renderBackground(g, layout, BG_COLOR);
        
        // ═══════════════════════════════════════════════════════════════════
        // CLIP Y SCROLL
        // ═══════════════════════════════════════════════════════════════════
        // Guardar el transform original
        java.awt.geom.AffineTransform originalTransform = g.getTransform();
        java.awt.Shape originalClip = g.getClip();
        
        // ═══════════════════════════════════════════════════════════════════
        // HEADER (siempre visible, no afectado por scroll)
        // ═══════════════════════════════════════════════════════════════════
        // Title
        UIRenderer.renderTitle(g, "DISPLAY SETTINGS", layout.scaleSize(50), layout, ACCENT_COLOR);
        
        // Current mode indicator
        g.setFont(UIRenderer.createScaledFont("Arial", Font.PLAIN, 14, layout));
        g.setColor(new Color(150, 180, 220));
        String modeText = "Mode: " + (currentDisplayMode.isFullscreen() ? "FULLSCREEN" : "WINDOWED");
        Resolution currentRes = resolutionManager.getCurrentResolution();
        String resText = currentRes.width + " × " + currentRes.height;
        String fullText = modeText + "  |  " + resText + "  |  " + currentScalingMode.name();
        int textWidth = g.getFontMetrics().stringWidth(fullText);
        int headerY = layout.scaleSize(75);
        g.drawString(fullText, layout.centerX(textWidth), headerY);
        
        // ═══════════════════════════════════════════════════════════════════
        // CONTENT (con scroll y clipping)
        // ═══════════════════════════════════════════════════════════════════
        
        // ✅ Definir área de clipping: desde debajo del header hasta antes del footer
        int contentStartY = layout.scaleSize(100);
        int footerHeight = layout.scaleSize(40);
        int clipHeight = virtualHeight - contentStartY - footerHeight;
        
        g.setClip(0, contentStartY, virtualWidth, clipHeight);
        
        // Aplicar scroll offset
        g.translate(0, -scrollOffset);
        
        int sectionGap = layout.scaleSize(45);
        int sectionTitleGap = layout.scaleSize(32); // Más espacio entre título y botón
        
        // Calcular Y inicial del contenido
        int currentY = layout.scaleSize(130); // Más espacio después del header
        
        // ───────────────────────────────────────────────────────────────────
        // SECTION 1: RESOLUTION
        // ───────────────────────────────────────────────────────────────────
        UIRenderer.renderSection(g, "RESOLUTION", currentY, layout, ACCENT_COLOR);
        currentY += sectionTitleGap;
        renderResolutionSelector(g, layout);
        currentY += resolutionLeftArrow.bounds.height + sectionGap;
        
        // ───────────────────────────────────────────────────────────────────
        // SECTION 2: SCALING MODE
        // ───────────────────────────────────────────────────────────────────
        UIRenderer.renderSection(g, "SCALING MODE", currentY, layout, ACCENT_COLOR);
        currentY += sectionTitleGap;
        renderButton(g, scalingModeButton, layout);
        currentY += scalingModeButton.bounds.height + sectionGap;
        
        // ───────────────────────────────────────────────────────────────────
        // SECTION 3: LETTERBOX BAR COLOR
        // ───────────────────────────────────────────────────────────────────
        UIRenderer.renderSection(g, "LETTERBOX BAR COLOR", currentY, layout, ACCENT_COLOR);
        currentY += sectionTitleGap;
        renderButton(g, fillColorButton, layout);
        currentY += fillColorButton.bounds.height + sectionGap;
        
        // ───────────────────────────────────────────────────────────────────
        // SECTION 4: BACKGROUND COLOR
        // ───────────────────────────────────────────────────────────────────
        UIRenderer.renderSection(g, "BACKGROUND COLOR", currentY, layout, ACCENT_COLOR);
        currentY += sectionTitleGap;
        renderButton(g, backgroundColorButton, layout);
        currentY += backgroundColorButton.bounds.height + sectionGap;
        
        // ───────────────────────────────────────────────────────────────────
        // SPECIAL BUTTONS (no sections)
        // ───────────────────────────────────────────────────────────────────
        renderButton(g, toggleFullscreenButton, layout);
        renderButton(g, backButton, layout);
        
        // ═══════════════════════════════════════════════════════════════════
        // DROPDOWNS (renderizados AL FINAL para que se superpongan)
        // ═══════════════════════════════════════════════════════════════════
        if (scalingDropdownOpen) {
            for (UIButton btn : scalingDropdownButtons) {
                renderButton(g, btn, layout);
            }
        }
        
        if (fillColorDropdownOpen) {
            for (UIButton btn : fillColorDropdownButtons) {
                renderButton(g, btn, layout);
            }
        }
        
        if (backgroundColorDropdownOpen) {
            for (UIButton btn : backgroundColorDropdownButtons) {
                renderButton(g, btn, layout);
            }
        }
        
        // ═══════════════════════════════════════════════════════════════════
        // FOOTER (siempre visible)
        // ═══════════════════════════════════════════════════════════════════
        g.setTransform(originalTransform); // Resetear transform
        g.setClip(originalClip); // Resetear clip
        
        // Instructions
        String instructionText = "Press F4 or ESC to return to game";
        if (maxScrollOffset > 0) {
            instructionText += "  •  Use mouse wheel to scroll";
        }
        UIRenderer.renderSmallText(g, instructionText, 
            virtualHeight - layout.scaleSize(20), layout, new Color(120, 120, 130));
        
        // Scroll indicator
        if (maxScrollOffset > 0) {
            renderScrollIndicator(g, layout);
        }
        
        // Restaurar estados originales
        g.setTransform(originalTransform);
        g.setClip(originalClip);
    }
    
    @Override
    public void shutdown() {
    }
    
    @Override
    public void onVirtualDimensionsChanged(int newW, int newH) {
        this.virtualWidth = newW;
        this.virtualHeight = newH;
        createFonts();
        createButtons();
    }
    
    private void createFonts() {
        // ✅ Fonts ahora se crean dinámicamente en render usando UIRenderer
        // Este método ya no es necesario pero lo mantenemos por compatibilidad
        // con código que podría llamarlo directamente
        UILayout layout = new UILayout(virtualWidth, virtualHeight, 720);
        
        titleFont = UIRenderer.createScaledFont("Arial", Font.BOLD, 32, layout);
        sectionFont = UIRenderer.createScaledFont("Arial", Font.BOLD, 24, layout);
        normalFont = UIRenderer.createScaledFont("Arial", Font.PLAIN, 18, layout);
        smallFont = UIRenderer.createScaledFont("Arial", Font.PLAIN, 14, layout);
    }
    
    private void createButtons() {
        scalingDropdownButtons.clear();
        fillColorDropdownButtons.clear();
        backgroundColorDropdownButtons.clear();
        
        // ✅ Crear layout responsive
        UILayout layout = new UILayout(virtualWidth, virtualHeight, 720);
        
        // ✅ Configuración de tamaños y espaciados consistentes
        int buttonWidth = layout.scaleSize(400);
        int buttonHeight = layout.scaleSize(45);
        int centerX = virtualWidth / 2;
        int buttonX = centerX - buttonWidth / 2;
        
        // Espaciados proporcionales uniformes
        int sectionGap = layout.scaleSize(45);     // Espacio entre secciones
        int sectionTitleGap = layout.scaleSize(32); // Gap entre título de sección y botón
        int dropdownItemHeight = layout.scaleSize(40);
        
        // ✅ Sistema de posicionamiento fijo (coincide con draw())
        int currentY = layout.scaleSize(130) + sectionTitleGap;  // Inicio después del header + título primera sección
        
        List<Resolution> availableResolutions = currentDisplayMode.isFullscreen()
            ? resolutionManager.getAvailableFullscreenResolutions()
            : resolutionManager.getAvailableWindowedResolutions();
        
        Resolution currentRes = resolutionManager.getCurrentResolution();
        
        // Encontrar el índice de la resolución actual
        currentResolutionIndex = 0;
        for (int i = 0; i < availableResolutions.size(); i++) {
            if (availableResolutions.get(i).equals(currentRes)) {
                currentResolutionIndex = i;
                break;
            }
        }
        
        // ═══════════════════════════════════════════════════════════════════
        // SECTION 1: RESOLUTION SELECTOR
        // ═══════════════════════════════════════════════════════════════════
        int arrowSize = buttonHeight;
        int arrowSpacing = layout.scaleSize(12);
        int labelWidth = Math.round(buttonWidth * 0.60f);
        
        resolutionLeftArrow = new UIButton(
            new Rectangle(centerX - labelWidth/2 - arrowSize - arrowSpacing, currentY, arrowSize, buttonHeight),
            "<",
            this::previousResolution,
            false
        );
        
        resolutionRightArrow = new UIButton(
            new Rectangle(centerX + labelWidth/2 + arrowSpacing, currentY, arrowSize, buttonHeight),
            ">",
            this::nextResolution,
            false
        );
        
        currentY += buttonHeight + sectionGap + sectionTitleGap;
        
        // ═══════════════════════════════════════════════════════════════════
        // SECTION 2: SCALING MODE DROPDOWN
        // ═══════════════════════════════════════════════════════════════════
        int scalingModeY = currentY;
        
        scalingModeButton = new UIButton(
            new Rectangle(buttonX, scalingModeY, buttonWidth, buttonHeight),
            getScalingModeLabel(currentScalingMode) + " ▼",
            this::toggleScalingDropdown,
            false
        );
        
        // Crear botones del dropdown (superpuestos, no desplazan contenido)
        ScalingMode[] modes = {ScalingMode.NATIVE, ScalingMode.FIT, ScalingMode.INTEGER_SCALE, ScalingMode.STRETCH};
        int dropdownY = scalingModeY + buttonHeight + layout.scaleSize(2);
        
        for (ScalingMode mode : modes) {
            boolean isActive = mode == currentScalingMode;
            
            UIButton btn = new UIButton(
                new Rectangle(buttonX, dropdownY, buttonWidth, dropdownItemHeight),
                getScalingModeLabel(mode),
                () -> selectScalingMode(mode),
                isActive
            );
            scalingDropdownButtons.add(btn);
            
            dropdownY += dropdownItemHeight + layout.scaleSize(2);
        }
        
        currentY += buttonHeight + sectionGap + sectionTitleGap;
        
        // ═══════════════════════════════════════════════════════════════════
        // SECTION 3: FILL COLOR DROPDOWN
        // ═══════════════════════════════════════════════════════════════════
        int fillColorY = currentY;
        
        fillColorButton = new UIButton(
            new Rectangle(buttonX, fillColorY, buttonWidth, buttonHeight),
            "Color: " + getColorName(currentFillColor) + " ▼",
            this::toggleFillColorDropdown,
            false
        );
        
        // Crear botones del dropdown de colores (superpuestos, no desplazan contenido)
        Color[] colors = {Color.BLACK, Color.DARK_GRAY, Color.GRAY, 
                          new Color(20, 20, 60), new Color(60, 20, 20), 
                          new Color(20, 60, 20)};
        String[] colorNames = {"Black", "Dark Gray", "Gray", 
                               "Dark Blue", "Dark Red", "Dark Green"};
        
        int colorDropdownY = fillColorY + buttonHeight + layout.scaleSize(2);
        
        for (int i = 0; i < colors.length; i++) {
            Color color = colors[i];
            String name = colorNames[i];
            boolean isActive = colorsEqual(color, currentFillColor);
            
            UIButton btn = new UIButton(
                new Rectangle(buttonX, colorDropdownY, buttonWidth, dropdownItemHeight),
                name,
                () -> selectFillColor(color),
                isActive
            );
            fillColorDropdownButtons.add(btn);
            
            colorDropdownY += dropdownItemHeight + layout.scaleSize(2);
        }
        
        currentY += buttonHeight + sectionGap + sectionTitleGap;
        
        // ═══════════════════════════════════════════════════════════════════
        // SECTION 4: BACKGROUND COLOR DROPDOWN
        // ═══════════════════════════════════════════════════════════════════
        int backgroundColorY = currentY;
        
        backgroundColorButton = new UIButton(
            new Rectangle(buttonX, backgroundColorY, buttonWidth, buttonHeight),
            "Background: " + getColorName(currentBackgroundColor) + " ▼",
            this::toggleBackgroundColorDropdown,
            false
        );
        
        // Crear botones del dropdown de colores para background
        Color[] bgColors = {Color.WHITE, Color.BLACK, Color.DARK_GRAY, Color.GRAY, 
                            new Color(20, 20, 60), new Color(60, 20, 20)};
        String[] bgColorNames = {"White", "Black", "Dark Gray", "Gray", 
                                 "Dark Blue", "Dark Red"};
        
        int bgColorDropdownY = backgroundColorY + buttonHeight + layout.scaleSize(2);
        
        for (int i = 0; i < bgColors.length; i++) {
            Color color = bgColors[i];
            String name = bgColorNames[i];
            boolean isActive = colorsEqual(color, currentBackgroundColor);
            
            UIButton btn = new UIButton(
                new Rectangle(buttonX, bgColorDropdownY, buttonWidth, dropdownItemHeight),
                name,
                () -> selectBackgroundColor(color),
                isActive
            );
            backgroundColorDropdownButtons.add(btn);
            
            bgColorDropdownY += dropdownItemHeight + layout.scaleSize(2);
        }
        
        currentY += buttonHeight + sectionGap;
        
        // ═══════════════════════════════════════════════════════════════════
        // SECTION 6: FULLSCREEN TOGGLE
        // ═══════════════════════════════════════════════════════════════════
        String toggleLabel = currentDisplayMode.isFullscreen() ? "SWITCH TO WINDOWED" : "SWITCH TO FULLSCREEN";
        toggleFullscreenButton = new UIButton(
            new Rectangle(buttonX, currentY, buttonWidth, buttonHeight),
            toggleLabel,
            this::toggleFullscreen,
            false
        );
        
        currentY += buttonHeight + layout.scaleSize(25);
        
        // ═══════════════════════════════════════════════════════════════════
        // SECTION 7: BACK BUTTON
        // ═══════════════════════════════════════════════════════════════════
        backButton = new UIButton(
            new Rectangle(buttonX, currentY, buttonWidth, buttonHeight),
            "← BACK TO GAME",
            this::exitSettings,
            false
        );
        
        currentY += buttonHeight;
        
        // ✅ Calcular altura total del contenido y límite de scroll
        currentY += layout.scaleSize(60); // Margen inferior
        contentHeight = currentY;
        maxScrollOffset = Math.max(0, contentHeight - virtualHeight);
        
        // Ajustar scrollOffset si excede el nuevo límite
        if (scrollOffset > maxScrollOffset) {
            scrollOffset = maxScrollOffset;
        }
    }
    
    private void renderScrollIndicator(Graphics2D g, UILayout layout) {
        int barWidth = layout.scaleSize(8);
        int barHeight = virtualHeight - layout.scaleSize(140); // Altura disponible para la barra
        int barX = virtualWidth - layout.scaleSize(20);
        int barY = layout.scaleSize(100);
        
        // Background de la barra
        g.setColor(new Color(40, 40, 50));
        g.fillRoundRect(barX, barY, barWidth, barHeight, barWidth, barWidth);
        
        // Calcular tamaño y posición del thumb
        float visibleRatio = (float) virtualHeight / contentHeight;
        int thumbHeight = Math.max(layout.scaleSize(30), (int)(barHeight * visibleRatio));
        
        float scrollProgress = maxScrollOffset > 0 ? (float) scrollOffset / maxScrollOffset : 0;
        int thumbY = barY + (int)((barHeight - thumbHeight) * scrollProgress);
        
        // Thumb de la barra
        g.setColor(ACCENT_COLOR);
        g.fillRoundRect(barX, thumbY, barWidth, thumbHeight, barWidth, barWidth);
    }
    
    private void renderSection(Graphics2D g, String title, int y) {
        g.setFont(sectionFont);
        g.setColor(ACCENT_COLOR);
        int titleWidth = g.getFontMetrics().stringWidth(title);
        g.drawString(title, (virtualWidth - titleWidth) / 2, y);
    }
    
    private void renderResolutionSelector(Graphics2D g, UILayout layout) {
        List<Resolution> availableResolutions = currentDisplayMode.isFullscreen()
            ? resolutionManager.getAvailableFullscreenResolutions()
            : resolutionManager.getAvailableWindowedResolutions();
        
        if (currentResolutionIndex < 0 || currentResolutionIndex >= availableResolutions.size()) {
            currentResolutionIndex = 0;
        }
        
        Resolution currentRes = availableResolutions.get(currentResolutionIndex);
        
        // Renderizar las flechas
        renderButton(g, resolutionLeftArrow, layout);
        renderButton(g, resolutionRightArrow, layout);
        
        // Renderizar el texto central con la resolución
        g.setFont(normalFont);
        g.setColor(TEXT_COLOR);
        
        String resolutionText = currentRes.width + " × " + currentRes.height;
        
        // Añadir el label de calidad
        if (currentRes.width == 640 && currentRes.height == 360) resolutionText += " (360p)";
        else if (currentRes.width == 960 && currentRes.height == 540) resolutionText += " (540p)";
        else if (currentRes.width == 1280 && currentRes.height == 720) resolutionText += " (720p HD)";
        else if (currentRes.width == 1920 && currentRes.height == 1080) resolutionText += " (1080p Full HD)";
        else if (currentRes.width == 2560 && currentRes.height == 1440) resolutionText += " (1440p QHD)";
        else if (currentRes.width == 3840 && currentRes.height == 2160) resolutionText += " (4K UHD)";
        // Si no es ninguna de las predefinidas, mostrar "(Nativa)" para indicar resolución del monitor
        else resolutionText += " (Nativa)";
        
        int textWidth = g.getFontMetrics().stringWidth(resolutionText);
        int textHeight = g.getFontMetrics().getAscent();
        int textX = layout.centerX(textWidth);
        int textY = resolutionLeftArrow.bounds.y + (resolutionLeftArrow.bounds.height + textHeight) / 2 - 2;
        
        g.drawString(resolutionText, textX, textY);
    }
    
    private void renderButton(Graphics2D g, UIButton btn, UILayout layout) {
        // ✅ Escalado responsive usando UILayout
        int borderRadius = Math.max(4, layout.scaleSize(8));
        float strokeWidth = Math.max(1f, layout.scaleSize(2));
        
        // Background
        if (btn.isActive) {
            g.setColor(BUTTON_ACTIVE);
        } else if (btn == hoveredButton) {
            g.setColor(BUTTON_HOVER);
        } else {
            g.setColor(BUTTON_COLOR);
        }
        g.fillRoundRect(btn.bounds.x, btn.bounds.y, btn.bounds.width, btn.bounds.height, borderRadius, borderRadius);
        
        // Border
        if (btn.isActive) {
            g.setColor(ACCENT_COLOR);
            g.setStroke(new java.awt.BasicStroke(strokeWidth * 1.5f));
        } else {
            g.setColor(new Color(100, 100, 120));
            g.setStroke(new java.awt.BasicStroke(strokeWidth));
        }
        g.drawRoundRect(btn.bounds.x, btn.bounds.y, btn.bounds.width, btn.bounds.height, borderRadius, borderRadius);
        
        // Text
        g.setFont(normalFont);
        g.setColor(TEXT_COLOR);
        int textWidth = g.getFontMetrics().stringWidth(btn.label);
        int textHeight = g.getFontMetrics().getAscent();
        int textX = btn.bounds.x + (btn.bounds.width - textWidth) / 2;
        int textY = btn.bounds.y + (btn.bounds.height + textHeight) / 2 - Math.round(textHeight * 0.15f);
        g.drawString(btn.label, textX, textY);
    }
    
    private void changeResolution(Resolution newResolution) {
        DisplayMode actualMode = displayManager.getMode();
        ScalingMode currentMode = displayManager.getScalingMode();
        
        System.out.println("[SettingsState] changeResolution called:");
        System.out.println("  - New resolution: " + newResolution.width + "×" + newResolution.height);
        System.out.println("  - Current scaling mode: " + currentMode);
        
        resolutionManager.setResolution(actualMode, newResolution);
        
        // Cambiar la resolución virtual SOLO para renderizado (calidad)
        // SIN propagar a GameCamera/WorldManager/UIManager (FOV fijo)
        displayManager.requestChangeRenderResolution(newResolution.width, newResolution.height);
    }
    
    private void previousResolution() {
        List<Resolution> availableResolutions = currentDisplayMode.isFullscreen()
            ? resolutionManager.getAvailableFullscreenResolutions()
            : resolutionManager.getAvailableWindowedResolutions();
        
        if (currentResolutionIndex > 0) {
            currentResolutionIndex--;
            changeResolution(availableResolutions.get(currentResolutionIndex));
        }
    }
    
    private void nextResolution() {
        List<Resolution> availableResolutions = currentDisplayMode.isFullscreen()
            ? resolutionManager.getAvailableFullscreenResolutions()
            : resolutionManager.getAvailableWindowedResolutions();
        
        if (currentResolutionIndex < availableResolutions.size() - 1) {
            currentResolutionIndex++;
            changeResolution(availableResolutions.get(currentResolutionIndex));
        }
    }
    
    private void toggleScalingDropdown() {
        scalingDropdownOpen = !scalingDropdownOpen;
        // Cerrar el otro dropdown si está abierto
        if (scalingDropdownOpen) {
            fillColorDropdownOpen = false;
        }
        createButtons();
    }
    
    private void selectScalingMode(ScalingMode mode) {
        changeScalingMode(mode);
        scalingDropdownOpen = false;
        createButtons();
    }
    
    private String getScalingModeLabel(ScalingMode mode) {
        switch (mode) {
            case NATIVE: return "NATIVE (1:1)";
            case FIT: return "FIT";
            case INTEGER_SCALE: return "INTEGER SCALE";
            case STRETCH: return "STRETCH";
            default: return mode.name();
        }
    }
    
    private void changeScalingMode(ScalingMode newMode) {
        displayManager.requestChangeScalingMode(newMode);
    }
    
    private void toggleFullscreen() {
        displayManager.requestToggleFullscreen();
    }
    
    private void toggleFillColorDropdown() {
        fillColorDropdownOpen = !fillColorDropdownOpen;
        // Cerrar los otros dropdowns si están abiertos
        if (fillColorDropdownOpen) {
            scalingDropdownOpen = false;
            backgroundColorDropdownOpen = false;
        }
        createButtons();
    }
    
    private void selectFillColor(Color color) {
        currentFillColor = color;
        
        System.out.println("[SettingsState] selectFillColor called:");
        System.out.println("  - Color: RGB(" + color.getRed() + "," + color.getGreen() + "," + color.getBlue() + ")");
        
        // Aplicar el nuevo color de relleno al ViewportManager
        displayManager.requestChangeFillColor(color);
        
        fillColorDropdownOpen = false;
        createButtons();
    }
    
    private void toggleBackgroundColorDropdown() {
        backgroundColorDropdownOpen = !backgroundColorDropdownOpen;
        // Cerrar los otros dropdowns si están abiertos
        if (backgroundColorDropdownOpen) {
            scalingDropdownOpen = false;
            fillColorDropdownOpen = false;
        }
        createButtons();
    }
    
    private void selectBackgroundColor(Color color) {
        currentBackgroundColor = color;
        
        System.out.println("[SettingsState] selectBackgroundColor called:");
        System.out.println("  - Color: RGB(" + color.getRed() + "," + color.getGreen() + "," + color.getBlue() + ")");
        
        // Aplicar el nuevo color de background al framebuffer
        displayManager.requestChangeBackgroundColor(color);
        
        backgroundColorDropdownOpen = false;
        createButtons();
    }
    
    private String getColorName(Color color) {
        if (color.equals(Color.BLACK)) return "Black";
        if (color.equals(Color.DARK_GRAY)) return "Dark Gray";
        if (color.equals(Color.GRAY)) return "Gray";
        if (color.equals(new Color(20, 20, 60))) return "Dark Blue";
        if (color.equals(new Color(60, 20, 20))) return "Dark Red";
        if (color.equals(new Color(20, 60, 20))) return "Dark Green";
        return "Custom";
    }
    
    private boolean colorsEqual(Color c1, Color c2) {
        if (c1 == null || c2 == null) return c1 == c2;
        return c1.getRed() == c2.getRed() 
            && c1.getGreen() == c2.getGreen() 
            && c1.getBlue() == c2.getBlue();
    }
    
    private void exitSettings() {
        onExitCallback.run();
    }
    
    // UI Button helper class
    private static class UIButton {
        final Rectangle bounds;
        final String label;
        final Runnable action;
        final boolean isActive;
        
        UIButton(Rectangle bounds, String label, Runnable action, boolean isActive) {
            this.bounds = bounds;
            this.label = label;
            this.action = action;
            this.isActive = isActive;
        }
    }
}
