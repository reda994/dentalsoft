package ma.dentalsoft.service.billing.impl;

import ma.dentalsoft.domain.billing.*;
import ma.dentalsoft.domain.printing.PrintDocument;
import java.util.List;
import static ma.dentalsoft.service.printing.HtmlEscaper.escapeText;

final class DocumentsFacturation {
    private DocumentsFacturation() {}

    private static String entete(FactureEnregistree f) {
        return "<h2>Facture " + escapeText(f.numero()) + "</h2><p>Patient #" + f.idPatient()
                + " — " + escapeText(f.patient()) + "<br>Date de facture : " + f.date() + "</p>";
    }

    static PrintDocument facture(FactureEnregistree f, List<LigneFacture> lignes) {
        var html = new StringBuilder(entete(f)).append("<table border='1' cellpadding='5'>")
                .append("<tr><th>Acte</th><th>Quantité</th><th>Prix unitaire</th><th>Total MAD</th></tr>");
        for (var l : lignes) {
            html.append("<tr><td>").append(escapeText(l.libelle())).append("</td><td>")
                    .append(l.quantite()).append("</td><td>").append(l.prixUnitaire())
                    .append("</td><td>").append(l.sousTotal()).append("</td></tr>");
        }
        html.append("</table><h3>Total : ").append(f.total()).append(" MAD</h3>");
        return new PrintDocument("Facture " + f.numero(), "<html><body>" + html + "</body></html>");
    }

    static PrintDocument recu(FactureEnregistree f, Paiement p) {
        return new PrintDocument("Reçu " + p.reference(), "<html><body><h1>Reçu de paiement</h1>"
                + entete(f) + "<p>Référence : " + escapeText(p.reference()) + "<br>Encaissé le "
                + p.date() + "<br>Mode : " + p.mode() + "<br>Auteur #" + p.idAuteur()
                + "</p><h3>Montant reçu : " + p.montant() + " MAD</h3></body></html>");
    }
}
