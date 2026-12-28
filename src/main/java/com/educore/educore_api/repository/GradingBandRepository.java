
package com.educore.educore_api.repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.educore.educore_api.entity.GradingBand;

public interface GradingBandRepository
        extends JpaRepository<GradingBand, Long> {

    List<GradingBand> findAllBySchool_IdOrderByMinimumPercentageDesc(
            Long schoolId);

    Optional<GradingBand> findByIdAndSchool_Id(
            Long id, Long schoolId);

    boolean existsBySchool_IdAndGradeIgnoreCase(
            Long schoolId, String grade);

    boolean existsBySchool_IdAndGradeIgnoreCaseAndIdNot(
            Long schoolId, String grade, Long id);

    boolean existsBySchool_IdAndMinimumPercentageLessThanEqualAndMaximumPercentageGreaterThanEqual(
            Long schoolId, BigDecimal maximum, BigDecimal minimum);

    boolean existsBySchool_IdAndMinimumPercentageLessThanEqualAndMaximumPercentageGreaterThanEqualAndIdNot(
            Long schoolId, BigDecimal maximum, BigDecimal minimum, Long id);

    Optional<GradingBand>
    findFirstBySchool_IdAndMinimumPercentageLessThanEqualAndMaximumPercentageGreaterThanEqual(
            Long schoolId, BigDecimal percentage, BigDecimal percentage2);
}
