package ma.dentalsoft.ui.modules.patient.view;

import ma.dentalsoft.domain.enums.Sexe;
import ma.dentalsoft.dto.patient.request.PatientCreateRequest;
import ma.dentalsoft.dto.patient.request.PatientUpdateRequest;
import ma.dentalsoft.dto.patient.request.PatientClinicalDataUpdateRequest;
import ma.dentalsoft.dto.patient.request.PatientSortField;
import ma.dentalsoft.dto.patient.request.SortDirection;
import ma.dentalsoft.dto.patient.response.PatientDetailsDto;
import ma.dentalsoft.dto.patient.response.PatientSummaryDto;
import ma.dentalsoft.domain.patient.Antecedent;
import ma.dentalsoft.domain.patient.DossierAntecedent;
import ma.dentalsoft.config.SessionManager;
import ma.dentalsoft.ui.modules.patient.controller.api.PatientController;
import ma.dentalsoft.ui.modules.patient.model.PatientTableModel;
import ma.dentalsoft.ui.view.palette.Theme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

/** Écran administratif patient ; aucune donnée clinique n'y est affichée. */
public final class PatientManagementPanel extends JPanel {
    private final PatientController controller;
    private final JTextField search=new JTextField(24);
    private final JCheckBox showArchived=new JCheckBox("Afficher les fiches archivées");
    private final JComboBox<PatientSortField> sortField=new JComboBox<>(PatientSortField.values());
    private final JComboBox<SortDirection> sortDirection=new JComboBox<>(SortDirection.values());
    private final PatientTableModel model=new PatientTableModel();
    private final JTable table=new JTable(model);
    private final JButton previousPage=Theme.secondaryButton("Précédent");
    private final JButton nextPage=Theme.secondaryButton("Suivant");
    private final JLabel pageStatus=new JLabel(" ");
    private int page;

    public PatientManagementPanel(PatientController controller){
        this.controller=controller;setLayout(new BorderLayout(12,12));setBackground(Theme.BACKGROUND);setBorder(new EmptyBorder(20,20,20,20));
        JLabel title=new JLabel("Gestion des patients");title.setFont(Theme.titleFont());title.setForeground(Theme.PRIMARY);
        sortField.setRenderer(new DefaultListCellRenderer(){@Override public Component getListCellRendererComponent(JList<?> list,Object value,int index,boolean selected,boolean focus){super.getListCellRendererComponent(list,value,index,selected,focus);if(value instanceof PatientSortField field)setText(switch(field){case NOM->"Nom";case PRENOM->"Prénom";case DATE_NAISSANCE->"Date de naissance";case TELEPHONE->"Téléphone";case CREATED_AT->"Date de création";case ID->"Identifiant";});return this;}});
        sortDirection.setRenderer(new DefaultListCellRenderer(){@Override public Component getListCellRendererComponent(JList<?> list,Object value,int index,boolean selected,boolean focus){super.getListCellRendererComponent(list,value,index,selected,focus);if(value instanceof SortDirection direction)setText(direction==SortDirection.ASC?"Croissant":"Décroissant");return this;}});
        JPanel tools=new JPanel(new FlowLayout(FlowLayout.LEFT,8,0));tools.setOpaque(false);tools.add(search);JButton find=Theme.secondaryButton("Rechercher");find.addActionListener(e->{page=0;reload();});search.addActionListener(e->{page=0;reload();});tools.add(find);tools.add(new JLabel("Trier par"));tools.add(sortField);tools.add(sortDirection);sortField.addActionListener(e->{page=0;reload();});sortDirection.addActionListener(e->{page=0;reload();});tools.add(showArchived);showArchived.addActionListener(e->{page=0;reload();});JButton add=Theme.primaryButton("Nouveau patient");add.addActionListener(e->createPatient());add.setVisible(SessionManager.hasPrivilege("PATIENT_CREATE"));tools.add(add);
        JPanel north=new JPanel(new BorderLayout(8,12));north.setOpaque(false);north.add(title,BorderLayout.NORTH);north.add(tools,BorderLayout.CENTER);add(north,BorderLayout.NORTH);
        table.setRowHeight(28);table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);add(new JScrollPane(table),BorderLayout.CENTER);
        JPanel pager=new JPanel(new FlowLayout(FlowLayout.CENTER,8,0));pager.setOpaque(false);previousPage.addActionListener(e->{if(page>0){page--;reload();}});nextPage.addActionListener(e->{page++;reload();});pager.add(previousPage);pager.add(pageStatus);pager.add(nextPage);
        JPanel actions=new JPanel(new BorderLayout());actions.setOpaque(false);JPanel recordActions=new JPanel(new FlowLayout(FlowLayout.RIGHT));recordActions.setOpaque(false);JButton details=Theme.secondaryButton("Consulter / modifier");details.addActionListener(e->editPatient());recordActions.add(details);JButton antecedents=Theme.secondaryButton("Dossier médical");antecedents.addActionListener(e->manageAntecedents());antecedents.setVisible(SessionManager.hasPrivilege("CLINICAL_READ"));recordActions.add(antecedents);JButton archive=Theme.secondaryButton("Archiver / restaurer");archive.addActionListener(e->toggleArchive());archive.setVisible(SessionManager.hasPrivilege("PATIENT_ARCHIVE"));recordActions.add(archive);actions.add(pager,BorderLayout.CENTER);actions.add(recordActions,BorderLayout.EAST);add(actions,BorderLayout.SOUTH);reload();
    }
    private void reload(){try{PatientSortField selectedSort=(PatientSortField)sortField.getSelectedItem();SortDirection selectedDirection=(SortDirection)sortDirection.getSelectedItem();var result=controller.search(search.getText(),showArchived.isSelected(),page,50,selectedSort,selectedDirection);if(result.totalPages()>0&&page>=result.totalPages()){page=(int)result.totalPages()-1;reload();return;}model.setRows(result.elements());long pages=result.totalPages();pageStatus.setText(pages==0?"Aucun résultat":"Page "+(page+1)+" / "+pages+" — "+result.totalElements()+" patient(s)");previousPage.setEnabled(page>0);nextPage.setEnabled(pages>0&&page+1<pages);}catch(RuntimeException ex){error(ex);}}
    private void toggleArchive(){int row=table.getSelectedRow();if(row<0){JOptionPane.showMessageDialog(this,"Sélectionnez un patient.");return;}PatientSummaryDto patient=model.getPatientAt(table.convertRowIndexToModel(row));try{if(patient.archive())controller.unarchive(patient.id());else controller.archive(patient.id());reload();}catch(RuntimeException ex){error(ex);}}
    private void createPatient(){
        JTextField nom=new JTextField(),prenom=new JTextField(),dob=new JTextField(),cin=new JTextField(),passport=new JTextField(),tel=new JTextField(),email=new JTextField(),address=new JTextField(),profession=new JTextField(),insurance=new JTextField(),mutuelle=new JTextField(),emergencyName=new JTextField(),emergencyPhone=new JTextField();
        dob.setToolTipText("Format attendu : AAAA-MM-JJ, par exemple 2005-09-27");
        JComboBox<Sexe> sex=new JComboBox<>(Sexe.values());
        JPanel form=new JPanel(new GridLayout(0,2,8,6));Object[][] fields={{"Nom *",nom},{"Prénom *",prenom},{"Naissance (AAAA-MM-JJ) *",dob},{"Sexe",sex},{"CIN",cin},{"Passeport",passport},{"Téléphone",tel},{"Email",email},{"Adresse",address},{"Profession",profession},{"Mutuelle",mutuelle},{"N° assurance",insurance},{"Contact urgence",emergencyName},{"Tél. urgence",emergencyPhone}};for(Object[] f:fields){form.add(new JLabel((String)f[0]));form.add((Component)f[1]);}
        if(JOptionPane.showConfirmDialog(this,new JScrollPane(form),"Créer une fiche patient",JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE)!=JOptionPane.OK_OPTION)return;
        try{LocalDate birth=parseBirthDate(dob.getText());controller.create(new PatientCreateRequest(nom.getText(),prenom.getText(),birth,(Sexe)sex.getSelectedItem(),cin.getText(),passport.getText(),tel.getText(),email.getText(),address.getText(),profession.getText(),mutuelle.getText(),insurance.getText(),emergencyName.getText(),emergencyPhone.getText()));reload();JOptionPane.showMessageDialog(this,"Patient et dossier médical créés.");}catch(Exception ex){error(ex);}
    }
    private void editPatient(){
        int row=table.getSelectedRow();if(row<0){JOptionPane.showMessageDialog(this,"Sélectionnez un patient.");return;}
        PatientSummaryDto selected=model.getPatientAt(table.convertRowIndexToModel(row));
        try{
            PatientDetailsDto patient=controller.findById(selected.id());
            JTextField nom=new JTextField(patient.nom()),prenom=new JTextField(patient.prenom()),dob=new JTextField(patient.dateNaissance().toString()),cin=new JTextField(value(patient.cin())),passport=new JTextField(value(patient.passeport())),tel=new JTextField(value(patient.telephone())),email=new JTextField(value(patient.email())),address=new JTextField(value(patient.adresse())),profession=new JTextField(value(patient.profession())),mutuelle=new JTextField(value(patient.mutuelle())),insurance=new JTextField(value(patient.numeroAssurance())),emergencyName=new JTextField(value(patient.contactUrgenceNom())),emergencyPhone=new JTextField(value(patient.contactUrgenceTelephone()));
            dob.setToolTipText("Format attendu : AAAA-MM-JJ, par exemple 2005-09-27");
            JComboBox<Sexe> sex=new JComboBox<>(Sexe.values());sex.setSelectedItem(patient.sexe());
            boolean canUpdate=SessionManager.hasPrivilege("PATIENT_UPDATE")&&!patient.archive();
            for(JTextField field:List.of(nom,prenom,dob,cin,passport,tel,email,address,profession,mutuelle,insurance,emergencyName,emergencyPhone))field.setEditable(canUpdate);
            sex.setEnabled(canUpdate);
            JPanel form=new JPanel(new GridLayout(0,2,8,6));Object[][] fields={{"Nom *",nom},{"Prénom *",prenom},{"Naissance (AAAA-MM-JJ) *",dob},{"Sexe",sex},{"CIN",cin},{"Passeport",passport},{"Téléphone",tel},{"Email",email},{"Adresse",address},{"Profession",profession},{"Mutuelle",mutuelle},{"N° assurance",insurance},{"Contact urgence",emergencyName},{"Tél. urgence",emergencyPhone}};for(Object[] f:fields){form.add(new JLabel((String)f[0]));form.add((Component)f[1]);}
            Object[] options=canUpdate?new Object[]{"Enregistrer","Fermer"}:new Object[]{"Fermer"};
            int choice=JOptionPane.showOptionDialog(this,new JScrollPane(form),"Fiche patient — "+patient.prenom()+" "+patient.nom(),JOptionPane.DEFAULT_OPTION,JOptionPane.PLAIN_MESSAGE,null,options,options[0]);
            if(!canUpdate||choice!=0)return;
            controller.update(patient.id(),new PatientUpdateRequest(nom.getText(),prenom.getText(),parseBirthDate(dob.getText()),(Sexe)sex.getSelectedItem(),cin.getText(),passport.getText(),tel.getText(),email.getText(),address.getText(),profession.getText(),mutuelle.getText(),insurance.getText(),emergencyName.getText(),emergencyPhone.getText()));
            reload();JOptionPane.showMessageDialog(this,"Fiche patient mise à jour.");
        }catch(Exception ex){error(ex);}
    }
    private static String value(String value){return value==null?"":value;}
    private static LocalDate parseBirthDate(String value){try{return LocalDate.parse(value.trim());}catch(DateTimeParseException ex){throw new IllegalArgumentException("Date invalide. Utilisez le format AAAA-MM-JJ, par exemple 2005-09-27.",ex);}}
    private void manageAntecedents(){
        int row=table.getSelectedRow();if(row<0){JOptionPane.showMessageDialog(this,"Sélectionnez un patient.");return;}
        PatientSummaryDto patient=model.getPatientAt(table.convertRowIndexToModel(row));
        JDialog dialog=new JDialog(SwingUtilities.getWindowAncestor(this),"Antécédents médicaux — "+patient.prenom()+" "+patient.nom(),Dialog.ModalityType.APPLICATION_MODAL);
        DefaultListModel<String> rows=new DefaultListModel<>();JList<String> list=new JList<>(rows);JCheckBox history=new JCheckBox("Afficher les associations inactives");
        JComboBox<Antecedent> catalog=new JComboBox<>();catalog.setRenderer(new DefaultListCellRenderer(){@Override public Component getListCellRendererComponent(JList<?> list,Object value,int index,boolean selected,boolean focus){super.getListCellRendererComponent(list,value,index,selected,focus);if(value instanceof Antecedent item)setText(item.libelle()+" ("+item.type()+")");return this;}});JComboBox<String> risk=new JComboBox<>(new String[]{"CRITIQUE","ELEVEE","MOYENNE","FAIBLE"});JTextField comment=new JTextField(22);JComboBox<String> bloodGroup=new JComboBox<>(new String[]{"INCONNU","A_POSITIF","A_NEGATIF","B_POSITIF","B_NEGATIF","AB_POSITIF","AB_NEGATIF","O_POSITIF","O_NEGATIF"});
        boolean canWriteClinical=SessionManager.hasPrivilege("CLINICAL_WRITE")&&!patient.archive();catalog.setEnabled(canWriteClinical);risk.setEnabled(canWriteClinical);comment.setEditable(canWriteClinical);bloodGroup.setEnabled(canWriteClinical);
        JPanel form=new JPanel(new GridLayout(0,2,8,6));form.add(new JLabel("Antécédent"));form.add(catalog);form.add(new JLabel("Niveau de risque"));form.add(risk);form.add(new JLabel("Commentaire (facultatif)"));form.add(comment);form.add(new JLabel("Groupe sanguin (donnée clinique)"));form.add(bloodGroup);
        JButton associate=Theme.primaryButton("Associer au dossier"),deactivate=Theme.secondaryButton("Désactiver l’association"),deactivateCatalog=Theme.secondaryButton("Désactiver du catalogue"),close=Theme.secondaryButton("Fermer");
        Runnable refresh=()->{try{bloodGroup.setSelectedItem(controller.patientClinicalData(patient.id()).groupeSanguin());List<Antecedent> items=controller.antecedentCatalog();List<Antecedent> historyCatalog=controller.antecedentCatalogIncludingInactive();catalog.removeAllItems();for(Antecedent item:items)catalog.addItem(item);rows.clear();List<DossierAntecedent> links=controller.patientAntecedents(patient.id(),history.isSelected());for(DossierAntecedent link:links){Antecedent item=historyCatalog.stream().filter(a->a.id()!=null&&a.id()==link.antecedentId()).findFirst().orElse(null);String label=item==null?"Antécédent #"+link.antecedentId():item.libelle()+" ("+item.type()+")"+(item.actif()?"":" — référentiel inactif");rows.addElement(label+" — risque "+link.niveauRisque()+(link.actif()?"":" — inactif")+(link.commentaire()==null?"":" — "+link.commentaire()));}}catch(RuntimeException ex){error(ex);}};
        history.addActionListener(e->refresh.run());associate.addActionListener(e->{Antecedent item=(Antecedent)catalog.getSelectedItem();if(item==null){JOptionPane.showMessageDialog(dialog,"Aucun antécédent actif dans le catalogue.");return;}try{controller.associateAntecedent(patient.id(),item.id(),(String)risk.getSelectedItem(),comment.getText());comment.setText("");refresh.run();}catch(RuntimeException ex){error(ex);}});
        deactivate.addActionListener(e->{int selected=list.getSelectedIndex();List<DossierAntecedent> links=controller.patientAntecedents(patient.id(),history.isSelected());if(selected<0||selected>=links.size()){JOptionPane.showMessageDialog(dialog,"Sélectionnez une association à désactiver.");return;}DossierAntecedent link=links.get(selected);try{controller.deactivateAntecedent(patient.id(),link.antecedentId());refresh.run();}catch(RuntimeException ex){error(ex);}});
        deactivateCatalog.addActionListener(e->{Antecedent item=(Antecedent)catalog.getSelectedItem();if(item==null){JOptionPane.showMessageDialog(dialog,"Sélectionnez un antécédent du catalogue.");return;}try{controller.deactivateAntecedentCatalogItem(item.id());refresh.run();}catch(RuntimeException ex){error(ex);}});
        JButton saveClinical=Theme.primaryButton("Enregistrer le groupe sanguin");
        saveClinical.setEnabled(canWriteClinical);associate.setEnabled(canWriteClinical);deactivate.setEnabled(canWriteClinical);deactivateCatalog.setEnabled(canWriteClinical);
        saveClinical.addActionListener(e->{try{controller.updatePatientClinicalData(patient.id(),new PatientClinicalDataUpdateRequest((String)bloodGroup.getSelectedItem()));JOptionPane.showMessageDialog(dialog,"Donnée clinique mise à jour.");}catch(RuntimeException ex){error(ex);}});
        JPanel buttons=new JPanel(new FlowLayout(FlowLayout.RIGHT));buttons.add(saveClinical);buttons.add(associate);buttons.add(deactivate);buttons.add(deactivateCatalog);buttons.add(close);close.addActionListener(e->dialog.dispose());
        JPanel content=new JPanel(new BorderLayout(8,8));content.setBorder(new EmptyBorder(12,12,12,12));content.add(history,BorderLayout.NORTH);content.add(new JScrollPane(list),BorderLayout.CENTER);content.add(form,BorderLayout.EAST);content.add(buttons,BorderLayout.SOUTH);dialog.setContentPane(content);dialog.setSize(760,420);dialog.setLocationRelativeTo(this);refresh.run();dialog.setVisible(true);
    }
    private void error(Exception ex){String message=ex.getMessage()==null?"Opération impossible":ex.getMessage();JOptionPane.showMessageDialog(this,message,"Patients",JOptionPane.ERROR_MESSAGE);}
}
