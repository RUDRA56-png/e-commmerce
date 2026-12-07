package com.ecommerce.controller;

import com.ecommerce.dto.OrderDtos.*;
import com.ecommerce.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @RequestMapping("/api/orders")
public class OrderController {
    private final OrderService orders;
    public OrderController(OrderService o) { orders = o; }

    @PostMapping public ResponseEntity<OrderResponse> place(@Valid @RequestBody PlaceOrderRequest r) { return ResponseEntity.status(HttpStatus.CREATED).body(orders.place(r.addressId())); }
    @GetMapping public List<OrderResponse> mine() { return orders.myOrders(); }
    @GetMapping("/{id}") public OrderResponse get(@PathVariable Long id) { return orders.get(id); }
    @GetMapping("/{id}/track") public TrackResponse track(@PathVariable Long id) { return orders.track(id); }
    @PutMapping("/{id}/cancel") public OrderResponse cancel(@PathVariable Long id) { return orders.cancel(id); }
    @PostMapping("/{id}/return") public OrderResponse requestReturn(@PathVariable Long id, @Valid @RequestBody ReturnRequestDto r) { return orders.requestReturn(id, r.reason()); }

    @GetMapping(value = "/{id}/invoice", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> invoice(@PathVariable Long id) {
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=invoice-" + id + ".html").body(orders.invoiceHtml(id));
    }
}
