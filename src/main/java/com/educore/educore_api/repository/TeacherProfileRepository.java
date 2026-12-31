package com.educore.educore_api.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.educore.educore_api.entity.TeacherProfile;

public interface TeacherProfileRepository
        extends JpaRepository<TeacherProfile, Long> {

    List<TeacherProfile> findAllByMembership_School_Id(Long schoolId);

    Page<TeacherProfile> findAllByMembership_School_Id(
            Long schoolId, Pageable pageable);

    Optional<TeacherProfile> findByIdAndMembership_School_Id(
            Long id,
            Long schoolId);

    boolean existsByMembership_Id(Long membershipId);
}