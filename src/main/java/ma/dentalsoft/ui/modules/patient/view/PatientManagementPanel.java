package ma.dentalsoft.ui.modules.patient.view;

import ma.dentalsoft.domain.enums.Sexe;
import ma.dentalsoft.dto.patient.request.PatientCreateRequest;
import ma.dentalsoft.dto.patient.request.PatientUpdateRequest;
import ma.dentalsoft.dto.patient.request.PatientClinicalDataUpdateRequest;
import ma.dentalsoft.dto.patient.request.AntecedentCatalogRequest;
import ma.dentalsoft.dto.patient.request.PatientSortField;
import ma.dentalsoft.dto.patient.request.SortDirection;
import ma.dentalsoft.dto.patient.response.PatientDetailsDto;
import ma.dentalsoft.dto.patient.response.PatientSummaryDto;
import ma.dentalsoft.dto.patient.response.PatientPageDto;
import ma.dentalsoft.dto.patient.response.PatientStatisticsDto;
import ma.dentalsoft.dto.patient.response.PatientClinicalDataDto;
import ma.dentalsoft.domain.patient.Antecedent;
import ma.dentalsoft.domain.patient.DossierAntecedent;
import ma.dentalsoft.config.SessionManager;
import ma.dentalsoft.ui.modules.patient.controller.api.PatientController;
import ma.dentalsoft.ui.modules.clinical.ClinicalLauncher;
import ma.dentalsoft.ui.modules.patient.model.PatientTableModel;
import ma.dentalsoft.ui.view.palette.Theme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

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
    private final JLabel statisticsStatus=new JLabel(" ");
    private int page;
    private boolean databaseActionRunning;
    private record PatientViewData(PatientPageDto page, PatientStatisticsDto statistics) {}
    private record AntecedentViewData(PatientClinicalDataDto clinical,List<Antecedent> activeCatalog,List<Antecedent> allCatalog,List<DossierAntecedent> links) {}

    public PatientManagementPanel(PatientController controller){
        this.controller=controller;setLayout(new BorderLayout(12,12));setBackground(Theme.BACKGROUND);setBorder(new EmptyBorder(20,20,20,20));
        JLabel title=new JLabel("Gestion des patients");title.setFont(Theme.titleFont());title.setForeground(Theme.PRIMARY);
        sortField.setRenderer(new DefaultListCellRenderer(){@Override public Component getListCellRendererComponent(JList<?> list,Object value,int index,boolean selected,boolean focus){super.getListCellRendererComponent(list,value,index,selected,focus);if(value instanceof PatientSortField field)setText(switch(field){case NOM->"Nom";case PRENOM->"Prénom";case DATE_NAISSANCE->"Date de naissance";case TELEPHONE->"Téléphone";case CREATED_AT->"Date de création";case ID->"Identifiant";});return this;}});
        sortDirection.setRenderer(new DefaultListCellRenderer(){@Override public Component getListCellRendererComponent(JList<?> list,Object value,int index,boolean selected,boolean focus){super.getListCellRendererComponent(list,value,index,selected,focus);if(value instanceof SortDirection direction)setText(direction==SortDirection.ASC?"Croissant":"Décroissant");return this;}});
        JPanel tools=new JPanel(new FlowLayout(FlowLayout.LEFT,8,0));tools.setOpaque(false);tools.add(search);JButton find=Theme.secondaryButton("Rechercher");find.addActionListener(e->{page=0;reload();});search.addActionListener(e->{page=0;reload();});tools.add(find);tools.add(new JLabel("Trier par"));tools.add(sortField);tools.add(sortDirection);sortField.addActionListener(e->{page=0;reload();});sortDirection.addActionListener(e->{page=0;reload();});tools.add(showArchived);showArchived.addActionListener(e->{page=0;reload();});JButton add=Theme.primaryButton("Nouveau patient");add.addActionListener(e->createPatient());add.setVisible(SessionManager.hasPrivilege("PATIENT_CREATE"));tools.add(add);JButton catalogManagement=Theme.secondaryButton("Catalogue des antécédents");catalogManagement.setVisible(SessionManager.hasPrivilege("CLINICAL_WRITE"));catalogManagement.addActionListener(e->manageAntecedentCatalog(SwingUtilities.getWindowAncestor(this)));tools.add(catalogManagement);
        if (SessionManager.hasPrivilege("BILLING_READ") &&
                SessionManager.getSession().role() != ma.dentalsoft.domain.enums.RoleType.ADMIN) {
            JButton situation = Theme.secondaryButton("Situation financière");
            situation.addActionListener(e -> showBalance());
            tools.add(situation);
        }
        JPanel heading=new JPanel(new BorderLayout(8,4));heading.setOpaque(false);heading.add(title,BorderLayout.NORTH);heading.add(statisticsStatus,BorderLayout.CENTER);
        JPanel north=new JPanel(new BorderLayout(8,12));north.setOpaque(false);north.add(heading,BorderLayout.NORTH);north.add(tools,BorderLayout.CENTER);add(north,BorderLayout.NORTH);
        table.setRowHeight(28);table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);add(new JScrollPane(table),BorderLayout.CENTER);
        JPanel pager=new JPanel(new FlowLayout(FlowLayout.CENTER,8,0));pager.setOpaque(false);previousPage.addActionListener(e->{if(page>0){page--;reload();}});nextPage.addActionListener(e->{page++;reload();});pager.add(previousPage);pager.add(pageStatus);pager.add(nextPage);
        JPanel actions=new JPanel(new BorderLayout());actions.setOpaque(false);JPanel recordActions=new JPanel(new FlowLayout(FlowLayout.RIGHT));recordActions.setOpaque(false);JButton details=Theme.secondaryButton("Consulter / modifier");details.addActionListener(e->editPatient());recordActions.add(details);JButton antecedents=Theme.secondaryButton("Dossier médical");antecedents.addActionListener(e->manageAntecedents());antecedents.setVisible(SessionManager.hasPrivilege("CLINICAL_READ"));recordActions.add(antecedents);JButton actStatistics=Theme.secondaryButton("Statistiques des actes");actStatistics.addActionListener(e->showActStatisticsForSelectedPatient(actStatistics));actStatistics.setVisible(SessionManager.hasPrivilege("CLINICAL_READ"));recordActions.add(actStatistics);JButton archive=Theme.secondaryButton("Archiver / restaurer");archive.addActionListener(e->toggleArchive());archive.setVisible(SessionManager.hasPrivilege("PATIENT_ARCHIVE"));recordActions.add(archive);actions.add(pager,BorderLayout.CENTER);actions.add(recordActions,BorderLayout.EAST);add(actions,BorderLayout.SOUTH);reload();
    }
    private void reload(){
        PatientSortField selectedSort=(PatientSortField)sortField.getSelectedItem();SortDirection selectedDirection=(SortDirection)sortDirection.getSelectedItem();
        String query=search.getText();boolean includeArchived=showArchived.isSelected();int requestedPage=page;
        runJdbc(()->new PatientViewData(controller.search(query,includeArchived,requestedPage,50,selectedSort,selectedDirection),controller.statistics()),data->{
            PatientPageDto result=data.page();var stats=data.statistics();
            statisticsStatus.setText("Hommes : "+stats.men()+"   Femmes : "+stats.women()+"   Enfants (< 18 ans) : "+stats.children()+"   Total : "+stats.total()+"   Ajoutés aujourd'hui : "+stats.addedToday());
            if(result.totalPages()>0&&page>=result.totalPages()){page=(int)result.totalPages()-1;reload();return;}
            model.setRows(result.elements());long pages=result.totalPages();pageStatus.setText(pages==0?"Aucun résultat":"Page "+(page+1)+" / "+pages+" — "+result.totalElements()+" patient(s)");previousPage.setEnabled(page>0);nextPage.setEnabled(pages>0&&page+1<pages);
        });
    }
    private void showBalance() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Sélectionnez un patient.");
            return;
        }
        long id = model.getPatientAt(table.convertRowIndexToModel(row)).id();
        try {
            var service = ma.dentalsoft.config.ApplicationContext.getInstance()
                    .getBean(ma.dentalsoft.service.billing.api.SituationPatientService.class);
            var result = service.getSituation(id);
            JOptionPane.showMessageDialog(this, "Facturé : " + result.facture() + " MAD\nPayé : "
                    + result.paye() + " MAD\nReste : " + result.reste() + " MAD\n"
                    + result.facturesPayees() + " payée(s), " + result.facturesImpayees() + " impayée(s)",
                    "Situation financière du patient #" + id, JOptionPane.INFORMATION_MESSAGE);
        } catch (RuntimeException ex) {
            error(ex);
        }
    }

    private void toggleArchive(){int row=table.getSelectedRow();if(row<0){JOptionPane.showMessageDialog(this,"Sélectionnez un patient.");return;}PatientSummaryDto patient=model.getPatientAt(table.convertRowIndexToModel(row));runJdbc(()->{if(patient.archive())controller.unarchive(patient.id());else controller.archive(patient.id());return null;},ignored->reload());}
    private void createPatient(){
        JTextField nom=new JTextField(),prenom=new JTextField(),dob=new JTextField(),cin=new JTextField(),passport=new JTextField(),tel=new JTextField(),email=new JTextField(),address=new JTextField(),profession=new JTextField(),insurance=new JTextField(),mutuelle=new JTextField(),emergencyName=new JTextField(),emergencyPhone=new JTextField();
        dob.setToolTipText("Format attendu : AAAA-MM-JJ, par exemple 2005-09-27");
        JComboBox<Sexe> sex=new JComboBox<>(Sexe.values());
        JPanel form=new JPanel(new GridLayout(0,2,8,6));Object[][] fields={{"Nom *",nom},{"Prénom *",prenom},{"Naissance (AAAA-MM-JJ) *",dob},{"Sexe",sex},{"CIN",cin},{"Passeport",passport},{"Téléphone",tel},{"Email",email},{"Adresse",address},{"Profession",profession},{"Mutuelle",mutuelle},{"N° assurance",insurance},{"Contact urgence",emergencyName},{"Tél. urgence",emergencyPhone}};for(Object[] f:fields){form.add(new JLabel((String)f[0]));form.add((Component)f[1]);}
        if(JOptionPane.showConfirmDialog(this,new JScrollPane(form),"Créer une fiche patient",JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE)!=JOptionPane.OK_OPTION)return;
        try{LocalDate birth=parseBirthDate(dob.getText());PatientCreateRequest request=new PatientCreateRequest(nom.getText(),prenom.getText(),birth,(Sexe)sex.getSelectedItem(),cin.getText(),passport.getText(),tel.getText(),email.getText(),address.getText(),profession.getText(),mutuelle.getText(),insurance.getText(),emergencyName.getText(),emergencyPhone.getText());runJdbc(()->{PatientDetailsDto created=controller.create(request);return controller.dossierReference(created.id());},dossier->{reload();JOptionPane.showMessageDialog(this,"Patient et dossier médical créés. Numéro : "+dossier.numero());});}catch(Exception ex){error(ex);}
    }
    private void editPatient(){
        int row=table.getSelectedRow();if(row<0){JOptionPane.showMessageDialog(this,"Sélectionnez un patient.");return;}
        PatientSummaryDto selected=model.getPatientAt(table.convertRowIndexToModel(row));
        runJdbc(()->controller.findById(selected.id()),this::showPatientEditor);
    }
    private void showPatientEditor(PatientDetailsDto patient){
        try{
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
            PatientUpdateRequest request=new PatientUpdateRequest(nom.getText(),prenom.getText(),parseBirthDate(dob.getText()),(Sexe)sex.getSelectedItem(),cin.getText(),passport.getText(),tel.getText(),email.getText(),address.getText(),profession.getText(),mutuelle.getText(),insurance.getText(),emergencyName.getText(),emergencyPhone.getText());
            runJdbc(()->controller.update(patient.id(),request),updated->{reload();JOptionPane.showMessageDialog(this,"Fiche patient mise à jour.");});
        }catch(Exception ex){error(ex);}
    }    private static String value(String value){return value==null?"":value;}
    private static LocalDate parseBirthDate(String value){try{return LocalDate.parse(value.trim());}catch(DateTimeParseException ex){throw new IllegalArgumentException("Date invalide. Utilisez le format AAAA-MM-JJ, par exemple 2005-09-27.",ex);}}
    private void manageAntecedents(){
        int row=table.getSelectedRow();if(row<0){JOptionPane.showMessageDialog(this,"Sélectionnez un patient.");return;}
        PatientSummaryDto patient=model.getPatientAt(table.convertRowIndexToModel(row));
        JDialog dialog=new JDialog(SwingUtilities.getWindowAncestor(this),"Dossier médical — "+patient.prenom()+" "+patient.nom(),Dialog.ModalityType.APPLICATION_MODAL);
        DefaultListModel<String> rows=new DefaultListModel<>();JList<String> list=new JList<>(rows);JCheckBox history=new JCheckBox("Afficher les associations inactives");
        java.util.concurrent.atomic.AtomicReference<List<DossierAntecedent>> currentLinks=new java.util.concurrent.atomic.AtomicReference<>(List.of());
        JComboBox<Antecedent> catalog=new JComboBox<>();catalog.setRenderer(new DefaultListCellRenderer(){@Override public Component getListCellRendererComponent(JList<?> list,Object value,int index,boolean selected,boolean focus){super.getListCellRendererComponent(list,value,index,selected,focus);if(value instanceof Antecedent item)setText(item.libelle()+" ("+item.type()+")");return this;}});
        JComboBox<String> risk=new JComboBox<>(new String[]{"CRITIQUE","ELEVEE","MOYENNE","FAIBLE"});JTextField comment=new JTextField(22);JComboBox<String> bloodGroup=new JComboBox<>(new String[]{"INCONNU","A_POSITIF","A_NEGATIF","B_POSITIF","B_NEGATIF","AB_POSITIF","AB_NEGATIF","O_POSITIF","O_NEGATIF"});
        boolean canWriteClinical=SessionManager.hasPrivilege("CLINICAL_WRITE")&&!patient.archive();catalog.setEnabled(canWriteClinical);risk.setEnabled(canWriteClinical);comment.setEditable(canWriteClinical);bloodGroup.setEnabled(canWriteClinical);
        JPanel form=new JPanel(new GridLayout(0,2,8,6));form.add(new JLabel("Antécédent"));form.add(catalog);form.add(new JLabel("Niveau de risque"));form.add(risk);form.add(new JLabel("Commentaire (facultatif)"));form.add(comment);form.add(new JLabel("Groupe sanguin (donnée clinique)"));form.add(bloodGroup);
        JButton associate=Theme.primaryButton("Associer au dossier"),deactivate=Theme.secondaryButton("Désactiver l’association"),deactivateCatalog=Theme.secondaryButton("Désactiver du catalogue"),close=Theme.secondaryButton("Fermer");
        Runnable refresh=()->{
            boolean includeInactive=history.isSelected();
            runJdbc(()->new AntecedentViewData(controller.patientClinicalData(patient.id()),controller.antecedentCatalog(),controller.antecedentCatalogIncludingInactive(),controller.patientAntecedents(patient.id(),includeInactive)),data->{
                bloodGroup.setSelectedItem(data.clinical().groupeSanguin());catalog.removeAllItems();for(Antecedent item:data.activeCatalog())catalog.addItem(item);
                currentLinks.set(data.links());rows.clear();for(DossierAntecedent link:data.links()){Antecedent item=data.allCatalog().stream().filter(a->a.id()!=null&&a.id()==link.antecedentId()).findFirst().orElse(null);String label=item==null?"Antécédent #"+link.antecedentId():item.libelle()+" ("+item.type()+")"+(item.actif()?"":" — référentiel inactif");rows.addElement(label+" — risque "+link.niveauRisque()+(link.actif()?"":" — inactif")+(link.commentaire()==null?"":" — "+link.commentaire()));}
            });
        };
        history.addActionListener(e->refresh.run());
        associate.addActionListener(e->{Antecedent item=(Antecedent)catalog.getSelectedItem();if(item==null){JOptionPane.showMessageDialog(dialog,"Aucun antécédent actif dans le catalogue.");return;}String selectedRisk=(String)risk.getSelectedItem(),selectedComment=comment.getText();runJdbc(()->{controller.associateAntecedent(patient.id(),item.id(),selectedRisk,selectedComment);return null;},ignored->{comment.setText("");refresh.run();});});
        deactivate.addActionListener(e->{int selected=list.getSelectedIndex();List<DossierAntecedent> links=currentLinks.get();if(selected<0||selected>=links.size()){JOptionPane.showMessageDialog(dialog,"Sélectionnez une association à désactiver.");return;}DossierAntecedent link=links.get(selected);runJdbc(()->{controller.deactivateAntecedent(patient.id(),link.antecedentId());return null;},ignored->refresh.run());});
        deactivateCatalog.addActionListener(e->{Antecedent item=(Antecedent)catalog.getSelectedItem();if(item==null){JOptionPane.showMessageDialog(dialog,"Sélectionnez un antécédent du catalogue.");return;}runJdbc(()->{controller.deactivateAntecedentCatalogItem(item.id());return null;},ignored->refresh.run());});
        JButton saveClinical=Theme.primaryButton("Enregistrer le groupe sanguin"),manageCatalog=Theme.secondaryButton("Gérer le catalogue");saveClinical.setEnabled(canWriteClinical);manageCatalog.setEnabled(SessionManager.hasPrivilege("CLINICAL_WRITE"));associate.setEnabled(canWriteClinical);deactivate.setEnabled(canWriteClinical);deactivateCatalog.setEnabled(canWriteClinical);
        manageCatalog.addActionListener(e->manageAntecedentCatalog(dialog));saveClinical.addActionListener(e->{String blood=(String)bloodGroup.getSelectedItem();runJdbc(()->controller.updatePatientClinicalData(patient.id(),new PatientClinicalDataUpdateRequest(blood)),updated->{bloodGroup.setSelectedItem(updated.groupeSanguin());JOptionPane.showMessageDialog(dialog,"Donnée clinique mise à jour.");});});
        JButton historyButton=Theme.secondaryButton("Historique complet du dossier");historyButton.addActionListener(e->showMedicalHistory(patient.id(),dialog));
        JPanel buttons=new JPanel(new FlowLayout(FlowLayout.RIGHT));buttons.add(historyButton);buttons.add(saveClinical);buttons.add(manageCatalog);buttons.add(associate);buttons.add(deactivate);buttons.add(deactivateCatalog);buttons.add(close);close.addActionListener(e->dialog.dispose());
        JPanel content=new JPanel(new BorderLayout(8,8));content.setBorder(new EmptyBorder(12,12,12,12));content.add(history,BorderLayout.NORTH);content.add(new JScrollPane(list),BorderLayout.CENTER);content.add(form,BorderLayout.EAST);content.add(buttons,BorderLayout.SOUTH);dialog.setContentPane(content);dialog.setSize(760,420);dialog.setLocationRelativeTo(this);refresh.run();dialog.setVisible(true);
    }    private void manageAntecedentCatalog(Window owner){
        JDialog catalogDialog=new JDialog(owner,"Catalogue des antécédents",Dialog.ModalityType.APPLICATION_MODAL);
        DefaultListModel<Antecedent> model=new DefaultListModel<>();JList<Antecedent> entries=new JList<>(model);
        entries.setCellRenderer(new DefaultListCellRenderer(){@Override public Component getListCellRendererComponent(JList<?> list,Object value,int index,boolean selected,boolean focus){super.getListCellRendererComponent(list,value,index,selected,focus);if(value instanceof Antecedent a)setText(a.libelle()+" — "+a.priorite()+(a.actif()?"":" (inactif)"));return this;}});
        JTextField code=new JTextField(),label=new JTextField(),description=new JTextField();
        JComboBox<String> type=new JComboBox<>(new String[]{"CONTRE_INDICATION","ALLERGIE","MALADIE_CHRONIQUE","MALADIE_HEREDITAIRE","TRAITEMENT_EN_COURS","CHIRURGIE_ANTERIEURE","HABITUDE_A_RISQUE","AUTRE"});
        JComboBox<String> priority=new JComboBox<>(new String[]{"CRITIQUE","ELEVEE","MOYENNE","FAIBLE"});
        JPanel fields=new JPanel(new GridLayout(0,2,8,6));fields.add(new JLabel("Code"));fields.add(code);fields.add(new JLabel("Type"));fields.add(type);fields.add(new JLabel("Libellé"));fields.add(label);fields.add(new JLabel("Description"));fields.add(description);fields.add(new JLabel("Priorité"));fields.add(priority);
        Runnable refresh=()->runJdbc(controller::antecedentCatalogIncludingInactive,items->{model.clear();for(Antecedent item:items)model.addElement(item);});
        entries.addListSelectionListener(e->{if(e.getValueIsAdjusting())return;Antecedent a=entries.getSelectedValue();if(a!=null){code.setText(a.code());type.setSelectedItem(a.type());label.setText(a.libelle());description.setText(value(a.description()));priority.setSelectedItem(a.priorite());}});
        JButton create=Theme.secondaryButton("Nouveau"),save=Theme.primaryButton("Enregistrer"),toggle=Theme.secondaryButton("Activer / désactiver"),close=Theme.secondaryButton("Fermer");
        create.addActionListener(e->{entries.clearSelection();code.setText("");label.setText("");description.setText("");type.setSelectedIndex(0);priority.setSelectedItem("MOYENNE");});
        save.addActionListener(e->{var request=new AntecedentCatalogRequest(code.getText(),(String)type.getSelectedItem(),label.getText(),description.getText(),(String)priority.getSelectedItem());Antecedent selected=entries.getSelectedValue();runJdbc(()->selected==null?controller.createAntecedentCatalogItem(request):controller.updateAntecedentCatalogItem(selected.id(),request),saved->{refresh.run();});});
        toggle.addActionListener(e->{Antecedent selected=entries.getSelectedValue();if(selected==null){JOptionPane.showMessageDialog(catalogDialog,"Sélectionnez un antécédent.");return;}runJdbc(()->{controller.setAntecedentCatalogItemActive(selected.id(),!selected.actif());return null;},ignored->refresh.run());});
        close.addActionListener(e->catalogDialog.dispose());JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT));actions.add(create);actions.add(save);actions.add(toggle);actions.add(close);
        JPanel content=new JPanel(new BorderLayout(8,8));content.setBorder(new EmptyBorder(12,12,12,12));content.add(new JScrollPane(entries),BorderLayout.CENTER);content.add(fields,BorderLayout.EAST);content.add(actions,BorderLayout.SOUTH);catalogDialog.setContentPane(content);catalogDialog.setSize(760,420);catalogDialog.setLocationRelativeTo(owner);refresh.run();catalogDialog.setVisible(true);
    }

    private void showMedicalHistory(long patientId,Window owner){
        runJdbc(()->controller.medicalHistory(patientId),items->{
            JTextArea history=new JTextArea(22,90);history.setEditable(false);history.setLineWrap(true);history.setWrapStyleWord(true);
            if(items.isEmpty())history.setText("Aucun rendez-vous, consultation, antécédent ou document enregistré.");
            else for(var item:items)history.append(item.date()+" | "+item.type()+" | "+item.titre()+" | "+(item.statut()==null?"":item.statut())+"\n"+(item.details()==null?"":item.details())+"\n\n");
            history.setCaretPosition(0);JOptionPane.showMessageDialog(owner,new JScrollPane(history),"Historique médical",JOptionPane.INFORMATION_MESSAGE);
        });
    }    private <T> void runJdbc(Callable<T> action,Consumer<T> onSuccess){
        if(databaseActionRunning)return;
        databaseActionRunning=true;setDatabaseControlsEnabled(false);
        new SwingWorker<T,Void>(){
            @Override protected T doInBackground() throws Exception{return action.call();}
            @Override protected void done(){
                databaseActionRunning=false;setDatabaseControlsEnabled(true);
                try{onSuccess.accept(get());}
                catch(InterruptedException ex){Thread.currentThread().interrupt();error(ex);}
                catch(ExecutionException ex){Throwable cause=ex.getCause();error(cause instanceof Exception exception?exception:new RuntimeException(cause));}
            }
        }.execute();
    }
    private void setDatabaseControlsEnabled(boolean enabled){
        search.setEnabled(enabled);showArchived.setEnabled(enabled);sortField.setEnabled(enabled);sortDirection.setEnabled(enabled);table.setEnabled(enabled);previousPage.setEnabled(enabled&&page>0);nextPage.setEnabled(enabled);
    }
    private void showActStatisticsForSelectedPatient(JButton source){
        int row=table.getSelectedRow();if(row<0){JOptionPane.showMessageDialog(this,"Sélectionnez un patient.");return;}
        PatientSummaryDto patient=model.getPatientAt(table.convertRowIndexToModel(row));
        source.setEnabled(false);
        new SwingWorker<ma.dentalsoft.dto.patient.response.DossierMedicalDto,Void>(){
            @Override protected ma.dentalsoft.dto.patient.response.DossierMedicalDto doInBackground(){return controller.getDossier(patient.id());}
            @Override protected void done(){
                source.setEnabled(true);
                try{var dossier=get();ClinicalLauncher.showActStatistics(PatientManagementPanel.this,SessionManager.getSession(),dossier.id());}
                catch(InterruptedException ex){Thread.currentThread().interrupt();error(ex);}
                catch(java.util.concurrent.ExecutionException ex){Throwable cause=ex.getCause();error(new IllegalStateException(cause==null?ex.getMessage():cause.getMessage(),cause));}
            }
        }.execute();
    }
    private void error(Exception ex){String message=ex.getMessage()==null?"Opération impossible":ex.getMessage();JOptionPane.showMessageDialog(this,message,"Patients",JOptionPane.ERROR_MESSAGE);}
}
