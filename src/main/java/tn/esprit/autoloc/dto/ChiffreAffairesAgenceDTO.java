package tn.esprit.autoloc.dto;

import lombok.*;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@Builder
public class ChiffreAffairesAgenceDTO {

    private Long idAgence;
    private String nomAgence;
    private String ville;
    private BigDecimal chiffreAffaires;

    public ChiffreAffairesAgenceDTO(Long idAgence, String nomAgence, String ville, BigDecimal chiffreAffaires) {
        this.idAgence = idAgence;
        this.nomAgence = nomAgence;
        this.ville = ville;
        this.chiffreAffaires = chiffreAffaires != null ? chiffreAffaires : BigDecimal.ZERO;
    }
}
