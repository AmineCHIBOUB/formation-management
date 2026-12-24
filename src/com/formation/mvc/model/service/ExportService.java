package com.formation.mvc.model.service;

import com.formation.mvc.model.metier.Apprenant;
import com.formation.mvc.model.metier.Session;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Export CSV des inscriptions et attestations PDF. */
public class ExportService {
    private static final DateTimeFormatter JOUR = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.FRENCH);
    private static final Charset ENCODAGE_PDF = Charset.forName("windows-1252");

    public void exporterInscriptions(List<Session> sessions, Path fichier) throws IOException {
        List<String> lignes = new ArrayList<>();
        // la marque UTF-8 permet à Excel de reconnaître les accents
        lignes.add("\uFEFFSession;Formation;État;Début;Fin;Formateur;Apprenant;Entreprise;Inscription");
        for (Session s : sessions) {
            String debut = String.join(";", csv(s.getCodeSession()), csv(s.getFormation().getTitre()), s.getEtat().getNom(),
                    s.getDebut() == null ? "" : s.getDebut().toString(), s.getFin() == null ? "" : s.getFin().toString(),
                    s.getFormateur() == null ? "" : csv(s.getFormateur().getNom()));
            s.getInscrits().forEach(a -> lignes.add(String.join(";", debut, csv(a.getNom()), csv(a.getEntreprise()), "Inscrit")));
            s.getListeAttente().forEach(a -> lignes.add(String.join(";", debut, csv(a.getNom()), csv(a.getEntreprise()), "En attente")));
        }
        Files.write(fichier, (String.join("\r\n", lignes) + "\r\n").getBytes(StandardCharsets.UTF_8));
    }

    // une cellule qui commence comme une formule serait exécutée par Excel
    private static String csv(String valeur) {
        return '"' + (valeur.matches("(?s)[=+\\-@].*") ? "'" : "") + valeur.replace("\"", "\"\"") + '"';
    }

    /** Attestation d'une page, au format PDF, écrite sans bibliothèque. */
    public void genererAttestation(Apprenant apprenant, Session session, Path fichier) throws IOException {
        StringBuilder page = new StringBuilder();
        page.append("0.184 0.294 0.812 rg 0 0 14 842 re f\n0.09 0.12 0.23 rg\n");
        texte(page, 2, 30, 70, 720, "Attestation de formation");
        texte(page, 1, 13, 70, 660, "Nous attestons que");
        texte(page, 2, 21, 70, 626, apprenant.getNom());
        texte(page, 1, 13, 70, 602, apprenant.getEntreprise());
        texte(page, 1, 13, 70, 550, "a suivi la formation");
        double y = 520;
        for (String ligne : couper(session.getFormation().getTitre(), 42)) {
            texte(page, 2, 17, 70, y, ligne);
            y -= 23;
        }
        List<String> details = new ArrayList<>();
        details.add("Durée : " + session.getFormation().getDureeHeures() + " heures");
        if (session.getDebut() != null) {
            details.add("Du " + session.getDebut().format(JOUR) + " au " + session.getFin().format(JOUR));
        }
        if (session.getFormateur() != null) {
            details.add("Formateur : " + session.getFormateur().getNom());
        }
        details.add("Session : " + session.getCodeSession());
        y -= 12;
        for (String detail : details) {
            texte(page, 1, 13, 70, y, detail);
            y -= 21;
        }
        texte(page, 1, 13, 70, 220, "Fait le " + LocalDate.now().format(JOUR));
        texte(page, 1, 13, 70, 180, "Signature du responsable");
        page.append("0.7 0.74 0.82 RG 70 110 m 290 110 l S\n");
        Files.write(fichier, pdf(page.toString()));
    }

    private static void texte(StringBuilder page, int police, double taille, double x, double y, String texte) {
        String sur = texte.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)").replaceAll("\\p{Cntrl}", " ");
        page.append(String.format(Locale.ROOT, "BT /F%d %.1f Tf %.1f %.1f Td (%s) Tj ET%n", police, taille, x, y, sur));
    }

    private static List<String> couper(String texte, int largeur) {
        List<String> lignes = new ArrayList<>();
        StringBuilder ligne = new StringBuilder();
        for (String mot : texte.split(" ")) {
            if (ligne.length() > 0 && ligne.length() + mot.length() >= largeur) {
                lignes.add(ligne.toString());
                ligne.setLength(0);
            }
            ligne.append(ligne.length() > 0 ? " " : "").append(mot);
        }
        lignes.add(ligne.toString());
        return lignes.subList(0, Math.min(3, lignes.size()));
    }

    private static byte[] pdf(String page) throws IOException {
        byte[] contenu = page.getBytes(ENCODAGE_PDF);
        String[] objets = {"<</Type/Catalog/Pages 2 0 R>>", "<</Type/Pages/Kids[3 0 R]/Count 1>>",
            "<</Type/Page/Parent 2 0 R/MediaBox[0 0 595 842]/Resources<</Font<</F1 5 0 R/F2 6 0 R>>>>/Contents 4 0 R>>", null,
            "<</Type/Font/Subtype/Type1/BaseFont/Helvetica/Encoding/WinAnsiEncoding>>", "<</Type/Font/Subtype/Type1/BaseFont/Helvetica-Bold/Encoding/WinAnsiEncoding>>"};
        ByteArrayOutputStream sortie = new ByteArrayOutputStream();
        sortie.write("%PDF-1.4\n".getBytes(ENCODAGE_PDF));
        List<Integer> positions = new ArrayList<>();
        for (int i = 0; i < objets.length; i++) {
            positions.add(sortie.size());
            sortie.write(((i + 1) + " 0 obj\n").getBytes(ENCODAGE_PDF));
            if (objets[i] == null) {
                sortie.write(("<</Length " + contenu.length + ">>stream\n").getBytes(ENCODAGE_PDF));
                sortie.write(contenu);
                sortie.write("\nendstream".getBytes(ENCODAGE_PDF));
            } else {
                sortie.write(objets[i].getBytes(ENCODAGE_PDF));
            }
            sortie.write("\nendobj\n".getBytes(ENCODAGE_PDF));
        }
        int table = sortie.size();
        StringBuilder fin = new StringBuilder("xref\n0 7\n0000000000 65535 f \n");
        positions.forEach(p -> fin.append(String.format("%010d 00000 n \n", p)));
        fin.append("trailer<</Size 7/Root 1 0 R>>\nstartxref\n").append(table).append("\n%%EOF\n");
        sortie.write(fin.toString().getBytes(ENCODAGE_PDF));
        return sortie.toByteArray();
    }
}
