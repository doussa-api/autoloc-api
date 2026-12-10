package tn.esprit.autoloc.service;

import tn.esprit.autoloc.dto.AgenceDTO;
import tn.esprit.autoloc.dto.ChiffreAffairesAgenceDTO;

import java.math.BigDecimal;
import java.util.List;

public interface IAgenceService {
    AgenceDTO create(AgenceDTO agenceDTO);
    AgenceDTO findById(Long id);
    List<AgenceDTO> findAll();
    AgenceDTO update(Long id, AgenceDTO agenceDTO);
    void deleteById(Long id);

    List<AgenceDTO> findAgencesByContratMontantGreaterThan(BigDecimal montant);
    List<ChiffreAffairesAgenceDTO> getChiffreAffairesParAgence();
}
