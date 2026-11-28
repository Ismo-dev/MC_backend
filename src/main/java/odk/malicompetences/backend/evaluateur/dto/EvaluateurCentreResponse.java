package odk.malicompetences.backend.evaluateur.dto;

import odk.malicompetences.backend.evaluateur.entity.EvaluateurCentre;
import java.time.LocalDateTime;
import java.util.UUID;
public record EvaluateurCentreResponse(UUID id,UUID citoyenId,String nomCitoyen,String prenomCitoyen,UUID centreId,String nomCentre,String specialite,boolean actif,LocalDateTime dateDesignation){
}
