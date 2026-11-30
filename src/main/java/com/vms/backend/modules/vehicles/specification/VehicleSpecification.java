package com.vms.backend.modules.vehicles.specification;

import com.vms.backend.modules.vehicles.entity.Vehicle;
import org.springframework.data.jpa.domain.Specification;

import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;

public final class VehicleSpecification {

    private VehicleSpecification() {
    }

    public static Specification<Vehicle> filter(
            String search,
            String status,
            String company,
            String type,
            boolean archived
    ) {
        return (root, query, criteriaBuilder) -> {

            List<Predicate> predicates = new ArrayList<>();

            // Include only current vehicles or archived vehicles.
            if (archived) {
                predicates.add(criteriaBuilder.isNotNull(
                        root.get("archivedAt")));
            } else {
                predicates.add(criteriaBuilder.isNull(
                        root.get("archivedAt")));
            }

            // Search across multiple vehicle fields.
            if (search != null && !search.isBlank()) {
                String keyword = "%" + search.trim().toLowerCase() + "%";

                Predicate vehicleNumber = criteriaBuilder.like(
                        criteriaBuilder.lower(root.get("vehicleNumber")),
                        keyword);

                Predicate vehicleCompany = criteriaBuilder.like(
                        criteriaBuilder.lower(root.get("company")),
                        keyword);

                Predicate vehicleType = criteriaBuilder.like(
                        criteriaBuilder.lower(root.get("type")),
                        keyword);

                Predicate vehicleBrand = criteriaBuilder.like(
                        criteriaBuilder.lower(root.get("brand")),
                        keyword);

                Predicate vehicleModel = criteriaBuilder.like(
                        criteriaBuilder.lower(root.get("model")),
                        keyword);

                predicates.add(criteriaBuilder.or(
                        vehicleNumber,
                        vehicleCompany,
                        vehicleType,
                        vehicleBrand,
                        vehicleModel
                ));
            }

            // Filter by status.
            if (status != null && !status.isBlank()) {
                predicates.add(criteriaBuilder.equal(
                        criteriaBuilder.lower(root.get("status")),
                        status.trim().toLowerCase()));
            }

            // Filter by company.
            if (company != null && !company.isBlank()) {
                predicates.add(criteriaBuilder.equal(
                        criteriaBuilder.lower(root.get("company")),
                        company.trim().toLowerCase()));
            }

            // Filter by vehicle type.
            if (type != null && !type.isBlank()) {
                predicates.add(criteriaBuilder.equal(
                        criteriaBuilder.lower(root.get("type")),
                        type.trim().toLowerCase()));
            }

            return criteriaBuilder.and(
                    predicates.toArray(new Predicate[0]));
        };
    }
}