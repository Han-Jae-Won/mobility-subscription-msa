package com.mobility.vehicle.domain;

/** 구독 신청 시 받아 둔 배정 요청. 결제가 끝나면 이 등급으로 차량을 찾는다. */
public record AssignmentRequest(String subscriptionId, String grade) {
}
