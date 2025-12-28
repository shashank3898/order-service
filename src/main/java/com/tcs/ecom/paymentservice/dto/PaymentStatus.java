package com.tcs.ecom.paymentservice.dto;

public enum PaymentStatus {
	CREATED, SUCCESS, FAILED, CANCELLED,REFUNDED;

	public boolean canTransitionTo(PaymentStatus next) {
		return switch (this) {
		case CREATED -> next == SUCCESS || next == FAILED;
		case SUCCESS -> next == REFUNDED;
		default -> false;
		};
	}
}
