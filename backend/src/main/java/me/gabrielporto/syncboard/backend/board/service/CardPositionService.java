package me.gabrielporto.syncboard.backend.board.service;

import java.util.HashSet;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import me.gabrielporto.syncboard.backend.board.domain.BoardColumn;
import me.gabrielporto.syncboard.backend.board.domain.Card;
import me.gabrielporto.syncboard.backend.shared.exception.ConflictException;

@Service
public class CardPositionService {

    public void validateCompleteColumnOrder(List<BoardColumn> columns, List<UUID> columnIds) {
        if (columns.size() != columnIds.size() || new HashSet<>(columnIds).size() != columnIds.size()) {
            throw new ConflictException("A lista enviada para reordenação é inválida.");
        }

        var existingIds = columns.stream()
                .map(BoardColumn::getId)
                .collect(HashSet::new, HashSet::add, HashSet::addAll);

        if (!existingIds.containsAll(columnIds)) {
            throw new ConflictException("A lista enviada para reordenação é inválida.");
        }
    }

    public void validateCompleteCardOrder(List<Card> cards, List<UUID> cardIds) {
        if (cards.size() != cardIds.size() || new HashSet<>(cardIds).size() != cardIds.size()) {
            throw new ConflictException("A lista enviada para reordenação é inválida.");
        }

        var existingIds = cards.stream()
                .map(Card::getId)
                .collect(HashSet::new, HashSet::add, HashSet::addAll);

        if (!existingIds.containsAll(cardIds)) {
            throw new ConflictException("A lista enviada para reordenação é inválida.");
        }
    }

    public void reorderColumns(List<BoardColumn> columns, List<UUID> columnIds) {
        for (var index = 0; index < columnIds.size(); index++) {
            var columnId = columnIds.get(index);
            var position = index + 1;

            columns.stream()
                    .filter(column -> column.getId().equals(columnId))
                    .findFirst()
                    .ifPresent(column -> column.setPosition(position));
        }
    }

    public void reorderCards(List<Card> cards, List<UUID> cardIds) {
        for (var index = 0; index < cardIds.size(); index++) {
            var cardId = cardIds.get(index);
            var position = index + 1;

            cards.stream()
                    .filter(card -> card.getId().equals(cardId))
                    .findFirst()
                    .ifPresent(card -> card.setPosition(position));
        }
    }

    public void compactCardPositions(List<Card> cards) {
        for (var index = 0; index < cards.size(); index++) {
            cards.get(index).setPosition(index + 1);
        }
    }

    public void moveCard(Card card, BoardColumn targetColumn, Integer targetPosition, List<Card> sourceCards, List<Card> targetCards) {
        var sameColumn = card.getColumn().getId().equals(targetColumn.getId());
        var maxPosition = sameColumn ? sourceCards.size() : targetCards.size() + 1;

        if (targetPosition < 1 || targetPosition > maxPosition) {
            throw new ConflictException("A posição informada é inválida.");
        }

        if (sameColumn) {
            var orderedCards = sourceCards.stream()
                    .filter(sourceCard -> !sourceCard.getId().equals(card.getId()))
                    .collect(java.util.ArrayList<Card>::new, java.util.ArrayList::add, java.util.ArrayList::addAll);

            orderedCards.add(targetPosition - 1, card);
            compactCardPositions(orderedCards);
            return;
        }

        var sourceWithoutCard = sourceCards.stream()
                .filter(sourceCard -> !sourceCard.getId().equals(card.getId()))
                .collect(java.util.ArrayList<Card>::new, java.util.ArrayList::add, java.util.ArrayList::addAll);

        compactCardPositions(sourceWithoutCard);

        card.setColumn(targetColumn);

        var targetWithCard = targetCards.stream()
                .collect(java.util.ArrayList<Card>::new, java.util.ArrayList::add, java.util.ArrayList::addAll);

        targetWithCard.add(targetPosition - 1, card);
        compactCardPositions(targetWithCard);
    }
}
