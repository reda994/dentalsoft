package ma.dentalsoft.ui.modules.administration.view;

import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import ma.dentalsoft.config.ApplicationContext;
import ma.dentalsoft.domain.enums.RoleType;
import ma.dentalsoft.dto.cabinet.request.CabinetUpdateRequest;
import ma.dentalsoft.dto.finance.request.ChargeCreateRequest;
import ma.dentalsoft.dto.finance.response.ChargeDto;
import ma.dentalsoft.dto.finance.response.FinancialPeriodDto;
import ma.dentalsoft.dto.security.admin.UserAccountDto;
import ma.dentalsoft.dto.security.admin.UserAccountRequest;
import ma.dentalsoft.dto.security.admin.RolePrivilegesDto;
import ma.dentalsoft.ui.modules.administration.controller.api.AdministrationController;

/** Swing entry points for M1 administration screens. */
public final class AdministrationDialogs {
    private AdministrationDialogs() {}
    private static <T> T bean(Class<T> type){return ApplicationContext.getInstance().getBean(type);}

    public static void users(Window owner){
        AdministrationController service=bean(AdministrationController.class);
        DefaultTableModel model=new DefaultTableModel(new Object[]{"ID","Nom","Login","Email","Rôle","État"},0){public boolean isCellEditable(int r,int c){return false;}};
        JTable table=new JTable(model);table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        Runnable refresh=()->{model.setRowCount(0);for(UserAccountDto u:service.listAccounts())model.addRow(new Object[]{u.id(),u.nomComplet(),u.login(),u.email(),u.roles(),u.actif()?"Actif":"Désactivé"});};
        JButton add=new JButton("Créer"),edit=new JButton("Modifier"),toggle=new JButton("Activer / désactiver"),roleButton=new JButton("Rôles et privilèges"),close=new JButton("Fermer");
        Runnable selectedAction=()->{};
        add.addActionListener(e->{UserAccountRequest r=accountForm(owner,null);if(r!=null)try{service.createAccount(r);refresh.run();}catch(RuntimeException x){error(owner,x);}});
        edit.addActionListener(e->{UserAccountDto u=selected(table,service);if(u==null)return;UserAccountRequest r=accountForm(owner,u);if(r!=null)try{service.updateAccount(r);refresh.run();}catch(RuntimeException x){error(owner,x);}});
        toggle.addActionListener(e->{UserAccountDto u=selected(table,service);if(u==null)return;try{service.setAccountActive(u.id(),!u.actif());refresh.run();}catch(RuntimeException x){error(owner,x);}});
        roleButton.addActionListener(e->roles(owner));
        close.addActionListener(e->SwingUtilities.getWindowAncestor(close).dispose());
        JPanel buttons=new JPanel(new FlowLayout(FlowLayout.RIGHT));buttons.add(add);buttons.add(edit);buttons.add(toggle);buttons.add(roleButton);buttons.add(close);
        JDialog d=dialog(owner,"Administration des comptes",new BorderLayout(8,8));d.add(new JScrollPane(table),BorderLayout.CENTER);d.add(buttons,BorderLayout.SOUTH);d.setSize(850,480);d.setLocationRelativeTo(owner);refresh.run();d.setVisible(true);
    }
    private static void roles(Window owner) {
        AdministrationController service = bean(AdministrationController.class);
        List<RolePrivilegesDto> roles = service.listRoles();
        if (roles.isEmpty()) return;
        JComboBox<RolePrivilegesDto> choice = new JComboBox<>(roles.toArray(RolePrivilegesDto[]::new));
        choice.setRenderer((list,value,index,selected,focus) -> new JLabel(value == null ? "" : value.label()+" ("+value.type()+")"));
        JTextField label = field(roles.get(0).label());
        JPanel checks = new JPanel(new GridLayout(0,2,4,3));
        String[] codes={"AUTH_SESSION_MANAGE","PROFILE_SELF_MANAGE","USER_MANAGE","CABINET_MANAGE","PATIENT_READ","PATIENT_CREATE","PATIENT_UPDATE","PATIENT_ARCHIVE","AGENDA_MANAGE","CLINICAL_READ","CLINICAL_WRITE","BILLING_READ","BILLING_WRITE","EXPENSE_MANAGE","FINANCIAL_REPORT_READ"};
        java.util.Map<String,JCheckBox> boxes=new java.util.LinkedHashMap<>();
        for(String code:codes){JCheckBox box=new JCheckBox(code);boxes.put(code,box);checks.add(box);}
        Runnable fill=()->{RolePrivilegesDto r=(RolePrivilegesDto)choice.getSelectedItem();if(r==null)return;label.setText(r.label());for(String code:codes)boxes.get(code).setSelected(r.privileges().contains(code));};
        choice.addActionListener(e->fill.run());fill.run();
        JPanel body=new JPanel(new BorderLayout(8,8));JPanel header=new JPanel(new BorderLayout(8,4));header.add(choice,BorderLayout.NORTH);header.add(label,BorderLayout.SOUTH);body.add(header,BorderLayout.NORTH);body.add(checks,BorderLayout.CENTER);
        if(JOptionPane.showConfirmDialog(owner,body,"Rôles et privilèges",JOptionPane.OK_CANCEL_OPTION)!=JOptionPane.OK_OPTION)return;
        RolePrivilegesDto selected=(RolePrivilegesDto)choice.getSelectedItem();
        try{var selectedCodes=boxes.entrySet().stream().filter(e->e.getValue().isSelected()).map(java.util.Map.Entry::getKey).collect(java.util.stream.Collectors.toSet());service.updateRole(selected.id(),label.getText(),selectedCodes);}catch(RuntimeException e){error(owner,e);}
    }
    private static UserAccountDto selected(JTable t,AdministrationController s){int r=t.getSelectedRow();if(r<0){JOptionPane.showMessageDialog(t,"Sélectionnez un compte.");return null;}long id=((Number)t.getValueAt(t.convertRowIndexToModel(r),0)).longValue();return s.listAccounts().stream().filter(x->x.id()==id).findFirst().orElse(null);}
    private static UserAccountRequest accountForm(Component owner,UserAccountDto u){
        JTextField nom=field(u==null?"":u.nom()),prenom=field(u==null?"":u.prenom()),email=field(u==null?"":u.email()),login=field(u==null?"":u.login()),tel=field(u==null?"":u.telephone()),cin=field(u==null?"":u.cin());
        JPasswordField password=new JPasswordField(24);
        JList<RoleType> roleList=new JList<>(RoleType.values());roleList.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);roleList.setVisibleRowCount(3);
        if(u==null)roleList.setSelectedIndex(0);else roleList.setSelectedIndices(u.roles().stream().mapToInt(Enum::ordinal).toArray());
        JTextField fonction=field(u==null?"":n(u.fonction())),matricule=field(u==null?"":n(u.matricule())),specialite=field(u==null?"":n(u.specialite())),ordre=field(u==null?"":n(u.numeroOrdre())),grade=field(u==null?"":n(u.grade())),poste=field(u==null?"":n(u.poste())),niveauEtude=field(u==null?"":n(u.niveauEtude())),langues=field(u==null?"":n(u.langues())),niveauAcces=field(u==null?"ADMIN":n(u.niveauAcces())),perimetre=field(u==null?"":n(u.perimetreAdministration()));
        JTextField dateRecrutement=field(u==null||u.dateRecrutement()==null?"":u.dateRecrutement().toString());
        JTextField dateNomination=field(u==null||u.dateNomination()==null?"":u.dateNomination().toString());
        JTextField salaire=field(u==null||u.salaire()==null?"":u.salaire().toPlainString());
        JTextField prime=field(u==null||u.prime()==null?"":u.prime().toPlainString());
        JTextField soldeConge=field(u==null||u.soldeConge()==null?"":u.soldeConge().toString());
        JCheckBox active=new JCheckBox("Compte actif",u==null||u.actif());
        JPanel p=new JPanel(new GridLayout(0,2,6,5)); add(p,"Nom",nom);add(p,"Prénom",prenom);add(p,"Email",email);add(p,"Login",login);add(p,u==null?"Mot de passe (8 caractères, majuscule, minuscule, chiffre, caractère spécial)":"Nouveau mot de passe (laisser vide pour conserver)",password);add(p,"Téléphone",tel);add(p,"CIN",cin);add(p,"Rôles (sélection multiple)",new JScrollPane(roleList));add(p,"Fonction",fonction);add(p,"Matricule",matricule);add(p,"Date de recrutement (AAAA-MM-JJ)",dateRecrutement);add(p,"Salaire (MAD)",salaire);add(p,"Prime (MAD)",prime);add(p,"Solde de congés",soldeConge);add(p,"Spécialité (médecin)",specialite);add(p,"N° d'ordre (médecin)",ordre);add(p,"Grade (médecin)",grade);add(p,"Poste (secrétaire)",poste);add(p,"Niveau d'étude (secrétaire)",niveauEtude);add(p,"Langues (secrétaire)",langues);add(p,"Niveau d'accès (admin)",niveauAcces);add(p,"Périmètre (admin)",perimetre);add(p,"Date de nomination (AAAA-MM-JJ)",dateNomination);p.add(active);
        if(JOptionPane.showConfirmDialog(owner,p,u==null?"Créer un compte":"Modifier le compte",JOptionPane.OK_CANCEL_OPTION)!=JOptionPane.OK_OPTION)return null;
        var selectedRoles=new java.util.LinkedHashSet<>(roleList.getSelectedValuesList());
        try {
            return new UserAccountRequest(u==null?null:u.id(),nom.getText(),prenom.getText(),email.getText(),login.getText(),new String(password.getPassword()),tel.getText(),cin.getText(),null,selectedRoles,active.isSelected(),fonction.getText(),matricule.getText(),specialite.getText(),ordre.getText(),grade.getText(),poste.getText(),niveauEtude.getText(),langues.getText(),niveauAcces.getText(),perimetre.getText(),parseDate(dateRecrutement.getText(),"Date de recrutement"),parseDate(dateNomination.getText(),"Date de nomination"),parseAmount(salaire.getText(),"Salaire"),parseAmount(prime.getText(),"Prime"),parseInteger(soldeConge.getText(),"Solde de congés"));
        } catch (IllegalArgumentException e) { error(owner,e); return null; }
    }
    public static void cabinet(Window owner){AdministrationController s=bean(AdministrationController.class);try{var c=s.getCabinet();JTextField name=field(c.nom()),address=field(n(c.adresse())),phone=field(n(c.telephone())),email=field(n(c.email())),logo=field(n(c.logoPath()));JPanel p=new JPanel(new GridLayout(0,2,6,5));add(p,"Nom",name);add(p,"Adresse",address);add(p,"Téléphone",phone);add(p,"Email",email);add(p,"Logo (chemin)",logo);if(JOptionPane.showConfirmDialog(owner,p,"Paramètres du cabinet",JOptionPane.OK_CANCEL_OPTION)==JOptionPane.OK_OPTION)s.updateCabinet(new CabinetUpdateRequest(name.getText(),address.getText(),phone.getText(),email.getText(),logo.getText()));}catch(RuntimeException e){error(owner,e);}}
    public static void charges(Window owner){AdministrationController s=bean(AdministrationController.class);LocalDate now=LocalDate.now();List<ChargeDto> charges;try{charges=s.listCharges(now.withDayOfMonth(1).atStartOfDay(),now.plusDays(1).atStartOfDay());}catch(RuntimeException e){error(owner,e);return;}
        StringBuilder rows=new StringBuilder("Charges depuis le début du mois :\n\n");for(ChargeDto c:charges){rows.append(c.date()).append(" | ").append(c.title()).append(" | ").append(c.amount()).append(" DH\n");}
        if(JOptionPane.showConfirmDialog(owner,rows.toString(),"Charges",JOptionPane.DEFAULT_OPTION,JOptionPane.INFORMATION_MESSAGE)!=JOptionPane.OK_OPTION)return;
        JTextField title=field(""),amount=field(""),description=field("");JPanel p=new JPanel(new GridLayout(0,2,6,5));add(p,"Titre",title);add(p,"Montant (DH)",amount);add(p,"Description",description);if(JOptionPane.showConfirmDialog(owner,p,"Saisir une charge",JOptionPane.OK_CANCEL_OPTION)==JOptionPane.OK_OPTION)try{s.createCharge(new ChargeCreateRequest(title.getText(),description.getText(),new BigDecimal(amount.getText()),LocalDateTime.now()));}catch(RuntimeException e){error(owner,e);}}
    public static void report(Window owner){
        JTextField from=field(LocalDate.now().withDayOfMonth(1).toString()),to=field(LocalDate.now().toString());
        JPanel p=new JPanel(new GridLayout(0,2,6,5));add(p,"Du (AAAA-MM-JJ inclus)",from);add(p,"Au (AAAA-MM-JJ inclus)",to);
        if(JOptionPane.showConfirmDialog(owner,p,"Indicateurs financiers",JOptionPane.OK_CANCEL_OPTION)!=JOptionPane.OK_OPTION)return;
        try {
            LocalDate start=LocalDate.parse(from.getText().trim()),end=LocalDate.parse(to.getText().trim());
            if(end.isBefore(start))throw new IllegalArgumentException("La date de fin doit être égale ou postérieure à la date de début");
            LocalDateTime fromInclusive=start.atStartOfDay(),toExclusive=end.plusDays(1).atStartOfDay();
            JDialog progress=new JDialog(owner,"Calcul du rapport financier",Dialog.ModalityType.MODELESS);
            progress.setLayout(new BorderLayout(8,8));
            JProgressBar bar=new JProgressBar();bar.setIndeterminate(true);
            progress.add(new JLabel("Calcul des recettes et des charges…"),BorderLayout.NORTH);progress.add(bar,BorderLayout.CENTER);
            progress.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);progress.pack();progress.setLocationRelativeTo(owner);
            progress.setVisible(true);
            new SwingWorker<FinancialPeriodDto,Void>() {
                @Override protected FinancialPeriodDto doInBackground(){
                    return bean(AdministrationController.class).financialReport(fromInclusive,toExclusive);
                }
                @Override protected void done(){
                    progress.dispose();
                    try {
                        FinancialPeriodDto result=get();
                        JOptionPane.showMessageDialog(owner,"Recettes encaissées : "+result.receipts()+" DH\nCharges : "+result.expenses()+" DH\nDifférence : "+result.balance()+" DH","Rapport financier",JOptionPane.INFORMATION_MESSAGE);
                    } catch(Exception e) {
                        Throwable cause=e.getCause()==null?e:e.getCause();
                        error(owner,new RuntimeException(cause.getMessage(),cause));
                    }
                }
            }.execute();
        } catch(RuntimeException e){error(owner,e);}
    }
    private static JDialog dialog(Window owner,String title,LayoutManager layout){JDialog d=new JDialog(owner,title,Dialog.ModalityType.APPLICATION_MODAL);d.setLayout(layout);return d;}
    private static JTextField field(String value){return new JTextField(value,24);}private static String n(String s){return s==null?"":s;}
    private static LocalDate parseDate(String value,String label){if(value.isBlank())return null;try{return LocalDate.parse(value.trim());}catch(RuntimeException e){throw new IllegalArgumentException(label+" invalide (AAAA-MM-JJ)");}}
    private static BigDecimal parseAmount(String value,String label){if(value.isBlank())return null;try{return new BigDecimal(value.trim());}catch(NumberFormatException e){throw new IllegalArgumentException(label+" invalide");}}
    private static Integer parseInteger(String value,String label){if(value.isBlank())return null;try{return Integer.valueOf(value.trim());}catch(NumberFormatException e){throw new IllegalArgumentException(label+" invalide");}}
    private static void add(JPanel p,String label,JComponent field){p.add(new JLabel(label));p.add(field);}
    private static void error(Component owner,RuntimeException e){JOptionPane.showMessageDialog(owner,e.getMessage()==null?"Opération impossible":e.getMessage(),"Erreur",JOptionPane.ERROR_MESSAGE);}
}
