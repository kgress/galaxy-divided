package com.kgress.galaxydivided.repositories;

import com.kgress.galaxydivided.models.persistence.Card;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CardRepository extends PagingAndSortingRepository<Card, Long>, JpaSpecificationExecutor<Card>, CardSyncRepository {
}
