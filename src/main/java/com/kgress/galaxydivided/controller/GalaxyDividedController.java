package com.kgress.galaxydivided.controller;

import com.kgress.galaxydivided.models.enums.CardSet;
import com.kgress.galaxydivided.models.enums.CardType;
import com.kgress.galaxydivided.models.enums.FactionType;
import com.kgress.galaxydivided.models.persistence.Card;
import com.kgress.galaxydivided.resolvers.CardImageUrlResolver;
import com.kgress.galaxydivided.services.CardService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class GalaxyDividedController {

    private final CardService cardService;
    private final CardImageUrlResolver cardAssetUrlResolver;

    public GalaxyDividedController(CardService cardService, CardImageUrlResolver cardAssetUrlResolver) {
        this.cardService = cardService;
        this.cardAssetUrlResolver = cardAssetUrlResolver;
    }

    @GetMapping
    public String getLandingView() {
        return "landingView";
    }

    // TODO stub, to be made later
    @GetMapping("/createGame")
    public String getCreateGameView() {
        return "createGameView";
    }

    // TODO stub, to be made later
    @GetMapping("/joinGame")
    public String getJoinGameView() {
        return "joinGameView";
    }

    // TODO stub, to be made later
    @GetMapping("/playerSettings")
    public String getPlayerSettingsView() {
        return "playerSettingsView";
    }

    @GetMapping("/cards")
    public String getCardsView(
            @RequestParam(required = false) CardSet cardSet,
            @RequestParam(required = false) CardType cardType,
            @RequestParam(required = false) FactionType factionType,
            @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.ASC) Pageable pageable,
            Model model) {

        Page<Card> cardPage = cardService.findCards(cardSet, cardType, factionType, pageable);

        model.addAttribute("cardPage", cardPage);
        model.addAttribute("selectedCardSet", cardSet);
        model.addAttribute("selectedCardType", cardType);
        model.addAttribute("selectedFactionType", factionType);
        model.addAttribute("cardSets", CardSet.values());
        model.addAttribute("cardTypes", CardType.values());
        model.addAttribute("factionTypes", FactionType.values());
        model.addAttribute("assetsBaseUrl", cardAssetUrlResolver.resolveImageSourceBaseUrl());
        return "cardsView";
    }
}
