package com.eventtix.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "ticket_additions")
public class TicketAddition {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "order_id", nullable = false)
  private Long orderId;

  @Column(name = "previous_quantity", nullable = false)
  private int previousQuantity;

  @Column(name = "new_quantity", nullable = false)
  private int newQuantity;

  @Column(name = "added_tickets", nullable = false)
  private int addedTickets;

  @Column(nullable = false)
  private int fee;

  @Column(name = "added_date", nullable = false)
  private LocalDate addedDate;

  public Long getId() { return id; }
  public void setId(Long id) { this.id = id; }
  public Long getOrderId() { return orderId; }
  public void setOrderId(Long orderId) { this.orderId = orderId; }
  public int getPreviousQuantity() { return previousQuantity; }
  public void setPreviousQuantity(int previousQuantity) { this.previousQuantity = previousQuantity; }
  public int getNewQuantity() { return newQuantity; }
  public void setNewQuantity(int newQuantity) { this.newQuantity = newQuantity; }
  public int getAddedTickets() { return addedTickets; }
  public void setAddedTickets(int addedTickets) { this.addedTickets = addedTickets; }
  public int getFee() { return fee; }
  public void setFee(int fee) { this.fee = fee; }
  public LocalDate getAddedDate() { return addedDate; }
  public void setAddedDate(LocalDate addedDate) { this.addedDate = addedDate; }
}
