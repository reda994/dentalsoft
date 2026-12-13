package ma.dentalsoft.ui.modules.patient.view;

import ma.dentalsoft.domain.enums.Sexe;
import ma.dentalsoft.dto.patient.request.PatientCreateRequest;
import ma.dentalsoft.dto.patient.response.PatientSummaryDto;
import ma.dentalsoft.ui.modules.patient.controller.api.PatientController;
import ma.dentalsoft.ui.modules.patient.model.PatientTableModel;
import ma.dentalsoft.ui.view.palette.Theme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDate;

/** Écran administratif patient ; aucune donnée clinique n'y est affichée. */
public final class PatientManagementPanel extends JPanel {
    private final PatientController controller;
    private final JTextField search=new JTextField(24);
    private final JCheckBox showArchived=new JCheckBox("Afficher les fiches archivées");
    private final PatientTableModel model=new PatientTableModel();
    private final JTable table=new JTable(model);
    private int page;

    public PatientManagementPanel(PatientController controller){
        this.controller=controller;setLayout(new BorderLayout(12,12));setBackground(Theme.BACKGROUND);setBorder(new EmptyBorder(20,20,20,20));
        JLabel title=new JLabel("Gestion des patients");title.setFont(Theme.titleFont());title.setForeground(Theme.PRIMARY);
        JPanel tools=new JPanel(new FlowLayout(FlowLayout.LEFT,8,0));tools.setOpaque(false);tools.add(search);JButton find=Theme.secondaryButton("Rechercher");find.addActionListener(e->reload());tools.add(find);tools.add(showArchived);showArchived.addActionListener(e->reload());JButton add=Theme.primaryButton("Nouveau patient");add.addActionListener(e->createPatient());tools.add(add);
        JPanel north=new JPanel(new BorderLayout(8,12));north.setOpaque(false);north.add(title,BorderLayout.NORTH);north.add(tools,BorderLayout.CENTER);add(north,BorderLayout.NORTH);
        table.setRowHeight(28);table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);add(new JScrollPane(table),BorderLayout.CENTER);
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT));actions.setOpaque(false);JButton archive=Theme.secondaryButton("Archiver / restaurer");archive.addActionListener(e->toggleArchive());actions.add(archive);add(actions,BorderLayout.SOUTH);reload();
    }
    private void reload(){try{var result=controller.search(search.getText(),showArchived.isSelected(),page,50);model.setRows(result.elements());}catch(RuntimeException ex){error(ex);}}
    private void toggleArchive(){int row=table.getSelectedRow();if(row<0){JOptionPane.showMessageDialog(this,"Sélectionnez un patient.");return;}PatientSummaryDto patient=model.getPatientAt(table.convertRowIndexToModel(row));try{if(patient.archive())controller.unarchive(patient.id());else controller.archive(patient.id());reload();}catch(RuntimeException ex){error(ex);}}
    private void createPatient(){
        JTextField nom=new JTextField(),prenom=new JTextField(),dob=new JTextField(),cin=new JTextField(),passport=new JTextField(),tel=new JTextField(),email=new JTextField(),address=new JTextField(),profession=new JTextField(),blood=new JTextField("INCONNU"),insurance=new JTextField(),mutuelle=new JTextField(),emergencyName=new JTextField(),emergencyPhone=new JTextField();
        JComboBox<Sexe> sex=new JComboBox<>(Sexe.values());
        JPanel form=new JPanel(new GridLayout(0,2,8,6));Object[][] fields={{"Nom *",nom},{"Prénom *",prenom},{"Naissance (AAAA-MM-JJ) *",dob},{"Sexe",sex},{"CIN",cin},{"Passeport",passport},{"Téléphone",tel},{"Email",email},{"Adresse",address},{"Profession",profession},{"Groupe sanguin",blood},{"Mutuelle",mutuelle},{"N° assurance",insurance},{"Contact urgence",emergencyName},{"Tél. urgence",emergencyPhone}};for(Object[] f:fields){form.add(new JLabel((String)f[0]));form.add((Component)f[1]);}
        if(JOptionPane.showConfirmDialog(this,new JScrollPane(form),"Créer une fiche patient",JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE)!=JOptionPane.OK_OPTION)return;
        try{LocalDate birth=LocalDate.parse(dob.getText().trim());controller.create(new PatientCreateRequest(nom.getText(),prenom.getText(),birth,(Sexe)sex.getSelectedItem(),cin.getText(),passport.getText(),tel.getText(),email.getText(),address.getText(),profession.getText(),blood.getText(),mutuelle.getText(),insurance.getText(),emergencyName.getText(),emergencyPhone.getText()));reload();JOptionPane.showMessageDialog(this,"Patient et dossier médical créés.");}catch(Exception ex){error(ex);}
    }
    private void error(Exception ex){String message=ex.getMessage()==null?"Opération impossible":ex.getMessage();JOptionPane.showMessageDialog(this,message,"Patients",JOptionPane.ERROR_MESSAGE);}
}
