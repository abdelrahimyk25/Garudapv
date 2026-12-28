import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;
import java.util.function.Consumer;

/**
 * Panneau graphique simple affichant la carte du réseau UTBM (Belfort & Montbéliard).
 * Permet de survoler les routes et de cliquer directement dessus pour les acheter.
 */
public class PanneauPlateau extends JPanel {

    private static final double OFFSET_DOUBLE = 10.5;
    private static final double RAYON_STATION = 10.5;

    private Partie partie;
    private Route routeSurvolee;
    private final Consumer<Route> onRouteCliquee;

    // Transformation courante (calculée à chaque paintComponent pour le clic exact)
    private double echelle = 1.0;
    private double decalageX = 0.0;
    private double decalageY = 0.0;

    public PanneauPlateau(Partie partie, Consumer<Route> onRouteCliquee) {
        this.partie = partie;
        this.onRouteCliquee = onRouteCliquee;
        setBackground(CouleursUI.FOND_PLATEAU);
        setPreferredSize(new Dimension(880, 560));

        MouseAdapter souris = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                Route trouvee = trouverRoute(e.getX(), e.getY());
                if (trouvee != routeSurvolee) {
                    routeSurvolee = trouvee;
                    if (trouvee != null && peutCliquerRoute(trouvee)) {
                        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                    } else {
                        setCursor(Cursor.getDefaultCursor());
                    }
                    setToolTipText(trouvee != null ? texteInfoBulle(trouvee) : null);
                    repaint();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (routeSurvolee != null) {
                    routeSurvolee = null;
                    setCursor(Cursor.getDefaultCursor());
                    repaint();
                }
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                Route trouvee = trouverRoute(e.getX(), e.getY());
                if (trouvee != null && onRouteCliquee != null) {
                    onRouteCliquee.accept(trouvee);
                }
            }
        };
        addMouseMotionListener(souris);
        addMouseListener(souris);
    }

    public void setPartie(Partie partie) {
        this.partie = partie;
        this.routeSurvolee = null;
        repaint();
    }

    private boolean peutCliquerRoute(Route r) {
        if (partie == null || partie.isEstTerminee()) {
            return false;
        }
        return partie.getEtatTour() == EtatTour.ATTENTE_ACTION
                && !(partie.getJoueurActif() instanceof JoueurIA)
                && partie.peutPayerRoute(partie.getJoueurActif(), r);
    }

    private String texteInfoBulle(Route r) {
        String base = r.getStationA().getNom() + " ↔ " + r.getStationB().getNom()
                + " • " + Partie.nomCouleur(r.getCouleur())
                + " (" + r.getLongueur() + " wag. • " + Partie.pointsRoute(r.getLongueur()) + " pts)";
        if (r.getProprietaire() != null) {
            return base + " — Prise par " + r.getProprietaire().getName();
        }
        if (partie != null && !r.estDisponible(partie.getJoueurs().size())) {
            return base + " — Bloquée (voie parallèle prise)";
        }
        return base;
    }

    private void calculerTransformation() {
        double marge = 18.0;
        double dispoW = Math.max(100, getWidth() - 2 * marge);
        double dispoH = Math.max(100, getHeight() - 2 * marge);
        double sx = dispoW / Plateau.LARGEUR_CARTE;
        double sy = dispoH / Plateau.HAUTEUR_CARTE;
        echelle = Math.min(sx, sy);
        decalageX = (getWidth() - Plateau.LARGEUR_CARTE * echelle) / 2.0;
        decalageY = (getHeight() - Plateau.HAUTEUR_CARTE * echelle) / 2.0;
    }

    /** Calcule les extrémités décalées (en coordonnées logiques) pour une route (gère les doubles). */
    private double[] endpointsLogiques(Route r) {
        double x1 = r.getStationA().getX();
        double y1 = r.getStationA().getY();
        double x2 = r.getStationB().getX();
        double y2 = r.getStationB().getY();

        if (r.estDouble()) {
            double dx = x2 - x1;
            double dy = y2 - y1;
            double dist = Math.hypot(dx, dy);
            if (dist > 0) {
                // Normale unitaire
                double nx = -dy / dist;
                double ny = dx / dist;
                int indexDansListe = partie.getRoutes().indexOf(r);
                int indexParallele = partie.getRoutes().indexOf(r.getVoieParallele());
                double signe = (indexDansListe < indexParallele) ? 1.0 : -1.0;
                x1 += nx * OFFSET_DOUBLE * signe;
                y1 += ny * OFFSET_DOUBLE * signe;
                x2 += nx * OFFSET_DOUBLE * signe;
                y2 += ny * OFFSET_DOUBLE * signe;
            }
        }
        return new double[]{x1, y1, x2, y2};
    }

    private Route trouverRoute(int sourisX, int sourisY) {
        if (partie == null) {
            return null;
        }
        double lx = (sourisX - decalageX) / echelle;
        double ly = (sourisY - decalageY) / echelle;

        Route plusProche = null;
        double meilleureDist = 14.0; // tolérance en unités logiques
        for (Route r : partie.getRoutes()) {
            double[] p = endpointsLogiques(r);
            double d = Line2D.ptSegDist(p[0], p[1], p[2], p[3], lx, ly);
            if (d < meilleureDist) {
                meilleureDist = d;
                plusProche = r;
            }
        }
        return plusProche;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (partie == null) {
            return;
        }
        calculerTransformation();

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // Fond subtilement dégradé
        g2.setPaint(new GradientPaint(0, 0, new Color(247, 243, 235), 0, getHeight(), new Color(235, 229, 217)));
        g2.fillRect(0, 0, getWidth(), getHeight());

        // Appliquer le repère logique de la carte
        g2.translate(decalageX, decalageY);
        g2.scale(echelle, echelle);

        // Cadre léger et titre discret de la carte
        g2.setColor(new Color(220, 213, 198));
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawRoundRect(8, 8, Plateau.LARGEUR_CARTE - 16, Plateau.HAUTEUR_CARTE - 16, 18, 18);

        // Petite boussole / titre
        g2.setColor(new Color(120, 112, 98));
        g2.setFont(new Font("SansSerif", Font.BOLD, 16));
        g2.drawString("Réseau UTBM", 28, 36);
        g2.setFont(new Font("SansSerif", Font.PLAIN, 12));
        g2.drawString("Belfort • Sevenans • Montbéliard", 28, 54);

        // Légende simple en bas à gauche
        dessinerLegende(g2);

        // 1. Dessiner les routes (non survolées d'abord, puis survolée au-dessus)
        List<Route> routes = partie.getRoutes();
        for (Route r : routes) {
            if (r != routeSurvolee) {
                dessinerRoute(g2, r, false);
            }
        }
        if (routeSurvolee != null) {
            dessinerRoute(g2, routeSurvolee, true);
        }

        // 2. Dessiner les stations par-dessus
        for (StationCampus s : partie.getStations()) {
            dessinerStation(g2, s);
        }

        // 3. Petit bandeau info en haut à droite si une route est survolée
        if (routeSurvolee != null) {
            dessinerBadgeSurvol(g2, routeSurvolee);
        }

        g2.dispose();
    }

    private void dessinerRoute(Graphics2D g2, Route r, boolean survolee) {
        double[] p = endpointsLogiques(r);
        double x1 = p[0], y1 = p[1], x2 = p[2], y2 = p[3];
        double dx = x2 - x1;
        double dy = y2 - y1;
        double dist = Math.hypot(dx, dy);
        double angle = Math.atan2(dy, dx);

        int n = r.getLongueur();
        Joueur proprio = r.getProprietaire();
        boolean bloqueeParDouble = (proprio == null && !r.estDisponible(partie.getJoueurs().size()));
        boolean achetable = (proprio == null && !bloqueeParDouble && !partie.isEstTerminee()
                && partie.getEtatTour() == EtatTour.ATTENTE_ACTION
                && !(partie.getJoueurActif() instanceof JoueurIA)
                && partie.peutPayerRoute(partie.getJoueurActif(), r));

        // Ligne de rail discrète sous les wagons
        g2.setColor(bloqueeParDouble ? new Color(185, 180, 172, 110) : new Color(155, 148, 136, 130));
        g2.setStroke(new BasicStroke(2.2f));
        g2.draw(new Line2D.Double(x1, y1, x2, y2));

        // Halo si survolée ou si c'est la toute dernière route prise (pour voir immédiatement le coup joué)
        boolean estDernierePrise = (proprio != null && r == partie.getDerniereRoutePrise());
        if (estDernierePrise && !survolee) {
            g2.setColor(new Color(245, 178, 32, 135));
            g2.setStroke(new BasicStroke(24f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new Line2D.Double(x1, y1, x2, y2));
        }
        if (survolee) {
            Color halo = achetable ? new Color(34, 150, 72, 120) : new Color(80, 88, 100, 85);
            g2.setColor(halo);
            g2.setStroke(new BasicStroke(22f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new Line2D.Double(x1, y1, x2, y2));
        }

        // Dimensions des wagons entre les deux stations (laisse une marge pour les cercles des villes)
        double margeBout = 16.0;
        double longueurUtile = Math.max(20.0, dist - 2 * margeBout);
        double espace = 5.0;
        double wagonLong = Math.max(12.0, (longueurUtile - (n - 1) * espace) / n);
        double wagonHaut = (proprio != null) ? 14.0 : 12.0;

        Color couleurRemplissage;
        if (proprio != null) {
            int idx = partie.getJoueurs().indexOf(proprio);
            couleurRemplissage = CouleursUI.couleurJoueur(idx);
        } else if (bloqueeParDouble) {
            couleurRemplissage = new Color(205, 200, 192, 135);
        } else {
            couleurRemplissage = CouleursUI.couleurCarte(r.getCouleur());
        }

        Color couleurBord;
        float epaisseurBord = 1.6f;
        if (proprio != null) {
            couleurBord = couleurRemplissage.darker().darker();
            epaisseurBord = 1.8f;
        } else if (bloqueeParDouble) {
            couleurBord = new Color(150, 145, 138, 160);
            epaisseurBord = 1.2f;
        } else if (achetable && survolee) {
            couleurBord = new Color(22, 120, 54);
            epaisseurBord = 2.6f;
        } else {
            couleurBord = new Color(55, 58, 64);
        }

        for (int i = 0; i < n; i++) {
            double depart = margeBout + i * (wagonLong + espace);
            double cx = x1 + (depart + wagonLong / 2.0) * Math.cos(angle);
            double cy = y1 + (depart + wagonLong / 2.0) * Math.sin(angle);

            AffineTransform save = g2.getTransform();
            g2.translate(cx, cy);
            g2.rotate(angle);

            Shape wagon = new RoundRectangle2D.Double(-wagonLong / 2.0, -wagonHaut / 2.0, wagonLong, wagonHaut, 4, 4);
            g2.setColor(couleurRemplissage);
            g2.fill(wagon);

            // Petite bande intérieure sur les wagons posés par un joueur
            if (proprio != null) {
                g2.setColor(new Color(255, 255, 255, 190));
                g2.fill(new RoundRectangle2D.Double(-wagonLong / 2.0 + 4, -2.2, wagonLong - 8, 4.4, 2, 2));
            } else if (bloqueeParDouble) {
                g2.setColor(new Color(120, 118, 114, 150));
                g2.setStroke(new BasicStroke(1.2f));
                g2.drawLine((int) (-wagonLong / 2.0 + 3), (int) (-wagonHaut / 2.0 + 3),
                        (int) (wagonLong / 2.0 - 3), (int) (wagonHaut / 2.0 - 3));
            }

            g2.setColor(couleurBord);
            g2.setStroke(new BasicStroke(epaisseurBord));
            g2.draw(wagon);

            g2.setTransform(save);
        }

        // Badge du propriétaire au milieu d'une route acquise (initiales lisibles)
        if (proprio != null) {
            int idxProprio = partie.getJoueurs().indexOf(proprio);
            String tag = Partie.etiquetteJoueur(partie.getJoueurs(), idxProprio);
            double mx = (x1 + x2) / 2.0;
            double my = (y1 + y2) / 2.0;

            g2.setFont(new Font("SansSerif", Font.BOLD, 10));
            FontMetrics fm = g2.getFontMetrics();
            int bw = Math.max(22, fm.stringWidth(tag) + 10);
            int bh = 18;
            int bx = (int) Math.round(mx - bw / 2.0);
            int by = (int) Math.round(my - bh / 2.0);

            g2.setColor(estDernierePrise ? new Color(245, 178, 32) : Color.WHITE);
            g2.fillRoundRect(bx - 2, by - 2, bw + 4, bh + 4, 12, 12);

            g2.setColor(couleurRemplissage);
            g2.fillRoundRect(bx, by, bw, bh, 10, 10);

            g2.setColor(couleurBord);
            g2.setStroke(new BasicStroke(1.2f));
            g2.drawRoundRect(bx, by, bw, bh, 10, 10);

            g2.setColor(Color.WHITE);
            g2.drawString(tag, bx + (bw - fm.stringWidth(tag)) / 2, by + (bh + fm.getAscent() - fm.getDescent()) / 2);
        }
    }

    private void dessinerStation(Graphics2D g2, StationCampus s) {
        int x = s.getX();
        int y = s.getY();

        // Est-ce une station d'un objectif du joueur humain actif ? (aide visuelle discrète)
        boolean estStationObjectif = false;
        if (partie != null && !(partie.getJoueurActif() instanceof JoueurIA)) {
            for (CarteObjectif o : partie.getJoueurActif().getObjectives()) {
                if (o.getDeparture() == s || o.getDestination() == s) {
                    estStationObjectif = true;
                    break;
                }
            }
        }

        // Ombre douce
        g2.setColor(new Color(0, 0, 0, 38));
        g2.fillOval((int) (x - RAYON_STATION) + 1, (int) (y - RAYON_STATION) + 2,
                (int) (2 * RAYON_STATION), (int) (2 * RAYON_STATION));

        // Anneau doré discret si la station fait partie d'un objectif actif
        if (estStationObjectif) {
            g2.setColor(new Color(230, 168, 30));
            g2.fillOval((int) (x - RAYON_STATION - 3), (int) (y - RAYON_STATION - 3),
                    (int) (2 * RAYON_STATION + 6), (int) (2 * RAYON_STATION + 6));
        }

        // Disque de la station
        g2.setColor(Color.WHITE);
        g2.fillOval((int) (x - RAYON_STATION), (int) (y - RAYON_STATION),
                (int) (2 * RAYON_STATION), (int) (2 * RAYON_STATION));
        g2.setColor(new Color(38, 44, 52));
        g2.setStroke(new BasicStroke(2.6f));
        g2.drawOval((int) (x - RAYON_STATION), (int) (y - RAYON_STATION),
                (int) (2 * RAYON_STATION), (int) (2 * RAYON_STATION));

        // Petit point central UTBM
        boolean estUTBM = s.getNom().contains("UTBM");
        g2.setColor(estUTBM ? new Color(18, 92, 168) : new Color(64, 70, 80));
        g2.fillOval(x - 4, y - 4, 8, 8);

        // Étiquette du nom de la station (position adaptée pour éviter de masquer les rails)
        g2.setFont(new Font("SansSerif", estUTBM ? Font.BOLD : Font.BOLD, 12));
        FontMetrics fm = g2.getFontMetrics();
        String nom = s.getNom();
        int tw = fm.stringWidth(nom);
        int th = fm.getHeight();
        int px = x - tw / 2;
        int py = labelY(s, y);
        if (nom.equals("Belfort UTBM")) {
            px -= 18;
        } else if (nom.equals("Gare Belfort")) {
            px -= 12;
        } else if (nom.equals("Sevenans UTBM")) {
            px += 4;
        } else if (nom.equals("Delle")) {
            px += 12;
        } else if (nom.equals("GareTGV")) {
            px += 6;
        } else if (nom.equals("Valdoie")) {
            px -= 6;
        } else if (nom.equals("Citadelle")) {
            px += 10;
        }

        g2.setColor(new Color(255, 255, 255, 232));
        g2.fillRoundRect(px - 6, py - fm.getAscent() - 2, tw + 12, th + 2, 8, 8);
        g2.setColor(estUTBM ? new Color(18, 92, 168) : new Color(180, 174, 162));
        g2.setStroke(new BasicStroke(estUTBM ? 1.5f : 1.0f));
        g2.drawRoundRect(px - 6, py - fm.getAscent() - 2, tw + 12, th + 2, 8, 8);

        g2.setColor(CouleursUI.TEXTE);
        g2.drawString(nom, px, py);
    }

    private int labelY(StationCampus s, int y) {
        String nom = s.getNom();
        if (nom.equals("Ballon d'Alsace") || nom.equals("Valdoie") || nom.equals("Citadelle")) {
            return y - 22;
        }
        if (nom.equals("Audincourt") || nom.equals("Montbéliard") || nom.equals("Sochaux") || nom.equals("Héricourt")) {
            return y + 30;
        }
        if (nom.equals("Belfort UTBM") || nom.equals("Sevenans UTBM")) {
            return y - 24;
        }
        return y - 21;
    }

    private void dessinerBadgeSurvol(Graphics2D g2, Route r) {
        String txt = texteInfoBulle(r);
        g2.setFont(new Font("SansSerif", Font.BOLD, 12));
        FontMetrics fm = g2.getFontMetrics();
        int w = fm.stringWidth(txt) + 20;
        int x = Plateau.LARGEUR_CARTE - w - 20;
        int y = 20;

        g2.setColor(new Color(38, 44, 52, 230));
        g2.fillRoundRect(x, y, w, 28, 10, 10);
        g2.setColor(Color.WHITE);
        g2.drawString(txt, x + 10, y + 18);
    }

    private void dessinerLegende(Graphics2D g2) {
        int x = 26;
        int y = Plateau.HAUTEUR_CARTE - 42;
        g2.setColor(new Color(255, 255, 255, 208));
        g2.fillRoundRect(x - 6, y - 14, 315, 34, 8, 8);
        g2.setColor(CouleursUI.BORDURE);
        g2.setStroke(new BasicStroke(1f));
        g2.drawRoundRect(x - 6, y - 14, 315, 34, 8, 8);

        // Point bleu = campus UTBM
        g2.setColor(new Color(18, 92, 168));
        g2.fillOval(x + 4, y - 2, 8, 8);
        g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
        g2.setColor(CouleursUI.TEXTE_DISCRET);
        g2.drawString("Campus UTBM", x + 17, y + 6);

        // Cercle doré = station d'objectif
        g2.setColor(new Color(230, 168, 30));
        g2.drawOval(x + 104, y - 4, 12, 12);
        g2.setColor(CouleursUI.TEXTE_DISCRET);
        g2.drawString("Station objectif", x + 121, y + 6);

        // Pastille initiale = propriétaire d'une route prise
        g2.setColor(CouleursUI.couleurJoueur(0));
        g2.fillRoundRect(x + 210, y - 6, 20, 16, 8, 8);
        g2.setFont(new Font("SansSerif", Font.BOLD, 9));
        g2.setColor(Color.WHITE);
        g2.drawString("J1", x + 215, y + 5);
        g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
        g2.setColor(CouleursUI.TEXTE_DISCRET);
        g2.drawString("Proprio", x + 235, y + 6);
    }
}
