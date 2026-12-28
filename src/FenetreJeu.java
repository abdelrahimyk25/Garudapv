import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

/**
 * Fenêtre principale (très simple) des Aventuriers du Rail — UTBM.
 * Connectée à Partie via le pattern Observateur (Partie.GameListener).
 */
public class FenetreJeu extends JFrame implements Partie.GameListener {

    private Partie partie;
    private PanneauPlateau panneauPlateau;

    // Barre supérieure
    private JLabel pastilleTour;
    private JLabel labelTour;
    private JLabel labelInstruction;
    private JLabel labelDernierTour;

    // Panneau latéral droit
    private JPanel panneauJoueurs;
    private JButton boutonPioche;
    private JButton[] boutonsVisibles;
    private JButton boutonObjectifs;
    private JPanel panneauObjectifs;
    private JButton boutonMasquerObjectifs;
    private boolean objectifsMasques = false;

    // Barre inférieure
    private JPanel panneauMain;
    private JPanel bandeauIA;
    private JLabel pastilleIA;
    private JLabel labelMessage;
    private javax.swing.JTextArea zoneHistorique;

    // Automatisation simple de l'IA & garde-fous pour les dialogues
    private Timer timerIA;
    private boolean dialogueOuvert = false;
    private boolean dialogueFinAffiche = false;

    public FenetreJeu(Partie partie) {
        super("Les Aventuriers du Rail — UTBM");
        this.partie = partie;
        this.partie.addListener(this);

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1080, 680));
        setSize(1240, 760);
        setLocationRelativeTo(null);

        construireInterface();
        rafraichirTout();
        verifierEtapesAutomatiques();
    }

    // =========================================================================
    // CONSTRUCTION DE L'INTERFACE
    // =========================================================================

    private void construireInterface() {
        setLayout(new BorderLayout(0, 0));

        // 1. Barre supérieure
        JPanel barreHaut = new JPanel(new BorderLayout(12, 0));
        barreHaut.setBackground(CouleursUI.FOND_BARRE);
        barreHaut.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, CouleursUI.BORDURE),
                new EmptyBorder(8, 14, 8, 14)
        ));

        JPanel gaucheHaut = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        gaucheHaut.setOpaque(false);

        pastilleTour = new JLabel("", SwingConstants.CENTER);
        pastilleTour.setPreferredSize(new Dimension(26, 20));
        pastilleTour.setOpaque(true);
        pastilleTour.setForeground(Color.WHITE);
        pastilleTour.setFont(new Font("SansSerif", Font.BOLD, 10));
        pastilleTour.setBorder(BorderFactory.createLineBorder(Color.DARK_GRAY, 1));
        gaucheHaut.add(pastilleTour);

        labelTour = new JLabel("Tour");
        labelTour.setFont(new Font("SansSerif", Font.BOLD, 15));
        labelTour.setForeground(CouleursUI.TEXTE);
        gaucheHaut.add(labelTour);

        labelInstruction = new JLabel("");
        labelInstruction.setFont(new Font("SansSerif", Font.PLAIN, 13));
        labelInstruction.setForeground(CouleursUI.TEXTE_DISCRET);
        gaucheHaut.add(labelInstruction);

        JPanel droiteHaut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        droiteHaut.setOpaque(false);

        labelDernierTour = new JLabel("DERNIER TOUR !");
        labelDernierTour.setFont(new Font("SansSerif", Font.BOLD, 12));
        labelDernierTour.setForeground(Color.WHITE);
        labelDernierTour.setOpaque(true);
        labelDernierTour.setBackground(CouleursUI.ROUGE_ALERTE);
        labelDernierTour.setBorder(new EmptyBorder(3, 8, 3, 8));
        labelDernierTour.setVisible(false);
        droiteHaut.add(labelDernierTour);

        JButton boutonRegles = new JButton("Aide");
        boutonRegles.setFocusPainted(false);
        boutonRegles.addActionListener(e -> afficherAideRapide());
        droiteHaut.add(boutonRegles);

        JButton boutonNouvelle = new JButton("Nouvelle partie");
        boutonNouvelle.setFocusPainted(false);
        boutonNouvelle.addActionListener(e -> ouvrirNouvellePartie());
        droiteHaut.add(boutonNouvelle);

        barreHaut.add(gaucheHaut, BorderLayout.WEST);
        barreHaut.add(droiteHaut, BorderLayout.EAST);
        add(barreHaut, BorderLayout.NORTH);

        // 2. Plateau central
        panneauPlateau = new PanneauPlateau(partie, this::onRouteCliquee);
        add(panneauPlateau, BorderLayout.CENTER);

        // 3. Panneau latéral droit (joueurs, pioche, cartes visibles, objectifs)
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(CouleursUI.FOND_PANNEAU);
        sidebar.setPreferredSize(new Dimension(285, 0));
        sidebar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 1, 0, 0, CouleursUI.BORDURE),
                new EmptyBorder(10, 12, 10, 12)
        ));

        // Bloc Joueurs
        sidebar.add(creerTitreSection("Joueurs"));
        sidebar.add(Box.createVerticalStrut(4));
        panneauJoueurs = new JPanel();
        panneauJoueurs.setLayout(new BoxLayout(panneauJoueurs, BoxLayout.Y_AXIS));
        panneauJoueurs.setOpaque(false);
        panneauJoueurs.setAlignmentX(LEFT_ALIGNMENT);
        sidebar.add(panneauJoueurs);

        sidebar.add(Box.createVerticalStrut(12));

        // Bloc Pioche & Cartes visibles
        sidebar.add(creerTitreSection("Cartes transport"));
        sidebar.add(Box.createVerticalStrut(5));

        boutonPioche = new JButton("Pioche cachée");
        boutonPioche.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        boutonPioche.setAlignmentX(LEFT_ALIGNMENT);
        boutonPioche.setFocusPainted(false);
        boutonPioche.setFont(new Font("SansSerif", Font.BOLD, 12));
        boutonPioche.addActionListener(e -> {
            if (estTourHumain()) {
                partie.piocherDansPioche();
            }
        });
        sidebar.add(boutonPioche);
        sidebar.add(Box.createVerticalStrut(6));

        boutonsVisibles = new JButton[Partie.NB_CARTES_VISIBLES];
        for (int i = 0; i < Partie.NB_CARTES_VISIBLES; i++) {
            final int index = i;
            JButton btn = new JButton();
            btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
            btn.setAlignmentX(LEFT_ALIGNMENT);
            btn.setFocusPainted(false);
            btn.setOpaque(true);
            btn.setContentAreaFilled(true);
            btn.setFont(new Font("SansSerif", Font.BOLD, 12));
            btn.addActionListener(e -> {
                if (estTourHumain()) {
                    partie.piocherCarteVisible(index);
                }
            });
            boutonsVisibles[i] = btn;
            sidebar.add(btn);
            sidebar.add(Box.createVerticalStrut(4));
        }

        sidebar.add(Box.createVerticalStrut(8));

        // Bouton Reprendre des objectifs
        boutonObjectifs = new JButton("Prendre des objectifs");
        boutonObjectifs.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        boutonObjectifs.setAlignmentX(LEFT_ALIGNMENT);
        boutonObjectifs.setFocusPainted(false);
        boutonObjectifs.setFont(new Font("SansSerif", Font.BOLD, 12));
        boutonObjectifs.addActionListener(e -> {
            if (estTourHumain()) {
                partie.demanderObjectifs();
            }
        });
        sidebar.add(boutonObjectifs);

        sidebar.add(Box.createVerticalStrut(12));

        // Bloc Mes objectifs
        JPanel enteteObj = new JPanel(new BorderLayout());
        enteteObj.setOpaque(false);
        enteteObj.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
        enteteObj.setAlignmentX(LEFT_ALIGNMENT);
        enteteObj.add(creerTitreSection("Mes objectifs"), BorderLayout.WEST);

        boutonMasquerObjectifs = new JButton("Masquer");
        boutonMasquerObjectifs.setFont(new Font("SansSerif", Font.PLAIN, 11));
        boutonMasquerObjectifs.setMargin(new java.awt.Insets(1, 6, 1, 6));
        boutonMasquerObjectifs.setFocusPainted(false);
        boutonMasquerObjectifs.addActionListener(e -> {
            objectifsMasques = !objectifsMasques;
            rafraichirObjectifs();
        });
        enteteObj.add(boutonMasquerObjectifs, BorderLayout.EAST);
        sidebar.add(enteteObj);
        sidebar.add(Box.createVerticalStrut(4));

        panneauObjectifs = new JPanel();
        panneauObjectifs.setLayout(new BoxLayout(panneauObjectifs, BoxLayout.Y_AXIS));
        panneauObjectifs.setOpaque(false);
        JScrollPane scrollObj = new JScrollPane(panneauObjectifs);
        scrollObj.setBorder(BorderFactory.createLineBorder(CouleursUI.BORDURE));
        scrollObj.setAlignmentX(LEFT_ALIGNMENT);
        scrollObj.setBackground(Color.WHITE);
        scrollObj.getViewport().setBackground(Color.WHITE);
        sidebar.add(scrollObj);

        add(sidebar, BorderLayout.EAST);

        // 4. Barre inférieure (main du joueur actif + bandeau dernière action + mini-journal)
        JPanel barreBas = new JPanel(new BorderLayout(0, 6));
        barreBas.setBackground(CouleursUI.FOND_BARRE);
        barreBas.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, CouleursUI.BORDURE),
                new EmptyBorder(8, 14, 8, 14)
        ));

        JPanel ligneMain = new JPanel(new BorderLayout(10, 0));
        ligneMain.setOpaque(false);
        JLabel titreMain = new JLabel("Ma main :");
        titreMain.setFont(new Font("SansSerif", Font.BOLD, 12));
        titreMain.setForeground(CouleursUI.TEXTE);
        ligneMain.add(titreMain, BorderLayout.WEST);

        panneauMain = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        panneauMain.setOpaque(false);
        ligneMain.add(panneauMain, BorderLayout.CENTER);
        barreBas.add(ligneMain, BorderLayout.NORTH);

        // Bandeau très visible pour la dernière action (notamment de l'IA)
        bandeauIA = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 3));
        bandeauIA.setBackground(new Color(255, 248, 228));
        bandeauIA.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(230, 178, 60), 1),
                new EmptyBorder(1, 6, 1, 8)
        ));
        bandeauIA.setVisible(false);

        pastilleIA = new JLabel("", SwingConstants.CENTER);
        pastilleIA.setPreferredSize(new Dimension(24, 18));
        pastilleIA.setOpaque(true);
        pastilleIA.setForeground(Color.WHITE);
        pastilleIA.setFont(new Font("SansSerif", Font.BOLD, 10));
        bandeauIA.add(pastilleIA);

        JLabel labelResumeIA = new JLabel("");
        labelResumeIA.setFont(new Font("SansSerif", Font.BOLD, 12));
        labelResumeIA.setForeground(CouleursUI.TEXTE);
        bandeauIA.add(labelResumeIA);
        bandeauIA.putClientProperty("label", labelResumeIA);

        // Zone message + mini-historique des 3 dernières actions
        JPanel zoneLogs = new JPanel(new BorderLayout(0, 4));
        zoneLogs.setOpaque(false);
        zoneLogs.add(bandeauIA, BorderLayout.NORTH);

        labelMessage = new JLabel(" ");
        labelMessage.setFont(new Font("SansSerif", Font.PLAIN, 12));
        labelMessage.setForeground(CouleursUI.TEXTE);
        zoneLogs.add(labelMessage, BorderLayout.CENTER);

        zoneHistorique = new javax.swing.JTextArea(3, 40);
        zoneHistorique.setEditable(false);
        zoneHistorique.setFont(new Font("SansSerif", Font.PLAIN, 11));
        zoneHistorique.setForeground(CouleursUI.TEXTE_DISCRET);
        zoneHistorique.setBackground(new Color(248, 246, 241));
        zoneHistorique.setBorder(new EmptyBorder(3, 6, 3, 6));
        JScrollPane scrollHist = new JScrollPane(zoneHistorique);
        scrollHist.setBorder(BorderFactory.createLineBorder(CouleursUI.BORDURE));
        scrollHist.setPreferredSize(new Dimension(0, 56));
        zoneLogs.add(scrollHist, BorderLayout.SOUTH);

        barreBas.add(zoneLogs, BorderLayout.CENTER);

        add(barreBas, BorderLayout.SOUTH);
    }

    private JLabel creerTitreSection(String texte) {
        JLabel l = new JLabel(texte.toUpperCase());
        l.setFont(new Font("SansSerif", Font.BOLD, 11));
        l.setForeground(CouleursUI.TEXTE_DISCRET);
        l.setAlignmentX(LEFT_ALIGNMENT);
        return l;
    }

    // =========================================================================
    // OBSERVATEUR PARTIE
    // =========================================================================

    @Override
    public void onPartieMiseAJour() {
        SwingUtilities.invokeLater(() -> {
            rafraichirTout();
            verifierEtapesAutomatiques();
        });
    }

    @Override
    public void onMessage(String message) {
        SwingUtilities.invokeLater(() -> labelMessage.setText(message));
    }

    private boolean estTourHumain() {
        return !partie.isEstTerminee() && !(partie.getJoueurActif() instanceof JoueurIA);
    }

    private int compterHumains() {
        int nb = 0;
        for (Joueur j : partie.getJoueurs()) {
            if (!(j instanceof JoueurIA)) {
                nb++;
            }
        }
        return nb;
    }

    // =========================================================================
    // RAFRAÎCHISSEMENT DE LA VUE
    // =========================================================================

    private void rafraichirTout() {
        Joueur actif = partie.getJoueurActif();
        int idxActif = partie.getIndexJoueurActif();

        pastilleTour.setBackground(CouleursUI.couleurJoueur(idxActif));
        pastilleTour.setText(Partie.etiquetteJoueur(partie.getJoueurs(), idxActif));
        labelTour.setText(partie.isEstTerminee() ? "Partie terminée" : "Tour de " + actif.getName());
        labelInstruction.setText(texteInstruction());
        labelDernierTour.setVisible(partie.isDernierTourDeclenche() && !partie.isEstTerminee());

        if (partie.getDernierMessage() != null && !partie.getDernierMessage().isEmpty()) {
            labelMessage.setText(partie.getDernierMessage());
        }

        // Bandeau dédié au dernier coup joué par l'IA
        String resumeIA = partie.getDernierResumeIA();
        if (resumeIA != null && !resumeIA.isEmpty()) {
            int idxIA = partie.getIndexDerniereIA();
            pastilleIA.setBackground(CouleursUI.couleurJoueur(idxIA));
            pastilleIA.setText(Partie.etiquetteJoueur(partie.getJoueurs(), idxIA));
            JLabel lbl = (JLabel) bandeauIA.getClientProperty("label");
            lbl.setText("Dernière action IA : " + resumeIA);
            bandeauIA.setVisible(true);
        } else {
            bandeauIA.setVisible(false);
        }

        // Mini-historique des actions récentes
        List<String> hist = partie.getHistoriqueActions();
        StringBuilder sb = new StringBuilder();
        for (String ligne : hist) {
            sb.append("• ").append(ligne).append('\n');
        }
        zoneHistorique.setText(sb.toString());
        zoneHistorique.setCaretPosition(zoneHistorique.getDocument().getLength());

        rafraichirJoueurs();
        rafraichirMarche();
        rafraichirObjectifs();
        rafraichirMain();
        panneauPlateau.repaint();
    }

    private String texteInstruction() {
        if (partie.isEstTerminee()) {
            return "— Consultez le classement final.";
        }
        if (partie.getJoueurActif() instanceof JoueurIA) {
            return "— L'IA réfléchit…";
        }
        switch (partie.getEtatTour()) {
            case ATTENTE_ACTION:
                return "— Piochez 2 cartes, cliquez sur une route ou prenez des objectifs.";
            case PIOCHE_DEUXIEME_CARTE:
                return "— Piochez votre 2e carte (pas de Joker visible).";
            case CHOIX_OBJECTIFS:
                return "— Sélectionnez vos objectifs à conserver.";
            default:
                return "";
        }
    }

    private void rafraichirJoueurs() {
        panneauJoueurs.removeAll();
        List<Joueur> joueurs = partie.getJoueurs();
        for (int i = 0; i < joueurs.size(); i++) {
            Joueur j = joueurs.get(i);
            boolean estActif = (i == partie.getIndexJoueurActif() && !partie.isEstTerminee());

            JPanel carte = new JPanel(new BorderLayout(8, 2));
            carte.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
            carte.setAlignmentX(LEFT_ALIGNMENT);
            carte.setBackground(estActif ? new Color(232, 242, 252) : Color.WHITE);
            carte.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(estActif ? CouleursUI.couleurJoueur(i) : CouleursUI.BORDURE, estActif ? 2 : 1),
                    new EmptyBorder(4, 8, 4, 8)
            ));

            JLabel badge = new JLabel(Partie.etiquetteJoueur(joueurs, i), SwingConstants.CENTER);
            badge.setPreferredSize(new Dimension(26, 20));
            badge.setOpaque(true);
            badge.setBackground(CouleursUI.couleurJoueur(i));
            badge.setForeground(Color.WHITE);
            badge.setFont(new Font("SansSerif", Font.BOLD, 10));
            badge.setBorder(BorderFactory.createLineBorder(CouleursUI.couleurJoueur(i).darker(), 1));
            JPanel wrapCarre = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 8));
            wrapCarre.setOpaque(false);
            wrapCarre.add(badge);
            carte.add(wrapCarre, BorderLayout.WEST);

            JPanel infos = new JPanel(new GridLayout(2, 1));
            infos.setOpaque(false);
            String tagIA = (j instanceof JoueurIA) ? " (IA)" : "";
            JLabel nom = new JLabel(j.getName() + tagIA);
            nom.setFont(new Font("SansSerif", Font.BOLD, 12));
            nom.setForeground(CouleursUI.TEXTE);
            JLabel stats = new JLabel(j.getScore() + " pts  •  " + j.getNavette() + " wag.  •  "
                    + j.getHand().size() + " cartes  •  " + j.getObjectives().size() + " obj.");
            stats.setFont(new Font("SansSerif", Font.PLAIN, 11));
            stats.setForeground(CouleursUI.TEXTE_DISCRET);
            infos.add(nom);
            infos.add(stats);
            carte.add(infos, BorderLayout.CENTER);

            panneauJoueurs.add(carte);
            panneauJoueurs.add(Box.createVerticalStrut(4));
        }
        panneauJoueurs.revalidate();
        panneauJoueurs.repaint();
    }

    private void rafraichirMarche() {
        boolean peutPiocher = estTourHumain()
                && (partie.getEtatTour() == EtatTour.ATTENTE_ACTION
                || partie.getEtatTour() == EtatTour.PIOCHE_DEUXIEME_CARTE);

        int taillePioche = partie.getTaillePiocheTransport();
        int tailleDef = partie.getTailleDefausseTransport();
        boutonPioche.setText("Pioche cachée (" + taillePioche + (tailleDef > 0 ? " + " + tailleDef + " déf." : "") + ")");
        boutonPioche.setEnabled(peutPiocher && (taillePioche + tailleDef > 0));

        List<CarteTransport> visibles = partie.getCartesVisibles();
        for (int i = 0; i < boutonsVisibles.length; i++) {
            JButton btn = boutonsVisibles[i];
            if (i < visibles.size()) {
                Couleur c = visibles.get(i).getCouleur();
                boolean jokerInterdit = (partie.getEtatTour() == EtatTour.PIOCHE_DEUXIEME_CARTE && c == Couleur.JOKER);
                btn.setVisible(true);
                btn.setText(c == Couleur.JOKER ? "★ JOKER (fin du tour)" : Partie.nomCouleur(c));
                btn.setBackground(CouleursUI.couleurCarte(c));
                btn.setForeground(CouleursUI.couleurTexteSur(c));
                btn.setBorder(BorderFactory.createLineBorder(
                        c == Couleur.BLANC ? new Color(150, 150, 150) : CouleursUI.couleurCarte(c).darker(), 1));
                btn.setEnabled(peutPiocher && !jokerInterdit);
            } else {
                btn.setVisible(false);
            }
        }

        boutonObjectifs.setText("Prendre des objectifs (" + partie.getTaillePiocheObjectifs() + ")");
        boutonObjectifs.setEnabled(estTourHumain() && partie.peutPiocherObjectifs());
    }

    private void rafraichirObjectifs() {
        panneauObjectifs.removeAll();
        boolean multiHumains = compterHumains() >= 2;
        boutonMasquerObjectifs.setVisible(multiHumains);
        boutonMasquerObjectifs.setText(objectifsMasques ? "Afficher" : "Masquer");

        Joueur j = partie.getJoueurActif();
        if (j instanceof JoueurIA) {
            ajouterLigneTexte(panneauObjectifs, "(Objectifs secrets de l'IA)", CouleursUI.TEXTE_DISCRET);
        } else if (multiHumains && objectifsMasques) {
            ajouterLigneTexte(panneauObjectifs, "Masqués — cliquez « Afficher ».", CouleursUI.TEXTE_DISCRET);
        } else if (j.getObjectives().isEmpty()) {
            ajouterLigneTexte(panneauObjectifs, "Aucun objectif pour l'instant.", CouleursUI.TEXTE_DISCRET);
        } else {
            for (CarteObjectif o : j.getObjectives()) {
                boolean fait = GestionnaireReseau.estObjectifValide(o, j);
                JPanel ligne = new JPanel(new BorderLayout(6, 0));
                ligne.setOpaque(false);
                ligne.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
                ligne.setAlignmentX(LEFT_ALIGNMENT);
                ligne.setBorder(new EmptyBorder(3, 6, 3, 6));

                JLabel icone = new JLabel(fait ? "✓" : "○");
                icone.setFont(new Font("SansSerif", Font.BOLD, 13));
                icone.setForeground(fait ? CouleursUI.VERT_VALIDE : CouleursUI.TEXTE_DISCRET);

                JLabel texte = new JLabel(o.getTitle());
                texte.setFont(new Font("SansSerif", Font.PLAIN, 11));
                texte.setForeground(fait ? CouleursUI.VERT_VALIDE : CouleursUI.TEXTE);

                JLabel pts = new JLabel(o.getValue() + " pts");
                pts.setFont(new Font("SansSerif", Font.BOLD, 11));
                pts.setForeground(fait ? CouleursUI.VERT_VALIDE : CouleursUI.TEXTE_DISCRET);

                ligne.add(icone, BorderLayout.WEST);
                ligne.add(texte, BorderLayout.CENTER);
                ligne.add(pts, BorderLayout.EAST);
                panneauObjectifs.add(ligne);
            }
        }
        panneauObjectifs.revalidate();
        panneauObjectifs.repaint();
    }

    private void ajouterLigneTexte(JPanel cible, String texte, Color couleur) {
        JLabel l = new JLabel(texte);
        l.setFont(new Font("SansSerif", Font.ITALIC, 11));
        l.setForeground(couleur);
        l.setBorder(new EmptyBorder(6, 8, 6, 8));
        l.setAlignmentX(LEFT_ALIGNMENT);
        cible.add(l);
    }

    private void rafraichirMain() {
        panneauMain.removeAll();
        Joueur actif = partie.getJoueurActif();

        if (actif instanceof JoueurIA) {
            JLabel l = new JLabel("Main secrète de " + actif.getName() + " (" + actif.getHand().size() + " cartes)");
            l.setFont(new Font("SansSerif", Font.ITALIC, 12));
            l.setForeground(CouleursUI.TEXTE_DISCRET);
            panneauMain.add(l);
        } else {
            boolean auMoinsUne = false;
            for (Couleur c : Couleur.values()) {
                if (c == Couleur.GRIS) {
                    continue;
                }
                int nb = actif.compteCarte(c);
                if (nb > 0) {
                    auMoinsUne = true;
                    String label = (c == Couleur.JOKER ? "★ Joker : " : Partie.nomCouleur(c) + " : ") + nb;
                    JLabel chip = new JLabel(label);
                    chip.setOpaque(true);
                    chip.setBackground(CouleursUI.couleurCarte(c));
                    chip.setForeground(CouleursUI.couleurTexteSur(c));
                    chip.setFont(new Font("SansSerif", Font.BOLD, 12));
                    chip.setBorder(BorderFactory.createCompoundBorder(
                            BorderFactory.createLineBorder(
                                    c == Couleur.BLANC ? new Color(150, 150, 150) : CouleursUI.couleurCarte(c).darker(), 1),
                            new EmptyBorder(4, 10, 4, 10)
                    ));
                    panneauMain.add(chip);
                }
            }
            if (!auMoinsUne) {
                JLabel vide = new JLabel("Aucune carte en main");
                vide.setFont(new Font("SansSerif", Font.ITALIC, 12));
                vide.setForeground(CouleursUI.TEXTE_DISCRET);
                panneauMain.add(vide);
            }
        }
        panneauMain.revalidate();
        panneauMain.repaint();
    }

    // =========================================================================
    // INTERACTIONS JOUEUR & DIALOGUES
    // =========================================================================

    private void onRouteCliquee(Route route) {
        if (!estTourHumain()) {
            return;
        }
        if (partie.getEtatTour() != EtatTour.ATTENTE_ACTION) {
            labelMessage.setText("Terminez d'abord votre action en cours (piochez une 2e carte ou choisissez vos objectifs).");
            return;
        }
        Joueur actif = partie.getJoueurActif();
        if (route.getProprietaire() != null) {
            labelMessage.setText("Cette route appartient déjà à " + route.getProprietaire().getName() + ".");
            return;
        }
        if (!route.estDisponible(partie.getJoueurs().size())) {
            labelMessage.setText("Route double bloquée (à 2 ou 3 joueurs, une seule voie est utilisable).");
            return;
        }
        if (route.estDouble() && route.getVoieParallele().getProprietaire() == actif) {
            labelMessage.setText("Vous possédez déjà la voie parallèle de cette route double.");
            return;
        }
        if (actif.getNavette() < route.getLongueur()) {
            labelMessage.setText("Pas assez de navettes restantes (" + actif.getNavette() + "/" + route.getLongueur() + ").");
            return;
        }

        List<Couleur> couleurs = partie.couleursPaiementPossibles(actif, route);
        if (couleurs.isEmpty()) {
            labelMessage.setText("Cartes insuffisantes pour prendre " + route.getStationA().getNom()
                    + " ↔ " + route.getStationB().getNom() + " (" + route.getLongueur() + " " + Partie.nomCouleur(route.getCouleur()) + ").");
            return;
        }

        // Construire la liste des paiements valides (couleur, nbJoker)
        List<OptionPaiement> options = new ArrayList<>();
        for (Couleur c : couleurs) {
            for (int nbJoker : partie.optionsJokersPour(actif, route, c)) {
                options.add(new OptionPaiement(c, nbJoker, route.getLongueur()));
            }
        }

        String titreRoute = route.getStationA().getNom() + " ↔ " + route.getStationB().getNom()
                + " (" + route.getLongueur() + " wag. • +" + Partie.pointsRoute(route.getLongueur()) + " pts)";

        if (options.size() == 1) {
            OptionPaiement unique = options.get(0);
            int rep = JOptionPane.showConfirmDialog(
                    this,
                    "Prendre la route " + titreRoute + "\nen payant : " + unique + " ?",
                    "Prendre une route",
                    JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.QUESTION_MESSAGE
            );
            if (rep == JOptionPane.OK_OPTION) {
                partie.acheterRoute(route, unique.nbJoker, unique.couleur);
            }
        } else {
            JComboBox<OptionPaiement> combo = new JComboBox<>(options.toArray(new OptionPaiement[0]));
            JPanel p = new JPanel(new BorderLayout(0, 8));
            p.add(new JLabel("Route : " + titreRoute), BorderLayout.NORTH);
            p.add(new JLabel("Choisissez le paiement :"), BorderLayout.CENTER);
            p.add(combo, BorderLayout.SOUTH);

            int rep = JOptionPane.showConfirmDialog(
                    this,
                    p,
                    "Prendre une route",
                    JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE
            );
            if (rep == JOptionPane.OK_OPTION && combo.getSelectedItem() != null) {
                OptionPaiement choix = (OptionPaiement) combo.getSelectedItem();
                partie.acheterRoute(route, choix.nbJoker, choix.couleur);
            }
        }
    }

    private static class OptionPaiement {
        final Couleur couleur;
        final int nbJoker;
        final int longueur;

        OptionPaiement(Couleur couleur, int nbJoker, int longueur) {
            this.couleur = couleur;
            this.nbJoker = nbJoker;
            this.longueur = longueur;
        }

        @Override
        public String toString() {
            int nbCouleur = longueur - nbJoker;
            if (nbJoker == 0) {
                return nbCouleur + " " + Partie.nomCouleur(couleur);
            }
            if (nbCouleur == 0) {
                return nbJoker + " Joker";
            }
            return nbCouleur + " " + Partie.nomCouleur(couleur) + " + " + nbJoker + " Joker";
        }
    }

    private void verifierEtapesAutomatiques() {
        arreterTimerIA();

        if (partie.isEstTerminee()) {
            if (!dialogueFinAffiche) {
                dialogueFinAffiche = true;
                SwingUtilities.invokeLater(this::afficherDialogueFinPartie);
            }
            return;
        }

        if (partie.getEtatTour() == EtatTour.CHOIX_OBJECTIFS && !(partie.getJoueurActif() instanceof JoueurIA)) {
            if (!dialogueOuvert) {
                SwingUtilities.invokeLater(this::afficherDialogueChoixObjectifs);
            }
            return;
        }

        if (partie.getJoueurActif() instanceof JoueurIA && partie.getEtatTour() == EtatTour.ATTENTE_ACTION) {
            timerIA = new Timer(750, e -> partie.jouerTourIA());
            timerIA.setRepeats(false);
            timerIA.start();
        }
    }

    private void arreterTimerIA() {
        if (timerIA != null && timerIA.isRunning()) {
            timerIA.stop();
        }
    }

    private void afficherDialogueChoixObjectifs() {
        if (dialogueOuvert || partie.getEtatTour() != EtatTour.CHOIX_OBJECTIFS) {
            return;
        }
        dialogueOuvert = true;
        try {
            List<CarteObjectif> proposes = new ArrayList<>(partie.getObjectifsProposes());
            int min = partie.getMinObjectifsAGarder();
            Joueur actif = partie.getJoueurActif();

            while (true) {
                JPanel panel = new JPanel();
                panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
                panel.add(new JLabel("<html><b>" + actif.getName() + "</b> — conservez au moins <b>"
                        + min + "</b> objectif(s) :</html>"));
                panel.add(Box.createVerticalStrut(8));

                List<JCheckBox> cases = new ArrayList<>();
                for (CarteObjectif co : proposes) {
                    JCheckBox cb = new JCheckBox(co.getTitle() + "  (" + co.getValue() + " pts)");
                    cb.setFont(new Font("SansSerif", Font.PLAIN, 13));
                    cb.setSelected(partie.isPhaseInitialeObjectifs() && cases.size() < min);
                    cases.add(cb);
                    panel.add(cb);
                    panel.add(Box.createVerticalStrut(4));
                }

                String titre = partie.isPhaseInitialeObjectifs()
                        ? "Objectifs de départ — " + actif.getName()
                        : "Nouveaux objectifs — " + actif.getName();

                int rep = JOptionPane.showOptionDialog(
                        this,
                        panel,
                        titre,
                        JOptionPane.DEFAULT_OPTION,
                        JOptionPane.PLAIN_MESSAGE,
                        null,
                        new Object[]{"Valider"},
                        "Valider"
                );
                // Même si l'utilisateur ferme la fenêtre, on redemande tant que le minimum n'est pas coché
                List<CarteObjectif> gardes = new ArrayList<>();
                for (int i = 0; i < proposes.size(); i++) {
                    if (cases.get(i).isSelected()) {
                        gardes.add(proposes.get(i));
                    }
                }
                if (rep == 0 && gardes.size() >= min) {
                    partie.validerChoixObjectifs(gardes);
                    break;
                } else {
                    JOptionPane.showMessageDialog(
                            this,
                            "Veuillez sélectionner au moins " + min + " objectif(s).",
                            "Sélection insuffisante",
                            JOptionPane.WARNING_MESSAGE
                    );
                }
            }
        } finally {
            dialogueOuvert = false;
        }
    }

    private void afficherDialogueFinPartie() {
        List<Partie.ResultatJoueur> classement = partie.getClassementFinal();
        List<Joueur> vainqueurs = partie.getVainqueurs();

        JPanel root = new JPanel(new BorderLayout(0, 10));

        String titreGagnant;
        if (vainqueurs.size() == 1) {
            titreGagnant = "Vainqueur : " + vainqueurs.get(0).getName() + " !";
        } else {
            StringBuilder sb = new StringBuilder("Égalité : ");
            for (int i = 0; i < vainqueurs.size(); i++) {
                if (i > 0) sb.append(", ");
                sb.append(vainqueurs.get(i).getName());
            }
            titreGagnant = sb.toString();
        }
        JLabel entete = new JLabel(titreGagnant, SwingConstants.CENTER);
        entete.setFont(new Font("SansSerif", Font.BOLD, 17));
        entete.setForeground(new Color(18, 92, 168));
        root.add(entete, BorderLayout.NORTH);

        String[] colonnes = {"#", "Joueur", "Routes", "Objectifs", "Plus long", "Bonus +10", "TOTAL"};
        DefaultTableModel model = new DefaultTableModel(colonnes, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        for (int i = 0; i < classement.size(); i++) {
            Partie.ResultatJoueur r = classement.get(i);
            String strObj = (r.pointsObjectifs >= 0 ? "+" : "") + r.pointsObjectifs
                    + " (" + r.nbObjectifsReussis + "✓ / " + r.nbObjectifsEchoues + "✗)";
            model.addRow(new Object[]{
                    i + 1,
                    r.joueur.getName(),
                    r.pointsRoutes,
                    strObj,
                    r.longueurPlusLongChemin + " wag.",
                    r.aBonusChemin ? "+10" : "—",
                    r.scoreTotal
            });
        }

        JTable table = new JTable(model);
        table.setRowHeight(26);
        table.setFont(new Font("SansSerif", Font.PLAIN, 12));
        table.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12));
        JScrollPane scroll = new JScrollPane(table);
        scroll.setPreferredSize(new Dimension(560, Math.min(200, 36 + classement.size() * 28)));
        root.add(scroll, BorderLayout.CENTER);

        Object[] choix = {"Nouvelle partie", "Fermer"};
        int rep = JOptionPane.showOptionDialog(
                this,
                root,
                "Fin de la partie — Scores finaux",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.PLAIN_MESSAGE,
                null,
                choix,
                choix[0]
        );
        if (rep == 0) {
            ouvrirNouvellePartie();
        }
    }

    private void afficherAideRapide() {
        String aide = "<html><body style='width:340px'>"
                + "<h3>Règles rapides — Aventuriers du Rail (UTBM)</h3>"
                + "<p>À votre tour, choisissez <b>une seule action</b> :</p>"
                + "<ul>"
                + "<li><b>Piocher 2 cartes transport</b> (pioche cachée ou cartes visibles).<br>"
                + "Un Joker visible compte pour tout le tour et ne peut pas être pris en 2e carte.</li>"
                + "<li><b>Prendre une route</b> en cliquant directement dessus sur la carte.<br>"
                + "Score : 1 wag. = 1 pt, 2 = 2 pts, 3 = 4 pts, 4 = 7 pts.<br>"
                + "Les routes grises se paient avec n'importe quelle couleur.</li>"
                + "<li><b>Prendre des objectifs</b> (piochez jusqu'à 3, gardez-en au moins 1).</li>"
                + "</ul>"
                + "<p><b>Fin :</b> dès qu'un joueur a 2 navettes ou moins, chacun joue un dernier tour. "
                + "On ajoute les objectifs réussis, on retire ceux ratés, et le plus long chemin continu gagne <b>+10 pts</b>.</p>"
                + "</body></html>";
        JOptionPane.showMessageDialog(this, aide, "Aide rapide", JOptionPane.INFORMATION_MESSAGE);
    }

    private void ouvrirNouvellePartie() {
        List<Partie.ConfigJoueur> configs = demanderConfigurationJoueurs(this);
        if (configs == null) {
            return;
        }
        arreterTimerIA();
        dialogueFinAffiche = false;
        objectifsMasques = false;

        this.partie = new Partie(configs);
        this.partie.addListener(this);
        this.panneauPlateau.setPartie(this.partie);
        rafraichirTout();
        verifierEtapesAutomatiques();
    }

    /** Boîte de dialogue simple pour choisir le nombre et le type de joueurs (2 à 4). */
    public static List<Partie.ConfigJoueur> demanderConfigurationJoueurs(JComponent parent) {
        return demanderConfigurationJoueursImpl(parent);
    }

    public static List<Partie.ConfigJoueur> demanderConfigurationJoueurs(JFrame parent) {
        return demanderConfigurationJoueursImpl(parent);
    }

    private static List<Partie.ConfigJoueur> demanderConfigurationJoueursImpl(java.awt.Component parent) {
        JSpinner spinnerNb = new JSpinner(new SpinnerNumberModel(2, 2, 4, 1));
        String[] nomsDefaut = {"Joueur 1", "Bot UTBM", "Joueur 3", "Bot Belfort"};
        boolean[] iaDefaut = {false, true, false, true};

        JTextField[] champsNoms = new JTextField[4];
        JCheckBox[] casesIA = new JCheckBox[4];
        JPanel grille = new JPanel(new GridLayout(4, 2, 8, 6));

        for (int i = 0; i < 4; i++) {
            champsNoms[i] = new JTextField(nomsDefaut[i], 14);
            casesIA[i] = new JCheckBox("IA", iaDefaut[i]);
            boolean actif = i < 2;
            champsNoms[i].setEnabled(actif);
            casesIA[i].setEnabled(actif);
            grille.add(champsNoms[i]);
            grille.add(casesIA[i]);
        }

        spinnerNb.addChangeListener(e -> {
            int n = (int) spinnerNb.getValue();
            for (int i = 0; i < 4; i++) {
                champsNoms[i].setEnabled(i < n);
                casesIA[i].setEnabled(i < n);
            }
        });

        JPanel root = new JPanel(new BorderLayout(0, 10));
        JPanel haut = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        haut.add(new JLabel("Nombre de joueurs :"));
        haut.add(spinnerNb);
        root.add(haut, BorderLayout.NORTH);
        root.add(grille, BorderLayout.CENTER);

        int rep = JOptionPane.showConfirmDialog(
                parent,
                root,
                "Nouvelle partie — Les Aventuriers du Rail (UTBM)",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );
        if (rep != JOptionPane.OK_OPTION) {
            return null;
        }

        int n = (int) spinnerNb.getValue();
        List<Partie.ConfigJoueur> configs = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            String nom = champsNoms[i].getText().trim();
            if (nom.isEmpty()) {
                nom = nomsDefaut[i];
            }
            configs.add(new Partie.ConfigJoueur(nom, casesIA[i].isSelected()));
        }
        return configs;
    }
}
