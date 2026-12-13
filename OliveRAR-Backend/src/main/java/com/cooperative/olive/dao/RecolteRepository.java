package com.cooperative.olive.dao;

import com.cooperative.olive.entity.Recolte;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RecolteRepository extends MongoRepository<Recolte, String> {
    Optional<Recolte> findByCollecteId(String collecteId);
    Optional<Recolte> findByChefIdAndCollecteId(String chefId, String collecteId);
}
