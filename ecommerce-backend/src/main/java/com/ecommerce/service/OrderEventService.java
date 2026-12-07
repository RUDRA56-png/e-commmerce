package com.ecommerce.service;

import com.ecommerce.entity.Order;
import com.ecommerce.entity.OrderEvent;
import com.ecommerce.enums.OrderStatus;
import com.ecommerce.repository.OrderEventRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/** Writes and reads the tracking history. Kept separate so OrderService and PaymentService can both use it. */
@Service
public class OrderEventService {
    private final OrderEventRepository events;
    public OrderEventService(OrderEventRepository events) { this.events = events; }

    public void record(Order o, OrderStatus status, String note) {
        OrderEvent e = new OrderEvent();
        e.setOrder(o); e.setStatus(status);
        e.setNote(note == null ? null : note.substring(0, Math.min(300, note.length())));
        events.save(e);
    }

    public List<OrderEvent> forOrder(Long orderId) { return events.findByOrderIdOrderByIdAsc(orderId); }
}
