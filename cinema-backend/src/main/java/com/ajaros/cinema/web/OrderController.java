package com.ajaros.cinema.web;

import com.ajaros.cinema.application.PaymentService;
import com.ajaros.cinema.web.dto.PaymentRequest;
import com.ajaros.cinema.web.dto.PaymentResponse;
import com.ajaros.cinema.web.dto.TicketDto;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** Order payment + ticket issuing (WF-4/WF-5). Payment is mocked (always succeeds). */
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final PaymentService paymentService;

    public OrderController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/{id}/pay")
    public PaymentResponse pay(@PathVariable UUID id, @Valid @RequestBody PaymentRequest request) {
        List<TicketDto> tickets = paymentService.pay(
                id, request.customerName(), request.customerEmail(), request.method());
        return new PaymentResponse(id, "PAID", tickets);
    }
}
