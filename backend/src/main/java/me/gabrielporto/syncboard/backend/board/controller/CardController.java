package me.gabrielporto.syncboard.backend.board.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import me.gabrielporto.syncboard.backend.board.dto.CardResponse;
import me.gabrielporto.syncboard.backend.board.dto.CreateCardRequest;
import me.gabrielporto.syncboard.backend.board.dto.MoveCardRequest;
import me.gabrielporto.syncboard.backend.board.dto.ReorderCardsRequest;
import me.gabrielporto.syncboard.backend.board.dto.UpdateCardRequest;
import me.gabrielporto.syncboard.backend.board.service.CardService;

@RestController
@RequestMapping("/api/projects/{projectId}")
@RequiredArgsConstructor
public class CardController {

    private final CardService cardService;

    @PostMapping("/columns/{columnId}/cards")
    public ResponseEntity<CardResponse> create(
            @PathVariable UUID projectId,
            @PathVariable UUID columnId,
            @Valid @RequestBody CreateCardRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(cardService.create(projectId, columnId, request));
    }

    @GetMapping("/cards")
    public ResponseEntity<List<CardResponse>> listByProject(@PathVariable UUID projectId) {
        return ResponseEntity.ok(cardService.listByProject(projectId));
    }

    @GetMapping("/columns/{columnId}/cards")
    public ResponseEntity<List<CardResponse>> listByColumn(@PathVariable UUID projectId, @PathVariable UUID columnId) {
        return ResponseEntity.ok(cardService.listByColumn(projectId, columnId));
    }

    @PutMapping("/cards/{cardId}")
    public ResponseEntity<CardResponse> update(
            @PathVariable UUID projectId,
            @PathVariable UUID cardId,
            @Valid @RequestBody UpdateCardRequest request) {
        return ResponseEntity.ok(cardService.update(projectId, cardId, request));
    }

    @PatchMapping("/cards/{cardId}/move")
    public ResponseEntity<CardResponse> move(
            @PathVariable UUID projectId,
            @PathVariable UUID cardId,
            @Valid @RequestBody MoveCardRequest request) {
        return ResponseEntity.ok(cardService.move(projectId, cardId, request));
    }

    @PatchMapping("/columns/{columnId}/cards/reorder")
    public ResponseEntity<List<CardResponse>> reorder(
            @PathVariable UUID projectId,
            @PathVariable UUID columnId,
            @Valid @RequestBody ReorderCardsRequest request) {
        return ResponseEntity.ok(cardService.reorder(projectId, columnId, request));
    }

    @DeleteMapping("/cards/{cardId}")
    public ResponseEntity<Void> delete(@PathVariable UUID projectId, @PathVariable UUID cardId) {
        cardService.delete(projectId, cardId);

        return ResponseEntity.noContent().build();
    }
}
