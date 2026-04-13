package com.college.labasset.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.college.labasset.model.Lab;

import java.util.List;


public interface LabRepository extends JpaRepository<Lab, Long> {
    List<Lab> findByCodeContainingIgnoreCaseOrInchargeContainingIgnoreCase(
            String code, String incharge);
}
