package ma.dentalsoft.repository.api.clinical;

import ma.dentalsoft.domain.clinical.Intervention;
import ma.dentalsoft.dto.clinical.ActeCategoryStatisticDTO;
import java.util.List;
import java.util.Optional;

public interface InterventionRepo {

    Intervention save(Intervention intervention);

    boolean update(Intervention intervention);

    Optional<Intervention> findById(Long id);

    List<Intervention> findByConsultationId(Long idConsultation);

    boolean deleteById(Long id);

    List<ActeCategoryStatisticDTO> statisticsByActCategory();
}
