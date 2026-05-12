package com.brousse.service;

import com.brousse.model.Billet;
import com.brousse.model.Place;
import com.brousse.model.Voyage;
import com.brousse.repository.BilletRepository;
import com.brousse.repository.PlaceRepository;
import com.brousse.repository.VoyageRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class PlaceService {

    @Autowired
    private PlaceRepository placeRepository;

    @Autowired
    private BilletRepository billetRepository;

    @Autowired
    private VoyageRepository voyageRepository;

    @Transactional(readOnly = true)
    public boolean isPlaceDisponible(Integer idPlace, Integer idVoyage) {
        if (idPlace == null || idVoyage == null) return false;

        Billet billet = billetRepository
                .findFirstByVoyage_IdAndPlace_Id(idVoyage, idPlace)
                .orElse(null);
                
        if (billet == null) return false;

        String statut = billet.getStatut();
        return statut != null && statut.equalsIgnoreCase("disponible");
    }

    @Transactional(readOnly = true)
    public List<Place> findAll() {
        return placeRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Optional<Place> findById(Integer id) {
        return placeRepository.findById(id);
    }

    @Transactional(readOnly = true)
    public List<Place> getPlacesDisponiblesPourVoyage(Integer idVoyage) {

        Voyage voyage = voyageRepository.findById(idVoyage)
                .orElseThrow(() -> new IllegalArgumentException("Voyage introuvable."));

        Integer idVehicule = voyage.getVehicule().getId();

        List<Place> placesVehicule = placeRepository.findByVehicule_IdOrderByNumeroAsc(idVehicule);

        return placesVehicule.stream()
                .filter(p -> isPlaceDisponible(p.getId(), idVoyage))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Place> getPlacesByVehicule(Integer idVehicule) {
        return placeRepository.findByVehicule_IdOrderByNumeroAsc(idVehicule);
    }
}