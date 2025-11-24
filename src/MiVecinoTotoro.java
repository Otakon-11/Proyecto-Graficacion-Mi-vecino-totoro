import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionListener;
import java.awt.geom.AffineTransform;
import java.awt.geom.GeneralPath;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.sound.sampled.*;

public class MiVecinoTotoro extends JFrame {

    private MiVecinoTotoroPanel panelAnimado;

    public MiVecinoTotoro() {
        this.setTitle("Mi Vecino Totoro");
        this.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        this.setUndecorated(true);
        this.setResizable(false);

        panelAnimado = new MiVecinoTotoroPanel();
        panelAnimado.setPreferredSize(new Dimension(1536, 864));
        this.getContentPane().add(panelAnimado);

        this.getContentPane().setBackground(Color.BLACK);
        this.pack();
        GraphicsDevice gd = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice();
        if (gd.isFullScreenSupported()) {
            try {
                gd.setFullScreenWindow(this);
            } catch (Exception e) {
                this.setExtendedState(JFrame.MAXIMIZED_BOTH);
                this.setVisible(true);
            }
        } else {
            this.setExtendedState(JFrame.MAXIMIZED_BOTH);
            this.setVisible(true);
        }
        this.setAlwaysOnTop(true);

        this.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent windowEvent) {
                panelAnimado.detenerSonidos();
                System.exit(0);
            }
        });
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new MiVecinoTotoro());
    }
}

class MiVecinoTotoroPanel extends JPanel implements MouseMotionListener {
    private static final int LOG_W = 1536;
    private static final int LOG_H = 864;

    private BufferedImage imagenTotoro;
    private Clip sonidoLluvia;
    private Clip sonidoRespiracion; 
    private Clip sonidoTrueno; 

    private static final int NUM_GOTAS_FONDO = 80;
    private static final int NUM_GOTAS_MEDIO = 60;
    private static final int NUM_GOTAS_FRENTE = 50;
    
    private int[] lluviaFondoX = new int[NUM_GOTAS_FONDO];
    private int[] lluviaFondoY = new int[NUM_GOTAS_FONDO];
    private int[] lluviaFondoLargo = new int[NUM_GOTAS_FONDO];
    
    private int[] lluviaMedioX = new int[NUM_GOTAS_MEDIO];
    private int[] lluviaMedioY = new int[NUM_GOTAS_MEDIO];
    private int[] lluviaMedioLargo = new int[NUM_GOTAS_MEDIO];
    
    private int[] lluviaFrenteX = new int[NUM_GOTAS_FRENTE];
    private int[] lluviaFrenteY = new int[NUM_GOTAS_FRENTE];
    private int[] lluviaFrenteLargo = new int[NUM_GOTAS_FRENTE];

    private static final int NUM_NIEBLA_LAGO = 14;
    private int[] nieblaLagoX = new int[NUM_NIEBLA_LAGO];
    private int[] nieblaLagoY = new int[NUM_NIEBLA_LAGO];
    private int[] nieblaLagoAncho = new int[NUM_NIEBLA_LAGO];
    private int[] nieblaLagoAlto = new int[NUM_NIEBLA_LAGO];
    private float[] nieblaLagoAlpha = new float[NUM_NIEBLA_LAGO];

    private boolean relampago = false;
    private int relampagoDuracion = 0;
    private int relampagoCooldown = 0;
    private float relampagoBrillo = 0f;
    private int relampagoPosX = 0;
    private int relampagoPosY = 0;
    
    private float brillo_ojo = 0f;
    private boolean brilloSubiendo = true;
    
    private float respiracion = 0f;
    private boolean inhalando = true;

    private static final int MAX_HUMO = 15;
    private float[] humoX = new float[MAX_HUMO];
    private float[] humoY = new float[MAX_HUMO];
    private float[] humoTamaño = new float[MAX_HUMO];
    private float[] humoAlpha = new float[MAX_HUMO];
    private boolean[] humoActivo = new boolean[MAX_HUMO];
    private int humoDelay = 0;
    
    private int shakeX = 0;
    private int shakeY = 0;
    private int shakeDuracion = 0;

    private Timer animationTimer;
    private Point mousePosDevice = null;

    public MiVecinoTotoroPanel() {
        addMouseMotionListener(this);
        this.setBackground(Color.BLACK); 
        try {
            URL url = getClass().getClassLoader().getResource("Mi vecino Totoro.png"); 
            if (url != null) {
                imagenTotoro = ImageIO.read(url);
            } else {
                System.err.println("Error: No se encuentra la imagen de Totoro en el classpath.");
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        inicializarLluvia();
        for (int i = 0; i < NUM_NIEBLA_LAGO; i++) {
            nieblaLagoX[i] = (int)(Math.random() * LOG_W);
            nieblaLagoY[i] = 550 + (int)(Math.random() * 250);
            nieblaLagoAncho[i] = 250 + (int)(Math.random() * 350);
            nieblaLagoAlto[i] = 60 + (int)(Math.random() * 100);
            nieblaLagoAlpha[i] = 0.12f + (float)(Math.random() * 0.18f);
        }
        for (int i = 0; i < MAX_HUMO; i++) {
            humoActivo[i] = false;
        }

        sonidoLluvia = cargarSonido("lluvia.wav");
        sonidoTrueno = cargarSonido("trueno.wav");

        if (sonidoLluvia != null) {
            try {
                FloatControl gainControl = (FloatControl) sonidoLluvia.getControl(FloatControl.Type.MASTER_GAIN);
                gainControl.setValue(-10.0f); 
            } catch (Exception ex) {}
            reproducirSonido(sonidoLluvia, true);
        }

        animationTimer = new Timer(16, e -> actualizarAnimacion());
        animationTimer.start();
    }

    private void inicializarLluvia() {
        for (int i = 0; i < NUM_GOTAS_FONDO; i++) {
            lluviaFondoX[i] = (int)(Math.random() * LOG_W);
            lluviaFondoY[i] = (int)(Math.random() * LOG_H);
            lluviaFondoLargo[i] = 8 + (int)(Math.random() * 12);
        }
        for (int i = 0; i < NUM_GOTAS_MEDIO; i++) {
            lluviaMedioX[i] = (int)(Math.random() * LOG_W);
            lluviaMedioY[i] = (int)(Math.random() * LOG_H);
            lluviaMedioLargo[i] = 12 + (int)(Math.random() * 18);
        }
        for (int i = 0; i < NUM_GOTAS_FRENTE; i++) {
            lluviaFrenteX[i] = (int)(Math.random() * LOG_W);
            lluviaFrenteY[i] = (int)(Math.random() * LOG_H);
            lluviaFrenteLargo[i] = 15 + (int)(Math.random() * 25);
        }
    }

    private void actualizarAnimacion() {
        // 1. Actualizar Lluvia
        actualizarGotas(lluviaFondoX, lluviaFondoY, 12, -2);
        actualizarGotas(lluviaMedioX, lluviaMedioY, 20, -4);
        actualizarGotas(lluviaFrenteX, lluviaFrenteY, 30, -6);
        for (int i = 0; i < NUM_NIEBLA_LAGO; i++) {
            nieblaLagoX[i] += 1; 
            if (nieblaLagoX[i] > LOG_W + 300) {
                nieblaLagoX[i] = -300;
            }
        }
        if (relampagoCooldown > 0) relampagoCooldown--;
        if (relampago) {
            relampagoDuracion--;
            relampagoBrillo -= 0.15f;
            if (relampagoBrillo < 0f) relampagoBrillo = 0f; 

            if (relampagoDuracion <= 0) {
                relampago = false;
                relampagoBrillo = 0f;
            }
        } else {
            if (relampagoCooldown <= 0 && Math.random() < 0.01) { 
                relampago = true;
                relampagoDuracion = 4;
                relampagoBrillo = 0.5f + (float)(Math.random() * 0.3f);
                relampagoPosX = 200 + (int)(Math.random() * (LOG_W - 400));
                relampagoPosY = 10 + (int)(Math.random() * 50);
                relampagoCooldown = 100 + (int)(Math.random() * 100);
                shakeDuracion = 6;
                if (sonidoTrueno != null) reproducirSonido(sonidoTrueno, false);
            }
        }
        if (brilloSubiendo) {
            brillo_ojo += 0.02f;
            if (brillo_ojo >= 1f) { brillo_ojo = 1f; brilloSubiendo = false; }
        } else {
            brillo_ojo -= 0.02f;
            if (brillo_ojo <= 0.3f) { brillo_ojo = 0.3f; brilloSubiendo = true; }
        }
        if (inhalando) {
            respiracion += 0.008f;
            if (respiracion >= 1f) inhalando = false;
        } else {
            respiracion -= 0.008f;
            if (respiracion <= 0f) inhalando = true;
        }
        humoDelay++;
        if (humoDelay > 5) {
            humoDelay = 0;
            for (int i = 0; i < MAX_HUMO; i++) {
                if (!humoActivo[i]) {
                    humoActivo[i] = true;
                    humoX[i] = (float)(Math.random() * LOG_W);
                    humoY[i] = LOG_H + 50; 
                    humoTamaño[i] = 40f + (float)(Math.random() * 30);
                    humoAlpha[i] = 0.4f + (float)(Math.random() * 0.2);
                    break;
                }
            }
        }
        for (int i = 0; i < MAX_HUMO; i++) {
            if (humoActivo[i]) {
                humoY[i] -= 1.5f; 
                humoX[i] += (Math.random() - 0.5) * 2; 
                humoTamaño[i] += 0.5f; 
                humoAlpha[i] -= 0.005f; 
                
                if (humoAlpha[i] <= 0 || humoY[i] < -100) {
                    humoActivo[i] = false;
                    humoAlpha[i] = 0; 
                }
            }
        }
        if (shakeDuracion > 0) {
            shakeDuracion--;
            shakeX = (int)((Math.random() - 0.5) * 15);
            shakeY = (int)((Math.random() - 0.5) * 15);
        } else {
            shakeX = 0;
            shakeY = 0;
        }
        repaint();
    }

    private void actualizarGotas(int[] x, int[] y, int velY, int velX) {
        for (int i = 0; i < x.length; i++) {
            y[i] += velY;
            x[i] += velX;
            if (y[i] > LOG_H) {
                y[i] = -40;
                x[i] = (int)(Math.random() * LOG_W + 200); 
            }
        }
    }

    public void detenerSonidos() {
        if (sonidoLluvia != null && sonidoLluvia.isRunning()) sonidoLluvia.stop();
        if (sonidoRespiracion != null && sonidoRespiracion.isRunning()) sonidoRespiracion.stop();
        if (sonidoTrueno != null && sonidoTrueno.isRunning()) sonidoTrueno.stop();
    }

    private java.awt.geom.GeneralPath createEllipsePolygon(int cx, int cy, int rx, int ry, int sides, double rotationRadians) {
        java.awt.geom.GeneralPath p = new java.awt.geom.GeneralPath();
        double step = 2 * Math.PI / sides;
        for (int i = 0; i < sides; i++) {
            double angle = i * step + rotationRadians;
            double x = cx + rx * Math.cos(angle);
            double y = cy + ry * Math.sin(angle);
            if (i == 0) p.moveTo(x, y);
            else p.lineTo(x, y);
        }
        p.closePath();
        return p;
    }

    private void dibujarNiebla(Graphics2D g2d, int x, int y, int ancho, int alto, float alpha) {
        if (alpha < 0) alpha = 0;
        if (alpha > 1) alpha = 1;

        int centerX = x + ancho / 2;
        int centerY = y + alto / 2;

        for (int capa = 3; capa >= 0; capa--) {
            float layerAlpha = alpha * (0.3f + capa * 0.2f);
            if (layerAlpha > 1f) layerAlpha = 1f; 
            
            g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, layerAlpha));

            int offsetW = (int)(ancho * 0.15 * capa);
            int offsetH = (int)(alto * 0.15 * capa);

            GeneralPath nieblaShape = createEllipsePolygon(
                centerX, centerY,
                ancho / 2 + offsetW,
                alto / 2 + offsetH,
                20, 0
            );

            g2d.setColor(new Color(200, 210, 220));
            g2d.fill(nieblaShape);
        }
        g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f));
    }

    private Clip cargarSonido(String nombreArchivo) {
        try {
            URL url = getClass().getClassLoader().getResource(nombreArchivo);
            if (url == null) {
                return null;
            }
            AudioInputStream audioStream = AudioSystem.getAudioInputStream(url);
            Clip clip = AudioSystem.getClip();
            clip.open(audioStream);
            return clip;
        } catch (Exception e) {
            System.err.println("Error cargando sonido " + nombreArchivo + ": " + e.getMessage());
            return null;
        }
    }

    private void reproducirSonido(Clip clip, boolean loop) {
        if (clip != null) {
            if (clip.isRunning()) clip.stop();
            clip.setFramePosition(0);
            if (loop) clip.loop(Clip.LOOP_CONTINUOUSLY);
            else clip.start();
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        int devW = getWidth();
        int devH = getHeight();
        double sx = (double) devW / (double) LOG_W;
        double sy = (double) devH / (double) LOG_H;

        Graphics2D g2d = (Graphics2D) g.create();
        try {
            g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.translate(shakeX, shakeY);
            g2d.scale(sx, sy);
            if (imagenTotoro != null) {
                float respiracionOffset = (respiracion - 0.5f) * 6f; 
                g2d.drawImage(imagenTotoro, 0, (int)respiracionOffset, LOG_W, LOG_H, this);
            } else {
                g2d.setColor(new Color(30, 30, 35));
                g2d.fillRect(0, 0, LOG_W, LOG_H);
                g2d.setColor(new Color(100, 100, 110));
                g2d.fillOval(LOG_W/2 - 300, LOG_H/2 - 200, 600, 500);
                g2d.setColor(Color.RED);
                g2d.drawString("Imagen no encontrada.", 50, 50);
            }

            for (int i = 0; i < NUM_NIEBLA_LAGO; i++) {
                dibujarNiebla(g2d, nieblaLagoX[i], nieblaLagoY[i],
                            nieblaLagoAncho[i], nieblaLagoAlto[i],
                            nieblaLagoAlpha[i]);
            }

            g2d.setStroke(new BasicStroke(1.5f));
            g2d.setColor(new Color(150, 170, 190, 100));
            for (int i = 0; i < NUM_GOTAS_FONDO; i++) {
                g2d.drawLine(lluviaFondoX[i], lluviaFondoY[i],
                            lluviaFondoX[i] - 2, lluviaFondoY[i] + lluviaFondoLargo[i]);
            }

            if (relampago) {
                g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, relampagoBrillo * 0.4f));
                g2d.setColor(new Color(220, 230, 255));
                g2d.fillRect(0, 0, LOG_W, LOG_H);
                if (relampagoBrillo > 0.1f) {
                    g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, relampagoBrillo));
                    g2d.setStroke(new BasicStroke(4f));
                    g2d.setColor(Color.WHITE);
                    int rayoX = relampagoPosX, rayoY = relampagoPosY;
                    for (int i = 0; i < 7; i++) {
                        int nextX = rayoX + (int)((Math.random() - 0.5) * 100);
                        int nextY = rayoY + 80 + (int)(Math.random() * 50);
                        g2d.drawLine(rayoX, rayoY, nextX, nextY);
                        rayoX = nextX;
                        rayoY = nextY;
                    }
                }
                g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f));
            }

            g2d.setStroke(new BasicStroke(2f));
            g2d.setColor(new Color(160, 180, 200, 140));
            for (int i = 0; i < NUM_GOTAS_MEDIO; i++) {
                g2d.drawLine(lluviaMedioX[i], lluviaMedioY[i],
                            lluviaMedioX[i] - 3, lluviaMedioY[i] + lluviaMedioLargo[i]);
            }

            for (int i = 0; i < MAX_HUMO; i++) {
                if (humoActivo[i]) {
                    float a = humoAlpha[i];
                    if(a < 0) a = 0; if(a > 1) a = 1;
                    
                    g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a));
                    GeneralPath humoShape = createEllipsePolygon(
                        (int)humoX[i], (int)humoY[i],
                        (int)humoTamaño[i], (int)(humoTamaño[i] * 0.8),
                        12, 0
                    );
                    g2d.setColor(new Color(105, 100, 100));//color gris para el humo
                    g2d.fill(humoShape);
                }
            }
            g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f));

            g2d.setStroke(new BasicStroke(3f));
            g2d.setColor(new Color(69, 67, 67, 180));
            for (int i = 0; i < NUM_GOTAS_FRENTE; i++) {
                g2d.drawLine(lluviaFrenteX[i], lluviaFrenteY[i],
                            lluviaFrenteX[i] - 4, lluviaFrenteY[i] + lluviaFrenteLargo[i]);
            }
            
          
            dibujarFirmaArtistica(g2d);

        } finally {
            g2d.dispose();
        }
    }

    private void dibujarFirmaArtistica(Graphics2D g2d) {
        int posX = LOG_W - 120;
        int posY = LOG_H - 90;

        AffineTransform original = g2d.getTransform();
        g2d.translate(posX, posY);
        GeneralPath glifo = new GeneralPath();
        glifo.moveTo(55, 15);
        glifo.curveTo(50, 25, 90, 20, 80, 15); 
        glifo.lineTo(65, 50);             
        glifo.curveTo(50, 55, 90, 55, 75, 60);
        g2d.draw(glifo);
        g2d.setFont(new Font("SansSerif", Font.PLAIN, 10));
        g2d.setColor(new Color(255, 255, 255, 100));
        g2d.drawString("Otakon 2025", 55, 70);
        g2d.setTransform(original);
    }

    private void dibujarOjosTotoro(Graphics2D g2d, int cx, int cy, float brillo) {
        float pulseFactor = 0.9f + (brillo * 0.1f); 
        int radioIris = (int)(42 * pulseFactor);
        int radioPupila = 14;

        AffineTransform originalTransform = g2d.getTransform();
        
        g2d.setColor(new Color(180, 0, 0)); 
        g2d.fillOval(cx - radioIris, cy - radioIris, radioIris * 2, radioIris * 2);

        g2d.setColor(Color.BLACK);
        g2d.setStroke(new BasicStroke(3));
        g2d.drawOval(cx - radioIris, cy - radioIris, radioIris * 2, radioIris * 2);
        
        g2d.fillOval(cx - radioPupila, cy - radioPupila, radioPupila * 2, radioPupila * 2);
        
        g2d.translate(cx, cy);
        Path2D.Double aspa = new Path2D.Double();
        aspa.moveTo(0, -radioPupila - 2);
        aspa.quadTo(radioIris * 0.7, -radioIris * 0.8, radioIris * 0.8, -radioIris * 0.3);
        aspa.quadTo(radioIris * 0.4, -radioIris * 0.5, 0, -(radioPupila + (radioIris * 0.1)));
        aspa.closePath();

        g2d.setColor(Color.BLACK);
        for(int k=0; k<3; k++){
            g2d.fill(aspa);
            g2d.rotate(Math.toRadians(120));
        }

        g2d.setTransform(originalTransform);
    }

    @Override
    public void mouseDragged(MouseEvent e) {}

    @Override
    public void mouseMoved(MouseEvent e) {
        mousePosDevice = e.getPoint();
    }
}