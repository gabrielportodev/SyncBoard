package me.gabrielporto.syncboard.backend.board.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import me.gabrielporto.syncboard.backend.board.domain.ProjectCardCategory;

public interface ProjectCardCategoryRepository extends JpaRepository<ProjectCardCategory, UUID> {

    List<ProjectCardCategory> findByProjectIdAndActiveTrueOrderByPositionAsc(UUID projectId);

    List<ProjectCardCategory> findByProjectIdOrderByPositionAsc(UUID projectId);

    Optional<ProjectCardCategory> findByIdAndProjectId(UUID id, UUID projectId);

    boolean existsByProjectIdAndNameIgnoreCaseAndActiveTrue(UUID projectId, String name);

    boolean existsByProjectIdAndNameIgnoreCaseAndActiveTrueAndIdNot(UUID projectId, String name, UUID id);

    Optional<ProjectCardCategory> findTopByProjectIdOrderByPositionDesc(UUID projectId);

    @Modifying
    @Query("delete from ProjectCardCategory category where category.project.id = :projectId")
    void deleteByProjectId(UUID projectId);
}
