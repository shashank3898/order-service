package com.tcs.ecom.paymentservice.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.tcs.ecom.paymentservice.dto.PaymentRequest;
import com.tcs.ecom.paymentservice.dto.PaymentResponse;
import com.tcs.ecom.paymentservice.entity.Payment;
import com.tcs.ecom.paymentservice.service.PaymentService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/payments")
public class PaymentController {

	private final PaymentService service;

	public PaymentController(PaymentService service) {
		this.service = service;
	}

	@PostMapping("/create")
	public ResponseEntity<PaymentResponse> createPayment(@Valid @RequestBody PaymentRequest request) throws Exception {

		Payment payment = service.createPayment(request);

		PaymentResponse response = new PaymentResponse();
		response.setPaymentId(payment.getPaymentId());
		response.setRazorpayOrderId(payment.getRazorpayOrderId());
		response.setAmount(payment.getAmount().longValue());
		response.setStatus(payment.getStatus());

		return ResponseEntity.status(HttpStatus.CREATED).body(response);
	}

	@PutMapping("/success")
	public ResponseEntity<Void> paymentSuccess(@RequestParam Long orderId, @RequestParam String paymentId) {

		service.markPaymentSuccess(orderId, paymentId);
		return ResponseEntity.ok().build();
	}
}