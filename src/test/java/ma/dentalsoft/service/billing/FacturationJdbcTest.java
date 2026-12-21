package ma.dentalsoft.service.billing;

import ma.dentalsoft.domain.billing.*;
import ma.dentalsoft.domain.enums.RoleType;
import ma.dentalsoft.dto.security.authentication.UserPrincipal;
import ma.dentalsoft.service.billing.impl.GestionFacturationJdbc;
import ma.dentalsoft.service.shared.exception.ServiceException;
import ma.dentalsoft.service.shared.transaction.JdbcTransactionManager;
import java.sql.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;

@org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable(named="M6_TEST_PORT", matches="[0-9]{4,5}")
class FacturationJdbcTest {
    static final String URL = "jdbc:mysql://127.0.0.1:" + System.getenv("M6_TEST_PORT") + "/dentalsoft_m6_test?useSSL=false&allowPublicKeyRetrieval=true";
    static GestionFacturationJdbc service(Connection c, AtomicReference<UserPrincipal> session) {
        return new GestionFacturationJdbc(c, new JdbcTransactionManager(c), session::get);
    }
    static UserPrincipal principal(long id, RoleType role) {
        return new UserPrincipal(id,"Démo",null,null,role,null,List.of("BILLING_READ","BILLING_WRITE"),null,null,List.of(role));
    }
    static void refus(Runnable operation) {
        try { operation.run(); } catch (ServiceException attendu) { return; }
        throw new AssertionError("Refus attendu");
    }
    static void montant(BigDecimal actuel, String attendu) {
        if (actuel.compareTo(new BigDecimal(attendu)) != 0) throw new AssertionError(actuel + " au lieu de " + attendu);
    }
    static Paiement payer(GestionFacturationJdbc s, long id, String montant, String ref) {
        return s.encaisser(id,new BigDecimal(montant),Paiement.Mode.ESPECES,ref);
    }
    @org.junit.jupiter.api.Test
    void parcoursFacturation() throws Exception {
        var session = new AtomicReference<>(principal(3, RoleType.SECRETAIRE));
        try (var c = DriverManager.getConnection(URL,"root",""); var autre = DriverManager.getConnection(URL,"root","");
             var sql = c.createStatement()) {
            try (var tables = c.getMetaData().getTables(c.getCatalog(), null, "lignes_facture", new String[]{"TABLE"})) {
                if (!tables.next()) throw new AssertionError("Migration M6 absente : lignes_facture");
            }
            sql.executeUpdate("INSERT INTO patients(id_patient,nom,prenom,date_naissance) VALUES (991,'Finance','Démo','1990-01-01')");
            sql.executeUpdate("INSERT INTO dossiers_medicaux(id_dossier,numero_dossier,id_patient) VALUES (991,'D-FIN',991)");
            sql.executeUpdate("INSERT INTO consultations(id_consultation,id_dossier,id_medecin,date_consultation,statut) VALUES (991,991,2,NOW(),'VALIDEE'),(992,991,2,NOW(),'VALIDEE'),(993,991,2,NOW(),'BROUILLON')");
            sql.executeUpdate("INSERT INTO interventions(id_consultation,id_acte,libelle_acte_snapshot,quantite,prix_unitaire) VALUES (991,1,'Soin',1,400),(991,1,'Autre soin',1,450),(992,1,'Soin',1,850)");
            var s = service(c,session);
            refus(() -> s.creer(993));
            montant(s.preparerFacture(991).total(),"850");
            long id = s.creer(991);
            refus(() -> s.creer(991));
            refus(() -> payer(s,id,"300","A"));
            refus(() -> s.document(id, null));
            s.valider(id);
            refus(() -> payer(s,id,"0","Z"));
            refus(() -> payer(s,id,"-1","Z"));
            refus(() -> s.annuler(id,"   "));
            sql.executeUpdate("UPDATE interventions SET prix_unitaire=5 WHERE id_consultation=991");
            montant(s.lignes(id).getFirst().sousTotal(),"400");
            var a = payer(s,id,"300","A");
            if (payer(s,id,"300","A").id() != a.id()) throw new AssertionError("Idempotence");
            refus(() -> payer(s,id,"301","A"));
            refus(() -> payer(s,id,"551","B"));
            refus(() -> s.annuler(id,"Avec paiement"));
            montant(service(autre,session).getSituation(991).reste(),"550");
            if (s.lister(991L,true,0).size()!=1) throw new AssertionError("Filtre impayées");
            var recu = s.document(id,a.id());
            if (!recu.html().contains("300.00") || !s.document(id,null).html().contains("400.00"))
                throw new AssertionError("Impression des montants");
            payer(s,id,"550","B");
            if (!recu.equals(s.document(id,a.id()))) throw new AssertionError("Réimpression");
            montant(s.getSituation(991).reste(),"0");
            if (s.historique(id).size()!=2 || s.getSituation(991).facturesPayees()!=1) throw new AssertionError("Historique");
            long annulable = s.creer(992);
            s.annuler(annulable,"Erreur de saisie");
            long concurrent = s.creer(992);
            s.valider(concurrent);
            refus(() -> s.document(concurrent,a.id()));
            refus(() -> s.sumByPeriod(LocalDateTime.now().minusDays(1),LocalDateTime.now()));
            var s2 = service(autre,session);
            try (var pool = Executors.newFixedThreadPool(2)) {
                var depart = new CountDownLatch(1);
                var premier = pool.submit(() -> encaissement(depart,s,concurrent,"C"));
                var second = pool.submit(() -> encaissement(depart,s2,concurrent,"D"));
                depart.countDown();
                if (premier.get() == second.get()) throw new AssertionError("Un paiement concurrent doit échouer");
            }
            if (s.historique(concurrent).size()!=1) throw new AssertionError("Surpaiement concurrent");
            session.set(principal(2,RoleType.MEDECIN));
            montant(s.sumByPeriod(LocalDateTime.now().minusDays(1),LocalDateTime.now().plusDays(1)),"1450");
            verifierVolume(sql, s);
            session.set(principal(1,RoleType.ADMIN));
            refus(() -> s.lister(null,false,0));
            session.set(null);
            refus(() -> s.creer(991));
            System.out.println("OK : 850 MAD, 300 + 550 MAD, droits, doublons, annulation, refacturation et concurrence.");
        }
    }
    private static void verifierVolume(Statement sql, GestionFacturationJdbc service) throws SQLException {
        sql.executeUpdate("CREATE TEMPORARY TABLE chiffres(n INT PRIMARY KEY)");
        sql.executeUpdate("INSERT INTO chiffres VALUES (0),(1),(2),(3),(4),(5),(6),(7),(8),(9)");
        sql.executeUpdate("CREATE TEMPORARY TABLE serie AS SELECT 10000+a.n+10*b.n+100*c.n+1000*d.n AS i "
                + "FROM chiffres a CROSS JOIN chiffres b CROSS JOIN chiffres c CROSS JOIN chiffres d");
        sql.executeUpdate("INSERT INTO patients(id_patient,nom,prenom,date_naissance) "
                + "SELECT i,'Test',CONCAT('Patient',i),'1990-01-01' FROM serie WHERE i<11000");
        sql.executeUpdate("INSERT INTO dossiers_medicaux(id_dossier,numero_dossier,id_patient) "
                + "SELECT i,CONCAT('M6-',i),i FROM serie WHERE i<11000");
        sql.executeUpdate("INSERT INTO consultations(id_consultation,id_dossier,id_medecin,date_consultation,statut) "
                + "SELECT i,10000+MOD(i,1000),2,NOW(),'VALIDEE' FROM serie");
        sql.executeUpdate("INSERT INTO factures(id_facture,id_consultation,numero,total,statut) "
                + "SELECT i,i,CONCAT('TEST-',i),100,'VALIDEE' FROM serie");
        long debut = System.nanoTime();
        var page = service.lister(null,true,0);
        var suite = service.lister(null,true,1);
        if (page.size()!=50 || suite.size()!=50 || page.stream().anyMatch(suite::contains))
            throw new AssertionError("Pagination instable");
        montant(service.getSituation(10000).reste(),"1000");
        System.out.println("Deux pages impayées et une situation (ms) = " + (System.nanoTime()-debut)/1_000_000);
    }

    static boolean encaissement(CountDownLatch depart,GestionFacturationJdbc service,long id,String reference)
            throws InterruptedException {
        depart.await();
        try { payer(service,id,"600",reference); return true; }
        catch (ServiceException ex) {
            if (!ex.getMessage().contains("dépasser")) throw ex;
            return false;
        }
    }
}
