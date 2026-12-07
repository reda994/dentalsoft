package ma.dentalsoft.ui.modules.patient.model;

import ma.dentalsoft.dto.patient.response.PatientSummaryDto;
import javax.swing.table.AbstractTableModel;
import java.time.format.DateTimeFormatter;
import java.util.List;

public final class PatientTableModel extends AbstractTableModel {
    private static final String[] COLUMNS={"N°","Nom","Prénom","Naissance","Âge","Téléphone","Email","État"};
    private static final DateTimeFormatter DATE=DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private List<PatientSummaryDto> rows=List.of();
    public void setRows(List<PatientSummaryDto> rows){this.rows=List.copyOf(rows);fireTableDataChanged();}
    public PatientSummaryDto getPatientAt(int row){return rows.get(row);}
    @Override public int getRowCount(){return rows.size();}
    @Override public int getColumnCount(){return COLUMNS.length;}
    @Override public String getColumnName(int column){return COLUMNS[column];}
    @Override public Object getValueAt(int row,int column){var p=rows.get(row);return switch(column){case 0->p.id();case 1->p.nom();case 2->p.prenom();case 3->p.dateNaissance().format(DATE);case 4->p.age();case 5->p.telephone();case 6->p.email();case 7->p.archive()?"Archivé":"Actif";default->throw new IndexOutOfBoundsException(column);};}
}
