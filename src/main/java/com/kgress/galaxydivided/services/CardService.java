package com.kgress.galaxydivided.services;

import com.kgress.galaxydivided.models.enums.CardSet;
import com.kgress.galaxydivided.models.enums.CardType;
import com.kgress.galaxydivided.models.enums.FactionType;
import com.kgress.galaxydivided.models.persistence.Card;
import com.kgress.galaxydivided.repositories.CardRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

@Service
public class CardService {

    private static final String CARD_SET_ATTR = "cardSet";
    private static final String CARD_TYPE_ATTR = "cardType";
    private static final String FACTION_TYPE_ATTR = "factionType";

    private final CardRepository cardRepository;

    public CardService(CardRepository cardRepository) {
        this.cardRepository = cardRepository;
    }

    public Page<Card> findCards(CardSet cardSet, CardType cardType, FactionType factionType, Pageable pageable) {
        final Specification<Card> spec = Specification.<Card>unrestricted()
                .and(equalsIfPresent(CARD_SET_ATTR, cardSet))
                .and(equalsIfPresent(CARD_TYPE_ATTR, cardType))
                .and(equalsIfPresent(FACTION_TYPE_ATTR, factionType));

        return cardRepository.findAll(spec, pageable);
    }

    private static <T> Specification<Card> equalsIfPresent(String attribute, T value) {
        if (value == null) {
            return (_, _, cb) -> cb.conjunction();
        }
        return (root, _, cb) -> cb.equal(root.get(attribute), value);
    }
}
