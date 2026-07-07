package me.gabrielporto.syncboard.backend.board.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import me.gabrielporto.syncboard.backend.board.domain.BoardColumn;

public interface BoardColumnRepository extends JpaRepository<BoardColumn, UUID> {

    List<BoardColumn> findByProjectIdOrderByPositionAsc(UUID projectId);

    Optional<BoardColumn> findByIdAndProjectId(UUID id, UUID projectId);

    Optional<BoardColumn> findTopByProjectIdOrderByPositionDesc(UUID projectId);

    boolean existsByProjectIdAndNameIgnoreCase(UUID projectId, String name);

    boolean existsByProjectIdAndNameIgnoreCaseAndIdNot(UUID projectId, String name, UUID id);

    @Modifying
    @Query("delete from BoardColumn column where column.project.id = :projectId")
    void deleteByProjectId(UUID projectId);
}
