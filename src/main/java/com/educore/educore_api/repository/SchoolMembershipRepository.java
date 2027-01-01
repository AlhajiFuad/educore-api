package com.educore.educore_api.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.Optional;
import com.educore.educore_api.enums.MembershipStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.educore.educore_api.entity.SchoolMembership;
import com.educore.educore_api.enums.MembershipStatus;

import jakarta.persistence.LockModeType;

public interface SchoolMembershipRepository
    extends JpaRepository<SchoolMembership, Long> {

  Optional<SchoolMembership> findByUser_IdAndSchool_Id(
      Long userId,
      Long schoolId);

  List<SchoolMembership> findAllByUser_Id(Long userId);

  List<SchoolMembership> findAllBySchool_Id(Long schoolId);

  Page<SchoolMembership> findAllBySchool_Id(Long schoolId, Pageable pageable);

  List<SchoolMembership> findAllBySchool_IdAndStatusAndRoleIn(
      Long schoolId,
      MembershipStatus status,
      List<com.educore.educore_api.enums.SchoolRole> roles);


  boolean existsByUser_IdAndSchool_Id(Long userId, Long schoolId);

  Optional<SchoolMembership> findByIdAndSchool_Id(
      Long membershipId,
      Long schoolId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("""
          SELECT membership
          FROM SchoolMembership membership
          WHERE membership.id = :membershipId
            AND membership.school.id = :schoolId
      """)
  Optional<SchoolMembership> findByIdAndSchoolIdForUpdate(
      @Param("membershipId") Long membershipId,
      @Param("schoolId") Long schoolId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("""
          SELECT membership
          FROM SchoolMembership membership
          WHERE membership.school.id = :schoolId
          ORDER BY membership.id
      """)
  List<SchoolMembership> findAllBySchoolIdForUpdate(
      @Param("schoolId") Long schoolId);

  List<SchoolMembership> findAllByUser_IdAndStatusOrderByCreatedAtDesc(
      Long userId,
      MembershipStatus status);

  Page<SchoolMembership> findAllByUser_IdAndStatus(
      Long userId,
      MembershipStatus status,
      Pageable pageable);
}