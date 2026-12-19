package ma.dentalsoft.service.clinical.impl;

import ma.dentalsoft.domain.clinical.Acte;
import ma.dentalsoft.dto.clinical.ActeDTO;
import ma.dentalsoft.repository.api.clinical.ActeRepo;
import ma.dentalsoft.service.clinical.ClinicalAccess;
import ma.dentalsoft.service.clinical.api.ActeService;

import java.util.List;
import java.util.Optional;

public class ActeServiceImpl implements ActeService {
    private final ActeRepo acteRepo;

    public ActeServiceImpl(ActeRepo acteRepo) {
        if (acteRepo == null) throw new IllegalArgumentException("ActeRepo est obligatoire");
        this.acteRepo = acteRepo;
    }

    @Override
    public ActeDTO create(ActeDTO dto) {
        ClinicalAccess.require("CLINICAL_WRITE");
        Acte acte = fromDto(dto);
        acte.setIdActe(null);
        return toDto(acteRepo.save(acte));
    }

    @Override
    public boolean update(ActeDTO dto) {
        ClinicalAccess.require("CLINICAL_WRITE");
        return acteRepo.update(fromDto(dto));
    }

    @Override
    public Optional<ActeDTO> findById(Long id) {
        ClinicalAccess.require("CLINICAL_READ");
        return acteRepo.findById(id).map(ActeServiceImpl::toDto);
    }

    @Override
    public List<ActeDTO> findAll() {
        ClinicalAccess.require("CLINICAL_READ");
        return acteRepo.findAll().stream().map(ActeServiceImpl::toDto).toList();
    }

    @Override
    public List<ActeDTO> findActive() {
        ClinicalAccess.require("CLINICAL_READ");
        return acteRepo.findActive().stream().map(ActeServiceImpl::toDto).toList();
    }

    @Override
    public boolean deactivate(Long id) {
        ClinicalAccess.require("CLINICAL_WRITE");
        return acteRepo.deactivateById(id);
    }

    private static Acte fromDto(ActeDTO dto) {
        if (dto == null) throw new IllegalArgumentException("ActeDTO est obligatoire");
        return new Acte(dto.idActe(), dto.libelle(), dto.categorie(), dto.prixBase(), dto.actif());
    }

    private static ActeDTO toDto(Acte acte) {
        return new ActeDTO(acte.getIdActe(), acte.getLibelle(), acte.getCategorie(), acte.getPrixBase(), acte.isActif());
    }
}
