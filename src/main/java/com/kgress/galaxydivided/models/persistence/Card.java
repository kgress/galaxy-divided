package com.kgress.galaxydivided.models.persistence;

import com.kgress.galaxydivided.models.enums.CardSet;
import com.kgress.galaxydivided.models.enums.CardType;
import com.kgress.galaxydivided.models.enums.FactionType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;

import java.util.List;

@Entity
@Getter
@Table(name = "card")
/*
    This is the spring-boot and JPA representation of what a "Card" is in psql
 */
public class Card {

    @Id
    private Long id;
    private String cardName;

    @Enumerated(EnumType.STRING)
    private FactionType factionType;

    @Enumerated(EnumType.STRING)
    private CardType cardType;

    @Enumerated(EnumType.STRING)
    private CardSet cardSet;
    private Boolean starterCard;
    private Boolean uniqueCard;
    private Integer hitPoints;
    private Integer cost;
    private Integer attack;
    private Integer resources;
    private Integer force;
    private List<String> traits;
    private String abilityTitle;
    private String ability;
    private String flavorText;
    private Integer targetValue;
    private String reward;
    private String imageSource;
}
