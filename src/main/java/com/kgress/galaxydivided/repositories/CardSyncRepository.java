package com.kgress.galaxydivided.repositories;

import com.kgress.galaxydivided.models.data.CardData;

import java.util.List;
import java.util.function.Function;

public interface CardSyncRepository {

    int findSetDataVersion(String cardSetName);

    void upsertSetDataVersion(String cardSetName, int version);

    void upsertCards(List<CardData> cards, Function<CardData, String> imageSourceResolver);
}
