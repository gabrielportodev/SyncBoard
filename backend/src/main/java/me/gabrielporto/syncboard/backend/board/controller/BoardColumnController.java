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
import me.gabrielporto.syncboard.backend.board.dto.BoardColumnResponse;
import me.gabrielporto.syncboard.backend.board.dto.CreateBoardColumnRequest;
import me.gabrielporto.syncboard.backend.board.dto.ReorderBoardColumnsRequest;
import me.gabrielporto.syncboard.backend.board.dto.UpdateBoardColumnRequest;
import me.gabrielporto.syncboard.backend.board.service.BoardColumnService;

@RestController
@RequestMapping("/api/projects/{projectId}/columns")
@RequiredArgsConstructor
public class BoardColumnController {

    private final BoardColumnService boardColumnService;

    @PostMapping
    public ResponseEntity<BoardColumnResponse> create(@PathVariable UUID projectId, @Valid @RequestBody CreateBoardColumnRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(boardColumnService.create(projectId, request));
    }

    @GetMapping
    public ResponseEntity<List<BoardColumnResponse>> listByProject(@PathVariable UUID projectId) {
        return ResponseEntity.ok(boardColumnService.listByProject(projectId));
    }

    @PutMapping("/{columnId}")
    public ResponseEntity<BoardColumnResponse> update(
            @PathVariable UUID projectId,
            @PathVariable UUID columnId,
            @Valid @RequestBody UpdateBoardColumnRequest request) {
        return ResponseEntity.ok(boardColumnService.update(projectId, columnId, request));
    }

    @PatchMapping("/reorder")
    public ResponseEntity<List<BoardColumnResponse>> reorder(@PathVariable UUID projectId, @Valid @RequestBody ReorderBoardColumnsRequest request) {
        return ResponseEntity.ok(boardColumnService.reorder(projectId, request));
    }

    @DeleteMapping("/{columnId}")
    public ResponseEntity<Void> delete(@PathVariable UUID projectId, @PathVariable UUID columnId) {
        boardColumnService.delete(projectId, columnId);

        return ResponseEntity.noContent().build();
    }
}
