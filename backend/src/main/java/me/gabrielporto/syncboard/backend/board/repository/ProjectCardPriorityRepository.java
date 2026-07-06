package me.gabrielporto.syncboard.backend.board.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import me.gabrielporto.syncboard.backend.board.domain.ProjectCardPriority;

public interface ProjectCardPriorityRepository extends JpaRepository<ProjectCardPriority, UUID> {

    List<ProjectCardPriority> findByProjectIdAndActiveTrueOrderByPositionAsc(UUID projectId);

    List<ProjectCardPriority> findByProjectIdOrderByPositionAsc(UUID projectId);

    Optional<ProjectCardPriority> findByIdAndProjectId(UUID id, UUID projectId);

    Optional<ProjectCardPriority> findByProjectIdAndDefaultPriorityTrueAndActiveTrue(UUID projectId);

    boolean existsByProjectIdAndNameIgnoreCaseAndActiveTrue(UUID projectId, String name);

    boolean existsByProjectIdAndNameIgnoreCaseAndActiveTrueAndIdNot(UUID projectId, String name, UUID id);

    Optional<ProjectCardPriority> findTopByProjectIdOrderByPositionDesc(UUID projectId);

    long countByProjectIdAndActiveTrue(UUID projectId);
}
