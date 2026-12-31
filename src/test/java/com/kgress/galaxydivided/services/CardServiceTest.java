package com.kgress.galaxydivided.services;

import com.kgress.galaxydivided.models.enums.CardSet;
import com.kgress.galaxydivided.models.enums.CardType;
import com.kgress.galaxydivided.models.enums.FactionType;
import com.kgress.galaxydivided.models.persistence.Card;
import com.kgress.galaxydivided.repositories.CardRepository;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CardServiceTest {

    @Mock
    private CardRepository cardRepository;

    private CardService service;

    @SuppressWarnings("unchecked")
    private static ArgumentCaptor<Specification<Card>> specCaptor() {
        return ArgumentCaptor.forClass(Specification.class);
    }

    @SuppressWarnings("unchecked")
    private static Root<Card> rootMock() {
        return mock(Root.class);
    }

    @SuppressWarnings("unchecked")
    private static <T> Path<T> pathMock() {
        return mock(Path.class);
    }

    @BeforeEach
    void setUp() {
        service = new CardService(cardRepository);
    }

    @Test
    void findCards_delegatesWithAllFiltersPresent_andBuildsEqualPredicates() {
        Pageable pageable = PageRequest.of(0, 20);
        Page<Card> expectedPage = new PageImpl<>(List.of(), pageable, 0);

        ArgumentCaptor<Specification<Card>> specCaptor = specCaptor();
        when(cardRepository.findAll(any(Specification.class), eq(pageable))).thenReturn(expectedPage);

        Page<Card> result = service.findCards(
                CardSet.CORE_SET,
                CardType.UNIT,
                FactionType.REBEL,
                pageable
        );

        assertThat(result).isSameAs(expectedPage);
        verify(cardRepository).findAll(specCaptor.capture(), eq(pageable));
        verifyNoMoreInteractions(cardRepository);

        Specification<Card> spec = specCaptor.getValue();
        Root<Card> root = rootMock();
        CriteriaQuery<?> query = mock(CriteriaQuery.class);
        CriteriaBuilder cb = mock(CriteriaBuilder.class);

        Path<Object> cardSetPath = pathMock();
        Path<Object> cardTypePath = pathMock();
        Path<Object> factionTypePath = pathMock();
        when(root.get("cardSet")).thenReturn(cardSetPath);
        when(root.get("cardType")).thenReturn(cardTypePath);
        when(root.get("factionType")).thenReturn(factionTypePath);

        Predicate cardSetEq = mock(Predicate.class);
        Predicate cardTypeEq = mock(Predicate.class);
        Predicate factionEq = mock(Predicate.class);
        Predicate combined1 = mock(Predicate.class);
        Predicate combined2 = mock(Predicate.class);
        Predicate combined3 = mock(Predicate.class);

        when(cb.equal(cardSetPath, CardSet.CORE_SET)).thenReturn(cardSetEq);
        when(cb.equal(cardTypePath, CardType.UNIT)).thenReturn(cardTypeEq);
        when(cb.equal(factionTypePath, FactionType.REBEL)).thenReturn(factionEq);
        lenient().when(cb.and(cardSetEq, cardTypeEq)).thenReturn(combined1);
        lenient().when(cb.and(combined1, factionEq)).thenReturn(combined2);
        lenient().when(cb.and(any(), any())).thenReturn(combined3);

        Predicate predicate = spec.toPredicate(root, query, cb);

        assertThat(predicate).isNotNull();
        verify(cb, never()).conjunction();
        verify(root).get("cardSet");
        verify(root).get("cardType");
        verify(root).get("factionType");
        verify(cb).equal(cardSetPath, CardSet.CORE_SET);
        verify(cb).equal(cardTypePath, CardType.UNIT);
        verify(cb).equal(factionTypePath, FactionType.REBEL);
    }

    @Test
    void findCards_usesConjunctions_whenAllFiltersAreNull() {
        Pageable pageable = PageRequest.of(1, 10);
        Page<Card> expectedPage = Page.empty(pageable);

        ArgumentCaptor<Specification<Card>> specCaptor = specCaptor();
        when(cardRepository.findAll(any(Specification.class), eq(pageable))).thenReturn(expectedPage);

        Page<Card> result = service.findCards(null, null, null, pageable);

        assertThat(result).isSameAs(expectedPage);
        verify(cardRepository).findAll(specCaptor.capture(), eq(pageable));

        Specification<Card> spec = specCaptor.getValue();
        Root<Card> root = rootMock();
        CriteriaQuery<?> query = mock(CriteriaQuery.class);
        CriteriaBuilder cb = mock(CriteriaBuilder.class);

        Predicate conjunction = mock(Predicate.class);
        Predicate and1 = mock(Predicate.class);
        Predicate and2 = mock(Predicate.class);
        Predicate and3 = mock(Predicate.class);

        when(cb.conjunction()).thenReturn(conjunction);
        lenient().when(cb.and(conjunction, conjunction)).thenReturn(and1);
        lenient().when(cb.and(and1, conjunction)).thenReturn(and2);
        lenient().when(cb.and(and2, conjunction)).thenReturn(and3);

        Predicate predicate = spec.toPredicate(root, query, cb);

        assertThat(predicate).isNotNull();
        verify(cb, times(3)).conjunction();
        verify(root, never()).get(any(String.class));
        verify(cb, never()).equal(any(), any());
    }

    @Test
    void findCards_mixesConjunctionAndEqualPredicate_whenSubsetOfFiltersIsNull() {
        Pageable pageable = Pageable.unpaged();
        Page<Card> expectedPage = Page.empty(pageable);

        ArgumentCaptor<Specification<Card>> specCaptor = specCaptor();
        when(cardRepository.findAll(any(Specification.class), eq(pageable))).thenReturn(expectedPage);

        Page<Card> result = service.findCards(null, CardType.BASE, null, pageable);

        assertThat(result).isSameAs(expectedPage);
        verify(cardRepository).findAll(specCaptor.capture(), eq(pageable));

        Specification<Card> spec = specCaptor.getValue();
        Root<Card> root = rootMock();
        CriteriaQuery<?> query = mock(CriteriaQuery.class);
        CriteriaBuilder cb = mock(CriteriaBuilder.class);

        Path<Object> cardTypePath = pathMock();
        when(root.get("cardType")).thenReturn(cardTypePath);

        Predicate conjunction = mock(Predicate.class);
        Predicate cardTypeEq = mock(Predicate.class);
        Predicate and1 = mock(Predicate.class);
        Predicate and2 = mock(Predicate.class);
        Predicate and3 = mock(Predicate.class);

        when(cb.conjunction()).thenReturn(conjunction);
        when(cb.equal(cardTypePath, CardType.BASE)).thenReturn(cardTypeEq);
        lenient().when(cb.and(conjunction, conjunction)).thenReturn(and1);
        lenient().when(cb.and(and1, cardTypeEq)).thenReturn(and2);
        lenient().when(cb.and(and2, conjunction)).thenReturn(and3);

        Predicate predicate = spec.toPredicate(root, query, cb);

        assertThat(predicate).isNotNull();
        verify(cb, times(2)).conjunction();
        verify(root).get("cardType");
        verify(root, never()).get("cardSet");
        verify(root, never()).get("factionType");
    }
}
