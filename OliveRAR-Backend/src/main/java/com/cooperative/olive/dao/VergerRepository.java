package com.cooperative.olive.dao;

import com.cooperative.olive.entity.Verger;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface VergerRepository extends MongoRepository<Verger, String> {
    List<Verger> findByAgriculteurId(String agriculteurId);
    Page<Verger> findByAgriculteurId(String agriculteurId, Pageable pageable);
    List<Verger> findByStatut(String statut);

    // Duplicate geo-localisation checks cad à vérifier s’il existe déjà un verger avec :la même localisation, ou les mêmes coordonnées GPS.
    boolean existsByLocalisationIgnoreCase(String localisation);
    boolean existsByLocalisationIgnoreCaseAndIdNot(String localisation, String id);/**Existe-t-il un autre verger avec localisation = Sfax et id différent de 1 ? */
    boolean existsByLatitudeAndLongitude(double latitude, double longitude);
    boolean existsByLatitudeAndLongitudeAndIdNot(double latitude, double longitude, String id);/**Existe-t-il un autre verger avec les mêmes coordonnées GPS et un id différent ? */
}
