package ma.dentalsoft.service.security.admin.impl;
import java.util.LinkedHashSet;import java.util.List;import java.util.Set;
import ma.dentalsoft.domain.enums.RoleType;import ma.dentalsoft.dto.security.admin.RolePrivilegesDto;import ma.dentalsoft.repository.api.security.RoleRepo;
import ma.dentalsoft.service.security.admin.api.RoleAdministrationService;import ma.dentalsoft.service.security.authorization.api.AuthorizationService;import ma.dentalsoft.service.shared.exception.ServiceException;import ma.dentalsoft.service.shared.transaction.JdbcTransactionManager;
public final class RoleAdministrationServiceImpl implements RoleAdministrationService {
    private static final Set<String> CODES=Set.of("AUTH_SESSION_MANAGE","PROFILE_SELF_MANAGE","USER_MANAGE","CABINET_MANAGE","PATIENT_READ","PATIENT_CREATE","PATIENT_UPDATE","PATIENT_ARCHIVE","AGENDA_MANAGE","CLINICAL_READ","CLINICAL_WRITE","BILLING_READ","BILLING_WRITE","EXPENSE_MANAGE","FINANCIAL_REPORT_READ");
    private final RoleRepo roles;private final JdbcTransactionManager tx;private final AuthorizationService authorization;
    public RoleAdministrationServiceImpl(RoleRepo r,JdbcTransactionManager t,AuthorizationService a){roles=r;tx=t;authorization=a;}
    @Override public List<RolePrivilegesDto> listRoles(){authorization.requirePrivilege("USER_MANAGE");return roles.findAll().stream().map(r->new RolePrivilegesDto(r.getId(),r.getLibelle(),r.getType(),Set.copyOf(roles.getPrivileges(r.getId())))).toList();}
    @Override public void updateRole(long id,String label,Set<String> desired){
        authorization.requirePrivilege("USER_MANAGE");
        if(label==null||label.isBlank()||label.trim().length()>100)throw new ServiceException("Le libellé du rôle doit contenir de 1 à 100 caractères");
        var role=roles.findById(id);if(role==null)throw new ServiceException("Rôle introuvable");
        validatePrivileges(role.getType(),desired);
        tx.execute(()->{if(!role.getLibelle().equals(label.trim())){role.setLibelle(label.trim());if(!roles.update(role))throw new ServiceException("Le rôle n'a pas été modifié");}replacePrivileges(id,desired);return null;});
    }
    @Override public void updatePrivileges(long id,Set<String> desired){authorization.requirePrivilege("USER_MANAGE");var role=roles.findById(id);if(role==null)throw new ServiceException("Rôle introuvable");validatePrivileges(role.getType(),desired);tx.execute(()->{replacePrivileges(id,desired);return null;});}
    private void validatePrivileges(RoleType type,Set<String> desired){if(desired==null||!CODES.containsAll(desired))throw new ServiceException("La liste contient un privilège non reconnu");Set<String> allowed=switch(type){case ADMIN->Set.of("AUTH_SESSION_MANAGE","PROFILE_SELF_MANAGE","USER_MANAGE","CABINET_MANAGE");case MEDECIN->Set.of("AUTH_SESSION_MANAGE","PROFILE_SELF_MANAGE","PATIENT_READ","PATIENT_CREATE","PATIENT_UPDATE","PATIENT_ARCHIVE","AGENDA_MANAGE","CLINICAL_READ","CLINICAL_WRITE","BILLING_READ","BILLING_WRITE","EXPENSE_MANAGE","FINANCIAL_REPORT_READ");case SECRETAIRE->Set.of("AUTH_SESSION_MANAGE","PROFILE_SELF_MANAGE","PATIENT_READ","PATIENT_CREATE","PATIENT_UPDATE","PATIENT_ARCHIVE","AGENDA_MANAGE","BILLING_READ","BILLING_WRITE");};if(!allowed.containsAll(desired))throw new ServiceException("Ces privilèges ne sont pas autorisés pour le rôle "+type);Set<String> required=type==RoleType.ADMIN?Set.of("AUTH_SESSION_MANAGE","PROFILE_SELF_MANAGE","USER_MANAGE","CABINET_MANAGE"):Set.of("AUTH_SESSION_MANAGE","PROFILE_SELF_MANAGE");if(!desired.containsAll(required))throw new ServiceException("Les privilèges de session et de profil sont obligatoires; l'administrateur doit aussi garder les privilèges de gestion");}
    private void replacePrivileges(long id,Set<String> desired){for(String code:CODES)roles.removePrivilege(id,code);for(String code:desired)roles.addPrivilege(id,code);}
}
