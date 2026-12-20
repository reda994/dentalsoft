package ma.dentalsoft.service.clinical.api;

import ma.dentalsoft.dto.clinical.InterventionDTO;
import ma.dentalsoft.dto.clinical.ActeCategoryStatisticDTO;

import java.math.BigDecimal;
import java.util.List;

public interface InterventionService {
    InterventionDTO add(InterventionDTO intervention);
    boolean update(InterventionDTO intervention);
    boolean delete(Long id);
    List<InterventionDTO> findByConsultationId(Long idConsultation);
    BigDecimal calculateSubtotal(Long idIntervention);
    BigDecimal calculateConsultationTotal(Long idConsultation);
    /** Returns category statistics for the clinical dashboard. */
    List<ActeCategoryStatisticDTO> statisticsByActCategory();
    /** Returns category statistics for validated consultations in one patient record. */
    List<ActeCategoryStatisticDTO> statisticsByActCategoryForDossier(Long idDossier);
}
