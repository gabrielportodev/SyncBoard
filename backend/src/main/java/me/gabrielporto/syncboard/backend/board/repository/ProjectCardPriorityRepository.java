package me.gabrielporto.syncboard.backend.board.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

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

    @Modifying
    @Query("delete from ProjectCardPriority priority where priority.project.id = :projectId")
    void deleteByProjectId(UUID projectId);
}
