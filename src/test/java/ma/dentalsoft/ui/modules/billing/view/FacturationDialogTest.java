package ma.dentalsoft.ui.modules.billing.view;

import ma.dentalsoft.dto.patient.response.PatientSummaryDto;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class FacturationDialogTest {
    @Test
    void rechercheTransmetIdPatientTandisQueCreationParseIdConsultation() {
        var patient = new PatientSummaryDto(9002L, "Bennani", "Youssef",
                LocalDate.of(1985, 11, 3), 41, null, null, false);
        var choix = new FacturationDialog.PatientChoice(patient);

        assertEquals(9002L, FacturationDialog.patientFilterId(choix));
        assertEquals(4L, FacturationDialog.consultationId("4"));
        assertNull(FacturationDialog.patientFilterId(new FacturationDialog.PatientChoice(null)));
    }
}
