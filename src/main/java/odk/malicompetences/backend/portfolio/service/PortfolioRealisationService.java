package odk.malicompetences.backend.portfolio.service;

import odk.malicompetences.backend.permission.entity.CodePermission;

import odk.malicompetences.backend.portfolio.entity.PortfolioRealisation;
import odk.malicompetences.backend.portfolio.mapper.PortfolioRealisationMapper;
import odk.malicompetences.backend.portfolio.repository.PortfolioRealisationRepository;
import odk.malicompetences.backend.portfolio.dto.PortfolioRealisationRequest;
import odk.malicompetences.backend.portfolio.dto.PortfolioRealisationResponse;

import odk.malicompetences.backend.common.security.Acces;

import odk.malicompetences.backend.citoyen.entity.Citoyen;
import odk.malicompetences.backend.citoyen.repository.CitoyenRepository;
import odk.malicompetences.backend.common.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
public class PortfolioRealisationService {

    private final PortfolioRealisationRepository portfolioRepository;
    private final CitoyenRepository citoyenRepository;
    private final PortfolioRealisationMapper portfolioMapper;

    public PortfolioRealisationService(
            PortfolioRealisationRepository portfolioRepository,
            CitoyenRepository citoyenRepository,
            PortfolioRealisationMapper portfolioMapper
    ) {
        this.portfolioRepository = portfolioRepository;
        this.citoyenRepository = citoyenRepository;
        this.portfolioMapper = portfolioMapper;
    }

    public PortfolioRealisationResponse creerPortfolio(PortfolioRealisationRequest request) {
        Acces.exigerProprietaire(request.citoyenId(), CodePermission.PROFILE_MANAGE_OWN);
        Citoyen citoyen = citoyenRepository.findById(request.citoyenId())
                .orElseThrow(() -> new odk.malicompetences.backend.common.exception.ResourceNotFoundException("Citoyen non trouvé"));

        PortfolioRealisation portfolio = portfolioMapper.toEntity(request, citoyen);
        return portfolioMapper.toResponse(portfolioRepository.save(portfolio));
    }

    @Transactional(readOnly = true)
    public PortfolioRealisationResponse trouverParId(UUID id) {
        PortfolioRealisation portfolio = portfolioRepository.findById(id)
                .orElseThrow(() -> new odk.malicompetences.backend.common.exception.ResourceNotFoundException("Réalisation du portfolio non trouvée"));
        Acces.exigerProprietaire(portfolio.getCitoyen().getId(), CodePermission.PROFILE_MANAGE_OWN);
        return portfolioMapper.toResponse(portfolio);
    }

    @Transactional(readOnly = true)
    public List<PortfolioRealisationResponse> listerParCitoyen(UUID citoyenId) {
        Acces.exigerProprietaire(citoyenId, CodePermission.PROFILE_MANAGE_OWN);
        return portfolioRepository.findByCitoyenId(citoyenId).stream()
                .map(portfolioMapper::toResponse)
                .collect(Collectors.toList());
    }

    public PortfolioRealisationResponse modifierPortfolio(UUID id, PortfolioRealisationRequest request) {
        PortfolioRealisation portfolio = portfolioRepository.findById(id)
                .orElseThrow(() -> new odk.malicompetences.backend.common.exception.ResourceNotFoundException("Réalisation du portfolio non trouvée"));
        Acces.exigerProprietaire(portfolio.getCitoyen().getId(), CodePermission.PROFILE_MANAGE_OWN);

        portfolioMapper.updateEntity(request, portfolio);
        return portfolioMapper.toResponse(portfolioRepository.save(portfolio));
    }

    public void supprimerPortfolio(UUID id) {
        PortfolioRealisation portfolio = portfolioRepository.findById(id)
                .orElseThrow(() -> new odk.malicompetences.backend.common.exception.ResourceNotFoundException("Réalisation du portfolio non trouvée"));
        Acces.exigerProprietaire(portfolio.getCitoyen().getId(), CodePermission.PROFILE_MANAGE_OWN);
        portfolioRepository.delete(portfolio);
    }

    public PortfolioRealisationResponse getById(UUID id) {
        PortfolioRealisation realisation =
                portfolioRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Réalisation introuvable"));

        Acces.exigerProprietaire(realisation.getCitoyen().getId(), CodePermission.PROFILE_MANAGE_OWN);
        return portfolioMapper.toResponse(realisation);
    }

    public PortfolioRealisationResponse modifier(
            UUID id,
            PortfolioRealisationRequest request) {

        PortfolioRealisation realisation =
                portfolioRepository.findById(id)
                        .orElseThrow(() -> new ResourceNotFoundException("Réalisation introuvable"));
        Acces.exigerProprietaire(realisation.getCitoyen().getId(), CodePermission.PROFILE_MANAGE_OWN);

        realisation.setTitre(request.titre());
        realisation.setDescription(request.description());
        realisation.setDateRealisation(request.dateRealisation());
        realisation.setLienUrl(request.lienUrl());

        return portfolioMapper.toResponse(
                portfolioRepository.save(realisation)
        );
    }

    public void supprimer(UUID id) {
        PortfolioRealisation realisation =
                 portfolioRepository.findById(id)
                        .orElseThrow(() -> new ResourceNotFoundException("Réalisation introuvable"));
        Acces.exigerProprietaire(realisation.getCitoyen().getId(), CodePermission.PROFILE_MANAGE_OWN);

        portfolioRepository.delete(realisation);
    }



}