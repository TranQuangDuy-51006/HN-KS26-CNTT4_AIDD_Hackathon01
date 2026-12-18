package com.eventtix.repository;

import com.eventtix.model.OrderStatus;
import com.eventtix.model.TicketOrder;
import com.eventtix.model.TicketType;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TicketOrderRepository extends JpaRepository<TicketOrder, Long> {
  List<TicketOrder> findAllByOrderByIdAsc();

  List<TicketOrder> findByEventIdAndTicketTypeAndStatusIn(Long eventId, TicketType ticketType, List<OrderStatus> statuses);

  @Query(value = """
      SELECT COUNT(*) AS total_orders,
             SUM(CASE WHEN discount > 0 AND discount_code = 'TIX10' THEN 1 ELSE 0 END) AS discounted_orders,
             COALESCE(SUM(final_amount), 0) AS total_revenue
      FROM ticket_orders
      WHERE status = 'PAID' AND paid_date >= :from AND paid_date <= :to
      """, nativeQuery = true)
  List<Object[]> summarizePaidOrders(@Param("from") java.sql.Date from,
                                     @Param("to") java.sql.Date to);
}
