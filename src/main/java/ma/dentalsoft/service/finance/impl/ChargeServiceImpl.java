package ma.dentalsoft.service.finance.impl;
import java.math.BigDecimal;import java.time.LocalDateTime;import java.util.List;
import ma.dentalsoft.domain.finance.Charge;import ma.dentalsoft.dto.finance.request.ChargeCreateRequest;
import ma.dentalsoft.repository.api.finance.ChargeRepo;import ma.dentalsoft.service.finance.api.ChargeService;
import ma.dentalsoft.service.security.authorization.api.AuthorizationService;import ma.dentalsoft.service.shared.exception.ServiceException;
public final class ChargeServiceImpl implements ChargeService {
    private final ChargeRepo repo;private final AuthorizationService authorization;
    public ChargeServiceImpl(ChargeRepo repo,AuthorizationService authorization){this.repo=repo;this.authorization=authorization;}
    @Override public Charge create(ChargeCreateRequest r){var principal=authorization.requirePrivilege("EXPENSE_MANAGE");if(r==null||r.title()==null||r.title().isBlank())throw new ServiceException("Le titre de la charge est obligatoire");if(r.amount()==null||r.amount().compareTo(BigDecimal.ZERO)<=0)throw new ServiceException("Le montant doit être positif");if(r.amount().scale()>2)throw new ServiceException("Le montant ne peut pas dépasser deux décimales");return repo.save(new Charge(null,principal.id(),r.title().trim(),clean(r.description()),r.amount(),r.date()));}
    @Override public List<Charge> list(LocalDateTime from,LocalDateTime to){authorization.requirePrivilege("EXPENSE_MANAGE");if(from==null||to==null||!to.isAfter(from))throw new ServiceException("Période invalide");return repo.findByPeriod(from,to);}
    private String clean(String s){return s==null||s.isBlank()?null:s.trim();}
}
