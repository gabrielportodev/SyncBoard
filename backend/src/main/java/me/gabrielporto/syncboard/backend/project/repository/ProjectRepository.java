package me.gabrielporto.syncboard.backend.project.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import me.gabrielporto.syncboard.backend.project.domain.Project;

public interface ProjectRepository extends JpaRepository<Project, UUID> {

    @Modifying
    @Query("delete from Project project where project.id = :projectId")
    void deleteByIdInBulk(UUID projectId);
}
