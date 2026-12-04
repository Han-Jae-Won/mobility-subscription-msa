package com.mobility.subscription.adapter.out.persistence;

import java.math.BigDecimal;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("plans")
public record PlanDocument(@Id String id, String name, String vehicleGrade, BigDecimal monthlyFee, int minMonths) {
}
