package com.svlogics.course.repository;

import com.svlogics.course.domain.Section;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.UUID;

@Repository
public interface SectionRepository extends JpaRepository<Section, UUID> {}
