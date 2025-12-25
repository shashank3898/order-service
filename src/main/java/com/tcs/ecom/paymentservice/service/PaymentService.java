package com.tcs.ecom.paymentservice.service;

import java.math.BigDecimal;

import org.json.JSONObject;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import com.razorpay.RazorpayClient;
import com.tcs.ecom.paymentservice.dto.PaymentRequest;
import com.tcs.ecom.paymentservice.dto.PaymentStatus;
import com.tcs.ecom.paymentservice.entity.Payment;
import com.tcs.ecom.paymentservice.exception.PaymentException;
import com.tcs.ecom.paymentservice.exception.PaymentNotFoundException;
import com.tcs.ecom.paymentservice.repository.PaymentRepository;

import jakarta.transaction.Transactional;

@Service
@Transactional
public class PaymentService {

	private final RazorpayClient client;
	private final RestTemplate restTemplate;
	private final PaymentRepository repository;

	public PaymentService(RazorpayClient client, RestTemplate restTemplate, PaymentRepository repository) {
		this.client = client;
		this.restTemplate = restTemplate;
		this.repository = repository;
	}

	public Payment createPayment(PaymentRequest request) throws Exception {

		JSONObject options = new JSONObject();
		options.put("amount", request.getAmount() * 100);
		options.put("currency", "INR");
		options.put("receipt", "txn_" + System.currentTimeMillis());

		var razorpayOrder = client.orders.create(options);

		Payment payment = new Payment();
		payment.setOrderId(request.getOrderId());
		payment.setAmount(BigDecimal.valueOf(request.getAmount()));
		payment.setStatus(PaymentStatus.CREATED);
		payment.setRazorpayOrderId(razorpayOrder.get("id"));

		return repository.save(payment);
	}

	public void markPaymentSuccess(Long orderId, String razorpayPaymentId) {

		Payment payment = repository.findByOrderId(orderId).orElseThrow(() -> new PaymentNotFoundException(orderId));

		if (!payment.getStatus().canTransitionTo(PaymentStatus.SUCCESS)) {
			throw new PaymentException("Invalid payment state transition");
		}

		payment.setStatus(PaymentStatus.SUCCESS);
		payment.setRazorpayPaymentId(razorpayPaymentId);

		repository.save(payment);

		notifyOrderService(orderId, razorpayPaymentId);
	}

	private void notifyOrderService(Long orderId, String paymentId) {
		String url = "http://ORDER-SERVICE/orders/{id}/status?status=PAID&paymentId={pid}";
		restTemplate.put(url, null, orderId, paymentId);
	}
}
