package ma.dentalsoft.service.cabinet.impl;
import ma.dentalsoft.domain.cabinet.CabinetMedical;
import ma.dentalsoft.dto.cabinet.request.CabinetUpdateRequest;
import ma.dentalsoft.repository.api.cabinet.CabinetRepo;
import ma.dentalsoft.service.cabinet.api.CabinetService;
import ma.dentalsoft.service.security.authorization.api.AuthorizationService;
import ma.dentalsoft.service.shared.exception.ServiceException;
public final class CabinetServiceImpl implements CabinetService {
    private final CabinetRepo repo; private final AuthorizationService authorization;
    public CabinetServiceImpl(CabinetRepo repo, AuthorizationService authorization) { this.repo=repo; this.authorization=authorization; }
    @Override public CabinetMedical get() { authorization.requirePrivilege("CABINET_MANAGE"); return requireCabinet(); }
    @Override public CabinetMedical update(CabinetUpdateRequest r) {
        authorization.requirePrivilege("CABINET_MANAGE");
        if(r==null||blank(r.nom())) throw new ServiceException("Le nom du cabinet est obligatoire");
        if(!blank(r.email())&&!r.email().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) throw new ServiceException("Adresse email invalide");
        var old=requireCabinet(); var updated=new CabinetMedical(1,r.nom().trim(),clean(r.adresse()),clean(r.telephone()),clean(r.email()),clean(r.logoPath()));
        if(old.equals(updated)) return old;
        if(!repo.update(updated)) throw new ServiceException("Les paramètres du cabinet n'ont pas été modifiés"); return updated;
    }
    private CabinetMedical requireCabinet(){ var c=repo.find(); if(c==null) throw new ServiceException("Le cabinet médical n'est pas initialisé (exécutez seed.sql)"); return c; }
    private boolean blank(String s){return s==null||s.isBlank();} private String clean(String s){return blank(s)?null:s.trim();}
}
