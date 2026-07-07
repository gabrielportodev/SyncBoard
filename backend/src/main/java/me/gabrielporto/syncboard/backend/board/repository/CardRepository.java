package me.gabrielporto.syncboard.backend.board.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import me.gabrielporto.syncboard.backend.board.domain.Card;

public interface CardRepository extends JpaRepository<Card, UUID> {

    @Query("""
            select card
            from Card card
            join card.column column
            where card.project.id = :projectId
            order by column.position asc, card.position asc
            """)
    List<Card> findByProjectIdOrdered(UUID projectId);

    List<Card> findByColumnIdOrderByPositionAsc(UUID columnId);

    Optional<Card> findByIdAndProjectId(UUID id, UUID projectId);

    Optional<Card> findTopByColumnIdOrderByPositionDesc(UUID columnId);

    boolean existsByColumnId(UUID columnId);

    @Modifying
    @Query("delete from Card card where card.column.id = :columnId")
    void deleteByColumnId(UUID columnId);

    @Modifying
    @Query("delete from Card card where card.project.id = :projectId")
    void deleteByProjectId(UUID projectId);
}
