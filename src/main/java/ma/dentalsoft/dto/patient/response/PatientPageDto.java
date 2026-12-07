package ma.dentalsoft.dto.patient.response;
import java.util.List;
public record PatientPageDto(List<PatientSummaryDto> elements, int page, int pageSize, long totalElements, long totalPages) { public PatientPageDto { elements = List.copyOf(elements); } }
