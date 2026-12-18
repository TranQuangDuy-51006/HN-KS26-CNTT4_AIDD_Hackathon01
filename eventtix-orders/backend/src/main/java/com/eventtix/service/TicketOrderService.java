package com.eventtix.service;

import com.eventtix.dto.CreateOrderRequest;
import com.eventtix.dto.PayOrderRequest;
import com.eventtix.exception.ApiException;
import com.eventtix.model.Event;
import com.eventtix.model.OrderStatus;
import com.eventtix.model.TicketAddition;
import com.eventtix.model.TicketOrder;
import com.eventtix.model.TicketType;
import com.eventtix.repository.EventRepository;
import com.eventtix.repository.TicketAdditionRepository;
import com.eventtix.repository.TicketOrderRepository;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.sql.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TicketOrderService {
  public static final int MAX_TICKETS_PER_ORDER = 6;
  private static final List<OrderStatus> HOLDING_STATUSES = List.of(OrderStatus.PENDING, OrderStatus.PAID);

  private final TicketOrderRepository orderRepository;
  private final EventRepository eventRepository;
  private final TicketAdditionRepository additionRepository;
  private final String configuredToday;

  public TicketOrderService(
      TicketOrderRepository orderRepository,
      EventRepository eventRepository,
      TicketAdditionRepository additionRepository,
      @Value("${eventtix.today:2026-12-19}") String configuredToday) {
    this.orderRepository = orderRepository;
    this.eventRepository = eventRepository;
    this.additionRepository = additionRepository;
    this.configuredToday = configuredToday;
  }

  public LocalDate getToday() {
    return LocalDate.parse(configuredToday);
  }

  private int parsePageNumber(String rawValue, String fieldName, int defaultValue, int maxValue) {
    if (rawValue == null || rawValue.isBlank()) {
      return defaultValue;
    }
    if (!rawValue.matches("\\d+")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " must be a whole number");
    }
    if (rawValue.length() > 9) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " must be a valid positive number");
    }
    int value = Integer.parseInt(rawValue);
    if (value < 1 || value > maxValue) {
      throw new ApiException(HttpStatus.BAD_REQUEST,
          fieldName + " must be between 1 and " + maxValue);
    }
    return value;
  }

  private TicketType parseTicketType(String rawTicketType) {
    try {
      return TicketType.valueOf(rawTicketType);
    } catch (IllegalArgumentException | NullPointerException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "ticketType must be STANDARD or VIP");
    }
  }

  public List<Event> listEvents() {
    return eventRepository.findAllByOrderByIdAsc();
  }

  public Map<String, Object> listOrders(
      String statusFilter, String ticketTypeFilter, String rawPage, String rawSize) {
    OrderStatus status = null;
    if (statusFilter != null && !statusFilter.isEmpty()) {
      try {
        status = OrderStatus.valueOf(statusFilter);
      } catch (IllegalArgumentException ex) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid status filter");
      }
    }
    TicketType ticketType = null;
    if (ticketTypeFilter != null && !ticketTypeFilter.isBlank()) {
      ticketType = parseTicketType(ticketTypeFilter);
    }

    int page = parsePageNumber(rawPage, "page", 1, Integer.MAX_VALUE);
    int size = parsePageNumber(rawSize, "size", 10, 50);

    List<TicketOrder> orders = orderRepository.findAllByOrderByIdAsc();
    if (status != null) {
      final OrderStatus targetStatus = status;
      orders = orders.stream().filter(o -> o.getStatus() == targetStatus).toList();
    }
    if (ticketType != null) {
      final TicketType targetType = ticketType;
      orders = orders.stream().filter(o -> o.getTicketType() == targetType).toList();
    }

    int totalItems = orders.size();
    int totalPages = totalItems == 0 ? 0 : (int) Math.ceil((double) totalItems / size);
    long fromIndex = (long) (page - 1) * size;
    List<TicketOrder> pageItems = fromIndex >= totalItems
        ? List.of()
        : orders.subList((int) fromIndex, (int) Math.min(fromIndex + size, totalItems));

    Map<String, Object> result = new LinkedHashMap<>();
    result.put("orders", pageItems);
    result.put("page", page);
    result.put("size", size);
    result.put("totalItems", totalItems);
    result.put("totalPages", totalPages);
    return result;
  }

  private TicketOrder findOrder(Long orderId) {
    return orderRepository.findById(orderId)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found"));
  }

  public Map<String, Object> getOrderDetail(Long orderId) {
    TicketOrder order = findOrder(orderId);
    return Map.of("order", order,
        "history", additionRepository.findByOrderIdOrderByIdAsc(orderId));
  }

  /** Tickets held by PENDING and PAID orders of one event and one ticket type. */
  private int countHeldTickets(Long eventId, TicketType ticketType) {
    return orderRepository.findByEventIdAndTicketTypeAndStatusIn(eventId, ticketType, HOLDING_STATUSES).stream()
        .mapToInt(TicketOrder::getQuantity)
        .sum();
  }

  public TicketOrder createOrder(CreateOrderRequest request) {
    if (request == null || request.getCustomerName() == null || request.getCustomerName().isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "customerName is required");
    }
    if (request.getEventId() == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "eventId is required");
    }
    TicketType ticketType = parseTicketType(request.getTicketType());
    Integer quantity = request.getQuantity();
    if (quantity == null || quantity < 1 || quantity > MAX_TICKETS_PER_ORDER) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "quantity must be a whole number from 1 to 6");
    }
    Event event = eventRepository.findById(request.getEventId())
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Event not found"));
    if (event.getEventDate().isBefore(getToday())) {
      throw new ApiException(HttpStatus.CONFLICT, "The event is already over");
    }
    if (countHeldTickets(event.getId(), ticketType) + quantity > event.capacityFor(ticketType)) {
      throw new ApiException(HttpStatus.CONFLICT, "Not enough " + ticketType + " seats left for this event");
    }

    TicketOrder order = new TicketOrder();
    order.setEvent(event);
    order.setCustomerName(request.getCustomerName().trim());
    order.setTicketType(ticketType);
    order.setQuantity(quantity);
    order.setTicketAmount(quantity * event.priceFor(ticketType));
    order.setStatus(OrderStatus.PENDING);
    return orderRepository.save(order);
  }

  @Transactional
  public TicketOrder cancelOrder(Long orderId) {
    TicketOrder order = findOrder(orderId);

    if (order.getStatus() == OrderStatus.CANCELLED) {
      throw new ApiException(HttpStatus.CONFLICT, "The order has already been cancelled");
    }
    if (order.getStatus() == OrderStatus.PAID) {
      if (!order.getEvent().isRescheduled()) {
        throw new ApiException(HttpStatus.CONFLICT, "Only PENDING orders can be cancelled");
      }
      if (order.getRefundAmount() > 0) {
        throw new ApiException(HttpStatus.CONFLICT, "The order has already been cancelled");
      }
      order.setStatus(OrderStatus.CANCELLED);
      order.setRefundAmount(order.getFinalAmount());
      return orderRepository.save(order);
    }
    if (order.getStatus() != OrderStatus.PENDING) {
      throw new ApiException(HttpStatus.CONFLICT, "Only PENDING orders can be cancelled");
    }

    long daysBeforeEvent = ChronoUnit.DAYS.between(getToday(), order.getEvent().getEventDate());
    if (daysBeforeEvent < 3) {
      throw new ApiException(HttpStatus.CONFLICT,
          "Orders can only be cancelled at least 3 days before the event");
    }

    order.setStatus(OrderStatus.CANCELLED);
    return orderRepository.save(order);
  }

  @Transactional
  public Map<String, Object> addTickets(Long orderId, Integer addedTickets) {
    if (addedTickets == null || addedTickets < 1 || addedTickets > 6) {
      throw new ApiException(HttpStatus.BAD_REQUEST,
          "addedTickets must be a whole number from 1 to 6");
    }

    TicketOrder order = findOrder(orderId);
    if (order.getStatus() != OrderStatus.PENDING) {
      throw new ApiException(HttpStatus.CONFLICT,
          "Only PENDING orders can get more tickets");
    }
    if (order.getAddCount() >= 2) {
      throw new ApiException(HttpStatus.CONFLICT,
          "Tickets can be added at most 2 times");
    }

    Event event = order.getEvent();
    if (!event.getEventDate().isAfter(getToday())) {
      throw new ApiException(HttpStatus.CONFLICT,
          "The event takes place today or is already over");
    }

    int heldTickets = countHeldTickets(event.getId(), order.getTicketType());
    if (heldTickets + addedTickets > event.capacityFor(order.getTicketType())) {
      throw new ApiException(HttpStatus.CONFLICT,
          "Not enough " + order.getTicketType() + " seats left for this event");
    }

    int fullPriceTickets = Math.min(2, addedTickets);
    int discountedTickets = addedTickets - fullPriceTickets;
    int ticketPrice = event.priceFor(order.getTicketType());
    int fee = fullPriceTickets * ticketPrice + discountedTickets * ticketPrice * 85 / 100;

    int previousQuantity = order.getQuantity();
    order.setQuantity(previousQuantity + addedTickets);
    order.setAddCount(order.getAddCount() + 1);
    order.setAddedFee(order.getAddedFee() + fee);
    TicketOrder saved = orderRepository.save(order);

    TicketAddition addition = new TicketAddition();
    addition.setOrderId(orderId);
    addition.setPreviousQuantity(previousQuantity);
    addition.setNewQuantity(previousQuantity + addedTickets);
    addition.setAddedTickets(addedTickets);
    addition.setFee(fee);
    addition.setAddedDate(getToday());
    additionRepository.save(addition);

    return Map.of(
        "order", saved,
        "fee", fee,
        "history", additionRepository.findByOrderIdOrderByIdAsc(orderId));
  }

  @Transactional
  public TicketOrder payOrder(Long orderId, PayOrderRequest request) {
    TicketOrder order = findOrder(orderId);
    if (order.getStatus() == OrderStatus.PAID
        || order.getStatus() == OrderStatus.CANCELLED) {
      throw new ApiException(HttpStatus.CONFLICT,
          "Only PENDING orders can be paid");
    }
    if (order.getStatus() != OrderStatus.PENDING) {
      throw new ApiException(HttpStatus.CONFLICT,
          "Only PENDING orders can be paid");
    }
    if (order.getEvent().getEventDate().isBefore(getToday())) {
      throw new ApiException(HttpStatus.CONFLICT,
          "The event is already over");
    }

    String code = request == null || request.getDiscountCode() == null
        ? null
        : request.getDiscountCode().trim();
    int subtotal = order.getTicketAmount() + order.getAddedFee();
    int discount = 0;

    if (code != null && !code.isEmpty()) {
      if (!"TIX10".equals(code)) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid discount code");
      }
      if (order.getQuantity() < 2) {
        throw new ApiException(HttpStatus.BAD_REQUEST,
            "TIX10 requires at least 2 tickets");
      }
      discount = Math.min(subtotal * 10 / 100, 150000);
    }

    order.setDiscountCode(code == null || code.isEmpty() ? null : code);
    order.setDiscount(discount);
    order.setFinalAmount(subtotal - discount);
    order.setPaidDate(getToday());
    order.setStatus(OrderStatus.PAID);
    return orderRepository.save(order);
  }

  public Map<String, Object> revenueReport(String rawFrom, String rawTo) {
    if (rawFrom == null || rawTo == null || rawFrom.isBlank() || rawTo.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST,
          "from and to are required");
    }

    LocalDate from;
    LocalDate to;
    try {
      from = LocalDate.parse(rawFrom);
      to = LocalDate.parse(rawTo);
    } catch (DateTimeParseException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST,
          "Invalid date parameter");
    }
    if (from.isAfter(to)) {
      throw new ApiException(HttpStatus.BAD_REQUEST,
          "from must not be after to");
    }

    Object[] row = orderRepository.summarizePaidOrders(
        Date.valueOf(from), Date.valueOf(to)).stream().findFirst()
        .orElse(new Object[] {0L, 0L, 0L});
    long totalOrders = ((Number) row[0]).longValue();
    long discountedOrders = ((Number) row[1]).longValue();
    long totalRevenue = ((Number) row[2]).longValue();
    long discountRate = totalOrders == 0
        ? 0
        : Math.round((double) discountedOrders * 100 / totalOrders);

    Map<String, Object> result = new LinkedHashMap<>();
    result.put("totalOrders", totalOrders);
    result.put("discountedOrders", discountedOrders);
    result.put("discountRate", discountRate);
    result.put("totalRevenue", totalRevenue);
    return result;
  }
}
