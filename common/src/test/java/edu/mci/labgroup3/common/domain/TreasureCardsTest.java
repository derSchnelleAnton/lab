package edu.mci.labgroup3.common.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TreasureCardsTest {

    // The ids are not ascending, so sorting the cards would be noticed.
    private static final Treasure FIRST = new Treasure(9, "First");
    private static final Treasure SECOND = new Treasure(2, "Second");
    private static final Treasure THIRD = new Treasure(17, "Third");

    @Test
    @DisplayName("FA-10: The cards keep their order and the first card is the current one")
    void cardsKeepOrder() {
        TreasureCards cards = TreasureCards.of(List.of(FIRST, SECOND, THIRD));

        assertEquals(List.of(FIRST, SECOND, THIRD), cards.asList());
        assertEquals(Optional.of(FIRST), cards.current());
    }

    @Test
    @DisplayName("FA-10: The remaining count includes the current card")
    void remainingCountIncludesCurrentCard() {
        assertEquals(1, TreasureCards.of(List.of(FIRST)).remainingCount());
        assertEquals(3, TreasureCards.of(List.of(FIRST, SECOND, THIRD)).remainingCount());
    }

    @Test
    @DisplayName("FA-10: Empty cards are allowed and have no current card")
    void emptyCardsHaveNoCurrentCard() {
        assertNoCardsLeft(TreasureCards.of(List.of()));
    }

    @Test
    @DisplayName("FA-10: withoutCurrent removes one card at a time until none is left")
    void withoutCurrentRemovesCardsStepByStep() {
        TreasureCards three = TreasureCards.of(List.of(FIRST, SECOND, THIRD));

        TreasureCards two = three.withoutCurrent();
        assertEquals(List.of(SECOND, THIRD), two.asList());
        assertEquals(Optional.of(SECOND), two.current());
        assertEquals(2, two.remainingCount());

        TreasureCards one = two.withoutCurrent();
        assertEquals(List.of(THIRD), one.asList());
        assertEquals(Optional.of(THIRD), one.current());
        assertEquals(1, one.remainingCount());

        assertNoCardsLeft(one.withoutCurrent());
    }

    @Test
    @DisplayName("FA-10: withoutCurrent leaves the original cards unchanged")
    void withoutCurrentLeavesOriginalUnchanged() {
        TreasureCards original = TreasureCards.of(List.of(FIRST, SECOND));

        original.withoutCurrent();

        assertEquals(List.of(FIRST, SECOND), original.asList());
        assertEquals(Optional.of(FIRST), original.current());
        assertEquals(2, original.remainingCount());
    }

    @Test
    @DisplayName("FA-10: withoutCurrent on empty cards is rejected")
    void withoutCurrentOnEmptyCardsIsRejected() {
        TreasureCards empty = TreasureCards.of(List.of());

        assertThrows(IllegalStateException.class, empty::withoutCurrent);
    }

    @Test
    @DisplayName("FA-10: A null list is rejected")
    void nullListIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> TreasureCards.of(null));
    }

    @Test
    @DisplayName("FA-10: A null card is rejected")
    void nullCardIsRejected() {
        List<Treasure> withNull = Arrays.asList(FIRST, null, SECOND);

        assertThrows(IllegalArgumentException.class, () -> TreasureCards.of(withNull));
    }

    @Test
    @DisplayName("FA-10: Two cards with the same treasure are rejected")
    void duplicateTreasureIsRejected() {
        List<Treasure> duplicates = List.of(FIRST, SECOND, FIRST);

        assertThrows(IllegalArgumentException.class, () -> TreasureCards.of(duplicates));
    }

    @Test
    @DisplayName("FA-10: Two cards with the same id are rejected even if the names differ")
    void duplicateIdWithDifferentNameIsRejected() {
        List<Treasure> duplicates = List.of(FIRST, new Treasure(FIRST.id(), "Other name"));

        assertThrows(IllegalArgumentException.class, () -> TreasureCards.of(duplicates));
    }

    @Test
    @DisplayName("FA-10: Changing the passed list later does not change the cards")
    void laterChangesOfPassedListDoNotChangeCards() {
        List<Treasure> passed = new ArrayList<>(List.of(FIRST, SECOND));
        TreasureCards cards = TreasureCards.of(passed);

        passed.set(0, THIRD);
        passed.remove(SECOND);

        assertEquals(List.of(FIRST, SECOND), cards.asList());
        assertEquals(Optional.of(FIRST), cards.current());
        assertEquals(2, cards.remainingCount());
    }

    @Test
    @DisplayName("FA-10: The list of cards cannot be modified, not even after removing a card")
    void cardListIsUnmodifiable() {
        TreasureCards cards = TreasureCards.of(new ArrayList<>(List.of(FIRST, SECOND)));

        assertUnmodifiable(cards.asList());
        assertUnmodifiable(cards.withoutCurrent().asList());
    }

    // ----------------------------------------------------------------- helpers

    private static void assertNoCardsLeft(TreasureCards cards) {
        assertEquals(List.of(), cards.asList());
        assertEquals(Optional.empty(), cards.current());
        assertEquals(0, cards.remainingCount());
    }

    private static void assertUnmodifiable(List<Treasure> cards) {
        assertThrows(UnsupportedOperationException.class, () -> cards.set(0, THIRD));
        assertThrows(UnsupportedOperationException.class, () -> cards.add(THIRD));
        assertThrows(UnsupportedOperationException.class, () -> cards.remove(0));
    }
}
