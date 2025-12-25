package com.tcs.ecom.paymentservice.exception;

public class PaymentNotFoundException extends RuntimeException {
	public PaymentNotFoundException(Long id) {
		super("Payment not found for orderId: " + id);
	}
}