package com.tcs.ecom.paymentservice.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.tcs.ecom.paymentservice.dto.PaymentCancelRequest;
import com.tcs.ecom.paymentservice.dto.PaymentRequest;
import com.tcs.ecom.paymentservice.dto.PaymentResponse;
import com.tcs.ecom.paymentservice.entity.Payment;
import com.tcs.ecom.paymentservice.service.PaymentService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/payments")
@CrossOrigin(origins = "http://localhost:4200")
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
	
	@PostMapping("/cancel")
	public ResponseEntity<Void> cancelPayment(
	        @RequestBody PaymentCancelRequest request) {

	    service.cancelPayment(request);
	    return ResponseEntity.ok().build();
	}

	@PutMapping("/success")
	public ResponseEntity<Void> paymentSuccess(@RequestParam String razorpayOrderId,
			@RequestParam String razorpayPaymentId, @RequestParam String razorpaySignature) {

		service.verifyAndMarkSuccess(razorpayOrderId, razorpayPaymentId, razorpaySignature);
		return ResponseEntity.ok().build();
	}

}