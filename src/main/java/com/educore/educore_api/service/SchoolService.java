
package com.educore.educore_api.service;

import java.util.Locale;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.educore.educore_api.entity.School;
import com.educore.educore_api.exception.DuplicateSchoolEmailException;
import com.educore.educore_api.exception.SchoolNotFoundException;
import com.educore.educore_api.repository.SchoolRepository;

@Service
public class SchoolService {

        private final SchoolRepository schoolRepository;

        public SchoolService(SchoolRepository schoolRepository) {
                this.schoolRepository = schoolRepository;
        }

        @Transactional
        public School registerSchool(String name, String email,
                        String phoneNumber, String address, String region, String town) {

                String normalizedEmail = normalizeEmail(email);
                if (schoolRepository.existsByEmailIgnoreCase(normalizedEmail)) {
                        throw new DuplicateSchoolEmailException(
                                        "A school with this email already exists!");
                }

                School school = new School(
                                name, normalizedEmail, phoneNumber, address, region, town);

                School savedSchool = schoolRepository.saveAndFlush(school);

                return schoolRepository.findById(savedSchool.getId())
                                .orElseThrow(() -> new RuntimeException(
                                                "Registered school could not be retrieved"));
        }

        @Transactional(readOnly = true)
        public Page<School> getAllSchools(Pageable pageable) {
                return schoolRepository.findAll(pageable);
        }

        @Transactional(readOnly = true)
        public School getSchoolById(Long id) {
                return schoolRepository.findById(id)
                                .orElseThrow(() -> new SchoolNotFoundException(
                                                "School with ID " + id + " was not found"));
        }

        @Transactional
        public School updateSchool(Long id, String name, String email,
                        String phoneNumber, String address, String region, String town) {

                email = normalizeEmail(email);
                School school = schoolRepository.findById(id)
                                .orElseThrow(() -> new SchoolNotFoundException(
                                                "School with ID " + id + " was not found"));

                if (schoolRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
                        throw new DuplicateSchoolEmailException(
                                        "A school with this email already exists!");
                }

                school.setName(name);
                school.setEmail(email);
                school.setPhoneNumber(phoneNumber);
                school.setAddress(address);
                school.setRegion(region);
                school.setTown(town);

                return schoolRepository.save(school);
        }

        @Transactional
        public void deleteSchool(Long id) {

                School school = schoolRepository.findById(id)
                                .orElseThrow(() -> new SchoolNotFoundException(
                                                "School with ID " + id + " was not found"));

                schoolRepository.delete(school);
        }

        @Transactional(readOnly = true)
        public Page<School> searchSchools(String keyword, Pageable pageable) {

                return schoolRepository
                                .findByNameContainingIgnoreCaseOrEmailContainingIgnoreCase(
                                                keyword, keyword, pageable);
        }

        private String normalizeEmail(String email) {
                return email.trim().toLowerCase(Locale.ROOT);
        }
}
