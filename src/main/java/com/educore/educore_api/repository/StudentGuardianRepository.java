package com.educore.educore_api.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.data.jpa.repository.JpaRepository;

import com.educore.educore_api.entity.StudentGuardian;

public interface StudentGuardianRepository
                extends JpaRepository<StudentGuardian, Long> {

        List<StudentGuardian> findAllByStudent_IdAndSchool_IdOrderByCreatedAtAsc(
                        Long studentId, Long schoolId);

        Page<StudentGuardian> findAllByStudent_IdAndSchool_Id(
                        Long studentId, Long schoolId, Pageable pageable);

        Optional<StudentGuardian> findByIdAndStudent_IdAndSchool_Id(
                        Long id, Long studentId, Long schoolId);

        List<StudentGuardian> findAllByParentMembership_IdAndSchool_IdAndCanAccessPortalTrue(
                        Long parentMembershipId, Long schoolId);

        Page<StudentGuardian> findAllByParentMembership_IdAndSchool_IdAndCanAccessPortalTrue(
                        Long parentMembershipId, Long schoolId, Pageable pageable);

        Optional<StudentGuardian> findByParentMembership_User_IdAndStudent_IdAndSchool_IdAndCanAccessPortalTrue(
                        Long userId, Long studentId, Long schoolId);

        boolean existsByStudent_IdAndParentMembership_Id(
                        Long studentId, Long parentMembershipId);

        List<StudentGuardian> findAllByParentMembership_User_IdAndSchool_IdAndCanAccessPortalTrue(
                        Long userId, Long schoolId);
}
