import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.JTextComponent;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Formulaire de prise de notes cliniques, 100 % local.
 * Java 17+, aucune bibliothèque externe.
 */
public final class EntretienClinique extends JFrame {
    private static final Color BG = new Color(0xF2F5F7);
    private static final Color INK = new Color(0x243447);
    private static final Color MUTED = new Color(0x526576);
    private static final Color ACCENT = new Color(0x176B72);
    private static final Color BORDER = new Color(0xDCE4E9);
    private static final String PLACEHOLDER = "-- Sélectionner --";
    private static final String[] TYPES = {
        "HDJ M1", "HDJ M2", "HDJ M3",
        "premier entretien orienté par les professionnel(le)s du service",
        "entretien de suivi psychothérapeutique"
    };
    private static final String[] HUMEUR = {
        "Oui (symptomatologie dépressive observée)",
        "Non (aucune symptomatologie dépressive observée)"
    };
    private static final String[] OUI_NON = {"Oui", "Non"};
    private static final String[] ASSOCIATIONS = {
        "Un projet clair de passage à l'acte",
        "Des facteurs de protection",
        "Des antécédents de passage à l'acte",
        "Des moyens létaux à disposition",
        "Sans projet de passage à l'acte"
    };
    private static final String[] ACT = {
        "Le désespoir créatif", "Les valeurs", "Les actions engagées",
        "La défusion", "Le contact avec l'instant présent",
        "L'acceptation", "Le soi comme contexte"
    };

    private final JTextField nom = new JTextField();
    private final JComboBox<String> type = choix(TYPES);
    private final JTextArea demande = zone(3);
    private final JComboBox<String> humeur = choix(HUMEUR);
    private final JComboBox<String> anxiete = choix(OUI_NON);
    private final JComboBox<String> idees = choix(OUI_NON);
    private final JCheckBox[] associations = cases(ASSOCIATIONS);
    private final JTextArea complementIdees = zone(3);
    private final JTextArea remarque = zone(3);
    private final JCheckBox[] axesAct = cases(ACT);
    private final JTextArea travail = zone(3);
    private final JComboBox<String> tache = choix(OUI_NON);
    private final JComboBox<String> rdv = choix(OUI_NON);
    private final JTextArea transmission = zone(3);
    private final JTextArea resultat = zone(10);

    private final JLabel statut = new JLabel("Renseignez le formulaire, puis cliquez sur Générer.");
    private final JButton generer = bouton("Générer", true);
    private final JButton selectionner = bouton("Sélectionner tout", false);
    private final JButton copier = bouton("Copier", false);
    private final JButton reinitialiser = bouton("Réinitialiser", false);
    private boolean reinitialisationEnCours;
    private boolean paragrapheValide;

    public EntretienClinique() {
        super("Entretien clinique / Suivi");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(560, 500));
        setSize(1100, 850);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout(0, 0));
        root.setBackground(BG);
        root.setBorder(new EmptyBorder(22, 24, 16, 24));

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        JLabel titre = new JLabel("Entretien clinique / Suivi");
        titre.setFont(titre.getFont().deriveFont(Font.BOLD, 26f));
        titre.setForeground(INK);
        JLabel sousTitre = new JLabel("Formulaire local • Aucun enregistrement automatique");
        sousTitre.setForeground(MUTED);
        titre.setAlignmentX(LEFT_ALIGNMENT);
        sousTitre.setAlignmentX(LEFT_ALIGNMENT);
        header.add(titre);
        header.add(Box.createVerticalStrut(5));
        header.add(sousTitre);
        header.add(Box.createVerticalStrut(18));
        root.add(header, BorderLayout.NORTH);

        JPanel formulaire = new JPanel();
        formulaire.setBackground(BG);
        formulaire.setLayout(new BoxLayout(formulaire, BoxLayout.Y_AXIS));
        formulaire.setBorder(new EmptyBorder(0, 1, 0, 7));

        JPanel general = section("Informations générales");
        ajouter(general, "Nom / Prénom", nom);
        ajouter(general, "Type de suivi", type);
        ajouter(general, "Demande (motif / demande exprimée)", defilement(demande));
        formulaire.add(general);
        formulaire.add(Box.createVerticalStrut(12));

        JPanel clinique = section("Évaluation clinique");
        ajouter(clinique, "Humeur", humeur);
        ajouter(clinique, "Anxiété", anxiete);
        ajouter(clinique, "Idées suicidaires", idees);
        ajouter(clinique, "Éléments associés (multi-choix)", groupe(associations));
        ajouter(clinique, "Complément (idées suicidaires / précisions)", defilement(complementIdees));
        ajouter(clinique, "Remarque complémentaire (entretien clinique)", defilement(remarque));
        formulaire.add(clinique);
        formulaire.add(Box.createVerticalStrut(12));

        JPanel therapie = section("Travail thérapeutique");
        ajouter(therapie, "Axes ACT (multi-choix)", groupe(axesAct));
        ajouter(therapie, "Commentaire (travail thérapeutique)", defilement(travail));
        ajouter(therapie, "Tâche à domicile", tache);
        ajouter(therapie, "Programmation d'un nouveau RDV", rdv);
        ajouter(therapie, "Commentaire fin / transmission", defilement(transmission));
        formulaire.add(therapie);
        formulaire.add(Box.createVerticalStrut(8));

        JScrollPane formulaireScroll = new JScrollPane(formulaire);
        formulaireScroll.setBorder(null);
        formulaireScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        formulaireScroll.getVerticalScrollBar().setUnitIncrement(18);

        JPanel sortie = section("Paragraphe final (à copier)");
        sortie.setLayout(new BorderLayout(0, 12));
        JLabel aide = new JLabel("<html>Vérifiez le texte généré avant de le copier dans le dossier clinique.</html>");
        aide.setForeground(MUTED);
        sortie.add(aide, BorderLayout.NORTH);
        resultat.setEditable(false);
        resultat.setBackground(new Color(0xF8FAFC));
        resultat.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 15));
        resultat.setMargin(new Insets(12, 12, 12, 12));
        sortie.add(defilement(resultat), BorderLayout.CENTER);
        JPanel actions = new JPanel(new GridLayout(2, 2, 8, 8));
        actions.setOpaque(false);
        actions.add(generer);
        actions.add(copier);
        actions.add(selectionner);
        actions.add(reinitialiser);
        sortie.add(actions, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, formulaireScroll, sortie);
        split.setResizeWeight(0.54);
        split.setContinuousLayout(true);
        split.setBorder(null);
        split.setDividerSize(10);
        root.add(split, BorderLayout.CENTER);

        statut.setForeground(MUTED);
        statut.setBorder(new EmptyBorder(12, 0, 0, 0));
        root.add(statut, BorderLayout.SOUTH);
        setContentPane(root);

        selectionner.setEnabled(false);
        copier.setEnabled(false);
        generer.addActionListener(e -> generer());
        selectionner.addActionListener(e -> {
            resultat.requestFocusInWindow();
            resultat.selectAll();
            statut.setText("Paragraphe sélectionné.");
        });
        copier.addActionListener(e -> copier());
        reinitialiser.addActionListener(e -> reinitialiser());
        getRootPane().setDefaultButton(generer);

        DocumentListener listener = new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { invalider(); }
            public void removeUpdate(DocumentEvent e) { invalider(); }
            public void changedUpdate(DocumentEvent e) { invalider(); }
        };
        for (JTextComponent champ : champsTexte()) champ.getDocument().addDocumentListener(listener);
        for (JComboBox<?> c : listes()) c.addActionListener(e -> invalider());
        for (JCheckBox c : associations) c.addItemListener(e -> invalider());
        for (JCheckBox c : axesAct) c.addItemListener(e -> invalider());
        SwingUtilities.invokeLater(() -> split.setDividerLocation(0.54));
    }

    private static JComboBox<String> choix(String[] valeurs) {
        JComboBox<String> c = new JComboBox<>();
        c.addItem(PLACEHOLDER);
        for (String valeur : valeurs) c.addItem(valeur);
        c.setSelectedIndex(0);
        c.setBackground(Color.WHITE);
        c.setForeground(INK);
        c.setMaximumRowCount(8);
        // Keep the popup's full wording, without forcing a wide layout.
        c.setPrototypeDisplayValue("Symptomatologie dépressive");
        return c;
    }

    private static JTextArea zone(int lignes) {
        JTextArea area = new JTextArea(lignes, 24);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setForeground(INK);
        area.setMargin(new Insets(7, 9, 7, 9));
        return area;
    }

    private static JCheckBox[] cases(String[] valeurs) {
        JCheckBox[] cases = new JCheckBox[valeurs.length];
        for (int i = 0; i < valeurs.length; i++) {
            cases[i] = new JCheckBox(valeurs[i]);
            cases[i].setOpaque(false);
            cases[i].setForeground(INK);
        }
        return cases;
    }

    private static JPanel groupe(JCheckBox[] cases) {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        for (JCheckBox c : cases) {
            c.setAlignmentX(LEFT_ALIGNMENT);
            panel.add(c);
        }
        return panel;
    }

    private static JPanel section(String titre) {
        JPanel panel = new JPanel();
        panel.setBackground(Color.WHITE);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(new CompoundBorder(new TitledBorder(
            new LineBorder(BORDER, 1, true), titre, TitledBorder.LEADING,
            TitledBorder.TOP, new Font(Font.SANS_SERIF, Font.BOLD, 15), ACCENT),
            new EmptyBorder(9, 13, 12, 13)));
        panel.setAlignmentX(LEFT_ALIGNMENT);
        return panel;
    }

    private static JScrollPane defilement(JTextArea texte) {
        JScrollPane p = new JScrollPane(texte);
        p.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        p.setBorder(new LineBorder(BORDER, 1, true));
        return p;
    }

    private static void ajouter(JPanel parent, String libelle, JComponent champ) {
        JLabel label = new JLabel(libelle);
        label.setForeground(INK);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 13f));
        label.setAlignmentX(LEFT_ALIGNMENT);
        label.setLabelFor(champ instanceof JScrollPane p ? (Component) p.getViewport().getView() : champ);
        champ.setAlignmentX(LEFT_ALIGNMENT);
        champ.setMaximumSize(new Dimension(Integer.MAX_VALUE, champ.getPreferredSize().height));
        parent.add(label);
        parent.add(Box.createVerticalStrut(5));
        parent.add(champ);
        parent.add(Box.createVerticalStrut(11));
    }

    private static JButton bouton(String texte, boolean principal) {
        JButton b = new JButton(texte);
        b.setFocusPainted(true);
        b.setMargin(new Insets(10, 10, 10, 10));
        b.setFont(b.getFont().deriveFont(Font.BOLD, 13f));
        if (principal) {
            b.setBackground(ACCENT);
            b.setForeground(Color.WHITE);
        }
        return b;
    }

    private JTextComponent[] champsTexte() {
        return new JTextComponent[] {nom, demande, complementIdees, remarque, travail, transmission};
    }

    private JComboBox<?>[] listes() {
        return new JComboBox<?>[] {type, humeur, anxiete, idees, tache, rdv};
    }

    private void invalider() {
        if (reinitialisationEnCours) return;
        paragrapheValide = false;
        copier.setEnabled(false);
        selectionner.setEnabled(false);
        if (!resultat.getText().isBlank()) {
            resultat.setText("");
            statut.setText("Formulaire modifié : générez à nouveau le paragraphe.");
        } else {
            statut.setText("Cliquez sur Générer pour produire le paragraphe.");
        }
    }

    private static String valeur(JComboBox<String> c) {
        return c.getSelectedIndex() <= 0 ? "" : Objects.toString(c.getSelectedItem(), "");
    }

    private static List<String> selection(JCheckBox[] cases) {
        List<String> liste = new ArrayList<>();
        for (JCheckBox c : cases) if (c.isSelected()) liste.add(c.getText());
        return liste;
    }

    private void generer() {
        Fiche fiche = new Fiche(nom.getText(), valeur(type), demande.getText(),
            valeur(humeur), valeur(anxiete), valeur(idees), selection(associations),
            complementIdees.getText(), remarque.getText(), selection(axesAct),
            travail.getText(), valeur(tache), valeur(rdv), transmission.getText());
        try {
            String texte = produire(fiche);
            if (texte.isBlank()) {
                statut.setText("Renseignez au moins un champ.");
                return;
            }
            resultat.setText(texte);
            resultat.setCaretPosition(0);
            paragrapheValide = true;
            copier.setEnabled(true);
            selectionner.setEnabled(true);
            statut.setText("Paragraphe généré. Vérifiez son contenu avant de le copier.");
        } catch (IllegalArgumentException ex) {
            statut.setText("Vérifiez les éléments associés.");
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Sélections contradictoires",
                JOptionPane.WARNING_MESSAGE);
        }
    }

    private void copier() {
        if (!paragrapheValide || resultat.getText().isBlank()) return;
        try {
            Toolkit.getDefaultToolkit().getSystemClipboard()
                .setContents(new StringSelection(resultat.getText()), null);
            statut.setText("Paragraphe copié dans le presse-papiers du système.");
        } catch (IllegalStateException | SecurityException ex) {
            resultat.requestFocusInWindow();
            resultat.selectAll();
            statut.setText("Copie indisponible : utilisez Ctrl+C (ou Cmd+C sur macOS).");
        }
    }

    private void reinitialiser() {
        boolean contenu = !resultat.getText().isBlank();
        for (JTextComponent c : champsTexte()) contenu |= !c.getText().isBlank();
        for (JComboBox<?> c : listes()) contenu |= c.getSelectedIndex() > 0;
        for (JCheckBox c : associations) contenu |= c.isSelected();
        for (JCheckBox c : axesAct) contenu |= c.isSelected();
        if (contenu && JOptionPane.showConfirmDialog(this,
                "Effacer tous les champs et le paragraphe ?\nLe presse-papiers du système ne sera pas effacé.",
                "Réinitialiser", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE)
                != JOptionPane.YES_OPTION) return;
        reinitialisationEnCours = true;
        try {
            for (JTextComponent c : champsTexte()) c.setText("");
            for (JComboBox<?> c : listes()) c.setSelectedIndex(0);
            for (JCheckBox c : associations) c.setSelected(false);
            for (JCheckBox c : axesAct) c.setSelected(false);
            resultat.setText("");
        } finally {
            reinitialisationEnCours = false;
        }
        paragrapheValide = false;
        copier.setEnabled(false);
        selectionner.setEnabled(false);
        statut.setText("Formulaire réinitialisé.");
        nom.requestFocusInWindow();
    }

    // Le moteur de génération est indépendant de l'interface et testable.
    record Fiche(String nom, String type, String demande, String humeur,
                 String anxiete, String idees, List<String> associations,
                 String complement, String remarque, List<String> axes,
                 String travail, String tache, String rdv, String transmission) {}

    static String produire(Fiche f) {
        if (f.associations().contains(ASSOCIATIONS[0]) &&
            f.associations().contains(ASSOCIATIONS[4])) {
            throw new IllegalArgumentException(
                "Les options « Un projet clair de passage à l'acte » et « Sans projet de passage à l'acte »\n" +
                "sont toutes deux cochées. Vérifiez la sélection avant de générer le paragraphe.");
        }
        List<String> phrases = new ArrayList<>();
        ajouterPhrase(phrases, "Nom / Prénom : ", f.nom());
        ajouterPhrase(phrases, "Type de suivi : ", f.type());
        ajouterPhrase(phrases, "Demande exprimée : ", f.demande());
        ajouterPhrase(phrases, "Humeur : ", f.humeur());
        ajouterPhrase(phrases, "Anxiété : ", f.anxiete());
        ajouterPhrase(phrases, "Idées suicidaires : ", f.idees());
        ajouterPhrase(phrases, "Éléments associés : ", String.join(" ; ", f.associations()));
        ajouterPhrase(phrases, "Précisions concernant les idées suicidaires : ", f.complement());
        ajouterPhrase(phrases, "Remarque clinique complémentaire : ", f.remarque());
        ajouterPhrase(phrases, "Axes ACT abordés : ", String.join(" ; ", f.axes()));
        ajouterPhrase(phrases, "Travail thérapeutique : ", f.travail());
        ajouterPhrase(phrases, "Tâche à domicile : ", f.tache());
        ajouterPhrase(phrases, "Programmation d'un nouveau RDV : ", f.rdv());
        ajouterPhrase(phrases, "Commentaire de fin / transmission : ", f.transmission());
        return String.join(" ", phrases);
    }

    private static void ajouterPhrase(List<String> phrases, String prefixe, String texte) {
        if (texte == null || texte.isBlank()) return;
        String contenu = texte.strip().replaceAll("\\s+", " ");
        char dernier = contenu.charAt(contenu.length() - 1);
        phrases.add(prefixe + contenu + (".!?…".indexOf(dernier) >= 0 ? "" : "."));
    }

    private static void verifier(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
    }

    private static void autoTest() {
        Fiche vide = new Fiche("", "", "", "", "", "", List.of(), "", "",
            List.of(), "", "", "", "");
        verifier(produire(vide).isEmpty(), "Le formulaire vide ne doit rien affirmer.");
        Fiche normale = new Fiche("Patient fictif", TYPES[0], "Motif de test",
            HUMEUR[1], "Non", "Non", List.of(ASSOCIATIONS[1]), "Précision.",
            "Remarque.", List.of(ACT[0], ACT[1]), "Commentaire.", "Oui", "Non", "Transmission.");
        String p = produire(normale);
        for (String attendu : List.of("Patient fictif", "HDJ M1", "Motif de test", HUMEUR[1],
              "Anxiété : Non.", "Idées suicidaires : Non.", ASSOCIATIONS[1],
              "Précision.", "Remarque.", ACT[0], ACT[1], "Commentaire.",
              "Tâche à domicile : Oui.", "Programmation d'un nouveau RDV : Non.", "Transmission.")) {
            verifier(p.contains(attendu), "Champ absent : " + attendu);
        }
        verifier(!p.contains(".."), "Ponctuation doublée");
        Fiche nonRenseignee = new Fiche("", "", "", "", "", "", List.of(),
            "", "", List.of(), "", "", "Oui", "");
        verifier(produire(nonRenseignee).equals("Programmation d'un nouveau RDV : Oui."),
            "Les champs non renseignés doivent être omis.");
        Fiche contradiction = new Fiche("", "", "", "", "", "Oui",
            List.of(ASSOCIATIONS[0], ASSOCIATIONS[4]), "", "", List.of(), "", "", "", "");
        boolean rejetee = false;
        try { produire(contradiction); } catch (IllegalArgumentException e) { rejetee = true; }
        verifier(rejetee, "Les deux options incompatibles doivent être signalées.");
        System.out.println("Auto-tests réussis : génération, champs vides, multi-choix et contradiction.");
    }

    public static void main(String[] args) {
        if (args.length == 1 && args[0].equals("--self-test")) {
            autoTest();
            return;
        }
        SwingUtilities.invokeLater(() -> {
            try {
                for (UIManager.LookAndFeelInfo laf : UIManager.getInstalledLookAndFeels()) {
                    if ("Nimbus".equals(laf.getName())) {
                        UIManager.setLookAndFeel(laf.getClassName());
                        break;
                    }
                }
            } catch (Exception ignored) { /* Apparence Swing par défaut. */ }
            new EntretienClinique().setVisible(true);
        });
    }
}
